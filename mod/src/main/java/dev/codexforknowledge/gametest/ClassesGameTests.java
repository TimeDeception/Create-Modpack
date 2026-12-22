package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.Config;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.ClassAbilities;
import dev.codexforknowledge.skills.Classes;
import dev.codexforknowledge.skills.Levels;
import dev.codexforknowledge.skills.PlayerClass;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 7c: unlocking, choosing, perks, tiers, class change price, secondary slot, abilities. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class ClassesGameTests {
    private static final ResourceLocation TEST = CodexForKnowledge.id("test_class");
    private static final ResourceLocation BLACKSMITH = CodexForKnowledge.id("blacksmith");
    private static final ResourceLocation NODE = CodexForKnowledge.id("test/class_node");

    private ClassesGameTests() {}

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    @GameTest(template = "empty")
    public static void unlockChooseAndPerks(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        double luck = p.getAttributeValue(Attributes.LUCK);
        helper.assertTrue(Classes.choose(p, TEST, false) == Classes.ChooseResult.NOT_UNLOCKED, "chosen before unlock");
        helper.assertTrue(Classes.unlock(p, TEST) && !Classes.unlock(p, TEST), "unlock once");
        helper.assertTrue(Classes.choose(p, TEST, false) == Classes.ChooseResult.OK, "choose primary");
        helper.assertTrue(near(p.getAttributeValue(Attributes.LUCK), luck + 1), "class stat x1 (Common)");
        helper.assertTrue(Skills.addXp(p, Skill.MINING, 100) == 125, "class skill +25% XP");
        helper.assertTrue(Skills.addXp(p, Skill.COMBAT, 100) == 100, "other skill unchanged");
        // Class node: cost 2, discounted to 1 (mining is a class skill); effects scale with the class.
        p.setData(ModAttachments.SKILL_POINTS, 1);
        double armor = p.getAttributeValue(Attributes.ARMOR);
        helper.assertTrue(Skills.buy(p, NODE) == Skills.BuyResult.OK, "class node with discount");
        helper.assertTrue(near(p.getAttributeValue(Attributes.ARMOR), armor + 2), "class node effect");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void classCodexAndLevelsRaiseTier(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        double luck = p.getAttributeValue(Attributes.LUCK);
        Classes.unlock(p, TEST);
        Classes.choose(p, TEST, false);
        Knowledge.learn(p, PlayerClass.codexFor(TEST, Tier.UNCOMMON));
        helper.assertTrue(Classes.of(p).tier(TEST) == Tier.COMMON, "tier up without skill levels");
        Skills.addXp(p, Skill.MINING, Levels.totalFor(15));
        Skills.addXp(p, Skill.FARMING, Levels.totalFor(15));
        helper.assertTrue(Classes.of(p).tier(TEST) == Tier.UNCOMMON, "tier " + Classes.of(p).tier(TEST));
        helper.assertTrue(near(p.getAttributeValue(Attributes.LUCK), luck + 1.25), "stats x1.25: " + p.getAttributeValue(Attributes.LUCK));
        helper.assertTrue(Knowledge.has(p, CodexForKnowledge.id("scribing/basics")), "Uncommon blueprint taught");
        helper.succeed();
    }

    /** Every real class: its Uncommon Codex alone, or one skill at 15, is not enough; both skills at 15 are. */
    @GameTest(template = "empty")
    public static void everyClassNeedsBothSkillLevels(GameTestHelper helper) {
        var registry = Skills.classes(helper.getLevel().registryAccess()).orElseThrow();
        int checked = 0;
        for (var e : registry.entrySet()) {
            ResourceLocation id = e.getKey().location();
            if (id.equals(TEST)) continue;
            var skills = e.getValue().skills();
            var p = TestPlayers.create(helper);
            Classes.unlock(p, id);
            Classes.choose(p, id, false);
            Knowledge.learn(p, PlayerClass.codexFor(id, Tier.UNCOMMON));
            helper.assertTrue(Classes.of(p).tier(id) == Tier.COMMON, id + ": Uncommon with no skill levels");
            Skills.addXp(p, skills.get(0), Levels.totalFor(15));
            helper.assertTrue(Classes.of(p).tier(id) == Tier.COMMON, id + ": Uncommon with only " + skills.get(0));
            Skills.addXp(p, skills.get(1), Levels.totalFor(15));
            helper.assertTrue(Classes.of(p).tier(id) == Tier.UNCOMMON, id + ": not Uncommon with both skills at 15");
            checked++;
        }
        helper.assertTrue(checked == 6, "expected 6 classes, checked " + checked);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void changingClassCostsAndRefunds(GameTestHelper helper) {
        String item = Config.CLASS_CHANGE_ITEM.get();
        int count = Config.CLASS_CHANGE_COUNT.get();
        Config.CLASS_CHANGE_ITEM.set("minecraft:emerald");
        Config.CLASS_CHANGE_COUNT.set(1);
        try {
            var p = TestPlayers.create(helper, false); // creative changes class for free
            Classes.unlock(p, TEST);
            Classes.unlock(p, BLACKSMITH);
            Classes.choose(p, TEST, false);
            p.setData(ModAttachments.SKILL_POINTS, 1);
            Skills.buy(p, NODE);
            helper.assertTrue(Classes.choose(p, BLACKSMITH, false) == Classes.ChooseResult.CANNOT_PAY, "changed without paying");
            p.getInventory().add(new ItemStack(Items.EMERALD, 1));
            helper.assertTrue(Classes.choose(p, BLACKSMITH, false) == Classes.ChooseResult.OK, "paid change");
            helper.assertTrue(p.getInventory().countItem(Items.EMERALD) == 0, "price taken");
            helper.assertTrue(Skills.of(p).nodes().isEmpty() && Skills.points(p) == 1, "nodes refunded");
            helper.assertTrue(Classes.of(p).tier(TEST) == Tier.COMMON && Classes.of(p).unlocked(TEST), "old class kept");
        } finally {
            Config.CLASS_CHANGE_ITEM.set(item);
            Config.CLASS_CHANGE_COUNT.set(count);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void secondarySlotNeedsMaster(GameTestHelper helper) {
        boolean open = Config.SECONDARY_CLASS_ALWAYS_OPEN.get();
        try {
            Config.SECONDARY_CLASS_ALWAYS_OPEN.set(false);
            var p = TestPlayers.create(helper);
            Classes.unlock(p, TEST);
            Classes.unlock(p, BLACKSMITH);
            helper.assertTrue(Classes.choose(p, TEST, true) == Classes.ChooseResult.SLOT_LOCKED, "secondary before primary");
            Classes.choose(p, BLACKSMITH, false);
            helper.assertTrue(Classes.choose(p, TEST, true) == Classes.ChooseResult.SLOT_LOCKED, "secondary without Master");
            Config.SECONDARY_CLASS_ALWAYS_OPEN.set(true);
            helper.assertTrue(Classes.choose(p, TEST, true) == Classes.ChooseResult.OK, "secondary when open");
            helper.assertTrue(near(Classes.scale(Classes.of(p), TEST), 0.5), "secondary gets half");
        } finally {
            Config.SECONDARY_CLASS_ALWAYS_OPEN.set(open);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cheatDeathFromUncommonWithCooldown(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        Classes.unlock(p, TEST);
        Classes.choose(p, TEST, false);
        helper.assertTrue(!ClassAbilities.tryCheatDeath(p), "Common has no ability");
        p.setData(ModAttachments.CLASSES, Classes.of(p).withTier(TEST, Tier.UNCOMMON));
        helper.assertTrue(ClassAbilities.tryCheatDeath(p) && p.getHealth() == 1.0F, "cheated death at Uncommon");
        helper.assertTrue(!ClassAbilities.tryCheatDeath(p), "cooldown ignored");
        helper.succeed();
    }
}
