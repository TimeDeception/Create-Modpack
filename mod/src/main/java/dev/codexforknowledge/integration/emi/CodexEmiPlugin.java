package dev.codexforknowledge.integration.emi;

import dev.codexforknowledge.spike.SpikeState;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

/**
 * Discovered by EMI through {@link EmiEntrypoint}; EMI only scans for it when EMI is installed, so this class
 * never loads otherwise.
 *
 * Locked recipes are masked, not removed. Removing needs a full EMI reload to undo (about 40 s with this pack,
 * measured 2026-12-21), while a decorator overlay checks the lock live every frame. Public EMI API only.
 *
 * Requires `show-recipe-decorators: true` in config/emi.css (EMI's default is false; the pack ships it on).
 *
 * Milestone 0 / spike S1: the lock set is {@link SpikeState}. Milestone 5 swaps in the player's synced knowledge.
 */
@EmiEntrypoint
public class CodexEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        registry.addRecipeDecorator((recipe, widgets) -> {
            var id = recipe.getId();
            if (id == null) return; // EMI-generated recipes without an id are never locked
            widgets.add(new LockedRecipeWidget(id, SpikeState::isHidden, widgets.getWidth(), widgets.getHeight()));
        });
    }
}
