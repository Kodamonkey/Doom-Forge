# Programar contra Epic Fight

**Histórico.** DoomForge dejó de usar Epic Fight (D-063). Lo que sigue valiendo de NeoForge y Minecraft está en `tech-stack.md`.

Guía de trabajo para quien toque el paquete `dev.doomforge.compat.epicfight` o diseñe algo que dependa de Epic Fight.

**Versión fijada:** `21.17.3.1-mc1.21.1-neoforge` · identificador `epicfight` · paquete raíz `yesman.epicfight`

**Nivel de certeza:** todo lo de "Leído en el código" viene de leer la rama `1.21.1` del repositorio el 2026-12-19 (que dice ser la 21.17.3), con un segundo agente verificando. **Nada se compiló ni se comparó aún con el `-sources.jar`.** Cuando confirmes algo, anótalo en "Verificado en el workspace" con una de las etiquetas de `AGENTS.md`.

Detalle completo y fuentes: `research/2026-12-19-epicfight-core.md`, `-epicfight-mobs.md`, `-mobility.md`, `-first-person.md`.

## Cómo leer el código de Epic Fight

**La referencia exacta es el `-sources.jar` de la versión fijada.** La rama `1.21.1` de GitHub dice ser la 21.17.3 y no tiene el parche 21.17.3.1. No hay etiqueta de git para 21.17.x.

**Cómo conseguirlo** (la ubicación en la caché es la habitual de Gradle, sin confirmar):

1. Buscarlo en la caché de Gradle (comandos abajo). Gradle guarda ahí el jar normal al compilar; el de fuentes suele llegar cuando IntelliJ sincroniza el proyecto.
2. Si no está: **[Persona]** sincronizar el proyecto en IntelliJ (botón de Gradle, "Reload") y volver a buscar.
3. O, con permiso del dueño, descargarlo a una carpeta fuera del repositorio (por ejemplo `%USERPROFILE%\doomforge-refs\`) desde:
   `https://api.modrinth.com/maven/maven/modrinth/epic-fight/21.17.3.1-mc1.21.1-neoforge/epic-fight-21.17.3.1-mc1.21.1-neoforge-sources.jar`

Git Bash (no trae `unzip`, y su `tar` no lee jars; el `tar.exe` de Windows sí; comprobado en esta máquina el 2026-12-19):

```bash
find ~/.gradle/caches/modules-2/files-2.1/maven.modrinth/epic-fight -name "*.jar"
/c/Windows/System32/tar.exe -xOf "<ruta-al-jar>" yesman/epicfight/world/capabilities/entitypatch/player/PlayerPatch.java
```

PowerShell:

```powershell
Get-ChildItem "$env:USERPROFILE\.gradle\caches\modules-2\files-2.1\maven.modrinth\epic-fight" -Recurse -Filter *.jar
tar -xOf "<ruta-al-jar>" yesman/epicfight/world/capabilities/entitypatch/player/PlayerPatch.java
```

El mismo comando sobre el jar normal (sin `-sources`) y la ruta `META-INF/neoforge.mods.toml` muestra la versión que declara Epic Fight.

Para buscar en todo el jar, descomprímelo en una carpeta temporal fuera del proyecto. En IntelliJ: Ctrl+clic sobre cualquier clase de Epic Fight.

## Lo que hay que tener presente siempre

1. **No hay API estable.** Casi todo lo útil (`Skill`, `PlayerPatch`, `ControlEngine`, registros) está fuera de `yesman.epicfight.api`. Por eso existe el puente único.
2. **La línea 1.21.1 está congelada** desde el 2026-05-31. No esperes arreglos.
3. **La documentación oficial está desactualizada** para 1.21.1. Menciona un paquete `api/neoevent` que ya no existe y formas de registro que no compilan. Confía en el código.
4. **Los recursos son "todos los derechos reservados".** Se pueden referenciar en tiempo de ejecución (por ejemplo `Animations.BIPED_STEP_FORWARD`); nunca copiar al repositorio.
5. **Epic Fight confía en el cliente.** Acepta del cliente el valor de estamina (`CPSetStamina`) y que inicie animaciones en el servidor, sin validar. Nuestra validación de servidor es contabilidad, no anti-trampas.
6. **El paquete de cliente está mal escrito a propósito:** `yesman.epicfight.client.world.capabilites` (sin la segunda "i").
7. **Las clases comunes de Epic Fight referencian clases de cliente dentro de lambdas.** Su anotación `@ClientOnly` es solo documentación; no quita nada. En nuestro código, ninguna clase de cliente en campos ni en firmas de código común.

## Leído en el código

### Obtener el estado de un jugador

```java
yesman.epicfight.world.capabilities.EpicFightCapabilities
    static @Nullable PlayerPatch<?> getPlayerPatch(@Nullable Player)
    static @Nullable ServerPlayerPatch getServerPlayerPatch(@Nullable ServerPlayer)
    static @Nullable LocalPlayerPatch getLocalPlayerPatch(@Nullable LocalPlayer)   // carga clases de cliente
```

Devuelven `null` si la entidad no tiene parche. Trátalo siempre.

### Estamina

En `yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch`:

| Método | Qué hace |
|---|---|
| `float getStamina()` / `float getMaxStamina()` | Máximo por defecto 15 (atributo `epicfight:stamina`) |
| `boolean hasStamina(float)` | |
| `void setStamina(float)` | Se recorta entre 0 y el máximo. En el servidor se sincroniza sola |
| `float getModifiedStaminaConsume(float)` | Aplica la penalización por peso de la armadura |
| `void resetActionTick()` | Retrasa la recarga unos 30 ticks |

- **No hay un método "consumir estamina".** Epic Fight lo hace así: `resetActionTick()` y luego `setStamina(getStamina() - cantidad)`. Usamos la misma secuencia en el servidor. Comparamos `getStamina() >= costo` a mano en vez de `hasStamina`, cuya desigualdad (estricta o no) está sin confirmar.
- **Fuera del modo batalla la barra de estamina no se ve.** `BattleModeGui#renderStaminaBar` la dibuja siempre, pero desplazada hacia abajo según su animación de deslizamiento, que en modo normal queda fuera de la pantalla.
- **Sin confirmar:** si la estamina se recarga en modo normal.
- **En el cliente, `LocalPlayerPatch.setStamina` no escribe localmente:** envía un paquete al servidor. No lo uses.
- `consumeForSkill(...)` exige que el jugador tenga esa habilidad equipada. No nos sirve.
- La recarga corre en el servidor, en `PlayerPatch.preTickServer`.

**Peligro para la Etapa 3:** si un efecto reduce el atributo `epicfight:stamina_regen`, tiene que quedar en 0 exacto o en 0.034 o más. Un valor intermedio provoca una división entera por cero en el tick del servidor.

### Modo batalla y bloqueo de movimiento

| Necesito saber | Cómo |
|---|---|
| ¿Está en modo batalla? | `patch.isEpicFightMode()` |
| ¿Tiene el movimiento bloqueado? | `patch.getEntityState().movementLocked()` |
| ¿En qué fase de ataque está? | `patch.getEntityState().getLevel()`: 1 preparación, 2 golpe, 3 recuperación |
| ¿Está aturdido o derribado? | `getEntityState().hurt()`, `.knockDown()`, `.inaction()` |

- Mientras `movementLocked()` es verdadero, Epic Fight pone en cero toda la entrada de movimiento del cliente, incluido el salto.
- Toda animación de acción bloquea movimiento, giro y habilidades por defecto.
- Fuera del modo batalla, Epic Fight ignora todas sus teclas de habilidad.
- **Epic Fight escucha el mismo `MovementInputUpdateEvent` que nosotros** y pone en cero la entrada, salto incluido, mientras bloquea el movimiento. No detectes el salto con `input.jumping`: lee la tecla (`options.keyJump.isDown()`). Su propio Phantom Ascent hace lo mismo.
- **La cámara de tercera persona** de Epic Fight depende de su opción de cliente `camera_mode` (`DISABLED`, `ON_AIMING`, `ALWAYS`), no del modo batalla. Lo que devuelve `isTPSMode()` hay que confirmarlo en el jar.

### Teclas por defecto de Epic Fight

| Acción | Tecla |
|---|---|
| Esquivar | Alt izquierdo. En el aire falla y Epic Fight guarda la pulsación 8 ticks: si el jugador aterriza en ese lapso, esquiva al tocar el suelo |
| Guardia | Botón derecho |
| Atacar / habilidad del arma | Botón izquierdo |
| Habilidad de movimiento | Espacio (compartida con saltar) |
| Cambiar de modo | R |
| Fijar objetivo | G |
| Editor de habilidades | K |
| Rueda de gestos | Y (**comprobado** el 2026-12-24). Abre una pantalla, y abrir una pantalla cancela lo que se mantiene pulsado. DoomForge se la traga mientras comparta tecla con Convergencia (D-055) |

### Lo que Epic Fight ya trae de movilidad

- **Doble salto:** `PhantomAscentSkill` (`epicfight:phantom_ascent`), en la ranura de movimiento. Usa tiempo de recarga, no estamina. Lo maneja el cliente. Solo en modo batalla. Referencia: `EpicFightSkills.PHANTOM_ASCENT`.
- **No hay dash aéreo.** El esquive exige estar en el suelo desde la 21.17.1.
- **Hay ataques aéreos.**
- **Solo existe una ranura de movimiento y una de esquive.**
- Para saber si Phantom Ascent está equipado: `patch.getSkill(SkillSlots.MOVER)` devuelve un `SkillContainer`; usar `hasSkill(EpicFightSkills.PHANTOM_ASCENT.get())`. Comparar con el `DeferredHolder` directamente siempre da falso.
- El esquive de Epic Fight bloquea daño con entidad causante que no sea explosión, magia, ni ignore armadura, invulnerabilidad o esquive (`EpicFightDamageTypeTags.BYPASS_DODGE`, etiqueta `epicfight:bypass_dodge`); y además ignora todos los proyectiles (`IGNORE_ALL_PROJECTILES`). Nuestro dash copia el filtro de daño, no el paso de proyectiles: un proyectil sin dueño (de un dispensador) sí golpea durante el dash (D-023).

Si el jugador tiene Phantom Ascent equipado y está en modo batalla (el único modo donde actúa), nuestro doble salto se desactiva (regla 2 del diseño, sección 7.2).

### Por qué no registramos la movilidad como habilidad de Epic Fight

- Con las teclas por defecto, la tecla de movimiento y el salto son ambas Espacio. Si la habilidad se puede lanzar, Epic Fight retrasa el salto y solo la lanza al **mantener** la tecla.
- Phantom Ascent lo evita devolviendo `false` en `canExecute()`. Pero ese mismo valor se evalúa en el servidor, así que el camino normal de lanzamiento nunca corre para esa habilidad.
- El servidor de Epic Fight probablemente no sabe si el jugador está en el aire (confianza media: la actualización de movimiento del jugador en el servidor está vacía y ningún mensaje la envía; no se buscaron otros lugares que la escriban).

### Eventos

Clase `yesman.epicfight.api.event.EpicFightEventHooks`. Los de cliente están en `yesman.epicfight.api.client.event.EpicFightClientEventHooks`.

| Grupo | Ganchos útiles |
|---|---|
| `Entity` | `TAKE_DAMAGE_INCOME` (cancelable), `TAKE_DAMAGE_PRE`, `TAKE_DAMAGE_POST`, `DELIVER_DAMAGE_INCOME` (cancelable), `ON_DODGE`, `ON_FALL`, `ON_STUNNED` |
| `Player` | `CAST_SKILL`, `CONSUME_SKILL`, `TOGGLE_MODE` |
| `Animation` | `START_ACTION`, `BEGIN`, `END`, `ATTACK_PHASE_END` |
| `Registry` | `ENTITY_PATCH` |

Registro:

- Global: `gancho.registerEvent(suscripción[, nombre][, prioridad])`. Las sobrecargas son `(s)`, `(s, int)`, `(s, String)` y `(s, String, int)`.
- Cancelable con contexto: `gancho.registerContextAwareEvent(suscripción, nombre, prioridad)`.
- Por entidad: `patch.getEventListener().registerEvent(gancho, suscripción, IdentifierProvider[, prioridad])`.

Trampas:

- **Cancelar `TAKE_DAMAGE_INCOME` hace que el atacante registre "fallado", no "bloqueado".** Sirve para un esquive. Para una guardia de mob hay que sobreescribir `tryHurt`.
- **Orden de prioridad: el número mayor corre primero.** La guardia del jugador escucha `TAKE_DAMAGE_INCOME` con prioridad 1, registrada por entidad; los oyentes globales y por entidad se ordenan juntos.
  - Para actuar antes que la guardia (nuestra invulnerabilidad de dash): prioridad 2.
  - Un oyente normal no corre si el evento ya se canceló. Para observar el resultado de una guardia o un parry: `registerContextAwareEvent` con prioridad menor que 1.
- **`TAKE_DAMAGE_INCOME` recibe todo daño** que llega a una entidad con parche (mobs, flechas, caída, fuego), no solo ataques de Epic Fight. Se publica desde el oyente de Epic Fight de `LivingIncomingDamageEvent` de NeoForge. Si un oyente nuestro de ese evento de NeoForge cancela antes, Epic Fight nunca procesa el golpe: el nuestro va con prioridad `LOWEST`.
- Accesores de `TakeDamageEvent.Income`: `getEntityPatch()` (luego `getOriginal()`), `getDamageSource()`, `getDamage()`; se cancela con `cancel()`.
- Al registrar, **pasa un nombre explícito** (`registerEvent(oyente, "doomforge:...", prioridad)`): el nombre por defecto sale de la pila de llamadas y queda mal.
- **`ON_FALL` solo se dispara tras 4 ticks o más en el aire.** No sirve como señal de "tocó el suelo".
- Un gancho de servidor registrado por entidad en el cliente se ignora sin avisar.
- El gancho `ENTITY_PATCH` se dispara durante la preparación común del juego. **El oyente tiene que registrarse en el constructor del mod.**
- El evento de registro de animaciones se dispara aún antes, durante la construcción de los mods.

### Cámara (solo cliente)

`yesman.epicfight.api.client.camera.EpicFightCameraAPI.getInstance()`:

- `isTPSMode()`, `isFirstPerson()`
- `getForwardYRot()`: el "frente" real cuando la cámara de tercera persona está desacoplada del cuerpo. Úsalo para dirigir movimientos.
- `setLockOn(boolean)`: fijar objetivo. Los métodos equivalentes de `LocalPlayerPatch` están marcados para eliminarse.

### Mobs (Etapa 2)

- Los mobs se parchean con subclases de `MobPatch` / `HumanoidMobPatch`, registradas con `EpicFightEventHooks.Registry.ENTITY_PATCH`, o por datapack en `data/<ns>/epicfight_mobpatch/<entidad>.json`.
- **Un parche de datapack reemplaza al de código** para el mismo tipo de entidad. Otro complemento que registre el mismo tipo también lo pisa. Por eso preferimos tipos de entidad propios.
- **Epic Fight no trae guardia, parry, esquive ni estamina para mobs en general.** Hay dos excepciones que sirven de ejemplo: `EndermanPatch.tryHurt` y `ZombifiedPiglinPatch.tryHurt` (paquete `yesman.epicfight.world.capabilities.entitypatch.mob`) devuelven "bloqueado". Léelas en el jar antes de escribir las nuestras.
- Cada golpe pasa por `LivingEntityPatch.tryHurt`, que devuelve éxito, bloqueado o fallado. Ese es el punto de extensión.
- Cualquier entidad que reproduzca una animación de esquive recibe invulnerabilidad automáticamente.
- El parche tiene `preTickServer()` y `postTickServer()`, que corren cada tick, también con el mob aturdido.
- Los atributos de Epic Fight se añaden solos a cualquier entidad parcheada, salvo estamina máxima y recarga.
- Los constructores de comportamiento por defecto (`MobCombatBehaviors.HUMANOID_*`) son objetos estáticos compartidos. No les añadas series: construye los tuyos.
- Datos sincronizados propios por entidad: `ExpandedEntityDataAccessor`, con registro `EpicFightRegistries.Keys.EXPANDED_ENTITY_DATA_ACCESSOR`.
- Una animación nueva puede reutilizar un archivo de Epic Fight con otros tiempos: `StaticAnimation.setResourceLocation(namespace, ruta)`. Epic Fight lo hace consigo mismo.
- Carpeta de animaciones de un complemento: `assets/<modid>/animmodels/animations/<ruta>.json`.

### Primera persona (Etapa 4)

- En modo batalla, Epic Fight cancela el dibujo normal de la mano y dibuja su propio modelo animado.
- Si la animación activa tiene un archivo hermano `pov/<nombre>.json`, usa esa pose. Si no, dibuja solo brazos y mangas con la animación de tercera persona.
- **Ningún ataque cuerpo a cuerpo tiene archivo de punto de vista.** Tampoco la guardia, el salto ni las reacciones a golpes.
- No hay documentación oficial del formato. Lleva `"format": "attributes"` en la raíz.
- Con `"others": true` la cabeza se dibuja. Para cuerpo sin cabeza: `"visibilities": {"head": false, "hat": false, "others": true}`.
- Epic Fight bloquea el mod First Person Model en modo batalla.
- En 1.21.1 los brazos de primera persona desaparecen al planear con élitros. El arreglo solo está en la rama 1.20.1.
- Para mover la cámara en primera persona: `ViewportEvent.ComputeCameraAngles` de NeoForge. El gancho `BUILD_TRANSFORM_POST` de Epic Fight no sirve para eso.

## Licencia

- Código: GPL-3.0. El README permite complementos que lo usen como dependencia.
- Recursos: todos los derechos reservados. No se redistribuyen, ni modificados.
- El README prohíbe vender complementos que usen recursos de Epic Fight.

## Verificado en el workspace

- 2026-12-20 · `EpicFightCapabilities.getPlayerPatch(Player)` · comprobado (compilado; firma confirmada con javap en 21.17.3.1) · coincide (estático, devuelve `PlayerPatch<?>`, anulable) · Claude
- 2026-12-20 · `PlayerPatch#getStamina`, `getMaxStamina`, `setStamina(float)`, `getModifiedStaminaConsume(float)`, `resetActionTick()`, `isEpicFightMode()`, `getSkill(SkillSlot)` · comprobado (compilado; javap en 21.17.3.1) · coincide. `getSkill` tiene también sobrecargas `(Skill)` y `(int)`; `SkillSlots.MOVER` resuelve la de `SkillSlot` · Claude
- 2026-12-20 · `getEntityState()` · comprobado · difiere de la tabla: no está en `PlayerPatch` sino heredado de `LivingEntityPatch` (público, devuelve `EntityState`); se llama igual desde un `PlayerPatch` · Claude
- 2026-12-20 · `SkillContainer#hasSkill(Skill)` · comprobado · coincide (también existe `hasSkill()` sin argumentos) · Claude
- 2026-12-20 · `EntityState#movementLocked()` · comprobado · coincide · Claude
- 2026-12-20 · `SkillSlots.MOVER` · comprobado · coincide (enum que implementa `SkillSlot`) · Claude
- 2026-12-20 · `EpicFightSkills.PHANTOM_ASCENT` · comprobado · coincide: `DeferredHolder<Skill, PhantomAscentSkill>`; `.get()` se pasa a `hasSkill` · Claude
- 2026-12-20 · `EpicFightCameraAPI.getInstance()`, `isTPSMode()`, `getForwardYRot()` · comprobado · coincide. **`isTPSMode()` depende de** que la cámara de Minecraft sea `THIRD_PERSON_BACK`, de que `ClientConfig.getTpsActivationType().shouldSwitch(...)` sea verdadero (opción de cliente `TPSActivationType`) y de que ningún oyente cancele el evento `ACTIVATE_TPS_CAMERA`. **No depende del modo batalla** directamente. `getForwardYRot()` ya devuelve `cameraYRot` si `isTPSMode()` y el yaw del jugador si no; `forwardYaw` repite esa lógica a propósito, como pide el diseño · Claude
- 2026-12-20 · Servidor dedicado con `EpicFightBridge` y `DebugCommand` · comprobado · `runServer` llegó a `Done (4.141s)!`; el código común no carga clases de cliente · Claude
- 2026-12-20 · `EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME` · comprobado (compilado; javap en 21.17.3.1) · coincide: `CancelableEventHook<TakeDamageEvent$Income>` · Claude
- 2026-12-20 · `EventHook#registerEvent(DefaultEventSubscription<T>, String, int)` · comprobado · coincide (también `(s)`, `(s, int)`, `(s, String)`). La suscripción es una interfaz funcional con `fire(T)`, así que acepta una lambda · Claude
- 2026-12-20 · `TakeDamageEvent$Income` / `TakeDamageEvent#getDamageSource()` / `LivingEntityPatchEvent#getEntityPatch()` / `Event#cancel()` · comprobado · difiere en el paquete: `getEntityPatch` está en `yesman.epicfight.api.event.LivingEntityPatchEvent` (no en `types.entity`); `cancel()` está en `yesman.epicfight.api.event.Event`. `getDamageSource` coincide. `getOriginal()` del patch devuelve la entidad y se usa con `instanceof ServerPlayer` · Claude
- 2026-12-20 · `EpicFightDamageTypeTags.BYPASS_DODGE` · comprobado · coincide: `TagKey<DamageType>` en la interfaz `yesman.epicfight.world.damagesource.EpicFightDamageTypeTags`; se usa con `DamageSource#is` · Claude
- 2026-12-20 · NeoForge: `PlayerTickEvent.Post`, `LivingFallEvent`, `PlayerFlyableFallEvent`, `LivingIncomingDamageEvent`, `AttachmentType.builder`, `NeoForgeRegistries.ATTACHMENT_TYPES`, `RegisterPayloadHandlersEvent#registrar("1")` con `playToServer`/`playToClient`, `PacketDistributor.sendToPlayer`, `ModConfigSpec`, `Player#mayFly()` y `ItemStack#canElytraFly(LivingEntity)` · comprobado (compilados con los nombres y paquetes del plan, sin cambios) · Claude
- 2026-12-20 · Servidor dedicado con la Tarea 5 (config, adjuntos, cargas de red, ganchos de daño) · comprobado · `runServer` llegó a `Done (4.382s)!`, creó `run/config/doomforge-server.toml` y no hubo errores de carga útil ni de configuración · Claude
- **Pendiente (paso 7, [Persona]):** probar `/doomforge debug status` y `drain` en el juego (valor de `battleMode` con R, recarga en modo normal para D-013, `drain 5` y `drain 100`).
- 2026-12-20 · `EventHook` ordena los suscriptores con `Comparator.reverseOrder()`: una prioridad mayor corre primero; la nuestra (2) corre antes que `GuardSkill` (1) · coincide con el jar (javap -c) · Claude
- 2026-12-20 · `CancelableEventHook.processSub` salta los suscriptores posteriores una vez cancelado el evento · coincide con el jar (javap -c) · Claude
- 2026-12-20 · Un `TakeDamageEvent.Income` cancelado hace que `LivingEntityPatch.tryHurt` devuelva `AttackResult` `MISSED`, y `VanillaEntityEventHooks.onDamageIncomes` cancela entonces el evento de NeoForge · coincide con el jar (javap -c) · Claude
- 2026-12-20 · El filtro de daño del dash coincide con el validador de `DodgeAnimation` · coincide con el jar (javap -c) · Claude
- 2026-12-20 · `getModifiedStaminaConsume(x)` es lineal, `(1 + (weight/40 − 1)·penalty)·x`, así que `costMultiplier = f(1.0F)` es exacto · coincide con el jar (javap -c) · Claude
- 2026-12-20 · `setStamina` limita el valor y escribe en `ExpandedSyncedData`, así que el valor se sincroniza con el cliente · coincide con el jar (javap -c) · Claude
- 2026-12-20 · `resetActionTick` pone `staminaRegenAwaitTicks = 30` · coincide con el jar (javap -c) · Claude
- 2026-12-20 · La recarga de estamina corre en `PlayerPatch.preTickServer` sin comprobar el modo batalla · **leído** (no confirmado en el juego); baja el riesgo de D-013 · Claude
- 2026-12-20 · `ControlEngine#epicfight$moveInputEvent`: se registra con `IEventBus.addListener(Consumer)`, sin prioridad (queda `NORMAL`); llama a `inputTick(Input)`, que puede reescribir la entrada (`PlayerInputState.copyWith`, `InputManager.setInputState`), y después publica su propio `MappedMovementInputUpdateEvent`. Por eso el movimiento ágil (D-035, D-036) escucha `MovementInputUpdateEvent` con prioridad `LOWEST`: ve la entrada ya modificada · leído (bytecode de las clases compiladas de Epic Fight con `javap -c`, no el `-sources.jar`) · Claude
- 2026-12-21 · `EpicFightDamageTypeTags.UNBLOCKALBE` y `EpicFightDamageTypeTags.GUARD_PUNCTURE` · coincide con el jar (javap) · coincide: los dos son `public static final TagKey<DamageType>` de la interfaz `yesman.epicfight.world.damagesource.EpicFightDamageTypeTags`; el bloque estático los crea con `create("unblockable")` y `create("guard_puncture")`, así que las etiquetas son `epicfight:unblockable` (la constante se escribe `UNBLOCKALBE`, con la errata de Epic Fight) y `epicfight:guard_puncture`. Los usa `EpicFightBridge.isUnblockable` para la Égida; compilado en este workspace · Claude
- 2026-12-21 · `EpicFightBridge.registerIncomingFilter(id, prioridad, filtro)` sobre `TAKE_DAMAGE_INCOME` · comprobado (compilado; `runServer` llegó a `Done (3.647s)!`) · la Égida se registra como `"doomforge:aegis"` con prioridad 3, antes de la invulnerabilidad del dash (2) y de la guardia de Epic Fight (1); `registerDodgeWindow` pasa a llamarlo con `"doomforge:dash_iframes", 2`, sin cambiar su comportamiento. Que la Égida bloquee en el juego falta probarlo **[Persona]** · Claude
- 2026-12-24 · Ganchos para callar a Epic Fight mientras el combate propio está encendido (`EpicFightSilencer`, `EpicFightClientSilencer`): `EpicFightEventHooks.Player.TICK_EPICFIGHT_MODE` y `TOGGLE_MODE`, `EpicFightClientEventHooks.Render.VALIDATE_PLAYER_MODEL_TO_RENDER` y `Camera.ACTIVATE_TPS_CAMERA` · coincide con el jar (javap), compilado · los cuatro son `EventHook`, así que se registran con `registerEvent(oyente, "doomforge:...", prioridad)`; sin nombre, el nombre sale de la pila de llamadas. `TogglePlayerModeEvent.getPlayerMode()` es el modo de destino: solo se cancela hacia `EPICFIGHT`, porque Epic Fight usa el cambio a `VANILLA` para sacar al jugador. Cancelar `TOGGLE_MODE` no basta en el cliente: `LocalPlayerPatch.toEpicFightMode` llama antes a `BattleModeGui.slideUp()` y la barra se queda en pantalla. Por eso `EpicFightClientSilencer` vacía `EpicFightKeyMappings.SWITCH_MODE` en `ClientTickEvent.Pre`; Epic Fight la lee después, al inicio de `Minecraft.handleKeybinds`. **Comprobado** en el juego el 2026-12-24 con `runPlaytest`: la R no hace nada, se ven el modelo y la cámara de Minecraft, y con `combatEnabled = false` la R vuelve a activar el modo batalla · Claude
- 2026-12-24 · La barra de modo batalla de Epic Fight (`RenderEngine.getInstance().battleModeHUD`) nace visible en cada mundo, aunque no haya modo batalla · comprobado (capturas) · `EpicFightClientSilencer` la esconde con `slideDown()`, que no hace nada si ya está escondida · Claude
- 2026-12-24 · Epic Fight sigue dibujando sobre el objetivo un contorno rojo, una flecha roja y una barra pequeña de vida · comprobado (capturas) · no se encontró un gancho para quitarlos; solo sus opciones de cliente. Se van cuando se quite Epic Fight (paso 3) · Claude
- 2026-12-24 · Retocar animaciones sin reiniciar: el juego de desarrollo lee los recursos de `build/resources/main`, no de `src` · **leído** (F3+T no se probó) · editar el JSON en `src/main/resources`, correr `.\gradlew processResources` y apretar F3+T · Claude

Formato de cada entrada:

```markdown
- 2026-MM-DD · `Clase#miembro` · <leído | coincide con el sources.jar | coincide con el jar (javap -c) | comprobado> · <coincide | difiere: cómo es en realidad> · <quién>
```

"Coincide con el jar (javap -c)": comparado con el bytecode del jar binario de la versión fijada, porque no hay sources.jar en caché. Vale lo mismo que "coincide con el sources.jar".

### Preguntas abiertas

- ¿La regla de juego `WEIGHT_PENALTY` se sincroniza con el cliente? Si no se sincroniza y alguien la cambia, los multiplicadores de coste del cliente y del servidor serían distintos.

