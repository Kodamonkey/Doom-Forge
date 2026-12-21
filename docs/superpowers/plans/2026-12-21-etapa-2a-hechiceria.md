# Etapa 2, Parte 2a (Hechicería): plan de implementación

> **Para agentes:** con Claude Code, usar `superpowers:subagent-driven-development` o `superpowers:executing-plans`. Con otro agente, ejecutar tarea por tarea, en orden, y detenerse en cada paso **[Persona]**. Los pasos usan casillas (`- [ ]`) para marcar avance; el estado que manda es la tabla de `docs/context/roadmap.md`.

**Meta:** el jugador lanza tres hechizos desde la mano (Descarga arcana, Égida, Repulsión) con una energía propia, la esencia arcana, con el servidor como autoridad.

**Arquitectura:** las reglas (esencia, recargas, carga de la Descarga, cono de la Égida, empujón) viven en el núcleo puro `dev.doomforge.sorcery.core`, con pruebas. La esencia es un dato adjunto al jugador que NeoForge guarda y sincroniza con su dueño. El cliente comprueba las reglas para responder al instante y pide el hechizo; el servidor vuelve a comprobar, cobra, ejecuta y sincroniza. El efecto de cada hechizo vive en el servidor y acepta cualquier `LivingEntity` como lanzador, para que el Arcanista (Parte 2d) lo reutilice.

**Tecnología:** Java 21, NeoForge 21.1.268, Epic Fight 21.17.3.1, JUnit 5. Igual que la Etapa 1 (`docs/context/tech-stack.md`).

**Diseño:** `docs/superpowers/specs/2026-12-20-hechiceria-design.md` (los hechizos y sus números) y `docs/superpowers/specs/2026-12-20-etapa-2-design.md`, sección 6 (añadidos para la Etapa 2). Quien ejecute lee ambos.

**Contexto obligatorio antes de empezar:** `AGENTS.md`, `docs/context/epicfight-integration.md` y, de `docs/context/research/2026-12-20-etapa-2.md`, los temas `essence-sync-hud` y `deflect-and-projectile` (primero sus "Correcciones del verificador").

## Antes de la Tarea 1

- El dueño aprobó el diseño (D-037, D-038). Al empezar: Etapa 2 en `roadmap.md` a "En curso (Parte 2a)".
- Crear la rama `etapa-2a-hechiceria` desde `main`. Nada se sube a GitHub sin que el dueño lo pida.
- **Modo de juego en las pruebas manuales:** supervivencia con trucos activados, salvo donde un paso diga otra cosa.

## Restricciones globales

- Todas las de la Etapa 1 siguen valiendo: `mod_id=doomforge`, versiones fijadas de `tech-stack.md`, reglas 1 a 9 de `AGENTS.md`, sin mixins, ningún archivo de Epic Fight en el proyecto, código y commits en inglés y documentación en español.
- Paquetes nuevos: `dev.doomforge.sorcery.core` (puro: ni `net.minecraft`, ni `net.neoforged`, ni `yesman`, ni `com.mojang`), `dev.doomforge.sorcery` (común), `dev.doomforge.sorcery.net`, `dev.doomforge.sorcery.server`, `dev.doomforge.sorcery.client`.
- Lo que toca Epic Fight va en `dev.doomforge.compat.epicfight.EpicFightBridge`. Cada constante o método nuevo de Epic Fight se confirma con `javap` contra el jar de 21.17.3.1 (comandos en `epicfight-integration.md`).
- El manejador de red de cliente se registra con una **lambda**, no con una referencia a método (D-028).
- Números iniciales, todos configurables en la sección `sorcery` de `doomforge-server.toml`: esencia máxima 100 (10–1000), recarga 4 por segundo (0–100), pausa 30 ticks (0–200). Descarga: costo 15 a 35, daño 5 a 12, carga completa 20 ticks, cancelación al pasar de 60 ticks, recarga 10 ticks, velocidad 2,5 bloques por tick, alcance 40. Égida: costo 25, duración 20 ticks, recarga 80 ticks, cono de 120°. Repulsión: costo 30, recarga 120 ticks, radio 5, empujón 1,5 en horizontal y 0,4 hacia arriba, daño 2. Tolerancia de puntería: 60°.
- Teclas por defecto: V (Descarga), B (Égida), N (Repulsión), en la categoría "DoomForge: hechicería".
- Colores: verde arcano. La barra de esencia es verde (`0xFF3DDC84`).
- **El orden de `Spell` no cambia nunca; solo se añaden valores al final** (la Parte 2b añade `ARCANE_EDGE`). Viaja por la red como ordinal y se guarda en disco por posición.
- Al terminar cada tarea: su fila en `docs/context/roadmap.md` pasa a "Hecha", y el commit incluye `docs/context`. Un commit por tarea.

## Foco de revisión

Lo que el diseño implica y que ninguna prueba cubriría sin pedirlo. Cada línea tiene su prueba en la tarea que dueña del código.

1. **Mensaje de red malformado o repetido.** Puntería con NaN, infinito o largo cero; `chargeTicks` negativo o enorme; ordinales fuera de rango; `START_CHARGE` de un hechizo que no es la Descarga; pedidos en cada tick. Se espera: el servidor no lanza excepciones, usa su propia mirada, limita la carga al tiempo real e ignora lo demás. Pruebas: `AimCheckTest.nonFiniteFallsBackToServerLook`, `BoltMathTest.effectiveChargeClampsGarbage` (Tareas 1 y 2); recarga en `CastRulesTest.rejectsOnCooldown`.
2. **Datos guardados viejos o raros.** Un archivo de jugador con esencia NaN o mayor que un máximo nuevo, o con una lista de recargas de otro largo (cuando la Parte 2b añada un hechizo). Se espera: se corrige al cargar, sin perder el resto. Pruebas: `SorceryStateTest.constructorSanitizes`, `SorceryStateTest.clampToLowersEssence` (Tarea 1).
3. **La Égida contra uno mismo.** Daño causado por el propio jugador y proyectiles que ya son suyos (uno que acaba de devolver). Se espera: ni bloqueo ni rebote. Prueba: `AegisRuleTest.ignoresSelfInflicted` (Tarea 2) y, en la Tarea 6, el chequeo de dueño en `AegisDeflection`.
4. **Repulsión con un ser justo encima o en el mismo punto.** Se espera un empujón válido hacia donde mira el lanzador, nunca NaN. Pruebas: `RepulsionMathTest.targetStraightAboveUsesFacing`, `RepulsionMathTest.noDirectionPushesUpOnly` (Tarea 2).
5. **Lanzar en un estado que no corresponde.** Muerto, espectador, durmiendo, en medio de un ataque de Epic Fight, comiendo, o con la hechicería desactivada. Se espera rechazo con el motivo correcto y sin cobrar. Pruebas: `CastRulesTest.checksInOrder`, `SorceryServiceTest.rejectionChangesNothing` (Tarea 1).

---

## Estructura de archivos

```
src/main/java/dev/doomforge/
  DoomForge.java                                  + registros y oyentes de la hechicería (Tareas 3 a 6)
  config/ServerConfig.java                        + sección sorcery -> SorceryTuning (Tarea 3)
  config/ClientConfig.java                        + hud.showEssenceBar (Tarea 3)
  command/DebugCommand.java                       + essence status|set, cast (Tareas 3 y 4)
  compat/epicfight/EpicFightBridge.java           + isUnblockable, registerIncomingFilter (Tarea 6)
  sorcery/core/                                   PURO (Tareas 1 y 2)
    Spell  CastFlag  CastReject  CastDecision  SorceryTuning  SorceryState  CastRules  SorceryService
    BoltMath  Vec  AimCheck  AegisRule  AegisHit  RepulsionMath  EssenceBar
  sorcery/SorceryAttachments.java                 esencia (guardada y sincronizada) y marca de carga (Tarea 3)
  sorcery/SorceryTicker.java                      recarga en ambos lados; sincroniza desde el servidor (Tarea 3)
  sorcery/SorceryFacts.java                       Player -> Set<CastFlag> (Tarea 3)
  sorcery/SorceryDamage.java                      tipos de daño arcane y arcane_bolt (Tarea 4)
  sorcery/SorceryEntities.java                    registro de ArcaneBolt (Tarea 5)
  sorcery/ArcaneBolt.java                         proyectil sin gravedad (Tarea 5)
  sorcery/AegisDeflection.java                    rebote de proyectiles, en ambos lados (Tarea 6)
  sorcery/net/SorceryAction  SorceryRequestPayload  SorceryRejectedPayload  SorceryNetwork   (Tarea 4)
  sorcery/server/ServerSorcery.java               autoridad: decide, cobra, ejecuta, sincroniza (Tarea 4)
  sorcery/server/SpellEffects.java                fireBolt, raiseAegis, repulse (cualquier LivingEntity) (Tareas 4 a 6)
  sorcery/server/AegisDefense.java                bloqueo de daño (Tarea 6)
  sorcery/client/SorceryKeys.java                 V, B, N (Tarea 4)
  sorcery/client/ClientSorcery.java               teclas, carga, comprobación previa, envío (Tareas 4 y 5)
  sorcery/client/EssenceHud.java                  barra verde (Tarea 3)
  sorcery/client/SorceryRenderers.java            NoopRenderer del proyectil (Tarea 5)
src/main/resources/
  data/doomforge/damage_type/arcane.json, arcane_bolt.json                         (Tarea 4)
  data/minecraft/tags/damage_type/is_projectile.json                               (Tarea 4)
  data/neoforge/tags/damage_type/is_magic.json                                     (Tarea 4)
  assets/doomforge/lang/en_us.json, es_es.json    + teclas, categoría, muertes, entidad
src/test/java/dev/doomforge/sorcery/core/         una clase de prueba por clase del núcleo
```

---

### Tarea 1: Núcleo de esencia, reglas y Descarga

**Archivos:**
- Crear en `src/main/java/dev/doomforge/sorcery/core/`: `Spell.java`, `CastFlag.java`, `CastReject.java`, `CastDecision.java`, `SorceryTuning.java`, `SorceryState.java`, `CastRules.java`, `SorceryService.java`, `BoltMath.java`, y `Vec.java` (lo necesita `SorceryState`; sus pruebas van en la Tarea 2).
- Pruebas: `src/test/java/dev/doomforge/sorcery/core/SorceryStateTest.java`, `CastRulesTest.java`, `SorceryServiceTest.java`, `BoltMathTest.java`.

**Interfaces:**
- Produce:
  - `enum Spell { BOLT, AEGIS, REPULSION }`
  - `enum CastFlag { BAD_STATE, LOCKED, USING_ITEM }`
  - `enum CastReject { DISABLED, BAD_STATE, BUSY, COOLDOWN, NO_ESSENCE }`
  - `record CastDecision(boolean accepted, CastReject reason, float cost)` con `static accept(float)` y `static reject(CastReject)`.
  - `record Vec(double x, double y, double z)` con `ZERO`, `dot(Vec)`, `length()`, `normalized()` (devuelve `ZERO` si el largo es menor que 1e-6 o no es finito), `isFinite()`, `horizontal()` (y = 0), `subtract(Vec)`, `scale(double)`.
  - `record SorceryTuning(boolean enabled, float maxEssence, float regenPerSecond, int regenDelayTicks, float boltMinCost, float boltMaxCost, float boltMinDamage, float boltMaxDamage, int boltChargeTicks, int boltCancelTicks, int boltCooldownTicks, double boltSpeed, double boltRange, float aegisCost, int aegisTicks, int aegisCooldownTicks, double aegisConeDegrees, float repulsionCost, int repulsionCooldownTicks, double repulsionRadius, double repulsionHorizontal, double repulsionVertical, float repulsionDamage, double aimToleranceDegrees, int chargeSlackTicks)` con `static defaults()` = `(true, 100, 4, 30, 15, 35, 5, 12, 20, 60, 10, 2.5, 40, 25, 20, 80, 120, 30, 120, 5, 1.5, 0.4, 2, 60, 2)`, `float cost(Spell, int chargeTicks)`, `int cooldownTicks(Spell)`, `withEnabled(boolean)`, `withMaxEssence(float)`.
  - `final class SorceryState`: constructor `(float essence, int regenDelay, int[] cooldowns, int aegisTicks, Vec aegisFacing)`; `static full(SorceryTuning)`; lectores `essence()`, `regenDelay()`, `cooldown(Spell)`, `cooldownsCopy()`, `aegisTicks()`, `aegisActive()`, `aegisFacing()`; `tick(SorceryTuning)`, `record(Spell, float cost, SorceryTuning)`, `startAegis(Vec facing, SorceryTuning)`, `clampTo(SorceryTuning)`, `setEssence(float)`.
  - `CastRules.decide(Spell spell, int chargeTicks, SorceryState state, Set<CastFlag> flags, SorceryTuning t) -> CastDecision`
  - `SorceryService.cast(Spell, int chargeTicks, SorceryState, Set<CastFlag>, SorceryTuning) -> CastDecision` (decide y, si acepta, `record`).
  - `BoltMath`: `float chargeFraction(int chargeTicks, SorceryTuning)`, `float damage(int chargeTicks, SorceryTuning)`, `float cost(int chargeTicks, SorceryTuning)`, `int effectiveCharge(int claimed, long chargeStart, long now, SorceryTuning)`, `boolean cancelled(int heldTicks, SorceryTuning)`.

Reglas que fija el diseño y que las pruebas comprueban:

- `tick`: primero bajan las recargas y la Égida (sin bajar de 0); después, si `regenDelay > 0`, baja `regenDelay` y no hay recarga; si no, la esencia sube `regenPerSecond / 20` sin pasar del máximo.
- `record`: resta el costo (sin bajar de 0), pone `regenDelay = regenDelayTicks` y la recarga del hechizo a `cooldownTicks(spell)`.
- Costo y daño de la Descarga: interpolación lineal según `chargeFraction = clamp(chargeTicks, 0, boltChargeTicks) / boltChargeTicks`. Égida y Repulsión cuestan lo mismo con cualquier carga.
- `effectiveCharge`: 0 si `chargeStart < 0`; si no, `clamp(min(claimed, now - chargeStart + chargeSlackTicks), 0, boltChargeTicks)`.
- `cancelled(held)` es `held > boltCancelTicks`.
- Orden de `decide`: desactivada → `DISABLED`; `BAD_STATE`; `LOCKED` o `USING_ITEM` → `BUSY`; recarga > 0 → `COOLDOWN`; esencia menor que el costo → `NO_ESSENCE` (esencia igual al costo se acepta); si no, se acepta con ese costo.
- El constructor de `SorceryState` corrige: esencia NaN o negativa a 0; `regenDelay` y `aegisTicks` negativos a 0; la lista de recargas se ajusta al largo de `Spell.values()` (rellena con 0 o recorta) y sus negativos pasan a 0; una dirección no finita pasa a `Vec.ZERO`. Copia el arreglo recibido.

- [ ] **Paso 1: escribir las pruebas que fallan**

```java
// SorceryStateTest
static final SorceryTuning T = SorceryTuning.defaults();

@Test void fullStartsAtMax() { assertEquals(100f, SorceryState.full(T).essence()); }

@Test void recordChargesAndStartsCooldown() {
    SorceryState s = SorceryState.full(T);
    s.record(Spell.BOLT, 15f, T);
    assertEquals(85f, s.essence(), 1e-4);
    assertEquals(30, s.regenDelay());
    assertEquals(10, s.cooldown(Spell.BOLT));
    assertEquals(0, s.cooldown(Spell.AEGIS));
}

@Test void regenWaitsForDelayThenAddsPerTick() {
    SorceryState s = SorceryState.full(T);
    s.record(Spell.BOLT, 15f, T);
    for (int i = 0; i < 30; i++) s.tick(T);
    assertEquals(85f, s.essence(), 1e-4);
    assertEquals(0, s.cooldown(Spell.BOLT));
    s.tick(T);
    assertEquals(85.2f, s.essence(), 1e-4);
}

@Test void regenStopsAtMax() {
    SorceryState s = new SorceryState(99.9f, 0, new int[3], 0, Vec.ZERO);
    s.tick(T);
    assertEquals(100f, s.essence(), 1e-4);
}

@Test void recordNeverGoesNegative() {
    SorceryState s = new SorceryState(10f, 0, new int[3], 0, Vec.ZERO);
    s.record(Spell.REPULSION, 30f, T);
    assertEquals(0f, s.essence());
}

@Test void aegisLastsItsTicks() {
    SorceryState s = SorceryState.full(T);
    s.startAegis(new Vec(0, 0, 2), T);
    assertTrue(s.aegisActive());
    assertEquals(new Vec(0, 0, 1), s.aegisFacing());
    for (int i = 0; i < 20; i++) s.tick(T);
    assertFalse(s.aegisActive());
}

@Test void constructorSanitizes() {
    SorceryState s = new SorceryState(Float.NaN, -3, new int[] {5, -2}, -1, new Vec(Double.NaN, 0, 0));
    assertEquals(0f, s.essence());
    assertEquals(0, s.regenDelay());
    assertArrayEquals(new int[] {5, 0, 0}, s.cooldownsCopy());
    assertEquals(0, s.aegisTicks());
    assertEquals(Vec.ZERO, s.aegisFacing());
    assertEquals(3, new SorceryState(1f, 0, new int[] {1, 2, 3, 4, 5}, 0, Vec.ZERO).cooldownsCopy().length);
}

@Test void clampToLowersEssence() {
    SorceryState s = SorceryState.full(T);
    s.clampTo(T.withMaxEssence(50f));
    assertEquals(50f, s.essence());
}

// BoltMathTest
@Test void costAndDamageScaleWithCharge() {
    assertEquals(15f, BoltMath.cost(0, T), 1e-4);
    assertEquals(25f, BoltMath.cost(10, T), 1e-4);
    assertEquals(35f, BoltMath.cost(20, T), 1e-4);
    assertEquals(35f, BoltMath.cost(30, T), 1e-4);
    assertEquals(5f, BoltMath.damage(0, T), 1e-4);
    assertEquals(8.5f, BoltMath.damage(10, T), 1e-4);
    assertEquals(12f, BoltMath.damage(20, T), 1e-4);
}

@Test void effectiveChargeClampsGarbage() {
    assertEquals(12, BoltMath.effectiveCharge(20, 100L, 110L, T));   // 10 ticks real + 2 de holgura
    assertEquals(0, BoltMath.effectiveCharge(20, -1L, 110L, T));     // nunca empezó a cargar
    assertEquals(0, BoltMath.effectiveCharge(-5, 100L, 110L, T));
    assertEquals(20, BoltMath.effectiveCharge(1000, 0L, 1000L, T));
}

@Test void holdingPastThreeSecondsCancels() {
    assertFalse(BoltMath.cancelled(60, T));
    assertTrue(BoltMath.cancelled(61, T));
}

// CastRulesTest
@Test void checksInOrder() {
    SorceryState s = SorceryState.full(T);
    assertEquals(CastReject.DISABLED, CastRules.decide(Spell.BOLT, 0, s, EnumSet.of(CastFlag.BAD_STATE), T.withEnabled(false)).reason());
    assertEquals(CastReject.BAD_STATE, CastRules.decide(Spell.BOLT, 0, s, EnumSet.of(CastFlag.BAD_STATE, CastFlag.LOCKED), T).reason());
    assertEquals(CastReject.BUSY, CastRules.decide(Spell.BOLT, 0, s, EnumSet.of(CastFlag.LOCKED), T).reason());
    assertEquals(CastReject.BUSY, CastRules.decide(Spell.AEGIS, 0, s, EnumSet.of(CastFlag.USING_ITEM), T).reason());
}

@Test void rejectsOnCooldown() {
    SorceryState s = SorceryState.full(T);
    s.record(Spell.AEGIS, 25f, T);
    assertEquals(CastReject.COOLDOWN, CastRules.decide(Spell.AEGIS, 0, s, EnumSet.noneOf(CastFlag.class), T).reason());
    assertTrue(CastRules.decide(Spell.BOLT, 0, s, EnumSet.noneOf(CastFlag.class), T).accepted());
}

@Test void essenceEqualToCostIsEnough() {
    SorceryState low = new SorceryState(14f, 0, new int[3], 0, Vec.ZERO);
    assertEquals(CastReject.NO_ESSENCE, CastRules.decide(Spell.BOLT, 0, low, EnumSet.noneOf(CastFlag.class), T).reason());
    SorceryState exact = new SorceryState(15f, 0, new int[3], 0, Vec.ZERO);
    CastDecision d = CastRules.decide(Spell.BOLT, 0, exact, EnumSet.noneOf(CastFlag.class), T);
    assertTrue(d.accepted());
    assertEquals(15f, d.cost(), 1e-4);
}

// SorceryServiceTest
@Test void acceptedCastIsRecorded() {
    SorceryState s = SorceryState.full(T);
    assertTrue(SorceryService.cast(Spell.REPULSION, 0, s, EnumSet.noneOf(CastFlag.class), T).accepted());
    assertEquals(70f, s.essence(), 1e-4);
    assertEquals(120, s.cooldown(Spell.REPULSION));
}

@Test void rejectionChangesNothing() {
    SorceryState s = new SorceryState(10f, 0, new int[3], 0, Vec.ZERO);
    assertFalse(SorceryService.cast(Spell.REPULSION, 0, s, EnumSet.noneOf(CastFlag.class), T).accepted());
    assertEquals(10f, s.essence());
    assertEquals(0, s.cooldown(Spell.REPULSION));
    assertEquals(0, s.regenDelay());
}
```

- [ ] **Paso 2: comprobar que fallan.** `./gradlew test --tests "dev.doomforge.sorcery.core.*"`. Se espera: no compila (las clases no existen).
- [ ] **Paso 3: implementar** las clases de la lista "Produce" con las reglas de arriba. `SorceryTuning.cost(BOLT, c)` delega en `BoltMath.cost`.
- [ ] **Paso 4: comprobar que pasan.** El mismo comando. Se espera: todas en verde. Luego `./gradlew build` en verde y la segunda búsqueda de `AGENTS.md` sin salida (núcleo puro).
- [ ] **Paso 5: commit.** `feat: add sorcery core rules, essence and arcane bolt math`, con la fila de la Tarea 1 en `roadmap.md` (sección nueva "Etapa 2a: tareas", copiando la forma de la tabla de la Etapa 1).

---

### Tarea 2: Núcleo de puntería, Égida, Repulsión y barra

**Archivos:**
- Crear en `sorcery/core/`: `AimCheck.java`, `AegisHit.java`, `AegisRule.java`, `RepulsionMath.java`, `EssenceBar.java`.
- Pruebas: `VecTest.java`, `AimCheckTest.java`, `AegisRuleTest.java`, `RepulsionMathTest.java`, `EssenceBarTest.java`.

**Interfaces:**
- Consume: `Vec`, `SorceryTuning` (Tarea 1).
- Produce:
  - `AimCheck.resolve(Vec claimed, Vec serverLook, double toleranceDegrees) -> Vec`: la puntería del cliente normalizada si es finita, no nula y está a no más de `toleranceDegrees` de la mirada del servidor; si no, la mirada del servidor normalizada. Con 180° acepta cualquier dirección válida.
  - `record AegisHit(boolean selfInflicted, Vec toSource, boolean explosion, boolean unblockable)`; `toSource` es `null` si el daño no tiene origen. `unblockable` lo calcula el código de juego (Tarea 6).
  - `AegisRule.inCone(Vec facing, Vec toSource, double coneDegrees) -> boolean`: verdadero si el ángulo entre ambos es a lo sumo `coneDegrees / 2`, o si `toSource` mide casi cero.
  - `AegisRule.blocks(boolean active, Vec facing, AegisHit hit, double coneDegrees) -> boolean`: falso si no está activa, si el daño es propio, sin origen, de explosión o imbloqueable; si no, `inCone`.
  - `RepulsionMath.inRange(Vec fromCaster, double radius) -> boolean` (largo ≤ radio).
  - `RepulsionMath.impulse(Vec fromCaster, Vec casterFacing, SorceryTuning t) -> Vec`: dirección horizontal de `fromCaster` por `repulsionHorizontal`, y `repulsionVertical` hacia arriba. Si `fromCaster` casi no tiene parte horizontal (menos de 1e-3), usa la horizontal de `casterFacing`; si esa también es nula, solo el empujón vertical.
  - `EssenceBar.visible(boolean optionOn, float essence, float max, int ticksSinceCast) -> boolean`: opción activa, `max > 0`, y esencia por debajo del máximo o menos de `VISIBLE_AFTER_CAST_TICKS` (40) desde el último lanzamiento.
  - `EssenceBar.bottomOffset(boolean staminaBarVisible) -> int`: 62 si la barra de estamina se ve (queda encima de ella), 55 si no (ocupa su lugar).

- [ ] **Paso 1: escribir las pruebas que fallan**

```java
// VecTest
@Test void normalizesAndGuards() {
    assertEquals(new Vec(0, 0, 1), new Vec(0, 0, 3).normalized());
    assertEquals(Vec.ZERO, Vec.ZERO.normalized());
    assertEquals(Vec.ZERO, new Vec(Double.NaN, 1, 0).normalized());
    assertFalse(new Vec(Double.POSITIVE_INFINITY, 0, 0).isFinite());
}

// AimCheckTest
static final Vec EAST = new Vec(1, 0, 0);
@Test void acceptsClientAimInsideTolerance() {
    Vec aim = new Vec(Math.cos(Math.toRadians(50)), 0, Math.sin(Math.toRadians(50)));
    assertEquals(aim.x(), AimCheck.resolve(aim.scale(5), EAST, 60).x(), 1e-9);
}
@Test void fallsBackOutsideTolerance() { assertEquals(EAST, AimCheck.resolve(new Vec(0, 0, 1), EAST, 60)); }
@Test void nonFiniteFallsBackToServerLook() {
    assertEquals(EAST, AimCheck.resolve(new Vec(Double.NaN, 0, 0), EAST, 60));
    assertEquals(EAST, AimCheck.resolve(Vec.ZERO, EAST, 60));
    assertEquals(EAST, AimCheck.resolve(new Vec(Double.POSITIVE_INFINITY, 0, 0), EAST, 180));
}

// AegisRuleTest
static final Vec NORTH = new Vec(0, 0, 1);
static Vec at(double deg) { return new Vec(Math.sin(Math.toRadians(deg)), 0, Math.cos(Math.toRadians(deg))); }
@Test void coneIs120Degrees() {
    assertTrue(AegisRule.inCone(NORTH, at(0), 120));
    assertTrue(AegisRule.inCone(NORTH, at(59), 120));
    assertFalse(AegisRule.inCone(NORTH, at(61), 120));
    assertTrue(AegisRule.inCone(NORTH, Vec.ZERO, 120));
}
@Test void blocksFrontalHitOnly() {
    assertTrue(AegisRule.blocks(true, NORTH, new AegisHit(false, at(10), false, false), 120));
    assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, at(150), false, false), 120));
    assertFalse(AegisRule.blocks(false, NORTH, new AegisHit(false, at(0), false, false), 120));
}
@Test void neverBlocksWithoutOriginExplosionOrUnblockable() {
    assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, null, false, false), 120));
    assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, at(0), true, false), 120));
    assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, at(0), false, true), 120));
}
@Test void ignoresSelfInflicted() {
    assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(true, at(0), false, false), 120));
}

// RepulsionMathTest
static final SorceryTuning T = SorceryTuning.defaults();
@Test void pushesAwayHorizontallyAndUp() {
    Vec v = RepulsionMath.impulse(new Vec(3, 0, 4), new Vec(1, 0, 0), T);
    assertEquals(0.9, v.x(), 1e-9); assertEquals(0.4, v.y(), 1e-9); assertEquals(1.2, v.z(), 1e-9);
}
@Test void targetStraightAboveUsesFacing() {
    Vec v = RepulsionMath.impulse(new Vec(0, 2, 0), new Vec(0, 0.5, 1), T);
    assertEquals(0.0, v.x(), 1e-9); assertEquals(0.4, v.y(), 1e-9); assertEquals(1.5, v.z(), 1e-9);
}
@Test void noDirectionPushesUpOnly() {
    assertEquals(new Vec(0, 0.4, 0), RepulsionMath.impulse(Vec.ZERO, Vec.ZERO, T));
}
@Test void radiusIsInclusive() {
    assertTrue(RepulsionMath.inRange(new Vec(3, 0, 4), 5));
    assertFalse(RepulsionMath.inRange(new Vec(3, 0, 4.1), 5));
}

// EssenceBarTest
@Test void hiddenWhenFullAndIdle()   { assertFalse(EssenceBar.visible(true, 100f, 100f, 40)); }
@Test void shownRightAfterCast()     { assertTrue(EssenceBar.visible(true, 100f, 100f, 39)); }
@Test void shownWhileNotFull()       { assertTrue(EssenceBar.visible(true, 50f, 100f, 999)); }
@Test void hiddenWhenOptionOff()     { assertFalse(EssenceBar.visible(false, 50f, 100f, 0)); }
@Test void hiddenWithoutMax()        { assertFalse(EssenceBar.visible(true, 0f, 0f, 0)); }
@Test void sitsAboveStaminaBar()     { assertEquals(62, EssenceBar.bottomOffset(true)); assertEquals(55, EssenceBar.bottomOffset(false)); }
```

- [ ] **Paso 2: comprobar que fallan.** `./gradlew test --tests "dev.doomforge.sorcery.core.*"`. Se espera: no compila.
- [ ] **Paso 3: implementar** las clases con las firmas de arriba.
- [ ] **Paso 4: comprobar que pasan**, `./gradlew build` en verde y la búsqueda de núcleo puro de `AGENTS.md` sin salida.
- [ ] **Paso 5: commit.** `feat: add aim, aegis cone, repulsion and essence bar rules`, con su fila del roadmap.

---

### Tarea 3: La esencia en el juego

**Archivos:**
- Crear: `sorcery/SorceryAttachments.java`, `sorcery/SorceryTicker.java`, `sorcery/SorceryFacts.java`, `sorcery/client/EssenceHud.java`.
- Modificar: `config/ServerConfig.java`, `config/ClientConfig.java`, `command/DebugCommand.java`, `DoomForge.java`, los dos archivos de idioma.

**Interfaces:**
- Consume: `SorceryState`, `SorceryTuning`, `EssenceBar`, `CastFlag` (Tareas 1 y 2); `StaminaBar` y `EpicFightBridge` (Etapa 1).
- Produce:
  - `ServerConfig.sorcery() -> SorceryTuning` (los valores por defecto si el archivo no cargó, como `tuning()`). Una clave por componente del record, en la sección `sorcery`; `enabled` se llama `sorceryEnabled`. Rangos: los del diseño donde los fija (esencia 10–1000, recarga 0–100, pausa 0–200); los demás, de 0 a cuatro veces el valor inicial, y `aimToleranceDegrees` de 0 a 180.
  - `ClientConfig.showEssenceBar() -> boolean` (sección `hud`, clave `showEssenceBar`, activa por defecto).
  - `SorceryAttachments.REGISTRY` (`DeferredRegister<AttachmentType<?>>`); `STATE` (`AttachmentType<SorceryState>`); `CHARGE` (`AttachmentType<ChargeMark>`, solo servidor, sin guardar, con `long start = -1`); `state(Player)`, `charge(Player)`.
  - `SorceryFacts.read(Player) -> Set<CastFlag>`: `BAD_STATE` si no está vivo, es espectador o duerme; `LOCKED` si `EpicFightBridge.isMovementLocked`; `USING_ITEM` si `isUsingItem()`.
  - `SorceryTicker.onPlayerTick(PlayerTickEvent.Post)`.
  - Comandos `/doomforge debug essence status` y `/doomforge debug essence set <amount>`.

Decisiones para esta tarea:

- `STATE` se construye con `AttachmentType.builder(() -> SorceryState.full(ServerConfig.sorcery())).serialize(CODEC).sync((holder, to) -> holder == to, STREAM_CODEC).build()`. **Sin `copyOnDeath`**: al morir el jugador renace con la esencia llena y sin recargas (diseño 6 y sección 6 de la Etapa 2). Salir del juego la conserva; volver del End también (NeoForge copia todo lo guardado en ese caso).
- `CODEC` (`RecordCodecBuilder`) con `optionalFieldOf` y valores por defecto en todos los campos: `essence`, `regen_delay`, `cooldowns` (lista de enteros), `aegis_ticks`, `aegis_x`, `aegis_y`, `aegis_z`. Construye con el constructor de `SorceryState`, que corrige lo raro. Nunca debe fallar: la copia al salir del End no atrapa errores. Al leer, el ticker aplica `clampTo` por si bajó el máximo.
- `STREAM_CODEC` con `StreamCodec.of`, en el mismo orden de campos, como los payloads de la Etapa 1.
- Los codecs viven en `SorceryAttachments`, no en el núcleo.
- **En el cliente nunca se guarda una referencia a `SorceryState` entre ticks:** cada sincronización la reemplaza por un objeto nuevo. Siempre `SorceryAttachments.state(player)`.
- `SorceryTicker` corre en ambos lados: `clampTo` y `tick` con `ServerConfig.sorcery()`. En el servidor, `player.syncData(STATE)` cada 20 ticks mientras la esencia no esté llena o la Égida esté activa. El cliente avanza su copia igual que el servidor, así la barra se mueve suave entre sincronizaciones.
- `EssenceHud` es una capa propia (`doomforge:essence`) registrada con `registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, ...)`, del mismo ancho (81) y alto (5) que la barra de estamina, centrada. Su altura sale de `EssenceBar.bottomOffset`, con la visibilidad de la estamina calculada por `StaminaBar.visible` con los mismos argumentos que usa `StaminaHud`. Se oculta con F1 (`hideGui`). Lee `ticksSinceCast` de `ClientSorcery` (Tarea 4); hasta entonces usa un valor grande fijo.
- `DoomForge`: registrar `SorceryAttachments.REGISTRY` en el bus del mod y `SorceryTicker::onPlayerTick` en el bus del juego.

- [ ] **Paso 1: implementar** lo de "Produce", con las decisiones de arriba.
- [ ] **Paso 2: comprobar.** `./gradlew build` en verde; las cuatro búsquedas de `AGENTS.md` como dice "Comandos"; `./gradlew runServer` hasta `Done (` y `run/config/doomforge-server.toml` con la sección `[sorcery]`.
- [ ] **Paso 3 [Persona]: probar en el juego.** Con `./gradlew runClient`:
  1. `/doomforge debug essence status` dice `essence=100.00/100.00`. No se ve ninguna barra verde.
  2. `/doomforge debug essence set 40`: aparece una barra verde centrada, encima de donde va la barra de estamina. Se llena en unos 15 s y desaparece al llenarse.
  3. Gastar estamina (`/doomforge debug drain 5`, fuera del modo batalla) y repetir el paso 2: la barra verde queda **encima** de la azul, sin taparla.
  4. `essence set 40`, salir del mundo y volver a entrar: la esencia sigue cerca de 40 (más lo que se recargó).
  5. `essence set 40` y morir (`/kill`): al renacer, `status` dice 100.
  6. F1 oculta la barra.
- [ ] **Paso 4: commit.** `feat: store, sync and show arcane essence`, con su fila del roadmap.

---

### Tarea 4: Lanzar hechizos, con la Repulsión

**Archivos:**
- Crear: `sorcery/net/SorceryAction.java`, `sorcery/net/SorceryRequestPayload.java`, `sorcery/net/SorceryRejectedPayload.java`, `sorcery/net/SorceryNetwork.java`, `sorcery/server/ServerSorcery.java`, `sorcery/server/SpellEffects.java`, `sorcery/SorceryDamage.java`, `sorcery/client/SorceryKeys.java`, `sorcery/client/ClientSorcery.java`.
- Crear datos: `data/doomforge/damage_type/arcane.json`, `arcane_bolt.json`; `data/minecraft/tags/damage_type/is_projectile.json`; `data/neoforge/tags/damage_type/is_magic.json`.
- Modificar: `DoomForge.java`, `command/DebugCommand.java`, `sorcery/client/EssenceHud.java`, los dos archivos de idioma.

**Interfaces:**
- Consume: todo lo de las Tareas 1 a 3.
- Produce:
  - `enum SorceryAction { START_CHARGE, CAST }`.
  - `record SorceryRequestPayload(SorceryAction action, Spell spell, int chargeTicks, float aimX, float aimY, float aimZ)`, id `doomforge:sorcery_request`. Ordinales fuera de rango se decodifican como `null` y el servidor ignora el pedido.
  - `record SorceryRejectedPayload(Spell spell, CastReject reason)`, id `doomforge:sorcery_rejected`.
  - `SorceryNetwork.register(RegisterPayloadHandlersEvent)`: el cliente se registra con lambda (D-028).
  - `ServerSorcery.onRequest(ServerPlayer, SorceryRequestPayload)` y `ServerSorcery.cast(ServerPlayer, Spell, int chargeTicks, Vec aim) -> CastDecision`.
  - `SpellEffects.repulse(LivingEntity caster, Vec facing, SorceryTuning t)`. En las Tareas 5 y 6 se suman `fireBolt` y `raiseAegis`.
  - `SorceryDamage.ARCANE`, `SorceryDamage.ARCANE_BOLT` (`ResourceKey<DamageType>`); `SorceryDamage.arcane(Level, Entity caster) -> DamageSource`; `SorceryDamage.bolt(Level, Entity projectile, @Nullable Entity owner) -> DamageSource`.
  - `SorceryKeys.BOLT` (V), `AEGIS` (B), `REPULSION` (N); categoría `key.categories.doomforge.sorcery`.
  - `ClientSorcery.ticksSinceCast() -> int`; `ClientSorcery.onRejected(SorceryRejectedPayload)`.
  - Comando `/doomforge debug cast <bolt|aegis|repulsion>` (lanza con la mirada del jugador y carga 0).

Decisiones para esta tarea:

- **Servidor (`onRequest`):** ignora pedidos con `action` o `spell` nulos, y `START_CHARGE` de un hechizo que no sea `BOLT`. `START_CHARGE` solo guarda `charge(player).start = gameTime` (se usa en la Tarea 5). `CAST`: carga efectiva con `BoltMath.effectiveCharge` (0 para Égida y Repulsión) y `start = -1`; puntería con `AimCheck.resolve` contra `player.getViewVector(1f)`; `SorceryService.cast` con `SorceryFacts.read`. Si rechaza, envía `SorceryRejectedPayload` y `syncData`. Si acepta, ejecuta el hechizo, reproduce el sonido para los demás (`level.playSound(player, ...)` excluye al que lanza, como en la Etapa 1), envía partículas y llama a `syncData`.
- **Repulsión (`SpellEffects.repulse`):** afecta a cada `LivingEntity` vivo con `RepulsionMath.inRange` (posición del objetivo menos la del lanzador) en el radio, salvo al lanzador, espectadores, soportes de armadura, mascotas del lanzador (`OwnableEntity` cuyo dueño es él), aldeanos (`AbstractVillager`) y golems de hierro. Primero `hurt(SorceryDamage.arcane(level, caster), repulsionDamage)`, después `setDeltaMovement(RepulsionMath.impulse(...))` y `hurtMarked = true`. **El empujón se aplica aunque el daño se bloquee** (Etapa 2, sección 6). Efecto: un anillo de partículas verdes (`DustParticleOptions` verde y `ENCHANT`) a la altura del pecho y un sonido grave (por ejemplo `SoundEvents.EVOKER_CAST_SPELL` con tono bajo).
- **Tipos de daño:** `arcane_bolt` con `message_id` `doomforge.arcane_bolt`, y `arcane` con `doomforge.arcane`. Los dos con `"scaling": "when_caused_by_living_non_player"` y `"exhaustion": 0.1`. `arcane_bolt` va en `minecraft:is_projectile`; los dos en `neoforge:is_magic` (los archivos de etiqueta con `"replace": false`). Ninguno es `minecraft:magic`, así que el dash y la esquiva de Epic Fight los evitan (Etapa 2, sección 6).
- **Idioma:** teclas ("Arcane Bolt" / "Descarga arcana", "Aegis" / "Égida", "Repulsion" / "Repulsión"), la categoría ("DoomForge: Sorcery" / "DoomForge: hechicería") y los mensajes de muerte `death.attack.doomforge.arcane_bolt`, `.arcane_bolt.player`, `death.attack.doomforge.arcane` y `.arcane.player`, con textos propios.
- **Cliente (`ClientSorcery`, `ClientTickEvent.Post`):** no hace nada con una pantalla abierta. Para la Égida y la Repulsión detecta el flanco igual que el dash de la Etapa 1 (un clic real con la tecla suelta en el tick anterior). Comprueba `CastRules.decide` con su copia de la esencia: si rechaza, reproduce un chasquido de fallo solo para sí (`SoundEvents.FIRE_EXTINGUISH`, volumen bajo) y no envía nada. Si acepta, reproduce el sonido del hechizo para sí, pone `ticksSinceCast = 0` y envía `CAST` con la mirada de la cámara (`Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector()`). **No cobra ni anota nada localmente:** el estado llega por sincronización. `onRejected` reproduce el chasquido. Todo lo estático se reinicia en `ClientPlayerNetworkEvent.LoggingOut`. En esta tarea la tecla V no hace nada.
- `EssenceHud` pasa a leer `ClientSorcery.ticksSinceCast()`.
- `DoomForge`: `SorceryNetwork::register` en el bus del mod.

- [ ] **Paso 1: implementar** lo de "Produce", con las decisiones de arriba.
- [ ] **Paso 2: comprobar.** `./gradlew build` en verde, las búsquedas de `AGENTS.md` y `runServer` hasta `Done (`. El registro del servidor no debe mostrar errores de carga de `damage_type` ni de etiquetas.
- [ ] **Paso 3 [Persona]: probar en el juego.**
  1. En Opciones → Controles aparece la categoría "DoomForge: hechicería" con V, B y N.
  2. Rodeado de 3 o 4 zombis (huevos de generación en creativo, luego `/gamemode survival`), apretar N: salen despedidos hacia afuera y un poco hacia arriba, con un anillo verde y un sonido. La barra verde baja 30.
  3. Apretar N otra vez enseguida: suena el chasquido y no pasa nada (6 s de recarga).
  4. Con un lobo domesticado y un aldeano al lado: la Repulsión no los mueve.
  5. Con la esencia en 20 (`essence set 20`), apretar N: chasquido, no pasa nada.
  6. En modo batalla, en medio de un ataque con espada, apretar N: no pasa nada. Al terminar el ataque, sí.
  7. Matar a un zombi con la Repulsión: el mensaje de muerte en el chat no muestra una clave de traducción cruda.
- [ ] **Paso 4: commit.** `feat: cast spells through the server and add repulsion`, con su fila del roadmap.

---

### Tarea 5: Descarga arcana

**Archivos:**
- Crear: `sorcery/ArcaneBolt.java`, `sorcery/SorceryEntities.java`, `sorcery/client/SorceryRenderers.java`.
- Modificar: `sorcery/server/SpellEffects.java`, `sorcery/server/ServerSorcery.java`, `sorcery/client/ClientSorcery.java`, `DoomForge.java`, los dos archivos de idioma.

**Interfaces:**
- Consume: `BoltMath`, `SorceryDamage.bolt`, `SorceryAttachments.charge`, `ServerSorcery` (Tareas 1 a 4).
- Produce:
  - `SorceryEntities.REGISTRY` (`DeferredRegister<EntityType<?>>`) y `SorceryEntities.ARCANE_BOLT`: `EntityType.Builder.<ArcaneBolt>of(ArcaneBolt::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(4).updateInterval(10)`.
  - `ArcaneBolt extends Projectile`: constructor `(EntityType<? extends ArcaneBolt>, Level)`; `static ArcaneBolt create(Level level, LivingEntity owner, Vec origin, Vec velocity, float damage, double range)`.
  - `SpellEffects.fireBolt(LivingEntity caster, Vec aim, float damage, SorceryTuning t) -> ArcaneBolt`.

Decisiones para esta tarea:

- **`ArcaneBolt.tick()`** sigue el orden de `ThrowableProjectile` (investigación `deflect-and-projectile`): `super.tick()`; `ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity)`; si el resultado no es `MISS` y `!EventHooks.onProjectileImpact(this, hit)`, entonces `hitTargetOrDeflectSelf(hit)`; `checkInsideBlocks()`; **después** se lee `getDeltaMovement()` y se mueve con `setPos`. Así la Égida puede devolverlo. Sin gravedad ni rozamiento. Resta lo recorrido a la distancia restante y se descarta al llegar a 0. Guarda `damage` y la distancia restante en NBT.
- **Al golpear un ser vivo:** `hurt(SorceryDamage.bolt(level, this, getOwner()), damage)` y se descarta. **Al golpear un bloque:** se descarta. No rompe bloques. Las dos cosas solo en el servidor; en ambos casos, una ráfaga de partículas verdes.
- **Partículas:** en el cliente, en cada tick, una estela verde (`DustParticleOptions` verde) con algunas `ENCHANT`, a modo de glifos.
- **Dibujo:** `NoopRenderer` registrado en `SorceryRenderers` con `EntityRenderersEvent.RegisterRenderers` (`@EventBusSubscriber(value = Dist.CLIENT)`, como `MobilityKeys`).
- **`fireBolt`:** sale de los ojos del lanzador, 0,5 bloques hacia adelante y 0,15 hacia abajo y a la derecha (la mano). Velocidad `aim * boltSpeed`, alcance `boltRange`. Dueño: el lanzador, sea jugador o mob.
- **Servidor:** `CAST` de `BOLT` con daño `BoltMath.damage(carga efectiva)` y costo `BoltMath.cost(carga efectiva)`.
- **Cliente, tecla V:** con el flanco de bajada y `CastRules.decide(BOLT, 0, ...)` aceptado, envía `START_CHARGE`, empieza a contar `heldTicks` y muestra un círculo de partículas verdes en la mano que crece hasta los 20 ticks. Al soltar, `charge = min(heldTicks, boltChargeTicks)`; vuelve a comprobar con esa carga y envía `CAST` con la mirada de la cámara. Si `BoltMath.cancelled(heldTicks)`, o se abre una pantalla, o llega un rechazo, cancela: chasquido y no envía nada (no gasta). Un toque rápido es carga 0.
- **Idioma:** nombre de la entidad `entity.doomforge.arcane_bolt` ("Arcane Bolt" / "Descarga arcana").
- `DoomForge`: `SorceryEntities.REGISTRY` en el bus del mod.

- [ ] **Paso 1: implementar** lo de "Produce", con las decisiones de arriba.
- [ ] **Paso 2: comprobar.** `./gradlew build` en verde, las búsquedas de `AGENTS.md` y `runServer` hasta `Done (`.
- [ ] **Paso 3 [Persona]: probar en el juego.**
  1. Tocar V mirando a un zombi a 10 bloques: sale un proyectil verde recto, sin caer, y le hace daño (unos 5). La barra baja 15.
  2. Mantener V un segundo: aparece y crece el círculo verde en la mano; al soltar, el disparo hace más daño (unos 12) y cuesta 35.
  3. Mantener V más de 3 segundos: se cancela con un chasquido y la esencia no baja.
  4. Disparar a una pared: el proyectil desaparece con partículas y no rompe nada.
  5. Disparar al cielo: desaparece a unos 40 bloques.
  6. En la cámara de tercera persona de Epic Fight (modo batalla, cámara "siempre"), disparar hacia donde apunta la cámara: el proyectil va hacia ahí. **Anotar** si a veces sale hacia el frente del personaje en vez de hacia la cámara: eso significa que la tolerancia de 60° rechaza la puntería (ver Riesgos).
  7. Disparar seguido: como máximo dos disparos por segundo (recarga de 0,5 s).
- [ ] **Paso 4: commit.** `feat: add the arcane bolt with charging`, con su fila del roadmap.

---

### Tarea 6: Égida

**Archivos:**
- Crear: `sorcery/server/AegisDefense.java`, `sorcery/AegisDeflection.java`.
- Modificar: `compat/epicfight/EpicFightBridge.java`, `sorcery/server/SpellEffects.java`, `sorcery/server/ServerSorcery.java`, `sorcery/SorceryTicker.java`, `DoomForge.java`.

**Interfaces:**
- Consume: `AegisRule`, `AegisHit`, `SorceryState.startAegis/aegisActive/aegisFacing` (Tareas 1 y 2).
- Produce:
  - `EpicFightBridge.isUnblockable(DamageSource) -> boolean`: etiqueta `EpicFightDamageTypeTags.UNBLOCKALBE` (así se escribe en Epic Fight) o `GUARD_PUNCTURE`. **Confirmar los dos nombres con `javap` antes de escribirlo** y anotarlo en `epicfight-integration.md`.
  - `EpicFightBridge.registerIncomingFilter(String id, int priority, BiPredicate<ServerPlayer, DamageSource> blocks)`: lo que hoy hace `registerDodgeWindow`, con nombre y prioridad de parámetro. `registerDodgeWindow` pasa a llamarlo con `"doomforge:dash_iframes", 2`, sin cambiar su comportamiento.
  - `SpellEffects.raiseAegis(LivingEntity caster, Vec facing, SorceryTuning t)`: el efecto de activarla. Para un jugador, el estado lo pone `ServerSorcery` con `startAegis`.
  - `AegisDefense.tryBlock(ServerPlayer, DamageSource) -> boolean` (decide y, si bloquea, da la señal) y `AegisDefense.onIncomingDamage(LivingIncomingDamageEvent)`.
  - `AegisDeflection.onProjectileImpact(ProjectileImpactEvent)`.

Decisiones para esta tarea:

- **Qué es "imbloqueable"** para `AegisHit.unblockable`: `DamageTypeTags.BYPASSES_SHIELD`, `DamageTypeTags.BYPASSES_INVULNERABILITY`, `EpicFightBridge.bypassesDodge` o `EpicFightBridge.isUnblockable`. `explosion` = `DamageTypeTags.IS_EXPLOSION`. `selfInflicted` = `source.getEntity() == player`. `toSource` = `source.getSourcePosition()` menos la posición de los ojos, o `null` si no hay posición.
- **Bloqueo de daño:** `EpicFightBridge.registerIncomingFilter("doomforge:aegis", 3, AegisDefense::tryBlock)` (corre antes que la invulnerabilidad del dash, prioridad 2, y que la guardia de Epic Fight, prioridad 1), más `AegisDefense::onIncomingDamage` en `LivingIncomingDamageEvent` con prioridad `LOWEST` como respaldo, igual que el dash. **No mira si Epic Fight bloquea el movimiento:** la Égida sigue activa mientras se ataca (D-038).
- **Señal de bloqueo:** sonido de escudo agudo (`SoundEvents.SHIELD_BLOCK`, tono 1,4) y chispas verdes en el punto del golpe.
- **Rebote (`AegisDeflection`, en el bus del juego con prioridad `HIGH`, corre en ambos lados):** actúa si el impacto es contra un `Player` con la Égida activa, si el dueño del proyectil no es ese jugador y si la posición del proyectil menos los ojos del jugador está dentro del cono. Entonces cancela el evento en ambos lados. Solo en el servidor: si es `LlamaSpit` o `ShulkerBullet`, lo descarta; si no, `projectile.deflect(ProjectileDeflection.REVERSE, player, player, false)` (media velocidad hacia atrás, y el proyectil pasa a ser del jugador). Da la misma señal de bloqueo.
- **Efecto visible:** mientras la Égida está activa, el servidor envía cada 2 ticks un arco de partículas verdes y `ENCHANT` a 1 bloque frente al jugador, en la dirección `aegisFacing`, desde `SorceryTicker`. Al activarla suena un tono grave metálico (por ejemplo `SoundEvents.BEACON_ACTIVATE` con tono alto).
- `DoomForge`: registrar el filtro, el respaldo y `AegisDeflection` (prioridad `HIGH`).

- [ ] **Paso 1: confirmar con `javap`** `EpicFightDamageTypeTags.UNBLOCKALBE` y `GUARD_PUNCTURE` en el jar de 21.17.3.1. Anotar el resultado en `epicfight-integration.md`, sección "Verificado en el workspace", con la etiqueta "coincide con el jar (javap)".
- [ ] **Paso 2: implementar** lo de "Produce", con las decisiones de arriba.
- [ ] **Paso 3: comprobar.** `./gradlew build` en verde, las búsquedas de `AGENTS.md` (la primera no puede listar archivos fuera de `compat/epicfight`) y `runServer` hasta `Done (`.
- [ ] **Paso 4 [Persona]: probar en el juego.**
  1. Un esqueleto a 15 bloques, de frente. Apretar B justo cuando dispara: aparece el arco verde, la flecha rebota hacia él y le hace daño. Si lo mata, el chat dice que lo mató el jugador.
  2. Un zombi de frente: con la Égida arriba no hace daño; suena el escudo agudo. De espaldas al zombi, sí hace daño.
  3. Con la Égida arriba, atacar con la espada en modo batalla: la Égida sigue bloqueando mientras dura el ataque.
  4. Caer desde 10 bloques con la Égida arriba: el daño de caída entra igual.
  5. Un creeper que explota de frente con la Égida arriba: el daño de la explosión entra.
  6. Una bruja tira una poción de daño de frente: la Égida la para.
  7. Apretar B dos veces seguidas: la segunda suena a chasquido (4 s de recarga).
  8. Descarga arcana con la Égida arriba: sale normal y no rebota en la propia Égida.
- [ ] **Paso 5: commit.** `feat: add the aegis shield with projectile deflection`, con su fila del roadmap.

---

### Tarea 7: Matriz de pruebas y cierre de la Parte 2a

**Archivos:**
- Modificar: `docs/context/roadmap.md`, `docs/context/worklog.md`, `docs/context/epicfight-integration.md`, y `docs/context/decisions.md` si algo cambió al probar.

- [ ] **Paso 1: comprobación final.** `./gradlew build` (todas las pruebas, también las de la Etapa 1), las cuatro búsquedas de `AGENTS.md`, `runServer` hasta `Done (`.
- [ ] **Paso 2 [Persona]: matriz.** Cada hechizo (Descarga tocada, Descarga cargada, Égida, Repulsión) en las cuatro combinaciones: modo normal o modo batalla, primera o tercera persona. Marcar cada celda.
- [ ] **Paso 3 [Persona]: convivencia con la Etapa 1.**
  1. Lanzar cada hechizo durante un dash y en el aire tras un doble salto: el movimiento no se corta.
  2. Lanzar la Repulsión mientras se corre: el jugador no se detiene.
  3. La barra verde y la de estamina no se tapan, ni con la barra de estamina de Epic Fight en modo batalla (abajo a la derecha).
- [ ] **Paso 4: documentar.**
  - `roadmap.md`: la Parte 2a pasa a "Hecha", con fecha y lo que el dueño probó.
  - `worklog.md`: entrada nueva con lo hecho, lo comprobado, lo que falló y lo que sigue (el plan de la Parte 2b).
  - `epicfight-integration.md`: lo que se confirmó al compilar y jugar.
- [ ] **Paso 5: commit.** `docs: close stage 2a after the owner's in-game checks`.

---

## Riesgos que el plan deja a la vista

- **Puntería en la cámara de tercera persona de Epic Fight.** El servidor solo conoce la mirada del personaje. Si la cámara apunta lejos del cuerpo, la tolerancia de 60° descarta la puntería del cliente y el disparo sale hacia el frente del personaje. Se mide en la Tarea 5, paso 3.6. Si pasa a menudo, la salida es subir `aimToleranceDegrees` (hasta 180, que acepta cualquier dirección válida) y anotarlo en `decisions.md`.
- **Desfase de la esencia en el cliente.** El cliente avanza su copia y el servidor sincroniza cada segundo y en cada lanzamiento. En un solo jugador el desfase es invisible; si se nota un salto en la barra, sincronizar más seguido.
- **Proyectiles de otros mods** que no disparen `ProjectileImpactEvent` atraviesan la Égida sin rebotar. Su daño sí lo bloquea `AegisDefense`, si vienen de frente.

## Autorrevisión

- **Cobertura del diseño:** esencia (máximo, recarga, pausa, sincronización, muerte, salida del juego, barra, F1, opción de cliente) en las Tareas 1 a 3. Reglas comunes (los 4 rechazos más el interruptor `sorceryEnabled`) en la Tarea 1. Teclas en la Tarea 4. Descarga (toque, carga, cancelación, daño, costo, recarga, velocidad, alcance, sin gravedad, no rompe bloques, tipo de daño) en las Tareas 1 y 5. Égida (cono fijo en la dirección de la cámara, tolerancia, qué bloquea y qué no, sigue activa al atacar, rebote con cambio de dueño, llama y shulker destruidos) en las Tareas 2 y 6. Repulsión (radio, empujón, daño, exclusiones, empuja aunque se bloquee) en las Tareas 2 y 4. Configuración en la Tarea 3. Lanzadores no jugadores (`SpellEffects` con `LivingEntity`), listos para la Parte 2d.
- **Fuera de esta parte, a propósito:** Filo arcano (2b), enemigos (2c a 2e) y la Égida de los mobs (2d reutiliza `AegisRule` y `SpellEffects`).
