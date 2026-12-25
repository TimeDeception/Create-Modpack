package dev.codexforknowledge.client;

import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.Affinity;
import dev.codexforknowledge.skills.AffinityEffects;
import dev.codexforknowledge.skills.Levels;
import dev.codexforknowledge.skills.PlayerAffinities;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** Affinities (from the skills screen): tech and element levels with XP bars; hover a row for what it gives. */
public class AffinitiesScreen extends Screen {
    private static final int W = 320, ROW = 20;
    private final Screen parent;
    private int x0, y0, h;

    public AffinitiesScreen(Screen parent) {
        super(Component.translatable("codexforknowledge.affinities.title"));
        this.parent = parent;
    }

    private static PlayerAffinities data() {
        return Minecraft.getInstance().player.getData(ModAttachments.AFFINITIES);
    }

    @Override
    protected void init() {
        h = 52 + Affinity.values().length * ROW + 16;
        x0 = (width - W) / 2;
        y0 = (height - h) / 2;
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> minecraft.setScreen(parent))
                .bounds(x0 + W - 58, y0 + 6, 50, 16).build());
    }

    private MutableComponent tooltip(Affinity a, int level) {
        MutableComponent t = a.displayName().copy().withStyle(ChatFormatting.BOLD);
        t.append("\n").append(a.description().copy().withStyle(ChatFormatting.GRAY));
        for (var stat : AffinityEffects.STATS.getOrDefault(a, java.util.List.of())) {
            var attr = BuiltInRegistries.ATTRIBUTE.get(stat.attribute());
            if (attr == null) continue;
            double v = stat.perLevel() * Math.max(1, level);
            boolean pct = stat.op() != AttributeModifier.Operation.ADD_VALUE;
            String amount = pct ? String.format(Locale.ROOT, "%+.1f%%", v * 100) : String.format(Locale.ROOT, "%+.2f", v);
            t.append("\n").append(Component.literal(amount + " ").withStyle(ChatFormatting.BLUE))
                    .append(Component.translatable(attr.getDescriptionId()).withStyle(ChatFormatting.BLUE));
        }
        String kind = a.kind() == Affinity.Kind.TECH ? "tech" : "element";
        t.append("\n").append(Component.translatable("codexforknowledge.affinities.milestones." + kind).withStyle(ChatFormatting.DARK_GRAY));
        return t;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        PlayerAffinities d = data();
        g.drawString(font, title.copy().withStyle(ChatFormatting.GOLD), x0 + 8, y0 + 10, 0xFFFFFF);
        g.drawString(font, Component.translatable("codexforknowledge.affinities.hint"), x0 + 8, y0 + 26, 0x909090);
        int y = y0 + 44;
        Affinity hovered = null;
        for (Affinity a : Affinity.values()) {
            if (a == Affinity.FIRE) {
                y += 4;
                g.hLine(x0 + 8, x0 + W - 8, y - 3, 0xFF404040);
            }
            int level = d.level(a);
            long xp = d.xp(a), lo = Levels.totalFor(level), hi = Levels.totalFor(Math.min(Levels.MAX_LEVEL, level + 1));
            float frac = level >= Levels.MAX_LEVEL || hi <= lo ? 1f : (float) (xp - lo) / (hi - lo);
            g.drawString(font, a.displayName(), x0 + 8, y + 4, 0xFFFFFF);
            g.drawString(font, Component.translatable("codexforknowledge.affinities.level", level), x0 + 90, y + 4, 0xD0D0D0);
            int bx = x0 + 150, bw = W - 158;
            g.fill(bx, y + 5, bx + bw, y + 11, 0xFF202020);
            g.fill(bx, y + 5, bx + (int) (bw * frac), y + 11, 0xFF000000 | (a.color().getColor() == null ? 0xFFFFFF : a.color().getColor()));
            if (mouseX >= x0 + 8 && mouseX < x0 + W - 8 && mouseY >= y && mouseY < y + ROW) hovered = a;
            y += ROW;
        }
        if (hovered != null) g.renderTooltip(font, font.split(tooltip(hovered, d.level(hovered)), 220), mouseX, mouseY);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g);
        g.fill(x0, y0, x0 + W, y0 + h, 0xE0101418);
        g.renderOutline(x0, y0, W, h, 0xFF6B4E2E);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
