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
            .comment("Give each player the starter kits (data/*/codexforknowledge/starter_kit/*.json) on their first join:",
                     "by default the Codex Guide and the Quest Book. If off, the first quest gives them (reward tag codex/starter_kit).")
            .define("giveStarterKit", true);

    public static final ModConfigSpec.IntValue CRAFTING_TARGET = BUILDER
            .comment("Mastery: how many distinct items of a mod a player must craft for the full crafting share",
                     "(or all of them, if the mod has fewer). Big mods like Create make hundreds of items.")
            .defineInRange("masteryCraftingTarget", 32, 1, 10000);

    public static final ModConfigSpec.ConfigValue<String> CLASS_CHANGE_ITEM = BUILDER
            .comment("Price of changing a class slot (the first pick is free). Free if this item isn't in the pack.")
            .define("classChangeItem", "numismatics:crown");

    public static final ModConfigSpec.IntValue CLASS_CHANGE_COUNT = BUILDER
            .defineInRange("classChangeCount", 1, 0, 64);

    public static final ModConfigSpec.BooleanValue SECONDARY_CLASS_ALWAYS_OPEN = BUILDER
            .comment("Open the secondary class slot for everyone (normally: Master, 80%, in any mod).")
            .define("secondaryClassAlwaysOpen", false);

    public static final ModConfigSpec.ConfigValue<java.util.List<? extends Double>> WORLD_TIER_XP = BUILDER
            .comment("Skill XP multiplier per Apotheosis world tier: Haven, Frontier, Ascent, Summit, Pinnacle.")
            .defineList("worldTierXpMultipliers", java.util.List.of(1.0, 1.25, 1.5, 1.75, 2.0), () -> 1.0, o -> o instanceof Double d && d >= 0 && d <= 100);

    public static final ModConfigSpec.IntValue COMMISSIONS_PER_DAY = BUILDER
            .comment("How many commissions the Commission Board offers each day (the same for every player).")
            .defineInRange("commissionsPerDay", 3, 1, 20);

    public static final ModConfigSpec.IntValue SHOP_XP_PER_DAY = BUILDER
            .comment("Most skill XP a player can buy per day, so training never replaces fighting and crafting.")
            .defineInRange("shopSkillXpPerDay", 500, 0, 1_000_000);

    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
