package dev.codexforknowledge.item;

import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.TeachFeedback;
import dev.codexforknowledge.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Codex book: right-click to learn the knowledge entries in its {@code codexforknowledge:contents} component.
 * Not consumed, so a book can be lent to a teammate (knowledge is per player, decision D4).
 */
public class CodexItem extends Item {
    public CodexItem(Properties properties) {
        super(properties);
    }

    public static List<ResourceLocation> contents(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CONTENTS.get(), List.of());
    }

    public static ItemStack withContents(Item codex, List<ResourceLocation> ids) {
        ItemStack stack = new ItemStack(codex);
        stack.set(ModDataComponents.CONTENTS.get(), List.copyOf(ids));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            var result = Knowledge.teach(sp, contents(stack));
            TeachFeedback.send(sp, stack.getHoverName(), result, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var ids = contents(stack);
        if (ids.isEmpty()) {
            tooltip.add(Component.translatable("codexforknowledge.codex.blank").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(Component.translatable("codexforknowledge.codex.teaches").withStyle(ChatFormatting.GRAY));
        var registries = context.registries();
        for (ResourceLocation id : ids) {
            Component name = registries == null ? Component.literal(id.toString())
                    : KnowledgeEntries.get(registries, id).map(e -> e.displayName(id)).orElse(Component.literal(id.toString()));
            tooltip.add(Component.literal(" - ").withStyle(ChatFormatting.DARK_GRAY).append(name));
        }
    }
}
