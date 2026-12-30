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

- Swords, greatswords and daggers chain three blows, and you can keep moving while you strike. You see each swing in first person, with a trail of steel behind the blade.
- You move a fifth faster than in plain Minecraft, and so do the rivals and the guardians.
- Hold a guard, which spends stamina with each blow, or raise it just before a blow lands to parry: it costs nothing and staggers most attackers.
- Three hits in a row, or a parry, fill a streak; with it full, keep attack held and a critical hit follows.
- A dash that lets blows and arrows go through you as it starts. It costs stamina, which comes back by itself.
- Most of Minecraft's monsters that fight up close now warn you before they strike and take turns when they come in a group.

### Abilities

- A tree with 22 abilities in five branches, paid for with embers: double jump, air dash, wall jump, gliding on wings of ash, a plunging attack, and more.
- Twin Blades, a branch for light weapons such as daggers: a second cut with every blow, and four forms that come out when you strike while you guard, each in its own moment.
- Six spells that spend essence: Arcane Bolt, Aegis, Repulsion, Farness, Convergence and Arcane Edge.
- Melting down gives back every ember, so you can choose again.

### The world

- Cold forges to relight. A lit one heals you, fills your Ember Flask, tempers swords, greatswords and daggers up to +5 and takes you to the others you have used.
- Ruins to find: the Fallen Bastion, the Veiled Tower and the Sunken Foundry, a dungeon of several rooms.
- The Murk, a violet fog that eats your breath. A Ward Lantern keeps it away, and breaking a Murk Heart clears it around that place for good.
- A guide inside the game, in the last tab of the K screen: what comes next and how to play.
- A Guide Ember that shows the way to what comes next, and a map in the corner of the screen.
- When you die, your things and your experience wait in a tombstone marked on the map. Walk up to it to get them back; nobody else can.

### Enemies

- Four creatures of the Murk: Cinderling, Stalker, Slag Sentinel and Lantern Wraith.
- Two rivals who roam and fight back: the Rune Knight and the Renegade Arcanist. If one kills you, it waits for you where you fell.
- Three guardians: Oren, Ysra and Gorm. Each leaves a weapon of its own.
- Vhal, the Last Smith, in the Deep Forge. After you defeat him you can go back for his Echo, which is stronger with each of your first five victories.

### Equipment

- Vesperite, a new ore found deep underground, for tools, weapons and armor.

### Good to know

- This is the first version anybody can download, so expect rough edges, and keep a copy of any world you care about.
- Ruins and the new ore only appear in land that nobody has explored yet. The Murk does not wait for new land: in a world you already have, it can cover what you have built, except within 250 blocks of the world's spawn. A Ward Lantern keeps it away, and it can be turned off in the configuration.
- Creating a world shows Minecraft's notice about experimental settings: it is expected, because the last hall is a dimension of its own.
- A shield or a bow in the other hand takes the right click, and then there is no guard.
- Nobody has tested it yet with several people playing together.
