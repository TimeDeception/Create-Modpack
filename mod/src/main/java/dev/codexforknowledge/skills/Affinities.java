package dev.codexforknowledge.skills;

import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Affinity XP, levels and their one-time rewards (a tree point every 5 levels, insight at 10, free Codex at 20, aura at 25). */
public final class Affinities {
    private Affinities() {}

    public static PlayerAffinities of(Player player) {
        return player.getData(ModAttachments.AFFINITIES);
    }

    public static int level(Player player, Affinity a) {
        return of(player).level(a);
    }

    /** Adds XP (scaled by the world tier, like skills). Returns the XP actually added. */
    public static long addXp(ServerPlayer player, Affinity a, double base) {
        if (base <= 0 || player instanceof FakePlayer) return 0;
        PlayerAffinities d = of(player);
        long cap = Levels.totalFor(Levels.MAX_LEVEL);
        if (d.xp(a) >= cap) return 0;
        long gained = Math.max(1, Math.round(base * dev.codexforknowledge.tiers.WorldTiers.xpMultiplier(player)));
        int before = d.level(a);
        d = d.withXp(a, Math.min(cap, d.xp(a) + gained));
        player.setData(ModAttachments.AFFINITIES, d);
        int after = d.level(a);
        if (after > before) {
            player.displayClientMessage(Component.translatable("codexforknowledge.affinity.level_up", a.displayName(), after)
                    .withStyle(ChatFormatting.GRAY), true);
            checkRewards(player, a);
            AffinityEffects.apply(player);
        }
        return gained;
    }

    /** Every this many levels of any affinity give one passive-tree point (Milestone 15). */
    public static final int POINT_EVERY = 5;

    /** One-time rewards for crossing a level. Safe to call any time (login re-checks). */
    public static void checkRewards(ServerPlayer player, Affinity a) {
        int level = level(player, a);
        for (int at = POINT_EVERY; at <= level; at += POINT_EVERY) {
            String k = a.getSerializedName() + "/point/" + at;
            if (of(player).rewarded().contains(k)) continue;
            player.setData(ModAttachments.AFFINITIES, of(player).withReward(k));
            Skills.addPoints(player, 1);
            player.sendSystemMessage(Component.translatable("codexforknowledge.affinity.point", a.displayName(), at)
                    .withStyle(ChatFormatting.GREEN));
        }
        if (a.kind() == Affinity.Kind.TECH) {
            reward(player, a, Affinity.INSIGHT_LEVEL, level, "insight");
            if (level >= Affinity.FREE_CODEX_LEVEL && !of(player).rewarded().contains(key(a, Affinity.FREE_CODEX_LEVEL))) {
                player.setData(ModAttachments.AFFINITIES, of(player).withReward(key(a, Affinity.FREE_CODEX_LEVEL)));
                a.freeCodex().filter(id -> KnowledgeEntries.all(player.registryAccess()).containsKey(id)).ifPresent(id -> {
                    if (Knowledge.learn(player, id)) {
                        var entry = KnowledgeEntries.all(player.registryAccess()).get(id);
                        player.sendSystemMessage(Component.translatable("codexforknowledge.affinity.free_codex", a.displayName(),
                                entry.displayName(id)).withStyle(ChatFormatting.GREEN));
                    }
                });
            }
        } else {
            reward(player, a, Affinity.RESIST_LEVEL, level, "resist");
            reward(player, a, Affinity.AURA_LEVEL, level, "aura");
        }
    }

    private static void reward(ServerPlayer player, Affinity a, int at, int level, String what) {
        if (level < at || of(player).rewarded().contains(key(a, at))) return;
        player.setData(ModAttachments.AFFINITIES, of(player).withReward(key(a, at)));
        player.sendSystemMessage(Component.translatable("codexforknowledge.affinity.reward." + what, a.displayName())
                .withStyle(ChatFormatting.GREEN));
    }

    private static String key(Affinity a, int level) {
        return a.getSerializedName() + "/" + level;
    }
}
