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
        add(ModItems.CODEX_GUIDE.get(), "Codex Guide");
        add(ModItems.ROUGH_GEM.get(), "Rough Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.INSIGHT).get(), "Insight Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.SCHOLAR).get(), "Scholar Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.PATHFINDER).get(), "Pathfinder Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.FORTUNE).get(), "Fortune Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.AWARENESS).get(), "Awareness Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.PONDER).get(), "Ponder Gem");
        add(ModItems.GEMS.get(dev.codexforknowledge.item.Gem.CRAFTING).get(), "Crafting Gem");
        add("itemGroup." + CodexForKnowledge.MODID, "Codex for Knowledge");

        add("commands." + CodexForKnowledge.MODID + ".ping", "Codex for Knowledge %s is ready");
        add("commands." + CodexForKnowledge.MODID + ".list", "%s knows %s entries: %s");
        add("commands." + CodexForKnowledge.MODID + ".learn", "Learned %s: %s of %s player(s) changed");
        add("commands." + CodexForKnowledge.MODID + ".forget", "Forgot %s: %s of %s player(s) changed");

        add(CodexForKnowledge.MODID + ".configuration.title", "Codex for Knowledge");
        add(CodexForKnowledge.MODID + ".configuration.lockRecipes", "Lock recipes until learned");

        String M = CodexForKnowledge.MODID;
        add(M + ".affinities.button", "Affinities");
        add(M + ".affinities.title", "Affinities");
        add(M + ".affinities.hint", "They grow from what you do. Hover one to see what it gives.");
        add(M + ".affinities.level", "Level %s");
        add(M + ".affinities.milestones.tech", "Level 10: insight into this tech's machines · Level 20: its first Codex, free");
        add(M + ".affinities.milestones.element", "Level 10: weather resistance · Level 25: an aura that helps its Create machines");
        add(M + ".affinity.level_up", "%s affinity: level %s");
        add(M + ".affinity.free_codex", "Your %s affinity taught you %s.");
        add(M + ".affinity.reward.insight", "%s insight: that tech's machines now explain themselves in tooltips.");
        add(M + ".affinity.reward.resist", "%s affinity: you now shrug off the weather it knows.");
        add(M + ".affinity.reward.aura", "%s aura: its Create machines near you work better.");
        add(M + ".affinity.kinetic", "Kinetic");
        add(M + ".affinity.kinetic.desc", "Create and its add-ons: build and craft with them. Faster mining.");
        add(M + ".affinity.electric", "Electric");
        add(M + ".affinity.electric.desc", "Crafts & Additions, New Age, Power Grid, Oritech. Faster movement.");
        add(M + ".affinity.arcane", "Arcane");
        add(M + ".affinity.arcane.desc", "Enchanting, Apotheosis, Enchantment Industry. More luck.");
        add(M + ".affinity.logic", "Logic");
        add(M + ".affinity.logic.desc", "Integrated Dynamics and computers. Longer reach.");
        add(M + ".affinity.nature", "Nature");
        add(M + ".affinity.nature.desc", "Crops, breeding, cooking and farm machines. More health.");
        add(M + ".affinity.fire", "Fire");
        add(M + ".affinity.fire.desc", "Heat, the Nether, burning foes, blaze burners. Burn shorter, hit with fire. Aura: blaze burners last longer.");
        add(M + ".temperature.label", "Temp:");
        add(M + ".temperature.info_display", "Temperature (Codex)");
        add(M + ".temperature.icy", "Icy");
        add(M + ".temperature.cold", "Cold");
        add(M + ".temperature.neutral", "Neutral");
        add(M + ".temperature.warm", "Warm");
        add(M + ".temperature.hot", "Hot");
        add(M + ".affinity.water", "Water");
        add(M + ".affinity.water.desc", "Swimming, rain, cold places, water wheels. Breathe and swim better, hit with cold. Aura: water wheels give more SU.");
        add(M + ".affinity.air", "Air");
        add(M + ".affinity.air.desc", "Heights, flight, storms, windmills. Softer falls. Aura: windmills give more SU.");
        add(M + ".affinity.earth", "Earth");
        add(M + ".affinity.earth.desc", "Mining stone, the deep, millstones and drills. Armor and steadiness. Aura: millstones grind faster.");
        add(M + ".gem.insight", "Insight");
        add(M + ".gem.insight.desc", "Locked recipes show their ingredients.");
        add(M + ".gem.scholar", "Scholar");
        add(M + ".gem.scholar.desc", "+10%% Scholarship XP.");
        add(M + ".gem.pathfinder", "Pathfinder");
        add(M + ".gem.pathfinder.desc", "Finds where your pinned quest wants you to go.");
        add(M + ".gem.fortune", "Fortune");
        add(M + ".gem.fortune.desc", "Codices drop 25%% more often.");
        add(M + ".gem.awareness", "Awareness");
        add(M + ".gem.awareness.desc", "A heartbeat warns of nearby hostiles. Rare guide: they glow.");
        add(M + ".gem.ponder", "Ponder");
        add(M + ".gem.ponder.desc", "Tooltips explain machines and their recipes.");
        add(M + ".gem.crafting", "Crafting");
        add(M + ".gem.crafting.desc", "Pocket crafting. Uncommon guide: 10%% chance to keep an ingredient.");
        add(M + ".gem.crafting.title", "Pocket Crafting");
        add(M + ".gem.how", "Hold in your off hand, sneak + right-click your Codex Guide, then Socket.");
        add(M + ".gem.socket.ok", "Gem socketed.");
        add(M + ".gem.socket.no_guide", "You need a Codex Guide in your inventory.");
        add(M + ".gem.socket.not_a_gem", "Hold a gem in your off hand.");
        add(M + ".gem.socket.full", "Every socket is full. Your guide gains sockets as it reaches rarer tiers.");
        add(M + ".gem.socket.duplicate", "That gem is already socketed.");
        add(M + ".gem.pathfinder.cooldown", "Pathfinder is resting: %ss.");
        add(M + ".gem.pathfinder.no_pin", "Pin a quest first (in the quest book), then ask the Pathfinder.");
        add(M + ".gem.pathfinder.nothing", "Your pinned quests have no place or biome to find.");
        add(M + ".gem.pathfinder.found", "Pathfinder: %s for \"%s\" is near %s, %s (%s blocks).");
        add(M + ".gem.pathfinder.copy", "[Copy waypoint]");
        add(M + ".gem.ponder.entry", "Ponder: part of %s (%s)");
        add(M + ".gem.ponder.recipes", "Ponder: made by %s recipes, used in %s");
        add(M + ".guide.sockets", "Sockets: %s/%s");
        add(M + ".guide.sockets.title", "Codex Guide: Sockets");
        add(M + ".guide.sockets.summary", "%s guide · %s of %s sockets used");
        add(M + ".guide.sockets.remove", "Remove");
        add(M + ".guide.sockets.socket", "Socket gem");
        add(M + ".guide.sockets.socket_tip", "Sockets the gem in your off hand.");
        add(M + ".guide.sockets.craft", "Pocket craft");
        add(M + ".guide.sockets.pathfind", "Find target");
        add(M + ".guide.sockets.empty", "Empty socket");
        add(M + ".guide.sockets.asleep", "Asleep (no socket)");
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
        add(M + ".lock.entry", "Locked: %s, %s");
        add(M + ".lock.chapter", "Locked until Chapter %s: %s");
        add(M + ".lock.hint.codex", "Learn it from a Codex");
        add(M + ".lock.hint.guide", "Learn it from this mod's guide");
        add(M + ".emi.locked.entry", "%s: %s");
        add(M + ".emi.info.tier", "Tier: %s");
        add(M + ".emi.info.codex", "Learned from: a Codex");
        add(M + ".emi.info.guide", "Learned from: %s");
        add(M + ".emi.info.requires", "Needs %s other entries first");
        add(M + ".starter.given", "Welcome! Your Codex Guide and Quest Book are in your inventory. Press J for quests.");
        add(M + ".guide.tier", "Guide tier: %s");
        add(M + ".guide.tooltip", "Right-click to read. Grows with your knowledge.");
        add(M + ".guide.no_patchouli", "The Codex Guide needs Patchouli installed.");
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
        add(M + ".skills.hint", "Your %s have earned you the %s.");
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
        add(M + ".classes.how_hint", "Reach level %s in both skills to earn this class.");
        add(M + ".classes.how_quest", "Earned. Choose it on the Classes screen.");
        add(M + ".classes.hinted", "Hinted: finish its quest");
        add(M + ".classes.locked", "Locked");
        add(M + ".class.unlocked", "Class earned: %s (Common). Choose it on the skills screen (K → Classes).");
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

        // Economy (Milestone 11)
        add("block.codexforknowledge.commission_board", "Commission Board");
        add(M + ".board.commissions", "Commissions");
        add(M + ".board.shop", "Shop");
        add(M + ".board.deliver", "Deliver");
        add(M + ".board.delivered", "Delivered ✔");
        add(M + ".board.buy", "Buy (paid from your bank account)");
        add(M + ".board.balance", "Bank: %s");
        add(M + ".board.company", "%s · level %s · company account %s");
        add(M + ".board.no_company", "No company: pay goes to your bank. /codex company create <name>");
        add(M + ".board.none", "No commissions today");
        add(M + ".board.pays", "%s× %s → %s");
        add(M + ".board.plus_xp", " + %s %s XP");
        add(M + ".board.resets", "New orders each morning");
        add(M + ".board.xp_cap", "Skill XP bought today: %s/%s");
        add(M + ".board.offer_xp", "%s %s XP");
        add(M + ".board.offer_codex", "A %s Codex you don't know yet");
        add(M + ".commission.ok", "Commission delivered!");
        add(M + ".commission.unknown", "Unknown commission");
        add(M + ".commission.not_offered", "That commission isn't offered today");
        add(M + ".commission.done_today", "Already delivered today");
        add(M + ".commission.missing_items", "You don't have the items");
        add(M + ".shop.ok", "Bought!");
        add(M + ".shop.unknown", "Unknown offer");
        add(M + ".shop.cannot_afford", "Not enough money in your bank account");
        add(M + ".shop.xp_cap", "You've bought all the skill XP you can today");
        add(M + ".shop.nothing_left", "No Codex of that tier left for you to learn");
        add(M + ".company.ok", "Done");
        add(M + ".company.already_in_company", "You're already in a company (or they are)");
        add(M + ".company.not_in_company", "You're not in a company");
        add(M + ".company.bad_name", "Names are 3-24 letters, digits, spaces or ' & . -");
        add(M + ".company.name_taken", "That name is taken");
        add(M + ".company.not_founder", "Only the founder can do that");
        add(M + ".company.not_invited", "You haven't been invited to that company");
        add(M + ".company.cannot_afford", "Not enough money in your bank account");
        add(M + ".company.no_funds", "The company account doesn't have that much");
        add(M + ".company.invited", "You're invited to join %s: /codex company join <name>");
        add("commands." + M + ".bank", "Bank balance: %s");
        add("commands." + M + ".company.none", "You're not in a company. /codex company create <name>");
        add("commands." + M + ".company.info", "%s: level %s (%s reputation), account %s, commission pay +%s%%; members: %s");
        add("commands." + M + ".company.list", "%s companies: %s");
        add("commands." + M + ".commission.line", "  %s: %s× %s for %s %s");
        add("commands." + M + ".shop.line", "  %s: %s");
        add(M + ".configuration.commissionsPerDay", "Commissions per day");
        add(M + ".configuration.shopSkillXpPerDay", "Skill XP purchasable per day");

        add(CodexForKnowledge.MODID + ".emi.locked", "Locked");
        add(CodexForKnowledge.MODID + ".emi.locked.hint", "Learn it from a Codex");
    }
}
