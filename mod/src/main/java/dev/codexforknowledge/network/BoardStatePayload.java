package dev.codexforknowledge.network;

import dev.codexforknowledge.CodexForKnowledge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: open (or refresh) the Commission Board screen with the player's balance and company. */
public record BoardStatePayload(boolean open, long balance, String company, long companyBalance, int companyLevel, int reputation)
        implements CustomPacketPayload {
    public static final Type<BoardStatePayload> TYPE = new Type<>(CodexForKnowledge.id("board_state"));
    public static final StreamCodec<ByteBuf, BoardStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BoardStatePayload::open,
            ByteBufCodecs.VAR_LONG, BoardStatePayload::balance,
            ByteBufCodecs.stringUtf8(64), BoardStatePayload::company,
            ByteBufCodecs.VAR_LONG, BoardStatePayload::companyBalance,
            ByteBufCodecs.VAR_INT, BoardStatePayload::companyLevel,
            ByteBufCodecs.VAR_INT, BoardStatePayload::reputation,
            BoardStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
