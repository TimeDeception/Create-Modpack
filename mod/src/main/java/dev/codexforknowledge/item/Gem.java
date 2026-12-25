package dev.codexforknowledge.item;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Socket gems for the Codex Guide (Milestone 14b, decided 2026-12-25). Each is an item {@code codexforknowledge:gem_<name>};
 * its perk works while a guide holding it is anywhere in the player's inventory. Some perks grow with the guide tier.
 */
public enum Gem {
    /** Locked recipes in EMI show their ingredients under a slim lock banner instead of a full cover. */
    INSIGHT(ChatFormatting.AQUA),
    /** +10% Scholarship XP. */
    SCHOLAR(ChatFormatting.LIGHT_PURPLE),
    /** Locates the target of your pinned quest (structure or biome) and offers it as a Xaero's waypoint. */
    PATHFINDER(ChatFormatting.GREEN),
    /** Codex loot drops 25% more often. */
    FORTUNE(ChatFormatting.GOLD),
    /** A heartbeat when hostiles are near; from a Rare guide, nearby hostiles glow briefly. */
    AWARENESS(ChatFormatting.RED),
    /** Tooltips explain any machine: its Codex entry, tier, and how many recipes make and use it. */
    PONDER(ChatFormatting.YELLOW),
    /** Pocket crafting from the guide; from an Uncommon guide, a 10% chance to keep one ingredient. */
    CRAFTING(ChatFormatting.WHITE);

    private final ChatFormatting color;

    Gem(ChatFormatting color) {
        this.color = color;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String itemName() {
        return "gem_" + id();
    }

    public ChatFormatting color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("codexforknowledge.gem." + id()).withStyle(color);
    }

    public Component description() {
        return Component.translatable("codexforknowledge.gem." + id() + ".desc");
    }
}
