package dev.codexforknowledge.registry;

import com.mojang.serialization.MapCodec;
import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.data.GameTestOnlyCondition;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModConditions {
    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, CodexForKnowledge.MODID);

    public static final Supplier<MapCodec<GameTestOnlyCondition>> GAMETEST_ONLY =
            CONDITIONS.register("gametest_only", () -> GameTestOnlyCondition.CODEC);

    private ModConditions() {}

    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
    }
}
