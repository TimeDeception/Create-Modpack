package dev.codexforknowledge.research;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Create rotation next to a block: the fastest turning Create kinetic block (shaft, cogwheel, gearbox, ...) touching it.
 * Read by reflection, so the mod needs no Create classes; without Create nothing turns.
 */
public final class Rotation {
    private static final Class<?> KINETIC;
    private static final Method SPEED;

    /** Game tests: a speed to report instead (the dev run has no Create). Negative = use Create. */
    public static volatile float testRpm = -1;

    static {
        Class<?> c = null;
        Method m = null;
        try {
            c = Class.forName("com.simibubi.create.content.kinetics.base.KineticBlockEntity", false, Rotation.class.getClassLoader());
            m = c.getMethod("getSpeed");
        } catch (ReflectiveOperationException | LinkageError e) {
            c = null;
        }
        KINETIC = c;
        SPEED = m;
    }

    private Rotation() {}

    /** RPM (always positive) of the fastest kinetic block touching {@code pos}; 0 when nothing turns. */
    public static float rpm(Level level, BlockPos pos) {
        if (testRpm >= 0) return testRpm;
        if (KINETIC == null) return 0;
        float best = 0;
        for (Direction d : Direction.values()) {
            BlockEntity be = level.getBlockEntity(pos.relative(d));
            if (be == null || !KINETIC.isInstance(be)) continue;
            try {
                best = Math.max(best, Math.abs((float) SPEED.invoke(be)));
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Create changed: treat as still
            }
        }
        return best;
    }
}
