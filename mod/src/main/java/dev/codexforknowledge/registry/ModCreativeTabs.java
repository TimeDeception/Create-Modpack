package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.CodexItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CodexForKnowledge.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + CodexForKnowledge.MODID))
            .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
            .icon(() -> ModItems.CODEX.get().getDefaultInstance())
            .displayItems((params, output) -> {
                ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                // One ready-made Codex per knowledge entry (handy for testing and for pack authors).
                params.holders().lookup(ModRegistries.KNOWLEDGE).ifPresent(lookup -> lookup.listElementIds()
                        .sorted(java.util.Comparator.comparing(k -> k.location().toString()))
                        .forEach(key -> output.accept(CodexItem.withContents(ModItems.CODEX.get(), java.util.List.of(key.location())))));
            })
            .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
