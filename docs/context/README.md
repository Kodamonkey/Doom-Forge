# Contexto del proyecto

Esta carpeta es la memoria compartida del proyecto. La leen y la escriben personas y agentes de IA. Las reglas de mantenimiento están en `AGENTS.md`, sección "Trazabilidad".

## Mapa

| Archivo | Qué contiene | Cambia |
|---|---|---|
| `project-brief.md` | Qué es el mod, para quién, pilares, glosario | Poco |
| `roadmap.md` | Etapas, su estado y qué plan cubre cada una | Al terminar cada tarea o etapa |
| `decisions.md` | Registro de decisiones con fecha, razón y autor | Con cada decisión |
| `tech-stack.md` | Versiones fijadas y lo comprobado de Minecraft y NeoForge | Al cambiar una versión, y cada vez que se confirma o corrige un dato |
| `epicfight-integration.md` | Histórico: cómo se programaba contra Epic Fight, que el mod ya no usa (D-063) | No se edita |
| `worklog.md` | Bitácora de sesiones, la más reciente primero | Al final de cada sesión |
| `pruebas-combate-paso-1.md` | Combate propio, paso 1: qué juzga el dueño y qué comprobó ya el agente jugando | Al probar; se cierra con el paso 1 |
| `pruebas-cuerpo-hechizos-equipo.md` | Cuerpo, hechizos nuevos y equipo: qué juzga el dueño | Al probar; se cierra con esa etapa |
| `pruebas-etapa-2a.md` | Lista de pruebas en el juego de la Parte 2a para el dueño | Al probar; se marca y se cierra con la Parte 2a |
| `pruebas-peleas-parte-1.md` | Peleas, Parte 1 (sin Epic Fight, estamina propia): qué juzga el dueño | Al probar; se cierra con esa parte |
| `pruebas-primera-version.md` | La primera versión de principio a fin, qué juzga el dueño y qué decide | Al probar; se cierra con la primera versión |
| `pruebas-arena-a.md` | **La lista vigente:** la arena, Hojas gemelas y la guía: qué juzga el dueño | Al probar; se cierra con la Arena A |
| `pendientes-prueba-final.md` | Lo que falta jugar, los fallos y las dudas que se resuelven al cerrar cada entrega (D-080) | Al unir cada rama; se vacía al cerrar la entrega |
| `research/` | Investigación completa del 2026-12-19, con fuentes y veredictos | No se edita; es un registro |

Fuera de esta carpeta:

| Archivo | Qué contiene |
|---|---|
| `AGENTS.md` | Reglas e instrucciones para agentes |
| `CLAUDE.md` | Importa `AGENTS.md` y añade notas de Claude Code |
| `docs/superpowers/specs/` | Documentos de diseño. El de la saga empieza en `saga/README.md` |
| `docs/superpowers/plans/` | Planes de implementación |
| `docs/store/` | La página de CurseForge: textos para pegar, icono e imágenes |
| `CHANGELOG.md` | Qué cambia para los jugadores en cada versión; de ahí salen las notas de cada release (D-100) |

## Orden de lectura para un agente nuevo

1. `AGENTS.md`
2. `project-brief.md`
3. `roadmap.md` y la primera entrada de `worklog.md`
4. `decisions.md`: qué está decidido y qué sigue abierto
5. El plan vigente y su documento de diseño
6. `tech-stack.md`, si vas a tocar código

## La carpeta `research/`

Archivos generados a partir de una investigación con verificación adversarial: un investigador y un verificador independiente por tema. Cada hecho lleva su fuente y un estado.

| Archivo | Tema |
|---|---|
| `2026-12-19-neoforge-setup.md` | Armado del proyecto, dependencias, mixins, APIs de NeoForge 1.21.1, pruebas |
| `2026-12-19-epicfight-core.md` | Estamina, habilidades, eventos, animaciones, licencia |
| `2026-12-19-epicfight-mobs.md` | Parches de mobs, comportamientos de combate, defensa de mobs |
| `2026-12-19-mobility.md` | Salto y movimiento en Minecraft, validación del servidor, mods de referencia |
| `2026-12-19-first-person.md` | Cómo dibuja Epic Fight la primera persona y qué complementos existen |
| `2026-12-19-shroud.md` | Niebla, temporizador, altar, aparición de mobs, botín, mods de referencia |
| `2026-12-20-etapa-2.md` | Etapa 2: mobs propios con Epic Fight, guardia y parry en mobs, ataque especial del arma, aparición de día, rebote de proyectiles, esencia. Formato distinto: cada tema trae sus correcciones del verificador primero |
| `2026-12-21-animaciones-y-combate-fluido.md` | Moverse mientras atacas (regla `stiffComboAttacks` y sus trampas) y animaciones de hechizos: capas, máscaras, formato de clips propios, modo normal y primera persona |
| `2026-12-21-combate-propio-base-tecnica.md` | Base técnica del combate propio sin Epic Fight: animar el modelo de Steve (cambio de modelo con una línea de *access transformer*), cámara detrás del hombro, clics, golpes, guardia y parry, y cómo convivir con Epic Fight mientras se reemplaza |
| `2026-12-25-peleas-base-tecnica.md` | Peleas estilo souls, sin Epic Fight: quitarlo del mod, orden de las defensas, cómo pega cada mob de Minecraft y cómo hacer que avise, animar mobs, turnos en grupo, lápida y revancha, rivales, pruebas automáticas de peleas. En español y ya corregido por sus verificadores; al final, los choques resueltos |
| `e1-notas/` | De trabajo, no de investigación (2026-12-30 y 2027-01-02): encargos, informes y notas de los agentes de la primera entrega de la saga, en inglés. Sirven para retomar 1.13 a 1.28; al cerrar la entrega se pueden borrar |

Cómo usarlos:

- **Son grandes** (50 a 77 KB cada uno). Busca por nombre de clase o palabra clave; no los leas enteros.
- **Lee primero "Correcciones del verificador"** de cada archivo. Ahí están los datos que el investigador dio mal.
- **La etiqueta `[?]` de cada hecho no es confiable.** Los veredictos del verificador no se enlazaron a cada hecho: casi todos dicen `[?]`, incluso algunos que el verificador refutó. Lo que vale es el conteo del encabezado y las secciones "Evaluación del verificador" y "Correcciones del verificador". Cuando una búsqueda caiga en "Hechos", busca la misma palabra en "Correcciones" de ese archivo antes de usar el dato.
- **Nada se compiló ni se ejecutó.** Son lecturas de código fuente y documentación. Un dato pasa a ser "comprobado" cuando alguien lo confirma en el workspace y lo anota en `tech-stack.md`.
- Los archivos están en inglés salvo el de primera persona, que está en español.
- Si un dato de `research/` contradice a `tech-stack.md`, vale `tech-stack.md`: es el que se mantiene.
