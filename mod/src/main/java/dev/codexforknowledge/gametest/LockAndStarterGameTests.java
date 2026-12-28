package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.chapter.Chapter;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.knowledge.TaughtBy;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.starter.StarterKits;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 5: the shared lock rules (what EMI and tooltips show) and the first-join starter kit. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class LockAndStarterGameTests {
    private static final ResourceLocation ENTRY = CodexForKnowledge.id("test/rules");
    private static final ResourceLocation TABLE = ResourceLocation.withDefaultNamespace("crafting_table");
    private static final ResourceLocation STICK = ResourceLocation.withDefaultNamespace("stick");

    private LockAndStarterGameTests() {}

    private static LockRules.World world(GameTestHelper helper, Tier tier) {
        var entry = new KnowledgeEntry("minecraft", tier, Optional.empty(), List.of(TABLE), List.of(),
                List.of(ResourceLocation.withDefaultNamespace("loom")), List.of(ResourceLocation.withDefaultNamespace("paper")), List.of(),
                List.of(new TaughtBy(ResourceLocation.withDefaultNamespace("book"), Optional.empty())), 1);
        var chapter2 = new Chapter(2, Optional.empty(), List.of("minecraft"));
        return LockRules.World.build(Map.of(ENTRY, entry), List.of(chapter2),
                helper.getLevel().getServer().getRecipeManager().getRecipes(), helper.getLevel().registryAccess());
    }

    private static LockRules.Player player(Set<ResourceLocation> known, boolean chapterStage) {
        return new LockRules.Player(known, 1, n -> chapterStage, true);
    }

    @GameTest(template = "empty")
    public static void unlearnedEntryLocksItsRecipeAndMachine(GameTestHelper helper) {
        var w = world(helper, Tier.UNCOMMON);
        var p = player(Set.of(), true);
        helper.assertTrue(LockRules.recipe(TABLE, w, p).orElse(null) instanceof LockRules.EntryLock, "recipe not entry-locked");
        helper.assertTrue(LockRules.item(Items.LOOM, w, p).orElse(null) instanceof LockRules.EntryLock, "machine not entry-locked");
        var learned = player(Set.of(ENTRY), true);
        helper.assertTrue(LockRules.recipe(TABLE, w, learned).isEmpty(), "learned recipe still locked");
        helper.assertTrue(LockRules.item(Items.LOOM, w, learned).isEmpty(), "learned machine still locked");
        // A recipe that makes the machine shows locked even though the entry doesn't list it (any recipe type).
        var loom = ResourceLocation.withDefaultNamespace("loom");
        helper.assertTrue(LockRules.recipe(loom, w, p).orElse(null) instanceof LockRules.EntryLock, "machine's recipe not locked");
        helper.assertTrue(LockRules.recipe(loom, w, learned).isEmpty(), "learned machine's recipe still locked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gatedModWaitsForItsEntry(GameTestHelper helper) {
        // An Uncommon entry gating all of "minecraft", in Chapter One (no chapter lock).
        var entry = new KnowledgeEntry("minecraft", Tier.UNCOMMON, Optional.empty(), List.of(TABLE), List.of(),
                List.of(ResourceLocation.withDefaultNamespace("loom")), List.of(ResourceLocation.withDefaultNamespace("paper")), List.of(),
                List.of(), 1, List.of("minecraft"));
        var w = LockRules.World.build(Map.of(ENTRY, entry), List.of(),
                helper.getLevel().getServer().getRecipeManager().getRecipes(), helper.getLevel().registryAccess());
        var none = player(Set.of(), false);
        helper.assertTrue(LockRules.item(Items.DIAMOND, w, none).orElse(null) instanceof LockRules.EntryLock, "gated item open");
        helper.assertTrue(LockRules.recipe(STICK, w, none).orElse(null) instanceof LockRules.EntryLock, "gated recipe open");
        helper.assertTrue(LockRules.item(Items.PAPER, w, none).isEmpty(), "material of a gated mod locked");
        var learned = player(Set.of(ENTRY), false);
        helper.assertTrue(LockRules.item(Items.DIAMOND, w, learned).isEmpty(), "gate still shut after learning");
        helper.assertTrue(LockRules.recipe(STICK, w, learned).isEmpty(), "gated recipe still locked after learning");
        // Common entries never gate.
        var common = new KnowledgeEntry("minecraft", Tier.COMMON, Optional.empty(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), 1, List.of("minecraft"));
        var wc = LockRules.World.build(Map.of(ENTRY, common), List.of(),
                helper.getLevel().getServer().getRecipeManager().getRecipes(), helper.getLevel().registryAccess());
        helper.assertTrue(LockRules.item(Items.DIAMOND, wc, none).isEmpty(), "Common entry gated a mod");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void commonTierNeverLocks(GameTestHelper helper) {
        var w = world(helper, Tier.COMMON);
        helper.assertTrue(LockRules.recipe(TABLE, w, player(Set.of(), true)).isEmpty(), "Common recipe locked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void laterChapterLocksUntaughtContentOnly(GameTestHelper helper) {
        var w = world(helper, Tier.UNCOMMON);
        var noStage = player(Set.of(ENTRY), false);
        // Chapter 2 holds "minecraft": untaught recipes/items are chapter-locked...
        helper.assertTrue(LockRules.recipe(STICK, w, noStage).orElse(null) instanceof LockRules.ChapterLock, "untaught recipe not chapter-locked");
        helper.assertTrue(LockRules.item(Items.DIAMOND, w, noStage).orElse(null) instanceof LockRules.ChapterLock, "untaught item not chapter-locked");
        // ...but taught recipes, machines and guide items follow their entry only.
        helper.assertTrue(LockRules.recipe(TABLE, w, noStage).isEmpty(), "taught recipe chapter-locked");
        helper.assertTrue(LockRules.item(Items.LOOM, w, noStage).isEmpty(), "taught machine chapter-locked");
        helper.assertTrue(LockRules.item(Items.BOOK, w, noStage).isEmpty(), "guide item chapter-locked");
        // Materials (paper) and the recipes that make them stay open, and are never entry-locked.
        helper.assertTrue(LockRules.item(Items.PAPER, w, player(Set.of(), false)).isEmpty(), "material locked");
        helper.assertTrue(LockRules.recipe(ResourceLocation.withDefaultNamespace("paper"), w, noStage).isEmpty(), "material recipe chapter-locked");
        // The chapter stage lifts the chapter lock.
        helper.assertTrue(LockRules.recipe(STICK, w, player(Set.of(ENTRY), true)).isEmpty(), "chapter stage did not unlock");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void starterKitIsOptionalAndGivenOnce(GameTestHelper helper) {
        // The run directory keeps config files between runs; pin the value this test is about.
        dev.codexforknowledge.Config.GIVE_STARTER_KIT.set(false);
        var player = TestPlayers.create(helper);
        var guide = dev.codexforknowledge.registry.ModItems.CODEX_GUIDE.get();
        // giveStarterKit off: no automatic kit on join, the first quest gives it.
        helper.assertFalse(player.getData(ModAttachments.STARTER_KIT_GIVEN), "kit given on join although giveStarterKit is off");
        helper.assertTrue(player.getInventory().countItem(guide) == 0, "Codex Guide given on join");
        // Quest reward path.
        helper.assertTrue(StarterKits.give(player) >= 1, "quest reward gave nothing");
        helper.assertTrue(player.getInventory().countItem(guide) == 1, "expected the Codex Guide once");
        helper.assertTrue(StarterKits.give(player) == 0, "kit given twice");
        helper.assertTrue(player.getInventory().countItem(guide) == 1, "duplicate Codex Guide");
        dev.codexforknowledge.Config.GIVE_STARTER_KIT.set(true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oldFieldNotesBecomeTheGuide(GameTestHelper helper) {
        var player = TestPlayers.create(helper);
        var guide = dev.codexforknowledge.registry.ModItems.CODEX_GUIDE.get();
        java.util.function.Supplier<net.minecraft.world.item.ItemStack> notes = () -> {
            var book = new net.minecraft.world.item.ItemStack(Items.WRITTEN_BOOK);
            book.set(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
                    net.minecraft.server.network.Filterable.passThrough("Field Notes"), "Codex for Knowledge", 0, java.util.List.of(), true));
            return book;
        };
        var other = new net.minecraft.world.item.ItemStack(Items.WRITTEN_BOOK);
        other.set(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(
                net.minecraft.server.network.Filterable.passThrough("Field Notes"), "A player", 0, java.util.List.of(), true));
        player.getInventory().add(notes.get());
        player.getInventory().add(other);
        player.getEnderChestInventory().setItem(0, notes.get());
        helper.assertTrue(StarterKits.replaceFieldNotes(player) == 2, "expected two Field Notes replaced");
        helper.assertTrue(player.getInventory().countItem(guide) == 1, "expected one Codex Guide in the inventory");
        helper.assertTrue(player.getEnderChestInventory().countItem(guide) == 0, "second guide in the ender chest");
        helper.assertTrue(player.getInventory().countItem(Items.WRITTEN_BOOK) == 1, "a player's own book was taken");
        helper.assertTrue(StarterKits.replaceFieldNotes(player) == 0, "replaced twice");
        helper.succeed();
    }
}
