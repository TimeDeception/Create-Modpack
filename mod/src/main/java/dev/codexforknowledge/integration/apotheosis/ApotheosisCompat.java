package dev.codexforknowledge.integration.apotheosis;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.tiers.WorldTiers;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;

/** Apotheosis world tiers -> {@link WorldTiers}. Only loaded when Apotheosis is present. */
public final class ApotheosisCompat {
    private ApotheosisCompat() {}

    public static void init() {
        WorldTiers.setProvider(player -> WorldTier.getTier(player).ordinal());
        CodexForKnowledge.LOGGER.info("Apotheosis world-tier integration enabled");
    }
}
