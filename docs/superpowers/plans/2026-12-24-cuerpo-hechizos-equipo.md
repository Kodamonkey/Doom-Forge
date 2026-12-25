# Cuerpo articulado, dos hechizos y equipo propio: plan

Diseño: `docs/superpowers/specs/2026-12-24-cuerpo-hechizos-equipo-design.md`. Rama `cuerpo-hechizos-equipo`. El dueño pidió hacerlo con varios agentes a la vez: después de la tarea 1, las tareas 2 a 5 van en paralelo, cada una en su copia del repositorio, y se juntan en la 6.

**Estado (2026-12-24):** las seis tareas están hechas; falta la opinión del dueño (`docs/context/pruebas-cuerpo-hechizos-equipo.md`).

Cada tarea: pruebas primero en `core`, escenas nuevas en su archivo de escenas, láminas miradas, un commit.

1. **Base común.** `Rot`, `Joint`, partes nuevas, `Layer.FULL`; `Limb`, `JointedMesh`, `JointedArmorModel`, `AnimatedPlayerModel`; `AnimNetwork` y `PlayerAnimPayload` con parada por clip y mano; `SpellClips`, `SpellGestures`, `MobilityClips`; `Spell.FARNESS` y `CONVERGENCE` con sus ajustes y `ConvergenceMath`; cámara `orbit` en el modo de pruebas.
2. **Cuerpo.** Marcha con rodillas y codos (`anim/core/Gait`); tajos rehechos; clips de `MobilityClips` y sus disparos, incluida la caída fuerte. Escenas en `BodyScenes`.
3. **Mano y gestos.** `HandModel` y su dibujo en primera persona; clips `<hechizo>_charge` y `<hechizo>_cast` de los cinco hechizos, cuerpo y dedos; luces de Convergencia en los dedos. Escenas en `SpellScenes` (gestos).
4. **Hechizos.** Reglas, servidor, red, teclas y efectos de Lejanía y Convergencia. Escenas en un archivo propio `NewSpellScenes`.
5. **Equipo.** Material, mena, objetos, atributos, perfiles de combo, recetas, texturas. Escenas en `GearScenes`.
6. **Juntar, jugar todo y corregir.** Revisión independiente de cada parte y del conjunto; `build`, búsquedas, `runServer`, `runPlaytest` completo; documentos.
