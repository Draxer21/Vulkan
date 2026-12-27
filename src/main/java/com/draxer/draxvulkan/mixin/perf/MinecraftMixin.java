package com.draxer.draxvulkan.mixin.perf;

import com.draxer.draxvulkan.perf.FrameGovernor;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.FramerateLimiter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow @Final private FramerateLimitTracker framerateLimitTracker;

    @Inject(method = "renderFrame", at = @At("TAIL"))
    private void draxvulkan$frameEnd(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        // Minecraft trata 260 o más como "ilimitado"; un objetivo mayor (p. ej. 300) se limita aquí.
        if (mc.level != null) {
            int vanilla = mc.options.framerateLimit().get();
            int limit = framerateLimitTracker.getFramerateLimit();
            if (limit >= 260 && limit != vanilla) FramerateLimiter.limitDisplayFPS(limit);
        }
        FrameGovernor.onFrameEnd(mc);
    }
}
