package dev.codexforknowledge.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /codex ping                          anyone
 * /codex list [player]                 anyone for themselves; ops for others
 * /codex learn  <players> <knowledge>  ops (quest rewards, testing)
 * /codex forget <players> <knowledge>  ops
 * /codex mastery [player] [mod]        your mastery per mod (others: ops)
 * Later milestones add mastery (M6), skills (M7), company (M11).
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class CodexCommands {
    private static final String P = "commands." + CodexForKnowledge.MODID + ".";

    private CodexCommands() {}

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("codex")
                .then(Commands.literal("ping").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.translatable(P + "ping", CodexForKnowledge.version()), false);
                    return 1;
                }))
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> list(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("mastery")
                        .executes(ctx -> mastery(ctx, ctx.getSource().getPlayerOrException(), null))
                        .then(Commands.argument("player", EntityArgument.player()).requires(src -> src.hasPermission(2))
                                .executes(ctx -> mastery(ctx, EntityArgument.getPlayer(ctx, "player"), null))
                                .then(Commands.argument("mod", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                net.neoforged.fml.ModList.get().getMods().stream().map(m -> m.getModId()), b))
                                        .executes(ctx -> mastery(ctx, EntityArgument.getPlayer(ctx, "player"),
                                                com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "mod"))))))
                .then(Commands.literal("learn").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("knowledge", ResourceLocationArgument.id())
                                        .executes(ctx -> change(ctx, true)))))
                .then(Commands.literal("forget").requires(src -> src.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("knowledge", ResourceLocationArgument.id())
                                        .executes(ctx -> change(ctx, false))))));
    }

    private static int list(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        var known = Knowledge.of(player).sorted();
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "list", player.getDisplayName(), known.size(),
                known.isEmpty() ? "-" : String.join(", ", known.stream().map(ResourceLocation::toString).toList())), false);
        return known.size();
    }

    private static int mastery(CommandContext<CommandSourceStack> ctx, ServerPlayer player, String onlyMod) {
        var mods = onlyMod != null ? java.util.List.of(onlyMod)
                : net.neoforged.fml.ModList.get().getMods().stream().map(m -> m.getModId()).sorted().toList();
        var results = mods.stream().map(m -> dev.codexforknowledge.mastery.Mastery.of(player, m))
                .filter(r -> onlyMod != null || (r.hasAnySource() && r.percent() > 0))
                .sorted(java.util.Comparator.comparingInt(dev.codexforknowledge.mastery.Mastery.Result::percent).reversed())
                .limit(15).toList();
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "mastery.header", player.getDisplayName()), false);
        if (results.isEmpty()) ctx.getSource().sendSuccess(() -> Component.translatable(P + "mastery.none"), false);
        for (var r : results) {
            ctx.getSource().sendSuccess(() -> Component.translatable(P + "mastery.line", r.mod(), r.percent(), r.rank().displayName(),
                    pct(r.knowledge()), pct(r.quests()), pct(r.crafting()), pct(r.challenges())), false);
        }
        return results.size();
    }

    private static String pct(java.util.OptionalDouble share) {
        return share.isPresent() ? Math.round(share.getAsDouble() * 100) + "%" : "-";
    }

    private static int change(CommandContext<CommandSourceStack> ctx, boolean learn) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "players");
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "knowledge");
        int changed = 0;
        for (ServerPlayer p : players) {
            if (learn ? Knowledge.learn(p, id) : Knowledge.forget(p, id)) changed++;
        }
        int n = changed;
        ctx.getSource().sendSuccess(() -> Component.translatable(P + (learn ? "learn" : "forget"), id.toString(), n, players.size()), true);
        return changed;
    }
}
