package dev.codexforknowledge.mastery;

import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

/**
 * How far a player has gone in one mod, 0-100% (blueprint section 6). A weighted mix of up to three sources; a source a
 * mod doesn't have (no knowledge entries, no tagged quests, nothing craftable) is left out and the remaining weights
 * are rescaled, so every mod can reach 100%.
 * <ul>
 *   <li>knowledge (0.5): mastery points of learned entries of that mod / all of that mod's entry points</li>
 *   <li>quests (0.3): completed quests tagged {@code codex/mod/<mod>} / all such quests (FTB Quests integration)</li>
 *   <li>crafting (0.2): distinct craftable items of that mod the player has crafted / all craftable items of the mod</li>
 * </ul>
 */
public final class Mastery {
    public static final double W_KNOWLEDGE = 0.5, W_QUESTS = 0.3, W_CRAFTING = 0.2;

    /** Supplies the quest share for a mod, or empty when the mod has no tagged quests. Registered by integrations. */
    public interface QuestSource {
        OptionalDouble share(ServerPlayer player, String mod);
    }

    private static final List<QuestSource> QUEST_SOURCES = new CopyOnWriteArrayList<>();

    /** Breakdown of one mod's mastery; each share is 0..1 or empty when that source doesn't apply. */
    public record Result(String mod, int percent, OptionalDouble knowledge, OptionalDouble quests, OptionalDouble crafting) {
        public Rank rank() {
            return Rank.of(percent);
        }

        public boolean hasAnySource() {
            return knowledge.isPresent() || quests.isPresent() || crafting.isPresent();
        }
    }

    private Mastery() {}

    public static void addQuestSource(QuestSource source) {
        QUEST_SOURCES.add(source);
    }

    public static Result of(ServerPlayer player, String mod) {
        OptionalDouble knowledge = knowledgeShare(player, mod);
        OptionalDouble quests = QUEST_SOURCES.stream().map(s -> s.share(player, mod))
                .filter(OptionalDouble::isPresent).findFirst().orElse(OptionalDouble.empty());
        OptionalDouble crafting = craftingShare(player, mod);
        double sum = 0, weights = 0;
        if (knowledge.isPresent()) { sum += W_KNOWLEDGE * knowledge.getAsDouble(); weights += W_KNOWLEDGE; }
        if (quests.isPresent()) { sum += W_QUESTS * quests.getAsDouble(); weights += W_QUESTS; }
        if (crafting.isPresent()) { sum += W_CRAFTING * crafting.getAsDouble(); weights += W_CRAFTING; }
        int percent = weights == 0 ? 0 : (int) Math.floor(100 * sum / weights + 1e-9);
        return new Result(mod, Math.min(100, percent), knowledge, quests, crafting);
    }

    static OptionalDouble knowledgeShare(ServerPlayer player, String mod) {
        int total = 0, learned = 0;
        var known = Knowledge.of(player);
        for (var e : KnowledgeEntries.all(player.server.registryAccess()).entrySet()) {
            if (!e.getValue().mod().equals(mod)) continue;
            int points = Math.max(0, e.getValue().mastery());
            total += points;
            if (known.has(e.getKey())) learned += points;
        }
        return total == 0 ? OptionalDouble.empty() : OptionalDouble.of((double) learned / total);
    }

    static OptionalDouble craftingShare(ServerPlayer player, String mod) {
        var items = CraftableItems.of(player.server, mod);
        if (items.isEmpty()) return OptionalDouble.empty();
        var stats = player.getStats();
        long crafted = items.stream().filter(item -> stats.getValue(Stats.ITEM_CRAFTED.get(item)) > 0).count();
        return OptionalDouble.of((double) crafted / items.size());
    }
}
