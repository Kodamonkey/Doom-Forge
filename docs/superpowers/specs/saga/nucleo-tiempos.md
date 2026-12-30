# Núcleo: tiempos, ritmo y críticos

> **Manda `nucleo.md`.** Este anexo guarda el razonamiento. Donde difiera (tabla de cortes, espera por retraso, premios, orden de construcción), vale el núcleo.

Diseño del 2026-12-25. Solo diseño: no se tocó el repositorio ni se corrió el juego.

**Cómo leerlo.** 1 tick = 50 ms. "Contacto" es el tick en que un golpe hace daño. "Hoy" es el valor por defecto visto en el código (**leído**). "Nuevo" es propuesta mía, **sin comprobar**: hay que construirla y medirla. Lo marcado **coincide con el sources.jar** se comparó con las fuentes de NeoForge 21.1.268, sin compilar.

## 0. Las siete decisiones

1. **Ninguna pulsación útil se pierde.** Todo se guarda 6 ticks. Hoy se tiran la guardia que llega en mal momento, el hechizo que llega pronto y el golpe con las manos ocupadas.
2. **Defender corta siempre.** La única espera es de 3 ticks tras una picada y el castigo de un golpe tuyo desviado.
3. **Cortar no borra la cadena.** Tras dash, parry o salto sigues en el golpe que tocaba. Hoy vuelves al primero.
4. **El compás acelera, no castiga.** Pulsar a tiempo adelanta el golpe siguiente 1 o 2 ticks. Pulsar mal da lo de hoy, exacto.
5. **Todo crítico se gana.** Cinco caminos, cero azar. Con el rival abierto sale directo: del clic al contacto, 6 ticks en vez de 14.
6. **La mala conexión se paga con espera del servidor, no con tu vida.** Hasta 4 ticks de gracia.
7. **Los enemigos responden con ritmo y variedad,** nunca con más vida ni con avisos por debajo de 9 ticks.

## 1. Pulsaciones guardadas y perdón

### 1.1 El hueco

Dos huecos, uno para **manos** (golpe, crítico, guardia, hechizo) y otro para **pies** (salto, dash, rodar). Así dash y golpe pulsados casi a la vez salen los dos.

- En cada hueco cabe una pulsación y **manda la última**. Hoy el combo guarda la primera e ignora el resto; el resultado es igual si solo golpeas.
- Pulsar guardia borra el golpe guardado. Pulsar golpe no borra una guardia guardada.
- Si los dos huecos pueden salir en el mismo tick, van primero los pies.
- La ventana de una guardia guardada se abre cuando sale, no cuando se pulsó.

| Acción | Hoy | Nuevo |
|---|---|---|
| Golpe durante un golpe propio | Todo el golpe | Igual |
| Golpe durante un dash | Hasta que acaba el empuje (6) | Hasta el tick 4 del dash |
| Golpe cayendo en picada, bebiendo o con Convergencia o Lejanía en la mano | Se pierde | 6 ticks |
| Golpe cargando Descarga | Se pierde | Sale en el acto (sección 2) |
| Guardia | Se pierde si algo la impide | 6 ticks |
| Dash | 4 ticks | 6 ticks |
| Salto en el aire | 6 ticks | 6 ticks |
| Salto justo antes de tocar suelo | Se borra al aterrizar; con doble salto, lo gasta | A 2 ticks o menos del suelo, espera y sale como salto normal |
| Salto tras salirse de un borde | Nada: gasta doble salto | 3 ticks de gracia: salto normal, gratis |
| Hechizo de un toque | Falla si llega pronto | 6 ticks, también por espera de recarga |
| Rodar al caer | No existe | No se guarda: la ventana es la prueba (sección 3.4) |

No se guarda nada que falle por falta de estamina o esencia: se avisa al momento, como hoy.

### 1.2 Perdón que no se ve

- **Cadena:** 10 ticks tras acabar un golpe para seguir. Hoy igual. Nuevo: también cuentan desde el final de un dash, un parry o un salto.
- **Lugar en la cadena:** si el golpe cortado ya hizo contacto, sigue el próximo; si no, se repite el mismo.
- **Margen del servidor:** 2 ticks en combo, movimiento y guardia. Igual que hoy.

## 2. Tabla de cortes

**Clave.** `hoy → nuevo`, en ticks desde que empezó lo que haces. **0** = en el mismo tick. **g** = se guarda y sale en cuanto se pueda. **—** = se pierde. Un solo valor significa que no cambia. Números del arma normal; las otras, en 4.2.

| Estoy… | Golpe | Crítico (mantener) | Guardia / parry | Dash | Salto | Hechizo de toque | Cargar Descarga |
|---|---|---|---|---|---|---|---|
| **Libre, suelo o aire** | 0 | 0 | 0 | 0 (en suelo, 15 entre dos) | 0 | 0 | 0 |
| **Golpe, antes del contacto** (0–2) | g, sale en 8 | g, en 8 | 0, corta | 0, corta | 0, no corta | 0, corta | corta y debe la recuperación → 0, no corta; crece al acabar el golpe |
| **Golpe, desde el contacto** (3–8) | 8 → **7** a compás, 8 si no | 8 → 7 u 8 | 0 | 0 | 0 | 0 | igual que arriba |
| **Crítico, antes del contacto** (0–5) | g, en 16 | — | 0, corta | 0, corta | 0 | 0, corta | igual que arriba |
| **Crítico, después** (6–16) | 16 → **14** a compás | — | 0 | 0 | 0 | 0 | igual que arriba |
| **Dash, ticks 0–3** | g, en 6 → g, en **4** | igual | ventana 0; postura en 6 → en 4 | g | 0, impulso ×1,35 | 0 | 0 |
| **Dash, ticks 4–6** | g, en 6 → **0** | igual | 0; postura en 6 → 0 | g | 0, impulso ×1,35 | 0 | 0 |
| **Guardia alta** | 0 | 0 | nueva ventana (3.1) | 0 | 0 | 0 | 0 |
| **Gesto de parry** (10) | 0 | 8 → **0** si está abierto | 0 (3.1) | 0 | 0 | 0 | 0 |
| **Cargando Descarga** | — → **0**; la carga se conserva y no crece | — → 0 | 0, suelta la carga gratis | 0, sigue cargando | 0, sigue | 0 | — |
| **Convergencia o Lejanía en la mano** | — → g | — → g | 0, la suelta | 0, sigue | 0, sigue | — → g | — |
| **Gesto de lanzar** (8–20) | 0 | 0 | 0 | 0 | 0 | según recarga | 0 |
| **Cayendo en picada** | — → g | — → g | — → g | — → 0 si queda dash aéreo; la corta | — → g | 0 | 0 |
| **Picada, aterrizaje** (12) | g, en 12 → **5** si pulsas en 1–5, 8 si no | igual | — → **3** | g, en 12 → **3** | — → g, en 5 | 0 | 0 |
| **Rodando** (6, nuevo) | 3 | 3 | 2 | 0 | 2 | 3 | 3 |
| **Mi golpe rebotó en guardia** | fin del golpe +6 | igual | 0 | 0 | 0 | 0 | 0 |
| **Mi golpe fue desviado** | fin +8 | igual | — → g, en +8 | 0 | 0 | 0 | 0 |
| **Guardia rota** (30) | 0 | 0 | — → g, en 30 | 0 si hay estamina | 0 | 0 | 0 |
| **Bebiendo o comiendo** | — → g | — → g | — → **0**, deja de beber | 0, deja de beber | 0 | — → g | — |

Detalles que la tabla no dice:

- **Dash → golpe en el tick 4:** los 2 ticks de empuje que faltan se conservan. Las piernas terminan el dash mientras los brazos ya cortan (las dos capas de `anexos/seam-movimiento.md`). Golpear sigue terminando la invulnerabilidad, como hoy: atacar antes cuesta protección.
- **Descarga y espada:** la mano izquierda guarda la brasa. El tiempo máximo de 60 ticks se detiene durante el golpe. El servidor resta esos ticks a la carga que cree.
- **Picada:** entre los ticks 3 y 12 andas al 30 %; hoy, nada.
- **Hechizo al aterrizar:** hoy se permite y además borra la espera del golpe, porque lanzar llama a `ComboState#cancel` (**leído**; no visto en el juego). Nuevo: se sigue permitiendo, pero la espera de 5 u 8 se respeta.
- **Guardia que hoy se pierde (—):** si mantienes el botón, la postura sube al terminar el estorbo, pero sin ventana de parry. Con **g** la ventana también se abre.
- **Beber interrumpido:** no gasta el frasco.

## 3. Defensa justa

### 3.1 Parry

| | Hoy | Nuevo |
|---|---|---|
| Ventana | El golpe llega 0 a 5 ticks tras pulsar (6 ticks, 300 ms) | Igual: **parry** |
| Parte justa | No existe | El golpe llega 0 a 2 ticks tras pulsar: **parry justo** (3 ticks, 150 ms) |
| Pulso sereno | +2 | +2 solo a la ventana normal |
| Pulsar y fallar | 20 ticks sin parry; cada pulsación reinicia la cuenta | La siguiente pulsación abre solo 3 ticks (0–2) y nunca cuenta como justa; la tercera no abre nada. Se limpia al rato sin pulsar (`nucleo.md`, sección 8) o con un parry |
| Repetir tras acertar | 10 ticks **desde la pulsación** | **Sin espera**, con ventana completa |
| Defensa por machacar | No sirve | Tampoco: dos ventanas y se acabó |
| Si llega tarde | La guardia, desde el tick 2 si la mantienes | Igual |

**El fallo de hoy que esto corrige:** la espera cuenta desde la pulsación. Quien pulsa en el último momento espera más tras el choque que quien pulsó pronto. Un parry perfecto deja 10 ticks sin otro; uno temprano, 5. Con cadenas que llegan cada 10 a 23 ticks (Vhal), se castiga al preciso.

| Premio | Hoy | Parry | Parry justo |
|---|---|---|---|
| Aturde al rival | 30 ticks | 30 | 30 |
| Postura | 35 (Oren 13) | 35 | 42 (Oren 16) |
| Calor | Lleno (3) | Lleno | Lleno |
| Estamina | 0 | +1 | +3 |
| Esencia | 0 | +5 | +10 |
| Señal | Chispa y sonido | Igual | Chispa blanca, sonido más agudo, 3 ticks de parón de pose |

### 3.2 Desvíos encadenados

Hay cadena si pasan 40 ticks o menos entre parrys y nadie te hiere.

- Cada eslabón sube el tono del choque: 1,00 · 1,06 · 1,12 · 1,19 · 1,26. Se oye que vas bien.
- **Parar todos los golpes** de una serie de 3 o más: el rival descansa 10 ticks extra y queda abierto (5.1).
- La postura **no** crece por eslabón. Así las cuentas cierran: en Vhal (200), cinco parrys normales suman 175 y cinco justos, 210. **Una serie de cinco, toda justa, le rompe la postura.** Es la hazaña de la pelea.
- Entre dos golpes de una serie enemiga hay siempre 9 ticks o más. La ventana completa cabe en todos los huecos.

### 3.3 Paso justo (esquiva perfecta)

**Hoy:** el dash protege los ticks 0 a 8. Atravesar un golpe solo da un logro.

**Nuevo:** hay paso justo si el dash empezó **0 a 3 ticks** antes del contacto (4 ticks, 200 ms) y el golpe te habría dado donde estabas al empezarlo. Lo segundo hace falta porque en 3 ticks ya te moviste 2,4 bloques.

| Premio | Golpe normal, verde o violeta | Golpe rojo (no se puede parar) |
|---|---|---|
| Estamina | Devuelve lo que costó el dash | Igual |
| Espera del dash en suelo | 15 → 0 | Igual |
| Golpe desde el dash | Desde el tick 2, no el 4 | Igual |
| Calor | +1 | Lleno |
| Postura del rival | 0 | 25, y queda abierto 20 ticks |

El parry paga más contra el acero; el paso justo es la respuesta a lo rojo. Se conservan los 9 ticks de protección para quien llega pronto. Un paso justo por golpe enemigo.

### 3.4 Caída rodada

**Hoy:** no existe. Desde 2,6 bloques se ve un aterrizaje duro, sin bloquear.

**Nuevo:** Mayús en el aire, con caída de 2,6 bloques o más.

| | Rodar | Rodar justo | Fallar |
|---|---|---|---|
| Pulsar antes de tocar suelo | 3 a 5 ticks | 0 a 2 ticks | Otro momento |
| Daño de caída | ×0,5 | ×0,2 | Entero, como hoy |
| Recorrido | 2,7 bloques en 6 ticks | Igual, y sales a ×1,15 durante 10 ticks | — |
| Premio | — | Devuelve dash aéreo y doble salto, +2 de estamina, y el salto siguiente lleva impulso ×1,35 | — |
| Calor | Se conserva | Se conserva, y sus 40 ticks vuelven a contar | — |

- Solo vale la primera pulsación de cada 12 ticks: machacar no sirve.
- **No** hace invulnerable. Para eso está el dash.
- El aviso sale antes que la posición de ese tick (`LocalPlayer.tick`, **coincide con el sources.jar**, según `anexos/seam-movimiento.md`). Los dos paquetes viajan juntos y el retraso no cambia la ventana.
- El daño se cambia en `MobilityTicker#onFall`, que ya usa `setDamageMultiplier` (**leído**).

## 4. El compás

### 4.1 Regla

Cada golpe tiene un **enlace**: el tick en que puede empezar el siguiente si pulsas a compás. La ventana son **los 4 ticks que acaban en el enlace**, nunca antes del contacto +1.

- **A compás:** el siguiente sale en el enlace.
- **Antes o después:** el siguiente sale al acabar el golpe. Exactamente lo de hoy.
- Solo cuenta la **primera pulsación** de cada golpe. Quien machaca pulsa siempre antes de la ventana y no pierde nada.
- Vale también fallando al aire: el ritmo es tuyo.

### 4.2 Números

| Arma y golpe | Contacto / duración (hoy, no cambia) | Ventana | Enlace |
|---|---|---|---|
| Normal 1 y 2 | 3 / 8 | 4–7 | 7 |
| Normal 3 | 5 / 12 | 7–10 | 10 |
| Ligera 1 y 2 | 2 / 5 | 3–4 | 4 |
| Ligera 3 | 3 / 8 | 4–7 | 7 |
| Pesada 1 y 2 | 5 / 12 | 7–10 | 10 |
| Pesada 3 | 8 / 18 | 13–16 | 16 |
| Crítico normal | 6 / 16 | 11–14 | 14 |

| Serie completa | Hoy | A compás | Golpes por segundo |
|---|---|---|---|
| Normal | 28 ticks | 24 | 2,14 → 2,50 |
| Ligera | 18 | 15 | 3,33 → 4,00 |
| Pesada | 42 | 36 | 1,43 → 1,67 |

**Premio:** hasta 17 % más de golpes por segundo (20 % la ligera). Ningún golpe hace más daño. Además:

| Postura por golpe | Hoy | Sin compás | A compás |
|---|---|---|---|
| Contra guardia, golpes 1–2 / 3 | 8 / 12 | 8 / 12 | 12 / 18 |
| Cuerpo descubierto | 0 | 0 | 4 |

Se cuenta "a compás" el golpe que **salió** por el enlace. Quien solo machaca sigue sin desgastar a nadie.

### 4.3 Cómo se nota

- En el contacto, el filo destella 1 tick. Es la señal de pulsar.
- Acertar: el silbido sube de tono (1,00 · 1,06 · 1,12) y la estela sale más fina y clara.
- Fallar no suena a nada. Sin texto, sin barra.
- Mismas ventanas en primera y tercera persona (D-012).

**Parón de pose**, solo en el dibujo del cliente. Hoy no hay. Golpe 1 tick, tercero 2, crítico y parry justo 3. La pose recupera lo perdido en los 3 ticks siguientes; los relojes, los pies y los botones no se detienen. Uno por golpe aunque toque a cinco.

## 5. Críticos

### 5.1 Qué es

Un golpe propio, distinto a la vista, que **siempre** sale de una acción bien hecha. No hay probabilidad en ningún sitio. Con armas de combo tampoco existe el crítico por caer de Minecraft. Hoy: contacto 6, duración 16, daño ×2,0 (pesada 9/24 y ×2,3; ligera 4/10 y ×1,8), 4 de estamina. **No cambia.**

**Abierto** es un estado nuevo y visible del rival: rodillas flojas y brasa en el pecho. Contra alguien abierto, un **clic normal** ya es crítico: sin mantener, sin golpe previo y sin gastar Calor si no la tienes. Uno por apertura.

| Camino | Qué haces | Hoy | Nuevo |
|---|---|---|---|
| **Calor** | 3 golpes seguidos sin que pasen 40 ticks ni te hieran, y mantener | Existe | Igual |
| **Parry** | Desviar | Llena el Calor, pero antes sale el golpe 1: 14 ticks al contacto | Abierto 30 ticks: **6** al contacto |
| **Postura rota** | Vaciarla | 60 ticks aturdido, sin crítico propio | Abierto 60 (Vhal 80) |
| **Paso justo ante un rojo** | Sección 3.3 | Nada | Abierto 20 |
| **Sorpresa** | Espalda o desde arriba, sin que te vea | Nada | Como en `anexos/sigilo.md`: contacto 4, duración 9 |

La picada no es un crítico: tiene su daño (150 % a 250 %) y suma 1 al Calor, como hoy. Aturde 20 ticks a los comunes y ahora los deja abiertos: picada → crítico, 5 + 6 = 11 ticks.

Con menos de 4 de estamina sale el golpe 1. El clic nunca se pierde.

### 5.2 Calor, postura y crítico

- **Calor** es tuya: mide que no paras ni te hieren.
- **Postura** es del rival: mide cuánto aguanta.
- El **crítico** gasta la primera y golpea la segunda.

| Crítico contra… | Postura, hoy y nuevo | Además |
|---|---|---|
| Rival con guardia alta | 60 | Rompe la guardia de un jugador |
| Rival descubierto | 30 | Aturde 10 |
| Rival con postura rota | 0, ya está rota | Daño entero |

Ejemplo con el Caballero (100): parry 35 + crítico 30 = 65. El segundo parry lo rompe. Con uno justo, 72.

**Por qué no desequilibra:** en los 30 ticks de un parry caben hoy golpe, crítico y golpe (contactos 3, 14 y 27). Con el directo caben crítico, golpe y golpe (6, 19 y 27). Es el mismo daño: 3,5 veces el arma. Cambia que el golpe grande responde al choque.

**Se conserva:** Remate hondo (+50 % y 3 de estamina), topes por golpe de Gorm (30) y Vhal (40), y perder el Calor al ser herido.

## 6. Velocidad medida

| Medida | Hoy | Meta |
|---|---|---|
| Pulsación → acción, cuerpo libre | 0 ticks; 0 a 50 ms hasta que el tick lee la tecla, 25 de media | Igual |
| Pulsación → primera pose distinta en pantalla | Sin medir | ≤ 67 ms |
| Clic → contacto, golpe 1 | 3 ticks (150 ms) | 3 |
| Contacto → contacto en la serie normal | 8, 10, 10 | 7, 9, 8 |
| Dash → contacto de golpe | 9 | 7; tras paso justo, 5 |
| Parry → contacto de crítico | 14 | 6 |
| Aterrizar en picada → contacto | 15 | 8 |
| Contacto → siguiente golpe (tiempo muerto) | 5, 5, 7 | 4, 4, 5 |
| Mayor rato sin poder defenderte, sin haber fallado | 12 (picada) | 3 |
| Acciones por segundo, frase de prueba | 3,3 | 3,6 |
| Pulsaciones perdidas en una pelea | Sin medir | ≤ 2 % |

**Frase de prueba:** golpe, golpe, dash, golpe, Repulsión. Hoy: 8 + 8 + 6 + 8 = 30 ticks y el último golpe es otra vez el primero. Nuevo: 7 + 7 + 4 + 10 = 28 y el último es el **tercero**, el fuerte.

La ganancia grande no está en el total. Está en que ningún enlace obliga a esperar más de 5 ticks y el camino vistoso es el más rápido.

**Lo que no se acelera:** correr (0,28 bloques por tick; 0,336 desde D-076), dash (0,8 durante 6 ticks) ni el contacto de los golpes. Más velocidad ahí rompería la lectura en primera persona.

## 7. Mala conexión

### 7.1 Qué pasa hoy

El servidor juzga con la hora en que **llega** tu pulsación, y tú ves el golpe tarde. La ventana no se encoge: se **corre** hacia antes de lo que ves, tanto como el viaje de ida y vuelta.

| Ida y vuelta | Hoy: cuándo pulsar para el parry, antes del contacto que ves | Con la gracia |
|---|---|---|
| 0 ms | 0 a 5 ticks | 0 a 5 |
| 50 ms | 1 a 6 | 0 a 5 |
| 100 ms | 2 a 7 | 0 a 5 |
| 200 ms | 4 a 9 | 0 a 5 |
| 300 ms | 6 a 11 | 2 a 7 |

A 200 ms, quien pulsa como en su casa acierta en 2 de los 6 ticks: los dos más tempranos. Quien espera al último momento, que es el preciso, falla siempre.

### 7.2 La gracia

- **Cuánto:** el viaje de ida y vuelta de ese jugador en ticks, **tope 4**. En un jugador o para quien abre la partida, 0.
- **Cómo:** al llegar el contacto, el servidor congela la forma del golpe y espera esos ticks. Entonces mira **dónde está** el jugador y **qué pulsó**. Lo que llega en ese momento es lo que hacía cuando vio el golpe.
- Si en la espera el atacante muere o lo aturden, el golpe se anula.
- Hay una sola espera por golpe, la de la víctima posible más lenta: todas se juzgan en el mismo tick.
- **Dónde:** en `foe/Strikes`, en `land`, antes de `hit`, y nunca en `harm`. Casi todo golpe cuerpo a cuerpo enemigo pasa por ahí (**leído**). `StrikeCycle` no cambia. `onBlowImpact` y la mordida pasan a avisar cuando se resuelve.
- **Sin gracia:** flechas, explosiones y golpes entre jugadores.

**Medir el viaje.** `ServerCommonPacketListenerImpl.latency()` existe, pero no sirve: se actualiza cada 15 segundos, parte de 0 y solo toma un cuarto de cada muestra (**coincide con el sources.jar**). Se añade un paquete propio cada 10 ticks con la hora del servidor; el cliente lo devuelve. Vale la mediana de los últimos 8, y la gracia cambia 1 tick por segundo como mucho. El cliente nunca dice su retraso.

**El alcance propio:** ves al enemigo donde estaba. Tu golpe gana 0,15 bloques y 5° de arco por tick de gracia: hasta 0,6 y 20°.

**Trampas:** quien finja retraso gana 200 ms, no más.

### 7.3 Qué adelanta el cliente

| Lo hace solo, al instante | Espera al servidor |
|---|---|
| Movimiento, dash, saltos, rodar | Daño, dado y recibido |
| Combo, compás, enlaces, animación y silbido | Postura, Calor y aturdido del rival |
| Chispa y parón al tocar a un enemigo | Empujón al enemigo |
| Guardia, gesto y, desde 100 ms, la chispa del parry si tu ventana estaba abierta | Que el parry valió: aturdido, premios |
| Gesto y luz del hechizo | Hechizo, esencia definitiva |

Para la chispa adelantada, `FoeMove` gana un campo al final: el alcance del golpe. Si el servidor dice que no hubo parry, se ve una chispa y llega el daño. Nada se deshace.

| | 50 ms | 100 ms | 200 ms |
|---|---|---|---|
| Tu cuerpo responde | Al instante | Al instante | Al instante |
| El rival reacciona a tu golpe | 1 tick tarde | 2 | 4 |
| Sabes si te dieron, tras verlo | 1 tick | 2 | 4 |
| Movimiento negado por el servidor | Se corrige; nunca devuelve un salto de sitio (D-030) | Igual | Igual |

## 8. Que los enemigos aguanten el ritmo

Ni más vida, ni golpes invisibles.

1. **Suelo de aviso: 9 ticks.** Hoy se cumple (**leído**): los más cortos, con 9, son bebé zombi, araña, enderman, ácaro, la cría de ceniza y el golpe corto del Caballero. Las ondas por el suelo (aviso 1) son la cola de un golpe ya avisado. Una prueba de `core` recorre todos los golpes y falla si uno baja. Las ondas quedan fuera; los golpes de una serie, no.
2. **Ritmo partido.** La segunda vez que repite una serie, un rival puede retener el último golpe **4 ticks**. La pose se queda arriba: se ve. Castiga al que pulsa de memoria.
3. **Escarmiento** (`columna.md`): la misma jugada tres veces seguidas recibe respuesta. Dash–golpe–dash cuenta como una jugada. Dos series a compás idénticas suben su probabilidad de guardia 0,15.
4. **Giro contra el que rodea:** 10 ticks a su espalda y el siguiente golpe es un barrido que cubre 360°, con aviso de 14. Se salta o se atraviesa.
5. **Grupos:** siguen los turnos (1 fácil, 2 normal y difícil) y 15 ticks entre golpes de enemigos distintos. Un parry no gasta el turno del otro: siempre viene alguien.
6. **Postura que vuelve:** 15 por segundo tras 40 ticks sin presión, igual que hoy. Huir y esperar cuesta progreso.
7. **Descanso, no aviso, como dificultad:** en Difícil los rivales descansan 20 % menos entre ataques. El aviso no cambia.
8. **Espacio:** toda arena nueva mide 20 bloques de lado o más: cuatro dashes.

**Topes que no se mueven:** duelo de 10 a 60 segundos; todo rival se vence con combo, guardia, parry y dash en el suelo (D-061).

## 9. Los primeros diez minutos

| | Quien empieza | Quien domina |
|---|---|---|
| **Atacar** | Hace clic sin mirar: serie completa a 2,14 golpes por segundo. Ningún clic lo castiga | A compás: 2,50. Corta con dash y remata con el tercero |
| **Defender** | Mantiene la guardia: paga estamina, no vida. Algún parry sale solo: 6 ticks son anchos | Parry justo: no paga nada y recupera 3 |
| **Esquivar** | Dash antes de tiempo: 9 ticks lo cubren igual | Paso justo: el dash sale gratis y encadena otro |
| **Caer** | Cae y se hace el daño normal | Rueda, no frena y salta un 35 % más rápido |
| **Crítico** | Desvía, ve al rival abierto y hace clic: ya es crítico | Lo elige: Calor, postura rota o paso justo |
| **Magia** | Su primer hechizo sale cuando lo pulsa, aunque llegue pronto | Guarda la Descarga en la mano mientras corta |
| **Un zombi solo** | 3 a 6 segundos | Unos 2 |
| **Tres zombis en el techo** | Gana con golpes y guardia | Sin daño |
| **Acciones por segundo** | 1 a 1,5 | 3 o más |

Los dos usan los mismos botones y números. El experto no tiene más: espera menos.

Los tiempos y resultados de esta tabla son metas, sin medir.

## 10. Lo que mide el robot

Tres sitios: pruebas de `core` (T), duelos simulados (D) y partida con `runPlaytest` (P). El robot de partida solo tiene un cliente; el retraso se simula demorando 1, 2 y 4 ticks los paquetes propios en los dos sentidos.

| # | Medida | Dónde | Hoy | Pasa si |
|---|---|---|---|---|
| 1 | Clic → `STARTED`, cuerpo libre | P | 0 ticks | 0 |
| 2 | Clic → contacto, normal / ligera / pesada | T, P | 3 / 2 / 5 | Igual |
| 3 | Serie normal a compás | T, P | 28 | 24 |
| 4 | Serie normal pulsando cada tick, y cada 3 ticks | T | 28 | 28 exactos |
| 5 | Bordes del compás: pulsar en 3, 4, 7 y 8 | T | No existe | No, sí, sí, no |
| 6 | Dash → contacto | P | 9 | 7 |
| 7 | Golpe 1, golpe 2, dash, clic: qué golpe sale | T, P | El 1 | El 3 |
| 8 | Parry → contacto de crítico | P | 14 | 6 |
| 9 | Picada: tocar suelo → guardia / contacto | P | 12 / 15 | 3 / 8 |
| 10 | Cada casilla de la sección 2 | T | — | Todas, una prueba por casilla |
| 11 | Pulsación guardada: 6 ticks antes, 7 ticks antes | T | — | Sale, no sale |
| 12 | Parry con el golpe a 0, 2, 3, 5 y 6 ticks | T, P | Sí, sí, sí, sí, no | Justo, justo, normal, normal, guardia |
| 13 | Machacar guardia cada 3 ticks contra una serie de 5 | T | 0 o 1 parry | ≤ 2 |
| 14 | Cinco parrys justos a Vhal | T | 175 de postura | 210, se rompe |
| 15 | Paso justo: dash a 3 y a 4 ticks del contacto | T, P | Nada | Sí, no |
| 16 | Rodar a 0, 2, 3, 5 y 6 ticks del suelo | T, P | No existe | Justo, justo, normal, normal, nada |
| 17 | 12, 15 y 16 con 1, 2 y 4 ticks de ida y vuelta | P | Se corren | Mismo resultado que sin retraso |
| 18 | Golpe que falló en pantalla y aun así hirió, a 4 ticks | P | Sin medir | 0 de 50 |
| 19 | Acciones por segundo, frase de prueba en bucle 10 s | P | 3,3 calculado | ≥ 3,5 |
| 20 | Pulsaciones sin respuesta en un duelo | D, P | Sin medir | ≤ 2 % |
| 21 | Aviso más corto, sin contar ondas | T | 9 | ≥ 9 |
| 22 | Críticos sin una causa de la sección 5.1 | D | 0 | 0 |

Duelos, 2000 con semilla fija, espada y armadura de hierro contra el Caballero:

| Estilo | Qué hace | Hoy | Pasa si |
|---|---|---|---|
| Machaca | Solo golpea | ≤ 10 % | ≤ 10 % |
| **Novato** (nuevo) | Reacciona en 9 a 12 ticks, falla 1 de cada 2, mantiene guardia | — | 15 a 40 % |
| Lector | Reacciona en 5 a 7, falla 1 de cada 6 | ≥ 70 %, 10 a 60 s | Igual |
| **Maestro** (nuevo) | Falla 1 de cada 20, a compás, crítico directo | — | ≥ 95 %; tarda 70 % o menos que el Lector, y 10 s o más |
| Impecable | Nunca falla | 0 daño | 0 daño |
| **Solo dash** (nuevo) | Dash y golpe, nunca guardia | — | ≤ 35 % |
| **Solo espera** (nuevo) | Parry y crítico, nada más | — | Gana, pero tarda 1,5 veces lo del Lector |

Si el Maestro baja de 10 segundos, se mueve **un** número: la postura del parry justo, de 42 a 38.

**Lo que ningún robot juzga,** para el dueño: si el compás se siente o estorba, si el tono se oye en plena pelea, si 3 ticks de parón pesan o molestan, y si Mayús para rodar sale natural.

## 11. Qué se construye

| Pieza | Dónde | Tamaño |
|---|---|---|
| `ActionSlots` (dos huecos) y `CancelTable` (sección 2 como dato) | `combat/core`, puro | M |
| Enlace, compás y lugar en la cadena | `ComboState`, `HitSpec` | M |
| Ventana que se encoge y parte justa | `GuardState`, `GuardTuning` | S |
| Paso justo | `MobilityState`, `DefenseListener`, `Strikes` | S |
| Estado abierto y crítico directo | `Stagger`, `FoeMove`, `StreakState` | M |
| Rodar | `mobility/core`, `MobilityTicker#onFall`, un clip | S |
| Gracia y medidor de viaje | `foe/Strikes`, un paquete propio | M |
| Parón de pose | `ClipPlayback`, solo cliente | S |
| Retraso simulado y estilos nuevos | `src/playtest`, `src/test` | M |

Sin mixins. Los enums que viajan por red solo crecen al final. Un servidor dedicado no carga nada de `client`.

**Orden:** 1) medidas de hoy (filas 1, 2, 19 y 20) antes de tocar nada; 2) huecos, tabla y cadena; 3) crítico directo y parry; 4) compás; 5) gracia; 6) paso justo y rodar.

**Decisiones que esto cambia** y hay que registrar con el dueño: D-057, en qué corta a qué (cargar un hechizo ya no corta el golpe; golpear ya no exige soltar la Descarga); la espera de 20 y 10 ticks del parry; y los 12 ticks fijos de la picada.
