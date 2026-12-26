package dev.codexforknowledge.client;

import dev.codexforknowledge.item.Chip;
import dev.codexforknowledge.item.ChipModule;
import dev.codexforknowledge.knowledge.TaughtBy;
import dev.codexforknowledge.network.GuideActionPayload;
import dev.codexforknowledge.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Chip (right-click it): every Chapter One guide book with a Read button once stored, or how to add it while
 * missing; the installed modules; and a way to the gem sockets.
 */
public class ChipScreen extends Screen {
    private static final int W = 320, ROW = 20;
    private Object snapshot;
    private int x0, y0, h;

    public ChipScreen() {
        super(Component.translatable("codexforknowledge.chip.title"));
    }

    private static ItemStack chip() {
        var p = Minecraft.getInstance().player;
        return p == null ? ItemStack.EMPTY : Chip.find(p).orElse(ItemStack.EMPTY);
    }

    private static List<TaughtBy> required() {
        var p = Minecraft.getInstance().player;
        return p == null ? List.of() : Chip.required(p.level().registryAccess());
    }

    @Override
    protected void init() {
        ItemStack chip = chip();
        List<TaughtBy> required = required();
        List<ItemStack> books = Chip.books(chip);
        snapshot = List.of(books.size(), Chip.modules(chip));
        h = 52 + required.size() * ROW + 64;
        x0 = (width - W) / 2;
        y0 = Math.max(4, (height - h) / 2);
        int y = y0 + 40;
        for (TaughtBy book : required) {
            int index = indexOf(books, book);
            if (index >= 0) {
                addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.chip.read"), b -> read(index))
                        .bounds(x0 + W - 58, y, 50, 16).build());
            }
            y += ROW;
        }
        int by = y0 + h - 24;
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.chip.sockets"),
                b -> Minecraft.getInstance().setScreen(new GuideSocketsScreen())).bounds(x0 + 8, by, 100, 18).build()).active = Chip.hasGuide(chip);
        Button links = Button.builder(Component.translatable("codexforknowledge.chip.links"),
                b -> Minecraft.getInstance().setScreen(new ChipLinksScreen())).bounds(x0 + 112, by, 100, 18).build();
        var p = Minecraft.getInstance().player;
        links.active = p != null && dev.codexforknowledge.item.ChipLinks.canLink(chip, p.level().registryAccess());
        addRenderableWidget(links);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x0 + W - 88, by, 80, 18).build());
    }

    private static int indexOf(List<ItemStack> books, TaughtBy book) {
        for (int i = 0; i < books.size(); i++) if (book.matches(books.get(i))) return i;
        return -1;
    }

    private void read(int index) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        onClose();
        PacketDistributor.sendToServer(new GuideActionPayload(GuideActionPayload.Action.READ_CHIP_BOOK, index));
        Chip.find(p).ifPresent(chip -> Chip.read(p, chip, index)); // client-side books open their screen here
    }

    @Override
    public void tick() {
        ItemStack chip = chip();
        if (chip.isEmpty()) {
            onClose();
            return;
        }
        if (!List.of(Chip.books(chip).size(), Chip.modules(chip)).equals(snapshot)) rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ItemStack chip = chip();
        List<TaughtBy> required = required();
        int held = Chip.held(chip, required);
        boolean complete = held == required.size();
        g.renderItem(new ItemStack(ModItems.CHIP.get()), x0 + 8, y0 + 6);
        g.drawString(font, title.copy().withStyle(ChatFormatting.GOLD), x0 + 30, y0 + 6, 0xFFFFFF);
        Component status = complete ? Component.translatable("codexforknowledge.chip.status.complete").withStyle(ChatFormatting.GOLD)
                : Component.translatable("codexforknowledge.chip.status.books", held, required.size()).withStyle(ChatFormatting.GRAY);
        g.drawString(font, status, x0 + 30, y0 + 17, 0xFFFFFF);
        if (!complete) g.drawString(font, Component.translatable("codexforknowledge.chip.how"), x0 + 8, y0 + 28, 0x808080);

        List<ItemStack> books = Chip.books(chip);
        int y = y0 + 40;
        for (TaughtBy book : required) {
            boolean has = indexOf(books, book) >= 0;
            ItemStack icon = Chip.display(book);
            g.renderItem(icon, x0 + 8, y);
            g.drawString(font, icon.getHoverName(), x0 + 30, y + 4, has ? 0xFFFFFF : 0x707070);
            if (!has) g.drawString(font, Component.translatable("codexforknowledge.chip.missing"), x0 + W - 58, y + 4, 0xFF8080);
            y += ROW;
        }

        y += 6;
        g.drawString(font, Component.translatable("codexforknowledge.chip.modules").withStyle(ChatFormatting.GRAY), x0 + 8, y, 0xFFFFFF);
        List<ChipModule> installed = Chip.modules(chip);
        int x = x0 + 70;
        for (ChipModule m : ChipModule.values()) {
            boolean in = installed.contains(m);
            g.renderItem(new ItemStack(ModItems.MODULES.get(m).get()), x, y - 4);
            if (!in) g.fill(x, y - 4, x + 16, y + 12, 0xB0101418);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y - 4 && mouseY < y + 12) {
                Component state = Component.translatable(in ? (complete ? "codexforknowledge.chip.module.on" : "codexforknowledge.chip.module.asleep")
                        : "codexforknowledge.chip.module.off").withStyle(ChatFormatting.DARK_GRAY);
                g.renderComponentTooltip(font, List.of(m.displayName(), m.description().copy().withStyle(ChatFormatting.GRAY), state), mouseX, mouseY);
            }
            x += 22;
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
