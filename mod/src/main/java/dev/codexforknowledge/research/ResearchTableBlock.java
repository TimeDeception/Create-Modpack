package dev.codexforknowledge.research;

import com.mojang.serialization.MapCodec;
import dev.codexforknowledge.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Research Table. Use it with an unfamiliar item (one of a mod or machine you haven't learned) to study it; a
 * turning shaft or cogwheel touching the table does the work, and the item is used up. Use it empty-handed for your
 * research so far (and to print finished Codices); sneak to take an item back.
 */
public class ResearchTableBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ResearchTableBlock> CODEC = simpleCodec(ResearchTableBlock::new);

    public ResearchTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ResearchTableBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != ModBlockEntities.RESEARCH_TABLE.get()) return null;
        return (l, p, s, be) -> ResearchTableBlockEntity.serverTick(l, p, s, (ResearchTableBlockEntity) be);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player p && level.getBlockEntity(pos) instanceof ResearchTableBlockEntity be) {
            be.setOwner(p.getUUID());
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof ResearchTableBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (player instanceof ServerPlayer sp) {
            if (!be.studying().isEmpty()) {
                sp.displayClientMessage(Component.translatable("codexforknowledge.research.busy", be.studying().getHoverName())
                        .withStyle(ChatFormatting.GRAY), true);
                return ItemInteractionResult.SUCCESS;
            }
            var refusal = ResearchTableBlockEntity.refusal(sp, stack);
            if (refusal.isPresent()) {
                sp.displayClientMessage(refusal.get().copy().withStyle(ChatFormatting.GRAY), true);
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // opens the table
            }
            ItemStack one = player.getAbilities().instabuild ? stack.copy() : stack;
            be.insert(sp, one);
            sp.displayClientMessage(Component.translatable(be.rpm() > 0 ? "codexforknowledge.research.started" : "codexforknowledge.research.needs_rotation",
                    be.studying().getHoverName()).withStyle(ChatFormatting.AQUA), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ResearchTableBlockEntity be)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && !be.studying().isEmpty() && be.owner().map(player.getUUID()::equals).orElse(true)) {
                ItemStack back = be.takeBack();
                if (!player.getInventory().add(back)) player.drop(back, false);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) ClientAccess.open(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ResearchTableBlockEntity be) be.dropContents();
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Client-only, kept apart so servers never load client classes. */
    private static final class ClientAccess {
        static void open(BlockPos pos) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new dev.codexforknowledge.client.ResearchScreen(pos));
        }
    }
}
