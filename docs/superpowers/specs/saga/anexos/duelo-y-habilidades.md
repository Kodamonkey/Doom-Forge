# El duelo y las habilidades nuevas

> **Antecedente, no manda.** Se escribió antes de cerrar el diseño. Si choca con `nucleo.md`, `historia-y-entregas.md` o las partes, valen ellos.

Diseño, sin código. Se apoya en `columna.md`; donde coincide con los borradores `historia2-*`, lo digo.

**Certeza.** Los números de "hoy" están **leídos** en el código. Los nuevos son **propuesta, sin comprobar**: nada se compiló, se simuló ni se jugó. 20 ticks = 1 segundo.

**Palabras.** *Postura*: barra del rival que baja con tus golpes y parrys; en cero, se rompe. *Aviso*: ticks entre que un enemigo se prepara y pega. *Racha*: las tres marcas junto a la estamina que permiten el crítico. *Calor*: el nombre que tendrá la racha en la saga. *Nodo*: casilla de un árbol.

**Tres reglas del duelo**

1. Toda respuesta defensiva buena te deja **atacando o en el aire**, nunca parado.
2. Ningún jefe exige una habilidad de esta lista. Espada, parry, dash y salto bastan.
3. Lo que hoy existe pelea igual. Lo nuevo va en enemigos y ataques nuevos, con claves de configuración nuevas. Única excepción: el Quiebre (2.3).

---

## 1. Qué hay y qué falta

| Pieza del género | Hoy | Falta |
|---|---|---|
| Parry | Ventana de 5 ticks; 20 de espera si fallas, 10 si aciertas | Nada: es bueno, no se toca |
| Postura del rival | 100 (Vhal 200); un parry quita 35. Solo la tienen el Caballero, Oren y Vhal | Que romperla lleve a algo |
| Cadena de parrys | **No existe contra Caballeros:** un parry aturde 30 ticks y corta su cadena | Cadenas que siguen |
| Respuestas distintas | Todo lo imparable es el mismo destello rojo: "sal de ahí" | Estocada, barrido y agarre con respuesta propia |
| Ejecución | El rival roto solo queda aturdido 60 ticks (Vhal 80) | Todo |
| Cara a cara | Se quedan mirando 30 ticks antes de pelear | Que tú puedas aceptar el reto |
| Posturas propias | Tres clases de arma: normal, pesada, ligera | Que importe contra quién peleas |
| Herramientas | Ninguna | Un truco, no un cinturón |
| Segundo aliento | Mueres a la primera | Todo |

---

## 2. El duelo: qué entra

| Pieza | Decisión | Tamaño | Desde |
|---|---|---|---|
| 2.1 Martilleo (cadena de parrys) | **Entra** | M | II |
| 2.2 Tres respuestas (estocada, barrido, agarre) | **Entra** | M | Estocada y barrido, I y II; agarre, II |
| 2.3 Quiebre (ejecución) | **Entra** | M | I, al vencer a Oren |
| 2.4 Cara a cara | **Entra**, siempre opcional | M | II |
| 2.5 Posturas en un menú o con tecla | **Fuera**. En su lugar, cuatro **entradas** | M | II |
| 2.6 Rueda de herramientas arrojadizas | **Fuera**. Solo **Soplar** | – | I |
| 2.7 Segundo aliento | **Entra** como la habilidad Rescoldo | M | II |
| Postura para enemigos comunes | **Fuera**: un parry ya llena la racha y el crítico ya los remata | – | – |
| Barra de postura del jugador | **Fuera**: tu postura es la estamina, que ya se rompe | – | – |

### 2.1 Martilleo

Una cadena marcada como **firme** no se corta con tu parry. Suena como un yunque que sube de tono con cada acierto.

| | Hoy | Martilleo |
|---|---|---|
| Parry en medio de la cadena | La corta, 35 de postura, aturde 30 | Sigue, 15 de postura, retroceso visual de 4 ticks |
| Parry en el último golpe | Igual | 35 de postura, aturde 30: tu turno |
| Golpes | Hasta 3 | 3 a 5 |
| Separación entre impactos | 10 a 11 de aviso | **Nunca menos de 12**: caben los 10 de espera entre parrys más 2 de margen de red |

- **Tres ritmos, reconocibles por su comienzo:** parejo (12-12-12), cojo (12-12-18, con el arma en alto durante la pausa) y doble (18-12-18-12).
- **Cálculo a mano:** cadena de 4 = 80 de postura. Un rival de 100 se rompe durante la segunda cadena.
- **Si fallas uno,** la guardia mantenida cubre al 50 % de estamina, como hoy. Contra golpes de 8 cuesta 4: aguantas tres; el cuarto te rompe.
- **Sin parry:** el dash saca de la cadena en cualquier golpe. El último deja al menos 22 ticks de recuperación.
- **Con magia:** la Repulsión corta la cadena, sin quitar los 35 finales. La Égida cubre golpes, pero no quita postura.
- **Con movimiento:** cada parry acepta un dash inmediato, y en el aire rebota (habilidad *Repique*).
- **Quién:** Mellados, Keshna, Oren sin voluntad y Ondrasa. Los Caballeros de hoy, Oren jurado y Vhal, sin cambios. Desde el II, algún Caballero nuevo trae una cadena firme.

### 2.2 Tres respuestas

El rojo sigue diciendo "no te cubras". Ahora **la silueta dice qué hacer**; así también se lee sin distinguir colores.

| Ataque | Señal | Respuesta | Premio |
|---|---|---|---|
| **Estocada** (hoy: línea de 0,9; aviso 20; dirección fija los últimos 4) | Línea fina en el suelo y punta brillante | **Paso adentro:** dash *hacia* el rival (45° o menos) desde que la dirección queda fija hasta 3 ticks tras el impacto | 25 de postura y su arma clavada 10 ticks más |
| **Barrido bajo** | Arco rojo pegado al suelo | Saltar | Desde el II, *Estribo*: subirte a su hombro |
| **Barrido alto** | Arco rojo a la altura del pecho | Deslizarse por debajo | Sales a su espalda con la entrada *desde abajo* |
| **Agarre** (nuevo) | Mano abierta y dos arcos que se cierran; aviso 18; sonido propio | Dash hacia atrás o de lado, o Repulsión durante el aviso | Falla y queda 24 ticks abierto |

- Dash hacia atrás sigue salvando de la estocada. Paso adentro da más; no es obligatorio.
- **Agarre:** castiga vivir detrás de la guardia. Solo sale si la tuviste arriba 30 de los últimos 60 ticks. Hace 6 de daño, te sujeta 12 ticks con la **cámara libre** y te lanza 5 bloques. Pulsar Espacio en los primeros 10 ticks del vuelo endereza la caída. Nunca te lanza al vacío si la caída mata.
- **Trabajo:** el barrido alto necesita que `BlowShape` tenga límite inferior; hoy solo tiene superior. El agarre no usa montura ni mixin: es aturdimiento más empuje.

### 2.3 Quiebre

Postura rota = se abre una grieta blanca en su pecho. **Mantén atacar** a 3,5 bloques: golpe único. No pide racha ni estamina.

| | Valor |
|---|---|
| Duración | 28 ticks, impacto en el 12; un dash lo cancela antes |
| Ventana | La de hoy: 60 ticks (Vhal 80) |
| Rivales duros | 25 % de su vida máxima; si les queda 30 % o menos, terminan |
| Guardianes | 12 % (Oren: 19) |
| Grandes jefes | 8 % (Vhal: 40, justo su tope actual por golpe) |
| Después | Su postura vuelve entera y la ventana se cierra |
| Otros enemigos | No empiezan golpes contra ti durante 28 ticks. Sustituye a volverte invulnerable |

**La decisión:** Quiebre ya, seguro, o aprovechar la ventana y darlo al final, con riesgo de que se levante.

**Se llega desde cualquier sitio, con el mismo daño:**

| Desde | Extra |
|---|---|
| El suelo | Recuperas 4 de vida |
| Una picada | Aturde 20 ticks a los comunes en 4 bloques |
| Un dash (alcance 5) | Recuperas dash y doble salto |
| Tras un hechizo en los últimos 20 ticks | Recuperas 25 de esencia |

- **Riesgo:** acorta peleas ya equilibradas. Antes de activarlo contra Caballero, Oren y Vhal, se añade a los simuladores `Duel` y `VhalDuel`. Si un duelo baja de 10 segundos de media (mínimo que ya exige `DuelTest`), se baja el porcentaje.
- Ysra, Gorm y el Arcanista no tienen postura: no reciben Quiebre. Sus aberturas ya son otra cosa.

### 2.4 Cara a cara

Un rival armado que te mira, a entre 5 y 12 bloques. **Quédate quieto con la guardia arriba 10 ticks** y acepta. Funciona en la Quietud: ahí la guardia cuenta como actuar.

1. Camina hacia ti. Silencio; sin otra interfaz.
2. Hace de 0 a 2 amagos (8 ticks, el brazo no pasa del hombro).
3. Lanza un golpe de verdad (aviso 14, destello verde y brazo atrás).

| Respondes con | Ganas |
|---|---|
| Parry | Pierde el 50 % de su postura |
| Paso adentro | Quedas a su espalda con el Calor lleno |
| Caes en el amago o fallas | Recibes ese golpe con 50 % más de daño |

- Si ganas, los comunes a 8 bloques retroceden 20 ticks.
- Atacar, moverte o esperar 100 ticks lo anula **sin castigo**.
- Con amigos: uno responde; si otro golpea, se vuelve pelea normal.
- **Aceptan** Caballeros nuevos, Mellados, Keshna y Oren sin voluntad. Nunca bestias, arcanistas ni comunes.
- **Junto al sigilo, son las dos puertas del mismo campamento:** entrar sin ser visto o llamar a la puerta.

### 2.5 Entradas: tu postura es de dónde vienes

Un menú detiene. Aquí **tu último movimiento cambia el primer golpe**, si llega en 10 ticks. Mismo botón, mismo daño y tiempo de hoy.

| Vienes de | Primer golpe | Sirve contra |
|---|---|---|
| **Paso** (dash) | Quita el doble de postura a quien se cubre (8 pasa a 16) | Escudos y guardias |
| **Suelo** (deslizar, rodar) | Tumba 20 ticks a los comunes; 10 de postura extra a los pesados | Grandes y grupos |
| **Aire** (pared, planeo, Estribo) | 1 bloque más de alcance vertical; corta un hechizo en preparación | Magos y lanceros |
| **Acero** (tras un parry) | Impacta en 2 ticks y no en 3; 10 de postura extra | Espadachines |

- Repetir la misma entrada dos veces seguidas da la mitad. El Calor ya premia alternar: es la misma idea.
- Las clases de arma siguen siendo la elección larga, hecha en la fragua.
- Son cuatro animaciones y un dato extra en el golpe. **Sin** clase nueva en `BlowKind`, que obliga a tocar a cada enemigo.
- Si se adoptan las tres escuelas de `historia2-rpg.md`, no deben cambiar esta tabla: que cambien solo qué extra da el Quiebre.

---

## 3. Habilidades

### 3.1 Presupuesto

**Teclas de hoy:** ratón izquierdo (combo, crítico, picada), derecho (guardia, parry), Espacio (salto, doble, pared, planeo), Ctrl (dash), V, B, N, Z, Y, H (hechizos), K (árbol), M (mapa).

**Dos teclas nuevas en toda la saga; ninguna más:**

| Tecla | Toque | Mantener |
|---|---|---|
| **R** | Cadena de brasa (IV) | 8 ticks: Llamada (I) |
| **G** | Soplar (I) | Callar (I) |

- La Llamada se mantiene **desde el primer día**, aunque la Cadena llegue mucho después. Así nadie reaprende la tecla.
- R y G están libres en el juego. Dentro de la pantalla del árbol ya se usan para otra cosa, sin choque.

**Un botón, un orden fijo.** Es una regla de núcleo con pruebas:

| Botón | Orden |
|---|---|
| Espacio | Cornisa, pared, Estribo, doble salto, planeo |
| Mantener atacar | Quiebre, golpe callado, crítico o Golpe aprendido |
| Shift | En cornisa, soltarse; planeando, picar; corriendo, deslizarse; al caer, rodar; quieto, agacharse |

**Medidores: ninguno nuevo.** El Calor ocupa las tres marcas de la racha. Callar y Soplar usan la barra de aliento de la Bruma. El Rescoldo se ve en el icono del frasco.

### 3.2 Las que ya promete la columna

No cuentan como nuevas: Cuerpo suelto, Llamada (I), Carrera por pared (II), Tajo pendiente (III), Cadena de brasa (IV), Al blanco (V).

### 3.3 Catálogo: 24, en mi orden

Tipos: **M**ovimiento, **A**cero, ma**G**ia, **E**spíritu, **S**ombra.

| # | Habilidad | Control y costo | Efecto | Combo que abre | Tam. | Decisión |
|---|---|---|---|---|---|---|
| 1 | **Rescoldo** (E) | Solo; una vez por descanso | Un golpe mortal te deja de rodillas con la chispa fuera | Caer, parry, seguir vivo | M | **II** |
| 2 | **Muda** (S, M) | Dash en el último instante; sus 3 de estamina | Dejas tu figura de ceniza y te atacan a ella | Muda, espalda, golpe callado | M | **III** |
| 3 | **Estribo** (M) | Espacio sobre un enemigo; 1 de estamina | Lo pisas y sales hacia arriba | Barrido, Estribo, picada, Quiebre | M | **II** |
| 4 | **Aliento** (E, S) | G; barra de aliento | Mantener: callar. Toque: soplar ceniza | Soplar, pared, golpe desde arriba | L | **I** |
| 5 | **Repique** (A, M) | Parry en el aire; gratis | Rebotas y recuperas el doble salto | Parry, rebote, picada | S | **Árbol** |
| 6 | **Lejanía abierta** (G) | Soltar Z; 15 de esencia | Lo que colgaba sale hacia tu mira | Lejanía, flechas devueltas, dash | S | **III** |
| 7 | **Reguero** (S) | Dash tras un golpe callado que mata; 3 de estamina | Llegas al siguiente que no te vio | Tres caídas sin tocar el suelo | L | **IV** |
| 8 | **Golpe aprendido** (A, E) | Shift durante el Quiebre; 4 de estamina al usarlo | Tu crítico pasa a ser su golpe | Quiebre, y el siguiente prueba su medicina | L | **V** |
| 9 | **Filo que devuelve** (A, G) | Tercer golpe o crítico; gratis | Devuelve proyectiles que toque | Cortar una flecha en mitad del combo | S | **Árbol** |
| 10 | **Retroceso** (G, M) | N en el aire, mirando cerca; 30 de esencia | La Repulsión también te lanza a ti | Repulsión al suelo, planeo, picada | S | **Árbol** |
| 11 | **Vuelo rasante** (M) | Shift planeando; estamina del planeo | Picas, ganas velocidad y remontas | Rasante, entrada desde el aire | M | **Árbol** |
| 12 | **Tirón de cornisa** (S, M) | Atacar colgado; 2 de estamina | Tiras a un común por el borde | Colgarse, tirar, subir, Reguero | M | **Árbol** |
| 13 | Relevo (G, M) | V otra vez tras acertar; 20 de esencia | Cambias de sitio con quien golpeaste | Él cae por donde estabas | M | Reserva 1: pisa la Cadena |
| 14 | Oído de ceniza (E) | Callar y quedarse quieto | Siluetas de quien hay tras la pared, 16 bloques | Elegir por dónde entrar | M | Reserva 2, si el sigilo queda ciego |
| 15 | Ascua prestada (E) | R sobre un amigo | Le pasas tu Calor | Uno prepara, otro remata | S | Reserva 3: solo con amigos |
| 16 | Pie de égida (G, M) | B mirando abajo; 25 de esencia | Un escalón de luz | Tercer salto | S | Fuera: Retroceso hace más |
| 17 | Resorte (M) | Agacharse y saltar | Salto de 3,5 bloques | Subir a un tejado | S | Fuera: pide pararse |
| 18 | Montar (M) | Espacio tras un gigante | Trepar a su espalda | Golpear desde arriba | XL | Fuera: Estribo da lo mejor por menos |
| 19 | Despedida (E) | Arrodillarse ante un vencido | Rito y recuerdo | Ninguno | S | Es historia, no habilidad: `historia2-espiritu.md` |
| 20 | Hoja clavada (A) | Lanzar la espada | Queda clavada y vuelves a ella | Lanzar, llegar, golpear | L | Fuera: Tajo pendiente, y riesgo de perder el arma |
| 21 | Siembra (G) | Descarga que se queda flotando | Mina | Llevar enemigos a ella | M | Fuera: Tajo pendiente |
| 22 | Sombra gemela (S) | Solo | Repite tu último golpe | Doble golpe | M | Fuera: Llamada y Tajo pendiente |
| 23 | Filo hondo (A, G) | Y sobre la espada; 80 de esencia | La espada absorbe la Convergencia | Un tajo enorme | M | Fuera: Filo arcano ya es "espada con magia" |
| 24 | Paso por la sombra (S) | Mirar una sombra | Teletransporte | Cruzar sin moverse | M | Fuera: borra el parkour |

**Entran 12:** 7 los dan los capítulos y 5 ocupan nodos del segundo árbol, de sus 12. No agrandan ese árbol: lo llenan.

### 3.4 Reglas de las doce

**Capítulo I**

- **Aliento.** *Callar:* 12 segundos con la barra llena; se rellena en 30 fuera de la Bruma, como hoy. Los enemigos te ven al 35 % de la distancia normal y nunca a menos de 2 bloques. Caminas; el dash, atacar o recibir daño lo cortan. En la Bruma gasta la misma barra que te mantiene vivo: 1 segundo de callar son 25 de Bruma.
  *Soplar:* un cuarto de barra; cono de 4 bloques. Ciega 30 ticks a los comunes, apaga faroles propios de las ruinas y nunca toca lo que construyó un jugador. A los rivales duros solo les hace perder un amago.

**Capítulo II**

- **Rescoldo.** Es la escena con que abre el capítulo: la chispa vuelve a tu pecho. Un golpe **de un ser vivo** que te mataría te deja con 1 de vida, 30 ticks de rodillas e intocable, con la cámara libre. Luego hay 100 ticks para ganarte la vida: un parry, un crítico, un Quiebre o tres golpes conectados curan 8. Si no, sigues con 1. Caídas, lava y vacío matan como siempre. Se recupera al descansar.
  *Encaje:* `LivingDeathEvent` se puede cancelar, y la lápida se registra con la prioridad más baja: basta con actuar antes (leído). El tótem de Minecraft va primero.
  *Historia:* en el V, sin el Ascua, quien te levanta es un compañero.
- **Estribo.** Enemigo a 1,2 bloques bajo tus pies. No gasta el doble salto y quita 20 de postura (10 a jefes). No se repite sobre el mismo hasta tocar suelo, pared u otro enemigo.

**Capítulo III**

- **Muda.** Cuenta si el dash evitó un golpe en los primeros 4 de sus 8 ticks de protección. La figura dura 40 ticks. Los comunes la atacan; un rival duro la mira 8 ticks; un jefe, nunca. Espera: 100 ticks. **Los Quietos solo ven lo que se detiene, y la figura está quieta:** es el cebo perfecto de ese valle.
- **Lejanía abierta.** Hasta 12 proyectiles, 70 % de su daño, a tu nombre. Sin 15 de esencia caen, como hoy.

**Capítulo IV**

- **Reguero.** 20 ticks para apuntar a otro que no te haya visto, a 8 bloques y con camino libre. Tres seguidos como máximo. Si alguien te ve, termina y empieza la pelea; nada falla.

**Capítulo V**

- **Golpe aprendido.** Uno a la vez, hasta el próximo descanso. Solo cuatro, elegidos a mano: estocada del Caballero, tajo con paso del Mellado, losa del Losero y golpe repetido del Ayer. Mismo daño que tu crítico; cambia la forma. Llega junto al Ayer, el enemigo que copia los tuyos.

**Segundo árbol**

| Nodo | Une | Regla |
|---|---|---|
| **Repique** | Paso y acero | Impulso 0,6 hacia arriba; una vez por golpe parado |
| **Tirón de cornisa** | Paso y acero | Común a 1,5 bloques del borde; un rival duro solo pierde 20 de postura |
| **Filo que devuelve** | Acero y magia | Solo en el tick del impacto y uno a cada lado; vuelve a media velocidad. La Égida sigue siendo mejor: dura 20 ticks |
| **Retroceso** | Magia y paso | Superficie a 3 bloques; te empuja a 1,1 (0,9 en vertical). Una vez hasta tocar suelo |
| **Vuelo rasante** | Magia y paso | Avance de 0,42 a 0,80 y caída de 0,12 a 0,60; al soltar recuperas el 60 % de la altura, 4 bloques como máximo, por 2 de estamina |

### 3.5 Qué sustituye cada una

| Entra | En lugar de |
|---|---|
| Aliento | El cinturón de herramientas y una barra de sigilo |
| Rescoldo | Más cargas de frasco |
| Estribo, Repique | Un tercer salto |
| Muda | Más ticks de protección en el dash |
| Lejanía abierta | El final de hoy, en que todo cae al suelo |
| Reguero | Un modo de sigilo aparte |
| Golpe aprendido | El crítico normal, mientras lo lleves |
| Los cinco nodos | Cinco nodos de porcentajes |

### 3.6 Cómo se enseña cada una

Tres pasos: **una frase con la tecla, un sitio seguro que la hace necesaria una vez y una pelea donde brilla.** Amplía `Hint`, que ya muestra cada consejo una sola vez. Todas se repiten en el patio de la Lumbre y quedan en el diario.

| Qué | Sitio seguro | Pelea donde brilla |
|---|---|---|
| Quiebre | Oren, de rodillas, te pide el gesto | El siguiente Caballero |
| Martilleo | Oren en el patio: su yunque marca el ritmo, sin daño | Primer Mellado |
| Paso adentro, barridos, agarre | Muñecos del patio, uno por silueta | Estocada: Caballero. Barridos y agarre: Los Terrados |
| Cara a cara | Oren, con vara | Un Mellado solo en una azotea |
| Entradas | Cuatro muñecos: escudo, mole, mago, espada | Un grupo con uno de cada |
| Callar y Soplar | Un farol que cierra el paso y un guardia dormido | Primer campamento de la Vigilia |
| Rescoldo | Es la escena que abre el II | La primera vez que caes |
| Estribo | Una repisa con un Centinela debajo | Keshna |
| Muda | Un Quieto que tapa una puerta | Remendón y su grupo |
| Lejanía abierta | Un pasillo de flechas suspendidas y una diana | Tovrel |
| Reguero | Tres guardias de espaldas, en fila | El Bastión de noche |
| Golpe aprendido | Un Ayer solo | Ulmarro |

Quien no la use en 3 peleas ve la frase **una** vez más. Después, nunca.

---

## 4. Un combo completo

Los Terrados, un Mellado y dos comunes:

> Callar en el tejado. Carrera por pared, golpe desde arriba: cae el primero. El Mellado barre bajo: salto, **Estribo**, Descarga desde el aire. Aterrizas y encadena: tres parrys, el último lo aturde. Dash, entrada de **paso** contra su guardia. Postura rota: **Quiebre** desde el dash. Tienes dash y doble salto otra vez, y al segundo común en la mira.

Usa cinco botones: Espacio, Ctrl, los dos del ratón y V, más G al empezar.

---

## 5. Construcción

**Orden**

1. Sistema de posturas del cuerpo y dos capas de animación (M y M). Todo lo demás depende de ello.
2. Orden fijo de cada botón, con pruebas.
3. Quiebre, primero en los simuladores.
4. Siluetas del rojo, barrido alto y Paso adentro.
5. Martilleo y Entradas.
6. Aliento y golpe callado, junto con el diseño del sigilo.
7. Rescoldo, Estribo y Cara a cara. **Con esto se puede jugar el capítulo II.**
8. El resto, con su capítulo.

**Si hay que recortar,** en este orden: Golpe aprendido, Reguero, Tirón de cornisa, Vuelo rasante, Cara a cara. **No se tocan:** Quiebre, Martilleo, Rescoldo, Estribo.

**Mundos de hoy**

- Las habilidades se añaden **al final** de sus listas y no se renombran.
- Los números nuevos van en claves nuevas.
- Con Vhal ya muerto, al descansar recibes Quiebre, Aliento, Llamada y Rescoldo **de uno en uno**, un descanso cada uno, con su lección.
- El árbol de hoy no cambia: cuesta 27 de 30 ascuas y no tiene sitio.

**Lo que comprueba el robot**

| Escena | Comprueba |
|---|---|
| Martilleo | Cuatro parrys exactos cierran la cadena; ningún impacto a menos de 12 ticks; con 100 ms de retraso también se puede |
| Silueta | Cada respuesta correcta da 0 de daño, y la guardia falla ante las tres |
| Quiebre | Daño exacto por tipo; nadie te golpea durante 28 ticks; el dash lo cancela |
| Botones | En cada situación sale la primera acción del orden |
| Rescoldo | Una vez por descanso; sin lápida al salvarte y con lápida al morir; el vacío mata |
| Simuladores | Quien lee gana 70 % o más; quien solo golpea, 10 % o menos con hierro; duelo de 10 a 60 s |
| Servidor | Arranca, y dos jugadores no comparten Rescoldo ni Cara a cara |

**Lo que solo puedes juzgar tú**

- Si el martilleo tiene ritmo o cansa.
- Si se distinguen las tres siluetas rojas en plena pelea.
- Si el silencio del Cara a cara da tensión o aburre.
- Si el Rescoldo emociona o quita miedo a morir.
- Si Shift y Espacio hacen siempre lo que esperabas.

**Riesgos**

| Riesgo | Salida |
|---|---|
| Espacio y Shift hacen demasiado | Orden fijo; si falla, Estribo pide mirar hacia abajo |
| El Quiebre vuelve fáciles las peleas viejas | Simulador antes de activarlo; tiene interruptor propio |
| Red lenta en el Martilleo | Mínimo de 12 ticks y los 2 de margen que ya existen |
| Aliento choca con el diseño del sigilo | Manda aquel en alcance y visión; aquí quedan fijas la tecla y la barra |
