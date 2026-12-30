# AGENTS.md

Instrucciones para cualquier agente de IA que trabaje en este repositorio (Claude Code, Cursor, Grok Build u otro). Es la fuente de verdad. `CLAUDE.md` la importa y añade notas propias de Claude Code.

## Qué es este proyecto

**DoomForge** (identificador `doomforge`, paquete `dev.doomforge`): un mod de Minecraft Java 1.21.1 para NeoForge, con peleas estilo souls que se ganan con movimiento, espada y magia.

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
| Cambiar versiones o dependencias | `docs/context/tech-stack.md` |
| Buscar el detalle de una API | `docs/context/research/` (archivos grandes: busca, no los leas enteros; lee su `README`) |

El índice completo está en `docs/context/README.md`.

## Reglas que no se negocian

1. **Sin Epic Fight.** El mod no depende de él (D-045, D-063). Nada lo importa ni lo declara.
2. **Núcleo puro.** Los paquetes `core` (`dev.doomforge.mobility.core` y los de etapas futuras) no importan `net.minecraft.*` ni `net.neoforged.*`. Toda regla de juego vive ahí, con pruebas unitarias.
3. **Cliente separado.** El código de solo cliente vive en paquetes llamados `client`. Nada fuera de un paquete `client` lo referencia, con **una sola excepción**: pasar una lambda que llama al manejador de red de cliente a `PayloadRegistrar.playToClient` (no una referencia a método: ver D-028). Un servidor dedicado tiene que arrancar: `./gradlew runServer` debe llegar a `Done (`.
4. **Confirma antes de usar.** Cada llamada a Minecraft o NeoForge se comprueba contra `build/moddev/artifacts/neoforge-21.1.268-sources.jar`.
5. **No copies recursos de otros mods ni juegos.** Ni animaciones, ni modelos, ni texturas, ni sonidos: nunca entran al repositorio.
6. **Versiones fijadas.** No subas versiones de NeoForge, ModDevGradle o Gradle sin registrar la decisión en `docs/context/decisions.md`. Los valores vigentes están en `docs/context/tech-stack.md`; si otro archivo dice otra cosa, manda ese.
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
./gradlew runPlaytest    # un agente juega solo todas las escenas y cierra el juego (cerca de una hora; con dos juegos a la vez, unos 30 minutos)
./gradlew runPlaytest -Pworld=samples/worlds/vhal-dead   # abre una copia de un mundo de la primera versión y comprueba que nada se perdió
./gradlew runArena       # abre una sala para probar el combate nuevo, con los controles del dueño (lo usa una persona)
```

En Windows con PowerShell usa `.\gradlew` en lugar de `./gradlew`.

`runServer` no termina solo y la primera vez se detiene hasta que el dueño acepte el EULA. Cómo lo arranca y lo detiene un agente: plan de la Etapa 1, sección "Cómo arranca un agente el servidor".

`runPlaytest` usa un mundo desechable en `build/playtest`, nunca los mundos del dueño. Deja ahí `report.txt` (cada comprobación, PASS o FAIL) y una lámina de capturas por escena (`sheet-<escena>.png`), que hay que **mirar**: un PASS no dice si algo se ve mal. Con `-Pshare=1/2` juega solo la primera mitad de las escenas, en `build/playtest-1`: dos juegos a la vez tardan la mitad (espera a que el primero haya arrancado para lanzar el segundo). Con `-Pscenes=combo,dash` corre solo las escenas cuyo nombre contenga eso. Con `-Pworld=<carpeta>` abre una copia de un mundo guardado y comprueba que nada se perdió (`OldWorldScenes.java`); el original solo se lee (ver "Mundos de muestra"). No le pases nunca un mundo del dueño. Con `-Pterrain=<semilla>` abre un mundo normal, con sus estructuras, y juega solo las escenas marcadas con `Scene.inTerrain()`. Las escenas están en `src/playtest/java/dev/doomforge/playtest/`, repartidas en `Scenes.java` (combate, movilidad, hechizos de la 2a), `BodyScenes.java`, `SpellScenes.java` (gestos), `NewSpellScenes.java` (Lejanía y Convergencia), `FlowScenes.java` (encadenar espada, magia y movimiento), `GearScenes.java`, `StaminaScenes.java` `DefenseScenes.java` (qué defensa responde), `GuardScenes.java` (guardia, parry, crítico), `FoeScenes.java` (enemigos que avisan), `MoveScenes.java` (pared, planeo, impulso, cámara), `ProgressScenes.java` (fragua y árbol), `MurkScenes.java` (la Bruma), `GraveScenes.java` (lápida y mapa), `ArmsScenes.java` (picada, Filo arcano, armas de guardián), `BestiaryScenes.java` (mobs de la Bruma), `RivalScenes.java`, `RuinScenes.java`, `DungeonScenes.java`, `DeepScenes.java` (la Fragua Honda, Vhal y el final), `FightScenes.java` (peleas corregidas en la revisión), `SwornScenes.java` (Oren e Ysra), `GuardianScenes.java` (Gorm), `PathScenes.java` (el camino: Ascua guía, marcas, consejos, logros), `TieScenes.java` (dos partes juntas), `GuideScenes.java` (la guía), `TwinBlades*Scenes.java` (Hojas gemelas: árbol, formas, gestos, enemigos, fallos corregidos y con el núcleo nuevo) y, para el núcleo nuevo (`combat.newCore`), `ImpactScenes.java` (pausa, cámara y gestos), `MeasureScenes.java` (medidas 1, 2, 8 y 15 del núcleo, con las reglas de hoy y con las nuevas), `ArenaMoveScenes.java` (compás, rodar, golpes de dash y de rodar), `ArenaDefenceScenes.java` (parry justo, crítico directo, paso justo, hechizos a mano), `ArenaDelayScenes.java` (con retraso de red) y `ArenaRoomScenes.java` (la sala de `runArena`). Para juzgar un gesto usa `t.orbit(yaw, pitch, distancia)`: una cámara cercana que gira alrededor del jugador; ese código no entra en el mod publicado.

**Mundos de muestra.** En `samples/worlds/` hay tres mundos guardados por la primera versión (`main`, `ad15e10`): `no-guardians` (sin guardianes vencidos), `only-oren` (solo Oren) y `vhal-dead` (los tres guardianes y Vhal). Son el mismo camino en tres momentos, con inventario, árbol, dos fraguas, mapa, lápida y un caballero que espera. **Todo cambio que toque lo que se guarda los juega los tres,** uno por vez, con `-Pworld=samples/worlds/<nombre>` (entre uno y dos minutos cada uno). Cada carpeta tiene `world.zip` (el mundo recortado) y `saved.snbt` (lo que esa versión decía que había). El robot descomprime una copia, la abre dos veces y compara parte por parte (`WorldRecord.java`): lo guardado tiene que seguir ahí; lo nuevo se admite, salvo en inventario, cofre de Ender y sellos. También daña a propósito la partida abierta y exige que la comparación lo note, y mira que ningún guardián vencido haya vuelto. No los rehagas ni los edites para que una prueba pase: si una falla, se perdió algo. Al cerrar una entrega se guarda una muestra nueva, con otro nombre: `tools/samples/SampleScenes.java` es la escena que las fabrica (su cabecera dice los pasos; está fuera de `src` y no se compila) y `python tools/pack_world.py <carpeta con world/ y saved.snbt> samples/worlds/<nombre>` las empaqueta. Cualquier otra carpeta con un mundo suelto sigue abriéndose como antes (escena `old-world-open`, que espera el mundo de `build/old-world`).

Comprobaciones de las reglas 1 a 3: `bash tools/check-rules.sh` las corre todas y falla si algo no cumple; GitHub Actions lo hace en cada push. Si una red nueva usa la excepción de la lambda, añádela también ahí. Son estas (Git Bash). La primera, la segunda y la cuarta no deben imprimir nada; la tercera solo puede listar `MobilityNetwork.java`, `SorceryNetwork.java`, `CombatNetwork.java`, `AnimNetwork.java`, `MurkNetwork.java`, `ProgressNetwork.java`, `RuinNetwork.java` y `DeepNetwork.java` (la excepción de la lambda de `playToClient`):

```bash
grep -rliE "yesman|epic.?fight" src build.gradle gradle.properties
grep -rlE "^import (static )?(net\.minecraft|net\.neoforged)" src/main/java | grep "/core/"
grep -rlE "^import (static )?dev\.doomforge\..*\.client\." src/main/java | grep -v "/client/"
grep -rlE "^import (static )?(net\.minecraft\.client|net\.neoforged\.neoforge\.client|com\.mojang\.blaze3d)\." src/main/java | grep -v "/client/"
```

Estas búsquedas no ven nombres de clase completos escritos sin `import`; la prueba final de la regla 3 sigue siendo que `runServer` llegue a `Done (`.

**Publicar una versión** (solo si el dueño lo pide): con todo ya unido a `main`, la rama de producción, sube `mod_version` en `gradle.properties`, haz commit en `main`, súbelo, y sube la etiqueta `v` más ese número (`v0.1.0`). GitHub Actions compila, prueba y crea la release con el `.jar` y, si el dueño ya puso su clave, lo sube a CurseForge (D-100, `.github/workflows/build.yml`).

Antes de dar un cambio por terminado:

- `./gradlew build` en verde y las comprobaciones de arriba limpias.
- `./gradlew runServer` hasta `Done (`, salvo que el cambio toque solo paquetes `core` o documentación.
- **Todo lo que el jugador ve o hace se prueba jugando** (regla del dueño, D-049). Cada función nueva o corregida trae su escena en `Scenes.java`; un fallo se reproduce primero en una escena. En cada cambio, antes de unirlo a `saga`, se juegan las escenas tocadas y las de su mismo sistema (`-Pscenes=`, `-Ptags=`), sin fallos y con sus láminas miradas; `./gradlew runPlaytest` completo, con todas las láminas miradas, corre al cerrar cada entrega (D-080). Lo que quede sin jugar o en duda se anota en `docs/context/pendientes-prueba-final.md`. El agente lo hace solo, sin pedir permiso.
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
| Al confirmar o desmentir un dato de Minecraft o NeoForge | `docs/context/tech-stack.md` | Anótalo en "Comprobado en el workspace" o corrígelo |
| Al terminar una tarea o etapa | `docs/context/roadmap.md` | Actualiza el estado. Esta tabla manda sobre las casillas del plan |
| Al cambiar una versión | `docs/context/tech-stack.md` | El valor nuevo y la fecha |

Niveles de certeza. Usa siempre uno de estos al escribir un dato técnico:

| Etiqueta | Significa |
|---|---|
| **leído** | Visto en código fuente, documentación o la rama de GitHub |
| **coincide con el sources.jar** | Comparado con las fuentes de NeoForge 21.1.268 (`build/moddev/artifacts/`), sin compilar |
| **comprobado** | Compilado o visto correr en este workspace |

Otras reglas de escritura:

- No borres decisiones antiguas: márcalas como reemplazadas y enlaza la nueva.
- Si algo de estos archivos resulta falso, corrígelo en el momento.

## Lo que un agente no hace aquí

- Aceptar el EULA de Minecraft. Lo acepta el dueño editando `run/eula.txt`.
- Publicar el mod en Modrinth o CurseForge. Una etiqueta de versión ya lo hace en CurseForge: no la subas sin que el dueño la pida.
- Cambiar el identificador del mod (`mod_id`) una vez que exista código.
- Descargar archivos sin permiso del dueño. Las dependencias que resuelve Gradle no cuentan.
