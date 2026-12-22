package dev.codexforknowledge.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.skills.Classes;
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
 * /codex class [player]                          your classes (others: ops)
 * /codex class choose <class> [secondary]        take a class (same rules as the screen)
 * /codex class unlock <players> <class>          ops: unlock, skipping hint and quest (normally the quest's reward)
 * /codex class tier <players> <class> <tier>     ops: set a tier, skipping Codex and skill levels (testing)
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class ClassCommands {
    private static final String P = "commands." + CodexForKnowledge.MODID + ".class.";

    private ClassCommands() {}

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, net.minecraft.resources.ResourceLocation> classArg() {
        return Commands.argument("class", ResourceLocationArgument.id()).suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                Skills.classes(c.getSource().registryAccess()).map(r -> r.keySet().stream()).orElse(java.util.stream.Stream.empty()), b));
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("codex").then(Commands.literal("class")
                .executes(ctx -> show(ctx, ctx.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                        .executes(ctx -> show(ctx, EntityArgument.getPlayer(ctx, "player"))))
                .then(Commands.literal("choose").then(classArg()
                        .executes(ctx -> choose(ctx, false))
                        .then(Commands.literal("secondary").executes(ctx -> choose(ctx, true)))))
                .then(Commands.literal("unlock").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players()).then(classArg().executes(ctx -> {
                            var id = ResourceLocationArgument.getId(ctx, "class");
                            var players = EntityArgument.getPlayers(ctx, "players");
                            long n = players.stream().filter(p -> Classes.unlock(p, id)).count();
                            ctx.getSource().sendSuccess(() -> Component.translatable(P + "unlock", id.toString(), n), true);
                            return (int) n;
                        }))))
                .then(Commands.literal("tier").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players()).then(classArg()
                                .then(Commands.argument("tier", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Tier.values()).map(Tier::getSerializedName), b))
                                        .executes(ctx -> {
                                            var id = ResourceLocationArgument.getId(ctx, "class");
                                            String name = StringArgumentType.getString(ctx, "tier");
                                            Tier tier = Arrays.stream(Tier.values()).filter(t -> t.getSerializedName().equals(name)).findFirst()
                                                    .orElseThrow(() -> new IllegalArgumentException("unknown tier " + name));
                                            var players = EntityArgument.getPlayers(ctx, "players");
                                            players.forEach(p -> {
                                                p.setData(ModAttachments.CLASSES, Classes.of(p).withTier(id, tier));
                                                dev.codexforknowledge.skills.SkillEffects.apply(p);
                                            });
                                            ctx.getSource().sendSuccess(() -> Component.translatable(P + "tier", id.toString(), tier.displayName(), players.size()), true);
                                            return players.size();
                                        })))))));
    }

    private static int choose(CommandContext<CommandSourceStack> ctx, boolean secondary) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var result = Classes.choose(ctx.getSource().getPlayerOrException(), ResourceLocationArgument.getId(ctx, "class"), secondary);
        ctx.getSource().sendSuccess(() -> Component.translatable("codexforknowledge.class.choose." + result.name().toLowerCase(java.util.Locale.ROOT)), false);
        return result == Classes.ChooseResult.OK ? 1 : 0;
    }

    private static int show(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        var d = Classes.of(player);
        ctx.getSource().sendSuccess(() -> Component.translatable(P + "header", player.getDisplayName(),
                d.primary().map(Object::toString).orElse("-"), d.secondary().map(Object::toString).orElse("-")), false);
        d.tiers().forEach((id, tier) -> ctx.getSource().sendSuccess(() -> Component.translatable(P + "line", id.toString(), tier.displayName(),
                String.format(java.util.Locale.ROOT, "%.2f", Classes.scale(d, id))), false));
        return 1;
    }
}
