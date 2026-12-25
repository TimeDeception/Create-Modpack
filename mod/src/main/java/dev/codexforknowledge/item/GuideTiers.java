package dev.codexforknowledge.item;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.Tier;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Codex Guide's tier follows the player's knowledge: the highest tier among the entries they have learned
 * (Common when none). Each tier above Common is mirrored as a hidden advancement {@code codexforknowledge:guide/<tier>},
 * which the Patchouli book uses to unlock that tier's categories and entries. Sockets: 1 at Common, +1 per tier.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class GuideTiers {
    private GuideTiers() {}

    public static Tier tier(Player player, Map<ResourceLocation, KnowledgeEntry> entries) {
        Tier best = Tier.COMMON;
        for (ResourceLocation id : Knowledge.of(player).learned()) {
            KnowledgeEntry e = entries.get(id);
            if (e != null && e.tier().ordinal() > best.ordinal() && e.tier() != Tier.SUDO) best = e.tier();
        }
        return best;
    }

    public static Tier tier(Player player) {
        return tier(player, KnowledgeEntries.all(player.level().registryAccess()));
    }

    public static int sockets(Tier tier) {
        return 1 + Math.max(0, Math.min(tier.ordinal(), Tier.MYTHIC.ordinal()));
    }

    public static ResourceLocation advancement(Tier tier) {
        return CodexForKnowledge.id("guide/" + tier.getSerializedName());
    }

    /** Grant the hidden tier advancements up to the player's current tier. */
    public static void sync(ServerPlayer player) {
        Tier tier = tier(player);
        var advancements = player.server.getAdvancements();
        for (Tier t : Tier.values()) {
            if (t == Tier.COMMON || t.ordinal() > tier.ordinal() || t == Tier.SUDO) continue;
            AdvancementHolder holder = advancements.get(advancement(t));
            if (holder == null) continue;
            var progress = player.getAdvancements().getOrStartProgress(holder);
            if (progress.isDone()) continue;
            for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(holder, criterion);
        }
    }

    static {
        Knowledge.addListener((player, id, learned) -> {
            if (learned) sync(player);
        });
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }
}
