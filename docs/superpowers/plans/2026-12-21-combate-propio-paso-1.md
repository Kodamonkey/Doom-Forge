# Combate propio, paso 1 (combo de espada): plan de implementación

> **Para agentes:** con Claude Code, usar `superpowers:subagent-driven-development` o `superpowers:executing-plans`. Con otro agente, ejecutar tarea por tarea, en orden, y detenerse en cada paso **[Persona]**. Los pasos usan casillas (`- [ ]`) para marcar avance; el estado que manda es la tabla de `docs/context/roadmap.md`.

**Meta:** con una espada en la mano principal, el clic izquierdo encadena tres golpes propios mientras el jugador se mueve; el dash y los hechizos cortan el golpe; los golpes se ven en primera y tercera persona y los ven los demás; Epic Fight queda callado mientras el combate propio está encendido.

**Arquitectura:**
- Las reglas viven en núcleos puros con pruebas:
  - `dev.doomforge.combat.core`: máquina del combo, arco de golpe, cuentas de daño;
  - `dev.doomforge.anim.core`: muestreo de fotogramas, estirado de tiempo, reproducción y lectura del formato.
- El cliente toma los clics antes que Minecraft y Epic Fight, predice el combo al instante y avisa al servidor.
- El servidor corre la misma máquina, elige objetivos y aplica el daño en el tick de impacto. Avisa a quienes ven al jugador para que dibujen la animación.
- La animación cambia el modelo del jugador por uno propio (sin mixin, con una línea de *access transformer*) y dibuja a mano el brazo y el arma en primera persona.

**Tecnología:** Java 21, NeoForge 21.1.268, Epic Fight 21.17.3.1 (todavía instalado), JUnit 5. Versiones en `docs/context/tech-stack.md`.

**Diseño:** `docs/superpowers/specs/2026-12-21-combate-propio-design.md`, aprobado por el dueño el 2026-12-21. Este plan cubre solo el **paso 1** (sección 13). Quien ejecute lee las secciones 2, 4, 6, 7, 9, 11, 14, 15 y 17.

**Contexto obligatorio antes de empezar:**
- `AGENTS.md`.
- `docs/context/research/2026-12-21-combate-propio-base-tecnica.md`, secciones 1, 3 y 4.
- `docs/context/epicfight-integration.md`.

Los datos de API de este plan salen de hojas verificadas contra las fuentes de NeoForge 21.1.268 y el jar de Epic Fight 21.17.3.1 (2026-12-21). Cuando una línea dice **"comprobar al compilar"**, la firma no estaba en esas hojas: si no compila, se busca la equivalente en las fuentes y se anota en el informe de la tarea.

## Antes de la Tarea 1

- Trabajar en la rama `combate-propio`, que ya existe. Nada se sube a GitHub sin que el dueño lo pida.
- En `docs/context/roadmap.md`:
  - la fila "Combate propio" pasa a "En curso (paso 1)" y su columna de plan apunta a este archivo;
  - se agrega una tabla "Combate propio, paso 1: tareas" con las 8 tareas de este plan en "Pendiente".
- **Modo de juego en las pruebas manuales:** supervivencia con trucos activados, salvo donde un paso diga otra cosa.
- **Cómo arranca un agente el servidor dedicado:** como en el plan de la Etapa 1, sección "Cómo arranca un agente el servidor":
  - lanzarlo en segundo plano y esperar `Done (` en `run/logs/latest.log`;
  - detener solo ese proceso, por su PID.

## Restricciones globales

- **Reglas de siempre:**
  - `mod_id=doomforge`;
  - versiones fijadas de `tech-stack.md`;
  - reglas 1 a 9 de `AGENTS.md`;
  - ningún archivo de Epic Fight en el proyecto;
  - código y commits en inglés, documentación en español.
- **Sin mixins.** La única línea nueva del *access transformer* es `public net.minecraft.client.renderer.entity.LivingEntityRenderer model`.
- **Paquetes nuevos:**
  - `dev.doomforge.combat.core` y `dev.doomforge.anim.core`: puros, sin `net.minecraft`, `net.neoforged`, `yesman` ni `com.mojang`. Tampoco Gson: no está en el classpath de las pruebas unitarias (comprobado el 2026-12-21).
  - `dev.doomforge.combat` (común), `combat.net`, `combat.server`, `combat.client`, `anim.client`.
  - Lo de Epic Fight va en `dev.doomforge.compat.epicfight` (común) y `dev.doomforge.compat.epicfight.client` (cliente).
- **Red:** el manejador de red de cliente se registra con una **lambda**, no con una referencia a método (D-028).
- **Números iniciales**, todos en la sección `combat` de `doomforge-server.toml`:

  | Golpe | Impacto (tick) | Duración (ticks) | Daño (fracción del arma) | Empujón |
  |---|---|---|---|---|
  | 1 | 3 | 8 | 0,75 | 0,25 |
  | 2 | 3 | 8 | 0,75 | 0,25 |
  | 3 | 5 | 12 | 1,10 | 0,5 |

  - Ventana de encadenar: 10 ticks; el servidor suma 2 ticks de tolerancia.
  - Alcance extra: 0.
  - Arco: 100°.
  - Secundarios: 50 % del golpe, o el barrido de vanilla si da más, nunca más que el golpe.
- **Etiquetas:**
  - `doomforge:combo_weapons` = `#minecraft:swords`;
  - `doomforge:weapon_breakable` = telaraña y bambú.
- **Tipo de daño `doomforge:strike`:**
  - en `minecraft:bypasses_cooldown` y `minecraft:no_knockback` (sección 7.5 del diseño);
  - también en `minecraft:panic_causes`, `minecraft:is_player_attack` y `neoforge:is_physical`, que traen el golpe de jugador de vanilla. Así los animales huyen y los logros de "golpear" siguen andando (decisión del plan).
- **El clic derecho no cambia en el paso 1.**
- **Al terminar cada tarea:**
  - su fila en la tabla del roadmap pasa a "Hecha" o a "Código hecho; falta la prueba del dueño";
  - el commit incluye `docs/context`;
  - un commit por tarea.

## Foco de revisión

Lo que el diseño implica y que ninguna prueba cubriría sin pedirlo. Cada línea tiene su prueba en la tarea que es dueña del código.

1. **Clics sin parar o mensajes repetidos.** Un jugador (o un cliente modificado) aprieta en cada tick. Se espera:
   - nunca más rápido que el combo;
   - un solo clic guardado;
   - nunca un golpe acortado.

   Pruebas: `ComboStateTest.spamBuffersOnlyOne` y `ComboStateTest.pressDuringHitNeverShortensIt` (Tarea 1).
2. **Perder el arma a mitad de golpe** (cambiar de ranura, tirarla, que se rompa) o morir. Se espera que el golpe se cancele sin impacto, en los dos lados, y que la animación se detenga.
   - Pruebas: `ComboStateTest.losingWeaponCancelsBeforeImpact` y `ComboStateTest.badStateCancels` (Tarea 1).
   - Paso [Persona] de la Tarea 6.
3. **Un archivo de animación roto o ausente.** Se espera que se salte con un aviso en el registro y que el combate siga funcionando sin esa animación.
   - Pruebas: `ClipParserTest.rejectsMalformed` (Tarea 3).
   - Paso [Persona] de la Tarea 6.
4. **Jugador zurdo** (opción "mano principal: izquierda"). Se espera que el golpe lo dé el brazo que tiene la espada, en tercera y en primera persona.
   - Prueba: `PartPoseTest.mirrorNegatesYawRollAndSide` (Tarea 3).
   - Pasos [Persona] de las Tareas 6 y 7.
5. **El servidor rechaza un clic que el cliente aceptó.** Por ejemplo, una carga de la Descarga que el servidor todavía cree activa, o un aturdido de Epic Fight. Se espera que el cliente corte solo ese golpe, no uno posterior.
   - Prueba: `ComboStateTest.cancelSeqOnlyTouchesThatPress` (Tarea 1).

---

## Cambios tras la revisión de las Tareas 1 a 3 (2026-12-24)

Los bloques de prueba de las Tareas 1 a 3 quedan como se escribieron; manda el código. Las Tareas 5 y 6 ya están ajustadas a esto (D-047):

- **`ComboState.press`** tiene una forma más, con `boolean startOver` después de `seq`, y hay un lector `startsOver()`. El cliente envía ese dato con el clic. Sin él, la tolerancia de 2 ticks del servidor hacía que cliente y servidor jugaran golpes distintos.
- **Perder el arma a mitad de golpe** cancela, pero el siguiente golpe espera a que termine el tiempo del cortado. Solo `cancel()` (dash o hechizo) corta la recuperación.
- **`ClipPlayback`** recibe los tiempos en `double`. En un mundo con muchas horas, un `float` pierde la fracción del tick y la animación va a saltos.
- **Pendientes menores**, para resolver en la tarea que los usa:
  - Tarea 5: `cancelSeq` del golpe en curso también descartaba un clic guardado posterior. **Resuelto** en la Tarea 5.
  - Tarea 6: una animación `chained` salta a peso completo si la anterior ya se estaba desvaneciendo.
  - Tarea 6: `ClipParser.parse` espera un objeto. `ClipLibrary` comprueba antes que la raíz del archivo lo sea, y si no, lo salta con el mismo aviso.
- **Pendientes menores de la revisión de las Tareas 4 y 5** (2026-12-24). **Todos resueltos** el mismo día, junto con las Tareas 6 y 7, igual que los dos pendientes de la Tarea 6 de arriba:
  - Tarea 6, decidir antes de empezarla: el combo del cliente usa la hora del mundo, que retrocede cuando el servidor va lento. El golpe en curso dura de más. Arreglo propuesto: un contador de ticks propio del cliente.
  - Un clic en el mismo tick en que se cambia a la espada se pierde.
  - Si se mantiene el botón picando y se cambia a la espada, la grieta queda dibujada y el clic derecho no responde hasta soltar el botón.
  - Con el PvP apagado, un amigo más cerca de la mira ocupa el lugar del objetivo principal y el zombi recibe la mitad.
  - `requireBattleMode = true` junto con `combatEnabled = true` deja sin dash ni doble salto. Hoy solo lo avisa el comentario de la configuración.
  - Si el servidor descarta un clic guardado (por un aturdimiento, por ejemplo), no se lo dice al cliente.
  - Un golpe bloqueado del todo no suena distinto, y al jugador golpeado no se le inclina la cámara.
- **Revisión de las Tareas 6 y 7** (2026-12-24). Corregido: en primera persona la espada bajaba fuera de la vista cuando el golpe acertaba. Quedan sin corregir, por menores:
  - Con `/tick freeze`, el cliente da tajos y el servidor no: sus relojes son distintos.
  - Con un tridente de Propulsión acuática en la otra mano, la espada no gira con el jugador en primera persona.
  - Una espada de otro mod con su propia posición en la mano la pierde en primera persona.

---

## Estructura de archivos

```
src/main/java/dev/doomforge/
  DoomForge.java                                   + registros y oyentes del combate (Tareas 4 a 6)
  config/ServerConfig.java                         + sección combat -> ComboTuning (Tarea 4)
  mobility/core/MobilityState.java                 + lastDashStart, dashPushActive, endIFrames (Tarea 1)
  sorcery/core/SorceryState.java                   + castCount (Tarea 1)
  sorcery/client/ClientSorcery.java                + chargingBolt(), castCount() (Tarea 5)
  compat/epicfight/EpicFightSilencer.java          modo batalla callado (común) (Tarea 4)
  compat/epicfight/client/EpicFightClientSilencer.java   dibujo y cámara de Epic Fight callados (Tarea 4)
  combat/core/                                     PURO (Tareas 1 y 2)
    HitSpec  ComboTuning  ComboFlag  PressResult  ComboEvent  ComboState
    TargetFacts  ArcResult  ArcRule  StrikeMath
  combat/CombatWeapons.java                        etiquetas de armas y bloques (Tarea 4)
  combat/CombatDamage.java                         tipo de daño strike (Tarea 4)
  combat/CombatData.java  CombatAttachments.java   estado del combo por jugador y lado (Tarea 4)
  combat/CombatFacts.java                          Player -> Set<ComboFlag> (Tarea 4)
  combat/CombatClips.java                          golpe -> id de animación (Tarea 6)
  combat/net/ComboPressPayload  ComboRejectedPayload  PlayerAnimPayload  CombatNetwork   (Tareas 5 y 6)
  combat/server/ServerCombat.java                  autoridad: clics, cortes, impacto (Tareas 5 y 6)
  combat/server/StrikeExecutor.java                objetivos, daño, encantamientos, durabilidad (Tarea 5)
  combat/client/ClientCombat.java                  toma de clics, predicción, cortes (Tareas 5 y 6)
  combat/client/BodyFacing.java                    el torso mira hacia la mira (Tarea 6)
  anim/core/                                       PURO (Tarea 3)
    Ease  Mode  Part  FpPart  Layer  PartPose  Keyframe  Track  Clip
    ClipSampler  TimeWarp  ClipPlayback  ClipParser  ClipFormatException
  anim/client/PlainJson.java                       JsonElement -> árbol simple (Tarea 6)
  anim/client/ClipLibrary.java                     carga y recarga (F3+T) de player_animations (Tarea 6)
  anim/client/PlayerAnimations.java                animaciones en curso por entidad (Tarea 6)
  anim/client/AnimatedPlayerModel.java             modelo del jugador que aplica la pose (Tarea 6)
  anim/client/ModelSwap.java                       cambia el modelo en AddLayers (Tarea 6)
  anim/client/FirstPersonCombat.java               brazo y arma en primera persona (Tarea 7)
src/main/resources/
  META-INF/accesstransformer.cfg                   + LivingEntityRenderer model (Tarea 6)
  data/doomforge/damage_type/strike.json                                          (Tarea 4)
  data/minecraft/tags/damage_type/bypasses_cooldown.json, no_knockback.json,
      panic_causes.json, is_player_attack.json                                    (Tarea 4)
  data/neoforge/tags/damage_type/is_physical.json                                 (Tarea 4)
  data/doomforge/tags/item/combo_weapons.json                                     (Tarea 4)
  data/doomforge/tags/block/weapon_breakable.json                                 (Tarea 4)
  assets/doomforge/lang/en_us.json, es_es.json     + muertes por strike (Tarea 4)
  assets/doomforge/player_animations/sword_slash_1.json, _2.json, _3.json         (Tarea 6)
src/test/java/dev/doomforge/
  combat/core/   ComboStateTest  HitSpecTest  ArcRuleTest  StrikeMathTest
  anim/core/     EaseTest  ClipSamplerTest  TimeWarpTest  ClipPlaybackTest  PartPoseTest  ClipParserTest
                 TestJson (lector JSON mínimo, solo para pruebas)
  mobility/core/MobilityStateTest   + pruebas nuevas (Tarea 1)
  sorcery/core/SorceryStateTest     + castCount (Tarea 1)
```

---

### Tarea 1: Núcleo del combo

**Archivos:**
- Crear en `src/main/java/dev/doomforge/combat/core/`: `HitSpec.java`, `ComboTuning.java`, `ComboFlag.java`, `PressResult.java`, `ComboEvent.java`, `ComboState.java`.
- Modificar:
  - `mobility/core/MobilityState.java`;
  - `sorcery/core/SorceryState.java`.
- Pruebas:
  - `src/test/java/dev/doomforge/combat/core/ComboStateTest.java` y `HitSpecTest.java`;
  - añadir a `mobility/core/MobilityStateTest.java` y `sorcery/core/SorceryStateTest.java`.

**Interfaces:**
- Produce:
  - `record HitSpec(int impactTick, int durationTicks, float damageFraction, float knockback)`. El constructor compacto corrige los valores:
    - `durationTicks` al menos 1;
    - `impactTick` entre 0 y `durationTicks - 1`;
    - daño y empujón no negativos.
  - `record ComboTuning(boolean enabled, List<HitSpec> hits, int chainWindowTicks, double reachBonus, double arcDegrees, float secondaryFraction, int serverSlackTicks)`. Métodos:
    - el constructor copia `hits` con `List.copyOf`, y si viene vacía usa la de `defaults()`;
    - `static defaults()` = `(true, [HitSpec(3, 8, 0.75f, 0.25f), HitSpec(3, 8, 0.75f, 0.25f), HitSpec(5, 12, 1.10f, 0.5f)], 10, 0.0, 100.0, 0.5f, 2)`;
    - `HitSpec hit(int index)`: da la vuelta con módulo;
    - `int hitCount()`;
    - `int chainWindow(boolean server)` = `chainWindowTicks + (server ? serverSlackTicks : 0)`;
    - `ComboTuning withEnabled(boolean)`.
  - `enum ComboFlag { NO_WEAPON, BAD_STATE, USING_ITEM, CHARGING_BOLT, LOCKED, DASHING }`.
  - `enum PressResult { STARTED, BUFFERED, IGNORED }`.
  - `record ComboEvent(Type type, int hit, int seq)` con `enum Type { STARTED, IMPACT, ENDED, CANCELLED }`.
  - `final class ComboState`, que no es seguro entre hilos (una instancia por jugador y por lado). Métodos:
    - `PressResult press(long now, int seq, Set<ComboFlag> flags, ComboTuning t, boolean server)`;
    - `List<ComboEvent> tick(long now, Set<ComboFlag> flags, ComboTuning t, boolean server)`;
    - `void cancel()`;
    - `boolean cancelSeq(int seq)`;
    - lectores `active()`, `hitIndex()`, `hitStart()`, `activeSeq()`, `buffered()`.
  - En `MobilityState`:
    - `long lastDashStart()`: el tick del último dash aceptado, o `Long.MIN_VALUE` si no hubo;
    - `boolean dashPushActive(long now, MobilityTuning t)`: verdadero si `dashStart <= now < dashStart + t.dashTicks()`;
    - `void endIFrames(long now)`: si `invulnerableAt(now)`, pone `dashIFrames = (int) (now - dashStart - 1)`. No toca `hasDash` ni `dashStart`, que usa `groundDashTooSoon`.
  - En `SorceryState`: `int castCount()`, que sube 1 en cada `record(...)`. No se guarda ni viaja: no entra en `CODEC` ni en `STREAM_CODEC`.

Reglas que fija el diseño (sección 7) y que las pruebas comprueban:

- **`press`:**
  1. Combate apagado: `IGNORED`.
  2. Con cualquiera de `NO_WEAPON`, `BAD_STATE`, `USING_ITEM`, `CHARGING_BOLT` o `LOCKED`: `IGNORED`.
  3. Con un golpe en curso o con `DASHING`: `BUFFERED` si no había clic guardado (guarda `seq`); si ya había uno, `IGNORED`.
  4. Si no: el golpe empieza en `now` y la respuesta es `STARTED`.
- **Qué golpe empieza:** el siguiente al último terminado si `now - finDelÚltimo <= chainWindow(server)`; si no, el golpe 0. Después del último golpe de la lista viene el 0. Tras `cancel()`, siempre el 0.
- **`tick`** devuelve, en orden, todo lo que pasó desde el último `tick`. Eso incluye el `STARTED` de un `press` del mismo tick y el `CANCELLED` de un `cancel()`. Hace esto:
  1. Si hay golpe y (`NO_WEAPON` o `BAD_STATE` o combate apagado), cancela.
  2. Si hay golpe, con `elapsed = now - hitStart`:
     - `IMPACT` una sola vez, cuando `elapsed >= impactTick`;
     - `ENDED` cuando `elapsed >= durationTicks`.
  3. Sin golpe y con un clic guardado:
     - si `DASHING` sigue, espera;
     - si otro bloqueo de `press` aplica, descarta el clic;
     - si no, empieza el golpe en este mismo tick (`STARTED`, y `IMPACT` en el acto si el impacto es 0).
- **`cancel()`:**
  - si había golpe, agrega `CANCELLED`;
  - descarta el clic guardado;
  - el próximo golpe será el 0.
- **`cancelSeq(seq)`:**
  - si `seq` es el golpe en curso, hace `cancel()` y devuelve `true`;
  - si es el clic guardado, solo lo descarta y devuelve `false`;
  - si no, no hace nada.
- **Línea de tiempo:** un golpe que empieza en el tick S impacta en `S + impactTick` y termina en `S + durationTicks`. Un clic guardado empieza el siguiente golpe en ese mismo tick de fin.

- [ ] **Paso 1: escribir las pruebas que fallan**

```java
// ComboStateTest (import static ComboEvent.Type.*, PressResult.*)
static final ComboTuning T = ComboTuning.defaults();
static final Set<ComboFlag> OK = EnumSet.noneOf(ComboFlag.class);

/** Ticks from..to inclusive; each event as "tick TYPE hit". */
static List<String> run(ComboState c, long from, long to, Set<ComboFlag> f, boolean server) {
    List<String> out = new ArrayList<>();
    for (long t = from; t <= to; t++)
        for (ComboEvent e : c.tick(t, f, T, server)) out.add(t + " " + e.type() + " " + e.hit());
    return out;
}
static List<String> run(ComboState c, long from, long to) { return run(c, from, to, OK, false); }

@Test void singleHitTimeline() {
    ComboState c = new ComboState();
    assertEquals(STARTED, c.press(100, 1, OK, T, false));
    assertEquals(List.of("100 STARTED 0", "103 IMPACT 0", "108 ENDED 0"), run(c, 100, 130));
}
@Test void bufferedPressChainsOnEndTick() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    assertEquals(BUFFERED, c.press(102, 2, OK, T, false));
    assertEquals(List.of("103 IMPACT 0", "108 ENDED 0", "108 STARTED 1", "111 IMPACT 1", "116 ENDED 1"),
            run(c, 102, 130));
}
@Test void spamBuffersOnlyOne() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 100);
    List<PressResult> r = new ArrayList<>();
    for (int t = 101; t <= 106; t++) { r.add(c.press(t, t, OK, T, false)); run(c, t, t); }
    assertEquals(BUFFERED, r.get(0));
    assertTrue(r.subList(1, r.size()).stream().allMatch(x -> x == IGNORED));
    List<String> rest = run(c, 107, 140);
    assertEquals(1, rest.stream().filter(s -> s.endsWith("STARTED 1")).count());
    assertTrue(rest.stream().noneMatch(s -> s.endsWith("STARTED 2")));
}
@Test void pressDuringHitNeverShortensIt() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 104);
    c.press(105, 2, OK, T, false);
    List<String> log = run(c, 105, 109);
    assertTrue(log.contains("108 ENDED 0"));
    assertTrue(log.contains("108 STARTED 1"));
}
@Test void thirdHitThenBackToFirst() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    c.press(102, 2, OK, T, false); run(c, 102, 109);   // hit 1 starts at 108
    c.press(110, 3, OK, T, false);                     // buffered, hit 2 starts at 116
    assertEquals(List.of("111 IMPACT 1", "116 ENDED 1", "116 STARTED 2", "121 IMPACT 2", "128 ENDED 2"),
            run(c, 110, 130));
    c.press(131, 4, OK, T, false);
    assertEquals(0, c.hitIndex());
}
@Test void chainWindowResetsToFirstHit() {
    ComboState a = new ComboState();
    a.press(100, 1, OK, T, false); run(a, 100, 117);
    a.press(118, 2, OK, T, false);                     // 108 + 10: still chains
    assertEquals(1, a.hitIndex());
    ComboState b = new ComboState();
    b.press(100, 1, OK, T, false); run(b, 100, 118);
    b.press(119, 2, OK, T, false);
    assertEquals(0, b.hitIndex());
}
@Test void serverGetsSlackOnChainWindow() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, true); run(c, 100, 119, OK, true);
    c.press(120, 2, OK, T, true);                      // 108 + 10 + 2
    assertEquals(1, c.hitIndex());
}
@Test void cancelBeforeImpactSkipsImpact() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    c.cancel();
    assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 130));
    c.press(131, 2, OK, T, false);
    assertEquals(0, c.hitIndex());
}
@Test void dashingBuffersUntilPushEnds() {
    ComboState c = new ComboState();
    Set<ComboFlag> dash = EnumSet.of(ComboFlag.DASHING);
    assertEquals(BUFFERED, c.press(100, 1, dash, T, false));
    assertEquals(List.of(), run(c, 100, 105, dash, false));
    assertEquals(List.of("106 STARTED 0"), run(c, 106, 106));
}
@ParameterizedTest
@EnumSource(value = ComboFlag.class, names = {"NO_WEAPON", "BAD_STATE", "USING_ITEM", "CHARGING_BOLT", "LOCKED"})
void blockedStatesIgnorePress(ComboFlag f) {
    ComboState c = new ComboState();
    assertEquals(IGNORED, c.press(100, 1, EnumSet.of(f), T, false));
    assertFalse(c.active());
}
@Test void losingWeaponCancelsBeforeImpact() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 110, EnumSet.of(ComboFlag.NO_WEAPON), false));
}
@Test void badStateCancels() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 110, EnumSet.of(ComboFlag.BAD_STATE), false));
}
@Test void disabledIgnoresAndCancels() {
    ComboState c = new ComboState();
    assertEquals(IGNORED, c.press(100, 1, OK, T.withEnabled(false), false));
    c.press(100, 1, OK, T, false); c.tick(100, OK, T, false);
    assertEquals(CANCELLED, c.tick(101, OK, T.withEnabled(false), false).get(0).type());
}
@Test void cancelSeqOnlyTouchesThatPress() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    c.press(102, 2, OK, T, false);
    assertFalse(c.cancelSeq(2));           // drops the buffered press only
    assertTrue(c.active());
    assertFalse(c.cancelSeq(99));
    assertEquals(List.of("103 IMPACT 0"), run(c, 102, 107));
    assertTrue(c.cancelSeq(1));            // the active hit's own seq cancels it
    assertFalse(c.active());
    assertEquals(List.of("108 CANCELLED 0"), run(c, 108, 130));
}
@Test void bufferedPressDroppedWhenItCannotStart() {
    ComboState c = new ComboState();
    c.press(100, 1, OK, T, false); run(c, 100, 101);
    c.press(102, 2, OK, T, false); run(c, 102, 107);
    assertEquals(List.of("108 ENDED 0"), run(c, 108, 108, EnumSet.of(ComboFlag.USING_ITEM), false));
    assertEquals(List.of(), run(c, 109, 130));
}
@Test void zeroImpactFiresOnStartTick() {
    ComboTuning t = new ComboTuning(true, List.of(new HitSpec(0, 4, 1f, 0f)), 10, 0, 100, 0.5f, 2);
    ComboState c = new ComboState();
    c.press(100, 1, OK, t, false);
    assertEquals(List.of(STARTED, IMPACT), c.tick(100, OK, t, false).stream().map(ComboEvent::type).toList());
}

// HitSpecTest
@Test void clampsImpactIntoDuration() { assertEquals(7, new HitSpec(9, 8, 1f, 0f).impactTick()); }
@Test void durationAtLeastOne()       { assertEquals(1, new HitSpec(0, 0, 1f, 0f).durationTicks()); }
@Test void noNegatives()              { HitSpec h = new HitSpec(-2, 8, -1f, -1f);
                                        assertEquals(0, h.impactTick()); assertEquals(0f, h.damageFraction()); assertEquals(0f, h.knockback()); }
@Test void hitWrapsAround()           { assertEquals(ComboTuning.defaults().hit(0), ComboTuning.defaults().hit(3)); }
@Test void emptyHitsFallBackToDefaults() {
    assertEquals(3, new ComboTuning(true, List.of(), 10, 0, 100, 0.5f, 2).hitCount());
}

// MobilityStateTest (añadir; T y DASH como en las pruebas existentes)
@Test void lastDashStartIsMinWithoutDash() { assertEquals(Long.MIN_VALUE, new MobilityState().lastDashStart()); }
@Test void dashPushCoversDashTicks() {
    MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
    assertEquals(100, s.lastDashStart());
    assertTrue(s.dashPushActive(100, T)); assertTrue(s.dashPushActive(105, T));
    assertFalse(s.dashPushActive(106, T)); assertFalse(s.dashPushActive(99, T));
}
@Test void endIFramesClosesTheRestOfTheWindow() {
    MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
    s.endIFrames(103);
    assertFalse(s.invulnerableAt(103)); assertFalse(s.invulnerableAt(108));
}
@Test void endIFramesOnStartTickClosesAll() {
    MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
    s.endIFrames(100);
    assertFalse(s.invulnerableAt(100));
}
@Test void endIFramesKeepsGroundCooldown() {
    MobilityState s = new MobilityState(); s.record(MobilityMove.DASH, 100, T, true);
    s.endIFrames(101);
    assertTrue(s.groundDashTooSoon(105, T, 0));
}

// SorceryStateTest (añadir)
@Test void castCountCountsRecords() {
    SorceryState s = SorceryState.full(T);
    assertEquals(0, s.castCount());
    s.record(Spell.BOLT, 15f, T); s.record(Spell.AEGIS, 25f, T);
    assertEquals(2, s.castCount());
}
```

- [ ] **Paso 2: comprobar que fallan.** Correr `./gradlew test --tests "dev.doomforge.combat.core.*" --tests "dev.doomforge.mobility.core.MobilityStateTest" --tests "dev.doomforge.sorcery.core.SorceryStateTest"`. Se espera que no compile.
- [ ] **Paso 3: implementar** las clases y los métodos con las firmas y reglas de arriba.
- [ ] **Paso 4: comprobar que pasan.** `./gradlew build` en verde y la búsqueda de núcleo puro de `AGENTS.md` sin salida.
- [ ] **Paso 5: commit.** `feat: add combo state machine and dash/cast hooks for combat`, con su fila del roadmap.

---

### Tarea 2: Núcleo de objetivos y daño

**Archivos:**
- Crear en `combat/core/`: `TargetFacts.java`, `ArcResult.java`, `ArcRule.java`, `StrikeMath.java`.
- Pruebas: `ArcRuleTest.java`, `StrikeMathTest.java`.

**Interfaces:**
- Consume:
  - `HitSpec` y `ComboTuning` (Tarea 1);
  - `dev.doomforge.sorcery.core.Vec` (ya existe: `dot`, `length`, `normalized`, `isFinite`).
- Produce:
  - `record TargetFacts(int id, Vec toAim, double boxDistance, boolean visible, boolean secondaryEligible)`:
    - `toAim` va de los ojos al punto de puntería del objetivo (Tarea 5);
    - `boxDistance` es la distancia de los ojos a la caja del objetivo.
  - `record ArcResult(int principal, List<Integer> secondaries)` con `static final ArcResult NONE = new ArcResult(-1, List.of())` y `boolean hitsAnything()`.
  - `ArcRule.select(Vec look, double reach, List<TargetFacts> candidates, ComboTuning t) -> ArcResult` y `static double angleDegrees(Vec a, Vec b)`.
  - `StrikeMath`:
    - `float hitDamage(float weaponDamage, HitSpec spec)`;
    - `float secondaryDamage(float hitDamage, float secondaryFraction, float sweepRatio)`;
    - `float knockback(HitSpec spec, float enchantKnockback)`.

Reglas:
- **Candidato válido:** cumple las tres condiciones.
  - `visible`;
  - `boxDistance < reach` (estricto, como `Player.canInteractWithEntity`);
  - `angleDegrees(look, toAim) <= arcDegrees / 2`. Un `toAim` de largo casi cero (ojos dentro de la caja) cuenta como ángulo 0.
- **Mirada inválida:** con `look` de largo cero o no finito, el resultado es `NONE`.
- **Principal:** el válido de menor ángulo, con o sin `secondaryEligible`. Si dos empatan (diferencia menor que 1e-6), gana el de menor `boxDistance`.
- **Secundarios:** los demás válidos con `secondaryEligible`, en el orden de entrada.
- **`hitDamage`:** `weaponDamage * damageFraction`, sin bajar de 0.
- **`secondaryDamage`:** `min(hitDamage, max(secondaryFraction * hitDamage, 1 + sweepRatio * hitDamage))`.
- **`knockback`:** `spec.knockback() + 0.5f * enchantKnockback`. Vanilla da 0,5 de empujón por nivel de Retroceso.

- [ ] **Paso 1: escribir las pruebas que fallan**

```java
// ArcRuleTest
static final ComboTuning T = ComboTuning.defaults();
static final Vec NORTH = new Vec(0, 0, -1);
/** A target `yaw` degrees to the right of north (negative: left), `pitch` degrees up, at `dist`. */
static TargetFacts at(int id, double yaw, double pitch, double dist, boolean eligible) {
    double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
    Vec dir = new Vec(Math.sin(y) * Math.cos(p), Math.sin(p), -Math.cos(y) * Math.cos(p));
    return new TargetFacts(id, dir.scale(dist), dist, true, eligible);
}

@Test void principalIsClosestToCrosshair() {
    ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 30, 0, 2, true), at(2, 5, 0, 2, true), at(3, -20, 0, 2, true)), T);
    assertEquals(2, r.principal());
    assertEquals(List.of(1, 3), r.secondaries());
}
@Test void secondariesNeedEligibility() {
    ArcResult r = ArcRule.select(NORTH, 3, List.of(at(1, 5, 0, 2, true), at(2, 30, 0, 2, false)), T);
    assertEquals(List.of(), r.secondaries());
}
@Test void principalNeedsNoEligibility() {
    assertEquals(7, ArcRule.select(NORTH, 3, List.of(at(7, 0, 0, 2, false)), T).principal());
}
@Test void arcIsInclusiveAtHalfAngle() {
    assertEquals(1, ArcRule.select(NORTH, 3, List.of(at(1, 50, 0, 2, true)), T).principal());
    assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 50.5, 0, 2, true)), T).hitsAnything());
}
@Test void verticalCountsToo() {
    assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 0, 60, 2, true)), T).hitsAnything());
}
@Test void reachIsStrict() {
    assertFalse(ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 3.0, true)), T).hitsAnything());
    assertTrue(ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 2.99, true)), T).hitsAnything());
}
@Test void hiddenTargetsIgnored() {
    TargetFacts hidden = new TargetFacts(1, NORTH.scale(2), 2, false, true);
    assertFalse(ArcRule.select(NORTH, 3, List.of(hidden), T).hitsAnything());
}
@Test void eyeInsideBoxCountsAsCentered() {
    TargetFacts inside = new TargetFacts(4, Vec.ZERO, 0, true, true);
    assertEquals(4, ArcRule.select(NORTH, 3, List.of(at(1, 10, 0, 1, true), inside), T).principal());
}
@Test void tieGoesToNearer() {
    assertEquals(2, ArcRule.select(NORTH, 3, List.of(at(1, 0, 0, 2.5, true), at(2, 0, 0, 1.5, true)), T).principal());
}
@Test void badLookHitsNothing() {
    assertFalse(ArcRule.select(Vec.ZERO, 3, List.of(at(1, 0, 0, 2, true)), T).hitsAnything());
}

// StrikeMathTest
static final HitSpec H1 = new HitSpec(3, 8, 0.75f, 0.25f);
@Test void hitDamageScalesWeapon()         { assertEquals(4.5f, StrikeMath.hitDamage(6f, H1), 1e-6); }
@Test void secondaryIsHalfWithoutSweep()   { assertEquals(2.25f, StrikeMath.secondaryDamage(4.5f, 0.5f, 0f), 1e-6); }
@Test void secondaryUsesSweepWhenHigher()  { assertEquals(4.375f, StrikeMath.secondaryDamage(4.5f, 0.5f, 0.75f), 1e-6); }
@Test void secondaryNeverExceedsHit()      { assertEquals(1.0f, StrikeMath.secondaryDamage(1.0f, 0.5f, 0.75f), 1e-6); }
@Test void knockbackAddsHalfPerEnchantLevel() { assertEquals(1.25f, StrikeMath.knockback(H1, 2f), 1e-6); }
```

- [ ] **Paso 2: comprobar que fallan.** `./gradlew test --tests "dev.doomforge.combat.core.*"`. Se espera que no compile.
- [ ] **Paso 3: implementar** con las firmas y reglas de arriba.
- [ ] **Paso 4: comprobar que pasan.** `./gradlew build` en verde y la búsqueda de núcleo puro sin salida.
- [ ] **Paso 5: commit.** `feat: add strike arc and damage rules`, con su fila del roadmap.

---

### Tarea 3: Núcleo de animación

**Archivos:**
- Crear en `src/main/java/dev/doomforge/anim/core/`:
  - `Ease`, `Mode`, `Part`, `FpPart`, `Layer`;
  - `PartPose`, `Keyframe`, `Track`, `Clip`;
  - `ClipSampler`, `TimeWarp`, `ClipPlayback`, `ClipParser`, `ClipFormatException`.
- Pruebas en `src/test/java/dev/doomforge/anim/core/`:
  - `EaseTest`, `ClipSamplerTest`, `TimeWarpTest`, `ClipPlaybackTest`, `PartPoseTest`, `ClipParserTest`;
  - el ayudante `TestJson`.

**Interfaces:**
- Produce:
  - Enumeraciones:
    - `enum Ease { LINEAR, EASE_IN, EASE_OUT, EASE_IN_OUT }` con `float apply(float t)` y `static Ease byName(String)` (null si no existe). Nombres en el JSON: `linear`, `ease_in`, `ease_out`, `ease_in_out`.
    - `enum Mode { ADD, SET }`.
    - `enum Part { HEAD, BODY, RIGHT_ARM, LEFT_ARM }` con `Mode defaultMode()` (ADD para cabeza y torso, SET para los brazos), `Part mirror()` (intercambia los brazos), `String jsonName()` y `static Part byJsonName(String)`.
    - `enum FpPart { RIGHT_ARM, LEFT_ARM, ITEM }` con `jsonName()` y `byJsonName(String)`.
    - `enum Layer { UPPER, ARMS }` con `byJsonName`. En el paso 1 la capa solo se valida.
  - `record PartPose(float rotX, float rotY, float rotZ, float offX, float offY, float offZ)`:
    - rotaciones en grados; desplazamientos en píxeles (1/16 de bloque);
    - `static final PartPose ZERO`;
    - `static PartPose lerp(PartPose a, PartPose b, float t)`;
    - `PartPose mirrored()`: niega `rotY`, `rotZ` y `offX`.
  - `record Keyframe(float tick, PartPose pose, Ease ease)`. La curva gobierna el tramo que **llega** a este fotograma.
  - `record Track(Mode mode, List<Keyframe> keyframes)`. El constructor exige una lista no vacía con ticks estrictamente crecientes y la copia; si no, lanza `IllegalArgumentException`.
  - `record Clip(int lengthTicks, int contactTick, Layer layer, boolean loop, Map<Part, Track> parts, Map<FpPart, Track> firstPerson)`:
    - `contactTick` vale -1 si no hay marca;
    - los mapas se copian a `EnumMap` no modificables.
  - `ClipSampler`:
    - `static PartPose sample(Track track, float tick)`;
    - `static float localTick(Clip clip, float elapsed)`.
  - `TimeWarp.map(float elapsed, int clipContact, int clipLength, int targetContact, int targetDuration) -> float`.
  - `final class ClipPlayback`:
    - constantes `FADE_IN_TICKS = 1`, `FADE_OUT_TICKS = 3`;
    - constructor `(Clip clip, double startTick, int targetContact, int targetDuration, boolean chained)`;
    - `Optional<Sample> sample(Part part, double now)` y `Optional<Sample> sampleFirstPerson(FpPart part, double now)`;
    - `float weight(double now)`, `boolean finished(double now)`, `void stop(double now)`;
    - `record Sample(PartPose pose, Mode mode, float weight)`, anidado.
  - `ClipParser.parse(Map<String, ?> root) -> Clip`, que lanza `ClipFormatException` (checked, extiende `Exception`) con un mensaje que nombra el campo. El árbol es simple:
    - objetos `Map<String, ?>`, listas `List<?>`, números `Number`, textos `String`, booleanos `Boolean`;
    - lo produce `PlainJson` en el cliente (Tarea 6) y `TestJson` en las pruebas.
  - `TestJson.parse(String) -> Map<String, Object>` (solo en `src/test`): lector recursivo mínimo de objetos, listas, textos sin escapes raros, números como `Double`, `true`, `false` y `null`.

Reglas:
- **Curvas:**
  - `EASE_IN(t) = t²`;
  - `EASE_OUT(t) = 1 - (1 - t)²`;
  - `EASE_IN_OUT(t)` = `2t²` si `t < 0,5`, y si no `1 - (-2t + 2)² / 2`.
  - Todas dan 0 en 0 y 1 en 1.
- **`sample`:**
  - antes del primer fotograma, la pose del primero;
  - después del último, la del último;
  - entre `k_i` y `k_{i+1}`: `lerp(k_i.pose, k_{i+1}.pose, k_{i+1}.ease.apply(fracción))`.
- **`localTick`:** con `loop`, módulo positivo de `lengthTicks`; sin `loop`, el tiempo limitado a `[0, lengthTicks]`.
- **`TimeWarp.map`:** dos tramos lineales que llevan el contacto de la animación al impacto configurado y el largo a la duración configurada.
  - Sin contacto en alguno de los dos lados (valor negativo): `elapsed * clipLength / targetDuration`.
  - Primer tramo, con `elapsed <= targetContact`: `elapsed * clipContact / targetContact`. Si `targetContact == 0`, el resultado es `clipContact`.
  - Segundo tramo: `clipContact + (elapsed - targetContact) * (clipLength - clipContact) / (targetDuration - targetContact)`. Si el divisor es menor o igual que 0, el resultado es `clipLength`.
  - El resultado se limita a `[0, clipLength]`.
- **`ClipPlayback`:**
  - **Tiempo:** `e = now - startTick`, y `D` es `targetDuration`, o el tick en que se llamó `stop` si fue antes.
  - **Tick local:**
    - sin `loop`: `TimeWarp.map(min(e, D), clip.contactTick, clip.lengthTicks, targetContact, targetDuration)`;
    - con `loop`: `ClipSampler.localTick(clip, e)`.
  - **Peso:**
    - 0 si `e < 0`;
    - en la entrada, `chained ? 1 : clamp(e / FADE_IN_TICKS, 0, 1)`;
    - en `[D, D + FADE_OUT_TICKS)` baja de 1 a 0, con la pose congelada en el tick local de `D`;
    - termina (`finished`) en `D + FADE_OUT_TICKS`.
  - Una animación con `loop` sin `stop` nunca termina.
  - Si la pista no existe o terminó, `sample` está vacío.
  - **Modo:** el `Sample` lleva el modo de la pista. En primera persona siempre es ADD.
- **`ClipParser`, formato** (sección 9.3 del diseño):

```json
{
  "length": 8, "contact": 3, "layer": "upper", "loop": false,
  "parts": {
    "right_arm": { "mode": "set", "keyframes": [ { "tick": 0, "rot": [-130, 35, 25], "offset": [0, 0, 0], "ease": "ease_out" } ] }
  },
  "first_person": {
    "right_arm": { "keyframes": [ { "tick": 0, "rot": [0, 0, 0] } ] }
  }
}
```

  - **Campos de la animación:**
    - `length`: entero, al menos 1, obligatorio;
    - `contact`: entero en `[0, length]`, opcional (-1 si falta);
    - `layer`: `upper` o `arms`, obligatorio;
    - `loop`: opcional, `false` por defecto;
    - `parts` y `first_person`: opcionales, pero entre los dos debe haber al menos una pista.
  - **Claves de las pistas:**
    - en `parts`: `head`, `body`, `right_arm`, `left_arm`;
    - en `first_person`: `right_arm`, `left_arm`, `item`;
    - una clave desconocida es error.
  - **`mode`:** opcional en `parts` (`add` o `set`; si falta, el modo por defecto de la parte). En `first_person` es error.
  - **Fotograma:**
    - `tick`: número en `[0, length]`, estrictamente creciente;
    - `rot`: 3 números, opcional (0 si falta);
    - `offset`: 3 números, opcional (0 si falta);
    - `ease`: un nombre válido, opcional (`linear` si falta).
  - **Números:** un número no finito es error, y donde se pide un entero, un valor con decimales también.
  - **Pistas vacías:** una lista de fotogramas vacía es error.

- [ ] **Paso 1: escribir las pruebas que fallan**

```java
// EaseTest
@Test void endpointsFixed() { for (Ease e : Ease.values()) { assertEquals(0f, e.apply(0f), 1e-6); assertEquals(1f, e.apply(1f), 1e-6); } }
@Test void curves() {
    assertEquals(0.3f, Ease.LINEAR.apply(0.3f), 1e-6);
    assertEquals(0.25f, Ease.EASE_IN.apply(0.5f), 1e-6);
    assertEquals(0.75f, Ease.EASE_OUT.apply(0.5f), 1e-6);
    assertEquals(0.125f, Ease.EASE_IN_OUT.apply(0.25f), 1e-6);
    assertEquals(0.875f, Ease.EASE_IN_OUT.apply(0.75f), 1e-6);
}
@Test void byName() { assertEquals(Ease.EASE_OUT, Ease.byName("ease_out")); assertNull(Ease.byName("bounce")); }

// ClipSamplerTest
static Keyframe k(float tick, float rotX, Ease e) { return new Keyframe(tick, new PartPose(rotX, 0, 0, 0, 0, 0), e); }
static final Track TR = new Track(Mode.SET, List.of(k(2, 10, Ease.LINEAR), k(10, 90, Ease.EASE_IN)));
@Test void holdsFirstBeforeAndLastAfter() {
    assertEquals(10f, ClipSampler.sample(TR, 0).rotX(), 1e-5);
    assertEquals(90f, ClipSampler.sample(TR, 50).rotX(), 1e-5);
}
@Test void interpolatesWithArrivalEase() { assertEquals(30f, ClipSampler.sample(TR, 6).rotX(), 1e-5); } // 10 + 80 * 0.25
@Test void singleKeyframeIsConstant() {
    Track one = new Track(Mode.ADD, List.of(k(3, 5, Ease.LINEAR)));
    assertEquals(5f, ClipSampler.sample(one, 0).rotX(), 1e-5); assertEquals(5f, ClipSampler.sample(one, 9).rotX(), 1e-5);
}
@Test void localTickLoopsAndClamps() {
    Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.BODY, TR), Map.of());
    Clip once = new Clip(10, -1, Layer.UPPER, false, Map.of(Part.BODY, TR), Map.of());
    assertEquals(3f, ClipSampler.localTick(loop, 23), 1e-5); assertEquals(8f, ClipSampler.localTick(loop, -2), 1e-5);
    assertEquals(10f, ClipSampler.localTick(once, 23), 1e-5); assertEquals(0f, ClipSampler.localTick(once, -2), 1e-5);
}
@Test void trackRejectsUnsortedTicks() {
    assertThrows(IllegalArgumentException.class, () -> new Track(Mode.ADD, List.of(k(3, 0, Ease.LINEAR), k(3, 1, Ease.LINEAR))));
}

// TimeWarpTest
@Test void contactLandsOnTargetImpact() {
    assertEquals(4f, TimeWarp.map(3, 4, 10, 3, 8), 1e-5);
    assertEquals(10f, TimeWarp.map(8, 4, 10, 3, 8), 1e-5);
    assertEquals(2f, TimeWarp.map(1.5f, 4, 10, 3, 8), 1e-5);
    assertEquals(7f, TimeWarp.map(5.5f, 4, 10, 3, 8), 1e-5);
}
@Test void noContactStretchesLinearly() { assertEquals(5f, TimeWarp.map(4, -1, 10, 3, 8), 1e-5); }
@Test void zeroTargetContactStartsAtContact() { assertEquals(4f, TimeWarp.map(0, 4, 10, 0, 8), 1e-5); }
@Test void clampsOutside() { assertEquals(10f, TimeWarp.map(20, 4, 10, 3, 8), 1e-5); assertEquals(0f, TimeWarp.map(-1, 4, 10, 3, 8), 1e-5); }

// ClipPlaybackTest
static final Track LIN = new Track(Mode.SET, List.of(
        new Keyframe(0, new PartPose(0, 0, 0, 0, 0, 0), Ease.LINEAR),
        new Keyframe(10, new PartPose(100, 0, 0, 0, 0, 0), Ease.LINEAR)));
static final Clip C = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.RIGHT_ARM, LIN), Map.of());
@Test void fadesInWhenFresh() {
    ClipPlayback p = new ClipPlayback(C, 100, 3, 8, false);
    assertEquals(0f, p.weight(100), 1e-5); assertEquals(0.5f, p.weight(100.5f), 1e-5); assertEquals(1f, p.weight(101), 1e-5);
}
@Test void chainedStartsAtFullWeight() { assertEquals(1f, new ClipPlayback(C, 100, 3, 8, true).weight(100), 1e-5); }
@Test void fadesOutThenFinishes() {
    ClipPlayback p = new ClipPlayback(C, 100, 3, 8, true);
    assertEquals(1f, p.weight(108), 1e-5); assertEquals(0.5f, p.weight(109.5f), 1e-5);
    assertTrue(p.finished(111)); assertTrue(p.sample(Part.RIGHT_ARM, 111).isEmpty());
}
@Test void stopFadesFromNow() {
    ClipPlayback p = new ClipPlayback(C, 100, 3, 8, true);
    p.stop(104);
    assertEquals(0.5f, p.weight(105.5f), 1e-5); assertTrue(p.finished(107));
}
@Test void sampleUsesWarpedTime() {
    ClipPlayback p = new ClipPlayback(C, 100, 3, 8, true);
    assertEquals(40f, p.sample(Part.RIGHT_ARM, 103).orElseThrow().pose().rotX(), 1e-4);
    assertEquals(Mode.SET, p.sample(Part.RIGHT_ARM, 103).orElseThrow().mode());
}
@Test void missingTrackIsEmpty() { assertTrue(new ClipPlayback(C, 100, 3, 8, true).sample(Part.HEAD, 103).isEmpty()); }
@Test void loopNeverFinishes() {
    Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
    assertFalse(new ClipPlayback(loop, 0, -1, 10, true).finished(1000));
}

// PartPoseTest
@Test void lerpMixes() { assertEquals(5f, PartPose.lerp(PartPose.ZERO, new PartPose(10, 0, 0, 0, 0, 0), 0.5f).rotX(), 1e-6); }
@Test void mirrorNegatesYawRollAndSide() {
    assertEquals(new PartPose(10, -20, -30, -1, 2, 3), new PartPose(10, 20, 30, 1, 2, 3).mirrored());
    assertEquals(Part.LEFT_ARM, Part.RIGHT_ARM.mirror()); assertEquals(Part.HEAD, Part.HEAD.mirror());
}

// ClipParserTest
static final String FULL = """
    {"length": 8, "contact": 3, "layer": "upper", "loop": false,
     "parts": {
       "right_arm": {"keyframes": [{"tick": 0, "rot": [-130, 35, 25], "ease": "ease_out"},
                                   {"tick": 3, "rot": [-90, 0, 10], "offset": [1, 2, 3]}]},
       "body": {"mode": "set", "keyframes": [{"tick": 0}]}},
     "first_person": {"item": {"keyframes": [{"tick": 2, "rot": [20, 0, 0]}]}}}
    """;
@Test void parsesFullClip() throws Exception {
    Clip c = ClipParser.parse(TestJson.parse(FULL));
    assertEquals(8, c.lengthTicks()); assertEquals(3, c.contactTick()); assertEquals(Layer.UPPER, c.layer());
    Track arm = c.parts().get(Part.RIGHT_ARM);
    assertEquals(Mode.SET, arm.mode());
    assertEquals(Ease.EASE_OUT, arm.keyframes().get(0).ease());
    assertEquals(new PartPose(-90, 0, 10, 1, 2, 3), arm.keyframes().get(1).pose());
    assertEquals(Mode.SET, c.parts().get(Part.BODY).mode());
    assertEquals(PartPose.ZERO, c.parts().get(Part.BODY).keyframes().get(0).pose());
    assertEquals(20f, c.firstPerson().get(FpPart.ITEM).keyframes().get(0).pose().rotX(), 1e-6);
}
@Test void optionalFieldsDefault() throws Exception {
    Clip c = ClipParser.parse(TestJson.parse("""
        {"length": 4, "layer": "arms", "parts": {"head": {"keyframes": [{"tick": 1}]}}}"""));
    assertEquals(-1, c.contactTick()); assertFalse(c.loop());
    assertEquals(Mode.ADD, c.parts().get(Part.HEAD).mode());
    assertEquals(Ease.LINEAR, c.parts().get(Part.HEAD).keyframes().get(0).ease());
}
@ParameterizedTest
@ValueSource(strings = {
    "{\"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",                     // no length
    "{\"length\": 0, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",      // length 0
    "{\"length\": 2.5, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",    // not integer
    "{\"length\": 8, \"contact\": 9, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",
    "{\"length\": 8, \"layer\": \"legs\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"tail\": {\"keyframes\": [{\"tick\": 0}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": []}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 2}, {\"tick\": 2}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 9}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0, \"rot\": [1, 2]}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0, \"rot\": [1, \"x\", 2]}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"keyframes\": [{\"tick\": 0, \"ease\": \"bounce\"}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"parts\": {\"head\": {\"mode\": \"blend\", \"keyframes\": [{\"tick\": 0}]}}}",
    "{\"length\": 8, \"layer\": \"upper\", \"first_person\": {\"item\": {\"mode\": \"add\", \"keyframes\": [{\"tick\": 0}]}}}",
    "{\"length\": 8, \"layer\": \"upper\"}"                                                                 // no tracks
})
void rejectsMalformed(String json) { assertThrows(ClipFormatException.class, () -> ClipParser.parse(TestJson.parse(json))); }
```

- [ ] **Paso 2: comprobar que fallan.** `./gradlew test --tests "dev.doomforge.anim.core.*"`. Se espera que no compile.
- [ ] **Paso 3: implementar** con las firmas y reglas de arriba, incluido el ayudante `TestJson` de las pruebas.
- [ ] **Paso 4: comprobar que pasan.** `./gradlew build` en verde y la búsqueda de núcleo puro sin salida. La búsqueda de `AGENTS.md` mira `/core/`, así que también cubre `anim/core`.
- [ ] **Paso 5: commit.** `feat: add keyframe animation core and clip format`, con su fila del roadmap.

---

### Tarea 4: Base común y Epic Fight callado

**Archivos:**
- Crear:
  - `combat/CombatWeapons.java`, `combat/CombatDamage.java`, `combat/CombatData.java`, `combat/CombatAttachments.java`, `combat/CombatFacts.java`;
  - `compat/epicfight/EpicFightSilencer.java`, `compat/epicfight/client/EpicFightClientSilencer.java`;
  - los JSON de datos de la Estructura de archivos.
- Modificar: `config/ServerConfig.java`, `DoomForge.java`, `assets/doomforge/lang/en_us.json` y `es_es.json`, `docs/context/epicfight-integration.md`.

**Interfaces:**
- Consume:
  - `ComboTuning`, `HitSpec`, `ComboFlag`, `ComboState` (Tarea 1);
  - `MobilityAttachments.state(Player)`, `MobilityState.dashPushActive` (Tarea 1);
  - `ServerConfig.tuning()`, `EpicFightBridge.isMovementLocked(Player)`.
- Produce:
  - `ServerConfig.combat() -> ComboTuning`. Si el archivo no cargó (`!SPEC.isLoaded()`), devuelve `ComboTuning.defaults()`.
    - Claves de la sección `combat`:
      - `combatEnabled` (por defecto `true`);
      - `hit1Impact`, `hit1Duration`, `hit1Damage`, `hit1Knockback` y lo mismo para `hit2` y `hit3`;
      - `chainWindowTicks`, `reachBonus`, `arcDegrees`, `secondaryDamage`, `combatSlackTicks`.
    - Rangos:
      - impacto 0–40, duración 1–60, daño 0–10, empujón 0–5;
      - ventana 0–100, alcance extra 0–4, arco 0–360, secundarios 0–1, tolerancia 0–10.
  - `CombatWeapons`:
    - `TagKey<Item> COMBO_WEAPONS` (`doomforge:combo_weapons`) y `TagKey<Block> WEAPON_BREAKABLE` (`doomforge:weapon_breakable`), con `TagKey.create(Registries.ITEM | Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(...))`;
    - `static boolean isComboWeapon(ItemStack)` = `!stack.isEmpty() && stack.is(COMBO_WEAPONS)`.
  - `CombatDamage`:
    - `ResourceKey<DamageType> STRIKE`, con el mismo `key(...)` que `SorceryDamage`;
    - `static DamageSource strike(Level level, Player attacker)` = `level.damageSources().source(STRIKE, attacker)`. Así el golpe es directo (causante = directo) y el Aspecto ígneo funciona.
  - `CombatData`: clase común con estos campos, todos `public`:
    - `final ComboState combo = new ComboState()`;
    - `long seenDashStart = Long.MIN_VALUE`;
    - `int seenCasts`.
  - `CombatAttachments`:
    - `REGISTRY`;
    - `Supplier<AttachmentType<CombatData>> DATA = REGISTRY.register("combat_data", () -> AttachmentType.builder(() -> new CombatData()).build())`, sin guardar ni sincronizar: una instancia por jugador y lado;
    - `static CombatData data(Player)`.
  - `CombatFacts.read(Player player, boolean chargingBolt) -> Set<ComboFlag>`:
    - `NO_WEAPON` si `!CombatWeapons.isComboWeapon(player.getMainHandItem())`;
    - `BAD_STATE` si `!isAlive() || isSpectator() || isSleeping() || isPassenger() || isUnderWater()`;
    - `USING_ITEM` si `isUsingItem()`;
    - `CHARGING_BOLT` si `chargingBolt`;
    - `LOCKED` si `EpicFightBridge.isMovementLocked(player)`;
    - `DASHING` si `MobilityAttachments.state(player).dashPushActive(player.level().getGameTime(), ServerConfig.tuning())`.
  - `EpicFightSilencer.register(BooleanSupplier combatOn)`, que se llama una vez en el constructor de `DoomForge` con `() -> ServerConfig.combat().enabled()`. Registra con id explícito (sin id, Epic Fight usa uno genérico):
    - `EpicFightEventHooks.Player.TICK_EPICFIGHT_MODE.registerEvent(e -> { if (combatOn.getAsBoolean()) e.cancel(); }, "doomforge:combat_mode_tick", 0)`;
    - `EpicFightEventHooks.Player.TOGGLE_MODE.registerEvent(e -> { if (combatOn.getAsBoolean() && e.getPlayerMode() == PlayerPatch.PlayerMode.EPICFIGHT) e.cancel(); }, "doomforge:combat_mode_toggle", 0)`. Nunca cancela el cambio hacia `VANILLA`: Epic Fight lo usa para sacar al jugador del modo batalla.
  - `EpicFightClientSilencer`, con `@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)` y `@SubscribeEvent static void onClientSetup(FMLClientSetupEvent)`. Registra (comprobar al compilar el import de `FMLClientSetupEvent`):
    - `EpicFightClientEventHooks.Render.VALIDATE_PLAYER_MODEL_TO_RENDER.registerEvent(e -> { if (on) e.setShouldRender(false); }, "doomforge:combat_model", -10)`: prioridad baja, para decir la última palabra;
    - `EpicFightClientEventHooks.Camera.ACTIVATE_TPS_CAMERA.registerEvent(e -> { if (on) e.cancel(); }, "doomforge:combat_camera", 0)`.

Datos:
- `data/doomforge/damage_type/strike.json`: `{"exhaustion": 0.1, "message_id": "doomforge.strike", "scaling": "when_caused_by_living_non_player"}`.
- Etiquetas `{"replace": false, "values": ["doomforge:strike"]}` en:
  - `data/minecraft/tags/damage_type/` `bypasses_cooldown.json`, `no_knockback.json`, `panic_causes.json` e `is_player_attack.json`;
  - `data/neoforge/tags/damage_type/is_physical.json`.
- `data/doomforge/tags/item/combo_weapons.json`: `{"replace": false, "values": ["#minecraft:swords"]}`.
- `data/doomforge/tags/block/weapon_breakable.json`: `{"replace": false, "values": ["minecraft:cobweb", "minecraft:bamboo"]}`.
- Idioma: `death.attack.doomforge.strike`, `.player` e `.item`, con el estilo de las de `arcane`.
  - en: "%1$s was cut down by %2$s" / "%1$s was cut down while fighting %2$s" / "%1$s was cut down by %2$s using %3$s";
  - es: "%1$s fue abatido por %2$s" / "%1$s fue abatido mientras peleaba con %2$s" / "%1$s fue abatido por %2$s con %3$s".

- [ ] **Paso 1: implementar** todo lo de arriba y registrarlo en `DoomForge`:
  - `CombatAttachments.REGISTRY.register(modBus)`;
  - `EpicFightSilencer.register(...)`.
- [ ] **Paso 2: anotar en `epicfight-integration.md`** los cuatro ganchos que se usan, con la etiqueta "coincide con el sources.jar" (verificados con javap el 2026-12-21). Anotar también la trampa del id por defecto de `registerEvent`.
- [ ] **Paso 3: comprobar.**
  - `./gradlew build` en verde;
  - las cuatro búsquedas de `AGENTS.md` como allí se indica;
  - `./gradlew runServer` hasta `Done (`.
- [ ] **Paso 4 [Persona]: probar en el juego.** Con `./gradlew runClient`, en un mundo nuevo:
  1. Apretar R (modo batalla de Epic Fight): no entra en modo batalla. La barra de Epic Fight puede asomarse un instante; anotar si pasa.
  2. Con una espada en la mano, en tercera persona (F5): se ve el Steve de Minecraft, no el modelo de Epic Fight. La cámara es la de Minecraft.
  3. Con la espada, pegarle a un mob: por ahora es el golpe de Minecraft (el combo llega en la Tarea 5).
  4. Dash y hechizos funcionan como antes. La barra de estamina aparece cuando no está llena.
  5. Salir y editar `run/config/doomforge-server.toml`: `combatEnabled = false`. Volver a entrar: R vuelve a poner el modo batalla de Epic Fight, con su modelo y su cámara.
  6. Volver a `true`.
- [ ] **Paso 5: commit.** `feat: add combat data, strike damage type and silence epic fight battle mode`, con su fila del roadmap y `epicfight-integration.md`.

---

### Tarea 5: Golpes del combo (red, servidor y clics), sin animación

**Archivos:**
- Crear:
  - `combat/net/ComboPressPayload.java`, `combat/net/ComboRejectedPayload.java`, `combat/net/CombatNetwork.java`;
  - `combat/server/ServerCombat.java`, `combat/server/StrikeExecutor.java`;
  - `combat/client/ClientCombat.java`.
- Modificar: `sorcery/client/ClientSorcery.java`, `DoomForge.java`, `AGENTS.md` (texto de la comprobación 3).

**Interfaces:**
- Consume:
  - las Tareas 1, 2 y 4;
  - `SorceryAttachments.state(Player).castCount()` y `SorceryAttachments.charge(Player).start`;
  - `ServerConfig.sorcery()`.
- Produce:
  - Mensajes de red (forma de `MobilityRequestPayload`, con `StreamCodec.of` y varint):
    - `record ComboPressPayload(int seq, boolean startOver)`, del cliente al servidor, id `combo_press`. `startOver` dice que el cliente volvió al primer golpe;
    - `record ComboRejectedPayload(int seq)`, del servidor al cliente, id `combo_rejected`.
  - `CombatNetwork.register(RegisterPayloadHandlersEvent)` con `registrar("1")`:
    - `playToServer` → `ServerCombat.onPress(player, payload)`;
    - `playToClient` → `(payload, context) -> ClientCombat.onRejected(payload)`.
  - `ServerCombat`:
    - `static void onPress(ServerPlayer, ComboPressPayload)`;
    - `static void onPlayerTick(PlayerTickEvent.Post)`, solo para `ServerPlayer`.
  - `StrikeExecutor.strike(ServerPlayer player, HitSpec spec, ComboTuning t) -> boolean`: verdadero si algún objetivo recibió daño.
  - `ClientSorcery`:
    - `public static boolean chargingBolt()`, que devuelve el campo `charging`;
    - `public static int castCount()`, que sube 1 donde `tryCast` acepta, junto a `ticksSinceCast = 0`. No se reinicia al salir.
  - `ClientCombat`, con `@EventBusSubscriber(Dist.CLIENT)`:
    - `static boolean claimsAttack(Minecraft mc)`;
    - `static void onRejected(ComboRejectedPayload)`;
    - los oyentes de abajo.

**Cortes**, iguales en los dos lados. Se revisan al empezar cada tick del combo y antes de cada clic:
- **Dash:** si `MobilityState.lastDashStart()` cambió respecto de `data.seenDashStart`, se guarda el valor nuevo y, si no es `Long.MIN_VALUE`, `combo.cancel()`.
- **Hechizo:** si el contador de hechizos cambió respecto de `data.seenCasts`, se guarda y `combo.cancel()`.
  - En el servidor el contador es `SorceryAttachments.state(p).castCount()`.
  - En el cliente es `ClientSorcery.castCount()`.

**Servidor** (`ServerCombat`):
- **`onPress`:**
  1. `player.resetLastActionTime()`;
  2. revisar los cortes;
  3. `combo.press(now, seq, payload.startOver(), CombatFacts.read(p, cargando(p, now)), ServerConfig.combat(), true)`;
  4. si da `IGNORED`, `PacketDistributor.sendToPlayer(p, new ComboRejectedPayload(seq))`.

  `cargando(p, now)` = `mark.start >= 0 && now - mark.start <= boltCancelTicks + chargeSlackTicks`, con `mark = SorceryAttachments.charge(p)`. La marca puede quedar vieja; el límite de tiempo la acota.
- **`onPlayerTick`:**
  1. revisar los cortes;
  2. `combo.tick(now, flags, t, true)`;
  3. por cada evento:
     - `STARTED`: solo si `combo.active()` sigue siendo verdadero, `MobilityAttachments.state(p).endIFrames(now)`. Si un clic y un dash llegan antes del mismo tick, `tick` devuelve `STARTED` y `CANCELLED` juntos; sin esa condición, el golpe ya cortado le quitaría la invulnerabilidad al dash. Un golpe cierra lo que quede de invulnerabilidad del dash (sección 7.3; reemplaza D-014).
     - `IMPACT`: `StrikeExecutor.strike(p, t.hit(e.hit()), t)` y el sonido del tajo para los demás: `level.playSound(p, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, tono)`. El primer argumento excluye al propio jugador, que ya lo oyó en su cliente.
     - El tono es 1,0, 1,1 y 0,9 para los golpes 1, 2 y 3.

**Golpe** (`StrikeExecutor.strike`). En el orden de vanilla (`Player.attack`), con las piezas públicas:
1. **Datos del golpe:**
   - `weapon = p.getMainHandItem()`;
   - `weaponDamage = (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE)`;
   - `reach = p.entityInteractionRange() + t.reachBonus()`;
   - `eye = p.getEyePosition()`;
   - `look = p.getLookAngle()` (comprobar al compilar).
2. **Candidatos:** `level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach + 1), filtro)`. El filtro excluye:
   - al propio jugador y a los muertos;
   - `!e.isAttackable()`;
   - los espectadores;
   - la montura (`e == p.getVehicle()`);
   - los soportes de armadura (`ArmorStand`): se rompen con el ataque de vanilla, que la Tarea 5 deja pasar al apuntarles.
3. **Datos de cada candidato** (`TargetFacts`):
   - punto de puntería = `eye + look * eye.distanceTo(centro de la caja)`, llevado dentro de la caja con un *clamp* por eje;
   - `toAim` = punto − `eye`;
   - `boxDistance` = `sqrt(caja.distanceToSqr(eye))`;
   - `visible` = `p.hasLineOfSight(e)`;
   - `secondaryEligible`: ver la regla de abajo.
4. **Arco y daño:**
   - `ArcRule.select(...)`. Sin objetivos, se devuelve `false` (golpe al aire: no gasta durabilidad).
   - `source = CombatDamage.strike(level, p)`;
   - `hit = StrikeMath.hitDamage(weaponDamage, spec)`;
   - `sweepRatio = (float) p.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO)`.
5. **Por cada objetivo,** primero el principal y después los secundarios:
   1. Si `!CommonHooks.onPlayerAttackTarget(p, objetivo)`, se salta. Así respeta mods de protección.
   2. Daño base:
      - principal: `hit + weapon.getItem().getAttackDamageBonus(objetivo, hit, source)`;
      - secundario: `StrikeMath.secondaryDamage(hit, t.secondaryFraction(), sweepRatio)`.
   3. `amount = EnchantmentHelper.modifyDamage(serverLevel, weapon, objetivo, source, base)`.
   4. Guardar la vida y la velocidad previas; `boolean hurt = objetivo.hurt(source, amount)`. Si no hubo daño, pasar al siguiente.
   5. Empujón:
      - `kb = StrikeMath.knockback(spec, EnchantmentHelper.modifyKnockback(serverLevel, weapon, objetivo, source, (float) p.getAttributeValue(Attributes.ATTACK_KNOCKBACK)))`;
      - si `kb > 0`: `objetivo.knockback(kb, sin(yaw), -cos(yaw))`, con `yaw` = `p.getYRot()` en radianes.
      - No frena al atacante ni le quita el correr (sección 7.3).
   6. Si el objetivo es un `ServerPlayer` con `hurtMarked`, igual que vanilla:
      - enviarle `new ClientboundSetEntityMotionPacket(objetivo)`;
      - `hurtMarked = false`;
      - devolverle la velocidad previa.
   7. `EnchantmentHelper.doPostAttackEffects(serverLevel, objetivo, source)` y `p.setLastHurtMob(objetivo)`.
   8. Partícula `DAMAGE_INDICATOR` como vanilla, si la vida bajó más de 2.
6. **Si alguno recibió daño:**
   - **Durabilidad, una sola vez:**
     - `copy = weapon.copy()`;
     - si `weapon.hurtEnemy(primerObjetivoHerido, p)`, entonces `weapon.postHurtEnemy(primerObjetivoHerido, p)`;
     - si `weapon` quedó vacío: `EventHooks.onPlayerDestroyItem(p, copy, InteractionHand.MAIN_HAND)` y `p.setItemInHand(MAIN_HAND, ItemStack.EMPTY)`.
   - **Sonido:** `level.playSound(null, ...)` con `PLAYER_ATTACK_STRONG`, o `PLAYER_ATTACK_KNOCKBACK` en el golpe 3.
   - **Efectos:** `p.sweepAttack()` (partícula de tajo), `p.causeFoodExhaustion(0.1f)` y `p.awardStat(Stats.DAMAGE_DEALT, Math.round(vidaQuitada * 10))`.
- **No** se llama a `resetAttackStrengthTicker`, `crit`, `magicCrit` ni a los eventos de crítico y barrido de vanilla (sección 7.5: no hay críticos por caer).

**Quién cuenta como secundario** (`secondaryEligible`), en orden (decisión del plan sobre lo que el diseño no ordena):
1. Nunca:
   - un aliado (`p.isAlliedTo(e)`);
   - una mascota propia (`e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())`);
   - un aldeano (`AbstractVillager`).
2. Sí, si se cumple alguna:
   - `e instanceof Enemy` (monstruo);
   - `e instanceof Player`. El daño a jugadores con el JcJ apagado o del mismo equipo lo frena `hurt`.
   - `e instanceof Mob m && m.getTarget() == p`.
3. Si no, no. Así un gólem o un animal solo es secundario si te está atacando.

**Cliente** (`ClientCombat`):
- **`claimsAttack(mc)`** es verdadero solo si se cumple todo:
  - hay jugador y mundo;
  - `ServerConfig.combat().enabled()`;
  - arma de combo en la mano principal;
  - no es espectador, no va montado, no está bajo el agua, y `mc.screen == null`;
  - si `mc.hitResult` es una entidad: un `LivingEntity` que no es `ArmorStand`;
  - si es un bloque: el bloque no está en `WEAPON_BREAKABLE` y no se rompe al instante (`!state.isAir() && state.getDestroyProgress(p, level, pos) >= 1f` significa que se rompe al instante).
- **`@SubscribeEvent onClientTickPre(ClientTickEvent.Pre)`:** si `claimsAttack`, vacía `mc.options.keyAttack.consumeClick()` en un bucle y suma a `pendingPresses`. Así Minecraft no ve esos clics.
- **`@SubscribeEvent(priority = EventPriority.HIGH) onInteraction(InputEvent.InteractionKeyMappingTriggered e)`:** si `e.isAttack() && claimsAttack(mc)`, `e.setCanceled(true)` y `e.setSwingHand(false)`.
  - Atrapa el ataque continuo de vanilla mientras se mantiene el botón sobre un bloque, para que no pique.
  - Corre antes que Epic Fight, que escucha con prioridad normal y no recibe eventos cancelados.
- **`@SubscribeEvent(priority = EventPriority.LOW) onClientTickPost(ClientTickEvent.Post)`:** prioridad baja para correr después de `ClientSorcery`.
  1. Revisar los cortes.
  2. Si `pendingPresses > 0`:
     - ponerlo en 0;
     - `seq = ++nextSeq`;
     - `press(now, seq, CombatFacts.read(p, ClientSorcery.chargingBolt()), t, false)`;
     - si no da `IGNORED`, `PacketDistributor.sendToServer(new ComboPressPayload(seq, combo.startsOver()))`.
     - Solo cuenta un clic por tick; el guardado de clic guarda uno solo.
  3. `tick(...)`, y por cada evento:
     - `STARTED`: `endIFrames(now)` en el estado de movilidad del cliente, con la misma condición `combo.active()` que en el servidor;
     - `IMPACT`: el sonido del tajo en el propio cliente, `level.playLocalSound(x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6f, tono, false)` (comprobar al compilar).
- **`onRejected(payload)`:** si hay jugador, `CombatAttachments.data(p).combo.cancelSeq(payload.seq())`.
- **Al salir del mundo** (`ClientPlayerNetworkEvent.LoggingOut`): `pendingPresses = 0`.

**Registro:**
- `modBus.addListener(CombatNetwork::register)`;
- `NeoForge.EVENT_BUS.addListener(ServerCombat::onPlayerTick)`.

**`AGENTS.md`:** la tercera comprobación pasa a permitir `MobilityNetwork.java`, `SorceryNetwork.java` y `CombatNetwork.java`.

- [ ] **Paso 1: implementar** todo lo de arriba.
- [ ] **Paso 2: comprobar.**
  - `./gradlew build` en verde;
  - las cuatro búsquedas: la tercera lista solo las tres `*Network.java`;
  - `./gradlew runServer` hasta `Done (`.
- [ ] **Paso 3 [Persona]: probar en el juego.** Todavía no hay animación: el golpe se reconoce por el sonido del tajo y por el daño. Con `./gradlew runClient`:
  1. **Combo:** con una espada de hierro, clic repetido contra un zombi.
     - Tres tajos seguidos con su ritmo (8, 8 y 12 ticks).
     - El tercero empuja más.
     - Caminando, corriendo y saltando mientras se pega, el personaje no se frena.
  2. **Guardado y reinicio:**
     - un clic durante un golpe sale apenas termina el golpe;
     - clics sin parar no aceleran el combo;
     - parado más de medio segundo, el combo vuelve al golpe 1.
  3. **Cortes:**
     - apretar el dash a mitad de un golpe: el dash sale y el golpe se corta;
     - lanzar la Repulsión (N) a mitad de un golpe: igual;
     - con V mantenida (cargando la Descarga) el clic no pega.
  4. **Picar con la espada:**
     - con la espada no se pica piedra (ni grieta ni bloque roto);
     - sí rompe telaraña, bambú y pasto;
     - con un pico se pica normal.
  5. **Lo de Minecraft:**
     - con la espada en la mano se abren puertas y cofres (clic derecho);
     - con pan en la otra mano se come;
     - un marco y un soporte de armadura se rompen con la espada.
  6. **Objetivos:**
     - apuntando a una vaca, recibe el golpe completo;
     - un lobo propio al lado no recibe daño de los tajos.
  7. **Encantamientos y durabilidad:**
     - Filo, Aspecto ígneo y Retroceso funcionan;
     - cada golpe que conecta gasta 1 de durabilidad (`F3+H` muestra la durabilidad), y uno al aire no gasta.
  8. **Creativo:** el combo funciona igual.
  9. **Interruptor:** con `combatEnabled = false`, la espada vuelve a ser la de Minecraft y Epic Fight.
- [ ] **Paso 4: commit.** `feat: add sword combo strikes with server authority`, con su fila del roadmap y `AGENTS.md`.

---

### Tarea 6: Animación en tercera persona y para los demás

**Archivos:**
- Crear:
  - `anim/client/PlainJson.java`, `anim/client/ClipLibrary.java`, `anim/client/PlayerAnimations.java`, `anim/client/AnimatedPlayerModel.java`, `anim/client/ModelSwap.java`;
  - `combat/CombatClips.java`, `combat/net/PlayerAnimPayload.java`, `combat/client/BodyFacing.java`;
  - las tres animaciones.
- Modificar: `META-INF/accesstransformer.cfg`, `combat/net/CombatNetwork.java`, `combat/server/ServerCombat.java`, `combat/client/ClientCombat.java`.

**Interfaces:**
- Consume:
  - `Clip`, `ClipParser`, `ClipPlayback`, `Part`, `PartPose`, `Mode` (Tarea 3);
  - `ComboEvent`, `HitSpec` (Tarea 1);
  - `ServerCombat` y `ClientCombat` (Tarea 5).
- Produce:
  - `CombatClips.hit(int index) -> String` = `"doomforge:sword_slash_" + (index + 1)`.
  - `record PlayerAnimPayload(int entityId, String clip, int contactTick, int durationTicks)`:
    - va del servidor al cliente, con id `player_anim`;
    - `clip` vacío significa "detener";
    - el texto viaja con `buf.writeUtf(clip, 64)` / `buf.readUtf(64)` (comprobar al compilar).
    - Se registra en `CombatNetwork` con `(payload, context) -> ClientCombat.onPlayerAnim(payload)`.
  - `PlainJson.of(JsonElement) -> Object`: objeto a `LinkedHashMap`, arreglo a `ArrayList`, número a `Double`, y también texto, booleano y `null`.
  - `ClipLibrary extends SimpleJsonResourceReloadListener`:
    - constructor `super(new Gson(), "player_animations")`;
    - `apply(...)` convierte cada archivo con `PlainJson` y `ClipParser`:
      - si es inválido, `DoomForge.LOGGER.warn("Skipping player animation {}: {}", id, mensaje)` y sigue;
      - al final registra cuántas cargó;
    - `static Optional<Clip> get(String id)`, con id = `ResourceLocation.toString()`;
    - se registra con `@SubscribeEvent onRegisterReloadListeners(RegisterClientReloadListenersEvent)`. Así F3+T las recarga.
  - `PlayerAnimations`, solo en el cliente, con un mapa `entityId -> ClipPlayback`:
    - `static void play(int entityId, String clipId, int targetContact, int targetDuration, double startTick)`: si la animación no existe, no hace nada. `chained` = había otra animación sin terminar para esa entidad.
    - `static void stop(int entityId, double now)`;
    - `static Optional<ClipPlayback> get(int entityId)`;
    - `static void clear()`.
    - Oyentes con `@EventBusSubscriber(Dist.CLIENT)`: borrar las terminadas en `ClientTickEvent.Post` y vaciar todo en `ClientPlayerNetworkEvent.LoggingOut`.
  - `AnimatedPlayerModel extends PlayerModel<AbstractClientPlayer>`, con constructor `(ModelPart root, boolean slim)` y `setupAnim` sobrescrito (ver abajo).
  - `ModelSwap`, con `@EventBusSubscriber(Dist.CLIENT)` y `@SubscribeEvent onAddLayers(EntityRenderersEvent.AddLayers)`. Para `PlayerSkin.Model.WIDE` (false) y `SLIM` (true):
    - `PlayerRenderer r = event.getSkin(m)`;
    - si no es null, `r.model = new AnimatedPlayerModel(event.getContext().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim)`.
    - Corre en cada recarga, porque los renderizadores se rehacen.
  - `BodyFacing`, con `@EventBusSubscriber(Dist.CLIENT)` y `@SubscribeEvent onPlayerTick(PlayerTickEvent.Post)`. Cuando se cumple todo esto, pone `player.yBodyRot = player.getYHeadRot()`:
    - estamos en el cliente (`player.level().isClientSide()`);
    - el combate está encendido y el jugador tiene un arma de combo en la mano principal;
    - no está montado, ni volando con élitros (`isFallFlying`), ni nadando (`isVisuallySwimming`), ni durmiendo.

**Access transformer:** agregar al final de `META-INF/accesstransformer.cfg`:
```
# Read by dev.doomforge.anim.client.ModelSwap: swaps the player model for AnimatedPlayerModel (combat design, section 9).
public net.minecraft.client.renderer.entity.LivingEntityRenderer model
```

**`AnimatedPlayerModel.setupAnim(p, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch)`**, en este orden. Base técnica, sección 1; diseño, sección 9.4.
1. Si el campo `dirty` está puesto: `resetPose()` en `head`, `hat`, `body`, `rightArm` y `leftArm`, y `dirty = false`.
   - El modelo es compartido entre todos los jugadores con esa forma de piel. Solo se reinicia si la llamada anterior animó, para no tocar el nado de vanilla, que interpola la cabeza desde el valor anterior.
2. `super.setupAnim(...)`.
3. Si `ageInTicks == 0 && limbSwing == 0 && limbSwingAmount == 0 && netHeadYaw == 0 && headPitch == 0`, volver: es la llamada de la mano en primera persona.
4. Buscar `PlayerAnimations.get(p.getId())`; si no hay, volver.
   - `partial = clamp(ageInTicks - p.tickCount, 0, 1)`;
   - `now = p.level().getGameTime() + (double) partial`. El `(double)` hace falta: en Java, `long + float` da `float`.
5. Para cada `Part` con muestra:
   - **Zurdos:** si `p.getMainArm() == HumanoidArm.LEFT`, se usa la muestra de `part.mirror()` con `pose.mirrored()`.
   - **Parte del modelo:** HEAD→`head`, BODY→`body`, RIGHT_ARM→`rightArm`, LEFT_ARM→`leftArm`.
   - **ADD:** suma `rad(rot) * peso` a las rotaciones y `off * peso` a la posición.
   - **SET:** cada rotación es `lerp(peso, actual, rad(rot))`, y cada posición `lerp(peso, actual, posiciónInicial + off)`, con la posición inicial de `getInitialPose()`.
   - El torso va primero.
   - Los brazos se expresan relativos al torso. Después de aplicarlos, si el torso giró (`body.yRot != 0`), se ubican los hombros como en `setupAttackAnimation` de vanilla:
     - `rightArm.z = sin(body.yRot) * 5`, `rightArm.x = -cos(body.yRot) * 5`;
     - `leftArm.z = -sin(body.yRot) * 5`, `leftArm.x = cos(body.yRot) * 5`;
     - y se suma `body.yRot` al `yRot` de cada brazo.
6. Copiar de nuevo y marcar:
   - `hat.copyFrom(head)`, `jacket.copyFrom(body)`, `rightSleeve.copyFrom(rightArm)`, `leftSleeve.copyFrom(leftArm)`;
   - `dirty = true`.

**Animaciones** en `assets/doomforge/player_animations/`. Son valores de partida que el dueño juzga en el juego (diseño, sección 18). Su marca de contacto coincide con el impacto configurado, así que de entrada no se estiran.
- `sword_slash_1.json`, tajo diagonal de arriba a la derecha hacia abajo a la izquierda: `length` 8, `contact` 3.
  - `right_arm`: 0 `[-130, 35, 25]` ease_out; 2 `[-160, 45, 30]` ease_out; 3 `[-95, 0, 10]` ease_in; 5 `[-45, -55, 0]` ease_out; 8 `[-25, -10, 5]` ease_in_out.
  - `body`: 0 `[0, 15, 0]`; 2 `[0, 20, 0]` ease_out; 5 `[0, -25, 0]` ease_in; 8 `[0, 0, 0]` ease_in_out.
  - `first_person.right_arm` (para la Tarea 7): 0 rot `[0, 0, 0]`; 2 rot `[20, -20, 40]` offset `[3, 4, 0]` ease_out; 3 rot `[-10, 10, 0]` offset `[0, 0, -2]` ease_in; 5 rot `[-30, 30, -50]` offset `[-5, -3, 0]` ease_out; 8 rot `[0, 0, 0]` ease_in_out.
- `sword_slash_2.json`, revés de izquierda a derecha: `length` 8, `contact` 3.
  - `right_arm`: 0 `[-100, -60, 0]` ease_out; 2 `[-105, -75, -5]` ease_out; 3 `[-90, -5, 10]` ease_in; 5 `[-70, 60, 25]` ease_out; 8 `[-25, -5, 5]` ease_in_out.
  - `body`: 0 `[0, -20, 0]`; 2 `[0, -25, 0]` ease_out; 5 `[0, 25, 0]` ease_in; 8 `[0, 0, 0]` ease_in_out.
  - `first_person.right_arm`: 0 cero; 2 rot `[15, 20, -40]` offset `[-4, 3, 0]` ease_out; 3 rot `[-10, -10, 0]` offset `[0, 0, -2]` ease_in; 5 rot `[-25, -30, 50]` offset `[5, -2, 0]` ease_out; 8 cero ease_in_out.
- `sword_slash_3.json`, tajo descendente: `length` 12, `contact` 5.
  - `right_arm`: 0 `[-140, 0, 10]` ease_out; 3 `[-175, 5, 10]` ease_out; 5 `[-80, -5, 5]` ease_in; 7 `[-35, -10, 0]` ease_out; 12 `[-25, -5, 5]` ease_in_out.
  - `body`: 0 `[-5, 0, 0]`; 3 `[-12, 0, 0]` ease_out; 5 `[15, 0, 0]` ease_in; 7 `[18, 0, 0]` ease_out; 12 `[0, 0, 0]` ease_in_out.
  - `first_person.right_arm`: 0 cero; 3 rot `[-40, 0, 10]` offset `[0, 6, 2]` ease_out; 5 rot `[30, 0, 0]` offset `[0, -2, -3]` ease_in; 7 rot `[45, 0, -5]` offset `[0, -5, -1]` ease_out; 12 cero ease_in_out.

Los signos siguen las convenciones del modelo de Minecraft:
- `xRot` negativo levanta el brazo hacia adelante;
- `yRot` positivo gira hacia la derecha del jugador;
- `zRot` positivo abre el brazo derecho hacia afuera.

Si en el juego un tajo va al revés, se corrige el signo en el JSON y se recarga con F3+T.

**Quién empieza y detiene las animaciones:**
- `ServerCombat`:
  - en `STARTED`: `PacketDistributor.sendToPlayersTrackingEntity(p, new PlayerAnimPayload(p.getId(), CombatClips.hit(e.hit()), spec.impactTick(), spec.durationTicks()))`;
  - en `CANCELLED`: el mismo envío con `clip = ""`.
  - Ese envío no incluye al propio jugador, que ya lo predijo.
- `ClientCombat`:
  - en `STARTED`: `PlayerAnimations.play(p.getId(), CombatClips.hit(e.hit()), spec.impactTick(), spec.durationTicks(), now)`;
  - en `CANCELLED`: `PlayerAnimations.stop(p.getId(), now)`, también cuando viene de `onRejected`.
  - `now` es `level.getGameTime()` del cliente.
- `ClientCombat.onPlayerAnim(payload)`:
  - si no hay mundo, o la entidad no es un `AbstractClientPlayer`, no hace nada;
  - limita `contactTick` y `durationTicks` a `[0, 200]` y `[1, 200]`;
  - `clip` vacío detiene; si no, `play` con `startTick` = el tick actual del cliente.

- [ ] **Paso 1: implementar** todo lo de arriba.
- [ ] **Paso 2: averiguar desde dónde carga los recursos `runClient`.** Mirar la configuración de ModDevGradle o el registro del cliente. Anotar en `docs/context/epicfight-integration.md`, sección de animaciones propias, qué copia de `player_animations` hay que editar para que F3+T la recargue sin recompilar: la de `build/resources/main` o un paquete de recursos en `run/resourcepacks`.
- [ ] **Paso 3: comprobar.**
  - `./gradlew build` en verde;
  - las cuatro búsquedas;
  - `./gradlew runServer` hasta `Done (`, que confirma que la línea del *access transformer* para una clase de cliente no rompe el servidor.
- [ ] **Paso 4 [Persona]: probar en el juego.** Con `./gradlew runClient`, en tercera persona (F5):
  1. Los tres golpes se ven distintos (diagonal, revés, descendente). Las piernas siguen caminando mientras se pega caminando, corriendo y saltando.
  2. Con armadura, la armadura sigue la pose y la espada queda en la mano.
  3. Con la espada en la mano, el torso mira hacia la mira aunque se camine de lado o hacia atrás.
  4. El dash a mitad de un golpe corta la animación con un desvanecido corto.
  5. Cambiar de ranura a mitad de un golpe corta la animación.
  6. Opciones → Controles → Mano principal: Izquierda. El golpe lo da el brazo izquierdo, con la espada.
  7. Editar un tajo como diga el Paso 2 (por ejemplo, cambiar un `-160` por `-60`) y apretar F3+T: el cambio se ve sin reiniciar.
  8. Romper a propósito el JSON de un tajo (borrar una llave), F3+T:
     - el registro avisa `Skipping player animation`;
     - ese golpe sigue haciendo daño sin animación;
     - los otros dos se animan.
  9. Volver a dejar el archivo bien.
  10. Si se pueden abrir dos clientes (`runClient` dos veces en el mismo mundo abierto a LAN), el otro jugador ve las animaciones. Si no se puede, marcar "no comprobado".
- [ ] **Paso 5: commit.** `feat: animate sword combo on the player model and for other players`, con su fila del roadmap.

---

### Tarea 7: Primera persona

**Archivos:**
- Crear: `anim/client/FirstPersonCombat.java`.

**Interfaces:**
- Consume:
  - `PlayerAnimations`, `ClipPlayback.sampleFirstPerson`, `FpPart` (Tareas 3 y 6);
  - `CombatWeapons`, `ServerConfig.combat()`.
- Produce: `FirstPersonCombat`, con `@EventBusSubscriber(Dist.CLIENT)` y `@SubscribeEvent onRenderHand(RenderHandEvent e)`.

**Cuándo toma la mano:** solo si se cumple todo esto.
- `e.getHand() == InteractionHand.MAIN_HAND`;
- el combate está encendido;
- `CombatWeapons.isComboWeapon(e.getItemStack())`, con la pila guardada del evento, que respeta la animación de equipar;
- `!player.isScoping()`.

Con un arma de combo dibuja siempre el brazo y el arma, con o sin golpe en curso, para que el brazo no aparezca de golpe. La mano secundaria queda como en vanilla.

**Qué hace**, con `s = (player.getMainArm() == HumanoidArm.RIGHT) ? 1 : -1` y `equip = e.getEquipProgress()`:
1. `e.setCanceled(true)`, `PoseStack ps = e.getPoseStack()`, `ps.pushPose()`.
2. **Ancla de la mano** (la posición de vanilla del objeto, sin balanceo): `ps.translate(s * 0.56, -0.52 + equip * -0.6, -0.72)`.
3. **Pista `first_person.right_arm`** (si hay animación en curso, con `now = level.getGameTime() + e.getPartialTick()`), con la pose escalada por el peso:
   - `translate(s * offX / 16, offY / 16, offZ / 16)`;
   - después `rotZ(s * rotZ)`, `rotY(s * rotY)`, `rotX(rotX)`, en grados (`Axis.ZP/YP/XP.rotationDegrees`, comprobar al compilar).
   - Esta pista mueve juntos el brazo y el arma.
4. **El arma:**
   - `pushPose`;
   - pista `first_person.item` del mismo modo, si existe;
   - `itemInHandRenderer.renderItem(player, stack, s > 0 ? FIRST_PERSON_RIGHT_HAND : FIRST_PERSON_LEFT_HAND, s < 0, ps, e.getMultiBufferSource(), e.getPackedLight())`. El último entero es la luz, aunque el parámetro se llame `seed`.
   - `popPose`.
   - `itemInHandRenderer` = `mc.getEntityRenderDispatcher().getItemInHandRenderer()`.
5. **El brazo**, si `!player.isInvisible()`:
   - `pushPose`;
   - la transformación de vanilla del brazo desnudo con balanceo 0, expresada desde el ancla:
     - `translate(s * 0.08, -0.08, 0)`;
     - `rotY(s * 45)`;
     - `translate(s * -1, 3.6, 3.5)`;
     - `rotZ(s * 120)`, `rotX(200)`, `rotY(s * -135)`;
     - `translate(s * 5.6, 0, 0)`;
   - `PlayerRenderer r = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer(player)`;
   - `r.renderRightHand(ps, buffer, light, player)` si `s > 0`, y si no `renderLeftHand`;
   - `popPose`.
   - Esa llamada pasa por `AnimatedPlayerModel.setupAnim` con todo en cero, y por eso el modelo no se anima ahí.
6. `ps.popPose()`.

Los números del paso 5 son los de `ItemInHandRenderer.renderPlayerArm` con balanceo 0 (base técnica, hojas del 2026-12-21). Si el brazo no queda tomando el arma, se ajustan las dos primeras traslaciones y se anota el cambio en el informe.

- [ ] **Paso 1: implementar** `FirstPersonCombat`.
- [ ] **Paso 2: comprobar.**
  - `./gradlew build` en verde;
  - las cuatro búsquedas;
  - `./gradlew runServer` hasta `Done (`.
- [ ] **Paso 3 [Persona]: probar en el juego,** en primera persona:
  1. Con la espada se ven el brazo y la espada; al cambiar de ranura, la espada entra con la animación de equipar.
  2. Los tres golpes mueven brazo y espada; se ven fluidos caminando y corriendo.
  3. Con el catalejo en la otra mano y apuntando, no se dibuja el brazo (vanilla).
  4. Con un pico o la mano vacía, todo es como en Minecraft.
  5. Zurdo: la espada y el brazo están a la izquierda y el golpe se ve en espejo.
  6. Ajustar con F3+T la pista `first_person` de un tajo y ver el cambio.
- [ ] **Paso 4: commit.** `feat: draw arm and sword with combo animation in first person`, con su fila del roadmap.

---

### Tarea 8: Matriz de pruebas y cierre del paso 1

**Archivos:**
- Crear: `docs/context/pruebas-combate-paso-1.md`.
- Modificar: `docs/context/roadmap.md`, `docs/context/worklog.md`, `docs/context/decisions.md`, `docs/context/epicfight-integration.md`.

- [ ] **Paso 1: escribir `pruebas-combate-paso-1.md`.** Juntar los pasos [Persona] de las Tareas 4 a 7 y la lista mínima de la sección 17 del diseño. Cada línea lleva una casilla para el dueño, como en `pruebas-etapa-2a.md`.
- [ ] **Paso 2 [Persona]: matriz.** El combo completo en estas combinaciones, marcando cada celda:
  - quieto, caminando, corriendo y saltando;
  - en primera y en tercera persona;
  - en supervivencia y en creativo.

  También:
  - el dash corta en las dos vistas;
  - la R de Epic Fight sin efecto;
  - `combatEnabled = false` devuelve el combate de Epic Fight.
- [ ] **Paso 3: comprobar todo.**
  - `./gradlew build` en verde;
  - las cuatro búsquedas;
  - `./gradlew runServer` hasta `Done (`.
- [ ] **Paso 4: documentos.**
  - `roadmap.md`: filas del paso 1 al día. Bloqueo: las pruebas del dueño; después, el plan del paso 2 (estamina propia).
  - `decisions.md`:
    - D-014 queda "Reemplazada por D-046 (construido en el paso 1)";
    - las decisiones de este plan que el diseño no fijaba: etiquetas extra del tipo de daño, orden de los secundarios, soportes de armadura fuera del arco, primera persona siempre con brazo, desvanecidos de 1 y 3 ticks.
  - `epicfight-integration.md`: los ganchos usados pasan a "comprobado" si el dueño vio la R sin efecto y el modelo de Epic Fight apagado.
  - `worklog.md`: entrada nueva al principio.
- [ ] **Paso 5: commit.** `docs: close combat step 1 with test matrix`.

---

## Riesgos que el plan deja a la vista

- **El ícono de la barra de ataque.** El diseño dice que la barra de recarga no se usa y no se dibuja. Como el combo nunca la reinicia, queda siempre llena y casi no se ve. Pero el pequeño ícono de espada que vanilla dibuja sobre la mira al apuntar a un ser vivo puede seguir apareciendo:
  - quitarlo sin mixin exige redibujar la mira;
  - se hace en el paso 5, que trae mira propia;
  - si molesta antes, el dueño puede poner "Indicador de ataque: desactivado" en las opciones de Minecraft.
- **El servidor ve la mirada con 1 o 2 ticks de atraso.** En solitario no se nota (diseño, sección 16).
- **Desfase de tiempo del combo.** El servidor arranca cada golpe cuando le llega el clic, así que en red el golpe ajeno se ve con la latencia. La tolerancia de 2 ticks en la ventana de encadenar evita que el servidor reinicie el combo cuando el cliente no lo hizo. Con mucha latencia variable puede haber golpes 1 donde el cliente predijo un golpe 2. El daño lo decide el servidor.
- **Otros mods que cambian el modelo del jugador** pueden pisar `ModelSwap`, o al revés.
- **Primera persona.** La transformación del brazo se calcula a mano. Si no encaja con el arma, se ajusta en el juego; no afecta al daño.
- **La marca de "cargando la Descarga" del servidor puede quedar vieja.** Si el jugador cancela una carga abriendo el inventario y pega en los 3 segundos siguientes, el servidor puede rechazar ese golpe y el cliente lo corta.

## Autorrevisión

- **Cobertura del diseño (paso 1, sección 13):**

  | Entrega | Tarea |
  |---|---|
  | Epic Fight callado | 4 |
  | Etiqueta de armas | 4 |
  | Toma de clics y excepciones | 5 |
  | Combo con guardado de clic | 1 y 5 |
  | Corte con dash y con hechizo | 1 y 5 |
  | Golpe del servidor y tipo de daño | 2, 4 y 5 |
  | Sistema de animación | 3, 6 y 7 |
  | Tres animaciones | 6 |
  | Animación para los demás | 6 |
  | Cuerpo hacia la mira | 6 |
  | Interruptor `enabled` | 4, y usado en 5 a 7 |

  El clic derecho no cambia.
- **Pruebas unitarias de la sección 17 que tocan al paso 1:**
  - combo (Tarea 1);
  - arco y daño (Tarea 2);
  - muestreo y formato (Tarea 3).
  - Racha, crítico, guardia, parry, cámara y estamina quedan para sus pasos.
- **Firmas** usadas entre tareas:
  - `ComboState.press` y `tick` (Tareas 1, 5 y 6);
  - `ClipPlayback` (Tareas 3, 6 y 7);
  - `CombatData` (Tareas 4 a 6);
  - `PlayerAnimations.play` y `stop` (Tareas 6 y 7).
