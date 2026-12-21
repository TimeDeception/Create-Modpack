package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All blocks. Each block's BlockItem is registered in {@link ModItems}. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CodexForKnowledge.MODID);

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
