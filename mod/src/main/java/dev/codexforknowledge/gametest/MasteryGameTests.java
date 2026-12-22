package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.mastery.Mastery;
import dev.codexforknowledge.mastery.QuestTags;
import dev.codexforknowledge.mastery.Rank;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 6: mastery scoring and the quest tags. (FTB Quests itself isn't in the test runtime.) */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class MasteryGameTests {
    private MasteryGameTests() {}

    @GameTest(template = "empty")
    public static void questTagsParse(GameTestHelper helper) {
        helper.assertTrue(QuestTags.masteryTask("codex/mastery/create/50").map(t -> t.mod().equals("create") && t.percent() == 50).orElse(false), "mastery task");
        helper.assertTrue(QuestTags.masteryTask("codex/mastery/create/0").isEmpty(), "0% accepted");
        helper.assertTrue(QuestTags.masteryTask("codex/mastery/create/101").isEmpty(), "101% accepted");
        helper.assertTrue(QuestTags.masteryTask("codex/mastery/Create!/50").isEmpty(), "bad mod id accepted");
        helper.assertTrue(QuestTags.questMod("codex/mod/create").orElse("").equals("create"), "quest mod");
        helper.assertTrue(QuestTags.knowsTask("codex/knows/codexforknowledge/scribing/basics")
                .map(id -> id.equals(CodexForKnowledge.id("scribing/basics"))).orElse(false), "knows task");
        helper.assertTrue(QuestTags.bookReward("codex/book/codexforknowledge/scribing/basics").isPresent(), "book reward");
        helper.assertTrue(QuestTags.teachReward("codex/teach/oops").isEmpty(), "malformed teach accepted");
        helper.assertTrue(QuestTags.starterKitReward("codex/starter_kit"), "starter kit tag");
        helper.assertTrue(QuestTags.randomBookReward("codex/random_book/uncommon").orElse(null) == dev.codexforknowledge.knowledge.Tier.UNCOMMON, "random book tag");
        helper.assertTrue(QuestTags.randomBookReward("codex/random_book/legendary").isEmpty(), "unknown tier accepted");
        helper.assertTrue(QuestTags.skillPointsReward("codex/skill_points/2").orElse(0) == 2, "skill points tag");
        helper.assertTrue(QuestTags.skillPointsReward("codex/skill_points/0").isEmpty(), "0 points accepted");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void knowledgeDrivesMastery(GameTestHelper helper) {
        var player = TestPlayers.create(helper);
        // codexforknowledge entries: scribing/basics (1 point) + scribing/advanced (2 points); nothing craftable, no quests.
        helper.assertTrue(Mastery.of(player, "codexforknowledge").percent() == 0, "fresh mastery not 0");
        Knowledge.learn(player, CodexForKnowledge.id("scribing/basics"));
        int afterBasics = Mastery.of(player, "codexforknowledge").percent();
        helper.assertTrue(afterBasics == 26, "basics should give 1/3 of 80 = 26%, got " + afterBasics);
        Knowledge.learn(player, CodexForKnowledge.id("scribing/advanced"));
        var full = Mastery.of(player, "codexforknowledge");
        // All regular content = 80% = Master (complete); the last 20% needs codex/challenge quests.
        helper.assertTrue(full.percent() == 80 && full.rank() == Rank.MASTER, "all entries should be 80% Master, got " + full);
        helper.assertTrue(full.challenges().isEmpty(), "challenges without FTB Quests");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftingRaisesMastery(GameTestHelper helper) {
        var player = TestPlayers.create(helper);
        var before = Mastery.of(player, "minecraft");
        helper.assertTrue(before.crafting().isPresent(), "minecraft should have craftable items");
        player.awardStat(Stats.ITEM_CRAFTED.get(Items.CRAFTING_TABLE), 1);
        player.awardStat(Stats.ITEM_CRAFTED.get(Items.STICK), 1);
        var after = Mastery.of(player, "minecraft");
        helper.assertTrue(after.crafting().getAsDouble() > before.crafting().getAsDouble(), "crafting share did not grow: " + after);
        helper.assertTrue(Mastery.of(player, "no_such_mod").hasAnySource() == false, "unknown mod has a source");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void randomBookPicksUnknownEntryElseSkillPoint(GameTestHelper helper) {
        var player = TestPlayers.create(helper);
        var picked = dev.codexforknowledge.rewards.CodexRewards.randomBook(player, dev.codexforknowledge.knowledge.Tier.RARE);
        // Rare: scribing/advanced (requires basics) is the only one -> picked even though not yet readable.
        helper.assertTrue(picked.map(id -> id.equals(CodexForKnowledge.id("scribing/advanced"))).orElse(false), "rare roll picked " + picked);
        helper.assertTrue(player.getInventory().countItem(dev.codexforknowledge.registry.ModItems.CODEX.get()) == 1, "no Codex given");
        Knowledge.learn(player, CodexForKnowledge.id("scribing/basics"));
        Knowledge.learn(player, CodexForKnowledge.id("scribing/advanced"));
        int before = player.getData(dev.codexforknowledge.registry.ModAttachments.SKILL_POINTS);
        helper.assertTrue(dev.codexforknowledge.rewards.CodexRewards.randomBook(player, dev.codexforknowledge.knowledge.Tier.RARE).isEmpty(), "nothing left to roll");
        helper.assertTrue(player.getData(dev.codexforknowledge.registry.ModAttachments.SKILL_POINTS) == before + 1, "fallback skill point not given");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ranksFollowThresholds(GameTestHelper helper) {
        helper.assertTrue(Rank.of(0) == Rank.NOVICE && Rank.of(19) == Rank.NOVICE, "novice");
        helper.assertTrue(Rank.of(20) == Rank.APPRENTICE && Rank.of(40) == Rank.JOURNEYMAN, "apprentice/journeyman");
        helper.assertTrue(Rank.of(60) == Rank.EXPERT && Rank.of(80) == Rank.MASTER && Rank.of(99) == Rank.MASTER, "expert/master");
        helper.assertTrue(Rank.of(100) == Rank.GRANDMASTER, "grandmaster");
        helper.succeed();
    }
}
