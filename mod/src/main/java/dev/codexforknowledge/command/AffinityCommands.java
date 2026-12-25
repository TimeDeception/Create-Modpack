package dev.codexforknowledge.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.skills.Affinities;
import dev.codexforknowledge.skills.Affinity;
import java.util.Arrays;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /codex affinities: your affinity levels. /codex affinities xp &lt;players&gt; &lt;affinity&gt; &lt;amount&gt; (operators). */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class AffinityCommands {
    private AffinityCommands() {}

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("codex").then(Commands.literal("affinities")
                .executes(ctx -> {
                    var p = ctx.getSource().getPlayerOrException();
                    var d = Affinities.of(p);
                    for (Affinity a : Affinity.values()) {
                        ctx.getSource().sendSuccess(() -> a.displayName().copy().append(Component.literal(": " + d.level(a) + " (" + d.xp(a) + " XP)")
                                .withStyle(ChatFormatting.GRAY)), false);
                    }
                    return 1;
                })
                .then(Commands.literal("xp").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("affinity", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Affinity.values()).map(Affinity::getSerializedName), b))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000)).executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "affinity");
                                            Affinity a = Arrays.stream(Affinity.values()).filter(x -> x.getSerializedName().equals(name)).findFirst().orElse(null);
                                            if (a == null) {
                                                ctx.getSource().sendFailure(Component.literal("Unknown affinity: " + name));
                                                return 0;
                                            }
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            var players = EntityArgument.getPlayers(ctx, "players");
                                            players.forEach(p -> Affinities.addXp(p, a, amount));
                                            ctx.getSource().sendSuccess(() -> Component.literal("Gave " + amount + " ").append(a.displayName())
                                                    .append(" XP to " + players.size() + " player(s) (scaled by world tier)"), true);
                                            return players.size();
                                        })))))));
    }
}
