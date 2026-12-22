package dev.codexforknowledge.datagen;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** English strings. Every user-facing text key lives here so nothing ships untranslated. */
public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, CodexForKnowledge.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModItems.CODEX.get(), "Codex");
        add("itemGroup." + CodexForKnowledge.MODID, "Codex for Knowledge");

        add("commands." + CodexForKnowledge.MODID + ".ping", "Codex for Knowledge %s is ready");
        add("commands." + CodexForKnowledge.MODID + ".list", "%s knows %s entries: %s");
        add("commands." + CodexForKnowledge.MODID + ".learn", "Learned %s: %s of %s player(s) changed");
        add("commands." + CodexForKnowledge.MODID + ".forget", "Forgot %s: %s of %s player(s) changed");

        add(CodexForKnowledge.MODID + ".configuration.title", "Codex for Knowledge");
        add(CodexForKnowledge.MODID + ".configuration.lockRecipes", "Lock recipes until learned");

        String M = CodexForKnowledge.MODID;
        for (var tier : dev.codexforknowledge.knowledge.Tier.values()) {
            String n = tier.getSerializedName();
            add(M + ".tier." + n, Character.toUpperCase(n.charAt(0)) + n.substring(1));
        }
        add(M + ".codex.blank", "A blank Codex");
        add(M + ".codex.teaches", "Teaches:");
        add(M + ".teach.learned", "From %s you learned: %s");
        add(M + ".teach.blocked", "You can't make sense of %s yet. First learn: %s");
        add(M + ".teach.nothing_new", "You already know everything in %s");
        add(M + ".teach.blank", "%s has nothing to teach");
        add(M + ".knowledge.codexforknowledge.scribing.basics", "Scribing Basics");
        add(M + ".knowledge.codexforknowledge.scribing.advanced", "Advanced Scribing");

        for (var rank : dev.codexforknowledge.mastery.Rank.values()) {
            String n = rank.name().toLowerCase(java.util.Locale.ROOT);
            add(M + ".rank." + n, Character.toUpperCase(n.charAt(0)) + n.substring(1));
        }
        add("commands." + M + ".mastery.header", "Mastery of %s (knowledge / quests / crafting / challenges). 80%% = Master, complete:");
        add("commands." + M + ".mastery.none", "  nothing yet");
        add("commands." + M + ".mastery.line", "  %s: %s%% %s  (%s / %s / %s / %s)");
        add(M + ".quest.reward", "a quest reward");
        add(M + ".reward.book", "You received a Codex: %s");
        add(M + ".reward.skill_points", "+%s skill point(s) (%s unspent)");
        add("curios.identifier.atlas", "Atlas"); // Curios slot name (data/codexforknowledge/curios/slots/atlas.json)
        add(M + ".lock.entry", "Locked: %s, %s");
        add(M + ".lock.chapter", "Locked until Chapter %s: %s");
        add(M + ".lock.hint.codex", "Learn it from a Codex");
        add(M + ".lock.hint.guide", "Learn it from this mod's guide");
        add(M + ".emi.locked.entry", "%s: %s");
        add(M + ".emi.info.tier", "Tier: %s");
        add(M + ".emi.info.codex", "Learned from: a Codex");
        add(M + ".emi.info.guide", "Learned from: %s");
        add(M + ".emi.info.requires", "Needs %s other entries first");
        add(M + ".starter.given", "Welcome! Your starter kit is in your inventory. Read the Field Notes first.");
        add(M + ".configuration.giveStarterKit", "Give starter kits on first join");
        add(M + ".configuration.currentChapter", "Current chapter");

        // Skills (Milestone 7)
        String[][] skills = {{"combat", "Combat"}, {"mining", "Mining"}, {"smithing", "Smithing"}, {"engineering", "Engineering"},
                {"farming", "Farming & Cooking"}, {"exploration", "Exploration"}, {"scholarship", "Scholarship"}, {"death", "Death Affinity"}};
        for (String[] sk : skills) add(M + ".skill." + sk[0], sk[1]);
        add("key.codexforknowledge.skills", "Open skills");
        add("key.categories.codexforknowledge", "Codex for Knowledge");
        add(M + ".skills.title", "Skills");
        add(M + ".skills.points", "%s skill points");
        add(M + ".skills.xp_tooltip", "%s / %s XP to the next level");
        add(M + ".skills.active_tooltip", "Active: +50% XP for this skill (two at most; free to change)");
        add(M + ".skills.no_nodes", "No skill nodes for this skill yet");
        add(M + ".skills.suggested", "Suggested classes: %s");
        add(M + ".skills.level_up", "%s reached level %s! +%s skill point(s). Press K to spend them.");
        add(M + ".skills.and", "%s and %s");
        add(M + ".skills.hint", "Your %s suggest the %s.");
        add(M + ".skills.node.rank_cost", "Rank %s/%s · %s point(s) per rank");
        add(M + ".skills.node.per_rank", " per rank");
        add(M + ".skills.node.level", "Needs %s level %s");
        add(M + ".skills.node.requires", "Needs: %s");
        add(M + ".skills.buy.ok", "Click to buy the next rank");
        add(M + ".skills.buy.unknown", "Unknown skill node");
        add(M + ".skills.buy.max_rank", "Fully ranked");
        add(M + ".skills.buy.level_too_low", "Skill level too low");
        add(M + ".skills.buy.missing_prerequisite", "Needs another node first");
        add(M + ".skills.buy.not_enough_points", "Not enough skill points");
        add("commands." + M + ".skills.header", "Skills of %s (%s unspent points):");
        add("commands." + M + ".skills.line", "  %s: level %s (%s/%s XP)%s");
        add("commands." + M + ".skills.active_mark", " ★ active");
        add("commands." + M + ".skills.nodes", "  Nodes: %s");
        add("commands." + M + ".skills.xp", "Added %s %s XP to %s player(s)");
        add("commands." + M + ".skills.reset", "Reset skill nodes of %s player(s): %s points refunded");
        add("commands." + M + ".skills.active", "Active skills set");
        add("commands." + M + ".skills.active_invalid", "Pick one or two different skills");

        add(CodexForKnowledge.MODID + ".emi.locked", "Locked");
        add(CodexForKnowledge.MODID + ".emi.locked.hint", "Learn it from a Codex");
    }
}
