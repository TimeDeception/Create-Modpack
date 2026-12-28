package dev.codexforknowledge.research;

import dev.codexforknowledge.registry.ModBlockEntities;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The Research Table's state: the item being studied, who it is studied for, and the work done. Work comes from Create
 * rotation: {@code rpm / 16} per tick, {@link #WORK} to finish (20 s at 16 RPM, 5 s at 64 RPM).
 */
public class ResearchTableBlockEntity extends BlockEntity {
    public static final float WORK = 400f;
    private ItemStack studying = ItemStack.EMPTY;
    private UUID owner;
    private float work;
    private float rpm;

    public ResearchTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCH_TABLE.get(), pos, state);
    }

    public ItemStack studying() {
        return studying;
    }

    public float progress() {
        return studying.isEmpty() ? 0 : Math.min(1f, work / WORK);
    }

    public float rpm() {
        return rpm;
    }

    public Optional<UUID> owner() {
        return Optional.ofNullable(owner);
    }

    /** Why the player can't put this item in (empty = they can). Checks the player's research, not just the item. */
    public static Optional<Component> refusal(ServerPlayer player, ItemStack stack) {
        var world = ServerLocks.world(player.server);
        var check = Research.check(world, ServerLocks.player(player), stack.getItem());
        String key = switch (check.verdict()) {
            case OK -> null;
            case FAMILIAR -> "codexforknowledge.research.familiar";
            case KNOWN -> "codexforknowledge.research.known";
            case STUDIED -> "codexforknowledge.research.already";
            case CHAPTER -> "codexforknowledge.research.chapter";
        };
        return Optional.ofNullable(key).map(k -> Component.translatable(k, stack.getHoverName()));
    }

    /** Puts one of {@code stack} on the table for {@code player}. */
    public boolean insert(ServerPlayer player, ItemStack stack) {
        if (!studying.isEmpty() || stack.isEmpty() || refusal(player, stack).isPresent()) return false;
        studying = stack.split(1);
        owner = player.getUUID();
        work = 0;
        changed();
        return true;
    }

    /** Gives the item back (sneak + use with an empty hand). */
    public ItemStack takeBack() {
        ItemStack out = studying;
        studying = ItemStack.EMPTY;
        work = 0;
        changed();
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ResearchTableBlockEntity be) {
        float now = Rotation.rpm(level, pos);
        if (now != be.rpm) {
            be.rpm = now;
            be.setChanged();
        }
        if (be.studying.isEmpty() || now <= 0) return;
        ServerPlayer player = be.owner == null ? null : level.getServer().getPlayerList().getPlayer(be.owner);
        if (player == null) return; // research is personal: wait for its owner
        be.work += Math.min(now, 256f) / 16f;
        if (level instanceof ServerLevel sl && level.getGameTime() % 10 == 0) {
            sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0.5);
        }
        if (be.work < WORK) {
            if (level.getGameTime() % 20 == 0) be.changed();
            return;
        }
        be.finish(player);
    }

    void finish(ServerPlayer player) {
        ItemStack item = studying;
        studying = ItemStack.EMPTY;
        work = 0;
        changed();
        var result = Research.study(player, item.getItem());
        if (result.isEmpty()) { // learned or studied elsewhere meanwhile: give it back
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, item);
            refusal(player, item).ifPresent(m -> player.displayClientMessage(m.copy().withStyle(ChatFormatting.GRAY), true));
            return;
        }
        feedback(player, item, result.get());
    }

    static void feedback(ServerPlayer player, ItemStack item, Research.Result r) {
        var reg = player.registryAccess();
        var entry = dev.codexforknowledge.knowledge.KnowledgeEntries.get(reg, r.entry()).orElseThrow();
        Component title = entry.displayName(r.entry());
        player.sendSystemMessage(Component.translatable("codexforknowledge.research.studied", item.getHoverName(), title, r.progress(), r.required())
                .withStyle(ChatFormatting.AQUA));
        if (!r.hints().isEmpty()) {
            player.sendSystemMessage(Component.translatable("codexforknowledge.research.hints",
                    ComponentUtils.formatList(r.hints(), Research::itemName)).withStyle(ChatFormatting.GRAY));
        }
        if (r.learned()) {
            player.sendSystemMessage(Component.translatable("codexforknowledge.research.learned", title).withStyle(ChatFormatting.LIGHT_PURPLE));
            player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
        } else if (!r.missing().isEmpty()) {
            player.sendSystemMessage(Component.translatable("codexforknowledge.research.waiting", title,
                    ComponentUtils.formatList(r.missing(), id -> dev.codexforknowledge.knowledge.KnowledgeEntries.get(reg, id)
                            .map(e -> e.displayName(id)).orElse(Component.literal(id.toString())))).withStyle(ChatFormatting.YELLOW));
        } else {
            player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 1f);
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Funnels and hoppers can feed the table: only items its owner can study. Nothing comes out. */
    public final IItemHandler items = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return studying;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!studying.isEmpty() || stack.isEmpty() || owner == null || level == null || level.getServer() == null) return stack;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(owner);
            if (player == null || refusal(player, stack).isPresent()) return stack;
            ItemStack rest = stack.copy();
            if (!simulate) {
                studying = rest.split(1);
                work = 0;
                changed();
            } else {
                rest.shrink(1);
            }
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return studying.isEmpty();
        }
    };

    /** Sets the owner without inserting (placing the table: funnels study for whoever placed it). */
    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!studying.isEmpty()) tag.put("studying", studying.save(registries));
        if (owner != null) tag.putUUID("owner", owner);
        tag.putFloat("work", work);
        tag.putFloat("rpm", rpm);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        studying = tag.contains("studying") ? ItemStack.parseOptional(registries, tag.getCompound("studying")) : ItemStack.EMPTY;
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        work = tag.getFloat("work");
        rpm = tag.getFloat("rpm");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Drops the studied item when the table is broken. */
    public void dropContents() {
        if (!studying.isEmpty() && level != null) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), studying);
        studying = ItemStack.EMPTY;
    }
}
