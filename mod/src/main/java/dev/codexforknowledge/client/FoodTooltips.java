package dev.codexforknowledge.client;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.food.Gourmet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Food tooltips: the Codex buff it gives, and "New food!" until this player has tasted it (Gourmet). */
@EventBusSubscriber(modid = CodexForKnowledge.MODID, value = Dist.CLIENT)
public final class FoodTooltips {
    private FoodTooltips() {}

    @SubscribeEvent
    static void onTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        var player = event.getEntity();
        var level = Minecraft.getInstance().level;
        if (player == null || level == null || !stack.has(DataComponents.FOOD)) return;
        Gourmet.entryFor(level.registryAccess(), stack).ifPresent(e -> e.getValue().effects().forEach(effect -> {
            Component name = Component.translatable(effect.effect().value().getDescriptionId());
            if (effect.amplifier() > 0) name = Component.translatable("potion.withAmplifier", name,
                    Component.translatable("potion.potency." + effect.amplifier()));
            event.getToolTip().add(Component.translatable("codexforknowledge.food.effect", name,
                    StringUtil.formatTickDuration(effect.duration(), 20f)).withStyle(ChatFormatting.BLUE));
        }));
        if (!Gourmet.eaten(player).contains(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
            event.getToolTip().add(Component.translatable("codexforknowledge.food.new").withStyle(ChatFormatting.GOLD));
        }
    }
}
