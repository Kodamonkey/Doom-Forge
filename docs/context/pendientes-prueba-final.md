# Lo que falta probar y mejorar al cerrar la entrega

Regla: D-080. Cada rama juega sus escenas al unirse. Lo que aun así quede sin jugar, sin mirar o en duda se anota aquí, y se resuelve al cerrar la entrega. Quien une una rama añade lo suyo.

## Cómo se cierra una entrega

1. Partida completa del robot, mundo con terreno, mundos de muestra, dos jugadores y `runServer`. Mirar todas las láminas.
2. Clasificar cada fallo: **error** (se corrige el mod), **regla cambiada** (se reescribe la escena citando el diseño) o **escena frágil**.
3. Corregir por grupos, repetir lo tocado y volver a 1 hasta que salga limpia.
4. Al final de la saga el dueño juega y da su lista (D-075). Se repite el ciclo con ella.

## Escenas construidas y nunca jugadas

| Tarea | Escenas | Qué hay que mirar |
|---|---|---|

## Fallos de la partida completa

Ninguno abierto. La del 2026-12-29 por la noche, con la beta `0.1.0-beta.1`, dio 2 fallos de 3165, los dos de la escena y ya corregidos. Los 15 de la partida anterior pasan.

## Visto en las láminas

**Por corregir**
- La estela cruza la cara en tercera persona (`gear-daggers-3rd`, `gear-left`) y a veces queda como una línea suelta lejos de la hoja, sobre todo en críticos y golpes de dash (`arena-dash-hit-side`, `arena-critical-far`).
- El mandoble en primera persona cruza la mira y tapa al enemigo en el contacto (`measure-contact-greatsword`).
- La sala: el mapa redondo tapa el final de las líneas; el cartel «Maestro» y la cabeza del poste tapan el tablero.
- Tras un golpe de dash o un crítico, el jugador queda metido en el cuerpo del enemigo (`arena-cuts-dash-hit`, `arena-string`); al rodar atraviesa las piernas del Caballero (`arena-sweep-roll`). Ya pasaba antes.
- La onda verde del Filo arcano vuelve transparentes partes del enemigo (`arms-last-blade-cut`, `edge-combo`). Ya pasaba antes.
- Guardia rota en primera persona: antebrazo grande y espada cortada (`guard-break`). Ya pasaba antes.

**Dudas**
- `deep-slag`: la embestida de Vhal quizá no arrancó o se cortó.
- `arena-knight-follows`: quien retrocede andando recibe 16 de daño, antes 8.
- `rival-white-guard`: tras desviar, el Caballero queda más cerca y su hoja llega a la cabeza del jugador.
- `gorm-loses` t130: huecos de cielo en los muros de la sala; parecen trozos sin dibujar aún.
- Contactos dibujados uno o dos ticks más tarde que antes en varias `arena-*`, con el mismo daño.
- Fotos perdidas en `bolt-tap` (t02) y `twin-body-back-eyes` (t08 a t10).
- `rival-poses-knight`: la cámara de la escena debe alejarse, por el paso más largo.

**Visto en la beta: detalles del mod, ninguno impide jugar**
- El Contrafilo, en primera persona, cruza la cabeza del enemigo: unos 2 ticks de pantalla tapada (`twin-form-counter-eyes`).
- La cabeza entra en la pared al acabar contra ella un dash en el aire o un salto de pared (`wall-dash`, `wall-shaft`).
- El eco de Vhal pegado a la cámara tapa la vista un momento (`deep-echo-eyes`). Podría verse más tenue de cerca.
- Dentro de un chorro de fuego las llamas tapan la vista (`foundry-jets`). Quizá sea lo justo.
- El fuego de la onda del Centinela sale uno o dos ticks antes de que el martillo toque el suelo (`bestiary-wave`).
- Un árbol puede crecer delante de la puerta de una ruina. En las tres miradas se entra sin romper nada, y en la torre estorba la vista.

**Escenas por afinar:** `map-cave` y `gorm-poses` (foto tardía), `ruin-blocks` (esperar más de 20 ticks a que sea de noche), `impact-struck` (el zombi arde: ponerle casco), `sworn-story-bastion` (Oren cae después de la foto; su caída se ve bien en `sworn-dies-oren`), `arena-dash-hit-11` (fotos después del clic), `deep-slag` (esperar a que se dibuje la sala).

## Lo que juzga el dueño

- Golpes en primera persona: la hoja se ve de plano y grande. ¿Bien, o demasiado? ¿El mandoble, peso o estorbo?
- Estela de acero: ¿más fuerte, más débil o ninguna? ¿Se queda junto al arco blanco de Minecraft?
- Dagas: dos estelas en X cerca de la mira y los puños juntos. ¿Ágil o distrae?
- La picada y usar una puerta siguen con la espada de canto. ¿Que también enseñen la hoja?
- El dash a mitad de precio y el 20 % más de velocidad: ¿se sienten bien? Los rivales también son más rápidos: ¿presión justa o demasiado pegados?
