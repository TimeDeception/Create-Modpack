package dev.codexforknowledge.client;

import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.network.SkillActionPayload;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.ClassAbilities;
import dev.codexforknowledge.skills.ClassData;
import dev.codexforknowledge.skills.Classes;
import dev.codexforknowledge.skills.PlayerClass;
import dev.codexforknowledge.skills.PlayerSkills;
import dev.codexforknowledge.skills.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Classes (from the skills screen). One row per class: status (locked / hinted / unlocked / primary / secondary), tier
 * and multiplier, and Primary / Secondary buttons. Hover a row for its skills, stats, ability and the next tier's needs.
 */
public class ClassesScreen extends Screen {
    private static final int W = 360, H = 222, ROW = 26;
    private final Screen parent;
    private Object snapshot;
    private int x0, y0;

    public ClassesScreen(Screen parent) {
        super(Component.translatable("codexforknowledge.classes.title"));
        this.parent = parent;
    }

    private ClassData data() {
        return Minecraft.getInstance().player.getData(ModAttachments.CLASSES);
    }

    private PlayerSkills skills() {
        return Minecraft.getInstance().player.getData(ModAttachments.SKILLS);
    }

    private List<Map.Entry<ResourceLocation, PlayerClass>> classes() {
        var level = Minecraft.getInstance().level;
        List<Map.Entry<ResourceLocation, PlayerClass>> out = new ArrayList<>();
        if (level != null) Skills.classes(level.registryAccess()).ifPresent(r -> r.entrySet()
                .forEach(e -> out.add(Map.entry(e.getKey().location(), e.getValue()))));
        out.sort(Map.Entry.comparingByKey());
        return out;
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        snapshot = List.of(data(), skills());
        ClassData d = data();
        int y = y0 + 26;
        for (var e : classes()) {
            ResourceLocation id = e.getKey();
            boolean unlocked = d.unlocked(id);
            boolean isPrimary = d.primary().map(id::equals).orElse(false);
            boolean isSecondary = d.secondary().map(id::equals).orElse(false);
            Button primary = Button.builder(Component.translatable(isPrimary ? "codexforknowledge.classes.is_primary" : "codexforknowledge.classes.primary"),
                    b -> PacketDistributor.sendToServer(new SkillActionPayload(SkillActionPayload.Action.CHOOSE_PRIMARY, id.toString())))
                    .bounds(x0 + W - 150, y, 68, 18).tooltip(Tooltip.create(costNote(d.primary().isPresent()))).build();
            primary.active = unlocked && !isPrimary;
            addRenderableWidget(primary);
            Button secondary = Button.builder(Component.translatable(isSecondary ? "codexforknowledge.classes.is_secondary" : "codexforknowledge.classes.secondary"),
                    b -> PacketDistributor.sendToServer(new SkillActionPayload(SkillActionPayload.Action.CHOOSE_SECONDARY, id.toString())))
                    .bounds(x0 + W - 78, y, 70, 18)
                    .tooltip(Tooltip.create(Component.translatable("codexforknowledge.classes.secondary_tooltip").append("\n").append(costNote(d.secondary().isPresent()))))
                    .build();
            secondary.active = unlocked && !isPrimary && !isSecondary && d.primary().isPresent();
            addRenderableWidget(secondary);
            y += ROW;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> minecraft.setScreen(parent))
                .bounds(x0 + 8, y0 + H - 22, 60, 16).build());
    }

    private Component costNote(boolean changing) {
        if (!changing) return Component.translatable("codexforknowledge.classes.first_free");
        return Component.translatable("codexforknowledge.classes.change_cost", Config.CLASS_CHANGE_COUNT.get(), Config.CLASS_CHANGE_ITEM.get());
    }

    private Component details(ResourceLocation id, PlayerClass c, ClassData d) {
        PlayerSkills s = skills();
        MutableComponent t = c.title().copy().withStyle(ChatFormatting.BOLD, ChatFormatting.GOLD);
        c.description().ifPresent(desc -> t.append("\n").append(desc.copy().withStyle(ChatFormatting.GRAY)));
        t.append("\n").append(Component.translatable("codexforknowledge.classes.skills",
                c.skills().stream().map(sk -> sk.displayName().getString()).reduce((a, b) -> a + " + " + b).orElse("-")));
        Tier tier = d.tier(id);
        if (d.unlocked(id)) {
            t.append("\n").append(Component.translatable("codexforknowledge.classes.tier", tier.displayName(), Classes.multiplier(tier)));
        }
        c.ability().ifPresent(a -> {
            int strength = Math.max(1, ClassAbilities.strength(tier, false));
            t.append("\n").append(Component.translatable("codexforknowledge.classes.ability", a.displayName().copy().withStyle(ChatFormatting.AQUA))
                    .append(" ").append(a.describe(strength).copy().withStyle(ChatFormatting.GRAY)));
            if (tier == Tier.COMMON) t.append(Component.translatable("codexforknowledge.classes.ability_from_uncommon").withStyle(ChatFormatting.DARK_GRAY));
        });
        Classes.next(tier).filter(n -> d.unlocked(id)).ifPresent(next -> {
            boolean codex = Knowledge.has(Minecraft.getInstance().player, PlayerClass.codexFor(id, next));
            t.append("\n").append(Component.translatable("codexforknowledge.classes.next", next.displayName()).withStyle(ChatFormatting.WHITE));
            t.append("\n").append(Component.translatable("codexforknowledge.classes.next_codex", next.displayName())
                    .withStyle(codex ? ChatFormatting.GREEN : ChatFormatting.RED));
            for (var sk : c.skills()) {
                boolean ok = s.level(sk) >= Classes.levelGate(next);
                t.append("\n").append(Component.translatable("codexforknowledge.classes.next_level", sk.displayName(), Classes.levelGate(next), s.level(sk))
                        .withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        });
        if (!d.unlocked(id)) {
            t.append("\n").append(Component.translatable(s.hinted().contains(id.toString())
                    ? "codexforknowledge.classes.how_quest" : "codexforknowledge.classes.how_hint", Skills.EARN_LEVEL).withStyle(ChatFormatting.YELLOW));
        }
        return t;
    }

    @Override
    public void tick() {
        if (!List.of(data(), skills()).equals(snapshot)) rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ClassData d = data();
        PlayerSkills s = skills();
        g.drawString(font, title, x0 + 8, y0 + 8, 0xFFFFFF);
        int y = y0 + 26;
        for (var e : classes()) {
            ResourceLocation id = e.getKey();
            PlayerClass c = e.getValue();
            boolean unlocked = d.unlocked(id);
            int color = d.has(id) ? 0xFFD24A : unlocked ? 0xFFFFFF : s.hinted().contains(id.toString()) ? 0xC8A2FF : 0x707070;
            g.drawString(font, c.title(), x0 + 10, y + 1, color);
            String status = unlocked
                    ? d.tier(id).displayName().getString() + String.format(Locale.ROOT, " ×%.2f", Classes.multiplier(d.tier(id)))
                    : Component.translatable(s.hinted().contains(id.toString()) ? "codexforknowledge.classes.hinted" : "codexforknowledge.classes.locked").getString();
            g.drawString(font, status, x0 + 10, y + 11, unlocked ? 0xA0A0A0 : 0x606060);
            if (mouseX >= x0 + 8 && mouseX < x0 + W - 152 && mouseY >= y && mouseY < y + ROW - 2) {
                g.renderTooltip(font, font.split(details(id, c, d), 240), mouseX, mouseY);
            }
            y += ROW;
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(x0, y0, x0 + W, y0 + H, 0xE0101418);
        g.renderOutline(x0, y0, W, H, 0xFF5A6470);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
