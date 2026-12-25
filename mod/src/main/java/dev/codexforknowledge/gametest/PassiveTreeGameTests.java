package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.Affinities;
import dev.codexforknowledge.skills.Affinity;
import dev.codexforknowledge.skills.Levels;
import dev.codexforknowledge.skills.PassiveTree;
import dev.codexforknowledge.skills.Skills;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 15: the shared passive tree (connection rule, refunds when the tree changes) and affinity points. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class PassiveTreeGameTests {
    private static final ResourceLocation ROOT = CodexForKnowledge.id("test/tree_root");
    private static final ResourceLocation LEAF = CodexForKnowledge.id("test/tree_leaf");
    private static final ResourceLocation FAR = CodexForKnowledge.id("test/tree_far");

    private PassiveTreeGameTests() {}

    @GameTest(template = "empty")
    public static void nodesMustConnect(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        p.setData(ModAttachments.SKILL_POINTS, 10);
        helper.assertTrue(Skills.buy(p, LEAF) == Skills.BuyResult.NOT_CONNECTED, "leaf without root");
        helper.assertTrue(Skills.buy(p, ROOT) == Skills.BuyResult.OK, "start node");
        helper.assertTrue(Skills.buy(p, LEAF) == Skills.BuyResult.OK, "linked to root");
        helper.assertTrue(Skills.buy(p, FAR) == Skills.BuyResult.OK, "linked to leaf");
        helper.assertTrue(Skills.points(p) == 7, "points " + Skills.points(p));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void changedTreeRefunds(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        p.setData(ModAttachments.SKILL_POINTS, 0);
        // As if the tree changed under the player: the root is gone from their nodes, and a removed node is still owned.
        var s = Skills.of(p).withRank(LEAF, 1).withRank(FAR, 1).withRank(CodexForKnowledge.id("test/removed_node"), 2);
        p.setData(ModAttachments.SKILLS, s);
        int refund = PassiveTree.prune(p);
        helper.assertTrue(refund == 4, "refund " + refund);
        helper.assertTrue(Skills.of(p).nodes().isEmpty(), "pruned " + Skills.of(p).nodes());
        helper.assertTrue(Skills.points(p) == 4, "points " + Skills.points(p));
        helper.assertTrue(PassiveTree.prune(p) == 0, "second prune does nothing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void affinitiesGivePoints(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        p.setData(ModAttachments.SKILL_POINTS, 0);
        p.setData(ModAttachments.AFFINITIES, Affinities.of(p).withXp(Affinity.WATER, Levels.totalFor(10)));
        Affinities.checkRewards(p, Affinity.WATER);
        helper.assertTrue(Skills.points(p) == 2, "two points at level 10: " + Skills.points(p));
        Affinities.checkRewards(p, Affinity.WATER);
        helper.assertTrue(Skills.points(p) == 2, "once only");
        helper.succeed();
    }
}
