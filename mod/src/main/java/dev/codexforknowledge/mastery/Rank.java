package dev.codexforknowledge.mastery;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Mastery ranks per mod (blueprint section 6). Master (80%) = complete; the last 20% is challenges. */
public enum Rank {
    NOVICE(0, ChatFormatting.GRAY),
    APPRENTICE(20, ChatFormatting.GREEN),
    JOURNEYMAN(40, ChatFormatting.AQUA),
    EXPERT(60, ChatFormatting.LIGHT_PURPLE),
    /** 80%: everything regular in the mod; counts as complete. */
    MASTER(80, ChatFormatting.GOLD),
    /** 100%: the mod's challenges and puzzles done too. */
    GRANDMASTER(100, ChatFormatting.YELLOW);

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
