# Lo que falta probar y mejorar cuando todo esté construido

Regla: D-079. Mientras se construye la saga no se abre el juego. Todo lo que quede sin jugar, sin mirar o en duda se anota aquí, y con esta lista empiezan las rondas de prueba y mejora. Quien une una rama añade lo suyo.

## Cómo se hace al final

1. Partida completa del robot, mundo con terreno, mundos de muestra, dos jugadores y `runServer`. Mirar todas las láminas.
2. Clasificar cada fallo: **error** (se corrige el mod), **regla cambiada** (se reescribe la escena citando el diseño) o **escena frágil**.
3. Corregir por grupos, repetir lo tocado y volver a 1 hasta que salga limpia.
4. Dueño: juega y da su lista. Se repite el ciclo con ella.

## Escenas construidas y nunca jugadas

| Tarea | Escenas | Qué hay que mirar |
|---|---|---|

## Fallos de la partida completa del 2026-12-29 (15 de 3134)

Partida de dash, velocidad, espadas, simulador y mundos de muestra juntos. Servidor: llegó a `Done (`. Se corrigen en código; falta volver a jugar estas escenas: `gorm-blows`, `gorm-leaves`, `sworn-without-pillars`, `sworn-tower-dark`, `fight-bolt-face`, `measure-phrase`, `arena-knight-steps`, `arena-room-falls` y, con terreno, `path-all`.

## Visto en las 755 láminas de esa partida

**Por corregir**
- La estela pálida sale con las manos vacías (`body-others`, `body-horse-gesture`): `BladeTrail.OnBody` no mira si hay arma. Falta saber si pasa jugando.
- La estela cruza la cara en tercera persona (`gear-daggers-3rd`, `gear-left`) y a veces queda como una línea suelta lejos de la hoja, sobre todo en críticos y golpes de dash (`arena-dash-hit-side`, `arena-critical-far`).
- El mandoble en primera persona cruza la mira y tapa al enemigo en el contacto (`measure-contact-greatsword`).
- `arena-room-falls`: un zombi normal de más, en llamas, tapa el tablero.
- La sala: el mapa redondo tapa el final de las líneas; el cartel «Maestro» y la cabeza del poste tapan el tablero.
- Tras un golpe de dash o un crítico, el jugador queda metido en el cuerpo del enemigo (`arena-cuts-dash-hit`, `arena-string`); al rodar atraviesa las piernas del Caballero (`arena-sweep-roll`). Ya pasaba antes.
- La onda verde del Filo arcano vuelve transparentes partes del enemigo (`arms-last-blade-cut`, `edge-combo`). Ya pasaba antes.
- Guardia rota en primera persona: antebrazo grande y espada cortada (`guard-break`). Ya pasaba antes.

**Dudas**
- `deep-slag`: la embestida de Vhal quizá no arrancó o se cortó.
- `arena-knight-follows`: quien retrocede andando recibe 16 de daño, antes 8.
- `rival-white-guard`: tras desviar, el Caballero queda más cerca y su hoja llega a la cabeza del jugador.
- Un tronco delante de la puerta del bastión (`sworn-land-bastion`, `ruin-land-fallen-bastion-0`): comprobar que un árbol no pueda taparla.
- `gorm-loses` t130: huecos de cielo en los muros de la sala; parecen trozos sin dibujar aún.
- La caída de Oren no se ve en `sworn-land-bastion`.
- Contactos dibujados uno o dos ticks más tarde que antes en varias `arena-*`, con el mismo daño.
- Fotos perdidas en `bolt-tap` (t02) y `twin-body-back-eyes` (t08 a t10).
- `rival-poses-knight`: la cámara de la escena debe alejarse, por el paso más largo.

## Lo que juzga el dueño

- Golpes en primera persona: la hoja se ve de plano y grande. ¿Bien, o demasiado? ¿El mandoble, peso o estorbo?
- Estela de acero: ¿más fuerte, más débil o ninguna? ¿Se queda junto al arco blanco de Minecraft?
- Dagas: dos estelas en X cerca de la mira y los puños juntos. ¿Ágil o distrae?
- La picada y usar una puerta siguen con la espada de canto. ¿Que también enseñen la hoja?
- El dash a mitad de precio y el 20 % más de velocidad: ¿se sienten bien? Los rivales también son más rápidos: ¿presión justa o demasiado pegados?
