package dev.codexforknowledge.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.loot.CodexLoot;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 9: Codex loot respects the world-tier cap, prefers unknown knowledge, and parses from data. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class LootGameTests {
    private LootGameTests() {}

    @GameTest(template = "empty")
    public static void codexLootCapAndUnknownFirst(GameTestHelper helper) {
        var p = TestPlayers.create(helper);
        var access = helper.getLevel().registryAccess();
        var all = KnowledgeEntries.all(access);
        var random = RandomSource.create(42);
        for (int i = 0; i < 60; i++) {
            var id = CodexLoot.pick(access, p, 0, random).orElseThrow();
            helper.assertTrue(all.get(id).tier() == Tier.UNCOMMON, "Haven dropped " + id);
            helper.assertTrue(!id.getPath().startsWith("test/"), "test entry dropped");
        }
        boolean rare = false;
        for (int i = 0; i < 200 && !rare; i++) rare = all.get(CodexLoot.pick(access, p, 1, random).orElseThrow()).tier() == Tier.RARE;
        helper.assertTrue(rare, "Frontier never dropped Rare");
        // Know every Uncommon entry but one: Haven loot gives that one.
        ResourceLocation keep = CodexForKnowledge.id("scribing/basics");
        all.forEach((id, e) -> { if (e.tier() == Tier.UNCOMMON && !id.equals(keep)) Knowledge.learn(p, id); });
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(CodexLoot.pick(access, p, 0, random).orElseThrow().equals(keep), "unknown entry not preferred");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lootModifierParses(GameTestHelper helper) {
        var json = JsonParser.parseString("{\"type\":\"codexforknowledge:codex_loot\",\"conditions\":[],\"source\":\"chests\",\"chance\":0.12}");
        var result = IGlobalLootModifier.DIRECT_CODEC.parse(helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE), json);
        helper.assertTrue(result.result().isPresent(), "modifier: " + result.error().map(Object::toString).orElse(""));
        helper.succeed();
    }
}
