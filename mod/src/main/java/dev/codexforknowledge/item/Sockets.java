package dev.codexforknowledge.item;

import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModDataComponents;
import dev.codexforknowledge.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Gems socketed in a Codex Guide (component {@code codexforknowledge:sockets}: gem ids in socket order). A guide anywhere
 * in the inventory gives its gems' perks; with several guides, the first one found counts. The number of sockets is
 * the player's guide tier + 1 ({@link GuideTiers#sockets}); gems beyond it (after forgetting) stay but sleep.
 */
public final class Sockets {
    private Sockets() {}

    public static List<Gem> gems(ItemStack guide) {
        List<Gem> out = new ArrayList<>();
        for (String id : guide.getOrDefault(ModDataComponents.SOCKETS.get(), List.<String>of())) {
            for (Gem g : Gem.values()) if (g.id().equals(id)) out.add(g);
        }
        return out;
    }

    public static void set(ItemStack guide, List<Gem> gems) {
        guide.set(ModDataComponents.SOCKETS.get(), gems.stream().map(Gem::id).toList());
    }

    public static Optional<ItemStack> guide(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.CODEX_GUIDE.get())) return Optional.of(s);
        }
        return Optional.empty();
    }

    /** Active gems: those in the first guide found, up to the player's socket count. */
    public static List<Gem> active(Player player) {
        return guide(player).map(g -> {
            List<Gem> gems = gems(g);
            int n = GuideTiers.sockets(GuideTiers.tier(player));
            return gems.size() > n ? gems.subList(0, n) : gems;
        }).orElse(List.of());
    }

    public static boolean has(Player player, Gem gem) {
        return active(player).contains(gem);
    }

    /** Has the gem and a guide of at least this tier. */
    public static boolean has(Player player, Gem gem, Tier minTier) {
        return has(player, gem) && GuideTiers.tier(player).ordinal() >= minTier.ordinal();
    }

    public enum SocketResult { OK, NO_GUIDE, NOT_A_GEM, FULL, DUPLICATE }

    /** Moves the gem in the player's off hand into their guide. */
    public static SocketResult socketFromOffhand(Player player) {
        var guide = guide(player);
        if (guide.isEmpty()) return SocketResult.NO_GUIDE;
        ItemStack held = player.getOffhandItem();
        if (!(held.getItem() instanceof GemItem gemItem)) return SocketResult.NOT_A_GEM;
        List<Gem> gems = new ArrayList<>(gems(guide.get()));
        if (gems.contains(gemItem.gem())) return SocketResult.DUPLICATE;
        if (gems.size() >= GuideTiers.sockets(GuideTiers.tier(player))) return SocketResult.FULL;
        gems.add(gemItem.gem());
        set(guide.get(), gems);
        held.shrink(1);
        return SocketResult.OK;
    }

    /** Takes the gem out of socket {@code index} and gives it back. */
    public static boolean unsocket(Player player, int index) {
        var guide = guide(player);
        if (guide.isEmpty()) return false;
        List<Gem> gems = new ArrayList<>(gems(guide.get()));
        if (index < 0 || index >= gems.size()) return false;
        Gem gem = gems.remove(index);
        set(guide.get(), gems);
        ItemStack back = new ItemStack(ModItems.GEMS.get(gem).get());
        if (!player.getInventory().add(back)) player.drop(back, false);
        return true;
    }
}
