package dev.codexforknowledge.skills;

/**
 * Skill level curve. Going from level L to L+1 costs {@code 50 + 25 * L} XP, so level 10 needs 1,625 XP in total and
 * level 50 (the cap) needs 33,125. Each level gained grants one skill point.
 */
public final class Levels {
    public static final int MAX_LEVEL = 50;

    private Levels() {}

    /** XP needed to go from {@code level} to {@code level + 1}. */
    public static long toNext(int level) {
        return 50L + 25L * level;
    }

    /** Total XP needed to reach {@code level}. */
    public static long totalFor(int level) {
        int l = Math.max(0, Math.min(level, MAX_LEVEL));
        return 50L * l + 25L * l * (l - 1) / 2;
    }

    public static int levelFor(long xp) {
        int level = 0;
        while (level < MAX_LEVEL && xp >= totalFor(level + 1)) level++;
        return level;
    }

    /** Progress inside the current level, 0..1 (1 at the cap). */
    public static double progress(long xp) {
        int level = levelFor(xp);
        if (level >= MAX_LEVEL) return 1;
        return (double) (xp - totalFor(level)) / toNext(level);
    }
}
