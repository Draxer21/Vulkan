package com.draxer.draxvulkan.perf;

import com.draxer.draxvulkan.VkConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.Tags;

/**
 * Baja la frecuencia con la que "piensan" los mobs lejanos y tranquilos, solo cuando el servidor va cargado.
 * Se siguen moviendo cada tick: lo que se espacia es la búsqueda de objetivos y tareas, que es lo caro.
 */
public final class MobThrottle {
    private static final int[] PERIOD = {1, 2, 4, 8};
    private static final double[] MIN_DIST = {0, 32, 24, 16};
    /** Milisegundos por tick para entrar en cada nivel; se sale 8 ms por debajo. */
    private static final float[] ENTER_MS = {0, 25, 35, 44};

    private static volatile int level = 0;
    private static volatile float mspt = 0;
    public static volatile long skippedThinks, skippedPushes;

    private MobThrottle() {}

    public static int level() { return level; }
    public static float mspt() { return mspt; }

    /** Al final de cada tick del servidor integrado. */
    public static void onServerTick(MinecraftServer server) {
        boolean on;
        try {
            on = VkConfig.THROTTLE_MOBS.get();
        } catch (Throwable notLoaded) {
            return;
        }
        float ms = server.getAverageTickTimeNanos() / 1_000_000f;
        mspt = ms;
        if (!on) {
            level = 0;
            return;
        }
        int l = level;
        if (l < 3 && ms > ENTER_MS[l + 1]) level = l + 1;
        else if (l > 0 && ms < ENTER_MS[l] - 8) level = l - 1;
    }

    public static void reset() { level = 0; mspt = 0; }

    public static boolean shouldThink(Mob mob) {
        int l = level;
        if (l == 0) return true;
        // Vanilla alterna un tick completo y uno ligero: se conservan o saltan de a pares.
        if (((mob.tickCount + mob.getId()) >> 1) % PERIOD[l] == 0) return true;
        if (!isIdleAndFar(mob, l)) return true;
        skippedThinks++;
        return false;
    }

    public static boolean shouldPush(Mob mob) {
        int l = level;
        if (l < 2 || ((mob.tickCount + mob.getId()) & 3) == 0 || !isIdleAndFar(mob, l)) return true;
        skippedPushes++;
        return false;
    }

    private static boolean isIdleAndFar(Mob mob, int l) {
        if (!(mob.level() instanceof ServerLevel world)) return false;
        if (mob.getTarget() != null || mob.isAggressive() || mob.hurtTime > 0 || mob.isPassenger() || mob.isVehicle()
                || mob.getLeashData() != null || mob.hasCustomName()
                || mob.getType().builtInRegistryHolder().is(Tags.EntityTypes.BOSSES)) return false;
        double min = MIN_DIST[l] * MIN_DIST[l];
        for (ServerPlayer p : world.players()) {
            if (mob.distanceToSqr(p) < min) return false;
        }
        return true;
    }
}
