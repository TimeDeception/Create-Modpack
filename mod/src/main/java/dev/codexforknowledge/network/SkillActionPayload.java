package dev.codexforknowledge.network;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Skill screen -> server: buy a node rank, or toggle an active skill. The server re-checks everything
 * ({@link Skills#buy}); the client only asks. Results come back through attachment sync.
 */
public record SkillActionPayload(Action action, String arg) implements CustomPacketPayload {
    public enum Action { BUY, TOGGLE_ACTIVE, CHOOSE_PRIMARY, CHOOSE_SECONDARY }

    public static final Type<SkillActionPayload> TYPE = new Type<>(CodexForKnowledge.id("skill_action"));
    public static final StreamCodec<ByteBuf, SkillActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Action.values()[i], Action::ordinal), SkillActionPayload::action,
            ByteBufCodecs.stringUtf8(256), SkillActionPayload::arg,
            SkillActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void handle(SkillActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            switch (payload.action()) {
                case BUY -> {
                    ResourceLocation id = ResourceLocation.tryParse(payload.arg());
                    if (id == null) return;
                    var result = Skills.buy(player, id);
                    if (result != Skills.BuyResult.OK) {
                        player.displayClientMessage(Component.translatable("codexforknowledge.skills.buy." + result.name().toLowerCase(java.util.Locale.ROOT))
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case CHOOSE_PRIMARY, CHOOSE_SECONDARY -> {
                    ResourceLocation id = ResourceLocation.tryParse(payload.arg());
                    if (id == null) return;
                    var result = dev.codexforknowledge.skills.Classes.choose(player, id, payload.action() == Action.CHOOSE_SECONDARY);
                    if (result != dev.codexforknowledge.skills.Classes.ChooseResult.OK) {
                        player.displayClientMessage(Component.translatable("codexforknowledge.class.choose." + result.name().toLowerCase(java.util.Locale.ROOT))
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case TOGGLE_ACTIVE -> {
                    for (Skill s : Skill.values()) {
                        if (s.getSerializedName().equals(payload.arg())) Skills.toggleActive(player, s);
                    }
                }
            }
        });
    }

    @EventBusSubscriber(modid = CodexForKnowledge.MODID)
    static final class Registration {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional().playToServer(TYPE, STREAM_CODEC, SkillActionPayload::handle);
        }
    }
}
