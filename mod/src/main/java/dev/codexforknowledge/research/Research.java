package dev.codexforknowledge.research;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.item.CodexItem;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntry;
import dev.codexforknowledge.knowledge.LockRules;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModItems;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * The Research Table's rules. A locked entry's research pool is the items of the mods it gates plus its machines
 * ({@link LockRules#researchPools}). Studying an item destroys it and:
 * <ul>
 *   <li>opens that one item (and its own recipes) for the player, when it is a gated item (machines wait for the entry);</li>
 *   <li>counts toward the entry: Uncommon needs 3 different items, Rare 5, Epic 8 (never more than the pool holds);</li>
 *   <li>hints at more items: locked items made from it first, then others of the same entry.</li>
 * </ul>
 * A finished study teaches the entry, exactly as reading its Codex does (prerequisites first), and lets the table print
 * that Codex.
 */
public final class Research {
    public static final int HINTS_PER_STUDY = 2;

    /** Why an item can or can't be studied. */
    public enum Verdict { OK, FAMILIAR, KNOWN, STUDIED, CHAPTER }

    public record Check(Verdict verdict, Optional<ResourceLocation> entry) {}

    /** What one study did. {@code missing}: prerequisites the entry still waits for (research complete, not learned). */
    public record Result(ResourceLocation entry, int progress, int required, List<ResourceLocation> hints, boolean learned,
                         List<ResourceLocation> missing, boolean firstOnServer) {}

    /** Told about every study, on the server (AStages splits the item off its mod's gate). */
    public interface StudyListener {
        void onStudied(ServerPlayer player, ResourceLocation item, boolean firstOnServer);
    }

    private static final List<StudyListener> LISTENERS = new CopyOnWriteArrayList<>();

    private Research() {}

    /** Hooks research into knowledge changes: learning a prerequisite finishes research that waited for it. */
    public static void init() {
        Knowledge.addListener((player, id, learned) -> {
            if (learned) finishWaiting(player);
        });
    }

    public static void addListener(StudyListener l) {
        LISTENERS.add(l);
    }

    public static net.minecraft.network.chat.Component itemName(ResourceLocation item) {
        return new ItemStack(BuiltInRegistries.ITEM.get(item)).getHoverName();
    }

    public static PlayerResearch of(Player player) {
        return player.getData(ModAttachments.RESEARCH);
    }

    // ---- rules (pure) -------------------------------------------------------------------------------------------------

    public static int required(Tier tier, int poolSize) {
        int n = switch (tier) {
            case COMMON -> 0;
            case UNCOMMON -> 3;
            case RARE -> 5;
            case EPIC -> 8;
            case MYTHIC -> 10;
            case SUDO -> 12;
        };
        return Math.min(n, poolSize);
    }

    public static int required(LockRules.World world, ResourceLocation entryId) {
        KnowledgeEntry entry = world.entries().get(entryId);
        return entry == null ? 0 : required(entry.tier(), world.researchPools().getOrDefault(entryId, List.of()).size());
    }

    public static List<Item> pool(LockRules.World world, ResourceLocation entryId) {
        return world.researchPools().getOrDefault(entryId, List.of());
    }

    /** How many items of the entry's pool the player studied. */
    public static int progress(LockRules.World world, ResourceLocation entryId, Set<ResourceLocation> studied) {
        int n = 0;
        for (Item item : pool(world, entryId)) {
            if (studied.contains(BuiltInRegistries.ITEM.getKey(item))) n++;
        }
        return n;
    }

    public static boolean complete(LockRules.World world, ResourceLocation entryId, Set<ResourceLocation> studied) {
        int req = required(world, entryId);
        return req > 0 && progress(world, entryId, studied) >= req;
    }

    public static Check check(LockRules.World world, LockRules.Player player, Item item) {
        Optional<ResourceLocation> entry = world.researchEntry(item);
        if (entry.isEmpty()) return new Check(Verdict.FAMILIAR, entry);
        if (player.known().contains(entry.get())) return new Check(Verdict.KNOWN, entry);
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (player.studied().contains(id)) return new Check(Verdict.STUDIED, entry);
        if (LockRules.chapterLock(id.getNamespace(), world, player).isPresent()) return new Check(Verdict.CHAPTER, entry);
        return new Check(Verdict.OK, entry);
    }

    /**
     * New hints after studying {@code studied}: locked, unstudied items whose recipes use it (other entries too, which
     * is how one add-on leads to the next), then other items of the same entry.
     */
    public static List<ResourceLocation> hints(LockRules.World world, LockRules.Player player, PlayerResearch research,
                                               ResourceLocation entryId, Item studied, Collection<RecipeHolder<?>> recipes,
                                               HolderLookup.Provider registries, RandomSource random) {
        ResourceLocation studiedId = BuiltInRegistries.ITEM.getKey(studied);
        LinkedHashSet<ResourceLocation> out = new LinkedHashSet<>();
        ItemStack probe = new ItemStack(studied);
        List<ResourceLocation> madeFrom = new ArrayList<>();
        for (RecipeHolder<?> r : recipes) {
            ItemStack result;
            try {
                result = r.value().getResultItem(registries);
            } catch (RuntimeException special) {
                continue;
            }
            if (result.isEmpty() || result.is(studied)) continue;
            boolean uses = false;
            for (Ingredient ing : r.value().getIngredients()) {
                if (!ing.isEmpty() && ing.test(probe)) { uses = true; break; }
            }
            if (!uses) continue;
            ResourceLocation rid = BuiltInRegistries.ITEM.getKey(result.getItem());
            if (hintable(world, player, research, rid, studiedId)) madeFrom.add(rid);
        }
        madeFrom.stream().distinct().sorted(java.util.Comparator.comparing(ResourceLocation::toString)).limit(1).forEach(out::add);
        List<Item> same = new ArrayList<>(pool(world, entryId));
        java.util.Collections.shuffle(same, new java.util.Random(random.nextLong()));
        for (Item i : same) {
            if (out.size() >= HINTS_PER_STUDY) break;
            ResourceLocation iid = BuiltInRegistries.ITEM.getKey(i);
            if (hintable(world, player, research, iid, studiedId)) out.add(iid);
        }
        return List.copyOf(out);
    }

    private static boolean hintable(LockRules.World world, LockRules.Player player, PlayerResearch research,
                                    ResourceLocation item, ResourceLocation studied) {
        if (item.equals(studied) || research.studied(item) || research.hints().contains(item)) return false;
        Item it = BuiltInRegistries.ITEM.get(item);
        Optional<ResourceLocation> entry = world.researchEntry(it);
        return entry.isPresent() && !player.known().contains(entry.get())
                && LockRules.chapterLock(item.getNamespace(), world, player).isEmpty();
    }

    // ---- server actions -----------------------------------------------------------------------------------------------

    /** Studies one item for the player (the caller has destroyed it). Returns empty when it can't be studied. */
    public static Optional<Result> study(ServerPlayer player, Item item) {
        var server = player.server;
        LockRules.World world = ServerLocks.world(server);
        LockRules.Player lp = ServerLocks.player(player);
        Check check = check(world, lp, item);
        if (check.verdict() != Verdict.OK) return Optional.empty();
        ResourceLocation entryId = check.entry().orElseThrow();
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        PlayerResearch before = of(player);
        List<ResourceLocation> hints = hints(world, lp, before, entryId, item, server.getRecipeManager().getRecipes(),
                player.registryAccess(), player.getRandom());
        PlayerResearch after = before.withStudied(itemId, hints);
        player.setData(ModAttachments.RESEARCH, after);
        boolean first = StudiedItems.get(server).add(itemId);
        LISTENERS.forEach(l -> l.onStudied(player, itemId, first));

        int progress = progress(world, entryId, after.studied());
        int required = required(world, entryId);
        boolean learned = false;
        List<ResourceLocation> missing = List.of();
        if (progress >= required) {
            var taught = Knowledge.teach(player, List.of(entryId));
            learned = taught.learned().contains(entryId);
            missing = taught.blocked().getOrDefault(entryId, List.of());
        }
        return Optional.of(new Result(entryId, progress, required, hints, learned, missing, first));
    }

    /** After any entry is learned: finish research that only waited for prerequisites. */
    public static void finishWaiting(ServerPlayer player) {
        LockRules.World world = ServerLocks.world(player.server);
        var studied = of(player).studied();
        if (studied.isEmpty()) return;
        for (ResourceLocation entryId : world.researchPools().keySet()) {
            if (Knowledge.has(player, entryId) || !complete(world, entryId, studied)) continue;
            KnowledgeEntry e = world.entries().get(entryId);
            if (e.requires().stream().allMatch(r -> Knowledge.has(player, r))) {
                Knowledge.learn(player, entryId);
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("codexforknowledge.research.finished",
                        e.displayName(entryId)).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
            }
        }
    }

    public enum Print { OK, NOT_RESEARCHED, NO_BOOK, NO_INK }

    /** Prints the Codex of an entry the player finished researching: one book and one ink sac. */
    public static Print print(ServerPlayer player, ResourceLocation entryId) {
        LockRules.World world = ServerLocks.world(player.server);
        if (!complete(world, entryId, of(player).studied())) return Print.NOT_RESEARCHED;
        var inv = player.getInventory();
        boolean free = player.isCreative();
        int book = free ? 0 : slotOf(player, Items.BOOK);
        if (book < 0) return Print.NO_BOOK;
        int ink = free ? 0 : slotOf(player, Items.INK_SAC);
        if (ink < 0) return Print.NO_INK;
        if (!free) {
            inv.getItem(book).shrink(1);
            inv.getItem(ink).shrink(1);
        }
        ItemStack codex = CodexItem.withContents(ModItems.CODEX.get(), List.of(entryId));
        if (!inv.add(codex)) player.drop(codex, false);
        CodexForKnowledge.LOGGER.debug("{} printed {}", player.getGameProfile().getName(), entryId);
        return Print.OK;
    }

    private static int slotOf(ServerPlayer player, Item item) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) return i;
        }
        return -1;
    }
}
