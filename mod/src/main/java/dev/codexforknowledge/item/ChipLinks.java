package dev.codexforknowledge.item;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModDataComponents;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * The Chip's machine links (Network module, Milestone 17). Sneak + right-click a block with the Chip to link it. A
 * linked machine can be read and controlled from anywhere while a network relay (a block in
 * {@code #codexforknowledge:network_relays}: wireless modems, Radiologistics antennas and transmitters, the CC redstone
 * link bridge) stands within {@link #RELAY_RANGE} blocks of it and its chunk is loaded. Other dimensions need a relay in
 * {@code #codexforknowledge:network_relays_interdimensional} (the ender modem).
 * <p>
 * Control: levers flip, buttons press; anything wired to them (clutches, gearshifts, Create redstone links) follows.
 */
public final class ChipLinks {
    public static final int LIMIT = 8;
    /** With an Industry module (Chapter Two). Also the most links a Chip can carry. */
    public static final int LIMIT_INDUSTRY = 16;
    public static final int RELAY_RANGE = 8;
    public static final TagKey<Block> RELAYS = TagKey.create(Registries.BLOCK, CodexForKnowledge.id("network_relays"));
    public static final TagKey<Block> RELAYS_INTERDIMENSIONAL = TagKey.create(Registries.BLOCK, CodexForKnowledge.id("network_relays_interdimensional"));

    private static final Class<?> KINETIC = find("com.simibubi.create.content.kinetics.base.KineticBlockEntity");
    private static Method speed, overStressed;

    /** Extra relays for game tests only (tag files can't be conditional). */
    public static java.util.function.Predicate<BlockState> testRelays = s -> false;

    private ChipLinks() {}

    private static Class<?> find(String name) {
        try {
            Class<?> c = Class.forName(name, false, ChipLinks.class.getClassLoader());
            speed = c.getMethod("getSpeed");
            overStressed = c.getMethod("isOverStressed");
            return c;
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    public static List<GlobalPos> links(ItemStack chip) {
        return chip.getOrDefault(ModDataComponents.CHIP_LINKS.get(), List.of());
    }

    public static boolean canLink(ItemStack chip, net.minecraft.core.RegistryAccess access) {
        return Chip.modules(chip).contains(ChipModule.NETWORK) && Chip.complete(chip, access);
    }

    public enum LinkResult { LINKED, UNLINKED, FULL }

    /** Links the block, or unlinks it when already linked. */
    public static LinkResult toggle(ItemStack chip, GlobalPos pos) {
        List<GlobalPos> list = new ArrayList<>(links(chip));
        if (list.remove(pos)) {
            chip.set(ModDataComponents.CHIP_LINKS.get(), List.copyOf(list));
            return LinkResult.UNLINKED;
        }
        if (list.size() >= limit(chip)) return LinkResult.FULL;
        list.add(pos);
        chip.set(ModDataComponents.CHIP_LINKS.get(), List.copyOf(list));
        return LinkResult.LINKED;
    }

    /** How many machines this Chip can link. */
    public static int limit(ItemStack chip) {
        return Chip.modules(chip).contains(ChipModule.INDUSTRY) ? LIMIT_INDUSTRY : LIMIT;
    }

    public static void remove(ItemStack chip, int index) {
        List<GlobalPos> list = new ArrayList<>(links(chip));
        if (index < 0 || index >= list.size()) return;
        list.remove(index);
        chip.set(ModDataComponents.CHIP_LINKS.get(), List.copyOf(list));
    }

    /** What a link can be told to do. */
    public enum Control { NONE, LEVER, BUTTON }

    /** One link as the Chip screen shows it. {@code reachable} false: the lines say why. */
    public record Status(Component name, List<Component> lines, boolean reachable, Control control, boolean on) {}

    /** The relay that covers a linked block, if any. */
    static Optional<BlockPos> relay(ServerLevel level, BlockPos target, boolean interdimensional) {
        TagKey<Block> tag = interdimensional ? RELAYS_INTERDIMENSIONAL : RELAYS;
        for (BlockPos p : BlockPos.betweenClosed(target.offset(-RELAY_RANGE, -RELAY_RANGE, -RELAY_RANGE), target.offset(RELAY_RANGE, RELAY_RANGE, RELAY_RANGE))) {
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (s.is(tag) || testRelays.test(s)) return Optional.of(p.immutable());
        }
        return Optional.empty();
    }

    public static Status status(ServerPlayer player, GlobalPos link) {
        ServerLevel level = player.server.getLevel(link.dimension());
        String dim = link.dimension().location().getPath();
        Component where = Component.literal(link.pos().toShortString() + (link.dimension().equals(player.level().dimension()) ? "" : " · " + dim))
                .withStyle(ChatFormatting.DARK_GRAY);
        if (level == null || !level.isLoaded(link.pos())) {
            return new Status(Component.translatable("codexforknowledge.chip.links.unknown"), List.of(where,
                    Component.translatable("codexforknowledge.chip.links.unloaded").withStyle(ChatFormatting.RED)), false, Control.NONE, false);
        }
        BlockState state = level.getBlockState(link.pos());
        Component name = state.getBlock().getName();
        if (state.isAir()) {
            return new Status(name, List.of(where, Component.translatable("codexforknowledge.chip.links.gone").withStyle(ChatFormatting.RED)), false, Control.NONE, false);
        }
        boolean otherDim = !link.dimension().equals(player.level().dimension());
        if (relay(level, link.pos(), otherDim).isEmpty()) {
            String why = otherDim ? "codexforknowledge.chip.links.no_relay_dimension" : "codexforknowledge.chip.links.no_relay";
            return new Status(name, List.of(where, Component.translatable(why, RELAY_RANGE).withStyle(ChatFormatting.RED)), false, Control.NONE, false);
        }
        List<Component> lines = new ArrayList<>();
        lines.add(where);
        Control control = Control.NONE;
        boolean on = false;
        if (state.getBlock() instanceof LeverBlock) {
            control = Control.LEVER;
            on = state.getValue(BlockStateProperties.POWERED);
        } else if (state.getBlock() instanceof ButtonBlock) {
            control = Control.BUTTON;
            on = state.getValue(BlockStateProperties.POWERED);
        }
        if (control != Control.NONE) {
            lines.add(Component.translatable(on ? "codexforknowledge.chip.links.on" : "codexforknowledge.chip.links.off")
                    .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        BlockEntity be = level.getBlockEntity(link.pos());
        if (be != null && KINETIC != null && KINETIC.isInstance(be)) {
            try {
                float rpm = (float) speed.invoke(be);
                boolean stressed = (boolean) overStressed.invoke(be);
                lines.add(stressed ? Component.translatable("codexforknowledge.chip.links.overstressed").withStyle(ChatFormatting.RED)
                        : Component.translatable("codexforknowledge.chip.links.speed", String.format(Locale.ROOT, "%.0f", Math.abs(rpm)))
                        .withStyle(rpm == 0 ? ChatFormatting.GRAY : ChatFormatting.GOLD));
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Create changed: skip the line
            }
        }
        var items = level.getCapability(Capabilities.ItemHandler.BLOCK, link.pos(), null);
        if (items != null && items.getSlots() > 0) {
            int used = 0;
            long count = 0;
            for (int i = 0; i < items.getSlots(); i++) {
                ItemStack s = items.getStackInSlot(i);
                if (!s.isEmpty()) {
                    used++;
                    count += s.getCount();
                }
            }
            lines.add(Component.translatable("codexforknowledge.chip.links.items", count, used, items.getSlots()).withStyle(ChatFormatting.GRAY));
        }
        var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, link.pos(), null);
        if (fluids != null) {
            for (int i = 0; i < fluids.getTanks(); i++) {
                var f = fluids.getFluidInTank(i);
                if (f.isEmpty()) continue;
                lines.add(Component.translatable("codexforknowledge.chip.links.fluid", f.getHoverName(), f.getAmount(), fluids.getTankCapacity(i)).withStyle(ChatFormatting.AQUA));
                break;
            }
        }
        var energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, link.pos(), null);
        if (energy != null && energy.getMaxEnergyStored() > 0) {
            lines.add(Component.translatable("codexforknowledge.chip.links.energy", energy.getEnergyStored(), energy.getMaxEnergyStored()).withStyle(ChatFormatting.YELLOW));
        }
        int signal = level.getBestNeighborSignal(link.pos());
        if (control == Control.NONE && signal > 0) {
            lines.add(Component.translatable("codexforknowledge.chip.links.redstone", signal).withStyle(ChatFormatting.RED));
        }
        return new Status(name, lines, true, control, on);
    }

    /** Flips a linked lever or presses a linked button, if it is reachable. */
    public static boolean control(ServerPlayer player, GlobalPos link) {
        Status s = status(player, link);
        if (!s.reachable() || s.control() == Control.NONE) return false;
        ServerLevel level = player.server.getLevel(link.dimension());
        BlockState state = level.getBlockState(link.pos());
        if (state.getBlock() instanceof LeverBlock lever) lever.pull(state, level, link.pos(), player);
        else if (state.getBlock() instanceof ButtonBlock button) {
            if (state.getValue(BlockStateProperties.POWERED)) return false;
            button.press(state, level, link.pos(), player);
        }
        var holder = player.server.getAdvancements().get(CodexForKnowledge.id("network/remote_control"));
        if (holder != null) {
            var progress = player.getAdvancements().getOrStartProgress(holder);
            for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(holder, criterion);
        }
        return true;
    }
}
