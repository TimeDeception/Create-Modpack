package dev.codexforknowledge.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.tiers.WorldTiers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * Loot condition {@code codexforknowledge:world_tier}: passes when the player in the loot context (the one opening the
 * chest, or the killer) is at least at {@code min} (haven, frontier, ascent, summit, pinnacle).
 * <pre>{ "condition": "codexforknowledge:world_tier", "min": "frontier" }</pre>
 */
public record WorldTierCondition(String min) implements LootItemCondition {
    public static final MapCodec<WorldTierCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.validate(s -> WorldTiers.byName(s) >= 0
                    ? com.mojang.serialization.DataResult.success(s)
                    : com.mojang.serialization.DataResult.error(() -> "unknown world tier " + s)).fieldOf("min").forGetter(WorldTierCondition::min)
    ).apply(i, WorldTierCondition::new));

    @Override
    public LootItemConditionType getType() {
        return ModLoot.WORLD_TIER.get();
    }

    @Override
    public boolean test(LootContext ctx) {
        Player player = player(ctx);
        return player != null && WorldTiers.level(player) >= WorldTiers.byName(min);
    }

    /** The player a loot roll is for: the chest opener / this entity, or the killer. */
    public static Player player(LootContext ctx) {
        Entity e = ctx.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (e instanceof Player p) return p;
        e = ctx.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
        if (e instanceof Player p) return p;
        e = ctx.getParamOrNull(LootContextParams.ATTACKING_ENTITY);
        return e instanceof Player p ? p : null;
    }
}
