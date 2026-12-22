package dev.codexforknowledge.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import dev.codexforknowledge.tiers.WorldTiers;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 8: world tiers scale skill XP and cap Codex loot tiers. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class WorldTierGameTests {
    private WorldTierGameTests() {}

    @GameTest(template = "empty")
    public static void worldTierScalesXp(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        var original = WorldTiers.provider();
        try {
            WorldTiers.setProvider(player -> player == p ? 2 : 0); // Ascent for this player only
            helper.assertTrue(WorldTiers.level(p) == 2, "level");
            helper.assertTrue(Skills.addXp(p, Skill.MINING, 100) == 150, "Ascent x1.5");
        } finally {
            WorldTiers.setProvider(original);
        }
        helper.assertTrue(Skills.addXp(p, Skill.MINING, 100) == 100, "back to Haven");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void codexTierCapsAndCondition(GameTestHelper helper) {
        helper.assertTrue(WorldTiers.maxCodexTier(0) == Tier.UNCOMMON && WorldTiers.maxCodexTier(1) == Tier.RARE
                && WorldTiers.maxCodexTier(2) == Tier.EPIC && WorldTiers.maxCodexTier(4) == Tier.MYTHIC, "codex caps");
        var ok = LootItemCondition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"condition\":\"codexforknowledge:world_tier\",\"min\":\"frontier\"}"));
        helper.assertTrue(ok.result().isPresent(), "condition parses: " + ok.error().map(Object::toString).orElse(""));
        var bad = LootItemCondition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"condition\":\"codexforknowledge:world_tier\",\"min\":\"moon\"}"));
        helper.assertTrue(bad.result().isEmpty(), "unknown tier accepted");
        helper.succeed();
    }
}
