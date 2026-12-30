# Página de CurseForge

Lo que se pega al crear el proyecto, en orden. Los textos que ven los jugadores van en inglés primero y en español después, como pide la moderación. Las opciones del formulario están escritas de memoria: si una se llama distinto, elige la que diga lo mismo.

Este archivo no publica nada. El proyecto y la clave los crea el dueño.

> **Estado, 30 de diciembre de 2026:** el proyecto ya existe en CurseForge, con el número `1917930` y la dirección `minecraft/mc-mods/doomforge`. Tiene los textos de este archivo, el icono, las seis imágenes y los enlaces. GitHub tiene la variable `CURSEFORGE_ID` y el secreto `CURSEFORGE_TOKEN`, que guardó el dueño; la clave funciona. El primer archivo, `0.1.0-beta.1`, está aprobado y a la vista de todos. El aviso de que sigue en desarrollo lo pidió el dueño el 30 de diciembre: se quita cuando salga una versión estable. Si cambias un texto aquí, cámbialo también en la página.

## 1. Datos del proyecto

| Campo | Qué poner |
|---|---|
| Juego y tipo | Minecraft, *Mods* |
| Nombre (*Name*) | `DoomForge` |
| Resumen (*Summary*) | El del punto 2 |
| Icono (*Logo*) | `docs/store/icon.png` (400x400) |
| Categoría principal | *Adventure and RPG* |
| Categorías extra | *Magic*, *Mobs*, *Armor, Tools, and Weapons*, *Structures*. Si no caben todas, en ese orden |
| Licencia | *GNU General Public License version 3 (GPLv3)*. La del proyecto es GPL-3.0-or-later |
| Idioma de la página | Inglés |

**Ojo con el nombre.** CurseForge no admite nombres de juegos en el nombre de un proyecto. `DoomForge` es una palabra propia, pero empieza igual que el nombre de un juego y un moderador podría pedir que se cambie. Antes de crear el proyecto, busca `DoomForge` en el sitio para ver que no esté ocupado. Si hay que cambiarlo, basta con el nombre de la página: el identificador `doomforge` del mod no se toca.

## 2. Resumen

Una sola frase:

```text
Replaces sword fighting with combos, parries, dashes and spells, and adds ruins, a dungeon, three guardians and a last boss to defeat.
```

## 3. Descripción

Pega todo lo que hay dentro del recuadro. Si el editor no acepta Markdown, elige Markdown como formato o pon los títulos a mano. No añadas enlaces de descarga a otros sitios: la moderación los rechaza.

```markdown
**DoomForge is still in development.** This is a beta: you can play it from beginning to end, and more is on the way. If something breaks or feels unfair, tell us in an issue.

**DoomForge sigue en desarrollo.** Esta es una beta: se puede jugar de principio a fin y vienen más cosas. Si algo falla o te parece injusto, dilo en un aviso.

DoomForge replaces Minecraft's sword fighting with one of its own and adds an adventure with a beginning and an end. You wake up with an ember that does not cool. Its spark leads you to the first cold forge, and from there to three guardians and a last fight.

## What it changes

- **Sword.** Swords, greatswords and daggers chain three blows, and you can move while you strike. Three hits in a row, or one parry, charge a critical.
- **Guard and parry.** Hold right click with your weapon to stop blows at the cost of stamina. Raise it just before a blow lands and you parry: it costs nothing and staggers most attackers.
- **Movement.** A dash that lets blows and arrows go through you as it starts. Later on: double jump, air dash, wall jump, gliding and a plunging attack.
- **Enemies.** Most of Minecraft's monsters that fight up close warn you before they strike and take turns when they come in a group.
- **Death.** Your things and your experience wait in a tombstone marked on the map. Walk up to it to get them back; nobody else can.

## What it adds

- **Forges.** Relight them to heal, refill the flask that heals you on the road, temper swords, greatswords and daggers up to +5 and travel from one to another.
- **A tree of 22 abilities,** in five branches and paid for with embers. Forges, Murk Hearts, rivals and guardians give them. You can take every ember back and choose again.
- **Six spells:** Arcane Bolt, Aegis, Repulsion, Farness, Convergence and Arcane Edge.
- **The Murk,** a violet fog that eats your breath, with four creatures of its own. Break a Murk Heart and it leaves that place for good.
- **Ruins and a dungeon:** the Fallen Bastion, the Veiled Tower and the Sunken Foundry.
- **Two roaming rivals and three guardians:** the Rune Knight, the Renegade Arcanist, Oren, Ysra and Gorm.
- **Vhal, the Last Smith,** in a hall of his own, and an Echo of him to fight afterwards, stronger with each of your first five victories.
- **Vesperite,** an ore for tools, weapons and armor, and four weapons that only the bosses leave.
- **A map** in the corner of the screen, a Guide Ember whose spark flies towards what comes next, and a guide to read inside the game.

## Before you play

- It needs NeoForge for Minecraft 1.21.1, version 21.1.219 or later. It is tested with 21.1.268. No other mod is required.
- On a server, everybody needs it: the server and each player.
- A new world is best. In an existing one, make a copy first: ruins and ore only appear in land that is still to be explored, but the Murk can cover what you have built, except within 250 blocks of the world's spawn. A Ward Lantern keeps it away, and it can be turned off in the configuration.
- Minecraft shows a notice about experimental settings when you create the world. It is expected: the last hall is a dimension of its own.
- Left Ctrl is the dash and also Minecraft's sprint. Both can be changed in Options, Controls, together with every other key.
- A shield or a bow in the other hand takes the right click, and then there is no guard.
- This is the first version. Automated tests have played it from start to finish, in parts, but few people have, and nobody has tested it yet with several people playing together. If a fight feels unfair, say so in an issue: most numbers can also be changed in the configuration.

## Made with AI

Most of the code was written with AI assistants directed by the author. The textures, the models and the icon are drawn by programs written the same way. The pictures on this page are real captures of the game, not made or retouched with AI.

The code is free and open, under the GPL-3.0-or-later licence. The source and the place to report problems are linked on this page.

---

# En español

DoomForge cambia las peleas de Minecraft por unas propias y añade una aventura con principio y final. Despiertas con un ascua que no se enfría. Su chispa te lleva a la primera fragua apagada y, desde ahí, a tres guardianes y a una última pelea.

## Qué cambia

- **Espada.** Espadas, mandobles y dagas encadenan tres golpes, y puedes moverte mientras pegas. Tres aciertos seguidos, o un parry, cargan un crítico.
- **Guardia y parry.** Mantén el clic derecho con tu arma para parar golpes a cambio de estamina. Si la levantas justo antes de un golpe haces un parry: no cuesta nada y aturde a casi todos los atacantes.
- **Movimiento.** Un dash que al empezar deja pasar golpes y flechas sin hacerte daño. Más adelante: doble salto, dash aéreo, salto de pared, planeo y un golpe en picada.
- **Enemigos.** La mayoría de los monstruos de Minecraft que pelean de cerca avisan antes de pegar y se turnan cuando vienen en grupo.
- **Muerte.** Tus cosas y tu experiencia te esperan en una lápida marcada en el mapa. Acércate para recuperarlas; nadie más puede.

## Qué añade

- **Fraguas.** Enciéndelas para curarte, rellenar el frasco que te cura por el camino, templar espadas, mandobles y dagas hasta +5 y viajar de una a otra.
- **Un árbol de 22 habilidades** en cinco ramas, que se paga con ascuas. Las dan las fraguas, los Corazones de Bruma, los rivales y los guardianes. Puedes recuperarlas todas y elegir otra vez.
- **Seis hechizos:** Descarga arcana, Égida, Repulsión, Lejanía, Convergencia y Filo arcano.
- **La Bruma,** una niebla violeta que consume tu aliento, con cuatro criaturas propias. Rompe un Corazón de Bruma y se va de ese lugar para siempre.
- **Ruinas y una mazmorra:** el Bastión caído, la Torre velada y la Fundición hundida.
- **Dos rivales errantes y tres guardianes:** el Caballero rúnico, el Arcanista renegado, Oren, Ysra y Gorm.
- **Vhal, el Último Herrero,** en su propia sala, y un Eco suyo para después, más fuerte con cada una de tus cinco primeras victorias.
- **Vesperita,** un mineral para herramientas, armas y armadura, y cuatro armas que solo dejan los jefes.
- **Un mapa** en la esquina de la pantalla, un Ascua guía cuya chispa vuela hacia lo que sigue y una guía para leer dentro del juego.

## Antes de jugar

- Necesita NeoForge para Minecraft 1.21.1, versión 21.1.219 o posterior. Está probado con la 21.1.268. No hace falta ningún otro mod.
- En un servidor lo necesitan todos: el servidor y cada jugador.
- Mejor en un mundo nuevo. Si usas uno viejo, haz antes una copia: las ruinas y el mineral solo aparecen en tierra sin explorar, pero la Bruma puede cubrir lo que ya construiste, salvo a menos de 250 bloques del punto de aparición del mundo. Un Farol de guarda la aleja, y se puede apagar en la configuración.
- Al crear el mundo, Minecraft avisa de ajustes experimentales. Es normal: la sala final es una dimensión propia.
- Ctrl izquierdo es el dash y también el correr de Minecraft. Se cambian en Opciones, Controles, como todas las teclas.
- Un escudo o un arco en la otra mano se queda con el clic derecho, y entonces no hay guardia.
- Es la primera versión. Unas pruebas automáticas la jugaron de principio a fin, por partes, pero pocas personas lo han hecho, y nadie lo ha probado todavía con varias jugando juntas. Si una pelea parece injusta, dilo en un aviso: casi todos los números se cambian también en la configuración.

## Hecho con IA

La mayor parte del código la escribieron asistentes de IA dirigidos por el autor. Las texturas, los modelos y el icono los dibujan programas escritos de la misma forma. Las imágenes de esta página son capturas reales del juego, sin hacer ni retocar con IA.

El código es libre y abierto, con licencia GPL-3.0-or-later. En esta página están los enlaces al código y al sitio para avisar de problemas.
```

## 4. Imágenes

Son capturas reales del juego a 854x480, el tamaño de la ventana de las pruebas. Van en la galería (*Images*), en este orden; la primera es la destacada.

| Archivo en `docs/store/pictures/` | Título | Descripción |
|---|---|---|
| `1-vhal.png` | `Vhal, the Last Smith` | `The last fight, in the Deep Forge.` |
| `2-oren.png` | `Oren, the Sworn` | `The guardian of the Fallen Bastion. Parry him.` |
| `3-gorm.png` | `Gorm, the Anvilbreaker` | `Jump over the ring of fire when he stomps.` |
| `4-foundry.jpg` | `The Sunken Foundry` | `The way into the dungeon.` |
| `5-murk-heart.png` | `A Murk Heart` | `Break it and the fog leaves this place for good.` |
| (la de antes del árbol, ya subida) | `What an ability does` | `Hover over one to read it before you spend embers.` |
| `6-tree.png` | `The tree of abilities` | `Five branches. Spend embers at a lit forge.` |

El icono no va en la galería: se sube en el campo *Logo*. Lo dibuja `python tools/art/icon.py`.

## 5. Enlaces

| Campo | Enlace |
|---|---|
| *Source* | `https://github.com/Kodamonkey/Doom-Forge` |
| *Issues* | `https://github.com/Kodamonkey/Doom-Forge/issues` |
| *Wiki* | vacío |
| Donaciones | vacío |

## 6. Ajustes

| Ajuste | Valor | Por qué |
|---|---|---|
| Distribución por terceros (*Allow third-party distribution*) | Sí | Sin esto, otros lanzadores no pueden instalarlo en un paquete de mods. La licencia ya lo permite |
| Comentarios | Sí | Ahí van a contar qué les pareció |
| Dependencias | Ninguna | |
| Entorno | Cliente y servidor | Hace falta en los dos |

## 7. El primer archivo

No hace falta subirlo a mano. Con el proyecto creado, su número en la variable `CURSEFORGE_ID` y la clave en el secreto `CURSEFORGE_TOKEN` (D-100 en `docs/context/decisions.md`), la etiqueta `v0.1.0-beta.1` sobre `main` lo sube con las notas de `CHANGELOG.md`.

Si CurseForge pide un archivo antes de revisar el proyecto, súbelo a mano con estos datos: versión `0.1.0`, Minecraft 1.21.1, NeoForge, Java 21, cliente y servidor, y como lista de cambios lo que imprime `bash tools/release-notes.sh v0.1.0`. Hazlo así para que no se suba dos veces: pon la etiqueta `v0.1.0` antes de crear `CURSEFORGE_ID`, que publica solo en GitHub; sube a mano el `.jar` de esa release; y crea la variable y el secreto después. La siguiente versión ya se sube sola.
