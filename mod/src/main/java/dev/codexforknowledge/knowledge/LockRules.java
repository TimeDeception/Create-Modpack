package dev.codexforknowledge.knowledge;

import dev.codexforknowledge.chapter.Chapter;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * The single definition of "is this locked for this player, and why". The server's AStages locks
 * (integration/astages) and the client's hints (EMI overlay, tooltips) both follow these rules, so what a player is
 * shown always matches what is enforced. Pure logic: no client or AStages classes, so it is game-testable.
 */
public final class LockRules {
    private LockRules() {}

    /** Why something is locked. */
    public sealed interface Lock permits EntryLock, ChapterLock {}

    /** Needs a knowledge entry the player hasn't learned. */
    public record EntryLock(ResourceLocation entryId, KnowledgeEntry entry) implements Lock {
        public Component title() {
            return entry.displayName(entryId);
        }
    }

    /** Belongs to a mod of a chapter that isn't open yet. */
    public record ChapterLock(Chapter chapter) implements Lock {
        public Component title() {
            return Component.translatable("codexforknowledge.lock.chapter", chapter.number(),
                    chapter.title().orElse(Component.literal("")));
        }
    }

    /** Everything that only changes when data or recipes reload: built once, reused for every lookup. */
    public record World(
            Map<ResourceLocation, KnowledgeEntry> entries,
            KnowledgeIndex index,
            List<Chapter> chapters,
            Set<ResourceLocation> taughtRecipes,
            Set<Item> exemptItems,
            Map<ResourceLocation, ResourceLocation> machineRecipes,
            Map<ResourceLocation, List<Item>> researchPools,
            Map<ResourceLocation, Item> gatedRecipeResults) {

        public static World build(Map<ResourceLocation, KnowledgeEntry> entries, Collection<Chapter> chapters,
                                  Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
            KnowledgeIndex index = KnowledgeIndex.build(entries, recipes);
            Set<ResourceLocation> taught = new HashSet<>(materialRecipes(entries, recipes, registries));
            for (RecipeHolder<?> r : recipes) {
                if (!index.entriesFor(r.id()).isEmpty()) taught.add(r.id());
            }
            Set<Item> exempt = Set.copyOf(LockRules.exemptItems(entries));
            return new World(Map.copyOf(entries), index, List.copyOf(chapters), Set.copyOf(taught), exempt,
                    Map.copyOf(LockRules.machineRecipes(entries, recipes, registries)), LockRules.researchPools(entries, exempt),
                    LockRules.gatedRecipeResults(entries, recipes, registries));
        }

        /** The entry an item counts toward at the Research Table, if any (see {@link #researchPools}). */
        public Optional<ResourceLocation> researchEntry(Item item) {
            for (var e : researchPools.entrySet()) {
                if (e.getValue().contains(item)) return Optional.of(e.getKey());
            }
            return Optional.empty();
        }
    }

    /**
     * Per-player, per-query state. {@code hasChapterStage} is true when the player may use chapter N's mods anyway.
     * {@code studied}: items this player studied at a Research Table; each opens on its own (gate locks only).
     */
    public record Player(Set<ResourceLocation> known, int currentChapter, IntPredicate hasChapterStage, boolean enabled,
                         Set<ResourceLocation> studied) {
        public Player(Set<ResourceLocation> known, int currentChapter, IntPredicate hasChapterStage, boolean enabled) {
            this(known, currentChapter, hasChapterStage, enabled, Set.of());
        }
    }

    /**
     * What can be studied for each locked entry (Research Table): the items of the mods it gates (minus exempt ones:
     * machines, materials, guides) and its own machines. Sorted by id, so hints and lists are stable.
     */
    public static Map<ResourceLocation, List<Item>> researchPools(Map<ResourceLocation, KnowledgeEntry> entries, Set<Item> exempt) {
        Map<ResourceLocation, List<Item>> out = new java.util.HashMap<>();
        Map<String, List<Item>> byMod = new java.util.HashMap<>();
        Set<String> gated = new HashSet<>();
        entries.values().forEach(e -> { if (!e.tier().knownByDefault()) gated.addAll(e.gates()); });
        if (!gated.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                String ns = BuiltInRegistries.ITEM.getKey(item).getNamespace();
                if (gated.contains(ns) && !exempt.contains(item)) byMod.computeIfAbsent(ns, k -> new java.util.ArrayList<>()).add(item);
            }
        }
        entries.forEach((id, e) -> {
            if (e.tier().knownByDefault()) return;
            java.util.LinkedHashSet<Item> pool = new java.util.LinkedHashSet<>();
            e.machines().forEach(m -> BuiltInRegistries.ITEM.getOptional(m).ifPresent(pool::add));
            e.gates().forEach(mod -> pool.addAll(byMod.getOrDefault(mod, List.of())));
            if (pool.isEmpty()) return;
            List<Item> sorted = new java.util.ArrayList<>(pool);
            sorted.sort(java.util.Comparator.comparing(i -> BuiltInRegistries.ITEM.getKey(i).toString()));
            out.put(id, List.copyOf(sorted));
        });
        return Map.copyOf(out);
    }

    /** Result items of the recipes in gated mods: a studied item's own recipes open with it. */
    public static Map<ResourceLocation, Item> gatedRecipeResults(Map<ResourceLocation, KnowledgeEntry> entries,
                                                                 Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        Set<String> gated = new HashSet<>();
        entries.values().forEach(e -> { if (!e.tier().knownByDefault()) gated.addAll(e.gates()); });
        Map<ResourceLocation, Item> out = new java.util.HashMap<>();
        if (gated.isEmpty()) return out;
        for (RecipeHolder<?> r : recipes) {
            if (!gated.contains(r.id().getNamespace())) continue;
            try {
                var result = r.value().getResultItem(registries);
                if (!result.isEmpty()) out.put(r.id(), result.getItem());
            } catch (RuntimeException specialRecipe) {
                // no fixed result: stays with its mod's gate
            }
        }
        return Map.copyOf(out);
    }

    /** Whether a gated recipe makes an item the player studied (then it opens with the item). */
    public static boolean makesStudied(ResourceLocation recipeId, World world, Player player) {
        Item result = world.gatedRecipeResults().get(recipeId);
        return result != null && player.studied().contains(BuiltInRegistries.ITEM.getKey(result));
    }

    /**
     * Items exempt from chapter-wide and gate locks: every entry's machines (own entry lock), materials (always open) and guide
     * items (taught_by).
     */
    public static Set<Item> exemptItems(Map<ResourceLocation, KnowledgeEntry> entries) {
        Set<Item> out = new HashSet<>();
        for (KnowledgeEntry entry : entries.values()) {
            entry.machines().forEach(id -> BuiltInRegistries.ITEM.getOptional(id).ifPresent(out::add));
            entry.materials().forEach(id -> BuiltInRegistries.ITEM.getOptional(id).ifPresent(out::add));
            entry.taughtBy().forEach(t -> BuiltInRegistries.ITEM.getOptional(t.item()).ifPresent(out::add));
        }
        return out;
    }

    /** Recipes that make an entry's materials: exempt from chapter locks (materials are Common). */
    public static Set<ResourceLocation> materialRecipes(Map<ResourceLocation, KnowledgeEntry> entries,
                                                        Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        Set<Item> materials = new HashSet<>();
        entries.values().forEach(e -> e.materials().forEach(id -> BuiltInRegistries.ITEM.getOptional(id).ifPresent(materials::add)));
        Set<ResourceLocation> out = new HashSet<>();
        if (materials.isEmpty()) return out;
        for (RecipeHolder<?> r : recipes) {
            try {
                var result = r.value().getResultItem(registries);
                if (!result.isEmpty() && materials.contains(result.getItem())) out.add(r.id());
            } catch (RuntimeException specialRecipe) {
                // recipes that can't name a result without inputs never make a listed material
            }
        }
        return out;
    }

    /**
     * Recipes (of any type: mechanical crafting, sequenced assembly, ...) whose result is an entry's machine, mapped to
     * that entry. Shown locked until it's learned: the machine itself can't be used before then anyway.
     */
    public static Map<ResourceLocation, ResourceLocation> machineRecipes(Map<ResourceLocation, KnowledgeEntry> entries,
                                                                       Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        Map<Item, ResourceLocation> machineEntry = new java.util.HashMap<>();
        entries.forEach((id, e) -> {
            if (!e.tier().knownByDefault()) {
                e.machines().forEach(m -> BuiltInRegistries.ITEM.getOptional(m).ifPresent(item -> machineEntry.putIfAbsent(item, id)));
            }
        });
        Map<ResourceLocation, ResourceLocation> out = new java.util.HashMap<>();
        if (machineEntry.isEmpty()) return out;
        for (RecipeHolder<?> r : recipes) {
            try {
                var result = r.value().getResultItem(registries);
                if (!result.isEmpty() && machineEntry.containsKey(result.getItem())) out.put(r.id(), machineEntry.get(result.getItem()));
            } catch (RuntimeException specialRecipe) {
                // recipes that can't name a result without inputs never make a listed machine
            }
        }
        return out;
    }

    public static Optional<Lock> recipe(ResourceLocation recipeId, World world, Player player) {
        if (!player.enabled()) return Optional.empty();
        for (ResourceLocation entryId : world.index().entriesFor(recipeId)) {
            KnowledgeEntry entry = world.entries().get(entryId);
            if (entry != null && !entry.tier().knownByDefault() && !player.known().contains(entryId)) {
                return Optional.of(new EntryLock(entryId, entry));
            }
        }
        ResourceLocation machineOf = world.machineRecipes().get(recipeId);
        if (machineOf != null && !player.known().contains(machineOf)) {
            return Optional.of(new EntryLock(machineOf, world.entries().get(machineOf)));
        }
        if (world.taughtRecipes().contains(recipeId)) return Optional.empty(); // taught = governed by its entry only
        Optional<Lock> gate = gateLock(recipeId.getNamespace(), world, player);
        if (gate.isPresent() && makesStudied(recipeId, world, player)) gate = Optional.empty();
        return gate.isPresent() ? gate : chapterLock(recipeId.getNamespace(), world, player);
    }

    public static Optional<Lock> item(Item item, World world, Player player) {
        if (!player.enabled()) return Optional.empty();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        for (var e : world.entries().entrySet()) {
            KnowledgeEntry entry = e.getValue();
            if (!entry.tier().knownByDefault() && entry.machines().contains(itemId) && !player.known().contains(e.getKey())) {
                return Optional.of(new EntryLock(e.getKey(), entry));
            }
        }
        if (world.exemptItems().contains(item)) return Optional.empty();
        Optional<Lock> gate = player.studied().contains(itemId) ? Optional.empty() : gateLock(itemId.getNamespace(), world, player);
        return gate.isPresent() ? gate : chapterLock(itemId.getNamespace(), world, player);
    }

    /** A whole mod gated by an entry the player hasn't learned (Create add-ons in Chapter One). */
    public static Optional<Lock> gateLock(String mod, World world, Player player) {
        for (var e : world.entries().entrySet()) {
            KnowledgeEntry entry = e.getValue();
            if (!entry.tier().knownByDefault() && entry.gates().contains(mod) && !player.known().contains(e.getKey())) {
                return Optional.of(new EntryLock(e.getKey(), entry));
            }
        }
        return Optional.empty();
    }

    public static Optional<Lock> chapterLock(String mod, World world, Player player) {
        for (Chapter chapter : world.chapters()) {
            if (chapter.number() > player.currentChapter() && chapter.mods().contains(mod)
                    && !player.hasChapterStage().test(chapter.number())) {
                return Optional.of(new ChapterLock(chapter));
            }
        }
        return Optional.empty();
    }
}
