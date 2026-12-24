# CLAUDE.md

Las instrucciones del proyecto están en `AGENTS.md`, que vale para todos los agentes. Se importa aquí:

@AGENTS.md

## Notas solo para Claude Code

- **Flujo de trabajo:** este proyecto usa las skills de superpowers. Para diseñar algo nuevo, `superpowers:brainstorming`. Para ejecutar un plan, `superpowers:subagent-driven-development` o `superpowers:executing-plans`. Diseños en `docs/superpowers/specs/`, planes en `docs/superpowers/plans/`.
- **Leer el código de Epic Fight:** la herramienta Bash es Git Bash. No tiene `unzip`, y su `tar` no lee jars: usa los comandos de `docs/context/epicfight-integration.md`, que llaman al `tar.exe` de Windows.
- **Probar en el juego:** hazlo tú con `./gradlew runPlaytest` y mira las láminas de `build/playtest` con Read (regla D-049 en `AGENTS.md`). Corre la partida completa en segundo plano. Al dueño le queda juzgar cómo se siente.
- **Memoria:** no uses la memoria privada de Claude para hechos del proyecto; van en `docs/context/` (regla de `AGENTS.md`).
