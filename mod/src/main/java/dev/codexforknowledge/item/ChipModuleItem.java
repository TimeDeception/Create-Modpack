package dev.codexforknowledge.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A Chip module: right-click it onto the Chip in your inventory to install it. */
public class ChipModuleItem extends Item {
    private final ChipModule module;

    public ChipModuleItem(ChipModule module, Properties properties) {
        super(properties);
        this.module = module;
    }

    public ChipModule module() {
        return module;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(module.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("codexforknowledge.chip.module.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
