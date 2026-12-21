package dev.codexforknowledge.knowledge;

import dev.codexforknowledge.registry.ModAttachments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The one place that reads and changes a player's knowledge. Changes happen on the server only; the client copy
 * arrives through attachment sync. Later milestones hook in here: AStages stage grants (M4), mastery (M6).
 */
public final class Knowledge {
    private Knowledge() {}

    public static PlayerKnowledge of(Player player) {
        return player.getData(ModAttachments.KNOWLEDGE);
    }

    public static boolean has(Player player, ResourceLocation id) {
        return of(player).has(id);
    }

    /** @return true if the player did not know it before */
    public static boolean learn(ServerPlayer player, ResourceLocation id) {
        var before = of(player);
        var after = before.with(id);
        if (after == before) return false;
        player.setData(ModAttachments.KNOWLEDGE, after);
        return true;
    }

    /** @return true if the player knew it before */
    public static boolean forget(ServerPlayer player, ResourceLocation id) {
        var before = of(player);
        var after = before.without(id);
        if (after == before) return false;
        player.setData(ModAttachments.KNOWLEDGE, after);
        return true;
    }
}
