package dev.codexforknowledge.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.economy.Bank;
import dev.codexforknowledge.economy.Commerce;
import dev.codexforknowledge.economy.Companies;
import dev.codexforknowledge.registry.ModRegistries;
import java.util.Locale;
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
 * /codex bank                                    your bank balance (Numismatics)
 * /codex commissions [deliver <id>]              today's commissions; deliver one
 * /codex shop [buy <id>]                         shop offers; buy one
 * /codex company create <name> | invite <player> | join <name> | leave | info | list
 *                deposit <spurs> | withdraw <spurs> (founder)
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class EconomyCommands {
    private static final String P = "commands." + CodexForKnowledge.MODID + ".";

    private EconomyCommands() {}

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("codex")
                .then(Commands.literal("bank").executes(ctx -> {
                    var p = ctx.getSource().getPlayerOrException();
                    ctx.getSource().sendSuccess(() -> Component.translatable(P + "bank", Bank.format(Bank.balance(p))), false);
                    return 1;
                }))
                .then(Commands.literal("commissions")
                        .executes(EconomyCommands::listCommissions)
                        .then(Commands.literal("deliver").then(Commands.argument("id", ResourceLocationArgument.id())
                                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                        Commerce.today(c.getSource().registryAccess(), Commerce.day(c.getSource().getLevel())), b))
                                .executes(ctx -> {
                                    var r = Commerce.turnIn(ctx.getSource().getPlayerOrException(), ResourceLocationArgument.getId(ctx, "id"));
                                    ctx.getSource().sendSuccess(() -> Component.translatable("codexforknowledge.commission." + r.name().toLowerCase(Locale.ROOT)), false);
                                    return r == Commerce.TurnIn.OK ? 1 : 0;
                                }))))
                .then(Commands.literal("shop")
                        .executes(EconomyCommands::listShop)
                        .then(Commands.literal("buy").then(Commands.argument("id", ResourceLocationArgument.id())
                                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(c.getSource().registryAccess()
                                        .registry(ModRegistries.SHOP_OFFER).map(r -> r.keySet().stream()).orElse(java.util.stream.Stream.empty()), b))
                                .executes(ctx -> {
                                    var r = Commerce.buy(ctx.getSource().getPlayerOrException(), ResourceLocationArgument.getId(ctx, "id"));
                                    ctx.getSource().sendSuccess(() -> Component.translatable("codexforknowledge.shop." + r.name().toLowerCase(Locale.ROOT)), false);
                                    return r == Commerce.Purchase.OK ? 1 : 0;
                                }))))
                .then(Commands.literal("company")
                        .executes(EconomyCommands::info)
                        .then(Commands.literal("info").executes(EconomyCommands::info))
                        .then(Commands.literal("list").executes(ctx -> {
                            var all = Companies.get(ctx.getSource().getServer()).all();
                            ctx.getSource().sendSuccess(() -> Component.translatable(P + "company.list", all.size(),
                                    String.join(", ", all.stream().map(c -> c.name + " (L" + c.level() + ")").toList())), false);
                            return all.size();
                        }))
                        .then(Commands.literal("create").then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> result(ctx, Companies.get(ctx.getSource().getServer())
                                        .create(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "name"))))))
                        .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer who = EntityArgument.getPlayer(ctx, "player");
                            var r = Companies.get(ctx.getSource().getServer()).invite(ctx.getSource().getPlayerOrException(), who);
                            if (r == Companies.Result.OK) {
                                Companies.get(ctx.getSource().getServer()).of(ctx.getSource().getPlayerOrException().getUUID()).ifPresent(c ->
                                        who.sendSystemMessage(Component.translatable("codexforknowledge.company.invited", c.name)));
                            }
                            return result(ctx, r);
                        })))
                        .then(Commands.literal("join").then(Commands.argument("name", StringArgumentType.greedyString())
                                .executes(ctx -> result(ctx, Companies.get(ctx.getSource().getServer())
                                        .join(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "name"))))))
                        .then(Commands.literal("leave").executes(ctx -> result(ctx, Companies.get(ctx.getSource().getServer())
                                .leave(ctx.getSource().getPlayerOrException()))))
                        .then(Commands.literal("deposit").then(Commands.argument("spurs", IntegerArgumentType.integer(1))
                                .executes(ctx -> result(ctx, Companies.get(ctx.getSource().getServer())
                                        .deposit(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "spurs"))))))
                        .then(Commands.literal("withdraw").then(Commands.argument("spurs", IntegerArgumentType.integer(1))
                                .executes(ctx -> result(ctx, Companies.get(ctx.getSource().getServer())
                                        .withdraw(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "spurs"))))))));
    }

    private static int result(CommandContext<CommandSourceStack> ctx, Companies.Result r) {
        ctx.getSource().sendSuccess(() -> Component.translatable("codexforknowledge.company." + r.name().toLowerCase(Locale.ROOT)), false);
        return r == Companies.Result.OK ? 1 : 0;
    }

    private static int info(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var p = ctx.getSource().getPlayerOrException();
        var c = Companies.get(ctx.getSource().getServer()).of(p.getUUID());
        if (c.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable(P + "company.none"), false);
            return 0;
        }
        var co = c.get();
        var server = ctx.getSource().getServer();
        String members = String.join(", ", co.members.stream().map(u -> {
            var online = server.getPlayerList().getPlayer(u);
            return online != null ? online.getGameProfile().getName() : u.toString().substring(0, 8);
        }).toList());
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "company.info", co.name, co.level(), co.reputation,
                Bank.format(co.balance), Math.round(co.payBonus() * 100), members), false);
        return 1;
    }

    private static int listCommissions(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var p = ctx.getSource().getPlayerOrException();
        long day = Commerce.day(p.level());
        var done = Commerce.data(p, day).doneToday();
        var registry = p.registryAccess().registry(ModRegistries.COMMISSION).orElseThrow();
        for (var id : Commerce.today(p.registryAccess(), day)) {
            var c = registry.get(id);
            ctx.getSource().sendSuccess(() -> Component.translatable(P + "commission.line", id.toString(), c.count(), c.item().toString(),
                    Bank.format(c.pay()), done.contains(id) ? "✔" : ""), false);
        }
        return 1;
    }

    private static int listShop(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().registryAccess().registry(ModRegistries.SHOP_OFFER).ifPresent(r -> r.entrySet().forEach(e ->
                ctx.getSource().sendSuccess(() -> Component.translatable(P + "shop.line", e.getKey().location().toString(),
                        Bank.format(e.getValue().price())), false)));
        return 1;
    }
}
