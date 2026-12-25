package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.CodexItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All items. Every item here is added to the creative tab automatically (see {@link ModCreativeTabs}). */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CodexForKnowledge.MODID);

    /** The Codex book: teaches the knowledge entries in its codexforknowledge:contents component. */
    public static final DeferredItem<CodexItem> CODEX = ITEMS.registerItem("codex", CodexItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    /** The Codex Guide: the pack's Patchouli guide, given on first join (starter kit a_guide). */
    public static final DeferredItem<dev.codexforknowledge.item.CodexGuideItem> CODEX_GUIDE = ITEMS.registerItem("codex_guide",
            dev.codexforknowledge.item.CodexGuideItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    private ModItems() {}

    public static final DeferredItem<net.minecraft.world.item.BlockItem> COMMISSION_BOARD =
            ITEMS.registerSimpleBlockItem("commission_board", ModBlocks.COMMISSION_BOARD);

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
