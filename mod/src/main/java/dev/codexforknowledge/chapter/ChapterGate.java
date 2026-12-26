package dev.codexforknowledge.chapter;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.Chip;
import dev.codexforknowledge.knowledge.Stages;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Opens Chapter Two for a player who completes the Chip (Chapter One's end): grants the AStages stage
 * {@code codex.chapter.2}, which lifts the chapter-wide mod locks for that player only. What each Chapter Two mod's
 * machines need is then up to its Rare Codices. Players who completed the Chip before this existed get it on login.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class ChapterGate {
    public static final int CHAPTER_TWO = 2;

    private ChapterGate() {}

    private static boolean astages() {
        return ModList.get().isLoaded("astages");
    }

    /** Whether the player may use chapter {@code n}'s mods (stage granted or the server is already there). */
    public static boolean isOpen(ServerPlayer player, int n) {
        if (dev.codexforknowledge.Config.CURRENT_CHAPTER.get() >= n) return true;
        return astages() && dev.codexforknowledge.integration.astages.AStagesCompat.hasStage(player, Stages.forChapter(n));
    }

    /** Grants chapter {@code n}'s stage. Returns true when it was newly granted. */
    public static boolean open(ServerPlayer player, int n) {
        if (!astages()) return false;
        return dev.codexforknowledge.integration.astages.AStagesCompat.grantStage(player, Stages.forChapter(n));
    }

    static boolean chipDone(ServerPlayer player) {
        var holder = player.server.getAdvancements().get(Chip.COMPLETE_ADVANCEMENT);
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    /** Progress, not Earn: NeoForge only posts the earn event for advancements with a display, and the Chip's is hidden. */
    @SubscribeEvent
    static void onAdvancement(AdvancementEvent.AdvancementProgressEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getProgressType() != AdvancementEvent.AdvancementProgressEvent.ProgressType.GRANT) return;
        if (!event.getAdvancement().id().equals(Chip.COMPLETE_ADVANCEMENT) || !event.getAdvancementProgress().isDone()) return;
        if (open(player, CHAPTER_TWO)) announce(player);
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && chipDone(player)) open(player, CHAPTER_TWO);
    }

    static void announce(ServerPlayer player) {
        // the Chip's "Chapter One Complete" title is on screen; its subtitle already names Chapter Two
        player.sendSystemMessage(Component.translatable("codexforknowledge.chapter_two.chat").withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.5f, 1.2f);
    }
}
