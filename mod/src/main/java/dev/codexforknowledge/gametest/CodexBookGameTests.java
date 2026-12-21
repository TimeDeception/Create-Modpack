package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.CodexItem;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.KnowledgeIndex;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModItems;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 3: knowledge definitions, Codex books, guide books, recipe patterns. */
@SuppressWarnings("removal") // makeMockServerPlayerInLevel: supported on 1.21.1 (see KnowledgeGameTests)
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class CodexBookGameTests {
    private static final ResourceLocation BASICS = CodexForKnowledge.id("scribing/basics");
    private static final ResourceLocation ADVANCED = CodexForKnowledge.id("scribing/advanced");

    private CodexBookGameTests() {}

    @GameTest(template = "empty")
    public static void registryLoadsEntries(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var basics = KnowledgeEntries.get(access, BASICS);
        helper.assertTrue(basics.isPresent(), "scribing/basics not loaded");
        helper.assertTrue(basics.get().tier() == Tier.UNCOMMON, "basics tier " + basics.get().tier());
        helper.assertTrue(KnowledgeEntries.get(access, ADVANCED).map(e -> e.requires().contains(BASICS)).orElse(false),
                "advanced should require basics");
        // Guide entries carry neoforge:mod_loaded conditions; Apotheosis isn't in the test environment.
        helper.assertTrue(KnowledgeEntries.get(access, CodexForKnowledge.id("guides/apotheosis")).isEmpty(),
                "conditional entry loaded without its mod");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sourceTierParses(GameTestHelper helper) {
        var parsed = Tier.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, new com.google.gson.JsonPrimitive("source"));
        helper.assertTrue(parsed.result().orElse(null) == Tier.SOURCE, "\"source\" tier did not parse: " + parsed);
        helper.assertTrue(Tier.SOURCE.ordinal() > Tier.MYTHIC.ordinal(), "Source must rank above Mythic");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void codexTeachesItsContents(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        use(helper, player, CodexItem.withContents(ModItems.CODEX.get(), List.of(BASICS)));
        helper.assertTrue(Knowledge.has(player, BASICS), "reading the Codex did not teach basics");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void prerequisitesAreEnforcedAndOrdered(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        use(helper, player, CodexItem.withContents(ModItems.CODEX.get(), List.of(ADVANCED)));
        helper.assertFalse(Knowledge.has(player, ADVANCED), "advanced learned without its prerequisite");
        // Same book listing the dependant first: both must still be learned.
        use(helper, player, CodexItem.withContents(ModItems.CODEX.get(), List.of(ADVANCED, BASICS)));
        helper.assertTrue(Knowledge.has(player, BASICS) && Knowledge.has(player, ADVANCED),
                "dependency order not resolved: " + Knowledge.of(player));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void openingAGuideTeaches(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.KNOWLEDGE_BOOK)); // taught_by of basics
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        helper.assertTrue(Knowledge.has(player, BASICS), "guide right-click did not teach basics");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipePatternsExpand(GameTestHelper helper) {
        var id = CodexForKnowledge.id("test/planks");
        var entry = new KnowledgeEntry("minecraft", Tier.UNCOMMON, Optional.empty(), List.of(ResourceLocation.withDefaultNamespace("stick")),
                List.of("minecraft:*_planks"), List.of(), List.of(), List.of(), 1);
        var index = KnowledgeIndex.build(Map.of(id, entry), helper.getLevel().getServer().getRecipeManager().getRecipes());
        helper.assertTrue(index.entriesFor(ResourceLocation.withDefaultNamespace("oak_planks")).contains(id), "pattern missed oak_planks");
        helper.assertTrue(index.entriesFor(ResourceLocation.withDefaultNamespace("stick")).contains(id), "explicit recipe missed");
        helper.assertTrue(index.entriesFor(ResourceLocation.withDefaultNamespace("crafting_table")).isEmpty(), "unrelated recipe matched");
        helper.succeed();
    }

    private static void use(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
    }
}
