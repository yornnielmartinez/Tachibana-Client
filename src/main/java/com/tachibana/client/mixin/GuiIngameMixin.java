package com.tachibana.client.mixin;

import com.tachibana.client.feature.TachibanaHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.GuiIngame")
public abstract class GuiIngameMixin {
    @Inject(method = "renderGameOverlay(F)V", at = @At("TAIL"))
    private void tachibana$renderHud(float partialTicks, CallbackInfo ci) {
        TachibanaHud.render();
    }

    @Inject(method = "renderCrosshairs(F)V", at = @At("HEAD"), cancellable = true)
    private void tachibana$customCrosshair(float partialTicks, CallbackInfo ci) {
        if (TachibanaHud.isCustomCrosshairEnabled()) {
            TachibanaHud.renderCrosshair();
            ci.cancel();
        }
    }
}
