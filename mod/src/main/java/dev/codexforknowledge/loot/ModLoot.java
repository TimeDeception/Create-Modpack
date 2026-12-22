package dev.codexforknowledge.loot;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Loot conditions and global loot modifiers. */
public final class ModLoot {
    public static final DeferredRegister<LootItemConditionType> CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, CodexForKnowledge.MODID);

    public static final Supplier<LootItemConditionType> WORLD_TIER =
            CONDITIONS.register("world_tier", () -> new LootItemConditionType(WorldTierCondition.CODEC));

    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.neoforged.neoforge.common.loot.IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CodexForKnowledge.MODID);

    public static final Supplier<com.mojang.serialization.MapCodec<CodexLootModifier>> CODEX_LOOT =
            MODIFIERS.register("codex_loot", () -> CodexLootModifier.CODEC);

    private ModLoot() {}

    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
        MODIFIERS.register(modBus);
    }
}
