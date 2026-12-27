# Drax Vulkan 0.4.0 (Minecraft 26.2 · NeoForge)

Mod solo de cliente que mejora el uso del backend **Vulkan** que trae Minecraft desde 26.2.

## Qué hace

| Área | Función |
|---|---|
| Diagnóstico | HUD con **F8**: backend activo, GPU, tipo (dedicada/integrada), driver, FPS, 1 % bajos, pico de frame, **uso real de VRAM** (VK_EXT_memory_budget) y gráfico de tiempos de frame |
| GPU | `/draxvulkan gpus` lista todas las GPU Vulkan. `/draxvulkan gpu <n> env` genera las variables del cargador Vulkan/Mesa para el launcher. `/draxvulkan gpu <n> windows` guarda la preferencia de GPU de Windows para tu Java |
| Estabilidad | **CrashGuard**: si el juego se cierra mal N veces seguidas con Vulkan (por defecto 2), deja OpenGL para el siguiente inicio y te avisa |
| Compatibilidad | Escanea los mods instalados buscando llamadas directas a OpenGL (no dibujan nada o crashean con Vulkan) y avisa al entrar al mundo. Lista de mods con problemas conocidos (Voxy, Distant Horizons antiguo, etc.) |
| Arreglo | Desactiva la pantalla de carga temprana de NeoForge en `fml.toml` cuando usas Vulkan (causa congelamientos al arrancar) |
| Rendimiento | **Modo de presentación** (mixin en `GpuSurface.configure`): SMART usa MAILBOX con vsync apagado (sin tearing) y FIFO_RELAXED con vsync encendido (sin caídas a 30 FPS). `/draxvulkan present <modo>` lo cambia en vivo |
| Rendimiento | **Precompilación de pipelines**: compila en segundo plano (máx. ~4 ms por tick) todos los `RenderPipelines` de vanilla para evitar tirones la primera vez que algo aparece; se repite tras recargar recursos |
| GPU | **Selección real de GPU** (mixin en `VulkanBackend.isDeviceSuitable`): `/draxvulkan gpu <n>` o `gpu auto`, se aplica al reiniciar |
| Cambio de API | **Reinicio rápido**: botón en Video o `/draxvulkan switch [vulkan|opengl]`. Guarda, cierra y vuelve a abrir el juego con los mismos argumentos, entrando directo al mismo mundo o servidor (Quick Play) |
| OpenGL | **Vsync adaptativo** (swap interval -1, si el driver soporta `*_EXT_swap_control_tear`) con presentMode SMART. La precompilación de pipelines también funciona en OpenGL |
| Ritmo estable | **Gobernador**: persigue un objetivo de FPS (`/draxvulkan fps <auto\|n>`, por defecto los Hz del monitor). Si no llega, recorta por niveles entidades, bloques-entidad y partículas lejanas; si recortar no ayuda, lo deshace |
| Exploración | **Dosificación de chunks**: recibe los chunks nuevos en tandas que caben en el frame |
| Mobs | Si el servidor integrado pasa de 25 ms por tick, los mobs lejanos y sin objetivo piensan menos seguido (nunca jefes, montados, con correa o con nombre) |
| CPU | **Prioridad de hilos**: render primero, generación de mundo (Minecraft y C2ME) con lo que sobre |
| Comparar | `/draxvulkan bench [segundos]`: FPS promedio, 1 % y 0,1 % bajos y pico; guarda el resultado por API y compara Vulkan contra OpenGL |
| Otros | `/draxvulkan backend <vulkan|opengl|default>` · `/draxvulkan dump` (ahora también vuelca el backend OpenGL) |

Configuración: Mods → Drax Vulkan → Config (o `config/draxvulkan-client.toml`).

## Ritmo estable: con qué usarlo

Está hecho para ir **encima** de Sodium, Lithium, C2ME y ScalableLux, no para reemplazarlos. `/draxvulkan ritmo` dice cuáles faltan. Todo se puede apagar en la sección `ritmo` de la configuración.

Granjas de mobs: con el servidor muy cargado (más de 35 ms por tick) los mobs lejanos se empujan menos seguido, lo que puede frenar granjas que dependan de eso. Se desactiva con `throttleMobs = false`.

## Compilar

1. Copia `gradle/`, `gradlew` y `gradlew.bat` de tu proyecto FactoryCraft 26.2.
2. Ajusta en `gradle.properties` el valor `neo_version`, y en `build.gradle` la versión de `net.neoforged.moddev`, a los mismos que usas en FactoryCraft.
3. `./gradlew build` → `build/libs/DraxVulkan-0.1.0+mc26.2.jar`

O súbelo a un repositorio de GitHub: el workflow `.github/workflows/build.yml` lo compila y deja el .jar como artefacto.

## Notas
- `VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT` es una constante que el compilador incrusta en el código de Mojang: no se puede cambiar desde un mod sin reescribir esas clases.
- El escáner de compatibilidad separa los mods con OpenGL directo de los que solo tienen rutas OpenGL alternativas (detectan el backend). Sodium 0.9+ se considera compatible.
