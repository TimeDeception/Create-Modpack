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

        add(CodexForKnowledge.MODID + ".emi.locked", "Locked");
        add(CodexForKnowledge.MODID + ".emi.locked.hint", "Learn it from a Codex");
    }
}
