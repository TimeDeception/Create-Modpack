package dev.codexforknowledge.knowledge;

import dev.codexforknowledge.registry.ModAttachments;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The one place that reads and changes a player's knowledge. Changes happen on the server only; the client copy
 * arrives through attachment sync. Later milestones hook in here: AStages stage grants (M4), mastery (M6).
 */
public final class Knowledge {
    /** Called on the server after a player's knowledge changes: (player, entry id, learned?). */
    public interface ChangeListener {
        void onChange(ServerPlayer player, ResourceLocation id, boolean learned);
    }

    private static final List<ChangeListener> LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private Knowledge() {}

    public static void addListener(ChangeListener listener) {
        LISTENERS.add(listener);
    }

    public static PlayerKnowledge of(Player player) {
        return player.getData(ModAttachments.KNOWLEDGE);
    }

    public static boolean has(Player player, ResourceLocation id) {
        return of(player).has(id);
    }

    /** @return true if the player did not know it before */
    public static boolean learn(ServerPlayer player, ResourceLocation id) {
        var before = of(player);
        var after = before.with(id);
        if (after == before) return false;
        player.setData(ModAttachments.KNOWLEDGE, after);
        LISTENERS.forEach(l -> l.onChange(player, id, true));
        return true;
    }

    /**
     * Teach several entries at once (a Codex book or a guide). Entries are learned in dependency order, so a book
     * can contain both an entry and its prerequisite. Unknown ids and entries with missing prerequisites are skipped
     * and reported. Common-tier entries are known by everyone anyway, but are still recorded (mastery counts them).
     */
    public static TeachResult teach(ServerPlayer player, List<ResourceLocation> ids) {
        var registries = player.registryAccess();
        List<ResourceLocation> learned = new ArrayList<>(), already = new ArrayList<>(), unknown = new ArrayList<>();
        Map<ResourceLocation, KnowledgeEntry> pending = new LinkedHashMap<>();
        for (ResourceLocation id : ids) {
            if (has(player, id)) { already.add(id); continue; }
            KnowledgeEntries.get(registries, id).ifPresentOrElse(e -> pending.put(id, e), () -> unknown.add(id));
        }
        boolean progress = true;
        while (progress && !pending.isEmpty()) {
            progress = false;
            for (var it = pending.entrySet().iterator(); it.hasNext(); ) {
                var e = it.next();
                if (e.getValue().requires().stream().allMatch(req -> has(player, req))) {
                    learn(player, e.getKey());
                    learned.add(e.getKey());
                    it.remove();
                    progress = true;
                }
            }
        }
        Map<ResourceLocation, List<ResourceLocation>> blocked = new LinkedHashMap<>();
        pending.forEach((id, e) -> blocked.put(id, e.requires().stream().filter(r -> !has(player, r)).toList()));
        return new TeachResult(learned, already, blocked, unknown);
    }

    /** @return true if the player knew it before */
    public static boolean forget(ServerPlayer player, ResourceLocation id) {
        var before = of(player);
        var after = before.without(id);
        if (after == before) return false;
        player.setData(ModAttachments.KNOWLEDGE, after);
        LISTENERS.forEach(l -> l.onChange(player, id, false));
        return true;
    }
}
