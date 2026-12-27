package com.draxer.draxvulkan.mixin.perf;

import com.draxer.draxvulkan.perf.MobThrottle;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void draxvulkan$throttlePush(CallbackInfo ci) {
        if ((Object) this instanceof Mob mob && !MobThrottle.shouldPush(mob)) ci.cancel();
    }
}
