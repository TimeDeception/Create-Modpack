package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.TeachFeedback;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Classes (Milestone 7c, design plan): unlocking, choosing, tiers, perks. Server side unless noted. */
public final class Classes {
    /** +25% XP on a class's two skills (times the tier multiplier; half for the secondary class). */
    public static final double CLASS_XP_BONUS = 0.25;

    private Classes() {}

    public static ClassData of(Player player) {
        return player.getData(ModAttachments.CLASSES);
    }

    /** Common 1x, Uncommon 1.25x, Rare 1.5x, Epic 2x, Mythic 3x, Sudo 4x. */
    public static double multiplier(Tier tier) {
        return switch (tier) {
            case COMMON -> 1.0;
            case UNCOMMON -> 1.25;
            case RARE -> 1.5;
            case EPIC -> 2.0;
            case MYTHIC -> 3.0;
            case SUDO -> 4.0;
        };
    }

    /** Both class skills must be at this level to reach {@code tier}. */
    public static int levelGate(Tier tier) {
        return switch (tier) {
            case COMMON -> 0;
            case UNCOMMON -> 15;
            case RARE -> 25;
            case EPIC -> 35;
            case MYTHIC -> 45;
            case SUDO -> 50;
        };
    }

    public static Optional<Tier> next(Tier tier) {
        return tier.ordinal() + 1 < Tier.values().length ? Optional.of(Tier.values()[tier.ordinal() + 1]) : Optional.empty();
    }

    /** How strongly this player gets a class's perks: its tier multiplier (primary), half that (secondary), else 0. Works on both sides. */
    public static double scale(ClassData d, ResourceLocation classId) {
        double m = multiplier(d.tier(classId));
        if (d.primary().map(classId::equals).orElse(false)) return m;
        if (d.secondary().map(classId::equals).orElse(false)) return m / 2;
        return 0;
    }

    /** Extra XP share for a skill from the player's classes. */
    public static double xpBonus(Player player, Skill skill) {
        ClassData d = of(player);
        double bonus = 0;
        for (var id : chosen(d)) {
            PlayerClass c = get(player, id);
            if (c != null && c.skills().contains(skill)) bonus += CLASS_XP_BONUS * scale(d, id);
        }
        return bonus;
    }

    /** Points per rank after the primary class's discount (1 less in its two skills, minimum 1). Works on both sides. */
    public static int effectiveCost(Player player, ClassData d, SkillNode node) {
        int cost = node.cost();
        var primary = d.primary().map(id -> get(player, id)).orElse(null);
        if (primary != null && primary.skills().contains(node.skill())) cost -= 1;
        return Math.max(1, cost);
    }

    /** Class nodes need that class (primary or secondary) at the node's class tier. Works on both sides. */
    public static boolean canUse(ClassData d, SkillNode node) {
        return node.classId().map(id -> d.has(id) && d.tier(id).ordinal() >= node.classTier().ordinal()).orElse(true);
    }

    /** Effect strength of a node: class nodes scale with their class; others 1. */
    public static double nodeScale(ClassData d, SkillNode node) {
        return node.classId().map(id -> scale(d, id)).orElse(1.0);
    }

    static List<ResourceLocation> chosen(ClassData d) {
        List<ResourceLocation> out = new ArrayList<>(2);
        d.primary().ifPresent(out::add);
        d.secondary().ifPresent(out::add);
        return out;
    }

    static PlayerClass get(Player player, ResourceLocation id) {
        return Skills.classes(player.registryAccess()).map(r -> r.get(id)).orElse(null);
    }

    // --- Unlocking and choosing ----------------------------------------------------------------------------------

    /** Unlocks a class (its quest's reward). Returns false if unknown or already unlocked. */
    public static boolean unlock(ServerPlayer player, ResourceLocation id) {
        PlayerClass c = get(player, id);
        ClassData d = of(player);
        if (c == null || d.unlocked(id)) return false;
        player.setData(ModAttachments.CLASSES, d.withTier(id, Tier.COMMON));
        player.sendSystemMessage(Component.translatable("codexforknowledge.class.unlocked", c.title().copy().withStyle(ChatFormatting.GOLD))
                .withStyle(ChatFormatting.GREEN));
        return true;
    }

    public enum ChooseResult { OK, UNKNOWN, NOT_UNLOCKED, ALREADY, SLOT_LOCKED, CANNOT_PAY }

    /**
     * Takes a class as primary or secondary. The first pick of a slot is free; changing a slot's class costs the
     * configured price and refunds every skill node (points back), before the change so refunds use the old discounts.
     */
    public static ChooseResult choose(ServerPlayer player, ResourceLocation id, boolean secondary) {
        PlayerClass c = get(player, id);
        ClassData d = of(player);
        if (c == null) return ChooseResult.UNKNOWN;
        if (!d.unlocked(id)) return ChooseResult.NOT_UNLOCKED;
        Optional<ResourceLocation> current = secondary ? d.secondary() : d.primary();
        if (current.map(id::equals).orElse(false)) return ChooseResult.ALREADY;
        if (secondary && (d.primary().isEmpty() || d.primary().get().equals(id))) return ChooseResult.SLOT_LOCKED;
        if (secondary && !secondarySlotOpen(player)) return ChooseResult.SLOT_LOCKED;
        if (current.isPresent()) {
            if (!pay(player)) return ChooseResult.CANNOT_PAY;
            Skills.reset(player);
        }
        d = of(player);
        player.setData(ModAttachments.CLASSES, secondary ? d.withSecondary(Optional.of(id)) : d.withPrimary(Optional.of(id)));
        teachBlueprints(player, id, c, of(player).tier(id));
        tryTierUp(player);
        SkillEffects.apply(player);
        player.sendSystemMessage(Component.translatable(secondary ? "codexforknowledge.class.chosen_secondary" : "codexforknowledge.class.chosen",
                c.title().copy().withStyle(ChatFormatting.GOLD)));
        return ChooseResult.OK;
    }

    /** The secondary slot opens at Master (80%) in any mod. */
    public static boolean secondarySlotOpen(ServerPlayer player) {
        if (Config.SECONDARY_CLASS_ALWAYS_OPEN.get()) return true;
        return net.neoforged.fml.ModList.get().getMods().stream()
                .anyMatch(m -> dev.codexforknowledge.mastery.Mastery.of(player, m.getModId()).percent() >= dev.codexforknowledge.mastery.Rank.MASTER.threshold());
    }

    /** The class-change price (config); free if the item isn't in the pack or the count is 0. */
    static boolean pay(ServerPlayer player) {
        if (player.isCreative()) return true;
        var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(Config.CLASS_CHANGE_ITEM.get())).orElse(null);
        int count = Config.CLASS_CHANGE_COUNT.get();
        if (item == null || count <= 0) return true;
        var inv = player.getInventory();
        if (inv.countItem(item) < count) {
            player.sendSystemMessage(Component.translatable("codexforknowledge.class.cannot_pay", count, new ItemStack(item).getHoverName())
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        int left = count;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(item)) {
                int take = Math.min(left, s.getCount());
                s.shrink(take);
                left -= take;
            }
        }
        return true;
    }

    // --- Tiers --------------------------------------------------------------------------------------------------

    /** Raises chosen classes while the next tier's Class Codex is known and both class skills meet its level gate. */
    public static void tryTierUp(ServerPlayer player) {
        for (ResourceLocation id : chosen(of(player))) {
            PlayerClass c = get(player, id);
            if (c == null) continue;
            while (true) {
                ClassData d = of(player);
                Optional<Tier> next = next(d.tier(id));
                if (next.isEmpty()) break;
                Tier t = next.get();
                boolean codex = Knowledge.has(player, PlayerClass.codexFor(id, t));
                boolean levels = c.skills().stream().allMatch(s -> Skills.of(player).level(s) >= levelGate(t));
                if (!codex || !levels) break;
                player.setData(ModAttachments.CLASSES, d.withTier(id, t));
                player.sendSystemMessage(Component.translatable("codexforknowledge.class.tier_up", c.title().copy().withStyle(ChatFormatting.GOLD),
                        t.displayName(), multiplier(t)).withStyle(ChatFormatting.GREEN));
                c.ability().ifPresent(a -> player.sendSystemMessage(Component.translatable("codexforknowledge.class.ability_now",
                        a.displayName().copy().withStyle(ChatFormatting.AQUA), a.describe(ClassAbilities.strength(t, false))).withStyle(ChatFormatting.GRAY)));
                teachBlueprints(player, id, c, t);
            }
        }
        SkillEffects.apply(player);
    }

    static void teachBlueprints(ServerPlayer player, ResourceLocation id, PlayerClass c, Tier upTo) {
        List<ResourceLocation> ids = new ArrayList<>();
        c.blueprints().forEach((tier, list) -> {
            if (tier.ordinal() <= upTo.ordinal()) ids.addAll(list);
        });
        if (ids.isEmpty()) return;
        var result = Knowledge.teach(player, ids);
        TeachFeedback.send(player, c.title(), result, false);
    }

    /** Class stats as fixed-id transient modifiers, scaled by tier (called from {@link SkillEffects#apply}). */
    static void applyStats(ServerPlayer player) {
        ClassData d = of(player);
        Skills.classes(player.registryAccess()).ifPresent(registry -> registry.entrySet().forEach(e -> {
            ResourceLocation id = e.getKey().location();
            double scale = scale(d, id);
            var stats = e.getValue().stats();
            for (int i = 0; i < stats.size(); i++) {
                var m = stats.get(i);
                var attribute = BuiltInRegistries.ATTRIBUTE.getHolder(m.attribute()).orElse(null);
                if (attribute == null) continue;
                var instance = player.getAttribute(attribute);
                if (instance == null) continue;
                ResourceLocation modId = CodexForKnowledge.id("class/" + id.getNamespace() + "/" + id.getPath() + "/" + i);
                instance.removeModifier(modId);
                if (scale > 0) instance.addTransientModifier(new AttributeModifier(modId, m.amount() * scale, m.operation()));
            }
        }));
    }
}
