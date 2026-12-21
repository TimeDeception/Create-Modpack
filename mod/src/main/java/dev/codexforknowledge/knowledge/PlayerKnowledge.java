package dev.codexforknowledge.knowledge;

import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * What one player has learned: knowledge entry IDs (defined in Milestone 3). Immutable: every change makes a
 * new instance and goes through {@code player.setData}, which marks it for saving and syncs it to that player.
 */
public record PlayerKnowledge(Set<ResourceLocation> learned) {
    public static final PlayerKnowledge EMPTY = new PlayerKnowledge(Set.of());

    /** Saved form: a sorted list of IDs (stable, diff-friendly in NBT dumps). */
    public static final Codec<PlayerKnowledge> CODEC = ResourceLocation.CODEC.listOf().xmap(
            list -> new PlayerKnowledge(Set.copyOf(list)),
            k -> k.learned.stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList());

    /** Network form, used by NeoForge's attachment sync. */
    public static final StreamCodec<ByteBuf, PlayerKnowledge> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new))
                    .map(set -> new PlayerKnowledge(Set.copyOf(set)), k -> new HashSet<>(k.learned));

    public PlayerKnowledge {
        learned = Set.copyOf(learned);
    }

    public boolean has(ResourceLocation id) {
        return learned.contains(id);
    }

    public PlayerKnowledge with(ResourceLocation id) {
        if (has(id)) return this;
        var next = new HashSet<>(learned);
        next.add(id);
        return new PlayerKnowledge(next);
    }

    public PlayerKnowledge without(ResourceLocation id) {
        if (!has(id)) return this;
        var next = new HashSet<>(learned);
        next.remove(id);
        return new PlayerKnowledge(next);
    }

    public List<ResourceLocation> sorted() {
        return learned.stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
    }
}
