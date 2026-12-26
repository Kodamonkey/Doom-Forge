# Parte 3. Poder: habilidades, arma, curva y lecciones

## En corto

- **Con las manos:** cada habilidad nueva se usa con los botones que ya tienes. Muchas salen de un golpe bien hecho, no de una tecla.
- **Verás** que tu arma despierta y gana un golpe más, que un corte puede quedarse colgado en el aire y que caer herido de muerte ya no siempre es morir.
- **Cambia respecto a hoy:** el árbol se queda como está. Lo nuevo no se compra: te lo da alguien o lo aprendes en el sitio donde lo encuentras. A mitad de la historia, los enemigos pequeños caen de un solo golpe bueno.
- **Tú juzgas** si el golpe extra engancha, si te sientes cada vez más fuerte y si las lecciones enseñan sin cansar.
- **Se puede quitar:** el golpe extra de las armas que no son la espada, la hoja que apunta tus jugadas y el hechizo que devuelve flechas.

**Certeza.** «Leído»: en el código de DoomForge. «Sources.jar»: coincide con las fuentes de NeoForge 21.1.268. Lo demás está sin compilar ni jugar. Cuentas: `cuentas/cuentas-3.py`. 20 ticks son un segundo; *×1* es el daño del arma.

Quién da cada don y cada grado, y cuándo: `historia-y-entregas.md`. Golpes, tiempos y cortes: `nucleo.md`.

## 1. Dones

**Un don es una habilidad que te da la saga.** No cuesta chispas, la moneda del árbol, ni se pierde al volver a fundir. Todos viven en una lista propia que crece por el final, `Gift`: `LOOSE_BODY SILENT_STRIKE BREATH BREAK WALL_RUN FOOTHOLD FAREWELL EMBER_HEART CALL NECK_LEAP FOOTHOLD_SWEEP HUNG_CUT MOULT OPEN_FARNESS EMBER_CHAIN COVER WHITE_HEAT LEARNT_BLOW`. `Ability` no recibe ningún valor: el logro del árbol completo compara con `Ability.values().length` y el saldo suma el costo del nodo de cada habilidad (leído).

**El árbol no cambia:** 30 chispas, 27 de costo, sobran 3 (leído). La saga no da más.

### Despedida [E2]

Mantén clic derecho 40 ticks ante la ceniza de un rival, a 2 bloques y sin nadie en Pelea contigo. Moverte la corta sin castigo. La ceniza espera 600 ticks y a cada jugador por separado.

### Rescoldo [E3]

| | |
|---|---|
| Salta | Un golpe **de un ser vivo** te mataría. Una vez por descanso. La primera, en los Terrados; desde entonces, en todas partes |
| De rodillas | 30 ticks intocable, con 1 de vida y cámara libre. Un dash te levanta antes y acaba la protección |
| Ganarte la vida | En los 100 ticks siguientes, un parry, un crítico, un Quiebre o tres golpes acertados curan 8. Si no, sigues con 1 |
| No salva de | Caídas, lava, vacío, `/kill` |
| Orden | Tótem, Rescoldo, muerte |

El tótem se mira antes del aviso de muerte (`LivingEntity.hurt`, sources.jar). El Rescoldo cancela ese aviso con prioridad normal; la lápida y la revancha lo escuchan en la última (leído) y no se enteran.

Se ve una brasa en el pecho y suena `RESPAWN_ANCHOR_DEPLETE`; al ganarte la vida, `BEACON_ACTIVATE`.

### Tajo pendiente [E4]

- **Colgar:** tu tercer golpe de cadena, **a compás y sin tocar a nadie,** queda en el aire donde pasó la hoja. Es gratis. Con la Última Hoja o el Filo arcano, su corte vuela como hoy y el tajo se cuelga igual.
- Duran 200 ticks. Caben tres; el cuarto borra el más viejo.
- **Soltar:** crúzalo con un dash, a 1 bloque. Vuela 6 bloques hacia donde va tu dash, a 1 por tick, con 1,2 de ancho.
- **Daño:** ×0,8 y 10 de postura. Sobre un mismo enemigo, el segundo hace la mitad y el tercero un cuarto: ×1,4 en total.
- Se ve una luna clara y quieta. `AMETHYST_BLOCK_CHIME` al colgar, `TRIDENT_RIPTIDE_1` al soltar.

### Muda [E4]

Un **paso justo** deja tu figura de ceniza 40 ticks. Los comunes la atacan y su sospecha va a ella (`Awareness.suspect`, Parte 2). Un duro la mira 8 ticks; un jefe, nunca; los Quietos, siempre. Una cada 100 ticks. Suena `SOUL_ESCAPE`.

### Lejanía abierta [E4]

Lejanía es el hechizo que detiene todo a tu alrededor. Con este don, al soltarlo, hasta 12 proyectiles salen hacia tu mira a 1,6 por tick, con el 70 % de su daño y a tu nombre. Cuesta 15 de esencia; sin ella caen, como hoy. Un mismo enemigo recibe tres como mucho por suelta.

### Al blanco [E5]

Si te elegiste a ti al descansar, mantener **R** 8 ticks con tres marcos blancos te enciende 200 ticks: estamina y esencia no bajan. Recargas y daño no cambian.

- **Se apaga** si pasas 20 ticks sin un Acto (sección 6) ni moverte 1,5 bloques, y al morir, descansar o cambiar de lugar.
- Mientras dura no ganas marcos y tu bulto no baja de 1 (Parte 2): se te ve.
- Filo y manos blancos. `BEACON_POWER_SELECT` al empezar, `BEACON_DEACTIVATE` al acabar.

### Golpe aprendido [E6]

Despedir a uno de estos cambia tu crítico **hasta que despidas a otro.** Al descansar puedes volver al tuyo. Mismo costo, contacto, postura y daño total.

| Despides a | Tu crítico pasa a ser |
|---|---|
| Caballero rúnico | Estocada de 5 bloques por 0,9 |
| Mellado | Tres cortes de un tercio, cada 5 ticks, avanzando 3 bloques |
| Ayer | El 75 % en el contacto; tu eco da el 25 % restante 10 ticks después |

## 2. Calor y marcos blancos [E3]

**Marcas:** la racha de hoy, sin cambios: tres golpes seguidos la llenan y 40 ticks sin acertar la borran (leído). **Marco:** el borde de una marca. El blanco se queda aunque la marca se vacíe.

**Un marco se gana así:** usas **dos familias distintas** y, antes de 120 ticks, tu crítico o Quiebre acierta. La primera familia dibuja medio borde; la segunda lo completa en gris; el remate lo vuelve blanco. Con las tres familias, ese remate da **dos** marcos. Espada y movimiento bastan.

| Familia | Vale |
|---|---|
| **Paso** | Paso justo o Estribo; acertar con golpe de dash, rodar, deslizar, aire, pared, cuello o picada |
| **Acero** | Parry; acertar con cadena, respuesta, cargado o Tajo pendiente |
| **Magia** | Hechizo que hiere, empuja, para o devuelve; soplar que ciega |

- El remate no cuenta para ninguna familia. Valen enemigos distintos.
- **Un mismo enemigo paga una vez cada 200 ticks.** En un duelo, tres marcos piden al menos 20 segundos; con las tres familias, 10. Un poste no paga. Con un aliado de la Llamada presente, tampoco.
- **Se pierden** al morir, descansar, desconectarte o tras 6000 ticks sin ganar ninguno.
- Cada marco suena `NOTE_BLOCK_BELL`, a tono 1,0 · 1,2 · 1,5.

**R con tres marcos:** la Cadena de brasa sale al soltar antes del tick 8; a los 8 empieza la Llamada o Al blanco. Con menos de tres, la Cadena sale al pulsar. El brazo se levanta en el acto.

## 3. El arma despierta

**El grado es tuyo, no del arma.** Cada uno llega al vencer a un jefe, sin pagar nada, y vale para toda arma de combo que empuñes.

| Grado | Da |
|---|---|
| **1** [E3] | El **cuarto golpe.** Además, el arma sube 1 de base, sin pasar de espada 7,5 · mandoble 10 · dagas 5,5 · hacha 10 · lanza 8. Una que ya esté por encima se queda igual |
| **2** [E4] | **Tu cuarto golpe y tu crítico matan a todo común que toquen,** también a los de los lados. +5 % de daño |
| **3** [E6] | Otro +5 %. El cuarto golpe que acierta devuelve 1,5 de estamina |

**La muerte de un golpe** vale contra enemigos de rango común (Parte 4). No contra jugadores, vecinos ni animales, ni si el golpe te lo paran. Solo cuenta la hoja: las ondas y los cortes que vuelan hacen su daño normal. Se aplica en `LivingDamageEvent.Pre`, después de la armadura (sources.jar).

**El cuarto golpe** sale solo si pulsas a compás tras el tercero. A destiempo empieza la cadena, como siempre. Celda como en el núcleo: `aviso/activo/recuperación·enlace ×daño pPostura`.

| Arma | Golpe | Tiempos, daño, postura | Qué hace |
|---|---|---|---|
| **Espada** [E3] | Media luna | 4/2/7·12 ×1,45 p16 | Arco de 200°, avanza 1,5 |
| **Mandoble** [E3] | Ola | 8/2/11·16 ×1,55 p28 | Onda de 3 bloques que tumba 20 ticks a comunes |
| **Dagas** [E3] | Cruce | 3/2/4·8 ×1,15 p10 | Atraviesas y quedas a 1,2 de su espalda, si cabes: cobras su 25 % |
| **Hacha** [E4] | Arranque | 6/2/10·16 ×1,25 p40 | Baja la guardia del rival y no sube en 40 ticks |
| **Lanza** [E5] | Pértiga | 5/2/6·12 ×1,00 p12 | La clavas y te lanza 2,5 arriba, con cadena de aire libre |

Frente a la cadena a compás, el daño por segundo cambia entre −4 % y +5 %: ganas efecto, no números.

**Cómo se guarda y se ve.** El grado va en tu ficha. Al empuñar un arma, el servidor le escribe el tuyo en un componente, `doomforge:awakening`, en el mismo aviso con el que hoy corrige el nombre del temple (`LivingEquipmentChangeEvent`, leído). Prestada a un amigo, toma el suyo. El porcentaje se suma al del temple por el camino de hoy (`ItemAttributeModifierEvent`, leído). Una veta de luz recorre el filo.

Al ganarlo suena `SMITHING_TABLE_USE`. Con un jefe apagado en la configuración, su grado llega en el descanso siguiente.

**Armas de guardián** [Después]. *Juramento:* la Media luna sale también tras la respuesta, sin compás. *Aguja velada:* el Cruce deja una Muda. *Rompeyunques:* la Ola corre 8 bloques. *Última Hoja:* la Media luna deja un Tajo pendiente.

## 4. Ocho nodos en ocho Nudos

Un **Nudo** es una maraña de luz que se corta con tres golpes distintos. Cada uno de estos ocho **enseña una jugada que une dos cosas que ya sabes.** Al cortarlo es tuya para siempre y la usas para salir. Dónde está cada uno y cómo se sale, en la Parte 6.

| Nudo | Nodo | Pide | Regla exacta |
|---|---|---|---|
| **Del Rebote** · Remanso [E4] | Repique | Doble salto | Parry en el aire: 0,6 hacia arriba, unos 2,4 bloques, y recuperas el doble salto. Una vez por golpe parado |
| **De los Dos** · Remanso [E4] | Caída doble | Golpe callado | Al matar desde arriba cae también, sin descubrirte, el común más cercano a 3 bloques |
| **De los Cinco** · Remanso [E4] | Reguero largo | Golpe callado | Cinco muertes, no tres |
| **De las Flechas** · Remanso [E4] | Filo que devuelve | Égida | Tu tercer golpe devuelve hacia tu mira, a media velocidad, los proyectiles de su arco. Un tick de margen a cada lado del contacto |
| **Del Corro** · Remanso [E4] | Quiebre encendido | Repulsión y Quiebre | En su contacto sale una Repulsión gratis y sin recarga: 5 bloques, sin tocar al roto |
| **De la Terraza** · Terrados [E4] | Vuelo rasante | Manto de ceniza | Mayús planeando: avance de 0,42 a 0,80 y caída de 0,12 a 0,60. Al soltar remontas el 60 % de lo bajado, 4 bloques como mucho. 2 de estamina |
| **Del Cráter** · Valle [E4] | Retroceso | Repulsión | Repulsión en el aire con una superficie a 3 bloques en la mira: te lanza al revés a 1,1 (0,9 en vertical). Paga la Repulsión. Una vez hasta tocar suelo |
| **De la Galería muda** · Veta [E6] | Paso hueco | Golpe callado | Dash y caídas de hasta 8 bloques, sin ruido |

Si no tienes lo que pide, el nodo **duerme** hasta que lo tengas; también si vuelves a fundir. Nunca se borra. Sin sombra en el servidor (`stealth.world = OFF`), los tres que piden Golpe callado duermen, sus Nudos dan un adorno y la lección 9 no se ofrece.

## 5. Curva de daño y vida

**Tu vida es 20 siempre.** Lo que crece es cuánto tumbas de un golpe.

*Justa:* la Última Hoja (8,5, leído) al +1 en III, +2 en IV, +4 en V y +5 en VI. *Al tope* es +5 desde el principio. Todo jefe nuevo se simula con las dos.

| Momento | Grado | Arma ×1: justa / al tope | Espada a compás, daño por segundo | A un común de 24 a 28 de vida lo tumban |
|---|---|---|---|---|
| Primer zombi | – | 6, de hierro | 13,0 | – |
| Guardianes, Vhal | – | 7,5 / 10,5 | 16,2 | 4 o 5 golpes |
| II | – | 8,5 / 11,9 | 18,4 | 4 o 5 golpes |
| III | 1 | 9,2 / 11,9 | 20,7 | 4: el último, el cuarto golpe |
| IV | 2 | 10,3 / 12,3 | 23,1 | **Un crítico o un cuarto golpe, a todos los que toque** |
| V | 2 | 11,6 / 12,3 | 26,2 | Igual |
| VI | 3 | 12,7 / 12,7 | 28,7 | Igual |

Daños sin armadura enemiga y con el arma justa. De la Última Hoja recién ganada a la acabada, +50 %.

**Límites de lo nuevo.** El valor de cada enemigo, en la Parte 4.

| Rango | Vida | Un golpe suyo, sin armadura | Un golpe tuyo |
|---|---|---|---|
| Común | 40 como mucho | 3 a 8; el Cirio lancero, 12 | Sin tope |
| Duro | 56 a 110 | 4 a 11 | Sin tope |
| Jefe | Lo que pidan sus tiempos | 6 a 15 | Con tope (Parte 4) |

1. **Moverse bien paga.** Un jefe nuevo cerrado solo recorta la cadena a destiempo (Parte 4). Los golpes a compás y los de movimiento entran enteros, y su vida se calcula sobre eso.
2. **Piso contra armaduras exageradas.** Un golpe de un enemigo de la saga quita al menos, de tu vida máxima: común 5 %, duro 8 %, jefe 12 %, jefe en rojo 18 %. Va en `LivingDamageEvent.Pre`. Si lo cubres, lo paras o lo atraviesas con dash, el golpe se cancela antes (leído) y no hay piso.
3. **Lo que existe hoy** conserva su vida, su daño y sus topes; sin piso.

Con vesperita aguantas 6 golpes de 8, 4 de 11 y 3 de 14; con hierro, 4, 2 y 2.

### Recetas

Sin metales ni armaduras nuevas. Templar sigue igual: 15 lingotes de vesperita hasta +5 (leído).

| Pieza | Receta |
|---|---|
| **Asidero** ×4 [E2] | 3 hierro y 1 palo, sin forma |
| **Ancla de brasa** ×2 [E5] | 3 hierro y 1 cadena, sin forma. Las seis primeras te las dan |
| **Lanza** [E5] | 1 lingote de vesperita y 2 palos en diagonal. Base 7 |

## 6. Cómo se enseña

### Actos [E1]

Un aviso único del servidor dice quién hizo qué, a quién, en qué tick y si fue útil. De él beben lecciones, consejos, Calor, Nudos y Escarmiento. `ON_BEAT` marca los golpes a compás.

- **Golpes:** `CHAIN DASH ROLL SLIDE LIFT AIR SLAM PLUNGE WALL NECK ANSWER CHARGED CRITICAL BREAK SILENT HUNG FOURTH`
- **Hechizos:** `BOLT REPULSION AEGIS FARNESS CONVERGENCE EDGE BLOW`
- **Cuerpo y defensa:** `STEP JUST_STEP TUMBLE GLIDE GUARD PARRY JUST_PARRY COVER FAREWELL LAND`, y los de la Parte 2.

`Acts.favourite(player)` da la jugada con más aciertos útiles en los últimos 6000 ticks.

### El Yunque Chico [E1]

Una sala dentro del fuego, de 24 bloques, para ti solo. Se entra con **«Probar»** desde un nodo del árbol, el cuaderno, una fragua o un fuego de paso, sin nadie en Pelea contigo. Sirve para **las doce lecciones** y para **probar cualquier nodo antes de comprarlo,** contra el **Molde,** el muñeco de ceniza que entrena.

| | |
|---|---|
| Daño y barras | Reales, y llenas entre intentos. El daño se detiene en medio corazón y el paso recomienza |
| Objetos | No se gastan ni se rompen; lo que tires vuelve a ti. Sin arma de combo, se te presta una de madera. Marcos y logros no cuentan |
| Lo que no tienes | Prestado: todo el mod pregunta en `Abilities.has` (leído) y `Gifts.has` |
| Salir | Vuelves donde entraste, también si te desconectas: pisar el borde, o «Salir» en el menú de pausa (`ScreenEvent.Init.Post`, sources.jar). **Mayús no saca:** allí rueda |

El Molde gira la muñeca antes de cada lección y una sombra hace la jugada delante de ti. El Ascua dice dos palabras, si la llevas; las teclas, un texto neutro.

### Las doce lecciones

Entre paréntesis, ticks de aviso. Al cumplir cada paso, `ANVIL_USE` agudo y chispa.

| # | Lección | Paso 1 | Paso 2 | Paso 3 |
|---|---|---|---|---|
| 1 | **Compás** [E1] | Tres golpes seguidos | Dos a compás en una serie | Dos series enteras |
| 2 | **Dash y su golpe** [E1] | Cruza un hueco de 4 | Dash y clic: acierta | A través de un tajo (22), y golpe |
| 3 | **Rodar** [E1] | Golpe, y rueda | Bajo un barrido alto (22) | Bajo el barrido, y golpe de rodar |
| 4 | **Parry y parry justo** [E1] | Para uno (22) | Dos de tres (14), uno justo | [E3] Martilleo: para los tres impactos (12) y contesta |
| 5 | **Crítico y Quiebre** [E1] | Tres marcas, y mantén | Parry, y un clic al abierto | Rompe su postura, y mantén |
| 6 | **Levantar y aire** [E2] | Clic y Espacio | Dos golpes en el aire | Levanta, dos golpes y azote |
| 7 | **Paso justo** [E2] | Con el golpe encima (22) | Igual (14) | Hacia una estocada roja (20), y crítico |
| 8 | **Los tres rojos** [E2] | Estocada: dash hacia ella | Barrido al ras: **solo saltar** | Agarre: dash hacia fuera |
| 9 | **Golpe callado y Reguero** [E2] | Por la espalda | Desde arriba | Tres seguidos |
| 10 | **Estribo y pared** [E2] | Corre la pared y salta | Golpe de pared | Pisa al Molde, y picada |
| 11 | **Calor y Llamada** [E3] | Un golpe de dash y un crítico: marco blanco | Con tres marcos, mantén R | Crítico en el hueco que te abren |
| 12 | **Parar por otro** [E5] | Ponte delante: se enciende el hilo | Parry (20) | Llega con dash, y parry (14) |

- **Ninguna da poder** ni obliga. «Ya lo sé» la da por hecha.
- **Se ofrecen, no se imponen:** una por descanso y dos veces cada una en toda la partida; ninguna en los primeros 30 minutos, que enseñan jugando. Motivos: tres muertes ante el mismo rival, ocho guardias a destiempo de diez, o 20 minutos sin usar un don.
- **Un solo motor** para todas:

| Fallos en un paso | Pasa |
|---|---|
| 3 | La sombra repite y sale **una** causa: «Pronto», «Tarde», «Lejos» o «Sin estamina» |
| 6 | El aviso dura 6 ticks más, o el hueco mide un bloque menos, sin decirlo. **La ventana del parry nunca cambia** |
| 10 | «Dejémoslo por hoy.» El paso queda guardado |

- **Tira del momento justo,** solo aquí, en compás, parry y paso justo: tu pulsación y la ventana.

### Todo lo demás, un consejo

Una línea de 60 letras como mucho, **una vez por jugador,** la primera vez que hace falta. Amplía `Hint`, que hoy da siete (leído). Las teclas son las que tengas puestas. Espera 80 ticks de calma, salvo los marcados con •, que salen en el acto.

| Cuándo | Consejo |
|---|---|
| **[E1]** Primera chispa del Ascua | La marca azul es a donde fue. [M] agranda el mapa. |
| Primera espada | [Clic] encadena. Pulsa otra vez cuando brille el filo. |
| Primer golpe recibido | [Clic der.] te cubre. Justo antes del golpe, lo devuelve. |
| Primera racha llena • | Tres marcas: mantén [Clic] y saldrá el crítico. |
| Herido, con frasco | Con el frasco en la mano, mantén [Clic der.]: te cura. |
| Primera Bruma | Aquí se te acaba el aire. Sube, sal o pon un farol. |
| Primera fragua | Descansa aquí: cura, llena el frasco y gasta chispas. |
| Cornisa | [Espacio] junto a un borde: te cuelgas. Mantenlo: subes. |
| Muro bajo | Corriendo, [Espacio] ante un muro bajo: lo pasas. |
| Primer enemigo de espaldas • | No te ha visto. Acércate por detrás y pulsa [Clic]. |
| Primera muerte callada • | Otro clic, ya: vuelas al siguiente. |
| Aliento | [G] sopla. Mantenlo y nadie oirá tus pasos. |
| Primer hechizo | [X] y [C] lanzan los dos que elijas al descansar. |
| Primer barranco | [Mayús] justo antes del suelo: caes rodando. |
| Hueco bajo | Corriendo, [Mayús]: te deslizas por debajo. |
| Guardia en la puerta • | Quieto y en guardia. Espera su golpe y páralo. |
| Primera arma que templar | Pide vesperita: búscala por debajo de la altura 16. |
| **[E2]** Agachado, con aliento | Agachado, [G] silba: el más cercano viene a mirar. |
| Agachado en un borde | [Espacio] mirando fuera: te descuelgas. |
| Primer asidero | Colgado, [Espacio] hacia otro asidero: brincas. |
| Mantienes clic sin Calor lleno | Mantén [Clic] tras un golpe: lo cargas. Suelta y sale. |
| Primera ceniza de un rival | Mantén [Clic der.] ante su ceniza para despedirlo. |
| **[E3]** Rescoldo • | Aún no. Para, remata o acierta tres golpes: vuelves. |
| Salto al cuello | Salta de la pared y pulsa [Clic]: le caes encima. |
| Estribo sobre un barrido | Te barre los pies: [Espacio], y písalo. |
| Grado 1 | A compás tras el tercero: tu hoja tiene un golpe más. |
| Primer garfio • | Ese garfio te arranca del muro. Páralo o suéltate. |
| Primer enemigo que aprende • | Ya conoce ese truco. Haz otra cosa. |
| **[E4]** Tajo pendiente | Ese corte sigue ahí. Crúzalo con un dash. |
| Muda | Esquiva en el último instante y dejas un cebo. |
| Lejanía abierta | Lo que paras en el aire sale hacia donde miras. |
| Primer Quieto • | Solo ven lo que se detiene. No te pares. |
| Primer Remanso | Aquí, quieto no te recuperas. Muévete o pega. |
| Primer Nudo • | Córtalo con tres golpes distintos. |
| Grado 2 | Tu crítico y tu cuarto golpe ya tumban a cualquier común. |
| **[E5]** Cadena de brasa | [R] te lleva al ancla o trae hacia ti a un ligero. |
| Primer Apagador • | No viene a por ti: va a tu fuego. |
| Al blanco | Elígete al descansar. Con tres marcos, mantén [R]. |
| **[E6]** Primer Ayer • | Repite tu último ataque. Tú eliges cuál. |
| Golpe aprendido | Tu crítico es ahora su golpe. Despide a otro y cambia. |

Cada nodo del árbol ya trae su línea (`ability.doomforge.<nombre>.about`, leído).

**En pelea** [E2], un solo icono junto al enemigo: la respuesta a cada rojo, violeta u onda, hasta que la aciertes 3 veces. Opción: nada, primeras veces, siempre.

### Hoja *Golpes* del cuaderno [E3]

Las nueve secuencias del núcleo, los ocho nodos y diez enlaces: pared → cuello, cuello → Estribo, Estribo → picada, rodar → espalda, parry → respuesta → parry, Muda → espalda, tajo → dash, Cadena → golpe, Reguero → crítico, Llamada → crítico. Gris: tienes las piezas. Naranja: hecho. Verde: contra un rival. Nunca da poder.

**Árbol animado** [Después]: tu personaje hace la jugada del nodo que miras (`InventoryScreen.renderEntityInInventory`, sources.jar).

## 7. Casos raros

| Caso | Qué pasa |
|---|---|
| Mundo viejo | Lo que ya usabas no se ofrece como lección |
| Varios jugadores | Dones, grados, nodos, marcos y tajos son de cada uno; solo tú sueltas los tuyos. Cada uno tiene su sala del Yunque |
| Mueres | Pierdes marcos y tajos. Lo demás, nunca |
| `progress.enabled` apagado | Hoy da toda habilidad (leído); también dones, nodos y grado 3 |
| `lessons.enabled` apagado | Sin lecciones ni ofertas; «Probar» y los consejos quedan |
| `saga.gifts.<nombre>` apagado | Ese don no se da, no se enseña y no se dibuja |
| Creativo | Nada cuesta y el Rescoldo no salta. El botón de darlo todo incluye dones, nodos y grado 3 |

## 8. Cómo se comprueba

Cada escena lleva la etiqueta `poder` y la de su capítulo.

| Escena | Demuestra |
|---|---|
| `gift_<nombre>` | Cada don hace lo escrito; el árbol sigue en 30, 27 y 3. Rescoldo: una vez por descanso, sin lápida al salvarte; tótem y vacío, en su orden |
| `heat_frames` | Una familia, ninguno; dos, uno; tres, dos; un poste, ninguno; pago y devolución |
| `hung_cut` | Solo cuelga el tercero a compás que no toca; mantener nunca; tres sobre uno, ×1,4 |
| `awaken_<arma>` | Sale a compás y no a destiempo; el grado sigue a quien empuña; daño ×1,5 de la base como mucho |
| `one_blow` | Grado 1, un común sobrevive; grado 2, caen los cinco del arco; duro, jugador y vecino, no |
| `knot_<nodo>` | La regla exacta; volver a fundir lo duerme |
| `damage_floor` | Netherita con Protección IV recibe el piso; lo de hoy no cambia |
| `lesson_<número>`, `lesson_engine` | Cada una, bien hecha. **Una sola vez para todas:** fallar 3, 6 y 10, borde, menú, desconexión, dos idiomas a 320×240 |
| `tips` | Cada consejo sale una vez y cabe |

**El dueño juega antes del arte:** Media luna y marcos en la Arena [E3]: ¿buscas el compás para verla salir?, ¿entiendes qué te falta? Al cerrar E4, diez comunes con el grado 2: ¿te sientes poderoso? **Alguien que nunca jugó,** 20 minutos sin ayuda [E1]: ¿aprende?

## 9. Con las otras partes

| Parte | Le doy | Me da |
|---|---|---|
| Todas | `Gifts.has`, `Gifts.give`, `Nodes.has`; `Acts.on(player, Act)`, `Acts.favourite(player)` | – |
| 1 | `Lessons.count(player)`, para que el Ascua cuente | Sus dos palabras por lección |
| 2 | Recetas de asidero y ancla | `Awareness.suspect`, `Awareness.inFight` |
| 4 | Límites y piso; arma por capítulo | Rango y tope de cada enemigo; piezas de golpe para el Molde |
| 5 | `Heat.payFrames()`, `returnFrames()`; `Open.set(enemigo, ticks, porParry)` | Elección al descansar |
| 6 | `caughtUp(player)`: hizo o saltó la última lección ofrecida | Nudos, salas del Yunque, ficha: dones, nodos y **grado** en `gifts`; `lessons` |
