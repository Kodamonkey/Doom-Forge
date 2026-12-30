# Changelog

What changes for players in each version, the newest first.

**How to write the next one.** In the same commit that raises `mod_version` in `gradle.properties`, add a section above
the others titled `## ` and that version, for example `## 0.2.0`. Write for somebody who plays, not for somebody who
programs: what is new, what feels different, what no longer goes wrong. Keep each paragraph and each point on a single
line, because a release breaks the text wherever the file does. When the version is tagged, GitHub and CurseForge show
that section as it is, and nothing is published without one. A preview such as `0.2.0-beta.1` uses its own section if
there is one and otherwise that of `0.2.0`. To see what will be published: `bash tools/release-notes.sh v0.2.0`.

## 0.1.0

The first version. It can be played from beginning to end: you wake up with an ember, relight forges, learn, defeat three guardians and go down to face the last smith.

### Fighting

- Swords, greatswords and daggers chain three blows, and you can keep moving while you strike.
- Hold a guard, or raise it just before a blow lands to parry it.
- Hits in a row fill a streak; with it full, keep attack held and a critical hit follows.
- A dash that nothing can touch as it starts. It costs stamina, which comes back by itself.
- Most of Minecraft's own monsters now warn you before they strike and take turns when they come in a group.

### Abilities

- A tree with 17 abilities in four branches, paid for with embers: double jump, air dash, wall jump, gliding on wings of ash, a plunging attack, and more.
- Six spells that spend essence: Arcane Bolt, Aegis, Repulsion, Farness, Convergence and Arcane Edge.
- Melting down gives back every ember, so you can choose again.

### The world

- Cold forges to relight. A lit one heals you, fills your Ember Flask, tempers weapons up to +5 and takes you to the others you have lit.
- Ruins to find: the Fallen Bastion, the Veiled Tower and the Sunken Foundry, a dungeon of several rooms.
- The Murk, a violet fog that eats your breath. A Ward Lantern keeps it away, and breaking a Murk Heart clears it around that place for good.
- A Guide Ember that shows the way to what comes next, and a map in the corner of the screen.
- When you die, your things wait together in a tombstone that only you can open, marked on the map.

### Enemies

- Four creatures of the Murk: Cinderling, Stalker, Slag Sentinel and Lantern Wraith.
- Two rivals who roam and fight back: the Rune Knight and the Renegade Arcanist. If one kills you, it waits for you where you fell.
- Three guardians: Oren, Ysra and Gorm. Each leaves a weapon of its own.
- Vhal, the Last Smith, in the Deep Forge. After you defeat him you can go back for his Echo, which is stronger.

### Equipment

- Vesperite, a new ore found deep underground, for tools, weapons and armor.

### Good to know

- New ruins and the new ore only appear in land that nobody has explored yet.
- Creating a world shows Minecraft's notice about experimental settings: it is expected, because the last hall is a dimension of its own.
- Playing with other people has been tested very little.
