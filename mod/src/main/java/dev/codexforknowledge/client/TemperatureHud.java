package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/**
 * Names the Tough As Nails temperature ("Neutral", or "Cold → Icy" while it is changing), because the gauge alone is
 * hard to read. With Xaero's Minimap it is a line under the map ({@link XaeroTemperatureLine}); without, a label above
 * the gauge. Tough As Nails is optional: its API is looked up by name and the label hides without it.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class TemperatureHud {
    /** Tough As Nails draws its 16x16 gauge at (width / 2 - 8, height - 52). */
    private static final int GAUGE_TOP = 52;

    private static boolean looked, available;
    private static Method enabled, data, level, target;

    private TemperatureHud() {}

    private static boolean lookup() {
        if (looked) return available;
        looked = true;
        try {
            Class<?> helper = Class.forName("toughasnails.api.temperature.TemperatureHelper");
            Class<?> temp = Class.forName("toughasnails.api.temperature.ITemperature");
            enabled = helper.getMethod("isTemperatureEnabled");
            data = helper.getMethod("getTemperatureData", Player.class);
            level = temp.getMethod("getLevel");
            target = temp.getMethod("getTargetLevel");
            available = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            available = false;
        }
        return available;
    }

    /** ICY, COLD, NEUTRAL, WARM or HOT, and where it is heading; null when there is nothing to show. */
    static String[] read(Player player) {
        if (!lookup()) return null;
        try {
            if (!(boolean) enabled.invoke(null)) return null;
            Object d = data.invoke(null, player);
            if (d == null) return null;
            Object now = level.invoke(d), next = target.invoke(d);
            if (now == null) return null;
            return new String[] {((Enum<?>) now).name(), next == null ? null : ((Enum<?>) next).name()};
        } catch (ReflectiveOperationException | RuntimeException e) {
            available = false; // API changed: stop trying
            return null;
        }
    }

    static Component name(String level) {
        ChatFormatting color = switch (level) {
            case "ICY" -> ChatFormatting.AQUA;
            case "COLD" -> ChatFormatting.BLUE;
            case "WARM" -> ChatFormatting.GOLD;
            case "HOT" -> ChatFormatting.RED;
            default -> ChatFormatting.GREEN;
        };
        return Component.translatable("codexforknowledge.temperature." + level.toLowerCase(Locale.ROOT)).withStyle(color);
    }

    @SubscribeEvent
    static void onRenderGui(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        Player player = mc.player;
        if (XaeroTemperatureLine.registered()) return; // shown under the minimap instead
        if (player == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
        String[] t = read(player);
        if (t == null) return;
        Component label = t[1] == null || t[1].equals(t[0]) ? name(t[0])
                : Component.empty().append(name(t[0])).append(Component.literal(" → ").withStyle(ChatFormatting.GRAY)).append(name(t[1]));
        var g = event.getGuiGraphics();
        var font = mc.font;
        float scale = 0.75f;
        int w = font.width(label);
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2f - w * scale / 2f, g.guiHeight() - GAUGE_TOP - 8, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, 0, 0, 0xFFFFFF, true);
        g.pose().popPose();
    }
}
