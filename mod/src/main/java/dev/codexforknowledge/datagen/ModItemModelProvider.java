package dev.codexforknowledge.datagen;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper files) {
        super(output, CodexForKnowledge.MODID, files);
    }

    @Override
    protected void registerModels() {
        basicItem(ModItems.CODEX.get()); // textures/item/codex.png
        basicItem(ModItems.CODEX_GUIDE.get()); // textures/item/codex_guide.png
        basicItem(ModItems.ROUGH_GEM.get());
        ModItems.GEMS.values().forEach(g -> basicItem(g.get())); // textures/item/gem_<name>.png
        basicItem(ModItems.CHIP.get());
        ModItems.MODULES.values().forEach(m -> basicItem(m.get())); // textures/item/<name>_module.png
    }
}
