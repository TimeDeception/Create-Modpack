package dev.codexforknowledge.research;

import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.knowledge.Stages;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/** The server's copy of {@link LockRules.World}, rebuilt when recipes reload (a new RecipeManager). */
public final class ServerLocks {
    private static volatile Object key;
    private static volatile LockRules.World world;

    /** Game tests: a world to use instead of the server's data. */
    public static volatile LockRules.World testWorld;

    private ServerLocks() {}

    public static LockRules.World world(MinecraftServer server) {
        if (testWorld != null) return testWorld;
        Object k = server.getRecipeManager();
        LockRules.World w = world;
        if (w != null && key == k) return w;
        var access = server.registryAccess();
        var chapters = access.registry(ModRegistries.CHAPTER).map(r -> r.stream().toList()).orElse(List.of());
        w = LockRules.World.build(KnowledgeEntries.all(access), chapters, server.getRecipeManager().getRecipes(), access);
        world = w;
        key = k;
        return w;
    }

    public static LockRules.Player player(ServerPlayer player) {
        int current;
        boolean enabled;
        try {
            current = Config.CURRENT_CHAPTER.get();
            enabled = Config.LOCK_RECIPES.get();
        } catch (IllegalStateException notLoaded) {
            current = Config.CURRENT_CHAPTER.getDefault();
            enabled = Config.LOCK_RECIPES.getDefault();
        }
        boolean astages = ModList.get().isLoaded("astages");
        return new LockRules.Player(Knowledge.of(player).learned(), current,
                n -> !astages || dev.codexforknowledge.integration.astages.AStagesCompat.hasStage(player, Stages.forChapter(n)),
                enabled, Research.of(player).studied());
    }
}
