package com.draxer.draxvulkan.perf;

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
        if (ticks == 100) run(server, "gamemode spectator @a", "tp @a 0 120 0 0 35");
        if (ticks == 200) {
            for (int i = 0; i < 300; i++) {
                run(server, "execute at @p run summon minecraft:cow " + "~" + (i % 20 * 2 - 20) + " ~ ~" + (45 + i / 20 * 2)
                        + " {PersistenceRequired:1b}");
            }
        }
        if (ticks > 200 && ticks < 900 && ticks % 40 == 0) {
            run(server, "execute at @p run particle minecraft:cloud ~ ~ ~20 4 4 4 0 600 force");
        }
        if (ticks % 100 == 0) {
            LOG.info("t={} fps={} nivel={} mspt={} nivelMobs={} saltadas: entidades={} bloques={} particulas={} "
                            + "pensar={} empujar={} hilos={}", ticks, mc.getFps(), FrameGovernor.level(),
                    MobThrottle.mspt(), MobThrottle.level(), RenderBudget.skippedEntities,
                    RenderBudget.skippedBlockEntities, RenderBudget.skippedParticles, MobThrottle.skippedThinks,
                    MobThrottle.skippedPushes, ThreadBalancer.lowered());
        }
        if (ticks == 1000) {
            LOG.info("SELFTEST OK");
            mc.stop();
        }
    }

    private static void run(MinecraftServer server, String... commands) {
        server.execute(() -> {
            for (String c : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c);
            }
        });
    }
}
