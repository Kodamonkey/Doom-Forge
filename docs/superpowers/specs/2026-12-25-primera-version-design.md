# DoomForge: la primera versión, de principio a fin

- **Fecha:** 2026-12-25
- **Estado:** pedido por el dueño y delegado al asistente ("continua hasta terminar todo el mod... con ideas creativas y originales"; D-064). Todo lo de aquí que no sea cita del dueño es decisión del asistente y se puede corregir.
- **Se apoya en** `2026-12-25-peleas-design.md` ("las peleas"), que sigue mandando sobre guardia, parry, avisos, turnos, lápida, Caballero, Arcanista y revancha. Este documento añade lo que las une: el camino, el árbol, la Bruma, las ruinas, la mazmorra y el final.
- **Reemplaza** la sección 9 (la Bruma) de `2026-12-19-doomforge-design.md` y lo que quedaba abierto en D-060 (minimapa) y D-061 (árbol).

## 1. Intención

Palabras del dueño: "un Soul + enshrouded + Valheim, desde el movimiento MUY AGIL, hasta las habilidades hechicería, armas"; "no es necesario hacerlo gigante, pero sí que esta primera versión tenga un sentido de principio a fin"; "agregar mobs, y un MOB final más difícil que la dragona, ruinas, mazmorras".

De cada referencia se toma el género, nunca nombres, arte ni contenido:

| Referencia | Lo que aporta aquí |
|---|---|
| Souls | Leer y contestar, descansar en un fuego, frasco que se rellena, recuperar tus cosas donde caíste, jefes con patrones |
| Enshrouded | Niebla con tiempo limitado en lo bajo del terreno, árbol de habilidades, planeo |
| Valheim | Un guardián por paso, cada uno te da la llave del siguiente, ruinas que cuentan algo |

## 2. La historia, en corto

La **Fragua del Destino** forjaba lo que iba a pasar. **Vhal, el Último Herrero**, temió para qué se usaría y la apagó con el aliento de su gente. El humo de ese día es la **Bruma**. Tres guardianes juraron que nadie volvería a encenderla y se repartieron los sellos de su puerta. Abajo, Vhal sigue martillando la misma hoja, que nunca termina. Tú despiertas con un ascua que no se enfría.

Se cuenta con poco: el texto de unas **estelas** de piedra en las ruinas, los nombres de los jefes y una frase al final.

## 3. El camino del jugador

1. **Despertar.** La primera vez que entras a un mundo recibes un **Ascua guía**. Al usarla, sale una chispa hacia tu siguiente meta y se lee a cuántos bloques está. Es la única guía que hace falta de principio a fin.
2. **La primera fragua.** Ruinas con humo que se ve de lejos. La enciendes: es tu punto de regreso, rellena tu **Frasco de brasas**, abre el **árbol** y te da tu primera **ascua** para gastar.
3. **Hacerse fuerte.** Enciendes otras fraguas, limpias **Corazones de Bruma**, vences rivales que vagan, forjas vesperita y **templas** tu arma. Todo eso da ascuas o equipo. Matar zombis en masa, no.
4. **Los tres guardianes,** en el orden que quieras:
   - **Oren, el Juramentado,** en el Bastión caído. Examen de parry.
   - **Ysra, la Velada,** en lo alto de la Torre velada. Examen de movimiento.
   - **Gorm, el Rompeyunques,** en el fondo de la Fundición hundida, una mazmorra. Examen de espacio y paciencia.
   Cada uno deja un **sello**, un arma propia y ascuas.
5. **La puerta.** Con los tres sellos, cualquier fragua encendida te deja **descender** a la Fragua Honda.
6. **Vhal, el Último Herrero.** Tres fases.
7. **El final.** La Fragua arde. La Bruma deja de herir en todo el mundo y se vuelve dorada. Te llevas la **Última Hoja** y puedes volver a retar a Vhal, más fuerte, cuando quieras.

Duración buscada: de 6 a 10 horas para quien juega normal.

## 4. Metas, no-metas y anti-metas

**Metas**

1. Se puede ir del paso 1 al 7 sin leer nada fuera del juego.
2. Moverse es la mitad de cada pelea nueva: ningún enemigo de este documento se vence mejor quieto.
3. Cada habilidad del árbol cambia lo que haces, no solo un número.
4. Vhal es más difícil que la dragona: exige lo aprendido con los tres guardianes.
5. Todo se puede ganar con el equipo inicial de habilidades (peleas, meta 6).

**No-metas:** aldeanos o misiones propias, construcción, varios idiomas además de español e inglés, música propia, otra dimensión explorable además de la sala final, equilibrar para varios jugadores.

**Anti-metas**

- Tener que repetir la misma matanza para avanzar.
- Quedar sin salida: perder un sello, encerrarte en la sala final o que no exista una estructura necesaria.
- Que la Bruma castigue construir, minar o vivir cerca.
- Que un mundo viejo se rompa.

## 5. Enfoques considerados

**Cómo se ordena la aventura**

| Enfoque | A favor | En contra |
|---|---|---|
| **Tres guardianes en cualquier orden y un final (elegido)** | Tiene principio y fin, deja elegir, cabe en una primera versión | Los tres deben servir como primero o como último |
| Un camino en línea, una zona tras otra | Dificultad fácil de medir | Obliga a encontrar cada zona en un mundo al azar |
| Solo rivales y un jefe | Lo más corto | No hay ruinas ni mazmorras: no es lo pedido |

**Dónde pasa el final**

| Enfoque | A favor | En contra |
|---|---|---|
| **Una dimensión pequeña con una sola sala (elegido)** | La sala siempre es la misma, se rearma en cada intento, nadie construye trampas | Hay que cuidar entrar, morir y volver |
| Bajo tierra en el mundo normal | Se llega caminando | Se rompe, se inunda, se le ponen torres |

**Cómo se hacen las ruinas**

| Enfoque | A favor | En contra |
|---|---|---|
| **Piezas dibujadas por código, con reparto al azar (elegido)** | Se prueban sin abrir el juego, varían solas, no hace falta un editor | Menos detalle a mano |
| Plantillas guardadas con el bloque de estructura | Más detalle | Las tiene que construir una persona |

## 6. Movimiento: lo que se añade

Lo de hoy se queda. En supervivencia, el doble salto y el dash en el aire pasan a ganarse en el árbol (D-061). Se añaden:

| Habilidad | Cómo se usa | Reglas |
|---|---|---|
| **Salto de pared** | Saltar en el aire, pegado a una pared | Sales hacia el lado contrario y arriba. 1 de estamina. Hasta 3 por vuelo y nunca dos veces seguidas en la misma cara. No gasta el doble salto y tiene prioridad sobre él |
| **Manto de ceniza** (planeo) | Mantener Espacio al caer, sin saltos disponibles o tras usarlos | Caes a 0,12 bloques por tick y avanzas a 0,42. Gasta 1,5 de estamina por segundo. Se suelta al soltar Espacio, pegar, hacer dash o tocar suelo. Unas alas de ceniza salen de la espalda |
| **Golpe en picada** | Clic izquierdo cayendo, mirando 50° o más hacia abajo, a 2 bloques o más del suelo | Bajas a 1,6 bloques por tick. Al llegar: 150 % del daño más 8 % por bloque caído (tope 250 %), en 2,5 bloques, y aturde 20 ticks a los comunes. No recibes daño de caída. Recuperación de 12 ticks |
| **Impulso** (siempre) | Saltar en los 4 ticks tras un dash en el suelo | Conservas un 35 % más de rapidez en ese salto. Premia encadenar |

**Cámara detrás del hombro:** en tercera persona la cámara se corre a la derecha 0,75 bloques. Opción de cliente, activa por defecto. Se centra si hay una pared.

## 7. El árbol

### 7.1 Ascuas (los puntos)

| De dónde | Ascuas | Cuántas veces |
|---|---|---|
| Encender una fragua nueva | 1 | las primeras 6 |
| Romper un Corazón de Bruma | 1 | los primeros 6 |
| Vencer a un Caballero o a un Arcanista errante | 1 | los 3 primeros de cada uno |
| Cada guardián | 4 | la primera vez |

En total hay 30 y el árbol completo cuesta 27: se puede tener todo sin repetir, y sobra algo por si no encuentras una fuente. Las ascuas no se pierden al morir.

### 7.2 Los nodos

Combo, guardia, parry, dash en el suelo e impulso son el centro: los tienes desde el principio.

| Rama | Nodo (costo) | Pide | Qué hace |
|---|---|---|---|
| Movimiento | Doble salto (1) | centro | El de hoy |
| | Dash aéreo (1) | Doble salto | El de hoy |
| | Salto de pared (2) | Dash aéreo | Sección 6 |
| | Manto de ceniza (2) | Salto de pared | Sección 6 |
| | Aliento largo (1) | Doble salto | +5 de estamina máxima |
| Espada | Guardia firme (1) | centro | Cubrirte cuesta 30 % menos |
| | Pulso sereno (1) | Guardia firme | La ventana de parry dura 2 ticks más |
| | Golpe en picada (2) | Pulso sereno | Sección 6 |
| | Remate hondo (2) | Golpe en picada | El crítico hace 50 % más y devuelve 3 de estamina si conecta |
| | Filo arcano (3) | Remate hondo | Tecla H (sección 8) |
| Magia | Descarga (1) | centro | Tecla V |
| | Repulsión (1) | Descarga | Tecla N |
| | Égida (2) | Repulsión | Tecla B |
| | Lejanía (2) | Égida | La de hoy |
| | Convergencia (3) | Lejanía | La de hoy |
| | Pozo de esencia (1) | Descarga | +25 de esencia máxima |
| Fuego | Frasco hondo (1) | centro | Una carga más en el frasco |

Se compra solo en una fragua encendida, pero la pantalla se puede mirar en cualquier parte con la tecla K. En la fragua, "Volver a fundir" devuelve todas las ascuas gratis.

### 7.3 La pantalla

- Fondo oscuro con brasas que suben. En el centro, la fragua; tres ramas salen como metal al rojo: Movimiento a la izquierda, Espada arriba, Magia a la derecha; Fuego, corta, abajo.
- **Cada nodo** es un rombo con su dibujo. Apagado: gris. Al alcance: borde naranja que late. Comprado: verde encendido, y la línea hasta él también.
- **Al pasar por encima:** nombre, una frase de qué hace, la tecla que usa, el costo y, si no se puede comprar, por qué.
- **Comprar:** mantener el clic medio segundo; un anillo se llena y suena un martillazo. Así no se compra sin querer.
- Arriba, las ascuas que tienes. Con teclado o arrastrando el ratón se mueve la vista.
- **En creativo:** un botón "Tener todas" y otro "Quitar todas".

### 7.4 Mundos viejos y quien no quiera el árbol

- `progression.enabled = false` da todas las habilidades a todos.
- En un mundo viejo, el jugador recibe el Ascua guía y empieza el árbol desde el centro, como pidió el dueño para supervivencia.

## 8. Fuego, frasco, temple y armas

- **Fragua encendida.** Clic derecho: descansas. Vida y frasco llenos, punto de regreso, y se abre la pantalla con cuatro pestañas: Árbol, Templar, Viajar, Descender. Aleja la Bruma en 48 bloques y no deja aparecer monstruos en 24.
- **Viajar:** a otra fragua que hayas encendido. No se puede con un enemigo persiguiéndote a menos de 24 bloques.
- **Frasco de brasas.** Lo da la primera fragua. 3 cargas; beber toma 24 ticks caminando lento, cura 8 de vida. Un golpe que entre te lo corta sin gastar la carga. No se pierde al morir.
- **Templar.** Un arma de combo se sube de +1 a +5; cada nivel suma 8 % de daño y cuesta tantos lingotes de vesperita como el nivel. El nombre muestra el nivel.
- **Filo arcano** (tecla H): 40 de esencia, 8 segundos, recarga de 15. +3 de daño por golpe, y el tercer golpe del combo y el crítico lanzan un **corte**: media luna que viaja 8 bloques, 6 de daño a cada enemigo que cruza.

**Armas de los guardianes**

| Arma | De quién | Clase | Qué la hace distinta |
|---|---|---|---|
| **Juramento** | Oren | espada | Tu parry te cura 2 y aturde 10 ticks más |
| **Aguja velada** | Ysra | dagas | Cada golpe que conecta devuelve 3 de esencia |
| **Rompeyunques** | Gorm | mandoble | El crítico y la picada sueltan una onda en el suelo de 5 bloques |
| **Última Hoja** | Vhal | espada | Lanza el corte del Filo arcano en cada tercer golpe, sin gastar esencia. No se rompe |

## 9. La Bruma

- **Dónde:** en manchas grandes del Overworld, cerca de una cuarta parte del mapa, solo entre las alturas 45 y unos 82, con el techo ondulado. Las montañas asoman y las cuevas hondas quedan libres: subir es una forma de escapar. Nunca a menos de 250 bloques del punto de aparición del mundo.
- **Es una cuenta, no bloques:** se calcula igual en el servidor y en el cliente a partir de la semilla. No cambia el terreno.
- **Aliento:** 5 minutos. Se ve una barra de ceniza solo dentro o mientras se recupera. Afuera se llena en 30 segundos. En cero, 2 de daño cada segundo. Morir lo llena.
- **Cómo se ve:** niebla gris violeta con ceniza que flota, transición suave en 2 segundos, y se ve claro hasta 12 bloques y algo hasta 32, para que los avisos se lean.
- **Farol de guarda:** bloque que se fabrica (4 lingotes de hierro, 4 de vidrio, 1 lingote de vesperita). Limpia una esfera de 24 bloques, también si su zona no está cargada.
- **Corazón de Bruma:** en el centro de una hondonada con raíces de ceniza. Al acercarte despierta dos oleadas; al vencerlas se abre y se puede romper. Limpia 160 bloques alrededor para siempre y da un ascua y vesperita.
- **Quién vive ahí:** los mobs de la sección 10, de día y de noche, hasta 8 cerca de cada jugador. Dentro de lo que protege una fragua o un farol, ninguno.
- **Pacífico o `murk.enabled = false`:** no hay Bruma.

## 10. Los mobs nuevos

Todos siguen las tres fases y los turnos de las peleas (secciones 7 y 8.3).

| Mob | Vida / armadura | Cómo pelea | Cómo se le gana |
|---|---|---|---|
| **Cenizo** | 16 / 0 | Manadas de 3 o 4, rápido (5,2 bloques por segundo). Salto con aviso de 9 y 4 de daño. Al morir se pone al rojo 14 ticks y revienta: 3 de daño en 1,8 bloques, también a los suyos | Parry o paso al lado, y no quedarse encima. Reventar uno en medio del grupo es la jugada |
| **Acechante** | 28 / 2 | Casi invisible en la Bruma: solo dos ojos pálidos. Da vueltas a 10 a 16 bloques y ataca cuando le das la espalda, con un susurro y aviso de 14. 8 de daño | Oír, girar y contestar. Un parry lo vuelve sólido y lo aturde 60 ticks. Si lo miras fijo, retrocede |
| **Centinela de escoria** | 50 / 12 | Lento, con un escudo de escoria: de frente tus golpes rebotan. Martillazo con aviso de 18, 9 de daño y una onda en el suelo de 4 bloques | Por la espalda, tras su golpe (24 ticks abierto), con crítico o con picada, que le rompe el escudo |
| **Ánima del farol** | 20 / 0 | Flota a 3 bloques. Un hilo de luz protege a otro enemigo: recibe 40 % menos daño. Tres orbes lentos con aviso de 16, 4 de daño cada uno | Es la primera que hay que tumbar: Descarga, salto o esperar a que baje tras disparar |

Botín: ceniza, pepitas de hierro, a veces **esquirla de vesperita** (9 hacen un lingote en bruto). Cada uno tiene huevo de aparición e interruptor.

## 11. Las ruinas

| Lugar | Cada cuánto | Qué hay |
|---|---|---|
| **Fragua caída** | unos 350 bloques | Muros rotos, el hogar apagado con humo alto, un cofre, una estela |
| **Bastión caído** | unos 700 | Patio redondo entre muros y dos torres; Caballeros de piedra; Oren en el centro |
| **Torre velada** | unos 700 | Torre hueca de 34 bloques con repisas y saltos por dentro y escalera de caracol rota por fuera; Ánimas y Cenizos; Ysra arriba. Se sube sin ninguna habilidad del árbol |
| **Fundición hundida** | unos 800 | La mazmorra |
| **Hondonada del Corazón** | solo en la Bruma | El Corazón de Bruma |

**La Fundición hundida** se arma al azar con 10 a 14 salas en dos pisos: entrada en la superficie, galerías, cuarteles, sala de chorros de fuego, foso de plataformas, tesoro, una **capilla con fragua** (descanso a mitad de camino) y la sala de Gorm. Su puerta se abre al encender dos **crisoles** en salas laterales. Garantías, probadas sin abrir el juego: todas las salas se alcanzan, hay siempre dos crisoles antes de la puerta y una capilla antes de Gorm.

- **Rescoldo:** bloque que despierta un grupo de enemigos una vez cuando te acercas y te ve. Es lo que puebla las ruinas. Con un guardián, vuelve a armarse si lo dejas sin vencer.
- **Si una estructura necesaria no aparece** en 6.000 bloques, el Ascua guía lo dice y no se queda buscando.
- **Los sellos no se pierden:** se anotan en el jugador, no son un objeto.

## 12. Los guardianes

Comparten lo de los rivales (peleas, 10.1 y 10.2): barra de vida con nombre, leen lo que haces, ningún golpe inevitable, se curan si te vas. Te esperan siempre en su sala; morir contra ellos deja tu lápida en la entrada, no a sus pies.

- **Oren, el Juramentado:** un Caballero rúnico con 140 de vida y 10 de armadura. Añade una cadena de 4 tajos y, a mitad de vida, **el juramento**: clava la espada, y durante 12 segundos cada golpe suyo que pares con parry le quita postura doble, pero la guardia te cuesta el doble. Invita al parry.
- **Ysra, la Velada:** un Arcanista con 110 de vida. Teletransporte corto entre 5 pilares con aviso, abanico de 3 Descargas, y a mitad de vida apaga la luz: solo se ven ella, sus runas y los pilares. Con su Repulsión puede tirarte de la torre: un borde bajo te frena y caer no mata si planeas o usas el doble salto.
- **Gorm, el Rompeyunques:** coloso de escoria de 3,4 bloques, 180 de vida, 14 de armadura. Pisotón con onda que se salta, barrido de brazo, lluvia de escoria marcada en el suelo y embestida contra las columnas. **Si choca con una columna, queda abierto 80 ticks.** Hay 6 columnas; al acabarse, se quiebra solo cada 3 embestidas. Su coraza deja pasar poco daño salvo abierto, por la espalda, con crítico o picada.

## 13. Vhal, el Último Herrero

**La Fragua Honda:** sala redonda de 45 bloques, suelo de hierro negro con canales, un yunque en el centro, lava muy abajo. Se rearma en cada intento. No se pueden romper ni poner bloques. Al entrar apareces al borde y él te ignora hasta que te acercas a 14 bloques.

| Valor | Inicial |
|---|---|
| Vida / armadura / postura | 500 / 10 / 200 (la dragona tiene 200 de vida) |
| Velocidad | 4,2 bloques por segundo; 5,4 en la tercera fase |

**Fase 1: el martillo** (100 a 66 %). Lento y enorme.

- **Yunque:** aviso 22, 14 de daño, y una onda que recorre 10 bloques y se salta.
- **Barrido doble:** 16 y 12, 10 de daño, arco de 180°.
- **Escoria:** lanza tres bolas que marcan dónde caen; dejan brasas 5 segundos.
- **Carga** (roja, imparable): aviso 20, 12 bloques en línea.

**Fase 2: la fragua prendida** (66 a 33 %). Golpea el yunque y los canales se llenan de metal: un tercio de la sala arde por turnos, con 40 ticks de aviso. Sus golpes dejan una línea de fuego. Llama a dos Cenizos, una vez.

**Fase 3: la última hoja** (33 a 0 %). Suelta el martillo y saca la hoja sin terminar. Ahora pelea como tú.

- Cadenas de 3 a 5 tajos con avisos de 9 a 12 y ritmo que cambia.
- **Paso cortante:** te atraviesa y corta detrás; se responde girando.
- **Eco:** una sombra repite su último tajo 20 ticks después. Parry, y otra vez parry.
- **Juicio** (rojo), al llegar a 10 %: levanta la hoja 40 ticks y corta toda la sala a la altura del pecho. Se pasa con dash o por encima.

**Reglas:** si no queda nadie vivo en la sala, vuelve al principio con todo lleno. Morir te devuelve a tu fragua y tu lápida queda **en el borde de la sala**. Un punto de luz permite salir antes de empezar. Nunca aparece en Pacífico: la puerta avisa y no se abre.

**Al vencerlo:** la hoja se termina en tus manos, la Fragua arde y sale una frase. La Bruma del mundo deja de herir y se vuelve dorada. Desde "Descender" puedes retar su **Eco**: 50 % más de vida y 25 % más de daño por cada victoria, hasta 5.

## 14. El mapa

Redondo, arriba a la derecha, 80 puntos de ancho, 64 bloques de radio. Muestra el terreno con sus colores, la Bruma en violeta, fraguas encendidas, tu lápida, el rival que te espera y tu última chispa. Lo que queda fuera se pega al borde. Tecla M: grande, normal o apagado. En cuevas muestra solo las marcas. Opción de cliente.

## 15. Logros

Una pestaña con el camino: primera fragua, primer parry, primer crítico, primer Corazón, cada rival, cada guardián, la revancha ganada, árbol completo, arma +5, entrar a la Fragua Honda, vencer a Vhal, y uno oculto por vencerlo sin beber del frasco.

## 16. Pruebas

- Todo lo de las peleas (sección 14).
- **Unitarias:** el árbol (ninguna compra rompe una dependencia; volver a fundir devuelve todo; 30 ascuas alcanzan), la cuenta de la Bruma (cerca de un cuarto del mapa, nada cerca del inicio, igual en ambos lados), el trazado de la mazmorra con miles de semillas, las fases de cada jefe y simulación de duelos.
- **Jugadas por el agente:** cada mob, cada jefe con sus golpes vistos en láminas, cada pantalla en tamaños chico y grande, entrar, morir y volver a la sala final.
- **El camino entero** en un mundo normal: encontrar cada estructura con el Ascua guía, encender, comprar, vencer a los tres, descender, vencer y ver el final. Los combates largos se pueden acortar bajando la vida del jefe; se anota cuáles.
- Mundo viejo y servidor dedicado, como siempre.

**Lo que solo juzga el dueño:** si las peleas son justas, el ritmo entre un guardián y otro, y si la Bruma da ganas de entrar.

## 17. Riesgos

- **Es mucho.** Se construye por partes que funcionan solas. Si algo no llega, se quita entero y se dice; no se deja a medias.
- **Las texturas y los modelos** los dibuja el asistente con programas propios. Pueden necesitar un artista.
- **La dificultad** se mide con simulaciones y un agente jugando: hay que ajustarla con el dueño.
- **Los sonidos** son los de Minecraft con otro tono.
