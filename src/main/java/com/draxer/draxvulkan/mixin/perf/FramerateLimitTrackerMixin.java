package com.draxer.draxvulkan.mixin.perf;

import com.draxer.draxvulkan.perf.FrameGovernor;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Límite de FPS igual al objetivo, respetando los límites de Minecraft al minimizar o estar inactivo. */
@Mixin(FramerateLimitTracker.class)
public abstract class FramerateLimitTrackerMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private int framerateLimit;

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void draxvulkan$limit(CallbackInfoReturnable<Integer> cir) {
        if (minecraft.level != null && cir.getReturnValueI() == framerateLimit) {
            cir.setReturnValue(FrameGovernor.limit(framerateLimit));
        }
    }
}
