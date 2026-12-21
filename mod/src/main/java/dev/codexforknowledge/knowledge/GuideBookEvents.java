package dev.codexforknowledge.knowledge;

import dev.codexforknowledge.CodexForKnowledge;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Opening a mod's own guide book (any item listed in an entry's {@code taught_by}) teaches those entries. The event
 * is not cancelled, so the guide still opens normally. See docs/GUIDES.md.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class GuideBookEvents {
    private GuideBookEvents() {}

    @SubscribeEvent
    static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var stack = event.getItemStack();
        var ids = KnowledgeEntries.taughtBy(player.registryAccess(), stack);
        if (ids.isEmpty()) return;
        var result = Knowledge.teach(player, ids);
        TeachFeedback.send(player, stack.getHoverName(), result, true);
    }
}
