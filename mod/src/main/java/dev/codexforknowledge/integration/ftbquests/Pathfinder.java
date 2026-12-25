package dev.codexforknowledge.integration.ftbquests;

import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.task.BiomeTask;
import dev.ftb.mods.ftbquests.quest.task.StructureTask;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.codexforknowledge.item.Gem;
import dev.codexforknowledge.item.Sockets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;

/**
 * Pathfinder gem: finds the nearest target of the player's first pinned quest with an unfinished structure or biome
 * task, and tells them where it is, with a click-to-copy Xaero's waypoint line. One search per 30 seconds per player.
 */
public final class Pathfinder {
    private static final long COOLDOWN_TICKS = 600;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private Pathfinder() {}

    record Target(Component what, BlockPos pos) {}

    public static void locate(ServerPlayer player) {
        if (!Sockets.has(player, Gem.PATHFINDER)) return;
        long now = player.level().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            player.displayClientMessage(Component.translatable("codexforknowledge.gem.pathfinder.cooldown", (COOLDOWN_TICKS - (now - last)) / 20)
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        LAST.put(player.getUUID(), now);
        var file = ServerQuestFile.INSTANCE;
        if (file == null) return;
        var data = file.getOrCreateTeamData(player);
        var pinned = data.getPinnedQuestIds(player);
        if (pinned.isEmpty()) {
            player.sendSystemMessage(Component.translatable("codexforknowledge.gem.pathfinder.no_pin").withStyle(ChatFormatting.YELLOW));
            return;
        }
        for (long id : pinned) {
            var quest = file.getQuest(id);
            if (quest == null) continue;
            for (Task task : quest.getTasksAsList()) {
                if (data.isCompleted(task)) continue;
                Optional<Target> t = target(player, task);
                if (t.isPresent()) {
                    report(player, quest.getTitle(), t.get());
                    return;
                }
            }
        }
        player.sendSystemMessage(Component.translatable("codexforknowledge.gem.pathfinder.nothing").withStyle(ChatFormatting.YELLOW));
    }

    private static Optional<Target> target(ServerPlayer player, Task task) {
        if (!(task instanceof StructureTask) && !(task instanceof BiomeTask)) return Optional.empty();
        ServerLevel level = player.serverLevel();
        CompoundTag tag = new CompoundTag();
        task.writeData(tag, level.registryAccess());
        if (task instanceof StructureTask) {
            String s = tag.getString("structure");
            if (s.isEmpty()) return Optional.empty();
            var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            Optional<HolderSet<net.minecraft.world.level.levelgen.structure.Structure>> set;
            if (s.startsWith("#")) {
                set = registry.getTag(TagKey.create(Registries.STRUCTURE, ResourceLocation.parse(s.substring(1)))).map(h -> h);
            } else {
                set = registry.getHolder(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(s))).map(HolderSet::direct);
            }
            if (set.isEmpty()) return Optional.empty();
            var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, set.get(), player.blockPosition(), 100, false);
            return found == null ? Optional.empty() : Optional.of(new Target(task.getTitle(), found.getFirst()));
        }
        String b = tag.getString("biome");
        if (b.isEmpty()) return Optional.empty();
        var found = b.startsWith("#")
                ? level.findClosestBiome3d(h -> h.is(TagKey.create(Registries.BIOME, ResourceLocation.parse(b.substring(1)))), player.blockPosition(), 6400, 32, 64)
                : level.findClosestBiome3d(h -> h.is(ResourceLocation.parse(b)), player.blockPosition(), 6400, 32, 64);
        return found == null ? Optional.empty() : Optional.of(new Target(task.getTitle(), found.getFirst()));
    }

    private static void report(ServerPlayer player, Component quest, Target t) {
        BlockPos p = t.pos();
        int dist = (int) Math.sqrt(player.blockPosition().distSqr(new BlockPos(p.getX(), player.getBlockY(), p.getZ())));
        String name = t.what().getString().replace(':', ' ');
        String dim = player.level().dimension().location().getPath().replace('/', '_');
        String waypoint = "xaero-waypoint:" + name + ":" + (name.isEmpty() ? "P" : name.substring(0, 1).toUpperCase()) + ":"
                + p.getX() + ":~:" + p.getZ() + ":10:false:0:Internal-" + dim + "-waypoints";
        Component copy = Component.translatable("codexforknowledge.gem.pathfinder.copy").withStyle(s -> s
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, waypoint))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(waypoint))));
        player.sendSystemMessage(Component.translatable("codexforknowledge.gem.pathfinder.found", t.what(), quest,
                p.getX(), p.getZ(), dist).withStyle(ChatFormatting.GREEN).append(" ").append(copy));
    }
}
