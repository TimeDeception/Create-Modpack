package dev.codexforknowledge.starter;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.Config;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Gives every starter kit once per player (a flag attachment, kept through death): from the first quest, or on first login if configured. */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class StarterKits {
    private StarterKits() {}

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) giveIfNew(player);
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
