package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Applies purchased nodes as attribute modifiers with fixed ids ({@code codexforknowledge:skill/<ns>/<path>/<n>}), as
 * transient modifiers re-applied on login, respawn, dimension change, purchase, respec and data reload. Removing by id
 * first means they never stack. Attributes from mods that aren't loaded are skipped.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class SkillEffects {
    private SkillEffects() {}

    public static ResourceLocation modifierId(ResourceLocation node, int index) {
        return CodexForKnowledge.id("skill/" + node.getNamespace() + "/" + node.getPath() + "/" + index);
    }

    public static void apply(ServerPlayer player) {
        PlayerSkills s = Skills.of(player);
        ClassData classes = Classes.of(player);
        Skills.nodes(player.registryAccess()).ifPresent(registry -> registry.entrySet().forEach(e -> {
            ResourceLocation id = e.getKey().location();
            int rank = Classes.canUse(classes, e.getValue()) ? Math.min(s.rank(id), e.getValue().maxRank()) : 0;
            double scale = Classes.nodeScale(classes, e.getValue());
            var modifiers = e.getValue().modifiers();
            for (int i = 0; i < modifiers.size(); i++) {
                var m = modifiers.get(i);
                var attribute = BuiltInRegistries.ATTRIBUTE.getHolder(m.attribute()).orElse(null);
                if (attribute == null) continue;
                var instance = player.getAttribute(attribute);
                if (instance == null) continue;
                ResourceLocation modId = modifierId(id, i);
                instance.removeModifier(modId);
                if (rank > 0) instance.addTransientModifier(new AttributeModifier(modId, m.amount() * rank * scale, m.operation()));
            }
        }));
        Classes.applyStats(player);
        dev.codexforknowledge.food.Gourmet.apply(player);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @SubscribeEvent
    static void onServerStarted(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        var access = event.getServer().registryAccess();
        CodexForKnowledge.LOGGER.info("Loaded {} skill nodes, {} classes and {} food effects",
                Skills.nodes(access).map(r -> r.size()).orElse(0), Skills.classes(access).map(r -> r.size()).orElse(0),
                access.registry(dev.codexforknowledge.registry.ModRegistries.FOOD_EFFECT).map(r -> r.size()).orElse(0));
        CodexForKnowledge.LOGGER.info("Economy: {} commissions, {} shop offers",
                access.registry(dev.codexforknowledge.registry.ModRegistries.COMMISSION).map(r -> r.size()).orElse(0),
                access.registry(dev.codexforknowledge.registry.ModRegistries.SHOP_OFFER).map(r -> r.size()).orElse(0));
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            apply(p);
            Skills.checkHints(p);
        }
    }

    @SubscribeEvent
    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) apply(p);
    }

    @SubscribeEvent
    static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) apply(p);
    }

    @SubscribeEvent
    static void onDataReload(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) apply(event.getPlayer());
        else event.getPlayerList().getPlayers().forEach(SkillEffects::apply);
    }
}
