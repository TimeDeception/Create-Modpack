package dev.codexforknowledge.registry;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CodexForKnowledge.MODID);

    /** Knowledge entry ids a Codex book teaches. /give @s codexforknowledge:codex[codexforknowledge:contents=["ns:path"]] */
    public static final Supplier<DataComponentType<List<ResourceLocation>>> CONTENTS = COMPONENTS.registerComponentType(
            "contents", b -> b.persistent(ResourceLocation.CODEC.listOf())
                    .networkSynchronized(ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list())));

    /** Gem ids socketed in a Codex Guide, in socket order. */
    public static final Supplier<DataComponentType<List<String>>> SOCKETS = COMPONENTS.registerComponentType(
            "sockets", b -> b.persistent(com.mojang.serialization.Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    /** The guide books absorbed by the Chip (Milestone 16). */
    public static final Supplier<DataComponentType<net.minecraft.world.item.component.ItemContainerContents>> CHIP_BOOKS = COMPONENTS.registerComponentType(
            "chip_books", b -> b.persistent(net.minecraft.world.item.component.ItemContainerContents.CODEC)
                    .networkSynchronized(net.minecraft.world.item.component.ItemContainerContents.STREAM_CODEC).cacheEncoding());

    /** Module ids installed in the Chip ({@link dev.codexforknowledge.item.ChipModule}). */
    public static final Supplier<DataComponentType<List<String>>> CHIP_MODULES = COMPONENTS.registerComponentType(
            "chip_modules", b -> b.persistent(com.mojang.serialization.Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    /** Machines linked to the Chip's Network module (Milestone 17). */
    public static final Supplier<DataComponentType<List<net.minecraft.core.GlobalPos>>> CHIP_LINKS = COMPONENTS.registerComponentType(
            "chip_links", b -> b.persistent(net.minecraft.core.GlobalPos.CODEC.listOf())
                    .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC.apply(ByteBufCodecs.list())));

    private ModDataComponents() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
