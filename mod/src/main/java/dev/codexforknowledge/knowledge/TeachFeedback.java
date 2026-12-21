package dev.codexforknowledge.knowledge;

import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Chat + sound feedback after reading a Codex or a guide. */
public final class TeachFeedback {
    private static final String P = "codexforknowledge.teach.";

    private TeachFeedback() {}

    /** @param quietWhenNothingNew guides are opened often to read them; stay silent once everything is known */
    public static void send(ServerPlayer player, Component source, TeachResult r, boolean quietWhenNothingNew) {
        var reg = player.registryAccess();
        if (r.learnedAnything()) {
            player.sendSystemMessage(Component.translatable(P + "learned", source, names(player, r.learned())));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
        }
        r.blocked().forEach((id, missing) -> player.sendSystemMessage(Component.translatable(P + "blocked",
                name(player, id), names(player, missing))));
        if (!r.learnedAnything() && r.blocked().isEmpty() && !quietWhenNothingNew) {
            player.sendSystemMessage(Component.translatable(r.alreadyKnown().isEmpty() ? P + "blank" : P + "nothing_new", source));
        }
    }

    private static Component names(ServerPlayer player, java.util.List<ResourceLocation> ids) {
        return ComponentUtils.formatList(ids, id -> name(player, id));
    }

    private static Component name(ServerPlayer player, ResourceLocation id) {
        return KnowledgeEntries.get(player.registryAccess(), id)
                .map(e -> e.displayName(id))
                .orElse(Component.literal(id.toString()));
    }
}
