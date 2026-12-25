package dev.codexforknowledge.item;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The Chip holds every Chapter One guide book, so it is never lost: at death it leaves the inventory before any drops or
 * graves see it, and it comes back once the player is alive again (respawn, or a death another mod cancelled).
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class ChipKeeper {
    private ChipKeeper() {}

    /** Moves every Chip out of the inventory into the player's kept list. Returns how many. */
    public static int stash(ServerPlayer player) {
        List<ItemStack> kept = new ArrayList<>(player.getData(ModAttachments.KEPT_CHIPS));
        var inv = player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(ModItems.CHIP.get())) continue;
            kept.add(s.copy());
            inv.setItem(i, ItemStack.EMPTY);
            n++;
        }
        if (n > 0) player.setData(ModAttachments.KEPT_CHIPS, List.copyOf(kept));
        return n;
    }

    /** Gives kept Chips back (to the inventory, or dropped at the player's feet if full). */
    public static void restore(ServerPlayer player) {
        List<ItemStack> kept = player.getData(ModAttachments.KEPT_CHIPS);
        if (kept.isEmpty()) return;
        player.setData(ModAttachments.KEPT_CHIPS, List.of());
        for (ItemStack s : kept) {
            ItemStack copy = s.copy();
            if (!player.getInventory().add(copy)) player.drop(copy, false);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        stash(player);
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0 && !player.isDeadOrDying()
                && !player.getData(ModAttachments.KEPT_CHIPS).isEmpty()) restore(player);
    }
}
