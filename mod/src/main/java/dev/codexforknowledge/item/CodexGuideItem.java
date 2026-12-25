package dev.codexforknowledge.item;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.integration.patchouli.PatchouliCompat;
import dev.codexforknowledge.knowledge.Tier;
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
 * The Codex Guide: the pack's own Patchouli book (book id {@code codexforknowledge:codex_guide}). Every player gets one
 * on first join. Its pages unlock with the guide tier ({@link GuideTiers}); sockets for gems come in Milestone 14b.
 */
public class CodexGuideItem extends Item {
    public static final ResourceLocation BOOK = CodexForKnowledge.id("codex_guide");

    public CodexGuideItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) { // sneak: the sockets screen (client only)
            if (level.isClientSide()) ClientAccess.openSockets();
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (player instanceof ServerPlayer sp) {
            GuideTiers.sync(sp);
            if (PatchouliCompat.loaded()) PatchouliCompat.open(sp, BOOK);
            else sp.displayClientMessage(Component.translatable("codexforknowledge.guide.no_patchouli"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        var player = net.neoforged.fml.loading.FMLEnvironment.dist.isClient() ? ClientAccess.player() : null;
        if (player != null) {
            Tier tier = GuideTiers.tier(player);
            tooltip.add(Component.translatable("codexforknowledge.guide.tier", tier.displayName()).withStyle(ChatFormatting.GRAY));
            var gems = Sockets.gems(stack);
            tooltip.add(Component.translatable("codexforknowledge.guide.sockets", gems.size(), GuideTiers.sockets(tier)).withStyle(ChatFormatting.GRAY));
            for (Gem gem : gems) tooltip.add(Component.literal(" ◆ ").withStyle(gem.color()).append(gem.displayName()));
        }
        tooltip.add(Component.translatable("codexforknowledge.guide.tooltip").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Client-only access, kept in a nested class so servers never load client classes. */
    private static final class ClientAccess {
        static Player player() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }

        static void openSockets() {
            net.minecraft.client.Minecraft.getInstance().setScreen(new dev.codexforknowledge.client.GuideSocketsScreen());
        }
    }
}
