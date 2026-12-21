package dev.codexforknowledge.knowledge;

import dev.codexforknowledge.registry.ModRegistries;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Lookups into the knowledge registry. Works on both sides (the registry is synced to clients). */
public final class KnowledgeEntries {
    private KnowledgeEntries() {}

    public static Optional<KnowledgeEntry> get(HolderLookup.Provider registries, ResourceLocation id) {
        return registries.lookup(ModRegistries.KNOWLEDGE)
                .flatMap(l -> l.get(ResourceKey.create(ModRegistries.KNOWLEDGE, id)))
                .map(h -> h.value());
    }

    public static Map<ResourceLocation, KnowledgeEntry> all(RegistryAccess access) {
        return access.registry(ModRegistries.KNOWLEDGE)
                .map(r -> r.entrySet().stream().collect(java.util.stream.Collectors.toMap(
                        e -> e.getKey().location(), Map.Entry::getValue)))
                .orElse(Map.of());
    }

    /** Entries whose {@code taught_by} matches this stack (a mod's guide book). */
    public static List<ResourceLocation> taughtBy(RegistryAccess access, ItemStack stack) {
        return all(access).entrySet().stream()
                .filter(e -> e.getValue().taughtBy().stream().anyMatch(t -> t.matches(stack)))
                .map(Map.Entry::getKey)
                .sorted(java.util.Comparator.comparing(ResourceLocation::toString))
                .toList();
    }
}
