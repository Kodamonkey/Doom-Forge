# Base técnica del combate propio (sin Epic Fight)

Fecha: 2026-12-21. Origen: cuatro investigaciones, cada una revisada por un verificador adversario, sobre `neoforge-21.1.268-sources.jar` y, solo como inspiración, el jar de Epic Fight 21.17.3.1 (javap). Contexto: D-045.

Etiquetas: **leído** = visto en las fuentes de NeoForge/Minecraft o con javap. **inferido** = razonamiento no comprobado. Nada de esto está **comprobado** todavía en el juego. Los números de línea son de las fuentes de NeoForge 21.1.268.

## 1. Animar el modelo de Steve

### Por qué no basta con eventos
- `LivingEntityRenderer.render` (L52) publica `RenderLivingEvent.Pre` (L53), y luego llama a `setupAnim` (L119) y a `renderToBuffer` (L128). Entre `setupAnim` y `renderToBuffer` no hay ningún evento. **leído**
- `HumanoidModel.setupAnim` escribe valores absolutos, así que lo que se ponga en `Pre` se pisa. **leído**

### Opciones sin mixin
- **`IArmPoseTransformer`** (`HumanoidModel.ArmPose` es extensible, L471/L493/L503): recibe el modelo entero, pero después se pisan el torso agachado, las alturas y el balanceo. Sirve para un brazo, no para el cuerpo. **leído**
- **Cambiar el modelo del renderizador (recomendado).**
  - `LivingEntityRenderer.model` es `protected` y no `final` (L34). **leído**
  - En `EntityRenderersEvent.AddLayers` (bus del mod) se obtienen los dos renderizadores del jugador (`getSkin(PlayerSkin.Model)`) y el contexto (`getContext()`). **leído**
  - Ahí se pone una subclase propia de `PlayerModel` que sobrescribe `setupAnim`. **leído**
  - Hace falta una línea en `META-INF/accesstransformer.cfg`: `public net.minecraft.client.renderer.entity.LivingEntityRenderer model`. El archivo ya existe (D-035). **leído**
  - Las capas (armadura, objetos en la mano, capas de otros mods) leen el modelo cada cuadro con `getParentModel()`, así que siguen la pose nueva. **leído**
- Cuidados del modelo propio:
  - El modelo es uno solo por tipo de piel y se comparte entre todos los jugadores dibujados.
  - Vanilla nunca reinicia algunos campos (`head.x/z/zRot`, `body.x/z/zRot`, `leg.x`, escalas). Hay que llamar a `resetPose()` antes de aplicar la pose propia, o lo de un jugador se filtra al siguiente. **leído**
  - `PlayerRenderer.renderHand` (L204-218) también llama a `setupAnim` con todo en cero. El modelo propio debe reconocer esa llamada y no animar. **leído**
  - Después de la pose propia hay que volver a copiar mangas, pantalón, chaqueta y sombrero. **leído**
  - La capa de la capa (`CapeLayer`) no sigue el giro del torso. **leído**

### Con mixin (alternativa)
- Un `@Inject` al final de `PlayerModel.setupAnim` da el mismo control. Es lo que hacen otros mods de animación (**inferido**). La regla 7 exige que el plan lo pida.

### Primera persona
- Cancelar `RenderHandEvent` (cancelable, una vez por mano, `ItemInHandRenderer` L340/L347) y dibujar el brazo y el arma nosotros. **leído**
  - El objeto se dibuja con el público `ItemInHandRenderer.renderItem` (L125). **leído**
  - El brazo conviene hornearlo aparte (`ctx.bakeLayer(ModelLayers.PLAYER)`), para no tocar el modelo compartido. **inferido**
- `RenderArmEvent` existe para el brazo con la mano vacía. **leído**

### Datos de animación
- El sistema de animación de Minecraft (`KeyframeAnimations`, `AnimationDefinition`) exige un `HierarchicalModel`, y `HumanoidModel` no lo es. Sus canales además son aditivos (ver el punto de `resetPose`). **leído**
- Propuesta: un muestreador de fotogramas clave propio en un paquete `core`, con pruebas, y un aplicador delgado en cliente. **inferido**

### Que los demás vean las animaciones
- Se usa un paquete propio con id de entidad, animación e instante de inicio, enviado con `PacketDistributor.sendToPlayersTrackingEntity` (L89). Ese envío excluye al propio jugador, que la predice localmente. **leído**
- Los estados largos (guardia, aturdido) van en *attachments* sincronizados (`AttachmentType.Builder.sync`, L261). Los que empiezan a ver al jugador después reciben el valor actual. **leído**

### Cuerpo hacia la mira
- El cuerpo sigue la dirección en que camina, y solo mira hacia `yRot` mientras `attackAnim > 0` (`LivingEntity` L2514-2517). **leído**
- Para que mire siempre a la mira hay que fijar `yBodyRot`/`yBodyRotO` en cada tick y en cada cliente, por ejemplo en `PlayerTickEvent.Post`. **inferido**

## 2. Cámara detrás del hombro

- Funciona sin mixin con una línea más del *access transformer*: `public net.minecraft.client.Camera move(FFF)V`. **leído**
- Mecanismo:
  - `Camera.setup` (L47) publica `CalculateDetachedCameraDistanceEvent` (bus de NeoForge, no cancelable, `setDistance`) y después revisa la colisión hacia atrás desde la posición actual (L68). **leído**
  - Así, un corrimiento lateral hecho dentro del evento queda cubierto por la colisión de vanilla. **leído**
  - El corrimiento lateral propio se recorta con un `level.clip`. **inferido**
- En `move`, la x positiva corre la cámara hacia el hombro derecho. La y sigue el "arriba" de la cámara, que se inclina con la mirada: para una altura fija respecto del mundo hay que descomponerla con `getLookVector`/`getUpVector`/`getLeftVector`. **leído**
- Puntería:
  - Vanilla elige el bloque o la entidad apuntada desde los ojos del jugador, no desde la cámara (`GameRenderer.pick`, L813). **leído**
  - Con la cámara corrida, para que la mira acierte hay que calcular nuestro propio rayo y escribir `Minecraft.hitResult` (L355). **leído**
  - En tercera persona vanilla no dibuja la mira (`Gui` L436), así que va una capa propia (`RegisterGuiLayersEvent`). **leído**
  - Picar con herramientas en vista de hombro apunta al bloque equivocado (`continueAttack` L1638). Salidas: quitar el corrimiento con herramienta en la mano, o un mixin de una línea. **leído**
- Zoom suave al guardar: `ComputeFovModifierEvent`. **leído**
- **Mientras Epic Fight siga instalado**, su modo de cámara TPS cancela `Camera.setup` con un mixin y nuestro evento no llega. Se apaga cancelando su `EpicFightClientEventHooks.Camera.ACTIVATE_TPS_CAMERA`. **leído (javap)**

## 3. Clics, golpes, guardia y parry

### Tomar los clics sin mixin
- En `ClientTickEvent.Pre`, si hay un arma en la mano principal:
  - se vacían `keyAttack.consumeClick()` y `keyUse.consumeClick()`;
  - se leen las pulsaciones mantenidas con `isDown()`.
  **leído**
- Además se cancela `InputEvent.InteractionKeyMappingTriggered` con `setSwingHand(false)`. **leído**
  - Así no hay ataque vanilla ni picado de bloques.
  - Tampoco hay balanceo vanilla ni paquete de balanceo a los demás.
  - La barra de recarga no se reinicia.
- Si se registra con prioridad HIGH, el escucha de Epic Fight (prioridad NORMAL, no recibe eventos cancelados) nunca corre. **leído (javap)**
- La guardia no puede ser un "uso de objeto" vanilla: mientras `isUsingItem()`, Minecraft se traga los clics de ataque (L2016-2026). Debe ser un estado propio. **leído**
- Quedan sin cubrir:
  - entidades que no son seres vivos (botes, marcos, cristales del End);
  - espectadores;
  - montado o nadando;
  - el clic derecho sobre puertas, cofres y aldeanos.
  Hay que decidir cada caso. **leído**

### Golpe en el servidor
- Se recomienda una función de golpe propia en lugar de `player.attack`. **leído**
  - `player.attack` escala el daño por la barra de recarga y la reinicia.
- La función propia arma el golpe con piezas públicas de vanilla:
  - `EnchantmentHelper.modifyDamage` (199) y `modifyKnockback` (223);
  - `doPostAttackEffects` (231);
  - `ItemStack.hurtEnemy` + `postHurtEnemy`, que gastan durabilidad y cuentan la estadística;
  - `ServerPlayer.crit`/`magicCrit` para las partículas.
  **leído**
- La invulnerabilidad tras un golpe (`invulnerableTime`, 10 ticks) se come los golpes rápidos. Un tipo de daño propio con la etiqueta `minecraft:bypasses_cooldown` la salta (`LivingEntity.hurt` L1190-1199). **leído**
- El retroceso propio con `no_knockback` evita el empujón vanilla de 0,4. **leído**
- Se conservan el JcJ, los equipos, la experiencia y el botín por muerte a manos del jugador (`hurt` L1215-1217, `ServerPlayer.hurt` 798-817). **leído**
- Alcance: `ENTITY_INTERACTION_RANGE` vale 3,0 por defecto. Se valida con `canInteractWithEntity`. **leído**

### Guardia y parry
- Un solo escucha de `LivingIncomingDamageEvent` (solo servidor, cancelable) decide en este orden: dash > Égida > parry > guardia. **inferido**
- Dirección frontal: la misma cuenta que `isDamageSourceBlocked` (L1362-1380). **leído**
- Ventana del parry:
  - Se mide en ticks del servidor.
  - En Epic Fight son 8 ticks, y la ventana solo se reabre tras el doble de tiempo. Es una buena referencia contra el "spam". **leído (javap)**
- Aturdir a un mob con un `MobEffect` propio:
  - debe sobrescribir `shouldApplyEffectTickThisTick`;
  - velocidad a 0;
  - apaga las banderas de control cada tick;
  - cancela el daño que haga el aturdido.
  **leído**
- Los efectos de un mob no llegan a los demás clientes, así que la pose de aturdido necesita su propia sincronización. **leído**
- Los mobs vanilla no avisan su golpe (`Mob.doHurtTarget`). Contra ellos el parry solo reacciona al daño. **leído**

## 4. Convivir con Epic Fight y sacarlo

- Usos actuales de Epic Fight:
  - `EpicFightBridge`: 11 métodos, usados por la estamina, el HUD, el dash, la Égida, `DebugCommand` y `ServerMobility`;
  - `EpicFightClientBridge.forwardYaw`;
  - el spike (`SorceryAnimations`, `CastGestures`);
  - `build.gradle`, `gradle.properties` y la línea de dependencia obligatoria en el `neoforge.mods.toml`.
  **leído**
- Hay que borrar más adelante el código del "modo batalla": `ServerConfig`, `MobilityTuning`, `AirControl`, `MobilityRules`, `Flag` y `ClientConfig`. **leído**
- Mantener a los jugadores en "modo minería" de Epic Fight sin mixin, con sus propios ganchos:
  - cancelar `TOGGLE_MODE` hacia batalla (en código común) y `TICK_EPICFIGHT_MODE`;
  - `VALIDATE_PLAYER_MODEL_TO_RENDER` → `setShouldRender(false)`;
  - cancelar `ACTIVATE_TPS_CAMERA`.
  **leído (javap)**
  - Al dejar de cancelar, Epic Fight devuelve al jugador al modo batalla solo.
- Epic Fight **no** impide picar con armas por defecto: su lista `combat_preferred_items` está vacía. La regla "no se pica con armas" es nuestra. **leído (javap)**
- En modo minería, Epic Fight sigue regenerando su estamina y sigue frenando al jugador si un mob lo aturde. **leído (javap)**
- Para hacerlo opcional:
  - dependencia `optional` en el toml;
  - `compileOnly` más `localRuntime`;
  - un único punto de entrada detrás de `ModList.get().isLoaded("epicfight")`.
  **inferido**
  - Una clase registrada en el bus que nombre clases de Epic Fight en sus firmas falla al cargar si Epic Fight no está. **inferido**
- Al quitar Epic Fight, los mobs vanilla vuelven a pelear como en Minecraft normal: pierden las animaciones que les daba Epic Fight. **inferido**
- D-014 queda en conflicto con "el dash corta el ataque" y hay que marcarla reemplazada. **leído**
