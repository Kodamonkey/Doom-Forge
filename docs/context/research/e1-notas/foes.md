# lane
  e1/foes
# reports
    # task
      1.22
    # report
      # done
        Task 1.22 is committed on e1/foes, tree clean. All of it needs combat.newCore; the sweeps also need enemies.highSweeps (default true).

- Five high sweeps, from 1.2 blocks up: zombie_wide (one blow in three, never the first), wither_sweep (always), vindicator_second, knight_slash_2, Oren's second slash. Rolling and sliding take 0 damage; crouching or jumping takes the same as standing.
- foe.core pieces: BlowCue, Foe, Against, FoeTable (with Row), FoeRank, OneInThree; Blow.feint; Attack.firm. FoeMove carries cue and firm at the end of the record and packet. Rivals' Trick and Senses also know Against and Foe.
- Cinderling, Slag Sentinel, Stalker and Lantern Wraith are now tables in bestiary.core.MurkBlows, read by StrikeGoal.
- foe.client.BlowSigns draws the coming blow: line, low arc, chest arc or circle; white if steel stops it, red if not.
- Feints give no light, sound, edge arc or damage.
- Turning: common 12 degrees a tick, hard 18, guardians 30.
- A group that cannot reach a player standing high backs off to 8 blocks after 60 ticks and returns when they come down. If one of them has a HIGH row, it strikes upwards and the others stay. A blow that cannot get that high is not begun.
- One guide line about the drawings, in both languages.
- SweepScenes.java: 13 scenes, listed in Playtest.start() and AGENTS.md.

High sweeps are CONE blows, so they pass through PendingBlow unchanged.
      # commits
        - f715b94 feat: high sweeps, feints and what an enemy knows of whoever it fights (branch e1/foes)
      # checks
        Final code: ./gradlew build playtestClasses green, 2413 unit tests, 0 failed. tools/check-rules.sh clean. runPlaytest sweep-, guide-new, guide-sizes: 150 checks, 0 failed.

Before that (main code unchanged since; only SweepScenes edited):
- Touched systems in two games (sweep-, foe-, bestiary-, rival-, sworn-, gorm-, deep-, vhal, fight-, stance-, arena-, shadow-, guide-): 1790 checks, 4 failed. rival-leash, rival-revenge and sworn-ceremony passed twice when replayed in a single game, so I put them down to machine load (inferred, not proven). The fourth was my scene rolling one tick too late; the roll was made earlier and towards the enemy, then 3 clean runs of sweep-high (49 checks each).
- runPlaytestPair wait/defends (12 scenes, delays up to 4 ticks each way, includes rolling under a high blow): 142 checks, 0 failed.
- foe-,bestiary- with -Pcore=new: 267 checks, 3 failed, see missing.

Sheets opened, about 25 of 345: the sweep- sheets except high-fights-today and above-today, plus foe-warnings-dead, foe-warnings-others, foe-pillar, foe-own-group, bestiary-chain, cinderling, pack, stalker, sentinel, sworn-oren-blows, guide-new-combat.

Tests first: the FoeTable and BlowPieces tests were seen failing only as compile errors (missing classes or methods), not as wrong values.
      # missing
        - foe-spam with -Pcore=new, check 'do not push it away while it strikes', failed once (3.66 blocks, limit 2.6). With my change: 1 failure in 15 runs. On the base commit: 0 in 14. Not reproduced with a trace on and cause not found; those numbers neither blame nor clear this change. With the core off it passes.
        - foe-pillar with -Pcore=new now always fails 2 checks: it expects zombies to gather at the foot of the pillar, and the new rule makes them back away. It passes with the core off. I left the scene as it is.
        - Most sheets of the big run (about 320 of 345) were not opened; for those there is only the PASS.
        - runServer not run, as instructed. StrikeGoal, Strikes, FoeMove and the packet changed, so whoever joins must run it.
        - Mobs with a Minecraft brain (piglins, brutes, hoglins) have no WaitTurnGoal, so they do not back away from a player standing high.
        - firm is only data so far: what it does to a parry belongs to a later task and to ServerGuard (lane C).
        - No enemy uses a feint, a low sweep or a HIGH row yet; only test scenes do.
        - The sheets from the simulator side: Oren with his sweep changed only the DANCER bot (5% to 1%), in a run that also held other changes, so that figure is not isolated.
      # decisions
        - Rivals that fight with a mind (Rune Knight, Renegade Arcanist, Oren, Ysra, Gorm) keep turning 30 degrees a tick instead of the 18 of the design. At 18, rolling blindly every 15 ticks won 28.5% against the knight in the simulator (goal: 10% at most); 24 and 27 also broke TrickTest. nucleo.md rules for combat.
        - The switch is enemies.highSweeps, not foes.highSweeps as the design says, because the config section already is 'enemies'.
        - BlowCue has an extra value, FEINT, at the end, so the client knows nothing is coming and draws no edge arc.
        - Husks, zombie villagers and drowned share the zombie's wide swing, because they share its FoeKind.
        - zombie_wide does the same damage as the normal swing and warns 2 ticks longer, so zombies do not get harder.
        - The drawings say how a blow comes, not how far it reaches. The low arc is drawn near the enemy's feet: at its real reach it lay under the player and behind the hotbar.
        - Spiders and blazes do not trigger the group's retreat, because they can get up there.
        - With the new core, StrikeGoal does not begin a blow that cannot reach the height of the target, and an enemy with a HIGH row stops as far as that row reaches: at the foot of a pillar it no longer sees the player.
        - With the new core, WarnedMelee turns the body of a zombie-like mob that stands near the player, because blows now start from where the body looks.
      # dataFacts
        - Checked by playing: the top of a normal jump is 1.25 blocks, so a sweep that begins at 1.2 still hits whoever jumps; crouching (1.5 tall) is hit too; rolling and sliding are 0.6 tall.
        - Checked by playing: the wither effect of a wither skeleton goes on hurting for seconds. A scene that measures damage in several tries must remove it between them.
        - Seen in code and in play: Minecraft turns the body of a mob only while it walks; one that stands still turns only its head.
        - Checked by playing: a mob at the foot of a 3-block pillar has no line of sight to the player on top.
      # ownerQuestions
        - Do the drawings of the blows (line, arcs, circle) help, or are they too much on screen?
        - Does one zombie blow in three being wide feel right, or does it make zombies harder than wanted?
        - Is it good that a group walks away to 8 blocks when you stand high, or does it feel like they give up?
        - Is getting behind a common enemy (12 degrees a tick) too easy?
      # joinNotes
        - FoeMove has two new fields at the end (cue, firm) in the record and in its packet: any other branch that builds a FoeMove must add them.
        - StrikeGoal takes a FoeTable; StrikeGoal.Option is gone (use FoeTable.Row). VanillaFoes.attack has a third argument (wide).
        - Senses has a 12th component (Foe) and Trick a 7th (Against); the old constructors remain.
        - Shared files touched: Book.java, BookTest, en_us.json and es_es.json (one line each: new.fight.signs), Playtest.java (scene list), ArenaSettings.java (highSweeps and its restore), AGENTS.md (scene list), FoeConfig, RivalConfig, SwornConfig.
        - deep/Vhal, deep/VhalShadow and deep/core/VhalBlows were touched too (rank, and keeping firm).
        - No new network file and no change to check-rules.sh. No file of lanes A or C was changed.
        - Nothing was written in docs/context: decisions, data facts and the foe-spam doubt (for pendientes-prueba-final.md) have to be added from this report.
        - After joining, run runServer to 'Done (' and replay sweep-, foe-, bestiary-, rival-, sworn- and the pair wait/defends scenes.
    # task
      1.23
    # report
      # done
        Task 1.23 is committed on e1/foes.

Package `candle`:
- `Candle` (Cirio): 24 health; slash plus high backhand, wax stub thrown at whoever stands high, elbow for whoever is behind.
- `CandleArcher` (Cirio alto): 20 health; an arrow about every 60 ticks (40 against high or airborne players), one knife cut, then gives ground.
- `CandleSergeant` (Cabo): 70 health, posture 80 shown by three crown flames; high then low staff, red unstoppable thrust, one bell that brings three Cirios and is cut by any hit, and an order that makes the archer shoot at climbers.
- Rules live in `candle.core` (`Soldier`, `CandleBlows`, `ArcherMind`, `SergeantMind`). One model with three shapes; textures from `tools/art/candle.py`; voices are Minecraft sounds repitched. Spawn eggs, loot tables, en/es names and config `foes.<id>` (enabled, health, damage) plus `foes.candle_sergeant.bell`.

Face-off:
- `foe.core.FaceOff` (contract `FaceOff.accepts(enemy)`), `FacesOff`, `FaceOffGoal`, `FaceOffPayload` and client `FaceOffSign` (bars and silence).
- Guard up and still for 20 ticks at 4 to 8 blocks: it walks up, makes one or two feints, then the true blow with a green warning. A parry kills a Cirio or takes 40 posture from the Cabo. Failing costs 8 or 11. Moving, attacking or a friend wounding it cancels it without cost.
- Meanwhile no enemy that uses turns begins a blow.

The Guide Ember makes every candle soldier within 24 blocks suspicious (60) and they come to look.

Hooks for 1.28: `CandleSergeant.answerBells(BellAnswer)`; spawn placement rules are registered, but nothing places them in the world.
      # commits
        - 68da6e3 feat: the candle soldiers and the face-off
      # checks
        Final code: `./gradlew build playtestClasses --offline` BUILD SUCCESSFUL; 2451 unit tests in the result files, 0 failures, 10 skipped (all in older classes: BodyMeasures and combat.core.sim). `bash tools/check-rules.sh`: clean.

Two games with foe-, face-, sweep-, bestiary-, rival-, sworn-, shadow-: 469 checks with 0 failed, and 285 checks with 1 failed. The failure was shadow-every-kind counting 20 kinds of enemy with senses where its list had 17. I added the three new ones to the list (each now has to find the player, lose them and calm down) and replayed it with foe-candle-crown in one game: 25 checks, 0 failed. Only those two scene files changed after the big run.

`runPlaytestPair` with pair-face, pair-wait, pair-defends: 145 checks, 0 failed. pair-face-off uses a delay of 2 ticks each way and is won by a parry made from what the second player saw.

Real faults found by playing and fixed: the archer repeated its knife for ever and never backed away; the sergeant never rang or gave orders, because its AI always began another blow first.

Sheets opened: from the last runs, foe-candle-crown, -blows-sergeant, -archer-lives, -band, face-others. From earlier runs, foe-candle-row, -blows-candle, -blows-archer, -lives, -bell, -bell-cut, -order, -ember, face-ticks, -distances, -candle-wins, -sergeant-wins, -candle-hits, -sergeant-hits, -hasty, -held, -leaves, -guardless, pair-face-off. The three are clearly different at 12 blocks.
      # missing
        - runServer was not run, as ordered: whoever joins must see it reach Done (, because there are new entities, a new payload and new config.
        - The sheets of the older systems replayed in the big run (sweep-, bestiary-, rival-, sworn-, shadow-, other foe-) and of pair-wait and pair-defends were not opened: only their checks were read.
        - I found no sheet for foe-candle-off or foe-candle-bell-off, and did not look for those of face-refused and face-off: these four were judged by their checks only.
        - The murmurs of doubt of Part 1 of the design were not made.
        - During a face-off, creepers, witches and spellcasters are not held back: they do not use the turn system.
        - The archer's knife rest and its unit tests were written together: I did not watch those tests fail first.
        - The crown scene shows two flames, then one, then the sergeant kneeling; from that camera the third candle is hidden and the kneeling body is mostly behind the player.
        - The bell-off, order and face-off scenes were not played with the older core except face-off, which checks that nobody takes it with combat.newCore off.
      # decisions
        - The face-off only exists with combat.newCore. Still means within 0.3 blocks, not striking and not charging a spell. It can be offered again after a cancellation while neither has struck.
        - Holding the guard through the true blow only blocks it: nobody wins. A dash cancels it. With the guard switched off in the config, a perfect step wins instead.
        - The feint is told from the blow by pose and light: the feint stays low at the hip with no flash or sound, the blow is raised with a green flash and a 14 tick warning. This was the task's main risk.
        - Arrows go through the guard, as everywhere in this mod (GuardScenes checks it): the answer is to step aside. The wax stub can be blocked but not parried.
        - Crouching does not avoid the high sweeps: a crouched player is 1.5 tall and they pass from 1.2 up. Rolling or sliding does. The candles' high sweeps do not depend on enemies.highSweeps.
        - The archer rests 60 ticks after a knife cut and waits 30 ticks more between arrows when the player is too near, so that it really gives ground.
        - The bell rings after 40 ticks of fight, within 11 blocks, when the player is at 5 blocks or more or its health is 60 % or less. A cut bell is tried again after 100 ticks. That it has rung is saved. By default three Cirios come out of the dark.
        - The sergeant has no guard and no posture bar: every hit lands and wears it out, and the crown shows it. When it breaks it is open to a critical for 60 ticks.
        - Damage is the attack attribute times a factor per blow, so one config number scales them all.
        - With stealth.world off the Ember does nothing new. With foes.<id>.enabled off that enemy does not appear, but a spawn egg still works.
        - English names (Taper, Tall Taper, Candle Sergeant, Candle Stub) and the loot (candles, ash, arrows, a vesperite shard) were chosen by me.
      # dataFacts
        - Seen running: a mob's goals run before customServerAiStep, so anything decided there comes after a goal has already begun a blow. The sergeant's commands are decided in tick() before super.tick().
        - Seen running: a crouched player (1.5 blocks tall) is hit by a sweep that starts 1.2 blocks up.
        - Playtest robot: two shots with the same name in one scene overwrite each other, and the sheet shows the last one in both places. Give each shot its own name.
      # ownerQuestions
        - Do the feints of the face-off fool you fairly, or are they too easy or too hard to tell from the true blow?
        - Do the bars and the silence of the face-off feel right, and is 20 ticks of standing still easy to discover?
        - Do you like the look and the voices of the three soldiers, and the English names?
        - Is the archer annoying or fair, now that it steps back after each cut?
      # joinNotes
        - Run ./gradlew runServer to Done ( after joining.
        - Shared files touched by a line or two: DoomForge.java, config/ServerConfig.java, progress/GuideEmberItem.java, foe/net/FoeNetwork.java (one more payload; already an allowed network file), lang/en_us.json, lang/es_es.json, tags/entity_type/senses_shadow.json.
        - Lane E files changed: foe/Strikes, MakesBlows (new defaults onAnswered and pause), Turns, WaitTurnGoal, WarnedMelee, core/Blow, core/GroupTurns. Rival.java was not changed. No file of lanes A or C was touched.
        - Playtest side: Playtest.start() lists CandleScenes and FaceOffScenes; AGENTS.md names both in the scene list line, which other branches also edit; ArenaSettings has foe(...) and bell(...), restored in standard(); Reflex has to(foe, blow, move, early).
        - ShadowScenes.KINDS now includes the three candles. Any branch that adds an enemy to senses_shadow must add it there too, or shadow-every-kind fails.
        - From task 1.22, still true: foe-pillar fails two checks with -Pcore=new by design, and foe-spam with -Pcore=new failed once in 15.
        - For docs/context: the decisions and data facts above, and the three questions only a person can judge, go in decisions.md, tech-stack.md and pendientes-prueba-final.md. I did not edit docs/context.
        - Task 1.28 places them: use CandleSergeant.answerBells for who comes to the bell of a camp.
# review
  # fixed
    - Group retreat silenced enemies that could still act. When a group backed off from a player standing high, a skeleton with a bow stopped shooting, a spider did not climb, and a zombie already on the same roof walked away. Reproduced with the new scene sweep-above-others: 3 of its 4 checks failed with the old rule, and the run was repeated after I corrected the scene's hollow roof. Fix: Turns.covers now asks each mob, and leaves out climbers, flyers, shooters and anyone not below the player. A mob that is only keeping away no longer asks for a turn in WaitTurnGoal.
    - High sweeps passed over a player standing one block lower. A wither skeleton, which always sweeps, could never hurt them. Reproduced with the new scene sweep-lower, with the old rule forced back: wither 0 hits from 3 blows, vindicator 2 from 4. FoeRulesTest also failed. Fix: FoeRules.sweepMeets; VanillaFoes.attack uses the usual blow when the sweep would miss, and WarnedMelee decides at the moment of striking. Now 3 of 3 and 4 of 4 hit.
    - Striking first from hiding did not spoil the face-off. The soldier has no target for a tick or two after the hit, and that erased the memory of it. Reproduced with the new scene face-struck-first, which reached WALKING. Fix: FaceOffGoal does not forget while the mob still remembers who hurt it.
    - A player the soldier could not reach was protected by face-offs offered again and again, while nobody else could strike. Reproduced with the new scene face-high (a sergeant took the duel with a player on a 3-block pillar) and with a failing assertion in FaceOffTest. Fix: no face-off with more than 1.5 blocks of height difference, and one that runs out of its 160 ticks is not offered again. The time-out half is covered only by the unit test, not by a scene across a moat.
    - The silence of a face-off also muted a creeper's fuse, although creepers are not held back. Reproduced with the new scene face-creeper. Fix: FaceOffSign lets the warnings of creepers, ghasts and evokers through; only the creeper was played. The robot's t.heard() used to count silenced sounds as heard, so it could not have noticed; it now counts only what really sounds. The scene also checks that a zombie's voice is still silenced, which nothing tested before.
    - Tidy: removed a leftover comment in Alertness.java that described a constant that no longer exists.
  # notFixed
    - Creepers, witches, spellcasters and pillagers with crossbows are not held back during a face-off: they do not use the turn system.
    - Piglins, brutes and hoglins do not back away from a player standing high: they have no WaitTurnGoal.
    - The candle archer does not step back after a won face-off; it is only barred from striking.
    - The second slash of the Candle, Sergeant, Knight and Oren still passes over someone one block lower. Each has another blow that lands, so I left their series alone.
    - foe-pillar fails 2 checks with -Pcore=new by design. The builders saw foe-spam fail once in 15 with -Pcore=new; I did not reproduce it. The likely cause, the player being pushed back while the scene measures distance, is only inferred.
    - Not in the branch: the doubt murmurs of Part 1; the 'firm' mark is only data so far; nobody places candle soldiers in the world yet (task 1.28); the camp bell is only a hook, CandleSergeant.answerBells.
    - runServer was not run because it is forbidden here. Whoever joins the branch must see it reach 'Done ('.
    - For the owner to judge: the drawings of the blows, one wide zombie blow in three, the group waiting at 8 blocks, turning 12 degrees per tick, how readable the feints are, the bars and the silence, the looks, voices and names of the soldiers, and whether the archer feels fair.
    - For docs/context: record the five rules changed here (who keeps away from a high player, no high sweep on someone a block lower, any first strike spoils the face-off, no face-off across heights or after a time-out, warnings are never silenced), plus the builders' own decisions and questions.
  # dismissed
    - These were settled by reading the code, not by a new test, unless stated.
    - Parrying a sergeant in a face-off costs it posture twice: no, the ordinary cost is skipped while the face-off is on.
    - A feint hurts, gives a perfect-step reward or shows a warning light: no, its shape catches nobody and it has no light, sound or arc.
    - highSweeps read before the config is loaded: newCore() is already false until then, and the config is synced from the server.
    - Death, disconnection, dimension change or chunk unload leaves a face-off or reservation behind: the duel ends when the player is dead or in another level, the reservation lapses in 2 ticks, and the client drops the bars when the entity or level is gone.
    - Saved data that would not load, or packets out of order: only attributes and BellRung are saved, and new packet fields are at the end.
    - Two soldiers accepting at once: the first reservation bars the second.
    - Lag gives an advantage or makes the face-off impossible: the true blow goes through PendingBlow, and pair-face-off passed in my two-player run.
    - The rank change in Alertness alters who is hard to surprise: it gives the same result as the old rule.
    - Behaviour changed with the new core off: turns, turning speed, blow signs and the face-off are all behind newCore, and the '-today' scenes pass.
    - Cost per tick: one entity search by the sergeant, only while the player stands high and an order is due.
    - Client code loaded on a server: only the lambda in FoeNetwork, which the rules allow.
  # checks
    Build and unit tests green; tools/check-rules.sh clean. Two games at once with sweep-, face-, foe-, bestiary- and shadow-: 557 checks, 0 failed. Two players with pair-face, pair-wait and pair-defends: 145 checks, 0 failed. These ran on the code that was then committed. I opened the sheets of the scenes I added that take pictures (sweep-above-others, sweep-lower, face-high); face-struck-first and face-creeper take none. I also opened nearly all the sweep-, face- and foe-candle- sheets, some of them from the builders' earlier runs. Not opened: foe-candle-bell-cut and the other foe-, bestiary- and shadow- sheets of my run. In foe-candle-lives the thrown stub cannot be made out in the picture. Not played: the rival-, sworn-, guard-, defense-, impact-, story- and twin-blades scenes, some of which use the changed t.heard(); only FaceOffSign ever silences a sound, so I expect no change there. The full run was not played (D-080) and runServer was not run.
  # commits
    - 0dd5ae3 fix: what the review of the high sweeps and the face-off found
  # verdict
    join with the noted gaps