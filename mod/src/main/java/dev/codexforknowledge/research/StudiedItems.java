package dev.codexforknowledge.research;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every item anyone on this server has studied at a Research Table. AStages locks are shared by all players, so each of
 * these items gets its own lock (opened by its own stage) split off its mod's gate; see AStagesCompat.
 */
public final class StudiedItems extends SavedData {
    private static final String NAME = "codexforknowledge_studied_items";
    private final Set<ResourceLocation> items = new HashSet<>();

    public static StudiedItems get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(StudiedItems::new, StudiedItems::load, null), NAME);
    }

    private static StudiedItems load(CompoundTag tag, HolderLookup.Provider registries) {
        StudiedItems out = new StudiedItems();
        for (Tag t : tag.getList("items", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(t.getAsString());
            if (id != null) out.items.add(id);
        }
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        items.stream().map(ResourceLocation::toString).sorted().forEach(s -> list.add(StringTag.valueOf(s)));
        tag.put("items", list);
        return tag;
    }

    public Set<ResourceLocation> items() {
        return Set.copyOf(items);
    }

    /** @return true when nobody had studied it before */
    public boolean add(ResourceLocation item) {
        if (!items.add(item)) return false;
        setDirty();
        return true;
    }
}
