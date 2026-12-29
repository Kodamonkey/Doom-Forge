# CLAUDE.md

Las instrucciones del proyecto están en `AGENTS.md`, que vale para todos los agentes. Se importa aquí:

@AGENTS.md

## Notas solo para Claude Code

- **Flujo de trabajo:** este proyecto usa las skills de superpowers. Para diseñar algo nuevo, `superpowers:brainstorming`. Para ejecutar un plan, `superpowers:subagent-driven-development` o `superpowers:executing-plans`. Diseños en `docs/superpowers/specs/`, planes en `docs/superpowers/plans/`.
- **Leer el código de Minecraft y NeoForge:** la herramienta Bash es Git Bash. No tiene `unzip`, y su `tar` no lee jars; el de Windows sí. Un archivo se saca así: `/c/Windows/System32/tar.exe -xOf build/moddev/artifacts/neoforge-21.1.268-sources.jar net/minecraft/world/entity/monster/Zombie.java`. Ese jar lo crea Gradle al compilar.
- **Probar en el juego:** hazlo tú con `./gradlew runPlaytest` y mira las láminas de `build/playtest` con Read (regla D-049 en `AGENTS.md`). Mientras se construye la saga no se abre el juego (D-079); la partida completa, al final y en segundo plano. Al dueño le queda juzgar cómo se siente.
- **Memoria:** no uses la memoria privada de Claude para hechos del proyecto; van en `docs/context/` (regla de `AGENTS.md`).
