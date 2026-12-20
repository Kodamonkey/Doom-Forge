# Tecnología y versiones

Última actualización: 2026-12-19.

**Nivel de certeza:** salvo donde se indica, todo lo de este archivo se **leyó** en fuentes primarias el 2026-12-19 (archivos de la plantilla oficial, metadatos de Maven, API de Modrinth, código fuente de NeoForge). Nada se ha compilado todavía. Cuando algo se compruebe, anótalo en "Comprobado en el workspace". Este archivo manda sobre los valores repetidos en el diseño y en los planes.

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
| NeoForge (mínimo para jugadores) | `[21.1.219,)` | El mínimo que declara Epic Fight |
| Plugin ModDevGradle | `net.neoforged.moddev` `2.0.150` | El de la plantilla. Existe la 2.0.151 |
| Gradle wrapper | `9.2.1` | El de la plantilla |
| Java | `21` | |
| Parchment | Minecraft `1.21.1`, mapeos `2024.11.17` | Última versión para 1.21.1 |
| Epic Fight | `21.17.3.1-mc1.21.1-neoforge` | Última publicada (2026-05-31) |
| Rango de Epic Fight | `[21.17.3.1,21.18)` | Cerrado, porque su API no es estable. **Sin confirmar:** depende de que el jar declare `21.17.3.1` y no `21.17.3`; lo comprueba la Tarea 1 |
| JUnit | BOM `5.10.2` | Elección conservadora. Sin probar |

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

## Dependencia de Epic Fight

```groovy
repositories {
    exclusiveContent {
        forRepository { maven { name = "Modrinth"; url = "https://api.modrinth.com/maven" } }
        filter { includeGroup "maven.modrinth" }
    }
}
dependencies {
    implementation "maven.modrinth:epic-fight:21.17.3.1-mc1.21.1-neoforge"
}
```

- La versión tiene que ser el número completo. `21.17.3.1` a secas devuelve 404.
- Usa la 21.17.3.1, no la 21.17.3: la primera arregla un fallo por una dependencia obligatoria no declarada.
- Modrinth Maven no publica dependencias transitivas. Epic Fight compila contra `architectury`, `creativecore`, `playerrevive` y `simply-swords`. Si al ejecutar aparece una clase faltante de alguno, hay que añadirlo a mano.
- No hay un jar "solo API": se compila contra el jar completo.
- Alternativa verificada: `curse.maven:epic-fight-mod-405076:8175609`.

En `neoforge.mods.toml`:

```toml
[[dependencies.${mod_id}]]
    modId="epicfight"
    type="required"
    versionRange="${epicfight_version_range}"
    ordering="AFTER"
    side="BOTH"
```

Usa `type="required"`. La clave antigua `mandatory=true` que aparece en algunos complementos no es la documentada.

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

No copies el archivo de mixins de Epic Fight como modelo: tiene `"required": false` y una entrada de mapeo que no existe.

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
| Daño entrante | `LivingIncomingDamageEvent` (cancelable, `getSource()`, `getEntity()`). Solo servidor. Epic Fight procesa su daño desde este mismo evento con prioridad normal |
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
| `unitTest { enable() }` de ModDevGradle (Minecraft cargado) | Sin usar. No está verificado que Epic Fight cargue en ese entorno |
| GameTest | Sin usar |

## Comprobado en el workspace

- **2026-12-20, primera compilación:** `./gradlew build` terminó con `BUILD SUCCESSFUL in 2m 57s` (**comprobado**). Gradle corrió con el JDK 25 por defecto (Launcher JVM 25.0.5.1); el toolchain compiló con el JDK 21 (daemon hijo). No hizo falta `JAVA_HOME` apuntando al 21, y la ruta con espacio (`mod minecraft`) no dio problemas.
- **2026-12-20, versión de Epic Fight:** el jar `epic-fight-21.17.3.1-mc1.21.1-neoforge.jar` declara `version = "21.17.3.1"` en su `META-INF/neoforge.mods.toml` (**comprobado**). El rango `[21.17.3.1,21.18)` queda como está. Epic Fight declara NeoForge `[21.1.219,)` y Minecraft `[1.21.1]`.
- **2026-12-20, plugin ModDevGradle:** la plantilla traía `2.0.151`; se fijó `2.0.150`.
- **2026-12-20, `./gradlew runServer` (sin EULA):** arrancó con `DoomForge 0.1.0` y Epic Fight cargados, sin `Missing or unsupported mandatory dependencies` ni clases faltantes de `architectury`, `creativecore`, `playerrevive` o `simplyswords`, y llegó a `Done (4.850s)!` (**comprobado**). En este entorno no se creó `run/eula.txt` (ningún agente lo tocó): el servidor de desarrollo de NeoForge no lo exigió. El EULA sigue pendiente para el dueño si el archivo aparece. Cómo se detuvo: `runServer` no termina solo y `stop` no llega por la entrada estándar; se lanzó con `nohup ./gradlew runServer > log &`, se esperó `Done (` en `run/logs/latest.log`, y se terminó por su PID el proceso `java` (JDK 21) hijo del daemon de Gradle cuya línea de comandos contiene `-Dfml.modFolders=doomforge`, y después `./gradlew --stop`. El cierre forzado hace que Gradle informe `BUILD FAILED`; es esperado.

Anotar aquí, con fecha: la primera compilación, la versión de Java con que corrió Gradle, la versión que declara el jar de Epic Fight, y el comando exacto con que un agente arrancó y detuvo `runServer`.

Cuando algo de este archivo se confirme compilando o ejecutando, anótalo aquí con la fecha.
