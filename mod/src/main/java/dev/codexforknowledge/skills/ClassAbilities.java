package dev.codexforknowledge.skills;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.knowledge.Tier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Signature class abilities. Strength: Uncommon 1, Rare 2, Epic 3, Mythic 4, Sudo 5 (Common has none); the secondary
 * class gets half (rounded down).
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class ClassAbilities {
    private static final ResourceLocation PATHFINDER_MOD = CodexForKnowledge.id("ability/pathfinder");
    private static final String CHEAT_DEATH_KEY = CodexForKnowledge.MODID + ":cheat_death_ready_at";

    private ClassAbilities() {}

    public static int strength(Tier tier, boolean secondary) {
        int s = Math.max(0, tier.ordinal()); // COMMON 0, UNCOMMON 1, ...
        return secondary ? s / 2 : s;
    }

    /** The player's strength in an ability, from their primary or secondary class (whichever is higher). */
    public static int strength(ServerPlayer player, ClassAbility ability) {
        ClassData d = Classes.of(player);
        int best = 0;
        for (var id : Classes.chosen(d)) {
            PlayerClass c = Classes.get(player, id);
            if (c == null || c.ability().orElse(null) != ability) continue;
            boolean secondary = d.secondary().map(id::equals).orElse(false);
            best = Math.max(best, strength(d.tier(id), secondary));
        }
        return best;
    }

    public static int chancePercent(int strength) {
        return strength <= 0 ? 0 : 5 + 5 * strength;
    }

    public static int sprintBonusPercent(int strength) {
        return strength <= 0 ? 0 : 5 + 5 * strength;
    }

    public static int cheatDeathCooldownMinutes(int strength) {
        return Math.max(4, 24 - 4 * strength);
    }

    private static boolean roll(ServerPlayer p, int strength) {
        return strength > 0 && p.getRandom().nextInt(100) < chancePercent(strength);
    }

    // Revenant: Cheat Death. Runs before anything else sees the death, and cancels it.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && tryCheatDeath(p)) event.setCanceled(true);
    }

    /** Survive at 1 health with a short shield, if the ability is ready. Returns whether death was prevented. */
    public static boolean tryCheatDeath(ServerPlayer p) {
        int s = strength(p, ClassAbility.CHEAT_DEATH);
        if (s <= 0) return false;
        long now = p.serverLevel().getGameTime();
        long readyAt = p.getPersistentData().getLong(CHEAT_DEATH_KEY);
        if (now < readyAt) return false;
        p.getPersistentData().putLong(CHEAT_DEATH_KEY, now + cheatDeathCooldownMinutes(s) * 60L * 20L);
        p.setHealth(1.0F);
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, s - 1));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
        p.level().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        p.sendSystemMessage(Component.translatable("codexforknowledge.ability.cheat_death.used", cheatDeathCooldownMinutes(s))
                .withStyle(ChatFormatting.DARK_PURPLE));
        return true;
    }

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        // Explorer: Pathfinder, extra speed while sprinting.
        var speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            int s = p.isSprinting() ? strength(p, ClassAbility.PATHFINDER) : 0;
            var current = speed.getModifier(PATHFINDER_MOD);
            double want = sprintBonusPercent(s) / 100.0;
            if (current == null ? want > 0 : current.amount() != want) {
                speed.removeModifier(PATHFINDER_MOD);
                if (want > 0) speed.addTransientModifier(new AttributeModifier(PATHFINDER_MOD, want, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        // Blacksmith: Field Repair, every 10 s mends held and worn gear by 2 per strength.
        if (p.tickCount % 200 == 0) {
            int s = strength(p, ClassAbility.FIELD_REPAIR);
            if (s > 0) {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack stack = p.getItemBySlot(slot);
                    if (stack.isDamageableItem() && stack.isDamaged()) stack.setDamageValue(Math.max(0, stack.getDamageValue() - 2 * s));
                }
            }
        }
    }

    @SubscribeEvent
    static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.isCreative() || !(event.getLevel() instanceof ServerLevel level)) return;
        var state = event.getState();
        boolean crop = state.getBlock() instanceof CropBlock c && c.isMaxAge(state);
        boolean ore = state.is(Tags.Blocks.ORES);
        int s = crop ? strength(p, ClassAbility.BOUNTIFUL_HARVEST) : ore ? strength(p, ClassAbility.RICH_VEINS) : 0;
        if (!roll(p, s)) return;
        var drops = Block.getDrops(state, level, event.getPos(), level.getBlockEntity(event.getPos()), p, p.getMainHandItem());
        drops.stream().filter(d -> !d.isEmpty()).findFirst().ifPresent(d -> Block.popResource(level, event.getPos(), d.copyWithCount(1)));
    }

    @SubscribeEvent
    static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isCreative()) return;
        var block = event.getPlacedBlock().getBlock();
        if (!SkillXpSources.isEngineering(BuiltInRegistries.BLOCK.getKey(block))) return;
        if (roll(p, strength(p, ClassAbility.EFFICIENT_BUILDER))) {
            ItemStack refund = new ItemStack(block.asItem());
            if (!refund.isEmpty() && !p.getInventory().add(refund)) p.drop(refund, false);
        }
    }
}
