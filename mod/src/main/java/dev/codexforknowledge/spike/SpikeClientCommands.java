package dev.codexforknowledge.spike;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.integration.emi.EmiBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * Spike S1 client commands (single-player or any server; nothing is sent to the server):
 *   /codexspike emi hide minecraft:stick   -> recipe disappears from EMI without relogging
 *   /codexspike emi show minecraft:stick   -> it comes back
 *   /codexspike emi list
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class SpikeClientCommands {
    private SpikeClientCommands() {}

    @SubscribeEvent
    static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("codexspike")
                .then(Commands.literal("emi")
                        .then(Commands.literal("hide").then(Commands.argument("recipe", ResourceLocationArgument.id())
                                .executes(ctx -> apply(ctx, true))))
                        .then(Commands.literal("show").then(Commands.argument("recipe", ResourceLocationArgument.id())
                                .executes(ctx -> apply(ctx, false))))
                        .then(Commands.literal("list").executes(ctx -> {
                            ctx.getSource().sendSystemMessage(Component.literal("Hidden: " + SpikeState.hiddenRecipes()));
                            return 1;
                        }))));
    }

    private static int apply(CommandContext<CommandSourceStack> ctx, boolean hide) {
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "recipe");
        boolean changed = hide ? SpikeState.hide(id) : SpikeState.show(id);
        boolean reloaded = changed && EmiBridge.reloadRecipes();
        ctx.getSource().sendSystemMessage(Component.literal(
                (hide ? "Hiding " : "Showing ") + id + (changed ? "" : " (no change)")
                        + (changed ? (reloaded ? " - EMI reloading" : " - EMI reload unavailable, relog to apply") : "")));
        CodexForKnowledge.LOGGER.info("[spike S1] {} {} changed={} reloaded={}", hide ? "hide" : "show", id, changed, reloaded);
        return 1;
    }
}
