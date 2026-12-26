# Anexo: la Arena A, para escribir su plan

Detalla la sección 13 de `nucleo.md`, que manda. Las reglas y los números de tiempos, cortes y defensa están allí (secciones 3 a 8) y aquí no se repiten. "Hoy" está **leído** en el código; lo nuevo, **sin comprobar**.

**Los tres gestos** están escritos y dibujados en `medidas-cuerpo/gestos_arena.py` (lámina: `medidas-cuerpo/gestos-arena.png`), en el mismo formato que `tools/player_clips.py`: se copian a ese archivo y él escribe los clips. El dibujo comprueba suelo, alcance y velocidad, no cómo se ven en el juego.

---

## 1. Qué parte de cada regla entra

| Regla de `nucleo.md` | En la Arena A | Después |
|---|---|---|
| Lista "Qué golpe sale" | Filas 1 (solo crítico directo), 3, 7, 11 y 13 | Las demás se saltan, como si no se cumplieran |
| Mantener clic | Crítico con el Calor lleno; si no, sigue la cadena | Cargado, Quiebre, azote |
| Espacio | Salta siempre en el acto | Levantar |
| Mayús | Pasos 2, 4 y 5 | 1 y 3 |
| Clic derecho | La lista entera; los pasos 1, 4 y 5 responden "no" | Escena de la lanza, Despedida, vecinos |
| Matriz de cortes | Todo menos Deslizándome, las dos de picada, las dos de Quiebre y la columna Hechizo de Convergencia y Lejanía | Paso 3 y paso 5 |
| Perdón | Dash guardado 6; salto 3 después del borde y 2 antes del suelo | – |
| Avance | Golpe de dash, rodar con su golpe y crítico directo | El de la cadena |
| Postura de la tabla 5 | Cadena, golpe de dash, golpe de rodar y crítico, solo ante el Caballero | Los demás rivales |
| Impacto | Pausa, cámara y silbido | Inclinar al rival, estela, polvo |

**Otras armas:** con el interruptor puesto, mandoble y dagas conservan los tiempos de hoy, sin compás ni golpes nuevos.

---

## 2. Interruptor

- `combat.newCore` en `ServerConfig`, **falso** por defecto. Lo leen los dos lados con `ServerConfig.newCore()`. Apagado, ni un tick cambia: todas las pruebas y escenas de hoy pasan sin tocarlas.
- **Una excepción, aceptada:** las teclas X y C de los hechizos rápidos se registran siempre, porque Minecraft crea las teclas antes de poder leer el interruptor. Apagado no hacen nada, pero salen en los controles en rojo: X y C ya son de las barras guardadas del modo creativo, y `nucleo.md` acepta ese choque. La escena `path-keys` espera 11 teclas y admite esos dos choques, además del del dash.
- `camera.impactPause`, de 0 a 2, y `camera.impactStrength`, de 0 a 1, en `ClientConfig`; los dos valen 1.
- La palanca de la sala cambia esos valores con `.set(...)`, como ya hace `MurkScenes`.
- Se queda apagado hasta cerrar la primera entrega. Ese día pasa a verdadero.

---

## 3. Piezas

**En `core`, con sus pruebas antes que el código:**

| Clase | Qué hace |
|---|---|
| `combat/core/MoveSpec`, `MoveTable` | La tabla 5: aviso, activo, recuperación, enlace, daño, postura, alcance, arco, empuje por tick |
| `combat/core/StrikeChoice` | Las trece filas en orden. Entra una foto del jugador; sale fila y golpe |
| `combat/core/CutMatrix` | La sección 6 como tabla de datos: estado y acción dan espera, guardar o perder |
| `combat/core/ShiftOrder`, `UseOrder` | Las dos listas de Mayús y clic derecho |
| `combat/core/ComboState` | Gana compás, deuda, lugar en la cadena y ticks activos. Con el interruptor apagado usa el camino de hoy |
| `combat/core/GuardState` | Premio justo, 3 ticks al segundo intento, nada al tercero |
| `mobility/core/Push` | Empuje con una velocidad por tick. Sirve a rodar, al golpe de dash y al crítico directo |
| `mobility/core/PerfectStep` | Con la hora y el sitio donde empezó el dash y la forma del golpe, dice si fue justo |
| `anim/core/DrawClock` | El reloj del dibujo (apartado 6) |
| `foe/core/BlowShape` | Gana `from`, 0 por defecto, y `above(bloques)`. No toca si `up + height <= from` |

**Fuera de `core`:**

- `MobilityMove.ROLL`, al final de la lista: viaja por red por su posición. Va por `MobilityRules`, `ClientMobility` y `ServerMobility`, como el dash.
- `BlowKind` gana `DASH_HIT` y `ROLL_HIT` al final. `Hit` gana `timed`, y `KnightMind.answer` les quita postura según la tabla.
- `ComboPressPayload` gana fila elegida, golpe y tick de la pulsación. El paquete ya queda en su forma final; hasta el paso 4, el servidor lo juzga por la hora de llegada con 2 ticks de margen.
- `KnightBlows.SLASH_2` lleva `.above(1.2)` solo con el interruptor puesto.
- `DefenseRule`: el parry pasa delante del dash, también solo con el interruptor.
- `StrikeExecutor.targets`: el golpe parte de 1,62 sobre los pies mientras dura la caja baja.
- `SorceryKeys`: `QUICK_1` en X y `QUICK_2` en C, que llaman al mismo hechizo que V y N. En la Arena van fijas a **Descarga y Repulsión**; elegirlas al descansar llega con la espada completa.

---

## 4. Rodar, paso a paso

1. Mayús baja, y `ShiftOrder` responde "rodar". La dirección es la de las teclas, en ocho rumbos, fija hasta el final.
2. **Empuje:** 0,60 · 0,60 · 0,50 · 0,45 · 0,35 · 0,20 bloques por tick: 2,7. Al acabar, la velocidad queda en 0,25 como mucho, igual que tras el dash. Conserva la gravedad y pasa bordes.
3. **Antes de cada empujón** se mira si un cuerpo de 0,6 × 1,5 cabe en el sitio siguiente. Si no, ese tick no empuja: así no se mete en un hueco de 1 bloque.
4. **Caja baja,** ticks 1 a 4. Un dato sincronizado `LOW_BODY` y un oyente de `EntityEvent.Size` que pone 0,6 × 0,6 con ojos a 1,27, en los dos lados. Minecraft solo recalcula la caja al cambiar de pose, así que hay que llamar a `refreshDimensions()` al entrar y al salir (coincide con el sources.jar).
5. **Mayús queda gastada:** mientras dura, `Input.shiftKeyDown` se pone a falso, no se camina despacio y la guardia puede subir. Al terminar, seguir apretando no agacha hasta soltar y volver a pulsar.
6. **Golpe pedido durante el rodar:** sale en el tick 3 y el ovillo se abre dentro del aviso.
7. Suena `PLAYER_ATTACK_SWEEP` a 0,35 y tono 0,8, más el paso del bloque que pisas.

**Golpe de dash.** Sale en el tick 4 del dash. Con W, sustituye el empuje que quedaba por 0,8 · 0,8 · 0,8 · 0,6 hacia el enemigo de la mira. Sin W, el dash termina sus dos empujones hacia donde iba. **Golpe de rodar:** no añade empuje; aprovecha el último bloque del rodar.

**Crítico directo.** Seis empujones de 0,25 hacia el rival abierto, que paran a 0,9. El arma y el gesto son los de hoy.

**Paso justo.** En `Strikes`, al resolver un golpe: para cada jugador cuyo dash empezó 0 a 3 ticks antes, `BlowShape.catches` se pregunta otra vez con **el sitio donde empezó**. Si lo habría tocado y no perdió vida, es justo. Se guarda ese sitio al aceptar el dash.

---

## 5. Poses clave

Partes y ángulos (x, y, z) como en los clips de hoy; "baja" son los píxeles que desciende la cadera. Todas las poses intermedias, los pies y la vista en primera persona están en el script.

**Rodar** (`roll_forward`, 10 ticks, cuerpo entero; el dibujo devuelve las piernas entre los ticks 6 y 9)

| Tick | Cadera | Baja | Tronco | Brazo · codo derechos | Brazo · codo izquierdos | Muslo · rodilla, derecha e izquierda |
|---|---|---|---|---|---|---|
| 0 | 14, 0, 0 | 1,5 | 24 | −50, 0, 10 · −50 | −70, 0, −10 · −40 | −60 · 74; −34 · 80 |
| 1 | 62, 0, 30 | −0,3 | 50 | −96, 14, 12 · −96, 70, 0 | −98, −14, −12 · −96 | −118 · 128; −108 · 124 |
| 2 | 126, 0, 44 | −5,8 | 50 | Igual | Igual | Igual |
| 3 | 186, 0, 44 | −1,4 | 51 | Igual | Igual | Igual |
| 4 | 246, 0, 24 | 8,8 | 52 | −88, 14, 12 · −100, 70, 0 | −88, −14, −12 · −100 | −116 · 126; −108 · 122 |
| 6 | 338, 0, 0 | 4,4 | 36 | Se abre | Busca el equilibrio atrás | Pie derecho delante, rodilla izquierda abajo |
| 8 | 366, 0, 0 | 1 | 14 | −36, 10, 20 · −44 | −6, 0, −22 · −32 | −56 · 78; −10 · 60 |
| 10 | 0 | −0,3 | 3 | −20, 0, 8 · −24 | −8, 0, −6 · −20 | −20 · 34; −10 · 24 |

- **Va sobre el hombro.** Los 44° de lado bajan el punto más alto a 1,2 bloques en el tick 2; recto como un tronco, eran 1,26.
- **El codo derecho gira 70° sobre sí mismo** para que la hoja quede a lo ancho. Sin eso, la espada se hunde en el suelo.
- **La cabeza necesita su propia pista** con el mismo giro que la cadera: hoy la cabeza sigue al cuerpo pero no gira con él. El crítico ya lo resuelve igual, con el salto de 360 a 0 en un centésimo de tick.
- **Cuatro clips de una tabla:** adelante; a los lados, cadera y cabeza giradas ±90° en y; atrás, con el cabeceo al revés. Los rumbos en diagonal toman el más cercano, como el dash (`Heading.of`).

**Golpe de dash** (`dash_hit`, 11 ticks, contacto en 3): tajo a la altura de la cintura, de detrás de la cadera derecha a pasada la izquierda, con zancada larga.

| Tick | Cadera | Baja · adelanta | Tronco | Brazo · codo derechos | Brazo · codo izquierdos | Pie derecho · izquierdo (z) |
|---|---|---|---|---|---|---|
| 0, sigue el dash | 20, 8, 0 | 3 · 1 | 16, 0, 0 | 40, 10, 24 · −30 | 34, 0, −30 · −30 | −5,5 en el aire · 9,4 |
| 1,4, armado | 14, 34, 0 | 3,8 · 0,6 | 14, 30, 4 | 30, 40, 62 · −58 | −52, −10, −20 · −60 | −3 en el aire · 8,4 |
| **3, contacto** | 14, −16, 0 | 4 · 2,8 | 18, −10, −4 | −58, 24, 40 · −10, 0, −60 | −10, 0, −46 · −47 | **−8 plantado** · 8,6 |
| 4,6, pasada | 12, −38, 0 | 4 · 3,2 | 16, −34, −6 | −50, −50, 10 · −5, 0, −36 | 44, 0, −52 · −34 | −8 · 8,6 |
| 11 | 0, −8, 0 | 0,6 | 4, −8, −1 | −24, −20, 8 · −28 | 4, 0, −10 · −24 | −0,6 · 0,8 |

En el contacto la punta queda a 0,96 bloques de alto y 1,3 por delante.

**Golpe de rodar** (`roll_hit`, 10 ticks, contacto en 3): punta que sube desde la cadera, con la rodilla izquierda casi en el suelo.

| Tick | Cadera | Baja · adelanta | Tronco | Brazo · codo derechos | Brazo · codo izquierdos | Pie derecho · izquierdo (z) |
|---|---|---|---|---|---|---|
| 0 | 4, 22, 0 | 4,6 · −1 | 34, 18, 0 | −20, 10, 20 · −90 | −60, −8, −14 · −70 | −4 · 6,4 |
| 1,6, armado | 6, 30, 0 | 4,6 · −0,4 | 28, 26, 2 | 34, 6, 18 · −85 | −64, −10, −18 · −50 | −5,6 en el aire · 6,7 |
| **3, contacto** | 12, −20, 0 | 5 · 3,4 | 14, −16, −2 | −50, 40, 4 · −6 | 24, 0, −44 · −42 | **−8,4 plantado** · 7,4 |
| 4,4, estirado | 14, −26, 0 | 4,6 · 3,8 | 12, −22, −3 | −58, 44, 4 · 0 | 34, 0, −48 · −34 | −8,4 · 7,4 |
| 10 | 0, −6, 0 | 0,5 | 3, −4, 0 | −22, 0, 6 · −26 | 2, 0, −8 · −20 | −0,6 · 0,6 |

En el contacto la punta queda a 0,82 de alto y 1,57 por delante, y sube 25°.

**Mezcla.** `ClipPlayback` funde en 1 tick, fijo. Gana un número por clip: golpe de rodar 2,5; golpe de dash 1,5; rodar 1. Y una regla: al cortar un clip, los giros de cadera y cabeza que pasen de 180° se guardan **restándoles 360**. Así un rodar cortado en el tick 3 termina de girar hacia delante, a 72° por tick, y no se desenrolla.

---

## 6. Impacto

- **`DrawClock`:** uno por jugador o criatura en pantalla. Empieza en 0 de atraso. En pausa avanza a 0,1 por tick; después, a 1,5 hasta volver a 0. Lo leen `ClipPlayback`, los modelos y nada más. `AnimClock` no se toca.
- **Cuánto:** la tabla de la sección 10, por `camera.impactPause`. Golpe de dash y de rodar, como Espada 1.
- **Quién la dispara:** tu juego, al ver que tu golpe toca. Una por golpe. La siguiente acción la borra.
- **Cámara:** cabeceo hacia el lado del golpe que se apaga en 3 ticks, en `ViewportEvent.ComputeCameraAngles`.
- **Silbido:** un tick antes del contacto.
- **Compás:** cuando se abre la ventana, una línea blanca recorre el filo durante 4 ticks. Sin sonido.
- **Parry justo:** el segundo de los dos sonidos de hoy (`TRIDENT_HIT`) sube su tono de 1,5 a 2,0, y salen 8 chispas blancas en vez de las de siempre.

---

## 7. La sala

**Cómo se abre:** tarea nueva `./gradlew runArena`: el mismo conjunto de fuentes que `runPlaytest`, carpeta `build/arena`, propiedad `doomforge.arena`. Crea el mundo plano de las pruebas, construye la sala, entrega el mando y no juega sola. Conserva los ajustes de sonido y teclas de una vez a otra. En `build.gradle`, `loadedMods` también incluye el mod de pruebas para `arena`.

**Medidas.** Origen: centro de la sala, a ras de suelo; +z es el frente.

| Qué | Dónde |
|---|---|
| Suelo | De x −12 a 11 y z −12 a 11, piedra lisa; una línea clara cada 4 bloques para medir distancias a ojo |
| Muros | Ladrillo de piedra, 5 de alto. Sin techo; siempre mediodía |
| Jugador | 0, 0, −6, mirando a +z |
| Enemigos | 0, 0, 4. Los tres zombis, a x −3, 0 y 3 |
| Panel | Muro z −12. Cinco botones, x −8, −6, −4, −2 y 0, con cartel: *Vacía, Poste, Maestro, Zombis, Caballero* |
| Palancas | Mismo muro. x 4: *Antes / Ahora*. x 6 y 7: *Pausa*: ninguna, 0; una, normal; las dos, doble |

El panel queda a 16 bloques de los enemigos: fuera de la guardia automática del clic derecho.

**Cada botón:** borra lo que haya, te lleva a tu sitio, llena vida, estamina y esencia, vacía el Calor y crea la estación. Si caes, a los 20 ticks estás otra vez en tu sitio y la estación empieza de nuevo.

**Equipo:** espada de vesperita, armadura de hierro, magia aprendida. Nada se gasta fuera de la sala.

| Estación | Qué es |
|---|---|
| **Poste** | `Sparring` sin mente, sin empuje, con la vida que se rellena sola. Cuenta como criatura común y como pelea. Sobre la barra rápida se lee: ticks desde el contacto anterior, si fue a compás y la postura que habría quitado |
| **Maestro** | `MasterKnight`, hijo de `RuneKnight` con mente propia en `src/playtest`. Repite: tajo verde (16) · barrido alto, `SLASH_2` solo, aviso 12 · estocada roja (20) · serie de tres. 30 ticks entre ataques. Nunca cubre ni esquiva. Postura de 100. Su vida se rellena cada vez que su postura se rompe |
| **Zombis** | Tres de Minecraft, con los avisos y turnos de hoy |
| **Caballero** | `RuneKnight` tal cual |

---

## 8. Lo que comprueba el robot

`ArenaScenes.java`, etiqueta `core`. Toda escena se juega con el interruptor puesto, y al final una con él quitado.

| Escena | Pasa si |
|---|---|
| `arena-pose` | Pose distinta a 67 ms del clic, por imagen |
| `arena-beat` | Serie a compás, 24 ticks; pulsando cada tick, 28 |
| `arena-dash-hit` | Clic en 2: contacto en 7. Clic en 9: también sale. Clic en 11: cadena |
| `arena-dash-third` | Golpe, golpe, dash, clic: ×1,25 |
| `arena-roll` | 2,7 bloques ±0,1; caja de 0,6 en los ticks 1 a 4; ojos a 1,27; no entra en un hueco de 1 |
| `arena-roll-hit` | Clic en 1: contacto en 6 |
| `arena-high-sweep` | Barrido alto: rodar 0; de pie, agachado y saltando, entero |
| `arena-parry` | A 0, 2, 3, 5 y 6 ticks: justo, justo, normal, normal, guardia. Con el nodo *Pulso sereno*, 6 y 7 son normales y 8, guardia |
| `arena-critical` | Parry y clic: contacto en 6; Calor vacío; 15 de postura |
| `arena-step` | Dash a 3, justo; a 4, solo protege; lejos del golpe, nada |
| `arena-cuts` | Las muestras de abajo que la Arena trae |
| `arena-cast` | X mantenida mientras corres, un golpe, soltar: la velocidad nunca baja y el rayo sale |
| `arena-pause` | Pausa 0, normal y doble: mismos ticks de contacto. La prueba de `core` compara los dos relojes |
| `arena-feet` | Pie apoyado ≤ 0,6 px en los tres gestos; ninguna parte más de 1 px bajo el suelo |
| `arena-room` | Los cinco botones y las dos palancas hacen lo suyo. Lámina de cada estación y de los tres gestos, de lado y en primera persona |
| `arena-off` | Interruptor quitado: serie de 28, dash con contacto en 9 y parry de hoy |

**Las 12 muestras de la matriz** (medida 9; la última espera al paso 3 del núcleo): golpe → guardia, → dash, → rodar antes y después del contacto; crítico → guardia; dash → golpe en 4; dash → parry; rodar → guardia en 2; parry → golpe; Descarga cargando → golpe; me desviaron → dash; aterrizaje de picada → guardia en 3.

**Orden de tareas:** 1) tablas y listas en `core`; 2) `ComboState` con compás, deuda y lugar; 3) rodar y caja baja; 4) golpe de dash y de rodar con sus clips; 5) parry justo, crítico directo, paso justo y barrido alto; 6) `DrawClock`, cámara y silbido; 7) X y C; 8) sala, estaciones y `runArena`; 9) escenas, láminas y partida completa. Cada una es un commit y deja el juego jugable.
