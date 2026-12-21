package dev.codexforknowledge.knowledge;

import dev.codexforknowledge.CodexForKnowledge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Logs what was loaded, so a pack author can see at a glance whether their knowledge files were picked up. */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class KnowledgeLifecycle {
    private KnowledgeLifecycle() {}

    @SubscribeEvent
    static void onServerStarted(ServerStartedEvent event) {
        var all = KnowledgeEntries.all(event.getServer().registryAccess());
        long guides = all.values().stream().filter(e -> !e.taughtBy().isEmpty()).count();
        var index = KnowledgeIndex.build(all, event.getServer().getRecipeManager().getRecipes());
        CodexForKnowledge.LOGGER.info("Loaded {} knowledge entries ({} taught by guide books) covering {} recipes: {}",
                all.size(), guides, index.size(), all.keySet().stream().map(Object::toString).sorted().toList());
    }
}
