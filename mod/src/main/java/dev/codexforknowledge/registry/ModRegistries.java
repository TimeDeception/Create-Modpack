package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.chapter.Chapter;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.starter.StarterKit;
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

    /** Server-only (not synced): what new players receive. */
    public static final ResourceKey<Registry<StarterKit>> STARTER_KIT =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("starter_kit"));

    public static final ResourceKey<Registry<dev.codexforknowledge.skills.SkillNode>> SKILL_NODE =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("skill_node"));

    public static final ResourceKey<Registry<dev.codexforknowledge.skills.PlayerClass>> PLAYER_CLASS =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("class"));

    public static final ResourceKey<Registry<dev.codexforknowledge.food.FoodEffect>> FOOD_EFFECT =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("food_effect"));

    public static final ResourceKey<Registry<dev.codexforknowledge.economy.Commission>> COMMISSION =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("commission"));

    public static final ResourceKey<Registry<dev.codexforknowledge.economy.ShopOffer>> SHOP_OFFER =
            ResourceKey.createRegistryKey(CodexForKnowledge.id("shop_offer"));

    private ModRegistries() {}

    @SubscribeEvent
    static void newRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(KNOWLEDGE, KnowledgeEntry.CODEC, KnowledgeEntry.CODEC); // 3rd arg = network codec: synced
        event.dataPackRegistry(CHAPTER, Chapter.CODEC, Chapter.CODEC);
        event.dataPackRegistry(STARTER_KIT, StarterKit.CODEC); // no network codec: stays on the server
        event.dataPackRegistry(SKILL_NODE, dev.codexforknowledge.skills.SkillNode.CODEC, dev.codexforknowledge.skills.SkillNode.CODEC);
        event.dataPackRegistry(FOOD_EFFECT, dev.codexforknowledge.food.FoodEffect.CODEC, dev.codexforknowledge.food.FoodEffect.CODEC);
        event.dataPackRegistry(COMMISSION, dev.codexforknowledge.economy.Commission.CODEC, dev.codexforknowledge.economy.Commission.CODEC);
        event.dataPackRegistry(SHOP_OFFER, dev.codexforknowledge.economy.ShopOffer.CODEC, dev.codexforknowledge.economy.ShopOffer.CODEC);
        event.dataPackRegistry(PLAYER_CLASS, dev.codexforknowledge.skills.PlayerClass.CODEC, dev.codexforknowledge.skills.PlayerClass.CODEC);
    }
}
