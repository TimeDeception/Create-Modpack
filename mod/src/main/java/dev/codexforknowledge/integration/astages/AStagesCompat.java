package dev.codexforknowledge.integration.astages;

import com.alessandro.astages.api.constant.AEventPhase;
import com.alessandro.astages.api.event.AddRestrictionEvent;
import com.alessandro.astages.api.holder.AHolder;
import com.alessandro.astages.api.util.AStagesUtils;
import com.alessandro.astages.infrastructure.integration.kubejs.util.KubeJSServerUtils;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.Config;
import dev.codexforknowledge.chapter.Chapter;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.KnowledgeIndex;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.knowledge.Stages;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Decision D1: AStages enforces what the Codex decides. Only loaded when AStages is installed.
 *
 * <ul>
 *   <li><b>Entry locks</b> (tier above Common): the entry's machines get an item lock (visible in EMI, can be carried
 *       and stored, cannot be placed or used); its vanilla-type recipes get recipe locks. Stage = {@link Stages#forEntry}.</li>
 *   <li><b>Chapter locks</b>: every loaded mod of a chapter later than {@code Config.currentChapter} gets a mod-wide
 *       item lock and recipe locks, except items and recipes that some knowledge entry teaches (those carry their own
 *       entry locks, so a Chapter One submodule can open a few items of a later-chapter mod). Guide items named in
 *       any entry's taught_by are exempt too, so a locked mod's guide can still be opened to start its submodule.</li>
 *   <li><b>Stages</b>: learning grants the entry's stage silently (the Codex shows its own message); forgetting removes
 *       it; on login the player's "codex." stages are rebuilt from saved knowledge.</li>
 * </ul>
 *
 * AStages clears its restrictions at the start of every (re)load and posts {@link AddRestrictionEvent} with
 * RELOAD_STARTED for code-defined ones; we register there. On the very first load the server object doesn't exist
 * yet, so registration happens at ServerStarted instead (before any player can join).
 */
public final class AStagesCompat {
    /** AStages recipe locks only work for vanilla recipe types (AStages wiki); others are gated by their machines. */
    private static final Set<RecipeType<?>> SUPPORTED_RECIPE_TYPES = Set.of(RecipeType.CRAFTING, RecipeType.SMELTING,
            RecipeType.BLASTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING, RecipeType.SMITHING, RecipeType.STONECUTTING);
    private static final String ID = "codexforknowledge/";

    /** What the last registration produced; read by game tests and the /codex locks command. */
    public record Report(int entryItemLocks, int entryRecipeLocks, int chapterModLocks, int chapterRecipeLocks, int skippedRecipes, int exemptItems,
                         int gateModLocks, int gateRecipeLocks) {}

    private static volatile boolean registered;
    private static volatile Report lastReport = new Report(0, 0, 0, 0, 0, 0, 0, 0);

    private AStagesCompat() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(AStagesCompat::onAddRestrictions);
        NeoForge.EVENT_BUS.addListener(AStagesCompat::onServerStarted);
        NeoForge.EVENT_BUS.addListener(AStagesCompat::onLogin);
        Knowledge.addListener((player, id, learned) -> {
            if (learned) KubeJSServerUtils.addStageToPlayer(player, Stages.forEntry(id), false, false, false);
            else KubeJSServerUtils.removeStageFromPlayer(player, Stages.forEntry(id), false, false, false);
            reconcileItems(player);
        });
        dev.codexforknowledge.research.Research.addListener((player, item, first) -> {
            if (first) splitStudied(player.server, item);
            else reconcileItems(player);
        });
        CodexForKnowledge.LOGGER.info("AStages integration enabled");
    }

    public static boolean hasStage(ServerPlayer player, String stage) {
        return KubeJSServerUtils.playerHasStage(player, stage);
    }

    /** Adds a stage (silently). Returns true when the player didn't have it. */
    public static boolean grantStage(ServerPlayer player, String stage) {
        if (KubeJSServerUtils.playerHasStage(player, stage)) return false;
        KubeJSServerUtils.addStageToPlayer(player, stage, false, false, false);
        return true;
    }

        public static Report lastReport() {
        return lastReport;
    }

    private static void onAddRestrictions(AddRestrictionEvent event) {
        if (event.getEventPhase() != AEventPhase.RELOAD_STARTED) return;
        registered = false;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) register(server);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        if (!registered) register(event.getServer());
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) reconcile(player);
    }

    /** Make the player's "codex." entry stages match their saved knowledge (data or saves may have changed). */
    public static void reconcile(ServerPlayer player) {
        Set<String> wanted = Knowledge.of(player).learned().stream().map(Stages::forEntry).collect(Collectors.toSet());
        Set<String> have = AStagesUtils.getStages(AHolder.player(player)).stream()
                .filter(s -> s.startsWith(Stages.PREFIX) && !s.startsWith(Stages.CHAPTER_PREFIX) && !s.startsWith(Stages.ITEM_PREFIX))
                .collect(Collectors.toSet());
        Set<String> add = new HashSet<>(wanted);
        add.removeAll(have);
        Set<String> remove = new HashSet<>(have);
        remove.removeAll(wanted);
        if (!add.isEmpty()) KubeJSServerUtils.addStagesToPlayer(player, add, false, false, false);
        if (!remove.isEmpty()) KubeJSServerUtils.removeStagesFromPlayer(player, remove, false, false, false);
        reconcileItems(player);
    }

    /**
     * Item stages: an item someone studied has its own lock (see {@link #splitStudied}); its stage belongs to everyone
     * who studied it or knows the entry that gates its mod.
     */
    public static void reconcileItems(ServerPlayer player) {
        Set<ResourceLocation> anywhere = dev.codexforknowledge.research.StudiedItems.get(player.server).items();
        Set<String> wanted = new HashSet<>();
        if (!anywhere.isEmpty()) {
            Map<String, ResourceLocation> gates = gateEntries(KnowledgeEntries.all(player.registryAccess()));
            var mine = dev.codexforknowledge.research.Research.of(player).studied();
            var known = Knowledge.of(player).learned();
            for (ResourceLocation item : anywhere) {
                ResourceLocation gate = gates.get(item.getNamespace());
                if (mine.contains(item) || (gate != null && known.contains(gate))) wanted.add(Stages.forItem(item));
            }
        }
        Set<String> have = AStagesUtils.getStages(AHolder.player(player)).stream()
                .filter(s -> s.startsWith(Stages.ITEM_PREFIX)).collect(Collectors.toSet());
        Set<String> add = new HashSet<>(wanted);
        add.removeAll(have);
        Set<String> remove = new HashSet<>(have);
        remove.removeAll(wanted);
        if (!add.isEmpty()) KubeJSServerUtils.addStagesToPlayer(player, add, false, false, false);
        if (!remove.isEmpty()) KubeJSServerUtils.removeStagesFromPlayer(player, remove, false, false, false);
    }

    /** Mod id -> the (non-Common) entry that gates it. */
    static Map<String, ResourceLocation> gateEntries(Map<ResourceLocation, KnowledgeEntry> entries) {
        Map<String, ResourceLocation> out = new HashMap<>();
        entries.forEach((id, e) -> {
            if (!e.tier().knownByDefault()) e.gates().forEach(mod -> out.putIfAbsent(mod, id));
        });
        return out;
    }

    static synchronized void register(MinecraftServer server) {
        var access = server.registryAccess();
        Map<ResourceLocation, KnowledgeEntry> entries = KnowledgeEntries.all(access);
        var recipes = server.getRecipeManager().getRecipes();
        Map<ResourceLocation, RecipeHolder<?>> recipesById = recipes.stream()
                .collect(Collectors.toMap(RecipeHolder::id, r -> r, (a, b) -> a));
        KnowledgeIndex index = KnowledgeIndex.build(entries, recipes);

        // Recipes that some entry teaches, or that make an entry's materials: exempt from chapter-wide locks.
        Set<ResourceLocation> taughtRecipes = new HashSet<>(LockRules.materialRecipes(entries, recipes, access));
        Map<ResourceLocation, List<ResourceLocation>> recipesByEntry = new HashMap<>();
        for (var r : recipes) {
            for (ResourceLocation entryId : index.entriesFor(r.id())) {
                recipesByEntry.computeIfAbsent(entryId, k -> new ArrayList<>()).add(r.id());
                taughtRecipes.add(r.id());
            }
        }

        Set<Item> taughtItems = new HashSet<>(exemptItems(entries));
        int itemLocks = 0, recipeLocks = 0, modLocks = 0, modRecipeLocks = 0, skipped = 0, exempted = 0;
        for (var e : entries.entrySet()) {
            ResourceLocation id = e.getKey();
            KnowledgeEntry entry = e.getValue();
            List<Item> machines = items(entry.machines());
            if (entry.tier().knownByDefault()) continue; // Common: never locked
            String stage = Stages.forEntry(id);
            String base = ID + "entry/" + id.getNamespace() + "/" + id.getPath();
            if (!machines.isEmpty()) {
                var r = KubeJSServerUtils.addRestrictionForItem(base, stage, machines.toArray(Item[]::new));
                r.showInRecipeViewer();
                r.allowPickup();
                r.allowInventoryStorage();
                r.allowContainerStorage();
                r.allowMining();
                itemLocks++;
            }
            var byType = groupByType(recipesByEntry.getOrDefault(id, List.of()), recipesById);
            skipped += byType.skipped;
            for (var t : byType.groups.entrySet()) {
                KubeJSServerUtils.addRestrictionForRecipe(base + "/" + typeName(t.getKey()), stage, t.getKey(),
                        t.getValue().toArray(ResourceLocation[]::new));
                recipeLocks++;
            }
        }

        // Gates: a whole mod waits for one entry (Create add-ons in Chapter One). Same shape as a chapter lock, but the
        // stage is the entry's, and its ore and world blocks can still be mined. Items studied at a Research Table get
        // their own lock instead (see splitStudied).
        int gateLocks = 0, gateRecipeLocks = 0;
        GateContext ctx = new GateContext(recipes, recipesById, taughtRecipes, taughtItems,
                LockRules.gatedRecipeResults(entries, recipes, access), dev.codexforknowledge.research.StudiedItems.get(server).items());
        for (var e : entries.entrySet()) {
            KnowledgeEntry entry = e.getValue();
            if (entry.tier().knownByDefault() || entry.gates().isEmpty()) continue;
            String stage = Stages.forEntry(e.getKey());
            for (String mod : entry.gates()) {
                if (!ModList.get().isLoaded(mod)) continue;
                var made = registerGate(mod, stage, ctx);
                exempted += made.exempted();
                gateLocks++;
                gateRecipeLocks += made.recipeLocks();
            }
        }

        int current = currentChapter();
        for (var chapterEntry : chapters(server).entrySet()) {
            Chapter chapter = chapterEntry.getValue();
            if (chapter.number() <= current) continue;
            String stage = Stages.forChapter(chapter.number());
            for (String mod : chapter.mods()) {
                if (!ModList.get().isLoaded(mod)) continue;
                String base = ID + "chapter/" + chapter.number() + "/" + mod;
                Item[] exempt = taughtItems.stream()
                        .filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(mod)).toArray(Item[]::new);
                var r = KubeJSServerUtils.addRestrictionForMod(base, stage, mod);
                if (exempt.length > 0) r.ignoreItems(exempt);
                exempted += exempt.length;
                r.showInRecipeViewer();
                r.allowPickup();
                r.allowInventoryStorage();
                r.allowContainerStorage();
                modLocks++;
                List<ResourceLocation> modRecipes = recipes.stream().map(RecipeHolder::id)
                        .filter(rid -> rid.getNamespace().equals(mod) && !taughtRecipes.contains(rid)).toList();
                var byType = groupByType(modRecipes, recipesById);
                for (var t : byType.groups.entrySet()) {
                    KubeJSServerUtils.addRestrictionForRecipe(base + "/" + typeName(t.getKey()), stage, t.getKey(),
                            t.getValue().toArray(ResourceLocation[]::new));
                    modRecipeLocks++;
                }
            }
        }

        registered = true;
        lastReport = new Report(itemLocks, recipeLocks, modLocks, modRecipeLocks, skipped, exempted, gateLocks, gateRecipeLocks);
        CodexForKnowledge.LOGGER.info("AStages locks: {} gated mods ({} recipe locks)", gateLocks, gateRecipeLocks);
        CodexForKnowledge.LOGGER.info("AStages locks: {} entry item locks, {} entry recipe locks, {} chapter mod locks "
                + "(current chapter {}), {} chapter recipe locks, {} items exempted (taught or guides); {} entry recipes are "
                + "non-vanilla types (gated by their machines)", itemLocks, recipeLocks, modLocks, current, modRecipeLocks, exempted, skipped);
    }

    private record GateContext(Collection<RecipeHolder<?>> recipes, Map<ResourceLocation, RecipeHolder<?>> recipesById,
                               Set<ResourceLocation> taughtRecipes, Set<Item> taughtItems, Map<ResourceLocation, Item> results,
                               Set<ResourceLocation> studiedAnywhere) {}

    /** What one gate registered: for counting, and for telling clients at runtime. */
    private record Gate(List<com.alessandro.astages.engine.server.restriction.item.ABaseItemRestriction<?, ?>> items,
                        List<com.alessandro.astages.engine.server.restriction.recipe.ARecipeRestriction> recipes, int exempted, int recipeLocks) {}

    private static Gate registerGate(String mod, String stage, GateContext ctx) {
        String base = ID + "gate/" + mod;
        List<Item> studied = new ArrayList<>();
        for (ResourceLocation id : ctx.studiedAnywhere()) {
            if (!id.getNamespace().equals(mod)) continue;
            BuiltInRegistries.ITEM.getOptional(id).filter(i -> !ctx.taughtItems().contains(i)).ifPresent(studied::add);
        }
        Set<Item> studiedSet = new HashSet<>(studied);
        List<Item> exempt = new ArrayList<>(studied);
        ctx.taughtItems().stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getNamespace().equals(mod)).forEach(exempt::add);
        List<com.alessandro.astages.engine.server.restriction.item.ABaseItemRestriction<?, ?>> itemLocks = new ArrayList<>();
        List<com.alessandro.astages.engine.server.restriction.recipe.ARecipeRestriction> recipeLocks = new ArrayList<>();

        var r = KubeJSServerUtils.addRestrictionForMod(base, stage, mod);
        if (!exempt.isEmpty()) r.ignoreItems(exempt.toArray(Item[]::new));
        r.showInRecipeViewer();
        r.allowPickup();
        r.allowInventoryStorage();
        r.allowContainerStorage();
        r.allowMining();
        itemLocks.add(r);
        List<ResourceLocation> modRecipes = ctx.recipes().stream().map(RecipeHolder::id)
                .filter(rid -> rid.getNamespace().equals(mod) && !ctx.taughtRecipes().contains(rid)).toList();
        Map<Item, List<ResourceLocation>> byStudied = new HashMap<>();
        List<ResourceLocation> gated = new ArrayList<>();
        for (ResourceLocation rid : modRecipes) {
            Item result = ctx.results().get(rid);
            if (result != null && studiedSet.contains(result)) byStudied.computeIfAbsent(result, k -> new ArrayList<>()).add(rid);
            else gated.add(rid);
        }
        for (var t : groupByType(gated, ctx.recipesById()).groups.entrySet()) {
            recipeLocks.add(KubeJSServerUtils.addRestrictionForRecipe(base + "/" + typeName(t.getKey()), stage, t.getKey(),
                    t.getValue().toArray(ResourceLocation[]::new)));
        }
        // Each studied item: its own lock and recipes, opened by its own stage.
        for (Item item : studied) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            String ib = studiedId(id);
            String itemStage = Stages.forItem(id);
            var ir = KubeJSServerUtils.addRestrictionForItem(ib, itemStage, item);
            ir.showInRecipeViewer();
            ir.allowPickup();
            ir.allowInventoryStorage();
            ir.allowContainerStorage();
            ir.allowMining();
            itemLocks.add(ir);
            for (var t : groupByType(byStudied.getOrDefault(item, List.of()), ctx.recipesById()).groups.entrySet()) {
                recipeLocks.add(KubeJSServerUtils.addRestrictionForRecipe(ib + "/" + typeName(t.getKey()), itemStage, t.getKey(),
                        t.getValue().toArray(ResourceLocation[]::new)));
            }
        }
        return new Gate(itemLocks, recipeLocks, exempt.size(), recipeLocks.size());
    }

    private static String studiedId(ResourceLocation item) {
        return ID + "studied/" + item.getNamespace() + "/" + item.getPath();
    }

    /**
     * The first time anyone studies a gated item: rebuild its mod's gate with that item split off (its own lock and
     * stage), tell every client, and hand out the item's stage. Runs between reloads, so it changes AStages' live
     * restrictions directly (remove, add, recalculate caches, sync), the same steps AStages takes for a reload.
     */
    public static synchronized void splitStudied(MinecraftServer server, ResourceLocation itemId) {
        var access = server.registryAccess();
        Map<ResourceLocation, KnowledgeEntry> entries = KnowledgeEntries.all(access);
        String mod = itemId.getNamespace();
        ResourceLocation gate = gateEntries(entries).get(mod);
        if (gate != null && ModList.get().isLoaded(mod) && registered) {
            var recipes = server.getRecipeManager().getRecipes();
            Map<ResourceLocation, RecipeHolder<?>> recipesById = recipes.stream()
                    .collect(Collectors.toMap(RecipeHolder::id, r -> r, (a, b) -> a));
            KnowledgeIndex index = KnowledgeIndex.build(entries, recipes);
            Set<ResourceLocation> taughtRecipes = new HashSet<>(LockRules.materialRecipes(entries, recipes, access));
            for (var r : recipes) if (!index.entriesFor(r.id()).isEmpty()) taughtRecipes.add(r.id());
            Set<ResourceLocation> anywhere = dev.codexforknowledge.research.StudiedItems.get(server).items();
            GateContext ctx = new GateContext(recipes, recipesById, taughtRecipes, new HashSet<>(exemptItems(entries)),
                    LockRules.gatedRecipeResults(entries, recipes, access), anywhere);

            var items = com.alessandro.astages.engine.ARestrictionManager.ITEM_INSTANCE;
            var recipeManager = com.alessandro.astages.engine.ARestrictionManager.RECIPE_INSTANCE;
            String base = ID + "gate/" + mod;
            items.removeRestriction(base);
            for (RecipeType<?> type : SUPPORTED_RECIPE_TYPES) recipeManager.removeRestriction(base + "/" + typeName(type));
            for (ResourceLocation id : anywhere) {
                if (!id.getNamespace().equals(mod)) continue;
                items.removeRestriction(studiedId(id));
                for (RecipeType<?> type : SUPPORTED_RECIPE_TYPES) recipeManager.removeRestriction(studiedId(id) + "/" + typeName(type));
            }
            Gate made = registerGate(mod, Stages.forEntry(gate), ctx);
            made.items().forEach(items::recalculateCaches);
            try {
                for (var r : made.items()) {
                    if (r instanceof com.alessandro.astages.engine.server.restriction.item.AItemModRestriction m) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(
                                new com.alessandro.astages.infrastructure.networking.packet.item.SyncItemModS2C(m));
                    } else if (r instanceof com.alessandro.astages.engine.server.restriction.item.AItemRestriction i) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(
                                new com.alessandro.astages.infrastructure.networking.packet.item.SyncItemS2C(i));
                    }
                }
                for (var r : made.recipes()) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(
                            new com.alessandro.astages.infrastructure.networking.packet.recipe.SyncRecipeS2C(r));
                }
            } catch (RuntimeException noClient) {
                CodexForKnowledge.LOGGER.debug("AStages client sync skipped: {}", noClient.toString());
            }
            CodexForKnowledge.LOGGER.info("AStages: {} studied, split off the {} gate", itemId, mod);
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) reconcileItems(p);
    }

    /** Items exempt from chapter-wide mod locks; see {@link LockRules#exemptItems}. */
    public static Set<Item> exemptItems(Map<ResourceLocation, KnowledgeEntry> entries) {
        return LockRules.exemptItems(entries);
    }

    private record Grouped(Map<RecipeType<?>, List<ResourceLocation>> groups, int skipped) {}

    private static Grouped groupByType(List<ResourceLocation> ids, Map<ResourceLocation, RecipeHolder<?>> byId) {
        Map<RecipeType<?>, List<ResourceLocation>> groups = new HashMap<>();
        int skipped = 0;
        for (ResourceLocation rid : ids) {
            RecipeHolder<?> holder = byId.get(rid);
            if (holder == null) continue;
            RecipeType<?> type = holder.value().getType();
            if (SUPPORTED_RECIPE_TYPES.contains(type)) groups.computeIfAbsent(type, k -> new ArrayList<>()).add(rid);
            else skipped++;
        }
        return new Grouped(groups, skipped);
    }

    private static String typeName(RecipeType<?> type) {
        var key = BuiltInRegistries.RECIPE_TYPE.getKey(type);
        return key == null ? "unknown" : key.getPath();
    }

    private static List<Item> items(List<ResourceLocation> ids) {
        List<Item> out = new ArrayList<>();
        for (ResourceLocation rl : ids) {
            BuiltInRegistries.ITEM.getOptional(rl).ifPresentOrElse(out::add,
                    () -> CodexForKnowledge.LOGGER.warn("Knowledge entry names unknown machine item {}", rl));
        }
        return out;
    }

    private static Map<ResourceLocation, Chapter> chapters(MinecraftServer server) {
        return server.registryAccess().registry(ModRegistries.CHAPTER)
                .map(r -> r.entrySet().stream().collect(Collectors.toMap(e -> e.getKey().location(), Map.Entry::getValue)))
                .orElse(Map.of());
    }

    private static int currentChapter() {
        try {
            return Config.CURRENT_CHAPTER.get();
        } catch (IllegalStateException notLoadedYet) {
            return Config.CURRENT_CHAPTER.getDefault();
        }
    }
}
