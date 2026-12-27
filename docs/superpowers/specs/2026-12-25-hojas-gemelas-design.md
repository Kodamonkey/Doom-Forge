# La rama Hojas gemelas

El dueño pidió el 2026-12-25 una rama nueva del árbol, que primero se llamó «wawi» y desde el 2026-12-26 se llama **«Hojas gemelas»** (en inglés, *Twin Blades*), también a pedido suyo, enfocada en las habilidades de Soshiro Hoshina, el vicecapitán de *Kaiju No. 8*. Decisión D-070.

**Qué se toma y qué no.** Se toma el estilo: dos hojas cortas, velocidad, formas breves para cada distancia, contraataque y una ráfaga final. No se toman nombres de técnicas, dibujos, poses calcadas, sonidos ni el personaje (reglas 5 y 8 de `AGENTS.md`). El nombre de la rama lo cambió el dueño el 2026-12-26: «Hojas gemelas», *Twin Blades* en inglés.

**Certeza.** Los números son los que salieron de medir contra el Caballero (sección «Equilibrio», 2026-12-26). Falta que el dueño los juegue.

## Cómo se usa

Solo con armas ligeras: las dagas de vesperita y la Aguja velada (`doomforge:light_weapons`). Con otra arma la habilidad se conserva, pero no sale; su texto lo dice.

**Un solo gesto nuevo, sin teclas nuevas: cúbrete y pega** (clic derecho mantenido y clic izquierdo). Qué forma sale depende de la situación. Gana la primera que se cumpla y tengas aprendida:

1. **Contrafilo**, hasta 20 ticks después de un parry o de esquivar un golpe, con ese enemigo a 5 bloques o menos.
2. **Tormenta de filos**, con las tres marcas de Calor y un enemigo a 4 bloques o menos.
3. **Cruz de acero**, con un enemigo a 3 bloques o menos.
4. **Hoja de viento**, en cualquier otro caso.

**Por qué Contrafilo va antes que la Tormenta** (corregido el 2026-12-26). Un parry llena las tres marcas. Con la Tormenta primero, quien tenía la rama entera no veía nunca el Contrafilo. Ahora la defensa reciente da el contraataque, que no gasta las marcas, y el siguiente clic cubierto ya puede ser la Tormenta. Cada defensa vale un solo Contrafilo.

Si no tienes ninguna que valga, el clic hace lo de hoy. Sin estamina suficiente tampoco sale, y se avisa como hoy.

## Las cinco habilidades

| Habilidad | Cuesta | Nace de | Qué hace |
|---|---|---|---|
| **Doble filo** | 1 | El centro | La segunda daga también corta: 2 ticks después de cada golpe de la cadena, otro corte del 15 % |
| **Hoja de viento** | 1 | Doble filo | Un corte de aire que vuela 10 bloques. Contacto de salida en 5, total 12; daño ×0,8; postura 6; 2 de estamina |
| **Cruz de acero** | 2 | Hoja de viento | Las dos hojas se cruzan. Contacto en 5, total 14; daño ×1,6; postura 22; alcance 3; arco 90°; 3,5 de estamina |
| **Contrafilo** | 2 | Cruz de acero | Atraviesas al enemigo y lo cortas por la espalda. 4 ticks, sin recibir daño; ×1,8; postura 15; 3 de estamina. Si detrás no cabes, te quedas delante y el corte sale igual |
| **Tormenta de filos** | 3 | Contrafilo | Nueve cortes de ×0,35, uno cada 3 ticks desde el 4, y un último de ×1,8 en el 32. Avanzas con el enemigo. Gasta las tres marcas; postura 3 por corte y 15 el último; 4 de estamina. Se puede cortar con dash o guardia entre golpe y golpe |

- Los topes de daño y las defensas de cada enemigo valen como para cualquier golpe. Lo que no hiere al resto tampoco lo hieren estas formas.
- Ninguna forma toca a otro jugador si el PvP está apagado.
- Mientras Contrafilo atraviesa, ningún hechizo lo corta: el que se pide espera al golpe y sale después. Si se cambia de arma a medio camino, la forma acaba y el jugador se queda donde está.
- Un corte que no empuja (los pequeños de la Tormenta y los de la segunda daga) tampoco empuja con el encantamiento Empuje.
- Cliente y servidor deciden con la misma regla de `core` (`FormChoice`); el servidor comprueba arma, habilidad, estamina, distancia y tiempo.
- Funciona igual con `combat.newCore` puesto o quitado.

## Ascuas

La rama cuesta 9 y el árbol pasa de 27 a 36. Hoy hay 30 ascuas. **Vhal da 9 al vencerlo**, una vez por jugador (`EmberSource.VHAL`, al final de la lista): 39, y sobran 3, igual que hoy, para no obligar a encontrar cada fuente. Quien ya lo venció las recibe al entrar al mundo. Desde la primera ascua se puede empezar por esta rama.

## Qué se ve

- **El árbol:** una rama nueva hacia arriba a la izquierda, entre movimiento y espada, con el nombre «Hojas gemelas» y cinco iconos propios. Nada puede quedar tapado en la ventana más chica que hoy cabe.
- **El cuerpo:** cinco gestos propios de dos manos, con la cadera baja y las hojas a distinto tiempo, también en primera persona. Los cortes dejan una estela fina, violeta claro, dibujada por el mod.
- **Avisos:** la primera vez que aprendes una forma, un consejo de una línea con las teclas reales.

## Equilibrio

Medido con `PlayerSim` el 2026-12-26: 2000 duelos por caso contra el Caballero de Runas, con armadura de hierro. «Hoy» es el juego con `combat.newCore` quitado y «nuevo», con él puesto. Las pruebas están en `TwinBladesDuelTest`.

| Meta | Hoy | Nuevo |
|---|---|---|
| Aporrear con dagas y Doble filo gana el 25 % o menos | 34 % (sin la rama, 46 %) | **19 %** (sin la rama, 9 %) |
| Repetir formas sin mirar gana el 25 % o menos | 18 % | 12 % |
| Un buen jugador con la rama hasta Contrafilo tarda del 75 al 100 % que con espada | 90 % | 93 % |
| Lo mismo con la rama entera, y Tormenta en cada hueco con la racha llena | 92 % | 98 % |

- **Hoy** el Caballero ya pierde casi la mitad de los duelos contra quien aporrea con dagas sin la rama. Por eso ahí la meta es que Doble filo sume 10 puntos como mucho; en la medida incluso resta, porque la segunda hoja también choca con su guardia blanca y te devuelve el golpe.
- «Repetir formas» depende de a qué distancia se empieza. Con el núcleo nuevo queda siempre por debajo del 16 %. Con el de hoy va del 17 al 39 %, siempre menos que aporrear con dagas sin la rama. Gana cuando le rompen la guardia y sus clics pasan a ser cadena.
- Un maestro, que casi no falla, va más rápido con Contrafilo y cadena (86 y 97 % del tiempo con espada) que metiendo Tormentas (100 y 107 %). La Tormenta vale por cortar a todos los que tienes delante.

**Qué se cambió respecto a los valores iniciales**, siempre el paso más corto que cumplía:

| Número | Antes | Ahora | Por qué |
|---|---|---|---|
| Doble filo | 25 % | 15 % | Con 25 %, aporrear ganaba el 28 % en el núcleo nuevo; con 20 %, 24 %, sin margen |
| Estamina de Cruz de acero | 3 | 3,5 | Repetirla ganaba el 34 % hoy |
| Cortes de la Tormenta | ×0,3 y ×1,5 | ×0,35 y ×1,8 | Usarla era más lento que la espada (103 %) en el núcleo nuevo |

## Se prueba

- En `core`: la elección de forma, cada línea de la lista; tiempos y daños; árbol, costes y ascuas; mundo viejo con Vhal vencido.
- Con el robot, `TwinBladesScenes`: cada forma con su daño, su distancia y su gesto de lado, de frente y en primera persona; Contrafilo contra una pared, al borde de un hueco y con el enemigo en movimiento; sin estamina; con espada no sale; el árbol en tres tamaños de ventana; las nueve ascuas de Vhal.
- Con el robot, `TwinBladesFoeScenes` y `DeepScenes`: las cuatro formas contra cada rival, cada guardián y Vhal, y un duelo de verdad contra el Caballero de Runas (parar, Contrafilo, Tormenta), con los dos núcleos. El escudo del Centinela para de frente las formas, como para la cadena; Contrafilo lo pasa y corta por la espalda.
- Partida completa (D-049).
- **Juzga el dueño:** si se siente rápido, si el gesto de cubrirse y pegar es cómodo, y el sonido.
