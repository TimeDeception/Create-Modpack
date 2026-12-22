package dev.codexforknowledge.gametest;

import com.alessandro.astages.infrastructure.integration.kubejs.util.KubeJSServerUtils;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.integration.astages.AStagesCompat;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.Stages;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Milestone 4: enforcement through AStages. Fixtures (gametest_only condition):
 * knowledge/test/locks.json locks minecraft:crafting_table (recipe) and minecraft:loom (machine);
 * chapter/test_later.json is chapter 2 containing the "neoforge" mod.
 */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class AStagesGameTests {
    private static final ResourceLocation LOCKS = CodexForKnowledge.id("test/locks");

    private AStagesGameTests() {}

    @GameTest(template = "empty")
    public static void stageNames(GameTestHelper helper) {
        helper.assertTrue(Stages.forEntry(LOCKS).equals("codex.codexforknowledge.test.locks"), Stages.forEntry(LOCKS));
        helper.assertTrue(Stages.forChapter(2).equals("codex.chapter.2"), Stages.forChapter(2));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void locksAreRegistered(GameTestHelper helper) {
        var r = AStagesCompat.lastReport();
        helper.assertTrue(r.entryItemLocks() >= 1, "no entry item lock (loom): " + r);
        helper.assertTrue(r.entryRecipeLocks() >= 1, "no entry recipe lock (crafting_table): " + r);
        helper.assertTrue(r.chapterModLocks() >= 1, "no chapter mod lock (test chapter 2): " + r);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void guideItemsAreExemptFromChapterLocks(GameTestHelper helper) {
        var guide = new dev.codexforknowledge.knowledge.KnowledgeEntry("codexforknowledge", dev.codexforknowledge.knowledge.Tier.UNCOMMON,
                java.util.Optional.empty(), java.util.List.of(), java.util.List.of(), java.util.List.of(net.minecraft.resources.ResourceLocation.withDefaultNamespace("loom")),
                java.util.List.of(), java.util.List.of(), java.util.List.of(new dev.codexforknowledge.knowledge.TaughtBy(CodexForKnowledge.id("codex"), java.util.Optional.empty())), 1);
        var exempt = AStagesCompat.exemptItems(java.util.Map.of(CodexForKnowledge.id("test/guide"), guide));
        helper.assertTrue(exempt.contains(dev.codexforknowledge.registry.ModItems.CODEX.get()), "guide item not exempt: " + exempt);
        helper.assertTrue(exempt.contains(net.minecraft.world.item.Items.LOOM), "machine not exempt: " + exempt);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void learningGrantsAndForgettingRemovesStage(GameTestHelper helper) {
        var player = TestPlayers.create(helper);
        String stage = Stages.forEntry(LOCKS);
        helper.assertFalse(KubeJSServerUtils.playerHasStage(player, stage), "fresh player already has " + stage);
        Knowledge.learn(player, LOCKS);
        helper.assertTrue(KubeJSServerUtils.playerHasStage(player, stage), "learning did not grant " + stage);
        Knowledge.forget(player, LOCKS);
        helper.assertFalse(KubeJSServerUtils.playerHasStage(player, stage), "forgetting did not remove " + stage);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loginReconcilesStages(GameTestHelper helper) {
        var player = TestPlayers.create(helper);
        Knowledge.learn(player, LOCKS);
        KubeJSServerUtils.removeStageFromPlayer(player, Stages.forEntry(LOCKS), false, false, false); // drifted
        KubeJSServerUtils.addStageToPlayer(player, "codex.stale.entry", false, false, false);         // stale
        KubeJSServerUtils.addStageToPlayer(player, "codex.chapter.2", false, false, false);           // chapter: kept
        AStagesCompat.reconcile(player);
        helper.assertTrue(KubeJSServerUtils.playerHasStage(player, Stages.forEntry(LOCKS)), "learned stage not restored");
        helper.assertFalse(KubeJSServerUtils.playerHasStage(player, "codex.stale.entry"), "stale codex stage not removed");
        helper.assertTrue(KubeJSServerUtils.playerHasStage(player, "codex.chapter.2"), "chapter stage wrongly removed");
        helper.succeed();
    }
}
