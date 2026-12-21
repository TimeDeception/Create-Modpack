package dev.codexforknowledge.datagen;

import dev.codexforknowledge.CodexForKnowledge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/** ./gradlew runData writes into src/generated/resources (committed; never edit those files by hand). */
@EventBusSubscriber(modid = CodexForKnowledge.MODID) // GatherDataEvent is a mod-bus event; NeoForge 21.1 routes it automatically
public final class ModDataGen {
    private ModDataGen() {}

    @SubscribeEvent
    static void gather(GatherDataEvent event) {
        var gen = event.getGenerator();
        var output = gen.getPackOutput();
        gen.addProvider(event.includeClient(), new ModLanguageProvider(output));
        gen.addProvider(event.includeClient(), new ModItemModelProvider(output, event.getExistingFileHelper()));
    }
}
