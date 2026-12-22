package dev.codexforknowledge.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.codexforknowledge.CodexForKnowledge;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** K opens the skills screen (rebindable under Controls > Codex for Knowledge). */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class SkillsKey {
    public static final KeyMapping OPEN = new KeyMapping("key.codexforknowledge.skills", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K, "key.categories.codexforknowledge");

    private SkillsKey() {}

    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        while (OPEN.consumeClick()) {
            if (mc.player != null && mc.screen == null) mc.setScreen(new SkillsScreen());
        }
    }
}
