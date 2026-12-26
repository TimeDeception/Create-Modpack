package dev.codexforknowledge.loot;

import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModRegistries;
import dev.codexforknowledge.tiers.WorldTiers;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * Which Codex a loot roll gives (Milestone 9). Tier odds: Uncommon 60, Rare 25, Epic 10, Mythic 5, capped by the
 * player's world tier ({@link WorldTiers#maxCodexTier}). Within a tier: entries the player doesn't know yet first.
 * Never Common entries, test entries, or entries of mods in a chapter that isn't released yet.
 */
public final class CodexLoot {
    private static final Map<Tier, Integer> WEIGHTS = Map.of(Tier.UNCOMMON, 60, Tier.RARE, 25, Tier.EPIC, 10, Tier.MYTHIC, 5);

    private CodexLoot() {}

    /** Mods of chapters after the current one: their entries never drop. */
    static Set<String> lockedMods(RegistryAccess access) {
        return lockedMods(access, null);
    }

    /** As above, but chapters the player has opened (Chapter Two through the Chip) drop too. */
    public static Set<String> lockedMods(RegistryAccess access, Player player) {
        int current = Config.CURRENT_CHAPTER.get();
        return access.registry(ModRegistries.CHAPTER).map(r -> r.stream().filter(c -> c.number() > current)
                .filter(c -> !(player instanceof net.minecraft.server.level.ServerPlayer sp && dev.codexforknowledge.chapter.ChapterGate.isOpen(sp, c.number())))
                .flatMap(c -> c.mods().stream()).collect(Collectors.toSet())).orElse(Set.of());
    }

    public static Optional<ResourceLocation> pick(RegistryAccess access, Player player, int worldTier, RandomSource random) {
        Tier cap = WorldTiers.maxCodexTier(worldTier);
        Set<String> locked = lockedMods(access, player);
        Map<ResourceLocation, KnowledgeEntry> all = KnowledgeEntries.all(access);
        List<Tier> tiers = new ArrayList<>();
        int total = 0;
        for (var e : WEIGHTS.entrySet()) {
            if (e.getKey().ordinal() <= cap.ordinal()) {
                tiers.add(e.getKey());
                total += e.getValue();
            }
        }
        tiers.sort(java.util.Comparator.naturalOrder());
        // Roll a tier; if it has no droppable entry, fall back to the tiers below it.
        int roll = random.nextInt(Math.max(1, total));
        Tier chosen = tiers.get(0);
        for (Tier t : tiers) {
            roll -= WEIGHTS.get(t);
            if (roll < 0) {
                chosen = t;
                break;
            }
        }
        for (int t = chosen.ordinal(); t >= Tier.UNCOMMON.ordinal(); t--) {
            Tier tier = Tier.values()[t];
            List<ResourceLocation> candidates = all.entrySet().stream()
                    .filter(e -> e.getValue().tier() == tier && !locked.contains(e.getValue().mod()) && !e.getKey().getPath().startsWith("test/"))
                    .map(Map.Entry::getKey).sorted().toList();
            if (candidates.isEmpty()) continue;
            List<ResourceLocation> unknown = player == null ? candidates
                    : candidates.stream().filter(id -> !Knowledge.has(player, id)).toList();
            List<ResourceLocation> pool = unknown.isEmpty() ? candidates : unknown;
            return Optional.of(pool.get(random.nextInt(pool.size())));
        }
        return Optional.empty();
    }

}
