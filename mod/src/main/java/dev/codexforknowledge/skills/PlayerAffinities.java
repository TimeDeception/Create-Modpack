package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** A player's affinity XP and the one-time rewards already given ("kinetic/20" style keys). Kept through death. */
public record PlayerAffinities(Map<Affinity, Long> xp, Set<String> rewarded) {
    public static final PlayerAffinities EMPTY = new PlayerAffinities(Map.of(), Set.of());

    public static final Codec<PlayerAffinities> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Affinity.CODEC, Codec.LONG).optionalFieldOf("xp", Map.of()).forGetter(PlayerAffinities::xp),
            Codec.STRING.listOf().xmap(l -> (Set<String>) new TreeSet<>(l), s -> List.copyOf(s))
                    .optionalFieldOf("rewarded", Set.of()).forGetter(PlayerAffinities::rewarded)
    ).apply(i, PlayerAffinities::new));

    public static final StreamCodec<ByteBuf, PlayerAffinities> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, Affinity.STREAM_CODEC, ByteBufCodecs.VAR_LONG), p -> new HashMap<>(p.xp()),
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(l -> (Set<String>) new TreeSet<>(l), s -> new ArrayList<>(s)), PlayerAffinities::rewarded,
            PlayerAffinities::new);

    public PlayerAffinities {
        xp = Map.copyOf(xp);
        rewarded = Set.copyOf(rewarded);
    }

    public long xp(Affinity a) {
        return xp.getOrDefault(a, 0L);
    }

    public int level(Affinity a) {
        return Levels.levelFor(xp(a));
    }

    public PlayerAffinities withXp(Affinity a, long value) {
        Map<Affinity, Long> m = new HashMap<>(xp);
        m.put(a, value);
        return new PlayerAffinities(m, rewarded);
    }

    public PlayerAffinities withReward(String key) {
        Set<String> r = new TreeSet<>(rewarded);
        r.add(key);
        return new PlayerAffinities(xp, r);
    }
}
