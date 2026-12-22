package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;

/**
 * A small padlock on every locked item, wherever items are drawn in a GUI: EMI's item list and recipes, inventories,
 * chests. Same rules as everything else ({@link ClientLocks}), so it disappears the moment a Codex is read.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class LockBadge {
    private static final ResourceLocation LOCK = CodexForKnowledge.id("textures/gui/lock.png");
    private static final int W = 7, H = 8;

    private LockBadge() {}

    private static final IItemDecorator DECORATOR = (graphics, font, stack, x, y) -> {
        if (stack.isEmpty() || ClientLocks.item(stack.getItem()).isEmpty()) return false;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200); // above the item and its count
        graphics.blit(LOCK, x, y, 0, 0, W, H, W, H);
        graphics.pose().popPose();
        return false;
    };

    @SubscribeEvent
    static void register(RegisterItemDecorationsEvent event) {
        BuiltInRegistries.ITEM.forEach(item -> event.register(item, DECORATOR));
    }
}
