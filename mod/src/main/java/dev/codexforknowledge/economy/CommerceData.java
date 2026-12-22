package dev.codexforknowledge.economy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Per player: the day this refers to, commissions done that day, all-time total, skill XP bought that day. */
public record CommerceData(long day, Set<ResourceLocation> doneToday, int total, int xpBoughtToday) {
    public static final CommerceData EMPTY = new CommerceData(-1, Set.of(), 0, 0);

    public static final Codec<CommerceData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(CommerceData::day),
            ResourceLocation.CODEC.listOf().xmap(Set::copyOf, List::copyOf).optionalFieldOf("done_today", Set.of()).forGetter(CommerceData::doneToday),
            Codec.INT.optionalFieldOf("total", 0).forGetter(CommerceData::total),
            Codec.INT.optionalFieldOf("xp_bought_today", 0).forGetter(CommerceData::xpBoughtToday)
    ).apply(i, CommerceData::new));

    public static final StreamCodec<ByteBuf, CommerceData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, CommerceData::day,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf), CommerceData::doneToday,
            ByteBufCodecs.VAR_INT, CommerceData::total,
            ByteBufCodecs.VAR_INT, CommerceData::xpBoughtToday,
            CommerceData::new);

    public CommerceData {
        doneToday = Set.copyOf(doneToday);
    }

    /** The same data rolled over to {@code today} (daily parts reset on a new day). */
    public CommerceData on(long today) {
        return today == day ? this : new CommerceData(today, Set.of(), total, 0);
    }
}
