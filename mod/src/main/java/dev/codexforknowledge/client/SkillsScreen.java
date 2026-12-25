package dev.codexforknowledge.client;

import dev.codexforknowledge.network.SkillActionPayload;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.Levels;
import dev.codexforknowledge.skills.PlayerSkills;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.SkillNode;
import dev.codexforknowledge.skills.Skills;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The skills screen (K). Left: every skill with level, XP bar and an active star (+50% XP, two at most). Right: the
 * button to the shared passive tree ({@link PassiveTreeScreen}) and the selected skill's region at a glance. Everything shown comes from
 * synced data; every action is re-checked on the server.
 */
public class SkillsScreen extends Screen {
    private static final int W = 360, H = 222, ROW = 24, LEFT_W = 150;
    private static final Set<String> PERCENT = Set.of("crit_chance", "crit_damage", "life_steal", "dodge_chance", "mining_speed",
            "experience_gained", "arrow_damage", "arrow_velocity", "draw_speed", "healing_received", "projectile_damage",
            "overheal", "current_hp_damage", "cooldown_reduction");

    private static Skill selected = Skill.COMBAT;
    private Object snapshot;
    private int x0, y0;

    public SkillsScreen() {
        super(Component.translatable("codexforknowledge.skills.title"));
    }

    private static PlayerSkills skills() {
        return Minecraft.getInstance().player.getData(ModAttachments.SKILLS);
    }

    private static dev.codexforknowledge.skills.ClassData classes() {
        return Minecraft.getInstance().player.getData(ModAttachments.CLASSES);
    }

    private static int points() {
        return Minecraft.getInstance().player.getData(ModAttachments.SKILL_POINTS);
    }

    private List<Map.Entry<ResourceLocation, SkillNode>> nodesOf(Skill skill) {
        var level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        List<Map.Entry<ResourceLocation, SkillNode>> out = new ArrayList<>();
        Skills.nodes(level.registryAccess()).ifPresent(r -> r.entrySet().forEach(e -> {
            var n = e.getValue();
            // Exclusive class nodes only show for players who have that class.
            if (n.skill() == skill && n.classId().map(classes()::has).orElse(true)) out.add(Map.entry(e.getKey().location(), n));
        }));
        out.sort(Comparator.comparingInt((Map.Entry<ResourceLocation, SkillNode> e) -> e.getValue().order())
                .thenComparingInt(e -> e.getValue().level()).thenComparing(e -> e.getKey().toString()));
        return out;
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
        snapshot = List.of(skills(), points(), classes());
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.classes.button"), b -> minecraft.setScreen(new ClassesScreen(this)))
                .bounds(x0 + W - 8 - 70, y0 + H - 22, 70, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.affinities.button"), b -> minecraft.setScreen(new AffinitiesScreen(this)))
                .bounds(x0 + W - 8 - 70 - 74, y0 + H - 22, 70, 16).build());
        PlayerSkills s = skills();
        int y = y0 + 24;
        for (Skill skill : Skill.values()) {
            Skill sk = skill;
            addRenderableWidget(Button.builder(Component.empty().append(skill.displayName()).append(" " + s.level(skill)), b -> {
                        selected = sk;
                        rebuildWidgets();
                    }).bounds(x0 + 8, y, LEFT_W - 34, 16)
                    .tooltip(Tooltip.create(Component.translatable("codexforknowledge.skills.xp_tooltip",
                            s.xp(skill) - Levels.totalFor(s.level(skill)), s.level(skill) >= Levels.MAX_LEVEL ? 0 : Levels.toNext(s.level(skill)))))
                    .build()).active = skill != selected;
            addRenderableWidget(Button.builder(Component.literal(s.isActive(skill) ? "★" : "☆")
                                    .withStyle(s.isActive(skill) ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY),
                            b -> PacketDistributor.sendToServer(new SkillActionPayload(SkillActionPayload.Action.TOGGLE_ACTIVE, sk.getSerializedName())))
                    .bounds(x0 + LEFT_W - 22, y, 16, 16)
                    .tooltip(Tooltip.create(Component.translatable("codexforknowledge.skills.active_tooltip")))
                    .build());
            y += ROW;
        }
        // Milestone 15: the nodes live on the shared passive tree.
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.tree.button").withStyle(ChatFormatting.GOLD),
                b -> minecraft.setScreen(new PassiveTreeScreen(this))).bounds(x0 + LEFT_W + 8, y0 + 24, W - LEFT_W - 16, 20).build());
    }

    /** A node's tooltip: rank and cost, class scaling, effects per rank, level needed and why it can't be bought. */
    public static Component tooltip(ResourceLocation id, SkillNode node, int rank, Skills.BuyResult check) {
        PlayerSkills s = skills();
        MutableComponent t = node.displayName(id).copy().withStyle(ChatFormatting.BOLD);
        t.append(Component.literal("\n")).append(Component.translatable("codexforknowledge.skills.node.rank_cost", rank, node.maxRank(),
                dev.codexforknowledge.skills.Classes.effectiveCost(Minecraft.getInstance().player, classes(), node)).withStyle(ChatFormatting.GRAY));
        node.classId().ifPresent(cid -> t.append(Component.literal("\n")).append(Component.translatable("codexforknowledge.skills.node.class_scaled",
                String.format(Locale.ROOT, "%.2f", dev.codexforknowledge.skills.Classes.nodeScale(classes(), node))).withStyle(ChatFormatting.GOLD)));
        node.description().ifPresent(d -> t.append(Component.literal("\n")).append(d.copy().withStyle(ChatFormatting.BLUE)));
        for (var m : node.modifiers()) {
            var attr = BuiltInRegistries.ATTRIBUTE.get(m.attribute());
            if (attr == null) continue;
            boolean pct = m.operation() != AttributeModifier.Operation.ADD_VALUE || PERCENT.contains(m.attribute().getPath());
            String amount = pct ? String.format(Locale.ROOT, "%+.0f%%", m.amount() * 100) : String.format(Locale.ROOT, "%+.1f", m.amount());
            t.append(Component.literal("\n" + amount + " ").withStyle(ChatFormatting.BLUE))
                    .append(Component.translatable(attr.getDescriptionId()).withStyle(ChatFormatting.BLUE))
                    .append(Component.translatable("codexforknowledge.skills.node.per_rank").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (rank < node.maxRank()) {
            int need = node.levelFor(rank + 1);
            t.append(Component.literal("\n")).append(Component.translatable("codexforknowledge.skills.node.level", node.skill().displayName(), need)
                    .withStyle(s.level(node.skill()) >= need ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
        for (ResourceLocation req : node.requires()) {
            var level = Minecraft.getInstance().level;
            Component name = level == null ? Component.literal(req.toString())
                    : Skills.nodes(level.registryAccess()).map(r -> r.get(req)).map(n -> n.displayName(req)).orElse(Component.literal(req.toString()));
            t.append(Component.literal("\n")).append(Component.translatable("codexforknowledge.skills.node.requires", name)
                    .withStyle(s.rank(req) > 0 ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
        t.append(Component.literal("\n")).append(Component.translatable("codexforknowledge.skills.buy." + check.name().toLowerCase(Locale.ROOT))
                .withStyle(check == Skills.BuyResult.OK ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        return t;
    }

    @Override
    public void tick() {
        Object now = List.of(skills(), points(), classes());
        if (!now.equals(snapshot)) rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        PlayerSkills s = skills();
        g.drawString(font, title, x0 + 8, y0 + 8, 0xFFFFFF);
        Component pts = Component.translatable("codexforknowledge.skills.points", points());
        g.drawString(font, pts, x0 + W - 8 - font.width(pts), y0 + 8, 0xFFD24A);
        int y = y0 + 24;
        for (Skill skill : Skill.values()) {
            int barX = x0 + 8, barY = y + 17, barW = LEFT_W - 34;
            g.fill(barX, barY, barX + barW, barY + 3, 0xFF202020);
            int fill = (int) Math.round(barW * Levels.progress(s.xp(skill)));
            Integer rgb = skill.color().getColor();
            g.fill(barX, barY, barX + fill, barY + 3, 0xFF000000 | (rgb == null ? 0xFFFFFF : rgb));
            y += ROW;
        }
        int ty = y0 + 52;
        g.drawString(font, Component.translatable("codexforknowledge.tree.region", selected.displayName()), x0 + LEFT_W + 8, ty, 0xFFFFFF);
        ty += 12;
        var nodes = nodesOf(selected);
        if (nodes.isEmpty()) g.drawString(font, Component.translatable("codexforknowledge.skills.no_nodes"), x0 + LEFT_W + 8, ty, 0x808080);
        for (var e : nodes) {
            if (ty > y0 + H - 48) break;
            int rank = s.rank(e.getKey());
            g.drawString(font, Component.empty().append(e.getValue().displayName(e.getKey())).append(" " + rank + "/" + e.getValue().maxRank()),
                    x0 + LEFT_W + 12, ty, rank > 0 ? 0xE0B84A : 0x707880);
            ty += 10;
        }
        // Class hints the player has earned so far.
        var level = Minecraft.getInstance().level;
        if (level != null && !s.hinted().isEmpty()) {
            List<String> names = new ArrayList<>();
            Skills.classes(level.registryAccess()).ifPresent(r -> s.hinted().forEach(id -> {
                var c = r.get(ResourceLocation.tryParse(id));
                if (c != null) names.add(c.title().getString());
            }));
            g.drawString(font, Component.translatable("codexforknowledge.skills.suggested", String.join(", ", names)),
                    x0 + LEFT_W + 8, y0 + H - 34, 0xC8A2FF);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(x0, y0, x0 + W, y0 + H, 0xE0101418);
        g.fill(x0 + LEFT_W, y0 + 22, x0 + LEFT_W + 1, y0 + H - 6, 0xFF3A4048);
        g.renderOutline(x0, y0, W, H, 0xFF5A6470);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (SkillsKey.OPEN.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
