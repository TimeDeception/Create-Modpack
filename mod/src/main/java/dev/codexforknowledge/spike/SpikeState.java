package dev.codexforknowledge.spike;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/** Milestone 0 throwaway state: recipe IDs the S1 spike hides from EMI on this client. Deleted in Milestone 5. */
public final class SpikeState {
    private static final Set<ResourceLocation> HIDDEN = ConcurrentHashMap.newKeySet();

    private SpikeState() {}

    public static Set<ResourceLocation> hiddenRecipes() {
        return Set.copyOf(HIDDEN);
    }

    public static boolean hide(ResourceLocation id) {
        return HIDDEN.add(id);
    }

    public static boolean show(ResourceLocation id) {
        return HIDDEN.remove(id);
    }
}
