package dev.codexforknowledge.food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.skills.SkillNode;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Food effects (Milestone 7b, decision D6): {@code data/<ns>/codexforknowledge/food_effect/<path>.json}.
 * <pre>
 * {
 *   "items": ["create:builders_tea"],     // and/or
 *   "tag": "c:foods/candy",               // which foods this covers
 *   "priority": 0,                        // listed items beat tags; then higher priority wins (one entry per food)
 *   "effects": [{ "effect": "minecraft:speed", "duration": 600, "amplifier": 0 }],   // on every bite (ticks)
 *   "first_taste": [{ "attribute": "minecraft:generic.max_health", "amount": 1.0 }]  // permanent, once per food
 * }
 * </pre>
 */
public record FoodEffect(List<ResourceLocation> items, Optional<TagKey<Item>> tag, int priority, List<Effect> effects,
                         List<SkillNode.NodeModifier> firstTaste) {

    public record Effect(Holder<MobEffect> effect, int duration, int amplifier) {
        public static final Codec<Effect> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("effect").forGetter(Effect::effect),
                Codec.intRange(1, 20 * 60 * 60).optionalFieldOf("duration", 600).forGetter(Effect::duration),
                Codec.intRange(0, 9).optionalFieldOf("amplifier", 0).forGetter(Effect::amplifier)
        ).apply(i, Effect::new));

        public MobEffectInstance instance() {
            return new MobEffectInstance(effect, duration, amplifier);
        }
    }

    public static final Codec<FoodEffect> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(FoodEffect::items),
            TagKey.codec(Registries.ITEM).optionalFieldOf("tag").forGetter(FoodEffect::tag),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(FoodEffect::priority),
            Effect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(FoodEffect::effects),
            SkillNode.NodeModifier.CODEC.listOf().optionalFieldOf("first_taste", List.of()).forGetter(FoodEffect::firstTaste)
    ).apply(i, FoodEffect::new));

    /** 2 = listed by id, 1 = by tag, 0 = no match. */
    public int matchStrength(ItemStack stack) {
        if (items.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) return 2;
        if (tag.isPresent() && stack.is(tag.get())) return 1;
        return 0;
    }
}
