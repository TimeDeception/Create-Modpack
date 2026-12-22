package dev.codexforknowledge.rewards;

import dev.codexforknowledge.item.CodexItem;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModItems;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Rewards shared by quests and the "What's that Recipe?" bonus chapter. Server-side. */
public final class CodexRewards {
    private CodexRewards() {}

    /**
     * A Codex book for a random entry of this tier that the player hasn't learned. Entries whose prerequisites the
     * player already has come first, so the book is readable now. If the player knows every entry of the tier, they
     * get a skill point instead (so a roll is never wasted).
     * @return the entry chosen, if any
     */
    public static Optional<ResourceLocation> randomBook(ServerPlayer player, Tier tier) {
        var known = Knowledge.of(player);
        List<ResourceLocation> candidates = KnowledgeEntries.all(player.server.registryAccess()).entrySet().stream()
                .filter(e -> e.getValue().tier() == tier && !known.has(e.getKey()) && !e.getKey().getPath().startsWith("class/")) // Class Codices are their own track
                .sorted(Comparator.comparing((java.util.Map.Entry<ResourceLocation, ?> e) -> e.getKey().toString()))
                .map(java.util.Map.Entry::getKey).toList();
        if (candidates.isEmpty()) {
            addSkillPoints(player, 1);
            return Optional.empty();
        }
        var all = KnowledgeEntries.all(player.server.registryAccess());
        List<ResourceLocation> readable = candidates.stream()
                .filter(id -> all.get(id).requires().stream().allMatch(known::has)).toList();
        var pool = readable.isEmpty() ? candidates : readable;
        ResourceLocation pick = pool.get(player.getRandom().nextInt(pool.size()));
        var book = CodexItem.withContents(ModItems.CODEX.get(), List.of(pick));
        if (!player.getInventory().add(book)) player.drop(book, false);
        player.sendSystemMessage(Component.translatable("codexforknowledge.reward.book", all.get(pick).displayName(pick)));
        return Optional.of(pick);
    }

    /** Whether {@link #randomBook} would give a book (not the skill-point fallback). */
    public static boolean hasUnknown(ServerPlayer player, Tier tier) {
        var known = Knowledge.of(player);
        return KnowledgeEntries.all(player.server.registryAccess()).entrySet().stream()
                .anyMatch(e -> e.getValue().tier() == tier && !known.has(e.getKey()) && !e.getKey().getPath().startsWith("class/"));
    }

    public static int addSkillPoints(ServerPlayer player, int amount) {
        int total = player.getData(ModAttachments.SKILL_POINTS) + amount;
        player.setData(ModAttachments.SKILL_POINTS, total);
        player.sendSystemMessage(Component.translatable("codexforknowledge.reward.skill_points", amount, total)
                .withStyle(ChatFormatting.AQUA));
        return total;
    }
}
