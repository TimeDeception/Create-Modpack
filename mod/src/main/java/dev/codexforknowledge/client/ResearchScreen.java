package dev.codexforknowledge.client;

import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.network.ResearchActionPayload;
import dev.codexforknowledge.research.PlayerResearch;
import dev.codexforknowledge.research.Research;
import dev.codexforknowledge.research.ResearchTableBlockEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Research Table: what is being studied, and every entry you have started researching: items studied (open for
 * you), items hinted at ("?"), progress, and a Print button once the research is done.
 */
public class ResearchScreen extends Screen {
    private static final int W = 330, H = 224, ROW = 38, LIST_TOP = 58, ICONS = 15;
    private final BlockPos pos;
    private int x0, y0, scroll;
    private Object shownState;

    record Row(ResourceLocation id, KnowledgeEntry entry, int progress, int required, List<Item> studied, List<Item> hints, boolean known, boolean complete) {}

    public ResearchScreen(BlockPos pos) {
        super(Component.translatable("block.codexforknowledge.research_table"));
        this.pos = pos;
    }

    private ResearchTableBlockEntity table() {
        var level = Minecraft.getInstance().level;
        return level != null && level.getBlockEntity(pos) instanceof ResearchTableBlockEntity be ? be : null;
    }

    private List<Row> rows() {
        var mc = Minecraft.getInstance();
        LockRules.World world = ClientLocks.lockWorld();
        if (world == null || mc.player == null) return List.of();
        PlayerResearch research = Research.of(mc.player);
        var known = Knowledge.of(mc.player).learned();
        List<Row> out = new ArrayList<>();
        for (var e : world.researchPools().entrySet()) {
            List<Item> studied = new ArrayList<>(), hints = new ArrayList<>();
            for (Item item : e.getValue()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (research.studied(id)) studied.add(item);
                else if (research.hints().contains(id)) hints.add(item);
            }
            if (studied.isEmpty() && hints.isEmpty()) continue;
            KnowledgeEntry entry = world.entries().get(e.getKey());
            int required = Research.required(world, e.getKey());
            out.add(new Row(e.getKey(), entry, studied.size(), required, studied, hints, known.contains(e.getKey()), studied.size() >= required));
        }
        out.sort(Comparator.comparing(Row::complete).thenComparing(r -> -(float) r.progress() / Math.max(1, r.required()))
                .thenComparing(r -> r.id().toString()));
        return out;
    }

    private int visibleRows() {
        return (H - LIST_TOP - 18) / ROW;
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        var rows = rows();
        scroll = Math.max(0, Math.min(scroll, rows.size() - visibleRows()));
        int y = y0 + LIST_TOP;
        for (int i = scroll; i < rows.size() && i < scroll + visibleRows(); i++) {
            Row r = rows.get(i);
            if (r.complete()) {
                addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.research.screen.print"),
                                b -> PacketDistributor.sendToServer(new ResearchActionPayload(pos, r.id())))
                        .bounds(x0 + W - 58, y + 2, 50, 14)
                        .tooltip(Tooltip.create(Component.translatable("codexforknowledge.research.screen.print_cost"))).build());
            }
            y += ROW;
        }
        shownState = state();
    }

    private Object state() {
        var mc = Minecraft.getInstance();
        return mc.player == null ? null : List.of(Research.of(mc.player), Knowledge.of(mc.player).learned());
    }

    @Override
    public void tick() {
        if (table() == null) {
            onClose();
            return;
        }
        if (!java.util.Objects.equals(shownState, state())) rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        int before = scroll;
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        if (scroll != before) rebuildWidgets();
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, title, x0 + 8, y0 + 8, 0xFFFFFF);
        var be = table();
        if (be == null) return;
        Component rpm = be.rpm() > 0
                ? Component.translatable("codexforknowledge.research.screen.rpm", String.format(java.util.Locale.ROOT, "%.0f", be.rpm())).withStyle(ChatFormatting.GOLD)
                : Component.translatable("codexforknowledge.research.screen.no_rotation").withStyle(ChatFormatting.RED);
        g.drawString(font, rpm, x0 + W - 8 - font.width(rpm), y0 + 8, 0xFFFFFF);

        ItemStack studying = be.studying();
        int sy = y0 + 24;
        if (studying.isEmpty()) {
            g.drawWordWrap(font, Component.translatable("codexforknowledge.research.screen.empty").withStyle(ChatFormatting.GRAY), x0 + 8, sy + 2, W - 16, 0xA0A0A0);
        } else {
            g.renderItem(studying, x0 + 8, sy);
            g.drawString(font, Component.translatable("codexforknowledge.research.screen.studying", studying.getHoverName()), x0 + 30, sy, 0xFFFFFF);
            int barW = W - 46;
            g.fill(x0 + 30, sy + 11, x0 + 30 + barW, sy + 15, 0xFF303030);
            g.fill(x0 + 30, sy + 11, x0 + 30 + (int) (barW * be.progress()), sy + 15, be.rpm() > 0 ? 0xFF8F6BFF : 0xFF606060);
            if (mouseX >= x0 + 8 && mouseX < x0 + 24 && mouseY >= sy && mouseY < sy + 16) g.renderTooltip(font, studying, mouseX, mouseY);
        }
        g.fill(x0 + 6, y0 + LIST_TOP - 6, x0 + W - 6, y0 + LIST_TOP - 5, 0xFF4A3F6A);

        var rows = rows();
        if (rows.isEmpty()) {
            g.drawWordWrap(font, Component.translatable("codexforknowledge.research.screen.none").withStyle(ChatFormatting.DARK_GRAY), x0 + 8, y0 + LIST_TOP + 4, W - 16, 0x808080);
        }
        int y = y0 + LIST_TOP;
        Component hover = null;
        ItemStack hoverStack = ItemStack.EMPTY;
        for (int i = scroll; i < rows.size() && i < scroll + visibleRows(); i++) {
            Row r = rows.get(i);
            Component name = r.entry().displayName(r.id());
            g.drawString(font, name, x0 + 8, y + 4, 0xFFFFFF);
            Component status = r.known() ? Component.translatable("codexforknowledge.research.screen.learned").withStyle(ChatFormatting.GREEN)
                    : r.complete() ? Component.translatable("codexforknowledge.research.screen.waiting").withStyle(ChatFormatting.YELLOW)
                    : Component.translatable("codexforknowledge.research.screen.progress", r.progress(), r.required()).withStyle(ChatFormatting.AQUA);
            int right = r.complete() ? x0 + W - 62 : x0 + W - 8;
            g.drawString(font, status, right - font.width(status), y + 4, 0xFFFFFF);
            int ix = x0 + 8, iy = y + 16;
            int shown = 0;
            for (Item item : r.studied()) {
                if (shown++ >= ICONS) break;
                g.fill(ix - 1, iy - 1, ix + 17, iy + 17, 0x5530C060);
                g.renderItem(new ItemStack(item), ix, iy);
                if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                    hoverStack = new ItemStack(item);
                    hover = Component.translatable("codexforknowledge.research.screen.studied_item");
                }
                ix += 19;
            }
            for (Item item : r.hints()) {
                if (shown++ >= ICONS) break;
                g.fill(ix - 1, iy - 1, ix + 17, iy + 17, 0x55404040);
                g.renderItem(new ItemStack(item), ix, iy);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, "?", ix + 11, iy + 8, 0xFFFFD24A);
                g.pose().popPose();
                if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                    hoverStack = new ItemStack(item);
                    hover = Component.translatable("codexforknowledge.research.screen.hint_item");
                }
                ix += 19;
            }
            if (r.complete() && !r.known()) {
                var missing = r.entry().requires().stream().filter(req -> !Knowledge.of(Minecraft.getInstance().player).has(req)).toList();
                if (!missing.isEmpty()) {
                    var reg = Minecraft.getInstance().level.registryAccess();
                    Component m = Component.translatable("codexforknowledge.research.screen.needs",
                            net.minecraft.network.chat.ComponentUtils.formatList(missing, id -> dev.codexforknowledge.knowledge.KnowledgeEntries.get(reg, id)
                                    .map(e -> e.displayName(id)).orElse(Component.literal(id.toString())))).withStyle(ChatFormatting.YELLOW);
                    g.drawString(font, m, x0 + W - 8 - font.width(m), iy + 4, 0xFFFFFF);
                }
            }
            y += ROW;
        }
        if (rows.size() > visibleRows()) {
            g.drawString(font, Component.literal((scroll + 1) + "–" + Math.min(rows.size(), scroll + visibleRows()) + " / " + rows.size()),
                    x0 + 8, y0 + H - 12, 0x707070);
        }
        Component how = Component.translatable("codexforknowledge.research.screen.how");
        g.drawString(font, how, x0 + W - 8 - font.width(how), y0 + H - 12, 0x707070);
        if (!hoverStack.isEmpty()) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(Minecraft.getInstance(), hoverStack));
            lines.add(hover.copy().withStyle(ChatFormatting.GRAY));
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(x0, y0, x0 + W, y0 + H, 0xE0181424);
        g.renderOutline(x0, y0, W, H, 0xFF6A5A9A);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
