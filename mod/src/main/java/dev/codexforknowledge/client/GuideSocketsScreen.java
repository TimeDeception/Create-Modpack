package dev.codexforknowledge.client;

import dev.codexforknowledge.item.Gem;
import dev.codexforknowledge.item.GemItem;
import dev.codexforknowledge.item.GuideTiers;
import dev.codexforknowledge.item.Sockets;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.network.GuideActionPayload;
import dev.codexforknowledge.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Codex Guide's sockets (sneak + right-click the guide). One row per socket: the gem and its perk, with a Remove
 * button. Socket takes the gem in your off hand. Gem actions (pocket crafting, pathfinding) appear when socketed.
 */
public class GuideSocketsScreen extends Screen {
    private static final int W = 300, ROW = 22;
    private Object snapshot;
    private int x0, y0, h;

    public GuideSocketsScreen() {
        super(Component.translatable("codexforknowledge.guide.sockets.title"));
    }

    private static List<Gem> gems() {
        var p = Minecraft.getInstance().player;
        return p == null ? List.of() : Sockets.guide(p).map(Sockets::gems).orElse(List.of());
    }

    private static Tier tier() {
        var p = Minecraft.getInstance().player;
        return p == null ? Tier.COMMON : GuideTiers.tier(p);
    }

    private static int sockets() {
        var p = Minecraft.getInstance().player;
        return p == null ? 1 : Sockets.capacity(p);
    }

    private static void send(GuideActionPayload.Action action, int arg) {
        PacketDistributor.sendToServer(new GuideActionPayload(action, arg));
    }

    @Override
    protected void init() {
        var player = Minecraft.getInstance().player;
        List<Gem> gems = gems();
        int sockets = sockets();
        snapshot = List.of(gems, sockets, player.getOffhandItem().getItem());
        h = 56 + Math.max(sockets, gems.size()) * ROW + 28;
        x0 = (width - W) / 2;
        y0 = (height - h) / 2;
        int y = y0 + 40;
        for (int i = 0; i < Math.max(sockets, gems.size()); i++) {
            if (i < gems.size()) {
                int index = i;
                addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.guide.sockets.remove"), b -> send(GuideActionPayload.Action.UNSOCKET, index))
                        .bounds(x0 + W - 66, y, 58, 18).build());
            }
            y += ROW;
        }
        int bx = x0 + 8;
        Button socket = Button.builder(Component.translatable("codexforknowledge.guide.sockets.socket"), b -> send(GuideActionPayload.Action.SOCKET, 0))
                .bounds(bx, y + 4, 92, 18).tooltip(Tooltip.create(Component.translatable("codexforknowledge.guide.sockets.socket_tip"))).build();
        socket.active = player.getOffhandItem().getItem() instanceof GemItem && gems.size() < sockets;
        addRenderableWidget(socket);
        bx += 96;
        if (gems.contains(Gem.CRAFTING)) {
            addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.guide.sockets.craft"), b -> send(GuideActionPayload.Action.POCKET_CRAFT, 0))
                    .bounds(bx, y + 4, 92, 18).build());
            bx += 96;
        }
        if (gems.contains(Gem.PATHFINDER)) {
            addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.guide.sockets.pathfind"), b -> {
                send(GuideActionPayload.Action.PATHFIND, 0);
                onClose();
            }).bounds(bx, y + 4, 92, 18).build());
        }
    }

    @Override
    public void tick() {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        if (!List.of(gems(), sockets(), player.getOffhandItem().getItem()).equals(snapshot)) rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick); // background panel, then buttons
        Tier tier = tier();
        int sockets = sockets();
        List<Gem> gems = gems();
        g.drawString(font, title.copy().withStyle(ChatFormatting.GOLD), x0 + 8, y0 + 8, 0xFFFFFF);
        g.drawString(font, Component.translatable("codexforknowledge.guide.sockets.summary", tier.displayName(), gems.size(), sockets), x0 + 8, y0 + 22, 0xB0B0B0);
        int y = y0 + 40;
        for (int i = 0; i < Math.max(sockets, gems.size()); i++) {
            if (i < gems.size()) {
                Gem gem = gems.get(i);
                g.renderItem(new ItemStack(ModItems.GEMS.get(gem).get()), x0 + 8, y);
                g.drawString(font, gem.displayName(), x0 + 30, y + 1, 0xFFFFFF);
                var line = font.split(gem.description(), W - 110);
                if (!line.isEmpty()) g.drawString(font, line.get(0), x0 + 30, y + 11, 0x909090);
                if (i >= sockets) g.drawString(font, Component.translatable("codexforknowledge.guide.sockets.asleep"), x0 + W - 130, y + 5, 0xFF8080);
            } else {
                g.renderOutline(x0 + 8, y, 16, 16, 0xFF505050);
                g.drawString(font, Component.translatable("codexforknowledge.guide.sockets.empty"), x0 + 30, y + 5, 0x707070);
            }
            y += ROW;
        }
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
