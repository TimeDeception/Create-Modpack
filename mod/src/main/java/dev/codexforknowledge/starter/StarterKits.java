package dev.codexforknowledge.starter;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.Config;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModRegistries;
import dev.codexforknowledge.registry.ModItems;
import java.util.Comparator;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Gives every starter kit once per player (a flag attachment, kept through death): from the first quest, or on first login if configured. */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class StarterKits {
    static final String FIELD_NOTES = "Field Notes";
    static final String AUTHOR = "Codex for Knowledge";

    private StarterKits() {}

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            replaceFieldNotes(player);
            giveIfNew(player);
        }
    }

    /** Opening an old Field Notes book found in a chest swaps it too. */
    @SubscribeEvent
    static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isFieldNotes(event.getItemStack())) return;
        player.setItemInHand(event.getHand(), guideFor(player));
        player.sendSystemMessage(Component.translatable("codexforknowledge.starter.field_notes"));
        event.setCanceled(true);
    }

    /**
     * Worlds started before 1.0.0-beta.2 gave a written book, "Field Notes", in place of the Codex Guide. Each one the
     * player carries (inventory or ender chest) becomes a Codex Guide, or just goes if they already have a guide.
     * @return books replaced
     */
    public static int replaceFieldNotes(ServerPlayer player) {
        int replaced = 0;
        for (var container : java.util.List.<net.minecraft.world.Container>of(player.getInventory(), player.getEnderChestInventory())) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                if (!isFieldNotes(container.getItem(i))) continue;
                container.setItem(i, guideFor(player));
                replaced++;
            }
        }
        if (replaced > 0) player.sendSystemMessage(Component.translatable("codexforknowledge.starter.field_notes"));
        return replaced;
    }

    /** A Codex Guide, or nothing when the player already carries one. */
    private static ItemStack guideFor(ServerPlayer player) {
        var guide = ModItems.CODEX_GUIDE.get();
        boolean has = player.getInventory().countItem(guide) > 0 || player.getEnderChestInventory().countItem(guide) > 0;
        return has ? ItemStack.EMPTY : new ItemStack(guide);
    }

    public static boolean isFieldNotes(ItemStack stack) {
        if (!stack.is(Items.WRITTEN_BOOK)) return false;
        var book = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        return book != null && FIELD_NOTES.equals(book.title().raw()) && AUTHOR.equals(book.author());
    }

    /** First-login path: only when config giveStarterKit is on. @return stacks given */
    public static int giveIfNew(ServerPlayer player) {
        return enabled() ? give(player) : 0;
    }

    /**
     * Give every starter kit unless this player already got them (quest reward tag codex/starter_kit, or first login).
     * @return number of item stacks given (0 if already given)
     */
    public static int give(ServerPlayer player) {
        if (player instanceof FakePlayer || player.getData(ModAttachments.STARTER_KIT_GIVEN)) return 0;
        var kits = player.server.registryAccess().registry(ModRegistries.STARTER_KIT);
        if (kits.isEmpty()) return 0;
        int[] given = {0};
        kits.get().entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().location().toString()))
                .forEach(e -> e.getValue().items().forEach(stack -> {
                    var copy = stack.copy();
                    if (!player.getInventory().add(copy)) player.drop(copy, false); // inventory full: drop at feet
                    given[0]++;
                }));
        player.setData(ModAttachments.STARTER_KIT_GIVEN, true);
        if (given[0] > 0) player.sendSystemMessage(Component.translatable("codexforknowledge.starter.given"));
        return given[0];
    }

    private static boolean enabled() {
        try {
            return Config.GIVE_STARTER_KIT.get();
        } catch (IllegalStateException notLoaded) {
            return Config.GIVE_STARTER_KIT.getDefault();
        }
    }
}
