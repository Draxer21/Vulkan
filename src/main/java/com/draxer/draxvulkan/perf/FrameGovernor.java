package com.draxer.draxvulkan.perf;

import com.draxer.draxvulkan.VkConfig;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Mantiene el ritmo de frames. Mide cada frame y, si no se llega al objetivo, sube un "nivel" (0 a 4)
 * que recorta primero lo que menos se nota: entidades y bloques-entidad lejanos y partículas.
 * Cuando hay margen vuelve a bajar. Si recortar no sirve (el cuello está en otra parte), lo deshace.
 */
public final class FrameGovernor {
    public static final int MAX_LEVEL = 4;
    private static final Logger LOG = LoggerFactory.getLogger("DraxVulkan");

    private static final double[] ENTITY_DIST = {0, 80, 56, 40, 28};
    private static final double[] BLOCK_ENTITY_DIST = {0, 56, 44, 32, 24};
    private static final float[] PARTICLES = {1f, 0.75f, 0.5f, 0.35f, 0.2f};

    private static final long DECIDE_NS = 500_000_000L;
    private static final long USELESS_PAUSE_NS = 60_000_000_000L;

    private static volatile int level = 0;
    private static volatile double targetMs = 1000.0 / 60;

    private static long lastFrame, lastDecision, wallSum, cpuSum;
    private static int frames, slowWindows, calmWindows;
    private static int calmNeeded = 6;
    private static long lastRecovery, pausedUntil;
    private static double msAtLevelZero;
    private static boolean uselessLogged;

    private FrameGovernor() {}

    public static int level() { return level; }
    public static double targetMs() { return targetMs; }
    public static boolean pausedAsUseless() { return System.nanoTime() < pausedUntil; }

    /** 0 = sin límite propio. */
    public static double entityDistance() { return ENTITY_DIST[level]; }
    public static double blockEntityDistance() { return BLOCK_ENTITY_DIST[level]; }
    public static float particleChance() { return PARTICLES[level]; }

    public static boolean enabled() {
        try {
            return VkConfig.GOVERNOR.get();
        } catch (Throwable notLoaded) {
            return false;
        }
    }

    /** FPS que se persiguen: los configurados o, en automático, los Hz del monitor. */
    public static int targetFps() {
        int wanted = 0;
        try {
            wanted = VkConfig.FPS_TARGET.get();
        } catch (Throwable ignored) {}
        if (wanted > 0) return Math.max(30, wanted);
        int hz = Minecraft.getInstance().getWindow().getRefreshRate();
        return hz >= 30 ? hz : 60;
    }

    /**
     * Objetivo que de verdad se puede alcanzar ahora: si Minecraft limita (inactividad, opción de FPS) o el vsync
     * frena, ir más lento es a propósito y no hay que recortar nada.
     */
    private static double reachableFps(Minecraft mc) {
        int fps = targetFps();
        int limit = mc.getFramerateLimitTracker().getFramerateLimit();
        if (limit > 0) fps = Math.min(fps, limit);
        if (mc.options.enableVsync().get()) {
            int hz = mc.getWindow().getRefreshRate();
            if (hz >= 30) fps = Math.min(fps, hz);
        }
        return Math.max(1, fps);
    }

    /** Límite de FPS dentro del mundo. {@code vanilla} es el que daría Minecraft (260 o más = ilimitado). */
    public static int limit(int vanilla) {
        try {
            if (!VkConfig.GOVERNOR.get() || !VkConfig.LIMIT_FPS.get()) return vanilla;
            if (VkConfig.FPS_TARGET.get() > 0) return targetFps();
            // Con vsync el monitor ya marca el ritmo: dos límites a la vez producen tirones.
            if (Minecraft.getInstance().options.enableVsync().get()) return vanilla;
            return Math.min(vanilla, targetFps());
        } catch (Throwable notLoaded) {
            return vanilla;
        }
    }

    /** Al terminar cada frame (hilo de render), ya pasado el limitador. */
    public static void onFrameEnd(Minecraft mc) {
        long now = System.nanoTime();
        long wall = now - lastFrame;
        lastFrame = now;
        boolean playing = mc.level != null && !mc.isPaused() && mc.isWindowActive();
        if (!enabled() || !playing) {
            resetWindow(now);
            if (!enabled() || mc.level == null) setLevel(0);
            return;
        }
        // Un parón suelto (carga, guardado) no dice nada del ritmo sostenido.
        if (wall <= 0 || wall > 250_000_000L) return;
        wallSum += wall;
        cpuSum += mc.getFrameTimeNs();
        frames++;
        if (now - lastDecision < DECIDE_NS || frames < 5) return;

        double wallMs = wallSum / 1e6 / frames;
        double cpuMs = cpuSum / 1e6 / frames;
        resetWindow(now);
        targetMs = 1000.0 / reachableFps(mc);
        if (RenderBudget.justJoined()) return; // al entrar todo carga a la vez: no es el ritmo normal
        decide(now, wallMs, cpuMs);
    }

    private static void decide(long now, double wallMs, double cpuMs) {
        boolean slow = wallMs > targetMs * 1.10;
        boolean calm = !slow && cpuMs < targetMs * 0.65;
        if (level == 0) msAtLevelZero = msAtLevelZero == 0 ? wallMs : msAtLevelZero * 0.7 + wallMs * 0.3;

        if (slow) {
            calmWindows = 0;
            if (now < pausedUntil) return;
            if (++slowWindows < 2) return;
            slowWindows = 0;
            if (level < MAX_LEVEL) {
                // Si recaemos justo después de recuperar calidad, esperar más la próxima vez (evita el vaivén).
                if (now - lastRecovery < 10_000_000_000L) calmNeeded = Math.min(60, calmNeeded * 2);
                setLevel(level + 1);
            } else if (wallMs > msAtLevelZero * 0.95) {
                pausedUntil = now + USELESS_PAUSE_NS;
                setLevel(0);
                if (!uselessLogged) {
                    uselessLogged = true;
                    LOG.info("Gobernador: recortar entidades y partículas no mejora los FPS aquí; el límite está en "
                            + "otra parte (shaders, distancia de render o lógica). Se restaura la calidad.");
                }
            }
        } else {
            slowWindows = 0;
            if (!calm || level == 0) {
                calmWindows = 0;
            } else if (++calmWindows >= calmNeeded) {
                calmWindows = 0;
                lastRecovery = now;
                setLevel(level - 1);
                if (level == 0) calmNeeded = Math.max(6, calmNeeded / 2);
            }
        }
    }

    private static void setLevel(int v) {
        if (level != v) LOG.debug("Gobernador: nivel {} -> {}", level, v);
        level = v;
    }

    private static void resetWindow(long now) {
        lastDecision = now;
        wallSum = cpuSum = 0;
        frames = 0;
    }
}
