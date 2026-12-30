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

**Visto al unir la primera entrega (2026-12-30), solo con el núcleo nuevo encendido.** Para la tarea 1.08, que sigue con los gestos:
- Atacar en pleno planeo: el cuerpo pasa de tumbado a erguido en un tick (`layers-glide-click-side`). `HalfMix.change` recorta también las piernas y la raíz al tiempo que queda hasta el contacto.
- Guardia dentro de una voltereta: ya para golpes, pero no se ve hasta 6 ticks después; antes, 2 (`arena-cuts-roll-guard`). La ventana de parry pasa entera sin verse.
- Lo que se corta (dash rechazado, golpe al cambiar de arma) tarda 6 ticks en soltarse; antes, 3 (`body-dash-refused`, `arena-cut-late-by-*`).
- El mandoble en primera persona sigue sobre la mira dos ticks después del contacto (`measure-contact-greatsword-new`). Una sola foto: hacen falta más.
- Las dagas tiemblan 3 ticks al acabar la serie en primera persona (`body-eyes-daggers`), y tras la cruz de acero se atraviesan un tick (`twin-form-cross-eyes-new`).
- El rayo sostenido vuelve de golpe a la mano tras una picada (`layers-plunge-bolt-front`).
- El arranque de cada golpe se dibuja entre medio tick y uno más tarde. El contacto no cambia.
- El mandoble alzado atraviesa el casco, y la armadura abre una línea en la rodilla doblada (`layers-dash-armor`, `layers-run-armor`). Es de los gestos y del dibujo de antes.

**Visto en la saga (2026-12-30)**
- En una pantalla de 320 x 240, la caja de las líneas pisa el borde del inventario abierto (`story-lines-small`).
- El suelo de la Forja chica es muy oscuro a la altura de los ojos; el borde de brasas se ve como una línea fina.

**Escenas por afinar:** `map-cave` y `gorm-poses` (foto tardía), `ruin-blocks` (esperar más de 20 ticks a que sea de noche), `impact-struck` (el zombi arde: ponerle casco), `sworn-story-bastion` (Oren cae después de la foto; su caída se ve bien en `sworn-dies-oren`), `arena-dash-hit-11` (fotos después del clic), `deep-slag` (esperar a que se dibuje la sala).

## Lo que juzga el dueño

- Golpes en primera persona: la hoja se ve de plano y grande. ¿Bien, o demasiado? ¿El mandoble, peso o estorbo?
- Estela de acero: ¿más fuerte, más débil o ninguna? ¿Se queda junto al arco blanco de Minecraft?
- Dagas: dos estelas en X cerca de la mira y los puños juntos. ¿Ágil o distrae?
- La picada y usar una puerta siguen con la espada de canto. ¿Que también enseñen la hoja?
- El dash a mitad de precio y el 20 % más de velocidad: ¿se sienten bien? Los rivales también son más rápidos: ¿presión justa o demasiado pegados?
- Al atacar en pleno dash (núcleo nuevo), las piernas siguen la zancada y solo el torso y los brazos dan el tajo. ¿Bien, o que el tajo cambie también las piernas?
- Tras una picada, el primer tajo empieza con las piernas juntas. ¿Molesta?
- Textos de los cuatro dones. Cuerpo suelto: «Te cuelgas de los bordes y pasas los muros bajos». Golpe callado: «Quien no te ha visto cae de un golpe». Aliento: «Sopla y apaga. Aguántalo y nadie oirá tus pasos». Quiebre: «Con su postura rota, un golpe tuyo lo remata».
- La Forja chica por dentro: disco de hierro con borde de brasas sobre un fondo de fuego (`place-anvil`).
- Una frase de 3 segundos al entrar dice cómo se sale. ¿Basta? El botón «Salir del fuego» va el último del menú de pausa.
- Con el núcleo nuevo, un brillo blanco recorre la espada cuando es el momento de volver a pulsar. En primera persona es fuerte. ¿Ayuda o molesta?
- Medio segundo de pie sobre las brasas para salir: ¿bien, o saca sin querer?
- Las líneas de las escenas suenan como una página que se pasa. ¿Más bajo, o sin sonido? ¿Da tiempo a leerlas?
