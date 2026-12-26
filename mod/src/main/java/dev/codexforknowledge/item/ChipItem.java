package dev.codexforknowledge.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The Chip (Milestone 16). In the inventory, right-click a guide book or module onto it (or it onto them) to put it in.
 * Right-click opens the Chip screen (read the stored books); sneak + right-click opens the gem sockets.
 */
public class ChipItem extends Item {
    public ChipItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            if (player.isShiftKeyDown()) ClientAccess.openSockets();
            else ClientAccess.openChip();
        } else if (player instanceof ServerPlayer sp) {
            GuideTiers.sync(sp);
            if (Chip.complete(stack, level.registryAccess())) Chip.award(sp); // also covers Chips completed before a datapack change
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Sneak + right-click a block with a Network module: link or unlink it (Milestone 17). */
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        if (player == null || !player.isShiftKeyDown() || !Chip.modules(stack).contains(ChipModule.NETWORK)) return net.minecraft.world.InteractionResult.PASS;
        Level level = ctx.getLevel();
        if (!level.isClientSide()) {
            if (!ChipLinks.canLink(stack, level.registryAccess())) {
                player.displayClientMessage(Component.translatable("codexforknowledge.chip.links.asleep").withStyle(ChatFormatting.RED), true);
            } else {
                var pos = net.minecraft.core.GlobalPos.of(level.dimension(), ctx.getClickedPos());
                var result = ChipLinks.toggle(stack, pos);
                Component name = level.getBlockState(ctx.getClickedPos()).getBlock().getName();
                player.displayClientMessage(Component.translatable("codexforknowledge.chip.links." + result.name().toLowerCase(java.util.Locale.ROOT),
                        name, ChipLinks.links(stack).size(), ChipLinks.limit(stack)).withStyle(result == ChipLinks.LinkResult.FULL ? ChatFormatting.RED : ChatFormatting.AQUA), true);
            }
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** A book or module carried on the cursor, right-clicked onto the Chip. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack chip, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (!Chip.accepts(chip, other, player.level().registryAccess())) return false;
        Chip.insert(player, chip, other);
        player.playSound(SoundEvents.BOOK_PUT, 0.8f, 1.2f);
        return true;
    }

    /** The Chip carried on the cursor, right-clicked onto a book or module. */
    @Override
    public boolean overrideStackedOnOther(ItemStack chip, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (!Chip.accepts(chip, slot.getItem(), player.level().registryAccess())) return false;
        ItemStack taken = slot.safeTake(1, 1, player);
        Chip.insert(player, chip, taken);
        if (!taken.isEmpty()) slot.safeInsert(taken); // not accepted after all: put it back
        player.playSound(SoundEvents.BOOK_PUT, 0.8f, 1.2f);
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !Chip.modules(stack).isEmpty();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Player player = net.neoforged.fml.loading.FMLEnvironment.dist.isClient() ? ClientAccess.player() : null;
        if (player != null) {
            var required = Chip.required(player.level().registryAccess());
            int held = Chip.held(stack, required);
            boolean complete = held == required.size();
            tooltip.add(Component.translatable(complete ? "codexforknowledge.chip.tooltip.complete" : "codexforknowledge.chip.tooltip.books",
                    held, required.size()).withStyle(complete ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            if (Chip.hasGuide(stack)) {
                tooltip.add(Component.translatable("codexforknowledge.guide.tier", GuideTiers.tier(player).displayName()).withStyle(ChatFormatting.GRAY));
                var gems = Sockets.gems(stack);
                tooltip.add(Component.translatable("codexforknowledge.guide.sockets", gems.size(), Sockets.capacity(player)).withStyle(ChatFormatting.GRAY));
                for (Gem gem : gems) tooltip.add(Component.literal(" ◆ ").withStyle(gem.color()).append(gem.displayName()));
            }
            for (ChipModule m : Chip.modules(stack)) {
                Component line = Component.literal(" ▣ ").withStyle(m.color()).append(m.displayName());
                if (!complete) line = line.copy().append(Component.translatable("codexforknowledge.chip.module.asleep").withStyle(ChatFormatting.DARK_GRAY));
                tooltip.add(line);
            }
        }
        tooltip.add(Component.translatable("codexforknowledge.chip.tooltip.how").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Client-only access, kept in a nested class so servers never load client classes. */
    private static final class ClientAccess {
        static Player player() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }

        static void openChip() {
            net.minecraft.client.Minecraft.getInstance().setScreen(new dev.codexforknowledge.client.ChipScreen());
        }

        static void openSockets() {
            net.minecraft.client.Minecraft.getInstance().setScreen(new dev.codexforknowledge.client.GuideSocketsScreen());
        }
    }
}
