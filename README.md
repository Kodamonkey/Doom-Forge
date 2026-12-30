# DoomForge

![The icon of DoomForge: a lit forge](docs/store/icon.png)

DoomForge is a mod for Minecraft Java 1.21.1 and NeoForge. It changes how fighting works, so that you win by parrying,
moving and casting spells, and it adds an adventure with a beginning and an end: cold forges to relight, a fog that
eats your breath, ruins, a dungeon, three guardians and the last smith.

The full list is in the [changelog](CHANGELOG.md).

![Oren, the Sworn, raises his sword in the Fallen Bastion](docs/store/pictures/2-oren.png)

## How to play it

1. Install [NeoForge](https://neoforged.net/) for Minecraft 1.21.1, version 21.1.219 or later. The mod is built and
   tested with 21.1.268.
2. Put the DoomForge `.jar`, from the [releases](https://github.com/Kodamonkey/Doom-Forge/releases), in the `mods`
   folder.
3. For a server, do the same there: the mod has to be on the server and on the computer of everybody who plays.
4. Create a new world in survival. Minecraft shows a notice about experimental settings; it is expected.
5. Use the Guide Ember you wake up with and follow its spark.

In a world you already have, make a copy first. Ruins and ore only appear in land that is still to be explored, but the
Murk, the fog, can cover what you have built, except within 250 blocks of the world's spawn. A Ward Lantern keeps it
away, and it can be turned off in the configuration.

## Controls

They can be changed in Options, Controls. Everything from "double jump" on is learnt first in the tree of a forge.

| Action | Key |
|---|---|
| Chain blows | Left click, again and again |
| Critical hit | With the streak full, keep left click held |
| Guard; parry if raised just before a blow lands | Hold right click with a sword, greatsword or daggers |
| Dash | Left Ctrl while you move |
| Light a forge, or use it | Right click |
| Drink from the Ember Flask | Hold right click with it in hand |
| Tree of abilities, and the guide | K |
| Map: normal, big, off | M |
| Double jump, wall jump | Space in mid-air; against a wall |
| Glide | Hold Space as you fall |
| Plunge | Attack as you fall, looking down |
| Arcane Bolt (hold to charge) | V |
| Aegis | B |
| Repulsion | N |
| Farness (hold) | Z |
| Convergence (hold) | Y |
| Arcane Edge | H |

A shield or a bow in the other hand takes the right click, and then there is no guard.

Left Ctrl is also Minecraft's key to sprint. You can move either of them, and sprint with a double tap of W.

## Building it

You need Java 21. In the folder of the project:

```bash
./gradlew build      # the mod ends up in build/libs
./gradlew runClient  # opens the game with it
```

On Windows PowerShell write `.\gradlew`. How the project is organised is in [AGENTS.md](AGENTS.md) and
[docs/context](docs/context/README.md), in Spanish.

Found a problem? [Open an issue](https://github.com/Kodamonkey/Doom-Forge/issues) with your version of NeoForge, your
other mods and the file `logs/latest.log`.

## Made with AI

Most of the code was written with AI assistants directed by the author. The textures, the models and the icon are
drawn by programs written the same way. The pictures of the game are real captures.

## Licence

[GPL-3.0-or-later](LICENSE). You may use, change and share it under the same terms.

DoomForge is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.

---

## En español

DoomForge es un mod para Minecraft Java 1.21.1 y NeoForge. Las peleas se ganan con parry, movimiento y magia, y hay una
aventura de principio a fin: fraguas apagadas, una niebla que consume tu aliento, ruinas, una mazmorra, tres guardianes
y el último herrero.

- **Para jugar:** instala NeoForge 21.1.219 o posterior para Minecraft 1.21.1 y pon el `.jar` en la carpeta `mods`. En
  un servidor, el mod va en el servidor y en el equipo de cada jugador. Empieza en un mundo nuevo y usa el Ascua guía. En
  uno viejo, la Bruma puede cubrir lo que ya construiste: haz antes una copia.
- **Controles:** los de la tabla de arriba; se cambian en Opciones, Controles. El juego está en español e inglés.
- **Hecho con IA:** la mayor parte del código la escribieron asistentes de IA dirigidos por el autor. Las texturas, los
  modelos y el icono los dibujan programas escritos de la misma forma.
- **Licencia:** GPL-3.0-or-later.
