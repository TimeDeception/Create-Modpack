package dev.codexforknowledge.integration.ftbquests;

import dev.architectury.event.EventResult;
import dev.codexforknowledge.CodexForKnowledge;
import dev.ftb.mods.ftbquests.events.CustomTaskEvent;
import dev.ftb.mods.ftbquests.quest.task.CustomTask;
import net.minecraft.world.item.Items;

/**
 * Loaded only when FTB Quests is present (see CodexForKnowledge constructor), so its classes are never
 * touched otherwise.
 *
 * How it hooks in: in the quest editor, add a task of type "Custom" and give it a tag. FTB Quests fires
 * {@link CustomTaskEvent} for every custom task when the quest file loads; we claim tasks by tag and give
 * them a checker. Milestone 6 adds the mastery tags; this is spike S3.
 */
public final class FtbQuestsCompat {
    /** Spike S3: completes while the player carries a diamond. */
    public static final String TAG_SPIKE_DIAMOND = "codex_spike_diamond";

    private FtbQuestsCompat() {}

    public static void init() {
        CustomTaskEvent.EVENT.register(event -> {
            CustomTask task = event.getTask();
            if (task.hasTag(TAG_SPIKE_DIAMOND)) {
                task.setMaxProgress(1);
                task.setCheckTimer(20); // FTB Quests runs the checker every 20 ticks (1 s) per online player
                task.setCheck((data, player) -> {
                    if (data.getProgress() < 1 && player.getInventory().contains(Items.DIAMOND.getDefaultInstance())) {
                        data.setProgress(1);
                    }
                });
                CodexForKnowledge.LOGGER.info("[spike S3] claimed custom task {} (tag {})", task, TAG_SPIKE_DIAMOND);
            }
            return EventResult.pass();
        });
        CodexForKnowledge.LOGGER.info("FTB Quests integration enabled");
    }
}
