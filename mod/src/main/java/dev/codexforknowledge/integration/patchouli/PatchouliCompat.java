package dev.codexforknowledge.integration.patchouli;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import vazkii.patchouli.api.PatchouliAPI;

/** Opens Patchouli books. Only touch {@link #open} after {@link #loaded()} is true (Patchouli is a soft dependency). */
public final class PatchouliCompat {
    private PatchouliCompat() {}

    public static boolean loaded() {
        return ModList.get().isLoaded("patchouli");
    }

    public static void open(ServerPlayer player, ResourceLocation book) {
        PatchouliAPI.get().openBookGUI(player, book);
    }
}
