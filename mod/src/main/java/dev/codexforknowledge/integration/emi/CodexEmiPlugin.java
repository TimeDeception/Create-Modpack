package dev.codexforknowledge.integration.emi;

import dev.codexforknowledge.CodexForKnowledge;
import dev.codexforknowledge.spike.SpikeState;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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
 * Milestone 0 / spike S1b: the lock set is {@link SpikeState}. Milestone 5 swaps in the player's synced knowledge.
 */
@EmiEntrypoint
public class CodexEmiPlugin implements EmiPlugin {
    private static final Set<String> DEBUG_SEEN = ConcurrentHashMap.newKeySet();

    @Override
    public void register(EmiRegistry registry) {
        CodexForKnowledge.LOGGER.info("[spike S1] registering EMI recipe decorator");
        registry.addRecipeDecorator((recipe, widgets) -> {
            var id = recipe.getId();
            // Spike diagnostics: report every recipe with a stick output once, so the id EMI uses is visible.
            if (recipe.getOutputs().stream().anyMatch(o -> o.getEmiStacks().stream()
                    .anyMatch(st -> st.getKey() == net.minecraft.world.item.Items.STICK))
                    && DEBUG_SEEN.add(String.valueOf(id))) {
                CodexForKnowledge.LOGGER.info("[spike S1] decorating stick recipe id={} category={} size={}x{}",
                        id, recipe.getCategory().getId(), widgets.getWidth(), widgets.getHeight());
            }
            if (id == null) return; // EMI-generated recipes without an id are never locked
            widgets.add(new LockedRecipeWidget(id, SpikeState::isHidden, widgets.getWidth(), widgets.getHeight()));
        });
    }
}
