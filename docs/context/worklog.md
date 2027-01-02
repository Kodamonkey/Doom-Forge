# Bitácora

La entrada más reciente va primero. Cada sesión de trabajo deja una entrada. Las reglas están en `AGENTS.md`, sección "Trazabilidad".

Plantilla:

```markdown
## AAAA-MM-DD · título corto

**Quién:** agente o persona
**Qué se hizo:**
**Comprobado** (compilado o visto correr):
**Leído, sin comprobar:**
**Falló o quedó raro:**
**Sigue:**
```

---

## 2027-01-02 · Pausa: el robot deja de jugar, todo guardado en sus ramas

El dueño dijo que las pruebas tardan demasiado y pidió dejarlas de momento y poner al día la documentación (D-101). Se pararon las partidas y los agentes. No se publicó ni se subió nada.

**Cómo queda cada rama** (carpetas en `.claude/worktrees/`, todo con commit):

| Rama | Último commit | Hecho | Sin confirmar |
|---|---|---|---|
| `e1/blade` | `5ba7a74` | 1.13 golpe callado, acabado. 1.15 cuerpo de la espada, casi acabado: primera mitad de sus escenas, 1150 comprobaciones sin fallos | 1.15: la segunda mitad, las de dos jugadores y los dos gestos retocados al final (subir a una cornisa y golpe deslizándose). Nadie ha revisado la rama |
| `e1/clavo` | `b19d611` | 1.27 Clavo, acabado. Revisión casi acabada, con sus correcciones puestas | `clavo-leaves` y `pair-clavo-late` fallaron en su última partida; se retocaron y no se volvieron a jugar |
| `e1/bastion` | `38545c4` | 1.28 Bastión ocupado, acabado. Revisión a medias: el arquero ahora vigila el patio desde las almenas | `camp-back` (el arquero vuelve a su torre) y el resto de `camp-` con ese cambio |
| `e1/lessons` | `ec2b967` | 1.29, las cinco primeras lecciones, construida. Últimas partidas sin fallos | `pair-lesson` y los tres mundos de muestra con el código final. Sin revisión. El paso del Quiebre se salta hasta que exista 1.20 |

Los cuatro últimos commits son `wip`: no se compilaron después del último cambio. Los informes de 1.13, 1.27 y 1.28, con sus decisiones, avisos para unir y preguntas para el dueño, están en `research/e1-notas/`.

**Sin empezar:** 1.16 (el rival siente los golpes), 1.20 (Quiebre), 1.30 (primeros 30 minutos), 1.31 (consejos) y 1.32 (cierre). Sus encargos 1.16 y 1.20 están en `research/e1-notas/cuarta-tanda-final.js`.

**Comprobado:** `saga` lleva los arreglos de dibujo y cámaras, y `runServer` llega a `Done (` con ellos (2027-01-01).

**Por qué tardaba** (medido en los siete agentes, de 97 a 405 minutos cada uno): en seis de ellos, entre el 46 % y el 73 % del tiempo fue esperar, a su turno para jugar o a que acabara la partida. Además, abrir un programa pequeño tardaba de 1 a 2 segundos; McAfee usaba casi 2 de los 8 núcleos, causa probable y no confirmada. Y uno de los dos turnos de juego estuvo bloqueado de 2:00 a 3:30; la cola ya lo evita.

**Para seguir, cuando el dueño lo diga:**
1. Compilar las cuatro ramas y pasar sus pruebas unitarias.
2. Unirlas en `join/e1-second`: `e1/bastion`, `e1/clavo`, `e1/blade`, `e1/lessons`. Choque seguro: la lista de escenas de `AGENTS.md`.
3. Construir 1.16 y 1.20 sobre lo unido, y luego 1.30 y 1.31.
4. Jugar una sola vez, con todo junto, y no una partida por cada corrección.

## 2027-01-01 · Se retoma la primera entrega: arreglos de dibujo y cámaras, unidos

El dueño dijo «Continúa».

**Qué se hizo:** unidas `e1/polish` y `e1/cameras` en `join/e1-second`, sin choques. Las ramas `e1/blade`, `e1/clavo` y `e1/bastion` ya llevan esa base. El mechón de Zarza, arreglado. Empezada 1.29 (lecciones) en `e1/lessons`, que no depende de las otras salvo la sala del Quiebre.

**Comprobado:** `build` con 2687 pruebas sin fallos. Todas las escenas a cuádruple velocidad, en dos juegos: 4323 comprobaciones en 33 minutos, 2 fallos. Son `arena-lift-swing-late-5` y `act-swing-late-5`; repetidas solas pasan 3 de 3. Causa: con el ordenador al límite, el clic y el salto llegaron al servidor separados, y el salto ya no alcanzó a cambiar el golpe (`ComboState.launch`, después del contacto). Queda un golpe normal, que es lo correcto. Miradas las láminas de lo que cambió.

**Sigue:** acabar y revisar 1.13, 1.27 y 1.28; 1.15, 1.16, 1.20 y 1.29. Agentes en marcha.

## 2026-12-30 (noche) · Pausa: todo guardado, qué falta para la primera entrega

El dueño pidió guardar y documentar porque se le acababan los tokens. Se pararon los agentes. **Copia en GitHub** (el dueño lo pidió): `saga`, `e1/blade`, `e1/clavo`, `e1/bastion`, `e1/polish` y `e1/cameras`. `main` no cambia y no se publicó ninguna versión. Para seguir en otro ordenador, `join/e1-second` es lo mismo que `saga`. GitHub compiló las seis ramas y pasó sus pruebas unitarias sin fallos. `saga` y `join/e1-second` están al día y probadas hasta la tercera tanda.

**Ramas por unir** (carpetas en `.claude/worktrees/`; las cinco compilan):

| Rama | Qué tiene | Qué le falta |
|---|---|---|
| `e1/polish` (`e1-polish`) | 27 fallos de dibujo del mod, corregidos, jugados y revisados por otro agente. El último commit es de esa revisión: un caballero viene en cuanto Oren suelta al jugador, e Ysra no desaparece si muere al desvanecerse | Unirla. Tras ese último commit se jugaron sus escenas, no el `build` completo |
| `e1/cameras` (`e1-cameras`) | Las 33 escenas mal encuadradas, jugadas sin fallos a velocidad normal | Acabar de mirar sus láminas y unirla |
| `e1/blade` (`e1-blade`) | 1.13, golpe callado: construido y jugado; dos jugadores, 426 de 426. Commits `wip:` | Saber si `arena-knight-chases` falla también sin este cambio (se estaba midiendo, sin conclusión). Revisión. **1.15, 1.16 y 1.20 no se han empezado** |
| `e1/clavo` (`e1-clavo`) | 1.27, Clavo y su puente: construido; dos jugadores, sin fallos. Commit `wip:` | Repetir sus escenas, terreno (`-Pterrain=27 -Pscenes=clavo-land`), los tres mundos de muestra y la revisión |
| `e1/bastion` (`e1-bastion`) | 1.28, Bastión ocupado: construido; dos jugadores, sin fallos; en los mundos viejos no se pierde nada. Commit `wip:` | `camp-climb` falla: el robot sube al muro y se queda parado, y las teclas del intento fallido siguen pulsadas en el siguiente. En algún mundo viejo no salen los cinco soldados. Revisión |

**Cómo seguir, en orden:**

1. Unir `e1/polish` y `e1/cameras` en `join/e1-second` (carpeta `all-join`), `./gradlew build` y jugar lo tocado con `-Pspeed=4`.
2. Acabar 1.28, 1.27 y 1.13, cada una con su revisión. Después 1.15, 1.16 y 1.20 en `e1/blade`.
3. Unir las tres ramas y jugar lo tocado, también con dos jugadores.
4. 1.29 lecciones, 1.30 los primeros 30 minutos y 1.31 consejos.
5. 1.32, cierre: encender lo nuevo, equilibrar, partida completa a velocidad normal, mundos de muestra y publicar la beta (D-092).

**Decisión abierta (del dueño):** preguntó si se puede publicar ya otra versión. Se le propusieron tres caminos y aún no eligió: una beta pequeña con los arreglos de dibujo (paso 1 y publicar, con lo nuevo de la saga apagado), una beta con solo lo ya unido, o esperar a la entrega completa. D-092 solo autoriza la última: las otras dos necesitan su sí.

**Los encargos y las notas de los agentes** están en `docs/context/research/e1-notas/`: `cuarta-tanda.js` tiene el texto completo de cada tarea (1.13, 1.15, 1.16, 1.20, 1.27 y 1.28) y `ledge.md`, los fallos de la espada que tocan a 1.15. `slot.sh` es la cola que usaban para no pasar de dos juegos y tres compilaciones a la vez.

**Aprendido hoy:** un agente comparaba versiones con un guion que borraba y restauraba archivos en bucle dentro de su carpeta. Al guardar, dos líneas de esa medición entraron en el commit; se quitaron en el siguiente. Para comparar versiones, usar otra carpeta.

## 2026-12-30 · Tercera tanda de la saga: cornisas, espada, enemigos y un robot más rápido

**Quién:** Claude Code, con agentes que construyeron, revisaron y miraron las láminas
**Qué se hizo:** `join/e1-second` junta además `e1/ledge` (1.11 y 1.21), `e1/sword` (1.14 y 1.19) y `e1/foes` (1.22 y 1.23). Nada se ha publicado ni subido. Decisiones D-093 a D-097. Todo está apagado de fábrica.
- **Cornisas y Aliento:** colgarse de un borde, trepar, saltar un muro bajo; callar los pasos y apagar fuegos de un soplo.
- **Espada:** las reglas del núcleo nuevo, y un registro único de lo que hace el jugador.
- **Enemigos:** barridos altos, amagos, grupos que se apartan, tres soldados de cera y el duelo cara a cara.
- **Orden de la saga** (D-096, del dueño): primero toda la historia; hacha, lanza y opcionales, después de E7.
- **Robot:** `-Pspeed=4` juega cuatro veces más rápido y repite solo, a velocidad normal, lo que falle con prisa (`Pace.java`, D-099); la tanda se probó aún al doble. Al construir, cada tarea juega sus escenas una vez al final y repite solo lo que falle (D-097).
**Comprobado** (compilado o visto correr): sobre `cf72653`, `./gradlew build` en verde, 2687 pruebas, 0 fallos y 10 saltadas; reglas limpias; servidor hasta `Done (`. Partida completa de un jugador: 4315 comprobaciones, 8 fallos; en terreno normal, 137 y 3 fallos; los tres mundos de muestra, 324 de 324. Los 11 fallos salen de seis escenas y ninguno era del mod: una tecla de más que contar, una torre cuya guardiana ya había vencido otra escena, rodar sin enemigo cerca, el ratón que dejó otra escena, picar sin la ventana delante y un umbral que dependía del golpe de Oren. Corregidas y jugadas otra vez sin fallos: solas (58 comprobaciones), en terreno (23) y con sus familias (424). Dos jugadores, con todas sus escenas: 445 de 445. La vez anterior fallaron 3 de 423 en `pair-defends-4`: el retraso medido fue de 5 ticks y los golpes esperan 4 como mucho (D-089), así que la escena pedía de más. Ahora calcula lo que debe pasar con el retraso medido, y `pair-defends-5` lo juega siempre.
**Velocidad del robot:** 171 escenas dieron las mismas 552 comprobaciones en 487 segundos en vez de 1131, aunque la partida lenta tenía otro juego al lado. Fallaron dos: `guard-break`, que no contaba con que el jugador se cura (corregida, ya pasa), y `gorm-duel`: al doble de velocidad el robot perdió seis duelos de seis, y a velocidad normal suele ganar en el primero o el segundo. Ese duelo se juega ya siempre a velocidad normal, y ahí lo ganó a la primera.
**El robot juega sin ventana** (D-098, lo pidió el dueño): no toca el ratón ni el teclado. Medido con un jugador y con dos, mirando cada décima de segundo qué ventana estaba delante.
**Falló o quedó raro:** siete agentes miraron las 506 láminas nuevas o cambiadas y otros dos comprobaron lo que señalaron: 83 avisos, 74 reales (29 de esta tanda), 7 que no lo eran y 2 ya anotados. En las 33 láminas de dos jugadores hubo 24 avisos: 14 reales (8 de esta tanda), 6 ya anotados y 4 que no lo eran. Doce eran de las escenas: corregidos y vistos en la partida nueva. Dos eran del mod y están en `pendientes-prueba-final.md`: la chispa del parry que se queda atrás y un hilo oscuro junto a la cara de Zarza. Los gestos de la espada van a la 1.15; los demás se arreglan en `e1/polish` (27, del mod) y `e1/cameras` (33, de las escenas).
**Sin probar:** lo de `pendientes-prueba-final.md`, sección de la tercera tanda.
**Sigue:** unir `e1/polish` y `e1/cameras`; después la cuarta tanda, que se está construyendo: `e1/blade` (1.13, 1.15, 1.16 y 1.20), `e1/clavo` (1.27) y `e1/bastion` (1.28). Luego 1.29 a 1.32.

## 2026-12-30 · Permiso para publicar cada entrega

**Quién:** Claude Code, por decisión del dueño
**Qué se hizo:** D-092: al cerrar cada entrega de la saga se publica como beta sin volver a preguntar. `AGENTS.md` y el roadmap lo recogen. Hoy no se publicó nada.
**También:** CurseForge aprobó la beta. A petición del dueño, su página empieza con el aviso de que el mod sigue en desarrollo (`docs/store/curseforge.md`).
**Sigue:** unir la tercera tanda (cornisas, reglas de la espada, enemigos).

## 2026-12-30 · Segunda tanda de la saga: aire, retraso, sentidos y vecinos

**Quién:** Claude Code, con agentes que construyeron, revisaron y miraron las láminas
**Qué se hizo:** `join/e1-second` junta además `e1/air` (1.08 y 1.09), `e1/delay` (1.10 y 1.12) y `e1/people` (1.26). Nada se ha publicado ni subido. Decisiones D-087 a D-091. Todo está apagado de fábrica.
- **Aire y pies** (`combat.newCore`): levantar a un enemigo, dos golpes y clavar, rodar al caer, deslizarse y cortar la picada.
- **Retraso:** el golpe enemigo espera hasta 4 ticks la defensa de quien juega lejos.
- **Sentidos** (`stealth.world`): los enemigos ven, oyen, dudan, gritan y buscan.
- **Zarza y Yesca** (`saga.enabled`): cuerpo, día propio y voz. Aún nadie las coloca.
- **Fallos hallados al unir, corregidos:** rodar al caer deprisa se perdía (7 de daño; ahora 2); deslizarse y rodar sonaban como correr y casi ninguna picada sonaba; levantar podía llevarse a otro; tras un toque a un vecino subía la guardia que esperaba; los golpes de aire, de clavar y de deslizarse no dejaban estela, y se cortaba al cambiar los pies; el interior de una cabeza tapaba la pantalla.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, 2394 pruebas, 0 fallos; reglas limpias; servidor hasta `Done (`. Primera partida de la unión: 3341 comprobaciones, 1 fallo. Tras los arreglos, otra vez `core`, `cuerpo`, `sombra`, `gente` y todas las de dos jugadores: 2109, 2 fallos, los dos de la escena (`stance-slide`, `shadow-villager`), corregidos y jugados dos veces. Los tres mundos de muestra pasaron en la primera partida; lo cambiado después no toca lo que se guarda. Seis agentes miraron las 754 láminas de la primera y cuatro, las 142 que más cambiaron en la segunda.
**Falló o quedó raro:** `measure-phrase-late-new` perdió 6 de 24 golpes en la primera partida: con dos juegos a la vez la red simulada se atascó 3 ticks, y el margen del servidor son 2 (D-089). Sola, y en la segunda partida, pasa. Lo visto en láminas, en `pendientes-prueba-final.md`.
**Sin probar:** la partida completa (al cerrar E1), los jefes contra un jugador con retraso, el sigilo en asaltos y en la Bruma, y los vecinos en terreno normal.
**Sigue:** unir `e1/ledge` (1.11, 1.21), `e1/sword` (1.14, 1.19) y `e1/foes` (1.22, 1.23), que se están construyendo. Después 1.13, 1.15, 1.16 y 1.20.

---

## 2026-12-30 · Unidas las ramas de la primera entrega de la saga

**Quién:** Claude Code, con agentes que revisaron la unión y miraron las láminas
**Qué se hizo:** la rama `join/e1-second` junta, sobre la beta, `e1/pair` (1.03 y 1.04), `e1/layers` (1.07) y `e1/folk`, que ya traía `e1/record` (1.17, 1.18, 1.24 y 1.25). Nada se ha publicado ni subido. Decisiones D-082 a D-085.
- **Pies y manos a la vez** (`combat.newCore`, apagado): las piernas corren, hacen dash o planean mientras los brazos dan el tajo.
- **La saga empieza a existir** (`saga.enabled`, apagado): ficha por jugador, 18 dones, 8 nudos, la dimensión `held_days` con la Forja chica, y el motor de escenas con líneas sin ventana.
- **Choque al unir, corregido:** la beta deja esperar dos clics en el servidor y `e1/layers` solo recordaba uno, así que el primero se quedaba sin corrección. Ahora los recuerda `ToldPresses`.
- **Fallo encontrado jugando, corregido:** la corrección de un clic guardado podía llegar un instante antes de que el golpe empezara en la pantalla del jugador; se ignoraba y quedaba el gesto equivocado (`arena-corrected-kept`). `ComboState.correct` la guarda.
- **Forja chica:** el borde de brasas se distingue en el mapa, y el aviso de cómo salir no sigue fuera.
- **Robot:** una escena hablada seguía viva en la siguiente; leer otra vez el archivo de ajustes, medio segundo después de guardarlo, apagaba lo que la escena nueva había encendido; `gear-mining` dependía de tener la ventana delante.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, 2127 pruebas, 0 fallos, y las reglas limpias. Jugadas las escenas de las ramas y las que tocan: 1727 comprobaciones en seis partidas, 18 fallos; dos del núcleo nuevo a la fuerza (uno esperado, otro de la escena), uno del mod y los demás del robot. Corregidos y jugados otra vez con todas las `deep-*`: 425 de 425. Los tres mundos de muestra, 322 de 322. `runPlaytestPair`, 44 de 44, con hasta 200 ms de retraso. Una parte vacía falla con su mensaje. Servidor: `Done (`. Cinco agentes revisaron la unión y otros cinco intentaron refutarlos; seis miraron las 285 láminas nuevas o cambiadas.
**Falló o quedó raro:** lo visto en las láminas está en `pendientes-prueba-final.md`; casi todo es del dibujo del núcleo nuevo y va a la 1.08. Con `-Pcore=new` hay comprobaciones escritas para el combate de antes que fallan, y es normal (`body-dash-hit`).
**Sin probar:** la partida completa sobre esta unión, que corre al cerrar la entrega (D-080). Los lugares y las escenas de la saga con dos jugadores.
**Sigue:** 1.08 (Arena B), 1.10, 1.26 y 1.19; las demás de E1, según lo que espera cada una en la hoja de ruta.

---

## 2026-12-29 · La primera beta: 0.1.0-beta.1

**Quién:** Claude Code
**Qué se hizo:** la rama `release/0.1.0-beta` (D-081) junta `join/e1-first` (dash a mitad de precio, velocidad, espadas en primera persona, simulador y mundos de muestra), los arreglos de `fix/join-rivals` y `fix/join-arena`, y la ficha de `ci/store-page`.
- **Gorm no volvía a su sitio** ni reponía sus pilares: gira despacio y, más rápido, daba vueltas alrededor de su camino. Ahora acorta el paso hasta mirar hacia allí (`Turning`).
- **El golpe que el jugador ve dar ya no se pierde** si justo después se cubre, hace un dash, lanza un hechizo, cambia de arma o la guarda. El cliente avisa (`StrikeLandedPayload`) y el servidor solo lo cree del tajo en curso y dentro de 2 ticks. El clic hecho detrás de otro que esperaba tampoco se pierde.
- **El rayo en la cara ya no tapa la vista,** tampoco el que devuelve la égida de otro (`SpeckSize`, `BoltMath.leaves`).
- **Sin nada en la mano no hay estela de acero** (`BladeCuts.leaves`).
- **CurseForge:** proyecto `1917930` creado con el navegador del dueño; el dueño guardó la clave en GitHub. Los textos decían 17 habilidades en cuatro ramas; son 22 en cinco.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, 1896 pruebas, 0 fallos. Partida completa: 3165 comprobaciones, 2 fallos, los dos de la escena (`body-empty-hands` contaba el blanco de los ojos; `sworn-tower-blinks` miraba menos tiempo del que Ysra tarda en trasladarse dos veces); corregidas y jugadas, pasan. Mundo con terreno: 131 de 131. Servidor: `Done (`. Miradas las 459 láminas que cambiaron: nada que impida publicar.
**Leído, sin comprobar:** el paso 111 a 115 de `gorm-blows` caminaba solo; corregido, y la escena pasa.
**Falló o quedó raro:** lo visto en las láminas está en `pendientes-prueba-final.md`. Nadie ha jugado con varias personas.
**Publicada** el 2026-12-29, a petición del dueño: la etiqueta `v0.1.0-beta.1` creó la release de GitHub y subió el archivo a CurseForge a la primera (los tres trabajos en verde). CurseForge lo muestra como beta, Minecraft 1.21.1, NeoForge y Java 21, en revisión. La página quedó con los textos nuevos y la imagen del árbol de cinco ramas.
**Sin probar:** el `.jar` publicado, instalado en un Minecraft normal; se probó el mismo código desde el proyecto.
**Sigue:** esperar a la moderación de CurseForge y las impresiones del dueño; después, unir las ramas de la saga.

---

## 2026-12-29 · La automatización también sube a CurseForge

**Quién:** Claude Code
**Qué se hizo:** trabajo `curseforge` en `.github/workflows/build.yml`, apagado hasta que el dueño ponga su clave (D-100). La decisión de la automatización pasa a ser la 100, porque `saga` ya usaba ese número para otra cosa.
**Comprobado** (compilado o visto correr): `mc-publish` 3.3.2 de verdad contra un CurseForge falso y sin conexión: manda el `.jar` como Minecraft 1.21.1, NeoForge, cliente y servidor, Java 21; una versión con guion sale como beta; si CurseForge la rechaza, el trabajo falla.
**Leído, sin comprobar:** la subida real a CurseForge y la creación de la release: solo corren con una etiqueta de versión.
**Falló o quedó raro:** `mc-publish` tomaba `v0.2.0-beta.1` por versión estable; se le dice el tipo a mano.
**Sigue:** el dueño crea el proyecto y la clave en CurseForge; unir `ci/build-release` a `main`.

---

## 2026-12-28 · Dash barato y todos más rápidos

**Quién:** Claude Code, con un agente revisor
**Qué se hizo:** D-076, en la rama `feat/swift`, que parte de `e1/sim`. El dueño pidió parar un rato con el trabajo a medias; nada de esto está en `saga`.
**Comprobado** (compilado o visto correr):
- `./gradlew build` en verde: 1815 pruebas unitarias, 0 fallos, 4 omitidas. Las cuatro comprobaciones de las reglas, limpias antes de los arreglos de la revisión.
- Escenas de dash, estamina, rodar y rival que retrocede: 91 comprobaciones; el único fallo era la cifra vieja de `dash-jump`, que después pasó. Miradas 6 de las 22 láminas.
**Falló o quedó raro:** una partida se cayó porque se recompiló en la misma carpeta con el juego abierto (`NoClassDefFoundError: OrenModel$1`). No es del mod: no compilar en una carpeta mientras se juega en ella.
- Rivales y guardianes jugados: 583 comprobaciones, 3 fallos. Uno era del mod (se inclinaba como quien corre al saltar hacia atrás), corregido; dos eran de la escena `deep-enter`, que cruzaba la luz sin quedarse dentro. Jugadas otra vez, pasan.
- Una vez, tras `deep-enter`, el mundo no terminó de cerrarse; no se repitió en cuatro intentos (`roadmap.md`, pendientes menores).
**Sigue** (segunda pausa, 2026-12-29):
- `feat/swift`: servidor dedicado, partida completa y mirar las láminas (de la última partida casi ninguna se miró).
- Listas y revisadas, sin unir: `e1/sim`, `e1/samples` y `feat/fp-swords`.
- `e1/pair`: la 1.04 está en commit; su revisión quedó a medias, con cambios sin commit en la carpeta.
- `e1/layers`: segunda mitad de la 1.07 a medias; último commit provisional, para rehacer, y cambios sin commit.
- Al unir `e1/sim` con `feat/swift`, medir de nuevo la tabla de `GuardiansTest`.

---

## 2026-12-27 · Un rival solo se va si huyes tú

**Quién:** Claude Code, con agentes revisores
**Qué se hizo:** la regla que eligió el dueño (D-074). Pieza nueva: `rival/core/Tether`. La revisión halló dos fallos más, corregidos: el que espera la revancha se curaba si le disparabas quieto desde lejos (ya pasaba antes), y si te mataba lejos de su puesto volvía a él y dejaba sola tu lápida (lo causó el primer arreglo).
**Comprobado** (compilado o visto correr):
- Antes del arreglo, en el juego: abandonaba a 40,3 bloques el errante y a 24,2 el que espera. Después, pelean a 50 y a 34 sin curarse, y ambos sueltan a quien huye. Escenas `rival-backs-away`, `rival-backs-away-waiting`, `rival-runs-from`, `rival-shot-from-afar` y `rival-kills-far-off`.
- `./gradlew build` en verde: 1798 pruebas unitarias, 0 fallos, 4 omitidas. Servidor dedicado hasta `Done (8.953s)`. Las cuatro comprobaciones de las reglas, limpias.
- Partida completa sobre `df562ff`: 1944 y 1026 comprobaciones en dos juegos, y 131 en el mundo normal jugado solo. Un fallo, `farness-wolf`, que era del límite de la escena (abajo). Las 725 láminas, miradas por agentes: nada nuevo roto por estos cambios.
- Después solo cambiaron tres escenas, y se jugaron otra vez: `path-*` (39 comprobaciones, sin fallos), `farness*` (68; los 2 fallos eran de `rival-farness`, abajo) y, ya corregida, `rival-farness` doce veces (36, sin fallos).
**Falló o quedó raro:** en la misma revisión salió que un rival podía quedarse quieto hasta 15 s al volver a su sitio, porque el camino acaba a más de 1,5 bloques. Ahora basta con 2,25; los guardianes siguen volviendo al centro de su sala.
- El primer golpe a un rival que espera se borraba a veces (1 de 8 en `rival-first-blow`): aún quieto, creía que la herida era de una pelea acabada y se curaba. Es antiguo. Corregido.
- `path-road` falló una vez con otro juego abierto: el Ascua guía no llegó a lanzarse. No se repitió, ni con otro juego al lado. Causa desconocida; la escena ahora espera a tener el Ascua en la mano y dice si salió. `path-all` pasó por 1 ms su límite de 100 en esa misma partida. El mundo normal se juega ahora solo, al final.
- `farness-wolf` pedía que el lobo llegara a 0,6 bloques; a veces se para solo a 0,9. La Lejanía frena a los demás a unos 1,4: el límite es ahora 1,1.
- `rival-farness` falló una vez: el caballero ya había empezado un golpe al levantarse la Lejanía. Provocado diez veces: lo termina, no hiere y no empieza otro. La escena ahora espera a que acabe.
- Visto en las láminas y sin corregir: en `roadmap.md`, "Pendientes menores".
**Sigue:** lo mismo que la entrada de abajo: el juicio del dueño.

---

## 2026-12-27 · Arena A, Hojas gemelas y la guía, listas para el dueño

**Quién:** Claude Code, con agentes constructores y revisores
**Qué se hizo:**
- Unidas en `saga` las piezas de la Arena A, la rama Hojas gemelas (antes «wawi»; el dueño pidió otro nombre) y la guía rápida que pidió el dueño. Reglas: D-070 a D-072.
- Parry con retraso de red: pantalla y servidor muestran los mismos golpes. Corregidos 21 de los 23 hallazgos de la revisión final.
- Defectos que solo se veían en las láminas: el arma fuera del puño al rodar en primera persona, las runas de la Égida delante de los ojos, los brazos cruzados en la Tormenta de filos y el aviso de ascuas encima del jefe que cae (ahora espera; con Vhal, hasta las últimas palabras).
- El robot: lee los avisos del servidor en cada tick, no recibe el teclado ni el ratón de quien usa el computador, y cinco escenas muestran lo que decían.

**Comprobado** (compilado o visto correr), con el código final del juego (0ef1f32):
- 1784 pruebas unitarias, 0 fallos (4 no se ejecutan); reglas 1 a 4 limpias; `runServer` hasta `Done (3.972s)`.
- Partida completa: 2954 comprobaciones, 0 fallos. Mundo normal, semilla 42: 131, 0 fallos. Las 721 láminas, miradas por seis agentes, con otros seis comprobando lo que señalaban.
- Después cambiaron solo cuatro escenas del robot (no el mod): Gorm en los muros y Vhal en el borde tienen una foto por embestida, el Caballero de prueba lleva su espada y una foto del camino se tomaba tarde. Repetidas esas y todas las de la arena: 386 comprobaciones, 0 fallos; `path-road` en el mundo normal: 34, 0 fallos. La partida completa no se repitió por eso.

**Falló o quedó raro:**
- `gorm-duel` falló en una partida completa. Primero lo atribuí al robot y me equivoqué: cambiarlo lo empeoró y lo deshice. Repitiéndolo con trazas salieron fallos reales del juego, ya corregidos (D-073): Gorm se quedaba quieto junto a muros y esquinas, rozar un muro cortaba su embestida, y a Vhal le pasaba lo mismo en el borde de su sala; además podía embestir contra su propio yunque. El duelo exacto que falló (18 embestidas) no volvió a salir: no está probado que esto lo explique.
- `rival-low-floor` falló una vez en arena de almas: medía a una hora fija y el arcanista tarda un tiempo al azar en fijarse en alguien. Ahora mide lo más lejos que llega.
- El juego se colgó dos veces al salir del mundo desde el robot. Es de Minecraft (ver `tech-stack.md`); el robot espera ahora a que termine de cargar. Un jugador que salga justo al llegar a un sitio nuevo podría verlo, con o sin el mod.
- `guard-yields` falló una vez (2:49 del 27) y no volvió en 61 repeticiones ni en la partida siguiente. Causa desconocida; se sospecha del teclado o el ratón del dueño, que entraban en la partida. Ahora la escena dice qué pantalla había.
- `deep-hides-blade` pasó el límite por un tick. En 22 partidas Vhal pega de 10 a 13 veces, con pausas de 65 a 141 ticks: es azar. El límite subió de 140 a 160.
- `path-all` midió una vez un tick de 119 ms (límite 100) con el computador ocupado; después, 45.
- Defectos menores a la vista, sin corregir: humo de la bola de escoria y ascuas del parry de Oren justo delante de los ojos (serviría `NearEyes`), igual que las runas de los proyectiles arcanos que te dan de cerca (`ArcaneBolt.impact`); la cabeza entra en el muro en un dash, un salto de pared o al rodar contra él; alguna enredadera suelta en el aire en un Corazón de Bruma de la selva; las cabezas se tocan en un Contrafilo con muro detrás.

- El Arcanista errante se curaba entero si la pelea se alejaba 40 bloques de donde empezó, aunque retrocediera él. Corregido después: entrada de arriba.

**Sigue:** que el dueño juegue `docs/context/pruebas-arena-a.md`. Nada de la historia se construye antes.

---

## 2026-12-25 · Pausa pedida por el dueño: Arena A uniéndose y wawi a medias

**Quién:** Claude Code
**Qué se hizo:** construidas las cinco piezas de la Arena A (`arena/core`, `draw`, `room`, `moves`, `defence`) y el simulador de duelos (`saga-sim`). Diseñada la rama `wawi` (D-070). El dueño pidió pausa y se detuvieron los agentes.
**Comprobado** (compilado o visto correr): cada pieza por separado, con sus escenas: movimientos 98 de 98, defensa 79 de 79, sala 50 de 50. Unidas, todavía nada; ni partida completa ni `runServer`.
**Falló o quedó raro:** el simulador halló trucos que ganan al Caballero casi sin habilidad (caminar atrás y pegar, 98 %, también en el juego de hoy). Cambios propuestos en `TrickTest.aKnightWithoutHoles`, sin aplicar.
**Sigue:** en `.claude/worktrees/` quedan **cambios sin guardar en commit**, no borrarlos: `arena-join` (las cuatro uniones hechas, falta comprobarlas y cerrar los trucos), `wawi-tree` (árbol, ascuas y reglas) y `wawi-body` (gestos). Al volver: terminar esas tres, conectar wawi al combate unido, partida completa, revisión y entrega al dueño.

---

## 2026-12-25 · La saga: diseño y plan completos, y empieza la Arena

**Quién:** Claude Code, con agentes diseñadores, críticos y constructores
**Qué se hizo:** diseño completo de la saga y su hoja de ruta en siete entregas (D-069), en la rama `saga`. Corregidos los 78 fallos que hallaron tres críticos, y los que quedaron tras una segunda revisión. Empezó la Arena A en las ramas `arena/*`.
**Comprobado** (compilado o visto correr): los cinco programas de cálculo de `specs/saga/cuentas/` corren sin error. Nada de la saga se ha jugado.
**Leído, sin comprobar:** las afirmaciones técnicas del diseño, contra el código y el `sources.jar`.
**Falló o quedó raro:** el simulador de enemigos da 78 s al Oren de hoy y el del mod 68; las duraciones de los jefes son un punto de partida.
**Sigue:** unir las piezas de la Arena, jugarla con el robot, revisarla y entregarla al dueño.

## 2026-12-26 · GitHub Actions: comprobar cada push y crear releases

**Quién:** Claude Code
**Qué se hizo:** `.github/workflows/build.yml` y `tools/check-rules.sh`, que reúne las cuatro búsquedas de las reglas 1 a 3 (D-100). Solo se publica desde `main`. Hecho en la rama `ci/build-release`, que sale de `main`; D-069 y D-070 están en `saga`. `.gitattributes` fija finales de línea de Linux para los `.sh`.
**Comprobado** (compilado o visto correr): en una copia limpia del repositorio, `./gradlew build` y las 954 pruebas unitarias. En un contenedor Linux, `check-rules.sh` pasa limpio y detecta una violación puesta a propósito de cada búsqueda; la comprobación de la etiqueta y la orden de la release, con un `gh` de mentira. El `.jar` tiene el mismo contenido que el anterior, así que no se corrió `runPlaytest` ni `runServer`.
También en GitHub, desde la rama `ci/build-release`: todo en verde en dos minutos, con el `.jar` guardado.
**Leído, sin comprobar:** la creación de la release, que solo corre con una etiqueta de versión.
**Sigue:** unir la rama a `main`. Lo pendiente de la saga está en la bitácora de la rama `saga`.

---

## 2026-12-25 · Todas las ramas juntas en `main`

**Quién:** Claude Code, a pedido del dueño
**Qué se hizo:** `main` avanzó hasta `primera-version`, que ya contenía todas las demás ramas. Sin conflictos. Después, también a pedido del dueño, se subió `main` a GitHub y se borraron las 39 ramas locales ya juntadas. Las entradas viejas que nombran una rama hablan de trabajo que hoy está en `main`.
**Comprobado** (compilado o visto correr): en `main`, compilación y 954 pruebas unitarias en verde; `runServer` hasta `Done (4.895s)`. El código es el mismo de `primera-version`, así que la partida no se repitió.
**Falló o quedó raro:** nada.
**Sigue:** el juicio del dueño.

---

## 2026-12-25 · Primera versión, tercera tanda y cierre: guardianes, camino y revisión final

**Quién:** Claude Code, con agentes constructores y revisores
**Qué se hizo:** unidos en `primera-version` Oren, Ysra y Gorm; el camino (Ascua guía, marcas del mapa, consejos, logros); las correcciones de la revisión anterior; y las de la revisión final. Reglas nuevas en D-067 y D-068. Lista para el dueño: `pruebas-primera-version.md`.
**Comprobado** (compilado o visto correr):
- 954 pruebas unitarias; compilación y comprobaciones de las reglas 1 a 3 limpias.
- `runServer` hasta `Done (5.585s)` con el código final (d09bce0).
- Partida completa en dos juegos a la vez con 5a899ee: 1565 comprobaciones, 2 fallos (abajo). Después cambiaron dos cosas y se repitieron sus escenas: Vhal junto a su yunque (106 comprobaciones, 0 fallos) y hasta dónde se acercan los rivales al golpear (todos los duelos y guardianes: 318, 0 fallos). La partida completa no se repitió con esos dos cambios.
- Mundo normal, semilla 42, con sus ruinas y el camino por tramos: 122 comprobaciones, 0 fallos (el código de 5a899ee).
- El mundo viejo de prueba abre sin perder nada: 10 comprobaciones, 0 fallos.
- Las 436 láminas de la partida final, miradas por seis agentes en páginas de contacto y a tamaño completo donde algo parecía raro: nada roto; siete detalles señalados, uno del mod (abajo).
**Falló o quedó raro:**
- Detrás del yunque de Vhal se podían pasar 155 ticks sin recibir un golpe. Corregido.
- Un Corazón de Bruma tenía lava dentro. El primer arreglo, subir la orilla, no servía: la laguna venía del chunk vecino, después de excavar. Ahora no nace donde hay una ruina. La prueba solo miraba agua; ahora también lava.
- La luz de aviso del Caballero y de Oren quedaba, de cerca, detrás de la barra de vida.
- Oren daba su paso hasta tocar al jugador (0,8 bloques) y su cuerpo tapaba la cámara de quien se cubría. Los rivales se detienen a 1,3.
- La escoria de Gorm podía caer delante de quien camina.
- `bestiary-roof` duraba menos de lo que el Acechador puede esperar. Alargada; tres repeticiones bien.
- `gorm-blows`, sola, falló una vez 19 de 22. Se cree que su sala se descargó y volvió con otro Gorm; no está demostrado. La escena ahora espera a que la sala esté lista y no ha vuelto a pasar.
- Con dos juegos a la vez pueden fallar a ratos `foundry-jets`, `sworn-ceremony` y `farness-wolf`. En `foundry-upper`, a veces la foto sale antes de que se dibuje la sala de al lado y se ve cielo por la puerta.
**Nadie lo ha comprobado:** los sonidos, la dificultad con una persona, dos jugadores de verdad, el camino entero en una sola sesión, el modo extremo y la subida a pie a la torre.
**Sigue:** el juicio del dueño.

---

## 2026-12-25 · Primera versión, segunda tanda: armas, bestiario, rivales, ruinas, mazmorra y final

**Quién:** Claude Code, con seis agentes constructores y cinco revisores que no habían construido nada de esto
**Qué se hizo:** unidas en `primera-version` la picada, el Filo arcano y las armas de guardián; los cuatro mobs de la Bruma; el Caballero y el Arcanista; las ruinas con sus trampas; la Fundición; y la Fragua Honda con Vhal y el final. Lo que no estaba en el diseño, en D-066. Pieza nueva para los guardianes: `rival.Vigil` (quién gana, trofeo, sello, trampa que se cierra, lápidas en la entrada).
**Comprobado** (compilado o visto correr): 850 pruebas unitarias; `runServer` hasta `Done (4.261s)`, antes de añadir `Vigil`; partida completa en tres juegos a la vez, unas 1130 comprobaciones, 11 fallos. Repetidas a solas esas escenas y las de Vhal que un error había cortado: ninguna sigue fallando. La mayoría eran de tiempo, con tres juegos compartiendo el procesador.
**Falló o quedó raro:**
- Un zombi se quedaba 52 ticks quieto frente al jugador antes de su primer golpe, porque el objetivo de ataque de Minecraft descansa 20 ticks entre un acercamiento y otro. Ahora, a menos de 12 bloques, descansa 4; la escena mide 6 ticks.
- El juego de pruebas se adelantaba a un servidor lento, y un error en una escena cortaba todas las siguientes. Ahora espera al servidor y sigue con la escena que toca.
- Repetida la partida completa en dos juegos: 1148 comprobaciones, 18 fallos; esas diez escenas, solas, 0 fallos. La causa de casi todos no era la lentitud: una escena de Vhal acaba con el jugador quemado y la siguiente empezaba con un muerto. Ahora el juego de pruebas lo revive antes. `rival-fall` mataba al jugador antes de que empezara el duelo; corregida. Quedan `farness-wolf` y `bestiary-roof`, que dependen de por dónde camine un mob.
- La revisión confirmó 31 defectos de código y descartó 4 (aquí se escribió 26 por error; uno grave: Vhal podía cargar por su puerta y caer a la lava) y señaló 21 detalles de imagen. Se corrigen en las ramas `fix/*`.
**Sigue:** unir los tres guardianes, el camino y las correcciones; partida completa; el camino entero en un mundo normal; revisión final.

---

## 2026-12-25 · Primera versión, primera tanda: seis cimientos unidos

**Quién:** Claude Code, con seis agentes, cada uno en su propia copia del repositorio
**Qué se hizo:** diseño y plan de la primera versión (D-064). Construidas y unidas en la rama `primera-version`: enemigos que avisan, guardia con parry y crítico, movimiento nuevo (pared, planeo, impulso, cámara al hombro), fragua con árbol, frasco y temple, la Bruma, y la lápida con el mapa. Lo que no estaba en el diseño, en D-065.
**Al unir:** una sola lista de criaturas que no se aturden; los golpes propios dicen ellos mismos si se pueden parar; la estamina máxima del árbol vale también para la guardia, el planeo y el crítico. Nueva pieza compartida: la onda por el suelo (`foe.GroundWave`). Contratos de las ruinas y los guardianes (`rival.Arena`, `rival.Guardian`, `ruin.EmberTraps`, `ruin.Steles`), todavía vacíos.
**Comprobado** (compilado o visto correr): compilación y pruebas unitarias; `runServer` hasta `Done (3.886s)` con las seis partes; partida completa de 818 comprobaciones en dos juegos a la vez (unos 11 minutos). Fallaron 7: seis eran escenas viejas que al juntar las partes ya no valían, y una era un fallo real. Corregidas, se repitieron esas escenas, las cuatro de parry incluidas, junto con las que unen partes y la onda ya adelgazada: 59 comprobaciones, 0 fallos. La partida completa no se repitió después. Las 260 láminas se miraron en miniatura, no una por una a tamaño completo. Escenas nuevas que juntan partes (`TieScenes`).
**Falló o quedó raro:** en un grupo de seis zombis, los de afuera casi nunca atacaban, porque el turno era siempre del más cercano. Ahora esperar también acerca el turno.
**Sigue:** segunda tanda (tareas 7 a 11 y 13 del plan).

---

## 2026-12-25 · Peleas, Parte 1: sin Epic Fight, con estamina propia

**Quién:** Claude (asistente), a pedido del dueño, que hizo antes una copia de sus mundos
**Qué se hizo:** en la rama `peleas-parte-1`, sin juntar con `main`, un commit por tarea:
- Estamina propia, con su barra y sus opciones.
- Un solo lugar decide qué defensa para un golpe: `DefenseListener`.
- Epic Fight fuera: el puente, la dependencia y el modo batalla.
- Escenas nuevas: `stamina-*`, `defense-order`, `aegis-blow`, `old-world-open`. `combat-off` y `farness-fall` cambiaron a lo que pasa ahora.
- Documentos al día. Detalles y razones en D-063.
**Comprobado** (compilado o visto correr):
- `./gradlew build` en verde.
- `runPlaytest` completo: 327 comprobaciones, 0 fallos; miradas las 149 láminas.
- `runServer` llega a `Done (`, también con su mundo viejo.
- Un mundo hecho con Epic Fight abre sin él: 10 comprobaciones, 0 fallos. Solo se pierde lo de Epic Fight.
**Leído, sin comprobar:** nada nuevo.
**Falló o quedó raro:**
- `stamina-refused` esperaba ver el valor adelantado de la barra un tick después; en un solo jugador la respuesta del servidor llega antes. Ahora comprueba el gesto, que prueba lo mismo.
- El mundo del dueño no se abrió. El mundo de prueba viejo está en `build/old-world` y el del servidor, de antes del cambio, en `build/server-world-before`: `gradlew clean` borra los dos.
- Otro agente revisó toda la rama: nada crítico ni importante, seis detalles menores. Los textos viejos se corrigieron; los otros cinco están en `roadmap.md`.
**Sigue:** que el dueño juegue `pruebas-peleas-parte-1.md`, y el plan de la Parte 2 (guardia, parry y el zombi que avisa).

---

## 2026-12-25 · Diseño de las peleas estilo souls

**Quién:** Claude (asistente) y el dueño, en conversación (24 y 25 de diciembre)
**Qué se hizo:** sin tocar código.
- Decisiones del dueño: D-058 a D-062 (todos avisan y pocos duelan, revancha, lápida, minimapa propio, árbol de habilidades y con qué se empieza, orden de construcción).
- Base técnica: `research/2026-12-25-peleas-base-tecnica.md`, de siete lectores y dos verificadores.
- Diseño: `docs/superpowers/specs/2026-12-25-peleas-design.md`. Lo revisaron cuatro lectores; sus 31 hallazgos se resolvieron en el texto.
**Comprobado** (compilado o visto correr): nada; no hubo código.
**Leído, sin comprobar:** toda la base técnica. Las cuentas de equilibrio de los rivales son cálculos de un revisor.
**Falló o quedó raro:** la primera versión premiaba aporrear: el empujón impedía que el zombi avisara y bloquear golpes rompía la postura del Caballero. Corregido en el diseño (secciones 7.1, 10.1 y 10.2).
- El dueño aprobó el diseño el 25 de diciembre y pidió el plan de la Parte 1, sin construir.
- Plan: `docs/superpowers/plans/2026-12-25-peleas-parte-1.md`, seis tareas. Lo revisaron tres lectores contra el código, el juego y los diseños; sus 11 hallazgos distintos están corregidos. El más importante: el aturdido de caída que corta la Lejanía es de Epic Fight y se va con él.
**Sigue:** que el dueño apruebe el plan, elija cómo construirlo y copie sus mundos (`run/saves`). Los objetos de Epic Fight que haya en ellos desaparecerán.

---

## 2026-12-24 · Cuerpo articulado, dos hechizos y equipo propio

**Quién:** Claude (asistente), con varios agentes a la vez, a pedido del dueño (D-051)
**Qué se hizo:** en la rama `cuerpo-hechizos-equipo`, sin juntar con `main`:
- **Cuerpo:** codos, rodillas y cintura; marcha propia; gestos para los tajos, el dash, el doble salto, la caída fuerte y los cinco hechizos (D-053, D-054).
- **Hechizos:** Lejanía (Z) y Convergencia (Y), con una mano de cinco dedos en primera persona (D-055).
- **Equipo:** vesperita: mena, herramientas, espada, espadón, dagas y armadura (D-056).
- **Encadenar:** espada, magia y movimiento se cortan unos a otros sin saltos (D-057). Salió de dos revisiones: una del conjunto, con 20 hallazgos (varios repetidos), y otra de esos arreglos, con 6. Todos corregidos. Una tercera revisión, de los últimos arreglos, no encontró nada.
- El dueño fijó el corazón del mod: peleas estilo souls (D-052). Es la etapa que sigue y no tiene código.
- Lista corta para el dueño: `pruebas-cuerpo-hechizos-equipo.md`.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, 396 pruebas unitarias; búsquedas de `AGENTS.md` limpias (la tercera lista los cuatro `*Network.java`); `runServer` llega a `Done (`, sin errores; `runPlaytest` completo, 309 comprobaciones y ninguna falla. Láminas miradas: todas en la primera partida completa; después, las de lo que tocó cada arreglo.
**Leído, sin comprobar:** una partida con dos personas de verdad (se probó con un segundo jugador simulado), los sonidos, sombreadores y el rendimiento en un ordenador lento.
**Falló o quedó raro:**
- Un golpe podía hacer daño sin que se viera el arma: al saltar, al cargar un hechizo o con un toque muy corto de Convergencia. Corregido, con sus escenas.
- Una comprobación en verde no ve una mano que desaparece un instante. Esas escenas toman una captura por tick, y hay que mirarlas.
- La rueda de gestos de Epic Fight no se abre con la Y (D-055).
**Sigue:** que el dueño juegue la lista. Después, `superpowers:brainstorming` con el dueño para la etapa de peleas (D-052); lo primero es decidir si el parry va antes o después de quitar Epic Fight, porque D-046 y D-052 no coinciden. Nada se subió a GitHub.

---

## 2026-12-24 · Combate propio, paso 1: animaciones, pruebas que se juegan solas y propuesta nueva

**Quién:** Claude (asistente), a pedido del dueño
**Qué se hizo:**
- Los pendientes menores de las Tareas 4 y 5, la Tarea 6 (tres tajos en tercera persona) y la Tarea 7 (brazo y espada en primera persona).
- `./gradlew runPlaytest`: un mod de desarrollo que juega solo 26 escenas de todo el mod, comprueba resultados y guarda láminas de capturas. Es regla del dueño (D-049, `AGENTS.md`).
- Una revisión independiente de las Tareas 6 y 7: nada crítico, un fallo importante (la espada bajaba fuera de la vista al acertar), ya corregido. Los menores quedan en el plan.
- Tarea 8: lista corta para el dueño, decisiones D-049 y D-050, documentos al día.
- Pedidos nuevos del dueño en la hoja de ruta: herramientas, armas y armaduras propias; cuerpo articulado y habilidades animadas; dos hechizos nuevos. Propuesta corta en `docs/superpowers/specs/2026-12-24-cuerpo-y-dos-hechizos-propuesta.md`, sin código.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, 248 pruebas unitarias; búsquedas de `AGENTS.md` limpias; `runServer` llega a `Done (`; `runPlaytest` completo, 39 comprobaciones y ninguna falla; láminas miradas.
**Leído, sin comprobar:** el combo visto en otro jugador (nadie jugó de a dos) y la recarga de animaciones con F3+T.
**Falló o quedó raro:**
- La espada que desaparecía al acertar no se veía en las primeras capturas, porque eran tajos al aire. Las escenas de combate deben pegarle a algo.
- Un clic en el mismo tick en que se cambia a la espada llegaba al servidor antes que el cambio de arma, y se rechazaba. Corregido.
- Epic Fight pinta un contorno, una flecha y una barra de vida sobre el objetivo; no hay cómo quitarlos desde el mod.
**Sigue:** que el dueño juegue la lista de `pruebas-combate-paso-1.md` y elija por dónde seguir. Después, `superpowers:brainstorming` con el dueño para el diseño elegido. Nada se subió a GitHub.

---

## 2026-12-24 · Combate propio, paso 1: Tareas 4 y 5 (golpes con daño)

**Quién:** Claude (asistente), a pedido del dueño
**Qué se hizo:**
- Tarea 4: datos del combate por jugador, sección `combat` en la configuración, tipo de daño `doomforge:strike` y Epic Fight callado (sin modo batalla, sin su modelo ni su cámara).
- Tarea 5: el clic con espada lanza el combo. El cliente lo juega al momento y el servidor decide el daño.
- D-048: mascotas, aldeanos y animales pacíficos solo reciben el golpe si la mira les apunta.
- Una revisión independiente de los dos commits no encontró nada crítico. Se corrigió:
  - cancelar una carga de la Descarga dejaba la espada sin pegar hasta unos 3 segundos;
  - un tajo al aire cerca del dragón del End lo hería, porque su caja es enorme;
  - la R dejaba la barra de Epic Fight en pantalla;
  - en creativo, el clic sobre pasto o flores no hacía nada;
  - una mascota cerca de la mira le quitaba el golpe al enemigo.
- Los pendientes menores quedan en el plan, en "Cambios tras la revisión".
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, 243 pruebas unitarias; búsquedas de `AGENTS.md` limpias (la tercera lista los tres `*Network.java`); `runServer` llega a `Done (`. Además, un jugador simulado en el servidor de desarrollo, con código desechable que no está en el repositorio, dio los tres golpes: daño, objetivo secundario, encantamientos, durabilidad y corte por dash dieron lo previsto. Los fallos de la carga cancelada, el dragón y la mascota se reprodujeron antes de corregirlos.
**Leído, sin comprobar:** todo lo del cliente: los clics, la tecla R, el modelo, la cámara, los sonidos y el arreglo del creativo. Compila, pero nadie lo vio en el juego.
**Falló o quedó raro:** el combo todavía no tiene animación (Tareas 6 y 7).
**Sigue:** la prueba del dueño con `pruebas-combate-paso-1.md`. Después, la Tarea 6; antes de empezarla hay que decidir el reloj del combo en el cliente.

---

## 2026-12-24 · Combate propio, paso 1: Tareas 1 a 3 (núcleos)

**Quién:** Claude (asistente), a pedido del dueño
**Qué se hizo:** en la rama `combate-propio`, un commit por tarea del plan `docs/superpowers/plans/2026-12-21-combate-propio-paso-1.md`:
- Commit de la aprobación del diseño y del plan del paso 1, que estaban sin guardar.
- Tarea 1: máquina del combo (`dev.doomforge.combat.core`), más los datos del último dash en `MobilityState` y el contador de hechizos en `SorceryState`.
- Tarea 2: a quién alcanza un golpe (`ArcRule`) y cuánto daño y empujón hace (`StrikeMath`).
- Tarea 3: animación por fotogramas (`dev.doomforge.anim.core`): curvas, muestreo, estirado de tiempo, reproducción y lectura del formato.
- Dos ajustes respecto del plan. En `ComboStateTest`, los dos `STARTED` importados chocaban y uno va con su nombre completo. En `ClipPlayback`, si una animación se corta durante su primer tick, se desvanece desde donde iba y no desde el máximo.
- Una revisión independiente de los tres commits encontró cuatro fallos importantes, ninguno crítico (D-047):
  - cliente y servidor podían jugar golpes distintos si el clic llegaba 11 o 12 ticks después del golpe anterior. Corregido;
  - cambiar de arma justo después del impacto saltaba la recuperación y permitía pegar más rápido que el combo. Corregido;
  - las animaciones irían a saltos en mundos con muchas horas. Corregido;
  - un clic y un dash en el mismo tick le quitarían la protección al dash. Estaba en las instrucciones de la Tarea 5; se corrigió el plan.
- Quedan tres pendientes menores, anotados en el plan, en "Cambios tras la revisión".
**Comprobado** (compilado o visto correr): `./gradlew build` en verde, con 237 pruebas unitarias (eran 144). Cada fallo corregido en el código tuvo antes una prueba que lo reproducía. Las cuatro búsquedas de `AGENTS.md`, limpias (la tercera solo lista `MobilityNetwork.java` y `SorceryNetwork.java`).
**Leído, sin comprobar:** nada nuevo. `runServer` no se corrió: el cambio toca solo paquetes `core` y documentación.
**Falló o quedó raro:** nada del código nuevo se usa todavía en el juego; se conecta en las Tareas 4 a 6.
**Sigue:** la Tarea 4 (base común y Epic Fight callado), que termina con una prueba del dueño en el juego. Conviene que antes haga las pruebas de la Parte 2a (`pruebas-etapa-2a.md`), porque varias usan el modo batalla de Epic Fight, que la Tarea 4 apaga.

---

## 2026-12-21 · Combate propio: decisión de dejar Epic Fight, investigación y diseño

**Quién:** Claude (asistente), en conversación con el dueño
**Qué se hizo:**
- Investigación sobre animaciones de hechizos y sobre moverse mientras se ataca con Epic Fight: `research/2026-12-21-animaciones-y-combate-fluido.md`.
- Un ensayo desechable del gesto de la Descarga sobre el animador de Epic Fight. Compiló y `runServer` llegó a `Done (`, pero nunca se vio en el juego.
- El dueño decidió dejar de depender de Epic Fight, de a poco (D-045).
- Investigación técnica del combate propio, con verificadores adversarios: `research/2026-12-21-combate-propio-base-tecnica.md`. Todo es posible sin mixins, con dos líneas de *access transformer*.
- Diseño del combate propio, revisado por tres lectores-constructores: `docs/superpowers/specs/2026-12-21-combate-propio-design.md`.
- Las decisiones del dueño quedaron en D-046. Una es quitar Epic Fight antes de la guardia y el parry.
- El ensayo se borró a pedido del dueño. La rama `spike/gesto-descarga` no tenía commits propios y también se borró. Los documentos están en la rama nueva `combate-propio`, creada desde `etapa-2a-hechiceria`.
**Comprobado:** el ensayo compiló (`./gradlew build`) y el servidor dedicado arrancó con él. Después de borrarlo, el código vuelve a ser el de `etapa-2a-hechiceria` (52e2802).
**Leído, sin comprobar:** todo lo de la investigación del combate propio. Se leyó en las fuentes de NeoForge 21.1.268 y con javap sobre Epic Fight; nada corrió todavía.
**Falló o quedó raro:** nada.
**Sigue:**
- Que el dueño apruebe el diseño del combate propio. Después, el plan del paso 1 (combo de espada).
- Siguen pendientes de la Parte 2a: las pruebas del dueño (`pruebas-etapa-2a.md`), su revisión de D-041 a D-044, y qué hacer con la rama `etapa-2a-hechiceria`.

---

## 2026-12-21 · Parte 2a (hechicería): código de las Tareas 1 a 6 y revisión final

**Quién:** Claude (asistente): un coordinador y un agente por tarea, con una revisión de código por tarea y una revisión final de toda la rama `etapa-2a-hechiceria`
**Qué se hizo:**
- Tareas 1 a 6 del plan `docs/superpowers/plans/2026-12-21-etapa-2a-hechiceria.md`: núcleo de esencia, reglas y Descarga; núcleo de puntería, Égida, Repulsión y barra; la esencia en el juego (guardado, sincronización y barra verde); lanzar hechizos por el servidor con la Repulsión; la Descarga arcana con carga; la Égida con desvío de proyectiles. Un commit por tarea.
- Correcciones que pidieron las revisiones de cada tarea: la Égida mide la dirección entre los centros de los cuerpos (R5); bloquea la magia de vanilla con origen aunque esté en `bypasses_shield` (R6, D-041); las flechas y tridentes desviados conservan su regla de recogida, y los anzuelos y perlas no se desvían (R7).
- Correcciones de la revisión final: la Descarga a quemarropa ya no atraviesa al mob que está pegado (se traza desde los ojos y, si hay algo, se golpea al momento); los colmillos de invocador cuentan desde el invocador (R8); las pociones arrojadizas se destruyen en vez de volver (R9); la Descarga golpea al dragón del End a través de sus partes; la Repulsión no toca la montura del jugador; la carga de la Descarga deja de crecer en la mayor carga que paga la esencia (R10, `BoltMath.maxAffordableCharge`, con pruebas); las barras de esencia y de estamina se dibujan encima de todas las filas de vanilla y del nombre del objeto elegido (la de estamina sube 5 píxeles respecto de la Etapa 1); `boltSpeed` mínimo 0,1 y `aegisTicks` mínimo 1, y la Descarga desaparece sola tras `ceil(boltRange / boltSpeed) + 20` ticks, aunque se guarde y se cargue (R11); el reloj de hechicería no avanza en el cliente el estado de otros jugadores.
- Documentos: D-042 a D-044 en `decisions.md`; notas en las secciones 7.2 y 7.3 del diseño de hechicería; etiqueta de certeza corregida en la investigación de la Etapa 2; nuevo bloqueo y preguntas abiertas en `roadmap.md`.

**Comprobado** (compilado o visto correr):
- `./gradlew build` en verde, con 144 pruebas unitarias (eran 136 antes de la revisión final).
- Las cuatro búsquedas de las reglas 1 a 3 de `AGENTS.md`: limpias; la tercera solo lista `MobilityNetwork.java` y `SorceryNetwork.java`.
- `./gradlew runServer` llegó a `Done (`.

**Leído, sin comprobar:** todo lo que se ve o se siente en el juego (golpes, desvíos, sonidos, barras, carga). Lo comprueba el dueño.
**Falló o quedó raro:** en el registro del servidor sigue el aviso de Epic Fight `Error while deserializing datapack for minecraft:wooden_sword` (no viene de DoomForge). Ninguna prueba falló.
**Sigue:** las pruebas del dueño en el juego de las Tareas 3 a 7, juntas (D-042), y que revise D-041 a D-044 y las preguntas abiertas de `roadmap.md`. Después, los documentos de la Tarea 7 y el cierre de la Parte 2a. Luego, el plan de la Parte 2b (Filo arcano).

## 2026-12-20 · Diseño de la Etapa 2: hechicería y duelistas

**Quién:** Claude (asistente), con el dueño
**Qué se hizo:**
- El dueño eligió seguir con la magia. Se diseñó y aprobó la hechicería (`docs/superpowers/specs/2026-12-20-hechiceria-design.md`, D-038).
- El dueño pidió sumar a la Etapa 2 dos enemigos nuevos y una espada encantada. Se escribió `docs/superpowers/specs/2026-12-20-etapa-2-design.md` (D-037, D-039, D-040).
- Se comprobaron seis piezas técnicas contra los jars fijados, con un investigador y un verificador por tema. Resultado en `research/2026-12-20-etapa-2.md`.
- Dos lectores-constructores revisaron los diseños. Sus preguntas se resolvieron: una la respondió el dueño (las flechas devueltas pasan a ser suyas); las demás quedaron marcadas en el texto como decisiones del asistente.

**Comprobado:** nada en el juego. Todo es diseño y lectura de bytecode y de fuentes.
**Falló:** nada.
**Sigue:** que el dueño apruebe el diseño de la Etapa 2. Después, el plan de la Parte 2a (hechicería).

## 2026-12-20 · Correcciones de la revisión del movimiento ágil

**Quién:** Claude (un agente), tras la revisión de código y de documentos del commit anterior
**Qué se hizo:**
- Aire, frenar con S (hallazgo importante): `AirControl.steer`, por encima de `T`, giraba la dirección mezclando dos vectores unitarios; con la entrada casi opuesta esa mezcla era casi perpendicular, así que con S y la cámara unos grados desviada el jugador salía de lado a casi la misma rapidez en vez de frenar. Ahora, con la entrada en contra, el giro se mezcla con el acercamiento directo a `T` en la dirección de la entrada, con peso `-cos` del ángulo: con S frena a lo largo del movimiento, a 90° es solo el giro (sin salto) y nunca suma velocidad. Con la entrada exactamente opuesta frena más que antes (de 0,4 a 0,1 en un tick, en vez de a 0,3). D-036 y diseño 7.8 actualizados.
- Suelo: no actúa si la velocidad vertical apunta hacia arriba (`GroundMotion.respond` con `vy`), para no borrar la parte horizontal de una carga de viento o explosión que lanza sobre todo hacia arriba. D-035 y 7.8.
- Documentado como costo aceptado (D-035, 7.8): en suelo normal se pierden los empujones pequeños de mobs y entidades.
- Documentos: etiqueta de certeza de la entrada de `ControlEngine` en `epicfight-integration.md` (ahora "leído", con `javap`); en la entrada anterior de esta bitácora, el orden de pasos de Minecraft pasa a "Leído, sin comprobar"; nota de los valores de cliente bajo la tabla 7.3; el plan de la Etapa 1 apunta a D-036 donde nombra `airControlBoost` y `airControlMaxSpeed`.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde con 102 pruebas y 0 fallos (eran 98: 3 nuevas en `AirControlTest` para frenar con la entrada unos grados desviada, varios ticks seguidos con el paso aéreo de Minecraft y la continuidad a 90°; 1 nueva en `GroundMotionTest` para el lanzamiento hacia arriba). Las cuatro comprobaciones de `AGENTS.md` limpias (la 3 solo lista `MobilityNetwork.java`). `runServer` llegó a `Done (6.422s)!`, sin "invalid dist", `NoClassDefFoundError` ni excepciones en `run/logs/latest.log`, y se detuvo por PID.
**Leído, sin comprobar:** todo lo que se siente en el juego.
**Falló o quedó raro:** no se cambió, y sigue como en la entrada anterior: el tick de deslizamiento al aterrizar (bajar el umbral a la velocidad máxima dejaría que el paso de suelo borre la salida del dash, 0,25) y la inercia durante 10 ticks tras cualquier daño (`hurtTime`); los juzga el dueño en el juego.
**Sigue:** la lista de pruebas de la entrada anterior, con dos cambios:
- 9. En el aire, apretar S con la cámara un poco girada: frena y luego retrocede, sin tirar de lado.
- 13. (nuevo) Quedarse quieto junto a un mob en suelo normal: ya no lo empuja (costo aceptado de D-035). Si molesta, apagar `responsiveGroundMovement` lo devuelve.

---

## 2026-12-20 · Movimiento ágil en el suelo y control aéreo más rápido

**Quién:** Claude (un agente), a pedido del dueño
**Qué se hizo:**
- Suelo (D-035): en un bloque normal (fricción 0,6 y factor de velocidad 1), el cliente pone la velocidad horizontal, antes de que Minecraft mueva al jugador, en la velocidad de régimen de Minecraft para esa entrada (`v* = a * f / (1 - f)`, `f = 0,54600006`), o en 0 sin entrada. Arranca y se detiene al instante; la velocidad máxima sigue siendo la de Minecraft (caminar 0,2158 bloques/tick, correr 0,2806). No actúa en hielo, slime, arena de almas, miel, telaraña, con retroceso, con velocidad externa (más de 1,5 veces la de régimen), durante un dash, con el movimiento bloqueado por Epic Fight, en fluido, trepando, montado, volando, planeando o en espectador. Núcleo nuevo `GroundMotion`.
- Aire (D-036, modifica D-022): `AirControl.steer` se rehízo. Con entrada se acerca en la fracción `airResponsiveness` (0,5) a la velocidad de caminar o correr en la dirección de la entrada; por encima de ella nunca suma velocidad, solo gira, y con S frena. Sin entrada, Minecraft. No actúa con retroceso.
- Configuración: la clave de servidor `airResponsiveness` (0 a 1) reemplaza a `airControlBoost` y `airControlMaxSpeed`. Cliente, sección nueva `movement`: `responsiveGroundMovement` y `responsiveAirMovement` (activas por defecto); apagadas, el suelo es el de Minecraft y el aire no tiene control aéreo de ningún tipo.
- `ClientMobility`: un segundo oyente de `MovementInputUpdateEvent` con prioridad `LOWEST` (después del dash y de Epic Fight) reemplaza el bloque "3. Air control". Reproduce lo que Minecraft hará después del evento: x0,2 al usar un objeto, x0,98, `getInputVector` con la tabla de senos de `Mth` y el giro del cuerpo, `getSpeed()` (ya incluye correr, pociones y Epic Fight).
- `FactsReader`: `groundFriction`, `groundSpeedFactor` y `stuckInBlock`. Este último lee `Entity.stuckSpeedMultiplier` gracias a un *access transformer* nuevo, `src/main/resources/META-INF/accesstransformer.cfg` (NeoForge lo detecta solo; `build.gradle` no cambió).
- Documentos: D-035, D-036 y D-022 marcada; diseño 7.1, 7.3, 7.6, 7.7, 7.8 (nueva) y la fila de D-022 en la 13; hoja de ruta; una entrada en `epicfight-integration.md` (prioridad del oyente de Epic Fight).
**Comprobado** (compilado o visto correr): `./gradlew build` en verde con 98 pruebas y 0 fallos (eran 84; `GroundMotionTest` nueva con 10; `AirControlTest` pasa de 5 a 9: `neverStartsMotion` ya no vale y se reemplazó por `risesTowardTarget`; las demás se reescribieron con la firma nueva). Las cuatro comprobaciones de `AGENTS.md` limpias (la 3 solo lista `MobilityNetwork.java`). `runServer` llegó a `Done (3.274s)!`, sin "invalid dist", `NoClassDefFoundError` ni excepciones en `run/logs/latest.log`, y se detuvo por PID. `run/config/doomforge-server.toml` quedó con `airResponsiveness = 0.5` y sin las claves viejas.
**Leído, sin comprobar:** el orden de los pasos de Minecraft coincide con el `-sources.jar` de NeoForge 21.1.268 (`LocalPlayer.aiStep`, `LivingEntity.aiStep` y `travel`, `Entity.moveRelative`, `Player.aiStep`). todo lo que se siente en el juego. Que el giro del cuerpo no cambie entre el evento y el movimiento con la cámara de tercera persona de Epic Fight.
**Falló o quedó raro:**
- Desviación del pedido: la velocidad objetivo en el aire resta la aceleración que Minecraft ya suma en el aire ese tick (0,02, o 0,026 corriendo). Sin eso, la distancia por tick en el aire quedaba un 9 % por encima de la del suelo.
- Desviación del pedido: el control aéreo tampoco actúa con `hurtTime > 0`; si no, girar con S anulaba el retroceso de un golpe en el aire.
- Al aterrizar desde un salto, la velocidad suele superar 1,5 veces la de régimen durante 1 tick, así que ese tick lo resuelve Minecraft (un pequeño deslizamiento).
- Mientras el jugador recibe daño seguido (fuego, veneno), `hurtTime` vuelve a 10 a cada golpe: en esos ticks vuelve la inercia de Minecraft.
- Si el jugador empieza a correr con doble toque de W, ese tick todavía usa la velocidad de caminar (Minecraft la actualiza al final del tick); el siguiente ya corre.
**Sigue:** el dueño prueba en el juego (`./gradlew runClient`). En este orden:
1. Caminar y correr (doble toque de W): arranca y se detiene al instante, sin resbalar. La velocidad máxima se siente igual que antes.
2. Agacharse: camina lento, y al llegar a un borde agachado no se cae.
3. Caminar con el arco tensado o comiendo: sigue frenando.
4. Hielo: sigue resbalando. Arena de almas y telaraña: siguen frenando.
5. Dejarse pegar por un zombi: el golpe sigue empujando.
6. Una carga de viento o una explosión: siguen lanzando.
7. Saltar corriendo: llega igual de lejos que antes.
8. En el aire, girar con A o D: el giro es rápido.
9. En el aire, apretar S: frena.
10. Dash (Ctrl) en el suelo y en el aire, y doble salto: funcionan como antes.
11. Opciones de cliente en `run/config/doomforge-client.toml`, sección `[movement]`: `responsiveGroundMovement = false` vuelve al suelo de Minecraft; `responsiveAirMovement = false` deja el aire de Minecraft sin control aéreo. Cada una apaga solo su parte.
12. En modo batalla de Epic Fight, un ataque sigue deteniendo el movimiento.
Si `airResponsiveness` (servidor, 0,5) se siente muy brusco o muy suave, ajustarlo entre 0 y 1.

---

## 2026-12-20 · Dash en el suelo, tecla Ctrl y dash más largo

**Quién:** Claude (un agente), a pedido del dueño
**Qué se hizo:**
- El dash también funciona en el suelo, de pie o corriendo (D-033). En el núcleo: `MobilityMove.AIR_DASH` pasa a `DASH` (mismo ordinal); la regla 4 ya no rechaza un dash en el suelo (el doble salto sigue con `ON_GROUND`); un dash en el suelo no gasta la carga aérea (la regla 7 no se aplica y `MobilityState.record(move, gameTime, tuning, grounded)` no cuenta la carga) y tiene una recarga nueva, `groundDashCooldownTicks` = 15 (unos 0,75 s; primero fue 10, ver abajo), contada desde el último dash de cualquier tipo (`MobilityState.groundDashTooSoon`; el servidor descuenta `serverTimingSlack`). Abre la misma invulnerabilidad y cuesta lo mismo.
- Dash más largo (D-034): `dashTicks` 6 (era 4) y `dashIFrameTicks` 8 (era 6).
- Tecla de dash: Ctrl izquierdo, `key.doomforge.dash`, "Dash" en inglés y en español (D-032, reemplaza D-019).
- `ClientMobility`: recuerda si el dash empezó en el suelo. Un dash en el suelo conserva la velocidad vertical (se puede saltar y caer de un borde) y no termina al tocar el suelo; el dash aéreo sigue igual, y los dos terminan al entrar en un fluido (D-031 modificada por D-033). Las reglas del cliente y `record` usan la misma lectura de datos del tick.
- `ServerConfig`: clave nueva `groundDashCooldownTicks` (0 a 40) y comentarios que ya no hablan solo de "air dash"; las claves existentes no cambian de nombre. `/doomforge debug move dash` reemplaza a `air_dash`.
- Documentos: D-032 a D-034, D-019 y D-031 marcadas; diseño, sección 7 (7.1, 7.2, 7.3, 7.7) y la fila de D-019 en la 13; nota al principio del plan de la Etapa 1 y tecla Ctrl en sus pasos [Persona]; hoja de ruta.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde con 77 pruebas y 0 fallos (eran 69; nuevas: `groundDashAllowed`, `groundDashIgnoresAirCharges`, `groundDashCooldown`, `serverGroundCooldownHasSlack`, `groundDashUsesNoCharge`, `groundDashOpensIFrames`, `groundFlagDoesNotChangeDoubleJumpBookkeeping`, `dashCooldownTracksLastDashOfEitherKind`; `rejectsOnGround` pasó a `doubleJumpStillRejectedOnGround`); las cuatro comprobaciones de `AGENTS.md` (la 3 solo lista `MobilityNetwork.java`); `runServer` llegó a `Done (4.301s)!`, sin "invalid dist", `NoClassDefFoundError` ni excepciones en `run/logs/latest.log`, y se detuvo por PID.
**Leído, sin comprobar:** que NeoForge activa los dos mapeos de Ctrl izquierdo, el dash y "Correr" (leído en `KeyMappingLookup.getAll` del `-sources.jar` de NeoForge 21.1.268: sin otro modificador pulsado, devuelve todos los mapeos sin modificador de esa tecla). Todo lo que se ve o se siente en el juego. Las distancias (unos 7,5 bloques en el aire y unos 5 en el suelo) son estimaciones, no medidas.
**Falló o quedó raro:**
- `run/config/doomforge-server.toml` ya existía y conserva `dashTicks = 4` y `dashIFrameTicks = 6`: NeoForge solo añadió la clave nueva (`groundDashCooldownTicks = 10`). Después el controlador lo actualizó (ver "Correcciones tras la revisión").
- `maxAirDashes = 0` ya no desactiva todo el dash, solo el aéreo. Para desactivar el dash en el suelo no hay opción propia.
- Si el cliente y el servidor no coinciden en si el jugador está en el suelo (un tick justo al aterrizar o al despegar), el servidor puede tratar el dash como del otro tipo: rechazarlo con `NO_CHARGES` o `TOO_SOON`. El dash ya empezado no se deshace (7.4).
**Sigue:** el dueño prueba en el juego (`./gradlew runClient`). `run/config/doomforge-server.toml` ya tiene los valores nuevos. En este orden:
1. De pie, sin tocar dirección, Ctrl: dash por el suelo hacia donde mira la cámara. En modo batalla la barra baja 3.
2. Corriendo (doble toque de W) y Ctrl: dash por el suelo en la dirección de la carrera; con A, S o D sale hacia esa dirección.
3. Dash en el suelo, luego saltar, luego Ctrl en el aire: el dash aéreo funciona (el del suelo no gastó la carga).
4. Dos Ctrl seguidos en el suelo: el segundo solo funciona pasados unos 0,75 s (15 ticks) desde el primero.
5. Saltar durante un dash en el suelo: el salto funciona y el dash sigue.
6. Dash en el suelo hacia un borde: al pasar el borde, cae (no flota).
7. Ctrl también activa "Correr" de Minecraft si se mantiene W. Si molesta, desasignar "Correr" en Opciones > Controles > Teclas (Movimiento); la pantalla marca el choque en rojo.
8. Distancias: unos 7,5 bloques en el aire y unos 5 en el suelo. Si se sienten cortas o largas, ajustar `dashTicks` (y `dashIFrameTicks` para que cubra el dash).
9. `/doomforge debug move dash` en el suelo da `accepted`; repetido al instante da `TOO_SOON`.
10. Mantener Ctrl apretado da un solo dash.
11. Bajar escaleras corriendo y apretar Ctrl: si el dash sale flotando como aéreo, avisar. Es una limitación conocida: el tipo de dash se decide según si el jugador toca el suelo en el tick en que aprieta la tecla.

**Correcciones tras la revisión** (mismo día, commit aparte):
- La recarga del dash en el suelo pasa de 10 a 15 ticks (unos 0,75 s, D-033). Con 10 ticks y 8 de invulnerabilidad, encadenar dashes dejaba al jugador invulnerable el 90 % del tiempo y el servidor, con su holgura de 2, los aceptaba sin ningún tick vulnerable entre ellos. El agente controlador actualizó el `run/config/doomforge-server.toml` local del dueño (`dashTicks = 6`, `dashIFrameTicks = 8`, `groundDashCooldownTicks = 15`), porque NeoForge no sobrescribe los valores que ya existen.
- Mantener Ctrl apretado ya no repite el dash. La repetición de teclas del sistema volvía a llamar a `KeyMapping.click`; ahora `ClientMobility` dispara el dash con el flanco de subida de `isDown()`, como el salto, y vacía la cola de clics en cada evento (un toque que entra y sale dentro de un mismo tick sigue contando).
- Ajuste final del controlador: el dash solo sale con un clic real de la tecla (`dashClicked && !dashWasDown`), no con `isDown()`. Al cerrar una pantalla, reaparecer o entrar a un mundo con Ctrl apretado, Minecraft vuelve a marcar la tecla como apretada sin un clic (`KeyMapping.setAll`), y eso disparaba un dash que nadie pidió. Comprobado: 84 pruebas en verde, comprobaciones limpias y `runServer` hasta `Done (3.747s)!`.
- Un dash en el suelo que el servidor rechaza se detiene aunque el jugador haya saltado durante él. Antes solo se detenía si la respuesta era del mismo vuelo, y saltar empieza un vuelo nuevo. La fusión de contadores no cambió.
- Pruebas nuevas: `groundDashesLeaveVulnerableGap` (entre dos dashes en el suelo aceptados lo antes posible por el servidor queda al menos un tick vulnerable) y `rejectsGroundDashInBadState` (la regla 1 rechaza el dash en el suelo en fluido, escalera, montura, vuelo, planeo y espectador, en cliente y servidor). Se ajustaron a 15 `groundDashCooldown`, `serverGroundCooldownHasSlack` y `dashCooldownTracksLastDashOfEitherKind`.
- **Comprobado:** `./gradlew build` en verde con 84 pruebas y 0 fallos (eran 77); las cuatro comprobaciones de `AGENTS.md` limpias (la 3 solo lista `MobilityNetwork.java`); `runServer` llegó a `Done (3.614s)!`, sin "invalid dist", `NoClassDefFoundError` ni excepciones en `run/logs/latest.log`, y se detuvo por PID. Lo de las teclas y el rechazo solo se puede comprobar en el juego.

---

## 2026-12-20 · Etapa 1: código completo (Tareas 1-8)

**Quién:** Claude (un subagente por tarea, D-027)
**Qué se hizo:**
- Tarea 1: proyecto NeoForge 1.21.1 que compila y carga con Epic Fight.
- Tarea 2: reglas de movilidad en el núcleo puro (`MobilityRules`, `MobilityService`, estado y cargas).
- Tarea 3: matemática del dash, control aéreo e invulnerabilidad (`DashMath`, `AirControl`, `IFrames`, `StaminaBar`).
- Tarea 4: `EpicFightBridge`, `EpicFightClientBridge` y `/doomforge debug status|drain`.
- Tarea 5: `ServerConfig`, estado adjunto al jugador, cargas de red y autoridad del servidor (`ServerMobility`), `DashInvulnerability`, `/doomforge debug move`.
- Tarea 6: doble salto en el cliente, con predicción y tecla propia.
- Tarea 7: dash aéreo (tecla V) y control aéreo en el cliente.
- Tarea 8: `ClientConfig` (`hud.showStaminaOutsideBattleMode`, por defecto `true`) y `StaminaHud`, una barra de 81x5 px con `GuiGraphics.fill` que se ve fuera del modo batalla mientras la estamina no esté llena y se oculta con F1. Capa registrada con `registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, doomforge:stamina, ...)`.
**Comprobado** (compilado o visto correr): `./gradlew build` en verde con 65 pruebas y 0 fallos; las cuatro comprobaciones de `AGENTS.md` (la 3 solo lista `MobilityNetwork.java`); `runServer` llegó a `Done (` en las Tareas 4 a 8 (en la 8: `Done (4.402s)!`, sin "invalid dist" ni `NoClassDefFoundError`) y se detuvo por PID.
**Leído, sin comprobar:** todo lo que ocurre en el juego: doble salto, dash, control aéreo, invulnerabilidad, estamina, el aspecto y la posición de la barra, la interacción con Epic Fight.
**Falló o quedó raro:**
- El servidor de desarrollo de NeoForge no pidió el EULA y no creó `run/eula.txt`; el paso 11 de la Tarea 1 no hizo falta en este entorno.
- El manejador de red del cliente se conecta con una lambda y no con una referencia a método, para que un servidor dedicado nunca cargue la clase de cliente.
- La barra de estamina se colocó por aritmética, sin verla: está unos 55 px sobre el borde inferior (sobre la fila de armadura), porque los corazones y la comida de Minecraft cubren el ancho de una barra centrada. Puede necesitar ajuste.
- Se omitió el segundo cliente de prueba (paso 3 de la Tarea 8, opcional): se juega en solitario (D-024). `build.gradle` no cambió.
**Sigue:** el dueño prueba en el juego (`./gradlew runClient`, supervivencia con trucos, salvo donde se diga). En este orden:
1. **Recarga de estamina en modo normal (D-013), primero porque puede cambiar una decisión.** `/doomforge debug drain 10`, esperar 5 s, `/doomforge debug status`: la estamina volvió a 15. Si no se recarga, detenerse: elegir entre recarga propia o `requireBattleMode = true` por defecto.
2. Tarea 1, paso 13: `runClient`; "DoomForge" y "Epic Fight" aparecen en la pantalla de mods; entrar a un mundo.
3. Tarea 4, paso 7: `status` cambia `battleMode` con R. En modo batalla `drain 5` da `consumed=true` y la barra de Epic Fight baja y se recupera; `drain 100` da `consumed=false`. Fuera del modo batalla la barra de Epic Fight no se ve. Anotar en `epicfight-integration.md`.
4. Tarea 5, paso 10: tras un salto corto, `status` muestra `lastLanding` reciente. En el suelo, `/doomforge debug move double_jump` da `ON_GROUND`. Tras `/tp @s ~ ~150 ~`, `move double_jump` en la caída: `accepted`, barra -2 y partículas; el segundo: `NO_CHARGES`. Sin daño de caída si se hace justo antes de tocar el suelo. Con `doubleJumpCost = 20`: `NO_STAMINA` (devolver a 2.0). Usar `/effect give @s minecraft:resistance 60 4` para no morir.
5. Tarea 6, paso 5: Espacio en el aire da el segundo salto con sonido; el tercero no hace nada; mantener Espacio desde el suelo no dispara; escaleras sin dobles saltos accidentales; 20 saltos seguidos con doble salto, todos funcionan; mantener Espacio durante un ataque aéreo no dispara uno al terminar; élitros, creativo, agua, escalera de mano, montura y espectador se comportan como siempre; caer 30 bloques y doble salto cerca del suelo: sin daño.
6. Tarea 7, paso 7 (cámara de Epic Fight en `ALWAYS`): Ctrl en el aire da un impulso de unos 6 bloques (unos 7,5 desde D-034) y en modo batalla cuesta 3; A/S/D cambian la dirección; un segundo dash en el vuelo no hace nada; salto, doble salto y dash en cadena; doble salto durante el dash no hace nada; dash cerca del suelo tras caer 20 bloques: sin daño; control aéreo (A/D giran, S frena, W no acelera de más); dash sin dirección sale hacia donde apunta la cámara; un ataque durante el dash lo corta; Ctrl no hace nada en agua, escalera, montura, élitros, vuelo creativo ni espectador.
7. Tarea 8, paso 5, matriz: doble salto, dash y la cadena en primera y tercera persona, en modo normal, modo batalla y modo batalla con objetivo fijado (G). Casos sueltos: morir en el aire y reaparecer con cargas; cruzar un portal del Nether con cargas; armadura de netherita completa cuesta más de 2 el doble salto; con Phantom Ascent en modo batalla, Espacio en el aire dispara un solo salto; la barra pequeña aparece al gastar estamina fuera del modo batalla, desaparece al llenarse y se oculta con F1. Comprobar también su posición y que no tape nada: en concreto, que la barra no se superponga al nombre del objeto seleccionado (se muestra unos 2 s tras cambiar de objeto) ni a una segunda fila de corazones (manzana dorada o absorción).
8. Tarea 8, paso 6: poner `dashIFrameTicks = 20` en `run/config/doomforge-server.toml`, reingresar y pasar en dash junto a un zombi o vindicador: los golpes durante el dash no hacen daño y uno un segundo después sí; devolver a 6. Hacer dash contra paredes y esquinas y anotar si el servidor te devuelve atrás. Servidor dedicado: poner `online-mode=false` en `run/server.properties`, arrancar el servidor, conectar con `runClient` a `localhost` y comprobar doble salto y dash.

**Revisión final y correcciones:** la revisión de toda la rama encontró cinco problemas, ya corregidos:
1. Un rechazo ya no devuelve cargas: `applyRejection` mezcla con el máximo (D-030), con pruebas nuevas.
2. El estado estático del cliente (dash y tecla de salto) se reinicia al salir de un mundo (`LoggingOut`; `DashRun.reset()`).
3. El dash termina al aterrizar o al entrar en un fluido (D-031).
4. `onFall` recibe el evento aunque otro mod lo cancele (`receiveCanceled = true`).
5. El ticker ya no lee todos los datos de Epic Fight cada tick: usa `FactsReader.groundedForTick`, solo con llamadas de Minecraft.
Decisiones nuevas: D-028 (lambda en vez de referencia a método), D-029 (Etapa 1 cierra como "Código terminado"), D-030 y D-031.

**Comprobado tras las correcciones:** `./gradlew build` en verde con 69 pruebas y 0 fallos; las cuatro comprobaciones de `AGENTS.md` (la 3 solo lista `MobilityNetwork.java`); `runServer` llegó a `Done (4.223s)!` y se detuvo por PID. Una segunda revisión de las correcciones (código y documentos) no encontró problemas importantes.

**Deuda menor conocida (se dejó a propósito; ninguna bloquea):**
- `DASH` y `jumpWasDown` se reinician al salir del mundo, pero no al reaparecer ni al cambiar de dimensión. Como mucho quedan los ticks de empuje que faltaban, y con D-031 el dash ya termina al aterrizar.
- La barra de estamina está a 55 px del borde inferior, sin haberla visto en el juego. Si tapa algo, mover `BAR_BOTTOM_OFFSET` en `StaminaHud`.
- `ClientMobility` lee `ServerConfig.tuning()` dos veces por evento. Tiene el orden de imports desordenado, y el sonido local suena antes de `record` (sin efecto en la conducta).
- En los paquetes de red, el decodificador de ordinales está duplicado y `LandingMark` tiene un campo público mutable. Las partículas usan números sueltos en lugar de constantes.
- `MobilityFacts` guarda el `Set` que recibe sin copiarlo. `DashMath.direction` deja pasar NaN; las rutas de red usan `sanitize`. Falta documentar `DashRun.start` con un dash en curso, y `AirControlTest` cubre 2 de 8 condiciones.
- Hay comentarios de la plantilla del MDK en `build.gradle` y en `neoforge.mods.toml`.
- Que la regla de juego `WEIGHT_PENALTY` se sincronice con el cliente está sin confirmar (ver `epicfight-integration.md`).

---

## 2026-12-20 · Tarea 5: configuración, red y autoridad del servidor

**Quién:** Claude (subagente)
**Qué se hizo:** `ServerConfig`, `MobilityAttachments` (estado y último aterrizaje, sin serializar), `FactsReader`, `MobilityTicker`, las dos cargas de red y `MobilityNetwork` (el manejador de cliente es un vacío provisional), `ServerMobility.request`, `DashInvulnerability` (gancho de Epic Fight con prioridad 2 y respaldo `LOWEST`), `EpicFightBridge.bypassesDodge` y `registerDodgeWindow`, y `/doomforge debug move <double_jump|air_dash>` con `lastLanding`/`now` en `status`.
**Comprobado** (compilado o visto correr): firmas de Epic Fight con javap (ver `epicfight-integration.md`); `./gradlew build` en verde con 65 pruebas; comprobaciones de reglas 1 a 4 sin salida; `runServer` llegó a `Done (4.382s)!`, escribió `run/config/doomforge-server.toml` y se detuvo por PID.
**Leído, sin comprobar:** comportamiento en el juego; que `LivingFallEvent` se dispare tras un salto corto.
**Falló o quedó raro:** nada. Una carga con valor de enum fuera de rango se decodifica con `move`/`reason` nulos y se ignora; la Tarea 6 debe ignorar un `MobilityRejectedPayload` con nulos.
**Sigue:** paso 10 [Persona] de la Tarea 5; después Tarea 6 (cliente).

## 2026-12-20 · Tarea 4: puente con Epic Fight y comando de depuración

**Quién:** Claude (subagente)
**Qué se hizo:** `EpicFightBridge`, `EpicFightClientBridge`, `DebugCommand` (`/doomforge debug status|drain`), registro del oyente en `DoomForge`.
**Comprobado** (compilado o visto correr): firmas contra el jar binario con javap (ver `epicfight-integration.md`); `./gradlew build` en verde con 65 pruebas; comprobaciones de reglas 1 a 3 sin salida; `runServer` llegó a `Done (4.141s)!` y se detuvo por PID.
**Leído, sin comprobar:** comportamiento en el juego.
**Falló o quedó raro:** `getEntityState()` está en `LivingEntityPatch`, no en `PlayerPatch`.
**Sigue:** paso 7 [Persona] de la Tarea 4; después Tarea 5.

## 2026-12-20 · Aprobación y nombre DoomForge

**Quién:** Claude Code, con el dueño del proyecto.

**Qué se hizo:**

- El dueño aprobó el diseño y el plan de la Etapa 1, la licencia GPL-3.0-or-later (D-009) y la ejecución con un agente por tarea (D-027).
- El dueño eligió el nombre **DoomForge** (D-008), tras descartar "Doom" a secas y "The Doom".
- Se reemplazó `murkfall` por `doomforge`, `Murkfall` por `DoomForge` y `dev.murkfall` por `dev.doomforge` en `AGENTS.md`, `docs/context/` (salvo `research/` y entradas antiguas de esta bitácora), el diseño y el plan.
- El diseño pasó a `docs/superpowers/specs/2026-12-19-doomforge-design.md`.

**Comprobado:** una búsqueda de `murkfall` en los documentos solo encuentra la historia de D-008 y una entrada antigua de esta bitácora.

**Leído, sin comprobar:** que DoomForge esté libre. Se apoya en una búsqueda web; no se revisó directo en Modrinth ni CurseForge.

**Falló o quedó raro:** nada.

**Sigue:** Tarea 1 del plan, con `superpowers:subagent-driven-development`.

---

## 2026-12-20 · Respuestas del dueño: solitario, Bruma propia, backlog y nombre

**Quién:** Claude Code, con el dueño del proyecto.

**Qué se hizo:**

- Segunda pasada de revisión (2 lectores) sobre diseño, plan y contexto. Se corrigió todo:
  - Comprobaciones de `AGENTS.md`: ahora detectan imports `static` e imports de clases de cliente de Minecraft, NeoForge y Epic Fight fuera de paquetes `client`.
  - Comandos para leer jars en Git Bash: `tar.exe` de Windows (Git Bash no tiene `unzip`).
  - Costo de estamina escalado explícito, con prueba.
  - Ventana de invulnerabilidad que no se cierra si hay un doble salto después del dash, con prueba.
  - Modo supervivencia en las pruebas manuales.
  - Pasos manuales que contradecían las reglas (Espacio mantenido, doble salto durante el dash, W en vez de S).
  - Lista de bloqueos única en `roadmap.md`.
  - El dash no copia el paso de proyectiles del esquive de Epic Fight.
- El dueño respondió:
  - Juega en solitario: D-024 Vigente.
  - Delegó la Etapa 3: D-011, Bruma propia.
  - Pidió poderes de "magia con ciencia": D-026, en el backlog del roadmap y en la sección 15 del diseño.
  - Propuso el nombre "Doom": D-008 sigue por confirmar, con la nota de por qué el asistente lo dejó en espera.
- Plan: la prueba con dos clientes pasa a ser opcional; la invulnerabilidad se prueba contra un mob.

**Comprobado:** `/c/Windows/System32/tar.exe` es bsdtar 3.8.9 y lee zip; Git Bash no tiene `unzip` ni `jar` en el PATH.

**Leído, sin comprobar:** el mod MCDoom tiene versión NeoForge 1.21.1 (Modrinth); su identificador no se confirmó. Una búsqueda web no encontró mods llamados Doomforge, Doomwake ni Hexforge.

**Falló o quedó raro:** nada.

**Sigue:** el dueño elige nombre, aprueba diseño y plan, confirma la licencia y el modo de ejecución (`roadmap.md`, "Lo que bloquea el siguiente paso").

---

## 2026-12-19 · Preparación, investigación, diseño y plan de la Etapa 1

**Quién:** Claude Code, con el dueño del proyecto.

**Qué se hizo:**

- Se instalaron con winget: JDK Temurin 21 y 25, IntelliJ IDEA 2026.3.2 y Blockbench 5.2.4. El dueño instaló el plugin Minecraft Development.
- Se conversó la idea del mod hasta llegar a una sola: complemento de Epic Fight con niebla, enemigos duelistas, movilidad y dos cámaras.
- Se investigó el terreno con 6 investigadores y 6 verificadores independientes: armado del proyecto en NeoForge, API de Epic Fight, IA de mobs, movilidad, primera persona y zonas de niebla. Resultado en `docs/context/research/`.
- Se escribió el documento de diseño y el plan de la Etapa 1.
- Se crearon `AGENTS.md`, `CLAUDE.md` y los archivos de `docs/context/`.
- Cinco revisores independientes leyeron el diseño, el plan y el contexto, y uno confirmó en el código de NeoForge y Epic Fight las APIs que la investigación no cubría. Se corrigió todo lo que encontraron (ver "Falló o quedó raro").

**Comprobado:**

- `java -version` responde 25.0.5 y `javac` también. `JAVA_HOME` apunta al JDK 25.
- El JDK 21 está en `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`.
- La coordenada `maven.modrinth:epic-fight:21.17.3.1-mc1.21.1-neoforge` responde en el Maven de Modrinth (lo comprobaron los agentes de investigación por HTTP).

**Leído, sin comprobar:**

- Todo lo demás. Ninguna línea de código del mod existe todavía y nada se ha compilado.
- Las firmas de Epic Fight del plan vienen de leer su rama `1.21.1`, que dice ser la 21.17.3 y no la 21.17.3.1 publicada.
- Las APIs de NeoForge del plan las leyó un revisor en el código fuente de la rama `1.21.1` el 2026-12-19.

**Falló o quedó raro:**

- La investigación encontró dos cosas que cambian supuestos de la conversación:
  - Epic Fight **ya trae un doble salto** (Phantom Ascent). El nuestro se diferencia por costar estamina, funcionar siempre y venir junto con el dash aéreo.
  - **Ya existe un mod de código abierto** con niebla y altar para NeoForge 1.21.1. Queda como decisión abierta D-011.
- La carpeta del proyecto tiene un espacio en el nombre (`mod minecraft`). Puede dar problemas con Gradle.
- No hay repositorio git todavía. Lo crea la Tarea 1 del plan.
- La revisión independiente encontró errores en la primera versión del plan y del diseño, ya corregidos:
  - Una prueba no compilaba (dos enums con la constante `ON_GROUND`).
  - El manejador de red de cliente tenía la firma equivocada, y el comando de depuración iba en el bus equivocado.
  - La ruta del archivo de configuración era la de anulación por mundo, no la real (`run/config/murkfall-server.toml`).
  - En creativo, activar el vuelo también gastaba un doble salto.
  - Leer el salto de la entrada del evento fabricaba saltos falsos al terminar un ataque de Epic Fight.
  - El servidor rechazaba a clientes honestos (aterrizajes de un tick, peticiones en el borde del intervalo), y el rechazo devolvía la carga, lo que regalaba movimientos.
  - El control aéreo hacía al jugador más rápido, contra lo que dice el diseño.
  - La invulnerabilidad era más amplia que el esquive de Epic Fight y habría esquivado los ataques inesquivables de la Etapa 2.
  - Las ventanas del dash y de la invulnerabilidad duraban un tick menos de lo configurado.
- Ya confirmado leyendo código: Epic Fight esconde su barra de estamina fuera del modo batalla. Sin confirmar: si la estamina se recarga en modo normal. La Tarea 4 lo prueba antes de construir encima.

**Sigue:** lo que bloquea está en `roadmap.md`, sección "Lo que bloquea el siguiente paso". Después, la Tarea 1 del plan.
