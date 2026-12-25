# Peleas, Parte 1: fuera Epic Fight — plan de implementación

> **Para agentes:** REQUIRED SUB-SKILL: usa superpowers:subagent-driven-development o superpowers:executing-plans para ejecutar este plan tarea por tarea. Los pasos llevan casillas (`- [ ]`).

**Meta:** el mod funciona sin Epic Fight, con estamina propia y un solo punto que decide las defensas, y se juega casi igual que hoy: cambia el ritmo de la estamina y se van los adornos y el aturdido que ponía Epic Fight.

**Enfoque:** primero se guarda un mundo de prueba hecho con Epic Fight, porque después ya no se puede hacer. Luego se reemplaza cada pieza con Epic Fight todavía instalado: la estamina y después las defensas. Al final se borra el puente, que ya nadie usa, y se comprueba todo, incluido abrir ese mundo.

**Tecnología:** Java 21, NeoForge 21.1.268, ModDevGradle 2.0.150, JUnit 5. No entra ninguna dependencia nueva.

**Diseño:** `docs/superpowers/specs/2026-12-25-peleas-design.md` (sección 12, Parte 1) y `docs/superpowers/specs/2026-12-21-combate-propio-design.md` (sección 13, pasos 2 y 3; sección 14). Si se contradicen, manda el primero. Base técnica: `docs/context/research/2026-12-25-peleas-base-tecnica.md`, primer capítulo.

**Estado:** construido y revisado el 2026-12-25, con el visto bueno del dueño y su copia de `run/saves` hecha. Falta que el dueño lo juegue.

## Restricciones globales

- **Estamina:** máximo 15; recupera 3 por segundo después de 20 ticks sin gastar. Dash 3, doble salto 2. Al morir se llena. La barra se ve siempre que no esté llena. Cada acción cuesta lo mismo con cualquier armadura.
- **Orden de las defensas:** Lejanía, Égida, dash. La primera que actúa decide. Parry y guardia se suman en la Parte 2.
- **`combatEnabled` apagado:** las armas vuelven al combate de Minecraft.
- Los paquetes `core` no importan `net.minecraft.*`, `net.neoforged.*` ni `yesman.*`; sus reglas nacen de una prueba que falla.
- El código de solo cliente va en paquetes `client`. `./gradlew runServer` tiene que llegar a `Done (`.
- Sin mixins. No cambian las versiones de NeoForge, Gradle ni ModDevGradle. El mínimo de NeoForge, `[21.1.219,)`, lo pedía Epic Fight; se conserva.
- Código, comentarios y commits en inglés; documentación en español.
- **Nunca se abre, copia ni toca un mundo del dueño** (`run/saves/`). `lep.txt` no entra en ningún commit: añade los archivos por su nombre, no con `git add -A`.
- Cada commit termina con `Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>`. No se hace push.
- Un solo Gradle a la vez.

## Foco de revisión

1. **Un mundo hecho con Epic Fight se abre sin él.** Se esperan intactos el terreno, los cofres y las cosas de Minecraft y de DoomForge, también las que comparten caja con un objeto de Epic Fight. Solo desaparece lo que era de Epic Fight. → Tarea 1 (se crea) y Tarea 5 (`old-world-open`).
2. **La barra del jugador y la del servidor no coinciden.** Si el servidor rechaza un dash, la barra vuelve al valor real y el dash se corta. → Tarea 3 (`stamina-refused`).
3. **Un redondeo en la suma de 0,15 por tick** no puede impedir un dash que la barra muestra pagado, ni dejar la barra visible estando llena. → Tarea 2 (`aCrumbOfRoundingStillPays`, `fullAgainIsExactlyTheMaximum`).
4. **Dos defensas a la vez.** Con la Égida arriba en pleno dash, decide la Égida, aunque el dash también pararía el golpe. Borrar solo las llamadas a Epic Fight daría el orden contrario sin ningún error. → Tarea 4 (`DefenseRuleTest`, `defense-order`, `aegis-blow`).
5. **Apagar y encender `combatEnabled` en plena partida.** Apagado, la espada pega como en Minecraft; encendido otra vez, vuelve el combo. → Tarea 5 (`combat-off`).

## Decisiones de este plan (del asistente; se registran como D-063 en la Tarea 6)

- La estamina tiene su propio paquete, `dev.doomforge.stamina`: la usarán la movilidad y, en la Parte 2, la guardia y el crítico.
- Se guarda con el mundo, como la esencia: salir y volver a entrar no la rellena.
- Gastar, y también rechazar, le envía el valor al jugador en el momento; el resto del tiempo, una vez por segundo mientras no esté llena.
- Los núcleos conservan las marcas `LOCKED` y `MOVEMENT_LOCKED`. En esta parte nadie las enciende: las encenderá el aturdido de la Parte 2.
- El dash deja de mirar si el jugador está "bloqueado". Era un estado de Epic Fight.
- Sin el aturdido de Epic Fight, caer o recibir un golpe ya no corta la Lejanía, los hechizos ni el combo. El aturdido propio llega en la Parte 2; aquí no se inventa otro.
- Las etiquetas de daño `doomforge:bypass_dodge` y `doomforge:unblockable` nacen vacías: Epic Fight tampoco traía datos para las suyas.

## Archivos

```
src/main/java/dev/doomforge/
  stamina/core/StaminaTuning.java      nuevo: los tres números
  stamina/core/StaminaState.java       nuevo: cantidad, espera, gastar y recuperar
  stamina/Stamina.java                 nuevo: el dato del jugador, su tick y su envío
  combat/core/Defense.java             nuevo: qué defensa actuó
  combat/core/DefenseRule.java         nuevo: el orden
  combat/server/DefenseListener.java   nuevo: el único escucha de daño entrante
  combat/DamageTags.java               nuevo: las dos etiquetas
  compat/epicfight/**                  se borra
src/main/resources/data/doomforge/tags/damage_type/{bypass_dodge,unblockable}.json   nuevos
src/main/resources/data/doomforge/capabilities/**                                    se borra
src/playtest/java/dev/doomforge/playtest/
  OldWorldScenes.java                  nuevo: crear y abrir el mundo viejo
  StaminaScenes.java                   nuevo
  DefenseScenes.java                   nuevo
```

---

### Tarea 1: guardar un mundo hecho con Epic Fight

Va primero: después de la Tarea 5 ya no se puede crear.

**Archivos:**
- Crear: `src/playtest/java/dev/doomforge/playtest/OldWorldScenes.java`
- Modificar: `build.gradle` (ejecución `playtest`), `Playtest.java` (`start`, `step`, `tick`), `Scene.java`

**Interfaces:**
- Produce: `-Pworld=<carpeta>` en `runPlaytest`; `Scene asLoaded()`; escenas `old-world-make` y `old-world-open`; el mundo guardado en `build/old-world/`.

- [ ] **Paso 1: la opción `-Pworld`.**
  - `build.gradle`, junto a `doomforge.playtest.scenes`: propiedad de sistema `doomforge.playtest.world` con la ruta absoluta de `-Pworld`, o vacía si no se dio.
  - `Playtest.start()`: si no está vacía, después de borrar `saves` copia esa carpeta a `saves/playtest` y la abre con `mc.createWorldOpenFlows().openWorld("playtest", onFail)` en vez de crear un mundo nuevo. `onFail` anota el fallo y termina. La carpeta de origen solo se lee.
  - Si pasan 1200 ticks y no hay mundo, `check("the world opens", false, <clase y título de la pantalla que quedó>)` y termina. Así, una pregunta de Minecraft al abrir aparece en el informe en vez de colgar la prueba.
- [ ] **Paso 2: `Scene asLoaded()`.** Marca una escena para que `step()` no llame a `reset()` antes de ella: `reset()` vacía el inventario y borra las entidades, justo lo que hay que mirar.
- [ ] **Paso 3: qué escenas entran.** `OldWorldScenes.all()` devuelve `old-world-make` solo si `-Pscenes` es exactamente ese nombre. Con `-Pworld`, la partida juega únicamente `old-world-open`. En una partida normal no entra ninguna de las dos.
- [ ] **Paso 4: escena `old-world-make`.** En un solo trabajo del servidor, con los objetos de Epic Fight buscados por su identificador en `BuiltInRegistries.ITEM` (sin importar nada suyo):

| Dónde | Qué |
|---|---|
| Inventario 0 | Espada de hierro con Filo II y el nombre `Vieja` |
| Inventario 1 y 2 | `epicfight:iron_greatsword`, `epicfight:skillbook` |
| Inventario 3 | `doomforge:vesperite_sword` |
| Inventario 4 | Una caja de shulker con 3 diamantes y `epicfight:iron_spear` |
| Pecho | Peto de hierro |
| Cofre a 6 bloques al este del jugador | Espada de diamante, `epicfight:iron_longsword`, 5 panes |
| Al lado del cofre, en Z+1 | Bloque de oro |
| Un husk sin IA, persistente, llamado `Viejo`, 4 bloques al norte | `epicfight:iron_dagger` en la mano |
| Jugador | Efecto `epicfight:stun_immunity` de 10 minutos; al final, justo antes de guardar, la esencia con `new SorceryState(40, 0, null, 0, Vec.ZERO)` |

  Comprueba que los cinco objetos de Epic Fight existen (ninguno es aire) y termina con `server.saveEverything(true, true, true)`.
- [ ] **Paso 5: escena `old-world-open`**, marcada `asLoaded()`. Con el jugador donde quedó, comprueba en el servidor:
  - inventario 0: espada de hierro, nombre `Vieja`, Filo II;
  - inventario 3: espada de vesperita; pecho: peto de hierro;
  - inventario 4: caja de shulker con 3 diamantes;
  - cofre: espada de diamante y 5 panes; bloque de oro en su sitio;
  - el husk `Viejo` está vivo;
  - esencia entre 40 y 90: si se perdiera el dato, nacería llena, en 100;
  - con Ctrl, el jugador avanza más de 2,5 bloques en 14 ticks.
- [ ] **Paso 6: crear el mundo.** `./gradlew runPlaytest -Pscenes=old-world-make`. Esperado: `PLAYTEST PASSED`. Copia `build/playtest/saves/playtest` a `build/old-world`.
- [ ] **Paso 7: abrirlo con Epic Fight todavía puesto.** `./gradlew runPlaytest -Pworld=build/old-world`. Esperado: `PLAYTEST PASSED`. Eso prueba que la escena sirve; cualquier fallo de la Tarea 5 será por quitar Epic Fight.
- [ ] **Paso 8: commit.** `test: keep a world made with Epic Fight to open without it`

`build/old-world` no se sube a git y `./gradlew clean` lo borra: **no uses `clean` hasta cerrar este plan**. Si se pierde, se rehace desde el commit de esta tarea.

---

### Tarea 2: reglas de la estamina (núcleo)

**Archivos:**
- Crear: `src/main/java/dev/doomforge/stamina/core/StaminaTuning.java`, `StaminaState.java`
- Prueba: `src/test/java/dev/doomforge/stamina/core/StaminaStateTest.java`

**Interfaces:**
- Produce:
  - `record StaminaTuning(float max, int regenDelayTicks, float regenPerSecond)` con `static StaminaTuning defaults()` → `(15f, 20, 3f)`
  - `StaminaState(float amount, int regenDelay)`; `static StaminaState full(StaminaTuning)`; `float amount()`; `int regenDelay()`; `boolean spend(float cost, StaminaTuning)`; `void tick(StaminaTuning)`; `void clampTo(StaminaTuning)`
  - `static boolean covers(float amount, float cost)`: si alcanza, con un margen de 0,001

- [ ] **Paso 1: pruebas que fallan.**

```java
class StaminaStateTest {
    static final StaminaTuning T = StaminaTuning.defaults();
    static StaminaState wait(StaminaState s, int ticks) { for (int i = 0; i < ticks; i++) s.tick(T); return s; }

    @Test void startsFull() { assertEquals(15f, StaminaState.full(T).amount()); }
    @Test void spendingTakesTheCost() {
        var s = StaminaState.full(T);
        assertTrue(s.spend(3f, T)); assertEquals(12f, s.amount()); assertEquals(20, s.regenDelay());
    }
    @Test void canSpendTheLastDrop() {
        var s = new StaminaState(3f, 0);
        assertTrue(s.spend(3f, T)); assertEquals(0f, s.amount());
    }
    @Test void refusesWhatItCannotPayAndChangesNothing() {
        var s = new StaminaState(2.9f, 0);
        assertFalse(s.spend(3f, T)); assertEquals(2.9f, s.amount()); assertEquals(0, s.regenDelay());
    }
    @Test void waitsTwentyTicksThenGivesThreePerSecond() {
        var s = StaminaState.full(T); s.spend(9f, T);
        assertEquals(6f, wait(s, 20).amount());
        assertEquals(6.15f, wait(s, 1).amount(), 1e-4);
        assertEquals(9f, wait(s, 19).amount(), 1e-3);
    }
    @Test void spendingAgainStartsTheWaitOver() {
        var s = StaminaState.full(T); s.spend(3f, T); wait(s, 15); s.spend(3f, T);
        assertEquals(9f, wait(s, 20).amount());
    }
    @Test void fullAgainIsExactlyTheMaximum() {
        var s = StaminaState.full(T); s.spend(3f, T);
        assertEquals(15f, wait(s, 200).amount());
    }
    @Test void aCrumbOfRoundingStillPays() {
        var s = new StaminaState(2.9995f, 0);
        assertTrue(s.spend(3f, T)); assertEquals(0f, s.amount());
        assertFalse(StaminaState.covers(2.99f, 3f));
    }
    @Test void aFreeMoveDoesNotStopTheRecovery() {
        var s = new StaminaState(5f, 0);
        assertTrue(s.spend(0f, T)); assertEquals(0, s.regenDelay());
    }
    @Test void cleansBadValues() {
        assertEquals(0f, new StaminaState(Float.NaN, -4).amount());
        assertEquals(0, new StaminaState(Float.NaN, -4).regenDelay());
        assertEquals(0f, new StaminaState(-5f, 0).amount());
        var s = new StaminaState(99f, 0); s.clampTo(T); assertEquals(15f, s.amount());
    }
}
```

- [ ] **Paso 2:** `./gradlew test --tests "*StaminaStateTest"`. Esperado: no compila, faltan `StaminaState` y `StaminaTuning`.
- [ ] **Paso 3:** implementar las dos clases con las firmas de arriba.
- [ ] **Paso 4:** la misma orden. Esperado: 10 pruebas en verde.
- [ ] **Paso 5: commit.** `feat: add the stamina rules`

---

### Tarea 3: la estamina propia en el juego

Epic Fight sigue instalado, pero la movilidad ya no usa la suya.

**Archivos:**
- Crear: `src/main/java/dev/doomforge/stamina/Stamina.java`, `src/playtest/java/dev/doomforge/playtest/StaminaScenes.java`
- Modificar: `DoomForge.java`, `config/ServerConfig.java`, `config/ClientConfig.java`, `mobility/FactsReader.java`, `mobility/server/ServerMobility.java`, `mobility/client/ClientMobility.java`, `mobility/client/StaminaHud.java`, `mobility/core/{MobilityFacts,MobilityRules,MobilityTuning,StaminaBar}.java`, `sorcery/client/EssenceHud.java`, `command/DebugCommand.java`
- Pruebas: `mobility/core/{TestFixtures,MobilityRulesTest,MobilityServiceTest,StaminaBarTest}.java`, `Playtest.java`, `Scenes.java`

**Interfaces:**
- Consume: `StaminaState`, `StaminaTuning` (Tarea 2)
- Produce:
  - `Stamina.REGISTRY`; `Stamina.STATE`; `static StaminaState state(Player)`; `static boolean spend(ServerPlayer, float)`; `static void sync(ServerPlayer)`; `static void onPlayerTick(PlayerTickEvent.Post)`
  - `ServerConfig.stamina() : StaminaTuning`
  - `ClientConfig.showStaminaBar() : boolean`
  - `StaminaBar.visible(boolean optionOn, float stamina, float max)`
  - `MobilityFacts(Set<Flag> flags, float stamina, long gameTime)`

- [ ] **Paso 1: pruebas que fallan.**
  - `StaminaBarTest`: `visible` con tres argumentos; borrar `hiddenInBattleMode`; `hiddenWithoutPatch` pasa a llamarse `hiddenWithoutAMaximum`.
  - `TestFixtures.facts` sin multiplicador. En `MobilityRulesTest`, `costIsScaledByMultiplier` se reemplaza por las dos de abajo. En `MobilityServiceTest`, la prueba que usa `1.5f` se reescribe para que el puerto reciba el costo tal cual: 2 el doble salto, 3 el dash.

```java
@Test void costIsTheTunedOne() {
    assertEquals(NO_STAMINA, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(1.9f, 100), T, SERVER).reason());
    assertEquals(2f, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(2f, 100), T, SERVER).staminaCost());
}
@Test void aCrumbOfRoundingDoesNotRefuseTheDash() {
    assertTrue(MobilityRules.decide(DASH, airborne(5), facts(2.9995f, 100), T, SERVER).accepted());
}
```

- [ ] **Paso 2:** `./gradlew test`. Esperado: no compila por las firmas nuevas.
- [ ] **Paso 3: núcleos.** Quitar `costMultiplier`; la regla 8 de `MobilityRules` usa `StaminaState.covers`. El proyecto vuelve a compilar al terminar el paso 5; ahí, `./gradlew test` en verde.
- [ ] **Paso 4: `Stamina`.**
  - El dato: registrado como `stamina`, construido igual que `SorceryAttachments.STATE`: se guarda (`amount`, `regen_delay`, campos tolerantes con valor por defecto 15 y 0), se envía solo a su dueño, no se copia al morir, nace con `StaminaState.full(ServerConfig.stamina())`.
  - `onPlayerTick`: como `SorceryTicker`. Avanza en los dos lados; en el cliente, solo el jugador propio. El servidor envía cada 20 ticks mientras no esté llena, una vez al llenarse y en el tick 20 de vida del jugador.
  - `spend`: gasta y, si pudo, envía. `sync`: solo envía.
  - **Trampa:** cada envío reemplaza el objeto del cliente. Nadie lo guarda entre ticks; siempre `Stamina.state(player)`.
- [ ] **Paso 5: conectar.**
  - `DoomForge`: registrar `Stamina.REGISTRY` y `Stamina::onPlayerTick`.
  - `ServerConfig`, sección `combat`: `staminaMax` (15; de 1 a 100), `staminaRegenDelayTicks` (20; de 0 a 200), `staminaRegenPerSecond` (3; de 0 a 100). El comentario de `doubleJumpCost` deja de nombrar a Epic Fight.
  - `FactsReader`: la estamina sale de `Stamina.state(player).amount()`.
  - `ServerMobility`: el puerto es `amount -> Stamina.spend(player, amount)`. En la rama de rechazo, `Stamina.sync(player)` antes de enviar el rechazo.
  - `ClientMobility.tryMove`: al aceptar, `Stamina.state(player).spend(decision.staminaCost(), ServerConfig.stamina())`, para que la barra baje al instante.
  - `ClientConfig`: `showStaminaOutsideBattleMode` pasa a `showStaminaBar`, activado; comentario "Show the stamina bar while stamina is not full."
  - `StaminaHud` y `EssenceHud`: estamina propia y máximo de `ServerConfig.stamina().max()`.
  - `DebugCommand`: `status` imprime `stamina=%.2f/%.2f regenDelay=%d lastLanding=%d now=%d`; `drain` usa `Stamina.spend`.
- [ ] **Paso 6: modo de pruebas.** `Playtest.reset()` llena la estamina con `p.setData(Stamina.STATE, StaminaState.full(ServerConfig.stamina()))` y `p.syncData`. `Playtest` suma `float stamina()`, gemela de `essence()`.
- [ ] **Paso 7: escenas** en `StaminaScenes` (y añadirla a la lista de `Playtest.start`):

| Escena | Qué hace | Qué comprueba |
|---|---|---|
| `stamina-dash` | Ctrl en 0; capturas en 2, 15, 30 y 45 | Cliente en 12 en el tick 1; servidor en 12 en el 15; servidor entre 12,1 y 14,9 en el 30; 15 en los dos lados en el 60 |
| `stamina-empty` | En -10, `Stamina.spend(p, 13f)` en el servidor: queda en 2, lo envía y arranca la espera. Ctrl en 0; captura en 3 | En el tick 0 el cliente marca 2. A los 8 ticks se movió menos de 0,3 bloques, no hay gesto y la estamina sigue en 2 |
| `stamina-refused` | En 0, en el mismo paso y justo antes de Ctrl, `Stamina.state(p).spend(14f, ServerConfig.stamina())` en el servidor: queda en 1 sin que el cliente lo sepa | En el tick 1 el cliente sí empezó el dash: hay gesto y marca 12. En el 8 marca 1 y el gesto terminó |
| `stamina-jump` | Salto en 0, otro en 8 | El doble salto deja 13 en el servidor |
| `stamina-armor` | Armadura de netherita completa; Ctrl en 0 | El dash cuesta 3, igual que sin armadura |

  En `stamina-refused` no uses `setData`: NeoForge lo envía solo, el cliente rechazaría el dash por su cuenta y no se probaría nada.

  En `death` (`Scenes`): antes de morir deja la estamina en 0; al reaparecer comprueba 15 en los dos lados.
- [ ] **Paso 8:** `./gradlew build` y `./gradlew runPlaytest -Pscenes=stamina,dash,double-jump,bars,death,flow`. Esperado: `BUILD SUCCESSFUL`, `PLAYTEST PASSED`. Mira las láminas de `stamina-dash` y `bars`: una sola barra azul, que baja y desaparece al llenarse, sin tapar la verde.
- [ ] **Paso 9:** `runServer` hasta `Done (` (cómo: plan de la Etapa 1, "Cómo arranca un agente el servidor").
- [ ] **Paso 10: commit.** `feat: give players their own stamina`

---

### Tarea 4: un solo punto de defensas

**Archivos:**
- Crear: `combat/core/Defense.java`, `combat/core/DefenseRule.java`, `combat/server/DefenseListener.java`, `combat/DamageTags.java`, las dos etiquetas JSON, `src/playtest/java/dev/doomforge/playtest/DefenseScenes.java`
- Modificar: `DoomForge.java`, `mobility/server/DashInvulnerability.java`, `mobility/core/IFrames.java`, `sorcery/server/{AegisDefense,ServerFarness}.java`, `Playtest.java` (lista de escenas)
- Pruebas: `src/test/java/dev/doomforge/combat/core/DefenseRuleTest.java`, `mobility/core/IFramesTest.java`

**Interfaces:**
- Produce:
  - `enum Defense { NONE, FARNESS, AEGIS, DASH }`
  - `static Defense DefenseRule.first(boolean farness, boolean aegis, boolean dash)`
  - `static Defense DefenseListener.choose(LivingEntity, DamageSource)`: sin efectos; `NONE` para quien no sea `ServerPlayer`
  - `static void DefenseListener.onIncomingDamage(LivingIncomingDamageEvent)`
  - `DamageTags.BYPASS_DODGE`, `DamageTags.UNBLOCKABLE` (`TagKey<DamageType>`)
  - `static boolean stops(ServerPlayer, DamageSource)` y `static void showBlock(ServerPlayer, DamageSource)` en `ServerFarness` y en `AegisDefense`, en lugar de `tryBlock`
  - `IFrames.blocks(boolean inWindow, HitFacts hit)`

- [ ] **Paso 1: pruebas que fallan.**

```java
class DefenseRuleTest {
    @Test void farnessGoesFirst() { assertEquals(FARNESS, DefenseRule.first(true, true, true)); }
    @Test void aegisGoesBeforeTheDash() { assertEquals(AEGIS, DefenseRule.first(false, true, true)); }
    @Test void theDashIsLast() { assertEquals(DASH, DefenseRule.first(false, false, true)); }
    @Test void withNothingUpTheHitLands() { assertEquals(NONE, DefenseRule.first(false, false, false)); }
}
```

  En `IFramesTest`: `blocks` con dos argumentos; borrar `nothingWhileAttacking`; `sameExclusionsAsEpicFightDodge` pasa a `leavesTheseHitsAlone`.
- [ ] **Paso 2:** `./gradlew test`. Esperado: no compila.
- [ ] **Paso 3: implementar.**
  - `tryBlock` se parte en dos: `stops` decide sin efectos y `showBlock` dibuja la señal. Así, una defensa que no fue elegida no suena ni se ve.
  - `onIncomingDamage`: elige, llama al `showBlock` de la elegida (el dash no tiene) y cancela si no es `NONE`.
  - `DashInvulnerability` usa `DamageTags.BYPASS_DODGE`. `AegisDefense.unblockable` usa las dos etiquetas propias.
  - Se borran los tres `onIncomingDamage` viejos.
  - Los dos JSON: `{ "replace": false, "values": [] }`.
- [ ] **Paso 4: `DoomForge`.** Un solo registro, `NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, DefenseListener::onIncomingDamage)`, en lugar de `registerDodgeWindow`, los dos `registerIncomingFilter` y los tres escuchas `LOWEST`. Los demás registros de Lejanía y Égida (proyectiles, ticks, explosión, ataque, disparo, salida, dimensión, seguimiento) se quedan igual.
- [ ] **Paso 5: escena `defense-order`** en `DefenseScenes`. Un husk sin IA delante y otro detrás. Todo dentro de un mismo trabajo del servidor, para que ningún tick cambie el estado; el dash se enciende con `MobilityAttachments.state(p).record(...)`, la Égida con `startAegis` hacia el frente y la Lejanía con `raiseFarness` más su dato `FARNESS`. Cada fila comprueba `choose` y que `p.hurt(mobAttack, 4)` devuelve lo esperado:

| Arriba | Golpe desde | Elige | `hurt` |
|---|---|---|---|
| Lejanía, Égida y dash | delante | `FARNESS` | `false` |
| Égida y dash | delante | `AEGIS` | `false` |
| Égida y dash | detrás | `DASH` | `false` |
| Égida | detrás | `NONE` | `true` |

  Escena `aegis-blow`: en tercera persona, husk sin IA a 2 bloques delante; Égida en 0; en 4, `husk.doHurtTarget(p)` en el servidor; capturas en 5, 6, 7 y 9. Comprueba que devolvió `false` y que la vida sigue en 20. Hace falta porque la escena `aegis` usa una flecha, y esa señal la dibuja `AegisDeflection`, que esta tarea no toca.

  Además, en `defense-order`: las dos etiquetas existen en el registro de tipos de daño, y `choose(husk, ...)` da `NONE`.
- [ ] **Paso 6:** `./gradlew build` y `./gradlew runPlaytest -Pscenes=defense,aegis,farness,dash`. Esperado: `BUILD SUCCESSFUL`, `PLAYTEST PASSED`. En la lámina de `aegis-blow` se ve la señal del bloqueo delante del jugador; en la de `farness-explosion`, la onda de la Lejanía.
- [ ] **Paso 7:** `runServer` hasta `Done (`.
- [ ] **Paso 8: commit.** `refactor: decide every defence in one place`

---

### Tarea 5: quitar Epic Fight

**Archivos:**
- Borrar: `src/main/java/dev/doomforge/compat/`, `src/main/resources/data/doomforge/capabilities/`
- Modificar: `DoomForge.java`, `combat/CombatFacts.java`, `sorcery/SorceryFacts.java`, `mobility/FactsReader.java`, `mobility/client/ClientMobility.java`, `mobility/core/{Flag,RejectReason,MobilityRules,MobilityTuning,AirControl}.java`, `config/ServerConfig.java`, `build.gradle`, `gradle.properties`, `src/main/templates/META-INF/neoforge.mods.toml`, `Scenes.java`, `NewSpellScenes.java`, `OldWorldScenes.java`
- Solo comentarios: `combat/client/ClientCombat.java`, `mobility/core/IFrames.java`, `sorcery/{AegisDeflection,SorceryDamage}.java`, y lo que encuentre la búsqueda del paso 5
- Pruebas: `mobility/core/{MobilityRulesTest,AirControlTest}.java`

**Interfaces:**
- Consume: `build/old-world` y `-Pworld` (Tarea 1)
- Produce: `MobilityTuning` sin su primer campo, `requireBattleMode`; `Flag` sin `BATTLE_MODE` ni `NATIVE_AIR_JUMP`; `RejectReason` sin `WRONG_MODE`

- [ ] **Paso 0 [Persona]:** el dueño confirma que tiene una copia de `run/saves` fuera del repositorio. Sin esa confirmación no se hace esta tarea: desde aquí, abrir su mundo con `runClient` borra para siempre lo que era de Epic Fight.
- [ ] **Paso 1: pruebas de los núcleos.** Borrar `battleModeRequirement` y la aserción de `withRequireBattleMode` en `AirControlTest`; quitar `NATIVE_AIR_JUMP` de `doubleJumpYieldsToOtherAirJumpSources`; quitar el primer argumento del `new MobilityTuning(...)` de `serverGroundCooldownHasSlack`. `rejectsWhenLocked` se queda.
- [ ] **Paso 2: `combat-off` y las escenas de Epic Fight.** Borrar `epicfight-quiet`. `combat-off` pasa a: espada de hierro y un husk sin IA a 2,3 bloques; apagar `combatEnabled`; clic en 0; en el tick 5 el husk perdió vida y el combo no está activo; encenderlo; clic en 30; en el 33 el combo está activo. Borrar `old-world-make`: sus objetos ya no existen.
  En `farness-fall` (`NewSpellScenes`), la comprobación "and the stun of it breaks the spell" pasa a ser que la Lejanía **sigue arriba** (`FarnessField.isUp(p)`), con el texto "and Farness stays up". La derribaba el aturdido de caída de Epic Fight. La caída sigue haciendo daño.
- [ ] **Paso 3: código.**
  - Borrar el puente, los silenciadores y sus registros en `DoomForge`.
  - Borrar `requireBattleMode` de la configuración y de `MobilityTuning`, y las reglas que lo usan en `MobilityRules` (regla 3) y `AirControl`. Renumerar los comentarios de `MobilityRules`: quedan siete reglas.
  - `CombatFacts`, `SorceryFacts` y `FactsReader` dejan de leer el bloqueo. Las marcas `LOCKED` y `MOVEMENT_LOCKED` se quedan, con el comentario "Nothing sets it until stuns exist."
  - `ClientMobility`: `player.getYRot()` en lugar de `forwardYaw`; el corte del dash mira `facts.has(Flag.MOVEMENT_LOCKED)`.
- [ ] **Paso 4: dependencia.** Quitar de `build.gradle` el repositorio de Modrinth (solo servía para esto), el `implementation` y `epicfight_version_range`; de `gradle.properties`, las dos propiedades; del toml, el bloque de dependencia. La descripción del toml queda: `DoomForge: souls-like fights won with movement, sword and magic.`
- [ ] **Paso 5: no queda rastro.** `grep -rliE "yesman|epic.?fight" src build.gradle gradle.properties`. Esperado: no imprime nada. Los comentarios que lo nombraban se reescriben diciendo qué hace el código hoy.
- [ ] **Paso 6:** `./gradlew build`. Esperado: `BUILD SUCCESSFUL`.
- [ ] **Paso 7: el mundo viejo.** `./gradlew runPlaytest -Pworld=build/old-world`. Esperado: `PLAYTEST PASSED`. Revisa `build/playtest/logs/latest.log`: son normales los avisos de objetos, atributos o datos `epicfight:` desconocidos; no lo es una excepción que corte la carga. Anota qué desaparece.
  - Si se pierde algo que **no** era de Epic Fight, para: no se arregla debilitando la comprobación. Es una pregunta para el dueño antes de seguir, porque sus mundos correrían la misma suerte.
- [ ] **Paso 8: servidor.** `run/world` es el mundo del servidor de pruebas y también se creó con Epic Fight: cópialo a `build/server-world-before` y luego `runServer` hasta `Done (`.
- [ ] **Paso 9: partida completa.** `./gradlew runPlaytest` en segundo plano. Esperado: `PLAYTEST PASSED`. Un fallo se investiga con superpowers:systematic-debugging; no se relaja una comprobación sin escribir por qué. Mira **todas** las láminas. Lo que cambia a propósito: los enemigos ya no llevan contorno, flecha ni barra de vida, y se mueven y pegan como en Minecraft; el jugador ya no queda aturdido al caer ni al recibir golpes. Lo que no puede cambiar: el cuerpo, la mano, la espada y las armaduras del jugador.
- [ ] **Paso 10: commit.** `feat!: drop Epic Fight`

---

### Tarea 6: documentos y cierre

**Archivos:** `AGENTS.md`, `CLAUDE.md`, `docs/context/{README,project-brief,tech-stack,epicfight-integration,decisions,roadmap,worklog}.md`, `docs/context/pruebas-{combate-paso-1,cuerpo-hechizos-equipo,etapa-2a}.md`; crear `docs/context/pruebas-peleas-parte-1.md`; un aviso al principio de cuatro diseños de `docs/superpowers/specs/`: `2026-12-19-doomforge-design.md`, `2026-12-20-hechiceria-design.md`, `2026-12-20-etapa-2-design.md`, `2026-12-21-combate-propio-design.md`

- [ ] **Paso 1: `AGENTS.md`.**
  - Qué es: "un mod de Minecraft Java 1.21.1 para NeoForge, con peleas estilo souls que se ganan con movimiento, espada y magia". Ya no es un complemento.
  - Regla 1: "**Sin Epic Fight.** El mod no depende de él (D-045, D-063). Nada lo importa ni lo declara."
  - Regla 2: quitar `yesman.*` de la frase.
  - Regla 4: "**Confirma antes de usar.** Cada llamada a Minecraft o NeoForge se comprueba contra `build/moddev/artifacts/neoforge-21.1.268-sources.jar`."
  - Regla 5: "**No copies recursos de otros mods ni juegos.**"
  - Regla 6: quitar Epic Fight de la lista.
  - Comprobaciones: la primera pasa a ser la búsqueda del paso 5 de la Tarea 5; `yesman` sale de las otras dos.
  - Tablas: fuera la fila "Tocar cualquier cosa de Epic Fight"; la de confirmar datos suyos pasa a "Al confirmar o desmentir un dato de Minecraft o NeoForge" → `tech-stack.md`, "Comprobado en el workspace". La etiqueta "coincide con el sources.jar" se define contra las fuentes de NeoForge 21.1.268. Documentar `-Pworld=<carpeta>` junto a `-Pscenes`, y los archivos de escenas nuevos.
- [ ] **Paso 2: `CLAUDE.md`.** La nota "Leer el código de Epic Fight" pasa a explicar cómo sacar un archivo del jar de fuentes de NeoForge con el `tar.exe` de Windows.
- [ ] **Paso 3: contexto.**
  - `project-brief.md`: la frase inicial, los pilares, "Para quién", "Qué no es" y el glosario, sin Epic Fight. Entradas nuevas del glosario: Estamina, Esencia.
  - `tech-stack.md`: fuera las filas, la sección y las frases sueltas sobre Epic Fight (hay en las secciones de mixins, de APIs y de pruebas); el mínimo de NeoForge explica de dónde viene; en "Comprobado", lo de esta parte con su fecha.
  - `epicfight-integration.md`: antes de archivarlo, copiar a "Comprobado" de `tech-stack.md`, con su fecha y su nivel de certeza, las dos entradas que siguen valiendo: cómo retocar animaciones sin reiniciar (`processResources` y F3+T) y la lista de APIs de NeoForge comprobadas. Después, primera línea: "**Histórico.** DoomForge dejó de usar Epic Fight (D-063). Lo que sigue valiendo de NeoForge y Minecraft está en `tech-stack.md`." Lo demás no se toca.
  - `README.md`: el mapa, el orden de lectura y "Cómo usarlos", que manda anotar y buscar en `epicfight-integration.md`: ahora es `tech-stack.md`.
  - Los cuatro diseños, bajo su encabezado: "> **Desde D-063 el mod no usa Epic Fight.** Lo que este documento dice de su puente, su estamina, su modo batalla o su bloqueo de movimiento ya no aplica. Las etiquetas son `doomforge:bypass_dodge` y `doomforge:unblockable`; las defensas se deciden en `DefenseListener`." En el del combate propio, además, los pasos 2 y 3 hechos y la sección 15 terminada. El resto del texto no se toca.
- [ ] **Paso 4: decisiones.** D-063 con la fecha del día: Epic Fight fuera, las decisiones de este plan y lo que se perdió del mundo viejo. En la tabla: D-002, D-007, D-013 y D-023 pasan a "Reemplazada por D-063" o "Modificada por D-063" según lo que quede en pie; en D-055, la tecla Y ya es solo de la Convergencia y el aturdido ya no corta la Lejanía; D-041 pasa a "Modificada por D-063": las etiquetas son `doomforge:bypass_dodge` y `doomforge:unblockable`, que reúne `unblockable` y `guard_puncture`; el resto de su regla no cambia.
- [ ] **Paso 5: listas de prueba.** Tachar en las tres viejas lo que hablaba de Epic Fight. La nueva, para el dueño, solo con lo que un agente no puede juzgar:
  - si la estamina se siente bien al encadenar dashes. Antes esperaba 1,5 segundos y se llenaba cada vez más rápido; ahora espera 1 segundo y sube pareja: el primer dash vuelve antes y la barra llena tarda más. La armadura pesada ya no encarece los movimientos. Si se siente lenta, se sube `staminaRegenPerSecond`;
  - si se extraña algo de lo que se fue: el contorno de los enemigos, sus animaciones, la rueda de gestos;
  - abrir **una copia** de su mundo y ver que todo está. Las armas y los libros de Epic Fight desaparecen.
- [ ] **Paso 6: hoja de ruta y bitácora.** La Parte 1 hecha; sigue el plan de la Parte 2. En la hoja de ruta, quitar el bloqueo de la rueda de gestos, el riesgo sobre la línea 1.21.1 de Epic Fight y la mención a su exportador, y poner al día la fila "Combate propio".
- [ ] **Paso 7: comprobación final.** `./gradlew build` y las cuatro búsquedas de `AGENTS.md`. Esperado: todo limpio. Además, `grep -rniE "epic.?fight|yesman" AGENTS.md CLAUDE.md docs/context/{README,project-brief,tech-stack,roadmap}.md`: cada línea que quede habla de Epic Fight en pasado.
- [ ] **Paso 8: commit.** `docs: close part 1 of the fights stage`

---

## Lo que esta parte no hace

Guardia, parry, aturdido, crítico y enemigos que avisan (Parte 2). Tampoco crea ya el punto único para preguntar qué habilidades tiene el jugador: hoy no hay nada que preguntar, y nace con la guardia en la Parte 2.

## Riesgos

- **El mundo del dueño.** Antes de abrirlo con esta versión, hace una copia de `run/saves`. El plan no lo abre.
- **Algo que Epic Fight hacía sin que lo supiéramos.** Por eso la partida completa y las láminas van justo después de quitarlo, en la misma tarea.
- **Volver atrás.** Cada tarea es un commit; deshacer la Tarea 5 devuelve Epic Fight con la estamina propia funcionando.
