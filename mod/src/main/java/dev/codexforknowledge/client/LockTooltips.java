package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.LockRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** "Locked: Uncommon, Kinetics Basics" on locked items: works everywhere, including EMI's item list and search. */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class LockTooltips {
    private LockTooltips() {}

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        if (event.getEntity() == null) return;
        ClientLocks.item(event.getItemStack().getItem()).ifPresent(lock -> {
            switch (lock) {
                case LockRules.EntryLock e -> {
                    event.getToolTip().add(Component.translatable("codexforknowledge.lock.entry",
                            e.entry().tier().displayName(), e.title()).withStyle(ChatFormatting.RED));
                    event.getToolTip().add(Component.translatable(e.entry().taughtBy().isEmpty()
                            ? "codexforknowledge.lock.hint.codex" : "codexforknowledge.lock.hint.guide").withStyle(ChatFormatting.GRAY));
                    var world = ClientLocks.lockWorld();
                    var mc = net.minecraft.client.Minecraft.getInstance();
                    if (world != null && mc.player != null && world.researchPools().containsKey(e.entryId())) {
                        var studied = dev.codexforknowledge.research.Research.of(mc.player).studied();
                        event.getToolTip().add(Component.translatable("codexforknowledge.lock.hint.research",
                                dev.codexforknowledge.research.Research.progress(world, e.entryId(), studied),
                                dev.codexforknowledge.research.Research.required(world, e.entryId())).withStyle(ChatFormatting.DARK_PURPLE));
                    }
                }
                case LockRules.ChapterLock c -> {
                    event.getToolTip().add(c.title().copy().withStyle(ChatFormatting.DARK_RED));
                    if (c.chapter().number() == 2) {
                        event.getToolTip().add(Component.translatable("codexforknowledge.lock.chapter.how").withStyle(ChatFormatting.GRAY));
                    }
                }
            }
        });
    }
}
