package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModAttachments;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The shared passive tree (Milestone 15, Path of Exile style). Every placed node ({@link SkillNode#placed()}) sits on one
 * web; its edges are the union of every node's {@code links}, both ways. A node can be bought when it is a start node
 * or linked to a node you own, and its skill level and {@code requires} still apply.
 * <p>
 * The tree is data, so packs can add, split, move or remove nodes. When it changes, {@link #prune} refunds what no
 * longer fits: nodes that no longer exist, and owned nodes that are no longer connected to a start node.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class PassiveTree {
    private PassiveTree() {}

    /** Undirected edges between placed nodes. Links to unknown or unplaced nodes are ignored. */
    public static Map<ResourceLocation, Set<ResourceLocation>> edges(Registry<SkillNode> registry) {
        Map<ResourceLocation, Set<ResourceLocation>> out = new HashMap<>();
        registry.entrySet().forEach(e -> {
            if (!e.getValue().placed()) return;
            ResourceLocation a = e.getKey().location();
            out.computeIfAbsent(a, k -> new LinkedHashSet<>());
            for (ResourceLocation b : e.getValue().links()) {
                SkillNode other = registry.get(b);
                if (other == null || !other.placed() || b.equals(a)) continue;
                out.get(a).add(b);
                out.computeIfAbsent(b, k -> new LinkedHashSet<>()).add(a);
            }
        });
        return out;
    }

    /** Whether the node's position on the tree allows buying it (always true for unplaced nodes and owned nodes). */
    public static boolean connected(PlayerSkills s, Registry<SkillNode> registry, ResourceLocation id, SkillNode node) {
        if (!node.placed() || node.start() || s.rank(id) > 0) return true;
        for (ResourceLocation n : edges(registry).getOrDefault(id, Set.of())) if (s.rank(n) > 0) return true;
        return false;
    }

    /** Owned placed nodes reachable from an owned start node through owned nodes. */
    static Set<ResourceLocation> reachable(PlayerSkills s, Registry<SkillNode> registry) {
        var edges = edges(registry);
        Set<ResourceLocation> seen = new HashSet<>();
        ArrayDeque<ResourceLocation> queue = new ArrayDeque<>();
        for (ResourceLocation id : s.nodes().keySet()) {
            SkillNode n = registry.get(id);
            if (n != null && n.placed() && n.start()) {
                seen.add(id);
                queue.add(id);
            }
        }
        while (!queue.isEmpty()) {
            for (ResourceLocation next : edges.getOrDefault(queue.poll(), Set.of())) {
                if (s.rank(next) > 0 && seen.add(next)) queue.add(next);
            }
        }
        return seen;
    }

    /**
     * Refunds nodes that no longer fit the tree: removed nodes (1 point per rank, their cost is gone with them), and
     * placed nodes cut off from every start node or missing a {@code requires}. Returns the points refunded.
     */
    public static int prune(ServerPlayer player) {
        var registry = Skills.nodes(player.registryAccess()).orElse(null);
        if (registry == null) return 0;
        PlayerSkills s = Skills.of(player);
        ClassData classes = Classes.of(player);
        int refund = 0;
        boolean changed = true;
        while (changed) {
            changed = false;
            Set<ResourceLocation> reach = reachable(s, registry);
            for (var e : Map.copyOf(s.nodes()).entrySet()) {
                ResourceLocation id = e.getKey();
                SkillNode n = registry.get(id);
                boolean keep;
                int cost;
                if (n == null) {
                    keep = false;
                    cost = 1;
                } else {
                    PlayerSkills now = s;
                    keep = (!n.placed() || reach.contains(id)) && n.requires().stream().allMatch(r -> now.rank(r) > 0 || registry.get(r) == null);
                    cost = Classes.effectiveCost(player, classes, n);
                }
                if (keep) continue;
                refund += cost * e.getValue();
                s = s.withRank(id, 0);
                changed = true;
            }
        }
        if (refund > 0) {
            player.setData(ModAttachments.SKILLS, s);
            Skills.addPoints(player, refund);
            player.sendSystemMessage(Component.translatable("codexforknowledge.tree.refund", refund).withStyle(ChatFormatting.YELLOW));
            SkillEffects.apply(player);
        }
        return refund;
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) prune(p);
    }

    @SubscribeEvent
    static void onDataReload(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) prune(event.getPlayer());
        else event.getPlayerList().getPlayers().forEach(PassiveTree::prune);
    }
}
