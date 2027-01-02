
# TASK 1.10

### done
Task 1.10 is committed on e1/delay (b48d477). Everything is behind combat.newCore.

- foe.PendingBlow and Strikes: a CONE or LINE blow with one active tick is kept as it landed: place, facing, index and its own lists. Each player is looked at at contact plus their own delay. The blow then hurts everybody in the same tick, after the longest wait, 4 ticks at most. Whoever parries goes first, which saves the others. The blow is dropped if the attacker dies, loses its AI or is staggered. Strikes.harm never waits.
- foe.core.BlowWait: the wait is the largest delay among possible victims and players within 4 blocks of them.
- combat.core.DelayMeter: the server measures the round trip itself. It asks every 10 ticks, takes the median of 8, moves 1 tick per second and stops at 4.
- combat.core.SharedClock: trims the tick a press claims to at most 2 ticks before it was heard. Outside that range, the arrival time counts.
- combat.server.ServerDelay, combat.client.ClientDelay and two payloads connect them. The host of the world is never measured and waits 0.
- Guard and dash packets now carry the client's tick, used for the parry and the perfect step.
- StrikeTargets.reached: own strikes reach 0.15 blocks and 5 degrees further per tick of delay, never against players.
- Playtest: WaitScenes (11 pair scenes), Reflex (each player answers in their own game to what they see there) and t.delay(in, out).

Known limit: on a connection that sits between two ticks, a defence is occasionally judged one tick off, or lost if it was pressed in the contact tick.

### commits
- b48d477 feat: enemies' blows wait for the defence of whoever plays from afar

### checks
BUILD: `./gradlew build playtestClasses --offline` green on the final code; 2149 unit tests, 0 failures. tools/check-rules.sh clean. runServer not run (forbidden here).

PAIR, FINAL CODE: runPlaytestPair -Pscenes=pair- : 181 checks, 0 failed. Then pair-defends-1,2,4 repeated 6 times: 5 runs 66/66; one run 64/66 (pair-defends-1 'guard, 5 before' got a normal parry instead of plain guard; pair-defends-4 'dash, 2 before' got no perfect step). See missing.

PAIR, EARLIER CODE: these runs found (a) the host baseline shifting by one tick, (b) one contact-tick guard lost in pair-defends-2, (c) a one-tick disagreement between SharedClock and the wait, fixed test first (5 red, then green).

WIDER RUNS, before the SharedClock fix, which only affects players with a measured delay:
- -Ptags=core,red,enemigos,jefes, two games: 1442 checks with 1 failed, and 763 with 0 failed. The red was rival-revenge 'it fights again whoever comes near' (STARING); replayed alone twice, 13/13 both times.
- -Ptags=enemigos,jefes -Pcore=new, two games: 462 checks with 1 failed (rival-config, knight numbers) and 356 with 1 failed (deep-hides).
- Control with my hook temporarily off, 5 plays: rival-config failed 5 of 5, deep-hides 1 of 5. With it on, 8 plays in all: rival-config failed every time, deep-hides 2 of 8. I attribute neither to this change.

SHEETS OPENED: pair-defends-here, 1, 2, 4; pair-wait-for-the-other, string, nothing, reach, beyond; rival-revenge; and with the new core deep-hides, deep-hammer, gorm-blows, sworn-oren-blows, sworn-ysra-blows, foe-group, rival-knight-strikes. All looked right. Of these only pair-defends-1 is from the final code.

### missing
- One tick of jitter remains. In 1 of 6 repeats on the final code, 2 of 66 checks came out one tick off; in both the server heard the press exactly one tick early or late. Probable cause, not proven: the warning reached the second player's screen a tick off its median. The checks were left strict, so pair-defends-1, 2 and 4 may now and then show a red that is one tick off.
- A guard pressed in the very tick of contact is lost when it arrives one tick later than the median, because the blow has already been settled. Seen in pair-defends-1 and, probably, once in pair-defends-2. Waiting for an upper percentile instead of the median would cover it, at the cost of a longer wait; the design says median, so it was not changed.
- Most of the roughly 470 sheets of the wider runs were not opened; only the ones listed in checks. pair-defends-0 was not opened either.
- The wider runs (core, red, enemigos, jefes) were not repeated after the SharedClock fix.
- runServer not run: whoever joins the branch must see it reach 'Done ('. This matters because StrikeTargets now names ServerDelay and CombatNetwork has a new playToClient lambda.
- Not done, belongs to lane C: client prediction (the parry spark from 100 ms on, choosing the strike after a parry before the server confirms, FoeMove using the longer reach). Until then a far player sees the result of a parry late.
- The compas press is not dated by SharedClock: ServerCombat belongs to lane C.
- The extra reach only covers StrikeTargets.reached. Plunge, forms with their own shapes and spells do not have it.
- Wall postures of measure 13 are not covered: they do not exist until 1.11.
- Bosses were only played with no delay; no pair scene has a boss striking a delayed player.
- Real networks with packet loss or varying delay were not tried; the delay in the scenes is constant.

### decisions
- Each player is judged at contact plus THEIR OWN delay, though the blow is settled for everybody after the longest one. Otherwise a near player's good parry would expire, or they could walk out for free, while a far one is waited for.
- Whoever parried is settled first, so a parry saves the others whatever the order of the list.
- DelayMeter and SharedClock live in combat.core and not combat.net as the plan said: they are pure rules with unit tests. The payloads are in combat.net and the connection side in combat.server.ServerDelay.
- The host of the world is never measured and waits 0, so single player keeps today's timing.
- SharedClock dates a press from when the question was asked plus the wait really used, not from how long answers take to arrive. With the first version the clock and the wait could disagree by a tick, and a normal parry counted as perfect.
- Beyond 4 ticks the excess is not forgiven: that player has to press that much earlier, as the design says.
- A client that lies gains no more than the cap: 4 ticks of wait and 0.6 blocks and 20 degrees of reach, by answering late. A false tick only moves a press within the trimmed range.
- Leaps, charges, contact, shots, waves and marks do not wait: PendingBlow.waits only accepts CONE and LINE with one active tick.
- While a delayed blow is being settled, Strikes.busy, phase, blow, index, elapsed and target answer as at the moment of contact, because Vhal, Gorm, Oren, Ysra and the parry rewards ask them.
- In pair-defends-here the expected result follows the tick in which the server really heard the press, and that lag must be 0 or 1. For the second player only a press heard after the blow was settled is expected to fail.

### dataFacts
- Checked by playing: in the host's own game the client and server threads do not beat together. What the host sees and presses can take one extra tick for a whole session (one run had all 8 presses exactly one tick late, others none). It predates this task and means the last tick of a parry can be lost in single player too.
- Read in sources.jar: ServerCommonPacketListenerImpl keeps latency as (latency * 3 + new) / 4, too slow for this use.
- Read in sources.jar: IntegratedServer.isSingleplayerOwner compares the profile name.
- Read in sources.jar: on respawn PlayerList passes the same connection to the new ServerPlayer, so what is kept by connection outlives deaths.
- Read in sources.jar: game time advances at the start of the level tick, before the entities.
- Checked by playing: an attack started from a server task between two ticks is seen by the client one tick sooner than one started in the mob's own tick. Scenes that measure ticks must start it in the mob's tick.
- Checked by playing: rival-config fails with -Pcore=new also without this change.

### ownerQuestions
- Only a person can judge it, once the saga is finished: playing over a real connection of about 100 to 200 ms, does it feel fair that an enemy's blow hurts up to 0.2 seconds after it is seen to land?

### joinNotes
- ClientCombat, ServerCombat and StrikeExecutor were not touched. The hook for own reach is inside combat/StrikeTargets.reached, which StrikeExecutor, ServerForms and ClientCombat call; it only acts for a ServerPlayer with a measured delay.
- Constructor changes: GuardPayload(change, tick) and MobilityRequestPayload(..., tick). Any other branch that builds them needs the new last argument; scenes pass 0, which counts as when it is heard. Both fields were added at the end.
- GuardPress.apply has a fourth argument, made. GuardState.pressPerfect has a new overload and the old one stays.
- Strikes.Landing has a fourth component, seen, which may be null. Anyone building a Landing by hand must add it.
- MobilityNetwork now writes CombatData.dashMade after an accepted dash. CombatData.dashed() resets it.
- Shared files likely to conflict: DoomForge.java (one listener), CombatNetwork.java (two payloads), ServerGuard, DefenseListener, ClientGuard, ClientMobility, Playtest.java (WaitScenes in start(), Reflex.tick, delay(in, out)), DelayedPipe.set (now in and out) and AGENTS.md (WaitScenes, Reflex and t.delay).
- tools/check-rules.sh needed no change: CombatNetwork was already allowed.
- Suggested hook for lane C: ComboPressPayload.tick already travels; ServerCombat can pass it through ServerDelay.made(player, tick) to date the compas press.
- New attacks with a CONE or LINE and one active tick wait by themselves. onBlowImpact may now run up to 4 ticks after contact, with the mob put back for that moment where it was.
- Run runServer to 'Done (' after joining. For docs/context: record the decisions above, the thread-lag fact in tech-stack.md, and the jitter and unopened sheets in pendientes-prueba-final.md.

# TASK 1.12

### done
With `stealth.world = ALL` (default OFF), the 17 enemy types in the tag `doomforge:senses_shadow` see, hear, doubt, shout and search.

- **Core (pure):** `Awareness` (five states, suspicion 0-100), `Bulk` (how much of you shows), `Noise` (radii, walls, landings), `Searchers` (two walk at most), `SenseKind`, `Stealth`.
- **`foe.Alertness`:** what each mob knows of each player. API: `inFight`, `fights`, `reveal`, `suspect`, `heard`, `state`, `suspicion`, `calm`, `obeys`, `kind`. It looks every 4 ticks (10 when fighting), with about 40 traces per tick.
- **`foe.Exposure`:** a player's posture, light, plants and fog, worked out once for all enemies.
- **`foe.SenseHooks`:** wraps the selectors of player-target and look-at-player goals without cancelling any event. Turns game events and our own moves into noise. Raises crouch speed to 0.75.
- **`foe.SenseGoal`:** turns, goes to look, searches.
- **`foe.HasSenses`:** Murk creatures are MURK; rivals end their own fights and can stay put.
- **Waking up:** being hurt, a trap, the Murk Heart, the pack or any other way of getting a player as target goes straight to a fight. Members of an active raid ignore stealth.
- **`foe.net`:** `FoeNetwork` and `SensePayload` send steps 0-7, on change, only to the player concerned.
- **`foe.client.SenseCues`:** eyelid over the head (amber, then red), amber arc for enemies off screen, heartbeat, dry thump. `ThreatArcs` now shares its arc drawing.
- **Also added:** `StealthConfig`, block tags `hides` and `soft_landing`, five access transformer lines, the eyelid texture made by `tools/art/foe.py`, and `ShadowScenes` (18 scenes plus one for two players).

With OFF, the goals and crouch speed are Minecraft's own, which `shadow-off` and `shadow-switched` check.

### commits
- 933751e feat: enemies see, hear, doubt, shout and search (branch e1/delay)

### checks
Final code: `./gradlew build playtestClasses --offline` successful, 2182 unit tests, 0 failures; `tools/check-rules.sh` clean.

Scenes:
- `shadow-` (18 scenes, two games at once), last run: 75 checks, 0 failed.
- `runPlaytestPair -Pscenes=pair-shadow`: 5 checks, 0 failed.
- Regression with stealth OFF (`foe-, bestiary-, rival-, ruin-trap, murk-heart, guard-, parry-, plunge-, fight-` plus `shadow-pillager`): 182 scenes, 661 checks, 0 failed. No file in src/main changed after that run.
- `shadow-, arena-parry, arena-roll, dash-ground, plunge-, jump`: 203 checks, 2 failed, both in my own scenes. `shadow-switched` and two others now wait for Minecraft's random target search instead of a fixed tick. In `shadow-trap` a skeleton's arrow had made a husk and the skeleton fight each other (seen in the printed targets); the trap now holds only husks, so the check stays strict.

Earlier red checks exposed four real faults, now fixed: senses did not install on a mob that was revealed before its first tick; steps were heard while crouching; sight distance was measured from eye to chest, which made close cases slow; and too many looks during fights.

Cost (`shadow-hundred`, 100 husks, 1 real player and 3 fake ones): median 0.25-0.29 ms per tick with it, 0.02-0.04 without. The goal is 0.3. It measures the entity-tick listeners only, not the wrapped goal selectors.

Sheets opened: shadow-cues, sight-day, sight-night, villager, pillager, shout, trap (the earlier version, with a skeleton), heart, pack, raid, search, knight, hundred, pair-shadow; and with OFF: foe-arc, foe-cues, foe-group, ruin-trap-wakes, murk-heart, bestiary-pack, rival-meets, rival-duel-knight. The other regression sheets were not opened.

### missing
- runServer was not run (whoever joins the branches does it). FoeNetwork uses the lambda exception, so the dedicated server start must be checked.
- With stealth ON only husk, zombie, pillager, vindicator, cinderling and rune knight were really played (a skeleton only in earlier runs of the trap). Creeper, witch, drowned, wither skeleton, lantern wraith, slag sentinel and renegade arcanist were not.
- Not played with real keys: the noise of a dash, roll, double jump, arrow, bolt, plunge, chest, explosion and of a real parry or guard. Steps, gate, block breaking, falls and hay were played for real; walk, run, steel, plunge and explosion were fed in through the hook.
- Not played: hiding in the Murk, the arcane edge as light, postures gliding, sliding, hanging and on a wall, the bump of +25, crouching behind one block, invisibility. Their numbers have unit tests, except the bump against real bodies, invisibility and how each posture is detected.
- The raid scene gives a raider a Raid object by hand; no real village raid was played.
- stealth.world = CAMPS does nothing to any enemy yet, because there are no camps. It only raises crouch speed.
- SenseKind STILL and HEARING exist but have no behaviour. `loudest`, `watch`, the whistle, the silent strike (the white eyelid frame is drawn but unused), enemies drawn to the ember and the client cone option belong to other tasks.
- The cost was not measured with four real players nor with 100 enemies walking and searching.
- The sworn, Gorm and Vhal scenes were not played, although Rival.java (their base class) changed: with OFF the only different line is the look-at-player one, which behaves as before.

### decisions
- The API is foe.Alertness, not foe.core.Awareness as the design writes it: core cannot know Minecraft players, and rival.core.Senses already existed.
- Any player who becomes a mob's target by whatever way is revealed on the next tick, instead of listening to one event: it covers traps, the Heart, the pack and other mods, and is the guard against enemies asleep for ever.
- A hurt enemy that survives goes to a fight without a shout: the design only gives the shout to the startled state.
- Hard enemies (8 ticks of breath) are those with more than 40 health or with a posture bar.
- Whoever already fights follows you without cone or light, only with a free line to the chest, and looks every 10 ticks: with 4 the cost was over the goal.
- Rivals decide themselves when their fight ends; when they drop their target they go to calm, not to search, because they already have their own return.
- Distance for sight is measured between feet, so that the times in section 9 come out; eye to chest made close cases slower.
- A search starts at suspicion 60 and does not fade during its 200 ticks. Only two walk; the others look around from where they stand.
- Noise is heard whole up to half its radius and falls to half at the edge: the design gives only radii and maximums.
- inFight is asked again every 5 ticks at most, so it can be up to 5 ticks late.
- The arc obeys the existing option for threat arcs; no new client option.
- Nothing is installed on a mob until its first tick with the switch on, so OFF is really today's game.

### dataFacts
- comprobado: Minecraft can send a STEP game event for a crouching player, because the server sometimes has onGround false while the client moves them. Crouching must be checked apart.
- comprobado: HIT_GROUND still carries the player's fallDistance and the block landed on, so soft landings can be told from it.
- comprobado: SNEAKING_SPEED (base 0.3) with a transient modifier of +0.45 gives exactly 0.75 of walking speed, and the client obeys it.
- comprobado: NearestAttackableTargetGoal looks for a target only now and then at random; a scene must wait for it, not check at a fixed tick.
- comprobado: a skeleton's arrow that hits another monster makes them fight each other, also in the mod's traps.
- comprobado: FakePlayer can be added with ServerLevel.addNewPlayer and removed with removePlayerImmediately to measure cost with several players.
- coincide con el sources.jar: TargetGoal.stop() clears the target, and TargetingConditions tries its selector before distance and line of sight, so wrapping the selector is cheap and enough.
- coincide con el sources.jar: attachment sync sends one value to every player, so suspicion per player needs its own payload.

### ownerQuestions
- Playing with stealth.world = ALL: is 14 ticks (0.7 s) a fair time to cut the shout?
- Do you understand why they saw you, from the eyelid, the arc and the heartbeat?
- Are the heartbeat, the dry thump and the enemies' voices at a good volume, or tiring?
- Is crouching at three quarters of walking speed right for you everywhere?
- Is the amber arc too large for a mere doubt? It uses the same shape as the arc of a blow.

### joinNotes
- accesstransformer.cfg: five lines added at the end. e1-air also edits this file; keep both sets.
- Playtest.java (one line before PairScenes), ArenaSettings.java (stealth setter and its restore in standard()) and AGENTS.md (scene list, sombra row, FoeNetwork in the network list) may clash with e1-air.
- tools/check-rules.sh: Foe added to the allowed network files.
- MobilityNetwork: one call to SenseHooks.moved after an accepted decision. If e1-air adds values to MobilityMove (climb, wall run), the switch in SenseHooks.moved has no default and will not compile until each one gets its noise; CLIMB (radius 2) is ready for the ledge.
- Exposure.posture reads the stances LEDGE, SLIDE, ROLL, WALL_LEFT and WALL_RIGHT: check it if e1-air renames or adds stances. Climbing a ledge should also call Exposure.moves for the 10 ticks of 0.6.
- Tags block/hides.json and block/soft_landing.json may also be created by task 1.11: merge the lists.
- MobilityTicker.onFall and DefenseListener.onIncomingDamage each have a short added call for noise (plunge and steel).
- For docs/context: the switch stealth.world, the data facts above, the decisions above, and the unplayed cases for pendientes-prueba-final.md.
- Run runServer to Done after joining: there is a new client reference inside FoeNetwork's lambda.
- The commit is on e1/delay only and was not pushed.

# REVIEW

### fixed
- Starved enemies: the limit of 40 looks per tick always served enemies in entity order. With 100 enemies and 4 players, only 40 of 100 ever noticed anybody. Reproduced red in shadow-hundred (40 of 100 awake) and in LooksTest run against the old behaviour (2 of 4 tests failed). Fix: new pure class foe/core/Looks serves whoever has waited longest first, at the start of each server tick, and is cleared when the server stops. In addition, enemies that already fight everybody they remember look every 10 ticks at their target and every 20 at the others, so large fights do not use up the budget. That second part is a design choice of mine, not a fault with its own red test. Now 100 of 100 wake.
- A delayed player's extra reach struck a villager or pet standing behind the foe already struck. Reproduced red in pair-wait-reach (villager at 17.75 health). Fix in StrikeTargets.reached: once the ordinary reach has struck somebody, the extra reach only adds real rivals.
- A noise the player caused in another dimension (such as an explosion) was heard at the same coordinates in the player's own world. Reproduced red in shadow-noise (suspicion 55, should be 0). Fix: SenseHooks.onGameEvent ignores events from a level the player is not in.
- A dying enemy kept its arc, eye and heartbeat on the player's screen. Reproduced red in shadow-cues (1 arc, step 5). Fix: Alertness.tick clears its memories when the mob is dead.
- With stealth OFF, a player.sneaking_speed attribute was still created and saved with every player, so the switch was not neutral. Reproduced red in shadow-off. Fix: ask the attribute map for the modifier first, which creates nothing.
- The cost check in shadow-hundred measured Java warming up, not the cost of playing. It gave 0.31 to 0.58 ms on the same code, and a per-tick profile fell from about 1.5 ms to about 0.2 ms within 100 ticks. The scene now starts measuring at tick 260. The 0.3 ms limit is unchanged: 0.106 ms with senses against 0.036 without, and 0.137 against 0.050 in an earlier run.
- Coverage added; these passed on the unfixed code, so they are not faults: shadow-every-kind (17 types of enemy), shadow-cover, shadow-death, and pair-wait-real (a real zombie, vindicator and slag sentinel, perfectly parried by a player with 4 ticks of delay each way).

### notFixed
- One tick of network jitter can still change the result of a defence made at the very edge of its window. pair-defends-1/2/4 failed in about 1 of 6 repeats for the builder; they passed in both of my runs. A guard pressed in the contact tick that arrives one tick late is lost. The design uses the median delay, so I left it.
- In the first seconds after senses start in a cold game, 100 enemies cost about 1 to 2 ms per tick, with single ticks up to 8 ms in the instrumented run, until Java warms up. The 0.3 ms target is met only after that.
- The measured cost is with all 100 enemies already fighting. The phase where all of them are still doubting was not measured warm; it is limited by the 40 looks per tick.
- Wall checks for hearing are not counted in the 40 looks per tick. A very loud noise among many enemies can go over it for one tick.
- stealth.world = CAMPS does nothing yet except the crouching speed. The STILL and HEARING kinds have no behaviour, and loudest/watch have no user: they belong to later tasks.
- Not played with stealth ON: a real raid, hiding in the Murk, a lit blade, gliding, sliding or hanging, invisibility, and the noise of a real dash, arrow, bolt or chest.
- No two-player scene has a boss (Oren, Ysra, Gorm, Vhal) striking a delayed player; that was only checked by reading the code.
- runServer was not run, as instructed: whoever joins the branches must see it reach 'Done ('. No real network was tried, only the simulated delay.
- Only a person can judge: damage arriving up to 0.2 s late for others when a delayed player is in the blow, the 14-tick breath before a shout, how clear the eyelid, arc and heartbeat are, the size of the amber arc, the sound volumes, and the crouching speed of 0.75.
- docs/context was not edited, as instructed. It should record the measured cost and its warm-up, the turn system for looks, the 10/20 tick looks in a fight, and the gaps above.

### dismissed
- Refuted by reading the code, not by a scene, unless noted.
- Behaviour with combat.newCore off: blows follow the same path as before (also played: pair-wait-off passed in the first pair run).
- A cheating client gaining from a false press time: it is trimmed to between 2 ticks ago and its own delay, the wait is at most 4 ticks, and the extra reach at most 0.6 blocks and 20 degrees, never against players. Huge or negative tick values stay in range.
- Delay data lost or leaked on death, respawn or dimension change: it is kept weakly by connection.
- A waiting blow whose attacker dies, is staggered, loses its AI or is removed: it comes to nothing (pair-wait-nothing covers part of this).
- Victims that disconnect, die or change dimension during the wait: they are skipped.
- Bosses that react to a parry while the blow is being resolved: handled. The recovery of Vhal's shadow (10 ticks) is longer than the longest wait (4).
- Switches changed in the middle of a fight: memories are cleared (shadow-switched passes).
- Enemy memories surviving the player's death, respawn or dimension change: they are dropped (shadow-death passes).
- Saved data that would not load: nothing of the senses is serialized.
- Goals added twice, or while Minecraft walks the list: they are added only once and not during the walk.
- Tagged enemies without the target goal the senses rely on: all 17 types have it (shadow-every-kind passes).
- Eyes or arcs left on the client for enemies that no longer exist: they are removed when the entity is gone.

### checks
On the committed code: `./gradlew build playtestClasses --offline` green with all unit tests; `bash tools/check-rules.sh` clean; all shadow- scenes in two games, 30 + 76 checks, 0 failed; runPlaytestPair with pair-shadow, pair-wait and pair-defends, 147 checks, 0 failed.

On the same game code, before the last edit to the cost scene: foe-, bestiary-, ruin-trap, murk-heart, rival-, guard-, parry-, fight-, arena-parry, arena-roll and shadow-hundred, 434 + 208 checks. The only failure was the cost check of shadow-hundred, explained and corrected as described in fixed.

Before the 10/20 tick look change: every pair- scene, including pair-join, death, float and delay, 191 checks, 0 failed.

Sheets opened and looked at, nothing wrong seen: shadow-cover, villager, pillager, shout, trap, heart, pack, raid, search, cues, knight, hundred, sight-day, sight-night; pair-shadow; pair-defends-here/0/1/2/4; pair-wait-beyond, for-the-other, string, nothing, reach, real. The shadow- sheets I opened come from runs before the final one (sight-day from the builder's run), and some pair-wait- sheets from my first pair run. I did not open the sheets of the regression scenes (foe-, bestiary-, rival-, guard-, parry-, fight-, arena-): only their checks were read. shadow-every-kind takes no pictures.

Not run: runServer, the full runPlaytest, and the sample worlds.

### commits
- 0613e29 fix: every enemy has its turn to look, and late strikes spare whoever stands behind

### verdict
join with the noted gaps
