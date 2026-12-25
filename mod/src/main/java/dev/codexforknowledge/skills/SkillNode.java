package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * One node of the skill tree: {@code data/<ns>/codexforknowledge/skill_node/<path>.json}.
 * <pre>
 * {
 *   "skill": "combat",                 // which skill's tree it sits in
 *   "title": "Sharp Eye",
 *   "cost": 1,                         // skill points per rank
 *   "max_rank": 5,
 *   "level": 2,                        // skill level needed for the first rank (+ level_step per further rank)
 *   "level_step": 3,
 *   "requires": ["codexforknowledge:combat/heavy_hands"],   // nodes needed first (rank 1+)
 *   "order": 0,                        // position in the screen's list
 *   "modifiers": [{ "attribute": "apothic_attributes:crit_chance", "amount": 0.02, "operation": "add_value" }],
 *   "class": "codexforknowledge:blacksmith",   // optional: an exclusive class node (needs that class, primary or
 *   "class_tier": "uncommon",                  //   secondary, at this class tier; effects scale with the class)
 *   "description": "Fell whole trees"           // optional text for effects that aren't attributes
 * }
 * </pre>
 * Each modifier is applied {@code amount * rank}. Skills are passive: nodes only grant stats (abilities come from gear).
 */
public record SkillNode(Skill skill, Optional<Component> title, int cost, int maxRank, int level, int levelStep,
                        List<ResourceLocation> requires, int order, List<NodeModifier> modifiers,
                        Optional<ResourceLocation> classId, dev.codexforknowledge.knowledge.Tier classTier,
                        Optional<Component> description) {

    public record NodeModifier(ResourceLocation attribute, double amount, AttributeModifier.Operation operation) {
        public static final Codec<NodeModifier> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("attribute").forGetter(NodeModifier::attribute),
                Codec.DOUBLE.fieldOf("amount").forGetter(NodeModifier::amount),
                AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_VALUE).forGetter(NodeModifier::operation)
        ).apply(i, NodeModifier::new));
    }

    public static final Codec<SkillNode> CODEC = RecordCodecBuilder.create(i -> i.group(
            Skill.CODEC.fieldOf("skill").forGetter(SkillNode::skill),
            ComponentSerialization.CODEC.optionalFieldOf("title").forGetter(SkillNode::title),
            Codec.intRange(1, 100).optionalFieldOf("cost", 1).forGetter(SkillNode::cost),
            Codec.intRange(1, 20).optionalFieldOf("max_rank", 1).forGetter(SkillNode::maxRank),
            Codec.intRange(0, Levels.MAX_LEVEL).optionalFieldOf("level", 0).forGetter(SkillNode::level),
            Codec.intRange(0, Levels.MAX_LEVEL).optionalFieldOf("level_step", 0).forGetter(SkillNode::levelStep),
            ResourceLocation.CODEC.listOf().optionalFieldOf("requires", List.of()).forGetter(SkillNode::requires),
            Codec.INT.optionalFieldOf("order", 0).forGetter(SkillNode::order),
            NodeModifier.CODEC.listOf().optionalFieldOf("modifiers", List.of()).forGetter(SkillNode::modifiers),
            ResourceLocation.CODEC.optionalFieldOf("class").forGetter(SkillNode::classId),
            dev.codexforknowledge.knowledge.Tier.CODEC.optionalFieldOf("class_tier", dev.codexforknowledge.knowledge.Tier.COMMON).forGetter(SkillNode::classTier),
            ComponentSerialization.CODEC.optionalFieldOf("description").forGetter(SkillNode::description)
    ).apply(i, SkillNode::new));

    /** Skill level needed to buy {@code rank} (1-based). */
    public int levelFor(int rank) {
        return Math.min(Levels.MAX_LEVEL, level + levelStep * Math.max(0, rank - 1));
    }

    public Component displayName(ResourceLocation id) {
        return title.orElseGet(() -> Component.literal(id.getPath()));
    }
}
