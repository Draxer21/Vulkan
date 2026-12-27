package com.draxer.draxvulkan.perf;

import com.draxer.draxvulkan.VkConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Prueba automática para GitHub Actions. Solo corre con -Ddraxvulkan.selftest=true. */
public final class SelfTest {
    private static final boolean ON = Boolean.getBoolean("draxvulkan.selftest");
    private static final Logger LOG = LoggerFactory.getLogger("DraxSelfTest");
    private static int ticks = 0;

    private SelfTest() {}

    public static void tick() {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || server == null) return;
        ticks++;
        // Los últimos 300 ticks se dejan sin "entrada" para probar el límite por inactividad.
        if (ticks < 1800) mc.getFramerateLimitTracker().onInputReceived();
        // Carga: 1500 vacas en tierra a más de 45 bloques. Se compara el servidor sin y con ahorro de mobs.
        if (ticks == 100) {
            VkConfig.THROTTLE_MOBS.set(false);
            run(server, "gamemode spectator @a", "gamerule minecraft:spawn_mobs false", "tp @a 0 120 0 0 35");
        }
        if (ticks == 200) {
            for (int i = 0; i < 1500; i++) {
                run(server, "execute positioned " + (i % 50 - 25) + " 200 " + (45 + i / 50)
                        + " positioned over motion_blocking run summon minecraft:cow ~ ~ ~ {PersistenceRequired:1b}");
            }
        }
        if (ticks == 700) measure("servidor SIN ahorro");
        if (ticks == 701) VkConfig.THROTTLE_MOBS.set(true);
        if (ticks == 1200) measure("servidor CON ahorro");
        // Mirar al cielo da FPS de sobra: sirve para comprobar el límite.
        if (ticks == 1201) {
            VkConfig.LIMIT_FPS.set(false);
            run(server, "kill @e[type=minecraft:cow]", "tp @a 0 300 0 0 -90");
        }
        if (ticks == 1500) measure("cielo SIN límite");
        if (ticks == 1501) {
            VkConfig.LIMIT_FPS.set(true);
            VkConfig.FPS_TARGET.set(30);
        }
        if (ticks == 1700) measure("cielo con objetivo 30");
        if (ticks == 1701) VkConfig.FPS_TARGET.set(0);
        if (ticks == 3290) {
            measure("inactivo 30 FPS, objetivo automático");
            if (mc.getFps() <= 32 && FrameGovernor.level() > 0) LOG.error("FALLO: recorta calidad estando limitado por inactividad");
        }
        if (ticks > 200 && ticks < 700 && ticks % 40 == 0) {
            run(server, "execute at @p run particle minecraft:cloud ~ ~ ~20 4 4 4 0 600 force");
        }
        if (ticks % 100 == 0) {
            LOG.info("t={} fps={} nivel={} mspt={} nivelMobs={} saltadas: entidades={} bloques={} particulas={} "
                            + "pensar={} empujar={} hilos={}", ticks, mc.getFps(), FrameGovernor.level(),
                    MobThrottle.mspt(), MobThrottle.level(), RenderBudget.skippedEntities,
                    RenderBudget.skippedBlockEntities, RenderBudget.skippedParticles, MobThrottle.skippedThinks,
                    MobThrottle.skippedPushes, ThreadBalancer.lowered());
        }
        if (ticks == 3300) {
            LOG.info("SELFTEST OK");
            mc.stop();
        }
    }

    private static void measure(String what) {
        LOG.info("MEDIDA {}: fps={} mspt={} nivelMobs={}", what, Minecraft.getInstance().getFps(),
                MobThrottle.mspt(), MobThrottle.level());
    }

    private static void run(MinecraftServer server, String... commands) {
        server.execute(() -> {
            for (String c : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c);
            }
        });
    }
}
