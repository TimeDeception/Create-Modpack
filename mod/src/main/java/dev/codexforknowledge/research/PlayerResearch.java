package dev.codexforknowledge.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * One player's Research Table record: the items they studied (each one opens for them on its own) and the items the
 * table hinted at (shown as "?" in the table's list until studied). Immutable, like {@code PlayerKnowledge}.
 */
public record PlayerResearch(Set<ResourceLocation> studied, Set<ResourceLocation> hints) {
    public static final PlayerResearch EMPTY = new PlayerResearch(Set.of(), Set.of());

    private static final Codec<Set<ResourceLocation>> SET = ResourceLocation.CODEC.listOf().xmap(Set::copyOf,
            s -> s.stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList());

    public static final Codec<PlayerResearch> CODEC = RecordCodecBuilder.create(i -> i.group(
            SET.optionalFieldOf("studied", Set.of()).forGetter(PlayerResearch::studied),
            SET.optionalFieldOf("hints", Set.of()).forGetter(PlayerResearch::hints)).apply(i, PlayerResearch::new));

    private static final StreamCodec<ByteBuf, Set<ResourceLocation>> SET_STREAM =
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf);
    public static final StreamCodec<ByteBuf, PlayerResearch> STREAM_CODEC = StreamCodec.composite(
            SET_STREAM, PlayerResearch::studied, SET_STREAM, PlayerResearch::hints, PlayerResearch::new);

    public PlayerResearch {
        studied = Set.copyOf(studied);
        hints = Set.copyOf(hints);
    }

    public boolean studied(ResourceLocation item) {
        return studied.contains(item);
    }

    /** Studies an item: it leaves the hints, and the new hints join them. */
    public PlayerResearch withStudied(ResourceLocation item, List<ResourceLocation> newHints) {
        Set<ResourceLocation> s = new HashSet<>(studied);
        s.add(item);
        Set<ResourceLocation> h = new HashSet<>(hints);
        h.addAll(newHints);
        h.removeAll(s);
        return new PlayerResearch(s, h);
    }
}
