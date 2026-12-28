package dev.codexforknowledge.skills;

import com.mojang.serialization.Codec;
import dev.codexforknowledge.CodexForKnowledge;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/**
 * Affinities (Milestone 14d, decided 2026-12-25). They grow from what a player does, alongside skills.
 * <ul>
 *   <li>Tech affinities grow by building with and crafting from a tech's mods. Level 10: Ponder-style insight into that
 *   tech's machines. Level 20: that tech's first Uncommon Codex, free.</li>
 *   <li>Element affinities grow from the world: heat, water, height, depth. Level 10: resist the matching weather
 *   (Tough As Nails). Level 25: an aura that helps the element's Create power source nearby.</li>
 * </ul>
 * Every level also adds a small stat ({@link AffinityEffects}). Death affinity stays a skill ({@link Skill#DEATH}).
 */
public enum Affinity implements StringRepresentable {
    KINETIC(Kind.TECH, ChatFormatting.GOLD, List.of("create", "create_*", "createdeco", "createcasing", "copycats", "tfmg"),
            List.of("create_new_age", "create_enchantment_industry", "create_confectionery"), "create_connected/builder"),
    ELECTRIC(Kind.TECH, ChatFormatting.YELLOW, List.of("createaddition", "create_new_age", "powergrid", "moregrid", "oritech*"),
            List.of(), "createaddition/electricity"),
    ARCANE(Kind.TECH, ChatFormatting.LIGHT_PURPLE, List.of("apotheosis", "apothic_*", "create_enchantment_industry", "bonded"),
            List.of(), "create_enchantment_industry/enchanting_line"),
    LOGIC(Kind.TECH, ChatFormatting.AQUA, List.of("integrated*", "computercraft", "cccredstonelink", "headlesscomputers", "createradiologistics"),
            List.of(), "integrateddynamics/storage_network"),
    NATURE(Kind.TECH, ChatFormatting.GREEN, List.of("farmersdelight", "sliceanddice", "create_confectionery", "sereneseasons"),
            List.of(), "sliceanddice/farm_automation"),
    FIRE(Kind.ELEMENT, ChatFormatting.RED, List.of(), List.of(), null),
    WATER(Kind.ELEMENT, ChatFormatting.BLUE, List.of(), List.of(), null),
    AIR(Kind.ELEMENT, ChatFormatting.WHITE, List.of(), List.of(), null),
    EARTH(Kind.ELEMENT, ChatFormatting.DARK_GREEN, List.of(), List.of(), null);

    public enum Kind { TECH, ELEMENT }

    public static final int INSIGHT_LEVEL = 10, FREE_CODEX_LEVEL = 20, RESIST_LEVEL = 10, AURA_LEVEL = 25;

    public static final Codec<Affinity> CODEC = StringRepresentable.fromEnum(Affinity::values);
    public static final StreamCodec<ByteBuf, Affinity> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Affinity::ordinal);

    private final Kind kind;
    private final ChatFormatting color;
    private final List<String> namespaces;
    private final List<String> excluded;
    private final String freeCodex;

    Affinity(Kind kind, ChatFormatting color, List<String> namespaces, List<String> excluded, String freeCodex) {
        this.kind = kind;
        this.color = color;
        this.namespaces = namespaces;
        this.excluded = excluded;
        this.freeCodex = freeCodex;
    }

    public Kind kind() {
        return kind;
    }

    public ChatFormatting color() {
        return color;
    }

    /** The tech whose mods include this namespace ({@code create_*} style prefixes allowed), if any. */
    public static Optional<Affinity> techOf(String namespace) {
        for (Affinity a : values()) {
            if (a.kind != Kind.TECH || a.excluded.contains(namespace)) continue;
            for (String n : a.namespaces) {
                if (n.endsWith("*") ? namespace.startsWith(n.substring(0, n.length() - 1)) : namespace.equals(n)) return Optional.of(a);
            }
        }
        return Optional.empty();
    }

    /** The first Uncommon Codex a tech affinity teaches for free at {@link #FREE_CODEX_LEVEL}. */
    public Optional<ResourceLocation> freeCodex() {
        return Optional.ofNullable(freeCodex).map(CodexForKnowledge::id);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.affinity." + getSerializedName()).withStyle(color);
    }

    public Component description() {
        return Component.translatable("codexforknowledge.affinity." + getSerializedName() + ".desc");
    }
}
