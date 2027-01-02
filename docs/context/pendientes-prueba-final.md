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

## Abierto en las ramas sin unir (2027-01-02)

Las partidas del robot están en pausa (D-101). Esto queda por jugar:

| Rama | Qué falta |
|---|---|
| `e1/blade` | 1.15: `gesture-`, la segunda mitad de lo que toca y las escenas de dos jugadores (también `pair-silent`). Revisión de toda la rama |
| `e1/clavo` | `clavo-leaves`, `pair-clavo-late` y el resto de `clavo-`, tras las correcciones de la revisión |
| `e1/bastion` | `camp-back`, `camp-plain`, `camp-home` y el resto de `camp-`, con el arquero en las almenas |
| `e1/lessons` | `pair-lesson` y los tres mundos de muestra. Revisión |

Con todo unido: los tres mundos de muestra, el terreno, dos jugadores y `runServer`.

- `act-swing-late-5` y `arena-lift-swing-late-5` fallan a veces en partidas largas, con el ordenador cargado, y pasan solas (3 de 3). Ya pasaba sin las ramas nuevas.
- La brasa guía (`PathGuide`) no lleva al Bastión ocupado, aunque el diseño lo pide (`partes/6-mundo.md`, sección 6). `Camps.held(server)` da el sitio.

## Fallos de la partida completa

Ninguno abierto. La del 2026-12-29 por la noche, con la beta `0.1.0-beta.1`, dio 2 fallos de 3165, los dos de la escena y ya corregidos. Los 15 de la partida anterior pasan.

## Visto en las láminas

**Por corregir**
- La estela cruza la cara en tercera persona (`gear-daggers-3rd`, `gear-left`) y a veces queda como una línea suelta lejos de la hoja, sobre todo en críticos y golpes de dash (`arena-dash-hit-side`, `arena-critical-far`).
- El mandoble en primera persona cruza la mira y tapa al enemigo en el contacto (`measure-contact-greatsword`).
- La sala: el mapa redondo tapa el final de las líneas; el cartel «Maestro» y la cabeza del poste tapan el tablero.
- Tras un golpe de dash o un crítico, el jugador queda metido en el cuerpo del enemigo (`arena-cuts-dash-hit`, `arena-string`, `pair-act-4`, `pair-act-8`); al rodar atraviesa las piernas del Caballero (`arena-sweep-roll`). Ya pasaba antes.
- La onda verde del Filo arcano vuelve transparentes partes del enemigo (`arms-last-blade-cut`, `edge-combo`). Ya pasaba antes.
- Guardia rota en primera persona: antebrazo grande y espada cortada (`guard-break`). Ya pasaba antes.
- Con la armadura puesta, las piezas del hombro se cruzan en la pose de prueba que dobla todo a la vez (`gear-armor`). No se ha visto en un gesto real.
- Mirando muy abajo con la guardia alta, la coronilla toca la hoja (`stance-plunge-guard`). Ya pasaba antes.
- **La chispa del parry se queda atrás** cuando hay un amigo con retraso cerca y quien desvía sale con un dash (`pair-answer-then`). El golpe espera hasta 4 ticks y la chispa se pone donde está el jugador entonces, no donde lo recibió. Arreglo: que `PendingBlow.Seen` guarde ese sitio y `ServerGuard` (`parry`, `block`, `shatter`) se lo pase a `Blows.contact`.
- El nombre de quien se desliza: además de bajar, salta a la altura de pie antes de que el cuerpo se levante (`pair-stance-seen` t11, `pair-stance-late-slide`). Arreglo: `LowBody.onSize`, con su propio sitio para el nombre.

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

**Visto con el núcleo nuevo encendido (2026-12-30)**
- Saltos de postura en un tick: lo que corta el aterrizaje de una picada (`stance-plunge-guard`, `-strike`, `-critical`), el golpe al deslizarse (`stance-slide-hit`) y el paso de deslizarse a gatear bajo un techo largo (`stance-slide-gap-long`).
- Tras la cruz de acero las dagas se atraviesan un tick (`twin-form-cross-eyes-new`, t14). Está en el gesto, no en la mezcla.
- Guardia dentro de una voltereta: los brazos se ven desde el tick siguiente; la hoja, desde t10.
- El arranque de cada golpe se dibuja entre medio tick y uno más tarde. El contacto no cambia.
- El mandoble alzado atraviesa el casco, y la armadura abre una línea en la rodilla doblada (`layers-dash-armor`, `layers-run-armor`).
- A gatas tras deslizarse, la espada se mete en el techo: es la postura de Minecraft.
- Visto por otro jugador, el nombre de quien se desliza baja y queda medio tapado (`pair-stance-seen`).
- Clavar a alguien que está en el suelo lo levanta algo más de un bloque, como el tercer golpe del combo.
- El 17 % de los clics hechos justo tras una guardia en el contacto se pierde (`measure-phrase-new`); la meta es 2 %.
- Un clic que llega uno o dos ticks tarde tras una picada puede esperar hasta el tick 8. Leído, no visto.

**Visto en la saga (2026-12-30)**
- En una pantalla de 320 x 240, la caja de las líneas pisa el borde del inventario abierto (`story-lines-small`).
- El suelo de la Forja chica es muy oscuro a la altura de los ojos; el borde de brasas se ve como una línea fina.
- De frente, la hoja de la cinta de Zarza y su nudo se ven de canto: trazos sueltos junto a la cabeza (`people-stage-eat`, `zarza-steps-back`).

- La mano de Zarza le atraviesa la cara desde dentro cuando alguien se le echa encima (`people-corridor` t105 a t107), y la de Yesca queda pegada a la mejilla al hablar (`people-tap-after-kept` t20). El gesto no sigue bien el giro de la cabeza.
- Al cambiar la daga por otra cosa en pleno golpe, un trozo de estela queda suelto un momento (`twin-form-wind-breaks-offhand`). Ya pasaba antes.

**Visto en los jefes (2026-12-30)**
- Muy cerca de Gorm o de Vhal, su cuerpo llena la pantalla y no se lee el gesto (`gorm-duel` t480, `deep-brawl` t120). Ya pasaba antes.
- Pegarse a un pilar no deja a salvo de Gorm: en cada lado cayeron 6 o 7 golpes en 20 segundos (`gorm-pillar-hugged`). En `gorm-duel` el robot se traba contra un pilar y salta las ondas: fallo del robot, por eso el primer duelo se alarga.

**Construido y sin jugar todavía**
- Sigilo encendido (`stealth.world`): asalto de verdad a una aldea, esconderse en la Bruma, hoja encendida, planear, colgarse, invisibilidad, y el ruido real de dash, flecha, rayo y cofre.
- Los cuatro jefes golpeando a un jugador con retraso; una red real, con pérdidas.
- Levantar y golpear en el aire con dos jugadores de verdad.
- Zarza y Yesca en terreno normal: casa amueblada, escaleras y losas. Ningún sonido suyo se ha oído.
- Coste de los sentidos con 100 enemigos: 0,11 ms por tick en caliente; entre 1 y 2 ms los primeros segundos.
- `people-tap-after-kept` falló una vez de siete (Yesca no contestó) y no se sabe por qué: mirarla en la partida de cierre.

**Construido en la tercera tanda y sin jugar todavía (2026-12-30)**
- Agarrarse a un borde mientras Ysra pelea, y desconectarse de verdad colgado (hoy se prueba lanzando el aviso de entrada a mano).
- Un brasero apagado al salir y volver a entrar al mundo, y su vuelta esperando el minuto entero.
- El golpe guardado tras un parry seguido de hechizo, cambio de arma, rodar, deslizarse o levantar: solo se juegan dash y guardia.
- Acciones: una guardia rota, salir del juego a mitad de una, un proyectil devuelto por un rival o cuyo dueño se fue.
- Duelo cara a cara con un foso en medio; creepers, brujas y conjuradores no esperan su turno durante el duelo.
- Los duros no pierden nada con un soplo: el diseño les quita un amago y todavía ninguno amaga.
- Piglins, brutos y hoglins no se apartan de quien está en alto.
- No hay gesto del cuerpo al soplar o callar, ni la mano en el borde en primera persona (E2).
- La guía no nombra la Respuesta.
- `deep-hides` falla a veces (2 de 10: Vhal decide con dados). `foe-pillar` falla dos comprobaciones con `-Pcore=new` a propósito: el grupo ahora se aparta. `foe-spam` falló una de 15 con `-Pcore=new`, sin causa conocida.

**Equilibrio con el núcleo nuevo, antes de encenderlo (1.20 y 1.32)**
- Solo con dash se gana más de la meta (35 %) al Arcanista (59 %), Ysra (52 %), Gorm (99,6 %) y Vhal (85 %). Aporrear con arma pesada gana siempre a Ysra. Simulador, 2000 duelos.

**Escenas por afinar:** `map-cave` y `gorm-poses` (foto tardía), `ruin-blocks` (esperar más de 20 ticks a que sea de noche), `impact-struck` (el zombi arde: ponerle casco), `sworn-story-bastion` (Oren cae después de la foto; su caída se ve bien en `sworn-dies-oren`), `arena-dash-hit-11` (fotos después del clic), `deep-slag` (esperar a que se dibuje la sala), `gorm-poses` (Gorm se sale del cuadro), `arena-room-platform` (cinco fotos con el mismo nombre), `pair-stance-late-plunge` (el otro se ve como un punto), `measure-phrase-late-new` y `pair-defends-*` (con dos juegos a la vez el retraso se estira; repetir solas).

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
- **En el aire (sala, puesto «Aire»):** al saltar, ¿saltas siempre, o a veces levantas al enemigo sin querer? Levantar, dos golpes y clavar: ¿da tiempo? Rodar al caer (3 ticks justo, 6 en total): ¿justo, estricto o fácil?
- **Deslizarse:** velocidad, distancia, cámara baja, sonido y polvo. La picada suelta antes (guardia a los 3 ticks, golpe a los 5): ¿justo o demasiado ligera?
- Las dagas tardan 4 ticks en volver al reposo en primera persona. ¿Tranquilo o lento?
- **Con mala conexión** (100 a 200 ms): ¿es justo que un golpe hiera hasta 0,2 segundos después de verlo llegar?
- **Sigilo:** ¿se entiende por qué te vieron, con el párpado, el arco ámbar y el latido? ¿Bastan 0,7 segundos para cortar el grito? ¿Arco demasiado grande para una duda? ¿Volumen? Agachado se anda a tres cuartos: ¿bien en todas partes?
- **Zarza y Yesca:** colores, caras y silueta. El martillo suena cada 2 segundos: ¿cansa? Que se aparten a medio segundo y que Zarza retroceda ante tu guardia: ¿natural? Yesca señala a los enemigos con el martillo en la mano.
- Sus frases inventadas. Zarza: «Si un día no estoy, la manzana es tuya.», «Buen día para el camino. Lástima de hoy.», «Hoy no es.» Yesca: «Este hierro se ha levantado con mal pie. No lo mires fijo.», «Dale la vuelta con cariño. Él lo haría contigo.», «¡Ahí!»
- **Cornisas:** toque cuelga y mantener sube: ¿natural, o sube sin querer? ¿Bastan 3 segundos y dos golpes colgado en pelea? ¿Velocidad al saltar un muro? ¿Se entiende por qué la Torre no se deja trepar?
- **Aliento:** Ctrl izquierdo corre y hace dash, y el dash rompe el silencio: para correr callado hay que ir ya corriendo. ¿Molesta? ¿Bien el soplo (sonido, alcance de 4, un cuarto de barra), los 12 segundos callado y el segundo y medio de ceguera? ¿Se entiende la barra roja en la Bruma?
- **Espada:** el medio paso de la cadena: ¿ayuda, o te mueve el juego? Con retraso, el gesto del crítico pasa a Respuesta a medias: ¿se acepta? ¿Se entiende cómo elegir X y C? El tajo bajo del mandoble levanta un bloque antes de tumbar.
- **Dibujos de los golpes** (línea, arcos, círculo): ¿ayudan o sobran? Uno de cada tres golpes de zombi es ancho: ¿bien? El grupo que se aparta a 8 bloques: ¿listo, o se rinde? ¿Demasiado fácil ganarle la espalda a un enemigo común?
- **Soldados de cera:** aspecto, voces y nombres en inglés (Taper, Tall Taper, Candle Sergeant). El arquero, ¿justo o pesado?
- **Cara a cara:** ¿los amagos engañan con justicia? ¿Bien las barras y el silencio? ¿Se descubre solo?
