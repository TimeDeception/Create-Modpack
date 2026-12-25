package dev.codexforknowledge.client;

import dev.codexforknowledge.network.SkillActionPayload;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.ClassData;
import dev.codexforknowledge.skills.PassiveTree;
import dev.codexforknowledge.skills.PlayerSkills;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.SkillNode;
import dev.codexforknowledge.skills.Skills;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The shared passive tree (Milestone 15). Every placed node is drawn at its {@code pos}, with lines for its links.
 * Drag to pan, scroll to zoom, click a node to buy a rank. Owned nodes are bright, buyable ones are outlined in white,
 * class nodes for classes you don't have are outlined in purple. Everything is re-checked on the server.
 */
public class PassiveTreeScreen extends Screen {
    private static final int BG = 0xF00C1014, EDGE_OFF = 0xFF2E343C, EDGE_HALF = 0xFF7A828C, EDGE_ON = 0xFFE0B84A;
    private static double panX, panY, zoom = 1.2;

    private final Screen parent;
    private Map<ResourceLocation, SkillNode> nodes = Map.of();
    private Map<ResourceLocation, Set<ResourceLocation>> edges = Map.of();
    private final Map<Skill, double[]> labels = new EnumMap<>(Skill.class);
    private ResourceLocation hovered;

    public PassiveTreeScreen(Screen parent) {
        super(Component.translatable("codexforknowledge.tree.title"));
        this.parent = parent;
    }

    private static PlayerSkills skills() {
        return Minecraft.getInstance().player.getData(ModAttachments.SKILLS);
    }

    private static ClassData classes() {
        return Minecraft.getInstance().player.getData(ModAttachments.CLASSES);
    }

    private static int points() {
        return Minecraft.getInstance().player.getData(ModAttachments.SKILL_POINTS);
    }

    @Override
    protected void init() {
        var level = Minecraft.getInstance().level;
        Map<ResourceLocation, SkillNode> placed = new LinkedHashMap<>();
        if (level != null) {
            Skills.nodes(level.registryAccess()).ifPresent(r -> {
                r.entrySet().forEach(e -> placed.put(e.getKey().location(), e.getValue()));
                edges = PassiveTree.edges(r);
            });
        }
        nodes = autoPlace(placed);
        regionLabels();
        addRenderableWidget(Button.builder(Component.translatable("codexforknowledge.tree.centre"), b -> {
            panX = 0;
            panY = 0;
            zoom = 1.2;
        }).bounds(width - 8 - 60, height - 24, 60, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose()).bounds(8, height - 24, 60, 16).build());
    }

    /** Nodes from older data without a {@code pos} are laid out past the end of their skill's region. */
    private static Map<ResourceLocation, SkillNode> autoPlace(Map<ResourceLocation, SkillNode> all) {
        Map<Skill, Integer> placedCount = new EnumMap<>(Skill.class);
        Map<ResourceLocation, SkillNode> out = new LinkedHashMap<>();
        for (var e : all.entrySet()) {
            SkillNode n = e.getValue();
            if (n.placed()) {
                out.put(e.getKey(), n);
                continue;
            }
            int i = placedCount.merge(n.skill(), 1, Integer::sum);
            double a = Math.toRadians(-90 + 45 * n.skill().ordinal());
            int r = 260 + 26 * i;
            out.put(e.getKey(), new SkillNode(n.skill(), n.title(), n.cost(), n.maxRank(), n.level(), n.levelStep(), n.requires(),
                    n.order(), n.modifiers(), n.classId(), n.classTier(), n.description(),
                    java.util.Optional.of(List.of((int) Math.round(r * Math.cos(a)), (int) Math.round(r * Math.sin(a)))),
                    n.links(), n.start(), n.kind()));
        }
        return out;
    }

    /** Each skill's name sits just beyond its region's outermost non-class node. */
    private void regionLabels() {
        labels.clear();
        Map<Skill, double[]> sum = new EnumMap<>(Skill.class);
        for (SkillNode n : nodes.values()) {
            if (n.classId().isPresent()) continue;
            double[] s = sum.computeIfAbsent(n.skill(), k -> new double[4]);
            s[0] += n.x();
            s[1] += n.y();
            s[2]++;
            s[3] = Math.max(s[3], Math.hypot(n.x(), n.y()));
        }
        sum.forEach((skill, s) -> {
            double cx = s[0] / s[2], cy = s[1] / s[2], len = Math.max(1, Math.hypot(cx, cy)), r = s[3] + 22;
            labels.put(skill, new double[] {cx / len * r, cy / len * r});
        });
    }

    private double sx(double x) {
        return width / 2.0 + (x + panX) * zoom;
    }

    private double sy(double y) {
        return height / 2.0 + (y + panY) * zoom;
    }

    private static int half(SkillNode n) {
        return switch (n.look()) {
            case "keystone" -> 9;
            case "notable" -> 7;
            default -> 5;
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        PlayerSkills s = skills();
        ClassData classes = classes();
        int pts = points();
        var player = Minecraft.getInstance().player;

        g.enableScissor(0, 20, width, height - 30);
        // Edges: from the centre to start nodes, then every link once.
        for (var e : nodes.entrySet()) {
            if (e.getValue().start()) line(g, 0, 0, e.getValue().x(), e.getValue().y(), s.rank(e.getKey()) > 0 ? EDGE_ON : EDGE_HALF);
        }
        for (var e : edges.entrySet()) {
            SkillNode a = nodes.get(e.getKey());
            if (a == null) continue;
            for (ResourceLocation bId : e.getValue()) {
                if (e.getKey().compareTo(bId) > 0) continue;
                SkillNode b = nodes.get(bId);
                if (b == null) continue;
                boolean ao = s.rank(e.getKey()) > 0, bo = s.rank(bId) > 0;
                line(g, a.x(), a.y(), b.x(), b.y(), ao && bo ? EDGE_ON : ao || bo ? EDGE_HALF : EDGE_OFF);
            }
        }
        // The centre.
        int cx = (int) sx(0), cy = (int) sy(0), cr = (int) Math.max(4, 8 * zoom);
        g.fill(cx - cr, cy - cr, cx + cr, cy + cr, 0xFFE0B84A);
        g.fill(cx - cr + 2, cy - cr + 2, cx + cr - 2, cy + cr - 2, 0xFF2A2218);
        // Region names.
        labels.forEach((skill, p) -> g.drawCenteredString(font, skill.displayName(), (int) sx(p[0]), (int) sy(p[1]) - 4, 0xFFFFFF));
        // Nodes.
        hovered = null;
        for (var e : nodes.entrySet()) {
            ResourceLocation id = e.getKey();
            SkillNode n = e.getValue();
            int x = (int) sx(n.x()), y = (int) sy(n.y()), h = (int) Math.max(3, half(n) * zoom);
            int rank = s.rank(id);
            var check = Skills.check(player, s, classes, pts, id, n);
            boolean classLocked = n.classId().map(c -> !classes.has(c)).orElse(false);
            Integer rgb = n.skill().color().getColor();
            int color = 0xFF000000 | (rgb == null ? 0xFFFFFF : rgb);
            int border = rank >= n.maxRank() ? 0xFFE0B84A : check == Skills.BuyResult.OK ? 0xFFFFFFFF
                    : classLocked ? 0xFF8A4FC8 : rank > 0 ? 0xFFB0B0B0 : 0xFF404850;
            int fill = rank > 0 ? color : check == Skills.BuyResult.OK ? dim(color, 0.45f) : 0xFF1A1E24;
            g.fill(x - h - 1, y - h - 1, x + h + 1, y + h + 1, border);
            g.fill(x - h, y - h, x + h, y + h, fill);
            if ("keystone".equals(n.look())) g.fill(x - h / 3, y - h / 3, x + h / 3, y + h / 3, border);
            if (n.maxRank() > 1 && zoom >= 1.0) {
                String r = rank + "/" + n.maxRank();
                g.pose().pushPose();
                g.pose().translate(x - font.width(r) * 0.3f, y + h + 2, 0);
                g.pose().scale(0.6f, 0.6f, 1);
                g.drawString(font, r, 0, 0, rank > 0 ? 0xFFE0B84A : 0xFF8A9098, true);
                g.pose().popPose();
            }
            if (Math.abs(mouseX - x) <= h + 1 && Math.abs(mouseY - y) <= h + 1) hovered = id;
        }
        g.disableScissor();

        // Header and footer.
        g.fill(0, 0, width, 20, 0xFF14181E);
        g.fill(0, 19, width, 20, 0xFFE0B84A);
        g.drawString(font, title, 8, 6, 0xFFFFFF);
        Component p = Component.translatable("codexforknowledge.skills.points", pts);
        g.drawString(font, p, width - 8 - font.width(p), 6, 0xFFD24A);
        int spent = 0;
        for (var e : s.nodes().entrySet()) {
            SkillNode n = nodes.get(e.getKey());
            if (n != null) spent += e.getValue() * dev.codexforknowledge.skills.Classes.effectiveCost(player, classes, n);
        }
        Component owned = Component.translatable("codexforknowledge.tree.owned", s.nodes().size(), spent);
        g.drawCenteredString(font, owned, width / 2, 6, 0xA0A8B0);
        g.drawCenteredString(font, Component.translatable("codexforknowledge.tree.help"), width / 2, height - 20, 0x808890);

        if (hovered != null) {
            SkillNode n = nodes.get(hovered);
            var check = Skills.check(player, s, classes, pts, hovered, n);
            List<Component> lines = new ArrayList<>();
            lines.add(SkillsScreen.tooltip(hovered, n, s.rank(hovered), check));
            n.classId().filter(c -> !classes.has(c)).ifPresent(c -> lines.add(Component.translatable("codexforknowledge.tree.class_locked",
                    Skills.classes(Minecraft.getInstance().level.registryAccess()).map(r -> r.get(c)).map(pc -> pc.title()).orElse(Component.literal(c.toString())),
                    n.classTier().name().toLowerCase(java.util.Locale.ROOT)).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)));
            g.renderTooltip(font, splitStyled(lines), mouseX, mouseY);
        }
    }

    /** Tooltips keep their colours: split the styled component on newlines. */
    private List<net.minecraft.util.FormattedCharSequence> splitStyled(List<Component> lines) {
        List<net.minecraft.util.FormattedCharSequence> out = new ArrayList<>();
        for (Component c : lines) {
            List<Component> parts = new ArrayList<>();
            final net.minecraft.network.chat.MutableComponent[] cur = {Component.empty()};
            c.visit((style, text) -> {
                String[] split = text.split("\n", -1);
                for (int i = 0; i < split.length; i++) {
                    if (i > 0) {
                        parts.add(cur[0]);
                        cur[0] = Component.empty();
                    }
                    if (!split[i].isEmpty()) cur[0].append(Component.literal(split[i]).withStyle(style));
                }
                return java.util.Optional.empty();
            }, net.minecraft.network.chat.Style.EMPTY);
            parts.add(cur[0]);
            for (Component part : parts) out.addAll(font.split(part, 260));
        }
        return out;
    }

    private static int dim(int argb, float f) {
        int r = (int) (((argb >> 16) & 0xFF) * f), gr = (int) (((argb >> 8) & 0xFF) * f), b = (int) ((argb & 0xFF) * f);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** A line made of small squares (GuiGraphics has no line primitive). */
    private void line(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        double ax = sx(x1), ay = sy(y1), bx = sx(x2), by = sy(y2);
        double len = Math.hypot(bx - ax, by - ay);
        int steps = Math.max(1, (int) len);
        int w = zoom >= 1.5 ? 1 : 0;
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(ax + (bx - ax) * i / steps), y = (int) Math.round(ay + (by - ay) * i / steps);
            g.fill(x - w, y - w, x + w + 1, y + w + 1, color);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && hovered != null) {
            PacketDistributor.sendToServer(new SkillActionPayload(SkillActionPayload.Action.BUY, hovered.toString()));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 || button == 1) {
            panX += dragX / zoom;
            panY += dragY / zoom;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        double before = zoom;
        zoom = Mth.clamp(zoom * (scrollY > 0 ? 1.15 : 1 / 1.15), 0.4, 3.0);
        // Keep the point under the cursor still.
        double wx = (mouseX - width / 2.0) / before - panX, wy = (mouseY - height / 2.0) / before - panY;
        panX = (mouseX - width / 2.0) / zoom - wx;
        panY = (mouseY - height / 2.0) / zoom - wy;
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, BG);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (SkillsKey.OPEN.matches(key, scan)) {
            minecraft.setScreen(null);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }
}
