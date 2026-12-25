# La saga, paso 1: la Arena A. Plan

> **Para agentes:** cada tarea la hace un agente en su propia copia del repositorio. El asistente principal une las ramas, juega todo junto y encarga la revisión.

**Meta:** una sala, una espada y quince minutos para saber si el nuevo combate da ganas de repetir. Nada más de la saga se construye encima antes de que el dueño la juegue.

**Diseño:** `docs/superpowers/specs/saga/nucleo.md` (manda) y `nucleo-arena.md` (alcance, clases, poses, sala y escenas de la Arena). Los números están allí y aquí no se repiten.

**Autorización:** "sigue hasta terminar el diseño y el plan completo; una vez lo termines comienza el desarrollo nomas" (dueño, 2026-12-25; D-069).

## Reglas para todas las tareas

- Las de `AGENTS.md`: `core` puro y con la prueba antes que el código (vista fallar), cliente solo en paquetes `client`, sin mixins, cada llamada a Minecraft confirmada en las fuentes, inglés en código y commits.
- **`combat.newCore` apagado no cambia ni un tick.** Todas las pruebas y escenas de hoy pasan sin tocarlas.
- Las listas que viajan por red o se guardan solo crecen al final.
- Un commit por tarea. Nadie sube nada, acepta el EULA ni corre `runServer`: eso lo hace el asistente principal al unir.
- Como mucho dos juegos abiertos a la vez en el computador, sumando todos los agentes.

## Tareas

| # | Rama | Qué | Depende de |
|---|---|---|---|
| 1 | `arena/core` | Interruptor `ServerConfig.newCore()`. En `core`: `MoveSpec`, `MoveTable`, `StrikeChoice`, `CutMatrix`, `ShiftOrder`, `UseOrder`, `Push`, `PerfectStep`; `GuardState` con premio justo; `BlowShape.from` y `above`; `ComboState` con compás, deuda y lugar. Cada casilla y fila que la Arena trae, con su prueba | – |
| 2 | `arena/draw` | `DrawClock`; pausa, cámara y silbido con sus dos ajustes; mezcla por clip y giros de más de 180°; los tres gestos en `tools/player_clips.py` y sus clips | – |
| 3 | `arena/room` | `runArena`, la sala, el panel, las cinco estaciones, `MasterKnight`, carteles en español | – |
| 4 | `arena/moves` | Rodar con la caja baja; golpe de dash y de rodar; compás, matriz y pulsación con su paquete final, en cliente y servidor; brillo del filo | 1, 2 |
| 5 | `arena/defence` | Parry justo, crítico directo, paso justo, orden de defensas, barrido alto; ranuras X y C | 1; se une después de la 4 |
| 6 | `saga` | Escenas `ArenaScenes`, medidas de antes y de ahora, láminas miradas, correcciones | 3, 4, 5 |
| 7 | `saga` | Revisión de toda la rama por agentes que no la escribieron; correcciones; partida completa; servidor | 6 |

## Alto: juega el dueño

Con la sala lista se le entrega `.\gradlew runArena` y las once preguntas de `nucleo.md` que tocan a la Arena A. Se sigue si 1, 2, 3 y 10 son sí.
