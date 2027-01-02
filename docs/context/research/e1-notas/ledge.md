# lane
  e1/ledge
# reports
    # task
      1.11
    # report
      # done
        Task 1.11 is committed on e1/ledge (b371a76; tree clean). It works only with combat.newCore on, the gift Cuerpo suelto (LOOSE_BODY) and the new parkour.world setting (default ALL); LooseBody.works is the single gate.

Ledges (LedgeSearch, LedgeRules, LedgeMotion, Grip; ClientLedge, ServerLedge): by an edge, a tap of jump hangs and holding climbs. Nothing grabs by itself. While hanging:
- sidling stops where the edge ends;
- Shift, guard, a held spell, a blow or a broken edge lets go;
- Space+S jumps out (1.0 stamina), Ctrl dashes out;
- two WALL strikes are allowed and the next one leaves the edge;
- in a fight, 60 ticks at most.
After a climb, the held jump key does nothing until released. The server repeats the search with slack; if it refuses, the player falls and is never moved.

Vault: jumping while sprinting crosses walls 0.6 to 1.5 high at 0.34 per tick for 8 ticks.

SmoothZones and SmoothGround: no hold on the outside of the Veiled Tower from 3 blocks up until Ysra falls, nor in an arena while its guardian fights. Ash falls and an action-bar phrase says so (English and Spanish).

RouteCheck widens Climb: new RouteCheck(canvas, from).with(Margin).smooth(..).without(..).reaches(moves, inFight) returns a Climb.

Also: StanceRules rows; new MobilityMoves with their noises in SenseHooks; tags handholds and ember_anchor (ember_anchor is empty until a later delivery); provisional clips ledge, climb_up, vault, wall_hit; LedgeScenes with 25 scenes, listed in Playtest.start() and AGENTS.md.
      # commits
        - b371a76 feat: hanging from edges, climbing them and going over low walls
      # checks
        Build: ./gradlew build playtestClasses --offline green, 2536 unit tests, 0 failed, run on the final sources. tools/check-rules.sh: "Project rules: clean".

Games, all through the queue:
- ledge-,vault-: first run 81 checks, 5 failed (one real fault, the rest scene faults; all fixed). After the fixes, 83 checks, 0 failed.
- wall-,glide-,move-,dash-jump,quick-feet,arena-,stance-,layers-,measure-,shadow-,ledge-,vault-: 329 scenes, 1027 checks, 1 failed (stance-slide, see missing). Only LedgeScenes.java changed after this run, in the tower scene.
- stance-slide,ledge-height-3: 75 checks, 0 failed. stance-slide again: 69 checks, 0 failed.
- ledge-tower with -Pterrain=42: failed twice because of the scene itself, then 6 checks, 0 failed.
- runPlaytestPair pair-ledge, with delay: 8 checks, 0 failed.

Measured: walls of 3 and 4 blocks are climbed, 3.5 and 4.5 are not. 1200 ticks of fight beside a wall gave 0 grabs (36 contacts, up to 4.4 blocks high; figures from the first run, the scene passed again later). Hanging in a fight ended after 61 ticks.

2000-seed unit tests: no new way to Ysra from outside the tower, and the air of Gorm's vestibule never joins the hall's with the door shut.

Sheets opened: ledge-height-3, -3-and-half, -4, -4-and-half, hang, eyes, strike, sneak, jump, dash, guard, hurt, knight, fight, broken, broken-late, late, without-gift, tower, vault-narrow, vault-deep, vault-low-roof and pair-ledge. Of these, height-4, jump, dash, guard, hurt, broken-late, late, without-gift and vault-low-roof were seen only from the first run, before the fixes. From the systems touched I opened 10: wall-side, wall-dash, glide-side, glide-hit, layers-roll-front, layers-dash-front, layers-plunge-front, layers-spell-dash-eyes, shadow-knight and shadow-search.
      # missing
        - stance-slide, 'and the recovery does not wait for it', failed once in the 329-scene run (8.5 to 8.5) and passed in the two later runs on this branch (8.5 to 8.65). The check reads one tick of recovery at tick 12, so a server one tick late would explain it, but I did not prove that. The check is unchanged.
        - The wide run left 247 files of sheets and reports; I opened only the ones listed in checks. The other arena-, stance-, layers-, measure- and shadow- sheets were not looked at. ledge-without-place and ledge-without-core were not opened either.
        - runServer was not run, as instructed. This task adds a payload (LetGoPayload), attachments and a config file, so whoever joins must see it reach 'Done ('.
        - The three sample worlds were not played. Nothing new is meant to be saved, but MobilityAttachments gained SMOOTH and FOUGHT.
        - The four clips are provisional; the final gestures belong to a later task. In first person the hand on the edge is not drawn (design E2).
        - The smooth-veil phrase shows once per session, not once per player: remembering it is left to task 1.31, as is all the advice (Hint was not touched).
        - The Ysra proof starts only from outside the tower: inside, plain jumps already reach the top. The farthest margin was used for every seed, the comfortable one for 1 seed in 10.
        - The arena check of ledge-tower asks the server whether the ground is smooth there; no scene tries to grab an edge while Ysra fights.
      # decisions
        - A press of jump held for 4 ticks or more climbs. If the key was already down while falling, the climb starts after 2 ticks of grip. Both need the player to be going or looking within 60 degrees of the wall. This guards against unwanted grabs, the main risk.
        - When several edges are in reach, the highest wins, and another edge is preferred over the one just left. 'Same edge' means same wall plane and same top height.
        - An edge needs a top at least 0.5 deep. Walls, fences, gates and bars cannot be hung from, but can be vaulted.
        - A vault is refused if the drop behind is over 3 blocks or there is less than 1.1 of room on top. It needs a sprint on the ground.
        - The jump key held through a climb is ignored until released: the first run showed the player hopping again on top.
        - Shift while hanging goes through ClientRoll.lost(): ClientRoll raises the key before ClientLedge can read it, so Shift did not let go in the first run.
        - WALL strikes are enabled through Footwork.facts, so no lane C file was touched. Weapons without a WALL strike use CHAIN. A plunge is refused while hanging.
        - The server alone decides that a blow makes the player let go. Its hanging limit in a fight is 60 ticks plus 4 of slack.
        - A player who logs in while in the air with no fall distance has 40 ticks without fall damage, because hanging is not saved.
        - Smooth zones are worked out once a second from the structures and living guardians nearby and sent only to that player. Nothing is saved, so they work in existing worlds.
        - Other players' walls are found by a local search in each client (LedgeLook), with no extra network traffic.
        - In RouteCheck, a route in a fight must fit in one full stamina bar.
      # dataFacts
        - Comprobado: a player hanging for 120 ticks on a server that forbids flying is not kicked; aboveGroundTickCount stayed at 0 (pair-ledge).
        - Comprobado: a player who starts being tracked while another is already hanging sees them hanging, with the right clip.
        - Observed in ledge-tower: a player teleported in mid-fall died from the fall on landing; calling resetFallDistance() before teleportTo fixed it. So teleportTo appears not to clear fallDistance; not checked in the source.
        - Refuted, from the design: without the veils the tower cannot be skipped with the ledge alone. It takes double jump plus ledge, and that worked in 6 of 20 seeds.
        - Comprobado: the smooth zone of the real tower covers radius 6.4 to 15 from 3 blocks above its base, disappears when Ysra is marked as fallen, and her arena gets its own zone when she wakes.
      # ownerQuestions
        - Does hanging with a tap and climbing with a hold (4 ticks) feel natural, or does it sometimes climb when you only wanted to hang?
        - Are 60 ticks (3 seconds) of hanging in a fight enough, and do two strikes from the edge feel right?
        - Does the vault speed feel smooth when running, and do you miss a hand on the edge in first person?
        - Is the phrase 'The veil lies smooth over it all. The hand slips.' with the falling ash clear enough to explain why the tower cannot be climbed from outside?
      # joinNotes
        - Shared files touched: combat/core/Footwork, combat/core/CutMatrix, combat/CombatClips, combat/client/BodyFacing, foe/SenseHooks, config/ServerConfig, DoomForge, anim/BodyClips, ruin/RuinPiece (kind()), ruin/core/Climb, tools/player_clips.py, both lang files, AGENTS.md, and in playtest ArenaSettings and Playtest. ClientCombat, ServerCombat, StrikeExecutor, StrikeChoice, Strikes and Rival were not touched.
        - When this work resumed, join/e1-second had uncommitted edits in SenseHooks, MobilityTicker and ClientRoll. This branch changes all three, so expect conflicts. In ClientRoll keep the lost flag set before letGo, or Shift stops letting go of an edge. In MobilityTicker keep the softly() check in onFall.
        - Lists that travel (MobilityMove, RejectReason, Flag) must keep growing only at the end: if another branch also added entries, check the order after the merge.
        - New network message LetGoPayload is registered in MobilityNetwork, already an allowed file; tools/check-rules.sh needed no change.
        - LayeredClipsTest has 3 more feet clips and skips two pairs that cannot happen: ledge to slide_up, and climb_up to plunge.
        - ledge-tower only plays with -Pterrain=<seed>, for example: ./gradlew runPlaytest -Pterrain=42 -Pscenes=ledge-tower. pair-ledge only plays with runPlaytestPair.
        - RouteCheckTest takes 30 to 40 seconds of the unit tests.
        - For docs/context: the decisions and dataFacts above, the parkour.world setting, and the stance-slide check for pendientes-prueba-final.md.
    # task
      1.21
    # report
      # done
        Task 1.21 is committed on e1/ledge (af38e73), on top of 1.11.

- **Holding G** (murk.HeldBreath, murk.core.BreathState/BreathKey, client.ClientBreath): 12 s with a full bar. With stealth.world=ALL it silences steps, running, jumps and falls of up to 8 blocks. A dash, a strike, a wound or opening a screen ends it, and it takes a new press to start again.
- **Tapping G**: costs a quarter of the bar and reaches 4 blocks in a cone (murk.core.Puff).
  - Common enemies are blind for 30 ticks (foe.Blindness): they stand still, head down, and begin no blow. Their suspicion goes to 60, and one about to shout does not.
  - One already fighting passes to Search if it cannot see you when the blindness ends.
  - With stealth OFF only the blindness applies.
- **Fires** (ruin.Fires): lit braziers and foundry lamps go out for 60 s and come back by a saved block tick. A forge only flares or sparks. Anything placed by hand gets `placed=true` and is never put out. A missing `lit` reads as lit.
- **Repulsion and Discharge** from players also put them out, only with the saga or stealth.world on.
- **Main risk (air in the Murk)**: in the fog the last part of the bar (1 minute, or a third if that is less) is only for breathing. Holding ends there by itself, and a blow that would dip into it is refused with a red bar.
- It all needs the gift "Aliento"; without the gift or the saga, G does nothing.
- 18 new scenes in BreathScenes.java (one for two players), plus a brazier check in OldWorldScenes.
      # commits
        - af38e73 feat: the breath, held so that nobody hears the feet and blown to put fires out
      # checks
        BUILD: `./gradlew build playtestClasses --offline` green, 2557 unit tests, 0 failures. The new core tests were seen failing first (17 of 47). `tools/check-rules.sh` clean.

SCENES (final code unless noted):
- breath-* plus fight-bolt-face: 78 checks, 0 failed.
- pair-breath (3 ticks of delay each way): 5 checks, 0 failed. Played before the last edits, which only touched scenes and one comment.
- Neighbours in two games (breath-, shadow-, murk-, ruin-, foe-, repuls, bolt, progress-), also before those edits: 319 checks, 0 failed; and 339 checks, 2 failed. One was a leftover value in my own breath-steps scene, fixed and replayed green. The other was fight-bolt-face, 'Can't read input file' on its own screenshot; it passed on replay.
- foundry- and deep-: 216 checks, 1 failed (deep-hides, see missing).
- Sample worlds: no-guardians 106, only-oren 108, vhal-dead 110 checks, 0 failed. The 6 old braziers of the bastion are still lit in the two worlds that have it loaded.

BUG FOUND BY PLAYING, fixed: Minecraft applies fall damage before the landing noise, so the wound ended the hold and no fall was ever silent. Reproduced red (a 4-block fall heard the same held or not), then green (0 held, 55 not held).

SHEETS OPENED: all the breath ones except breath-without-saga (breath-steps takes no pictures; only breath-ash-fight was reopened after the last run), pair-breath, 5 murk/ruin-blocks, 2 ruin-built, repulsion, bolt-tap, progress-light, 4 shadow, 2 foe, foundry-crucibles, foundry-inside. NOT opened: most of the other 135 neighbour sheets, the rest of foundry-, and all of deep-.

NOT RUN: runServer (forbidden here) and the full game run (D-080).
      # missing
        - deep-hides ('nobody hides behind his anvil with the hammer', limit 140 ticks) fails now and then: 2 of 10 plays with this commit (142 and 155 ticks), 0 of 5 on b371a76. Vhal chooses with dice and nothing in deep/ or rival/ changed, so I believe it is chance, as the worklog says of deep-hides-blade; but those numbers do not prove it. I did not touch the limit. Worth more plays on both commits when joining.
        - Hard enemies (over 40 health, or ReactsToBlows) lose nothing to a blow yet: their lost feint needs the feints of task 1.22. Hook: foe.Blindness.blind returns false for them.
        - The silent kill does not exist yet (1.13). HeldBreath.killedQuietly(player) is ready (costs 1 s) but nobody calls it, and only its core rule is tested.
        - No body gesture for blowing or holding, in first or third person: only particles, sound and the bar.
        - No hint or advice text teaches the key (task 1.31). Whistling and the stele with G held were left out, as they are other tasks.
        - The return after 60 s was checked by finding the scheduled tick and running it by hand, not by waiting a minute or by saving and reloading with a brazier out.
        - The dedicated server was not started: there is a new payload and a new key, so runServer must reach 'Done ('.
      # decisions
        - In the fog, the last minute of the bar (or a third, if less) cannot be spent on holding or blowing. It is the same threshold as the existing 'short of breath' warning, so the player already knows it. Reason: the main risk of the task.
        - Costs are shares of the configured bar (1/240 per tick held, 1/4 per blow), so 12 s and four blows hold for any configured size.
        - New block property `placed` on brazier and lamp, set when an item places them. Reason: the design says never to touch a player's lights, and nothing else tells them apart.
        - Repulsion and Discharge put fires out only with saga.enabled or stealth.world on, and only when a player casts them. Reason: with the switches off nothing may change, and an enemy arcanist should not darken a room.
        - A blow does not light a cold forge, it only sparks: lighting one belongs to resting there. Later deep embers implement Fires.DeepEmber.
        - A wound from a fall ends the hold just after the landing instead of before it. Reason: otherwise the rule 'falls up to 8 are silent' could never apply.
        - Holding does not change how far enemies see you: Part 2 of the design rules over the duel annex.
        - In creative the breath bar shows only to whoever has the gift.
      # dataFacts
        - comprobado: fall damage comes before GameEvent.HIT_GROUND. Entity.checkFallDamage calls Block.fallOn first and emits the event afterwards, so whatever reacts to the damage has already run when the landing is heard.
        - comprobado: a block state saved without a property loads with the default state's value; braziers from the first version load as lit=true, placed=false (6 in the bastion of only-oren and vhal-dead).
        - coincide con el sources.jar: SwellGoal.stop() does not reset swellDir, so a creeper whose goal is interrupted goes on swelling unless setSwellDir(-1) is called.
        - coincide con el sources.jar: on the server thread MinecraftServer.execute runs a task at once, while tell(new TickTask(...)) queues it for later; shouldRun forces it only once more than 3 ticks have passed.
        - comprobado: the mod's dash and Minecraft's sprint share Left Ctrl by default, so pressing it to run also dashes.
      # ownerQuestions
        - Left Ctrl is both sprint and dash, and a dash ends the held breath. To run in silence you have to be running already and then hold G (or double-tap forward). Does that feel right, or should the dash that starts a run be forgiven?
        - Does the blow feel good: its sound (a horse's breath from Minecraft, pitched up), the lilac puff, its 4 blocks of reach and its cost of a quarter of the bar?
        - Are 12 seconds of silence and 30 ticks of blindness enough to be useful without being too strong?
        - Is it clear why the key is refused in the fog (red bar), or does it need words?
      # joinNotes
        - Lane C files touched, one small hook each: sorcery/server/SpellEffects.java (repulse calls Fires.repelled) and sorcery/ArcaneBolt.java (onHitBlock calls Fires.struck). Keep both if lane C rewrites those methods.
        - Task 1.13 (silent strike), lane C: a strike ends the hold through HeldBreath.check (CombatData.striking()) and HeldBreath.onAttack. The silent one must be exempted in both and call HeldBreath.killedQuietly(player).
        - Enemy files touched: foe/WarnedMelee.java (one condition beside Stagger.active), foe/Alertness.java, SenseHooks.java, FoeListeners.java, FoeAttachments.java and foe/core/Awareness, Noise. Strikes and Rival were not touched. Task 1.22 should add the lost feint where Blindness.blind returns false.
        - New client-to-server payload BreathPayload, registered in MurkNetwork.java (already an allowed file, so tools/check-rules.sh did not change). MurkAttachments' stream codec grew by one boolean at the end; what is saved did not change.
        - MobilityNetwork.java: an accepted dash calls HeldBreath.letGo.
        - Brazier and foundry_lamp have a new block state property (placed) and the brazier also lit. Code that compares their whole BlockState must allow for it.
        - Limit in old worlds: a brazier or lamp that a player placed before this version has no mark, so it can go out for 60 s; it comes back by itself.
        - AGENTS.md: BreathScenes.java added to the scene list, on the same long line other branches also edit. Expect a conflict there and in the list of Playtest.start().
        - docs/context was not edited. It needs: the decisions and facts above, roadmap 1.21 done, a worklog entry, and in pendientes-prueba-final.md the owner questions, the deep-hides doubt and the unopened sheets.
        - Another copy of a workflow (p2.sh with foe-, face-, sweep-...) uses the same scratchpad folder 196479319678; I did not start it and left it alone.
# review
  # fixed
    - Breath held until the bar ran out after a pause (single player). ClientBreath read the LET_GO that the menu causes and then returned because the game was paused, so the server never heard of it. Reproduced with new scene breath-paused (hold G, pause from the end of a frame as the keyboard does, release under the menu): 'and they hold it no more' failed with got true. Fix: LET_GO is sent even while paused. Scene green afterwards.
    - A jump pressed just before an edge threw the player off the edge that same key had just taken. ClientMobility cleared HOP but not the buffered JUMP when ClientLedge took the key, so a wall jump (or double jump) fired out of LEDGE. Reproduced with new scene ledge-early: with the fix commented out the edge was taken at tick 12 and the player ended on the ground (got 0.0). My first timing of the scene missed the edge altogether, so I moved the presses before using it as proof. Fix: JUMP.clear() beside HOP.clear(). Now they end on top, client and server together.
    - Ash in a creature's eyes raised its suspicion of every player it remembered to 60, so it went to look for a friend of whoever blew. Reproduced in pair-breath by putting the old call back: friend at 10 became 60. Fix: new Awareness.forgets, which only lowers, for everybody but the one who blew. Unit test AwarenessTest.ashTellsItNothingOfTheOthers was written first and seen failing against a stub without the cap; two new checks in pair-breath.
    - Whoever died hanging of something with no author (void, /kill; by the code also poison or fire) stayed in the LEDGE stance on client and server, against section 7 of the design. Reproduced with new scene ledge-dies (got LEDGE, LEDGE). Fix: LooseBody.works asks for player.isAlive(). Now NONE, NONE.
    - Coverage gap, not a fault: nothing tested the one fall without damage of whoever left while hanging. New scene ledge-comes-back calls ServerLedge.onJoin in the air and checks that this fall does not hurt and the next one does. It passed without code changes. It fires the join event by hand; it is not a real disconnection.
  # notFixed
    - Lane C file, report only, read in the code and not reproduced: ClientCombat.onCorrected calls feet.struck a second time, so a strike corrected from WALL to CHAIN while hanging counts as two on the client and may end the hang one strike early there.
    - The smooth zone of an arena applies while its guardian is alive within 48 blocks, not strictly while it fights. Guardians only appear once their trap is set off, so an untouched arena is not affected; one left alive after a retreat is.
    - An unlit brazier pushed by a piston during its 60 seconds would stay unlit. Contrived, not reproduced.
    - stance-slide failed once for the builders in a 329-scene run and deep-hides 2 times in 10. stance-slide passed in my run; I did not play deep-hides and have not explained either.
    - No first-person hand on the edge (left for E2) and the clips are provisional: in ledge-eyes only the sword hand is seen while hanging.
    - For whoever joins: runServer was not run (forbidden here), so rule 3 is only covered by check-rules.sh. The full game run was not played (D-080).
    - For docs/context: worklog entry for this review; in pendientes-prueba-final.md the matters of taste, a real disconnection while hanging, and stance-slide / deep-hides. No version, network file or scene file was added, so AGENTS.md needs nothing more from this commit.
    - Matters of taste, only a person can judge: tap hangs and holding 4 ticks climbs; 60 ticks and two strikes hanging in a fight; speed of the vault; the smooth-veil phrase shown once per session; sound, reach and cost of the blow; 12 s of silence and 30 ticks of blindness; Left Ctrl being sprint and dash at once (a dash ends the held breath); the red bar in the fog; holding jump along a wall in a fight grabs an edge while falling.
  # dismissed
    - State lost or wrong after login, respawn or dimension change: the synced attachments (SMOOTH, FOUGHT, BREATH) are sent again by Minecraft in all three cases (read in PlayerList and ServerPlayer).
    - Saved data that would not load: nothing new is saved for the ledge, the breath's holding flag is not in its codec, and missing lit/placed block properties load as defaults. The three sample worlds pass.
    - Lists that travel changed in the middle: they only grew at the end.
    - Cheating the edge: the server repeats the search with slack and checks every tick that the edge still holds; teleport or dimension change ends it.
    - Order of the request and the letting go: safe, the connection keeps the order. The knockback packet arrives after the rejection.
    - Blinded creatures still striking: the blink goal pre-empts the strike, wraith, sense and vanilla goals, and WarnedMelee is handled apart.
    - Cold foundry lamps lit by mistake: only a scheduled tick set by putting out a lit one relights them.
    - The climbing clip played twice: it lasts longer than the stance, so it is not repeated.
    - Cost per tick: the fight check is cached 5 ticks and the smooth zones are looked up once a second.
    - Behaviour with the switches off: LooseBody.works and Gifts.has are false. The ledge-without-* and breath-without-* scenes pass and their sheets show nothing happening.
    - Guardians making their arena smooth before being woken: they do not exist until the trap spawns them.
  # checks
    On the final sources: ./gradlew build playtestClasses green (the full unit run before the last revert-and-restore of one line had 2558 tests, 0 failures); tools/check-rules.sh clean. Games: ledge-, vault-, breath-, wall-, glide-, dash-jump, move-, double, stance-, shadow- in two games: 298 + 219 checks, 0 failed. runPlaytestPair pair-ledge and pair-breath: 15 checks, 0 failed, replayed after restoring the fix. ledge-tower with -Pterrain=42: 6 checks, 0 failed. Sample worlds no-guardians, only-oren and vhal-dead: 106, 108 and 110 checks, 0 failed. Sheets opened and looked at: all those of ledge-, vault-, breath-, pair-ledge, pair-breath and ledge-tower; breath-paused and ledge-comes-back take no pictures. Nothing looked wrong. NOT opened: the sheets of the neighbouring systems (wall, glide, dash-jump, move, stance, shadow) and of the sample worlds. NOT run: runServer and the full game run.
  # commits
    - fea0bdf fix: what reviewing the ledges and the breath brought to light
  # verdict
    join with the noted gaps
## missing: seen in the sheets when the third wave was joined (for task 1.15, the body of the sword)
Pictures: ~/dev/personal/mod minecraft/.claude/worktrees/all-join/build/seen/14/sheet-<scene>.png. Each was checked by a second reader against the code.
- ledge-hang, -broken, -sneak, -guard, -hurt, -dies: while hanging, the blade is inside the stone. CLIPS["ledge"] of tools/player_clips.py has no right_item track. Look at climb_up too.
- ledge-strike t25 to t43: the hand that holds comes off the edge, because the torso turns with the strike (HandsShare.LEDGE, 0.7).
- vault-narrow, vault-deep: it reads as a jump; the left hand never touches the wall between ticks 2 and 5.
- sword-low-heavy, sword-low-light, stance-slide-hit: the low cut has the blade upright at the contact (slide_hit is a copy of dash_hit); it should be flat and near the ground.
- arena-lift-eyes, act-swing, arena-lift-swing, sword-swing: the slam touches nobody; the enemy is still two blocks up at the contact (ServerLift.move for SLAM, and what ServerCombat does when the slam starts).
- arena-held-parry-late-6: late news of a parry wipes out a slash already under way (ClientGuard, case PARRIED).
- ledge-height-4 t12, t14: head and arms go into the wall in the double jump; ledge-fight: the dash and the strike lean into a wall right ahead.
- layers-other-front, layers-glide-back: the slash over the glide crosses the body and the wing (HandsShare.GLIDE).
- impact-roll-forward-eyes, -back-eyes t05, t06: in first person the weapon jumps back in one tick (roll(), "eyes").
- flow-hit-spell-body t04: the blade crosses the face for a tick (repulsion_cast.json, first keys of the right arm).
Another branch (e1/polish) fixes the rest: candle soldiers, signs over the head, the tree and the cameras of the scenes. Do not touch those.
The robot can play twice as fast: -Pspeed=2, once you merge the branch e1/fast (git merge e1/fast: only src/playtest and build.gradle). Scenes that fail with it are played again without it.
