package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What affinities do: a small stat per level, weather resistance from element level 10 (Tough As Nails effects), and
 * element auras from level 25 that help the element's Create power source within {@link ElementAuras#RADIUS} blocks.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class AffinityEffects {
    /** A stat an affinity grants: amount per level. Attributes from other mods are optional. */
    public record Stat(ResourceLocation attribute, double perLevel, AttributeModifier.Operation op) {}

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static final Map<Affinity, List<Stat>> STATS = Map.of(
            Affinity.KINETIC, List.of(new Stat(mc("player.block_break_speed"), 0.006, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)),
            Affinity.ELECTRIC, List.of(new Stat(mc("generic.movement_speed"), 0.003, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)),
            Affinity.ARCANE, List.of(new Stat(mc("generic.luck"), 0.04, AttributeModifier.Operation.ADD_VALUE)),
            Affinity.LOGIC, List.of(new Stat(mc("player.block_interaction_range"), 0.04, AttributeModifier.Operation.ADD_VALUE)),
            Affinity.NATURE, List.of(new Stat(mc("generic.max_health"), 0.1, AttributeModifier.Operation.ADD_VALUE)),
            Affinity.FIRE, List.of(new Stat(mc("generic.burning_time"), -0.01, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new Stat(ResourceLocation.fromNamespaceAndPath("apothic_attributes", "fire_damage"), 0.04, AttributeModifier.Operation.ADD_VALUE)),
            Affinity.WATER, List.of(new Stat(mc("generic.oxygen_bonus"), 0.04, AttributeModifier.Operation.ADD_VALUE),
                    new Stat(mc("generic.water_movement_efficiency"), 0.008, AttributeModifier.Operation.ADD_VALUE),
                    new Stat(ResourceLocation.fromNamespaceAndPath("apothic_attributes", "cold_damage"), 0.04, AttributeModifier.Operation.ADD_VALUE)),
            Affinity.AIR, List.of(new Stat(mc("generic.safe_fall_distance"), 0.08, AttributeModifier.Operation.ADD_VALUE),
                    new Stat(mc("generic.fall_damage_multiplier"), -0.008, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)),
            Affinity.EARTH, List.of(new Stat(mc("generic.armor"), 0.08, AttributeModifier.Operation.ADD_VALUE),
                    new Stat(mc("generic.knockback_resistance"), 0.006, AttributeModifier.Operation.ADD_VALUE)));

    private AffinityEffects() {}

    static Optional<Holder.Reference<Attribute>> attribute(ResourceLocation id) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(id);
    }

    /** (Re)applies every affinity stat as a transient modifier. */
    public static void apply(ServerPlayer player) {
        PlayerAffinities d = Affinities.of(player);
        for (var e : STATS.entrySet()) {
            int level = d.level(e.getKey());
            int i = 0;
            for (Stat stat : e.getValue()) {
                ResourceLocation modId = CodexForKnowledge.id("affinity/" + e.getKey().getSerializedName() + "/" + i++);
                attribute(stat.attribute()).ifPresent(attr -> {
                    var instance = player.getAttribute(attr);
                    if (instance == null) return;
                    instance.removeModifier(modId);
                    if (level > 0) instance.addTransientModifier(new AttributeModifier(modId, stat.perLevel() * level, stat.op()));
                });
            }
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            apply(p);
            for (Affinity a : Affinity.values()) Affinities.checkRewards(p, a);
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

    // --- weather resistance and auras -------------------------------------------------------------------------

    private static Optional<Holder.Reference<MobEffect>> effect(String path) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath("toughasnails", path));
    }

    private static void give(ServerPlayer p, String tanEffect) {
        effect(tanEffect).ifPresent(e -> p.addEffect(new MobEffectInstance(e, 300, 0, true, false, true)));
    }

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0) return;
        PlayerAffinities d = Affinities.of(p);
        if (p.tickCount % 200 == 0) {
            float temp = p.level().getBiome(p.blockPosition()).value().getBaseTemperature();
            boolean nether = p.level().dimension() == Level.NETHER;
            if (d.level(Affinity.FIRE) >= Affinity.RESIST_LEVEL && temp < 0.3f) give(p, "internal_warmth"); // fire warms you in the cold
            if (d.level(Affinity.WATER) >= Affinity.RESIST_LEVEL && (temp > 1.0f || nether)) give(p, "internal_chill"); // water cools you in the heat
            if (d.level(Affinity.EARTH) >= Affinity.RESIST_LEVEL) give(p, "ice_resistance");
        }
        boolean fire = d.level(Affinity.FIRE) >= Affinity.AURA_LEVEL, water = d.level(Affinity.WATER) >= Affinity.AURA_LEVEL;
        boolean air = d.level(Affinity.AIR) >= Affinity.AURA_LEVEL, earth = d.level(Affinity.EARTH) >= Affinity.AURA_LEVEL;
        if (!(fire || water || air || earth)) return;
        ServerLevel level = p.serverLevel();
        long until = level.getGameTime() + 60;
        BlockPos center = p.blockPosition();
        int r = ElementAuras.RADIUS;
        ChunkPos min = new ChunkPos(center.offset(-r, 0, -r)), max = new ChunkPos(center.offset(r, 0, r));
        for (int cx = min.x; cx <= max.x; cx++) for (int cz = min.z; cz <= max.z; cz++) {
            if (!level.hasChunk(cx, cz)) continue;
            for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                if (be.getBlockPos().distSqr(center) > r * r) continue;
                if (water && ElementAuras.is(ElementAuras.WATER_WHEEL, be)) ElementAuras.boost(be, until);
                else if (air && ElementAuras.is(ElementAuras.WINDMILL, be)) ElementAuras.boost(be, until);
                else if (fire && ElementAuras.is(ElementAuras.BLAZE_BURNER, be)) extendBurn(be);
                else if (earth && ElementAuras.is(ElementAuras.MILLSTONE, be)) speedMill(be);
            }
        }
    }

    /** Fire aura: every 2 s, 10 extra ticks of fuel (fuel lasts about 25% longer). */
    private static void extendBurn(BlockEntity be) {
        try {
            var f = ElementAuras.BLAZE_BURNER.getDeclaredField("remainingBurnTime");
            f.setAccessible(true);
            int t = f.getInt(be);
            if (t > 0) f.setInt(be, t + 10);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Create changed: no aura
        }
    }

    /** Earth aura: every 2 s, the millstone skips ahead by a quarter of that time's work. */
    private static void speedMill(BlockEntity be) {
        try {
            var timer = ElementAuras.MILLSTONE.getField("timer");
            int t = timer.getInt(be);
            if (t <= 0) return;
            int speed = (int) ElementAuras.MILLSTONE.getMethod("getProcessingSpeed").invoke(be);
            timer.setInt(be, Math.max(1, t - speed * 10));
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Create changed: no aura
        }
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (!event.getLevel().isClientSide() && event.getLevel().getGameTime() % 40 == 0) ElementAuras.expire(event.getLevel());
    }
}
