package dev.codexforknowledge.skills;

import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Everything that changes a player's skills goes through here (server side). */
public final class Skills {
    /** Active skills get this much extra XP (+50%, decided 2026-12-21). */
    public static final double ACTIVE_BONUS = 0.5;
    /** Both of a class's skills at this level earn the class at Common (decided 2026-12-25: classes are earned by activity). */
    public static final int EARN_LEVEL = 5;

    private Skills() {}

    public static PlayerSkills of(Player player) {
        return player.getData(ModAttachments.SKILLS);
    }

    public static int points(Player player) {
        return player.getData(ModAttachments.SKILL_POINTS);
    }

    public static void addPoints(ServerPlayer player, int n) {
        player.setData(ModAttachments.SKILL_POINTS, Math.max(0, points(player) + n));
    }

    public static Optional<Registry<SkillNode>> nodes(RegistryAccess access) {
        return access.registry(ModRegistries.SKILL_NODE);
    }

    public static Optional<Registry<PlayerClass>> classes(RegistryAccess access) {
        return access.registry(ModRegistries.PLAYER_CLASS);
    }

    /**
     * Adds activity XP (with the active-skill bonus). Level-ups grant one skill point each, tell the player, and may
     * reveal class hints. Returns the XP actually added.
     */
    public static long addXp(ServerPlayer player, Skill skill, double base) {
        if (base <= 0 || player instanceof FakePlayer) return 0;
        PlayerSkills s = of(player);
        double classBonus = Classes.xpBonus(player, skill);
        if (classBonus > 0 && dev.codexforknowledge.item.Chip.hasModule(player, dev.codexforknowledge.item.ChipModule.CLASS)) {
            classBonus *= dev.codexforknowledge.item.ChipModule.CLASS_BOOST; // Chip Class module (Milestone 16)
        }
        double mult = 1 + (s.isActive(skill) ? ACTIVE_BONUS : 0) + classBonus;
        if (skill == Skill.SCHOLARSHIP && dev.codexforknowledge.item.Sockets.has(player, dev.codexforknowledge.item.Gem.SCHOLAR)) {
            mult += dev.codexforknowledge.item.GemEffects.SCHOLAR_BONUS; // Scholar gem (14b)
        }
        mult *= dev.codexforknowledge.tiers.WorldTiers.xpMultiplier(player); // Milestone 8: harder worlds teach faster
        long gained = Math.max(1, Math.round(base * mult));
        int before = s.level(skill);
        long cap = Levels.totalFor(Levels.MAX_LEVEL);
        if (s.xp(skill) >= cap) return 0;
        s = s.withXp(skill, Math.min(cap, s.xp(skill) + gained));
        player.setData(ModAttachments.SKILLS, s);
        int after = s.level(skill);
        if (after > before) {
            addPoints(player, after - before);
            player.sendSystemMessage(Component.translatable("codexforknowledge.skills.level_up",
                    skill.displayName(), after, after - before).withStyle(ChatFormatting.GREEN));
            checkHints(player);
            Classes.tryTierUp(player);
        }
        return gained;
    }

    /** Sets the active skills (at most {@link PlayerSkills#MAX_ACTIVE}). Free to change. */
    public static boolean setActive(ServerPlayer player, List<Skill> active) {
        if (active.size() > PlayerSkills.MAX_ACTIVE || active.stream().distinct().count() != active.size()) return false;
        player.setData(ModAttachments.SKILLS, of(player).withActive(active));
        return true;
    }

    /** Turns one skill on or off; turning on a third replaces the oldest active one. */
    public static void toggleActive(ServerPlayer player, Skill skill) {
        List<Skill> active = new ArrayList<>(of(player).active());
        if (!active.remove(skill)) {
            if (active.size() >= PlayerSkills.MAX_ACTIVE) active.remove(0);
            active.add(skill);
        }
        setActive(player, active);
    }

    public enum BuyResult { OK, UNKNOWN, CLASS_REQUIRED, MAX_RANK, LEVEL_TOO_LOW, MISSING_PREREQUISITE, NOT_CONNECTED, NOT_ENOUGH_POINTS }

    /** Why a node can't be bought right now (OK if it can). Shared by the server and the screen. */
    public static BuyResult check(Player player, PlayerSkills s, ClassData classes, int points, ResourceLocation id, SkillNode node) {
        if (node == null) return BuyResult.UNKNOWN;
        if (!Classes.canUse(classes, node)) return BuyResult.CLASS_REQUIRED;
        int next = s.rank(id) + 1;
        if (next > node.maxRank()) return BuyResult.MAX_RANK;
        if (s.level(node.skill()) < node.levelFor(next)) return BuyResult.LEVEL_TOO_LOW;
        for (ResourceLocation req : node.requires()) if (s.rank(req) < 1) return BuyResult.MISSING_PREREQUISITE;
        var registry = nodes(player.registryAccess()).orElse(null);
        if (registry != null && !PassiveTree.connected(s, registry, id, node)) return BuyResult.NOT_CONNECTED;
        if (points < Classes.effectiveCost(player, classes, node)) return BuyResult.NOT_ENOUGH_POINTS;
        return BuyResult.OK;
    }

    public static BuyResult buy(ServerPlayer player, ResourceLocation id) {
        SkillNode node = nodes(player.registryAccess()).map(r -> r.get(id)).orElse(null);
        PlayerSkills s = of(player);
        ClassData classes = Classes.of(player);
        BuyResult result = check(player, s, classes, points(player), id, node);
        if (result != BuyResult.OK) return result;
        addPoints(player, -Classes.effectiveCost(player, classes, node));
        player.setData(ModAttachments.SKILLS, s.withRank(id, s.rank(id) + 1));
        SkillEffects.apply(player);
        return BuyResult.OK;
    }

    /** Refunds every purchased rank (respec). Returns the points given back. */
    public static int reset(ServerPlayer player) {
        PlayerSkills s = of(player);
        var registry = nodes(player.registryAccess());
        int refund = 0;
        for (Map.Entry<ResourceLocation, Integer> e : s.nodes().entrySet()) {
            ClassData classes = Classes.of(player);
            int cost = registry.map(r -> r.get(e.getKey())).map(n -> Classes.effectiveCost(player, classes, n)).orElse(1);
            refund += cost * e.getValue();
        }
        player.setData(ModAttachments.SKILLS, s.withNodes(Map.of()));
        addPoints(player, refund);
        SkillEffects.apply(player);
        return refund;
    }

    /** Earns (unlocks at Common) each class whose skills all reached {@link #EARN_LEVEL}, once per class, with a message. */
    public static void checkHints(ServerPlayer player) {
        classes(player.registryAccess()).ifPresent(registry -> registry.entrySet().forEach(e -> {
            String id = e.getKey().location().toString();
            PlayerClass c = e.getValue();
            PlayerSkills s = of(player);
            if (c.skills().isEmpty() || !c.skills().stream().allMatch(skill -> s.level(skill) >= EARN_LEVEL)) return;
            if (s.hinted().contains(id)) {
                Classes.unlock(player, e.getKey().location()); // hinted under the old rule (quest unlock): earn it now
                return;
            }
            {
                player.setData(ModAttachments.SKILLS, s.withHint(id));
                Component skills = c.skills().size() >= 2
                        ? Component.translatable("codexforknowledge.skills.and", c.skills().get(0).displayName(), c.skills().get(1).displayName())
                        : c.skills().get(0).displayName();
                player.sendSystemMessage(Component.translatable("codexforknowledge.skills.hint", skills,
                        c.title().copy().withStyle(ChatFormatting.GOLD)).withStyle(ChatFormatting.ITALIC));
                Classes.unlock(player, e.getKey().location());
                c.description().ifPresent(d -> player.sendSystemMessage(d.copy().withStyle(ChatFormatting.GRAY)));
            }
        }));
    }
}
