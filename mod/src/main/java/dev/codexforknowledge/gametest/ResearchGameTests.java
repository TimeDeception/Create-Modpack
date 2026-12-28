package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.CodexItem;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModBlocks;
import dev.codexforknowledge.registry.ModItems;
import dev.codexforknowledge.research.PlayerResearch;
import dev.codexforknowledge.research.Research;
import dev.codexforknowledge.research.ResearchTableBlockEntity;
import dev.codexforknowledge.research.Rotation;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Research Table: what can be studied, studied items opening alone, research teaching the entry, printing. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class ResearchGameTests {
    private static final ResourceLocation ENTRY = CodexForKnowledge.id("test/research");
    private static final ResourceLocation LOCKS = CodexForKnowledge.id("test/locks"); // gametest-only: machine minecraft:loom
    private static final ResourceLocation DIAMOND = ResourceLocation.withDefaultNamespace("diamond");

    private ResearchGameTests() {}

    private static LockRules.World gatedWorld(GameTestHelper helper, Tier tier) {
        var entry = new KnowledgeEntry("minecraft", tier, Optional.empty(), List.of(), List.of(),
                List.of(ResourceLocation.withDefaultNamespace("loom")), List.of(ResourceLocation.withDefaultNamespace("paper")), List.of(),
                List.of(), 1, List.of("minecraft"));
        return LockRules.World.build(Map.of(ENTRY, entry), List.of(),
                helper.getLevel().getServer().getRecipeManager().getRecipes(), helper.getLevel().registryAccess());
    }

    private static LockRules.Player player(Set<ResourceLocation> known, Set<ResourceLocation> studied) {
        return new LockRules.Player(known, 1, n -> true, true, studied);
    }

    @GameTest(template = "empty")
    public static void studiedItemOpensOnItsOwn(GameTestHelper helper) {
        var w = gatedWorld(helper, Tier.RARE);
        helper.assertTrue(Research.required(w, ENTRY) == 5, "Rare needs 5 items, got " + Research.required(w, ENTRY));
        helper.assertTrue(Research.pool(w, ENTRY).contains(Items.LOOM), "machines are in the pool");
        helper.assertTrue(!Research.pool(w, ENTRY).contains(Items.PAPER), "materials are not in the pool");

        var fresh = player(Set.of(), Set.of());
        helper.assertTrue(Research.check(w, fresh, Items.DIAMOND).verdict() == Research.Verdict.OK, "diamond not studyable");
        helper.assertTrue(Research.check(w, fresh, Items.PAPER).verdict() == Research.Verdict.FAMILIAR, "paper is familiar");
        helper.assertTrue(Research.check(w, player(Set.of(ENTRY), Set.of()), Items.DIAMOND).verdict() == Research.Verdict.KNOWN, "known entry");

        var studied = player(Set.of(), Set.of(DIAMOND));
        helper.assertTrue(Research.check(w, studied, Items.DIAMOND).verdict() == Research.Verdict.STUDIED, "studied twice");
        helper.assertTrue(LockRules.item(Items.DIAMOND, w, studied).isEmpty(), "studied item still locked");
        helper.assertTrue(LockRules.item(Items.EMERALD, w, studied).isPresent(), "studying opened the whole mod");
        helper.assertTrue(LockRules.recipe(DIAMOND, w, studied).isEmpty(), "studied item's recipe still locked");
        helper.assertTrue(LockRules.recipe(ResourceLocation.withDefaultNamespace("stick"), w, studied).isPresent(), "other recipes opened");
        helper.assertTrue(LockRules.item(Items.LOOM, w, player(Set.of(), Set.of(ResourceLocation.withDefaultNamespace("loom")))).isPresent(),
                "a studied machine opened before its entry");
        helper.assertTrue(Research.progress(w, ENTRY, Set.of(DIAMOND, ResourceLocation.withDefaultNamespace("paper"))) == 1, "progress counts the pool only");

        // Hints: something made from diamonds, then more of the same entry; never the studied item.
        var hints = Research.hints(w, fresh, PlayerResearch.EMPTY, ENTRY, Items.DIAMOND,
                helper.getLevel().getServer().getRecipeManager().getRecipes(), helper.getLevel().registryAccess(), helper.getLevel().getRandom());
        helper.assertTrue(hints.size() == Research.HINTS_PER_STUDY && !hints.contains(DIAMOND), "hints " + hints);
        helper.assertTrue(Research.check(w, fresh, net.minecraft.core.registries.BuiltInRegistries.ITEM.get(hints.get(0))).verdict()
                == Research.Verdict.OK, "first hint can't be studied: " + hints.get(0));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void requiredNeverExceedsThePool(GameTestHelper helper) {
        helper.assertTrue(Research.required(Tier.UNCOMMON, 10) == 3 && Research.required(Tier.EPIC, 10) == 8, "tier counts");
        helper.assertTrue(Research.required(Tier.EPIC, 2) == 2, "capped by the pool");
        helper.assertTrue(Research.required(Tier.COMMON, 10) == 0, "Common needs nothing");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void tableStudiesTeachesAndPrints(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos, ModBlocks.RESEARCH_TABLE.get());
        var be = (ResearchTableBlockEntity) helper.getBlockEntity(pos);
        Rotation.testRpm = 256; // 25 ticks of work
        helper.assertTrue(!be.insert(p, new ItemStack(Items.PAPER)), "familiar item accepted");
        ItemStack loom = new ItemStack(Items.LOOM, 2);
        helper.assertTrue(be.insert(p, loom), "loom refused");
        helper.assertTrue(loom.getCount() == 1, "took more than one");
        helper.succeedWhen(() -> {
            helper.assertTrue(Knowledge.has(p, LOCKS), "research did not teach test/locks yet");
            Rotation.testRpm = -1;
            helper.assertTrue(be.studying().isEmpty(), "item not used up");
            helper.assertTrue(Research.of(p).studied(ResourceLocation.withDefaultNamespace("loom")), "loom not recorded");
            p.getInventory().clearContent(); // the starter kit holds books
            helper.assertTrue(Research.print(p, LOCKS) == Research.Print.NO_BOOK, "printed without a book");
            p.getInventory().add(new ItemStack(Items.BOOK));
            p.getInventory().add(new ItemStack(Items.INK_SAC));
            helper.assertTrue(Research.print(p, LOCKS) == Research.Print.OK, "print failed");
            boolean printed = false;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(ModItems.CODEX.get()) && CodexItem.contents(s).equals(List.of(LOCKS))) printed = true;
            }
            helper.assertTrue(printed, "no printed Codex");
            helper.assertTrue(p.getInventory().countItem(Items.BOOK) == 0, "book not used");
            helper.assertTrue(Research.print(p, CodexForKnowledge.id("test/unresearched")) == Research.Print.NOT_RESEARCHED, "printed unresearched");
        });
    }
}
