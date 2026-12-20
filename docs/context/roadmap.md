# Hoja de ruta

Última actualización: 2026-12-19.

## Estado general

| Etapa | Qué entrega | Estado | Diseño | Plan |
|---|---|---|---|---|
| 0. Preparación | Herramientas instaladas, investigación, diseño, plan | **Hecha** (2026-12-19) | | |
| 1. Movilidad | Doble salto, dash aéreo con invulnerabilidad, control aéreo, estamina | **En curso** (desde 2026-12-20) | Sección 7 del diseño | `docs/superpowers/plans/2026-12-19-etapa-1-movilidad.md` |
| 2. Enemigos duelistas | Mobs que esquivan, guardan, hacen parry, anuncian y castigan | Sin empezar | Sección 8 (a nivel de enfoque) | Por escribir |
| 3. La Bruma | Zonas de niebla, temporizador, Farol de guarda, aparición de mobs, botín | Sin empezar | Sección 9 (a nivel de enfoque) | Por escribir |
| 4. Primera persona | Indicadores de borde, archivos de punto de vista, opciones de comodidad | Sin empezar | Sección 10 (a nivel de enfoque) | Por escribir |

Diseño: `docs/superpowers/specs/2026-12-19-doomforge-design.md`.

## Lo que bloquea el siguiente paso

Esta es la única lista de bloqueos; los demás archivos apuntan aquí.

Nada bloquea la Etapa 1. Resuelto el 2026-12-20: diseño y plan aprobados, nombre DoomForge (D-008), licencia GPL-3.0-or-later (D-009) y ejecución con un agente por tarea (D-027). La Tarea 1 compila; falta que el dueño haga los pasos 11-13 (ver el plan).

## Etapa 1: tareas

| # | Tarea | Estado |
|---|---|---|
| 1 | Proyecto que compila y carga con Epic Fight | Compila; faltan el EULA y la prueba del dueño (pasos 11-13) |
| 2 | Reglas de movilidad (núcleo puro) | Hecha (2026-12-20) |
| 3 | Matemática de dash, control aéreo e invulnerabilidad | Hecha (2026-12-20) |
| 4 | Puente con Epic Fight y comando de depuración | Hecha (2026-12-20); falta la prueba del dueño (paso 7) |
| 5 | Configuración, red y autoridad del servidor | Hecha (2026-12-20); falta la prueba del dueño (paso 10) |
| 6 | Doble salto en el cliente | Hecha (2026-12-20); falta la prueba del dueño (paso 5) |
| 7 | Dash aéreo y control aéreo en el cliente | Hecha (2026-12-20); falta la prueba del dueño (paso 7) |
| 8 | Barra de estamina, matriz de pruebas y cierre | Pendiente |

## Después de la Etapa 1, antes de la 2

Ideas que salieron del diseño y quedaron fuera a propósito. Se deciden después de jugar la Etapa 1.

- Animaciones propias de doble salto y dash (requiere Blender y el exportador de Epic Fight).
- Ajustes al movimiento en el suelo.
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
