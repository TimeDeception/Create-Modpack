package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.food.Gourmet;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.SkillEffects;
import dev.codexforknowledge.skills.Skills;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 7b: food effects and Gourmet (first tastes, milestones, permanent bonuses). */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class GourmetGameTests {
    private GourmetGameTests() {}

    @GameTest(template = "empty")
    public static void firstTasteCountsOnceWithEffects(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        double armor = p.getAttributeValue(Attributes.ARMOR);
        var potato = new ItemStack(Items.BAKED_POTATO);
        helper.assertTrue(Gourmet.entryFor(p.registryAccess(), potato).map(e -> e.getKey().getPath().equals("test_baked_potato")).orElse(false),
                "listed item should beat tags");
        helper.assertTrue(Gourmet.eat(p, potato), "first taste");
        helper.assertTrue(p.hasEffect(MobEffects.LUCK), "buff applied");
        helper.assertTrue(p.getAttributeValue(Attributes.ARMOR) == armor + 1, "first-taste bonus");
        helper.assertTrue(Skills.of(p).xp(Skill.FARMING) >= Gourmet.FIRST_TASTE_XP, "cooking xp");
        helper.assertTrue(!Gourmet.eat(p, potato), "second taste counted");
        SkillEffects.apply(p);
        helper.assertTrue(p.getAttributeValue(Attributes.ARMOR) == armor + 1, "bonus stacked on re-apply");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void milestonesGiveHearts(GameTestHelper helper) {
        helper.assertTrue(Gourmet.milestonesReached(4) == 0 && Gourmet.milestonesReached(5) == 1
                && Gourmet.milestonesReached(35) == 4 && Gourmet.milestonesReached(1000) == 7, "milestone steps");
        var p = TestPlayers.create(helper);
        double health = p.getAttributeValue(Attributes.MAX_HEALTH);
        p.setData(ModAttachments.EATEN_FOODS, Set.of(ResourceLocation.withDefaultNamespace("apple"), ResourceLocation.withDefaultNamespace("carrot"),
                ResourceLocation.withDefaultNamespace("melon_slice"), ResourceLocation.withDefaultNamespace("cookie")));
        Gourmet.eat(p, new ItemStack(Items.BREAD)); // 5th different food
        helper.assertTrue(p.getAttributeValue(Attributes.MAX_HEALTH) == health + Gourmet.HEALTH_PER_MILESTONE, "milestone heart: " + p.getAttributeValue(Attributes.MAX_HEALTH));
        helper.assertTrue(p.hasEffect(MobEffects.ABSORPTION), "bread tag buff");
        helper.succeed();
    }
}
