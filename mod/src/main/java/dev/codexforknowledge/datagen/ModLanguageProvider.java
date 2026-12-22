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
        add(M + ".skills.active_tooltip", "Active: +50%% XP for this skill (two at most; free to change)");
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
        add("commands." + M + ".skills.world_tier", "  World tier: %s (skill XP ×%s, Codex loot up to %s)");
        add("commands." + M + ".skills.line", "  %s: level %s (%s/%s XP)%s");
        add("commands." + M + ".skills.active_mark", " ★ active");
        add("commands." + M + ".skills.nodes", "  Nodes: %s");
        add("commands." + M + ".skills.xp", "Added %s %s XP to %s player(s)");
        add("commands." + M + ".skills.reset", "Reset skill nodes of %s player(s): %s points refunded");
        add("commands." + M + ".skills.active", "Active skills set");
        add("commands." + M + ".skills.active_invalid", "Pick one or two different skills");

        // Classes (Milestone 7c)
        add(M + ".skills.buy.class_required", "Needs its class");
        add(M + ".skills.node.class_scaled", "Class node: effects x%s (class tier)");
        add(M + ".classes.button", "Classes");
        add(M + ".classes.title", "Classes");
        add(M + ".classes.primary", "Primary");
        add(M + ".classes.secondary", "Secondary");
        add(M + ".classes.is_primary", "★ Primary");
        add(M + ".classes.is_secondary", "☆ Secondary");
        add(M + ".classes.secondary_tooltip", "A second class with half the perks. Opens at Master (80%%) in any mod.");
        add(M + ".classes.first_free", "Your first pick for this slot is free.");
        add(M + ".classes.change_cost", "Changing costs %s × %s and refunds your skill nodes.");
        add(M + ".classes.skills", "Skills: %s (+25%% XP each, × tier)");
        add(M + ".classes.tier", "Tier: %s (perks ×%s)");
        add(M + ".classes.ability", "Ability: %s");
        add(M + ".classes.ability_from_uncommon", " (from Uncommon)");
        add(M + ".classes.next", "Next tier: %s");
        add(M + ".classes.next_codex", "  Class Codex: %s");
        add(M + ".classes.next_level", "  %s level %s (now %s)");
        add(M + ".classes.how_hint", "Reach level %s in both skills to get a hint.");
        add(M + ".classes.how_quest", "Hinted! Finish its quest in \"Choose a Path\" to unlock it.");
        add(M + ".classes.hinted", "Hinted: finish its quest");
        add(M + ".classes.locked", "Locked");
        add(M + ".class.unlocked", "Class unlocked: %s. Choose it on the skills screen (K → Classes).");
        add(M + ".class.chosen", "You are now a %s.");
        add(M + ".class.chosen_secondary", "Secondary class: %s.");
        add(M + ".class.tier_up", "%s reached %s! Class perks are now ×%s.");
        add(M + ".class.ability_now", "%s: %s");
        add(M + ".class.cannot_pay", "Changing class costs %s × %s");
        add(M + ".class.choose.ok", "Class chosen");
        add(M + ".class.choose.unknown", "Unknown class");
        add(M + ".class.choose.not_unlocked", "That class isn't unlocked yet");
        add(M + ".class.choose.already", "You already have that class there");
        add(M + ".class.choose.slot_locked", "The secondary slot opens at Master (80%%) in any mod, after a primary class");
        add(M + ".class.choose.cannot_pay", "You can't pay for the change");
        add(M + ".ability.field_repair", "Field Repair");
        add(M + ".ability.field_repair.desc", "Every 10 s, mends held and worn gear by %s×2 durability.");
        add(M + ".ability.efficient_builder", "Efficient Builder");
        add(M + ".ability.efficient_builder.desc", "%s%% chance to keep a Create-family block you place.");
        add(M + ".ability.pathfinder", "Pathfinder");
        add(M + ".ability.pathfinder.desc", "+%s%% speed while sprinting.");
        add(M + ".ability.bountiful_harvest", "Bountiful Harvest");
        add(M + ".ability.bountiful_harvest.desc", "%s%% chance for an extra crop when harvesting.");
        add(M + ".ability.rich_veins", "Rich Veins");
        add(M + ".ability.rich_veins.desc", "%s%% chance for an extra drop from ores.");
        add(M + ".ability.cheat_death", "Cheat Death");
        add(M + ".ability.cheat_death.desc", "Survive a fatal blow with 1 health and a shield; ready again after %s minutes.");
        add(M + ".ability.cheat_death.used", "You cheated death! Ready again in %s minutes.");
        add("commands." + M + ".class.header", "Classes of %s: primary %s, secondary %s");
        add("commands." + M + ".class.line", "  %s: %s (perks ×%s)");
        add("commands." + M + ".class.unlock", "Unlocked %s for %s player(s) (admin: skips the hint and quest)");
        add("commands." + M + ".class.tier", "Set %s to %s for %s player(s) (admin: skips the Class Codex and skill levels)");
        add(M + ".configuration.classChangeItem", "Class change price: item");
        add(M + ".configuration.classChangeCount", "Class change price: count");
        add(M + ".configuration.secondaryClassAlwaysOpen", "Secondary class slot always open");

        // Food (Milestone 7b)
        add(M + ".food.effect", "When eaten: %s (%s)");
        add(M + ".food.new", "New food! Tasting it counts toward Gourmet");
        add(M + ".gourmet.first_taste", "First taste: %s (%s foods tasted)");
        add(M + ".gourmet.milestone", "Gourmet: %s different foods! +1 heart, for good.");
        add("commands." + M + ".skills.gourmet", "%s has tasted %s foods: %s Gourmet heart(s); next at %s");

        add(CodexForKnowledge.MODID + ".emi.locked", "Locked");
        add(CodexForKnowledge.MODID + ".emi.locked.hint", "Learn it from a Codex");
    }
}
