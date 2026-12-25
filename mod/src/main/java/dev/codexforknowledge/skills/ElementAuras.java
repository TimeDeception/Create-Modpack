package dev.codexforknowledge.skills;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Element auras on Create machines (affinity level 25+, Milestone 14d). Water and Air boost the stress units of nearby
 * water wheels and windmills (read by {@code CreateGeneratorAuraMixin}); Fire and Earth act directly on blaze burners
 * and millstones ({@link AffinityEffects}). Create is optional: classes are looked up by name.
 */
public final class ElementAuras {
    public static final float GENERATOR_BOOST = 1.10f;
    public static final int RADIUS = 8;
    /** Boosted generator positions per dimension, with the game time the boost expires. */
    private static final Map<ResourceKey<Level>, Map<BlockPos, Long>> BOOSTED = new HashMap<>();

    static final Class<?> WATER_WHEEL = find("com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity");
    static final Class<?> WINDMILL = find("com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity");
    static final Class<?> BLAZE_BURNER = find("com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity");
    static final Class<?> MILLSTONE = find("com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity");
    private static final Class<?> GENERATING = find("com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity");

    private ElementAuras() {}

    private static Class<?> find(String name) {
        try {
            return Class.forName(name, false, ElementAuras.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    static boolean is(Class<?> type, BlockEntity be) {
        return type != null && type.isInstance(be);
    }

    /** Called by the mixin on every getGeneratedSpeed. */
    public static float multiplier(BlockEntity be) {
        if (be.getLevel() == null || be.getLevel().isClientSide()) return 1f;
        Map<BlockPos, Long> m = BOOSTED.get(be.getLevel().dimension());
        if (m == null) return 1f;
        Long until = m.get(be.getBlockPos());
        return until != null && until >= be.getLevel().getGameTime() ? GENERATOR_BOOST : 1f;
    }

    /** Boost a generator for a few seconds; refreshes its speed when the boost starts. */
    static void boost(BlockEntity be, long until) {
        Map<BlockPos, Long> m = BOOSTED.computeIfAbsent(be.getLevel().dimension(), k -> new HashMap<>());
        Long prev = m.put(be.getBlockPos().immutable(), until);
        if (prev == null || prev < be.getLevel().getGameTime()) refresh(be);
    }

    /** Drop expired boosts and let those generators fall back to normal speed. */
    static void expire(Level level) {
        Map<BlockPos, Long> m = BOOSTED.get(level.dimension());
        if (m == null) return;
        long now = level.getGameTime();
        for (Iterator<Map.Entry<BlockPos, Long>> it = m.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (e.getValue() >= now) continue;
            it.remove();
            if (level.isLoaded(e.getKey())) {
                BlockEntity be = level.getBlockEntity(e.getKey());
                if (be != null) refresh(be);
            }
        }
    }

    private static void refresh(BlockEntity be) {
        if (GENERATING == null || !GENERATING.isInstance(be)) return;
        try {
            GENERATING.getMethod("updateGeneratedRotation").invoke(be);
        } catch (ReflectiveOperationException ignored) {
            // Create changed: the boost just applies on the next natural update
        }
    }
}
