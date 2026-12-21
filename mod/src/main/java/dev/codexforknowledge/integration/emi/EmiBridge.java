package dev.codexforknowledge.integration.emi;

import dev.codexforknowledge.CodexForKnowledge;
import java.lang.reflect.Method;
import net.neoforged.fml.ModList;

/**
 * The only place that touches EMI internals. EMI's public API has no "re-run plugins now" call, so a
 * per-player recipe change is applied by invoking the internal {@code EmiReloadManager.reloadRecipes()}.
 * Reflection keeps the build on EMI's API jar and turns an EMI-side rename into a logged warning, not a crash.
 * Re-check after every EMI update (BLUEPRINT.md, risk table).
 */
public final class EmiBridge {
    private static final String RELOAD_MANAGER = "dev.emi.emi.runtime.EmiReloadManager";
    private static Method reloadRecipes;
    private static boolean lookupFailed;

    private EmiBridge() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded("emi");
    }

    /** Ask EMI to rebuild its recipe list (re-runs every plugin's register). Client thread only. */
    public static boolean reloadRecipes() {
        if (!isLoaded() || lookupFailed) return false;
        try {
            if (reloadRecipes == null) {
                reloadRecipes = Class.forName(RELOAD_MANAGER).getMethod("reloadRecipes");
            }
            reloadRecipes.invoke(null);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            lookupFailed = true;
            CodexForKnowledge.LOGGER.warn("EMI recipe reload hook unavailable ({}); recipe visibility updates on relog only", e.toString());
            return false;
        }
    }
}
