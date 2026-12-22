package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * The activity skills (blueprint section 1b, decided 2026-12-21). Each one levels from doing its activity
 * ({@link SkillXpSources}); every level grants a skill point. DEATH is the Death affinity: it grows from killing
 * hostile mobs and from dying.
 */
public enum Skill implements StringRepresentable {
    COMBAT(ChatFormatting.RED),
    MINING(ChatFormatting.GRAY),
    SMITHING(ChatFormatting.GOLD),
    ENGINEERING(ChatFormatting.YELLOW),
    FARMING(ChatFormatting.GREEN),
    EXPLORATION(ChatFormatting.AQUA),
    SCHOLARSHIP(ChatFormatting.LIGHT_PURPLE),
    DEATH(ChatFormatting.DARK_PURPLE);

    public static final Codec<Skill> CODEC = StringRepresentable.fromEnum(Skill::values);
    public static final StreamCodec<ByteBuf, Skill> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Skill::ordinal);

    private final ChatFormatting color;

    Skill(ChatFormatting color) {
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public ChatFormatting color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.skill." + getSerializedName()).withStyle(color);
    }
}
