package dev.codexforknowledge.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.codexforknowledge.item.CodexItem;
import dev.codexforknowledge.registry.ModItems;
import dev.codexforknowledge.tiers.WorldTiers;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Global loot modifier {@code codexforknowledge:codex_loot}: adds a Codex ({@link CodexLoot#pick}) to loot.
 * <pre>
 * { "type": "codexforknowledge:codex_loot", "conditions": [],
 *   "source": "chests",      // "chests": loot tables under chests/; "mobs": hostile mobs killed by a player
 *   "chance": 0.12 }
 * </pre>
 */
public class CodexLootModifier extends LootModifier {
    public static final MapCodec<CodexLootModifier> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(i.group(
            Codec.STRING.fieldOf("source").forGetter(m -> m.source),
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(m -> m.chance)
    )).apply(i, CodexLootModifier::new));

    private final String source;
    private final float chance;

    public CodexLootModifier(LootItemCondition[] conditions, String source, float chance) {
        super(conditions);
        this.source = source;
        this.chance = chance;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext ctx) {
        String table = ctx.getQueriedLootTableId().getPath();
        boolean applies = switch (source) {
            case "chests" -> table.startsWith("chests/");
            case "mobs" -> table.startsWith("entities/") && ctx.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof Enemy
                    && ctx.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER) instanceof Player;
            default -> false;
        };
        if (!applies) return loot;
        Player player = WorldTierCondition.player(ctx);
        float odds = chance;
        if (player != null && dev.codexforknowledge.item.Sockets.has(player, dev.codexforknowledge.item.Gem.FORTUNE)) {
            odds = Math.min(1f, odds * dev.codexforknowledge.item.GemEffects.FORTUNE_MULTIPLIER); // Fortune gem (14b)
        }
        if (ctx.getRandom().nextFloat() >= odds) return loot;
        int tier = player == null ? 0 : WorldTiers.level(player);
        CodexLoot.pick(ctx.getLevel().registryAccess(), player, tier, ctx.getRandom())
                .ifPresent(id -> loot.add(CodexItem.withContents(ModItems.CODEX.get(), List.of(id))));
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return ModLoot.CODEX_LOOT.get();
    }
}
