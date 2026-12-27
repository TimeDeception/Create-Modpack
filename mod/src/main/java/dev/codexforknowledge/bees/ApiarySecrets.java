package dev.codexforknowledge.bees;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.codexforknowledge.CodexForKnowledge;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The hidden Productive Bees advancements that vanilla triggers can't see: combining two genes (Gene Splicer), reaching
 * a pure gene (Pure Strain), putting genes on a honey treat (A Treat with a Twist) and feeding one to a bee (Playing
 * God). Productive Bees is read by registry ids and its components' codecs only, so nothing here needs its classes.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class ApiarySecrets {
    public static final ResourceLocation GENE = ResourceLocation.fromNamespaceAndPath("productivebees", "gene");
    public static final ResourceLocation HONEY_TREAT = ResourceLocation.fromNamespaceAndPath("productivebees", "honey_treat");
    static final ResourceLocation GENE_GROUP = ResourceLocation.fromNamespaceAndPath("productivebees", "gene_group");
    static final ResourceLocation GENE_GROUP_LIST = ResourceLocation.fromNamespaceAndPath("productivebees", "gene_group_list");

    public static final ResourceLocation GENE_SPLICER = CodexForKnowledge.id("apiary/secret/gene_splicer");
    public static final ResourceLocation PURE_STRAIN = CodexForKnowledge.id("apiary/secret/pure_strain");
    public static final ResourceLocation DESIGNER_TREAT = CodexForKnowledge.id("apiary/secret/designer_treat");
    public static final ResourceLocation PLAYING_GOD = CodexForKnowledge.id("apiary/secret/playing_god");

    /** A gene at this purity (Productive Bees' maximum) is pure. */
    public static final int PURE = 100;

    private ApiarySecrets() {}

    @SubscribeEvent
    static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack out = event.getCrafting();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(out.getItem());
        RegistryAccess access = player.registryAccess();
        if (id.equals(GENE) && count(event.getInventory(), GENE) >= 2) {
            award(player, GENE_SPLICER);
            if (purity(component(out, GENE_GROUP, access)) >= PURE) award(player, PURE_STRAIN);
        } else if (id.equals(HONEY_TREAT) && hasGenes(component(out, GENE_GROUP_LIST, access))) {
            award(player, DESIGNER_TREAT);
        }
    }

    /** Feeding a gene treat to a bee (any bee: vanilla or Productive Bees). Fires before the treat is used up. */
    @SubscribeEvent
    static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack held = event.getItemStack();
        if (!BuiltInRegistries.ITEM.getKey(held.getItem()).equals(HONEY_TREAT)) return;
        if (!(event.getTarget() instanceof net.minecraft.world.entity.animal.Bee)) return;
        if (hasGenes(component(held, GENE_GROUP_LIST, player.registryAccess()))) award(player, PLAYING_GOD);
    }

    static int count(Container grid, ResourceLocation item) {
        int n = 0;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            if (!grid.getItem(i).isEmpty() && BuiltInRegistries.ITEM.getKey(grid.getItem(i).getItem()).equals(item)) n++;
        }
        return n;
    }

    /** A component of another mod, encoded as JSON (empty when the mod, the component or its codec is missing). */
    @SuppressWarnings("unchecked")
    public static Optional<JsonElement> component(ItemStack stack, ResourceLocation type, RegistryAccess access) {
        var t = BuiltInRegistries.DATA_COMPONENT_TYPE.get(type);
        if (t == null || t.codec() == null) return Optional.empty();
        Object value = stack.get(t);
        if (value == null) return Optional.empty();
        try {
            return ((Codec<Object>) t.codec()).encodeStart(RegistryOps.create(JsonOps.INSTANCE, access), value).result();
        } catch (RuntimeException e) {
            return Optional.empty(); // Productive Bees changed its format: no secret, no crash
        }
    }

    /** The gene's purity, or -1. */
    public static int purity(Optional<JsonElement> gene) {
        return gene.filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject)
                .filter(o -> o.has("purity") && o.get("purity").isJsonPrimitive())
                .map(o -> o.get("purity").getAsInt()).orElse(-1);
    }

    /** Whether a honey treat's gene list holds at least one gene. */
    public static boolean hasGenes(Optional<JsonElement> list) {
        return list.map(e -> e.isJsonArray() ? !e.getAsJsonArray().isEmpty() : !e.isJsonNull()).orElse(false);
    }

    /** Completes a hidden advancement (all its criteria). Returns true when this newly completed it. */
    public static boolean award(ServerPlayer player, ResourceLocation id) {
        var holder = player.server.getAdvancements().get(id);
        if (holder == null) return false;
        var progress = player.getAdvancements().getOrStartProgress(holder);
        if (progress.isDone()) return false;
        for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(holder, criterion);
        return true;
    }
}
