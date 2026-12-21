package dev.codexforknowledge.integration.emi;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Drawn on top of every EMI recipe. While the recipe is locked it covers the whole recipe (ingredients,
 * arrows, buttons) with a "Locked" panel and swallows clicks; once learned it draws nothing. The lock test
 * runs every frame, so learning a Codex updates an open EMI screen immediately: no EMI reload involved.
 */
final class LockedRecipeWidget extends Widget {
    private static final int PANEL = 0xF0101018;
    private static final int BORDER = 0xFF6B4E2E;
    private static final int TITLE = 0xFFE8C46A;
    private static final int HINT = 0xFFB0B0B0;

    private static final java.util.Set<ResourceLocation> DRAWN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private final ResourceLocation recipeId;
    private final Predicate<ResourceLocation> isLocked;
    private final Bounds bounds;

    LockedRecipeWidget(ResourceLocation recipeId, Predicate<ResourceLocation> isLocked, int width, int height) {
        this.recipeId = recipeId;
        this.isLocked = isLocked;
        this.bounds = new Bounds(0, 0, width, height);
    }

    private boolean locked() {
        return isLocked.test(recipeId);
    }

    @Override
    public Bounds getBounds() {
        return bounds;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (!locked()) return;
        if (DRAWN.add(recipeId)) {
            dev.codexforknowledge.CodexForKnowledge.LOGGER.info("[spike S1] drawing lock mask over {}", recipeId);
        }
        int w = bounds.width(), h = bounds.height();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300); // above item icons, which render at higher z than plain fills
        g.fill(0, 0, w, h, PANEL);
        g.renderOutline(0, 0, w, h, BORDER);
        var font = Minecraft.getInstance().font;
        int cy = h / 2 - (h >= 28 ? 8 : 4);
        g.drawCenteredString(font, Component.translatable("codexforknowledge.emi.locked"), w / 2, cy, TITLE);
        if (h >= 28) {
            g.drawCenteredString(font, Component.translatable("codexforknowledge.emi.locked.hint"), w / 2, cy + 11, HINT);
        }
        g.pose().popPose();
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        if (!locked()) return List.of();
        return List.of(
                ClientTooltipComponent.create(Component.translatable("codexforknowledge.emi.locked").getVisualOrderText()),
                ClientTooltipComponent.create(Component.translatable("codexforknowledge.emi.locked.hint").getVisualOrderText()));
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int button) {
        return locked(); // block "fill recipe" and slot clicks while locked
    }
}
