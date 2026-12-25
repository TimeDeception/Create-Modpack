package dev.codexforknowledge.integration.emi;

import dev.codexforknowledge.knowledge.LockRules;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;

/**
 * Drawn on top of every EMI recipe. While the recipe is locked it covers the whole recipe with a panel naming the
 * reason (the knowledge entry and its tier, or the chapter) and swallows clicks; otherwise it draws nothing.
 * The lock is looked up every frame, so learning updates an open EMI screen at once.
 */
final class LockedRecipeWidget extends Widget {
    private static final int PANEL = 0xF0101018;
    private static final int BORDER = 0xFF6B4E2E;
    private static final int TITLE = 0xFFE8C46A;

    private final Supplier<Optional<LockRules.Lock>> lock;
    private final Bounds bounds;

    LockedRecipeWidget(Supplier<Optional<LockRules.Lock>> lock, int width, int height) {
        this.lock = lock;
        this.bounds = new Bounds(0, 0, width, height);
    }

    @Override
    public Bounds getBounds() {
        return bounds;
    }

    private static Component reason(LockRules.Lock lock) {
        return switch (lock) {
            case LockRules.EntryLock e -> Component.translatable("codexforknowledge.emi.locked.entry",
                    e.entry().tier().displayName(), e.title());
            case LockRules.ChapterLock c -> c.title();
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        var current = lock.get();
        if (current.isEmpty()) return;
        int w = bounds.width(), h = bounds.height();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300); // above item icons
        if (dev.codexforknowledge.client.GemClientEffects.has(dev.codexforknowledge.item.Gem.INSIGHT)) {
            // Insight gem: a slim banner; the ingredients stay visible (still not craftable).
            g.fill(0, 0, w, 10, PANEL);
            g.renderOutline(0, 0, w, 10, BORDER);
            var f = Minecraft.getInstance().font;
            g.drawString(f, Component.translatable("codexforknowledge.emi.locked").append(" · ").append(reason(current.get())), 2, 1, TITLE, false);
            g.pose().popPose();
            return;
        }
        g.fill(0, 0, w, h, PANEL);
        g.renderOutline(0, 0, w, h, BORDER);
        var font = Minecraft.getInstance().font;
        int cy = h / 2 - (h >= 28 ? 8 : 4);
        g.drawCenteredString(font, Component.translatable("codexforknowledge.emi.locked"), w / 2, cy, TITLE);
        if (h >= 28) {
            Component why = reason(current.get());
            var lines = font.split(why, Math.max(20, w - 6));
            if (!lines.isEmpty()) g.drawCenteredString(font, lines.get(0), w / 2, cy + 11, 0xFFB0B0B0);
        }
        g.pose().popPose();
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        return lock.get().map(l -> List.of(
                ClientTooltipComponent.create(Component.translatable("codexforknowledge.emi.locked").getVisualOrderText()),
                ClientTooltipComponent.create(reason(l).getVisualOrderText()))).orElse(List.of());
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        return lock.get().isPresent(); // block "fill recipe" and slot clicks while locked
    }
}
