package dev.codexforknowledge.mastery;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

/** Per mod: the items any loaded recipe produces. Cached; cleared when data packs reload. */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class CraftableItems {
    private static volatile Map<String, Set<Item>> byMod;

    private CraftableItems() {}

    @SubscribeEvent
    static void onReload(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) byMod = null; // null player = a full /reload, not a single join
    }

    public static Set<Item> of(MinecraftServer server, String mod) {
        var map = byMod;
        if (map == null) {
            map = new HashMap<>();
            for (var holder : server.getRecipeManager().getRecipes()) {
                try {
                    var result = holder.value().getResultItem(server.registryAccess());
                    if (result.isEmpty()) continue;
                    var item = result.getItem();
                    map.computeIfAbsent(BuiltInRegistries.ITEM.getKey(item).getNamespace(), k -> new HashSet<>()).add(item);
                } catch (RuntimeException badRecipe) {
                    // some mods' special recipes can't report a result without inputs; skip them
                }
            }
            byMod = map;
        }
        return map.getOrDefault(mod, Set.of());
    }
}
