package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.knowledge.Stages;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;

/**
 * Client view of {@link LockRules}: what the local player may not use yet, and why. The data part (entries, recipe
 * index, chapters) is cached and rebuilt when recipes arrive; knowledge, config and stages are read live, so a newly
 * learned Codex shows immediately in EMI and tooltips.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class ClientLocks {
    private static volatile LockRules.World world;

    private ClientLocks() {}

    @SubscribeEvent
    static void onRecipes(RecipesUpdatedEvent event) {
        world = null; // rebuilt lazily with the new recipes
    }

    @SubscribeEvent
    static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        world = null;
    }

    public static Optional<LockRules.Lock> recipe(ResourceLocation recipeId) {
        var w = world();
        var p = player();
        return w == null || p == null ? Optional.empty() : LockRules.recipe(recipeId, w, p);
    }

    public static Optional<LockRules.Lock> item(Item item) {
        var w = world();
        var p = player();
        return w == null || p == null ? Optional.empty() : LockRules.item(item, w, p);
    }

    /** One line for debugging: is the lock data built, and are locks on. */
    public static String status() {
        var w = world();
        var p = player();
        return "(world " + (w == null ? "not built" : w.entries().size() + " entries, " + w.machineRecipes().size() + " machine recipes")
                + ", player " + (p == null ? "not ready" : (p.enabled() ? "locks on" : "locks OFF (lockRecipes false or no AStages)")) + ")";
    }

    private static LockRules.World world() {
        var w = world;
        if (w != null) return w;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.getConnection() == null) return null;
        var access = mc.level.registryAccess();
        var chapters = access.registry(ModRegistries.CHAPTER).map(r -> r.stream().toList()).orElse(List.of());
        w = LockRules.World.build(KnowledgeEntries.all(access), chapters, mc.getConnection().getRecipeManager().getRecipes(), access);
        world = w;
        return w;
    }

    private static LockRules.Player player() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        boolean astages = ModList.get().isLoaded("astages");
        int current;
        boolean enabled;
        try {
            current = Config.CURRENT_CHAPTER.get();
            enabled = Config.LOCK_RECIPES.get();
        } catch (IllegalStateException serverConfigNotSyncedYet) {
            return null;
        }
        return new LockRules.Player(Knowledge.of(mc.player).learned(), current,
                n -> !astages || dev.codexforknowledge.integration.astages.AStagesClientBridge.hasStage(Stages.forChapter(n)),
                enabled && astages); // without AStages nothing is enforced, so nothing is shown as locked
    }
}
