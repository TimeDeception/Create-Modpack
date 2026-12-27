package dev.codexforknowledge.gametest;

import com.google.gson.JsonParser;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.bees.ApiarySecrets;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Productive Bees secrets. The dev run has no Productive Bees, so this checks how its components are read (the
 * shapes its codecs write: a gene is {attribute, value, purity}; a treat holds a list of them) and that a missing mod
 * or component never counts.
 */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class ApiaryGameTests {
    private ApiaryGameTests() {}

    @GameTest(template = "empty")
    public static void geneComponents(GameTestHelper helper) {
        var pure = Optional.of(JsonParser.parseString("{\"attribute\":\"productivity\",\"value\":\"high\",\"purity\":100}"));
        var weak = Optional.of(JsonParser.parseString("{\"attribute\":\"productivity\",\"value\":\"high\",\"purity\":35}"));
        helper.assertTrue(ApiarySecrets.purity(pure) >= ApiarySecrets.PURE, "pure gene");
        helper.assertTrue(ApiarySecrets.purity(weak) == 35, "purity 35");
        helper.assertTrue(ApiarySecrets.purity(Optional.empty()) < 0, "no component");

        helper.assertTrue(ApiarySecrets.hasGenes(Optional.of(JsonParser.parseString("[{\"attribute\":\"temper\",\"value\":\"passive\",\"purity\":60}]"))), "treat with a gene");
        helper.assertTrue(!ApiarySecrets.hasGenes(Optional.of(JsonParser.parseString("[]"))), "plain treat");
        helper.assertTrue(!ApiarySecrets.hasGenes(Optional.empty()), "no list");

        var p = TestPlayers.create(helper, false);
        helper.assertTrue(ApiarySecrets.purity(ApiarySecrets.component(new ItemStack(Items.HONEYCOMB),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("productivebees", "gene_group"), p.registryAccess())) < 0,
                "missing mod reads as no gene");
        helper.assertTrue(!ApiarySecrets.award(p, ApiarySecrets.PLAYING_GOD), "no advancement without Productive Bees");
        helper.succeed();
    }
}
