package dev.codexforknowledge.tiers;

import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Tier;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.player.Player;

/**
 * The world-tier link (Milestone 8). Apotheosis world tiers, as levels 0-4: Haven, Frontier, Ascent, Summit,
 * Pinnacle. Without Apotheosis everyone is at Haven (0). The tier scales skill XP and caps which Codex tier can drop.
 */
public final class WorldTiers {
    public static final List<String> NAMES = List.of("haven", "frontier", "ascent", "summit", "pinnacle");
    private static volatile ToIntFunction<Player> provider = p -> 0;

    private WorldTiers() {}

    /** Set by the Apotheosis integration (and by game tests). */
    public static void setProvider(ToIntFunction<Player> p) {
        provider = p;
    }

    public static ToIntFunction<Player> provider() {
        return provider;
    }

    public static int level(Player player) {
        return Math.max(0, Math.min(NAMES.size() - 1, provider.applyAsInt(player)));
    }

    /** Skill XP multiplier at a world-tier level (config: worldTierXpMultipliers). */
    public static double xpMultiplier(int level) {
        List<? extends Double> list = Config.WORLD_TIER_XP.get();
        if (list.isEmpty()) return 1.0;
        return list.get(Math.max(0, Math.min(list.size() - 1, level)));
    }

    public static double xpMultiplier(Player player) {
        return xpMultiplier(level(player));
    }

    /** The highest Codex tier that drops as loot at this world tier: Haven Uncommon ... Summit and Pinnacle Mythic. */
    public static Tier maxCodexTier(int level) {
        return switch (Math.max(0, level)) {
            case 0 -> Tier.UNCOMMON;
            case 1 -> Tier.RARE;
            case 2 -> Tier.EPIC;
            default -> Tier.MYTHIC; // Sudo (Chapter Five) never drops
        };
    }

    /** "frontier" -> 1; unknown -> -1. */
    public static int byName(String name) {
        return NAMES.indexOf(name);
    }
}
