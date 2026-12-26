package dev.codexforknowledge.gametest;

import com.alessandro.astages.infrastructure.integration.kubejs.util.KubeJSServerUtils;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.chapter.ChapterGate;
import dev.codexforknowledge.item.Chip;
import dev.codexforknowledge.item.ChipLinks;
import dev.codexforknowledge.item.ChipModule;
import dev.codexforknowledge.knowledge.TaughtBy;
import dev.codexforknowledge.loot.CodexLoot;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 18 (1.0.0): completing the Chip opens Chapter Two for that player; the Industry module. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class ChapterTwoGameTests {
    private ChapterTwoGameTests() {}

    @GameTest(template = "empty")
    public static void chipOpensChapterTwo(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        KubeJSServerUtils.removeStageFromPlayer(p, "codex.chapter.2", false, false, false);
        var access = p.level().registryAccess();
        helper.assertTrue(!ChapterGate.isOpen(p, 2), "open before the Chip");
        helper.assertTrue(CodexLoot.lockedMods(access, p).contains("oritech"), "Oritech Codices drop before Chapter Two");

        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(ModItems.CHIP.get()));
        ItemStack chip = Chip.find(p).orElseThrow();
        for (TaughtBy book : Chip.required(access)) Chip.insert(p, chip, Chip.display(book));
        helper.assertTrue(Chip.complete(chip, access), "complete");
        helper.assertTrue(KubeJSServerUtils.playerHasStage(p, "codex.chapter.2"), "Chapter Two stage after the Chip");
        helper.assertTrue(ChapterGate.isOpen(p, 2), "isOpen");
        helper.assertTrue(!CodexLoot.lockedMods(access, p).contains("oritech"), "Oritech still locked in loot");
        helper.assertTrue(CodexLoot.lockedMods(access, p).contains("createbigcannons") || !net.neoforged.fml.ModList.get().isLoaded("createbigcannons"),
                "Chapter Three opened too");
        helper.assertTrue(!ChapterGate.open(p, 2), "granted twice");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void industryModule(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        var access = p.level().registryAccess();
        ItemStack chip = new ItemStack(ModItems.CHIP.get());
        for (TaughtBy book : Chip.required(access)) Chip.insert(p, chip, Chip.display(book));
        int before = Chip.extraSockets(chip, access);
        Chip.insert(p, chip, new ItemStack(ModItems.MODULES.get(ChipModule.INDUSTRY).get()));
        helper.assertTrue(Chip.extraSockets(chip, access) == before + 1, "Industry socket");
        helper.assertTrue(ChipLinks.limit(chip) == ChipLinks.LIMIT_INDUSTRY, "Industry link limit");
        var dim = helper.getLevel().dimension();
        for (int i = 0; i < ChipLinks.LIMIT_INDUSTRY; i++) {
            helper.assertTrue(ChipLinks.toggle(chip, GlobalPos.of(dim, new BlockPos(i, 0, 0))) == ChipLinks.LinkResult.LINKED, "link " + i);
        }
        helper.assertTrue(ChipLinks.toggle(chip, GlobalPos.of(dim, new BlockPos(99, 0, 0))) == ChipLinks.LinkResult.FULL, "over 16");
        helper.succeed();
    }
}
