# La rama wawi

El dueño pidió el 2026-12-25 una rama nueva del árbol, llamada **«wawi»**, enfocada en las habilidades de Soshiro Hoshina, el vicecapitán de *Kaiju No. 8*. Decisión D-070.

**Qué se toma y qué no.** Se toma el estilo: dos hojas cortas, velocidad, formas breves para cada distancia, contraataque y una ráfaga final. No se toman nombres de técnicas, dibujos, poses calcadas, sonidos ni el personaje (reglas 5 y 8 de `AGENTS.md`). El nombre de la rama lo puso el dueño y se escribe tal cual: `wawi`, en los dos idiomas.

**Certeza.** Los números son valores iniciales, sin jugar.

## Cómo se usa

Solo con armas ligeras: las dagas de vesperita y la Aguja velada (`doomforge:light_weapons`). Con otra arma la habilidad se conserva, pero no sale; su texto lo dice.

**Un solo gesto nuevo, sin teclas nuevas: cúbrete y pega** (clic derecho mantenido y clic izquierdo). Qué forma sale depende de la situación. Gana la primera que se cumpla y tengas aprendida:

1. **Tormenta de filos**, con las tres marcas de Calor y un enemigo a 4 bloques o menos.
2. **Contrafilo**, hasta 20 ticks después de un parry o de esquivar un golpe, con ese enemigo a 5 bloques o menos.
3. **Cruz de acero**, con un enemigo a 3 bloques o menos.
4. **Hoja de viento**, en cualquier otro caso.

Si no tienes ninguna que valga, el clic hace lo de hoy. Sin estamina suficiente tampoco sale, y se avisa como hoy.

## Las cinco habilidades

| Habilidad | Cuesta | Nace de | Qué hace |
|---|---|---|---|
| **Doble filo** | 1 | El centro | La segunda daga también corta: 2 ticks después de cada golpe de la cadena, otro corte del 25 % |
| **Hoja de viento** | 1 | Doble filo | Un corte de aire que vuela 10 bloques. Contacto de salida en 5, total 12; daño ×0,8; postura 6; 2 de estamina |
| **Cruz de acero** | 2 | Hoja de viento | Las dos hojas se cruzan. Contacto en 5, total 14; daño ×1,6; postura 22; alcance 3; arco 90°; 3 de estamina |
| **Contrafilo** | 2 | Cruz de acero | Atraviesas al enemigo y lo cortas por la espalda. 4 ticks, sin recibir daño; ×1,8; postura 15; 3 de estamina. Si detrás no cabes, te quedas delante y el corte sale igual |
| **Tormenta de filos** | 3 | Contrafilo | Nueve cortes de ×0,3, uno cada 3 ticks desde el 4, y un último de ×1,5 en el 32. Avanzas con el enemigo. Gasta las tres marcas; postura 3 por corte y 15 el último; 4 de estamina. Se puede cortar con dash o guardia entre golpe y golpe |

- Los topes de daño y las defensas de cada enemigo valen como para cualquier golpe. Lo que no hiere al resto tampoco lo hieren estas formas.
- Ninguna forma toca a otro jugador si el PvP está apagado.
- Cliente y servidor deciden con la misma regla de `core` (`FormChoice`); el servidor comprueba arma, habilidad, estamina, distancia y tiempo.
- Funciona igual con `combat.newCore` puesto o quitado.

## Ascuas

La rama cuesta 9 y el árbol pasa de 27 a 36. Hoy hay 30 ascuas. **Vhal da 9 al vencerlo**, una vez por jugador (`EmberSource.VHAL`, al final de la lista): 39, y sobran 3, igual que hoy, para no obligar a encontrar cada fuente. Quien ya lo venció las recibe al entrar al mundo. Desde la primera ascua se puede empezar por wawi.

## Qué se ve

- **El árbol:** una rama nueva hacia arriba a la izquierda, entre movimiento y espada, con el nombre `wawi` y cinco iconos propios. Nada puede quedar tapado en la ventana más chica que hoy cabe.
- **El cuerpo:** cinco gestos propios de dos manos, con la cadera baja y las hojas a distinto tiempo, también en primera persona. Los cortes dejan una estela fina, violeta claro, dibujada por el mod.
- **Avisos:** la primera vez que aprendes una forma, un consejo de una línea con las teclas reales.

## Equilibrio

- Aporrear con dagas y Doble filo no gana al Caballero más del 25 % (`PlayerSim`).
- Repetir una sola forma sin mirar tampoco.
- Un buen jugador con la rama entera tarda entre el 75 % y el 100 % de lo que tarda con espada.

## Se prueba

- En `core`: la elección de forma, cada línea de la lista; tiempos y daños; árbol, costes y ascuas; mundo viejo con Vhal vencido.
- Con el robot, `WawiScenes`: cada forma con su daño, su distancia y su gesto de lado, de frente y en primera persona; Contrafilo contra una pared, al borde de un hueco y con el enemigo en movimiento; sin estamina; con espada no sale; el árbol en tres tamaños de ventana; las nueve ascuas de Vhal.
- Partida completa (D-049).
- **Juzga el dueño:** si se siente rápido, si el gesto de cubrirse y pegar es cómodo, y el sonido.
