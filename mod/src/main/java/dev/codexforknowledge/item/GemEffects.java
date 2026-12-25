package dev.codexforknowledge.item;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Tier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-side gem perks: pocket crafting and ingredient saving (Crafting), the Rare Awareness glow. */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class GemEffects {
    public static final double INGREDIENT_SAVE_CHANCE = 0.10;
    public static final double SCHOLAR_BONUS = 0.10;
    public static final float FORTUNE_MULTIPLIER = 1.25f;
    public static final double AWARENESS_GLOW_RANGE = 12;

    private GemEffects() {}

    /** A crafting grid that isn't tied to a crafting table block. */
    static final class PocketCraftingMenu extends CraftingMenu {
        PocketCraftingMenu(int id, Inventory inventory, Player player) {
            super(id, inventory, ContainerLevelAccess.create(player.level(), player.blockPosition()));
        }

        @Override
        public boolean stillValid(Player player) {
            return Sockets.has(player, Gem.CRAFTING);
        }
    }

    public static boolean openPocketCrafting(ServerPlayer player) {
        if (!Sockets.has(player, Gem.CRAFTING)) return false;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PocketCraftingMenu(id, inv, p),
                Component.translatable("codexforknowledge.gem.crafting.title")));
        return true;
    }

    /** Crafting gem, Uncommon guide: sometimes one ingredient comes back. */
    @SubscribeEvent
    static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Sockets.has(player, Gem.CRAFTING, Tier.UNCOMMON)) return;
        if (player.getRandom().nextDouble() >= INGREDIENT_SAVE_CHANCE) return;
        var grid = event.getInventory();
        java.util.List<ItemStack> used = new java.util.ArrayList<>();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack s = grid.getItem(i);
            if (!s.isEmpty() && !s.hasCraftingRemainingItem()) used.add(s);
        }
        if (used.isEmpty()) return;
        ItemStack back = used.get(player.getRandom().nextInt(used.size())).copyWithCount(1);
        if (!player.getInventory().add(back)) player.drop(back, false);
    }

    /** Awareness gem, Rare guide: hostiles near you glow for a moment every 5 seconds. */
    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) return;
        if (!Sockets.has(player, Gem.AWARENESS, Tier.RARE)) return;
        var box = player.getBoundingBox().inflate(AWARENESS_GLOW_RANGE);
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.isAlive())) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        }
    }
}
