package dev.codexforknowledge.item;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.knowledge.TaughtBy;
import dev.codexforknowledge.knowledge.Tier;
import dev.codexforknowledge.registry.ModDataComponents;
import dev.codexforknowledge.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The Chip (Milestone 16, end of Chapter One). A blank Chip is crafted, then every Chapter One guide book is right-clicked
 * onto it: the Codex Guide, the Quest Book and each mod guide that teaches Common or Uncommon knowledge (an entry's
 * {@code taught_by}, vanilla items excluded). The Chip keeps them (they can still be read from it), takes over the guide's gems, and once it holds
 * them all, Chapter One is complete and its modules wake up.
 */
public final class Chip {
    public static final ResourceLocation COMPLETE_ADVANCEMENT = CodexForKnowledge.id("chapter_one/chip");
    private static final ResourceLocation QUEST_BOOK = ResourceLocation.fromNamespaceAndPath("ftbquests", "book");
    private static final ResourceLocation PATCHOULI_BOOK = ResourceLocation.fromNamespaceAndPath("patchouli", "book");

    private Chip() {}

    // ---- what the Chip needs ----

    /** The books a complete Chip holds, in display order: the Codex Guide, the Quest Book, then mod guides by id. */
    public static List<TaughtBy> required(RegistryAccess access) {
        Set<TaughtBy> out = new LinkedHashSet<>();
        out.add(new TaughtBy(BuiltInRegistries.ITEM.getKey(ModItems.CODEX_GUIDE.get()), Optional.empty()));
        if (BuiltInRegistries.ITEM.containsKey(QUEST_BOOK)) out.add(new TaughtBy(QUEST_BOOK, Optional.empty()));
        List<TaughtBy> guides = new ArrayList<>();
        KnowledgeEntries.all(access).values().forEach(e -> {
            if (e.tier().ordinal() > Tier.UNCOMMON.ordinal()) return;
            for (TaughtBy t : e.taughtBy()) {
                // vanilla items (the knowledge book of the scribing example) are not guide books a player can collect
                if (!t.item().getNamespace().equals("minecraft") && BuiltInRegistries.ITEM.containsKey(t.item())) guides.add(t);
            }
        });
        guides.sort(Comparator.comparing((TaughtBy t) -> t.item().toString()).thenComparing(t -> t.patchouliBook().map(Object::toString).orElse("")));
        out.addAll(guides);
        return List.copyOf(out);
    }

    /** An item stack that shows a required book (Patchouli books get their book id). */
    @SuppressWarnings("unchecked")
    public static ItemStack display(TaughtBy book) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(book.item()));
        book.patchouliBook().ifPresent(id -> {
            var type = (DataComponentType<ResourceLocation>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(PATCHOULI_BOOK);
            if (type != null) stack.set(type, id);
        });
        return stack;
    }

    // ---- what the Chip holds ----

    public static List<ItemStack> books(ItemStack chip) {
        List<ItemStack> out = new ArrayList<>();
        chip.getOrDefault(ModDataComponents.CHIP_BOOKS.get(), ItemContainerContents.EMPTY).stream()
                .filter(s -> !s.isEmpty()).forEach(s -> out.add(s.copy()));
        return out;
    }

    /** The stored stacks without copying (read only). */
    private static java.util.stream.Stream<ItemStack> view(ItemStack chip) {
        return chip.getOrDefault(ModDataComponents.CHIP_BOOKS.get(), ItemContainerContents.EMPTY).nonEmptyStream();
    }

    public static Optional<ItemStack> stored(ItemStack chip, TaughtBy book) {
        return view(chip).filter(book::matches).findFirst().map(ItemStack::copy);
    }

    public static boolean holds(ItemStack chip, TaughtBy book) {
        return stored(chip, book).isPresent();
    }

    /** Holds the Codex Guide, so its gems live on the Chip. */
    public static boolean hasGuide(ItemStack chip) {
        return view(chip).anyMatch(s -> s.is(ModItems.CODEX_GUIDE.get()));
    }

    public static int held(ItemStack chip, List<TaughtBy> required) {
        List<ItemStack> books = view(chip).toList();
        return (int) required.stream().filter(b -> books.stream().anyMatch(b::matches)).count();
    }

    public static boolean complete(ItemStack chip, RegistryAccess access) {
        List<TaughtBy> required = required(access);
        return held(chip, required) == required.size();
    }

    public static List<ChipModule> modules(ItemStack chip) {
        List<ChipModule> out = new ArrayList<>();
        for (String id : chip.getOrDefault(ModDataComponents.CHIP_MODULES.get(), List.<String>of())) {
            ChipModule m = ChipModule.byId(id);
            if (m != null && !out.contains(m)) out.add(m);
        }
        return out;
    }

    /** The player's active Chip: the first one found that holds the Codex Guide. */
    public static Optional<ItemStack> of(Player player) {
        return Sockets.guide(player).filter(s -> s.is(ModItems.CHIP.get()));
    }

    /** A module that works: installed in the player's active Chip, which is complete. */
    public static boolean hasModule(Player player, ChipModule module) {
        return of(player).filter(c -> modules(c).contains(module) && complete(c, player.level().registryAccess())).isPresent();
    }

    /** Extra gem sockets from modules (only on a complete Chip). */
    public static int extraSockets(ItemStack chip, RegistryAccess access) {
        if (!chip.is(ModItems.CHIP.get()) || !complete(chip, access)) return 0;
        List<ChipModule> m = modules(chip);
        return (m.contains(ChipModule.ANDESITE) ? 1 : 0) + (m.contains(ChipModule.BRASS) ? 1 : 0) + (m.contains(ChipModule.INDUSTRY) ? 1 : 0);
    }

    // ---- putting things in ----

    public enum InsertResult { BOOK, MODULE, DUPLICATE, NOT_ACCEPTED }

    /** Whether the Chip would take this stack (a missing required book or a new module). */
    public static boolean accepts(ItemStack chip, ItemStack other, RegistryAccess access) {
        if (other.isEmpty()) return false;
        if (other.getItem() instanceof ChipModuleItem m) return !modules(chip).contains(m.module());
        return required(access).stream().anyMatch(b -> b.matches(other) && !holds(chip, b));
    }

    /**
     * Moves one book or module from {@code other} into the Chip. A Codex Guide brings its gems along. On the server, the
     * book's knowledge is taught (as if it was read) and completing the Chip ends Chapter One.
     */
    public static InsertResult insert(Player player, ItemStack chip, ItemStack other) {
        if (other.isEmpty()) return InsertResult.NOT_ACCEPTED;
        RegistryAccess access = player.level().registryAccess();
        if (other.getItem() instanceof ChipModuleItem m) {
            List<ChipModule> mods = new ArrayList<>(modules(chip));
            if (mods.contains(m.module())) return InsertResult.DUPLICATE;
            mods.add(m.module());
            chip.set(ModDataComponents.CHIP_MODULES.get(), mods.stream().map(ChipModule::id).toList());
            other.shrink(1);
            return InsertResult.MODULE;
        }
        List<TaughtBy> required = required(access);
        TaughtBy book = required.stream().filter(b -> b.matches(other)).findFirst().orElse(null);
        if (book == null) return InsertResult.NOT_ACCEPTED;
        if (holds(chip, book)) return InsertResult.DUPLICATE;
        boolean wasComplete = held(chip, required) == required.size();

        ItemStack copy = other.copyWithCount(1);
        if (copy.is(ModItems.CODEX_GUIDE.get())) {
            Set<Gem> gems = new LinkedHashSet<>(Sockets.gems(chip));
            gems.addAll(Sockets.gems(copy));
            Sockets.set(chip, List.copyOf(gems));
            copy.remove(ModDataComponents.SOCKETS.get());
        }
        List<ItemStack> books = books(chip);
        books.add(copy);
        chip.set(ModDataComponents.CHIP_BOOKS.get(), ItemContainerContents.fromItems(books));
        other.shrink(1);

        if (player instanceof ServerPlayer sp) {
            var taught = KnowledgeEntries.taughtBy(access, copy);
            if (!taught.isEmpty()) Knowledge.teach(sp, taught);
            if (!wasComplete && held(chip, required) == required.size()) onComplete(sp);
            else sp.displayClientMessage(Component.translatable("codexforknowledge.chip.absorbed", copy.getHoverName(),
                    held(chip, required), required.size()).withStyle(ChatFormatting.AQUA), true);
        }
        return InsertResult.BOOK;
    }

    /** Chapter One is complete: title, sound and the hidden advancement the quest book checks. */
    static void onComplete(ServerPlayer player) {
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("codexforknowledge.chip.complete.title").withStyle(ChatFormatting.GOLD)));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("codexforknowledge.chip.complete.subtitle")));
        player.sendSystemMessage(Component.translatable("codexforknowledge.chip.complete.chat").withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1f);
        award(player);
    }

    /** Grants the hidden "Chapter One: the Chip" advancement (quests use it as their task). */
    public static void award(ServerPlayer player) {
        var holder = player.server.getAdvancements().get(COMPLETE_ADVANCEMENT);
        if (holder == null) return;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(holder, criterion);
    }

    // ---- reading a stored book ----

    /**
     * Uses the stored book at {@code index} as if it were in the main hand, so it opens exactly as the real book does.
     * Called on both sides (the client opens client-side screens, the server opens server-driven ones such as Patchouli).
     */
    public static void read(Player player, ItemStack chip, int index) {
        List<ItemStack> books = books(chip);
        if (index < 0 || index >= books.size()) return;
        ItemStack book = books.get(index);
        if (book.is(ModItems.CODEX_GUIDE.get())) Sockets.set(book, Sockets.gems(chip)); // the guide's tooltip shows the gems
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        try {
            book.use(player.level(), player, InteractionHand.MAIN_HAND);
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
        }
    }

    /** The Chip in the player's hands or inventory (first found), whether or not it holds the guide. */
    public static Optional<ItemStack> find(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.CHIP.get())) return Optional.of(s);
        }
        return Optional.empty();
    }
}
