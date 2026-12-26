package dev.codexforknowledge.gametest;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.Chip;
import dev.codexforknowledge.item.ChipLinks;
import dev.codexforknowledge.item.ChipModule;
import dev.codexforknowledge.knowledge.TaughtBy;
import dev.codexforknowledge.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Milestone 17: the Chip's Network module links machines, reads them through a relay and flips levers remotely. */
@GameTestHolder(CodexForKnowledge.MODID)
@PrefixGameTestTemplate(false)
public final class NetworkGameTests {
    private NetworkGameTests() {}

    @GameTest(template = "empty")
    public static void linksNeedRelay(GameTestHelper helper) {
        var p = TestPlayers.create(helper, false);
        p.getInventory().clearContent();
        ItemStack chip = new ItemStack(ModItems.CHIP.get());
        Chip.insert(p, chip, new ItemStack(ModItems.MODULES.get(ChipModule.NETWORK).get()));
        helper.assertTrue(!ChipLinks.canLink(chip, p.level().registryAccess()), "links before the Chip is complete");
        for (TaughtBy book : Chip.required(p.level().registryAccess())) Chip.insert(p, chip, Chip.display(book));
        helper.assertTrue(ChipLinks.canLink(chip, p.level().registryAccess()), "complete Chip with a Network module can link");

        BlockPos lever = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        GlobalPos link = GlobalPos.of(p.level().dimension(), lever);
        helper.assertTrue(ChipLinks.toggle(chip, link) == ChipLinks.LinkResult.LINKED, "link");
        p.getInventory().add(chip);
        helper.assertTrue(Chip.hasModule(p, ChipModule.NETWORK) == Chip.hasGuide(Chip.find(p).orElseThrow()), "module active when the Chip holds the guide");

        ChipLinks.testRelays = s -> s.is(Blocks.LODESTONE);
        try {
            helper.assertTrue(!ChipLinks.status(p, link).reachable(), "reachable without a relay");
            helper.assertTrue(!ChipLinks.control(p, link), "controlled without a relay");
            helper.setBlock(new BlockPos(3, 1, 3), Blocks.LODESTONE);
            var status = ChipLinks.status(p, link);
            helper.assertTrue(status.reachable() && status.control() == ChipLinks.Control.LEVER && !status.on(), "lever readable through the relay: " + status);
            helper.assertTrue(ChipLinks.control(p, link), "toggle");
            helper.assertTrue(helper.getLevel().getBlockState(lever).getValue(BlockStateProperties.POWERED), "lever flipped remotely");
            var adv = p.server.getAdvancements().get(CodexForKnowledge.id("network/remote_control"));
            helper.assertTrue(adv != null && p.getAdvancements().getOrStartProgress(adv).isDone(), "remote control advancement");
            helper.assertTrue(ChipLinks.toggle(Chip.find(p).orElseThrow(), link) == ChipLinks.LinkResult.UNLINKED, "unlink");
        } finally {
            ChipLinks.testRelays = s -> false;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void linkLimit(GameTestHelper helper) {
        ItemStack chip = new ItemStack(ModItems.CHIP.get());
        var dim = helper.getLevel().dimension();
        for (int i = 0; i < ChipLinks.LIMIT; i++) {
            helper.assertTrue(ChipLinks.toggle(chip, GlobalPos.of(dim, new BlockPos(i, 0, 0))) == ChipLinks.LinkResult.LINKED, "link " + i);
        }
        helper.assertTrue(ChipLinks.toggle(chip, GlobalPos.of(dim, new BlockPos(99, 0, 0))) == ChipLinks.LinkResult.FULL, "over the limit");
        ChipLinks.remove(chip, 0);
        helper.assertTrue(ChipLinks.links(chip).size() == ChipLinks.LIMIT - 1, "remove");
        helper.succeed();
    }
}
