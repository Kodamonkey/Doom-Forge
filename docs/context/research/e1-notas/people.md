
# TASK 1.26

### done
Zarza and Yesca exist, each with her own body, animated model, texture and voice. Nobody settles them yet (task 1.30), and without `saga.enabled` there is nobody.

- `folk.core` (pure, test first): `Who`, `Gesture`, `FolkMind` (works, points at enemies, on a stage, steps aside, dawn and night), `Footing` (where to step and where never to stop), `Refuge`/`Home` (what is saved), `Sayings`. `combat.core.UseTap`: tap or hold.
- `folk.Folk`, server API: `settle`, `leave`, `home`, `body`, `stage`, `unstage`, `say`, and `Folk.Cast`, a `Stage` whose speakers are the bodies. It gives a body when a player is within 48 blocks and removes it past 56, or when the saga goes off. After /kill, the void or a discard the body returns in about 40 ticks.
- `folk.Neighbour`, `FolkFeet`, `FolkGround`, `FolkEntities` (one type each, no save, no summon), `RefugeWorld` (`doomforge_refuge`).
- Behaviour: Yesca hammers every 40 ticks, inspects the piece, sometimes gets smoked out and steps back. Zarza goes through her pack, eats, looks far and almost leaves each dawn. A guard at 4 blocks makes Zarza go back two steps, once per 200 ticks. Within 1.2 blocks for 10 ticks they step aside, then return when their place is free. They leave passages and avoid their mouths. They wave once on arrival; one passing remark every 5 minutes between both.
- New core: with a weapon in hand, a tap on a neighbour talks and holding guards. Old core unchanged.
- `folk.client`: Zarza is slim, plum and green, red scarf, huge pack, staff and lantern; Yesca is broad, leather apron, one glove, ember-tipped bun, hammer and tongs. Painted by `tools/art/folk.py`.
- 17 scenes in `PeopleScenes.java`.

### commits
- d1588d6 feat: Zarza and Yesca have a body, a day of their own and a voice (branch e1/people, not pushed)

### checks
Final `./gradlew build playtestClasses --offline`: BUILD SUCCESSFUL; 2174 unit tests, 0 failed, 10 skipped (all in BodyMeasuresTest and the combat.core.sim tests, none of them mine). The new tests were seen failing first (no compile, then one real failure in FolkMind and one in Footing). `bash tools/check-rules.sh`: clean.

Games, all on the committed code (after them only AGENTS.md had changed or nothing):
- `-Pscenes=people-,zarza-,folk-,story-`: 268 checks, 0 failed.
- `-Pscenes=guard,parry,critical-,arena-off,arena-use,arena-step,arena-cut,rival-poses,rival-white,rival-knight-strikes,layers-` (131 scenes): 427 checks, 0 failed.
- `-Pworld=samples/worlds/no-guardians`: 106, 0 failed. `only-oren`: 107, 0 failed. `vhal-dead`: 109, 0 failed.

Earlier runs: the first run of my scenes failed 34 of 51 checks because my setup steps were at tick -20 and a scene starts at -12, so they never ran; fixed in the scenes. The second passed, but its sheets showed three faults that I fixed before the runs above: people stopping in the mouth of a passage, a passing remark right after a talk, and the pack's flap sticking out.

Sheets opened at readable size: all of people-, zarza-, folk- and story-; all sheets of the three sample worlds; rival-poses (knight, eyes, arcanist), rival-knight-strikes, rival-white-guard; guard-block, guard-break, guard-walk, guard-dash, guard-cuts-hit, fight-guard-after-click, arena-parry, arena-cut-hit-guard, arena-held-parry, arena-cast-guard. The remaining sheets of the 131-scene run were only seen in a montage too small to judge.

### missing
- runServer was not run (forbidden here): whoever joins must see it reach Done (, because there are new entity types, a new SavedData and new client packages.
- Not played with two players or with network delay: no pair scene was made for the neighbours (who they look at, tap or hold with delay, several players near).
- Not played in real terrain, inside a house, on stairs or with real doors. Doors, stairs and steps are covered by unit tests on maps only; the corridor was played in stone.
- Most sheets of the twin-, layers-, critical- and remaining arena- scenes of the last run were not looked at one by one; their checks passed.
- Sounds (hammer, eating, smoke, pack) were never heard, only triggered.
- The tap or hold on a neighbour only works while the player could guard with that weapon. With other items in hand it is Minecraft's normal click, which talks.
- Yesca points at enemies with the hammer still in her hand. I left it as part of her character, but it may read as a threat.
- Rest and sleep (E2) and kneeling (E5) are not built. At night they simply sit at their post.
- Which chapter-dependent lines, missions, tempering and the settling places: not built, they belong to 1.30 and later.

### decisions
- Nobody calls Folk.settle: it is the hook for task 1.30, which must also pass a yaw. Yesca works facing her yaw, with the anvil in the next block: her hammer and iron are fitted to an anvil top one block ahead.
- One entity type per person instead of one type with a variant: each has her own renderer and name, and adding a person is one enum entry, a shape and a model.
- The body is never saved. Only home and facing are, in doomforge_refuge. This is what makes /kill, the void and duplicates harmless.
- Folk.stage works for people who live nowhere yet, so 1.30 can use them in a scene before settling them. Without the saga or with nobody near it returns false.
- With the new core a press on a neighbour waits up to 5 ticks to know if it is a tap, as nucleo.md orders. With the old core the click talks within reach and guards beyond it, exactly as before.
- A talk also starts the 5-minute silence for passing remarks; if not, she spoke again by herself right after being spoken to.
- Zarza's step back from a guard goes before pointing at enemies, and being spoken to stops them from stepping aside for 60 ticks.
- If there is nowhere to go they stay and are walked through. In the mouth of a passage they stop only if there is no room beside it.
- Zarza's dawn runs from 23000 to 1000 of the next day, so whoever sleeps through the night still sees it.
- New scene names use hyphens like the rest: zarza-steps-back, not zarza_steps_back.

### dataFacts
- An entity type with noSave() is not unloaded with its chunk by PersistentEntitySectionManager (only those with shouldBeSaved are): it stays hidden, so whoever makes it must keep a reference and discard it. Coincide con el sources.jar.
- EntityType.Builder has noSave() and noSummon(). Comprobado: compiled, and after leaving and reopening the world there was exactly one of each.
- MoveControl in STRAFE walks forward when the way is not walkable, and MOVE_TO turns up to 90 degrees per tick: walking backwards needs an own MoveControl. Coincide con el sources.jar; the own one is comprobado.
- Mob.setSpeed also sets zza, so zza and xxa must be set after it. Comprobado.
- BodyRotationControl.clientTick turns the body towards the head when the mob is still; overriding it keeps the body where it is meant. Comprobado.
- Mob.interact is final and handles name tags and spawn eggs first: to always talk, PlayerInteractEvent.EntityInteract is cancelled on both sides. Coincide con el sources.jar; the cancel is comprobado.
- Playtest scenes start at tick -12 (SETTLE): a step at an earlier tick is never run and nothing warns about it. Comprobado.
- slot.sh pair needs both game places free at the same moment, so it can wait for a very long time while others take single turns.

### ownerQuestions
- Do Zarza and Yesca look right to you, in colours, faces and silhouette?
- Does Yesca's hammer sound good or does it tire when you stay by the forge (one soft blow every 2 seconds)?
- Lines I invented, to approve or change. Zarza: «Si un día no estoy, la manzana es tuya.», «Buen día para el camino. Lástima de hoy.», and «Hoy no es.» when she sees an enemy. Yesca: «Este hierro se ha levantado con mal pie. No lo mires fijo.», «Dale la vuelta con cariño. Él lo haría contigo.» Yesca's alert is «¡Ahí!».
- Does it feel natural that they step aside after half a second, and that Zarza backs away from your guard?

### joinNotes
- ClientGuard.java and UseFacts.java: likely clash with e1-air and e1-delay. Keep the tap block at the start of takeClicks, the tap switch in the tick after useWasDown, and tap.forget() in forget. claimsUse was split into canGuard and choice.
- Playtest.java: PeopleScenes added to start(), and Folk.reset(p.server) right after StoryRunner.reset() in reset(); it must stay before the entities are discarded.
- AGENTS.md: only the scene list line, one entry after FolkScenes.java. tools/check-rules.sh unchanged: no new network file.
- DoomForge.java: FolkModule.register after StoryModule and before PlaceModule. Its click listener has LOW priority so that a scene line is passed first.
- en_us.json and es_es.json: 13 keys added at the end, so another branch adding at the end will conflict; keep both.
- rival/client/Sculpt.java is now public, and rival/core/PoseTrack.java has a second constructor with the blend ticks (default still 3). Rivals were replayed and look the same.
- New saved file doomforge_refuge and two new entity types (doomforge:zarza, doomforge:yesca): run runServer to Done ( and the three sample worlds again after joining.
- For docs/context: roadmap 1.26 done; decisions and facts above; pendientes-prueba-final should get the missing items (two players, real terrain and doors, sounds).

# REVIEW

### fixed
- With the new core and another player within 8 blocks and in sight, a click on a neighbour (or on a gate, door or chest) raised the guard instead: UseFacts counted every other player as an enemy. In co-op nobody could talk to Zarza with a sword in hand. Reproduced in pair-people-talk (4 ticks of delay each way): the line was not heard and the player guarded. Fix: UseFacts no longer counts players as the near enemy. The same scene now also opens a fence gate with a friend beside; that half was never seen failing. The door/chest half was already in the new core before this branch.
- Zarza backed away from the nearest player, not from whoever guards. Reproduced in pair-people-guard: she walked +2.07 in z, away from the player who was not guarding. Fix: Neighbour remembers who guards at her; she now goes 2.07 straight away from them.
- Whoever talked to a neighbour was not looked at if somebody else stood nearer. Found by reading; the check in pair-people-talk failed before, but there the talk itself had failed too. Fix: Neighbour remembers who spoke.
- Yesca stopped working for good after her first smoke if somebody stayed within 2.5 blocks of her place, for example across the anvil. Reproduced in FolkMindTest.sheGoesOnWorkingForWhoeverWatchesFromAcrossTheAnvil. Fix: the room she needs to come back is 1.7 blocks.
- A neighbour whose floor was dug out and then closed stayed under the ground, working there, because only the horizontal distance to their place counted. Reproduced in people-pit (still at y -63). Fix: on another floor the full distance counts.
- /tp to another dimension left a second body that nobody tracked, while the real one was replaced. Reproduced in people-other-world (her body was lost). Fix: FolkBody refuses teleportTo and changeDimension to another level. Minecraft still prints 'Teleported Zarza', but nothing moves.
- Folk.stage to a point inside the block where they already stand made them jump there (0.45 blocks in one tick). Reproduced in people-stage-half-step. Fix: they walk.
- Real doors: an open door counted as a wall, so nobody could leave a room through it, and the place before a shut door was not avoided. Only maps in unit tests had been tried. Reproduced in people-door and FootingTest.norBeforeADoorThatIsShut. Fix: FolkGround lets them through an open door and never a shut one; Footing avoids the place before any door.
- Cost: a post closed in by walls made one full search for each block outside, every 100 ticks. Reproduced in FootingTest.aPlaceThatCannotBeReachedIsNotSearchedForAgainAndAgain (over the limit of 1000 look-ups). Fix: one search.
- A remark that was dropped because somebody was listening or fighting was still used up, so lines could repeat before all had been said. Reproduced in RefugeTest.whatNobodyHeardIsStillToBeSaid. Fix: Sayings.next() and said() are separate.
- people-road had no check beyond settling her and would have passed with her day broken: it now checks that she goes through her pack.

### notFixed
- runServer was not run (forbidden here). Whoever joins must see it reach Done ( : there are two new entity types, a new SavedData and new client packages.
- Not played: real terrain, a furnished house, stairs, slabs. Doors now have a scene, in a stone closet.
- If the way home exists on the map but the body cannot walk it (for example a step up under a low ceiling), they try again every 40 ticks and are never moved by hand. Found by reading, not reproduced.
- Folk.stage that returns false because nobody is near still keeps the act until its time ends, so the person can appear on the stage if somebody comes. Task 1.30 has to know it.
- With the new core and PvP, pressing use while aiming at a door or chest now opens it instead of guarding, as the old core does. Aiming at the opponent still guards.
- pair-float failed once in the full pair run (generic disconnect reason instead of flying) and passed when repeated alone with the pair-people scenes. I touched nothing of it; it looks unstable.
- For docs/context: 1.26 done, the builders' decisions and facts, and these. Comprobado: Entity.teleportTo to another level makes a new entity of the same type; an open door has a collision shape one block high, so getBlockFloorHeight gives 1 there.
- Only a person can judge: colours, faces and silhouettes; the sound of the hammer every 2 seconds; the invented lines; Yesca pointing with the hammer in her hand; whether 1.7 blocks feels right for them to come back.

### dismissed
- Changing the hotbar slot during the 5 ticks of the tap: the guard press is dropped because NO_WEAPON makes the guard busy.
- Behaviour with the switches off: the tap and UseFacts are only read with combat.newCore, and without saga.enabled nobody is settled or gets a body (people-off).
- Cheating by click packets: the server checks reach, a line already playing blocks another, and a click gives nothing.
- Static state between worlds: forget() clears bodies, acts, sayings and the silence when the server stops; the tap is cleared on logging out.
- Saved data: Refuge.read never fails, keeps what it does not know and clears only what leaves. people-relog and the three sample worlds pass.
- A body whose chunk unloads: Folk keeps the reference and discards it past 56 blocks (people-far).
- Rivals after the change in PoseTrack: the default is still 3 ticks. I read it and did not replay the rivals.
- Zarza seems not to point in people-alert: her server gesture is POINT and she uses the same pose as Yesca; her pack hides the arm from the camera.

### checks
On the final code: `./gradlew build playtestClasses --offline` BUILD SUCCESSFUL; `bash tools/check-rules.sh` clean; `python tools/art/folk.py` gives the same textures as the committed ones.

Games on the final code:
- `-Pscenes=people-,zarza-,folk-`: 148 checks, 0 failed.
- `runPlaytestPair -Pscenes=pair-people,pair-float`: 19 checks, 0 failed.
- Sample worlds: no-guardians 106, only-oren 107, vhal-dead 109, 0 failed.

Before two last edits to main code that only wrapped a line and added a comment, and one to the people-door check:
- people-, zarza-, folk-, story- and arena-use: 283 checks, 1 failed. That was my own people-door check, which was too strict: she had gone out and round the corner of the closet. I changed it to accept anywhere outside the closet.
- All pair scenes: 55 checks, 1 failed (pair-float, see notFixed).

Each new scene, and each new unit test but the control halves, was seen failing on the builders' code, except the gate check in pair-people-talk. One game crashed at start because I rebuilt while it was starting; I closed that process of mine and played everything again.

Sheets opened: all people-, both pair-people-, zarza-steps-back-new, sample-no-guardians, sample-saga-only-oren and sample-vhal-dead. Not opened by me: zarza-steps-back (old core), folk-, story- and the other sample sheets. Zarza and Yesca are easy to tell apart.

Not played by me: the guard, parry, critical, layers and rival scenes that the builders played; I did not touch ClientGuard, PoseTrack or Sculpt.

### commits
- 6b2e865 fix: the neighbours heed whoever acts, keep to their floor and go through doors (branch e1/people, not pushed)

### verdict
join with the noted gaps
