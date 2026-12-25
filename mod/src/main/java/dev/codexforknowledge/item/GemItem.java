package dev.codexforknowledge.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A socket gem: hold it in your off hand, open the guide's sockets (sneak + right-click the guide) and click Socket. */
public class GemItem extends Item {
    private final Gem gem;

    public GemItem(Gem gem, Properties properties) {
        super(properties);
        this.gem = gem;
    }

    public Gem gem() {
        return gem;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(gem.description().copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("codexforknowledge.gem.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
