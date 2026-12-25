# Hoja de ruta

Última actualización: 2026-12-24.

## Estado general

| Etapa | Qué entrega | Estado | Diseño | Plan |
|---|---|---|---|---|
| 0. Preparación | Herramientas instaladas, investigación, diseño, plan | **Hecha** (2026-12-19) | | |
| 1. Movilidad | Doble salto, dash (en el aire y en el suelo) con invulnerabilidad, control aéreo, movimiento ágil en el suelo, estamina | **Hecha** (2026-12-20); el dueño la probó en el juego | Sección 7 del diseño | `docs/superpowers/plans/2026-12-19-etapa-1-movilidad.md` |
| 2. Hechicería y duelistas | Hechicería (2a), Filo arcano (2b), Caballero rúnico y sistema de duelo (2c), Arcanista renegado (2d), esquive en mobs de Minecraft (2e) (D-037) | En curso (Parte 2a) | `docs/superpowers/specs/2026-12-20-etapa-2-design.md` (incluye `2026-12-20-hechiceria-design.md`, aprobado) | Uno por parte (D-040). 2a: `docs/superpowers/plans/2026-12-21-etapa-2a-hechiceria.md` |
| Combate propio | Combo de espada, estamina propia, quitar Epic Fight, guardia/parry/crítico, cámara de hombro, gestos de hechizos (D-045, D-046) | En curso (paso 1); diseño aprobado (2026-12-21) | `docs/superpowers/specs/2026-12-21-combate-propio-design.md` | Uno por paso. Paso 1: `docs/superpowers/plans/2026-12-21-combate-propio-paso-1.md` |
| 3. La Bruma | Zonas de niebla, temporizador, Farol de guarda, aparición de mobs, botín | Sin empezar | Sección 9 (a nivel de enfoque) | Por escribir |
| 4. Primera persona | Indicadores de borde, archivos de punto de vista, opciones de comodidad | Sin empezar | Sección 10 (a nivel de enfoque) | Por escribir |

Diseño: `docs/superpowers/specs/2026-12-19-doomforge-design.md`.

## El corazón del mod y la etapa que sigue (D-052)

Peleas estilo souls: mobs difíciles, rápidos e inteligentes que se superan por habilidad, con parry, y con espada, magia y movimiento fluyendo como una sola cosa. Lo pidió el dueño el 2026-12-24 y manda sobre las demás prioridades. Es lo siguiente después de cerrar "Cuerpo, dos hechizos y equipo". **Falta el diseño**, repasado con el dueño.

| Orden propuesto | Qué | Estado |
|---|---|---|
| 1 | Guardia y parry, con postura que se rompe | Sin diseñar en detalle; base en el paso 4 del combate propio (D-046). Resolver antes qué pasa con estamina propia y quitar Epic Fight, que D-046 ponía primero |
| 2 | Mobs más rápidos y listos, nuevos y de Minecraft: golpes que se leen, esquivan, castigan, se coordinan | Hay diseño de la Etapa 2 (2c Caballero rúnico, 2d Arcanista, 2e mobs de Minecraft) por rehacer sin Epic Fight |
| 3 | Espada, magia y dash encadenados sin cortes; Filo arcano (espada encantada con magia, 2b) | Sin empezar. La tecla H está reservada para el Filo arcano |
| 4 | Jefes y la Bruma | Jefes: idea nueva, sin diseño. Bruma: Etapa 3 |

## Pedido por el dueño, sin diseñar todavía

El dueño lo pidió el 2026-12-24. Cada uno necesita su diseño repasado con el dueño y su plan antes de escribir código (regla 9 de `AGENTS.md`).

| Pedido | Qué dijo | Estado |
|---|---|---|
| Herramientas, armaduras y armas propias | Tienen que estar "sí o sí" | Falta el diseño. El combo ya acepta cualquier arma con la etiqueta `doomforge:combo_weapons` |
| Un cuerpo que se mueva como el de una persona: articular más a Steve y animar las habilidades | "Pensar en el movimiento corporal, la dinámica de una persona". Hoy solo se animan los tres tajos, de la cintura para arriba. Cambia la sección 9 y adelanta el paso 6 del diseño del combate propio | Propuesta en `docs/superpowers/specs/2026-12-24-cuerpo-y-dos-hechizos-propuesta.md`; falta que el dueño elija y el diseño |
| Dos hechizos nuevos: una barrera que frena lo que se acerca y un disparo violeta que nace de unir dos luces, con gestos de la mano | Inspirados en un personaje de anime y en un video que pasó. Con nombre y arte propios (regla 8) | Propuesta en `docs/superpowers/specs/2026-12-24-cuerpo-y-dos-hechizos-propuesta.md`; falta que el dueño elija y el diseño |

## Lo que bloquea el siguiente paso

Esta es la única lista de bloqueos; los demás archivos apuntan aquí.

La Etapa 1 está cerrada (2026-12-20). El dueño eligió seguir con la Etapa 2, ahora "hechicería y duelistas" (D-037).

- **Cambio de rumbo (2026-12-21, D-045, D-046):** DoomForge deja de depender de Epic Fight, de a poco. El diseño del combate propio está escrito y revisado: `docs/superpowers/specs/2026-12-21-combate-propio-design.md`, en la rama `combate-propio`. El dueño lo aprobó el 2026-12-21. **En curso: el paso 1 (combo de espada)**, con el plan `docs/superpowers/plans/2026-12-21-combate-propio-paso-1.md`. Orden: combo de espada, estamina propia, quitar Epic Fight, guardia/parry/crítico, cámara de hombro, gestos de hechizos, rediseño de enemigos. Las Partes 2b a 2e quedan en pausa hasta el rediseño de enemigos.
- **Bloquea el cierre del paso 1:** que el dueño juegue la lista corta de `docs/context/pruebas-combate-paso-1.md` y vea las decisiones D-047 a D-050.
- **Bloquea lo que sigue:** que el dueño elija qué se diseña primero (tabla de arriba, o el paso 2, estamina propia).
- El dueño aprobó el diseño de la Etapa 2 el 2026-12-20 (`docs/superpowers/specs/2026-12-20-etapa-2-design.md`).
- El código de las Tareas 1 a 6 de la Parte 2a está hecho y revisado (2026-12-21), incluida la revisión final de toda la rama y sus correcciones.
- **Bloquea el cierre de la Parte 2a:** las pruebas del dueño en el juego de las Tareas 3 a 7 (la Tarea 7 es la matriz completa), en la lista `docs/context/pruebas-etapa-2a.md`. Se le entregan juntas, después de la revisión final, y no tarea por tarea (D-042).
- **Bloquea también:** que el dueño revise las decisiones D-041 a D-044, tomadas por el asistente (coordinador) durante la construcción.

Preguntas abiertas para el dueño (salieron de la revisión; el código no las resuelve):

- La Repulsión empuja y hiere a otros jugadores aunque el servidor tenga el PvP apagado. ¿Debe respetar el PvP apagado?
- La Descarga arcana ahora golpea al dragón del End (a través de sus partes); antes lo atravesaba sin hacerle daño. ¿Está bien así?

## Combate propio, paso 1: tareas

| # | Tarea | Estado |
|---|---|---|
| 1 | Núcleo del combo | Hecha (2026-12-24) |
| 2 | Núcleo de objetivos y daño | Hecha (2026-12-24) |
| 3 | Núcleo de animación | Hecha (2026-12-24) |
| 4 | Base común y Epic Fight callado | Hecha y probada en el juego por un agente (2026-12-24) |
| 5 | Golpes del combo (red, servidor y clics), sin animación | Hecha y probada en el juego por un agente (2026-12-24); falta que el dueño diga cómo se siente |
| 6 | Animación en tercera persona y para los demás | Hecha y vista en capturas por un agente (2026-12-24); falta la opinión del dueño. Nadie la vio todavía en otro jugador |
| 7 | Primera persona | Hecha y vista en capturas por un agente (2026-12-24); falta la opinión del dueño |
| 8 | Matriz de pruebas y cierre del paso 1 | Documentos y pruebas del agente hechos (2026-12-24); se cierra con la opinión del dueño |

## Etapa 2a: tareas

| # | Tarea | Estado |
|---|---|---|
| 1 | Núcleo de esencia, reglas y Descarga | Hecha (2026-12-21) |
| 2 | Núcleo de puntería, Égida, Repulsión y barra | Hecha (2026-12-21) |
| 3 | La esencia en el juego | Código hecho (2026-12-21); falta la prueba del dueño |
| 4 | Lanzar hechizos, con la Repulsión | Código hecho (2026-12-21); falta la prueba del dueño |
| 5 | Descarga arcana | Código hecho (2026-12-21); falta la prueba del dueño |
| 6 | Égida | Código hecho (2026-12-21); falta la prueba del dueño |
| 7 | Matriz de pruebas y cierre de la Parte 2a | Pendiente |

## Etapa 1: tareas

| # | Tarea | Estado |
|---|---|---|
| 1 | Proyecto que compila y carga con Epic Fight | Hecha (2026-12-20); falta la prueba del dueño en el cliente (paso 13) |
| 2 | Reglas de movilidad (núcleo puro) | Hecha (2026-12-20) |
| 3 | Matemática de dash, control aéreo e invulnerabilidad | Hecha (2026-12-20) |
| 4 | Puente con Epic Fight y comando de depuración | Hecha (2026-12-20); falta la prueba del dueño (paso 7) |
| 5 | Configuración, red y autoridad del servidor | Hecha (2026-12-20); falta la prueba del dueño (paso 10) |
| 6 | Doble salto en el cliente | Hecha (2026-12-20); falta la prueba del dueño (paso 5) |
| 7 | Dash aéreo y control aéreo en el cliente | Hecha (2026-12-20); falta la prueba del dueño (paso 7) |
| 8 | Barra de estamina, matriz de pruebas y cierre | Hecha (2026-12-20); faltan las pruebas del dueño (pasos 5 y 6) |

Añadido el 2026-12-20 a pedido del dueño, después del cierre del código: dash en el suelo (de pie o corriendo), tecla de dash en Ctrl izquierdo y dash más largo (D-032, D-033, D-034). Las pruebas en el juego de ese cambio están en el worklog, entrada "2026-12-20 · Dash en el suelo, tecla Ctrl y dash más largo".

El 2026-12-20 el dueño probó en el juego el dash y el movimiento ágil y le gustaron. También confirmó que la estamina se recarga y que el dash protege de los golpes. En el registro del cliente solo quedó la prueba de `drain` en modo batalla; la recarga fuera del modo batalla (D-013) queda confirmada por lo que vio el dueño al jugar. Con eso la Etapa 1 se da por cerrada.

Añadido el 2026-12-20 a pedido del dueño: movimiento ágil. En el suelo el personaje arranca y se detiene al instante, a la velocidad máxima de Minecraft (D-035); en el aire el control es más rápido y llega a la velocidad de caminar o correr (D-036, modifica D-022). Diseño en la sección 7.8. Las pruebas en el juego están en el worklog, entrada "2026-12-20 · Movimiento ágil en el suelo y control aéreo más rápido".

## Después de la Etapa 1, antes de la 2

Ideas que salieron del diseño y quedaron fuera a propósito. Se deciden después de jugar la Etapa 1.

- Animaciones propias de doble salto y dash (requiere Blender y el exportador de Epic Fight).
- ~~Ajustes al movimiento en el suelo.~~ Hecho el 2026-12-20 a pedido del dueño (D-035).
- Sonidos propios en lugar de los de Minecraft.

## Backlog

Ideas aceptadas que todavía no tienen etapa. Cada una pasa por su propia sesión de diseño antes de tener plan.

| Idea | Qué es | Cuándo | Detalle |
|---|---|---|---|
| ~~Hechicería tecnológica~~ | Pasó a la Etapa 2 el 2026-12-20 (D-037, D-038) | | |
| Hechicería, más adelante | Paso de fase (teletransporte), constructos invocados, armadura con núcleo, guantelete como mejora, y la industria con magia (máquinas que fabrican) que el dueño imagina a largo plazo | Después de la Etapa 2 | D-026, D-037 |

## Antes de escribir el plan de cada etapa futura

| Etapa | Preguntas que hay que resolver primero |
|---|---|
| 2 | Resuelto en el diseño de la Etapa 2 (D-037): Caballero rúnico (espada) y Arcanista renegado (magia). La prueba corta con un solo mob queda al inicio de la Parte 2c |
| 3 | Bruma propia (D-011, decidido). ¿Qué pasa cuando el temporizador llega a cero? (el diseño propone daño, como provisional) |
| 4 | ¿Vale la pena el ajuste de punto de vista por datos para los ataques cuerpo a cuerpo? Hacer la prueba de una hora descrita en la investigación |

## Riesgos que hay que vigilar

- La línea 1.21.1 de Epic Fight no publica desde el 2026-05-31. Los errores que encontremos son permanentes.
- El ecosistema puede moverse a Minecraft 26.x.
- La carpeta del proyecto tiene un espacio en el nombre (`mod minecraft`). Si Gradle falla por eso, hay que moverla.
