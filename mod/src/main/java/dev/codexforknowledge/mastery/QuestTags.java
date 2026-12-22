package dev.codexforknowledge.mastery;

import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.resources.ResourceLocation;

/**
 * Tags a pack author puts on FTB Quests objects to hook them into the Codex (docs/QUESTS.md):
 * <pre>
 * quest  : codex/mod/create                    -> counts toward Create mastery (quest share, part of the regular 80%)
 * quest  : codex/challenge/create              -> a Create challenge or puzzle (the last 20%: 80% -> 100%)
 * task   : codex/mastery/create/50             -> completes at 50% Create mastery (progress bar = current %)
 * task   : codex/knows/codexforknowledge/scribing/basics  -> completes once that entry is learned
 * reward : codex/teach/codexforknowledge/scribing/basics  -> teaches the entry
 * reward : codex/book/codexforknowledge/scribing/basics   -> gives a Codex book containing it
 * reward : codex/starter_kit                               -> gives the starter kits (once per player)
 * reward : codex/random_book/uncommon                      -> a Codex for a random entry of that tier the player lacks
 * reward : codex/skill_points/2                            -> adds skill points
 * </pre>
 */
public final class QuestTags {
    private static final Pattern MOD = Pattern.compile("[a-z0-9_.-]+");

    public record MasteryTask(String mod, int percent) {}

    private QuestTags() {}

    public static Optional<String> questMod(String tag) {
        String rest = after(tag, "codex/mod/");
        return rest != null && MOD.matcher(rest).matches() ? Optional.of(rest) : Optional.empty();
    }

    public static Optional<MasteryTask> masteryTask(String tag) {
        String rest = after(tag, "codex/mastery/");
        if (rest == null) return Optional.empty();
        int slash = rest.lastIndexOf('/');
        if (slash <= 0) return Optional.empty();
        String mod = rest.substring(0, slash);
        try {
            int pct = Integer.parseInt(rest.substring(slash + 1));
            return MOD.matcher(mod).matches() && pct >= 1 && pct <= 100 ? Optional.of(new MasteryTask(mod, pct)) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static Optional<dev.codexforknowledge.knowledge.Tier> randomBookReward(String tag) {
        String rest = after(tag, "codex/random_book/");
        if (rest == null) return Optional.empty();
        for (var t : dev.codexforknowledge.knowledge.Tier.values()) if (t.getSerializedName().equals(rest)) return Optional.of(t);
        return Optional.empty();
    }

    public static Optional<Integer> skillPointsReward(String tag) {
        String rest = after(tag, "codex/skill_points/");
        try {
            int n = rest == null ? 0 : Integer.parseInt(rest);
            return n >= 1 && n <= 100 ? Optional.of(n) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public static boolean starterKitReward(String tag) {
        return "codex/starter_kit".equals(tag);
    }

    public static Optional<ResourceLocation> knowsTask(String tag) {
        return entry(tag, "codex/knows/");
    }

    public static Optional<ResourceLocation> teachReward(String tag) {
        return entry(tag, "codex/teach/");
    }

    public static Optional<ResourceLocation> bookReward(String tag) {
        return entry(tag, "codex/book/");
    }

    /** "<prefix><namespace>/<path...>" -> namespace:path */
    private static Optional<ResourceLocation> entry(String tag, String prefix) {
        String rest = after(tag, prefix);
        if (rest == null) return Optional.empty();
        int slash = rest.indexOf('/');
        if (slash <= 0 || slash == rest.length() - 1) return Optional.empty();
        return Optional.ofNullable(ResourceLocation.tryBuild(rest.substring(0, slash), rest.substring(slash + 1)));
    }

    private static String after(String tag, String prefix) {
        return tag != null && tag.startsWith(prefix) && tag.length() > prefix.length() ? tag.substring(prefix.length()) : null;
    }
}
