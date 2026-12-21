package dev.codexforknowledge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only entry point: never loaded on a dedicated server. Rendering, screens and EMI hooks live under client/. */
@Mod(value = CodexForKnowledge.MODID, dist = Dist.CLIENT)
public class CodexForKnowledgeClient {
    public CodexForKnowledgeClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
