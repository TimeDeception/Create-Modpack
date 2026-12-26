package dev.codexforknowledge.network;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.GemEffects;
import dev.codexforknowledge.item.Sockets;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Guide sockets and Chip screens -> server: socket the off-hand gem, take one out, open pocket crafting, pathfind, or read a book stored in the Chip. */
public record GuideActionPayload(Action action, int arg) implements CustomPacketPayload {
    public enum Action { SOCKET, UNSOCKET, POCKET_CRAFT, PATHFIND, READ_CHIP_BOOK, LINKS_REQUEST, LINK_CONTROL, LINK_REMOVE }

    public static final Type<GuideActionPayload> TYPE = new Type<>(CodexForKnowledge.id("guide_action"));
    public static final StreamCodec<ByteBuf, GuideActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Action.values()[i], Action::ordinal), GuideActionPayload::action,
            ByteBufCodecs.VAR_INT, GuideActionPayload::arg,
            GuideActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(GuideActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            switch (payload.action()) {
                case SOCKET -> {
                    var result = Sockets.socketFromOffhand(player);
                    player.displayClientMessage(Component.translatable("codexforknowledge.gem.socket." + result.name().toLowerCase(Locale.ROOT))
                            .withStyle(result == Sockets.SocketResult.OK ? ChatFormatting.GREEN : ChatFormatting.RED), true);
                }
                case UNSOCKET -> Sockets.unsocket(player, payload.arg());
                case POCKET_CRAFT -> GemEffects.openPocketCrafting(player);
                case READ_CHIP_BOOK -> dev.codexforknowledge.item.Chip.find(player).ifPresent(chip -> dev.codexforknowledge.item.Chip.read(player, chip, payload.arg()));
                case LINKS_REQUEST -> sendLinks(player);
                case LINK_CONTROL -> linked(player, payload.arg()).ifPresent(link -> {
                    dev.codexforknowledge.item.ChipLinks.control(player, link);
                    sendLinks(player);
                });
                case LINK_REMOVE -> {
                    dev.codexforknowledge.item.Chip.of(player).ifPresent(chip -> dev.codexforknowledge.item.ChipLinks.remove(chip, payload.arg()));
                    sendLinks(player);
                }
                case PATHFIND -> {
                    if (!ModList.get().isLoaded("ftbquests")) return;
                    dev.codexforknowledge.integration.ftbquests.Pathfinder.locate(player);
                }
            }
        });
    }

    /** The link at {@code index} of the player's active Chip, when its Network module works. */
    private static java.util.Optional<net.minecraft.core.GlobalPos> linked(ServerPlayer player, int index) {
        if (!dev.codexforknowledge.item.Chip.hasModule(player, dev.codexforknowledge.item.ChipModule.NETWORK)) return java.util.Optional.empty();
        return dev.codexforknowledge.item.Chip.of(player).map(dev.codexforknowledge.item.ChipLinks::links)
                .filter(l -> index >= 0 && index < l.size()).map(l -> l.get(index));
    }

    private static void sendLinks(ServerPlayer player) {
        java.util.List<dev.codexforknowledge.item.ChipLinks.Status> out = new java.util.ArrayList<>();
        if (dev.codexforknowledge.item.Chip.hasModule(player, dev.codexforknowledge.item.ChipModule.NETWORK)) {
            dev.codexforknowledge.item.Chip.of(player).ifPresent(chip -> {
                for (var link : dev.codexforknowledge.item.ChipLinks.links(chip)) out.add(dev.codexforknowledge.item.ChipLinks.status(player, link));
            });
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new ChipLinksPayload(out));
    }

    @EventBusSubscriber(modid = CodexForKnowledge.MODID)
    static final class Registration {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("3").optional().playToServer(TYPE, STREAM_CODEC, GuideActionPayload::handle);
        }
    }
}
