package dev.codexforknowledge.mixin;

import dev.emi.emi.api.recipe.EmiRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AStages' EMI plugin removes every restricted recipe from EMI. The Codex design shows them instead, masked by
 * {@code LockedRecipeWidget} ("Locked: needs Codex X, found ..."), so players can see what a Codex will teach.
 * Crafting stays blocked server-side by AStages either way.
 * <p>
 * Optional: {@code @Pseudo} + {@code require = 0}, so a missing AStages/EMI or a renamed method just skips this.
 */
@Pseudo
@Mixin(targets = "com.alessandro.astages.infrastructure.integration.emi.EmiRecipeStagesPlugin", remap = false)
public abstract class AStagesEmiRecipesMixin {
    @Inject(method = "hideRecipes", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void codexforknowledge$keepLockedRecipesVisible(EmiRecipe recipe, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
