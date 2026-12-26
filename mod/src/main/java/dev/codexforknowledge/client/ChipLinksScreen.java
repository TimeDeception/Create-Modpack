package dev.codexforknowledge.client;

import dev.codexforknowledge.item.ChipLinks;
import dev.codexforknowledge.network.GuideActionPayload;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Chip's linked machines (Network module, Milestone 17): live status from the server once a second, a Toggle or
 * Press button for levers and buttons, and Unlink.
 */
public class ChipLinksScreen extends Screen {
    private static final int W = 340, ROW = 50;
    private static List<ChipLinks.Status> latest = List.of();
    private static boolean fresh;
    private int x0, y0, h, ticks, page, perPage;

    public ChipLinksScreen() {
        super(Component.translatable("codexforknowledge.chip.links.title"));
        latest = List.of();
        request();
    }

    /** Called when the server's answer arrives. */
    public static void onStatus(List<ChipLinks.Status> links) {
        latest = List.copyOf(links);
        fresh = true;
    }

    private static void send(GuideActionPayload.Action action, int arg) {
        PacketDistributor.sendToServer(new GuideActionPayload(action, arg));
    }

    private static int limit() {
        var p = Minecraft.getInstance().player;
        return p == null ? ChipLinks.LIMIT : dev.codexforknowledge.item.Chip.find(p).map(ChipLinks::limit).orElse(ChipLinks.LIMIT);
    }

    private static void request() {
        send(GuideActionPayload.Action.LINKS_REQUEST, 0);
    }

    @Override
    protected void init() {
        perPage = Math.max(1, Math.min(ChipLinks.LIMIT_INDUSTRY, (height - 8 - 62) / ROW));
        int pages = Math.max(1, (latest.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);
        h = 34 + Math.max(1, Math.min(perPage, latest.size())) * ROW + 28;
        x0 = (width - W) / 2;
        y0 = Math.max(4, (height - h) / 2);
        int y = y0 + 34;
        for (int i = page * perPage; i < Math.min(latest.size(), (page + 1) * perPage); i++) {
            ChipLinks.Status s = latest.get(i);
            int index = i;
            if (s.control() != ChipLinks.Control.NONE) {
                String key = s.control() == ChipLinks.Control.LEVER ? "codexforknowledge.chip.links.toggle" : "codexforknowledge.chip.links.press";
                Button b = Button.builder(Component.translatable(key), x -> send(GuideActionPayload.Action.LINK_CONTROL, index))
                        .bounds(x0 + W - 124, y, 60, 18).build();
                b.active = s.reachable();
                addRenderableWidget(b);
            }
            addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.chip.links.unlink"), x -> send(GuideActionPayload.Action.LINK_REMOVE, index))
                    .bounds(x0 + W - 60, y, 52, 18).build());
            y += ROW;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> Minecraft.getInstance().setScreen(new ChipScreen()))
                .bounds(x0 + 8, y0 + h - 24, 80, 18).build());
        if (pages > 1) {
            Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); }).bounds(x0 + 120, y0 + h - 24, 20, 18).build();
            Button next = Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); }).bounds(x0 + 200, y0 + h - 24, 20, 18).build();
            prev.active = page > 0;
            next.active = page < pages - 1;
            addRenderableWidget(prev);
            addRenderableWidget(next);
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x0 + W - 88, y0 + h - 24, 80, 18).build());
    }

    @Override
    public void tick() {
        if (fresh) {
            fresh = false;
            rebuildWidgets();
        }
        if (++ticks % 20 == 0) request();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, title.copy().withStyle(ChatFormatting.GOLD), x0 + 8, y0 + 8, 0xFFFFFF);
        g.drawString(font, Component.translatable("codexforknowledge.chip.links.help", limit(), ChipLinks.RELAY_RANGE), x0 + 8, y0 + 20, 0x808080);
        if (latest.isEmpty()) {
            g.drawString(font, Component.translatable("codexforknowledge.chip.links.none"), x0 + 8, y0 + 40, 0x707070);
            return;
        }
        int pages = Math.max(1, (latest.size() + perPage - 1) / perPage);
        if (pages > 1) g.drawCenteredString(font, (page + 1) + " / " + pages, x0 + 170, y0 + h - 19, 0xB0B0B0);
        int y = y0 + 34;
        for (ChipLinks.Status s : latest.subList(page * perPage, Math.min(latest.size(), (page + 1) * perPage))) {
            g.drawString(font, s.name(), x0 + 8, y + 1, s.reachable() ? 0xFFFFFF : 0x909090);
            int ly = y + 11;
            for (Component line : s.lines()) {
                if (ly > y + ROW - 10) break;
                g.drawString(font, line, x0 + 14, ly, 0xB0B0B0);
                ly += 10;
            }
            g.fill(x0 + 6, y + ROW - 4, x0 + W - 6, y + ROW - 3, 0x40FFFFFF);
            y += ROW;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g);
        g.fill(x0, y0, x0 + W, y0 + h, 0xE0101418);
        g.renderOutline(x0, y0, W, h, 0xFFB08A3E);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
