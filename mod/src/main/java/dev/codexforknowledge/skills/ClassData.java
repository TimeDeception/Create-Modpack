package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.knowledge.Tier;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A player's classes: every unlocked class with its own tier (kept when switching away), and the chosen primary and
 * secondary class. Immutable; change it through {@link Classes}.
 */
public record ClassData(Map<ResourceLocation, Tier> tiers, Optional<ResourceLocation> primary, Optional<ResourceLocation> secondary) {
    public static final ClassData EMPTY = new ClassData(Map.of(), Optional.empty(), Optional.empty());

    private static final StreamCodec<ByteBuf, Tier> TIER_STREAM = ByteBufCodecs.idMapper(i -> Tier.values()[i], Tier::ordinal);

    public static final Codec<ClassData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Tier.CODEC).optionalFieldOf("tiers", Map.of()).forGetter(ClassData::tiers),
            ResourceLocation.CODEC.optionalFieldOf("primary").forGetter(ClassData::primary),
            ResourceLocation.CODEC.optionalFieldOf("secondary").forGetter(ClassData::secondary)
    ).apply(i, ClassData::new));

    public static final StreamCodec<ByteBuf, ClassData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, TIER_STREAM), d -> new HashMap<>(d.tiers()),
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ClassData::primary,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ClassData::secondary,
            ClassData::new);

    public ClassData {
        tiers = Map.copyOf(tiers);
    }

    public boolean unlocked(ResourceLocation id) {
        return tiers.containsKey(id);
    }

    public Tier tier(ResourceLocation id) {
        return tiers.getOrDefault(id, Tier.COMMON);
    }

    public boolean has(ResourceLocation id) {
        return primary.map(id::equals).orElse(false) || secondary.map(id::equals).orElse(false);
    }

    public ClassData withTier(ResourceLocation id, Tier tier) {
        Map<ResourceLocation, Tier> m = new HashMap<>(tiers);
        m.put(id, tier);
        return new ClassData(m, primary, secondary);
    }

    public ClassData withPrimary(Optional<ResourceLocation> id) {
        return new ClassData(tiers, id, secondary.filter(s -> id.map(p -> !p.equals(s)).orElse(true)));
    }

    public ClassData withSecondary(Optional<ResourceLocation> id) {
        return new ClassData(tiers, primary, id);
    }
}
