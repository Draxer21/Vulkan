package com.draxer.draxvulkan.mixin.perf;

import com.draxer.draxvulkan.perf.RenderBudget;
import net.minecraft.client.multiplayer.ChunkBatchSizeCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkBatchSizeCalculator.class)
public abstract class ChunkBatchSizeCalculatorMixin {
    @Inject(method = "getDesiredChunksPerTick", at = @At("RETURN"), cancellable = true)
    private void draxvulkan$smooth(CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(RenderBudget.chunksPerTick(cir.getReturnValueF()));
    }
}
