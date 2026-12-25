# Peleas estilo souls: base técnica

- **Fecha:** 2026-12-25. **Sirve a:** `docs/superpowers/specs/2026-12-25-peleas-design.md`.
- **Cómo se hizo:** siete lectores, uno por tema, sobre las fuentes exactas de NeoForge 21.1.268 y el código del mod en `ac1ee54`. Dos verificadores intentaron refutar cada dato; lo que corrigieron está cambiado en el texto y marcado "(corregido al verificar)".
- **Nivel de certeza:** todo es **leído**. Nada se compiló ni se jugó.
- **Rutas:** `mc/`, `MC/` y `net/...` son las fuentes de Minecraft (`build/moddev/artifacts/neoforge-21.1.268-sources.jar`).
- **Si una nota contradice al diseño, manda el diseño.** Las recomendaciones de valores son del lector de cada tema; la sección "Choques resueltos" del final dice cuál quedó.

## Combate propio: código de hoy y pasos 2, 3 y 4

Todo leído, nada ejecutado. `mc/` = `mcsrc/net/minecraft/`; el resto, el repo (`src/main/java/dev/doomforge/` abreviado `…/`).

### 1. Todo lo que toca Epic Fight (EF) y su reemplazo

| Dónde | Reemplazo |
|---|---|
| `…/compat/epicfight/**` (4 clases) | Se borra |
| `DoomForge.java:9-10,73-77,87-89,91` | Un solo registro: `DefenseListener` |
| `FactsReader.java:31-34`, `ServerMobility.java:33` | `Stamina` propia; fuera modo batalla, salto nativo y multiplicador |
| `CombatFacts.java:32`, `SorceryFacts.java:19` | Aturdido propio, misma marca `LOCKED` |
| `DashInvulnerability.java:25-27` | Etiqueta `doomforge:bypass_dodge`; sin `movementLocked` |
| `AegisDefense.java:68-69` | `doomforge:bypass_dodge` y `doomforge:unblockable` |
| `ClientMobility.java:86,117` | `player.getYRot()`; aturdido propio |
| `StaminaHud.java:45-48`, `EssenceHud.java:59-61` | Estamina propia |
| `DebugCommand.java:75-92` | Estamina propia; quitar campos de EF |
| `ServerConfig.java:109-110,237-238`, `MobilityTuning`, `MobilityRules.java:20-27`, `AirControl.java:13`, `Flag.BATTLE_MODE/NATIVE_AIR_JUMP`, `RejectReason.WRONG_MODE` | Se borran |
| `MobilityFacts.costMultiplier`, `MobilityRules.java:49` | Se borran |
| `ClientConfig.java:21-23`, `StaminaBar.visible` | `showStaminaBar`, sin `battleMode` |
| Solo comentarios: `ClientCombat:98`, `ServerConfig:121,200`, `IFrames:7`, `AegisDeflection:31`, `ServerFarness:104`, `SorceryDamage:15`, `ClientMobility:74,144`, `FactsReader:40` | Reescribir |
| `data/doomforge/capabilities/weapons/*.json` (2) | Se borran |
| `build.gradle:29-34,154,193`, `gradle.properties:42-43`, `neoforge.mods.toml:49,89-94` | Se quitan (el repositorio Modrinth solo sirve a EF) |
| Playtest: `Playtest.java:5,223`; `Scenes.java:5,57-65,379-391` | Llenar con la estamina propia; borrar `epicfight-quiet`; `combat-off` pasa a comprobar combate vanilla |
| Pruebas: `IFramesTest`, `StaminaBarTest`, `MobilityRulesTest`, `AirControlTest`, `TestFixtures` | Ajustar firmas |
| Docs: `AGENTS.md` (reglas 1, 4, 5, 6 y comprobaciones), `CLAUDE.md:10`, `project-brief.md`, `tech-stack.md`, `epicfight-integration.md`, `README.md`, `roadmap.md` | Reescribir; el puente pasa a histórico |

- `lep.txt` (raíz, sin seguimiento) es un volcado de javap de EF: no debe entrar en un commit.
- El jar de EF no trae datos para `bypass_dodge`, `unblockable` ni `guard_puncture`: solo `is_magic` e `is_melee`. Las etiquetas propias pueden nacer vacías sin cambiar nada.
- **Conservar `LOCKED`/`MOVEMENT_LOCKED`** en los núcleos y alimentarlas con el aturdido propio: ya frenan combo, hechizos, movilidad y control aéreo.

### 2. Estamina (paso 2)

- `StaminaState` + `StaminaTuning` puros; el puerto ya existe (`StaminaPort`, `MobilityService.java:11`).
- Adjunto como `SorceryAttachments.STATE` (`SorceryAttachments.java:89-93`): sincronizado al dueño y avanzado en ambos lados (`SorceryTicker.java:26-60`). Sin copia al morir, nace llena.
- Trampa: cada sincronización reemplaza el objeto del cliente; releerlo siempre.
- El cliente debe descontar al predecir el dash; si no, la barra va atrasada.

### 3. Orden real del daño

`ServerPlayer.hurt` → `Player.hurt` (creativo sale en :925, dificultad en :935) → `LivingEntity.hurt`:

1. `LivingIncomingDamageEvent` (`mc/world/entity/LivingEntity.java:1153`), solo servidor.
2. `LivingShieldBlockEvent` (:1164).
3. `invulnerableTime` (:1190).
4. Armadura, encantamientos, absorción (`actuallyHurt`).
5. Ira, animación de daño, empujón 0,4 (:1253), sonido.

**Cancelar en 1** devuelve `false` y salta todo: sin empujón, sin destello, sin gastar armadura, sin invulnerabilidad breve. `Mob.doHurtTarget` (`Mob.java:1498-1515`) solo aplica retroceso, encantamientos y sonido si devolvió `true`; veneno, hambre, wither y fuego dependen de lo mismo (`CaveSpider:30`, `Husk:58`, `WitherSkeleton:89`, `Zombie:350`). Una guardia cancelada no envenena.

**`LivingShieldBlockEvent` no sirve de base**: bloqueando todo el daño, igual pone `invulnerableTime`/`hurtTime` en el servidor. Los empujones (0,4 y `blockedByShield`) se calculan, pero **no llegan al cliente de un jugador**: sin daño no hay `markHurt` (`LivingEntity.java:1238`) y `ServerEntity.java:223-226` solo envía la velocidad al propio jugador si `hurtMarked`. A un mob que bloquee (duelista) sí lo mueven. `lastHurt` queda en 0, así que esa invulnerabilidad tampoco protege del golpe siguiente. El motivo real para no usarlo es que corre más tarde y mezcla nuestra guardia con el escudo. El escudo de vanilla sigue solo, después del nuestro. (corregido al verificar)

#### Diseño del escucha

Uno en `LOWEST`, núcleo puro `DefenseRule`: **Lejanía > Égida > dash > parry > guardia**.

- **Trampa principal:** hoy el orden bueno lo da el gancho de EF (Lejanía 4, Égida 3, dash 2). El respaldo de NeoForge está registrado dash (`DoomForge:73`), Lejanía (:77), Égida (:89), todos `LOWEST`, y el bus respeta el orden de registro. Borrar solo EF deja al dash antes que la Égida, sin error.
- El evento llega **antes** de `invulnerableTime`: la guardia cobraría golpes que vanilla habría descartado. Con `invulnerableTime > 10` y sin `bypasses_cooldown`, la **guardia** cancela sin cobrar. El **parry sí cuenta siempre**: si no, un daño cualquiera recibido justo antes (caída, fuego, otro mob) anularía un parry bien hecho. Vanilla solo descarta si el daño no supera a `lastHurt`; si es mayor, aplica la diferencia (:1190-1198). (corregido al verificar)
- El daño visto es antes de armadura y con dificultad: "la mitad del daño" cuesta más en Difícil.
- En creativo no hay evento: el parry se prueba en supervivencia.
- **Cuerpo a cuerpo** = `getDirectEntity() == getEntity()`, ser vivo, y no `is_projectile`, `is_explosion`, `neoforge:is_magic`, `bypasses_shield`, `doomforge:unblockable`. `is_magic` es necesaria: las espinas tienen al mob como entidad directa.
- Cancelar no saca el `DamageContainer` de la pila (:1152-1153). Ya pasa hoy; es una fuga pequeña.
- Sonido, destello y empujón leve los pone el mod.
- La racha se pierde en `LivingDamageEvent.Post`.

### 4. Clics

**Izquierdo:** `ClientCombat` vacía `keyAttack` en `ClientTickEvent.Pre` (:87-94) y cancela `InteractionKeyMappingTriggered` (:100-114).

**Derecho:** igual con `keyUse` e `isUseItem()`.

- Cancelar en la mano principal hace `return` (`mc/client/Minecraft.java:1721-1724`): la otra mano tampoco se usa. Hay que decidir `offhand_over_guard` antes.
- Mantenido, vanilla repite cada 4 ticks (:1714, :2043): la guardia lee `keyUse.isDown()`; la ventana de parry, solo un clic nuevo **y con 10 ticks o más desde la pulsación anterior** (diseño 10.2, línea 311). (corregido al verificar)
- No usar `startUsingItem`: frena a 0,2, bloquea el combo (`USING_ITEM`) y los hechizos.
- **Sin correr:** en `MovementInputUpdateEvent` (prioridad normal), `setSprinting(false)` y limitar `forwardImpulse` a 0,79; correr exige 0,8 (`LocalPlayer.java:1122`).
- **"Entidad no hostil"** no puede ser `!(e instanceof Enemy)`: lobo, abeja y gólem enojados y jugadores no son `Enemy`. Guardia si es `Enemy`, `Player` o `Mob.isAggressive()`.
- Enviar la casilla (`ServerboundSetCarriedItemPacket`) antes de levantar, como en `ClientCombat:138`.

### 5. Racha y crítico

- `StrikeExecutor.strike` devuelve `true` con cualquier herido; la racha necesita "rival" (`secondaryEligible`, :168).
- `ComboState` no tiene crítico ni sabe si el botón sigue apretado. No añadirlo a `hits`: rompería `% hitCount` (:149,:168). Estado aparte.
- Caso sin definir: clic guardado **y** mantenido. Propuesta: con racha cargada gana el crítico.

### 6. Diseño aprobado que ya no coincide

- Sección 6 (línea 124): la etiqueta ya incluye `heavy_weapons` y `light_weapons`. **Dagas y mandoble se cubren; hacha y herramientas no.** Ventana igual para todas.
- Línea 59 dejaba otras armas fuera; ya existen (D-056). El crítico debe pasar por `WeaponProfile`.
- 10.3 no nombra la Lejanía; va primera. Con ella arriba no hay guardia.
- No dice qué pasa al lanzar hechizos cubierto. Propuesta: cargar o Lejanía bajan la guardia; Égida y Repulsión no.
- Un clip de guardia en bucle vuelve tras un dash (`PlayerAnimations`, `INTERRUPTED`): pararlo si la guardia ya no está.
- Dagas: la segunda hoja sigue el clip de la primera; el mandoble no tiene agarre a dos manos. Tres poses de guardia.
- D-061: guardia, parry y dash en suelo son iniciales; dejar un solo punto de consulta de habilidades.

### 7. Sin comprobar

- Mundos guardados con EF al quitarlo.
- Sensación de 5 ticks y del 79 % de velocidad.


---

## Golpes de los mobs: de instantáneo a preparación / impacto / recuperación

Todo es **leído** (nada se compiló ni se jugó). Rutas relativas a `mcsrc/net/minecraft/world/entity/`, salvo indicación.

### Quién dispara el golpe

| Mob | Disparador | Nota |
|---|---|---|
| zombi, husk, zombi aldeano, piglin zombificado | `ZombieAttackGoal` → `MeleeAttackGoal.checkAndPerformAttack` (`ai/goal/MeleeAttackGoal.java:150-156`) | hambre del husk: `Husk.doHurtTarget:56` |
| drowned | `DrownedAttackGoal` (`monster/Drowned.java:273`) + tridente aparte | condición propia `okTarget` |
| esqueletos | `meleeGoal`/`bowGoal`, privados y finales; `reassessWeaponGoal` los quita y vuelve a poner (`monster/AbstractSkeleton.java:156-173`) | wither del esqueleto negro: `WitherSkeleton:88` |
| araña, araña de cueva | `SpiderAttackGoal` (`monster/Spider.java:181`) + `LeapAtTargetGoal` | veneno: `CaveSpider:29` |
| vindicador, enderman, endermite, silverfish, ravager, gólem de hierro | `MeleeAttackGoal` normal | ravager y gólem mandan evento 4 y sonido ANTES de `hurt` |
| creeper | `MeleeAttackGoal` solo para acercarse; `doHurtTarget` devuelve true sin dañar (`Creeper:191`) | **excluirlo**; su aviso es `SwellGoal` |
| piglin, brute, hoglin, zoglin, warden | Brain: `ai/behavior/MeleeAttack.java:20-35` | cooldown 20/20/40 (cría 15)/40 (cría 15)/18 |
| blaze | `BlazeAttackGoal`, a menos de 2 bloques, sin `swing` (`Blaze:201-209`) | |
| vex, phantom | contacto en su embestida (`Vex:277`, `Phantom:516`) | tras tocar, cambian de fase y se van |
| guardián | rayo cargado, luego `indirectMagic` + `doHurtTarget` (`Guardian:424-436`) | ya avisa |
| slime, cubo de magma | `playerTouch` → `dealDamage` → `hurt`; **no pasa por `doHurtTarget`** (`Slime:256-271`) | en cada tick de contacto |
| pillager, evoker | sin golpe cuerpo a cuerpo propio (`Pillager:64-73`) | |

### Comparación

**(a) Reemplazar el goal en `EntityJoinLevelEvent`**
- El evento sale para nuevos, cargados de disco y convertidos (`PersistentEntitySectionManager:79, 247`; `convertTo` crea otra entidad, `Mob:1331-1372`).
- `goalSelector` y `targetSelector` son públicos (`Mob:113-114`).
- Se pierden las condiciones de cada subclase (araña de día, drowned) si no se copian.
- En esqueletos falla en silencio: `reassessWeaponGoal` compara por identidad y vuelve a poner el original. Haría falta un AT `public-f` sobre `meleeGoal`.
- No sirve para Brain.

**(b) Cancelar el daño y repetir `doHurtTarget`**
- Cancelar es limpio en lo que sigue: `hurt` da false (`LivingEntity:1153`) y se saltan empuje, encantamientos, `setLastHurtMob`, sonido, fuego, hambre, veneno y wither (`Mob:1499-1519`).
- Lo de antes ya ocurrió: `swing` se envió y el cooldown se reinició. Ravager, gólem, hoglin, zoglin y warden ya mandaron animación y sonido. Se verían dos golpes.
- El phantom pasa a dar vueltas y se aleja: su golpe diferido fallaría casi siempre. El vex solo deja de cargar: su `MoveControl` sigue hasta quedar a unos 0,5 bloques de los ojos del jugador y frena a la mitad (`Vex:316-324`), así que muchas veces seguiría al alcance. (corregido al verificar)
- Hay que repetir `doHurtTarget`, no `hurt(source, event.getAmount())`: `Player.hurt` ya escaló por dificultad (`player/Player.java:936`).
- `MOB_ATTACK` también lo usan el rugido del ravager, el slime, el pez globo y el dragón. No se puede atrapar todo a ciegas.
- Cada cancelación deja un `DamageContainer` sin sacar de la pila (`LivingEntity:1152-1153`): fuga pequeña de NeoForge, mala si se cancela en cada tick.

**(c) Portero: recomendado**
- Un `Goal` propio, sin flags, siempre activo, `requiresUpdateEveryTick() = true`, puesto **primero** en `goalSelector`.
- Los goals corren en orden de inserción, no de prioridad (`ai/goal/GoalSelector.java:30, 97-124`). Al entrar al mundo: copiar `getAvailableGoals()` (es el conjunto vivo), vaciarlo, añadir el portero y volver a añadir los mismos `WrappedGoal`.
- Goals: en cada tick pone `ticksUntilNextAttack` alto (AT) en todo `MeleeAttackGoal` presente. En zombis ese número decide los brazos: `ZombieAttackGoal:30` los sube si queda menos de 10. Con 11 o más se quedan a -80° y el aviso se distingue mejor; con 2 a 10 suben a -120°. (corregido al verificar) Vanilla se acerca y mira, pero nunca pega ni hace `swing`.
- Tiene que ser un goal y no `EntityTickEvent.Pre`: `start()` pone el contador en 0 y el mismo tick ejecuta `tick()` (`MeleeAttackGoal:79-84`, `GoalSelector:108-113`). Desde Pre se escaparía un golpe en cada arranque. El portero corre entre ambos.
- Brain: `goalSelector` corre antes que `customServerAiStep` (`Mob:785-800`). El mismo portero escribe `ATTACK_COOLING_DOWN` con vida 2 y `MeleeAttack` no arranca.
- Aguanta el cambio de arma: el goal vuelto a poner queda detrás del portero.

### Ciclo que lleva el portero
1. **Empieza** si el melee de vanilla corre (o corrió hace ≤20 ticks), hay objetivo vivo, `isWithinMeleeAttackRange`, línea de visión y turno libre. Brain: `getTarget()` ya lee la memoria; no debe tener un arma a distancia utilizable.
2. **Preparación:** pose propia por red, sonido, raíz de movimiento.
3. **Impacto** en tick fijo: alcance + cono + visión; entonces `swing` + `doHurtTarget`, que conserva todos los efectos.
4. **Recuperación:** raíz, y pausa propia.

La red (b) queda solo para una lista cerrada: blaze, y mobs de otros mods por etiqueta de datos. Slime, phantom, vex y guardián golpean directo: su salto, picada o rayo es el aviso.

### Raíz y aturdido
- **No `setNoAi`:** se guarda en disco (`Mob:444`) y apaga `travel`: sin gravedad ni empuje (`LivingEntity:2219`, `Entity:3216`).
- **No cancelar `EntityTickEvent.Pre`:** para también `invulnerableTime` (`LivingEntity:476`), gravedad y muerte. El segundo golpe del jugador no entraría.
- **Raíz:** modificador transitorio −100 % (`ADD_MULTIPLIED_TOTAL`) en `MOVEMENT_SPEED` y `JUMP_STRENGTH`. No se guarda (`AttributeInstance:94, 181-196`), sirve para goals y Brain y deja gravedad y empuje. Usar `addOrUpdateTransientModifier` (`:86`), que se puede repetir; `addTransientModifier` dos veces lanza excepción (`:76-80`). Un mob montado no se detiene así: hay que frenar también a su montura. (corregido al verificar)
- **Aturdido (en `EntityTickEvent.Pre`, cada tick):** raíz + `disableControlFlag` MOVE, LOOK y JUMP + `getNavigation().stop()` + `stopUsingItem()`. `updateControlFlags` los reactiva cada 5 ticks (`Mob:358, 369-375`): hay que repetirlo, y se limpia solo al terminar. Brain: además `ATTACK_COOLING_DOWN`. **Ojo:** apagar MOVE/LOOK hace que `MeleeAttackGoal.stop()` llame a `setAggressive(false)` (`MeleeAttackGoal:93`): el vindicador cruzaría los brazos y perdería el hacha de la vista. El portero, que corre después de esa limpieza, debe volver a poner `setAggressive(true)` cada tick a los que lo necesitan. (corregido al verificar)
- **Preparación:** apagar solo JUMP, para que la araña no salte. Con `followingTargetEvenIfNotSeen=false` el goal de vanilla termina solo si la ruta acaba (`MeleeAttackGoal:69-70`), aunque no se toque; entonces otro goal (paseo, mirar alrededor) puede girar al mob, y `MoveControl` gira `yRot` hasta 90° por tick aun con velocidad 0. Por eso el aviso vive en el portero, y el portero guarda la dirección del golpe y mide el cono con ella, no con `yRot`. Apagar también MOVE y LOOK durante el aviso es válido si el portero mira al jugador él mismo. (corregido al verificar)
- **Creeper:** apagar MOVE no basta. `SwellGoal.stop()` no toca `swellDir` y `Creeper.tick` sigue sumando. En Pre: `setSwellDir(-1)` cada tick (`Creeper:133-155`). Encendido con mechero no se detiene: `isIgnited()` lo vuelve a 1.
- **Vex y phantom** no usan `MOVEMENT_SPEED` en su control de movimiento (`Vex:316-324`, `Phantom:401`): caso aparte.
- **Evoker:** `SpellcasterUseSpellGoal` no declara flags (`SpellcasterIllager:179-233`); el hechizo sale aunque esté aturdido.
- **Enderman:** se teletransporta fuera de los goals; cancelar `EntityTeleportEvent.EnderEntity` durante el aturdido.
- **Piglin con ballesta:** `CrossbowAttack` no mira el cooldown; un disparo listo sale igual.

### Trampas
- Warden: `SonicBoom` usa el mismo `ATTACK_COOLING_DOWN` con 60 ticks. Si queda más vida que la nuestra, no pisarla ni empezar golpe.
- `hurt` lanza el evento antes de mirar `invulnerableTime`: el parry ve el golpe, pero un segundo mob que pega dentro de los 10 ticks puede no hacer daño (`LivingEntity:1153, 1190`).
- Los brazos del zombi ya van alzados sin estar agresivo (`client/model/AnimationUtils.java:75`): `setAggressive` casi no se nota. Hace falta pose propia.
- Alcance de vanilla: caja + 0,83 en horizontal y 0 en vertical (`Mob:104, 1488`). Con el mob quieto, un paso atrás esquiva.

### Por probar en el juego
- Deslizamiento al poner la raíz, giro durante la preparación, alcance justo, ritmo del goal al llegar pegado, y compatibilidad con mods que cambien `GoalSelector`.


---

## 3. Mostrar los avisos de los mobs en los clientes

Todo está **leído**, nada probado en juego. Rutas `net/...` = `mcsrc`. NF = `neoforge-21.1.268-sources.jar`. `anim/...` = `src/main/java/dev/doomforge/anim`.

### Decisión
Tres capas, de la más barata a la más vistosa. Las dos primeras valen para cualquier mob:

1. **Inclinar el cuerpo entero** (pista `ROOT` del clip) con `RenderLivingEvent.Pre/Post` y el `PoseStack`.
2. **Sonido en la entidad** al empezar, y una marca en el borde de la pantalla si el atacante no se ve.
3. **Brazos, cabeza y patas** con una subclase pequeña del modelo de vanilla, solo si el modelo del renderer es exactamente el de vanilla. Si no, quedan 1 y 2 más el `swing()` normal.

Primer zombi: `ZombieModel` cubre zombi y husk. Sin codos ni rodillas.

### Por qué funciona el cambio de modelo
- `LivingEntityRenderer.model` ya está abierto por el AT del repo. Es un modelo por renderer, compartido por todas las entidades del tipo.
- Orden en `LivingEntityRenderer.render`: `Pre` (53), `pushPose` (54), `attackTime` (55), `prepareMobModel` (118), `setupAnim` (119), dibujo (128), capas (132), `popPose` (137), `Post` (139).
- Por eso mover partes en `Pre` no sirve: `setupAnim` las pisa. Hay que hacerlo al final de `setupAnim`, o sea en una subclase.
- Ninguno es `final` y todos tienen constructor público con `ModelPart`: `ZombieModel`, `DrownedModel`, `SkeletonModel`, `BoggedModel`, `ZombieVillagerModel`, `PiglinModel`, `EndermanModel`, `IllagerModel`, `SpiderModel`, `CreeperModel`.
- **Reusar las piezas, no hornear otras.** El constructor de `ModelPart` es público: con las partes públicas del modelo actual (`head`, `hat`, `body`, brazos, piernas) se arma otra raíz. Así no hace falta una tabla de `ModelLayers` y se conserva la geometría que haya. En los jerárquicos (illager, araña, creeper) `root()` es pública.
- `PiglinModel` pide además `ear` y `cloak`, que son privados: poner piezas vacías. Las orejas van dentro de `head`.
- Se instala en `EntityRenderersEvent.AddLayers`, igual que `ModelSwap`. Se repite en cada recarga de recursos.

### Forma de la subclase
```
setupAnim(...) {
  if (sucio) partes.resetPose();
  if (hay clip) attackTime = 0;
  super.setupAnim(...);
  if (hay clip) { aplicar clip; copiar capas de ropa; sucio = true; }
}
```
- `resetPose` hace falta: vanilla no repone todo (`body.zRot`, `head.zRot`, `xRot` de las patas de la araña, posiciones del illager). Sin eso la pose pasa al siguiente mob del mismo tipo.
- `attackTime = 0`: si no, `setupAttackAnimation` gira el torso y mueve los hombros debajo del clip.
- Sacar `applyClip` de `AnimatedPlayerModel` a un ayudante común sin `Limb`. `ClipPlayback`, `ClipParser` y `ClipLibrary` sirven tal cual; las pistas de antebrazo y espinilla se ignoran.

### Capas
| Capa | ¿Sigue la pose? |
|---|---|
| Armadura (`HumanoidArmorLayer`) | Sí, `copyPropertiesTo` del modelo padre |
| Objeto en la mano | Sí, `translateToHand` del padre |
| Ojos de araña y enderman, ropa de aldeano zombi | Sí, dibujan el modelo padre |
| `DrownedOuterLayer`, `SkeletonClothingLayer` (stray, bogged) | **No**: modelo propio con su `setupAnim` |
| Creeper cargado (`EnergySwirlLayer`) | **No** en las partes; sí en la inclinación |

Arreglo de las que no: abrir por AT (`public-f`) `DrownedOuterLayer.model` y `SkeletonClothingLayer.layerModel`, y poner ahí la misma subclase. Como busca el clip por id de entidad, se posa sola.

### Por mob
- **Zombi:** agresivo ya lleva los brazos a -120° (-80° si no), y `ZombieAttackGoal` cambia esa bandera antes de pegar. Con el portero de la nota 2 y un contador retenido en 11 o más, esa bandera no se enciende nunca: los brazos quedan a -80°. (corregido al verificar) El aviso tiene que ir mucho más atrás (unos -190°, un solo brazo, cuerpo atrás) o no se distingue.
- **Vindicador:** sin `isAggressive()` cruza los brazos y no se dibuja el hacha. Mantener la bandera durante aviso, golpe y aturdido; el aturdido de la nota 2 la apaga (al cortar MOVE se llama a `stop()`), así que hay que reponerla cada tick. (corregido al verificar)
- **Piglin:** con arma ya la sostiene en alto (-1,8 rad).
- **Enderman:** vanilla limita los brazos a ±0,4, pero antes de nuestro clip: no molesta.
- **Bebés:** cabeza y cuerpo se dibujan con escalas distintas. No usar `BODY` (separa la cabeza); usar la inclinación.
- **Araña:** agacharse y levantar las patas delanteras. **Creeper:** ya avisa con `getSwelling` (escala y destello); basta con sonido e inclinación.

### Inclinación con `PoseStack`
- En `Pre`: `pushPose`, girar al rumbo del cuerpo, inclinar, deshacer el rumbo. En `Post`: `popPose`. Gira sobre los pies.
- `Pre` se puede cancelar, y entonces no hay `Post`: escuchar con prioridad `LOWEST` y anotar si se hizo el `push`.
- La sombra y el fuego se dibujan después de `Post`: quedan derechos. El nombre se inclina.

### Del servidor al cliente
- **Adjunto sincronizado** en el mob, como `FARNESS`: `MobMove(clip, startGameTime, contactTick, durationTicks, targetId)`.
- `setData` y `removeData` lo envían al momento a quienes ven la entidad. Al empezar a verla, NeoForge lo manda junto con la aparición: resuelve a quien llega a mitad del aviso.
- Cancelar (parry, aturdido, muerte) = `removeData` o poner el movimiento de aturdido.
- `PlayerAnimPayload` también podría servir (el cliente ya acepta cualquier id), pero no llega a quien empieza a ver tarde y no lleva objetivo. El evento de entidad es solo un byte. Los descarto.
- El cliente detecta el valor nuevo en `EntityTickEvent.Post` (como `FarnessWalkers`) y arranca el clip en `AnimClock.ticks() - transcurrido`. No usar el tiempo del mundo para animar: salta.
- Leer con `getExistingDataOrNull`: `getData` crea el valor y lo envía.

### Si el atacante no está a la vista
- El repo no tiene indicador de borde: solo las barras de estamina y esencia.
- Sonido: `level.playSound(null, mob, ...)` sigue a la entidad; alcance 16 bloques con volumen hasta 1. Usar sonidos mono (que un estéreo no se ubica en OpenAL: **no verificado** aquí).
- Los subtítulos de vanilla marcan `<` o `>`, pero solo si están activados.
- Añadir una capa de HUD: un arco en el borde, hacia el atacante, solo si `targetId` soy yo y está fuera de la vista. El ángulo va en `core`, con pruebas.

### Compatibilidad
- Comparar `getClass() == ZombieModel.class`, no `instanceof`: una subclase es de otro mod.
- `AddLayers.getRenderer` hace un cast sin comprobar y puede dar `null`: guardarlo como `EntityRenderer<?>` y probar `instanceof LivingEntityRenderer`.
- Al dibujar, volver a mirar si el modelo es el nuestro: otro mod pudo cambiarlo después.
- Seguir llamando a `swing()` en el tick del golpe: es lo que se ve si no hay pose. Con pose queda tapado si el clip dura al menos 6 ticks más.
- Resource packs de texturas: sin efecto. Mods de modelos por resource pack: **no verificado**.

### Falta probar en juego
Lectura del aviso a 3 y 10 bloques, armadura puesta, bebé, ahogado, varios zombis a la vez (que la pose no se contagie), volumen del sonido entre varios enemigos.


---

## 4. Grupo y movimiento de los mobs (leído en el código 1.21.1 / NeoForge 21.1.268)

Rutas relativas a `mcsrc/net/minecraft/world/entity/`. Nada se ha probado en el juego. Las velocidades son cálculos míos sobre las fórmulas leídas.

### Recomendación

- **Choca con la nota 2 (portero); no construir los dos.** Propuesta al verificar: el aviso, el golpe, la recuperación y el turno viven en el portero sin banderas de la nota 2; la espera en el anillo es un goal aparte (MOVE+LOOK) con prioridad justo por encima del ataque vanilla. Al vivir el aviso fuera de `MeleeAttackGoal`, que este se detenga no lo corta. (corregido al verificar)
- Alternativa original: un solo goal propio por mob (`TelegraphedMeleeGoal extends MeleeAttackGoal`), en lugar del vanilla y con su misma prioridad. En esa forma no se puede separar "atacar" y "rodear" en dos goals: se pisarían las banderas MOVE/LOOK.
- **Un director de turnos por jugador**: regla pura en `core` (`AttackTurns`), guardada en un attachment sin serializar del jugador, como `CombatAttachments`. Guarda ids de entidad, no `Mob`.
- **El turno es un préstamo que se renueva cada tick** y caduca solo a los 5 ticks. Es lo que impide el bloqueo.
- Si el objetivo no es un jugador, el goal llama a `super.tick()`: ritmo vanilla, sin director.

### Cómo se mueve el vanilla

- `MeleeAttackGoal` recalcula la ruta cada 4 a 10 ticks, y solo si el objetivo se movió 1 bloque o más (o 5 % de azar). Suma 5 ticks a más de 16 bloques, 10 a más de 32 y 15 si falla (`ai/goal/MeleeAttackGoal.java:108-142`).
- Pega en el mismo tick en que hay alcance, visión y espera 0; espera 20 ticks (`:150-168`).
- **`canContinueToUse` termina el goal cuando la ruta acaba** si `followingTargetEvenIfNotSeen=false` (`:69-70`); así están zombi, esqueleto, vindicador y enderman. `canUse` solo se revisa cada 20 ticks (`:35-40`). Hay que sobrescribirlo, o quieto en el anillo o avisando el goal se apaga.
- Alcance: caja propia +0,83 en horizontal y **0 en vertical** (`Mob.java:104, 1466-1488`). Zombi contra jugador: unos 1,43 bloques entre centros en línea recta. Quien está 2 bloques arriba no es alcanzable.
- Con `requiresUpdateEveryTick()=true` el goal corre todos los ticks (`Mob.java:779-792`), así que el golpe en tick fijo es posible. `canUse`/`canContinueToUse` se miran un tick sí y uno no.

### Velocidad: es cuadrática

`Mob.setSpeed` también pone `zza` (`Mob.java:557-560`), y la aceleración es `zza * speed` (`Entity.java:1402-1410`). En suelo normal: **bloques/s ≈ 43,2 × (atributo × modificador)²**. Un +25 % de modificador es +56 % real.

| Mob | s efectiva | bloques/s |
|---|---|---|
| Zombi, husk, drowned en tierra | 0,23 | 2,3 |
| Zombi ×1,25 / ×1,4 | 0,2875 / 0,322 | 3,6 / 4,5 |
| Piglin zombificado enojado | 0,28 | 3,4 |
| Esqueleto cuerpo a cuerpo, araña | 0,30 | 3,9 |
| Bebé zombi | 0,345 | 5,1 |
| Vindicador, piglin, bruto | 0,35 | 5,3 |
| Enderman enojado | 0,45 | 8,7 |
| Jugador andando / corriendo | | 4,3 / 5,6 |

- **Tope:** `atributo × modificador ≤ 0,33` (4,7 bloques/s) para comunes; nunca más de 0,36, que iguala al que corre. No acelerar bebés, vindicador, piglins ni enderman.
- Usar el **modificador de la navegación**, no un atributo: solo vale mientras se acerca y no hay que limpiarlo. Se calcula como `min(deseado, 0,33 / atributo)`.
- Si se usa atributo: `addOrUpdateTransientModifier` (`ai/attributes/AttributeInstance.java:86`). `addTransientModifier` lanza excepción si el id ya existe (`:76-80`). Los transitorios no se guardan (`:188-191`).
- Subir `FOLLOW_RANGE` al aparecer **no** amplía la detección: el rango queda fijo al crear el goal (`ai/goal/target/NearestAttackableTargetGoal.java:44`), y el número de nodos de ruta, en el constructor (`ai/navigation/PathNavigation.java:65-66`). Sí se leen en vivo el largo máximo de la ruta (`createPath`, `PathNavigation.java:150`), la caja de búsqueda de objetivos que no son jugadores, la retención del objetivo y la alerta. (corregido al verificar) Zombi: 35 bloques, 560 nodos.

### `MoveControl.strafe`: trampas

- **Mira hacia el lado equivocado.** `isWalkable` intercambia los ejes (`ai/control/MoveControl.java:74-78` contra `Entity.java:1410`): al ir hacia un lado comprueba el bloque de enfrente y al ir hacia el otro, el de detrás, a unos 0,06 bloques: casi siempre su propia celda. No protege de caer. (corregido al verificar)
- Si la comprobación falla, el mob **camina hacia adelante**, contra el jugador (`:79-80`). Falla con todo lo que no sea `WALKABLE`: losa, escalera, camino de tierra, tierra de cultivo, arena de almas, y suelo con agua o lava al lado (`WalkNodeEvaluator.java:447-500`).
- Dura un tick; hay que llamarlo cada tick. `PathNavigation.tick` corre después y lo pisa si hay ruta: antes, `getNavigation().stop()`.
- Es relativo a `yRot`: usar `mob.lookAt(target, 30, 30)`; `LookControl` solo gira la cabeza.
- Al terminar, `xxa` no se borra y el mob deriva. Llamar a `stopInPlace()` (`Mob.java:562`).
- No salta. Velocidad fija ×0,25, que equivale a caminar: zombi 2,5 bloques/s.
- El drowned nadando lo ignora (`monster/Drowned.java:397-420`).

### Cómo espera un mob

1. A más de 5,5 bloques: ruta normal al jugador.
2. Entre 3,5 y 5,5: `strafe` lateral, alejándose del vecino más cercano en ángulo (los ángulos los tiene el director; sin buscar entidades). Solo si **la celda propia y la de destino a 1 bloque** son `WALKABLE`, con comprobación propia.
3. A menos de 3,5: retrocede con la misma comprobación.
4. Si no se puede (pasillo, escalera, agua, borde): quieto, mirando. Sin ruta a puntos del anillo.
- Circulan los 6 más cercanos; el resto se para a 7-9 bloques.
- Montados, en agua o con más de 2 bloques de desnivel: sin anillo, vanilla.

### Turnos

- **`Goal.stop()` no se llama al morir ni al descargarse**: un muerto no ejecuta `serverAiStep` (`LivingEntity.java:2761-2767`) y fuera del rango de ticks tampoco. Soltar en `stop()` no basta; por eso el préstamo.
- Soltar en: fin de la recuperación, aturdido, cambio de objetivo, distancia >10, 60 ticks sin llegar, 100 ticks en total.
- Gana el más cercano entre quienes esperan; quien suelta descansa 40 ticks.
- **Separar los impactos 15 ticks.** Con dos golpes en menos de 10 ticks, el segundo no hace daño si no es mayor (`LivingEntity.java:1190-1194`). Tras un parry no hay esa protección, y el parry tarda 10 ticks en volver.
- **Granjas y jugador inalcanzable:** si el dueño del turno no llega en 60 ticks, durante 200 nadie espera: todos usan vanilla.
- El director solo hace esperar si hay más pretendientes que turnos.

### Por mob

- **Zombis:** `HurtByTargetGoal.setAlertOthers` avisa a los de su clase y subclases sin objetivo, en su rango de seguimiento y ±10 de alto, sin necesitar visión (`HurtByTargetGoal.java:76-115`). Esqueletos, arañas y enderman no avisan. No hace falta añadir nada.
- **Esqueletos:** `reassessWeaponGoal` vuelve a poner el goal vanilla en cada cambio de equipo y carga (`monster/AbstractSkeleton.java:156-226`). Access transformer que haga público y no final `meleeGoal`, y sustituir el campo. Con el portero de la nota 2 no hace falta. (corregido al verificar)
- **Araña:** `LeapAtTargetGoal` (prioridad 3) interrumpe el ataque (4) y salta sin turno. Reemplazarlo.
- **Creeper:** también usa `MeleeAttackGoal`. Excluirlo.
- **Drowned:** conservar `okTarget` (es público).
- **Enderman:** `EndermanFreezeWhenLookedAt` (1) corta el goal.
- **Con Brain** (piglin, bruto, hoglin, zoglin): ignoran los goals de ataque.
  - Mantener `ATTACK_COOLING_DOWN` impide `MeleeAttack` (`ai/behavior/MeleeAttack.java:21`); el golpe lo da código propio.
  - Para moverlos, añadir un behavior a `FIGHT` con prioridad 30 que escriba `WALK_TARGET` el último.
  - Usar `addActivityAndRemoveMemoryWhenStopped(FIGHT, 30, ..., ATTACK_TARGET)`. `addActivity` borra el requisito de la actividad (`ai/Brain.java:349-368`).
- **Warden:** dejarlo vanilla.

### Aldeanos, incursiones, dificultad

- Aldeanos y gólems: ritmo vanilla, para no cambiar conversiones ni defensas.
- Incursiones: el turno solo cuenta a quien tiene por objetivo a un jugador.
- Dificultad: el daño al jugador ya escala (fácil `min(d/2+1, d)`, difícil ×1,5; `IScalingFunction` de NeoForge). No escalar otra vez. Usarla para N: 1 en fácil, 2 en normal y difícil.

### Costo con 50 mobs

Quien espera no calcula rutas, así que cuesta menos que hoy. El reparto se hace una vez por tick y jugador. No usar `LivingChangeTargetEvent` para trabajo pesado: `TargetGoal.canContinueToUse` llama a `setTarget` cada 2 ticks (`TargetGoal.java:69`).

### Valores iniciales

Turnos 1/2/2; impactos separados 15; anillo 4,5 (3,5 a 5,5); pedir turno a 8; soltar a 10; sin llegar 60; máximo 100; descanso 40; préstamo 5; inalcanzable 200; zombi ×1,25.


---

## 5. Lápida y revancha

Todo **leído** en el código (nada compilado ni jugado). Rutas `net/...` relativas a `mcsrc`; `src/...` al repo.

### Recomendación en dos líneas
- **Lápida = datos del jugador, no un bloque.** Un attachment serializado con `copyOnDeath()` guarda la lista de lápidas. El cliente del dueño dibuja la piedra y la columna; el servidor comprueba el toque por distancia.
- **Revancha = el propio duelista queda en el mundo**, persistente, con hogar y lista de "me deben revancha" en su NBT.

### Orden real de la muerte
1. `LivingEntity.hurt` → tótem (`LivingEntity.java:1306`). Si salva, no hay `die`. No salva de daño `BYPASSES_INVULNERABILITY` (vacío, `/kill`).
2. `ServerPlayer.die:685` → `GameEvent.ENTITY_DIE` → `LivingDeathEvent` (cancelable) → `dropAllDeathLoot` si no es espectador (724).
3. `LivingEntity.dropAllDeathLoot:1462`: abre `captureDrops` → `dropEquipment` → `dropExperience` → cierra la captura → `LivingDropsEvent` (cancelable) → suelta lo que quede en la lista.
4. `Player.dropEquipment:693`: sin `keepInventory`, borra lo que tiene Desvanecimiento y luego `Inventory.dropAll`.
5. Al reaparecer, `ServerPlayer.restoreFrom:1437` y `PlayerEvent.Clone` (1485).

### Capturar sin duplicar ni perder
- **Foto de casillas** en `LivingDeathEvent`, prioridad LOWEST: `IdentityHashMap<ItemStack, casilla>` (0-35, armadura 36-39, mano izquierda 40). Es solo una foto; no vacía nada, porque otro mod podría cancelar.
- **Captura** en `LivingDropsEvent`, prioridad LOWEST. `dropAll` pasa la **misma instancia** de `ItemStack` al `ItemEntity` (`Inventory.java:518`, `Player.java:741`, `ItemEntity.java:438`). Con la foto se recupera la casilla. Lo que no esté en la foto (añadido por otros mods) va sin casilla.
- Se guarda la lápida **y después** `drops.clear()`. Lo desvanecido nunca llega, así que no resucita.
- **Cursor y cuadrícula de fabricación escapan.** Se devuelven en `Player.remove:1458`, unos 20 ticks después o al reaparecer, como objetos sueltos (`AbstractContainerMenu.java:564`, `InventoryMenu.java:126`). **`player.captureDrops(lista)` no sirve aquí**: esos menús llaman a `Player.drop(stack, false)`, que va a `CommonHooks.onPlayerTossEvent` (`CommonHooks.java:413-428`); ese método pone su propia captura, la borra y suelta el objeto en el mundo. Lo que sí sirve por lectura: dentro de `LivingDropsEvent`, activar una marca para ese jugador, llamar a `doCloseContainer()` y `inventoryMenu.removed(player)`, y en `ItemTossEvent` guardar el objeto y cancelar; luego quitar la marca. (corregido al verificar)
- `keepInventory`: no crear lápida ni tocar la experiencia.
- Si otro mod cancela `LivingDropsEvent`, no hay lápida: él se hizo cargo.

### Experiencia
- Vanilla suelta `min(100, 7 × nivel)` (`Player.java:1842`). Propuesta: guardar **toda**.
- Calcularla con nivel + `experienceProgress`. `totalExperience` no baja al encantar (`Player.java:1749-1773`).
- Leerla en `LivingDropsEvent`. `LivingExperienceDropEvent` puede no dispararse: un catalizador de sculk consume la experiencia antes (`LivingEntity.java:1483`).
- Poner a 0 los orbes en `LivingExperienceDropEvent`. Ocurre **antes** de `LivingDropsEvent`.
- Si `player.wasExperienceConsumed()` es verdadero, un catalizador de sculk ya recibió hasta 100 puntos: restarlos de la lápida, o morir junto a uno fabrica experiencia. (corregido al verificar)
- Tras guardarla, poner a 0 la del jugador muerto. Si no, activar `keepInventory` antes de reaparecer la duplica (`ServerPlayer.java:1458-1462`).

### Dónde vive
**Attachment del jugador (elegido).** Inventario y lápida van en el mismo NBT (`Entity.java:1795`) y el mismo archivo, reemplazado de una vez (`PlayerDataStorage.java:34`). Un cierre brusco no puede dejar uno sin el otro. En un jugador, `IntegratedPlayerList.java:32` guarda esa misma etiqueta.

**SavedData o bloque: descartados.** Se guardan aparte: `saveEverything` escribe jugadores y luego chunks (`MinecraftServer.java:574`), y al desconectarse solo se guarda el jugador. Un cierre brusco entre medias pierde o duplica todo.

**Bloque, además:**
- la plataforma del End borra lo que haya encima, también lo irrompible (`EndPlatformFeature.java:28`, `EndPortalBlock.java:81`);
- el agua entra si el bloque no `blocksMotion()`, salvo puertas, carteles, escaleras de mano y bloques `LiquidBlockContainer` que la rechacen (`FlowingFluid.java:407-425`) (corregido al verificar);
- necesita un hueco libre y límites de altura;
- pide defensas para pistones, dragón y Wither.

**Trampa del attachment:** si su lectura lanza un error, NeoForge lo **salta** (`AttachmentHolder.java:166`) y el siguiente guardado lo borra. Leer objeto por objeto y conservar el NBT crudo de lo que no se entienda. **Al escribir pasa lo mismo**: si el serializador lanza un error, NeoForge omite el attachment entero en ese guardado (`AttachmentHolder.serializeAttachments`), y `ItemStack.save` lanza error con un objeto vacío (`ItemStack.java:419`). Además, la copia al reaparecer escribe y vuelve a leer sin `try` (`AttachmentInternals.copyAttachments`): un error ahí rompe la reaparición. Proteger cada objeto y dar un `copyHandler` propio que pase los datos tal cual. (corregido al verificar)

**Consecuencia:** los demás no ven tu lápida, salvo que se les envíe aparte.

### Dónde aparece
- En el suelo y sin lava: donde murió.
- En lava o vacío: último suelo firme.
- En el aire o el agua: donde murió, limitado a la altura del mundo. No necesita apoyo.
- **Último suelo firme:** en `PlayerTickEvent.Post`, si `onGround()`, sin fluido ni vehículo y con `mainSupportingBlockPos` presente (`Entity.java:242`), guardar dimensión y posición. Coste mínimo. Si no hay ninguno (recién conectado), usar el punto de aparición.
- El vacío empieza a dañar 64 bloques bajo el mínimo (`Entity.java:502`).

### Recoger al tocar
- Cada tick: dueño vivo, no espectador, misma dimensión, caja cercana.
- Cada objeto vuelve a su casilla con `Inventory.setItem`. Si está ocupada, lo que había pasa a un hueco libre. Si lo puesto tiene Ligamiento, se queda, y va al hueco lo de la lápida.
- **Lo que no quepa sigue en la lápida.** No usar `placeItemBackInInventory`: con el inventario lleno tira al suelo (`Inventory.java:307`).
- La armadura se activa sola: `LivingEquipmentChangeEvent` sale al comparar equipo (`LivingEntity.java:2602`).
- Varias lápidas: es una lista; cada una con id, dimensión y posición.

### Columna de luz
- `BeaconRenderer.renderBeaconBeam(...)` con textura es `public static` y sirve sin faro. Usar textura propia.
- El faro vanilla se corta a 256 bloques y exige el chunk cargado en el cliente.
- Dibujarla en `RenderLevelStageEvent` `AFTER_PARTICLES`, igual que `WorldEffects.java:105`, con posiciones enviadas **solo al dueño**.
- El shader aplica niebla (`rendertype_beacon_beam.fsh`), que termina en la distancia de renderizado. Si está más lejos, dibujarla en la misma dirección a ~80 % de esa distancia.
- Otra dimensión: no hay columna; el mensaje debe decir cuál.
- El mismo paquete servirá al minimapa (D-060).

### Revancha
**Quién mató:** `source.getEntity()` (el dueño del proyectil, no la flecha). Si no es un duelista, `getLastHurtByMob()`, que dura 100 ticks (`LivingEntity.java:494`) y cubre empujones a lava o caída. No usar `getKillCredit()` solo: da prioridad a un jugador (`LivingEntity.java:1814`).

**Al matar:** si sigue vivo, apuntar el UUID, fijar hogar en **su** último suelo firme, soltar objetivo, volver y curarse. Con otro jugador aún peleando, curarse cuando esa pelea termine.

**Que no desaparezca** (clase propia):
- `requiresCustomPersistence()` verdadero mientras espere (`Mob.java:749`).
- `shouldDespawnInPeaceful()` falso mientras espere: la persistencia **no** protege de Pacífico (`Mob.java:747`). `Monster` devuelve verdadero (`Monster.java:55`).
- Descargar el chunk lo guarda. Pero `restrictTo` **no se guarda**: escribir el hogar en NBT y reaplicarlo al cargar.
- `restrictTo` solo cuenta al **elegir** objetivo (`TargetGoal.java:101`). `TargetGoal.canContinueToUse` no lo mira: si ya te persigue, te sigue fuera del radio. Hace falta un límite propio que suelte el objetivo y un regreso propio, con teletransporte si se atasca. (corregido al verificar)
- `canChangeDimensions` falso (`Entity.java:2785`).
- Esperando, ignorar daño que no venga de un jugador (lava, caída, gólems). Los gólems atacan a todo `Enemy` (`IronGolem.java:78`).
- El sol solo quema a quien llama `isSunBurnTick`; una clase propia no arde.
- El vacío lo hiere: `onBelowWorld` debe devolverlo al hogar.

**Fin:** muere a manos de cualquier jugador. `/kill` lo elimina: aceptable.

### Escenas de prueba
- `Playtest.java:211-218` borra entidades e inventario entre escenas, **no attachments**: añadir el vaciado de lápidas.
- `death` y `farness-death` ya matan sin `keepInventory`: crearán lápida, y reaparecen cerca, así que pueden recogerla al instante. `gear-respawn` usa `keepInventory`.

### Por decidir
- Hardcore: el muerto queda espectador (`ServerGamePacketListenerImpl.java:1677`) y no puede recoger. Propuesta: ahí, muerte normal de Minecraft.
- ¿Los amigos deben ver tu lápida?


---

## Rivales nuevos: Caballero rúnico y Arcanista renegado

Todo **leído** en el código, nada compilado ni jugado. `MC` = `mcsrc/net/minecraft`; `DF` = `src/main/java/dev/doomforge`.

### Veredicto

Se puede sin mixins y sin líneas nuevas de access transformer. Los núcleos (`combat/core`, `sorcery/core`, `mobility/core`) no dependen de un jugador. Lo atado al jugador son los adaptadores: ejecutor del golpe, defensas, attachments, red de animación y modelo.

### 1. Registro y aparición

- **Atributos:** `EntityAttributeCreationEvent.put(tipo, supplier)`. Partir de `Monster.createMonsterAttributes()` (`MC/world/entity/monster/Monster.java:127`).
- **Daño:** espada de hierro suma 3 + 2 (`Items.java:991`, `Tiers.java:14`, `SwordItem.java:42-50`). `ATTACK_DAMAGE` base 1 da el 6 del diseño.
- **Dificultad:** los tipos de daño del mod escalan si pega un no-jugador: Difícil ×1,5, Fácil mitad + 1. Fuerte 11 pasa a 16,5 e imparable 13 a 19,5, contra 20 de vida.
- **Hacen falta dos permisos para salir de día:**
  1. Predicado propio con `Monster.checkAnyLightMonsterSpawnRules` (`Monster.java:121`): solo mira Pacífica y suelo.
  2. `getWalkTargetValue` sobrescrito a `0`. Si no, `PathfinderMob.checkSpawnRules` (`PathfinderMob.java:29`) rechaza luz ≥ 13. También quita el gusto por la sombra.
- **Sol:** `Monster` no arde; `isSunBurnTick` (`Mob.java:1525`) solo lo consulta quien lo llama.
- **Luz de bloque:** `getBrightness(LightLayer.BLOCK, pos) == 0`, el límite del Overworld (`DimensionTypes.java:29`).
- **Aldea:** `ServerLevel.isVillage` (`ServerLevel.java:1463`) va por puntos de interés, no por el área. Para toda el área: `StructureManager.getAllStructuresAt` (`:157`) + `StructureTags.VILLAGE` (`:23`) + `fillStartsForStructure` (`:71`) + caja del `StructureStart`.
- **Distancia de 32:** `getEntitiesOfClass` en el predicado, al final (es lo más caro). Solo ve entidades cargadas.
- **Registro del predicado:** usar la versión larga de `RegisterSpawnPlacementsEvent.register`; un tipo nuevo con tipo de lugar o mapa de alturas nulo lanza `NullPointerException`.
- **No usar `.noSummon()`:** `NaturalSpawner.java:245` exige `canSummon()`.
- **Bioma:** el JSON `neoforge:add_spawns` de la investigación anterior sigue valiendo (no lo volví a cargar). La bruja pesa 5.
- **Desaparición:** a más de 128 bloques, o al azar a más de 32 (`Mob.java:745-766`). El duelista de la revancha necesita `setPersistenceRequired()`.
- **Botín:** `data/doomforge/loot_table/entities/<id>.json` (`EntityType.java:1076`). La espada cae con 8,5 % por defecto (`Mob.java:100`).
- **Huevo:** `DeferredSpawnEggItem` registra solo su color. La pestaña de vanilla es una lista fija (`CreativeModeTabs.java:1684`): hay que añadirlo.

### 2. Dibujarlo con nuestro cuerpo

- `PlayerModel<T extends LivingEntity>` y `HumanoidArmorModel<T extends LivingEntity>` ya son genéricos.
- Fijado a `AbstractClientPlayer`: `AnimatedPlayerModel:32`, `JointedArmorModel:8`, `TorsoLayer`, `ConvergenceHandLayer`. En `AnimatedPlayerModel`, todo lo que se lee de `player` existe en `LivingEntity`, salvo `BodyMotion.of(Player)`.
- `BodyMotion` se alimenta de `PlayerTickEvent` (`:32`): un mob recibiría siempre `STILL`. Hace falta alimentarlo por `EntityTickEvent.Post` en cliente.
- `ClipLibrary` y `PlayerAnimations` van por id de entidad; `onPayload` acepta cualquier entidad (`PlayerAnimations:122-135`).
- `AnimNetwork.show/stop` piden `ServerPlayer`, pero envían con `sendToPlayersTrackingEntity(Entity)`: bastaría cambiar la firma. Mejor usar para los duelistas el mismo adjunto sincronizado de la nota 3 (`MobMove`), que ya resuelve a quien llega tarde: un solo camino para todos los mobs. (corregido al verificar)
- **Renderer:** `HumanoidMobRenderer<T, AnimatedPlayerModel<T>>` + `HumanoidArmorLayer` con `JointedArmorModel` (el renderer no trae capa de armadura). Escala 0,9375 y `ArmPose.ITEM` a mano: solo los pone `PlayerRenderer`.
- Skin propia de 64×64.
- **Quien llega tarde no ve un bucle ya empezado.** Reenviar guardia o carga en `StartTracking`, como `ServerFarness:146`.

### 3. Reglas y golpe del mob

- **Sirven tal cual:** `ArcRule` (de `ComboTuning` solo usa `arcDegrees`), `TargetFacts`, `HitSpec`, `StrikeMath`, `AegisRule`, `RepulsionMath`, `DashMath`, `BoltMath`.
- **No conviene:** `ComboState` para mobs. Gira en torno a pulsaciones y `cancel()` deja empezar otro golpe al instante. Mejor la máquina aviso → golpe → recuperación del zombi, con `HitSpec`.
- `StrikeExecutor` no sirve para un mob: `ServerPlayer`, alcance de jugador, evento de ataque, estadísticas, hambre. Crear `MobStrike` con las mismas reglas.
- **Dirección:** `getLookAngle()` usa `yRot`; `getViewVector(1)` usa la cabeza (`Entity.java:2235`, `LivingEntity.java:3049`). Fijar el rumbo al empezar el aviso y usar ese en el golpe.
- **Tipo de daño propio para mobs.** `doomforge:strike` ignora la invulnerabilidad breve (`bypasses_cooldown`), no empuja y cuenta como ataque de jugador.
- **Imparable:** etiqueta `minecraft:bypasses_shield`. Atraviesa escudo y Égida; el dash lo esquiva porque `IFrames` no mira esa etiqueta. Nunca `bypasses_armor`: anularía también el dash. La guardia del jugador debe respetar la misma etiqueta.

### 4. Leer al jugador

- `CombatAttachments.data(player).combo`: `active()`, `hitIndex()`, `hitStart()`. Fase = `gameTime - hitStart()` contra `CombatWeapons.tuning(player).hit(hitIndex())`.
- **La preparación dura 3 ticks** (5 en el tercero, 2 con dagas). Los mobs corren antes que los jugadores (`MinecraftServer.java:1052`, `1066`): 3 decisiones como mucho.
- Las metas de IA completas corren cada 2 ticks (`Mob.java:779-794`). Decidir en `customServerAiStep()` (`:800`), que corre siempre.
- Guardia **efectiva al instante**: con retraso de animación llegaría tarde.
- Otras lecturas: `isUsingItem()`, `SorceryAttachments.charge(player).spell()` (puede quedar viejo si se cancela), `FarnessField.isUp(player)`.

### 5. Defensa del duelista

- Un solo escucha de `LivingIncomingDamageEvent`, que corre antes de la invulnerabilidad breve (`LivingEntity.java:1153` y `1190`). Hoy `AegisDefense`, `DashInvulnerability` y `ServerFarness` filtran `ServerPlayer`.
- **Cancelar ahí impide `setLastHurtByMob`** (`:1214`): un duelista que bloquea no se entera de quién le pega. Fijar el objetivo a mano.
- Bloquear proyectiles **en el daño, no en el impacto**: la esfera de Convergencia no marca como golpeado a quien cancela el impacto (`ConvergenceSphere:181-190`) y gastaría postura cada tick.

### 6. Hechizos lanzados por un mob

| Pieza | Estado |
|---|---|
| `SpellEffects.fireBolt`, `repulse`, `raiseAegis`, `aegisArc`, `aegisBlockSignal` | Ya aceptan `LivingEntity` |
| `SorceryAttachments.state`, `SorceryTicker`, `AegisDefense`, `AegisDeflection` | Solo jugador |

- Extraer una consulta "¿Égida activa y hacia dónde?" para `LivingEntity`. Usar `getExistingDataOrNull`: `getData` crearía y guardaría esencia en cada mob golpeado.
- El Arcanista lleva sus propias recargas; no necesita `SorceryState`.
- **Fuego amigo:** `canRepulse` y `ArcaneBolt.canHitEntity` alcanzan a otros monstruos, y los monstruos no son aliados entre sí (`Entity.java:2444`). Se pelearían. Filtrar `Enemy` si lanza un `Enemy`.
- **Devolver Convergencia mata:** `AegisDeflection` cambia el dueño y la esfera conserva 30-40 de daño. Contra la Égida del Arcanista: `collapse()`, sin devolverla.
- La Descarga va a 2,5 bloques/tick: de 8 a 14 bloques tarda 3-6 ticks. El aviso está en la carga, no en el vuelo. Velocidad propia cerca de 1,2.
- Repulsión empuja aunque el dash evite el daño (`SpellEffects:179-186`).
- `arcane` tiene como origen directo al lanzador: la guardia del jugador lo tomaría por cuerpo a cuerpo si no excluye `neoforge:is_magic`.

### 7. Los hechizos del jugador contra ellos

- **Lejanía no gana el duelo, lo congela.** Para todo, también lo imparable (`FarnessRules.blocks`), y ningún mob se acerca a menos de 1 bloque. Pero dentro no se ataca ni se lanza nada. Dura unos 8 s con la esencia base (95 a 12/s) y unos 11 s con la armadura de vesperita completa, que sube el máximo a 140 (`VesperiteArmorItem`, `SorceryStats:15`). (corregido al verificar) Respuesta: salir del radio de 3,5, recuperar postura y castigar al caer.
- **Convergencia sí lo trivializa:** 40 contra armadura 8 deja 37,4 de 40 de vida; al Arcanista (30, armadura 2) lo mata de un golpe. Propuesta: si la guardia la para, rompe la postura entera y pasa un tercio del daño; cargarla (20-40 ticks) invita a atacar.
- **Dash:** 8 ticks de invulnerabilidad contra un golpe de un tick. Retrasar algunos golpes fuertes para castigar el dash temprano.
- **Égida:** 20 ticks, recarga 80. Para golpes normales y fuertes; el imparable la atraviesa.

### Orden recomendado

1. Generalizar: modelo, `BodyMotion`, `AnimNetwork`, escucha de daño.
2. `Duelist extends Monster` abstracto: ritmo de golpe, aturdido, aparición.
3. Caballero: `MobStrike`, guardia, postura, parry, esquive.
4. Arcanista: `Duelist` + `SpellEffects` + consulta de Égida + filtro de fuego amigo.

### Solo se sabe jugando

- Frecuencia de día con peso 4.
- Si reaccionar en 3 ticks se siente justo.
- Si la armadura y la espada siguen bien al cuerpo del mob.


---

## 7. Probar las peleas jugando solo

Todo es **leído** (los tiempos salen del registro de la última partida). `PT` = `src/playtest/java/dev/doomforge/playtest`; lo demás, relativo a `mcsrc/net/minecraft`. No corrí nada.

### Qué sabe hacer hoy
- `runPlaytest` abre un cliente con mundo plano en `build/playtest`; `-Pscenes=` filtra por nombre. Supervivencia, Normal, sin aparición de mobs y sin avance del día (`PT/Playtest.java:147-154`).
- `Scene.at/during/shots`: pasos en ticks **fijos** del cliente. No hay "espera hasta que" (`PT/Scene.java:16-37`).
- `tap`, `press` y `release` usan las teclas reales; mantener el clic derecho = `press(keyUse)`.
- `t.server(...)` lee o cambia el servidor y espera la respuesta. `spawn(tipo, adelante, izquierda, ia)`; `ia=false` pone `setNoAi`.
- `orbit` gira solo alrededor del jugador. `check`, láminas de 4 columnas.
- Ya hay jugador falso, muerte y reaparición (`death`, `gear-respawn`).
- **Tiempo:** 309 comprobaciones, unos 8,5 min con el arranque. Una escena cuesta (último tick + 12) / 20 s. Límite total: 25 min (`:70`).

### Lo que decide el diseño de las pruebas

#### Cliente y servidor no van al mismo paso
- Son dos relojes a 20 por segundo. Una tecla real llega al servidor con 1 tick de duda, más si va atrasado (`shouldRun` deja esperar una tarea hasta 3 ticks, `server/MinecraftServer.java:853`).
- Por eso **"parry en el tick exacto" no se puede probar con teclas**: fallaría a veces.
- Sí se puede en `ServerTickEvent.Pre`, llamando al manejador de red del servidor (como ya hace `PT/NewSpellScenes.java:473` con `ServerCombat.onPress`). El reloj del mundo todavía no avanzó, igual que cuando llega un paquete entre ticks.
- Consecuencia para la regla: el mundo avanza el reloj y luego mueve a los mobs (`ServerLevel:363, 403`). Un clic marcado en `g` nunca ve un golpe con diferencia 0: la primera posible es 1. "5 ticks" = **1 a 5**; 6 es guardia. Escribirlo así en el núcleo.

#### El azar
- Cada mob crea su azar con semilla única (`world/entity/Entity.java:194`). `mob.getRandom().setSeed(n)` lo fija, sin mixin. Quita azar, no lo hace idéntico: la IA completa corre un tick sí y uno no según `tickCount + id` (`Mob:779`).
- Para no depender de eso: `setTarget(jugador)` a mano y pasos anclados al **evento** (empezó el aviso), nunca a un tick de la escena.
- `spawn` no llama a `finalizeSpawn`: nunca salen bebés, líderes ni armadura (bueno), pero **el esqueleto sale sin arco y el vindicador sin hacha**. Equiparlos a mano.

#### Lo que rompe en silencio
- **Zombi al sol:** `reset` pone mediodía y el zombi arde (`Zombie:237-254`). Por eso las escenas usan husk. Un objeto en la cabeza lo evita, pero se ve. Mejor `setDayTime(18000)` y visión nocturna.
- **`setNoAi` apaga los goals** (`LivingEntity:2765`): un zombi congelado no avisa. Para fotos: con IA, velocidad 0 y resistencia al empuje 1.
- **60 ticks invulnerable tras reaparecer** (`ServerPlayer:195, 794`). La escena que sigue a una muerte puede "pasar" sin que nada pegue.
- **Dos golpes con menos de 10 ticks** entre sí: el segundo no hace daño (`LivingEntity:1190`). Contar avisos y golpes, no vida.
- **Vida que se cura:** con saturación, hasta 1 punto cada 10 ticks (`world/food/FoodData.java:52-59`). Apagar `naturalRegeneration` en estas escenas.
- **Empujón de 0,4 en cada golpe** (`LivingEntity:1253`): el segundo golpe puede fallar por distancia. Recolocar o resistencia al empuje 1.
- **Reaparición al azar** alrededor del punto inicial (`ServerPlayer:310-324`). Usar `setRespawnPosition(..., forced=true)` o radio 0.
- **`reset` no limpia** XP, saturación, reglas, atributos, attachments nuevos (racha, lápidas, turnos) ni el suelo (solo de los pies hacia arriba).
- **Una sola captura pendiente** (`wantedShot`): si el cliente hace dos ticks en un cuadro, se pierde una foto sin aviso. Añadir `check` de cantidad.
- **Quitar Epic Fight rompe `build`**: `check` compila las escenas y `Playtest.java:5, 223` y `Scenes.java:5, 57-65, 383-391` lo usan.

### Ayudantes que faltan (unas 250 líneas)
1. `Scene.waitFor(nombre, máximo, condición)`: detiene el contador de la escena; si vence, FAIL y pasa a la siguiente.
2. `FightLog` en el servidor: escucha `LivingIncomingDamageEvent` (`LOWEST`, recibe cancelados) y `LivingDamageEvent.Post`; anota tick, atacante, daño y si se canceló. También guarda por tick la fase de cada mob.
3. `onServerTick(tarea)`: cola en `ServerTickEvent.Pre`.
4. `fighter(tipo, ...)`: IA, semilla, objetivo, equipo, y opción "clavado".
5. `orbit(entidad, ...)`: hoy la cámara solo sigue al jugador.
6. `reset` ampliado con todo lo de arriba, y revivir si quedó muerto.
7. En el mod: una entrada pública para **empezar un golpe ya** (la misma que usa la IA) y leer fase y tick de impacto. No un modo de prueba.

### Escenas
| Escena | Cómo | Tiempo |
|---|---|---|
| Aviso del zombi: frente, lado, primera persona | clavado; fotos ancladas al inicio del aviso | 3 × 4 s |
| Ventana de parry | clic a 1, 5 y 6 ticks antes, y justo después del golpe; cada intento con zombi nuevo | 4 × 2,5 s |
| Parry con tecla real | apretar a 3 ticks del impacto | 3 s |
| Guardia: costo y rotura | golpes repetidos; por la espalda no cubre | 6 s |
| Salir del alcance / ponerse detrás | caminar durante el aviso; 0 daño | 2 × 3 s |
| Aturdido | pierde el golpe, quieto 20 ticks | 3 s |
| Seis zombis | máximo de avisos a la vez ≤ N en 300 ticks, y al menos 3 atacantes distintos | 16 s |
| Resto de mobs | un aviso y una lámina por tipo | 14 × 3 s |
| Duelista: guardia y postura | ataques guionados | 10 s |
| Revancha | morir, 60 ticks, volver: mismo UUID, vida llena, en su sitio; dos veces | 20 s |
| Lápida | 41 ranuras distintas y XP; comparar con `ItemStack.matches`; tierra, lava, vacío | 4 × 5 s |

Suma: unos 2,5 min más.

### El bot
**Dos niveles.**
1. **Simulación pura (JUnit).** Si aviso, guardia, parry, postura, estamina y elección de golpes viven en `core`, un duelo son dos máquinas de estados y una distancia. Miles de duelos con semillas en segundos. Aquí se **demuestra el equilibrio**: el que lee gana ≥ 90 %, el que aporrea ≤ 5 %. Exige que el azar del duelista entre como parámetro.
2. **En el juego:** pocos duelos con teclas reales, para probar que está bien conectado.
   - Lee solo lo que ve el cliente (el movimiento sincronizado), nunca el servidor.
   - Reacciona con 5 a 7 ticks de retraso; si no, gana de una forma imposible para una persona.
   - Solo combo, guardia, parry y dash en suelo.
   - Lector: gana 2 de 3. Aporreador: pierde 3 de 3. Máximo 90 s cada uno.
   - No se puede acelerar: el cliente no pasa de 20 ticks por segundo (`client/Minecraft.java:2942`) y el jugador falso es invulnerable y no hace tick (`FakePlayer:110, 123`).
   - Hasta 9 min: solo si se piden con `-Pscenes=duel` (falta una marca "solo a pedido": hoy sin filtro corre todo). En la partida normal, un solo duelo lector.

### Trampas de método
- No reintentar una escena que falla a veces: anclarla mejor.
- No comprobar desde el hilo del servidor (`report` no es seguro entre hilos): anotar allí, comprobar en el cliente.
- Un PASS no dice si el aviso **se entiende**: mirar láminas, y el gusto lo juzga el dueño.


---

## Choques resueltos

- **Un portero, no un goal de reemplazo.** La nota 2 y la 4 proponían arquitecturas distintas. Queda el portero de la nota 2, que lleva aviso, golpe, recuperación, aturdido y turno. La espera en el anillo es un goal aparte (MOVE y LOOK) con prioridad justo por encima del ataque de vanilla.
- **Velocidad:** con el portero, el goal de vanilla sigue usando su propio modificador privado. La velocidad extra va como modificador transitorio del atributo con un id fijo, con el tope de la nota 4, y se quita al avisar y al estar aturdido.
- **Movimiento durante el aviso:** apagar MOVE, LOOK y JUMP es válido porque el aviso vive en el portero, que gira al mob él mismo y repone `setAggressive(true)`.
- **Aturdido desde dentro del golpe:** parry → `doHurtTarget` → `hurt` → escucha → aturdido ocurre dentro del tick de los goals del atacante. El aturdido no puede añadir ni quitar goals ahí, y el portero comprueba si quedó aturdido antes de escribir "recuperación". Que `doHurtTarget` devuelva `false` no significa parry.
- **Un solo escucha de daño** para cualquier `LivingEntity`, desde la Parte 1. El registro de la partida de prueba va después, con `receiveCanceled=true`.
- **Animación de mobs:** adjunto sincronizado `MobMove` para todos, también los rivales. `AnimNetwork` queda para jugadores.
- **Imbloqueable:** el tipo de daño lleva `minecraft:bypasses_shield`; `doomforge:unblockable` es para lo que deba pasar la guardia pero no el escudo de vanilla. Nunca `bypasses_armor`: anularía el dash.
- **Empuje:** un golpe del combo mueve a un zombi medio bloque o más y su alcance es de 1,43 bloques entre centros, así que sin aguante aporrear anula casi todos los avisos (cálculo, no jugado). `KNOCKBACK_RESISTANCE` +1 transitorio lo evita: `StrikeExecutor.push` pasa por `LivingEntity.knockback`.
- **Epic Fight quita los `MeleeAttackGoal`** de los mobs que parchea (visto con javap): el zombi que avisa solo puede llegar después de quitar Epic Fight.
