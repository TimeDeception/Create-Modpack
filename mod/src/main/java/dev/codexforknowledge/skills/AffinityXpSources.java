package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where affinity XP comes from. Tech: placing and crafting a tech's blocks and items (by mod namespace), plus
 * enchanting (Arcane) and crops and breeding (Nature). Elements: the world around you, checked every 10 seconds
 * (heat, water and cold, height and flight, depth), and the element's Create machines when placed.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class AffinityXpSources {
    public static final double PLACE = 2, CRAFT = 3, ENCHANT = 10, CROP = 1, BREED = 5, KILL = 4, AMBIENT = 4, MACHINE = 5, STONE = 0.5;

    /** Placing one of these feeds the element. */
    private static final Map<String, Affinity> ELEMENT_MACHINES = Map.of(
            "create:blaze_burner", Affinity.FIRE,
            "create:water_wheel", Affinity.WATER, "create:large_water_wheel", Affinity.WATER,
            "create:windmill_bearing", Affinity.AIR, "create:white_sail", Affinity.AIR,
            "create:millstone", Affinity.EARTH, "create:mechanical_drill", Affinity.EARTH, "create:crushing_wheel", Affinity.EARTH);

    private AffinityXpSources() {}

    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isCreative()) return;
        var id = BuiltInRegistries.BLOCK.getKey(event.getPlacedBlock().getBlock());
        Affinity.techOf(id.getNamespace()).ifPresent(a -> Affinities.addXp(p, a, PLACE));
        Affinity element = ELEMENT_MACHINES.get(id.toString());
        if (element != null) Affinities.addXp(p, element, MACHINE);
    }

    @SubscribeEvent
    static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getCrafting().isEmpty()) return;
        var id = BuiltInRegistries.ITEM.getKey(event.getCrafting().getItem());
        Affinity.techOf(id.getNamespace()).ifPresent(a -> Affinities.addXp(p, a, CRAFT));
    }

    @SubscribeEvent
    static void onEnchant(net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Affinities.addXp(p, Affinity.ARCANE, ENCHANT);
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.isCreative()) return;
        var state = event.getState();
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) Affinities.addXp(p, Affinity.NATURE, CROP);
        else if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(Tags.Blocks.ORES)) Affinities.addXp(p, Affinity.EARTH, STONE);
    }

    @SubscribeEvent
    static void onBreed(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer p) Affinities.addXp(p, Affinity.NATURE, BREED);
    }

    @SubscribeEvent
    static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || !(event.getEntity() instanceof Enemy)) return;
        var source = event.getSource();
        if (source.is(DamageTypeTags.IS_FIRE) || event.getEntity().isOnFire()) Affinities.addXp(p, Affinity.FIRE, KILL);
        else if (source.is(DamageTypeTags.IS_FREEZING) || source.typeHolder().getRegisteredName().contains("cold")) Affinities.addXp(p, Affinity.WATER, KILL);
        else if (source.is(DamageTypeTags.IS_LIGHTNING)) Affinities.addXp(p, Affinity.AIR, KILL);
    }

    /** The world around you, every 10 seconds. */
    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 200 != 0 || p.isSpectator()) return;
        var level = p.level();
        var pos = p.blockPosition();
        float temp = level.getBiome(pos).value().getBaseTemperature();
        boolean sky = level.canSeeSky(pos);
        if (level.dimension() == Level.NETHER || temp >= 1.5f || p.isOnFire() || p.isInLava()) Affinities.addXp(p, Affinity.FIRE, AMBIENT);
        if (p.isInWaterOrRain() || temp < 0.15f || p.isInPowderSnow) Affinities.addXp(p, Affinity.WATER, AMBIENT);
        if (pos.getY() > 110 || p.isFallFlying() || (!p.onGround() && !p.isInWater() && p.fallDistance == 0 && p.getDeltaMovement().y > 0.05)
                || (sky && level.isThundering())) {
            Affinities.addXp(p, Affinity.AIR, AMBIENT);
        }
        if (pos.getY() < 0 && !sky) Affinities.addXp(p, Affinity.EARTH, AMBIENT);
    }
}
