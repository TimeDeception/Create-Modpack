package dev.codexforknowledge.data;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHooks;

/**
 * {"type": "codexforknowledge:gametest_only"}: true only on the headless game-test server. Lets test fixtures
 * (knowledge entries that lock vanilla items, test chapters) ship in the jar without ever loading in a real world.
 */
public record GameTestOnlyCondition() implements ICondition {
    public static final GameTestOnlyCondition INSTANCE = new GameTestOnlyCondition();
    public static final MapCodec<GameTestOnlyCondition> CODEC = MapCodec.unit(INSTANCE);

    @Override
    public boolean test(IContext context) {
        return GameTestHooks.isGametestServer();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
