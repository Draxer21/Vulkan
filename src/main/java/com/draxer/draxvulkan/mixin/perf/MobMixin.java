package com.draxer.draxvulkan.mixin.perf;

import com.draxer.draxvulkan.perf.MobThrottle;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Mob.class)
public abstract class MobMixin {
    @WrapWithCondition(method = "serverAiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;tick()V"))
    private boolean draxvulkan$throttleTick(GoalSelector selector) {
        return MobThrottle.shouldThink((Mob) (Object) this);
    }

    @WrapWithCondition(method = "serverAiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;tickRunningGoals(Z)V"))
    private boolean draxvulkan$throttleRunning(GoalSelector selector, boolean all) {
        return MobThrottle.shouldThink((Mob) (Object) this);
    }
}
