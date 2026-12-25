package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * The Timber node (farming): chopping a log of a natural tree with an axe fells the rest of the tree. Rank 1 fells
 * up to 32 logs, rank 2 64, rank 3 128. Sneak to chop a single log. The axe takes damage per log, and the chain stops
 * before the axe would break. Player-built log walls are left alone: a tree must touch natural (non-persistent) leaves.
 * Before this node, the intended way to clear trees is Create's mechanical saw (taught in Getting Started).
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class TreeFelling {
    public static final ResourceLocation NODE = CodexForKnowledge.id("farming/timber");
    private static final int SEARCH_CAP = 512;
    private static final ThreadLocal<Boolean> FELLING = ThreadLocal.withInitial(() -> false);

    private TreeFelling() {}

    public static int maxLogs(int rank) {
        return rank <= 0 ? 0 : 32 << Math.min(rank - 1, 2);
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        if (FELLING.get() || !(event.getPlayer() instanceof ServerPlayer p) || p.isCreative() || p.isShiftKeyDown()) return;
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getState().is(BlockTags.LOGS)) return;
        if (!p.getMainHandItem().canPerformAction(ItemAbilities.AXE_DIG)) return;
        int max = maxLogs(Skills.of(p).nodes().getOrDefault(NODE, 0));
        if (max <= 0) return;
        List<BlockPos> logs = findTree(level, event.getPos(), max);
        if (logs.isEmpty()) return;
        FELLING.set(true);
        try {
            for (BlockPos pos : logs) {
                var tool = p.getMainHandItem();
                if (!tool.canPerformAction(ItemAbilities.AXE_DIG)) break;
                if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 2) break; // never break the axe
                p.gameMode.destroyBlock(pos); // drops, tool damage, hunger, stats and skill XP as if mined by hand
            }
        } finally {
            FELLING.set(false);
        }
    }

    /**
     * Logs connected to {@code origin} (26-neighbourhood, at or above its height), excluding origin, nearest first.
     * Empty when the group touches no natural leaves (so it's not a tree) or nothing else is connected.
     */
    public static List<BlockPos> findTree(ServerLevel level, BlockPos origin, int max) {
        // Search past the limit (up to SEARCH_CAP logs) so a tall tree's leaves are still found.
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> found = new ArrayList<>();
        boolean leaves = false;
        seen.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && found.size() < SEARCH_CAP) {
            BlockPos at = queue.poll();
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dy == 0 && dz == 0) continue;
                BlockPos n = at.offset(dx, dy, dz);
                if (n.getY() < origin.getY() || !seen.add(n)) continue;
                BlockState s = level.getBlockState(n);
                if (s.is(BlockTags.LOGS)) {
                    found.add(n);
                    queue.add(n);
                } else if (!leaves && naturalLeaves(s)) {
                    leaves = true;
                }
            }
        }
        return leaves ? List.copyOf(found.subList(0, Math.min(max, found.size()))) : List.of();
    }

    private static boolean naturalLeaves(BlockState s) {
        if (!s.is(BlockTags.LEAVES)) return false;
        return !s.hasProperty(LeavesBlock.PERSISTENT) || !s.getValue(LeavesBlock.PERSISTENT);
    }
}
