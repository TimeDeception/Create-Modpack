package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All items. Every item here is added to the creative tab automatically (see {@link ModCreativeTabs}). */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CodexForKnowledge.MODID);

    /** The Codex book. Plain item for now; Milestone 3 gives it contents (a data component) and the learn-on-use behaviour. */
    public static final DeferredItem<Item> CODEX = ITEMS.registerSimpleItem("codex",
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    private ModItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
