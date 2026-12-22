package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * A player's skills: XP per skill, the (up to {@link #MAX_ACTIVE}) active skills, purchased skill-tree nodes with their
 * rank, and which class hints were already shown. Immutable; change it through {@link Skills}. Unspent points live in
 * the separate SKILL_POINTS attachment (quest rewards add to it too).
 */
public record PlayerSkills(Map<Skill, Long> xp, List<Skill> active, Map<ResourceLocation, Integer> nodes, Set<String> hinted) {
    public static final int MAX_ACTIVE = 2;
    public static final PlayerSkills EMPTY = new PlayerSkills(Map.of(), List.of(), Map.of(), Set.of());

    public static final Codec<PlayerSkills> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Skill.CODEC, Codec.LONG).optionalFieldOf("xp", Map.of()).forGetter(PlayerSkills::xp),
            Skill.CODEC.listOf().optionalFieldOf("active", List.of()).forGetter(PlayerSkills::active),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("nodes", Map.of()).forGetter(PlayerSkills::nodes),
            Codec.STRING.listOf().xmap(l -> (Set<String>) new TreeSet<>(l), s -> List.copyOf(s))
                    .optionalFieldOf("hinted", Set.of()).forGetter(PlayerSkills::hinted)
    ).apply(i, PlayerSkills::new));

    public static final StreamCodec<ByteBuf, PlayerSkills> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, Skill.STREAM_CODEC, ByteBufCodecs.VAR_LONG), p -> new HashMap<>(p.xp()),
            Skill.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ACTIVE)), p -> new ArrayList<>(p.active()),
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT), p -> new HashMap<>(p.nodes()),
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(l -> (Set<String>) new TreeSet<>(l), s -> new ArrayList<>(s)), PlayerSkills::hinted,
            PlayerSkills::new);

    public PlayerSkills {
        xp = Map.copyOf(xp);
        active = List.copyOf(active.stream().distinct().limit(MAX_ACTIVE).toList());
        nodes = Map.copyOf(nodes);
        hinted = Set.copyOf(hinted);
    }

    public long xp(Skill skill) {
        return xp.getOrDefault(skill, 0L);
    }

    public int level(Skill skill) {
        return Levels.levelFor(xp(skill));
    }

    public int rank(ResourceLocation node) {
        return nodes.getOrDefault(node, 0);
    }

    public boolean isActive(Skill skill) {
        return active.contains(skill);
    }

    public PlayerSkills withXp(Skill skill, long value) {
        Map<Skill, Long> m = new EnumMap<>(Skill.class);
        m.putAll(xp);
        m.put(skill, Math.max(0, value));
        return new PlayerSkills(m, active, nodes, hinted);
    }

    public PlayerSkills withActive(List<Skill> value) {
        return new PlayerSkills(xp, value, nodes, hinted);
    }

    public PlayerSkills withRank(ResourceLocation node, int rank) {
        Map<ResourceLocation, Integer> m = new HashMap<>(nodes);
        if (rank <= 0) m.remove(node); else m.put(node, rank);
        return new PlayerSkills(xp, active, m, hinted);
    }

    public PlayerSkills withNodes(Map<ResourceLocation, Integer> value) {
        return new PlayerSkills(xp, active, value, hinted);
    }

    public PlayerSkills withHint(String classId) {
        Set<String> s = new TreeSet<>(hinted);
        s.add(classId);
        return new PlayerSkills(xp, active, nodes, s);
    }
}
