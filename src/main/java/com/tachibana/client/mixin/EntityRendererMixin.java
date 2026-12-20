package com.tachibana.client.mixin;

import com.tachibana.client.feature.TachibanaHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.EntityRenderer")
public abstract class EntityRendererMixin {
    @Inject(method = "getFOVModifier(FZ)F", at = @At("RETURN"), cancellable = true)
    private void tachibana$zoom(float partialTicks, boolean useFOVSetting,
                                CallbackInfoReturnable<Float> cir) {
        if (TachibanaHud.isZoomHeld()) {
            cir.setReturnValue(Math.max(5.0F, cir.getReturnValue() * 0.25F));
        }
    }
}
