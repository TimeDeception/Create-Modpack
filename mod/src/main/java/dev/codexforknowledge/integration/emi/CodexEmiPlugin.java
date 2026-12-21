package dev.codexforknowledge.integration.emi;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.spike.SpikeState;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

/**
 * Discovered by EMI through {@link EmiEntrypoint}; EMI only scans for it when EMI is installed, so this class
 * never loads otherwise. EMI calls {@link #register} on every recipe reload, which is what makes
 * per-player hiding work: change the hidden set, then {@link EmiBridge#reloadRecipes()}.
 *
 * Milestone 0 / spike S1: the hidden set comes from {@link SpikeState}. Milestone 5 swaps it for the
 * player's synced knowledge.
 */
@EmiEntrypoint
public class CodexEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var hidden = SpikeState.hiddenRecipes();
        if (hidden.isEmpty()) return;
        int[] removed = {0};
        registry.removeRecipes(recipe -> {
            var id = recipe.getId();
            boolean hide = id != null && hidden.contains(id);
            if (hide) removed[0]++;
            return hide;
        });
        CodexForKnowledge.LOGGER.info("[spike S1] EMI register: {} id(s) requested hidden, {} recipe(s) removed", hidden.size(), removed[0]);
    }
}
