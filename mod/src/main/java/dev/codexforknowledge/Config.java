package dev.codexforknowledge;

import net.neoforged.neoforge.common.ModConfigSpec;

/** SERVER config: per world, synced to clients, so every player sees the same rules. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue LOCK_RECIPES = BUILDER
            .comment("Hide and block recipes until the player has learned them from a Codex.",
                     "Turn off while building content to see every recipe.")
            .define("lockRecipes", true);

    public static final ModConfigSpec.IntValue CURRENT_CHAPTER = BUILDER
            .comment("The newest released chapter (1.0 = 1). Mods of later chapters are locked as a whole",
                     "(see data/*/codexforknowledge/chapter/*.json and docs/CHAPTERS.md).")
            .defineInRange("currentChapter", 1, 1, 5);

    public static final ModConfigSpec.BooleanValue GIVE_STARTER_KIT = BUILDER
            .comment("Give each player the starter kits (data/*/codexforknowledge/starter_kit/*.json) on their first join.",
                     "Off by default: the first quest offers the kit as an optional reward (reward tag codex/starter_kit).")
            .define("giveStarterKit", false);

    public static final ModConfigSpec.IntValue CRAFTING_TARGET = BUILDER
            .comment("Mastery: how many distinct items of a mod a player must craft for the full crafting share",
                     "(or all of them, if the mod has fewer). Big mods like Create make hundreds of items.")
            .defineInRange("masteryCraftingTarget", 32, 1, 10000);

    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
