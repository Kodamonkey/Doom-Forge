# AGENTS.md

Instrucciones para cualquier agente de IA que trabaje en este repositorio (Claude Code, Cursor, Grok Build u otro). Es la fuente de verdad. `CLAUDE.md` la importa y añade notas propias de Claude Code.

## Qué es este proyecto

**DoomForge** (identificador `doomforge`, paquete `dev.doomforge`): un mod de Minecraft Java 1.21.1 para NeoForge. Es un complemento de **Epic Fight** que añade movilidad aérea, enemigos que pelean como el jugador, zonas de niebla peligrosa y combate jugable en primera y tercera persona.

El dueño del proyecto es nuevo en el modding de Minecraft. Explica lo que haces sin dar por sabidos los términos del oficio.

## Dónde está el estado

El estado y el siguiente paso **no** se escriben aquí, para que no queden viejos:

- Qué está hecho, qué sigue y qué bloquea: `docs/context/roadmap.md`.
- Lo último que pasó: la primera entrada de `docs/context/worklog.md`.

## Qué leer y en qué orden

| Si vas a... | Lee |
|---|---|
| Entender el proyecto | `docs/context/project-brief.md` |
| Saber qué está hecho, qué sigue y qué bloquea | `docs/context/roadmap.md`, `docs/context/worklog.md` |
| Saber qué está decidido y qué sigue abierto | `docs/context/decisions.md` (antes de escribir código) |
| Escribir código | El plan vigente en `docs/superpowers/plans/` y el diseño en `docs/superpowers/specs/` |
| Tocar cualquier cosa de Epic Fight | `docs/context/epicfight-integration.md` |
| Cambiar versiones o dependencias | `docs/context/tech-stack.md` |
| Buscar el detalle de una API | `docs/context/research/` (archivos grandes: busca, no los leas enteros; lee su `README`) |

El índice completo está en `docs/context/README.md`.

## Reglas que no se negocian

1. **Un solo puente a Epic Fight.** Solo el paquete `dev.doomforge.compat.epicfight` (y sus subpaquetes) importa `yesman.epicfight.*`.
2. **Núcleo puro.** Los paquetes `core` (`dev.doomforge.mobility.core` y los de etapas futuras) no importan `net.minecraft.*`, `net.neoforged.*` ni `yesman.*`. Toda regla de juego vive ahí, con pruebas unitarias.
3. **Cliente separado.** El código de solo cliente vive en paquetes llamados `client`. Nada fuera de un paquete `client` lo referencia, con **una sola excepción**: pasar una lambda que llama al manejador de red de cliente a `PayloadRegistrar.playToClient` (no una referencia a método: ver D-028). Un servidor dedicado tiene que arrancar: `./gradlew runServer` debe llegar a `Done (`.
4. **Confirma antes de usar.** Cada llamada a Epic Fight se comprueba contra el `-sources.jar` de la versión fijada. La rama de GitHub no corresponde a la versión publicada.
5. **No copies recursos de Epic Fight.** Sus animaciones, modelos y texturas son "todos los derechos reservados". Se referencian en tiempo de ejecución; nunca entran al repositorio.
6. **Versiones fijadas.** No subas versiones de NeoForge, ModDevGradle, Gradle o Epic Fight sin registrar la decisión en `docs/context/decisions.md`. Los valores vigentes están en `docs/context/tech-stack.md`; si otro archivo dice otra cosa, manda ese.
7. **Sin mixins** salvo que el plan vigente lo pida.
8. **Nombres propios.** No uses nombres, arte ni contenido de juegos existentes.
9. **Una etapa, un plan.** Antes de escribir código de una etapa, su diseño se repasa con el dueño y se escribe su plan.

## Comandos

Existen desde que la Tarea 1 del plan de la Etapa 1 crea el proyecto Gradle.

```bash
./gradlew build          # compila y corre las pruebas unitarias
./gradlew test           # solo las pruebas unitarias
./gradlew runServer      # servidor dedicado; debe llegar a "Done (" (no termina solo)
./gradlew runClient      # abre el juego con el mod (lo usa una persona)
./gradlew runPlaytest    # un agente juega solo todas las escenas y cierra el juego (unos 8 minutos)
```

En Windows con PowerShell usa `.\gradlew` en lugar de `./gradlew`.

`runServer` no termina solo y la primera vez se detiene hasta que el dueño acepte el EULA. Cómo lo arranca y lo detiene un agente: plan de la Etapa 1, sección "Cómo arranca un agente el servidor".

`runPlaytest` usa un mundo desechable en `build/playtest`, nunca los mundos del dueño. Deja ahí `report.txt` (cada comprobación, PASS o FAIL) y una lámina de capturas por escena (`sheet-<escena>.png`), que hay que **mirar**: un PASS no dice si algo se ve mal. Con `-Pscenes=combo,dash` corre solo las escenas cuyo nombre contenga eso. Las escenas están en `src/playtest/java/dev/doomforge/playtest/`, repartidas en `Scenes.java` (combate, movilidad, hechizos de la 2a), `BodyScenes.java`, `SpellScenes.java` (gestos), `NewSpellScenes.java` (Lejanía y Convergencia), `FlowScenes.java` (encadenar espada, magia y movimiento) y `GearScenes.java`. Para juzgar un gesto usa `t.orbit(yaw, pitch, distancia)`: una cámara cercana que gira alrededor del jugador; ese código no entra en el mod publicado.

Comprobaciones de las reglas 1 a 3 (Git Bash). La primera, la segunda y la cuarta no deben imprimir nada; la tercera solo puede listar `MobilityNetwork.java`, `SorceryNetwork.java`, `CombatNetwork.java` y `AnimNetwork.java` (la excepción de la lambda de `playToClient`):

```bash
grep -rlE "^import (static )?yesman" src/main/java | grep -v "/compat/epicfight/"
grep -rlE "^import (static )?(net\.minecraft|net\.neoforged|yesman)" src/main/java | grep "/core/"
grep -rlE "^import (static )?dev\.doomforge\..*\.client\." src/main/java | grep -v "/client/"
grep -rlE "^import (static )?(net\.minecraft\.client|net\.neoforged\.neoforge\.client|com\.mojang\.blaze3d|yesman\.epicfight\.(api\.)?client)\." src/main/java | grep -v "/client/"
```

Estas búsquedas no ven nombres de clase completos escritos sin `import`; la prueba final de la regla 3 sigue siendo que `runServer` llegue a `Done (`.

Antes de dar un cambio por terminado:

- `./gradlew build` en verde y las comprobaciones de arriba limpias.
- `./gradlew runServer` hasta `Done (`, salvo que el cambio toque solo paquetes `core` o documentación.
- **Todo lo que el jugador ve o hace se prueba jugando** (regla del dueño, D-049). Cada función nueva o corregida trae su escena en `Scenes.java`; un fallo se reproduce primero en una escena. Al terminar, `./gradlew runPlaytest` completo sin fallos y las láminas miradas. El agente lo hace solo, sin pedir permiso.
- Lo que una prueba no puede juzgar (si se siente bien, si gusta, el sonido) se le pide al dueño, y solo eso.

## Convenciones

- **Idioma:** documentación en español. Código, identificadores, comentarios y mensajes de commit en inglés.
- **Commits:** estilo convencional (`feat:`, `fix:`, `chore:`, `docs:`, `test:`). Un commit por tarea del plan, que incluye los cambios de `docs/context/` de esa tarea. No hagas commit ni push si no te lo pidieron o no lo indica el plan que estás ejecutando.
- **Pruebas primero** para todo lo que viva en un paquete `core`.
- **Java 21.** Paquete raíz `dev.doomforge`.
- **Pasos marcados [Persona]** en un plan: lo que se pueda comprobar con `runPlaytest`, compruébalo así y dilo. Lo que dependa del gusto o la sensación no lo des por hecho: pídeselo al dueño, con la lista exacta.

## Trazabilidad: lo que debes dejar escrito

Este proyecto lo trabajan varios agentes en sesiones distintas. Lo que no quede escrito se pierde. Lo que deba sobrevivir entre sesiones va en `docs/context/`, no en la memoria privada de un agente.

| Cuándo | Dónde | Qué |
|---|---|---|
| Al terminar una sesión de trabajo | `docs/context/worklog.md` | Una entrada nueva al principio: qué hiciste, qué comprobaste, qué falló, qué sigue |
| Al tomar una decisión que otro agente no podría deducir | `docs/context/decisions.md` | Una entrada con fecha, decisión, razón y quién la tomó |
| Cuando el dueño aprueba o confirma algo | `docs/context/decisions.md` y `roadmap.md` | El estado de la decisión y lo que desbloquea |
| Al confirmar o desmentir un dato de Epic Fight | `docs/context/epicfight-integration.md` | Muévelo a "Verificado en el workspace" o corrígelo |
| Al terminar una tarea o etapa | `docs/context/roadmap.md` | Actualiza el estado. Esta tabla manda sobre las casillas del plan |
| Al cambiar una versión | `docs/context/tech-stack.md` | El valor nuevo y la fecha |

Niveles de certeza. Usa siempre uno de estos al escribir un dato técnico:

| Etiqueta | Significa |
|---|---|
| **leído** | Visto en código fuente, documentación o la rama de GitHub |
| **coincide con el sources.jar** | Comparado con el código exacto de la versión fijada de Epic Fight, sin compilar |
| **comprobado** | Compilado o visto correr en este workspace |

Otras reglas de escritura:

- No borres decisiones antiguas: márcalas como reemplazadas y enlaza la nueva.
- Si algo de estos archivos resulta falso, corrígelo en el momento.

## Lo que un agente no hace aquí

- Aceptar el EULA de Minecraft. Lo acepta el dueño editando `run/eula.txt`.
- Publicar el mod en Modrinth o CurseForge.
- Cambiar el identificador del mod (`mod_id`) una vez que exista código.
- Descargar archivos sin permiso del dueño. Las dependencias que resuelve Gradle no cuentan.
