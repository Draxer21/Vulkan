package com.draxer.draxvulkan.perf;

import com.draxer.draxvulkan.VkConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import java.util.concurrent.ThreadLocalRandom;

/** Decide qué se deja de dibujar o crear según el nivel del gobernador. */
public final class RenderBudget {
    /** Partículas más cerca que esto nunca se recortan. */
    private static final double NEAR_PARTICLE_SQR = 8 * 8;

    private static int farParticlesThisTick;
    private static long joinedAt;

    /** Contadores para el HUD y la prueba automática. */
    public static long skippedEntities, skippedBlockEntities, skippedParticles;

    private RenderBudget() {}

    public static void onJoin() { joinedAt = System.nanoTime(); }
    public static boolean justJoined() { return System.nanoTime() - joinedAt < 10_000_000_000L; }
    public static void onClientTick() { farParticlesThisTick = 0; }

    public static boolean skipEntity(Entity e, double camX, double camY, double camZ) {
        double max = FrameGovernor.entityDistance();
        if (max <= 0) return false;
        double d = e.distanceToSqr(camX, camY, camZ);
        if (e instanceof ItemEntity) max *= 0.6;
        // Lo grande se ve (y se echa de menos) desde más lejos: los jefes quedan fuera del recorte.
        double size = Math.max(e.getBbWidth(), e.getBbHeight());
        if (size > 2) max *= size / 2;
        if (d <= max * max) return false;
        if (e instanceof Player || e.hasCustomName() || e.isCurrentlyGlowing() || e.isVehicle() || e.isPassenger()
                || e.is(Minecraft.getInstance().getCameraEntity())
                || e.getType().builtInRegistryHolder().is(Tags.EntityTypes.BOSSES)) return false;
        skippedEntities++;
        return true;
    }

    public static boolean skipBlockEntity(double distSqr) {
        double max = FrameGovernor.blockEntityDistance();
        if (max <= 0 || distSqr <= max * max) return false;
        skippedBlockEntities++;
        return true;
    }

    public static boolean skipParticle(double x, double y, double z) {
        if (!FrameGovernor.enabled()) return false;
        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        if (cam.distanceToSqr(x, y, z) < NEAR_PARTICLE_SQR) return false;
        float chance = FrameGovernor.particleChance();
        boolean skip = farParticlesThisTick >= VkConfig.MAX_FAR_PARTICLES.get()
                || chance < 1f && ThreadLocalRandom.current().nextFloat() > chance;
        if (skip) skippedParticles++;
        else farParticlesThisTick++;
        return skip;
    }

    /**
     * Minecraft pide chunks como para gastar 7 ms por tick en recibirlos: a 144 FPS eso es un frame perdido por tick.
     * Aquí se pide solo lo que cabe en una fracción del frame objetivo.
     */
    public static float chunksPerTick(float vanilla) {
        if (!FrameGovernor.enabled() || !VkConfig.SMOOTH_CHUNKS.get()) return vanilla;
        // Al entrar al mundo conviene cargar rápido, no fino.
        if (justJoined()) return vanilla;
        double budgetMs = Math.max(1.0, Math.min(7.0, FrameGovernor.targetMs() * (FrameGovernor.level() >= 2 ? 0.35 : 0.5)));
        return (float) Math.min(vanilla, Math.max(1.0, vanilla * budgetMs / 7.0));
    }
}
