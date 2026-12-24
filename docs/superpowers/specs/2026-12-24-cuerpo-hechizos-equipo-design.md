# Cuerpo articulado, dos hechizos y equipo propio: diseño

**Fecha:** 2026-12-24. **Estado:** aprobado por el dueño ("Todo nomas, mejora exponencialmente todo, y agrega todo lo que te pedi"), con los detalles delegados en el asistente (D-051). Parte de la propuesta `2026-12-24-cuerpo-y-dos-hechizos-propuesta.md`; lo que aquí se dice manda sobre ella.

## 1. Qué se quiere

Que Steve se mueva como una persona, que cada habilidad tenga su gesto, dos hechizos nuevos con la animación de la mano en primera persona, y un juego de herramientas, armas y armaduras propias. Nombres, arte y sonidos propios (regla 8): la referencia que pasó el dueño sirve para la idea y el ritmo, no para copiar.

## 2. Cuerpo

- **Esqueleto.** Los brazos y las piernas de Minecraft se cortan en dos (codo y rodilla) con la misma piel. El torso gira sobre la cintura y lleva los brazos y la cabeza (la cabeza se mueve pero sigue mirando a donde mira el jugador). `root` gira y mueve todo sobre la cadera. La armadura se dobla igual; lo que se sostiene cuelga del antebrazo.
- **Marcha.** Las rodillas y los codos se doblan solos al caminar, correr y agacharse, sin clip.
- **Reglas de un gesto.** Anticipación (1 o 2 ticks, sin mover el momento del impacto), el giro nace en la cadera, sigue en los hombros y termina en la mano, el gesto se pasa un poco y vuelve, y los pies sostienen.
- **Capas.** `upper`: caminando, las piernas las lleva la marcha. `full`: el clip manda en todo (dash, salto, caída).
- **Mano que lanza.** La principal si está vacía; si sostiene algo, la otra, con el clip en espejo.
- **Los demás jugadores** ven los mismos gestos (`AnimNetwork`).

| Acción | Gesto |
|---|---|
| Tajos 1 a 3 | Cadera, paso y codo; el tercero con las dos fases más marcadas |
| Dash (4 direcciones) | Se inclina hacia donde va, rodillas dobladas, frena al salir |
| Doble salto | Rodillas al pecho, los brazos empujan hacia abajo, se estira |
| Caída fuerte (3 bloques o más) | Las rodillas absorben, una mano busca el suelo |
| Descarga | Brazo atrás al cargar; palma adelante al soltar; el hombro acusa el golpe |
| Égida | Antebrazo cruzado al frente, un pie atrás |
| Repulsión | Se recoge y abre los brazos de golpe |

## 3. Hechizos nuevos

**Lejanía** (`farness`, tecla **Z**, mantener). Todo lo que se acerca frena cuanto más cerca está y nunca llega a tocarte, desde cualquier lado. Las flechas quedan suspendidas y caen al soltar; los enemigos caminan sin alcanzarte; los golpes cuerpo a cuerpo y las explosiones de fuera no hacen daño. No frena a los aliados ni a las mascotas propias, ni protege de caídas, fuego, ahogo ni hambre. Gesto: mano en alto con dos dedos juntos. Cuesta 5 al levantarla y 12 por segundo, sin recuperar esencia mientras dura; se cae sola al agotarse. Radio 3,5 bloques.

**Convergencia** (`convergence`, tecla **Y**, mantener y soltar). Una luz azul en un dedo; a los 0,5 s, una roja en el otro (los dedos en V); al segundo los dedos se juntan y las luces se funden en una esfera violeta; hasta los 2 s crece y se abre un anillo; al soltar, un gesto seco de la mano la lanza. La esfera crece en vuelo, atraviesa enemigos (a cada uno una vez), arrastra partículas y deja rayos breves; la mano queda abierta. Cuesta 80, se cobra al lanzar; daño de 30 a 40 según la carga; recarga de 20 s; soltar antes del segundo la cancela gratis; pasados 5 s se cancela. No rompe bloques salvo que se active en la configuración.

**Mano con dedos.** En primera persona, los hechizos se hacen con una mano de cubos con palma y cinco dedos de dos falanges, coloreada con la piel del jugador. Aparece solo durante el gesto. Los clips la mueven con `wrist`, `thumb`, `index`, `middle`, `ring` y `pinky`.

## 4. Equipo propio

Material: **vesperita**, un mineral violeta oscuro con vetas verdes (el verde de la esencia).

- **De dónde sale:** mena en el Overworld entre las capas -64 y 16, rara, se pica con hierro; variante de pizarra profunda. Suelta vesperita en bruto; al horno da lingotes. Bloques de bruto y de lingote.
- **Nivel:** entre el hierro y el diamante en defensa y daño, y cada pieza aporta esencia. Quien juega de hechicero la prefiere; el diamante sigue siendo mejor protección pura.
- **Armadura** (4 piezas): cada pieza suma 10 de esencia máxima; el conjunto completo, además, 25 % más de recuperación. Se hace con atributos propios (`doomforge:max_essence`, `doomforge:essence_regen`), así se ve en la descripción del objeto y otras cosas podrán usarlos.
- **Herramientas:** pico, hacha, pala y azada.
- **Armas:** **espada** de vesperita; **mandoble** (lento, más daño y alcance) y **dagas** (rápidas, corto alcance). Todas usan el combo propio; mandoble y dagas cambian sus tiempos y daños con un perfil por etiqueta (`doomforge:heavy_weapons`, `doomforge:light_weapons`).
- Pestaña creativa propia, recetas, tabla de botín, etiquetas, traducciones, modelos y texturas dibujadas para el mod.

## 5. Fuera de esto

Filo arcano, enemigos nuevos y niebla siguen en sus etapas. Los modelos de armadura de otros mods no se doblan en el codo.
