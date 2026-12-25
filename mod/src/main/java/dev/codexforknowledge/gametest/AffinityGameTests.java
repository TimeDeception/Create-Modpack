package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.skills.Affinities;
import dev.codexforknowledge.skills.Affinity;
import dev.codexforknowledge.skills.Levels;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 14d: affinities. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class AffinityGameTests {
    private AffinityGameTests() {}

    @GameTest(template = "empty")
    public static void techFollowsNamespaces(GameTestHelper helper) {
        helper.assertTrue(Affinity.techOf("create").equals(Optional.of(Affinity.KINETIC)), "create");
        helper.assertTrue(Affinity.techOf("create_connected").equals(Optional.of(Affinity.KINETIC)), "create_ add-on");
        helper.assertTrue(Affinity.techOf("create_new_age").equals(Optional.of(Affinity.ELECTRIC)), "New Age is electric, not kinetic");
        helper.assertTrue(Affinity.techOf("integrateddynamics").equals(Optional.of(Affinity.LOGIC)), "integrated*");
        helper.assertTrue(Affinity.techOf("minecraft").isEmpty(), "vanilla has no tech");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void levelsGiveStats(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        double armor = p.getAttributeValue(Attributes.ARMOR);
        Affinities.addXp(p, Affinity.EARTH, Levels.totalFor(10));
        helper.assertTrue(Affinities.level(p, Affinity.EARTH) == 10, "level " + Affinities.level(p, Affinity.EARTH));
        helper.assertTrue(Math.abs(p.getAttributeValue(Attributes.ARMOR) - (armor + 0.8)) < 1e-6, "Earth 10 = +0.8 armor, got " + p.getAttributeValue(Attributes.ARMOR));
        helper.assertTrue(Affinities.of(p).rewarded().contains("earth/10"), "resist milestone not recorded");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void techMilestones(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        Affinities.addXp(p, Affinity.KINETIC, Levels.totalFor(Affinity.FREE_CODEX_LEVEL));
        var r = Affinities.of(p).rewarded();
        helper.assertTrue(r.contains("kinetic/10") && r.contains("kinetic/20"), "milestones " + r);
        helper.succeed();
    }
}
