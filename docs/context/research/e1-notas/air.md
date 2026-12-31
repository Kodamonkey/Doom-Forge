
# TASK 1.08

### done
Everything is behind combat.newCore, which is off by default.

Commit 1, Arena B:
- Lift, core/ClientLift/ServerLift, LiftPayload: a strike on someone in front, then the jump key, lifts them. Keeping the key pressed takes the player up too. It costs 1 stamina, once per 60 ticks. It stays a normal jump if nobody is there, or if the target is aside, too strong or a rival, or a red blow is coming.
- AirString, AirStrikes, StrikeChoice rows 9 and 12: two air strikes, then a slam if the button is held. A flight gives strikes or a plunge, never both.
- Tumble, ClientTumble, ServerTumble, LandingRollPayload: the roll key 0-2 ticks before the ground leaves x0.2 of the damage, 3-5 ticks x0.5. Mashing gives nothing. A just roll can go into a long jump.
- Four new clips: launch, air_slash_1, air_slash_2, slam.
- Arena room: platform with stairs, "Aire" station, thirteen questions.
- New ArenaAirScenes and Diary.

Commit 2, drawing faults:
- Fixed: a strike in mid-glide stands the body up over about 3 ticks (HalfMix, Seams).
- Fixed: what is cut lets go in 3 ticks, not 6 (Blend.CUT).
- Fixed: two daggers return to rest without shaking (HandView, ClipPlayback.homewards, SecondDagger.held).
- Fixed: a held bolt returns over 3 ticks after a plunge (LayeredBody).
- Better: a guard inside a roll moves the arms from the tick after it works, and the blade can be read from t10 (HandsShare.opens).
- Explained, not changed: the greatsword staying over the target after contact.

### commits
- 7eec776 feat: lift an enemy, two strikes and a slam in the air, and roll out of a fall
- 703405a fix: gestures of the new core that jumped, shook or came out late

### checks
Build and rules
- `./gradlew build playtestClasses --offline`: BUILD SUCCESSFUL before each commit. 2191 unit tests at commit 1, 2196 at commit 2; 10 skipped, 0 failed.
- `bash tools/check-rules.sh`: "Project rules: clean" before each commit.
- New core rules were mutated once: 15 tests failed as expected, then restored. The new drawing tests failed against the old drawing code. I did not re-run the added sword_slash_3 case against the old code.

Commit 1 games
- arena-, layers-, measure-, plunge, glide, jump, impact, join (two games): 334 checks 0 failed, 450 checks 2 failed. Both failures were in the scenes: health read too early with 5 ticks of delay, and an invented speed limit.
- arena-room, lift, air, slam, tumble, combo, dash, flow-, stamina, critical, twin-, wall: 745 checks 0 failed, 461 checks 2 failed. One was the same limit, now compared with the dash jump's own configured speed (0.436 against 0.3375). The other was the room check, still looking at the platform's old place.
- arena-tumble-away and all arena-room scenes again: 68 checks, 0 failed.

Commit 2 games
- With -Pcore=new, wide set: 261 checks 3 failed, 328 checks 0 failed. The 3 (body-dash-hit, body-land-in-hit, body-air-hit) are old-core scenes that ask for the old clip names. They pass with the core off.
- With -Pcore=new after the last dagger fix (arena-cuts-, arena-lift, arena-air, body-eyes, twin-, layers-, daggers, arena-cut-late): 509 + 449 checks, 0 failed.
- Core off (body-eyes-daggers, body-dash, body-air-hit, body-land-in-hit, measure-contact): 42 checks, 0 failed.

Sheets opened
- arena-lift, -lift-swing, -lift-swing-late-5, -lift-eyes, -lift-critical, -air, -slam, -slam-eyes, -tumble-2, -3, -6, -away, arena-edge-hit, arena-room (also its air and panel shots), arena-room-platform, layers-glide-click-eyes, layers-double-jump.
- Before against after: arena-cuts-roll-guard, body-dash-refused, body-eyes-daggers, layers-glide-click-side, layers-plunge-bolt-front, twin-form-cross-eyes-new, measure-contact-greatsword-new, arena-cut-late-by-wheel.

### missing
- Not every sheet of the scenes played was opened: only the ones listed in checks. The other layers-, body-, impact-, twin- and arena- sheets passed their checks but nobody has looked at them.
- Not run: runServer (left to whoever joins), runPlaytestPair, the full runPlaytest, and the three sample worlds. Lifting and air strikes were only tried with simulated delay inside one game, never with two real players.
- Drawing fault that remains: after the steel cross the two daggers still pass through each other for one tick (twin-form-cross-eyes-new, t14). It is in the keyframes of the steel_cross clip, not in the joining code. Only the swing after it is smoother.
- Drawing fault that remains in part: for the first ticks of a guard inside a roll (t08-t09) the arms are in guard but the blade cannot be made out from the side. It reads clearly from t10.
- Drawing fault that remains: the start of each strike is drawn between half a tick and one tick late. It comes from the 2-tick blend the design asks for; the contact is on time.
- Drawing fault that remains: the raised greatsword goes through the helmet and the armour opens a line at the bent knee (layers-dash-armor, layers-run-armor). It belongs to older gestures and drawing, and I did not touch it.
- The body- scenes other than body-eyes were not replayed with the new core after the last change to HandView, which only affects the first-person view with two daggers.
- If a critical is replaced by a lift, the stamina and streak come back but the enemy's opening stays spent. If the lift reaches the server before the server has begun that critical, it is refused (rare).

### decisions
- The lift does not work with a rival in sight within 12 blocks or with a red blow aimed at the player. Reason: the main risk was lifting when the player only wanted to jump, and there the jump is what saves them.
- The air string starts only after a jump or more than 5 ticks in the air. Reason: a step down a kerb must not change the ground combo.
- A click kept during an air strike gives the second strike; the slam needs the button held 4 ticks or more. The server believes a client that says it was held.
- When client and server disagree about being in the air, the server leans to the client within its slack. A refused lift gets a correction and its stamina back, and the player is never moved.
- The lift does no posture damage and has no forward step, and the x1.15 exit speed after a perfect landing is left out. Reason: nucleo.md does not give them, only nucleo-secuencias.md or nucleo-tiempos.md do, and nucleo.md rules.
- The slam counts as the third hit of the combo for sound, impact and the arcane cut. On somebody standing on the ground it knocks away as today's third hit does.
- A lifted enemy only gets vertical speed and is staggered 20 ticks, 16 more after each air hit, so that it stays within reach.
- The platform stands beside the player's start (z -3 to 4), not further on. Reason: in its first place it hid the start of every line of the station's text.
- The greatsword staying over the target two ticks after contact is not a fault: it is the 2-tick impact pause designed for heavy weapons. The extra shots t05 to t10 show it leaving at t08. measure-contact scenes now take those shots.
- The slower return of the hands depends on holding two blades, not on the clip. Reason: daggers without their forms play the single-sword clip, so a rule on two-handed clips missed the scene where the shake was reported.
- A guard being lowered still takes 6 ticks. Only gestures cut before their end take 3.

### dataFacts
- Confirmed in the sources.jar: LivingEntity.jumpFromGround() sets the vertical speed, adds the sprint push and calls CommonHooks.onLivingJump.
- Confirmed in the sources.jar: LivingEntity.knockback caps the upward speed at 0.4 and only lifts who is on the ground, so it cannot be used to lift an enemy 2.5 blocks.
- Confirmed in the sources.jar: causeFallDamage fires LivingFallEvent with distance and multiplier. Damage = ceil((fall - SAFE_FALL_DISTANCE) x multiplier x FALL_DAMAGE_MULTIPLIER).
- Seen playing: a fall of 9 blocks hurts 6. With x0.5 it hurts 3, and with x0.2 it hurts 2, because it rounds up.
- Seen playing: mobs with NoAi neither move nor fall, so they cannot be used to test the lift.

### ownerQuestions
- In the arena room, "Aire" station: when you press jump to jump, do you always jump, or does it sometimes lift the enemy without your wanting it?
- Do the lift, the two air strikes and the slam feel good one after another, or is the time in the air too short or too long?
- Rolling out of a fall: is the window (3 ticks for the just roll, 6 in all) fair, too strict or too easy?
- Two daggers now take 4 ticks to go back to rest in first person. Is it calm, or slow?

### joinNotes
- Shared files with the most risk of conflict: ClientCombat, ServerCombat, StrikeExecutor, ComboState, StrikeChoice, MoveTable, Move, CombatData, ClientMobility, ServerMobility, MobilityState, MobilityTicker, Stamina, StaminaState.
- Networking: CombatNetwork registers LiftPayload and MobilityNetwork registers LandingRollPayload. No new network file, so tools/check-rules.sh did not change. runServer must reach Done ( after joining: it was not run here.
- Move has new values (LAUNCH, AIR and SLAM are now played). If another branch also adds to Move or to a list that travels or is saved, both must stay at the end and the order must be agreed.
- Playtest.start() lists ArenaAirScenes just before ArenaDefenceScenes, and AGENTS.md has one changed line (the list of scene files). Both are likely conflicts with other branches that add scenes.
- Diary was taken out of ArenaMoveScenes into its own file. A branch that edits ArenaMoveScenes must keep the new version.
- tools/player_clips.py generates the four new clips. After merging another change to it, run it and check that the JSON files do not change.
- With the new core, a click in the air is now AIR instead of the ground combo. Scenes from other branches that expect sword_slash_* in the air with the new core will fail for that reason. body-air-hit, body-land-in-hit and body-dash-hit already do so under -Pcore=new; that is expected.
- HandView.tick now takes a second argument (whether it is one of two blades) and Seams.change takes the length per part. Other callers will not compile until adapted.
- For docs/context/pendientes-prueba-final.md, under the faults seen on 2026-12-30: remove glide strike, cut gestures, dagger shake and held bolt. Reword the guard in a roll (arms visible at once, blade from t10) and the greatsword (designed pause). Keep the steel cross crossing, the late start of strikes, and the helmet and knee.

# TASK 1.09

### done
Task 1.09 is committed on e1/air, all behind combat.newCore (off by default).

- mobility.core.StanceRules: one row each for ROLL, SLIDE, PLUNGE and PLUNGE_LANDING (ticks, speeds, low-box ticks, cost, wait, what ends it, its CutMatrix row). Client and server read the same table through Footwork.
- Slide: 14 ticks, 4.4 blocks, low box, fits a gap one block high. Guard from tick 2, strike and jump from 3, dash at once, roll lost. Its strike (contact 3, arc 180, posture 12) staggers a common enemy for 20 ticks. If it ends under a ceiling, the player crawls.
- Plunge landing (PlungeLanding): guard, dash and roll from 3, strike from 5 (8 if pressed late; heavy weapons 8/12). A plunge opens common enemies to a critical.
- Final roll: now a row of the table, with its behaviour kept.
- Refusal: the player drops the stance and is not moved, also inside a gap (Footwork.denied/squeezes).
- StanceLook (client): every player's body follows the synced stance, so someone who arrives late sees it. It also adds floor dust and the getting-up gesture.
- Four generated clips: slide, slide_low, slide_hit, slide_up.
- StanceScenes: slide, gap, refusal, plunge cuts, measure 5 old and new, and four pair scenes. Two floor checks were added to ArenaMoveScenes.

### commits
- 64c28f4f951526fdfa628de8755ab9b964cce2b4 feat: slide, final roll and plunge cuts as stances of the feet

### checks
On the committed code:
- ./gradlew build playtestClasses --offline: BUILD SUCCESSFUL. The result files add up to 2278 tests, 0 failed, 10 skipped; Gradle's own count in an earlier build was 2272 with 5 skipped, so the sum may include old result files.
- tools/check-rules.sh: clean.
- runPlaytest in two games, scenes stance-, arena-, layers-, measure-plunge, plunge-: 377 + 343 = 720 checks, 0 failed.
- runPlaytestPair, all pair- scenes: 60 checks, 0 failed.
- Measure 5: ground to guard 12 -> 3, ground to strike contact 15 -> 8.

Before the last clip and getting-up changes, a wider run (also arms, dash, glide, fight, stamina, flow, double, guard, parry, wall, measure): 537 + 684 checks, 1 failed. That was arena-feet-slide, a leg 1.5 px under the floor. It was fixed in the clips and by adding slide_up. I had briefly shortened that scene's window so it missed the getting-up; I put it back, longer than before (18 ticks). It then passed 4 of 4 runs alone and again in the final run. The non-stance scenes of that wider run (arms, dash, glide, fight...) were not replayed afterwards.

Sheets opened with Read: nearly all stance-slide ones, stance-plunge guard, guard-late, strike, dash, late, air-dash and critical, arena-feet-slide and its hit, arena-roll-gap, plunge-side, and the four pair-stance ones. About 25 of several hundred; the other sheets of the wide runs were not opened.

### missing
- runServer was not run (left to whoever joins the branches, as ordered). New client classes: StanceLook only.
- The full game run was not played (D-080). The arms, dash, glide, fight, stamina, flow, guard, parry and wall scenes were played before the last clip changes, not after.
- arena-feet-slide passes with little margin: 0.91 to 0.95 px under the floor, limit 1.
- pair-stance-late-plunge proves the stance and the clip by its checks, but in its sheet the player is only a dot high in the sky, so how a late arrival sees the plunge was not judged by eye.
- In the crawl after a slide that ends under a long ceiling, the sword tip touches the ceiling: it is Minecraft's own crawling pose.
- Not looked at: sheets of stance-plunge-strike-late and stance-plunge-kept, and stance-slide-twice, -again and -off were judged only by their checks.
- With a round trip over about 4 to 5 ticks (reasoned, not measured) the opening left by a plunge may reach the client too late for the hurried critical, which then is a normal strike.
- A click during the plunge fall only survives to landing+5 if pressed at most 1 tick before the ground, because kept presses last 6 ticks (nucleo.md rule, kept).
- Out of this task: sliding freely without a fight (needs 1.12), plunge traits and slide strikes of the other weapons, a lying-down drawing for the enemy knocked over (only the 20-tick stagger), and the left hand in first person during a slide.

### decisions
- The strike's wait after a plunge lives in the feet (Footwork.holds), not in ComboState.recoverUntil, so each cut of the landing has its own tick.
- '5, or 8 if late': a strike pressed after tick 5 of the landing waits until 8; one kept from the fall counts as in time.
- A slide waits 10 ticks from the start of the last roll or slide, shared by both. A roll press during a slide or a plunge is lost, not kept.
- Jumping out of a slide keeps its speed. A slide ends after 3 ticks in the air, in fluid, when locked, or when its strike hits.
- A dash asked for during a plunge with no dash charge left is lost.
- After refusing a slide, the server lets that player stay low for its 14 ticks only where the tall body does not fit. Otherwise Minecraft itself pulled the player back 2.39 blocks, against the contract of never moving them.
- LowBody looks 2 ticks ahead for the gap, because entering with the eyes high caused suffocation damage.
- The slide ends with its own short clip (slide_up): the plain fade put a leg almost 2 px under the ground.
- After a slide that ends under a ceiling the client sets swimAmount to 1, because Minecraft's lying-down takes 11 ticks and sinks the body meanwhile.
- Common enemies hit by a plunge are opened with Stagger.open, which gives plunge into critical.
- The slide strike's BlowKind stays COMBO. The synced STANCE is always NONE without the new core.

### dataFacts
- Checked in game: with an access transformer, LivingEntity.swimAmount and swimAmountO can be set from the client to skip Minecraft's lying-down transition (0.09 per tick, about 11 ticks).
- Checked in game: suffocation goes by the eye height, so a low box with high eyes still hurts in a one-block gap.
- Checked in game: Minecraft's server pulls back a player whose box on the server does not fit where the client says they are.
- Checked in game: after a teleport the client does not send back a pitch that has not changed, so the server may keep pitch 0.
- Used and compiled: ServerPlayer.getKnownMovement() gives the player's movement on the server.
- Checked by the compiler: a Java record cannot have a component named wait.

### ownerQuestions
- Only a person can judge it: do the slide's speed, length and low camera feel right?
- Only a person can judge it: do the slide's sound (it uses the roll's) and dust fit?
- Only a person can judge it: does the faster landing of the plunge (guard at 3, strike at 5) feel fair or too light?

### joinNotes
- Enums that grew at the end: Stance and MobilityMove (it travels by network). CutMatrix.Doing has new rows. Keep both sides if another branch added values, and check the order.
- Changed signatures: Footwork.struck(Move, long now), StrikeChoice.Facts.sinceSlide replaces sliding, and MobilityState.stanceTooSoon is new.
- src/main/resources/META-INF/accesstransformer.cfg has two new lines (LivingEntity swimAmount and swimAmountO): whoever joins must let Gradle remake the Minecraft artifacts.
- Likely text conflicts: Playtest.start() (StanceScenes after ArenaAirScenes), the scene list in AGENTS.md, tools/player_clips.py, and the feet lists in LayeredClipsTest and ArenaClipsTest.
- The slide, slide_low, slide_hit and slide_up JSON files are generated: resolve conflicts in tools/player_clips.py and run it again, not in the JSON.
- Files most touched and shared with other lanes: ServerMobility, ClientMobility, ClientCombat, ServerCombat, StrikeExecutor, LayeredBody.
- No new network file and no change to tools/check-rules.sh. docs/context was not edited: the worklog, decisions, tech-stack facts and the roadmap state of 1.09 still need writing.
- Run runServer to 'Done (' after joining.

# REVIEW

### fixed
- Roll out of a fall lost when the connection stops for a moment. The player saw the roll, but the server took the later news of the same press for a new one, refused it and charged the whole fall. Reproduced by scene arena-tumble-halted (6 of damage instead of 3) and TumbleTest.aPressTellsTheSameThroughAHaltOfTheConnection, both failing first. Fix: in mobility/core/Tumble.java the server identifies the press by its growing count, not by when the news arrives.
- Cheat in the same roll: a client saying 'pressed now' on every tick kept the server's perfect window open for ever. Reproduced by TumbleTest.sayingZeroAllTheTimeIsMashing, failing first. Fix: the same change; a repeated or smaller count within the 12-tick wait is ignored. A dishonest client can still stretch one press over a few more ticks.
- Strikes of one flight carried into the next. When landing and the next jump reach the server in one tick, it never sees the player stand, so the first strike of the second jump was corrected to a slam. Reproduced by scene arena-air-again (AIR, AIR, SLAM, CHAIN instead of four AIR) and CombatDataTest.aJumpFromTheGroundIsANewFlight, both failing first. Fix: CombatData.jumped clears the count.
- Slide dragged back by the server, against the contract 'never moved'. If the slide ends sooner on the server (it saw a hit that the player did not), the server stood the body up and Minecraft pulled the player out of a one-block gap. Reproduced by scene stance-slide-hit-unseen, failing first (pulled back 0.20 blocks, never got through). Fix: Footwork.denied became asked; for every slide asked for, allowed or not, the server lets the low body fit in a gap for the length of the slide plus the usual slack. Covered also by a FootworkTest written together with the fix.
- Hands locked after switching combat.newCore off in the middle of a plunge and on again later: the plunge stance never ended and clicks gave no strike until another move of the feet. Reproduced by scene stance-plunge-switched, failing first (no strike at all). Fix: Plunge.land also ends the stance when the core is off.
- Weak scene: arena-lift-swing never checked that the slam throws down whoever is in the air. Added; it passes (from 1.6 blocks up to the ground in two ticks on the server). No fault in the mod.

### notFixed
- After a plunge, a click that reaches the server one or two ticks late by jitter can wait there until tick 8 while the player's own side struck at tick 5. Read in the code, not reproduced. Forgiving it on the server would let honest late clicks land there before the player sees them, so it needs a design choice.
- Rare and only read in the code: a dash that the server refuses in mid-plunge leaves the server plunging until the ground; a lift asked for behind another waiting press is refused and corrected to a normal strike; a lift that arrives after its strike has landed does not check that the foe was in front, only distance and kind; a correction to a critical is ignored by the client.
- The sheet of pair-stance-late-plunge shows the other player only as a speck in the sky: its checks pass, but nobody can judge the drawing from it.
- Declared by the builders and still there: steel cross daggers cross for one tick, strikes may be drawn up to one tick late, the greatsword passes through the helmet or knee line, the blade of the guard after a roll is unclear in t08-09.
- Not run: runServer, the three sample worlds, the full game run (D-080) and the twin blades scenes.
- Only a person can judge: whether the lift comes out only when wanted and whether the air feels held and not floating (questions 6 and 7 of the arena room); a slam on somebody standing makes them hop 1.15 blocks, with the same push as the third strike of the combo; whoever is slammed in the air is drawn reaching the ground some ticks after the server has them there; a slide in first person hardly changes the view.
- For docs/context (not edited): the four faults of a stopped connection or a switch in mid-move with their scenes, and the leftovers above for pendientes-prueba-final.md.

### dismissed
- The six-tick expiry of a kept guard changing the game with the switch off: a form holds the guard for five ticks at most, so it never expires there.
- Stagger, the plunge lock in MobilityRules and the animation changes acting with the switch off: all are gated by the new core or already behaved so.
- The slam not throwing the foe down, as the sheets suggest: the server has them on the ground in two ticks; the picture lags behind, which I put down to the impact pause and Minecraft's smoothing of mobs.
- Giving back a critical for a lift as a gain, overflow in the slack sums, saved data (none of this is saved), the forced pose left behind, leaks in the look map and cost per tick: read and refuted.
- A dash that cuts a plunge followed by air strikes in the same flight: the design only forbids a plunge after an air strike.
- Missing parts or untested cells: both tasks of the plan are complete, and every cell of the SLIDE, PLUNGE_FALL and PLUNGE_LANDING rows has its unit test.

### checks
Final build green with 2282 unit tests and no failures; tools/check-rules.sh clean. With all the fixes in: 1021 checks in two games (scenes matching arena, stance-, layers-, measure-, plunge, guard-, parry, jump, dash) and 60 checks of all the pair scenes with two players, no failures. After the last edit, which only touched a scene, arena-lift-swing, arena-slam and arena-air-again were played again: 25 checks, no failures. I opened 23 sheets: lift (4), air, slam (2), one tumble, the room and its platform, slide (7), plunge (3) and pair-stance (3). I did not open the other tumble sheets, the -late variants, the layers sheets or those of the drawing-fault commit.

### commits
- bfe0343 fix: a halt of the connection takes nothing from a flight, a slide or a roll

### verdict
join with the noted gaps
