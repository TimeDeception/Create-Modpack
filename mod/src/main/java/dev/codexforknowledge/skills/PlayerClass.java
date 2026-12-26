package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.knowledge.Tier;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;

/**
 * A class: {@code data/<ns>/codexforknowledge/class/<path>.json} (Milestone 7c, design plan).
 * <pre>
 * {
 *   "title": "Blacksmith",
 *   "skills": ["combat", "smithing"],          // hinted at level 10 in both; +25% XP on them (x tier multiplier)
 *   "description": "...",
 *   "stats": [{ "attribute": "minecraft:generic.attack_damage", "amount": 1.0 }],   // x tier multiplier
 *   "ability": "field_repair",                 // from Uncommon, stronger each tier
 *   "blueprints": { "uncommon": ["codexforknowledge:apotheosis/gear_forging"] }     // taught on reaching a tier
 * }
 * </pre>
 */
public record PlayerClass(Component title, List<Skill> skills, Optional<Component> description,
                          List<SkillNode.NodeModifier> stats, Optional<ClassAbility> ability,
                          Map<Tier, List<ResourceLocation>> blueprints) {
    public static final Codec<PlayerClass> CODEC = RecordCodecBuilder.create(i -> i.group(
            ComponentSerialization.CODEC.fieldOf("title").forGetter(PlayerClass::title),
            Skill.CODEC.listOf().fieldOf("skills").forGetter(PlayerClass::skills),
            ComponentSerialization.CODEC.optionalFieldOf("description").forGetter(PlayerClass::description),
            SkillNode.NodeModifier.CODEC.listOf().optionalFieldOf("stats", List.of()).forGetter(PlayerClass::stats),
            ClassAbility.CODEC.optionalFieldOf("ability").forGetter(PlayerClass::ability),
            Codec.unboundedMap(Tier.CODEC, ResourceLocation.CODEC.listOf()).optionalFieldOf("blueprints", Map.of()).forGetter(PlayerClass::blueprints)
    ).apply(i, PlayerClass::new));

    /** The knowledge entry that is this class's Codex for {@code tier}: {@code <ns>:class/<path>/<tier>}. */
    public static ResourceLocation codexFor(ResourceLocation classId, Tier tier) {
        return ResourceLocation.fromNamespaceAndPath(classId.getNamespace(), "class/" + classId.getPath() + "/" + tier.getSerializedName());
    }
}
