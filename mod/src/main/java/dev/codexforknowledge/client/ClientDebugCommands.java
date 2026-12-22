package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * /codexclient knowledge: prints what THIS client has received through attachment sync. Compare with the
 * server's /codex list to verify sync after login, death and dimension changes.
 * /codexclient why &lt;recipe id&gt;: whether EMI shows that recipe as locked, and why.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class ClientDebugCommands {
    private ClientDebugCommands() {}

    @SubscribeEvent
    static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("codexclient")
                .then(Commands.literal("knowledge").executes(ctx -> {
                    var player = Minecraft.getInstance().player;
                    if (player == null) return 0;
                    var known = Knowledge.of(player).sorted();
                    ctx.getSource().sendSystemMessage(Component.literal("[client copy] " + known.size() + " learned: "
                            + (known.isEmpty() ? "-" : String.join(", ", known.stream().map(ResourceLocation::toString).toList()))));
                    return known.size();
                }))
                .then(Commands.literal("why").then(Commands.argument("recipe", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                        .executes(ctx -> {
                            var id = ctx.getArgument("recipe", ResourceLocation.class);
                            var lock = ClientLocks.recipe(id);
                            ctx.getSource().sendSystemMessage(Component.literal("[client] " + id + ": ").append(lock
                                    .<Component>map(l -> Component.literal("LOCKED - ").append(l instanceof dev.codexforknowledge.knowledge.LockRules.EntryLock e
                                            ? e.title() : ((dev.codexforknowledge.knowledge.LockRules.ChapterLock) l).title()))
                                    .orElse(Component.literal("open")))
                                    .append(Component.literal("  " + ClientLocks.status())));
                            return lock.isPresent() ? 1 : 0;
                        }))));
    }
}
