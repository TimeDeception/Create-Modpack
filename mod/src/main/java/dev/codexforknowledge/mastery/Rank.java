package dev.codexforknowledge.mastery;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Mastery ranks per mod (blueprint section 6). */
public enum Rank {
    NOVICE(0, ChatFormatting.GRAY),
    APPRENTICE(25, ChatFormatting.GREEN),
    JOURNEYMAN(50, ChatFormatting.AQUA),
    EXPERT(75, ChatFormatting.LIGHT_PURPLE),
    MASTER(100, ChatFormatting.GOLD);

    private final int threshold;
    private final ChatFormatting color;

    Rank(int threshold, ChatFormatting color) {
        this.threshold = threshold;
        this.color = color;
    }

    public int threshold() {
        return threshold;
    }

    public static Rank of(int percent) {
        Rank result = NOVICE;
        for (Rank r : values()) if (percent >= r.threshold) result = r;
        return result;
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.rank." + name().toLowerCase(java.util.Locale.ROOT)).withStyle(color);
    }
}
