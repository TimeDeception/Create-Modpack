package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/**
 * A class: {@code data/<ns>/codexforknowledge/class/<path>.json}. In Milestone 7 classes only drive hints ("Your Combat
 * and Smithing suggest the Blacksmith"); unlocking, respec and multiclass come in the next milestone.
 */
public record PlayerClass(Component title, List<Skill> skills, Optional<Component> description) {
    public static final Codec<PlayerClass> CODEC = RecordCodecBuilder.create(i -> i.group(
            ComponentSerialization.CODEC.fieldOf("title").forGetter(PlayerClass::title),
            Skill.CODEC.listOf().fieldOf("skills").forGetter(PlayerClass::skills),
            ComponentSerialization.CODEC.optionalFieldOf("description").forGetter(PlayerClass::description)
    ).apply(i, PlayerClass::new));
}
