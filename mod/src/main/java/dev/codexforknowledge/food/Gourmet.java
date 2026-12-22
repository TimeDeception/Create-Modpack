package dev.codexforknowledge.food;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.registry.ModAttachments;
import dev.codexforknowledge.registry.ModRegistries;
import dev.codexforknowledge.skills.Skill;
import dev.codexforknowledge.skills.Skills;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/**
 * Food effects and the Gourmet bonus (Milestone 7b, decision D6).
 * <ul>
 *   <li>Every bite: the food's {@link FoodEffect} buffs (one entry per food: listed items beat tags, then priority).</li>
 *   <li>First taste of each food: +10 Farming &amp; Cooking XP, its entry's {@code first_taste} bonus (permanent), and a
 *       step toward the Gourmet milestones: 5, 10, 20, 35, 50, 75, 100 different foods = +1 heart each.</li>
 * </ul>
 * Permanent bonuses are re-applied with the skill modifiers ({@code SkillEffects.apply}), so they survive relog and death.
 */
@EventBusSubscriber(modid = CodexForKnowledge.MODID)
public final class Gourmet {
    public static final int[] MILESTONES = {5, 10, 20, 35, 50, 75, 100};
    public static final double HEALTH_PER_MILESTONE = 2.0; // one heart
    public static final int FIRST_TASTE_XP = 10;
    private static final ResourceLocation MILESTONE_MOD = CodexForKnowledge.id("gourmet/milestones");

    private Gourmet() {}

    public static Set<ResourceLocation> eaten(net.minecraft.world.entity.player.Player player) {
        return player.getData(ModAttachments.EATEN_FOODS);
    }

    public static int milestonesReached(int foods) {
        int n = 0;
        for (int m : MILESTONES) if (foods >= m) n++;
        return n;
    }

    /** The food-effect entry for this food, if any (works on both sides). */
    public static Optional<Map.Entry<ResourceLocation, FoodEffect>> entryFor(RegistryAccess access, ItemStack stack) {
        var registry = access.registry(ModRegistries.FOOD_EFFECT);
        if (registry.isEmpty()) return Optional.empty();
        Map.Entry<ResourceLocation, FoodEffect> best = null;
        int bestStrength = 0;
        for (var e : registry.get().entrySet()) {
            int strength = e.getValue().matchStrength(stack);
            if (strength == 0) continue;
            if (best == null || strength > bestStrength
                    || (strength == bestStrength && e.getValue().priority() > best.getValue().priority())) {
                best = Map.entry(e.getKey().location(), e.getValue());
                bestStrength = strength;
            }
        }
        return Optional.ofNullable(best);
    }

    @SubscribeEvent
    static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getItem().has(DataComponents.FOOD)) eat(p, event.getItem());
    }

    /** Applies a food's effects and, the first time, its Gourmet rewards. Returns whether it was a first taste. */
    public static boolean eat(ServerPlayer player, ItemStack food) {
        var entry = entryFor(player.registryAccess(), food);
        entry.ifPresent(e -> e.getValue().effects().forEach(effect -> player.addEffect(effect.instance())));
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(food.getItem());
        Set<ResourceLocation> eaten = eaten(player);
        if (eaten.contains(id)) return false;
        Set<ResourceLocation> next = new HashSet<>(eaten);
        next.add(id);
        player.setData(ModAttachments.EATEN_FOODS, Set.copyOf(next));
        Skills.addXp(player, Skill.FARMING, FIRST_TASTE_XP);
        player.displayClientMessage(Component.translatable("codexforknowledge.gourmet.first_taste", food.getHoverName(), next.size())
                .withStyle(ChatFormatting.GOLD), true);
        if (milestonesReached(next.size()) > milestonesReached(eaten.size())) {
            player.sendSystemMessage(Component.translatable("codexforknowledge.gourmet.milestone", next.size()).withStyle(ChatFormatting.GOLD));
        }
        apply(player);
        return true;
    }

    /** Permanent Gourmet modifiers: milestone hearts plus every eaten food's first-taste bonus. */
    public static void apply(ServerPlayer player) {
        Set<ResourceLocation> eaten = eaten(player);
        var health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(MILESTONE_MOD);
            int reached = milestonesReached(eaten.size());
            if (reached > 0) {
                health.addTransientModifier(new AttributeModifier(MILESTONE_MOD, HEALTH_PER_MILESTONE * reached, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        // First-taste bonuses: count the eaten foods each entry covers.
        var registry = player.registryAccess().registry(ModRegistries.FOOD_EFFECT);
        if (registry.isEmpty()) return;
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        for (ResourceLocation food : eaten) {
            BuiltInRegistries.ITEM.getOptional(food).ifPresent(item ->
                    entryFor(player.registryAccess(), new ItemStack(item)).ifPresent(e -> counts.merge(e.getKey(), 1, Integer::sum)));
        }
        for (var e : registry.get().entrySet()) {
            ResourceLocation entryId = e.getKey().location();
            int n = counts.getOrDefault(entryId, 0);
            var mods = e.getValue().firstTaste();
            for (int i = 0; i < mods.size(); i++) {
                var m = mods.get(i);
                var attribute = BuiltInRegistries.ATTRIBUTE.getHolder(m.attribute()).orElse(null);
                if (attribute == null) continue;
                var instance = player.getAttribute(attribute);
                if (instance == null) continue;
                ResourceLocation modId = CodexForKnowledge.id("gourmet/" + entryId.getNamespace() + "/" + entryId.getPath() + "/" + i);
                instance.removeModifier(modId);
                if (n > 0) instance.addTransientModifier(new AttributeModifier(modId, m.amount() * n, m.operation()));
            }
        }
    }
}
