package dev.codexforknowledge.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.skills.Levels;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import java.util.Arrays;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * /codex skills [player]                         levels, XP, active skills, points, nodes (others: ops)
 * /codex skills buy <node>                       buy a node rank (same checks as the screen)
 * /codex skills active <skill> [skill]           set your active skills (+50% XP)
 * /codex skills xp <players> <skill> <amount>    ops: add activity XP (testing, rewards)
 * /codex skills reset <players>                  ops: refund every node (respec)
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class SkillCommands {
    private static final String P = "commands." + CodexForKnowledge.MODID + ".skills.";

    private SkillCommands() {}

    private static Skill skill(CommandContext<CommandSourceStack> ctx, String arg) {
        String name = StringArgumentType.getString(ctx, arg);
        return Arrays.stream(Skill.values()).filter(s -> s.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unknown skill " + name));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> skillArg(String name) {
        return Commands.argument(name, StringArgumentType.word()).suggests((c, b) ->
                SharedSuggestionProvider.suggest(Arrays.stream(Skill.values()).map(Skill::getSerializedName), b));
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("codex").then(Commands.literal("gourmet")
                .executes(ctx -> gourmet(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(ctx -> gourmet(ctx, EntityArgument.getPlayer(ctx, "player"))))));
        event.getDispatcher().register(Commands.literal("codex").then(Commands.literal("skills")
                .executes(ctx -> show(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(ctx -> show(ctx, EntityArgument.getPlayer(ctx, "player"))))
                .then(Commands.literal("buy").then(Commands.argument("node", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                Skills.nodes(c.getSource().registryAccess()).map(r -> r.keySet().stream()).orElse(java.util.stream.Stream.empty()), b))
                        .executes(ctx -> {
                            var result = Skills.buy(ctx.getSource().getPlayerOrException(), ResourceLocationArgument.getId(ctx, "node"));
                            ctx.getSource().sendSuccess(() -> Component.translatable("codexforknowledge.skills.buy."
                                    + result.name().toLowerCase(java.util.Locale.ROOT)), false);
                            return result == Skills.BuyResult.OK ? 1 : 0;
                        })))
                .then(Commands.literal("active")
                        .then(skillArg("first").executes(ctx -> active(ctx, java.util.List.of(skill(ctx, "first"))))
                                .then(skillArg("second").executes(ctx -> active(ctx, java.util.List.of(skill(ctx, "first"), skill(ctx, "second")))))))
                .then(Commands.literal("xp").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players()).then(skillArg("skill")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000)).executes(ctx -> {
                                    Skill skill = skill(ctx, "skill");
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    var players = EntityArgument.getPlayers(ctx, "players");
                                    players.forEach(p -> Skills.addXp(p, skill, amount));
                                    ctx.getSource().sendSuccess(() -> Component.translatable(P + "xp", amount, skill.displayName(), players.size()), true);
                                    return players.size();
                                })))))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players()).executes(ctx -> {
                            var players = EntityArgument.getPlayers(ctx, "players");
                            int total = players.stream().mapToInt(Skills::reset).sum();
                            ctx.getSource().sendSuccess(() -> Component.translatable(P + "reset", players.size(), total), true);
                            return players.size();
                        })))));
    }

    private static int active(CommandContext<CommandSourceStack> ctx, java.util.List<Skill> skills) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        boolean ok = Skills.setActive(ctx.getSource().getPlayerOrException(), skills);
        ctx.getSource().sendSuccess(() -> Component.translatable(P + (ok ? "active" : "active_invalid")), false);
        return ok ? 1 : 0;
    }

    private static int gourmet(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        int n = dev.codexforknowledge.food.Gourmet.eaten(player).size();
        int reached = dev.codexforknowledge.food.Gourmet.milestonesReached(n);
        var milestones = dev.codexforknowledge.food.Gourmet.MILESTONES;
        String next = reached < milestones.length ? String.valueOf(milestones[reached]) : "-";
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "gourmet", player.getDisplayName(), n, reached, next), false);
        return n;
    }

    private static int show(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        var s = Skills.of(player);
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "header", player.getDisplayName(), Skills.points(player)), false);
        int wt = dev.codexforknowledge.tiers.WorldTiers.level(player);
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "world_tier", dev.codexforknowledge.tiers.WorldTiers.NAMES.get(wt),
                String.format(java.util.Locale.ROOT, "%.2f", dev.codexforknowledge.tiers.WorldTiers.xpMultiplier(wt)),
                dev.codexforknowledge.tiers.WorldTiers.maxCodexTier(wt).displayName()), false);
        for (Skill skill : Skill.values()) {
            long xp = s.xp(skill);
            int level = s.level(skill);
            ctx.getSource().sendSuccess(() -> Component.translatable(P + "line", skill.displayName(), level,
                    xp - Levels.totalFor(level), level >= Levels.MAX_LEVEL ? 0 : Levels.toNext(level),
                    s.isActive(skill) ? Component.translatable(P + "active_mark") : Component.empty()), false);
        }
        if (!s.nodes().isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable(P + "nodes", String.join(", ",
                    s.nodes().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                            .map(e -> e.getKey() + " " + e.getValue()).toList())), false);
        }
        return 1;
    }
}
