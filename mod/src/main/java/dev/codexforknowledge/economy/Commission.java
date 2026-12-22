package dev.codexforknowledge.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.skills.Skill;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;

/**
 * A commission (an order from a town's Commission Board): {@code data/<ns>/codexforknowledge/commission/<path>.json}.
 * <pre>
 * { "title": "Alloy for the waterworks",
 *   "item": "create:andesite_alloy", "count": 16,
 *   "pay": 48,                                   // spurs
 *   "xp": { "skill": "engineering", "amount": 40 },
 *   "reputation": 5,                             // company reputation
 *   "weight": 10 }                               // how often it's among the day's offers
 * </pre>
 */
public record Commission(Optional<Component> title, ResourceLocation item, int count, int pay, Optional<SkillReward> xp,
                         int reputation, int weight) {
    public record SkillReward(Skill skill, int amount) {
        public static final Codec<SkillReward> CODEC = RecordCodecBuilder.create(i -> i.group(
                Skill.CODEC.fieldOf("skill").forGetter(SkillReward::skill),
                Codec.intRange(1, 100_000).fieldOf("amount").forGetter(SkillReward::amount)
        ).apply(i, SkillReward::new));
    }

    public static final Codec<Commission> CODEC = RecordCodecBuilder.create(i -> i.group(
            ComponentSerialization.CODEC.optionalFieldOf("title").forGetter(Commission::title),
            ResourceLocation.CODEC.fieldOf("item").forGetter(Commission::item),
            Codec.intRange(1, 64 * 36).optionalFieldOf("count", 1).forGetter(Commission::count),
            Codec.intRange(0, 1_000_000).fieldOf("pay").forGetter(Commission::pay),
            SkillReward.CODEC.optionalFieldOf("xp").forGetter(Commission::xp),
            Codec.intRange(0, 1000).optionalFieldOf("reputation", 5).forGetter(Commission::reputation),
            Codec.intRange(1, 1000).optionalFieldOf("weight", 10).forGetter(Commission::weight)
    ).apply(i, Commission::new));
}
