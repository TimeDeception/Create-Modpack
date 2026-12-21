package dev.codexforknowledge.knowledge;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Which knowledge entries cover which recipes, with {@code recipe_patterns} expanded against the loaded recipes.
 * Built from scratch whenever recipes or entries change (server: datapack reload; client: recipe sync). Used by
 * enforcement (M4) and the EMI overlay (M5).
 */
public final class KnowledgeIndex {
    private final Map<ResourceLocation, List<ResourceLocation>> entriesByRecipe;

    private KnowledgeIndex(Map<ResourceLocation, List<ResourceLocation>> entriesByRecipe) {
        this.entriesByRecipe = entriesByRecipe;
    }

    public static KnowledgeIndex build(Map<ResourceLocation, KnowledgeEntry> entries, Collection<RecipeHolder<?>> recipes) {
        Map<ResourceLocation, List<ResourceLocation>> map = new HashMap<>();
        entries.forEach((entryId, entry) -> {
            for (ResourceLocation r : entry.recipes()) map.computeIfAbsent(r, k -> new ArrayList<>()).add(entryId);
            for (String pattern : entry.recipePatterns()) {
                Pattern p = glob(pattern);
                for (RecipeHolder<?> holder : recipes) {
                    if (p.matcher(holder.id().toString()).matches()) {
                        map.computeIfAbsent(holder.id(), k -> new ArrayList<>()).add(entryId);
                    }
                }
            }
        });
        map.replaceAll((k, v) -> List.copyOf(v.stream().distinct().toList()));
        return new KnowledgeIndex(Map.copyOf(map));
    }

    /** "create:pressing/*" -> regex; only '*' is special, everything else is literal. */
    static Pattern glob(String pattern) {
        StringBuilder sb = new StringBuilder();
        for (String part : pattern.split("\\*", -1)) {
            if (!sb.isEmpty()) sb.append(".*");
            sb.append(Pattern.quote(part));
        }
        return Pattern.compile(sb.toString());
    }

    /** Knowledge entries that cover this recipe (empty = the recipe is never locked by the Codex). */
    public List<ResourceLocation> entriesFor(ResourceLocation recipeId) {
        return entriesByRecipe.getOrDefault(recipeId, List.of());
    }

    public int size() {
        return entriesByRecipe.size();
    }
}
