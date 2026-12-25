package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * The temperature as one of Xaero's minimap info lines (toggle it in Xaero's Info Display settings). Built by
 * reflection so the mod needs neither Xaero's Minimap nor Tough As Nails; if Xaero changes, {@link TemperatureHud}
 * falls back to the label above the hotbar.
 */
public final class XaeroTemperatureLine {
    private static boolean registered;

    private XaeroTemperatureLine() {}

    public static boolean registered() {
        return registered;
    }

    /** Called from the end of Xaero's BuiltInInfoDisplays static init, so its list is still open for additions. */
    @SuppressWarnings("unchecked")
    public static void register() {
        try {
            Class<?> builtIn = Class.forName("xaero.hud.minimap.info.BuiltInInfoDisplays");
            Field allField = builtIn.getDeclaredField("ALL");
            allField.setAccessible(true);
            List<Object> all = (List<Object>) allField.get(null);

            Class<?> builderType = Class.forName("xaero.hud.minimap.info.InfoDisplay$Builder");
            Class<?> codecType = Class.forName("xaero.lib.common.config.option.value.io.serialization.ConfigValueIOCodec");
            Class<?> widgetType = Class.forName("xaero.hud.minimap.info.widget.InfoDisplayWidgetFactory");
            Class<?> compilerHook = Class.forName("xaero.hud.minimap.info.render.compile.InfoDisplayOnCompile");
            Object codec = Class.forName("xaero.lib.common.config.option.value.io.serialization.BuiltInConfigValueIOCodecs")
                    .getField("BOOLEAN").get(null);
            Object offOn = Class.forName("xaero.hud.minimap.info.widget.InfoDisplayCommonWidgetFactories").getField("OFF_ON").get(null);

            Object onCompile = Proxy.newProxyInstance(XaeroTemperatureLine.class.getClassLoader(), new Class<?>[] {compilerHook},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "onCompile" -> {
                            compile(args[0], args[1]);
                            yield null;
                        }
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        case "toString" -> "codexforknowledge temperature line";
                        default -> null;
                    });

            Object b = builderType.getMethod("begin").invoke(null);
            builderType.getMethod("setId", String.class).invoke(b, CodexForKnowledge.MODID + "_temperature");
            builderType.getMethod("setName", Component.class).invoke(b, Component.translatable("codexforknowledge.temperature.info_display"));
            builderType.getMethod("setDefaultState", Object.class).invoke(b, Boolean.TRUE);
            builderType.getMethod("setCodec", codecType).invoke(b, codec);
            builderType.getMethod("setWidgetFactory", widgetType).invoke(b, offOn);
            builderType.getMethod("setCompiler", compilerHook).invoke(b, onCompile);
            builderType.getMethod("setDestination", Consumer.class).invoke(b, (Consumer<Object>) all::add);
            builderType.getMethod("build").invoke(b);
            registered = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            CodexForKnowledge.LOGGER.warn("Could not add the temperature line to Xaero's minimap; using the hotbar label", e);
        }
    }

    private static Method effectiveState, addLine;

    private static void compile(Object display, Object compiler) throws ReflectiveOperationException {
        if (effectiveState == null) effectiveState = display.getClass().getMethod("getEffectiveState");
        if (!Boolean.TRUE.equals(effectiveState.invoke(display))) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        String[] t = TemperatureHud.read(player);
        if (t == null) return;
        if (addLine == null) addLine = compiler.getClass().getMethod("addLine", Component.class);
        addLine.invoke(compiler, line(t));
    }

    static Component line(String[] t) {
        var label = Component.translatable("codexforknowledge.temperature.label").withStyle(ChatFormatting.WHITE).append(" ")
                .append(TemperatureHud.name(t[0]));
        if (t[1] != null && !t[1].equals(t[0])) {
            label.append(Component.literal(" → ").withStyle(ChatFormatting.GRAY)).append(TemperatureHud.name(t[1]));
        }
        return label;
    }
}
