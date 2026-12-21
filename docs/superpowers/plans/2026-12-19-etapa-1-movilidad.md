# Etapa 1 (Movilidad): plan de implementación

> **Para agentes:** con Claude Code, usar `superpowers:subagent-driven-development` o `superpowers:executing-plans`. Con otro agente, ejecutar tarea por tarea, en orden, y detenerse en cada paso **[Persona]**. Los pasos usan casillas (`- [ ]`) para marcar avance; el estado que manda es la tabla de `docs/context/roadmap.md`.

**Meta:** un mod de NeoForge 1.21.1 que depende de Epic Fight y añade doble salto, dash aéreo con invulnerabilidad y control aéreo, todo cobrado a la estamina de Epic Fight.

**Arquitectura:** las reglas de juego viven en un núcleo de Java puro con pruebas unitarias. El cliente predice el movimiento y el servidor valida cargas y estamina, con tolerancia. Epic Fight se toca desde un único paquete puente.

**Tecnología:** Java 21, NeoForge 21.1.268, ModDevGradle 2.0.150, Gradle 9.2.1, Epic Fight 21.17.3.1, JUnit 5.

**Diseño:** `docs/superpowers/specs/2026-12-19-doomforge-design.md` (secciones 4 a 7 y 11). Quien ejecute lee ambos.

**Contexto obligatorio antes de empezar:** `AGENTS.md` y `docs/context/epicfight-integration.md`.

> **Cambio posterior (2026-12-20, a pedido del dueño; D-032, D-033, D-034).** El código ya no coincide con este plan en estos puntos, y los fragmentos de código de abajo se dejan como estaban: `MobilityMove.AIR_DASH` se llama `DASH`; `MobilityKeys.AIR_DASH` se llama `DASH`, con la clave `key.doomforge.dash` y la tecla Ctrl izquierdo en vez de V; el subcomando es `/doomforge debug move dash`; `MobilityState.record` recibe además `grounded`; el dash también funciona en el suelo, sin carga y con `groundDashCooldownTicks`; `dashTicks` es 6 y `dashIFrameTicks` 8. En los pasos **[Persona]** de abajo, la tecla ya se cambió a Ctrl.

## Antes de la Tarea 1

No empezar mientras quede algo en la lista de bloqueos de `docs/context/roadmap.md` ("Lo que bloquea el siguiente paso"). Al registrar las respuestas del dueño:

- **Aprobación:** "Estado" del diseño a "aprobado"; Etapa 1 en el roadmap a "En curso".
- **Nombre (D-008):** resuelto el 2026-12-20: DoomForge, identificador `doomforge`, paquete `dev.doomforge`. Ya aplicado en todos los documentos.
- **Licencia (D-009):** D-009 a "Vigente", o cambiar `mod_license` y el archivo `LICENSE` de la Tarea 1.

**Modo de juego en las pruebas manuales:** supervivencia (`/gamemode survival`), salvo donde un paso pida creativo. En creativo el doble salto está desactivado a propósito (puede volar) y no hay daño de caída.

## Restricciones globales

- `mod_id=doomforge`, `mod_name=DoomForge`, `mod_group_id=dev.doomforge`, `mod_version=0.1.0`, `mod_license=GPL-3.0-or-later`.
- `minecraft_version=1.21.1`, `neo_version=21.1.268`, `neo_version_range=[21.1.219,)`.
- Plugin `net.neoforged.moddev` 2.0.150. Gradle wrapper 9.2.1. Java toolchain 21. Parchment `1.21.1` / `2024.11.17`.
- Epic Fight: `implementation "maven.modrinth:epic-fight:21.17.3.1-mc1.21.1-neoforge"`, `epicfight_version_range=[21.17.3.1,21.18)` (el rango se confirma en la Tarea 1, paso 10).
- Si un valor de esta lista difiere de `docs/context/tech-stack.md`, manda `tech-stack.md`.
- Las reglas 1 a 3 de `AGENTS.md` (puente único, núcleo puro, cliente separado con su única excepción). Comprobarlas con los comandos de búsqueda de `AGENTS.md`, sección "Comandos".
- Sin mixins. Sin procesador de anotaciones. Ningún archivo de Epic Fight dentro del proyecto.
- Código, identificadores, comentarios y mensajes de commit en inglés. Documentación en español.
- Cada llamada a Epic Fight se confirma contra el `-sources.jar` de 21.17.3.1 antes de escribirla.
- Los pasos **[Persona]** los ejecuta el dueño: requieren ver el juego o aceptar una licencia.
- Al terminar cada tarea: su fila en `docs/context/roadmap.md` pasa a "Hecha", y el commit incluye `docs/context`.

## Cómo arranca un agente el servidor

`./gradlew runServer` no termina solo. Un agente sin consola interactiva:

1. Lo arranca en segundo plano.
2. Espera hasta 5 minutos a que `run/logs/latest.log` contenga `Done (`, o a que aparezca un archivo nuevo en `run/crash-reports/`.
3. Lo detiene: primero intenta escribir `stop` en su entrada estándar; si Gradle no la reenvía, termina solo el proceso `java` del servidor que arrancó (por su id, nunca otros).
4. Confirma que el proceso terminó antes de volver a arrancarlo; si no, el mundo queda bloqueado.

El primer agente que lo logre anota el comando exacto en `docs/context/tech-stack.md`, sección "Comprobado en el workspace".

## Foco de revisión

Modos de fallo que el diseño implica y que deben quedar cubiertos:

1. **Servidor dedicado.** Una clase de cliente referenciada desde código común tumba el servidor al arrancar. Se espera `Done (`. Cubierto en el paso de arranque de las Tareas 4 a 8.
2. **Servidor y cliente en desacuerdo.** Un aterrizaje de un solo tick, peticiones en el borde del intervalo mínimo, un rechazo que llega tarde. Se espera que un cliente honesto no reciba rechazos y que un rechazo nunca regale movimientos. Cubierto en la Tarea 2 (`serverToleratesLateRequests`, `rejectionSyncsCharges`, `staleRejectionIgnored`), la Tarea 5 (aterrizaje por `LivingFallEvent`) y la Tarea 6 (prueba de saltos encadenados).
3. **Mensaje de red malformado o repetido.** Dirección con NaN o infinito, o peticiones cada tick. Se espera que el servidor no lance excepciones, normalice la dirección y rechace con `TOO_SOON`. Cubierto en la Tarea 3 (`sanitizeRejectsGarbage`) y la Tarea 2 (`rejectsTooSoon`).
4. **Jugador sin parche de Epic Fight o con estamina cero.** Pasa al iniciar sesión y al reaparecer. Se espera rechazo `NO_STAMINA`, sin excepción. Cubierto en la Tarea 2 (`portRefusalBecomesNoStamina`) y la Tarea 4 (paso 3).
5. **Estados de movimiento especiales y entrada compartida.** Élitros, vuelo creativo, agua, escaleras, montura, espectador; Espacio mantenido durante un ataque. Se espera que Minecraft y Epic Fight se comporten como siempre. Cubierto en la Tarea 2 (`rejectsInBadState`, `doubleJumpYieldsToOtherAirJumpSources`) y en las listas manuales de las Tareas 6 y 7.

---

## Estructura de archivos

```
build.gradle, settings.gradle, gradle.properties, gradlew*, gradle/     plantilla oficial + cambios de la Tarea 1
LICENSE                                                                 texto de GPL-3.0
src/main/templates/META-INF/neoforge.mods.toml
src/main/resources/assets/doomforge/lang/en_us.json, es_es.json
src/main/java/dev/doomforge/
  DoomForge.java                         punto de entrada: configuración, registros del bus del mod, oyentes del juego
  config/ServerConfig.java              valores de movilidad -> MobilityTuning
  config/ClientConfig.java              opción de la barra de estamina
  command/DebugCommand.java             /doomforge debug ...
  compat/epicfight/EpicFightBridge.java              llamadas comunes a Epic Fight
  compat/epicfight/client/EpicFightClientBridge.java llamadas de cliente a Epic Fight
  mobility/core/                        PURO
    MobilityMove  RejectReason  Flag  Side  Decision  MobilityFacts  MobilityTuning
    MobilityState  MobilityRules  StaminaPort  MobilityService
    Dir  DashMath  DashStep  DashRun  AirControl  HitFacts  IFrames  StaminaBar
  mobility/FactsReader.java             Player -> MobilityFacts (común)
  mobility/MobilityAttachments.java     MobilityState adjunto al jugador
  mobility/MobilityTicker.java          aterrizajes y tiempo en el aire (ambos lados)
  mobility/net/MobilityRequestPayload.java  MobilityRejectedPayload.java  MobilityNetwork.java
  mobility/server/ServerMobility.java  DashInvulnerability.java
  mobility/client/MobilityKeys.java  ClientMobility.java  StaminaHud.java
src/test/java/dev/doomforge/mobility/core/
  TestFixtures.java
  MobilityRulesTest  MobilityStateTest  MobilityServiceTest
  DashMathTest  DashRunTest  AirControlTest  IFramesTest  StaminaBarTest
```

---

### Tarea 1: proyecto que compila y carga con Epic Fight

**Archivos:**
- Crear: `build.gradle`, `settings.gradle`, `gradle.properties`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*`, `.gitignore`, `.gitattributes`, `LICENSE`
- Crear: `src/main/templates/META-INF/neoforge.mods.toml`
- Crear: `src/main/java/dev/doomforge/DoomForge.java`

**Interfaces:**
- Produce: `dev.doomforge.DoomForge` con `public static final String MOD_ID = "doomforge"` y constructor `public DoomForge(IEventBus modBus, ModContainer container)`.

- [ ] **Paso 1: comprobar las precondiciones.** La lista de bloqueos de `docs/context/roadmap.md` está vacía y las respuestas están registradas como dice "Antes de la Tarea 1". Si no, detenerse.

- [ ] **Paso 2: iniciar el repositorio.** `git init -b main` en la raíz del proyecto.

- [ ] **Paso 3: traer la plantilla oficial.** Clonar `https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle` con `--depth 1` en una carpeta temporal fuera del proyecto. Copiar a la raíz: `build.gradle`, `settings.gradle`, `gradle.properties`, `gradlew`, `gradlew.bat`, `gradle/`, `.gitignore`, `.gitattributes`, `src/main/templates/`. No copiar el código de ejemplo, el `README` ni la carpeta `.git`.

- [ ] **Paso 4: fijar versiones de herramientas.** Comparar la versión de `net.neoforged.moddev` en `build.gradle` y el `distributionUrl` de `gradle/wrapper/gradle-wrapper.properties` con "Restricciones globales". Si la plantilla trae otras, poner las fijadas.

- [ ] **Paso 5: editar `gradle.properties`.** Fijar los valores de "Restricciones globales". Añadir:

```properties
neo_version_range=[21.1.219,)
epicfight_version=21.17.3.1-mc1.21.1-neoforge
epicfight_version_range=[21.17.3.1,21.18)
```

- [ ] **Paso 6: editar `build.gradle`.**

```groovy
repositories {
    exclusiveContent {
        forRepository { maven { name = "Modrinth"; url = "https://api.modrinth.com/maven" } }
        filter { includeGroup "maven.modrinth" }
    }
}

dependencies {
    implementation "maven.modrinth:epic-fight:${epicfight_version}"
    testImplementation platform('org.junit:junit-bom:5.10.2')
    testImplementation 'org.junit.jupiter:junit-jupiter'
    testImplementation 'org.junit.jupiter:junit-jupiter-params'
    testRuntimeOnly 'org.junit.platform:junit-platform-launcher'
}

test { useJUnitPlatform() }
```

  Además, en el mapa `replaceProperties` de la tarea `generateModMetadata`, añadir `neo_version_range` y `epicfight_version_range`. Sin eso la compilación falla al expandir el toml.

- [ ] **Paso 7: editar `neoforge.mods.toml`.** Cambiar el rango de `neoforge` a `"${neo_version_range}"` y añadir:

```toml
[[dependencies.${mod_id}]]
    modId="epicfight"
    type="required"
    versionRange="${epicfight_version_range}"
    ordering="AFTER"
    side="BOTH"
```

- [ ] **Paso 8: crear `DoomForge.java` y `LICENSE`.** Clase anotada `@Mod(DoomForge.MOD_ID)` con el constructor de "Interfaces" y un logger; cuerpo vacío. `LICENSE` con el texto oficial de GPL-3.0. Añadir `run/` y `build/` a `.gitignore` si la plantilla no los trae.

- [ ] **Paso 9: compilar.**

Ejecutar: `./gradlew build`
Esperado: `BUILD SUCCESSFUL`. La primera vez tarda varios minutos.
- Si falla por la versión de Java con que corre Gradle: repetir con `JAVA_HOME` apuntando a `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot` solo para ese comando, y anotarlo en `docs/context/tech-stack.md`.
- Si falla con un error que menciona la ruta con espacio (`mod minecraft`): detenerse y pedir al dueño mover el proyecto.

- [ ] **Paso 10: confirmar la versión que declara Epic Fight.** Buscar `epic-fight-21.17.3.1-mc1.21.1-neoforge.jar` en la caché de Gradle (comando en `docs/context/epicfight-integration.md`) y leer el campo `version` de su `META-INF/neoforge.mods.toml`.
  - Si dice `21.17.3.1`: el rango queda.
  - Si dice `21.17.3`: cambiar `epicfight_version_range` a `[21.17.3,21.18)` en `gradle.properties` y en `docs/context/tech-stack.md`, y registrar la decisión en `docs/context/decisions.md`.

- [ ] **Paso 11 [Persona]: aceptar el EULA de Minecraft.** Ejecutar `./gradlew runServer` una vez; se detiene y crea `run/eula.txt`. El dueño lee el EULA y cambia `eula=false` a `eula=true`.

- [ ] **Paso 12: arrancar el servidor** (ver "Cómo arranca un agente el servidor").
  - Esperado: `Done (` en `run/logs/latest.log` y ninguna línea con `Missing or unsupported mandatory dependencies`.
  - Si falta una clase de `architectury`, `creativecore`, `playerrevive` o `simplyswords`: añadir esa dependencia como `runtimeOnly` desde Modrinth Maven y anotarlo en `docs/context/tech-stack.md`.

- [ ] **Paso 13 [Persona]: arrancar el cliente.** `./gradlew runClient`. En la pantalla de mods aparecen "DoomForge" y "Epic Fight". Crear un mundo en modo supervivencia con trucos activados y entrar.

- [ ] **Paso 14: registrar y hacer commit.**
  - `docs/context/tech-stack.md`, "Comprobado en el workspace": la compilación, el arranque y el comando de arranque usado.
  - `docs/context/roadmap.md`: Tarea 1 a "Hecha".

```bash
git add -A
git commit -m "chore: scaffold NeoForge 1.21.1 project with Epic Fight dependency"
```

---

### Tarea 2: reglas de movilidad (núcleo puro)

**Archivos:**
- Crear en `mobility/core/`: `MobilityMove`, `RejectReason`, `Flag`, `Side`, `Decision`, `MobilityFacts`, `MobilityTuning`, `MobilityState`, `MobilityRules`, `StaminaPort`, `MobilityService`
- Pruebas en `src/test/java/dev/doomforge/mobility/core/`: `TestFixtures`, `MobilityRulesTest`, `MobilityStateTest`, `MobilityServiceTest`

**Interfaces:**
- Produce (todo en `dev.doomforge.mobility.core`):

```java
public enum MobilityMove { DOUBLE_JUMP, AIR_DASH }
public enum RejectReason { BAD_STATE, WRONG_MODE, ON_GROUND, LOCKED, TOO_SOON, NO_CHARGES, NO_STAMINA }
public enum Flag { GROUNDED, IN_FLUID, CLIMBING, RIDING, FLYING, GLIDING, SPECTATOR,
                   ELYTRA_EQUIPPED, MAY_FLY, BATTLE_MODE, MOVEMENT_LOCKED, NATIVE_AIR_JUMP }
public enum Side { CLIENT, SERVER }

public record Decision(boolean accepted, RejectReason reason, float staminaCost) {
    public static Decision accept(float staminaCost);      // reason == null
    public static Decision reject(RejectReason reason);    // staminaCost == 0
}

public record MobilityFacts(Set<Flag> flags, float stamina, float costMultiplier, long gameTime) {
    public boolean has(Flag flag);
}

public record MobilityTuning(boolean requireBattleMode, int maxAirJumps, int maxAirDashes,
        int minTicksBetweenMoves, int minAirTicks, int serverTimingSlack,
        float doubleJumpCost, float airDashCost, double doubleJumpVelocity,
        double dashSpeed, int dashTicks, double dashExitSpeed, int dashIFrameTicks,
        double airControlBoost, double airControlMaxSpeed) {   // reemplazados por airResponsiveness (D-036)
    public static MobilityTuning defaults();   // false,1,1,4,3,2,2.0f,3.0f,0.42,0.8,4,0.25,6,0.015,0.35
    public MobilityTuning withRequireBattleMode(boolean value);
    public MobilityTuning withCharges(int maxAirJumps, int maxAirDashes);
    public MobilityTuning withMinTicks(int minTicksBetweenMoves);
    public float cost(MobilityMove move);              // doubleJumpCost o airDashCost
    public int minGapAfter(MobilityMove last);         // AIR_DASH: max(minTicksBetweenMoves, dashTicks); si no, minTicksBetweenMoves
}

public final class MobilityState {
    public MobilityState();                       // en el suelo, contadores en 0, flight 0, sin último movimiento
    public int airJumpsUsed();
    public int airDashesUsed();
    public int flight();                          // veces que dejó el suelo
    public int airTicks();                        // ticks desde que dejó el suelo; 0 en el suelo
    public MobilityMove lastMove();               // null si no hay
    public void record(MobilityMove move, long gameTime, MobilityTuning tuning);
    public void tickGround(boolean grounded);     // true: land(). false: si el tick anterior estaba en el suelo, flight++; airTicks++
    public void land();                           // contadores y airTicks a 0; marca "en el suelo"
    public boolean tooSoon(long gameTime, MobilityTuning tuning, int slack);  // gameTime - último < max(0, minGapAfter(último) - slack)
    public boolean invulnerableAt(long gameTime); // dashStart <= gameTime <= dashStart + dashIFrameTicks; dashStart = momento del último AIR_DASH registrado (no lo borra un DOUBLE_JUMP posterior); false si nunca hubo dash
    public boolean applyRejection(int flight, int airJumpsUsed, int airDashesUsed); // si flight coincide, copia contadores y devuelve true
}

public final class MobilityRules {
    public static Decision decide(MobilityMove move, MobilityState state, MobilityFacts facts,
                                  MobilityTuning tuning, Side side);
}

@FunctionalInterface public interface StaminaPort { boolean consume(float amount); }

public final class MobilityService {           // lado servidor
    public static Decision request(MobilityMove move, MobilityState state, MobilityFacts facts,
                                   MobilityTuning tuning, StaminaPort stamina);
}
```

Costo efectivo: `tuning.cost(move) * facts.costMultiplier()`. Es el `staminaCost` de la decisión aceptada y lo que `MobilityService` pasa a `StaminaPort.consume`.

Cómo aplica `decide` el lado (diseño 7.2 y 7.4):
- Regla 4, solo `DOUBLE_JUMP`, solo `CLIENT`: `state.airTicks() < tuning.minAirTicks()` → `ON_GROUND`.
- Regla 6: `state.tooSoon(facts.gameTime(), tuning, side == SERVER ? tuning.serverTimingSlack() : 0)` → `TOO_SOON`.
- Regla 8: `facts.stamina() < costo efectivo` → `NO_STAMINA` (igual al costo se acepta).

- [ ] **Paso 1: escribir las pruebas que fallan.**

`TestFixtures` (clase de ayuda, sin pruebas):

```java
static final MobilityTuning T = MobilityTuning.defaults();
static MobilityFacts facts(float stamina, long time, Flag... flags);   // multiplicador 1.0
static MobilityState airborne(int ticks);                              // tickGround(true), luego tickGround(false) 'ticks' veces
```

Cada clase de prueba importa de forma estática `TestFixtures.*`, `MobilityMove.*`, `RejectReason.*`, `Flag.*` y `Side.*`. Ningún nombre se repite entre esos enums.

`MobilityRulesTest`:

```java
@Test void acceptsDoubleJumpInAir() {
    Decision d = MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100), T, CLIENT);
    assertTrue(d.accepted()); assertEquals(2.0f, d.staminaCost());
}
@Test void acceptsAirDashInAir() {
    assertEquals(3.0f, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100), T, CLIENT).staminaCost());
}
@Test void costIsScaledByMultiplier() {
    var heavy = new MobilityFacts(EnumSet.noneOf(Flag.class), 2.9f, 1.5f, 100);
    assertEquals(NO_STAMINA, MobilityRules.decide(DOUBLE_JUMP, airborne(5), heavy, T, SERVER).reason());
    var enough = new MobilityFacts(EnumSet.noneOf(Flag.class), 3.0f, 1.5f, 100);
    assertEquals(3.0f, MobilityRules.decide(DOUBLE_JUMP, airborne(5), enough, T, SERVER).staminaCost());
}
@ParameterizedTest @EnumSource(value = Flag.class,
    names = {"IN_FLUID","CLIMBING","RIDING","FLYING","GLIDING","SPECTATOR"})
void rejectsInBadState(Flag flag) {
    for (MobilityMove m : MobilityMove.values())
        assertEquals(BAD_STATE, MobilityRules.decide(m, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
}
@ParameterizedTest @EnumSource(value = Flag.class, names = {"ELYTRA_EQUIPPED","MAY_FLY","NATIVE_AIR_JUMP"})
void doubleJumpYieldsToOtherAirJumpSources(Flag flag) {
    assertEquals(BAD_STATE, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, flag), T, CLIENT).reason());
    assertTrue(MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, flag), T, CLIENT).accepted());
}
@Test void battleModeRequirement() {
    var strict = T.withRequireBattleMode(true);
    assertEquals(WRONG_MODE, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100), strict, CLIENT).reason());
    assertTrue(MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, BATTLE_MODE), strict, CLIENT).accepted());
}
@Test void rejectsOnGround() {
    assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100, GROUNDED), T, CLIENT).reason());
}
@Test void doubleJumpNeedsAirTimeOnClientOnly() {
    assertEquals(ON_GROUND, MobilityRules.decide(DOUBLE_JUMP, airborne(2), facts(15f, 100), T, CLIENT).reason());
    assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(3), facts(15f, 100), T, CLIENT).accepted());
    assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(0), facts(15f, 100), T, SERVER).accepted());
    assertTrue(MobilityRules.decide(AIR_DASH, airborne(1), facts(15f, 100), T, CLIENT).accepted());
}
@Test void rejectsWhenLocked() {
    assertEquals(LOCKED, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, MOVEMENT_LOCKED), T, CLIENT).reason());
}
@Test void rejectsTooSoon() {
    var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
    assertEquals(TOO_SOON, MobilityRules.decide(AIR_DASH, s, facts(15f, 103), T, CLIENT).reason());
    assertTrue(MobilityRules.decide(AIR_DASH, s, facts(15f, 104), T, CLIENT).accepted());
}
@Test void serverToleratesLateRequests() {
    var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
    assertEquals(TOO_SOON, MobilityRules.decide(AIR_DASH, s, facts(15f, 101), T, SERVER).reason());
    assertTrue(MobilityRules.decide(AIR_DASH, s, facts(15f, 102), T, SERVER).accepted());
}
@Test void noMoveOverlapsARunningDash() {
    var fast = T.withMinTicks(2);
    var s = airborne(5); s.record(AIR_DASH, 100, fast);
    assertEquals(TOO_SOON, MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 103), fast, CLIENT).reason());
    assertTrue(MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 104), fast, CLIENT).accepted());
}
@Test void rejectsWithoutCharges() {
    var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
    assertEquals(NO_CHARGES, MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 200), T, SERVER).reason());
    s.land();
    assertTrue(MobilityRules.decide(DOUBLE_JUMP, s, facts(15f, 200), T, SERVER).accepted());
}
@Test void zeroChargesDisablesMove() {
    assertEquals(NO_CHARGES, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(15f, 100), T.withCharges(0, 1), CLIENT).reason());
}
@Test void staminaBoundary() {
    assertEquals(NO_STAMINA, MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(1.99f, 100), T, CLIENT).reason());
    assertTrue(MobilityRules.decide(DOUBLE_JUMP, airborne(5), facts(2.0f, 100), T, CLIENT).accepted());
}
@Test void precedence() {
    assertEquals(BAD_STATE, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, GROUNDED, SPECTATOR), T, CLIENT).reason());
    assertEquals(ON_GROUND, MobilityRules.decide(AIR_DASH, airborne(5), facts(15f, 100, GROUNDED, MOVEMENT_LOCKED), T, CLIENT).reason());
    assertEquals(LOCKED, MobilityRules.decide(AIR_DASH, airborne(5), facts(0f, 100, MOVEMENT_LOCKED), T, CLIENT).reason());
}
```

`MobilityStateTest`:

```java
@Test void dashWindowIncludesItsLastTick() {
    // The request is handled between server ticks; attacks land on the following ticks.
    var s = airborne(5); s.record(AIR_DASH, 100, T);
    assertTrue(s.invulnerableAt(100)); assertTrue(s.invulnerableAt(106)); assertFalse(s.invulnerableAt(107));
}
@Test void laterDoubleJumpKeepsDashWindow() {
    var s = airborne(5); s.record(AIR_DASH, 100, T); s.record(DOUBLE_JUMP, 104, T);
    assertTrue(s.invulnerableAt(105));
}
@Test void doubleJumpOpensNoWindow() {
    var s = airborne(5); s.record(DOUBLE_JUMP, 100, T);
    assertFalse(s.invulnerableAt(100));
}
@Test void freshStateIsNeverTooSoonNorInvulnerable() {
    var s = new MobilityState();
    assertFalse(s.tooSoon(0, T, 0)); assertFalse(s.invulnerableAt(0)); assertNull(s.lastMove());
}
@Test void takeOffCountsFlightsAndAirTicks() {
    var s = new MobilityState();
    s.tickGround(false); s.tickGround(false);
    assertEquals(1, s.flight()); assertEquals(2, s.airTicks());
    s.tickGround(true); assertEquals(0, s.airTicks());
    s.tickGround(false); assertEquals(2, s.flight());
}
@Test void landResetsBothCounters() {
    var s = airborne(5); s.record(DOUBLE_JUMP, 100, T); s.record(AIR_DASH, 110, T); s.land();
    assertEquals(0, s.airJumpsUsed()); assertEquals(0, s.airDashesUsed());
}
@Test void rejectionSyncsCharges() {
    var s = airborne(5); s.record(DOUBLE_JUMP, 100, T); s.record(AIR_DASH, 110, T);
    assertTrue(s.applyRejection(s.flight(), 1, 0));
    assertEquals(1, s.airJumpsUsed()); assertEquals(0, s.airDashesUsed());
}
@Test void staleRejectionIgnored() {
    var s = airborne(5); int old = s.flight(); s.record(AIR_DASH, 100, T);
    s.tickGround(true); s.tickGround(false); s.record(AIR_DASH, 200, T);
    assertFalse(s.applyRejection(old, 0, 0));
    assertEquals(1, s.airDashesUsed());
}
```

`MobilityServiceTest`:

```java
@Test void acceptedConsumesAndRecords() {
    var s = airborne(5); float[] spent = {0};
    Decision d = MobilityService.request(DOUBLE_JUMP, s, facts(15f, 100), T, a -> { spent[0] += a; return true; });
    assertTrue(d.accepted()); assertEquals(2.0f, spent[0]); assertEquals(1, s.airJumpsUsed());
}
@Test void rejectedDoesNotConsume() {
    var s = airborne(5); boolean[] called = {false};
    MobilityService.request(DOUBLE_JUMP, s, facts(15f, 100, GROUNDED), T, a -> { called[0] = true; return true; });
    assertFalse(called[0]); assertEquals(0, s.airJumpsUsed());
}
@Test void chargesTheScaledCost() {
    var s = airborne(5); float[] spent = {0};
    var heavy = new MobilityFacts(EnumSet.noneOf(Flag.class), 15f, 1.5f, 100);
    MobilityService.request(DOUBLE_JUMP, s, heavy, T, a -> { spent[0] += a; return true; });
    assertEquals(3.0f, spent[0]);
}
@Test void portRefusalBecomesNoStamina() {
    var s = airborne(5);
    Decision d = MobilityService.request(AIR_DASH, s, facts(15f, 100), T, a -> false);
    assertEquals(NO_STAMINA, d.reason()); assertEquals(0, s.airDashesUsed());
}
```

- [ ] **Paso 2: ejecutar y ver que fallan.** `./gradlew test` → falla de compilación; las clases no existen.

- [ ] **Paso 3: implementar las clases de "Interfaces".** `MobilityRules.decide` aplica las ocho reglas de la sección 7.2 del diseño, en ese orden, con los ajustes por lado descritos arriba. `MobilityService.request` llama a `decide(..., SERVER)`; si acepta, llama a `stamina.consume(d.staminaCost())`; si devuelve `false`, rechaza con `NO_STAMINA` sin tocar el estado; si devuelve `true`, llama a `state.record`.

- [ ] **Paso 4: ejecutar y ver que pasan.** `./gradlew test` → `BUILD SUCCESSFUL`, todas en verde.

- [ ] **Paso 5: comprobar el núcleo puro y hacer commit.** El comando de búsqueda de la regla 2 de `AGENTS.md` no imprime nada. Roadmap: Tarea 2 a "Hecha".

```bash
git add src/main/java/dev/doomforge/mobility/core src/test docs/context
git commit -m "feat: add pure mobility rules with unit tests"
```

---

### Tarea 3: matemática de dash, control aéreo, invulnerabilidad y barra (núcleo puro)

**Archivos:**
- Crear en `mobility/core/`: `Dir`, `DashMath`, `DashStep`, `DashRun`, `AirControl`, `HitFacts`, `IFrames`, `StaminaBar`
- Pruebas: `DashMathTest`, `DashRunTest`, `AirControlTest`, `IFramesTest`, `StaminaBarTest`

**Interfaces:**
- Consume: `TestFixtures` (`T`, `facts`) de la Tarea 2. Las pruebas importan de forma estática `TestFixtures.*` y `Flag.*`, como en la Tarea 2.
- Produce:

```java
public record Dir(double x, double z) { public static final Dir ZERO = new Dir(0, 0); public boolean isZero(); }

public final class DashMath {
    /** Unit vector on the XZ plane. yaw 0 looks toward +Z; strafe > 0 is left. No input means forward. */
    public static Dir direction(float yawDegrees, float forward, float strafe);
    /** Normalized copy; ZERO for NaN, infinite or near-zero input. */
    public static Dir sanitize(float x, float z);
    /** Scales (vx, vz) down so its length is at most max. */
    public static Dir clampHorizontal(double vx, double vz, double max);
}

public enum DashStep { IDLE, PUSH, EXIT }

public final class DashRun {
    public void start(Dir dir, int ticks);   // ticks <= 0: no arranca
    public boolean active();
    public Dir dir();
    /** PUSH exactly 'ticks' times, then EXIT once, then IDLE. */
    public DashStep step();
    /** Ends a running dash: the next step() returns EXIT. No effect when idle. */
    public void stop();
}

public final class AirControl {
    /** Air control applies: airborne, none of the blocking flags, battle-mode gate passed, no dash running, input pressed. */
    public static boolean allowed(MobilityFacts facts, MobilityTuning tuning, boolean dashActive, boolean hasInput);
    /** New horizontal velocity: v + a, never faster than |v|; unchanged when |v| > maxSpeed. */
    public static Dir steer(double vx, double vz, double ax, double az, double maxSpeed);
}

public record HitFacts(boolean hasAttacker, boolean explosion, boolean magic,
                       boolean bypassesArmor, boolean bypassesInvulnerability, boolean bypassesDodge) {}

public final class IFrames {
    /** Same filter as Epic Fight's dodge (design 7.5). */
    public static boolean blocks(boolean inWindow, boolean movementLocked, HitFacts hit);
}

public final class StaminaBar {
    public static boolean visible(boolean optionOn, boolean battleMode, float stamina, float max);
}
```

`AirControl.allowed` exige: ninguna de `GROUNDED`, `IN_FLUID`, `CLIMBING`, `RIDING`, `FLYING`, `GLIDING`, `SPECTATOR`, `MOVEMENT_LOCKED`; si `requireBattleMode`, `BATTLE_MODE`; `!dashActive`; `hasInput`.

- [ ] **Paso 1: escribir las pruebas que fallan.** Tolerancia `1e-4` en las comparaciones de `double`; `assertDir(x, z, dir)` es un ayudante local.

```java
// DashMathTest
@Test void forwardAtYawZeroIsPlusZ()   { assertDir(0, 1, DashMath.direction(0f, 1f, 0f)); }
@Test void forwardAtYaw90IsMinusX()    { assertDir(-1, 0, DashMath.direction(90f, 1f, 0f)); }
@Test void strafeLeftAtYawZeroIsPlusX(){ assertDir(1, 0, DashMath.direction(0f, 0f, 1f)); }
@Test void backwardAtYawZeroIsMinusZ() { assertDir(0, -1, DashMath.direction(0f, -1f, 0f)); }
@Test void diagonalIsNormalized()      { assertDir(0.7071, 0.7071, DashMath.direction(0f, 1f, 1f)); }
@Test void noInputMeansForward()       { assertDir(-0.7071, 0.7071, DashMath.direction(45f, 0f, 0f)); }
@Test void sanitizeNormalizes()        { assertDir(0.6, 0.8, DashMath.sanitize(3f, 4f)); }
@Test void sanitizeRejectsGarbage() {
    assertTrue(DashMath.sanitize(Float.NaN, 1f).isZero());
    assertTrue(DashMath.sanitize(Float.POSITIVE_INFINITY, 0f).isZero());
    assertTrue(DashMath.sanitize(0f, 0f).isZero());
}
@Test void clampScalesDown()           { assertDir(0.3, 0.4, DashMath.clampHorizontal(0.6, 0.8, 0.5)); }
@Test void clampLeavesSlowAlone()      { assertDir(0.1, 0.1, DashMath.clampHorizontal(0.1, 0.1, 0.25)); }

// DashRunTest
@Test void pushesExactlyFourTicksThenExits() {
    var r = new DashRun(); r.start(new Dir(0, 1), 4);
    assertTrue(r.active());
    for (int i = 0; i < 4; i++) assertEquals(DashStep.PUSH, r.step());
    assertEquals(DashStep.EXIT, r.step()); assertEquals(DashStep.IDLE, r.step());
    assertFalse(r.active());
}
@Test void zeroTicksNeverStarts() { var r = new DashRun(); r.start(new Dir(0, 1), 0); assertFalse(r.active()); assertEquals(DashStep.IDLE, r.step()); }
@Test void stopEndsWithExit() {
    var r = new DashRun(); r.start(new Dir(0, 1), 4); r.step(); r.stop();
    assertEquals(DashStep.EXIT, r.step()); assertEquals(DashStep.IDLE, r.step());
}
@Test void stopWhileIdleIsNoOp() { var r = new DashRun(); r.stop(); assertEquals(DashStep.IDLE, r.step()); }

// AirControlTest
@Test void steeringKeepsSpeed() {
    Dir v = AirControl.steer(0, 0.2, 0.015, 0, 0.35);
    assertEquals(0.2, Math.hypot(v.x(), v.z()), 1e-4); assertTrue(v.x() > 0);
}
@Test void brakingSlowsDown()   { assertDir(0, 0.185, AirControl.steer(0, 0.2, 0, -0.015, 0.35)); }
@Test void neverStartsMotion()  { assertDir(0, 0, AirControl.steer(0, 0, 0.015, 0, 0.35)); }
@Test void noHelpAboveCap()     { assertDir(0, 0.5, AirControl.steer(0, 0.5, 0.015, 0, 0.35)); }
@Test void allowedOnlyAirborneWithInput() {
    assertTrue(AirControl.allowed(facts(15f, 0), T, false, true));
    assertFalse(AirControl.allowed(facts(15f, 0, GROUNDED), T, false, true));
    assertFalse(AirControl.allowed(facts(15f, 0, MOVEMENT_LOCKED), T, false, true));
    assertFalse(AirControl.allowed(facts(15f, 0), T, true, true));
    assertFalse(AirControl.allowed(facts(15f, 0), T, false, false));
    assertFalse(AirControl.allowed(facts(15f, 0), T.withRequireBattleMode(true), false, true));
}

// IFramesTest
static HitFacts melee() { return new HitFacts(true, false, false, false, false, false); }
@Test void blocksAttackInsideWindow()  { assertTrue(IFrames.blocks(true, false, melee())); }
@Test void nothingOutsideWindow()      { assertFalse(IFrames.blocks(false, false, melee())); }
@Test void nothingWhileAttacking()     { assertFalse(IFrames.blocks(true, true, melee())); }
@Test void ignoresDamageWithoutAttacker() { assertFalse(IFrames.blocks(true, false, new HitFacts(false, false, false, false, false, false))); }
@Test void sameExclusionsAsEpicFightDodge() {
    assertFalse(IFrames.blocks(true, false, new HitFacts(true, true, false, false, false, false)));
    assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, true, false, false, false)));
    assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, false, true, false, false)));
    assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, false, false, true, false)));
    assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, false, false, false, true)));
}

// StaminaBarTest
@Test void hiddenWhenFull()      { assertFalse(StaminaBar.visible(true, false, 15f, 15f)); }
@Test void shownWhenSpent()      { assertTrue(StaminaBar.visible(true, false, 12f, 15f)); }
@Test void hiddenInBattleMode()  { assertFalse(StaminaBar.visible(true, true, 12f, 15f)); }
@Test void hiddenWhenOptionOff() { assertFalse(StaminaBar.visible(false, false, 12f, 15f)); }
@Test void hiddenWithoutPatch()  { assertFalse(StaminaBar.visible(true, false, 0f, 0f)); }
```

- [ ] **Paso 2: ejecutar y ver que fallan.** `./gradlew test` → falla de compilación.

- [ ] **Paso 3: implementar.**
  - `direction` usa la convención de Minecraft: frente = `(-sin(yaw), cos(yaw))`, izquierda = `(cos(yaw), sin(yaw))`, con `yaw` en radianes.
  - `steer`: si `|v| > maxSpeed`, devuelve `v`. Si no, `w = v + a`; si `|w| > |v|`, reescala `w` a `|v|`.

- [ ] **Paso 4: ejecutar y ver que pasan.** `./gradlew test` → todo en verde.

- [ ] **Paso 5: comprobar el núcleo puro y hacer commit.** Igual que la Tarea 2, paso 5.

```bash
git add src/main/java/dev/doomforge/mobility/core src/test docs/context
git commit -m "feat: add dash math, air control, i-frame and stamina bar rules"
```

---

### Tarea 4: puente con Epic Fight y comando de depuración

**Archivos:**
- Crear: `compat/epicfight/EpicFightBridge.java`, `compat/epicfight/client/EpicFightClientBridge.java`, `command/DebugCommand.java`
- Modificar: `DoomForge.java`

**Interfaces:**
- Produce:

```java
public final class EpicFightBridge {            // común: sin clases de cliente
    public static float stamina(Player player);            // 0 si no hay parche
    public static float maxStamina(Player player);         // 0 si no hay parche
    public static float costMultiplier(Player player);     // 1 si no hay parche
    public static boolean consumeStamina(ServerPlayer player, float amount);
    public static boolean isBattleMode(Player player);     // false si no hay parche
    public static boolean isMovementLocked(Player player); // false si no hay parche
    public static boolean hasNativeAirJump(Player player); // false si no hay parche
}

public final class EpicFightClientBridge {      // dev.doomforge.compat.epicfight.client; solo cliente
    /** Yaw to treat as "forward": Epic Fight's third-person camera yaw when that camera is active, else player yaw. */
    public static float forwardYaw(LocalPlayer player);
}
```

- [ ] **Paso 1: conseguir el `-sources.jar`.** Buscarlo en la caché de Gradle con el comando de `docs/context/epicfight-integration.md`. Si no está, seguir la ruta alternativa de ese mismo archivo (sincronizar en IntelliJ es un paso **[Persona]**; descargarlo pide permiso al dueño).

- [ ] **Paso 2: confirmar las firmas.** Comparar en el jar con esta tabla. Anotar cada resultado en `docs/context/epicfight-integration.md`, "Verificado en el workspace", con la etiqueta "coincide con el sources.jar" o la diferencia encontrada.

| Clase | Miembros que usa el puente |
|---|---|
| `yesman.epicfight.world.capabilities.EpicFightCapabilities` | `static PlayerPatch<?> getPlayerPatch(Player)` (anulable) |
| `yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch` | `getStamina()`, `getMaxStamina()`, `setStamina(float)`, `getModifiedStaminaConsume(float)`, `resetActionTick()`, `isEpicFightMode()`, `getEntityState()`, `SkillContainer getSkill(SkillSlot)` |
| `yesman.epicfight.skill.SkillContainer` | `hasSkill(Skill)` |
| `yesman.epicfight.api.animation.types.EntityState` | `movementLocked()` |
| `yesman.epicfight.skill.SkillSlots` | `MOVER` |
| `yesman.epicfight.registry.entries.EpicFightSkills` | `PHANTOM_ASCENT` (`DeferredHolder`) |
| `yesman.epicfight.api.client.camera.EpicFightCameraAPI` | `getInstance()`, `isTPSMode()`, `getForwardYRot()`. Anotar de qué depende `isTPSMode()` |

- [ ] **Paso 3: implementar `EpicFightBridge`.** Cada método obtiene el parche con `getPlayerPatch` y devuelve el valor por defecto de "Interfaces" si es `null`.
  - `costMultiplier` = `patch.getModifiedStaminaConsume(1.0F)`.
  - `consumeStamina`: si no hay parche o `patch.getStamina() < amount`, devuelve `false`. Si no, `patch.resetActionTick()`, luego `patch.setStamina(patch.getStamina() - amount)`, y devuelve `true`. Se compara a mano, no con `hasStamina`, para que "igual al costo" se acepte igual que en el núcleo.
  - `hasNativeAirJump` = `isEpicFightMode()` y `patch.getSkill(SkillSlots.MOVER)` no nulo y `hasSkill(EpicFightSkills.PHANTOM_ASCENT.get())`. Phantom Ascent solo actúa en modo batalla.

- [ ] **Paso 4: implementar `EpicFightClientBridge.forwardYaw`.** `isTPSMode() ? getForwardYRot() : player.getYRot()`.

- [ ] **Paso 5: implementar `DebugCommand`.** Registrar el oyente de `RegisterCommandsEvent` en `NeoForge.EVENT_BUS` (no en el bus del mod) desde el constructor de `DoomForge`. Comando `/doomforge debug`, permiso nivel 2, solo para jugadores:
  - `status` responde `stamina=<a>/<b> costMultiplier=<c> battleMode=<d> movementLocked=<e> nativeAirJump=<f>`.
  - `drain <amount>` llama a `consumeStamina` y responde `consumed=<true|false>`.

- [ ] **Paso 6: compilar y arrancar el servidor.** `./gradlew build` → `BUILD SUCCESSFUL`; servidor → `Done (`. El comando de búsqueda de la regla 1 de `AGENTS.md` no imprime nada.

- [ ] **Paso 7 [Persona]: probar en el juego.** Con `./gradlew runClient`, en un mundo con trucos:
  - `/doomforge debug status` → anotar el valor inicial de `battleMode`. Presionar R y repetir: el valor cambia.
  - **Recarga en modo normal (decide D-013):** en modo normal, `/doomforge debug drain 10`, esperar 5 segundos, `/doomforge debug status` → la estamina volvió a 15. **Si no se recarga, detenerse:** el dueño elige entre recarga propia o `requireBattleMode = true` por defecto.
  - En modo batalla: `/doomforge debug drain 5` → `consumed=true`; la barra de Epic Fight baja y vuelve a subir tras una pausa.
  - `/doomforge debug drain 100` → `consumed=false`.
  - Fuera del modo batalla la barra de Epic Fight no se ve (la investigación dice que la desliza fuera de la pantalla).
  - Anotar los resultados en `docs/context/epicfight-integration.md`, "Verificado en el workspace".

- [ ] **Paso 8: commit.** Roadmap: Tarea 4 a "Hecha".

```bash
git add src/main/java/dev/doomforge docs/context
git commit -m "feat: add Epic Fight bridge and debug command"
```

---

### Tarea 5: configuración, red y autoridad del servidor

**Archivos:**
- Crear: `config/ServerConfig.java`, `mobility/MobilityAttachments.java`, `mobility/FactsReader.java`, `mobility/MobilityTicker.java`
- Crear: `mobility/net/MobilityRequestPayload.java`, `MobilityRejectedPayload.java`, `MobilityNetwork.java`
- Crear: `mobility/server/ServerMobility.java`, `DashInvulnerability.java`
- Modificar: `DoomForge.java`, `command/DebugCommand.java`, `compat/epicfight/EpicFightBridge.java`

**Interfaces:**
- Consume: todo lo de las Tareas 2, 3 y 4.
- Produce:

```java
public final class ServerConfig {
    public static final ModConfigSpec SPEC;        // sección [mobility], una clave por campo de MobilityTuning
    public static MobilityTuning tuning();         // MobilityTuning.defaults() mientras !SPEC.isLoaded()
}

public final class MobilityAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY;   // NeoForgeRegistries.ATTACHMENT_TYPES
    public static final Supplier<AttachmentType<MobilityState>> STATE;  // sin serializar: no se copia al morir
    public static MobilityState state(Player player);
}

public final class FactsReader {                   // común
    public static MobilityFacts read(Player player);
}

public final class MobilityTicker {                // común; oyentes en NeoForge.EVENT_BUS
    public static void onPlayerTick(PlayerTickEvent.Post event);
    public static void onFall(LivingFallEvent event);
    public static void onFlyableFall(PlayerFlyableFallEvent event);
    public static long lastServerLanding(ServerPlayer player);   // momento del último land() por evento de caída; -1 si ninguno
}

public record MobilityRequestPayload(MobilityMove move, float dirX, float dirZ, int flight)
    implements CustomPacketPayload;    // doomforge:mobility_request, cliente -> servidor
public record MobilityRejectedPayload(MobilityMove move, RejectReason reason, int flight,
                                      int airJumpsUsed, int airDashesUsed)
    implements CustomPacketPayload;    // doomforge:mobility_rejected, servidor -> cliente

public final class MobilityNetwork {
    public static void register(RegisterPayloadHandlersEvent event);   // registrar("1")
}

public final class ServerMobility {
    public static Decision request(ServerPlayer player, MobilityMove move, Dir dir, int flight);
}

public final class DashInvulnerability {
    public static boolean blocks(ServerPlayer player, DamageSource source);
    public static void onIncomingDamage(LivingIncomingDamageEvent event);   // prioridad LOWEST
}

// Añadido a EpicFightBridge:
public static boolean bypassesDodge(DamageSource source);   // etiqueta epicfight:bypass_dodge
public static void registerDodgeWindow(BiPredicate<ServerPlayer, DamageSource> blocks);
```

- [ ] **Paso 1: `ServerConfig`.** Claves, valores por defecto y rangos de la sección 7.3 del diseño. Registrar en `DoomForge` con `container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC)`.

- [ ] **Paso 2: `MobilityAttachments`.** `AttachmentType.builder(() -> new MobilityState()).build()`, sin `serialize` ni `copyOnDeath`: el estado nace limpio en cada objeto jugador, también al reaparecer y al volver del End. Registrar `REGISTRY` en el bus del mod.

- [ ] **Paso 3: `FactsReader.read`.**

| Bandera | Fuente |
|---|---|
| `GROUNDED` | `player.onGround()` |
| `IN_FLUID` | `player.isInWater() \|\| player.isInLava()` |
| `CLIMBING` | `player.onClimbable()` |
| `RIDING` | `player.isPassenger()` |
| `FLYING` | `player.getAbilities().flying` |
| `MAY_FLY` | `player.mayFly()` (extensión de NeoForge: creativo o atributo de vuelo) |
| `GLIDING` | `player.isFallFlying()` |
| `SPECTATOR` | `player.isSpectator()` |
| `ELYTRA_EQUIPPED` | `player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player)` |
| `BATTLE_MODE`, `MOVEMENT_LOCKED`, `NATIVE_AIR_JUMP` | `EpicFightBridge` |

  `stamina` y `costMultiplier` vienen del puente. `gameTime` es `player.level().getGameTime()`.

- [ ] **Paso 4: `MobilityTicker`.** Registrar los tres oyentes en `NeoForge.EVENT_BUS` desde `DoomForge`.
  - `onPlayerTick`, en ambos lados y para cualquier jugador: `state.tickGround(grounded)`, con `grounded` verdadero si las banderas incluyen `GROUNDED`, `IN_FLUID`, `CLIMBING` o `RIDING`.
  - `onFall` y `onFlyableFall`, solo si la entidad es un `ServerPlayer`: `state.land()` y guardar el momento para `lastServerLanding`. Se disparan al procesar el paquete que aterriza, así que el servidor no se pierde un aterrizaje de un solo tick. Que `LivingFallEvent` se dispare tras un salto corto se confirma en el paso 10 (lo ve el dueño); el resultado va a `docs/context/tech-stack.md`.

- [ ] **Paso 5: mensajes de red.** Registrar ambos en `MobilityNetwork.register` (bus del mod) con `PayloadRegistrar`: `playToServer` para la petición y `playToClient` para el rechazo. Los manejadores corren en el hilo principal por defecto. El manejador de cliente se conecta en la Tarea 6; por ahora es uno vacío con la firma `(payload, context)`.

- [ ] **Paso 6: `ServerMobility.request`.** En este orden:
  1. `Dir clean = DashMath.sanitize((float) dir.x(), (float) dir.z())`.
  2. `Decision d = MobilityService.request(move, state, FactsReader.read(player), ServerConfig.tuning(), amount -> EpicFightBridge.consumeStamina(player, amount))`.
  3. Si rechaza: `PacketDistributor.sendToPlayer(player, new MobilityRejectedPayload(move, d.reason(), flight, state.airJumpsUsed(), state.airDashesUsed()))` y terminar.
  4. Si acepta: `player.resetFallDistance()`; sonido para los demás con `level.playSound(player, ...)` (excluye al propio jugador: él lo oye por la predicción de la Tarea 6); partículas con `ServerLevel.sendParticles(...)`, que sí le llegan.

  Efectos: doble salto → `SoundEvents.PHANTOM_FLAP` (volumen 0.4, tono 1.5) y 6 partículas `ParticleTypes.CLOUD` a los pies. Dash → `SoundEvents.PLAYER_ATTACK_SWEEP` (0.6, 1.4) y 8 partículas `ParticleTypes.POOF` desplazadas en contra de `clean`.

- [ ] **Paso 7: invulnerabilidad del dash.**
  - `DashInvulnerability.blocks(player, source)` = `IFrames.blocks(state.invulnerableAt(gameTime), EpicFightBridge.isMovementLocked(player), hit)`, con `hit` construido así: `hasAttacker` = `source.getEntity() != null`; `explosion` = `source.is(DamageTypeTags.IS_EXPLOSION)`; `magic` = `source.is(DamageTypes.MAGIC)`; `bypassesArmor` = `source.is(DamageTypeTags.BYPASSES_ARMOR)`; `bypassesInvulnerability` = `source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)`; `bypassesDodge` = `EpicFightBridge.bypassesDodge(source)`.
  - **Enganche principal, para jugadores con parche:** `EpicFightBridge.registerDodgeWindow(DashInvulnerability::blocks)`, llamado desde el constructor de `DoomForge`. Adentro: `EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(event -> {...}, "doomforge:dash_iframes", 2)`. Obtener el dañado con `event.getEntityPatch().getOriginal()` y la fuente con `event.getDamageSource()`; si el dañado es un `ServerPlayer` y el predicado da `true`, `event.cancel()`. Prioridad 2 corre antes que la guardia de Epic Fight (prioridad 1; mayor número corre antes). Cancelar ahí hace que el atacante registre el golpe como fallado. Este gancho recibe todo daño, no solo ataques: por eso el filtro de `IFrames` es imprescindible.
  - **Respaldo, para jugadores sin parche:** `onIncomingDamage` con `@SubscribeEvent(priority = EventPriority.LOWEST)` o `addListener(EventPriority.LOWEST, ...)`: si el dañado es un `ServerPlayer` y `blocks` da `true`, `event.setCanceled(true)`. Epic Fight procesa este mismo evento con prioridad normal; con la nuestra más baja, su enganche corre primero y no se pierde el "fallado".
  - Confirmar en el jar: `EpicFightDamageTypeTags.BYPASS_DODGE`, `TakeDamageEvent.Income#getEntityPatch` y `#getDamageSource`, y la sobrecarga `registerEvent(suscripción, String, int)`.

- [ ] **Paso 8: ampliar `DebugCommand`.** `/doomforge debug move <double_jump|air_dash>` llama a `ServerMobility.request(player, move, Dir.ZERO, state.flight())` y responde `accepted` o el motivo de rechazo. `status` añade `lastLanding=<lastServerLanding> now=<gameTime>`.

- [ ] **Paso 9: compilar, probar y arrancar el servidor.** `./gradlew build` → todo en verde; servidor → `Done (`.

- [ ] **Paso 10 [Persona]: probar en el juego.** En supervivencia y en modo batalla (R), para ver la barra de Epic Fight. Para las caídas largas, `/effect give @s minecraft:resistance 60 4` evita morir; quitarlo (`/effect clear @s`) en la prueba de daño de caída.
  - Hacer un salto normal en el lugar y luego `/doomforge debug status`: `lastLanding` es de hace pocos ticks. Confirma que el servidor ve aterrizajes de saltos cortos.
  - En el suelo, escribir `/doomforge debug move double_jump` → `ON_GROUND`. Así el comando queda en el historial del chat.
  - `/tp @s ~ ~150 ~`. Mientras cae: T, flecha arriba, Enter → `accepted`; la barra baja 2 y se ven partículas (el sonido no: el servidor no se lo manda al propio jugador).
  - En la misma caída, repetir T, flecha arriba, Enter → `NO_CHARGES`.
  - Otra caída desde 150 bloques, ejecutando el comando justo antes de tocar el suelo → sin daño de caída.
  - Cambiar `doubleJumpCost` a 20 en `run/config/doomforge-server.toml` (una copia en `run/saves/<mundo>/serverconfig/` tendría prioridad para ese mundo), salir y volver a entrar, repetir en el aire → `NO_STAMINA`. Devolver el valor a 2.0.

- [ ] **Paso 11: commit.** Roadmap: Tarea 5 a "Hecha".

```bash
git add src/main/java/dev/doomforge docs/context
git commit -m "feat: add server-authoritative mobility requests with i-frames"
```

---

### Tarea 6: doble salto en el cliente

**Archivos:**
- Crear: `mobility/client/ClientMobility.java`
- Modificar: `mobility/net/MobilityNetwork.java` (manejador de rechazo)

**Interfaces:**
- Consume: `MobilityRules.decide`, `MobilityState` (`record`, `applyRejection`, `flight`), `FactsReader.read`, `ServerConfig.tuning`, `MobilityRequestPayload`, `MobilityAttachments.state`.
- Produce:

```java
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientMobility {
    @SubscribeEvent public static void onMovementInput(MovementInputUpdateEvent event);
    public static void onRejected(MobilityRejectedPayload payload, IPayloadContext context);  // manejador de red, no oyente
    static boolean tryMove(LocalPlayer player, MobilityMove move, Dir dir);                   // usado por la Tarea 7
}
```

- [ ] **Paso 1: implementar `tryMove`.** `MobilityRules.decide(move, state, FactsReader.read(player), ServerConfig.tuning(), Side.CLIENT)` con el estado del jugador local. Si rechaza, devuelve `false` sin enviar nada. Si acepta, en este orden:
  1. Aplica el movimiento. Doble salto: `player.setDeltaMovement(v.x, tuning.doubleJumpVelocity(), v.z)`, con `v` la velocidad actual (la vertical se fija, no se suma). Dash: nada aquí; lo mueve el `DashRun` de la Tarea 7.
  2. `state.record(move, gameTime, tuning)` y `player.resetFallDistance()` (así Epic Fight no reproduce la animación de aterrizaje pesado).
  3. Sonido local con `player.playSound(...)`, los mismos de la Tarea 5.
  4. `PacketDistributor.sendToServer(new MobilityRequestPayload(move, (float) dir.x(), (float) dir.z(), state.flight()))`.
  5. Devuelve `true`.

- [ ] **Paso 2: implementar `onMovementInput`.** Detectar el flanco de subida de la **tecla** de salto, `Minecraft.getInstance().options.keyJump.isDown()`, comparándola con su valor del evento anterior. No usar `event.getInput().jumping`: Epic Fight escucha el mismo evento y lo pone en cero mientras bloquea el movimiento, lo que fabricaría un flanco falso al terminar un ataque. En el flanco, `tryMove(player, DOUBLE_JUMP, Dir.ZERO)`.

- [ ] **Paso 3: implementar `onRejected`.** `state.applyRejection(payload.flight(), payload.airJumpsUsed(), payload.airDashesUsed())` sobre el estado del jugador local. Conectar como manejador de `MobilityRejectedPayload` en `MobilityNetwork` con la referencia `ClientMobility::onRejected` (la excepción permitida por la regla 3 de `AGENTS.md`).
  Nota (D-028): se registra como lambda, no como referencia a método.

- [ ] **Paso 4: compilar y arrancar el servidor.** `./gradlew build` → todo en verde; servidor → `Done (` (confirma que `ClientMobility` no se carga en el servidor).

- [ ] **Paso 5 [Persona]: probar en el juego.**
  - Saltar y presionar Espacio en el aire → segundo salto y sonido. En modo batalla, la barra baja 2.
  - Un tercer Espacio en el mismo vuelo no hace nada.
  - Mantener Espacio presionado desde el suelo no dispara el doble salto.
  - Bajar una escalera de bloques presionando Espacio a cada rato: ningún doble salto accidental.
  - Saltar en el mismo lugar 20 veces seguidas, soltando y volviendo a presionar Espacio en el aire para el doble salto en cada una: los 20 funcionan. Ninguno queda sin sonido ni se rechaza.
  - En modo batalla, mantener Espacio durante un ataque aéreo: al terminar el ataque no sale un doble salto.
  - Con élitros equipados, Espacio en el aire empieza a planear, como siempre.
  - En creativo, doble Espacio activa el vuelo, sin sonido de doble salto.
  - En el agua, en una escalera de mano, montado y en espectador, Espacio se comporta como siempre.
  - Caer 30 bloques en modo batalla y hacer doble salto cerca del suelo: sin daño y sin animación de aterrizaje pesado.

- [ ] **Paso 6: commit.** Roadmap: Tarea 6 a "Hecha".

```bash
git add src/main/java/dev/doomforge docs/context
git commit -m "feat: add client-predicted double jump"
```

---

### Tarea 7: dash aéreo y control aéreo en el cliente

**Archivos:**
- Crear: `mobility/client/MobilityKeys.java`
- Crear: `src/main/resources/assets/doomforge/lang/en_us.json`, `es_es.json`
- Modificar: `mobility/client/ClientMobility.java`

**Interfaces:**
- Consume: `ClientMobility.tryMove`, `DashMath`, `DashRun`, `DashStep`, `AirControl`, `EpicFightClientBridge.forwardYaw`.
- Produce:

```java
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MobilityKeys {
    public static final KeyMapping AIR_DASH;    // "key.doomforge.air_dash", GLFW_KEY_V, categoría "key.categories.doomforge"
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent event);   // FML lo enruta al bus del mod
}
```

- [ ] **Paso 1: `MobilityKeys` y textos.** Tecla por defecto `V` (D-019). Claves de idioma: `key.doomforge.air_dash` ("Air Dash" / "Dash aéreo") y `key.categories.doomforge` ("DoomForge").

- [ ] **Paso 2: orden dentro de `onMovementInput`.** Después del doble salto de la Tarea 6, en este orden: disparo del dash, impulso sostenido, control aéreo.

- [ ] **Paso 3: disparo del dash.** Por cada `AIR_DASH.consumeClick()`:
  1. `Dir dir = DashMath.direction(EpicFightClientBridge.forwardYaw(player), input.forwardImpulse, input.leftImpulse)`.
  2. Si `tryMove(player, AIR_DASH, dir)` devuelve `true`, `dashRun.start(dir, tuning.dashTicks())`.

- [ ] **Paso 4: impulso sostenido.** Si el jugador tiene el movimiento bloqueado por Epic Fight, `dashRun.stop()`. Luego según `dashRun.step()`:
  - `PUSH`: `player.setDeltaMovement(dir.x * dashSpeed, 0, dir.z * dashSpeed)`.
  - `EXIT`: recortar la velocidad horizontal con `DashMath.clampHorizontal(vx, vz, dashExitSpeed)`, conservando la vertical.
  - `IDLE`: nada.
  - En `onRejected`, si el movimiento rechazado es `AIR_DASH` y `applyRejection` devolvió `true`, llamar a `dashRun.stop()`.

- [ ] **Paso 5: control aéreo.** (Reemplazado por D-036 el 2026-12-20: `airControlBoost` y `airControlMaxSpeed` ya no existen; ver diseño 7.8.) Si `AirControl.allowed(facts, tuning, dashRun.active(), hayEntrada)`:
  - `Dir a = DashMath.direction(forwardYaw, input.forwardImpulse, input.leftImpulse)` escalado por `airControlBoost`.
  - `Dir w = AirControl.steer(v.x, v.z, a.x(), a.z(), airControlMaxSpeed)` y `player.setDeltaMovement(w.x(), v.y, w.z())`.

- [ ] **Paso 6: compilar y arrancar el servidor.** `./gradlew build` → todo en verde; servidor → `Done (`.

- [ ] **Paso 7 [Persona]: probar en el juego.** Antes, en las opciones de Epic Fight, poner el modo de cámara en "siempre" (`ALWAYS`) para probar su cámara de tercera persona.
  - En el aire, Ctrl → impulso horizontal de unos 6 bloques (unos 7,5 desde D-034), sin caer durante el impulso. En modo batalla la barra baja 3.
  - Con A, S o D presionada, el dash sale en esa dirección respecto de la cámara.
  - Un segundo dash en el mismo vuelo no hace nada.
  - Salto, doble salto y dash en el mismo vuelo funcionan en cadena. Un doble salto presionado durante el dash no hace nada; presionado otra vez al terminar el dash, funciona.
  - Caer 20 bloques y hacer dash cerca del suelo → sin daño de caída.
  - En el aire, A y D giran y S frena con más fuerza que antes, pero mantener W no te hace más rápido que un salto normal.
  - Con la cámara de Epic Fight, en modo normal y en modo batalla, el dash sin dirección sale hacia donde apunta la cámara.
  - En modo batalla, empezar un ataque durante el dash: el dash se corta.
  - Ctrl en el agua, en una escalera de mano, montado, planeando con élitros, volando en creativo y en espectador: no hace nada.

- [ ] **Paso 8: commit.** Roadmap: Tarea 7 a "Hecha".

```bash
git add src/main docs/context
git commit -m "feat: add air dash and air control"
```

---

### Tarea 8: barra de estamina, matriz de pruebas y cierre de la etapa

**Archivos:**
- Crear: `config/ClientConfig.java`, `mobility/client/StaminaHud.java`
- Modificar: `DoomForge.java`, `build.gradle` (segundo cliente de prueba)
- Modificar: `docs/context/roadmap.md`, `docs/context/worklog.md`, `docs/context/epicfight-integration.md`, `docs/context/decisions.md`

**Interfaces:**
- Produce:

```java
public final class ClientConfig {                  // dev.doomforge.config: sin clases de cliente
    public static final ModConfigSpec SPEC;         // [hud] showStaminaOutsideBattleMode = true
    public static boolean showStaminaOutsideBattleMode();
}

@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class StaminaHud {
    @SubscribeEvent public static void register(RegisterGuiLayersEvent event);   // registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, ...)
}
```

La barra hace falta: Epic Fight desliza la suya fuera de la pantalla en modo normal (D-013).

- [ ] **Paso 1: `ClientConfig`.** Registrar en `DoomForge` con `container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC)`.

- [ ] **Paso 2: implementar `StaminaHud`.** La capa no dibuja nada si `Minecraft.getInstance().options.hideGui` (F1), ni si `StaminaBar.visible(...)` da `false`. Si no, una barra horizontal de 81 por 5 píxeles sobre la barra de experiencia, relleno proporcional a `stamina / max`, con `GuiGraphics.fill`. Sin texturas.

- [ ] **Paso 3: segundo cliente de prueba (opcional; el juego es en solitario, D-024).** En `build.gradle`, dentro de `neoForge { runs { ... } }`, añadir una ejecución `client2` de tipo cliente con argumentos `--username Dev2` y su propia carpeta de juego (`run-client2`). Confirmar en el workspace los nombres de propiedad de ModDevGradle (`programArguments`, `gameDirectory`). Añadir `run-client2/` a `.gitignore`.

- [ ] **Paso 4: compilar y arrancar el servidor.** `./gradlew build` → todo en verde; servidor → `Done (`.

- [ ] **Paso 5 [Persona]: matriz manual.** Marcar cada celda. Movimientos: doble salto, dash, cadena salto + doble salto + dash.

| Situación | Primera persona | Tercera persona |
|---|---|---|
| Modo normal | | |
| Modo batalla | | |
| Modo batalla con el objetivo fijado (tecla G) | | |

  Casos sueltos:
  - Morir en el aire tras gastar las cargas; al reaparecer y saltar, las cargas están disponibles.
  - Cruzar un portal del Nether y saltar: las cargas están disponibles.
  - Con armadura de netherita completa, el doble salto cuesta más de 2.
  - Con Phantom Ascent equipado en modo batalla, Espacio en el aire dispara un solo salto.
  - Fuera del modo batalla, la barra pequeña aparece al gastar estamina, desaparece al llenarse y se oculta con F1.

- [ ] **Paso 6 [Persona]: invulnerabilidad y servidor dedicado.**
  - **Invulnerabilidad (en solitario):** subir `dashIFrameTicks` a 20 en `run/config/doomforge-server.toml` y reingresar. Pasar en dash junto a un zombi o un vindicador que ataca: los golpes durante el dash no hacen daño; un golpe un segundo después sí. Devolver el valor a 6.
  - Hacer dash contra una pared y rozando esquinas: anotar si el servidor devuelve al jugador hacia atrás.
  - **Servidor dedicado:** tras el primer arranque, poner `online-mode=false` en `run/server.properties` (el cliente de desarrollo no tiene cuenta real). Arrancar el servidor y conectarse con `./gradlew runClient` a `localhost`: doble salto y dash funcionan igual que en solitario.
  - Opcional, si se hizo el paso 3: con `./gradlew runClient2`, el segundo jugador oye el sonido y ve las partículas del primero.

- [ ] **Paso 7: cerrar la etapa en la documentación.**
  - `docs/context/roadmap.md`: Tarea 8 y Etapa 1 a "Hecha", con la fecha.
  - `docs/context/worklog.md`: entrada con lo construido, lo que falló en las pruebas manuales y lo pendiente.
  - `docs/context/epicfight-integration.md`: todo lo confirmado, en "Verificado en el workspace".
  - `docs/context/decisions.md`: lo que se haya decidido durante la etapa.

- [ ] **Paso 8: commit.**

```bash
git add -A
git commit -m "feat: add stamina bar outside battle mode and close stage 1"
```

---

## Autorrevisión

- **Cobertura del diseño:** 7.1 → Tareas 5, 6, 7, 8. 7.2 → Tarea 2. 7.3 → Tarea 5 (paso 1). 7.4 → Tareas 2, 5 y 6. 7.5 → Tareas 3 y 5. 7.6 → Tareas 3, 4 y 7. Sección 11 → pasos de prueba de cada tarea; la predicción se prueba con `MobilityStateTest` (vuelos, rechazos) y `MobilityRulesTest` (lado cliente y servidor).
- **Fuera de este plan, a propósito:** animaciones (diseño 7.7), pruebas con Minecraft cargado (diseño 11), Etapas 2 a 4.
- **Lo que este plan no puede garantizar:** las firmas de Epic Fight se leyeron en la rama `1.21.1` (que dice ser 21.17.3) y no se han compilado. Las de NeoForge se confirmaron en su código fuente el 2026-12-19, sin compilar. La Tarea 4 (paso 2) y la Tarea 5 (pasos 4 y 7) existen para confirmarlas.
- **Revisión independiente del 2026-12-19:** este plan incorpora sus correcciones (prueba que no compilaba, firma del manejador de red, bus de los comandos, ruta de la configuración, vuelo creativo, borde del salto, tolerancia del servidor, rechazo que corrige, ventanas de dash e invulnerabilidad, control aéreo sin velocidad extra).
