package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All blocks. Each block's BlockItem is registered in {@link ModItems}. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CodexForKnowledge.MODID);

    public static final DeferredBlock<dev.codexforknowledge.block.CommissionBoardBlock> COMMISSION_BOARD = BLOCKS.registerBlock("commission_board",
            dev.codexforknowledge.block.CommissionBoardBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).ignitedByLava());

    public static final DeferredBlock<dev.codexforknowledge.research.ResearchTableBlock> RESEARCH_TABLE = BLOCKS.registerBlock("research_table",
            dev.codexforknowledge.research.ResearchTableBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F).sound(SoundType.WOOD).noOcclusion());

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
