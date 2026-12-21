package dev.codexforknowledge.knowledge;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * Knowledge tiers: COMMON..MYTHIC match Apotheosis's loot rarities (decision D4); SOURCE (red) is the post-endgame
 * tier of Chapter Five. COMMON is known by everyone from the start, so only UNCOMMON and above ever lock anything.
 */
public enum Tier implements StringRepresentable {
    COMMON("common", ChatFormatting.GRAY),
    UNCOMMON("uncommon", ChatFormatting.GREEN),
    RARE("rare", ChatFormatting.BLUE),
    EPIC("epic", ChatFormatting.DARK_PURPLE),
    MYTHIC("mythic", ChatFormatting.GOLD),
    /** Chapter Five: over-powered, after the endgame. Beyond Apotheosis's rarities and its Pinnacle world tier. */
    SOURCE("source", ChatFormatting.RED);

    public static final Codec<Tier> CODEC = StringRepresentable.fromEnum(Tier::values);

    private final String name;
    private final ChatFormatting color;

    Tier(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public ChatFormatting color() {
        return color;
    }

    public boolean knownByDefault() {
        return this == COMMON;
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.tier." + name).withStyle(color);
    }
}
