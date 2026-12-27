package com.draxer.draxvulkan.mixin.perf;

import com.draxer.draxvulkan.perf.RenderBudget;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @WrapOperation(method = "tryExtractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;FLnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;ZLnet/minecraft/client/renderer/culling/Frustum;)Lnet/minecraft/client/renderer/blockentity/state/BlockEntityRenderState;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;shouldRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/phys/Vec3;)Z"))
    private boolean draxvulkan$budget(BlockEntityRenderer<?, ?> renderer, BlockEntity be, Vec3 cam, Operation<Boolean> original) {
        // Faros, portales y similares se dibujan a propósito desde lejos: no se tocan.
        if (!renderer.shouldRenderOffScreen() && RenderBudget.skipBlockEntity(Vec3.atCenterOf(be.getBlockPos()).distanceToSqr(cam))) {
            return false;
        }
        return original.call(renderer, be, cam);
    }
}
