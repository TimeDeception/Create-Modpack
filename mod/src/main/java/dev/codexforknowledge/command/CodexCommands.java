package dev.codexforknowledge.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.codexforknowledge.CodexForKnowledge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Root of /codex. Server-side (registered on both dedicated and integrated servers).
 * Later milestones add: learn|forget|list (M2), mastery (M6), skills (M7), company (M11).
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class CodexCommands {
    private CodexCommands() {}

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("codex")
                .then(Commands.literal("ping").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            "commands.codexforknowledge.ping", CodexForKnowledge.version()), false);
                    return 1;
                })));
    }
}
