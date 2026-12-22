package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Knowledge;
import dev.codexforknowledge.knowledge.KnowledgeEntries;
import dev.codexforknowledge.registry.ModAttachments;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Where activity XP comes from (blueprint 1b: activity-based, decided 2026-12-21). World-tier scaling is Milestone 8.
 * <ul>
 *   <li>Combat: killing mobs (half the victim's max health; 1 for passive mobs).</li>
 *   <li>Death affinity: +2 per hostile kill, +25 per death of your own.</li>
 *   <li>Mining: ores (6), other pickaxe blocks (1).</li>
 *   <li>Smithing: crafting tools, weapons, armour (10); smelting ingots (1 each); anvil repairs (5).</li>
 *   <li>Engineering: placing (1) and crafting (2) Create-family blocks and items.</li>
 *   <li>Farming &amp; Cooking: mature crops (2), breeding (5), eating (2 + nutrition), smelting food (1 each).</li>
 *   <li>Exploration: each new biome (40), travelling (1 per 24 blocks).</li>
 *   <li>Scholarship: learning knowledge, by tier (Common 5 ... Sudo 800).</li>
 * </ul>
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class SkillXpSources {
    public static final int DEATH_XP = 25, HOSTILE_KILL_DEATH_XP = 2, NEW_BIOME_XP = 40;
    private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> TRAVELLED = new ConcurrentHashMap<>();

    private SkillXpSources() {}

    /** Called once from the mod constructor: knowledge isn't an event. */
    public static void init() {
        Knowledge.addListener((player, id, learned) -> {
            if (!learned) return;
            Classes.tryTierUp(player); // a Class Codex may complete a tier-up
            KnowledgeEntries.get(player.registryAccess(), id).ifPresent(entry -> Skills.addXp(player, Skill.SCHOLARSHIP,
                    switch (entry.tier()) {
                        case COMMON -> 5;
                        case UNCOMMON -> 40;
                        case RARE -> 100;
                        case EPIC -> 200;
                        case MYTHIC -> 400;
                        case SUDO -> 800;
                    }));
        });
    }

    /** Create-family content: the Engineering skill. */
    public static boolean isEngineering(ResourceLocation id) {
        String ns = id.getNamespace();
        return ns.startsWith("create") || Set.of("aeronautics", "offroad", "simulated", "sliceanddice").contains(ns);
    }

    public static boolean isSmithed(ItemStack stack) {
        return stack.getItem() instanceof TieredItem || stack.getItem() instanceof ArmorItem
                || stack.has(DataComponents.TOOL) || stack.is(ItemTags.SWORDS) || stack.is(Tags.Items.TOOLS);
    }

    // --- Combat and Death affinity -----------------------------------------------------------------------------

    @SubscribeEvent
    static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer dead) onPlayerDied(dead);
        if (event.getSource().getEntity() instanceof ServerPlayer killer && killer != victim) onKill(killer, victim);
    }

    public static void onPlayerDied(ServerPlayer player) {
        Skills.addXp(player, Skill.DEATH, DEATH_XP);
    }

    public static void onKill(ServerPlayer killer, LivingEntity victim) {
        if (victim instanceof Enemy) {
            Skills.addXp(killer, Skill.COMBAT, Math.max(1, victim.getMaxHealth() / 2));
            Skills.addXp(killer, Skill.DEATH, HOSTILE_KILL_DEATH_XP);
        } else {
            Skills.addXp(killer, Skill.COMBAT, 1);
        }
    }

    // --- Mining, Farming (crops), Engineering (placing) ----------------------------------------------------------

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.isCreative()) return;
        var state = event.getState();
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            Skills.addXp(p, Skill.FARMING, 2);
        } else if (state.is(Tags.Blocks.ORES)) {
            Skills.addXp(p, Skill.MINING, 6);
        } else if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            Skills.addXp(p, Skill.MINING, 1);
        }
    }

    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !p.isCreative()
                && isEngineering(BuiltInRegistries.BLOCK.getKey(event.getPlacedBlock().getBlock()))) {
            Skills.addXp(p, Skill.ENGINEERING, 1);
        }
    }

    // --- Crafting: Smithing, Engineering; smelting: Smithing, Cooking ------------------------------------------

    @SubscribeEvent
    static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack out = event.getCrafting();
        if (out.isEmpty()) return;
        if (isSmithed(out)) Skills.addXp(p, Skill.SMITHING, 10);
        if (isEngineering(BuiltInRegistries.ITEM.getKey(out.getItem()))) Skills.addXp(p, Skill.ENGINEERING, 2);
    }

    @SubscribeEvent
    static void onSmelt(PlayerEvent.ItemSmeltedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack out = event.getSmelting();
        if (out.has(DataComponents.FOOD)) Skills.addXp(p, Skill.FARMING, out.getCount());
        else if (out.is(Tags.Items.INGOTS)) Skills.addXp(p, Skill.SMITHING, out.getCount());
    }

    @SubscribeEvent
    static void onAnvil(AnvilRepairEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) Skills.addXp(p, Skill.SMITHING, 5);
    }

    // --- Farming & Cooking: breeding, eating -------------------------------------------------------------------

    @SubscribeEvent
    static void onBreed(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer p) Skills.addXp(p, Skill.FARMING, 5);
    }

    @SubscribeEvent
    static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var food = event.getItem().get(DataComponents.FOOD);
        if (food != null) Skills.addXp(p, Skill.FARMING, 2 + food.nutrition());
    }

    // --- Exploration: new biomes and distance --------------------------------------------------------------------

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0 || p.isSpectator()) return;
        p.level().getBiome(p.blockPosition()).unwrapKey().ifPresent(key -> visitBiome(p, key.location()));
        Vec3 now = p.position();
        Vec3 last = LAST_POS.put(p.getUUID(), now);
        if (last == null) return;
        double d = Math.hypot(now.x - last.x, now.z - last.z);
        if (d > 0.5 && d < 100) { // ignore standing still and teleports
            double total = TRAVELLED.merge(p.getUUID(), d, Double::sum);
            if (total >= 24) {
                Skills.addXp(p, Skill.EXPLORATION, Math.floor(total / 24));
                TRAVELLED.put(p.getUUID(), total % 24);
            }
        }
    }

    /** Exploration XP the first time a player enters a biome. Returns whether it was new. */
    public static boolean visitBiome(ServerPlayer p, ResourceLocation biome) {
        Set<ResourceLocation> seen = p.getData(ModAttachments.VISITED_BIOMES);
        if (seen.contains(biome)) return false;
        Set<ResourceLocation> next = new HashSet<>(seen);
        next.add(biome);
        p.setData(ModAttachments.VISITED_BIOMES, Set.copyOf(next));
        Skills.addXp(p, Skill.EXPLORATION, NEW_BIOME_XP);
        return true;
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_POS.remove(event.getEntity().getUUID());
        TRAVELLED.remove(event.getEntity().getUUID());
    }
}
