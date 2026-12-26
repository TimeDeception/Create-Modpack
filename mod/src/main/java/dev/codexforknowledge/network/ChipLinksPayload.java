package dev.codexforknowledge.network;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.ChipLinks;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Server -> client: the status of every machine linked to the player's Chip (Milestone 17). */
public record ChipLinksPayload(List<ChipLinks.Status> links) implements CustomPacketPayload {
    public static final Type<ChipLinksPayload> TYPE = new Type<>(CodexForKnowledge.id("chip_links"));

    private static final StreamCodec<RegistryFriendlyByteBuf, ChipLinks.Status> STATUS = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC, ChipLinks.Status::name,
            ComponentSerialization.TRUSTED_STREAM_CODEC.apply(ByteBufCodecs.list()), ChipLinks.Status::lines,
            ByteBufCodecs.BOOL, ChipLinks.Status::reachable,
            ByteBufCodecs.idMapper(i -> ChipLinks.Control.values()[i], ChipLinks.Control::ordinal), ChipLinks.Status::control,
            ByteBufCodecs.BOOL, ChipLinks.Status::on,
            ChipLinks.Status::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, ChipLinksPayload> STREAM_CODEC =
            STATUS.apply(ByteBufCodecs.list(ChipLinks.LIMIT_INDUSTRY)).map(ChipLinksPayload::new, ChipLinksPayload::links);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @EventBusSubscriber(modid = CodexForKnowledge.MODID)
    static final class Registration {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToClient(TYPE, STREAM_CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) dev.codexforknowledge.client.ChipLinksScreen.onStatus(payload.links());
            }));
        }
    }
}
