package dev.codexforknowledge.network;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.economy.Board;
import dev.codexforknowledge.economy.Commerce;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Board screen -> server: deliver a commission, buy an offer, or refresh. The server checks everything. */
public record CommerceActionPayload(Action action, String arg) implements CustomPacketPayload {
    public enum Action { DELIVER, BUY, REFRESH }

    public static final Type<CommerceActionPayload> TYPE = new Type<>(CodexForKnowledge.id("commerce_action"));
    public static final StreamCodec<ByteBuf, CommerceActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Action.values()[i], Action::ordinal), CommerceActionPayload::action,
            ByteBufCodecs.stringUtf8(256), CommerceActionPayload::arg,
            CommerceActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(CommerceActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ResourceLocation id = ResourceLocation.tryParse(payload.arg());
            switch (payload.action()) {
                case DELIVER -> {
                    if (id == null) return;
                    var r = Commerce.turnIn(player, id);
                    player.displayClientMessage(Component.translatable("codexforknowledge.commission." + r.name().toLowerCase(Locale.ROOT))
                            .withStyle(r == Commerce.TurnIn.OK ? ChatFormatting.GREEN : ChatFormatting.RED), true);
                }
                case BUY -> {
                    if (id == null) return;
                    var r = Commerce.buy(player, id);
                    player.displayClientMessage(Component.translatable("codexforknowledge.shop." + r.name().toLowerCase(Locale.ROOT))
                            .withStyle(r == Commerce.Purchase.OK ? ChatFormatting.GREEN : ChatFormatting.RED), true);
                }
                case REFRESH -> {
                }
            }
            Board.sendState(player, false);
        });
    }

    @EventBusSubscriber(modid = CodexForKnowledge.MODID)
    static final class Registration {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            var r = event.registrar("1").optional();
            r.playToServer(TYPE, STREAM_CODEC, CommerceActionPayload::handle);
            r.playToClient(BoardStatePayload.TYPE, BoardStatePayload.STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) dev.codexforknowledge.client.ClientCommerce.onState(payload);
            }));
        }
    }
}
