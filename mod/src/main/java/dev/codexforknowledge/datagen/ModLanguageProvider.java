package dev.codexforknowledge.datagen;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** English strings. Every user-facing text key lives here so nothing ships untranslated. */
public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, CodexForKnowledge.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModItems.CODEX.get(), "Codex");
        add("itemGroup." + CodexForKnowledge.MODID, "Codex for Knowledge");

        add("commands." + CodexForKnowledge.MODID + ".ping", "Codex for Knowledge %s is ready");
        add("commands." + CodexForKnowledge.MODID + ".list", "%s knows %s entries: %s");
        add("commands." + CodexForKnowledge.MODID + ".learn", "Learned %s: %s of %s player(s) changed");
        add("commands." + CodexForKnowledge.MODID + ".forget", "Forgot %s: %s of %s player(s) changed");

        add(CodexForKnowledge.MODID + ".configuration.title", "Codex for Knowledge");
        add(CodexForKnowledge.MODID + ".configuration.lockRecipes", "Lock recipes until learned");

        add(CodexForKnowledge.MODID + ".emi.locked", "Locked");
        add(CodexForKnowledge.MODID + ".emi.locked.hint", "Learn it from a Codex");
    }
}
