package dev.codexforknowledge.mixin;

import dev.codexforknowledge.client.XaeroTemperatureLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a temperature line under Xaero's minimap, next to its coordinates and SeasonHud's season (optional). */
@Pseudo
@Mixin(targets = "xaero.hud.minimap.info.BuiltInInfoDisplays", remap = false)
public abstract class XaeroInfoDisplaysMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"), require = 0)
    private static void codexforknowledge$temperature(CallbackInfo ci) {
        XaeroTemperatureLine.register();
    }
}
