package dev.codexforknowledge.item;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Modules for the Chip (Milestone 16). Each is an item {@code codexforknowledge:<name>_module}, installed by right-clicking
 * it onto the Chip. They work once the Chip is complete. Chapter Two adds the Oritech-built Industry module.
 */
public enum ChipModule {
    /** +1 gem socket. */
    ANDESITE(ChatFormatting.GRAY),
    /** +1 gem socket, and gems work as if the guide were one tier higher. */
    BRASS(ChatFormatting.GOLD),
    /** Your classes' XP bonus is 50% larger. */
    CLASS(ChatFormatting.LIGHT_PURPLE),
    /** Link machines (sneak + right-click them) to read their status and flip their levers remotely (Milestone 17). */
    NETWORK(ChatFormatting.AQUA),
    /** Chapter Two (Oritech): +1 gem socket, and the Network module links twice as many machines. */
    INDUSTRY(ChatFormatting.GOLD);

    /** How much larger the class XP bonus is with a Class module. */
    public static final double CLASS_BOOST = 1.5;

    private final ChatFormatting color;

    ChipModule(ChatFormatting color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String itemName() {
        return id() + "_module";
    }

    public ChatFormatting color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.chip.module." + id()).withStyle(color);
    }

    public Component description() {
        return Component.translatable("codexforknowledge.chip.module." + id() + ".desc");
    }

    public static ChipModule byId(String id) {
        for (ChipModule m : values()) if (m.id().equals(id)) return m;
        return null;
    }
}
