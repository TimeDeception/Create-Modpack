package dev.codexforknowledge.network;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.research.Research;
import dev.codexforknowledge.research.ResearchTableBlockEntity;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Research Table screen -> server: print a finished Codex. The server checks the table, the research and the cost. */
public record ResearchActionPayload(BlockPos pos, ResourceLocation entry) implements CustomPacketPayload {
    public static final Type<ResearchActionPayload> TYPE = new Type<>(CodexForKnowledge.id("research_action"));
    public static final StreamCodec<ByteBuf, ResearchActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ResearchActionPayload::pos,
            ResourceLocation.STREAM_CODEC, ResearchActionPayload::entry,
            ResearchActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(ResearchActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(payload.pos().getCenter()) > 64
                    || !(player.level().getBlockEntity(payload.pos()) instanceof ResearchTableBlockEntity table)) return;
            if (table.rpm() <= 0) {
                player.displayClientMessage(Component.translatable("codexforknowledge.research.print.no_rotation").withStyle(ChatFormatting.RED), true);
                return;
            }
            var r = Research.print(player, payload.entry());
            player.displayClientMessage(Component.translatable("codexforknowledge.research.print." + r.name().toLowerCase(Locale.ROOT))
                    .withStyle(r == Research.Print.OK ? ChatFormatting.GREEN : ChatFormatting.RED), true);
            if (r == Research.Print.OK) {
                player.level().playSound(null, payload.pos(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.BLOCKS, 1f, 1f);
            }
        });
    }

    @EventBusSubscriber(modid = CodexForKnowledge.MODID)
    static final class Registration {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToServer(TYPE, STREAM_CODEC, ResearchActionPayload::handle);
        }
    }
}
