package dev.codexforknowledge.knowledge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;

/**
 * One unit of knowledge, loaded from data/<namespace>/codexforknowledge/knowledge/<path>.json.
 * The entry's id is its file location, e.g. data/codexforknowledge/codexforknowledge/knowledge/scribing/basics.json
 * -> codexforknowledge:scribing/basics. Entries live in a synced data-pack registry, so clients get them on join.
 *
 * <pre>
 * {
 *   "mod": "create",                         // whose content this covers (mastery, M6)
 *   "tier": "uncommon",                       // common | uncommon | rare | epic | mythic
 *   "title": "Kinetics Basics",               // optional; text or a translatable component
 *   "recipes": ["create:crafting/kinetics/shaft"],
 *   "recipe_patterns": ["create:pressing/*"],  // '*' matches any characters in the path
 *   "machines": ["create:mechanical_press"],  // item ids; locked to place/use until learned (M4, AStages)
 *   "materials": ["integrateddynamics:menril_log"], // Common: usable by everyone even if the mod is chapter-locked,
 *                                             //   and so are the crafting recipes that make them
 *   "requires": ["codexforknowledge:create/andesite_alloy"],
 *   "gates": ["tfmg"],                       // whole mods locked until this is learned (except what other entries
 *                                             //   teach or list as materials); for Create add-ons in Chapter One
 *   "taught_by": [{"item": "patchouli:guide_book", "patchouli_book": "apotheosis:apoth_chronicle"}],
 *   "mastery": 5,
 *   "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "create"}]   // optional, standard NeoForge
 * }
 * </pre>
 */
public record KnowledgeEntry(
        String mod,
        Tier tier,
        Optional<Component> title,
        List<ResourceLocation> recipes,
        List<String> recipePatterns,
        List<ResourceLocation> machines,
        List<ResourceLocation> materials,
        List<ResourceLocation> requires,
        List<TaughtBy> taughtBy,
        int mastery,
        List<String> gates) {

    /** Without gates (tests and older callers). */
    public KnowledgeEntry(String mod, Tier tier, Optional<Component> title, List<ResourceLocation> recipes, List<String> recipePatterns,
                          List<ResourceLocation> machines, List<ResourceLocation> materials, List<ResourceLocation> requires,
                          List<TaughtBy> taughtBy, int mastery) {
        this(mod, tier, title, recipes, recipePatterns, machines, materials, requires, taughtBy, mastery, List.of());
    }

    public static final Codec<KnowledgeEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("mod").forGetter(KnowledgeEntry::mod),
            Tier.CODEC.optionalFieldOf("tier", Tier.UNCOMMON).forGetter(KnowledgeEntry::tier),
            ComponentSerialization.CODEC.optionalFieldOf("title").forGetter(KnowledgeEntry::title),
            ResourceLocation.CODEC.listOf().optionalFieldOf("recipes", List.of()).forGetter(KnowledgeEntry::recipes),
            Codec.STRING.listOf().optionalFieldOf("recipe_patterns", List.of()).forGetter(KnowledgeEntry::recipePatterns),
            ResourceLocation.CODEC.listOf().optionalFieldOf("machines", List.of()).forGetter(KnowledgeEntry::machines),
            ResourceLocation.CODEC.listOf().optionalFieldOf("materials", List.of()).forGetter(KnowledgeEntry::materials),
            ResourceLocation.CODEC.listOf().optionalFieldOf("requires", List.of()).forGetter(KnowledgeEntry::requires),
            TaughtBy.CODEC.listOf().optionalFieldOf("taught_by", List.of()).forGetter(KnowledgeEntry::taughtBy),
            Codec.INT.optionalFieldOf("mastery", 1).forGetter(KnowledgeEntry::mastery),
            Codec.STRING.listOf().optionalFieldOf("gates", List.of()).forGetter(KnowledgeEntry::gates)
    ).apply(i, KnowledgeEntry::new));

    /** Display name: the given title, else the translation key codexforknowledge.knowledge.<ns>.<path with dots>. */
    public Component displayName(ResourceLocation id) {
        Component base = title.orElseGet(() -> Component.translatable(
                "codexforknowledge.knowledge." + id.getNamespace() + "." + id.getPath().replace('/', '.')));
        return base.copy().withStyle(tier.color());
    }
}
