package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.Gem;
import dev.codexforknowledge.item.Sockets;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Client-side gem perks: Awareness (heartbeat and screen-edge pulse) and Ponder (machine tooltips). */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class GemClientEffects {
    private static final double AWARENESS_RANGE = 16;
    private static float pulse;
    private static int nextBeat;

    private GemClientEffects() {}

    public static boolean has(Gem gem) {
        var p = Minecraft.getInstance().player;
        return p != null && Sockets.has(p, gem);
    }

    // --- Awareness -------------------------------------------------------------------------------------------

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        pulse = Math.max(0, pulse - 0.06f);
        if (player == null || mc.isPaused() || player.tickCount % 2 != 0 || !has(Gem.AWARENESS)) return;
        if (--nextBeat > 0) return;
        double nearest = Double.MAX_VALUE;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(AWARENESS_RANGE),
                m -> m instanceof Enemy && m.isAlive())) {
            nearest = Math.min(nearest, mob.distanceTo(player));
        }
        if (nearest > AWARENESS_RANGE) {
            nextBeat = 10;
            return;
        }
        float closeness = (float) (1 - nearest / AWARENESS_RANGE); // 0 far .. 1 touching
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS,
                0.35f + 0.5f * closeness, 1.0f, false);
        pulse = 0.35f + 0.5f * closeness;
        nextBeat = (int) (14 - 8 * closeness); // faster when closer (in 2-tick steps)
    }

    @SubscribeEvent
    static void onRenderGui(RenderGuiEvent.Post event) {
        if (pulse <= 0.01f) return;
        var g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        int a = (int) (pulse * 90) << 24;
        int red = a | 0x8A0000;
        int clear = 0x008A0000;
        int edge = Math.max(12, w / 12);
        g.fillGradient(0, 0, w, edge, red, clear);
        g.fillGradient(0, h - edge, w, h, clear, red);
    }

    // --- Ponder ----------------------------------------------------------------------------------------------

    private static final Map<Item, int[]> RECIPE_COUNTS = new HashMap<>();
    private static Object countsFor;

    private static int[] counts(Item item) {
        var level = Minecraft.getInstance().level;
        if (level == null) return new int[2];
        var manager = level.getRecipeManager();
        if (countsFor != manager) {
            RECIPE_COUNTS.clear();
            countsFor = manager;
        }
        return RECIPE_COUNTS.computeIfAbsent(item, it -> {
            int makes = 0, uses = 0;
            ItemStack probe = new ItemStack(it);
            for (var holder : manager.getRecipes()) {
                var recipe = holder.value();
                try {
                    if (recipe.getResultItem(level.registryAccess()).is(it)) makes++;
                } catch (RuntimeException ignored) {
                    // special recipes without a fixed result
                }
                for (var ing : recipe.getIngredients()) {
                    if (ing.test(probe)) {
                        uses++;
                        break;
                    }
                }
            }
            return new int[] {makes, uses};
        });
    }

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        if (event.getEntity() == null || event.getItemStack().isEmpty()) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var itemId = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        // Ponder gem: every item. Tech affinity at level 10: that tech's items (Milestone 14d insight).
        boolean insight = dev.codexforknowledge.skills.Affinity.techOf(itemId.getNamespace())
                .map(a -> dev.codexforknowledge.skills.Affinities.level(event.getEntity(), a) >= dev.codexforknowledge.skills.Affinity.INSIGHT_LEVEL)
                .orElse(false);
        if (!has(Gem.PONDER) && !insight) return;
        var tip = event.getToolTip();
        KnowledgeEntries.all(level.registryAccess()).forEach((id, entry) -> {
            if (entry.machines().contains(itemId)) {
                tip.add(Component.translatable("codexforknowledge.gem.ponder.entry", entry.displayName(id), entry.tier().displayName())
                        .withStyle(ChatFormatting.YELLOW));
            }
        });
        int[] c = counts(event.getItemStack().getItem());
        tip.add(Component.translatable("codexforknowledge.gem.ponder.recipes", c[0], c[1]).withStyle(ChatFormatting.GOLD));
    }
}
