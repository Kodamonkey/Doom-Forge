# Hoja de ruta de la saga

Mandan `nucleo.md`, después `historia-y-entregas.md` y después las seis partes. Aquí solo se decide **el orden de construcción, quién espera a quién y cómo se comprueba**.

> **Cambio del 2026-12-28 (D-075):** el dueño la jugará al final, con todo construido. Los **ALTO** y los «tú juzgas» de este plan ya no detienen la obra: lo que se iba a preguntar en cada uno pasa a la lista de pruebas de su entrega. La partida completa corre al cerrar cada entrega y no en cada cambio (D-080, 2026-12-29). `saga` no pasa a `main` sin su sí.

## En corto

- **Con las manos:** cada entrega te deja algo nuevo que hacer, y se juega entera aunque la siguiente nunca llegue.
- **Verás** primero una sala de prueba con una espada. Después, tu mundo de siempre con gente y soldados; luego, un lugar nuevo por entrega, hasta el final.
- **Cambia respecto a hoy:** lo nuevo queda apagado hasta cerrar la primera entrega. Tus mundos no los abre nadie, y cada paso se prueba antes con copias de mundos viejos.
- **Tú juzgas** si divierte, en dos pruebas cortas por entrega como mucho, y juegas la entrega al cerrarla. Lo que se puede medir lo mide un robot que juega solo.
- **Se puede quitar** lo que dice la última columna de la tabla, en ese orden. Si la primera sala no da ganas de repetir, se para todo.

**Certeza.** «Leído»: visto en el código o en el repositorio. Lo demás es plan: nada está compilado ni jugado. Los nombres de clase que no vienen de las partes son propuesta.

**Palabras.** *Núcleo:* reglas puras, sin Minecraft, con pruebas que corren en segundos. *Escena:* situación que el robot juega y fotografía. *Rama:* copia de trabajo de un agente. *Alto:* nadie sigue hasta que juegas tú.

**Tamaños.** S: una regla. M: como el salto de pared. L: como el planeo. XL: varios L.

## 1. Las entregas

| | Al terminar, puedes… | Tamaño | Se apoya en | Juegas antes (dos como mucho) | Se corta primero |
|---|---|---|---|---|---|
| **E1. Media hora nueva** | Encadenar golpe, dash, rodar y parry; trepar; matar callado; vencer a Clavo; tomar un campamento por donde quieras | XL, 32 tareas | La primera versión | **La Arena,** en dos visitas: A y B · **El patio:** cuatro zombis sin arte | Campana del Cabo; carrera al tejado |
| **E2. Hasta Vhal** | Correr por paredes, pisar enemigos, despedir a un vencido; el capítulo I entero | XL, 14 | Posturas, ficha y dimensión de E1 | **La plaza** en bloques lisos | Casas; asideros y silbar; cargado; mandoble y dagas |
| **E3. Los Terrados** | Llamar a un amigo dentro del combo, levantarte de un golpe mortal, dar un cuarto golpe | XL, 13 | Pared y Estribo; lugares de E2 | **La Llamada** en la Arena, con marcos y cuarto golpe · **Un trozo de 48 × 48** con un Mellado | Oficio; Golpes; opcionales; cuarto golpe de mandoble y dagas |
| **E4. El Valle y los Remansos** | Dejar cortes colgados y cebos; barrer comunes; aprender jugadas en tu mundo | XL, 13 | Bandos, Martilleo y grado de E3 | **Tres Quietos y un Cirio** · **Un Remanso con su Nudo** | Hacha; «Los de casa»; Lejanía abierta |
| **E5. El Cerco** | Volar entre fuegos con la cadena y parar por otro | XL, 12 | Llamada, Remanso y Cirios | **El patio con anclas y el hilo,** sin texto · **La traición,** con alguien que no la conozca | Lanza; opcionales; Ganchero de las oleadas |
| **E6. La Veta** | Pelear con el golpe de quien despediste; huir de quien te oye | XL, 10 | Despedida, sentidos, Eco de Vhal | **Ayer,** cinco jugadas · **Una galería sin marcas** | Opcionales; sala de Ulmarro |
| **E7. El Último Día** | Terminar la historia, con tres finales | XL, 10 | Todo | **Ondrasa 2 con cubos** · **La lanza final** | Opcionales; Llamada doble; trozos de otros lugares |
| **Después** | Acarreo, Ecos, armas de guardián, Heraldo y ronda, Vigilias, aldea, asedio en casa | Una por vez | El final jugado | Uno por pieza | Lo que no te apetezca |

Las demás pruebas que proponen las partes las cierra el robot o las juzgas al cerrar. Si Clavo no te hace reír en E1, no se escribe el resto de Clavo.

## 2. El orden de los cimientos

Cada uno existe porque el siguiente lo necesita.

| # | Cimiento | Tarea | Sin él… |
|---|---|---|---|
| 1 | Arena A | 1.01 | No se sabe si vale la pena seguir |
| 2 | Medir lo de hoy y `PlayerSim` | 1.02, 1.06 | Nadie puede decir «más ágil» ni «demasiado fácil» |
| 3 | `runPlaytestPair` | 1.04 | Red y amigos quedan sin demostrar: con un solo juego, Minecraft nunca expulsa por flotar |
| 4 | Mundo de muestra con Vhal muerto | 1.05 | Hay que hacerlo **antes** de tocar datos |
| 5 | Capas del cuerpo | 1.07 | Todo gesto se dibujaría dos veces |
| 6 | Arena B | 1.08 | Riesgo mayor: que el cuerpo se vea roto al pegar en marcha |
| 7 | Posturas de los pies | 1.09 | Cornisa, pared, Estribo y cadena no tienen dónde vivir |
| 8 | Espera por retraso | 1.10 | Parry justo injusto en red |
| 9 | Espada completa | 1.14, 1.15 | Cada jefe se calcularía sobre golpes provisionales |
| 10 | Bandos | 1.17 mínimo; tabla entera, 3.01 | Golpearías a los tuyos |
| 11 | Ficha `doomforge:saga` | 1.18 | Cada parte abriría su propio guardado |
| 12 | `Gift` | 1.18 | Los dones romperían el árbol |
| 13 | `Acts` | 1.19 | Lecciones, Calor, Nudos y Escarmiento contarían distinto |

**Los documentos** están en `docs/superpowers/specs/saga/` y los simuladores en su carpeta `cuentas/`.

## 3. Reglas de obra

### Carriles y ramas

- **Cinco carriles: C** combate y dibujo · **A** altura y aliento · **E** enemigos y red · **M** mundo y datos · **G** gente, historia y lecciones. **P** son las herramientas de prueba.
- **Dentro de un carril, una tarea detrás de otra,** en el orden de la tabla. **Carriles distintos, a la vez y con agentes distintos,** si ya llegó lo que dice «espera». Así nadie toca a la vez `ClientCombat`, `ServerCombat` ni `StrikeExecutor` (solo C) o `Strikes` y `Rival` (solo E). Si otra tarea los necesita, su carril espera; se marca **(C)** o **(E)**.
- **Una tarea, una rama, un commit:** `e1/layers`, desde `saga`. Une solo el asistente principal, una rama por vez. `saga` pasa a `main` al cerrar la entrega, con tu sí. Nadie sube nada antes.
- **Primero los contratos.** La tarea que ofrece algo a otras entrega el primer día su interfaz con respuesta fija (`Gifts.has` dice no) y se une ya.
- **Archivos de todos** (`build.gradle`, `ServerConfig`, `ClientConfig`, textos, `Playtest.java`): cada sistema trae su archivo de configuración y su clase de escenas; lo común lo añade quien une.
- **Dos juegos abiertos a la vez como mucho,** entre todos los agentes. `runPlaytestPair` cuenta como dos.
- Núcleo con la prueba antes que el código; sin mixins; las listas que viajan o se guardan solo crecen al final.
- **Nombres ya ocupados** (leído): `rival.core.Stance`, `path.Places`, `anim.core.Layer` y `rival.Arena`. Los nuevos `Stance` y `Places` van en `mobility.core` y `place`; ningún archivo importa los dos.

### Etiquetas y cuándo corre el robot

Cada escena lleva **un sistema** (`core cuerpo altura sombra poder enemigos jefes gente mundo historia red`), **un capítulo** (`c0` lo de hoy, `c1` a `c6`) y, si toca, `base` o `pair`.

| Momento | Corre |
|---|---|
| Mientras se construye | `build`, sus escenas y las de su sistema |
| **Cada tarea, al unirla a `saga`** | Las escenas tocadas y las de su sistema, con sus láminas miradas; comprobaciones de `AGENTS.md`; `runServer`, salvo si solo toca `core`. Sin eso no está terminada |
| **Al cerrar cada entrega** | **La partida completa,** en dos juegos, el mundo con terreno, los mundos de muestra y todas las láminas miradas (D-080) |
| Toca red, posturas o amigos | Las `pair`, con 1, 2 y 4 ticks de retraso |
| Toca golpes, vida o postura | 2000 duelos por estilo y rival |
| Toca guardado | Todos los mundos de muestra |
| Cierre de entrega | Todo lo anterior junto |

**Regla D-080, del 2026-12-29** (reemplaza la del 2026-12-25): la partida completa corre al cerrar cada entrega. En cada cambio las etiquetas dicen qué escenas jugar, una vez, al unir la rama: las del sistema tocado y las de quienes lo usan.

### Cierre de una entrega

Partida completa; `runPlaytestPair`; `runServer` hasta `Done (`; mundos de muestra; revisión por agentes que no la escribieron; documentos de `docs/context/`; y tu lista de preguntas. Con tu sí se une a `main` y se guarda un **mundo de muestra nuevo** de esa versión.

### Cómo se protegen tus mundos

1. **Muestras** hechas con el código de `main` de hoy, antes de unir nada que guarde datos: *Vhal muerto*, *solo Oren vencido*, *sin guardianes*. Fuera de `build/`, que `clean` borra (leído: la muestra actual está ahí). El robot abre siempre una copia.
2. **No se toca ningún dato actual:** `Seal`, `Ability` y las piezas guardadas conservan nombre y orden. Una prueba compara la lista de identificadores con la de `main`.
3. **Una sola ficha nueva,** por secciones: una dañada no borra las demás. Migrar dos veces da lo mismo.
4. **La dimensión nueva nace definitiva:** su archivo no se vuelve a cambiar.
5. **Nada se coloca sobre lo construido:** solo en aire o plantas, lejos de camas y fraguas.
6. `saga.enabled = false` cierra lo nuevo y guarda los datos.
7. La nota de cada versión pide copiar el mundo y salir de los lugares nuevos antes de volver atrás.

---

## 4. E1, tarea por tarea

**Título:** carril, tamaño y a quién espera. *Contrato:* lo que otras tareas pueden dar por hecho.

### Tanda 1. Hasta el primer alto

Solo esto se hace sin tu juicio: las herramientas sirven aunque la saga pare.

**1.01 Arena A** · C · L · ya en marcha
Tiene plan propio: `docs/superpowers/plans/2026-12-25-saga-arena-a.md` (siete tareas, cinco en ramas `arena/*`; leído). *Contrato:* `StrikeChoice`, `CutMatrix`, `ShiftOrder`, `UseOrder`, `MoveTable`, `Push`, `DrawClock`; paquete de pulsación en su forma final. *Pruebas:* `nucleo-arena.md`, apartado 8. *Riesgo:* tres ramas tocan los archivos de configuración.

**1.02 `PlayerSim` y lo que hay hoy** · P · M · espera las tablas de `arena/core`
Un jugador simulado, con los seis estilos del núcleo, contra el Caballero. Mide 1, 2, 8, 15 y 18 con el interruptor quitado. *Clases:* en pruebas, `combat.core.sim`: `PlayerSim`, `Style`, `DuelReport`. *Contrato:* un rival entra dando solo su mente y sus golpes. *Núcleo:* con lo nuevo apagado repite los resultados de `Duel`. *Robot:* `measure-*`. *Riesgo:* `Duel` frena al jugador al golpear y el juego no; corregirlo cambia la referencia: se anotan las dos. **Sin sus seis estilos en meta no se te entrega la Arena.**

**1.03 Etiquetas** · P · S
`Scene.tags(...)` y `-Ptags=`. *Prueba:* ninguna escena sin sistema y capítulo; `-Pscenes` sigue igual. *Riesgo:* cerca de 340 escenas que etiquetar; se hace por archivo.

**1.04 `runPlaytestPair`** · P · M · espera 1.03
Un juego abre su mundo en red local y otro entra por `localhost`, con retraso en los dos sentidos. *Clases:* en `src/playtest`, `Pair`, `DelayedPipe`. *Contrato:* `t.other()` mueve al segundo jugador; `t.delay(ticks)`. *Robot:* `pair-join`, `pair-delay`, `pair-float`: flotar 80 ticks expulsa, y así se sabe que la prueba ve el fallo. *Riesgo:* que el segundo no pueda entrar sin cuenta. Es lo primero que se prueba; si falla, un servidor dedicado de prueba, y ese EULA lo aceptas tú.

**1.05 Mundos de muestra** · P · S
Los tres de la sección 3, jugados por el robot con el código de `main`, en `samples/worlds/`. *Prueba:* `-Pworld` abre cada uno y compara inventario, árbol, sellos, fraguas y mapa. *Riesgo:* el peso; se guardan recortados y comprimidos.

> **ALTO 1. Juegas la Arena A.** Se sigue si las preguntas 1, 2, 3 y 10 del núcleo son sí. Cada otro no mueve un número.

### Tanda 2. El cuerpo y los cimientos

**1.06 Gorm y Vhal en `PlayerSim`** · P · M · espera 1.02
Los tres simuladores quedan en uno. *Núcleo:* `GormFightTest`, `VhalFightTest` y `SwornDuelTest` dan lo de hoy con lo nuevo apagado. *Riesgo:* más de 1.700 líneas que igualar; se pasa un rival por vez.

**1.07 Capas y mezclas** · C · L
Los pies mandan en piernas y cadera; las manos, en tronco y brazos. Primero, con los clips de hoy. *Clases:* `anim.core.BodyHalf` (`FEET`, `HANDS`), `HalfMix`; `PlayerAnimPayload` con capa y parada por capa; `ComboCorrectedPayload`; `mobility.core.Stance`, dato sincronizado. *Contrato:* `Stance` con su lista entera, aunque aún no haga nada. *Núcleo:* mezcla sin saltos; medidas 17 a 19. *Robot:* tajo en planeo, dash, carrera y picada, de lado y en primera persona; láminas de todos los gestos de hoy, antes y después. *Riesgo:* el mayor de E1. No se recorta.

**1.08 Arena B** · C · M · espera 1.07
Levantar, dos golpes de aire, azote, rodar al caer y la plataforma. *Clases:* filas 9 y 12 de `StrikeChoice`; `mobility.core.Tumble`. *Núcleo:* un vuelo da golpes o picada, nunca las dos cosas. *Robot:* `arena-lift`, `arena-air`, `arena-slam`, `arena-tumble`. *Riesgo:* levantar cuando querías saltar.

> **ALTO 2. Juegas la Arena B:** preguntas 6 y 7.

**1.09 Posturas de los pies** · C · M · espera 1.08
Deslizarse, rodar definitivo, picada con cortes nuevos. *Clases:* `mobility.core.StanceRules`: qué permite, gasta y acaba cada postura; cliente y servidor la leen igual. *Contrato:* añadir una postura es añadir una fila; si el servidor rechaza, caes y nunca te mueve de sitio. *Núcleo:* cada casilla de la matriz de estas filas. *Robot:* medida 5; hueco de un bloque; `pair`: quien llega tarde te ve bien. *Riesgo:* `GroundMotion` frena lo lento.

**1.10 Espera por retraso** · E · M · espera 1.04 y 1.07
*Clases:* `foe.PendingBlow` en `Strikes.land`; `combat.net.DelayMeter`, `SharedClock`. *Contrato:* `Strikes.harm` no espera nunca. *Núcleo:* recorte de la pulsación; tope de 4. *Robot (`pair`):* medida 13. *Riesgo:* una serie borra hoy la lista de golpeados; la foto lleva la suya.

**1.11 Cornisa y obstáculos** · A · L · espera 1.09
*Clases:* `mobility.core.LedgeSearch`, `Vault`, `SmoothZones`; `ruin.core.RouteCheck`, que amplía `Climb`. *Contrato:* `RouteCheck.reaches(movimientos, enPelea)`; etiquetas de bloque de la Parte 2. *Núcleo:* tabla de alturas; 2000 semillas sin atajos nuevos hasta Ysra ni Gorm. *Robot:* subir lo previsto y no medio bloque más; 60 segundos de pelea junto a un muro sin un agarre; la Torre con velos. *Riesgo:* agarrarse sin querer.

**1.12 Sentidos** · E · L · espera 1.10
Ver, oír, dudar, gritar, buscar. *Clases:* `foe.core.Awareness`, `Bulk`, `Noise`; `foe.SenseHooks`; líneas en el `accesstransformer.cfg` que ya existe (leído); párpado y arco en `foe.client`. *Contrato:* `inFight`, `reveal`, `suspect`; `SenseKind` por enemigo. *Núcleo:* cada caso de visión de la Parte 2. *Robot:* zombi tras un aldeano, saqueador en calma, trampas, manada e incursión; escenas `c0` de enemigos sin cambios con `stealth.world = OFF`. *Riesgo:* enemigos dormidos para siempre; tiempo por tick, que se mide con 100.

**1.13 Golpe callado y Reguero** · C · M · espera 1.11 y 1.12
Fila 2 de la lista; gestos provisionales hasta el alto. *Clases:* `combat.core.SilentStrike`, `SilentTrail`. *Contrato:* `silent_kill` con número de muerte. *Núcleo:* 40 ticks, 7 bloques, tres muertes. *Robot:* espalda, arriba y cornisa; grito cortado en 13 y no en 15; Calor lleno si te ven. *Riesgo:* vacía peleas: 1.12 y 1.13 pasan juntas por el alto.

> **ALTO 3. Juegas el patio.** Sin un sí a «¿quieres otra noche?», la sombra se replantea y no se construyen 1.23 ni 1.28. La 1.22 sí: Clavo la necesita.

### Tanda 3. La espada entera y los datos

**1.14 Espada: reglas** · C · M · espera 1.13
Respuesta, tajo bajo, avance de la cadena, golpe de pared colgado, Convergencia (65 de postura, sin empujar al abierto), elegir X y C al descansar. *Contrato:* `Open.set(enemigo, ticks, porParry)`. *Núcleo:* todas las filas de E1; medida 21. *Robot:* secuencias 1, 2 y 5; medida 8. *Riesgo:* tras un parry tu juego adivina el golpe y el servidor lo niega.

**1.15 Espada: cuerpo** · C · M · espera 1.14
Muñeca, hombros, tajos rehechos, reposo, gestos finales de golpe callado y cornisa. *Clases:* `tools/player_clips.py`, `anim.core.Joint`. *Núcleo:* medidas 18 y 19. *Robot:* láminas de cada gesto con y sin armadura. *Riesgo:* bueno en papel y raro en el juego: se mira cada lámina.

**1.16 El rival lo siente** · C · M · espera 1.15
Inclinación, polvo y sonido, con la pausa de `DrawClock`. *Núcleo:* quien avisa recibe pausa 0. *Robot:* el aviso dura los mismos ticks golpeado o no. *Riesgo:* tapar la luz de aviso.

**1.17 Lado mínimo** · G · S
Cuerpo de vecino que nada hiere ni empuja. *Clases:* `folk.FolkBody`; se excluye de Repulsión y Lejanía. *Robot:* `folk_through`. *Riesgo:* ninguno serio.

**1.18 Ficha, dones y cola** · M · M · espera 1.05
*Clases:* `saga.SagaRecord`, `SagaWorld`, `Gifts`, `Nodes`; `saga.core.Gift` (la lista entera desde ya), `ArrivalQueue`. *Contrato:* `Gifts.has/give`, `Nodes.has`, `SagaWorld.chapter/seen/choice`. *Núcleo:* cada sección ausente o dañada; migrar dos veces; el árbol sigue en 30, 27 y 3. *Robot:* las tres muestras. *Riesgo:* quien venza a Ysra o Gorm jugando E1 cobra su don en E2: se deduce de los sellos.

**1.19 `Acts`** · M · S · espera 1.14 y 1.18
Aviso único: quién, qué golpe, a quién, tick y si sirvió. *Clases:* `saga.core.Act`, `ActLog`; `saga.Acts`. *Contrato:* lista de la Parte 3; solo el servidor avisa. *Núcleo:* `favourite` en 6000 ticks. *Robot:* cada acto, una vez exacta. *Riesgo:* contar doble al barrer a cinco.

**1.20 Quiebre** · C · M · espera 1.06, 1.16 y 1.18
Fila 1, 28 ticks. Oren vencido espera arrodillado 200 ticks **(E)**. *Clases:* `combat.core.BreakStrike`. *Núcleo:* cortes en 12 y 15; soltar antes de 4 da crítico; duelos de todos los jefes de hoy. *Robot:* secuencia 6, `gift_break`, `oren-kneels`, `saga_guardians` con Oren. *Riesgo:* ablanda a los jefes: si un rival cae antes de lo debido, manda la corrección del núcleo.

**1.21 Aliento** · A · M · espera 1.12 y 1.18
G: callar y soplar. *Clases:* `murk.core.BreathState` ampliado; `BrazierBlock` gana `lit`, encendido si falta. La Repulsión y la Descarga también lo apagan **(C)**. *Robot:* brasero se apaga; fragua no; braseros de un mundo viejo siguen encendidos. *Riesgo:* gastar el aire que salva en la Bruma.

### Tanda 4. La gente, los enemigos y los sitios

**1.22 Piezas de golpe y barridos altos** · E · M · espera 1.12
`BlowCue`, amago, `cue` y `firm` en `FoeMove`, `Foe` y `Against`; cinco barridos altos. *Contrato:* todo enemigo nuevo es una tabla. *Núcleo:* `FoeTableTest`. *Robot:* `sweep-high`; apagado, como hoy. *Riesgo:* zombis más difíciles sin querer.

**1.23 Cirio, Cirio alto, Cabo y Cara a cara** · E · L · espera ALTO 3
*Clases:* `candle`: `Candle`, `CandleArcher`, `CandleSergeant`, sus mentes en `candle.core`; `foe.core.FaceOff`. Usar el Ascua los atrae (Parte 2). *Contrato:* `FaceOff.accepts(enemigo)`. *Núcleo:* tiempos de la Parte 4. *Robot:* `foe-*`, `face-*`, 19 y 20 ticks, 4 y 8 bloques. *Riesgo:* confundir amago y golpe.

**1.24 `held_days` y el Yunque Chico** · M · L · espera 1.18; puede adelantar a 1.19
La dimensión y ocho salas. *Clases:* `place.DrawnGenerator`, `place.core.PlacePlan`, `place.Places`; nadie rompe ni coloca. *Contrato:* `Places.enter(jugador, lugar)`; un lugar es un dibujo. *Robot:* aparece en las muestras y en `runServer`; salir por borde, menú y desconexión. *Riesgo:* su JSON es para siempre: se revisa dos veces.

**1.25 Motor de escenas** · G · M · espera 1.18
Líneas sin ventana, cortes por distancia y peligro, misiones que no fallan. *Clases:* `story.core.SceneScript`, `Line`; `story.StoryRunner`, `SceneSpot`. *Contrato:* una escena es una tabla de pasos con claves de texto; a medias, se repite. *Núcleo:* `saga_lines`. *Robot:* salir y morir a mitad, a 320×240. *Riesgo:* líneas en plena pelea.

**1.26 Zarza y Yesca** · G · L · espera 1.17 y 1.25
*Clases:* `folk.Folk`, `folk.core.FolkMind`, modelos. *Contrato:* `Folk.stage`, `Folk.say`; se guardan como datos, no como seres. *Núcleo:* estados y huecos de paso. *Robot:* `zarza_steps_back`; pasillo con cinco personas; `/kill` no pierde a nadie. *Riesgo:* que estorben.

**1.27 Clavo y su puente** · E · L · espera 1.20, 1.22 y 1.25
*Clases:* `rival.Clavo`, `rival.core.ClavoMind`; `place.core.BridgeSite`. *Núcleo:* tres asaltos con y sin fallos. *Robot:* `clavo-bridge`; 200 puentes con una casa en medio, ni un bloque ajeno cambiado. *Riesgo:* la gracia, que juzgas tú.

**1.28 Bastión ocupado** · M · L · espera 1.21 y 1.23
*Clases:* `camp.Camps`, `camp.core.CampPlan`, `ShadowRoute`. *Contrato:* cómo lo venciste: `SHADOW`, `FRONT` o `MIXED`. *Núcleo:* 1000 bastiones con tres entradas; un paso sin ser visto por cada una. *Robot:* las tres, con campana y sin ella. *Riesgo:* alguien construyó dentro: puesto vacío, nunca bloque roto.

**1.29 Lecciones 1 a 5** · G · L · espera 1.19, 1.20 y 1.24
Las seis de la lista: crítico y Quiebre comparten sala. *Clases:* `lesson.core.LessonPlan`, `LessonEngine`; `lesson.Mould`. *Contrato:* una lección es una tabla de tres pasos. *Núcleo:* fallar 3, 6 y 10. *Robot:* `lesson_1` a `lesson_5`, `lesson_engine`; «Probar» un nodo sin comprarlo. *Riesgo:* prestar algo y no quitarlo.

**1.30 Los primeros 30 minutos** · G · L · espera 1.21, 1.26, 1.27 y 1.28
Espada en el muro, Humo, fragua, puente, tejado, Vigilia, camino. *Clases:* `story.FirstRoad`, `DawnRush`; `story.client.HorizonFigure`. *Robot:* `saga_first30`, también con `-Pterrain` en cinco semillas. *Riesgo:* un inicio sin fragua cerca; el reloj del mundo, que vuelve siempre a su ritmo.

**1.31 Consejos, nombres y cola de E1** · G · S · espera 1.30
`Hint` crece; «chispas» y «Pecho hondo». En mundo viejo, pasos 1 a 3; el puente, tras el 2. *Robot:* `tips`, `saga_old_world`. *Riesgo:* consejos amontonados.

**1.32 Cierre y encendido** · P · M · espera todo
`combat.newCore` pasa a verdadero. Muchas escenas de hoy comprueban reglas viejas: cada fallo se clasifica como **regla cambiada** (se reescribe citando el núcleo) o **error**. Después, el cierre de la sección 3. *Riesgo:* dar por cambiado lo que se rompió; lo revisa otro agente.

---

## 5. E2 a E7

**Extras al final (D-096, 2026-12-30):** 3.12, 4.11, 5.11 y las partes opcionales de 4.10, 4.12, 5.10, 6.09 y 7.09 se hacen tras cerrar E7. La lista exacta está en la decisión.

**Espera** nombra solo lo de otros carriles; lo del propio va en orden. Cada última fila es el cierre de la sección 3.

### E2. Hasta Vhal

| # | Tarea | Carril · espera | Paquete y clases | Pruebas | Riesgo | T |
|---|---|---|---|---|---|---|
| 2.01 | Carrera por pared | A | `mobility.core.WallRun` | 6,8 bloques; nunca dos veces la misma; `pair` | Mareo | M |
| 2.02 | Estribo | A | `mobility.core.Foothold` | Pisa a un zombi con salto normal | Pie corto | M |
| 2.03 | Lugares: reglas, fuego de paso, pestaña Caminos | M | `place.PlaceRules`, `Wayfire`; `Progress`, de puerta a lista | Caer, morir, desconectarse; Vhal abre igual | Dato viejo de la puerta | L |
| 2.04 | **Plaza del Faro 1:** lisa, alto, y con arte | M · 2.02 | `place.core.LampSquare` | `RouteCheck` en calma y en Pelea | Que se sienta examen | M |
| 2.05 | Cintura, pecho, primera persona | C | `anim.core` | Medida 18 con armadura | Costuras abiertas | M |
| 2.06 | Mandoble, dagas, cargado, estela | C | `MoveTable` | Medidas 2 y 21; secuencias 4 y 7 | Dagas sin contra | L |
| 2.07 | Lecciones 6 a 10, agarre, icono en pelea | G · 2.02 | `lesson`; `Blow.grab` | `lesson_6` a `10` | Estorbar | M |
| 2.08 | Diálogo, Gente y cuaderno | G | `folk.client` | `screens_small` | Texto cortado | M |
| 2.09 | Cálamo: Libro, profecía, raspadas, «Papel y carbón» | G | `story`; `SteleScreen` | `saga_steles` | Tocar textos viejos | L |
| 2.10 | Don de Ysra y de Gorm, «Tres sillas», Despedida | G · 2.02 | `story`; `saga.Farewell` | `saga_guardians`, seis órdenes | Clic derecho ambiguo | L |
| 2.11 | Cola completa; los guardianes que queden cambian de nombre | M · 2.10 | `ArrivalQueue` | `saga_old_world`; muestra de E1 | Pagar dos veces | M |
| 2.12 | Silbar, descolgarse, asideros | A | `mobility.core.Handhold` | Alturas | – | S |
| 2.13 | Placas y casas | G | `folk.Home` | `home_rules` | Vecinos en puertas | M |
| 2.14 | Cierre; se borra el camino viejo de `newCore` | P | – | Sección 3 | – | M |

### E3. Los Terrados

| # | Tarea | Carril · espera | Paquete y clases | Pruebas | Riesgo | T |
|---|---|---|---|---|---|---|
| 3.01 | Bandos enteros. **Va sola:** toca golpes, hechizos y ondas | M (C, E) | `core.Sides.mayHarm` | Cada casilla; `sides_matrix` | Mascotas heridas | M |
| 3.02 | Calor con marcos | C | `combat.core.Heat` | `heat_frames` | No entenderlo | M |
| 3.03 | Cuarto golpe y grado 1; cuello | C | `StrikeChoice`, `saga.Awakening` | `awaken_*`; secuencia 9 | Romper el compás | M |
| 3.04 | **Llamada:** Oren, alto, Ysra y Gorm | G · 3.02, 3.03 | `folk.Call`, `folk.core.CallRule`; entrada propia en `Rival` (E) | `call_*`; duelos con Llamada | El Caballero la bloquea | L |
| 3.05 | Martilleo, garfio, agarre, Escarmiento; Cabo que aprende | E | `Attack.firm`, `Kind.RAY`, `foe.core.Lesson` | `firm-chain`, `lesson`; secuencia 3 | Parecer injusto | M |
| 3.06 | Ganchero y Mellados | E | `candle.Gaffman`, `rival.NickedBlade` | `gaff-wall`, `foe-*` | Mellado, copia del Caballero | L |
| 3.07 | **Terrados:** trozo, alto, y los tres faros | M · 3.06 | `place.core.Terraces` | Tres rutas; caer en cada hueco | Perderse | L |
| 3.08 | Rescoldo, y el bloque pasa a «Brasa dormida»; Estribo sobre barrido | A · 3.05 | `saga.EmberHeart` | Tótem, vacío y lápida, en orden | Duplicar objetos | M |
| 3.09 | Keshna, su mano, su Llamada | E · 3.03, 3.07 | `rival.Keshna`, `KeshnaMind` | Tres estilos; `keshna-*` | Bailarín fuera de meta | L |
| 3.10 | Escenas del II, «Diez antes», Clavo y el toldo | G · 3.09 | `story` | Mano: subirla y soltarla | – | M |
| 3.11 | Lección 11; Martilleo en la 4 | G | `lesson` | `lesson_11` | – | S |
| 3.12 | Golpes, Oficio, opcionales | G | `folk.client` | `screens_small` | – | M |
| 3.13 | Cierre; los Terrados al final de la cola | P | – | Sección 3 | – | M |

### E4. El Valle y los Remansos

| # | Tarea | Carril · espera | Paquete y clases | Pruebas | Riesgo | T |
|---|---|---|---|---|---|---|
| 4.01 | **Quietos,** alto; Remendón | E | `still.StillOne`, `Mender`; `SenseKind.STILL` | `still-guard`, `mender` | Regla que no se lee | L |
| 4.02 | **Regla del Remanso, Nudo y primer Remanso;** alto | M | `stillness.core.StillRule`, `Knot`, `PoolField` | 2000 mundos; una cama lo cierra; `pair` en piedras | Aparecer junto a tu casa | L |
| 4.03 | Tajo pendiente, Muda, Lejanía abierta | C | `combat.core.HungCut`, `saga.Moult` | `hung_cut`, `gift_*` | Pantalla llena | M |
| 4.04 | Grado 2 | C | `saga.Awakening` | `one_blow` | Aburrir: se mira con diez comunes | S |
| 4.05 | Siete nodos | C · 4.02, 4.06 | `Nodes` | `knot_*`; salir con cada uno | Nodo que duerme mal | L |
| 4.06 | Valle, tres relojes | M · 4.01 | `place.core.HeldValley` | Rutas; los bloques caen sin herir | Peso al cargar | L |
| 4.07 | Gorm infiltrado, sello prestado, Reguero a dúo | G · 4.06 | `story` | Un guardia lo mira 60 ticks | Ysra estorba la caza | L |
| 4.08 | Tovrel | E · 4.06 | `rival.Tovrel`; `HANGING`; `FloorMark` para todos | `tovrel-*`; tres estilos | Peleas lentas | L |
| 4.09 | El alba, la luz, segunda profecía | G · 4.08 | `HorizonFigure` | `saga_dawn`, `saga_light` | Ascua perdida | M |
| 4.10 | Tipos de Remanso, adornos, mapa y cierre con cama | M | `stillness` | Duelo, Guardia, Escalera | – | M |
| 4.11 | Hacha | C | `MoveTable` | Secuencia 8; talar sigue igual | Hachas de otros mods | L |
| 4.12 | Clavo y los Quietos; «Los de casa» | G | `story` | – | – | S |
| 4.13 | Cierre | P | – | Sección 3 | – | M |

### E5. El Cerco

| # | Tarea | Carril · espera | Paquete y clases | Pruebas | Riesgo | T |
|---|---|---|---|---|---|---|
| 5.01 | Bastión entero; patio liso primero | M | `place.core.WholeBastion` | Las llegadas alcanzan los fuegos | Es grande: patio y castillo, por separado | L |
| 5.02 | Cadena y anclas | A · 5.01 | `mobility.core.EmberChain` | Cruzar sin suelo; `pair` | Expulsión por vuelo | L |
| 5.03 | **Parar por otro y su hilo;** alto, con la cadena | C · 5.02 | `combat.core.CoverRule` | `cover_parry` | Sin hilo no se entiende | M |
| 5.04 | Apagadores, lancero, oleadas | E · 5.01 | `candle`, `place.core.SiegeClock` | `siege_bastion`, `lancer` | Quedar atascado | L |
| 5.05 | Compañeros y vecinos en el patio; «La víspera» | G · 5.02, 5.04 | `folk.Companion` | Nadie toca a un Apagador | Que ganen ellos | M |
| 5.06 | **La traición;** alto | G | `story.Betrayal` | `betrayal`, tres disparos | Parecer un fallo | M |
| 5.07 | «Hoy sí» | G | Cerco que se congela | Por distancia y por vida | Salir a medias | S |
| 5.08 | Ysra a oscuras | E · 5.06 | `rival.YsraHunter` | `ysra_hunter-*` | No ver nada | L |
| 5.09 | Oren sin voluntad, la otra mano, Al blanco | E · 5.03 | `rival.OrenBound`; `saga.WhiteHeat` | `oren-thread`; tres estilos | Tres parrys imposibles: el último avisa más | L |
| 5.10 | Lección 12, Clavo de contraseña, opcionales | G | `lesson`, `story` | `lesson_12` | – | S |
| 5.11 | Lanza | C | `MoveTable` | Medida 21 | – | L |
| 5.12 | Cierre | P | – | Sección 3 | – | M |

### E6. La Veta

| # | Tarea | Carril · espera | Paquete y clases | Pruebas | Riesgo | T |
|---|---|---|---|---|---|---|
| 6.01 | **Galería sin marcas,** alto; Veta entera | M | `place.core.Vein` | Una luz a 16 desde todo punto | Perderse a oscuras | L |
| 6.02 | Bajar sin Ascua | M | Estado `ember`; `Keepsakes` pregunta en sus tres sitios | Ni descansar, ni revivir, ni un cofre la devuelven | Perder la de un amigo | M |
| 6.03 | **Ayer,** alto | E | `rival.Yesterday`; lee `Acts` | `yesterday`, toda jugada | Copia que no se puede parar | L |
| 6.04 | Golpe aprendido | C · 6.03 | `combat.core.LearntBlow` | Mismo daño y tiempo que el crítico | – | M |
| 6.05 | Grado 3; Paso hueco | C · 6.01 | `Awakening`, `Nodes` | `awaken_*`, `knot_*` | – | S |
| 6.06 | Ulmarro: huida, luego sala | E · 6.01 | `rival.Ulmarro`; `HEARING` | Correr en silencio escapa | Huida frustrante | L |
| 6.07 | Confesión, vecinos de espaldas, Vigilia del fondo | G · 6.01 | `story` | Escenas a medias | – | M |
| 6.08 | El Eco: tres parrys | E · 6.07 | `deep.VhalEmber` | `ember-three` | Tocar al Vhal de hoy | M |
| 6.09 | Clavo en las vías; opcionales | G | `story` | – | – | S |
| 6.10 | Cierre | P | – | Sección 3 | – | M |

### E7. El Último Día

| # | Tarea | Carril · espera | Paquete y clases | Pruebas | Riesgo | T |
|---|---|---|---|---|---|---|
| 7.01 | Calzada y patio | M | `place.core.LastRoad` | Cinco tramos, ruta baja | Peso con quince comunes | L |
| 7.02 | Tramos con compañeros; Clavo; Llamada doble | G · 7.01 | `folk`, `story` | Hasta cuatro comunes cada uno | Que sobres tú | M |
| 7.03 | **Ondrasa 2 con cubos,** alto | E · 7.01 | `rival.Ondrasa`, `OndrasaMind` | `ondrasa-ground`: también sin subir | Cámara | L |
| 7.04 | Ondrasa 1 y 3 | E | Igual | Tres estilos; no repetir la carga | Demasiado larga | L |
| 7.05 | Te empuña | C · 7.04 | `story.Wielded` | Cámara siempre libre | Quitar el control | M |
| 7.06 | Descansar, tarde quieta y **lanza,** alto | G (C) · 7.05, 5.03 | `story.FinalChoice`, `UseOrder` paso 1 | `saga_quiet`, `saga_rest`, `saga_spear`; `pair` | Matar a Zarza por un fallo del juego | L |
| 7.07 | Epílogo, tres versiones | G | `story` | Cálamo toma tu nombre; con Zarza y sin ella | – | M |
| 7.08 | Ascua nueva | M | `progress` | Cinco marcas | – | S |
| 7.09 | Opcionales; trozos de lugares | G | `story` | – | – | S |
| 7.10 | Cierre: partida nueva seguida, de principio a fin | P | – | Sección 3 | – | L |

**Después:** nada tiene tareas todavía. Cada pieza recibe su plan cuando la elijas, en el orden de `historia-y-entregas.md`.

---

## 6. Lo que decides tú

Si no dices nada, vale mi elección. La 1 ya la contestaste.

| # | Pregunta | Elijo | Hace falta antes de |
|---|---|---|---|
| 1 | ¿La partida completa del robot, solo al cerrar cada entrega? | **Contestada: sí** (D-080, 2026-12-29) | – |
| 2 | ¿Sigue la saga tras la Arena? | Lo dicen tus manos | Tanda 2 |
| 3 | Cambian reglas tuyas o ya vistas: Mayús en pelea rueda y no agacha; el parry va antes que el dash; menos castigo por fallarlo; el crítico tras parry quita menos postura; cargar la Descarga no corta el golpe; golpe de aire o picada, no ambos | Sí, si la Arena gusta | 1.32 |
| 4 | ¿Sigilo en todo el mundo, con un clic para un enemigo común? | Sí, con interruptor | ALTO 3 |
| 5 | ¿El Ascua te delata desde el principio? | Sí | 1.23 |
| 6 | ¿Guardar los mundos de muestra en el repositorio? | Sí, comprimidos | 1.05 |
| 7 | ¿Borrar el combate viejo al cerrar E2? Mantener dos cuesta doble | Sí | 2.14 |
| 8 | ¿Entra «Papel y carbón» en E2? | Sí; si E2 se alarga, cae la primera | 2.09 |
| 9 | ¿Tus golpes y hechizos dejan de tocar a otros jugadores con el PvP apagado? Cierra una pregunta abierta de la hoja actual | Sí | 3.01 |
| 10 | ¿Ysra te traiciona dentro de tu combo? | Sí, y vuelve | 5.06 |
| 11 | ¿Cálamo te olvida para siempre? ¿Zarza puede morir? | Sí a las dos | 6.07 y 7.06 |
| 12 | ¿Quién juega la traición sin conocerla, y quién contigo en red? | Alguien que elijas | 5.06 |

### Choques entre partes que este plan resuelve

- **Duración de los jefes:** los segundos de la Parte 4 son un punto de partida; `PlayerSim` los confirma antes de construir cada uno.
- **Orden del núcleo:** su paso 0 iba antes de la Arena. Como la Arena ya está en obra, van a la vez, y `PlayerSim` pasa antes de que juegues.
