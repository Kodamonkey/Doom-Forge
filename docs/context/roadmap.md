# Hoja de ruta

Última actualización: 2026-12-20.

## Estado general

| Etapa | Qué entrega | Estado | Diseño | Plan |
|---|---|---|---|---|
| 0. Preparación | Herramientas instaladas, investigación, diseño, plan | **Hecha** (2026-12-19) | | |
| 1. Movilidad | Doble salto, dash (en el aire y en el suelo) con invulnerabilidad, control aéreo, movimiento ágil en el suelo, estamina | **Código terminado** (2026-12-20); faltan las pruebas del dueño en el juego | Sección 7 del diseño | `docs/superpowers/plans/2026-12-19-etapa-1-movilidad.md` |
| 2. Enemigos duelistas | Mobs que esquivan, guardan, hacen parry, anuncian y castigan | Sin empezar | Sección 8 (a nivel de enfoque) | Por escribir |
| 3. La Bruma | Zonas de niebla, temporizador, Farol de guarda, aparición de mobs, botín | Sin empezar | Sección 9 (a nivel de enfoque) | Por escribir |
| 4. Primera persona | Indicadores de borde, archivos de punto de vista, opciones de comodidad | Sin empezar | Sección 10 (a nivel de enfoque) | Por escribir |

Diseño: `docs/superpowers/specs/2026-12-19-doomforge-design.md`.

## Lo que bloquea el siguiente paso

Esta es la única lista de bloqueos; los demás archivos apuntan aquí.

Nada bloquea el código, pero la Etapa 1 no está cerrada: todo lo que se ve o se siente en el juego está sin comprobar. Sigue la lista de pruebas del dueño, en el worklog, entrada "2026-12-20 · Etapa 1: código completo (Tareas 1-8)", más las del dash en el suelo (entrada "2026-12-20 · Dash en el suelo, tecla Ctrl y dash más largo") y las del movimiento ágil (entrada "2026-12-20 · Movimiento ágil en el suelo y control aéreo más rápido"). La primera prueba (recarga de estamina en modo normal, D-013) puede cambiar una decisión. Resuelto el 2026-12-20: diseño y plan aprobados, nombre DoomForge (D-008), licencia GPL-3.0-or-later (D-009) y ejecución con un agente por tarea (D-027).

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

El 2026-12-20 el dueño probó en el juego el dash y el movimiento ágil y le gustaron. Faltan las demás pruebas de la lista, en especial la recarga de estamina fuera del modo batalla (D-013).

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
| Hechicería tecnológica | Poderes de magia con ciencia: guantelete-foco, armadura con núcleo de energía, disparo de energía, escudo de fuerza, paso de fase, constructos. Poderes y nombres propios, sin copiar personajes | Después de la Etapa 2 | D-026; diseño, sección 15 |

## Antes de escribir el plan de cada etapa futura

| Etapa | Preguntas que hay que resolver primero |
|---|---|
| 2 | ¿Qué enemigos concretos y con qué armas? Hacer primero una prueba corta con un solo mob usando animaciones existentes. Ajustar para un jugador (D-024: solitario) |
| 3 | Bruma propia (D-011, decidido). ¿Qué pasa cuando el temporizador llega a cero? (el diseño propone daño, como provisional) |
| 4 | ¿Vale la pena el ajuste de punto de vista por datos para los ataques cuerpo a cuerpo? Hacer la prueba de una hora descrita en la investigación |

## Riesgos que hay que vigilar

- La línea 1.21.1 de Epic Fight no publica desde el 2026-05-31. Los errores que encontremos son permanentes.
- El ecosistema puede moverse a Minecraft 26.x.
- La carpeta del proyecto tiene un espacio en el nombre (`mod minecraft`). Si Gradle falla por eso, hay que moverla.
