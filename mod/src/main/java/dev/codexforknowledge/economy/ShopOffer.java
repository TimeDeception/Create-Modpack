package dev.codexforknowledge.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.knowledge.Tier;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;

/**
 * Something the Commission Board's shop sells: {@code data/<ns>/codexforknowledge/shop_offer/<path>.json}.
 * Exactly one of item / skill_xp / codex.
 * <pre>
 * { "title": "Supplies: bread", "price": 16, "order": 0,
 *   "item": "minecraft:bread", "count": 8 }
 * { "price": 64, "skill_xp": { "skill": "combat", "amount": 100 } }   // capped per day (config shopSkillXpPerDay)
 * { "price": 512, "codex": "uncommon" }                               // a Codex the buyer doesn't know yet
 * </pre>
 */
public record ShopOffer(Optional<Component> title, int price, int order, Optional<ResourceLocation> item, int count,
                        Optional<Commission.SkillReward> skillXp, Optional<Tier> codex) {
    public static final Codec<ShopOffer> CODEC = RecordCodecBuilder.create(i -> i.group(
            ComponentSerialization.CODEC.optionalFieldOf("title").forGetter(ShopOffer::title),
            Codec.intRange(0, 1_000_000).fieldOf("price").forGetter(ShopOffer::price),
            Codec.INT.optionalFieldOf("order", 0).forGetter(ShopOffer::order),
            ResourceLocation.CODEC.optionalFieldOf("item").forGetter(ShopOffer::item),
            Codec.intRange(1, 64 * 36).optionalFieldOf("count", 1).forGetter(ShopOffer::count),
            Commission.SkillReward.CODEC.optionalFieldOf("skill_xp").forGetter(ShopOffer::skillXp),
            Tier.CODEC.optionalFieldOf("codex").forGetter(ShopOffer::codex)
    ).apply(i, ShopOffer::new));
}
