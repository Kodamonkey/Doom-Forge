# Núcleo: movimiento armado y secuencias de ataque

Diseño del 2026-12-25. No se tocó el repositorio ni se corrió el juego.

> **Manda `nucleo.md`.** Este anexo guarda el razonamiento y el detalle por arma. Donde difiera (números de golpe, orden de Mayús, tercer golpe con S, orden de construcción, entregas), vale el núcleo. La Arena está en `nucleo-arena.md`.

**Certeza.** "Hoy" está **leído** en el código. "Nuevo" es **propuesta, sin comprobar**. Los totales en ticks y las alturas salen de un cálculo aparte con la gravedad de Minecraft (0,08 por tick y roce 0,98: *coincide con el sources.jar*), no de una partida.

**Palabras.** 20 ticks = 1 segundo. *Contacto*: primer tick que hace daño. *Aviso*: ticks antes del contacto. *Activo*: ticks en que el arma hiere; cada enemigo recibe el golpe una vez, salvo donde diga "dos cortes". *Enlace*: tick en que sale el golpe siguiente si pulsas a compás. *×1* = el daño del arma.

**Quién manda en qué.** Cortes, compás, parry y críticos: `nucleo-tiempos.md`. Capas y poses: `nucleo-cuerpo.md`. Quiebre y Martilleo: `anexos/duelo-y-habilidades.md`. Golpe callado: `anexos/sigilo.md`. Aquí se decide **qué golpe sale de cada movimiento**. Los cambios a esos documentos están en la sección 11.

---

## 1. Decisiones

1. **Un botón de ataque. El golpe lo elige tu cuerpo:** corriendo, en dash, por el suelo, rodando, en el aire, en la pared o tras un choque.
2. **Ninguna tecla nueva.** Clic, clic derecho, Ctrl, Espacio y Mayús.
3. **Las cadenas de hoy no cambian** en contacto, duración ni daño.
4. **Cuatro familias, y una quinta al final:** espada, mandoble, dagas, hacha y lanza. Las manos vacías no son familia.
5. **El dash cruza el filo. El rodar pasa por debajo o te saca de un golpe tuyo.** Solo el dash protege.
6. **Lo que hace ganar es el sitio y la postura, no más daño.** Varias secuencias hacen menos daño que aporrear a un muñeco quieto (sección 8). Aporrear solo rinde así cuando nadie contesta.

---

## 2. Hoy y qué cambia

| Pieza | Hoy | Nuevo |
|---|---|---|
| Cadena de suelo | 3 golpes, 3 perfiles de arma | Igual; hacha y lanza tienen la suya |
| Avance al golpear | Ninguno | 0,3 a 1,0 bloques, solo si caminas hacia delante |
| Golpe mantenido | Es el crítico, con el Calor lleno | Sin Calor, **golpe cargado** |
| Clic durante el dash | Se guarda y sale el golpe 1 | **Golpe de dash** |
| Clic en el aire | La misma cadena de suelo | **Cadena de aire**, que te sostiene |
| Picada | 50° hacia abajo, 2 bloques libres; ×1,5 a ×2,5; radio 2,5 | Igual, con un rasgo por familia |
| Levantar, deslizarse, rodar, pared | No existen | Entran, cada uno con su golpe |
| Tras un parry | Calor lleno; sale el golpe 1 | Rival abierto: crítico directo. Si su cadena sigue: **respuesta** |
| Hacha | Ataque normal de Minecraft; solo la de vesperita es del mod | Familia propia; sigue talando |
| Tridente y maza | Ataque normal de Minecraft | Igual |
| Ticks activos | 1 siempre | 1 en el suelo; 2 a 4 si el cuerpo viaja |

---

## 3. Qué golpe sale

Regla pura de `core`. Se mira de arriba abajo y sale la **primera** fila que se cumple.

| # | Situación | Clic | Mantener clic |
|---|---|---|---|
| 1 | Rival con postura rota, a 3,5 bloques | Crítico directo | **Quiebre** |
| 2 | Enemigo que no te descubrió, a 3 bloques | **Golpe callado** | Igual |
| 3 | En el suelo, rival abierto (parry, picada, paso justo) | **Crítico directo** | Igual |
| 4 | 12 ticks tras un parry que no lo abrió | **Respuesta** | Respuesta y, al terminar, crítico |
| 5 | Corriendo por la pared | **Golpe de pared** | Igual |
| 6 | 8 ticks tras saltar de la pared | **Salto al cuello** | Igual |
| 7 | En el aire, mirando 50° o más abajo, 2 bloques libres | **Picada** | Igual |
| 8 | En el aire | **Cadena de aire**; tras su último golpe, **azote** | **Azote** directo |
| 9 | Deslizándote | **Tajo bajo** | Igual |
| 10 | Rodando, o 4 ticks después | **Golpe de rodar** | Igual |
| 11 | En dash, o 4 ticks después | **Golpe de dash** | Igual |
| 12 | Espacio en los 3 primeros ticks de un golpe de suelo | **Levantar**, en lugar de ese golpe | Mantener Espacio: subes con él |
| 13 | En el suelo | **Cadena** | Crítico con el Calor lleno; si no, **golpe cargado** |

- **Espacio nunca espera.** Primero Espacio y luego clic es salto y golpe de aire. Primero clic y luego Espacio es levantar. El orden decide y ningún salto se retrasa. Levantar sustituye también a un crítico directo recién pulsado, y no gasta su estamina.
- **El tercer golpe también se dirige.** Hacia delante avanza, como en la tabla. Con S pulsada retrocede 1,5 bloques, abre el arco 60° más y hace un 20 % menos. Mismos ticks.
- **Un golpe de movimiento ocupa su lugar en la cadena.** Si era el tercero, suma ×0,30. Así *golpe, golpe, dash, golpe* termina fuerte.
- **Mayús,** en este orden:
  1. en el aire: rodar al caer (soltarse o picar, si cuelgas o planeas);
  2. con dirección, durante un golpe tuyo, con la guardia alta o hasta 10 ticks después: **rodar**;
  3. corriendo: **deslizarse**;
  4. con dirección y un aviso dirigido a ti: **rodar**;
  5. si no: agacharse, como hoy.

---

## 4. Dash y rodar

| | **Dash** | **Rodar** |
|---|---|---|
| Para qué | **Entrar y atravesar** | **Pasar por debajo y salir de tu propio golpe** |
| Tecla | Ctrl, como hoy | Mayús con dirección, peleando; Mayús al caer |
| Ticks | 6 de empuje | 6 |
| Distancia | 4,8 bloques de empuje | 2,7 bloques |
| Invulnerable | Ticks 0 a 8, como hoy; golpear lo termina | **Nunca** |
| Alto del cuerpo | 1,8 | **0,6** en los ticks 1 a 4 |
| Costo | 1,5 de estamina (D-076) | El de `nucleo.md`, sección 7; al caer, gratis |
| Espera en el suelo | 15 ticks | 10 ticks |
| En el aire | Una carga | No |
| Golpe | Desde el tick 4 (2 tras un paso justo) | Desde el tick 3 |
| Guardia | Desde el tick 4 | Desde el tick 2 |
| Mal uso | Tarde te hieren; pronto gastas 1,5 | Contra un golpe bajo o normal te dan de lleno |
| Premio | Paso justo | Rodar justo, al caer |

**Deslizarse:** corriendo y Mayús. 14 ticks, 4,4 bloques, de 0,42 a 0,22 por tick. Cuerpo de 0,6 en los ticks 1 a 13. Cuesta 1,5. Se corta con salto, dash o golpe desde el tick 3.

**Requisito.** Hoy `BlowShape` toca todo desde los pies del atacante (*leído*). Sin un límite **inferior** en los golpes altos, rodar y deslizarse no esquivan nada. Los golpes altos llevan ese límite a 1,2 bloques. Es lo primero que se construye.

---

## 5. Las familias

| Familia | En una línea | Rasgo único | Armas |
|---|---|---|---|
| **Espada** | Habla con todo: cualquier movimiento sigue en cualquier otro | Conserva su lugar en la cadena 20 ticks tras un hechizo; las demás, 10 | Espadas de Minecraft, vesperita, Juramento, Última Hoja |
| **Mandoble** | Cada golpe es una puerta que se cierra | A los secundarios les hace 75 % y no 50 % | Mandoble de vesperita, Rompeyunques |
| **Dagas** | Nunca de frente | +25 % de daño por la espalda (más de 110°) | Dagas de vesperita, Aguja velada |
| **Hacha** | No esquiva la guardia: la abre | Sus golpes no rebotan en una guardia | Hacha de vesperita y hachas de Minecraft |
| **Lanza** | El metro que el otro no tiene | +20 % de daño en el último bloque de alcance; −30 % a menos de 1,5 | Una, nueva |

**Hacha: sí.** Ya está en el mod y en cada partida, y falta un arma contra escudos. Entra por la etiqueta `minecraft:axes`. Si apuntas a un bloque que se tala con hacha y no hay enemigo a 4 bloques, tala como hoy. Una de hierro (9) da 10,6 de daño por segundo; una espada de hierro (6), 11,1.

**Lanza: sí, la última.** Es la única que cambia la distancia, y la historia ya tiene una. Entra en el capítulo IV con un solo modelo. Es también lo primero que se recorta. El tridente **no** es lanza: lanzarlo ya usa el clic derecho, que en el mod es la guardia.

**Manos vacías: no.** Hacen 1 de daño y pedirían once golpes más. Conservan dash, rodar, pared y hechizos.

**Maza: no.** Su daño por caída ya es una regla de Minecraft y pisaría la picada.

### Armas de guardián: cambia un golpe, no la familia

| Arma | Base | Hoy | Nuevo |
|---|---|---|---|
| **Juramento** | Espada 7,5 | Parry cura 2 y aturde 10 más | Su **respuesta** alcanza 4,0 y quita 30 de postura, no 22 |
| **Aguja velada** | Dagas 5,5 | +3 de esencia por golpe | Por la espalda, +5 |
| **Rompeyunques** | Mandoble 10 | Onda en crítico y picada: 5 bloques, 50 % | También en el golpe cargado completo |
| **Última Hoja** | Espada 8,5 | Corte arcano en el tercer golpe | También en el azote, hacia abajo |

---

## 6. Tablas de tiempos

**Cómo leerlas.** *Avance* en bloques; se detiene a 0,9 del objetivo. *Daño* entre paréntesis: arma de vesperita, antes de armadura (espada 6,5, mandoble 9, dagas 4,5, hacha 9; lanza 6, propuesta). *Postura*: contra guardia alta. Descubierto, los golpes de movimiento quitan la mitad y la cadena 0, como hoy; 4 a compás.

**Cortes, iguales para todos:** guardia, parry, dash y hechizo, en cualquier tick; salto, siempre; rodar, **desde el contacto**. El golpe siguiente sale en el enlace o al terminar.

### 6.1 Cadena de suelo

| Familia | Golpe 1 | Golpe 2 | Golpe 3 | Enlaces | Total: seguido / a compás |
|---|---|---|---|---|---|
| Espada (hoy) | 3 / 1 / 4 · ×0,75 | 3 / 1 / 4 · ×0,75 | 5 / 1 / 6 · ×1,10 | 7 · 7 · 10 | 28 / 24 |
| Mandoble (hoy) | 5 / 1 / 6 · ×0,86 | 5 / 1 / 6 · ×0,86 | 8 / 1 / 9 · ×1,27 | 10 · 10 · 16 | 42 / 36 |
| Dagas (hoy) | 2 / 1 / 2 · ×0,68 | 2 / 1 / 2 · ×0,68 | 3 / 1 / 4 · ×0,99 | 4 · 4 · 7 | 18 / 15 |
| Hacha (nueva) | 5 / 1 / 7 · ×0,70 | **Gancho** 5 / 1 / 7 · ×0,70 | 8 / 1 / 11 · ×1,30 | 11 · 11 · 18 | 46 / 40 |
| Lanza (nueva) | 4 / 1 / 5 · ×0,85 | 3 / 1 / 5 · ×0,75 | **Barrido** 5 / 1 / 8 · ×1,15 | 9 · 8 · 12 | 33 / 29 |

| Familia | Avance | Alcance · arco | Postura | Estamina | Daño por segundo: seguido / a compás |
|---|---|---|---|---|---|
| Espada | 0,5 · 0,5 · 0,8 | 3,0 · 100° | 8 · 8 · 12 | 0 | 12,1 / 14,1 |
| Mandoble | 0,8 · 0,8 · 1,0 | 4,0 · 140° | 10 · 10 · 15 | 0 | 12,8 / 15,0 |
| Dagas | 0,4 · 0,4 · 0,8 | 2,25 · 70° | 4 · 4 · 6 | 0 | 11,8 / 14,1 |
| Hacha | 0,6 · 0,3 · 0,8 | 3,0 · 70° | 18 · 18 · 28 | 0 | 10,6 / 12,2 |
| Lanza | 0,4 · 0,4 · 0,3 | 4,25 · 30°, 30°, 200° | 8 · 8 · 12 | 0 | 10,0 / 11,4 |

- A compás, la postura es ×1,5 (`nucleo-tiempos.md`).
- **Gancho:** acerca 1 bloque a los comunes. A un rival cubierto le deja la guardia pegada: no puede bajarla ni desviar durante 24 ticks.

### 6.2 Golpe cargado

Mantener sin Calor. Desde el aviso completo aguanta hasta 10 ticks más, andando al 60 %; al soltar, contacto en 2 ticks. Cuesta 1,5.

| Familia | Aviso / activo / recuperación | Avance | Alcance · arco | Daño | Postura | Al acertar |
|---|---|---|---|---|---|---|
| Espada | 10 / 2 / 8 = **20** | 1,5 | 3,5 · 40° | ×1,30 (8,5) | 24 | Estocada; atraviesa a dos |
| Mandoble | 14 / 3 / 11 = **28** | 1,0 | 4,0 · 180° | ×1,90 (17,1) | 40 | Derriba a los comunes |
| Dagas | 7 / 3 / 5 = **15** | 2,5 | 2,25 · 90° | ×1,20 (5,4) | 14 | Cruzas y quedas detrás |
| Hacha | 16 / 2 / 12 = **30** | 0,8 | 3,0 · 60° | ×1,90 (17,1) | 60 | Inutiliza un escudo 100 ticks |
| Lanza | 10 / 3 / 8 = **21** | 1,0 | 5,0 · línea de 1 | ×1,35 (8,1) | 24 | Clava 15 ticks a un común |

### 6.3 Golpe de dash

Sale en el tick 4 del dash. El avance sustituye el empuje que quedaba. Lo paga el dash.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura | Al acertar |
|---|---|---|---|---|---|---|---|
| Espada | 3 / 3 / 5 = **11** | 9 | 3,0 | 3 · 120° | ×0,95 (6,2) | 12 | Cruzas a su lado y quedas 1 bloque más allá |
| Mandoble | 6 / 3 / 8 = **17** | 14 | 2,5 | 4 · 140° | ×1,25 (11,2) | 24 | Empuje 1,2: abre un pasillo |
| Dagas | 2 / 3 / 4 = **9** | 7 | 3,0 | 2,25 · 160° | ×1,10 (5,0) | 10 | Dos cortes; quedas en su costado |
| Hacha | 4 / 2 / 9 = **15** | 12 | 2,0 | 3 · 70° | ×1,15 (10,3) | 30 | Contra guardia no rebota |
| Lanza | 3 / 4 / 7 = **14** | 11 | 4,0 | 4,25 · línea 1 | ×1,00 (6,0) | 16 | Arrastra 2 bloques al primer ligero |

### 6.4 Tajo bajo (deslizándote)

Sale desde el tick 3. Sigues deslizándote: el avance es el del deslizamiento. *Derriba*: 20 ticks en el suelo a los comunes; a un rival le quita la postura de la tabla.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura | Al acertar |
|---|---|---|---|---|---|---|---|
| Espada | 2 / 3 / 5 = **10** | 8 | — | 3 · 180° | ×0,75 (4,9) | 12 | Derriba |
| Mandoble | 4 / 3 / 8 = **15** | 12 | — | 4 · 220° | ×1,00 (9,0) | 22 | Derriba a todos los del arco |
| Dagas | 2 / 3 / 3 = **8** | 7 | — | 2,25 · 160° | ×0,90 (4,0) | 8 | Dos cortes; frena un 30 % durante 40 ticks |
| Hacha | 3 / 2 / 8 = **13** | 11 | — | 3 · 90° | ×0,90 (8,1) | 24 | Derriba y lo arrastra 1,5 bloques contigo |
| Lanza | 3 / 2 / 7 = **12** | 10 | — | 4,25 · 40° | ×0,85 (5,1) | 16 | Derriba de lejos |

### 6.5 Golpe de rodar

Sale en el tick 3: el aviso ocurre mientras terminas de girar.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura | Al acertar |
|---|---|---|---|---|---|---|---|
| Espada | 3 / 2 / 5 = **10** | 8 | 1,0 | 3 · 60° | ×0,85 (5,5) | 10 | Punta desde la rodilla |
| Mandoble | 5 / 3 / 9 = **17** | 14 | 0,8 | 4 · 200° | ×1,15 (10,3) | 24 | Barrido al levantarte |
| Dagas | 2 / 3 / 3 = **8** | 7 | 1,2 | 2,25 · 120° | ×1,00 (4,5) | 10 | Dos cortes |
| Hacha | 4 / 2 / 8 = **14** | 11 | 0,8 | 3 · 90° | ×1,00 (9,0) | 26 | De abajo arriba |
| Lanza | 3 / 2 / 6 = **11** | 9 | 0,8 | 4,25 · 30° | ×0,90 (5,4) | 14 | Punta |

### 6.6 Levantar

Cuesta 1. La última columna es la velocidad que recibe el enemigo y su altura máxima.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura | Al acertar |
|---|---|---|---|---|---|---|---|
| Espada | 4 / 2 / 7 = **13** | 11 | 0,5 | 3 · 70° | ×0,80 (5,2) | 14 | 0,62 → 2,5 bloques |
| Mandoble | 7 / 3 / 9 = **19** | 16 | 0,5 | 4 · 90° | ×1,10 (9,9) | 26 | 0,72 → 3,3 bloques, a todos los del arco |
| Dagas | 3 / 2 / 5 = **10** | 8 | 0,8 | 2,25 · 60° | ×0,75 (3,4) | 8 | 0,55 → 2,0 bloques |
| Hacha | 6 / 2 / 9 = **17** | 14 | 0,5 | 3 · 60° | ×1,05 (9,5) | 32 | 0,66 → 2,8 bloques |
| Lanza | 5 / 2 / 7 = **14** | 11 | 0,4 | 4,25 · 40° | ×0,80 (4,8) | 14 | 0,50 → 1,7 bloques; con Espacio, pértiga |

- **Sube** cualquier común de hasta 40 de vida. Rivales y jefes no suben: pierden postura.
- Con Espacio mantenido saltas 2 ticks después del contacto, a 0,60 (dagas 0,55; hacha 0,62; mandoble 0,66).
- **Una vez por enemigo cada 60 ticks.** Impide tenerlo flotando sin fin.
- El empujón de Minecraft no sirve: limita la subida a 0,4 y hoy los enemigos con turno no se mueven. El servidor pone la velocidad a propósito.

### 6.7 Cadena de aire y azote

Cada acierto **sostiene**: tú y el enemigo recibís una subida pequeña. Fallar no sostiene. El azote lanza hacia abajo y cierra. Una cadena por vuelo. Sin costo.

| Familia | Golpes de aire | Enlace | Daño de cada uno | Sostén, por acierto | Azote | Daño | Postura: aire / azote |
|---|---|---|---|---|---|---|---|
| Espada | 2: 3 / 1 / 3 y 3 / 1 / 4 | 6 · 7 | ×0,65 (4,2) | 0,20 · 0,18 | 4 / 2 / 6 = 12 | ×1,20 (7,8) | 8 / 20 |
| Mandoble | 1: 5 / 1 / 6 | 11 | ×0,95 (8,6) | 0,24 | 6 / 2 / 9 = 17 | ×1,50 (13,5) | 14 / 32 |
| Dagas | 3: 2 / 1 / 2 | 4 | ×0,50 (2,3) | 0,20 · 0,16 · 0,14 | 3 / 2 / 5 = 10 | ×1,00 (4,5) | 5 / 12 |
| Hacha | 1: 4 / 1 / 6 | 10 | ×0,85 (7,7) | 0,22 | 5 / 2 / 9 = 16 | ×1,45 (13,1) | 18 / 40 |
| Lanza | 1: 4 / 1 / 5 | 9 | ×0,80 (4,8) | 0,20 | 4 / 2 / 7 = 13 | ×1,15 (6,9) | 10 / 18 |

Alcance y arco, los de la cadena de suelo, con 1 bloque más de alcance vertical. El cálculo con espada: el enemigo sube a 2,75 bloques, tú a 2,22, y el azote llega cuando los dos están a menos de 1,2 del suelo. **Sin comprobar en el juego.**

### 6.8 Picada

Condición, velocidad (1,6 por tick), daño (×1,5 más 0,08 por bloque, tope ×2,5) y aturdimiento (20), como hoy. El aterrizaje dura 12 y se corta según `nucleo-tiempos.md`: guardia, dash y rodar en 3, golpe en 5.

| Familia | Radio | Postura | Rasgo |
|---|---|---|---|
| Espada | 2,5 (hoy) | 20; cubierto 40 | Ninguno: es la de hoy |
| Mandoble | 3,0 | 25 / 50 | Empuja 1,0, hoy 0,6 |
| Dagas | 1,5 | 12 / 24 | **Rebote:** al acertar subes a 0,55, 2,0 bloques, y puedes seguir en el aire |
| Hacha | 1,5 | 35 / 60 | Parte la guardia de los comunes |
| Lanza | 1,0 | 20 / 40 | Clavas la punta: Espacio en 6 ticks te lanza 2,0 bloques |

### 6.9 Golpe de pared

Capítulo II. No corta la carrera ni avanza por su cuenta. **Uno por pared.** Sin costo propio. El siguiente sale al terminar.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura |
|---|---|---|---|---|---|---|
| Espada | 3 / 2 / 4 = **9** | — | — | 3 · 140° | ×0,80 (5,2) | 10 |
| Mandoble | 5 / 3 / 6 = **14** | — | — | 4 · 160° | ×1,10 (9,9) | 20 |
| Dagas | 2 / 2 / 2 = **6** | — | — | 2,25 · 140° | ×0,80 (3,6) | 8 |
| Hacha | 4 / 2 / 6 = **12** | — | — | 3 · 90° | ×0,95 (8,5) | 24 |
| Lanza | 3 / 2 / 5 = **10** | — | — | 4,25 · 60° | ×0,80 (4,8) | 12 |

### 6.10 Salto al cuello (desde la pared)

Clic en los 8 ticks tras el salto de pared (1 de estamina, como hoy). El avance incluye el salto. Va hacia el enemigo de la mira si está a 7 bloques y a 30° o menos.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura |
|---|---|---|---|---|---|---|
| Espada | 4 / 3 / 6 = **13** | 11 | 5,0 | 3 · 90° | ×1,25 (8,1) | 20 |
| Mandoble | 6 / 3 / 10 = **19** | 16 | 4,0 | 4 · 120° | ×1,60 (14,4) | 36 |
| Dagas | 3 / 3 / 4 = **10** | 8 | 5,5 | 2,25 · 110° | ×1,30 (5,9) | 14 |
| Hacha | 5 / 2 / 10 = **17** | 14 | 4,5 | 3 · 60° | ×1,50 (13,5) | 44 |
| Lanza | 4 / 4 / 7 = **15** | 12 | 6,0 | 4,25 · línea 1 | ×1,30 (7,8) | 24 |

### 6.11 Respuesta (tras un choque)

Tras un parry **que no abre al rival**: un Martilleo, un grupo o un jefe. En un Martilleo hay 12 ticks o más entre impactos: la respuesta de todas las familias hace contacto antes, y la guardia la corta en cualquier tick.

| Familia | Aviso / activo / recuperación | Enlace | Avance | Alcance · arco | Daño | Postura | Al acertar |
|---|---|---|---|---|---|---|---|
| Espada | 2 / 2 / 5 = **9** | 7 | 1,0 | 3 · 90° | ×1,10 (7,2) | 22 | Vuelta de filo |
| Mandoble | 4 / 2 / 8 = **14** | 11 | 0,8 | 4 · 140° | ×1,45 (13,0) | 36 | Gira con el choque: alcanza a los de los lados |
| Dagas | 2 / 3 / 3 = **8** | 7 | 1,5 | 2,25 · 120° | ×1,30 (5,9) | 16 | Dos cortes; giras 90° hasta su costado |
| Hacha | 3 / 2 / 7 = **12** | 10 | 0,6 | 3 · 70° | ×1,10 (9,9) | 45 | Engancha su arma: 40 ticks sin guardia |
| Lanza | 2 / 2 / 6 = **10** | 8 | 0,8 | 4,25 · 30° | ×1,15 (6,9) | 24 | Aparta y clava: lo empuja 1,5 bloques |

### 6.12 Crítico, Quiebre y golpe callado

| Familia | Crítico: contacto / duración / enlace | Daño | Quiebre | Golpe callado |
|---|---|---|---|---|
| Espada (hoy) | 6 / 16 / 14 | ×2,0 | Estocada al pecho y tirón | Mano a la boca, punta bajo el hombro |
| Mandoble (hoy) | 9 / 24 / 21 | ×2,3 | Lo arrodillas con el pomo y cae el filo | Pomo en la nuca |
| Dagas (hoy) | 4 / 10 / 8 | ×1,8 | Dos cortes y salida por detrás | Cruce de hojas |
| Hacha | 8 / 20 / 17 | ×2,2 | Gancho a la rodilla y hachazo | Mango al cuello |
| Lanza | 6 / 17 / 14 | ×2,0 | Lo clavas y saltas sobre el asta | Punta desde 3 bloques |

- Crítico: 4 de estamina; postura 60 cubierto y 30 descubierto, como hoy. Hacha, 75 y 40.
- **Quiebre:** 28 ticks, contacto en 12, igual para todas. Quita 25 % de la vida a un rival, 12 % a un guardián y 8 % a un gran jefe. La familia cambia el gesto, nunca el número.
- **Golpe callado:** 9 ticks, contacto en 4, igual para todas. Los comunes mueren; los recios pierden 35 %.

---

## 7. Ir hacia el objetivo

- **Solo avanzas si empujas hacia delante.** Sin W los pies se quedan. Con S retrocedes en el tercero.
- El avance busca al enemigo más cercano a la mira, a 30° o menos y dentro de *alcance + avance*. Corrige la dirección hasta 15°. **La cámara nunca se mueve sola.**
- Se detiene a 0,9 bloques, ante un muro o al borde de una caída de más de 3 bloques. El dash y el salto al cuello sí pasan bordes.
- Lo aplica el cliente al instante con `DashRun`, como el dash de hoy. El servidor comprueba golpe activo, dirección y distancia, con 0,25 de margen.
- `GroundMotion.respond` frena en un tick lo que va lento (*leído*): los avances, rodar y deslizarse necesitan la misma excepción que el dash.

---

## 8. Doce secuencias

**Notación.** `C` clic · `C+` mantener clic · `G` clic derecho · `Ctrl` dash · `E` Espacio · `M` Mayús · letra = hechizo. El número es el tick de la pulsación. Contacto entre corchetes. Daño antes de armadura; "aporrear" es la cadena de esa arma, seguida y sin que nadie conteste, durante los mismos ticks.

| # | Secuencia · arma · desde | Teclas y ticks | Total | Daño / aporrear | Gasta |
|---|---|---|---|---|---|
| 1 | **Entrada en racha** · espada · I | Ctrl 0 · C 2 [7] · C 12 [16] · C 19 [25] · C+ 27 [36] | 46 | 31,2 / 27,8 | 7 est. |
| 2 | **Columpio** · espada · I | corriendo: M 0 · C 2 [5] · C 10 + E mantenida [15] · C 17 [21] · C 23 [27] · C 30 [35] | 43 | 26,3 / 26,0 | 2,5 est. |
| 3 | **Dos martillos** · espada · II | G 0 · C 1 [3] · G 12 · C 13 [15] · G 24 · C 25 [31] | 41 | 27,3 / 24,7 | 4 est., recupera 3 |
| 4 | **Por la espalda** · dagas · I | G alta, llega un barrido alto: M + dirección 0 · C 2 [5] · C 9 [12] · C 13 [17] · C+ 18 [25] | 31 | 25,1 / 18,2 | 5,5 est. |
| 5 | **Del muro al cuello** · espada · II | en la pared: C 0 [3] · E 10 · C 11 [15] · C 21 [27] | 34 | 20,5 / 20,5 | 1 est. |
| 6 | **Trueno en la hoja** · espada · I | V mantenida 0 · Ctrl 17 · C 20, soltar V 22 [24] · C 28 [33] · C 36 [42] | 49 | 30,2 / 29,6 | 3 est., 35 es. |
| 7 | **Quiebre blanco** · cualquiera · I | G 0 · Y 1, soltar 21 [24] · C+ 24 [36] | 52 | 55,0 / 31,4 | 55 es. netas |
| 8 | **Rompecerco** · mandoble · I | E 0 · E 6 · C mirando abajo 13 [15] · C 19 + E [27] · N 28 | 30 | 27,2 **a cada uno del arco** / 19,2 | 3 est., 30 es. |
| 9 | **Rebote** · dagas · I | E 0 · E 6 · C mirando abajo 13 [15] · C 16 [18] · C 19 [22] · C 23 [26] · C 27 [31] | 38 | 18,9 / 22,3 | 2 est. |
| 10 | **Abrelatas** · hacha · II | contra guardia: Ctrl 0 · C 2 [8] · C 15 [21] · C+ 26 [43] · C+ 43 [55] | 71 | 25,0 / 0 mientras se cubre | 4,5 est. |
| 11 | **Pértiga** · lanza · IV | C 0 + E [5] · C 8 [13] · caes detrás 21 · C 21 [25] · C 29 [33] · C 37 [43] | 52 | 26,1 / 26,0 | 1 est. |
| 12 | **Contra el mago** · espada · I | B 0 (devuelve el proyectil) · Ctrl 8 · E 14 · C 17 [21] · C+ 23 [28] · V 28 | 30 | 23,0 / 18,1 | 3 est., 40 es. |

### Por qué cada una vale más que aporrear

1. Cruza el primer golpe del rival con la protección del dash. Tres aciertos llenan el Calor justo a tiempo para el crítico.
2. Pasa por debajo, derriba, levanta y pelea 18 ticks en el aire, fuera del alcance de los demás. Mismo daño; un enemigo menos pegándote.
3. Quita **117 de postura** en 31 ticks: 15 + 11 + 15 + 11 + 35 + 30. Rompe a un Caballero nuevo (100) y abre el Quiebre. Quien aporrea recibe los tres golpes.
4. Rodar solo sirve porque el golpe es alto. Sales detrás y las dagas cobran su 25 %.
5. Iguala el daño sin pisar el suelo durante 15 ticks. Se entra por donde nadie mira.
6. La carga crece mientras te acercas, y el rayo entra con el filo: 37 de postura en un contacto. No puede esquivarlo.
7. El parry da los 30 ticks que la Convergencia necesita: se suelta en el 21 y llega en el 24. Rompe cualquier postura de 100. Ejemplo con un rival de 100 de vida: 30 más 25.
8. Es para cinco enemigos, no para uno. La picada los aturde a todos, suben los del arco y salen despedidos. La Repulsión **al final**: al principio los sacaría del radio.
9. **Hace menos daño, a propósito.** A cambio, unos 25 ticks lejos de todo golpe bajo.
10. Contra guardia alta: 30 + 27 + 60 = **117 de postura** en 43 ticks. La cadena de hacha tarda 64 seguida y 45 a compás, con el rival ya a tu alcance y libre para desviar. Acaba en Quiebre: 25 % de un rival de 100 de vida.
11. Pasa sobre un escudo o una línea de lanzas y golpea desde el lado malo.
12. Devuelve el primer hechizo (el cálculo le supone 6 de daño), cruza más de 8 bloques y el azote corta el segundo antes de que salga.

**Capítulo.** I: todo menos pared y cadenas firmes. II: 3, 5 y 10. III: el Tajo pendiente se cuelga con el tercer golpe y se suelta cruzándolo con un golpe de dash. IV: la Cadena de brasa acerca al enemigo y cuenta como golpe de dash. V: con *Al blanco* no cambian tiempos ni daños.

---

## 9. Contra el aporreo

Aporrear no recibe castigo directo: es como empieza todo el mundo. Rinde lo de hoy y ahí se queda.

| Freno | Regla |
|---|---|
| **Compás** | Solo cuenta la primera pulsación de cada golpe. Quien pulsa sin parar sale siempre al ritmo lento |
| **Guardia** | La cadena suelta rebota y quita poca postura |
| **Cuerpo descubierto** | La cadena sin compás quita 0 de postura; un golpe de movimiento, la mitad de su tabla |
| **Repetir** | El mismo golpe de movimiento dos veces seguidas: mitad de postura y nada de Calor. El daño no baja |
| **Escarmiento** (desde el II) | La misma jugada tres veces seguidas recibe respuesta |
| **Estamina** | Dash, golpe, dash, golpe cuesta 3 de 15. Diez dashes la vacían (D-076) |

**Lo que no hay:** golpes que fallen al azar, daño reducido por cansancio ni secuencias escritas que haya que memorizar. Las doce salen de la tabla de la sección 3.

---

## 10. Cómo se construye

**Red.** El cliente decide el golpe con la regla de la sección 3, lo muestra y envía número de pulsación, golpe, dirección y objetivo sugerido. El servidor repite la regla con **su** estado y 2 ticks de margen, y calcula el daño. Si no coincide, manda la fila del servidor y el cliente corrige el gesto; nunca devuelve una posición (D-030).

**Núcleo puro**

| Pieza | Qué es | Tamaño |
|---|---|---|
| `MoveTable` | Las tablas de la sección 6 como datos, por familia | M |
| `MoveChooser` | Sección 3: situación → golpe | M |
| `HitSpec` | Gana ticks activos, enlace, avance y postura | S |
| `ActiveWindow` | A quién se hirió ya durante los ticks activos | S |
| `Lunge` | Dirección, tope y parada | S |
| `AirString` | Sostén, un uso por vuelo, 60 ticks por enemigo | S |
| `WeaponKind` | Añade `AXE` y `SPEAR` **al final** de la lista | S |

- **Sin clase nueva en `BlowKind`:** obligaría a tocar cada enemigo. El golpe lleva su postura y su origen como datos extra.
- **Animación.** Necesita antes las capas de `nucleo-cuerpo.md`. Son 11 gestos por familia: 33 para las tres de hoy y 22 para hacha y lanza. Los de primera persona se cuentan aparte. Cada gesto se estira a su contacto, como hoy.
- **Primera persona:** la cámara nunca gira al rodar. El azote y el tajo bajo se leen por la trayectoria del arma y la altura de los ojos.
- **Configuración:** claves nuevas; las de hoy no cambian de nombre ni de valor.

**Orden**

1. Límite inferior en los golpes altos, y capas de animación.
2. `MoveChooser` y `MoveTable` con los números de hoy: la partida completa da lo mismo que antes.
3. Espada entera: dash, rodar, deslizarse, levantar, aire. **Aquí el dueño juega y decide si se sigue.**
4. Respuesta y golpe cargado.
5. Mandoble y dagas.
6. Hacha. Pared y salto al cuello, con el capítulo II.
7. Lanza, con el IV.

**Si hay que recortar:** lanza, golpe cargado, golpe de pared, tercer golpe con S. **No se tocan:** golpe de dash, rodar, levantar con su cadena de aire, y respuesta.

**Lo que mide el robot**

| Prueba | Pasa si |
|---|---|
| Cada fila de la sección 3 | Sale la primera que se cumple, en cliente y servidor |
| Cada tabla | Contacto, duración y enlace exactos |
| Las doce secuencias | Total de la sección 8, ±1 tick |
| Columpio | Los tres golpes de aire conectan; el enemigo no pasa de 3 bloques |
| Rodar bajo un golpe alto y uno normal | 0 de daño; daño entero |
| Avance | Nunca a menos de 0,9 ni por un borde de más de 3 bloques |
| Hacha | Tala un tronco sin enemigos; golpea con uno a 4 bloques |
| Retraso de 2 y 4 ticks | Mismo golpe elegido en 48 de 50 |
| `Duel` y `VhalDuel` | Duelo de 10 a 60 s; quien solo golpea gana 10 % o menos |

**Riesgos**

| Riesgo | Salida |
|---|---|
| Mayús hace rodar cuando querías agacharte | Solo rueda con dirección y peleando. Si falla, los 10 ticks bajan a 4 |
| Sale "levantar" al querer golpear y saltar | La ventana baja de 3 ticks a 2 |
| La postura de los golpes de movimiento rompe rápido a los rivales de hoy | Simulador antes de activarla; se baja solo la fracción de "descubierto", de la mitad a un cuarto |
| El hacha cambia cómo se juega Minecraft | Interruptor propio en la configuración |
| Son muchas animaciones | La espada se juzga sola antes de hacer las demás |

**Lo que solo juzga el dueño:** si los golpes de aire se sienten sostenidos o flotantes; si rodar y dash se distinguen en las manos; si levantar sale cuando se quiere; qué arma dan ganas de usar.

---

## 11. Lo que esto cambia en los otros documentos

| Documento | Decía | Queda |
|---|---|---|
| `anexos/duelo-y-habilidades.md` 2.5 | Cuatro *entradas* con el mismo daño y tiempo | Las sustituyen las tablas 6.3 a 6.11. Conservan su idea: paso contra guardias, suelo contra grupos, aire contra magos, acero contra espadas |
| `anexos/duelo-y-habilidades.md` 3.1 | Mayús: corriendo, deslizarse; al caer, rodar | Se añade rodar en el suelo, solo peleando |
| `nucleo-tiempos.md` 2 | Rodar: 6 ticks | Igual; se añaden costo en el suelo (`nucleo.md`, sección 7) y espera de 10 |
| `nucleo-tiempos.md` 5.1 | Todo parry abre al rival | Todo parry, **salvo** en mitad de un Martilleo: ahí sale la respuesta |
| `nucleo-tiempos.md` 2 | Golpe con la Descarga en la mano: la carga se conserva | Igual, y si **sueltas** el hechizo durante el aviso, el rayo entra con el filo |
| `nucleo-cuerpo.md` 4.1 | Rodar ocupa el cuerpo hasta el tick 7 | Hasta el tick 3 si hay golpe pendiente |

---

## Bucles por arma

**200 ticks contra un poste, estamina de 15, sin crítico.** Cuánto más daño que la cadena a compás:

| | Espada | Mandoble | Dagas | Hacha | Lanza |
|---|---|---|---|---|---|
| El mejor gesto suelto, repetido con la cadena | +11 % | +19 % | +7 % | +18 % | +18 % |
| Mezcla perfecta de todo, al tick | +21 % | +34 % | +7 % | +32 % | +25 % |
| La misma mezcla, pulsada 2 ticks tarde | +12 % | +25 % | +2 % | +24 % | +17 % |
| Mezcla perfecta con crítico, contra compás con crítico | +13 % | +19 % | +0 % | +19 % | +15 % |

Repetir un gesto nunca pasa del 20 %. La mezcla perfecta sí, y es a propósito: pide alternar tres gestos o más sin fallar un tick y se come la barra de estamina. Si en el juego sale fácil, se alarga la recarga del golpe adelantado de la picada, que es lo que más pesa.
