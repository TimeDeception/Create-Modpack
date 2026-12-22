package dev.codexforknowledge.mastery;

import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

/**
 * How far a player has gone in one mod, 0-100% (blueprint section 6).
 * <p>
 * <b>Regular content gives up to 80%</b> (Master: the mod counts as complete). It is a weighted mix of up to three
 * sources. A source a mod doesn't have (no knowledge entries, no tagged quests, nothing craftable) is left out and the
 * remaining weights are rescaled, so every mod can reach 80%.
 * <ul>
 *   <li>knowledge (0.5): mastery points of learned entries of that mod / all of that mod's entry points</li>
 *   <li>quests (0.3): completed quests tagged {@code codex/mod/<mod>} / all such quests (FTB Quests integration)</li>
 *   <li>crafting (0.2): distinct items of that mod the player has crafted / min(craftable items, craftingTarget)</li>
 * </ul>
 * <b>The last 20% is challenges</b>: completed quests tagged {@code codex/challenge/<mod>} / all such quests. Until a mod
 * has challenges, it stops at 80% (Grandmaster needs them).
 */
public final class Mastery {
    public static final double W_KNOWLEDGE = 0.5, W_QUESTS = 0.3, W_CRAFTING = 0.2;
    /** Percent from regular content and from challenges. */
    public static final int REGULAR = 80, CHALLENGE = 20;
    public static final String QUEST_TAG = "codex/mod/", CHALLENGE_TAG = "codex/challenge/";

    /** Supplies the completed share of quests carrying {@code tag}, or empty when none do. Registered by integrations. */
    public interface QuestSource {
        OptionalDouble share(ServerPlayer player, String tag);
    }

    private static final List<QuestSource> QUEST_SOURCES = new CopyOnWriteArrayList<>();

    /** Breakdown of one mod's mastery; each share is 0..1 or empty when that source doesn't apply. */
    public record Result(String mod, int percent, OptionalDouble knowledge, OptionalDouble quests, OptionalDouble crafting,
                         OptionalDouble challenges) {
        public Rank rank() {
            return Rank.of(percent);
        }

        public boolean hasAnySource() {
            return knowledge.isPresent() || quests.isPresent() || crafting.isPresent() || challenges.isPresent();
        }
    }

    private Mastery() {}

    public static void addQuestSource(QuestSource source) {
        QUEST_SOURCES.add(source);
    }

    public static Result of(ServerPlayer player, String mod) {
        OptionalDouble knowledge = knowledgeShare(player, mod);
        OptionalDouble quests = questShare(player, QUEST_TAG + mod);
        OptionalDouble challenges = questShare(player, CHALLENGE_TAG + mod);
        OptionalDouble crafting = craftingShare(player, mod);
        double sum = 0, weights = 0;
        if (knowledge.isPresent()) { sum += W_KNOWLEDGE * knowledge.getAsDouble(); weights += W_KNOWLEDGE; }
        if (quests.isPresent()) { sum += W_QUESTS * quests.getAsDouble(); weights += W_QUESTS; }
        if (crafting.isPresent()) { sum += W_CRAFTING * crafting.getAsDouble(); weights += W_CRAFTING; }
        double regular = weights == 0 ? 0 : sum / weights;
        double total = REGULAR * regular + CHALLENGE * challenges.orElse(0);
        int percent = (int) Math.floor(total + 1e-9);
        return new Result(mod, Math.min(100, percent), knowledge, quests, crafting, challenges);
    }

    private static OptionalDouble questShare(ServerPlayer player, String tag) {
        return QUEST_SOURCES.stream().map(s -> s.share(player, tag))
                .filter(OptionalDouble::isPresent).findFirst().orElse(OptionalDouble.empty());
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
        int target = Math.max(1, Math.min(items.size(), dev.codexforknowledge.Config.CRAFTING_TARGET.get()));
        return OptionalDouble.of(Math.min(1.0, (double) crafted / target));
    }
}
