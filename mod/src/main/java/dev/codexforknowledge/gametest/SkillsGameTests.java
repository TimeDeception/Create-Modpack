package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.Levels;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.SkillEffects;
import dev.codexforknowledge.skills.SkillXpSources;
import dev.codexforknowledge.skills.Skills;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 7: skill XP, levels, points, active bonus, nodes and their attribute effects, Death affinity, hints. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class SkillsGameTests {
    private static final ResourceLocation TOUGH = CodexForKnowledge.id("test/tough");
    private static final ResourceLocation TOUGHER = CodexForKnowledge.id("test/tougher");

    private SkillsGameTests() {}

    @GameTest(template = "empty")
    public static void levelCurve(GameTestHelper helper) {
        helper.assertTrue(Levels.totalFor(1) == 50 && Levels.totalFor(10) == 1625, "curve totals " + Levels.totalFor(10));
        helper.assertTrue(Levels.levelFor(1624) == 9 && Levels.levelFor(1625) == 10, "levelFor");
        helper.assertTrue(Levels.levelFor(Long.MAX_VALUE / 4) == Levels.MAX_LEVEL, "cap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void xpGivesLevelsAndPoints(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        int before = Skills.points(p);
        Skills.addXp(p, Skill.MINING, Levels.totalFor(3));
        helper.assertTrue(Skills.of(p).level(Skill.MINING) == 3, "level " + Skills.of(p).level(Skill.MINING));
        helper.assertTrue(Skills.points(p) == before + 3, "one point per level");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void activeSkillsGetBonus(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        helper.assertTrue(Skills.setActive(p, List.of(Skill.FARMING)), "set active");
        helper.assertTrue(Skills.addXp(p, Skill.FARMING, 10) == 15, "active +50%");
        helper.assertTrue(Skills.addXp(p, Skill.MINING, 10) == 10, "inactive unchanged");
        helper.assertTrue(!Skills.setActive(p, List.of(Skill.FARMING, Skill.MINING, Skill.COMBAT)), "three active accepted");
        Skills.toggleActive(p, Skill.MINING);
        Skills.toggleActive(p, Skill.COMBAT); // third: replaces the oldest (farming)
        helper.assertTrue(Skills.of(p).active().equals(List.of(Skill.MINING, Skill.COMBAT)), "toggle " + Skills.of(p).active());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void buyingNodesAppliesEffects(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        double base = p.getAttributeValue(Attributes.MAX_HEALTH);
        p.setData(ModAttachments.SKILL_POINTS, 0);
        helper.assertTrue(Skills.buy(p, TOUGH) == Skills.BuyResult.LEVEL_TOO_LOW, "level check");
        Skills.addXp(p, Skill.COMBAT, Levels.totalFor(1)); // level 1 -> 1 point
        helper.assertTrue(Skills.buy(p, TOUGH) == Skills.BuyResult.NOT_ENOUGH_POINTS, "points check (cost 2)");
        helper.assertTrue(Skills.buy(p, TOUGHER) == Skills.BuyResult.MISSING_PREREQUISITE, "prerequisite check");
        p.setData(ModAttachments.SKILL_POINTS, 10);
        helper.assertTrue(Skills.buy(p, TOUGH) == Skills.BuyResult.OK, "buy rank 1");
        helper.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == base + 2, "rank 1 effect");
        helper.assertTrue(Skills.buy(p, TOUGH) == Skills.BuyResult.OK, "buy rank 2");
        helper.assertTrue(Skills.buy(p, TOUGH) == Skills.BuyResult.MAX_RANK, "max rank");
        SkillEffects.apply(p);
        SkillEffects.apply(p); // re-applying (login, respawn, reload) must not stack
        helper.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == base + 4, "rank 2, no stacking: " + p.getAttributeValue(Attributes.MAX_HEALTH));
        helper.assertTrue(Skills.points(p) == 6, "points spent: " + Skills.points(p));
        helper.assertTrue(Skills.buy(p, CodexForKnowledge.id("test/nope")) == Skills.BuyResult.UNKNOWN, "unknown node");
        int refunded = Skills.reset(p);
        helper.assertTrue(refunded == 4 && Skills.points(p) == 10, "respec refund " + refunded);
        helper.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == base, "effects removed on respec");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathAffinityAndExploration(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        SkillXpSources.onPlayerDied(p);
        helper.assertTrue(Skills.of(p).xp(Skill.DEATH) == SkillXpSources.DEATH_XP, "death xp");
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(helper.getLevel());
        SkillXpSources.onKill(p, zombie);
        helper.assertTrue(Skills.of(p).xp(Skill.COMBAT) == 10, "zombie: half of 20 health, got " + Skills.of(p).xp(Skill.COMBAT));
        helper.assertTrue(Skills.of(p).xp(Skill.DEATH) == SkillXpSources.DEATH_XP + SkillXpSources.HOSTILE_KILL_DEATH_XP, "hostile kill feeds Death");
        var biome = ResourceLocation.withDefaultNamespace("plains");
        helper.assertTrue(SkillXpSources.visitBiome(p, biome) && !SkillXpSources.visitBiome(p, biome), "new biome once");
        helper.assertTrue(Skills.of(p).xp(Skill.EXPLORATION) == SkillXpSources.NEW_BIOME_XP, "biome xp");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void classEarnedAtLevelFive(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        var blacksmith = CodexForKnowledge.id("blacksmith");
        Skills.addXp(p, Skill.COMBAT, Levels.totalFor(Skills.EARN_LEVEL));
        helper.assertTrue(!dev.codexforknowledge.skills.Classes.of(p).unlocked(blacksmith), "earned with one skill");
        Skills.addXp(p, Skill.SMITHING, Levels.totalFor(Skills.EARN_LEVEL));
        helper.assertTrue(Skills.of(p).hinted().contains("codexforknowledge:blacksmith"), "blacksmith not recorded: " + Skills.of(p).hinted());
        helper.assertTrue(dev.codexforknowledge.skills.Classes.of(p).unlocked(blacksmith), "blacksmith not earned at level 5");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void timberFindsNaturalTreesOnly(GameTestHelper helper) {
        // A column straight up from the 1x1x1 template, so it can't overlap neighbouring tests; cleared afterwards.
        for (int y = 1; y <= 4; y++) helper.setBlock(0, y, 0, net.minecraft.world.level.block.Blocks.OAK_LOG);
        helper.setBlock(0, 5, 0, net.minecraft.world.level.block.Blocks.OAK_LEAVES);
        var level = helper.getLevel();
        var origin = helper.absolutePos(new net.minecraft.core.BlockPos(0, 1, 0));
        try {
            helper.assertTrue(dev.codexforknowledge.skills.TreeFelling.findTree(level, origin, 32).size() == 3, "3 logs above the cut");
            helper.assertTrue(dev.codexforknowledge.skills.TreeFelling.findTree(level, origin, 2).size() == 2, "limit");
            helper.setBlock(0, 5, 0, net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            helper.assertTrue(dev.codexforknowledge.skills.TreeFelling.findTree(level, origin, 32).isEmpty(), "player-placed leaves: not a tree");
            helper.assertTrue(dev.codexforknowledge.skills.TreeFelling.maxLogs(0) == 0 && dev.codexforknowledge.skills.TreeFelling.maxLogs(1) == 32
                    && dev.codexforknowledge.skills.TreeFelling.maxLogs(3) == 128, "ranks");
        } finally {
            for (int y = 1; y <= 5; y++) helper.setBlock(0, y, 0, net.minecraft.world.level.block.Blocks.AIR);
        }
        helper.succeed();
    }
}
