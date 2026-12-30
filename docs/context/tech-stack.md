# Tecnología y versiones

Última actualización: 2026-12-25.

**Nivel de certeza:** salvo donde se indica, todo lo de este archivo se **leyó** en fuentes primarias el 2026-12-19 (archivos de la plantilla oficial, metadatos de Maven, API de Modrinth, código fuente de NeoForge). Lo compilado o visto correr está en "Comprobado en el workspace". Cuando algo se compruebe, anótalo en "Comprobado en el workspace". Este archivo manda sobre los valores repetidos en el diseño y en los planes.

## Instalado en la máquina de desarrollo

| Herramienta | Versión | Nota |
|---|---|---|
| JDK Temurin 21 | 21.0.13 | El que usa el proyecto |
| JDK Temurin 25 | 25.0.5 | Es el `java` por defecto y `JAVA_HOME`. Se espera que Gradle corra con él y use el 21 para compilar (sin comprobar). Si falla, correr Gradle con `JAVA_HOME` apuntando al JDK 21 |
| IntelliJ IDEA | 2026.3.2 | Con el plugin Minecraft Development |
| Blockbench | 5.2.4 | Para modelos, más adelante |
| Git | 2.56.1 | |

## Versiones fijadas del proyecto

| Pieza | Valor | Fuente |
|---|---|---|
| Minecraft | `1.21.1` | |
| NeoForge (desarrollo) | `21.1.268` | Última de la línea 21.1.x en el Maven de NeoForged |
| NeoForge (mínimo para jugadores) | `[21.1.219,)` | Lo pedía Epic Fight, que ya no se usa (D-063). Se deja igual: es lo que se declaró siempre. No se probó con una versión anterior a la 21.1.268 |
| Plugin ModDevGradle | `net.neoforged.moddev` `2.0.150` | El de la plantilla. Existe la 2.0.151 |
| Gradle wrapper | `9.2.1` | El de la plantilla |
| Java | `21` | |
| Parchment | Minecraft `1.21.1`, mapeos `2024.11.17` | Última versión para 1.21.1 |
| JUnit | BOM `5.10.2` | Elección conservadora. Comprobado (`./gradlew test`) |
| Gson, solo en pruebas | `2.10.1` | La que trae Minecraft 1.21.1. Lee las animaciones del mod en `SwordClipsTest` (2026-12-24) |

No subas ninguna de estas versiones sin registrar la decisión en `decisions.md`.

## Plantilla del proyecto

Repositorio oficial: `https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle`

Lo que hay que saber de la plantilla:

- Los metadatos del mod están en `src/main/templates/META-INF/neoforge.mods.toml` y se rellenan desde `gradle.properties` con la tarea `generateModMetadata`.
- **Cada `${...}` nuevo en el toml debe añadirse al mapa `replaceProperties`** de esa tarea, o la compilación falla.
- La plantilla usa `versionRange="[${neo_version},)"` para NeoForge. Eso obligaría a los jugadores a tener la 21.1.268. Por eso usamos una propiedad aparte, `neo_version_range`.
- Las tareas de ejecución se llaman `runClient`, `runServer`, `runGameTestServer` y `runData`.
- `runGameTestServer` falla si no hay ninguna prueba de juego registrada. No la uses todavía.
- El directorio de ejecución es `run/`.

## Mixins (si algún día hacen falta)

NeoForge 21.1.268 ya incluye Mixin 0.8.7 y MixinExtras 0.5.5. No hace falta procesador de anotaciones ni archivo de mapeo de referencias.

Archivo `src/main/resources/doomforge.mixins.json`, según el generador oficial:

```json
{
  "required": true,
  "package": "dev.doomforge.mixin",
  "compatibilityLevel": "JAVA_21",
  "mixins": [],
  "client": [],
  "injectors": { "defaultRequire": 1 },
  "overwrites": { "requireAnnotations": true }
}
```

Y en el toml: `[[mixins]] config="${mod_id}.mixins.json"`.

Sin procesador no hay validación al compilar: un mixin mal apuntado falla al abrir el juego.

## APIs de NeoForge 1.21.1 que usa el diseño

Todas vistas en el código de la rama 1.21.1 de NeoForge.

| Para | API |
|---|---|
| Teclas | `RegisterKeyMappingsEvent#register(KeyMapping)` en el bus del mod; consultar con `KeyMapping#consumeClick` |
| Entrada de movimiento | `MovementInputUpdateEvent#getInput()` |
| Tick de jugador | `PlayerTickEvent.Pre` / `.Post` |
| Red | `RegisterPayloadHandlersEvent`, `PayloadRegistrar#playToServer` / `#playToClient`, `CustomPacketPayload`, `StreamCodec` |
| Datos adjuntos | `AttachmentType.builder(...)`, registro `NeoForgeRegistries.ATTACHMENT_TYPES` |
| Sincronización de datos adjuntos | `AttachmentType.Builder#sync`. Existe desde 21.1.197. La página de documentación de 1.21.1 está desactualizada en esto |
| Configuración | `ModConfigSpec`. Tipo `SERVER` se sincroniza a los clientes |
| HUD | `RegisterGuiLayersEvent#registerAbove(...)`; `LayeredDraw.Layer#render(GuiGraphics, DeltaTracker)` |
| Caída | `LivingFallEvent` (cancelable, `setDistance`, `setDamageMultiplier`) |
| Niebla | `ViewportEvent.RenderFog` (**hay que cancelarlo para que los valores se apliquen**) y `ViewportEvent.ComputeFogColor` |
| Daño entrante | `LivingIncomingDamageEvent` (cancelable, `getSource()`, `getEntity()`). Solo servidor. El mod lo escucha en un solo lugar, `DefenseListener` |
| Enviar mensajes | `PacketDistributor.sendToServer(payload)` (solo cliente) y `PacketDistributor.sendToPlayer(ServerPlayer, payload)`. Los manejadores corren en el hilo principal por defecto |
| Manejador de red | `IPayloadHandler<T>`: `handle(T payload, IPayloadContext context)` |
| Comandos | `RegisterCommandsEvent` va en `NeoForge.EVENT_BUS`, no en el bus del mod |
| Configuración, archivo | `ModContainer#registerConfig(Type, spec)` en el constructor. Un `SERVER` se crea en `run/config/<modid>-server.toml`; `run/saves/<mundo>/serverconfig/` solo sirve para anularlo por mundo. Antes de cargar, `ConfigValue#get()` lanza excepción: usar `SPEC.isLoaded()` |
| Teclas compartidas | `KeyMapping.click` activa **todos** los mapeos de la tecla |
| Capas de HUD de mods | No se ocultan solas con F1: la capa debe revisar `options.hideGui` |
| `@EventBusSubscriber` | En 1.21.1 el atributo `bus` se ignora: cada método `@SubscribeEvent` va al bus que corresponde a su evento |
| Vuelo y élitros | `Player#mayFly()` (extensión de NeoForge); `ItemStack#canElytraFly(LivingEntity)` |
| Momento de `MovementInputUpdateEvent` | Justo después de leer el teclado, antes del cambio de vuelo creativo y de `travel` |

Las filas desde "Daño entrante" las leyó un revisor en el código de NeoForge y FancyModLoader (rama `1.21.1`) el 2026-12-19.

**Sin confirmar:**

- Que `LivingFallEvent` se dispare al aterrizar tras un salto corto (lo usa la Tarea 5 del plan).
- Los nombres de propiedad de ModDevGradle para una segunda ejecución de cliente (`programArguments`, `gameDirectory`).

## Sobre la sincronización de datos adjuntos (Etapa 3)

- La forma "solo al dueño" no se respetaba en la sincronización inicial hasta NeoForge 21.1.264. Si la Etapa 3 la usa para datos privados, hay que subir el mínimo de NeoForge a `[21.1.264,)`.
- Usar `sync` obliga a que cliente y servidor tengan el mod con la misma versión.
- `copyOnDeath()` lanza excepción si se llama antes de `serialize(...)`.

## Pruebas

| Tipo | Estado |
|---|---|
| JUnit sobre el núcleo puro | Lo que usa la Etapa 1. `./gradlew test` |
| `unitTest { enable() }` de ModDevGradle (Minecraft cargado) | Sin usar |
| GameTest | Sin usar |

## Comprobado en el workspace

- **2026-12-20, primera compilación:** `./gradlew build` terminó con `BUILD SUCCESSFUL in 2m 57s` (**comprobado**). Gradle corrió con el JDK 25 por defecto (Launcher JVM 25.0.5.1); el toolchain compiló con el JDK 21 (daemon hijo). No hizo falta `JAVA_HOME` apuntando al 21, y la ruta con espacio (`mod minecraft`) no dio problemas.
- **2026-12-20, plugin ModDevGradle:** la plantilla traía `2.0.151`; se fijó `2.0.150`.
- **2026-12-20, `./gradlew runServer` (sin EULA):** arrancó con `DoomForge 0.1.0` cargado, sin `Missing or unsupported mandatory dependencies`, y llegó a `Done (4.850s)!` (**comprobado**). En este entorno no se creó `run/eula.txt` (ningún agente lo tocó): el servidor de desarrollo de NeoForge no lo exigió. El EULA sigue pendiente para el dueño si el archivo aparece. Cómo se detuvo: `runServer` no termina solo y `stop` no llega por la entrada estándar; se lanzó con `nohup ./gradlew runServer > log &`, se esperó `Done (` en `run/logs/latest.log`, y se terminó por su PID el proceso `java` (JDK 21) hijo del daemon de Gradle cuya línea de comandos contiene `-Dfml.modFolders=doomforge`, y después `./gradlew --stop`. El cierre forzado hace que Gradle informe `BUILD FAILED`; es esperado.
- **2026-12-20, APIs de NeoForge:** compilan con estos nombres `PlayerTickEvent.Post`, `LivingFallEvent`, `PlayerFlyableFallEvent`, `LivingIncomingDamageEvent`, `AttachmentType.builder`, `NeoForgeRegistries.ATTACHMENT_TYPES`, `RegisterPayloadHandlersEvent#registrar("1")` con `playToServer`/`playToClient`, `PacketDistributor.sendToPlayer`, `ModConfigSpec`, `Player#mayFly()` e `ItemStack#canElytraFly(LivingEntity)` (**comprobado**).
- **2026-12-29, datos del mod en `neoforge.mods.toml`:** `issueTrackerURL` y `license` se leen del archivo; `displayURL`, `authors`, `logoFile` y `logoBlur`, de `[[mods]]` (**leído** en `ModListScreen` y en las clases `ModFileInfo` y `ModInfo` del cargador 4.0.45). El logo va en la raíz del `.jar` y se dibuja a 50 puntos de alto, suavizado salvo con `logoBlur=false`. Los datos y el logo quedan dentro del `.jar` (**comprobado**); la pantalla de mods no se abrió.
- **2026-12-24, retocar animaciones sin reiniciar:** el juego de desarrollo lee los recursos de `build/resources/main`, no de `src`. Se edita el JSON en `src/main/resources`, se corre `.\gradlew processResources` y se aprieta F3+T (**leído**; F3+T no se probó).
- **2026-12-25, sin Epic Fight** (**comprobado**): compila, `runServer` llega a `Done (` y un mundo hecho con Epic Fight abre sin él. Minecraft no pregunta nada: avisa en el registro (`Tried to load invalid item`, `Ignoring unknown attribute`) y descarta los objetos, efectos y atributos desconocidos. Lo demás se conserva, también lo que comparte caja o cofre con un objeto descartado.
- **2026-12-25, datos adjuntos sincronizados** (**comprobado**): en un solo jugador, la respuesta del servidor puede llegar dentro del mismo tick en que el cliente predice. Una escena que mire la barra un tick después ya ve el valor del servidor.
- **2026-12-25, primera tanda de la primera versión.** Solo lo que costó descubrir. Con "(leído)" lo que se vio en las fuentes y no se jugó; el resto está **comprobado**.
  - *Daño:* `LivingIncomingDamageEvent` llega después de la escala por dificultad y antes de que Minecraft ignore un golpe repetido (`invulnerableTime > 10` y daño no mayor que `lastHurt`) (leído). La inmunidad tras un golpe deja entrar otro completo 10 ticks después.
  - *Red y caída:* el servidor simula la caída del jugador con su propia velocidad en cada tick; un movimiento que cambia la caída tiene que ponerla también en el servidor o este cree que aterrizó. Con `allow-flight=false` cuenta como flotar cualquier rato sin suelo alrededor, también cayendo, y echa a los 80 ticks (leído).
  - *IA:* `MeleeAttackGoal` suelta el camino al llegar y lo busca de nuevo cada 20 ticks (leído). `Mob.updateControlFlags` devuelve los permisos a las metas cada 5 ticks: aturdir obliga a quitarlos en cada tick. `MoveControl.strafe` dura un tick y su comprobación de suelo tiene los ejes cambiados (leído).
  - *Teclas:* cancelar `InteractionKeyMappingTriggered` de la mano principal frena también la otra, y el evento se repite cada 4 ticks con el botón apretado (leído). Correr pide `forwardImpulse >= 0.8`.
  - *Muerte:* un objeto soltado por `Inventory.dropAll` es la misma instancia en `LivingDropsEvent`. Un catalizador de sculk se lleva su parte de la experiencia antes de ese evento. Un dato con `copyOnDeath` ya está copiado cuando corre un `PlayerEvent.Clone` de prioridad baja.
  - *Reaparición:* con `forced=false`, Minecraft le pregunta al bloque (`IBlockExtension.getRespawnPosition`); sin el bloque, el jugador vuelve al inicio del mundo.
  - *Estructuras:* `findNearestMapStructure` no siempre da la más cercana (dio una a 590 bloques con otra a 209) y puede congelar el servidor casi un segundo en tierra sin explorar.
  - *Dibujo:* `RenderFog` solo aplica sus valores si se cancela (leído). El sol, la luna y las estrellas no llevan niebla (leído). Los programas de textura de Minecraft descartan alfa menor que 0,1: una bruma suave necesita el suyo (leído). Lo translúcido dibujado tras las partículas sale con agujeros; hay que dibujarlo en `AFTER_TRANSLUCENT_BLOCKS`. `RenderType.eyes` suma su color a lo de abajo. Las partículas a más de 32 bloques se descartan salvo `addAlwaysVisibleParticle`. `GuiGraphics.enableScissor` ignora la escala (leído).
  - *Mapas de altura:* el cliente solo recibe `MOTION_BLOCKING` y `WORLD_SURFACE` (leído).
  - *Pruebas:* `PlaySoundEvent` se dispara con el volumen en 0. Las etiquetas de objetos no están cargadas cuando se construyen las escenas. Un `FakePlayer` empieza sin habilidades. Apretar una tecla en cada tick equivale a mantenerla apretada.

- **2026-12-28, dato adjunto de un enum:** compila `AttachmentType.builder(...).sync((dueño, a) -> dueño != a, ByteBufCodecs.idMapper(Stance::byId, Stance::ordinal))` para que lo vean todos menos el propio jugador (`MobilityAttachments.STANCE`). Coincide con el sources.jar; todavía nada lo cambia, así que no se ha visto viajar.
- **2026-12-25, segunda tanda de la primera versión.** Igual que arriba: "(leído)" es lo visto en las fuentes; el resto está **comprobado**.
  - *Estructuras:* `/locate` evalúa `Structure.findGenerationPoint` y el bioma se mira después: si un lugar sirve se decide ahí, sin construir (leído). `StructurePiece.postProcess` corre una vez por chunk con otro azar: todo sale de la posición o de una semilla guardada. `PieceBeardifierModifier` deja que cada pieza elija su ajuste al terreno, pero `terrain_adaptation` no puede ser `none`. La búsqueda devuelve la esquina del chunk.
  - *Altura del terreno:* `ChunkGenerator.getBaseHeight` cuesta 1,8 ms por columna; bajar por `finalDensity()` desde `initialDensityWithoutJaggedness()` da casi lo mismo tres veces más rápido.
  - *Bloques al generar:* un bloque cuya clase tiene entidad deja una pendiente aunque `newBlockEntity` devuelva null, y avisa en el registro. Muros, escaleras y barrotes necesitan `markPosForPostprocessing` para unirse. Poner el mismo estado encima conserva la entidad vieja. El liquen y las enredaderas crecen en el aire aunque el bloque esté en `features_cannot_replace`.
  - *Dimensión propia:* con una dimensión de un mod, Minecraft trata el mundo como experimental y muestra `BackupConfirmScreen` al reabrirlo.
  - *Límites:* `max_health` no pasa de 1024. Tras reaparecer, el jugador es inmune 60 ticks. `ProjectileDeflection.REVERSE` devuelve a la mitad de la velocidad.
  - *Datos sincronizados:* lo que se pone en `customServerAiStep` se lee un tick después. Subir la distancia de dibujo no avisa al servidor sin `Options.broadcastOptions()`.
  - *IA:* `NearestAttackableTargetGoal` busca a intervalos al azar: no se puede esperar que un mob te vea en un tick fijo. `Path.canReach()` es falso para quien está sobre un pilar de 5 bloques. Velocidad en el suelo: unos 44 por el cuadrado del atributo, en bloques por segundo.
  - *Dibujo:* `RenderType.eyes` en una capa se dibuja aunque el cuerpo devuelva null en `getRenderType`. En primera persona, lo que se dibuja sobre el objeto necesita `endBatch()` antes.
  - *Pruebas:* pedir un trabajo al servidor desde otro trabajo del servidor lo congela. `KeyMapping.click` en cada tick cuenta como una pulsación nueva cada vez.

- **2026-12-25, tercera tanda y correcciones.** Igual que arriba: "(leído)" es lo visto en las fuentes; el resto está **comprobado**.
  - *Configuración:* el archivo del servidor conserva los valores que escribió una versión anterior: un número nuevo no llega a un mundo ya hecho ni a `build/playtest/config`. Bórralo ahí antes de medir.
  - *IA:* `MoveControl.strafe` solo acepta suelo de tipo `WALKABLE` a la altura de los pies: sobre losas, senderos, tierra labrada, arena de almas, barro o junto al agua deja el paso lateral y camina de frente. `HurtByTargetGoal` ignora un golpe recibido en el tick 0 del mob (deducido). El orden es navegación, `customServerAiStep`, `MoveControl` (leído).
  - *Entidades:* `Attributes.SCALE` cambia a la vez caja, ojos y dibujo. Quien reaparece lejos descarga el lugar de su muerte, y el mob vuelve como otro objeto de Java: la referencia vieja queda congelada.
  - *Bloques:* `forceSolidOn()` evita que el agua se lleve un bloque sin colisión. `FallingBlockEntity.fall` con `disableDrop()` no deja nada en el suelo.
  - *Clic derecho:* con un arma del combo en la mano, la guardia se queda el clic salvo sobre los bloques de la etiqueta `doomforge:use_with_weapon`. Un bloque nuevo que se use con clic derecho tiene que entrar ahí.
  - *Mundo:* preguntar por una estructura nuestra cuesta de 40 a 130 ms, a veces 1 s; `findValidGenerationPoint` funciona en `Util.backgroundExecutor()`, y `chunkScanner().scanChunk` dice si un chunk guardado la tiene sin cargarlo. `LevelEvent.Load` del mundo normal llega antes de que un mundo nuevo tenga punto de inicio (leído).
  - *Decoración entre chunks:* las lagunas se ponen en un paso anterior al de las estructuras, pero solo dentro de cada chunk: la laguna de un chunk vecino puede llegar cuando la estructura ya puso su parte, y reemplaza también su aire. `features_cannot_replace` solo protege bloques. Un `PlacementFilter` sí puede mirar `getAllReferences()` de los chunks de alrededor antes de colocar.
  - *Mundo experimental:* al crear un mundo sale "Warning! These settings are using experimental features", siempre. Una vez aceptado, NeoForge lo guarda y ese mundo no vuelve a preguntar (leído).
  - *Servidor:* `BlockableEventLoop.tell` pone en cola; `execute` corre en el acto si ya está en ese hilo (leído).
  - *Dibujo:* poner `deathTime` y `hurtTime` a cero mientras se dibuja quita la caída de lado y el tinte rojo de un jefe que muere.
  - *Pruebas:* `AdvancementsScreen`, `KeyBindsScreen` y `CreateWorldScreen` pausan el servidor de un solo jugador: la escena tiene que esperar dentro de `until(...)`.

- **2026-12-27, Arena A, Hojas gemelas y guía** (**comprobado**, salvo lo que diga "(leído)").
  - *Servidor:* `runServer` no pide el EULA en este entorno. Se detiene escribiendo `stop` en su entrada: `(sleep 60; echo stop) | ./gradlew runServer --offline`.
  - *Cliente:* bajar la velocidad de un jugador acerca su cámara; `ComputeFovModifierEvent` lo evita. En creativo, C y X con un número guardan y cargan la barra.
  - *Reaparición:* tocar una cama, aun de día, cambia el punto de regreso (leído en `ServerPlayer.startSleepInBed`; visto en `guide-come-back`).
  - *Pruebas:* un parón del cliente deja al servidor correr solo: una escena no debe medir desde un lado un tick exacto del otro. El arnés espera si el servidor se adelanta más de un tick. El ciclo del clima va apagado: la lluvia cambia miles de puntos entre dos capturas. Las capturas pueden perderse si dos ticks caen en un mismo cuadro.
  - *Pruebas:* tras un parón, Minecraft hace hasta diez ticks seguidos y solo lee los avisos del servidor antes del primero (leído en `Minecraft.runTick`); el arnés los lee ahora en cada tick. También quita los avisos de GLFW del teclado y el ratón: si la ventana estaba delante, lo que tecleaba el dueño entraba en la partida.
  - *Partículas junto a los ojos:* un tamaño fijo tapa la vista a menos de un bloque, y alejarlas de uno las acerca al otro. Lo que sirve es limitar el tamaño que cada cámara ve: `getQuadSize` acotado por la distancia (`NearEyes`).
  - *Primera persona:* la pista `item` de un gesto gira alrededor del ancla de la mano, no de la empuñadura; un giro grande sin `offset` saca el arma del puño. `gripped()` de `tools/player_clips.py` lo calcula y `FirstPersonGripTest` lo vigila.
  - *Cerrar un mundo con chunks a medio cargar no termina nunca.* `MinecraftServer.stopServer` llama a `processUnloads(() -> true)`; un chunk con `getGenerationRefCount() != 0` se vuelve a poner en la cola una y otra vez, y ese bucle ocupa el hilo que la carga necesita. Visto con `jstack` y leído en `ChunkMap`; no hay código del mod en la traza. El arnés espera a que no quede ninguno (`Playtest.settle`).
  - *Caminos de los mobs:* Minecraft busca sitio para `floor(ancho + 1)` bloques. Un cuerpo de 2 exactos pide tres libres y se queda quieto junto a un muro; con 1.95 pide dos. `createPath` reutiliza el camino viejo si el destino es el mismo: tras teletransportar un mob, `getNavigation().stop()`.
  - *`horizontalCollision` es cierto con solo rozar un muro.* Para saber si algo frena de verdad hay que comparar lo avanzado con lo que se quería avanzar. En un muro escalonado tampoco basta, porque cada escalón frena por completo un instante: ahí cuenta la dirección.
- **2026-12-28, mundos recortados** (**comprobado**, `tools/pack_world.py`): quitar chunks de los `.mca` de un mundo guardado no lo daña: Minecraft los vuelve a generar con la semilla al acercarse, y los que quedan conservan bloques, cofres y mobs.
- **2026-12-29, de dónde sale el jugador** (**comprobado**, `PlayerList.load`): en un jugador, el dueño del mundo se lee de `level.dat` (`Data.Player`), no de `playerdata/<uuid>.dat`. Un daño hecho solo en `playerdata` no se nota al abrir una muestra; un servidor dedicado sí lee ese archivo (**leído**).
- **2026-12-29, una dimensión propia:**
  - *El JSON de un paquete de datos manda sobre lo guardado* (**coincide con el sources.jar**: `WorldDimensions.bake`): una dimensión nueva aparece también en los mundos viejos, y cambiar su JSON la cambia en todos. Sin su generador registrado (una versión anterior del mod), el mundo abre sin ella: NeoForge cambia el lector por `LenientUnboundedMapCodec`, que anota el error y se salta lo que no entiende; quien estuviera dentro aparece en el mundo normal con las mismas coordenadas.
  - *Los archivos de `held_days` se leen bien* (**comprobado** con un programa suelto, fuera del juego, que usa los lectores de Minecraft): `DimensionType.DIRECT_CODEC` lee los mismos campos que escribe, ni uno más ni uno menos, y `doomforge:drawn` va y vuelve de `level.dat` como `{biome, type}`. Falta verlo abrir un mundo.
  - *Quien se desconecta* (**coincide con el sources.jar**): `PlayerLoggedOutEvent` llega antes de guardar al jugador, y `PlayerLoggedInEvent` cuando ya está en la dimensión donde se guardó. Devolverlo al entrar cubre también el corte de luz y el servidor que se detiene.
  - *Los seres y objetos de un chunk llegan después que su suelo* (**coincide con el sources.jar**: `PersistentEntitySectionManager.requestChunkLoad` los lee en otro hilo y `processPendingLoads` los suelta en un tick posterior). Pedir un bloque carga el suelo, pero buscar seres justo después no encuentra lo que hay en el disco: `ServerLevel.areEntitiesLoaded` dice cuándo están, y `EntityJoinLevelEvent.loadedFromDisk` los distingue al entrar.
  - *Una perla trae a quien la lanzó desde cualquier dimensión* (**coincide con el sources.jar**: `ThrownEnderpearl.onHit`): el aviso `EntityTeleportEvent.EnderPearl` da coordenadas de la dimensión de la perla, no de la del jugador.
  - *El borde del mundo* se comparte entre dimensiones y se mide desde su centro (**coincide con el sources.jar**).
- **2026-12-28, la espada en primera persona:**
  - *La mano no usa el campo de visión del jugador.* Minecraft la dibuja siempre con 70 grados de arriba abajo; la opción solo cambia el mundo (**coincide con el sources.jar**: `GameRenderer.getFov` con `useFOVSetting` en falso; visto en las escenas `body-eyes-foe` y `body-eyes-wide`).
  - *Cómo se dibuja un golpe visto por el propio jugador:* en los generadores, la clave `"eyes"` con `"right"` dice dónde está el puño desde los ojos, adónde apunta la hoja y cuánto gira su cara; `tools/eye_hands.py` lo explica y lo resuelve. Volver a correr los cuatro generadores de `tools/` deja los JSON como estaban (**comprobado**). Lo que se retocó a mano en `roll_hit` está en `"by_hand"`.
  - *Un clip parado se queda quieto en su último tick mientras se desvanece* (`ClipPlayback.stop`): lo que se dibuje según ese tick, como la estela de la hoja, sigue ahí si no se mira `ending` (**comprobado**, escenas `body-eyes-cut` y `body-combo-cut`).

- **2026-12-28, dos juegos a la vez** (`runPlaytestPair`; **comprobado**, salvo lo que diga "(leído)").
  - *Entrar sin cuenta:* un segundo cliente de desarrollo entra en el mundo de otro con `setUsesAuthentication(false)`, sin cuenta ni EULA. Cada uno necesita su nombre (`--username`): el lanzador pone `Dev` a los dos.
  - *Solo en este ordenador:* `IntegratedServer.publishServer` escucha en todas las redes y se anuncia (leído). `getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), puerto)` hace lo mismo sin salir del ordenador; falta poner `publishedPort`, o un menú pararía el mundo.
  - *Volar:* el servidor de un solo jugador empieza con `setFlightAllowed(true)` (leído) y así no expulsa a nadie. Con `false`, expulsa al pasar de 80 ticks en el aire (`aboveGroundTickCount` llega a 81) con `multiplayer.disconnect.flying`; tocar el suelo pone la cuenta a 0. Vale también para quien abrió el mundo (leído). Un mod que mueva a alguien por el aire más de 4 segundos tiene que tenerlo en cuenta.
  - *Ajustes:* NeoForge manda los del servidor al entrar; cambiarlos después en el servidor no cambia la copia del cliente.
  - *Retraso:* un `ChannelDuplexHandler` antes de `packet_handler`, en el lado del servidor, retrasa los dos sentidos: 50, 100 y 200 ms pedidos dieron 1 o 2 ms más de mediana en cada sentido. `Connection.disconnect` cierra cuando la despedida ya salió (leído); como el retraso también la frena, a quien echan sigue dentro esos ticks y su cuenta en el aire sube (85 con 4 ticks).
  - *Arrancar otro juego igual:* `RuntimeMXBean.getInputArguments()`, `java.class.path` y `sun.java.command` bastan para repetir la orden de Gradle con otro nombre y otra carpeta, escritos en un archivo `@`.
  - *Pantalla de accesibilidad:* la primera vez que un juego se abre en una carpeta nueva espera ahí, y `--quickPlayMultiplayer` no sigue hasta que alguien la cierra.
- **2026-12-30, combate en el aire, retraso, sentidos y vecinos:**
  - *Levantar a un mob:* `LivingEntity.knockback` limita la subida a 0,4 y solo a quien pisa suelo (**coincide con el sources.jar**); para subirlo hay que darle la velocidad. Un mob con `NoAi` ni se mueve ni cae (**comprobado**).
  - *Daño de caída:* `ceil((caída - SAFE_FALL_DISTANCE) x multiplicador x FALL_DAMAGE_MULTIPLIER)` (**coincide con el sources.jar**). Caer 9 bloques quita 6; con x0,5, 3; con x0,2, 2, porque redondea hacia arriba (**comprobado**).
  - *Agacharse justo antes de tocar el suelo:* el servidor calcula por su cuenta la caída de cada jugador y pone `onGround` un tick antes de que llegue. Si en ese tick está agachado, `Player.maybeBackOffFromEdge` le quita el avance, y si iba a más de 0,25 bloques por tick lo devuelve atrás («moved wrongly») (**comprobado**).
  - *Hueco de un bloque:* la asfixia mira la altura de los ojos, no la caja. Si la caja del servidor no cabe donde dice el cliente, Minecraft lo arrastra hacia atrás. `swimAmount`, abierto con el access transformer, salta los 11 ticks de tumbarse (**comprobado**).
  - *Hilos de quien aloja el mundo:* su cliente y su servidor no laten a la vez. Lo que ve y pulsa puede llegar un tick después durante toda la sesión, también jugando solo (**comprobado**).
  - *Medir ticks en una escena:* un ataque empezado desde una tarea del servidor se ve un tick antes que uno empezado en el tick del mob (**comprobado**).
  - *Ruido de pasos:* Minecraft puede avisar de un paso (`STEP`) de alguien agachado; hay que mirar la postura aparte. `HIT_GROUND` aún trae la altura de la caída y el bloque (**comprobado**).
  - *Buscar objetivo:* `NearestAttackableTargetGoal` mira al azar, de vez en cuando: una escena debe esperarlo, no mirar en un tick fijo. La flecha de un esqueleto que da a otro monstruo los pone a pelear entre sí (**comprobado**).
  - *Datos adjuntos sincronizados:* mandan el mismo valor a todos los jugadores; lo que cambia por jugador necesita su propio aviso (**coincide con el sources.jar**).
  - *Un ser con `noSave()`* no se descarga con su chunk: quien lo crea guarda la referencia y lo quita (**coincide con el sources.jar**). `Entity.teleportTo` a otra dimensión crea otro ser del mismo tipo (**comprobado**).
  - *Andar de espaldas* necesita un `MoveControl` propio; `Mob.setSpeed` pisa `zza`, así que `zza` y `xxa` van después (**comprobado**). Una puerta abierta tiene caja de un bloque de alto: `getBlockFloorHeight` da 1 ahí (**comprobado**).
  - *Una escena del robot empieza en el tick -12:* un paso anterior no corre y nada avisa (**comprobado**).
- **2026-12-30, cornisas, Aliento, espada y soldados de cera:**
  - **Comprobado:** quien cuelga 120 ticks en un servidor que no deja volar no es expulsado: `aboveGroundTickCount` se queda en 0 mientras el mod lo sostiene.
  - **Comprobado:** Minecraft hace el daño de una caída antes de emitir `GameEvent.HIT_GROUND` (`Entity.checkFallDamage` llama primero a `Block.fallOn`). Lo que reaccione al daño ya ha corrido cuando suena el golpe.
  - **Comprobado:** un bloque guardado sin una propiedad nueva se carga con el valor de fábrica de esa propiedad (braseros de la primera versión).
  - **Comprobado:** los objetivos (`Goal`) de un mob corren antes que `customServerAiStep`: lo que se decida ahí llega después de que un objetivo haya empezado un golpe.
  - **Comprobado:** Minecraft solo gira el cuerpo de un mob que anda; el que está quieto gira la cabeza.
  - **Comprobado:** un salto normal sube 1,25 bloques; un jugador agachado mide 1,5 y uno que rueda, 0,6.
  - **Comprobado:** `LivingEntity.hurt` con un causante ya empuja 0,4 antes de cualquier empuje del mod.
  - **Comprobado:** un dato sin serializador puede sobrevivir a la muerte si se copia en `PlayerEvent.Clone`.
  - **Coincide con el sources.jar:** `Entity.discard()` pasa por `remove(RemovalReason)`, pero descargar un trozo llama a `setRemoved` y no pasa por ahí.
  - **Coincide con el sources.jar:** `SwellGoal.stop()` no baja la mecha de un creeper: hay que llamar a `setSwellDir(-1)`.
  - **Coincide con el sources.jar:** en el hilo del servidor, `MinecraftServer.execute` corre en el acto; `tell(new TickTask(...))` lo deja para luego.
  - **Visto en el robot, causa sin comprobar:** `teleportTo` a mitad de una caída no borra la distancia caída: llama antes a `resetFallDistance()`.
  - **Visto en el robot, causa deducida:** tras `teleportTo` con otra inclinación, si el cliente conserva la suya, el servidor sigue mirando adonde dijo el teletransporte.
  - **Coincide con el sources.jar:** `/tick rate` acelera el servidor, pero nunca el juego del jugador: `Minecraft.getTickTargetMillis` se queda con el mayor de los dos tiempos. El robot cambia el reloj `Minecraft.timer` por reflexión.
  - **Coincide con el sources.jar:** con la ventana detrás de otra, Minecraft no agarra el ratón: no deja picar bloques ni lo lleva al centro al abrir una pantalla.
  - **Para el robot:** dos fotos con el mismo nombre en una escena se pisan y la lámina enseña dos veces la última.
- **2026-12-30, el robot juega sin ventana (D-098, comprobado):** el cargador busca quién crea la ventana con `ServiceLoader` en la capa de arranque, antes de que haya mods. Por eso `HiddenWindow` va en un `.jar` propio, puesto con `additionalRuntimeClasspath` solo en `runPlaytest` y `runPlaytestPair`.
  - Ese `.jar` tiene que ser dependencia de la tarea: si falta, el cargador no avisa y abre su ventana normal. En el registro debe salir `Loading ImmediateWindowProvider doomforge_hidden`.
  - Medido cada décima de segundo en una partida de 34 comprobaciones: la ventana no se enseñó y el foco no cambió. En las láminas miradas, las capturas salen como siempre.

Cuando algo de este archivo se confirme compilando o ejecutando, anótalo aquí con la fecha.
