package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.Chip;
import dev.codexforknowledge.item.ChipKeeper;
import dev.codexforknowledge.item.ChipModule;
import dev.codexforknowledge.item.Gem;
import dev.codexforknowledge.item.Sockets;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.TaughtBy;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModItems;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 16: the Chip absorbs every Chapter One guide book, carries the guide's gems, takes modules and survives death. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class ChipGameTests {
    private ChipGameTests() {}

    private static ItemStack module(ChipModule m) {
        return new ItemStack(ModItems.MODULES.get(m).get());
    }

    /** Puts every required book into the Chip. */
    private static void fill(net.minecraft.server.level.ServerPlayer p, ItemStack chip) {
        for (TaughtBy book : Chip.required(p.level().registryAccess())) {
            if (!Chip.holds(chip, book)) Chip.insert(p, chip, Chip.display(book));
        }
    }

    @GameTest(template = "empty")
    public static void chipAbsorbsBooks(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        p.getInventory().clearContent();
        var access = p.level().registryAccess();
        List<TaughtBy> required = Chip.required(access);
        helper.assertTrue(required.size() >= 2, "the Codex Guide and the test guide are required, got " + required);
        helper.assertTrue(required.stream().noneMatch(b -> b.item().getNamespace().equals("minecraft")), "vanilla items are not guide books");

        ItemStack chip = new ItemStack(ModItems.CHIP.get());
        p.getInventory().add(chip);
        chip = Chip.find(p).orElseThrow();
        ItemStack guide = new ItemStack(ModItems.CODEX_GUIDE.get());
        Sockets.set(guide, List.of(Gem.SCHOLAR));
        p.getInventory().add(guide); // add() moves the stack into the inventory
        guide = Sockets.guide(p).orElseThrow();
        helper.assertTrue(guide.is(ModItems.CODEX_GUIDE.get()), "before: gems live in the guide");

        helper.assertTrue(Chip.insert(p, chip, guide) == Chip.InsertResult.BOOK, "guide absorbed");
        helper.assertTrue(guide.isEmpty(), "guide not taken");
        helper.assertTrue(Chip.hasGuide(chip) && Sockets.gems(chip).equals(List.of(Gem.SCHOLAR)), "gems moved to the Chip");
        helper.assertTrue(Sockets.guide(p).map(s -> s.is(ModItems.CHIP.get())).orElse(false), "after: gems live in the Chip");
        helper.assertTrue(Sockets.has(p, Gem.SCHOLAR), "scholar still active");

        ItemStack second = new ItemStack(ModItems.CODEX_GUIDE.get());
        helper.assertTrue(Chip.insert(p, chip, second) == Chip.InsertResult.DUPLICATE && second.getCount() == 1, "second guide taken");
        ItemStack dirt = new ItemStack(Items.DIRT);
        helper.assertTrue(!Chip.accepts(chip, dirt, access) && Chip.insert(p, chip, dirt) == Chip.InsertResult.NOT_ACCEPTED, "dirt taken");
        helper.assertTrue(!Chip.complete(chip, access), "complete with only the guide");

        // The test guide teaches its entry when absorbed, like reading it.
        ItemStack testGuide = new ItemStack(ModItems.ROUGH_GEM.get(), 3);
        helper.assertTrue(Chip.insert(p, chip, testGuide) == Chip.InsertResult.BOOK && testGuide.getCount() == 2, "takes one book from a stack");
        helper.assertTrue(Knowledge.has(p, CodexForKnowledge.id("test/chip_guide")), "absorbing teaches the book's entry");

        fill(p, chip);
        helper.assertTrue(Chip.complete(chip, access), "complete");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void modulesWakeWhenComplete(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(ModItems.CHIP.get()));
        ItemStack chip = Chip.find(p).orElseThrow();
        Chip.insert(p, chip, new ItemStack(ModItems.CODEX_GUIDE.get()));
        helper.assertTrue(Chip.insert(p, chip, module(ChipModule.ANDESITE)) == Chip.InsertResult.MODULE, "andesite installed");
        helper.assertTrue(Chip.insert(p, chip, module(ChipModule.ANDESITE)) == Chip.InsertResult.DUPLICATE, "two andesite modules");
        Chip.insert(p, chip, module(ChipModule.BRASS));
        Chip.insert(p, chip, module(ChipModule.CLASS));
        helper.assertTrue(Sockets.capacity(p) == 1, "modules must sleep until the Chip is complete");
        helper.assertTrue(Sockets.gemTier(p) == Tier.COMMON, "brass asleep");

        fill(p, chip);
        helper.assertTrue(Sockets.capacity(p) == 3, "Common guide + andesite + brass = 3 sockets, got " + Sockets.capacity(p));
        helper.assertTrue(Sockets.gemTier(p) == Tier.UNCOMMON, "brass: gems one tier higher");
        helper.assertTrue(Chip.hasModule(p, ChipModule.CLASS), "class module");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chipKeptOnDeath(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        p.getInventory().clearContent();
        ItemStack chip = new ItemStack(ModItems.CHIP.get());
        Chip.insert(p, chip, new ItemStack(ModItems.CODEX_GUIDE.get()));
        p.getInventory().add(chip);
        p.getInventory().add(new ItemStack(Items.DIRT));
        helper.assertTrue(ChipKeeper.stash(p) == 1, "one chip stashed");
        helper.assertTrue(Chip.find(p).isEmpty() && p.getInventory().countItem(Items.DIRT) == 1, "only the chip leaves");
        helper.assertTrue(p.getData(ModAttachments.KEPT_CHIPS).size() == 1, "kept");
        ChipKeeper.restore(p);
        helper.assertTrue(Chip.find(p).map(Chip::hasGuide).orElse(false), "chip back with its books");
        helper.assertTrue(p.getData(ModAttachments.KEPT_CHIPS).isEmpty(), "kept list cleared");
        helper.succeed();
    }
}
