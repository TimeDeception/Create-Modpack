package dev.codexforknowledge.starter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/**
 * Items every player receives once, on their first join: data/<ns>/codexforknowledge/starter_kit/<id>.json.
 * Supports neoforge:conditions (e.g. only give an Atlas when Map Atlases is installed). Kits are given in id order.
 * <pre>{"items": [{"id": "map_atlases:atlas"}, {"id": "minecraft:map", "count": 16}]}</pre>
 */
public record StarterKit(List<ItemStack> items) {
    public static final Codec<StarterKit> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemStack.CODEC.listOf().fieldOf("items").forGetter(StarterKit::items)
    ).apply(i, StarterKit::new));
}
