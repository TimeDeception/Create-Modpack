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

    /** The base for every socket gem. */
    public static final DeferredItem<Item> ROUGH_GEM = ITEMS.registerSimpleItem("rough_gem", new Item.Properties());

    /** Socket gems for the Codex Guide, one item per {@link dev.codexforknowledge.item.Gem}. */
    public static final java.util.Map<dev.codexforknowledge.item.Gem, DeferredItem<dev.codexforknowledge.item.GemItem>> GEMS = gems();

    private static java.util.Map<dev.codexforknowledge.item.Gem, DeferredItem<dev.codexforknowledge.item.GemItem>> gems() {
        var map = new java.util.EnumMap<dev.codexforknowledge.item.Gem, DeferredItem<dev.codexforknowledge.item.GemItem>>(dev.codexforknowledge.item.Gem.class);
        for (var gem : dev.codexforknowledge.item.Gem.values()) {
            map.put(gem, ITEMS.registerItem(gem.itemName(), props -> new dev.codexforknowledge.item.GemItem(gem, props),
                    new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    /** The Chip (Milestone 16): absorbs every Chapter One guide book and the guide's gems; takes modules. */
    public static final DeferredItem<dev.codexforknowledge.item.ChipItem> CHIP = ITEMS.registerItem("chip",
            dev.codexforknowledge.item.ChipItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());

    /** Chip modules, one item per {@link dev.codexforknowledge.item.ChipModule}. */
    public static final java.util.Map<dev.codexforknowledge.item.ChipModule, DeferredItem<dev.codexforknowledge.item.ChipModuleItem>> MODULES = modules();

    private static java.util.Map<dev.codexforknowledge.item.ChipModule, DeferredItem<dev.codexforknowledge.item.ChipModuleItem>> modules() {
        var map = new java.util.EnumMap<dev.codexforknowledge.item.ChipModule, DeferredItem<dev.codexforknowledge.item.ChipModuleItem>>(dev.codexforknowledge.item.ChipModule.class);
        for (var m : dev.codexforknowledge.item.ChipModule.values()) {
            map.put(m, ITEMS.registerItem(m.itemName(), props -> new dev.codexforknowledge.item.ChipModuleItem(m, props),
                    new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
        }
        return java.util.Collections.unmodifiableMap(map);
    }

    private ModItems() {}

    public static final DeferredItem<net.minecraft.world.item.BlockItem> COMMISSION_BOARD =
            ITEMS.registerSimpleBlockItem("commission_board", ModBlocks.COMMISSION_BOARD);

    public static final DeferredItem<net.minecraft.world.item.BlockItem> RESEARCH_TABLE =
            ITEMS.registerSimpleBlockItem("research_table", ModBlocks.RESEARCH_TABLE);

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
