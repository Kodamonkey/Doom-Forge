# El cuerpo y el impacto

> **Manda `nucleo.md`.** Este anexo guarda poses, medidas y razones. Donde difiera (entregas, pausas, orden de construcción), vale el núcleo. Los tres gestos de la Arena A están en `nucleo-arena.md`.

Diseño, sin código. Cómo se articula el personaje, cómo pega mientras corre, cuelga o rueda, y cómo se nota cada golpe. Se apoya en `anexos/seam-movimiento.md` (posturas) y `anexos/duelo-y-habilidades.md` (Entradas, Quiebre, Martilleo).

**Certeza.** "Hoy" está **leído** en el código o **medido** sobre los clips que ya existen con un script de solo lectura (`medidas-cuerpo/medir.py`). Lo marcado *sources.jar* coincide con las fuentes de NeoForge 21.1.268. Todo lo nuevo es **propuesta, sin comprobar en el juego**. Las diez poses de la sección 5 sí se calcularon y se dibujaron con un esqueleto de prueba (`medidas-cuerpo/poses-1.png` a `poses-3.png`); eso comprueba alcance y ángulos, no el dibujo real del mod.

**Palabras.** *Tick*: 1/20 de segundo. *px*: un dieciseisavo del modelo; un bloque son 17,07 px. *Clip*: una animación guardada como poses clave. *Pose clave*: el cuerpo en un tick exacto. *Contacto*: el tick en que el golpe hace daño. *Aditivo*: un giro que se suma a la pose sin reemplazarla. *Empuñadura*: el giro del arma dentro de la mano.

**Ángulos.** Grados (x, y, z) como en los clips de hoy. x negativo lleva el brazo o la pierna adelante; en el tronco, x positivo inclina adelante. y positivo gira a la derecha. z positivo abre hacia la derecha.

---

## 1. Las seis decisiones

1. **Se parte el tronco en cintura y pecho, y el arma gana una muñeca.** Es lo que más se nota y lo que hoy falta en cada tajo.
2. **El cuerpo se compone por capas.** Las piernas y la cadera las manda la postura; el tronco y los brazos, el golpe. Así se puede pegar en cualquier movimiento.
3. **Ninguna pose salta.** El fundido de 1 tick se cambia por una mezcla que conserva posición y velocidad.
4. **La pausa del golpe es solo dibujo.** Nunca detiene el reloj del combo, el movimiento, los botones ni el servidor.
5. **La cámara nunca sigue al cuerpo.** El cuerpo rueda y la vista no.
6. **Ningún número de daño, alcance o tiempo cambia.** El tick de contacto de hoy es sagrado: la animación se adapta a él.

---

## 2. Qué hay hoy

| Pieza | Hoy | Problema |
|---|---|---|
| Articulaciones | 11 partes: raíz, cabeza, tronco, brazos, antebrazos, muslos, espinillas | Tronco de una pieza; arma pegada al antebrazo; pies rígidos |
| Capas | Un clip por jugador, más un bucle guardado | Un tajo borra el planeo; con las posturas nuevas pondría el cuerpo de pie en plena pared |
| Tajo caminando o en el aire | Pierde el giro de cadera y las piernas; queda solo el tronco (34° como mucho) | El golpe pierde la fuerza justo cuando te mueves |
| Entrada de un clip | Fundido recto de 1 tick; salida de 3 | De reposo al tajo 1, el antebrazo recorre **162°** en ese tick |
| Orden del tajo 1 | Cadera, tronco, brazo y antebrazo alcanzan su máximo **en el mismo instante** (tick 2,9) | No hay latigazo: todo gira como un bloque |
| Velocidad del tajo 1 | Cadera 54, tronco 96, brazo 158, antebrazo 279 grados por tick; punta 89 px (5,2 bloques) por tick | La velocidad está bien; falta escalonarla |
| Pie apoyado | Resbala hasta 8,4 px por tick en los tajos y 11,2 en el crítico | Da el paso arrastrando el pie |
| Cintura | Se abre hasta 2,7 px entre tronco y piernas (tajo 2) | Se ve el corte |
| Pausa al golpear, estela, campo de visión | No existen | El golpe no pesa |
| Cámara | Solo la picada (5° en 7 ticks) y la sala de Vhal | |
| Silbido del arma | Suena en el tick del contacto | Tapa el impacto en vez de anunciarlo |
| Enemigo golpeado | Se pone rojo y retrocede; el cuerpo no reacciona | Parece un poste |
| Reposo con arma | La pose de Minecraft, igual con todas | Sin personalidad |
| Clips por arma | Los mismos tres tajos, estirados en el tiempo; las dagas usan una sola mano | Tres armas, una sola forma de moverse |

**Funciona y se queda:** la marcha calculada por pasos (`Gait`), el recorte de extremidades (`Limb`), los clips en JSON, el estiramiento de cada clip hasta su contacto (`TimeWarp`) y las manos con dedos de los hechizos.

---

## 3. Articulaciones nuevas

| Articulación | Cómo | Límites | Con el modelo | Con la armadura | Tamaño |
|---|---|---|---|---|---|
| **Cintura y pecho** | El tronco se corta a 6 px con la técnica de `Limb`. El campo `body` sigue siendo el pecho; el abdomen cuelga de él | Por pieza: giro 20°, adelante 25°, atrás 15°, lado 12° | 2 cajas y un relleno por capa | Peto y pantalón usan el mismo corte. Una armadura de otro mod queda entera y sigue al pecho (hasta unos 2 px fuera de sitio) | **M** |
| **Hombros** | Se mueve el punto de giro del brazo; no se corta nada. El formato ya admite desplazamientos y nadie los usa | 1,5 px en cualquier dirección | Nada | Lo sigue sola | **S** |
| **Muñeca** | Gira **lo que sostiene la mano**, no la mano. Se aplica en `translateToHand` | Cabeceo de −35 a +95; lado 35 | Nada | Nada. Filo arcano y segunda daga la siguen, porque pasan por el mismo sitio | **S** |
| **Pies** | La espinilla se corta en 4 + 2 px; solo cabeceo | De −35 a +35 | 1 caja y un relleno por capa | Botas y pantalón con el mismo corte; riesgo de parpadeo en la bota | **M** |

**Por qué el límite de la muñeca es tan amplio.** Hoy la hoja sale perpendicular al antebrazo: con el brazo estirado al frente, apunta al techo. Para que apunte al enemigo hay que girarla unos 80 a 95°. En una persona eso se reparte entre muñeca y agarre.

**Reparto automático del tronco.** Los clips viejos tienen un solo giro de tronco: 45 % va a la cintura y 55 % al pecho. Nada se rompe mientras se rehacen.

**Hombro automático.** Con el brazo por encima de 90° sube hasta 1,2 px; al estirar al frente avanza 1 px; al llevar el codo atrás retrocede 1 px. Un clip puede añadir el resto.

**Costo total:** unas 18 cajas más por jugador sin armadura y 36 con ella. Es despreciable.

**Fuera:** cortar la mano, dedos en tercera persona, columna de tres piezas y capa de tela en dos partes. La capa sigue al pecho, como hoy al tronco, con un tope de ángulo por postura.

---

## 4. Las capas

De abajo hacia arriba. Cada una recibe la pose anterior y la modifica.

| Capa | Qué pone | Hoy |
|---|---|---|
| 0. Locomoción | Marcha, carrera, aire | Existe |
| 1. Postura | Colgado, pared, deslizarse, planeo, rodar, dash | Solo planeo y dash, como clips que ocupan todo |
| 2. Guardia de arma | Reposo de pelea de cada arma (sección 9) | No existe |
| 3. Acción | Tajo, guardia, parry, hechizo | Existe; pisa a la 1 |
| 4. Aditivos | Inclinación al acelerar y girar, respiración, puntería | Solo la respiración de la guardia |
| 5. Reacción | Golpe recibido, retroceso, aterrizaje | Solo el aterrizaje |
| 6. Ajuste final | Pies al suelo, mano fija al borde o a la pared, límites de cada articulación | Solo pies, en suelo plano |

**Aditivos, con sus topes:**

- Inclinarse al acelerar o frenar: 10° en 4 ticks, repartidos entre cadera (40 %) y pecho (60 %).
- Ladearse al girar corriendo: 1° por cada 3° por tick de giro; tope 8°.
- Puntería: el pecho toma el 40 % de lo que miras arriba o abajo (tope 20°) y los brazos el resto. Hoy el tajo no sube ni baja con la mira.

### 4.1 Quién manda en cada parte

| Postura | Piernas y cadera | Tronco | Brazo del arma | Otro brazo | El golpe se ve |
|---|---|---|---|---|---|
| Quieto | Golpe | Golpe | Golpe | Golpe | Completo, con paso |
| Correr | Marcha | Golpe + la mitad del giro de cadera | Golpe | Golpe al 60 % | Tajo cruzado sin perder zancada |
| Aire, doble salto | Aire, rodillas recogidas | Golpe + la mitad del giro de cadera | Golpe | Golpe | Las piernas giran al revés que el pecho |
| Dash | Dash | Golpe | Golpe | Dash | El arma sale mientras el cuerpo sigue lanzado |
| Deslizarse | Postura | Golpe al 70 % | Golpe | Mano en el suelo | Barrido bajo |
| Pared | Marcha sobre la pared | Golpe al 60 %, siempre hacia fuera | Golpe | Toca la pared | Tajo hacia fuera |
| Colgado | Postura, con balanceo de 6° | Golpe al 70 % | Golpe | **Fija al borde** | Tajo abierto a una mano |
| Planeo | Postura | Golpe al 50 % | Golpe | Ala | Tajo de pasada; el ala no se cierra |
| Rodar | Postura | Postura hasta el tick 7; después golpe | Recogido hasta el tick 7; después golpe | Igual | Sale ya encadenado, sin ponerse de pie |
| Picada | Clip propio, como hoy | | | | Sin cambio |

- **El arma pasa por la mira.** El daño sale de donde miras, así que el pecho deshace parte de la inclinación de la postura: 60 % en pared, 50 % deslizándose, 40 % planeando.
- **Si la mano fija es la del arma,** golpea la otra solo con dagas. Con espada o mandoble, el personaje cambia de mano fija en 3 ticks al colgarse: el arma queda siempre libre.
- **Orientación del cuerpo.** Hoy `BodyFacing` gira el cuerpo hacia la mira en cada tick. En pared y colgado el cuerpo mira según la pared y el pecho aporta hasta 40° hacia la mira.
- **Dónde vive.** `PoseComposer` y `Skeleton` en `anim.core`, sin nada de Minecraft: reciben tiempos y devuelven la pose. El juego, la estela y las pruebas usan el mismo cálculo.
- **Red.** La postura viaja una vez, al empezar y al terminar. La acción sigue en `PlayerAnimPayload`. Las poses no se envían.

---

## 5. Peso: reglas para las poses clave

| Regla | Número |
|---|---|
| **Cadera primero** | Velocidad máxima de cada pieza antes del contacto: cadera 1,2 ticks; cintura 0,9; pecho 0,6; brazo 0,35; antebrazo 0,15; muñeca 0. Hoy todas en 0,1 |
| **Anticipación** | Del 35 al 50 % del tiempo hasta el contacto. Algo se mueve en la primera imagen tras el clic |
| **Exagerar hacia atrás** | El arma empieza entre 100 y 150° antes de donde impacta |
| **Contacto con el brazo casi estirado** | Codo entre −25 y −45. Nunca recto, nunca más doblado |
| **Arcos** | La punta va en curva: entre dos claves separadas más de 70° hay una intermedia |
| **Seguir de largo** | Tras el contacto el arma recorre entre 50 y 80° más, frenando 2 a 3 ticks |
| **Llegar a destiempo** | La mano libre termina 1 tick después del pecho; la cabeza no se retrasa nunca |
| **Peso sobre los pies** | El centro del cuerpo queda entre los pies, más 3 px de margen; pasarse solo si un pie da el paso |
| **Pie apoyado** | Resbala 0,6 px por tick como mucho. Si tiene que moverse, se levanta al menos 1 px |
| **Pesado y ligero** | Mandoble: cadera hasta 3,5 px más baja y salida de 4 ticks. Dagas: 45 % menos de giro de cadera y salida de 1,5 |
| **Final que se puede cortar** | Del contacto en adelante, saltar, dash, guardia o hechizo toman el cuerpo sin esperar el clip |

**El tajo 1 rehecho** (8 ticks, contacto en 3, igual que hoy):

| Tick | Qué pasa |
|---|---|
| 0 a 1,4 | La cadera carga a la derecha; el arma sube por detrás del hombro |
| 1,4 a 1,8 | La cadera ya vuelve; el arma todavía va hacia atrás. **Esto es el latigazo** |
| 1,8 a 3 | Pecho, brazo, antebrazo y muñeca se sueltan en ese orden; el pie derecho pisa en 2,6 |
| 3 | Contacto: pose exacta |
| 3 a 5 | El arma sigue de largo; la mano libre llega tarde |
| 5 a 8 | Vuelve a su guardia. Un segundo golpe puede salir desde aquí sin volver al centro |

### 5.1 Las diez poses clave

Calculadas y dibujadas. "Muñeca" es (cabeceo, lado). "Caer" son los px que baja la cadera. Pies: el que no se nombra está plano.

| Pose | Cadera (x, y, z) y caer | Cintura | Pecho | Brazo del arma, codo, muñeca | Otro brazo, codo | Muslo y rodilla derechos | Muslo y rodilla izquierdos |
|---|---|---|---|---|---|---|---|
| **1. Espada, reposo de pelea** | 3, 18, 0; 0,8 | 4, 4, 0 | 4, 6, 0 | (−20, −33, 29), −65, (19, −2) | (13, 3, −19), −70 | −10, 48; talón 14° arriba | −28, 37 |
| **2. Tajo 1, armado** | −2, 30, 0; 1 | −5, 14, 3 | −6, 18, 4 | (−96, 40, −38), −70, (77, −1) | (12, 1, −62), −65 | −21, 57; talón 10° | −24, 45 |
| **3. Tajo 1, contacto** | 5, −22, 0; 1,8 | 8, −10, −2 | 8, −12, −3 | (−40, 20, 56), −35, (93, −22) | (11, 2, −40), −55 | −40, 64 | 27, 9; talón 34° |
| **4. Mandoble, contacto alto** | 12, −6, 0; 2,8 | 14, −4, 0 | 12, −4, 0 | (−87, −5, 30), −35, (93, −29) | Agarra la empuñadura 3,2 px detrás, −12 | −62, 79 | 28, 19; talón 36° |
| **5. Dagas, contacto cruzado** | 10, 8, 0; 2,6 | 8, 4, 0 | 8, 6, 0 | (−110, −20, 68), −42, (85, −23) | (−49, 8, −8), −55, (63, 2) | −3, 70; talón 46° | −57, 77 |
| **6. Parry, encuentro** | 4, −4, 0; 1,4 | 4, −6, 0 | 4, −8, 0 | (−49, 7, 40), −70, (27, −2) | (−28, 36, −52), −78 | 10, 44; talón 28° | −41, 54 |
| **7. Rodar, ovillo** | 170, 0, 0; sube 6,6 | 24, 0, 0 | 24, 0, 0 | (−62, 14, 12), −105, (60, 0) | (−62, −14, −12), −105 | −118, 128 | −110, 120 |
| **8. Deslizarse, tajo bajo** | −52, 14, 0; 8,6 | 20, −10, 0 | 22, −16, 0 | (−23, −1, 4), −42, (81, −29) | Mano en el suelo, −22 | −42, 32 | −60, 106 |
| **9. Pared a la izquierda, tajo** | 10, 4, −24; sube 0,6 | 2, 8, 10 | 2, 12, 8 | (−41, 25, 38), −42, (80, −2) | Palma en la pared, −106 | 28, 38 | −52, 58 |
| **10. Colgado, tajo a una mano** | −6, 16, 3; sube 1 | 0, 14, 0 | 2, 18, −2 | (1, 39, 59), −39, (95, −11) | Fija al borde, −124 | 8, 20 | −4, 36 |

- **Lo que enseñó dibujarlas.** Con la mano pegada al hombro, el codo del contacto se doblaba a −168°: de ahí sale la regla del brazo estirado. Colgado, el cuerpo tiene que girar hacia el lado del arma; al revés, la mano fija no llega al borde.
- **Altura al colgarse:** los pies quedan 1,58 bloques bajo el borde. `Ledge` debe usar ese número.
- **La pose 8 mide cerca de 1,2 bloques de alto y la caja del deslizamiento, 0,6.** Con menos de 1,2 bloques libres se usa la variante tendida: cadera −80, cintura 6, pecho 8, cabeza 40 adelante. El tajo pasa a ras de suelo.
- **En la pose 7 la cabeza queda metida bajo el pecho.** Un cubo de 8 px no rueda bien; el paso por el suelo dura 2 ticks para que no se note.

---

## 6. Transiciones

**Hoy:** mezcla recta de 1 tick. **Pasa a:** al cambiar de clip se guarda cuánto separa a la pose vista de la nueva y a qué velocidad iba; esa diferencia se apaga con una curva suave. No hay salto ni de posición ni de velocidad.

| Cambio | Ticks |
|---|---|
| A un golpe | 2 (dagas 1,5); siempre termina 0,5 antes del contacto |
| A guardia o parry | 1,5 |
| A dash o salto | 1,5 |
| Entre posturas (pared, colgado, deslizarse, planeo) | 4 |
| Reacción a un golpe | 1 |
| A reposo | 6 |

- De reposo a tajo 1 son 162°. Con 2 ticks el máximo es 152 grados por tick, creciendo desde cero; hoy arranca de golpe a 162.
- Saliendo de la pose 1, que ya está cerca de la carga, la distancia es mucho menor. Por eso la guardia de arma también mejora los golpes.
- Dentro de un clip los ángulos siguen como hoy: el crítico necesita su giro de 360°. Entre capas se usa el camino más corto.
- Un cambio en mitad de otro parte de lo que se ve, no de lo que tocaba.

---

## 7. Impacto

### 7.1 Pausa al golpear

El dibujo del atacante y del golpeado se frena al 10 % y luego corre a 1,5 veces hasta alcanzar su tiempo real.

| Golpe | Quien pega (ticks) | Quien recibe | Alcanza su tiempo en | Recuperación disponible |
|---|---|---|---|---|
| Dagas | 0,5 | 1 | 1,4 | 3 |
| Espada 1 y 2 | 1 | 1,5 | 2,8 | 5 |
| Espada 3 | 1,5 | 2 | 4,2 | 7 |
| Mandoble | 2 | 3 | 5,6 | 7 |
| Crítico (dagas) | 3 (2) | 4 (3) | 8,4 (5,6) | 10 (6) |
| Picada | 2 | 3 | 5,6 | 12 |
| Parry | 2 | 2 | 5,6 | 7 (el clip dura 10 y gira en 2,6) |
| Quiebre | 4 | 6 | 11,2 | 16 |
| Guardia que aguanta | 1 | 1 | 2,8 | – |

- **Una pausa por golpe,** aunque toque a cinco. Si llega otro clic, la pausa se corta y la mezcla sigue desde ahí.
- **Moviéndote,** se frenan tronco y brazos; las piernas siguen, para que no patines.
- **Martilleo:** el parry que no corta la cadena pausa 1 tick, no 2, para no romper el ritmo de 12.
- **Red.** Quien pega lo ve en el acto: su cliente repite el cálculo del arco, solo para el dibujo. Los demás lo sacan del aviso de daño normal de Minecraft, que ya trae atacante y dirección (*sources.jar*). Si llega más de 4 ticks tarde, solo se dibuja la reacción.

### 7.2 El cuerpo golpeado

- **Empuje aditivo** alejándose del golpe: ligero 8°, normal 14°, tercero o mandoble 22°, crítico 30°. Sube en 1 tick y vuelve en 5.
- Vale para cualquier criatura: hoy ya se inclina el cuerpo entero de los modelos desconocidos. En los humanoides reaccionan pecho y cabeza.
- **Si está avisando un golpe, solo el 40 %.** El aviso debe seguir leyéndose.
- Nunca mueve al enemigo ni cambia su caja: eso es del servidor.

### 7.3 Cámara y campo de visión

Un solo sitio suma todos los empujes. **Topes: 2,5° de cabeceo y 1,5° de ladeo; nunca giro horizontal.** Se apaga en 5 ticks y jamás mueve la mira.

| Momento | Cámara | Campo de visión |
|---|---|---|
| Golpe normal que conecta | 0,3° en el sentido del tajo | – |
| Tercero, mandoble | 0,8° | – |
| Crítico | 1,5° | −3 % durante 3 ticks |
| Parry | 0,6° hacia atrás | −2 % durante 2 |
| Guardia rota | 2,5° | – |
| Dash | – | +6 % en 2 ticks, vuelve en 5 |
| Picada (hoy 5° en 7 ticks) | Baja a 2,5° | +6 % al caer |
| Quiebre | 2° | −5 % durante 6 |
| Fallar | **Nada** | – |

- Opciones nuevas junto a la cámara de hombro: "Fuerza de los empujes" (0 a 1; de fábrica 0,6), "Ladeo en pared" y "Estela del arma". Además se multiplican por los ajustes de accesibilidad de Minecraft.
- El campo de visión nunca suma más de un 8 %.

### 7.4 Estela del arma

- Cinta entre el 35 % de la hoja y la punta, calculada por `PoseComposer` cada 0,25 ticks: igual de curva a 30 o a 144 imágenes por segundo.
- Vive 3 ticks. Aparece de 1,5 antes a 1,5 después del contacto. Blanca y tenue; con Filo arcano, su color; el crítico, el doble de opaca.
- Reemplaza el arco de `sweepAttack` en las armas del combo. **En la pausa la estela también se frena.**

### 7.5 Sonido, chispas y polvo

Solo sonidos de Minecraft. Cada golpe pasa de una capa a cuatro:

| Capa | Cuándo | Con qué |
|---|---|---|
| Aire | **1 tick antes** del contacto (hoy encima) | El barrido de hoy, mismo tono por arma, volumen de 0,6 a 0,45 |
| Cuerpo | Al cargar | Lana, volumen 0,15; solo tercero, mandoble y crítico |
| Impacto | Contacto | Carne: golpe fuerte de hoy. Metal: gólem de hierro 0,5 / 1,6. Hueso o piedra: soporte de armadura |
| Cola | 2 ticks después | Solo parry, crítico y Quiebre: yunque 0,2 / 1,8 |

- **Martilleo:** cada parry seguido sube el tono 0,08, con tope de cuatro.
- **Chispas:** guardia 7 y parry 10, como hoy. Se añaden 4 al golpear metal y 14 en el crítico, lanzadas **en el sentido de la hoja**, no en todas direcciones.
- **Polvo** del bloque que pisas: 2 motas por pisada corriendo, 6 en el dash, 10 al aterrizar fuerte, 3 por tick al deslizarte y 2 por pisada en la pared. En lana o nieve, la mitad de sonido.

---

## 8. Primera persona

Hoy solo se dibujan brazo y arma, y casi ningún movimiento tiene versión propia. **No se dibuja el cuerpo entero:** en este modelo el pecho tapa la vista al agacharse. Se ve con manos, sonido y un campo de visión que apenas respira.

| Movimiento | Manos y arma | Cámara |
|---|---|---|
| Correr | El arma se mece 1,5 px al paso | El balanceo de Minecraft, sin sumar nada |
| Dash | El arma se retrasa 3 px y vuelve en 5 ticks | +6 % de visión |
| Salto, doble salto | Baja 2 px al subir, sube 2 al caer | Nada |
| Aterrizar | Baja 4 px en 2 ticks, vuelve en 5 | Cabeceo de 1°; fuerte, 2,5° |
| Rodar | Los antebrazos cruzan la vista 4 ticks; el arma sale por el lado | **No gira.** Baja 0,35 bloques en 3 ticks y vuelve en 5 |
| Deslizarse | Arma baja; la otra mano abajo a la izquierda | Baja con los ojos en 3 ticks, sin ladeo |
| Pared | La mano libre toca la pared cada 5 ticks | Ladeo de 4° alejándose de la pared; entra en 4 ticks; se puede apagar |
| Colgado | Una mano en el borde, el arma en la otra | Nada |
| Subir al borde | Las dos manos empujan abajo | Sube en curva suave, 8 ticks |
| Planeo | Las puntas de ala de hoy, más el arma | Nada |
| Tajos | Los de hoy, con muñeca a destiempo y estela | Sección 7.3 |
| Parry | El arma rebota 3 px hacia ti | 0,6° |
| Golpe recibido | El arma cae 3 px y vuelve en 4 ticks | El sacudón de Minecraft, sin sumar nada |

**Contra el mareo:** nada gira en horizontal, nada se mece solo, nada dura más de 5 ticks salvo el ladeo de pared. Con los empujes a 0 se juega igual: toda la información está también en manos y sonido. Lo prueban al menos dos personas además del dueño, porque una sola no sirve de medida.

---

## 9. Personalidad de cada arma

Hoy todas esperan igual. El **reposo de pelea** entra si hay un rival a 10 bloques o hubo un golpe en los últimos 100 ticks; si no, el reposo tranquilo.

| Arma | De pelea | Tranquilo | Andando | Gesto tras 200 ticks quieto | Tajos propios |
|---|---|---|---|---|---|
| **Espada** | Pose 1: de lado, punta al rival | Punta abajo | A un costado | Gira la muñeca una vez | Diagonal, revés, vertical |
| **Mandoble** | Dos manos junto a la cadera derecha, hoja atrás, cadera 2 px más baja | Punta en el suelo, manos encima | **Al hombro** | Cambia el peso de pie | Barrido ancho, revés desde abajo, vertical (pose 4) |
| **Dagas** | Agachado 2,5 px, manos adelante, la izquierda del revés | Cruzadas a la espalda | Sueltas a los lados | Voltea una | Derecha, izquierda, las dos cruzadas (pose 5) |
| **Mano vacía** | Puños a la altura del pecho | Reposo de Minecraft | Igual | – | – |

- Respiración: 1° de pecho y 0,3 px de hombros cada 40 ticks; con menos del 30 % de estamina, el doble y cada 24.
- **Cambian las formas, no los tiempos ni el alcance.** El cálculo del daño sigue siendo el arco de hoy.
- Las **Entradas** (paso, suelo, aire, acero) son la carga del primer tajo desde otra pose, con el mismo contacto. No son cuatro combos nuevos.

---

## 10. Pies en escaleras y cuestas

Hoy los pies suponen suelo plano: en una escalera uno flota y el otro se hunde.

- El cliente mide la altura del suelo bajo cada pie, para jugadores a menos de 24 bloques.
- Cada pie sube o baja hasta 4 px y la cadera baja hasta 4. Medio bloque son 8,5 px: exigiría bajar la cadera 8,7 px y doblar la rodilla 148°. En ese caso el pie se corre hasta 5 px hacia el apoyo más cercano.
- Al subir medio bloque, el modelo tarda 3 ticks en alcanzar la altura. Solo en tercera persona.
- El tobillo mantiene la suela plana hasta 35°.
- Corriendo se usa el 50 % del ajuste: a esa velocidad no se ve y corregir de más hace temblar.

---

## 11. Qué mide el agente y qué juzga el dueño

| El agente mide | Límite |
|---|---|
| Hueco en cada articulación | 0,5 px (hoy 2,7 en la cintura) |
| Salto de pose entre dos imágenes al cambiar de clip | Nunca más que su velocidad máxima; ninguna velocidad cambia de golpe |
| Velocidad de cada articulación | 300 grados por tick |
| Orden del latigazo | Cadera, cintura, pecho, brazo, antebrazo, muñeca |
| Pose en el contacto | A 2° de la escrita, en las diez posturas |
| Resbalón del pie apoyado | 0,6 px por tick (hoy 8,4) |
| Suela sobre el suelo | De −0,5 a +0,9 px, como hoy; también en escaleras |
| Mano fija al borde o la pared | 0,5 px |
| Hoja dentro del propio cuerpo | Nunca |
| Hoja y mira en el contacto | 10° |
| Cámara sumada | 2,5° y 1,5° |
| Reloj del combo con y sin pausa | Idéntico, tick por tick |
| Con 200 ms de retraso y un segundo jugador | Mismas poses; ninguna pausa tardía |

El agente además mira las láminas: cada golpe en cada postura, de frente, de lado y con armadura.

**Solo el dueño juzga:** si pesa, si es rápido, si cada arma tiene carácter, si la pausa se siente fuerza o tirón, si marea y si suena bien. Se le entrega una lista de cinco minutos por paso.

---

## 12. Orden de construcción

Tamaños: **S** una regla y pocas escenas; **M** como el salto de pared; **L** como el planeo; **XL** un sistema nuevo.

| # | Paso | Tamaño | Depende de | Al terminar |
|---|---|---|---|---|
| 1 | Esqueleto en `core` y las medidas de la sección 11 sobre los clips de hoy | S | – | Los fallos de hoy tienen número en las pruebas |
| 2 | Capas y transiciones | L | 1 | Se pega corriendo y en el aire sin perder la fuerza |
| 3 | Muñeca y hombros | S | 2 | La hoja apunta a donde pega |
| 4 | Cintura y pecho, con armadura y capa | M | 2 | Se acaba el tronco de una pieza |
| 5 | Los tres tajos de espada rehechos y su reposo | M | 3, 4 | |
| 6 | Pausa, cuerpo golpeado, cámara, sonido y polvo | M | 2 | |
| – | **Alto: el dueño juega con la espada.** Nada más se rehace hasta que le guste | | 5, 6 | |
| 7 | Estela | M | 1, 3 | |
| 8 | Mandoble y dagas: tajos y reposos | L | Alto | |
| 9 | Golpe en cada postura, junto con cada movimiento nuevo | L en total, S por postura | 2 y sistema de posturas | |
| 10 | Primera persona de los movimientos | M | 6 | |
| 11 | Pies: tobillo, escaleras y cuestas | M | 1 | |
| 12 | Parry, crítico, rebote y picada con el cuerpo nuevo | M | Alto | |

**En conjunto es XL.** Si hay que recortar, salen en este orden: 11, gestos de reposo, 7. Nunca el 2.

**Riesgos**

- **El paso 2 toca todo lo que ya se ve.** Primero se construye con los clips viejos y se comparan láminas antes y después; solo entonces se añade algo.
- **Armaduras de otros mods** quedan enteras sobre un cuerpo que se dobla. Es así hoy con codos y rodillas.
- **Más golpes por postura multiplican las láminas:** 3 armas por 9 posturas. El agente mira todas con espada y dos posturas con las demás.
- **La pausa puede sentirse como retraso de red.** Por eso tiene tope, opción propia y va antes del alto con el dueño.

**Decisiones que esto cambia:** amplía D-053 (cuerpo) y D-054 (manos), reemplaza el fundido de D-050 y respeta D-057: el arma se ve moverse antes de cada daño y nada desaparece de golpe.
