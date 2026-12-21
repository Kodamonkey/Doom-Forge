# Investigación: animaciones de hechizos y moverse mientras atacas

2026-12-21. Dos investigaciones con un verificador adversarial cada una, sobre el jar de Epic Fight 21.17.3.1 (javap y recursos del jar) y las fuentes de NeoForge 21.1.268. Nada se compiló ni se vio correr. Certeza: **coincide con el jar (javap)** salvo donde dice **inferido** o **fuentes de NeoForge**.

## 1. Moverse mientras atacas

### La regla `stiffComboAttacks` de Epic Fight

- `EpicFightGameRules.STIFF_COMBO_ATTACKS`, regla de juego vanilla `stiffComboAttacks` (categoría PLAYER, sincronizada). Vale `true` por defecto, tomado de la clave de configuración común `default_gamerule.stiffComboAttacks`.
- Con la regla en `false`, `ComboAttackAnimation.getStatesMap` pone `MOVEMENT_LOCKED=false` y `UPDATE_LIVING_MOTION=true`, y `ComboAttacks.executeOnServer` manda el ataque como `PLAY_CLIENT` en `COMPOSITE_LAYER` con prioridad `HIGHEST`. Con eso, el torso y los brazos atacan con la máscara `COMBO_ATTACK_MASK` (cuerpo de arriba más `Root`) y las piernas siguen caminando, porque `MainFrameAnimation.tick` solo frena las piernas con el movimiento bloqueado.
- **Cubre solo los combos básicos** (`ComboAttackAnimation`): espada, espada doble, espada larga, tachi, uchigatana, mandoble, daga, puños, hacha, lanza, tridente y herramientas. **No cubre** el ataque en carrera (`DashAttackAnimation`), el ataque aéreo (`AirSlashAnimation`) ni las habilidades de arma (inferido: son `AttackAnimation` comunes). Esos siguen bloqueando.
- **Se pierde el pasito hacia adelante de cada golpe:** `ComboAttackAnimation.shouldPlayerMove` devuelve el valor de la regla, así que no hay movimiento propio de la animación.
- **El bloqueo es solo del cliente:** `ControlEngine.inputTick` pone en cero la entrada si `movementLocked()`. El servidor no corrige la posición del jugador (`handleSyncAnimationPosition` solo la reenvía).
- **El giro:** `TURNING_LOCKED` va de `contact` a `end` en los combos, pero ninguna clase de Epic Fight llama a `canPlayerRotate`. El cuerpo mira hacia donde apuntas y la cámara gira igual (inferido).

### Trampas

- **`setRuleValue(level, v)` no avisa a los clientes:** llama a `BooleanValue.set(v, null)` y vanilla solo dispara el aviso con un servidor no nulo. Usar `server.getGameRules().getRule(STIFF_COMBO_ATTACKS.getRuleKey()).set(false, server)`, que manda `SPChangeGamerule` a todos. `/gamerule` sí avisa.
- **Al cambiar de dimensión, el cliente vuelve a `true`:** `ClientPacketListener.handleRespawn` crea un `ClientLevel` nuevo con `new GameRules()` (fuentes de NeoForge), y Epic Fight solo reenvía la regla al entrar al mundo (`NeoForgeWorldEvent.onDatapackSync`) o con `/gamerule`. Arreglo: reenviar `STIFF_COMBO_ATTACKS.getSyncPacket(jugador)` con `EpicFightNetworkManager.sendToPlayer` en `PlayerChangedDimensionEvent` y `PlayerRespawnEvent`. Falta confirmar que el paquete llega después del cambio de nivel.
- **Correr convierte el golpe en ataque en carrera:** con la regla en `false` nadie corta el sprint durante el combo. Si `isSprinting()` y llevas 8 ticks o más corriendo, `ComboAttacks.executeOnServer` elige el ataque en carrera, que sí bloquea. Hay que verlo en el juego.
- **Saltar en medio del combo ahora se puede:** un clic subiendo (`deltaY > -0.05`) elige el ataque aéreo, que bloquea.

### Efecto en DoomForge

Con la regla en `false`, `EpicFightBridge.isMovementLocked` queda en `false` durante los combos. Eso:

- deja que `GroundMotion` y `AirControl` muevan al jugador mientras ataca (es lo buscado);
- permite el dash y el doble salto en medio del combo;
- hace que `ClientMobility` ya no corte el dash cuando empieza un ataque;
- deja activa la invulnerabilidad del dash (`IFrames.blocks`);
- permite lanzar hechizos en medio del golpe (`SorceryFacts`).

Para saber "está atacando" sin depender del bloqueo: `EntityState.inaction()` es verdadero de principio a fin de la animación; `attacking()` solo entre `preDelay` y `contact`.

## 2. Animaciones de los hechizos

### Quién dibuja al jugador

- **Modo batalla:** el modelo con esqueleto de Epic Fight. `RenderEngine.epicfight$renderLivingPre` cancela el dibujo vanilla cuando `overrideRender()` es verdadero.
- **Modo normal:** el modelo vanilla. `AbstractClientPlayerPatch.overrideRender()` publica `ValidatePlayerModelEvent(patch, !enableOriginalModel || isEpicFightMode())` en `EpicFightClientEventHooks$Render.VALIDATE_PLAYER_MODEL_TO_RENDER`, y la opción de cliente `ingame.enable_player_vanilla_model` vale `true` por defecto. Un oyente puede llamar a `setShouldRender(true)` para dibujar el modelo de Epic Fight mientras ese jugador lanza un hechizo (el cambio de modelo puede notarse: falta verlo). Estas clases están en `yesman.epicfight.api.client.*`: solo desde un paquete `client`.
- **Primera persona, modo batalla:** `RenderEngine.epicfight$renderHand` dibuja con `FirstPersonRenderer` y cancela la mano vanilla si la opción `ingame.first_person_model` está activa y ningún objeto en la mano tiene `forceVanillaFirstPerson()`. Sin archivo `pov/`, muestra brazos y mangas con la pose completa, incluidas las capas compuestas (inferido).
- **Primera persona, modo normal:** siempre la mano vanilla. Se puede cancelar `RenderHandEvent` (cancelable) y dibujar un brazo propio; `PlayerRenderer.renderRightHand/renderLeftHand` son públicos.

### Reproducir una animación sin frenar al jugador

- **No reproducir el gesto en el servidor:** `ServerAnimator` tiene un solo reproductor y `playAnimation` termina la animación actual. `playAnimationSynchronized` cortaría un ataque.
- **Capas:** un `StaticAnimation` (no `ActionAnimation`) en `COMPOSITE_LAYER` no añade estados: no bloquea movimiento, giro ni salto. Un `ActionAnimation` sí (`MOVEMENT_LOCKED`, `TURNING_LOCKED`, `INACTION`, entre otros).
- **Máscaras:** la máscara es una lista blanca de las articulaciones que mueve la capa (`JointMaskEntry.isMasked = !contains`). Sin máscara, una capa compuesta mueve todo el cuerpo, piernas incluidas. Máscaras de Epic Fight en `assets/epicfight/animmodels/joint_mask/biped/`: `arms`, `right_arms`, `left_arms`, `upper_joints`, `root_upper_joints`, `none` (que lista todas).
- **Prioridades:** `LOWEST` (caminar), `MIDDLE` (beber, escudo, arco, jabalina), `HIGH` (guardia de espada), `HIGHEST` (ataques y acciones). Un ataque o una acción apaga las capas compuestas de prioridad igual o menor: un ataque borra el gesto. El paso de esquive es `LOW`: un gesto `HIGH` sobrevive. Ojo: una pose de guardia `HIGH` (`SWORD_GUARD`) puede apagar un gesto `HIGH`.
- **Enviarlo a los demás:**
  - `LocalPlayerPatch.playAnimationInClientSide` lo reproduce al instante en el cliente y el servidor lo reenvía a los demás sin validar ni tocar su animador.
  - La otra vía es validada: `ServerSorcery` manda `SPAnimatorControl(PLAY_CLIENT, anim, patch, t, Layer, Priority)` con `sendToAllPlayerTrackingThisEntity` (sin el que lanza), y el que lanza lo reproduce en su cliente al instante.
  - `CPAnimatorControl` no lleva capa ni prioridad.
- **`stopPlaying`** busca la capa según las propiedades de la propia animación: una animación puesta en otra capa con `PLAY_CLIENT` no se encuentra. Mejor que la animación lleve su capa en su archivo `data/`.

### Animaciones propias (sin copiar recursos de Epic Fight)

- **Registro:** `AnimationManager$AnimationRegistryEvent` (bus del mod), `newBuilder(namespace, builder -> builder.nextAccessor(ruta, acc -> new StaticAnimation(...)))`. Hay que registrarlas en código común, igual en cliente y servidor: `AnimationManager.validateClientAnimationRegistry` desconecta al jugador si los registros no coinciden.
- **Formato del clip** (`assets/doomforge/animmodels/animations/<ruta>.json`): `{"format":"attributes","animation":[{"name":"Arm_R","time":[...],"transform":[{"loc":[x,y,z],"rot":[w,x,y,z],"sca":[x,y,z]}, ...]}]}`. Cada fotograma es un cambio local respecto de la pose de reposo; la identidad es `loc [0,0,0]`, `rot [1,0,0,0]`, `sca [1,1,1]`. El formato de matrices necesita los datos de reposo de Epic Fight: evitarlo.
- **Articulaciones del bípedo** (20): `Root` → `Thigh_X` → (`Leg_X`, `Knee_X`); `Root` → `Torso` → `Chest` → (`Head`, `Shoulder_X` → `Arm_X` → (`Hand_X` → `Tool_X`, `Elbow_X`)), con `X` = `R` o `L`.
- **Archivo `data/<nombre>.json`** junto al clip: claves `layer`, `priority`, `masks` [{`livingmotion`, `type`}]. Un `type` sin `:` toma el prefijo `epicfight:`. Se lee solo en el cliente físico, al recargar recursos, y pisa lo puesto en código. Ejemplo de Epic Fight: `crossbow_reload` = `COMPOSITE_LAYER`, `MIDDLE`, máscara `arms`.
- **Archivo `pov/<nombre>.json`** para primera persona: claves `animation`, `visibilities`, `root`, `camera`, `limited_view_degrees`, `sync_frame`.
- **Riesgo:** los ejes y signos de rotación de cada hueso no están comprobados. Escribir fotogramas a mano sin Blender puede verse rígido; hay que probarlo en el juego.

### Clips de Epic Fight que se podrían referenciar (no copiar)

- `EVOKER_CAST_SPELL` (ruta `illager/spellcast`, 0,5 s, los dos brazos arriba; sin archivo `data/`).
- `BIPED_JAVELIN_THROW`/`AIM`.
- `SWORD_GUARD`.
- `BIPED_EQUIP_ITEM` (brazo derecho).

Un envoltorio que apunta a la ruta de Epic Fight hereda su archivo `data/`.

### Alternativa vanilla (solo modo normal)

- En `RenderPlayerEvent.Pre`, poner `getRenderer().getModel().rightArmPose`/`leftArmPose` (campos públicos). `setupAnim` los aplica después (fuentes de NeoForge). Poses útiles: `THROW_SPEAR`, `BOW_AND_ARROW`, `BLOCK`.
- Pose propia: `HumanoidModel.ArmPose` es extensible (`IArmPoseTransformer`, registro `enumExtensions` en `neoforge.mods.toml`).
- No usar `startUsingItem`: frena al jugador al 20 %.
- En modo batalla, las poses vanilla no se ven.
