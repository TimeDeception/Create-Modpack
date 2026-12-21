package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.chapter.Chapter;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * Data-pack registries. Knowledge entries are loaded per world from data packs (mod jars, the pack's KubeJS data
 * folder, world datapacks) and synced to clients on join. Changing them needs a world reload or rejoin, not /reload.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class ModRegistries {
    public static final ResourceKey<Registry<KnowledgeEntry>> KNOWLEDGE =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("knowledge"));

    public static final ResourceKey<Registry<Chapter>> CHAPTER =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("chapter"));

    private ModRegistries() {}

    @SubscribeEvent
    static void newRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(KNOWLEDGE, KnowledgeEntry.CODEC, KnowledgeEntry.CODEC); // 3rd arg = network codec: synced
        event.dataPackRegistry(CHAPTER, Chapter.CODEC, Chapter.CODEC);
    }
}
