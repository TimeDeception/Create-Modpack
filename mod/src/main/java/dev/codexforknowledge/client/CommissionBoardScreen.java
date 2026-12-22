package dev.codexforknowledge.client;

import dev.codexforknowledge.economy.Bank;
import dev.codexforknowledge.economy.Commerce;
import dev.codexforknowledge.economy.Commission;
import dev.codexforknowledge.economy.ShopOffer;
import dev.codexforknowledge.network.CommerceActionPayload;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Commission Board: today's commissions (deliver) and the shop (buy), with your balance and company. */
public class CommissionBoardScreen extends Screen {
    private static final int W = 360, H = 222, ROW = 30;
    private static boolean shopTab = false;
    private int x0, y0;

    public CommissionBoardScreen() {
        super(Component.translatable("block.codexforknowledge.commission_board"));
    }

    void refresh() {
        rebuildWidgets();
    }

    private Minecraft mc() {
        return Minecraft.getInstance();
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.board.commissions"), b -> {
            shopTab = false;
            rebuildWidgets();
        }).bounds(x0 + 8, y0 + 24, 90, 16).build()).active = shopTab;
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.board.shop"), b -> {
            shopTab = true;
            rebuildWidgets();
        }).bounds(x0 + 102, y0 + 24, 90, 16).build()).active = !shopTab;
        var level = mc().level;
        if (level == null) return;
        int y = y0 + 48;
        if (!shopTab) {
            long day = Commerce.day(level);
            var done = mc().player.getData(ModAttachments.COMMERCE).on(day).doneToday();
            var registry = level.registryAccess().registry(ModRegistries.COMMISSION);
            for (ResourceLocation id : Commerce.today(level.registryAccess(), day)) {
                Commission c = registry.map(r -> r.get(id)).orElse(null);
                if (c == null) continue;
                var item = BuiltInRegistries.ITEM.get(c.item());
                boolean isDone = done.contains(id);
                boolean has = mc().player.getInventory().countItem(item) >= c.count();
                Button b = Button.builder(Component.translatable(isDone ? "codexforknowledge.board.delivered" : "codexforknowledge.board.deliver"),
                                btn -> PacketDistributor.sendToServer(new CommerceActionPayload(CommerceActionPayload.Action.DELIVER, id.toString())))
                        .bounds(x0 + W - 88, y + 4, 80, 18).build();
                b.active = !isDone && has;
                addRenderableWidget(b);
                y += ROW;
            }
        } else {
            for (var e : offers()) {
                ResourceLocation id = e.getKey();
                ShopOffer o = e.getValue();
                addRenderableWidget(Button.builder(Component.literal(Bank.format(o.price())),
                                btn -> PacketDistributor.sendToServer(new CommerceActionPayload(CommerceActionPayload.Action.BUY, id.toString())))
                        .bounds(x0 + W - 128, y, 120, 18).tooltip(Tooltip.create(Component.translatable("codexforknowledge.board.buy"))).build())
                        .active = ClientCommerce.state().balance() >= o.price();
                y += 22;
                if (y > y0 + H - 40) break;
            }
        }
    }

    private List<Map.Entry<ResourceLocation, ShopOffer>> offers() {
        List<Map.Entry<ResourceLocation, ShopOffer>> out = new ArrayList<>();
        var level = mc().level;
        if (level == null) return out;
        level.registryAccess().registry(ModRegistries.SHOP_OFFER).ifPresent(r -> r.entrySet().forEach(e -> out.add(Map.entry(e.getKey().location(), e.getValue()))));
        out.sort(Comparator.comparingInt((Map.Entry<ResourceLocation, ShopOffer> e) -> e.getValue().order()).thenComparing(e -> e.getKey().toString()));
        return out;
    }

    private Component offerName(ResourceLocation id, ShopOffer o) {
        if (o.title().isPresent()) return o.title().get();
        if (o.item().isPresent()) return Component.literal(o.count() + "× ").append(new ItemStack(BuiltInRegistries.ITEM.get(o.item().get())).getHoverName());
        if (o.skillXp().isPresent()) return Component.translatable("codexforknowledge.board.offer_xp", o.skillXp().get().amount(), o.skillXp().get().skill().displayName());
        if (o.codex().isPresent()) return Component.translatable("codexforknowledge.board.offer_codex", o.codex().get().displayName());
        return Component.literal(id.getPath());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        var state = ClientCommerce.state();
        g.drawString(font, title, x0 + 8, y0 + 8, 0xFFFFFF);
        Component bal = Component.translatable("codexforknowledge.board.balance", Bank.format(state.balance()));
        g.drawString(font, bal, x0 + W - 8 - font.width(bal), y0 + 8, 0xFFD24A);
        if (!state.company().isEmpty()) {
            Component co = Component.translatable("codexforknowledge.board.company", state.company(), state.companyLevel(), Bank.format(state.companyBalance()));
            g.drawString(font, co, x0 + 8, y0 + H - 14, 0x9CD0FF);
        } else {
            g.drawString(font, Component.translatable("codexforknowledge.board.no_company"), x0 + 8, y0 + H - 14, 0x707070);
        }
        var level = mc().level;
        if (level == null) return;
        int y = y0 + 48;
        if (!shopTab) {
            long day = Commerce.day(level);
            var registry = level.registryAccess().registry(ModRegistries.COMMISSION);
            var today = Commerce.today(level.registryAccess(), day);
            if (today.isEmpty()) g.drawString(font, Component.translatable("codexforknowledge.board.none"), x0 + 12, y, 0x808080);
            for (ResourceLocation id : today) {
                Commission c = registry.map(r -> r.get(id)).orElse(null);
                if (c == null) continue;
                var stack = new ItemStack(BuiltInRegistries.ITEM.get(c.item()), c.count());
                g.renderItem(stack, x0 + 10, y + 5);
                g.renderItemDecorations(font, stack, x0 + 10, y + 5);
                Component name = c.title().orElse(stack.getHoverName());
                g.drawString(font, name, x0 + 32, y + 3, 0xFFFFFF);
                MutableComponent reward = Component.translatable("codexforknowledge.board.pays", c.count(), stack.getHoverName(), Bank.format(c.pay()));
                c.xp().ifPresent(xp -> reward.append(Component.translatable("codexforknowledge.board.plus_xp", xp.amount(), xp.skill().displayName())));
                g.drawString(font, reward.withStyle(ChatFormatting.GRAY), x0 + 32, y + 14, 0xA0A0A0);
                y += ROW;
            }
            g.drawString(font, Component.translatable("codexforknowledge.board.resets"), x0 + 200, y0 + 28, 0x707070);
        } else {
            for (var e : offers()) {
                g.drawString(font, offerName(e.getKey(), e.getValue()), x0 + 12, y + 5, 0xFFFFFF);
                y += 22;
                if (y > y0 + H - 40) break;
            }
            int bought = mc().player.getData(ModAttachments.COMMERCE).on(Commerce.day(level)).xpBoughtToday();
            g.drawString(font, Component.translatable("codexforknowledge.board.xp_cap", bought, dev.codexforknowledge.Config.SHOP_XP_PER_DAY.get()),
                    x0 + 200, y0 + 28, 0x707070);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(x0, y0, x0 + W, y0 + H, 0xE0141A12);
        g.renderOutline(x0, y0, W, H, 0xFF6A7A50);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
