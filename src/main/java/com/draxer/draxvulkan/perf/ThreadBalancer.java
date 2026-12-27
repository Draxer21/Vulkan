package com.draxer.draxvulkan.perf;

import com.draxer.draxvulkan.VkConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Prioridades de los hilos: el de render primero, luego el servidor, y la generación de mundo (Minecraft y C2ME)
 * con lo que sobre. Así generar terreno usa todos los núcleos sin quitarle tiempo al frame.
 * Cada hilo se ajusta una sola vez. En Linux la JVM ignora las prioridades salvo que se configure.
 */
public final class ThreadBalancer {
    private static final Logger LOG = LoggerFactory.getLogger("DraxVulkan");
    private static final Set<Thread> SEEN = Collections.newSetFromMap(new WeakHashMap<>());
    private static int ticks = 0;
    private static int lowered = 0;

    private ThreadBalancer() {}

    public static int lowered() { return lowered; }

    /** Cada tick del cliente; revisa cada 5 s por si aparecieron hilos nuevos. */
    public static void tick() {
        if (ticks++ % 100 != 0) return;
        try {
            if (!VkConfig.BALANCE_THREADS.get()) return;
        } catch (Throwable notLoaded) {
            return;
        }
        ThreadGroup root = Thread.currentThread().getThreadGroup();
        while (root.getParent() != null) root = root.getParent();
        Thread[] all = new Thread[root.activeCount() + 64];
        int n = root.enumerate(all, true);
        for (int i = 0; i < n; i++) {
            Thread t = all[i];
            if (!SEEN.add(t)) continue;
            String name = t.getName().toLowerCase(Locale.ROOT);
            try {
                if (name.equals("render thread")) {
                    t.setPriority(Thread.NORM_PRIORITY + 2);
                } else if (name.equals("server thread")) {
                    t.setPriority(Thread.NORM_PRIORITY + 1);
                } else if (name.startsWith("worker-main") || name.contains("c2me")) {
                    if (t.getPriority() > Thread.NORM_PRIORITY - 2) {
                        t.setPriority(Thread.NORM_PRIORITY - 2);
                    }
                    lowered++;
                }
            } catch (Throwable e) {
                LOG.debug("ThreadBalancer: no se pudo ajustar {}", t.getName(), e);
            }
        }
    }
}
