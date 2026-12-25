package dev.codexforknowledge.mixin;

import dev.codexforknowledge.skills.ElementAuras;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water and Air auras: nearby water wheels and windmills generate a little more (optional, only if Create is present). */
@Pseudo
@Mixin(targets = {
        "com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity",
        "com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity"
}, remap = false)
public abstract class CreateGeneratorAuraMixin {
    @Inject(method = "getGeneratedSpeed", at = @At("RETURN"), cancellable = true, require = 0)
    private void codexforknowledge$elementAura(CallbackInfoReturnable<Float> cir) {
        float m = ElementAuras.multiplier((BlockEntity) (Object) this);
        if (m != 1f) cir.setReturnValue(cir.getReturnValueF() * m);
    }
}
