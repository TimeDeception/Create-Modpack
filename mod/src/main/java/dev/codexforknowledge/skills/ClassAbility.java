package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * Signature class abilities (from Uncommon; stronger each tier). Implemented in {@link ClassAbilities}; a class's JSON
 * names which one it has.
 */
public enum ClassAbility implements StringRepresentable {
    FIELD_REPAIR, EFFICIENT_BUILDER, PATHFINDER, BOUNTIFUL_HARVEST, RICH_VEINS, CHEAT_DEATH;

    public static final Codec<ClassAbility> CODEC = StringRepresentable.fromEnum(ClassAbility::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.ability." + getSerializedName());
    }

    /** What it does at the given strength (1 = Uncommon ... 4 = Mythic, 5 = Sudo). */
    public Component describe(int strength) {
        return switch (this) {
            case FIELD_REPAIR -> Component.translatable("codexforknowledge.ability.field_repair.desc", strength);
            case EFFICIENT_BUILDER, BOUNTIFUL_HARVEST, RICH_VEINS ->
                    Component.translatable("codexforknowledge.ability." + getSerializedName() + ".desc", ClassAbilities.chancePercent(strength));
            case PATHFINDER -> Component.translatable("codexforknowledge.ability.pathfinder.desc", ClassAbilities.sprintBonusPercent(strength));
            case CHEAT_DEATH -> Component.translatable("codexforknowledge.ability.cheat_death.desc", ClassAbilities.cheatDeathCooldownMinutes(strength));
        };
    }
}
