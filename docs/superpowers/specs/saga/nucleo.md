# El núcleo: cómo se mueve y pelea DoomForge

Documento obligatorio de la saga: manda sobre todos los demás. Detalle en los cuatro anexos `nucleo-*.md`; si chocan con este, manda este.

## En corto

- **Con las manos:** un solo botón pega, y el golpe cambia según lo que venías haciendo: correr, saltar, esquivar, rodar o parar una espada.
- **Verás** un cuerpo que pega con todo su peso, un alto brevísimo al acertar y un brillo en el filo cuando es buen momento de volver a pulsar.
- **Cambia respecto a hoy:** pulsar a tiempo encadena más rápido, cortar un ataque para defenderte ya no te devuelve al primer golpe, y se puede rodar.
- **Tú juzgas,** en una sala de prueba y antes de construir nada más, si dan ganas de repetir.
- **Se puede quitar,** en este orden: los pies que se adaptan a las escaleras, el golpe cargado, la lanza y el hacha. El resto es el juego.

**Certeza.** "Hoy" está **leído** en el código. "Nuevo" está **sin comprobar**: nada se compiló ni se jugó. Los totales salen de `cuentas/sim_nucleo.py`.

**Palabras.** *Tick*: 50 ms. *Contacto*: primer tick que hiere. *Enlace*: tick en que sale el golpe siguiente si pulsas a compás. *Compás*: el momento justo de volver a pulsar. *Postura*: aguante del rival; en cero se rompe y cabe el *Quiebre*, un remate largo. *Abierto*: rival indefenso un momento. *Calor*: las tres marcas que pagan el crítico; en el código, `streak`. *Martilleo*: serie enemiga que un parry no corta. *Golpe callado*: matar a quien no te vio. *Común, duro, jefe*: los tres tamaños de enemigo (Parte 4). *×1*: el daño del arma.

**Entregas.** [E1] a [E7] y [Después], según la lista de `historia-y-entregas.md`. Lo que no lleva marca es de [E1].

## 1. La promesa

**Tu cuerpo nunca se para: cada golpe, salto, esquiva y desvío sale al instante, cae dentro del siguiente y pega distinto según de dónde vienes.**

## 2. Diez reglas que todo obedece

1. **Responde ya.** Pose nueva en pantalla en 67 ms o menos. Del clic al contacto, 3 ticks con espada, como hoy.
2. **Defender corta siempre.** Nunca esperas más de 3 ticks, salvo castigo: tu golpe desviado (8) o tu guardia rota (30). Aun ahí queda el dash.
3. **Nada útil se pierde.** Se guarda una pulsación de manos y una de pies, 6 ticks, y manda la última. El clic dado durante tu golpe espera a que acabe, y para el compás cuenta el primero.
4. **Tu movimiento elige el golpe.** Un botón de ataque y ninguna tecla nueva.
5. **Cortar no borra la cadena.** Sigues por el golpe que tocaba. Hoy, por el primero.
6. **Golpear no te frena.** Única excepción: el golpe cargado, al 60 %.
7. **A tiempo ganas; a destiempo, lo de hoy.** Nunca menos.
8. **Todo crítico se gana.** Cero azar.
9. **El peligro lo pone el enemigo, y se lee.** Ningún aviso baja de 9 ticks ni se sube la vida. Todo rival cae con combo, guardia, parry y dash en el suelo (D-061). Un golpe rojo a ras de suelo solo se salta; por debajo se pasan barridos altos, nunca rojos.
10. **El dibujo no manda.** Pausas, estela y cámara nunca detienen el reloj, los pies ni los botones. La cámara jamás gira sola.

## 3. Controles por contexto

| | Suelo | En tu golpe o en guardia | Aire | Pared o cornisa | Rival abierto | Postura rota |
|---|---|---|---|---|---|---|
| **Clic** | Cadena | Golpe siguiente | Cadena de aire; mirando abajo, picada | Golpe de pared | **Crítico directo** | Crítico directo |
| **Mantener clic** | Tras el golpe: crítico con Calor lleno; si no, cargado [E2] | Igual | Tras el golpe: azote | Igual que clic | Crítico directo | **Quiebre** |
| **Clic derecho** | Guardia y parry; ver la lista | Corta y cubre | Igual | Suelta y cubre | Guardia | Guardia |
| **Ctrl** | Dash | Corta y sale | Dash aéreo | Sale | Dash | Dash |
| **Espacio** | Saltar | En los 3 primeros ticks de un golpe, ante un común: **levantar** | Cornisa, pared [E2], Estribo [E2], doble salto, planeo | Subir o saltar | Igual que suelo | Igual que suelo |
| **X y C** | Tus dos hechizos rápidos | Igual | Igual | Igual | Igual | Igual |
| **Mayús** | Ver la lista | Con dirección: **rodar** | Al caer, rodar; planeando, picar | Soltarse | Ver la lista | Ver la lista |

- **Mantener remata.** El primer clic siempre sale al instante; mantenerlo decide qué viene **después**, también si lo aprietas durante un golpe. Ante una postura rota, crítico y Quiebre comparten 4 ticks de arranque: si entonces ya soltaste, crítico; si no, Quiebre.
- **Levantar** pide un común de hasta 40 de vida, al alcance y en la mira. Ante un rival, un jefe, una onda de suelo, un golpe bajo o uno rojo en camino, Espacio salta siempre en el acto.
- **Hace falta arma de combo** (hoy, las espadas) para golpe, guardia, parry y golpe callado. La primera te la da la ruta (Parte 1).
- **X y C** son ranuras: eliges los dos hechizos al descansar y las letras de hoy siguen valiendo. En Minecraft solo guardan y cargan barras en creativo, junto con un número (coincide con el sources.jar): ahí manda Minecraft. La pantalla de teclas las pintará en rojo.

**Mayús.** Lee la pulsación física, y la primera que se cumple gana:

1. En el aire: soltarte, picar o rodar al caer.
2. Con dirección, durante tu golpe, con la guardia alta o hasta 10 ticks después de cualquiera de los dos: **rodar.**
3. Corriendo: **deslizarte.**
4. Con dirección y un aviso de golpe dirigido a ti: **rodar.**
5. Agacharte, como hoy.

Rodar y deslizarte gastan esa pulsación: después no quedas agachado, tampoco con la opción "alternar".

**Clic derecho.** También en `core` y en este orden:

1. **Escena de la lanza** [E7]: toda pulsación nueva es guardia, mires donde mires, lleves lo que lleves, agachado o no. Empieza cuando sueltas el botón de Descansar; sus ventanas, en «El final» de `historia-y-entregas.md`.
2. **Lo que llevas en la mano izquierda, si se usa** (poción, comida, escudo, arco), como hoy: quien lo puso ahí lo quiere usar.
3. **Enemigo a 8 bloques y a la vista,** o un aviso dirigido a ti: guardia. Un vencido de rodillas (Ondrasa al final) o hecho ceniza no cuenta: si contara, nunca llegarías al paso 4.
4. **Despedida o Descansar,** con su blanco a distancia y sin pelea.
5. **Vecino bajo la mira:** un toque habla, al soltar antes de 5 ticks; mantener levanta la guardia.
6. **Bloque de Minecraft:** puerta, cofre; o agachado.
7. Guardia.

Los pasos 3 y 7 piden arma de combo: con el frasco en la mano, bebes como hoy.

**Qué golpe sale.** La primera fila que se cumple:

1. Postura rota, a 3,5 bloques.
2. Enemigo que no te descubrió, a 3: **golpe callado** (Parte 2).
3. Rival abierto.
4. Hasta 12 ticks tras un parry que no lo abrió: **respuesta**.
5. Pared o cornisa.
6. Hasta 8 ticks tras saltar de la pared: **salto al cuello** [E3].
7. En dash, también aéreo, o 4 ticks después. Saltar cierra esa ventana.
8. En el aire, mirando 50° abajo con 2 bloques libres y sin golpes de aire en ese vuelo: picada.
9. Aire.
10. Deslizándote.
11. Rodando, o 4 ticks después.
12. Clic y luego Espacio: levantar.
13. Cadena; mantenido, crítico o cargado.

**El tercero de la cadena, a compás,** abre dos cosas. Si vuelves a pulsar a compás con el arma despierta [E3], sale un **cuarto golpe**; a destiempo, el primero. Y si no tocó a nadie, queda colgado solo como **Tajo pendiente** [E4]: mantener nunca lo cuelga. Tiempos, grados y daños, en la Parte 3.

**Un golpe por movimiento.** Cada dash, deslizamiento o rodar da un solo golpe propio; usado, las filas 7, 10 y 11 dejan de cumplirse y sigue la cadena.

## 4. La máquina del cuerpo

**Dos máquinas a la vez: pies y manos.**

| Pies | Entra | Dura | Manos permitidas |
|---|---|---|---|
| Suelo | – | – | Todas |
| Aire | Salto o caída | – | Todas; una cadena de aire por vuelo |
| Dash | Ctrl | 6 | Parry desde 0; golpe desde 4 |
| Rodar | Mayús | 6 | Guardia desde 2; golpe desde 3 |
| Deslizarse | Corriendo y Mayús | 14 | Igual; acertar lo termina, a 0,9 bloques del enemigo |
| Pared [E2] | Rozarla corriendo, con **Espacio mantenido** (Parte 2) | 20 como mucho | Un golpe por pared |
| Colgado | Cornisa | – | Una mano; usa el golpe de pared |
| Planeo | Espacio mantenido | – | Golpear cierra las alas, como hoy |
| Picada | Clic mirando abajo | Hasta el suelo, y 12 | Ninguna al caer; ver sección 6 |

```
MANOS   Libre → Aviso → Activo → Recuperación → Libre
                                   └ enlace → Aviso del siguiente
        cualquiera → Guardia → Parry → Libre, sin deuda
        cualquiera → Hechizo · Desviado (8) · Guardia rota (30)
PIES Y MANOS JUNTOS   Quiebre (28) · Golpe callado (9)
```

- **Deuda.** Todo corte es inmediato, pero el golpe siguiente espera. Tras guardia, lo que faltaba del cortado (hoy igual). Tras dash o rodar, siempre el **enlace** del cortado: así rodar en bucle no gana al compás. Solo la perdonan un hechizo lanzado o un parry acertado.
- **Romper libera.** Si tu golpe rompe la postura, Quiebre y crítico pueden salir desde ese contacto.
- **Lugar en la cadena.** Cortado antes del contacto, repites ese golpe; después, sigue el próximo. Se recuerda 10 ticks (hoy 10), contados desde el final del dash, salto o parry.
- **Quiebre.** Guardia, dash y rodar lo cortan antes de su contacto (12) y otra vez desde el tick 15.

## 5. Tabla única de tiempos

**Celda:** `aviso/activo/recuperación·enlace ×daño pPostura`. La postura es contra guardia alta. Espada, mandoble y dagas conservan las cadenas y críticos de hoy; el enlace es nuevo y lo demás no existe.

| Golpe | Espada | Mandoble [E2] | Dagas [E2] | Hacha [E4] | Lanza [E5] |
|---|---|---|---|---|---|
| Cadena 1 | 3/1/4·7 ×0,75 p8 | 5/1/6·10 ×0,86 p10 | 2/1/2·4 ×0,68 p4 | 5/1/7·11 ×0,70 p12 | 4/1/5·9 ×0,85 p8 |
| Cadena 2 | Igual | Igual | Igual | Igual, gancho | 3/1/5·8 ×0,75 p8 |
| Cadena 3 | 5/1/6·10 ×1,10 p12 | 8/1/9·16 ×1,27 p15 | 3/1/4·7 ×0,99 p6 | 8/1/11·18 ×1,30 p18 | 5/1/8·12 ×1,15 p12 |
| Dash | 3/3/5·9 ×0,95 p12 | 6/3/8·14 ×1,20 p24 | 2/3/4·7 ×1,10 p10 | 4/2/9·12 ×0,90 p30 | 3/4/7·11 ×1,00 p16 |
| Rodar | 3/2/5·8 ×0,85 p10 | 5/3/9·14 ×1,10 p24 | 2/3/3·7 ×1,00 p10 | 4/2/8·11 ×0,70 p26 | 3/2/6·9 ×0,90 p14 |
| Deslizar | 2/3/5·8 ×0,75 p12 | 4/3/8·12 ×1,00 p22 | 2/3/3·7 ×0,90 p8 | 3/2/8·11 ×0,90 p24 | 3/2/7·10 ×0,85 p16 |
| Levantar | 4/2/7·11 ×0,80 | 7/3/9·16 ×1,10 | 3/2/5·8 ×0,75 | 6/2/9·14 ×0,90 | 5/2/7·11 ×0,80 |
| Aire | 3/1/3·6 y 3/1/4·7 ×0,65 p8 | 5/1/6·11 ×0,90 p14 | tres 2/1/2·4 ×0,50 p5 | 4/1/6·10 ×0,70 p18 | 4/1/5·9 ×0,80 p10 |
| Azote | 4/2/6 ×1,20 p20 | 6/2/9 ×1,35 p32 | 3/2/5 ×1,00 p12 | 5/2/9 ×1,05 p40 | 4/2/7 ×1,15 p18 |
| Respuesta | 2/2/5·7 ×1,10 p22 | 4/2/8·11 ×1,45 p36 | 2/3/3·7 ×1,30 p16 | 3/2/7·10 ×1,10 p45 | 2/2/6·8 ×1,15 p24 |
| Cargado [E2] | 10/2/8 ×1,30 p24 | 14/3/11 ×1,90 p40 | 7/3/5 ×1,20 p14 | 16/2/12 ×1,90 p60 | 10/3/8 ×1,35 p24 |
| Pared; en E1, solo colgado | 3/2/4 ×0,80 p10 | 5/3/6 ×1,10 p20 | 2/2/2 ×0,80 p8 | 4/2/6 ×0,95 p24 | 3/2/5 ×0,80 p12 |
| Cuello [E3] | 4/3/6·11 ×1,25 p20 | 6/3/10·16 ×1,60 p36 | 3/3/4·8 ×1,30 p14 | 5/2/10·14 ×1,50 p44 | 4/4/7·12 ×1,30 p24 |
| Crítico | 6/1/9·14 ×2,0 p60 | 9/1/14·21 ×2,3 p60 | 4/1/5·8 ×1,8 p60 | 8/1/11·17 ×2,2 p75 | 6/1/10·14 ×2,0 p60 |
| Alcance · arco | 3,0 · 100° | 4,0 · 140° | 2,25 · 70° | 3,0 · 70° | 4,25 · 30° |
| Avance: cadena · dash · cuello | 0,5–0,8 · 3 · 5 | 0,8–1 · 2,5 · 4 | 0,4–0,8 · 3 · 5,5 | 0,3–0,8 · 2 · 4,5 | 0,3–0,4 · 4 · 6 |
| Rasgo | Recuerda su cadena 20 ticks tras un hechizo | A secundarios, 75 % y no 50 % | +25 % por la espalda | No rebota en guardias | +20 % en el último bloque |

- **Daño por segundo a compás:** espada 14,1; mandoble 15,0; dagas 14,0; hacha 12,2; lanza 11,4. Seguido, un 12 a 16 % menos.
- **Cuerpo descubierto.** Los golpes de movimiento quitan media postura. La cadena, 0 como hoy, y 4 a compás. El crítico, 30 como hoy (hacha, 40); si sale de un parry, la mitad: 15 (hacha, 20).
- **Tercer lugar.** Los golpes de dash, rodar, deslizar, levantar, pared y cuello ocupan su sitio en la cadena de suelo. A los cuatro primeros, si les toca el tercero, se les suma ×0,30. Los de aire no ocupan sitio. Tras un crítico o un cuarto golpe se vuelve al primero.
- **Repetir** el mismo golpe de movimiento seguido da media postura. El daño no baja. La respuesta no cuenta: siempre hay un parry en medio.
- **Levantar** cuesta 1 de estamina y sube 2,5 bloques con espada. Una vez cada 60 ticks **tuyos**, no de cada enemigo. Con Espacio mantenido saltas 2 ticks tras el contacto; el primer golpe de aire puede salir en el siguiente.
- **Aire.** Acertar os sostiene a los dos (0,20 por tick hacia arriba); fallar, no.
- **Cargado** cuesta 1,5. Aguanta 10 ticks más; al soltar, contacto en 2.
- **Avanzar** exige empujar hacia delante. Va al enemigo a 30° o menos de la mira y para a 0,9 bloques, ante un muro o en un borde de más de 3 de caída. El dash y el salto al cuello sí pasan bordes.
  - **Dash con un clic pendiente:** el empuje también para a 0,9 bloques del enemigo de la mira. Sin clic, lo atraviesa como hoy.
  - **Crítico directo y Quiebre:** avanzan solos hasta 1,5 bloques, sin empujar, y paran a 0,9.
  - **Salto al cuello:** si acierta, te deja en el suelo en su contacto, delante del enemigo.
- **Gancho:** si toca una guardia alta, la deja clavada 24 ticks, por encima del máximo de 40 del Caballero.
- **Picada.** Velocidad 1,6, daño de ×1,5 a ×2,5, aturde 20: como hoy. Hacha, nueva: de ×1,0 a ×1,7. Radios nuevos: mandoble 3; dagas y hacha 1,5; espada, el 2,5 de hoy. **Un vuelo da golpes de aire o picada, no las dos cosas:** tras un golpe de aire, el remate es el azote. El golpe adelantado al aterrizar (sección 6) se recarga en 60 ticks; si no, 12, como hoy.
- **Quiebre:** 28 ticks, contacto en 12. Quita 25 % de vida a un duro, 12 % a un guardián, 8 % a un gran jefe. Ningún otro enemigo empieza un golpe contra ti en esos 28 ticks. **Golpe callado:** 9 y 4. Iguales para toda arma.
- **Hachas:** también las de Minecraft, por su etiqueta. Talan si no hay enemigo a 4 bloques. **Tridente, maza y manos vacías** quedan como en Minecraft.

## 6. Matriz única de cortes

`hoy → nuevo`, en ticks desde que empezó lo que haces. **0**: en el acto. **g**: se guarda y sale en cuanto puede. **✕**: se pierde. Un solo valor no cambia. Rodar es nuevo. Números de espada.

| Estoy… | Golpe | Guardia | Dash | Rodar | Salto | Hechizo |
|---|---|---|---|---|---|---|
| Libre | 0 | 0 | 0; suelo, cada 15 | 0, si la lista de Mayús lo da | 0 | 0 |
| Golpe, antes del contacto | g en 8 → en 7 a compás | 0 | 0 | g, al contacto | 0 → levantar, o 0 | 0 |
| Golpe, después | 8 → 7 u 8 | 0 | 0 | 0 | 0 | 0 |
| Crítico, antes | g en 16 → 14 | 0 | 0 | g, al contacto | 0 | 0 |
| Crítico, después | 16 → 14 | 0 | 0 | 0 | 0 | 0 |
| Dash | g en 6 → en **4** | parry 0; postura 6 → 4 | g | g en 6 | suelo 0; aire g en 6 | 0 |
| Rodando | 3 | 2 | 0 | cada 10 | 2 | 3 |
| Deslizándome | 3; si acierta, acaba | 2 | 0 | ✕ | 3 | 3 |
| Guardia alta | 0 | nueva ventana | 0 | 0 | 0 | 0 |
| Parry acertado | 0 | 0 | 0 | 0 | 0 | 0 |
| Cargando Descarga | ✕ → **0**, conserva la carga | 0, la suelta | 0, sigue | 0, sigue | 0, sigue | 0 |
| Convergencia o Lejanía en la mano | ✕ → g | 0, la suelta | 0, sigue | 0, sigue | 0, sigue | ✕ → g |
| Cayendo en picada | ✕ → g | ✕ → g | ✕ → 0, si queda carga | ✕ | ✕ → g | 0 |
| Aterrizaje de picada | 12 → **5**, u 8 si pulsas tarde; mandoble y hacha, 8 o 12 | ✕ → **3** | 12 → **3** | 3 | ✕ → igual que golpe | 0 |
| Rebotó en guardia | fin +6 | 0 | 0 | 0 | 0 | 0 |
| Me desviaron | fin +8 | ✕ → g, fin +8 | 0 | g, fin +8 | 0 | 0 |
| Guardia rota | 0 | ✕ → g en 30 | 0 | ✕ | 0 | 0 |
| Quiebre, ticks 0–11 y desde 15 (nuevo) | g en 28 | 0 | 0 | 0 | g en 28 | g en 28 |
| Quiebre, ticks 12–14 (nuevo) | g en 28 | g en 15 | g en 15 | g en 15 | g en 28 | g en 28 |
| Bebiendo | ✕ → g | ✕ → **0** | 0 | 0 | 0 | ✕ → g |

- **Los números de golpe tras dash y rodar** son el mínimo: si cortaste un golpe, manda además su enlace (sección 4).
- **Pulsar guardia borra el golpe guardado;** pulsar golpe no borra la guardia. Si salen a la vez, primero los pies.
- **Perdón.** Salto hasta 3 ticks después del borde (hoy gasta el doble salto). Pulsado a 2 ticks del suelo, sale como salto normal (hoy se pierde o gasta el doble). Dash guardado: 4 → 6 ticks.
- **Beber interrumpido** no gasta. **Descarga durante un golpe:** la carga no crece ni caduca; si la sueltas en el aviso, el rayo sale con el filo.

## 7. Dash, rodar, deslizarse

| | Dash | Rodar | Deslizarse |
|---|---|---|---|
| Para | Atravesar el filo | Pasar por debajo; salir de tu golpe | Llegar por debajo, sin parar |
| Ticks · bloques | 6 · 4,8 (hoy) | 6 · 2,7 | 14 · 4,4 |
| Protege | Ticks 0 a 8 (hoy); golpear **o pulsar guardia** lo termina en ese tick | Nunca; caja baja en ticks 1 a 4 | Nunca; caja baja en ticks 1 a 13 |
| Entra en huecos de 1 bloque | No | No | Sí |
| Estamina, de 15 | 1,5 (D-076; era 3) | 1,5; al caer, gratis (D-076; era 2,5) | 1,5 |
| Frena la recuperación 20 ticks | Sí (hoy) | Sí | No |
| Espera en suelo | 15 (hoy) | 10 | 10 |

Levantar tampoco la frena; el crítico sí, como hoy.

**Sin pelea, moverse es gratis.** Si nadie está en Pelea contigo (Parte 2) a 24 bloques, ningún movimiento gasta estamina, salvo quedarte colgado. Los Remansos tienen su regla (Parte 6).

**La caja baja** mide 0,6 de alto, con los ojos a 1,27: la vista desciende 0,35 y no gira. Bajo un techo a menos de 1,5, los ojos van a 0,4. Se pone con `EntityEvent.Size` en los dos lados, y hay que pedir el cambio con `refreshDimensions()` al entrar y al salir. La pose `SPIN_ATTACK` no sirve: baja la vista 1,22 (coincide con el sources.jar). Mientras dura, el alcance y la mira de tus golpes se miden desde 1,62 sobre los pies.

**Rodar al caer** (caída de 2,6 bloques o más, Mayús antes de tocar suelo). A 3–5 ticks: daño ×0,5. A 0–2, **justo**: ×0,2, devuelve doble salto y dash, +2 de estamina y el salto siguiente sale a ×1,35. Cuenta una pulsación cada 12 ticks.

**Tres requisitos:**

1. `BlowShape` solo tiene límite de altura **superior**: hoy todo golpe toca desde los pies. Los barridos altos ganan uno inferior, a **1,2 bloques**: el cuerpo dibujado llega a 1,2 al rodar y al deslizarse, y agachado mides 1,5 y te sigue dando. El segundo tajo del Caballero (`SLASH_2`) pasa a ser barrido alto; los demás, en la Parte 4.
2. Con Mayús pulsada la guardia no sube (`ClientGuard#claimsUse`, leído) y Minecraft no te deja pasar un borde (coincide con el sources.jar). Rodar y deslizarse consumen esa tecla mientras duran.
3. `GroundMotion.respond` frena en un tick lo que va lento. Avances, rodar y deslizarse necesitan la excepción que ya tiene el dash.

## 8. Desvío, esquiva justa, compás y crítico

| | Hoy | Parry | Parry justo | Paso justo (dash) | Paso justo ante un rojo |
|---|---|---|---|---|---|
| Pulsas antes del contacto | 0–5 ticks | 0–5 | 0–2 | 0–3 | 0–3 |
| Postura | 35 (Oren 13) | Igual | 42 (Oren 16) | 0 | 25 |
| Abre al rival | No: aturde 30 | 30 | 30 | No | 20; 30 si vas hacia una estocada |
| Calor | Lleno | Lleno | Lleno | +1 | Lleno |
| Estamina · esencia | 0 | +1 · +5 | +3 · +10 | Devuelve lo que costó el dash | Igual |
| Además | – | – | Chispa blanca, tono agudo | Dash sin espera; golpe desde el tick 2 | Igual |

- **Paso justo** exige que el golpe te hubiera dado donde empezaste. Hoy solo da un logro. Oren queda abierto 18 ticks, lo que hoy dura su aturdido.
- **Pulso sereno,** el nodo del árbol, conserva sus 2 ticks solo en el parry normal: 0–7. No toca el justo ni la lanza.
- **Fallar el parry.** Hoy, 20 ticks sin otro. Nuevo: la siguiente pulsación abre 3 ticks, sin justo; la tercera, nada. Se limpia con 40 ticks sin pulsar, o en el acto con un acierto. En la escena de la lanza no rige.
- **Tras acertar, sin espera.** Hoy, 10 ticks desde la pulsación.
- **Parry dentro del dash:** hoy la protección del dash responde antes (`DefenseRule`) y el parry no cuenta. El orden pasa a ser Lejanía, Égida, **parry**, dash, guardia. Pulsar guardia apaga la protección del dash: o aciertas el parry o te dan.
- **Martilleo** [E3] (qué enemigos, Parte 4): tu parry no lo corta. Quita 15 (justo, 18) y sale tu respuesta; el último quita 35 o 42 y abre. Nunca menos de 12 ticks entre impactos. Cada acierto sube el tono: 1,00 · 1,06 · 1,12 · 1,19 · 1,26.
- **Vhal y los Caballeros de hoy:** un parry corta su cadena, como hoy. Cinco justos, sin 80 ticks de respiro, suman 210 y rompen a Vhal (200); cinco normales, 175, no.
- **Cara a cara:** duelo de un solo golpe en guardia. Reglas, en la Parte 4.

**Compás.** La ventana son los 4 ticks que acaban en el enlace, nunca antes del contacto +1. En dagas empieza en el contacto: ticks 2 a 4 en sus dos primeros tajos. A compás, el siguiente sale en el enlace; si no, al acabar, como hoy. Solo cuenta tu primera pulsación de cada golpe: machacar sale siempre al ritmo lento. La postura de la cadena sube ×1,5; el daño por golpe, nada. El filo destella cuando se abre la ventana.

**Crítico.** Tiempos, daño y costo (4) de hoy. Cinco caminos: Calor lleno, parry, postura rota, paso justo ante un rojo, y espalda o sorpresa. Contra un rival abierto basta un clic. Uno por apertura, y **vacía el Calor**. Si la apertura vino de un parry quita 15 de postura y no los 30 de hoy: así romper a un rival de 100 pide dos parrys y sus dos críticos. En 30 ticks caben 3,5 veces el arma, como hoy. Sin 4 de estamina sale la cadena.

## 9. Secuencias de firma

El número es el tick de la pulsación y entre corchetes va el contacto. `Clic+`, mantener; `Der`, clic derecho; `Esp`, Espacio; `X−` y `C−`, soltar el hechizo. "Aporrear" es la cadena sola durante el mismo tiempo.

| Secuencia | Teclas | Ticks | Daño / aporrear | Qué gana |
|---|---|---|---|---|
| **Entrada en racha** · espada | Ctrl 0 · Clic 2 [7] · Clic 12 [16] · Clic 19 [25] · Clic+ 27 [36] | 46 | 31,2 / 27,8 | Entra con la protección de los ticks 0–3 y llega al crítico con el Calor justo |
| **Columpio** · espada, comunes | corriendo Mayús 0 · Clic 2 [5] · Clic 10, Esp 12 mantenida [15] · Clic 17 [21] · Clic 23 [27] · Clic+ 30 [35] | 43 | 26,3 / 26,0 | 18 ticks lejos del grupo |
| **Dos martillos** · espada, Martilleo [E3] | Der 0 · Clic 1 [3] · Der 12 · Clic 13 [15] · Der 24 · Clic 25 [31] | 41 | 27,3 / 24,7 | 115 de postura (102 con parrys normales): rompe a un rival de 100 |
| **Por la espalda** · dagas [E2] | bajo un barrido alto: Der 0 · Mayús 1 · Clic 3 [6] · Clic 10 [13] · Clic 14 [18] · Clic+ 19 [26] | 32 | 22,0 / 18,7 | Sales detrás y cobras el 25 % en 13 y 18. Exige girar 180° en 0,35 s |
| **Trueno en la hoja** · espada, X = Descarga | X 0 · Ctrl 17 · Clic 20, X− 22 [24] · Clic 28 [33] · Clic 36 [42] | 49 | 30,2 / 29,6 | Rayo y filo en un solo contacto |
| **Quiebre blanco** · cualquiera, C = Convergencia | Der 0 · C 1, C− 21 [24] · Clic+ 24 [36] | 52 | 55 / 31,4 | Usa entero el aturdimiento |
| **Rompecerco** · mandoble [E2], comunes, C = Repulsión | Esp 0 · Esp 6 · Clic abajo 13 [15] · Clic 22, Esp 24 [30] · C 31 | 33 | 27,1 a los del frente, unos 17 al resto / 21,1 | Abre un círculo de cinco |
| **Abrelatas** · hacha [E4] | contra guardia: Ctrl 0 · Clic 2 [8] · Clic 15 [21] · Clic+ 26 [43] · Clic+ 43 [55] | 71 | 25 / 0 | 108 de postura (30 + 18 + 60); el gancho de 21 clava la guardia hasta 45 |
| **Del muro al cuello** · espada [E3] | Clic 0 [3] · Esp 10 · Clic 11 [15] · Clic 21 [27] | 34 | 20,5 / 20,5 | Entra por donde nadie mira |

`cuentas/sim_nucleo.py` las juega tick a tick con las reglas de las secciones 3 a 8, y las nueve dan estos números. Distancias, giros y reacción del rival los dirá la medida 14.

**Convergencia.** "Quiebre blanco" no funcionaba: hoy quita **0** de postura al Caballero descubierto (`KnightMind#answer`). Pasa a 65; con los 35 del parry suma 100 justos. Y contra un rival aturdido, abierto o roto **no empuja**: hoy lo alejaría unos 3 bloques y el Quiebre daría en el aire. Vhal conserva sus 30. Contra Oren no cabe.

**Bucles.** En 200 ticks contra un poste, sin crítico, repetir el mejor gesto suelto rinde como mucho un 19 % más que la cadena a compás. La mezcla perfecta de todos, un 21 % con espada y un 34 % con mandoble; pulsada 2 ticks tarde, 12 % y 25 %. Es a propósito: no admite un tick de error y vacía la estamina. Tabla por arma, en `nucleo-secuencias.md`. Si sale fácil, se alarga la recarga del golpe adelantado de la picada.

## 10. Capas del cuerpo e impacto

**Hoy:** una animación por jugador: un tajo borra el planeo y corriendo pierde las piernas. El antebrazo salta 162° en un tick y el pie apoyado resbala hasta 8,4 px (un bloque son 17).

**Nuevo:** los pies mandan en piernas y cadera; las manos, en tronco y brazos.

| Pies | Tronco | Brazo libre |
|---|---|---|
| Suelo, aire | Golpe completo; en marcha, más media cadera | Golpe |
| Dash | Golpe | Dash |
| Deslizarse | Golpe al 70 % | Mano en el suelo |
| Pared · colgado | 60 % · 70 % | Toca la pared · fija al borde |
| Rodar | Ovillo hasta el tick 7, o hasta el 3 si hay golpe pendiente | Igual |

- **Articulaciones:** muñeca que gira el arma y hombros; cintura y pecho separados [E2]; tobillos y escaleras [Después].
- **Latigazo.** Velocidad máxima antes del contacto, en ticks: cadera 1,2; cintura 0,9; pecho 0,6; brazo 0,35; antebrazo 0,15; muñeca 0. Hoy, todas a la vez.
- **Mezclas,** sin saltos de posición ni velocidad (hoy, 1 tick recto): golpe 2, dagas 1,5, defensa 1,5, posturas 4, reposo 6. Acaban 0,5 ticks antes del contacto.

**Impacto.** Nada de esta tabla existe hoy.

| Golpe | Pausa: quien pega / recibe | Cámara | Inclina al rival |
|---|---|---|---|
| Dagas | 0,5 / 1 | 0,3° | 8° |
| Espada 1 y 2 | 1 / 1,5 | 0,3° | 14° |
| Espada 3 | 1,5 / 2 | 0,8° | 22° |
| Mandoble, hacha | 2 / 3 | 0,8° | 22° |
| Parry, normal o justo | 2 / 2; en Martilleo, 1 / 1 | 0,6° | – |
| Crítico | 3 / 4 | 1,5° | 30° |
| Quiebre | 4 / 6 | 2° | 30° |

- **La pausa** frena el dibujo al 10 % y lo recupera a 1,5 veces. Una por golpe, aunque toque a cinco. La siguiente acción la corta. Vive en un reloj propio de cada cuerpo dibujado, `DrawClock`, que solo leen la animación, el modelo y la estela. `AnimClock`, el del combo, la guardia y los botones, no se toca nunca.
- **Quien avisa un golpe recibe pausa 0** y se inclina solo el 40 %: su aviso nunca se retrasa.
- **Topes:** 2,5° de cabeceo, 1,5° de ladeo, 8 % de campo de visión. La picada, hoy 5°, baja a 2,5°. Ajuste de fuerza de 0 a 1.
- El silbido suena 1 tick **antes** del contacto; hoy, a la vez. Estela de 3 ticks [E2].

## 11. Con mala conexión

**Hoy** la ventana se corre: con 200 ms de ida y vuelta es de 4 a 9 ticks antes de lo que ves. **Nuevo: una sola espera por golpe,** y vuelve a ser 0 a 5.

- **En el contacto,** `Strikes.land` crea un `PendingBlow` con foto del atacante: posición, giro, golpe, número en la cadena y víctimas posibles.
- **Espera** el mayor retraso entre las víctimas posibles y los jugadores a 4 bloques de ellas, **4 ticks como mucho.** Sin víctimas posibles, o en un jugador, 0.
- **Se resuelve entero en un tick,** con el bucle de hoy: un parry salva a los demás y quien cubre a otro llega a tiempo. Mira dónde está cada uno y qué pulsó. Si el atacante cayó o quedó aturdido, se anula.
- **La foto lleva sus propias listas** de golpeados y de "devuelto": en una serie, el golpe siguiente empieza un tick después y hoy las borra (leído). `onBlowImpact` corre al resolver, así que las ondas de suelo nacen hasta 4 ticks más tarde.
- **No esperan:** ondas, orbes, marcas de suelo, flechas, explosiones, contacto continuo (saltos y cargas) ni golpes entre jugadores. Por eso no vive en `harm`, que todos ellos usan.
- **Un paquete propio cada 10 ticks** mide el viaje (mediana de 8) y el desfase entre `AnimClock` y el reloj del servidor. El de Minecraft se renueva cada 15 segundos: no sirve (coincide con el sources.jar).
- **Cada pulsación viaja con su tick local.** El servidor la convierte y la recorta a [llegada − retraso − 2, llegada]; fuera de ahí vale la hora de llegada. Igual para compás, parry y paso justo.
- Tu alcance gana 0,15 bloques y 5° por tick de retraso, hasta 4.

| Lo adelanta tu juego | Espera al servidor |
|---|---|
| Movimiento, combo, compás, gestos, silbido, tu sostén en el aire | Daño, postura, Calor |
| Chispa y pausa al tocar | Empujón, rival abierto |
| Guardia; chispa de parry desde 100 ms; **qué golpe sale tras el parry** | Premios de parry y paso justo |

**Clic tras un parry.** Tu juego predice el acierto con el contacto anunciado del golpe, que también dice si es un Martilleo, y elige ya la fila 3 o la 4. Si el servidor lo niega, el gesto pasa a Cadena 1 en ese tick.

El servidor repite la regla con 2 ticks de margen (hoy igual). Si discrepa, `ComboCorrectedPayload` (pulsación, fila, golpe, tick) corrige el gesto, nunca la posición (D-030).

## 12. Metas que mide el robot

Cada medida, secuencia y arma se exige desde la entrega en que entra lo que mide.

**T**: prueba de núcleo. **D**: 2000 duelos simulados. **P**: `runPlaytest`. **R**: `runPlaytestPair`, dos clientes: uno abre su mundo a la red local y el otro entra por `localhost`, con el retraso elegido en los dos sentidos. Lleva `setFlightAllowed(false)`, que en red local viene en verdadero y no expulsaría a nadie por flotar, y `setUsesAuthentication(false)` (coincide con el sources.jar).

| # | Medida | Cómo | Hoy | Pasa si |
|---|---|---|---|---|
| 1 | Clic → pose distinta | P, por imagen | Sin medir | ≤ 67 ms |
| 2 | Clic → contacto: espada, mandoble, dagas | T, P | 3, 5, 2 | Igual |
| 3 | Dash → contacto | P | 9 | 7; tras paso justo, 5 |
| 4 | Parry → contacto del crítico | P | 14 | 6 |
| 5 | Picada: suelo → guardia; → contacto | P | 12; 15 | 3; 8 |
| 6 | Serie de espada: a compás; pulsando cada tick | T, P | 28; 28 | 24; 28 |
| 7 | Golpe, golpe, dash, clic | T | Golpe 1, ×0,75 | Golpe de dash, ×1,25 |
| 8 | Golpe, golpe, dash, golpe, guardia | P, 10 s | 3,3 acciones por segundo (calculado) | ≥ 3,5 (calculado: 3,7) |
| 9 | Cada casilla de la sección 6; cada fila de las tres listas de la 3 | T, una por una; P, 12 muestras (`nucleo-arena.md`) | – | Todas |
| 10 | Parry a 0, 2, 3, 5 y 6 ticks | T, P | Sí, sí, sí, sí, no | Justo, justo, normal, normal, guardia. Con Pulso sereno, 6 y 7 normales y 8 guardia |
| 11 | Dash a 3 y a 4 ticks | T, P | Nada | Justo; solo protege |
| 12 | Rodar bajo un golpe alto y uno normal | P | – | 0; daño entero |
| 13 | Medidas 10 a 12 con 1, 2 y 4 ticks de retraso; posturas de pared y parar por otro | R; en otro sitio no cuentan | Se corren | Mismo resultado |
| 14 | Las nueve secuencias | P | – | Total ±1 tick |
| 15 | Pulsaciones sin respuesta | D, P | Sin medir | ≤ 2 % |
| 16 | Aviso más corto, sin ondas de suelo | T | 9 | ≥ 9 |
| 17 | Reloj del combo con pausa 0, normal y doble | T | – | Idéntico |
| 18 | Pie apoyado; hueco de cintura | T | 8,4; 2,7 px | ≤ 0,6; ≤ 0,5 px |
| 19 | Pose en el contacto; cámara sumada | T | – | A 2°; ≤ 2,5° y 1,5° |
| 20 | `runServer` | – | `Done (` | Igual |
| 21 | Bucles de la sección 9, cada arma | T | – | Un gesto suelto ≤ 20 % sobre el compás |

**Cuánto corre el robot.** Cada escena lleva etiqueta de sistema y de capítulo. En cada cambio, las del sistema tocado; **la partida completa, al final, con todo construido** (D-079).

**Duelos contra el Caballero, armadura de hierro; espada salvo donde se diga.** Los juega el simulador único del paso 0; hoy `Duel` frena al jugador al 60 % al golpear, cosa que el juego no hace.

| Estilo | Pasa si gana |
|---|---|
| Machaca (hoy existe), con cada familia de arma | ≤ 10 % con espada; ≤ 25 % con las demás |
| Novato: reacciona en 9–12 ticks, falla la mitad | 15–40 % |
| Lector (hoy existe) | ≥ 70 %, en 10–60 s |
| Maestro: a compás, falla 1 de 20 | ≥ 95 %, en ≤ 70 % del tiempo del Lector y ≥ 10 s |
| Solo dash y golpe | ≤ 35 % |
| Solo parry y crítico | Gana, pero tarda al menos 1,5 veces lo del Lector |
| **Bailarín,** contra cada jefe nuevo: a compás y con golpes de movimiento, sin parry | 40–60 % |

**El Caballero de las Runas con el núcleo nuevo.** Con los números de hoy se le ganaba sin pelear: andando hacia atrás, corriendo a su alrededor o tirándole rayos de lejos. Solo cambia lo de esta tabla, y solo con `combat.newCore`; los avisos son los de hoy.

| | Hoy | Nuevo |
|---|---|---|
| Paso del primer golpe de cada ataque (tajo, fuerte, estocada, castigo) | 1,5 bloques | 2,5 |
| Paso de los tajos 2 y 3 y de la respuesta a su parry | 0,8 | 1,6 |
| Descanso tras una cadena o esa respuesta | 16 ticks | 12 |
| Deja de girar antes del contacto (la estocada, 4, igual) | 2 | 1 |
| Tras un hechizo que le llega de más de 4,6 bloques | Anda, a 4,8 bloques por segundo | 200 ticks a 7,5, más que quien corre (5,6). Desde D-076, 9 y 6,7; no brilla y empieza el golpe más cerca |

- **Sigue parando a 1,3 bloques.** En esos golpes su sitio se envía en cada tick y las piernas dibujan una zancada: antes, en el contacto, se le veía más de un bloque atrás.
- **Justicia,** golpe a golpe (`FairnessTest`): la guardia vale desde cualquier tick del aviso; el dash, en los 9 últimos; rodar bajo el tajo alto, con 1 a 4 ticks por delante; un paso al lado de la estocada, hasta 4 antes. A quien tarda 7 ticks en responder le da tiempo a todo. **Avisar 12 ticks no se cumple** en los tajos (11 y 10) ni en el castigo (9), hoy tampoco: con 12 ganan el Solo dash (43 %), el Novato (62 %) y los rayos de lejos (100 %).
- **Queda abierto.**
  - Dash pulsando siempre: 62 % (era 91 %; 70 % desde D-076), perdiendo 19,6 de vida. Con un paso justo que no devolviera estamina, 37 %, pero el Bailarín caería del 27 % al 2 %.
  - Mandoble tras la guardia: 44 %, como hoy.
  - Un dash **de lado**, de cerca y 2 o 3 ticks antes, protege pero no cuenta como justo: el Caballero ya ha girado y el tajo no habría dado donde empezaste. Contra la cadena entera deja sin dash para el tajo 2; hay que parar. Contarlo como justo es más fiel a la sección 8, pero sube el Solo dash al 63 % y el Bailarín al 42 %: lo decide el dueño.
  - Maestro: 73 % del tiempo del Lector y no 70 %.

El Bailarín vigila que moverse pague: un jefe nuevo cerrado solo reduce la **cadena a destiempo** (Parte 4).

**Si el Maestro baja de 10 s,** el parry justo pasa de 42 a 38. **Si un rival se rompe demasiado pronto,** los golpes de movimiento sobre cuerpo descubierto bajan de la mitad a un cuarto.

## 13. Lo primero que se construye: la Arena

**Una sala, una espada, quince minutos** (el último, para las preguntas), en dos mitades. Si la primera no da ganas de repetir, no se hace nada más.

### Arena A, antes de las capas del cuerpo. Tamaño L

**Trae:** compás · matriz de cortes · golpe de dash · rodar con su golpe · parry justo · crítico directo · paso justo · pausa, empuje de cámara y silbido adelantado. Con lo que exige: orden de Mayús y clic derecho, caja baja, el tajo alto del Caballero, y X y C fijas a Descarga y Repulsión. No trae respuesta, aire, deslizarse, cargado, Quiebre, espera de red ni capas.

**Tres gestos nuevos,** de cuerpo entero y con las articulaciones de hoy; poses clave en `nucleo-arena.md`:

- **Rodar,** 10 ticks: sobre el hombro derecho, ladeado 44°, rodillas al pecho y la espada a lo ancho.
- **Golpe de dash,** contacto en 3: zancada larga y tajo a la cintura, de derecha a izquierda.
- **Golpe de rodar,** contacto en 3: punta que sube 25° desde la cadera, rodilla izquierda casi en el suelo.

**Números propios.** Rodar empuja 0,60 · 0,60 · 0,50 · 0,45 · 0,35 · 0,20 bloques por tick. El golpe de dash, con W, 0,8 · 0,8 · 0,8 · 0,6; sin W, el dash acaba su camino. El crítico directo, 0,25 en cada tick de aviso.

**Dónde vive.** Las reglas, en `core`, tras el interruptor `combat.newCore`, **apagado** de fábrica: así, ni un tick cambia. La sala, en `src/playtest`; se abre con `./gradlew runArena` y te da el mando. Clases, coordenadas, escenas y tareas: `nucleo-arena.md`.

**La sala:** 24 × 24 bloques, suelo liso, muros de 5. Cinco botones eligen estación; una palanca cambia entre **antes** y **ahora**, y dos ponen la pausa en 0, normal o doble.

| Minuto | Estación | Qué haces |
|---|---|---|
| 0–2 | **Vacía** | Correr, dash, rodar, lanzar en marcha |
| 2–5 | **El Poste:** no muere y cuenta como común; muestra ticks entre contactos y postura | Cadena, compás, dash y golpe, rodar y golpe |
| 5–8 | **El Maestro:** Caballero que repite tajo verde, barrido alto, rojo y serie de tres, con 30 ticks de descanso | Parry, rodar, paso justo, crítico |
| 8–11 | **Tres zombis** | Lo que quieras |
| 11–14 | **El Caballero de hoy** | Una vez con "antes", otra con "ahora" |

**El robot pasa antes:** medidas 1 a 4, 6, 7, 8, 10, 11, 12 y 17; de la 9, 18 y 19, lo que la Arena trae; de los duelos, los seis estilos contra el Caballero.

### Arena B, tras las capas. Tamaño M

La misma sala con una plataforma de 4 de alto. Añade levantar, los dos golpes de aire, azote y rodar al caer.

### Las trece preguntas

Sí o no; cada no mueve un solo número. La 6 y la 7 son de la B; las demás, de la A.

1. ¿Quieres otra ronda? *No: se para y se conversa.*
2. ¿Tu cuerpo hizo siempre lo que pediste? *Guardado de 6 a 4 ticks.*
3. ¿"Ahora" se siente más ágil que "antes"? *Se revisa la medida 1.*
4. ¿Rodar y dash se distinguen en las manos? *Rodar de 2,7 a 2,2 bloques.*
5. ¿Mayús para rodar sale natural? *Los 10 ticks tras el golpe bajan a 4.*
6. ¿Levantar sale solo cuando quieres? *Ventana de 3 a 2 ticks.*
7. ¿En el aire te sientes sostenido y no flotando? *Sostén de 0,20 a 0,14.*
8. ¿Notas el compás sin pensar en él? *Ventana de 4 a 5 ticks.*
9. ¿El parry justo se oye y se ve distinto? *Tono y chispa.*
10. ¿El crítico tras el parry es el mejor momento? *Su pausa de 3 a 4.*
11. ¿La pausa da fuerza y no tirón? *Valor de la palanca que prefieras.*
12. ¿Acabas sin mareo, en primera y en tercera persona? *Cámara a la mitad.*
13. ¿Lanzaste sin dejar de moverte? *X y C pasan a los botones laterales del ratón, si tienes.*

**Se sigue** si 1, 2, 3 y 10 son sí.

## 14. Orden y tamaños

S: una regla. M: como el salto de pared. L: como el planeo.

| # | Paso | Tamaño | Entrega |
|---|---|---|---|
| 0 | Medir lo de hoy: medidas 1, 2, 8, 15 y 18. **Un solo `PlayerSim`** en las pruebas de `core`, sacado de `Duel`, `GormDuel` y `VhalDuel`, con avance, rodar, aire, compás, estado abierto y estilos: primero repite los resultados de hoy con lo nuevo apagado. `runPlaytestPair` y etiquetas de escena | L | E1 |
| 1 | **Arena A. Alto: juega el dueño** | L | E1 |
| 2 | Capas y mezclas, primero con los clips de hoy. Tres piezas de red: `PlayerAnimPayload` lleva capa (`FEET` o `HANDS`) y se detiene por capa; `ComboCorrectedPayload`; `Stance`, la postura de los pies, como dato sincronizado del jugador | L | E1 |
| 2b | **Arena B. Alto: juega el dueño** | M | E1 |
| 3 | Posturas de los pies; rodar final, deslizarse, picada | M | E1 |
| 4 | Espera por retraso, su medidor y el reloj común | M | E1 |
| 5 | Espada completa: tajos rehechos, muñeca, hombros, avance, tajo bajo, respuesta, reposo; Convergencia; elegir X y C al descansar | L | E1 |
| 6 | Reacción del rival, sonido, polvo | M | E1 |
| 7 | Cintura y pecho, con armadura; primera persona de cada movimiento | M | E2 |
| 8 | Mandoble y dagas propios. Golpe cargado y estela | L | E2 |
| 9 | Pared en carrera | M | E2 |
| 10 | Martilleo, salto al cuello, cuarto golpe | M | E3 |
| 11 | Hacha | L | E4 |
| 12 | Lanza | L | E5 |
| 13 | Tobillos, escaleras, gestos de reposo | M | Después |

El interruptor pasa a encendido al cerrar E1. **Nunca se recortan** el 2, el 4 ni la matriz.

**Reglas de obra:** sin mixins. Las listas que viajan por red o se guardan solo crecen al final. Todo golpe nuevo salta la inmunidad de Minecraft, como los de hoy.

**Para registrar con el dueño.** Cambia D-057 (cargar ya no corta el golpe; golpear ya no exige soltar la Descarga), el orden de defensas de D-063, las esperas de 20 y 10 ticks del parry, los 12 ticks fijos de la picada, la picada tras golpes de aire (hoy se puede), los 30 de postura del crítico tras un parry, el segundo tajo del Caballero, que Mayús en pelea ruede en vez de agachar.
