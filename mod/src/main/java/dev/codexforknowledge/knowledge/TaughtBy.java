package dev.codexforknowledge.knowledge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A guide item that teaches an entry when the player opens (right-clicks) it, e.g. a mod's own manual.
 * {@code patchouli_book} narrows Patchouli's shared {@code patchouli:guide_book} item to one book; it is matched by
 * component id, so there is no compile dependency on Patchouli.
 */
public record TaughtBy(ResourceLocation item, Optional<ResourceLocation> patchouliBook) {
    private static final ResourceLocation PATCHOULI_BOOK_COMPONENT = ResourceLocation.fromNamespaceAndPath("patchouli", "book");

    public static final Codec<TaughtBy> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(TaughtBy::item),
            ResourceLocation.CODEC.optionalFieldOf("patchouli_book").forGetter(TaughtBy::patchouliBook)
    ).apply(i, TaughtBy::new));

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(item)) return false;
        if (patchouliBook.isEmpty()) return true;
        var type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(PATCHOULI_BOOK_COMPONENT);
        return type != null && patchouliBook.get().equals(stack.get(type));
    }
}
