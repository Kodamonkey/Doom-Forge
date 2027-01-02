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
./gradlew runPlaytestPair # dos juegos a la vez, con un jugador cada uno: las escenas "pair" (unos 2 minutos)
./gradlew runArena       # abre una sala para probar el combate nuevo, con los controles del dueño (lo usa una persona)
```

En Windows con PowerShell usa `.\gradlew` en lugar de `./gradlew`.

`runServer` no termina solo y la primera vez se detiene hasta que el dueño acepte el EULA. Cómo lo arranca y lo detiene un agente: plan de la Etapa 1, sección "Cómo arranca un agente el servidor".

`runPlaytest` usa un mundo desechable en `build/playtest`, nunca los mundos del dueño. El juego se abre sin ventana (`src/hidden`, D-098): no quita el ratón ni el teclado a quien usa el ordenador, y así tiene que seguir. Deja ahí `report.txt` (cada comprobación, PASS o FAIL) y una lámina de capturas por escena (`sheet-<escena>.png`), que hay que **mirar**: un PASS no dice si algo se ve mal. Con `-Pshare=1/2` juega solo la primera mitad de las escenas, en `build/playtest-1`: dos juegos a la vez tardan la mitad (espera a que el primero haya arrancado para lanzar el segundo). Con `-Pscenes=combo,dash` corre solo las escenas cuyo nombre contenga eso. Con `-Ptags=altura,c1` corre solo las que llevan esas etiquetas: vale cualquiera de las del mismo tipo y hace falta una de cada tipo, y se puede unir a `-Pscenes`, `-Pshare` y `-Pterrain` (lista abajo). Con `-Pworld=<carpeta>` abre una copia de un mundo guardado y comprueba que nada se perdió (`OldWorldScenes.java`); el original solo se lee (ver "Mundos de muestra"). No le pases nunca un mundo del dueño. Con `-Pcore=new` enciende `combat.newCore` en todas las escenas que no digan otra cosa, para ver los gestos de siempre con el núcleo nuevo (algunas comprobaciones escritas para el combate de antes fallan así, y es normal). Con `-Pspeed=4` el juego del robot vive cuatro veces más rápido (`Pace.java`): los mismos ticks y las mismas comprobaciones en mucho menos tiempo. Las escenas que miden milisegundos o retraso de red, y el duelo con Gorm, siguen a la suya. Lo que falla con prisa sale como `HURRIED` y el robot lo repite solo, justo después y a velocidad normal: solo cuenta como fallo (`FAIL`) lo que falla también así. Úsalo mientras construyes y al unir (D-099); la partida que cierra una entrega va a velocidad normal. Con `-Pterrain=<semilla>` abre un mundo normal, con sus estructuras, y juega solo las escenas marcadas con `Scene.inTerrain()`. Las escenas están en `src/playtest/java/dev/doomforge/playtest/`, repartidas en `Scenes.java` (combate, movilidad, hechizos de la 2a), `BodyScenes.java`, `SpellScenes.java` (gestos), `NewSpellScenes.java` (Lejanía y Convergencia), `FlowScenes.java` (encadenar espada, magia y movimiento), `GearScenes.java`, `StaminaScenes.java` `DefenseScenes.java` (qué defensa responde), `GuardScenes.java` (guardia, parry, crítico), `FoeScenes.java` (enemigos que avisan), `SweepScenes.java` (barridos altos, dibujo del golpe, amago, y qué hacen los enemigos si estás detrás o en alto), `CandleScenes.java` (los tres soldados de la vela: golpes, arquero, campana y Ascua), `FaceOffScenes.java` (el Cara a cara), `MoveScenes.java` (pared, planeo, impulso, cámara), `ProgressScenes.java` (fragua y árbol), `MurkScenes.java` (la Bruma), `GraveScenes.java` (lápida y mapa), `ArmsScenes.java` (picada, Filo arcano, armas de guardián), `BestiaryScenes.java` (mobs de la Bruma), `RivalScenes.java`, `RuinScenes.java`, `DungeonScenes.java`, `DeepScenes.java` (la Fragua Honda, Vhal y el final), `FightScenes.java` (peleas corregidas en la revisión), `SwornScenes.java` (Oren e Ysra), `GuardianScenes.java` (Gorm), `PathScenes.java` (el camino: Ascua guía, marcas, consejos, logros), `TieScenes.java` (dos partes juntas), `GuideScenes.java` (la guía), `SagaScenes.java` (lo que guarda y enseña la saga, y las muestras de mundos viejos con ella puesta), `PlaceScenes.java` (la dimensión de los lugares: entrar, salir por cada vía y lo que no se puede hacer dentro), `LessonScenes.java` (las lecciones del Molde: las cinco de principio a fin, fallarlas, probar un nodo del árbol y que todo lo prestado vuelva por cada salida; `Pupil.java` juega de alumno, bien o mal a propósito), `FolkScenes.java` (el cuerpo de los vecinos, que nada hiere ni empuja), `PeopleScenes.java` (Zarza y Yesca: su día, que no estorban y que no se pierden), `StoryScenes.java` (el motor de escenas: líneas sin ventana y escenas que se dejan a medias), `TwinBlades*Scenes.java` (Hojas gemelas: árbol, formas, gestos, enemigos, fallos corregidos y con el núcleo nuevo) y, para el núcleo nuevo (`combat.newCore`), `ImpactScenes.java` (pausa, cámara y gestos), `MeasureScenes.java` (medidas 1, 2, 8 y 15 del núcleo, con las reglas de hoy y con las nuevas), `ArenaMoveScenes.java` (compás, rodar, golpes de dash y de rodar), `ArenaAirScenes.java` (levantar, golpes en el aire, azote y rodar al caer), `StanceScenes.java` (posturas de los pies: deslizarse, la picada y lo que la corta, y la medida 5), `LedgeScenes.java` (cornisas y muros bajos: hasta dónde se sube, colgarse y pelear colgado, pasar obstáculos, un minuto junto a un muro sin agarrarse, y la Torre con sus velos), `ArenaDefenceScenes.java` (parry justo, crítico directo, paso justo, hechizos a mano), `SwordScenes.java` (reglas de la espada: secuencias, respuesta tras un parry, tajo bajo, avance, Convergencia y elegir X y C), `ActScenes.java` (cada cosa que hace un jugador se cuenta una sola vez, también con retraso y con dos juegos), `ArenaDelayScenes.java` (con retraso de red en un solo juego), `PairScenes.java` (dos juegos), `WaitScenes.java` (dos juegos: los golpes que esperan a quien juega con retraso; `Reflex.java` responde en el juego de cada uno por lo que ve ahí), `LayerScenes.java` (pies y manos a la vez) y `ArenaRoomScenes.java` (la sala de `runArena`) y, para el sigilo (`stealth.world`), `ShadowScenes.java` (ver, oír, dudar, gritar y buscar) y `BreathScenes.java` (el Aliento: soplar apaga braseros y ciega, callar quita los pasos, y lo que cuesta). Para juzgar un gesto usa `t.orbit(yaw, pitch, distancia)`: una cámara cercana que gira alrededor del jugador; ese código no entra en el mod publicado.

`runPlaytestPair` juega las escenas marcadas `pair`, que `runPlaytest` deja fuera: lo que un solo juego no puede enseñar, como el retraso de verdad, ver a otro jugador o que el servidor expulse a quien flota. El primer juego abre su mundo solo dentro de este ordenador, sin pedir cuenta ni EULA y sin permitir volar, y arranca él mismo el segundo, que entra como `Second`. Cada uno usa hasta 2 GB de memoria, más lo de fuera del montón: cuenta como dos juegos abiertos. Admite `-Pscenes` y `-Ptags`. El informe y las láminas quedan en `build/playtest-pair` (las capturas del segundo se llaman `other-...`) y el registro del segundo, en `build/playtest-pair-guest/output.txt`. Si uno de los dos se cierra, se cuelga o no llega a entrar, la partida falla diciendo cuál y no deja ninguno abierto. Si lo que muere de golpe es el primero, no hay informe: en las dos tareas, el de la partida anterior se borra al arrancar.

En una escena `pair`, `t.other()` es el segundo jugador (`Other.java`):

- `t.other().play(o -> o.tap(MobilityKeys.DASH))` hace algo en su juego en su tick siguiente, con las mismas palabras que para el primero; `t.other().ask(o -> o.player().getX())` espera la respuesta. Lo que va dentro viaja al otro juego: no puede usar campos de la escena ni entidades, solo números y textos.
- `t.other().server(p -> ...)` es ese jugador en el servidor, y `t.other().seen()`, cómo lo ve el primero.
- `t.delay(ticks)` retrasa lo suyo esos ticks **en cada sentido**, así que ida y vuelta es el doble. `t.delay(ida, vuelta)` pone uno distinto a lo que hace y a lo que le cuentan. Cada escena empieza en 0. El primer jugador nunca tiene retraso: juega donde está el servidor.
- Los ajustes del servidor solo viajan al entrar: una escena que ponga `ArenaSettings.newCore(true)` lo pone también en el otro con `play`.
- Al acabar cada escena se comprueba que el segundo sigue dentro; la que espera que lo echen o que muera llama antes a `t.other().mayLeave()`.

**Etiquetas de las escenas** (`Scene.tags(...)`; la lista y sus reglas, en `core/SceneTags.java`). Cada escena lleva un sistema y un capítulo, y si toca, marcas. Lo normal del archivo se pone al final de su `all()` con `Scene.tagged(sistema, capítulo, escenas)`; la que sea distinta lo dice con `.tags(...)`. Si a una sola le falta el sistema o el capítulo, `runPlaytest` no juega nada y falla. `SceneFilesTest` lo avisa ya en `./gradlew test`, sin abrir el juego, y también si un archivo `*Scenes.java` nuevo no está en la lista de `Playtest.start()`. La partida falla también con una etiqueta o una parte (`-Pshare`) que no existe y cuando `-Pscenes`, `-Ptags`, `-Pterrain` o la parte no dejan ninguna escena que jugar (también si se le pide por su nombre una `pair` a `runPlaytest`). Sirven para repetir rápido mientras se construye; no sustituyen a la partida completa (D-049).

| Tipo | Etiqueta | Qué va ahí |
|---|---|---|
| Sistema | `core` | Combate: espada, guardia, parry, crítico, dash, rodar, picada, estamina, hechizos, cámara |
| | `cuerpo` | Cómo se ve un gesto o un arma en la mano |
| | `altura` | Pared, planeo, doble salto y lo que se hace en el aire para moverse |
| | `sombra` | Sigilo: lo que los enemigos ven y oyen, con `stealth.world` puesto |
| | `poder` | Árbol, fragua, frasco, temple, equipo, armas de guardián |
| | `enemigos` | Mobs de Minecraft, de la Bruma y rivales |
| | `jefes` | Oren, Ysra, Gorm y Vhal |
| | `gente` | Vecinos y amigos |
| | `mundo` | Bruma, ruinas, Fragua Honda, lápida, mapa, viaje entre fraguas, mundos guardados, lugares de la saga |
| | `historia` | El camino, los consejos, la guía y lo que la saga guarda y cuenta |
| | `red` | Lo mismo con retraso de red |
| Capítulo | `c0` | Lo de hoy, con `combat.newCore` quitado |
| | `c1` a `c6` | Lo que añade cada capítulo de la saga; `c1` incluye todo lo que se juega con `combat.newCore` puesto |
| Marca | `pair` | Necesita dos juegos: solo la juega `runPlaytestPair` |
| | `base` | Reservada por el plan; aún sin escenas |

**Mundos de muestra.** En `samples/worlds/` hay tres mundos guardados por la primera versión (`main`, `ad15e10`): `no-guardians` (sin guardianes vencidos), `only-oren` (solo Oren) y `vhal-dead` (los tres guardianes y Vhal). Son el mismo camino en tres momentos, con inventario, árbol, dos fraguas, mapa, lápida y un caballero que espera. **Todo cambio que toque lo que se guarda los juega los tres,** uno por vez, con `-Pworld=samples/worlds/<nombre>` (entre uno y dos minutos cada uno). Cada carpeta tiene `world.zip` (el mundo recortado) y `saved.snbt` (lo que esa versión decía que había). El robot descomprime una copia, la abre dos veces y compara parte por parte (`WorldRecord.java`): lo guardado tiene que seguir ahí; lo nuevo se admite, salvo en inventario, cofre de Ender y sellos. También daña a propósito la partida abierta y exige que la comparación lo note, y mira que ningún guardián vencido haya vuelto. No los rehagas ni los edites para que una prueba pase: si una falla, se perdió algo. Al cerrar una entrega se guarda una muestra nueva, con otro nombre: `tools/samples/SampleScenes.java` es la escena que las fabrica (su cabecera dice los pasos; está fuera de `src` y no se compila) y `python tools/pack_world.py <carpeta con world/ y saved.snbt> samples/worlds/<nombre>` las empaqueta. Cualquier otra carpeta con un mundo suelto sigue abriéndose como antes (escena `old-world-open`, que espera el mundo de `build/old-world`).

Comprobaciones de las reglas 1 a 3: `bash tools/check-rules.sh` las corre todas y falla si algo no cumple; GitHub Actions lo hace en cada push. Si una red nueva usa la excepción de la lambda, añádela también ahí. Son estas (Git Bash). La primera, la segunda y la cuarta no deben imprimir nada; la tercera solo puede listar `MobilityNetwork.java`, `SorceryNetwork.java`, `CombatNetwork.java`, `AnimNetwork.java`, `MurkNetwork.java`, `ProgressNetwork.java`, `RuinNetwork.java`, `DeepNetwork.java`, `StoryNetwork.java` y `FoeNetwork.java` (la excepción de la lambda de `playToClient`):

```bash
grep -rliE "yesman|epic.?fight" src build.gradle gradle.properties
grep -rlE "^import (static )?(net\.minecraft|net\.neoforged)" src/main/java | grep "/core/"
grep -rlE "^import (static )?dev\.doomforge\..*\.client\." src/main/java | grep -v "/client/"
grep -rlE "^import (static )?(net\.minecraft\.client|net\.neoforged\.neoforge\.client|com\.mojang\.blaze3d)\." src/main/java | grep -v "/client/"
```

Estas búsquedas no ven nombres de clase completos escritos sin `import`; la prueba final de la regla 3 sigue siendo que `runServer` llegue a `Done (`.

**Publicar una versión** (al cerrar una entrega de la saga, como beta y sin preguntar, D-092; cualquier otra, solo si el dueño lo pide): con todo ya unido a `main`, la rama de producción, sube `mod_version` en `gradle.properties` y escribe su sección en `CHANGELOG.md`, haz commit en `main`, súbelo, y sube la etiqueta `v` más ese número (`v0.1.0`). GitHub Actions compila, prueba y crea la release con el `.jar` y, si el dueño ya puso su clave, lo sube a CurseForge (D-100, `.github/workflows/build.yml`).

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
- Publicar el mod en Modrinth o CurseForge. Una etiqueta de versión ya lo hace en CurseForge: no la subas sin que el dueño la pida, salvo la beta que cierra una entrega de la saga, con las condiciones de D-092.
- Cambiar el identificador del mod (`mod_id`) una vez que exista código.
- Descargar archivos sin permiso del dueño. Las dependencias que resuelve Gradle no cuentan.
