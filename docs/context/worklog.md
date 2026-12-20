# Bitácora

La entrada más reciente va primero. Cada sesión de trabajo deja una entrada. Las reglas están en `AGENTS.md`, sección "Trazabilidad".

Plantilla:

```markdown
## AAAA-MM-DD · título corto

**Quién:** agente o persona
**Qué se hizo:**
**Comprobado** (compilado o visto correr):
**Leído, sin comprobar:**
**Falló o quedó raro:**
**Sigue:**
```

---

## 2026-12-20 · Tarea 5: configuración, red y autoridad del servidor

**Quién:** Claude (subagente)
**Qué se hizo:** `ServerConfig`, `MobilityAttachments` (estado y último aterrizaje, sin serializar), `FactsReader`, `MobilityTicker`, las dos cargas de red y `MobilityNetwork` (el manejador de cliente es un vacío provisional), `ServerMobility.request`, `DashInvulnerability` (gancho de Epic Fight con prioridad 2 y respaldo `LOWEST`), `EpicFightBridge.bypassesDodge` y `registerDodgeWindow`, y `/doomforge debug move <double_jump|air_dash>` con `lastLanding`/`now` en `status`.
**Comprobado** (compilado o visto correr): firmas de Epic Fight con javap (ver `epicfight-integration.md`); `./gradlew build` en verde con 65 pruebas; comprobaciones de reglas 1 a 4 sin salida; `runServer` llegó a `Done (4.382s)!`, escribió `run/config/doomforge-server.toml` y se detuvo por PID.
**Leído, sin comprobar:** comportamiento en el juego; que `LivingFallEvent` se dispare tras un salto corto.
**Falló o quedó raro:** nada. Una carga con valor de enum fuera de rango se decodifica con `move`/`reason` nulos y se ignora; la Tarea 6 debe ignorar un `MobilityRejectedPayload` con nulos.
**Sigue:** paso 10 [Persona] de la Tarea 5; después Tarea 6 (cliente).

## 2026-12-20 · Tarea 4: puente con Epic Fight y comando de depuración

**Quién:** Claude (subagente)
**Qué se hizo:** `EpicFightBridge`, `EpicFightClientBridge`, `DebugCommand` (`/doomforge debug status|drain`), registro del oyente en `DoomForge`.
**Comprobado** (compilado o visto correr): firmas contra el jar binario con javap (ver `epicfight-integration.md`); `./gradlew build` en verde con 65 pruebas; comprobaciones de reglas 1 a 3 sin salida; `runServer` llegó a `Done (4.141s)!` y se detuvo por PID.
**Leído, sin comprobar:** comportamiento en el juego.
**Falló o quedó raro:** `getEntityState()` está en `LivingEntityPatch`, no en `PlayerPatch`.
**Sigue:** paso 7 [Persona] de la Tarea 4; después Tarea 5.

## 2026-12-20 · Aprobación y nombre DoomForge

**Quién:** Claude Code, con el dueño del proyecto.

**Qué se hizo:**

- El dueño aprobó el diseño y el plan de la Etapa 1, la licencia GPL-3.0-or-later (D-009) y la ejecución con un agente por tarea (D-027).
- El dueño eligió el nombre **DoomForge** (D-008), tras descartar "Doom" a secas y "The Doom".
- Se reemplazó `murkfall` por `doomforge`, `Murkfall` por `DoomForge` y `dev.murkfall` por `dev.doomforge` en `AGENTS.md`, `docs/context/` (salvo `research/` y entradas antiguas de esta bitácora), el diseño y el plan.
- El diseño pasó a `docs/superpowers/specs/2026-12-19-doomforge-design.md`.

**Comprobado:** una búsqueda de `murkfall` en los documentos solo encuentra la historia de D-008 y una entrada antigua de esta bitácora.

**Leído, sin comprobar:** que DoomForge esté libre. Se apoya en una búsqueda web; no se revisó directo en Modrinth ni CurseForge.

**Falló o quedó raro:** nada.

**Sigue:** Tarea 1 del plan, con `superpowers:subagent-driven-development`.

---

## 2026-12-20 · Respuestas del dueño: solitario, Bruma propia, backlog y nombre

**Quién:** Claude Code, con el dueño del proyecto.

**Qué se hizo:**

- Segunda pasada de revisión (2 lectores) sobre diseño, plan y contexto. Se corrigió todo:
  - Comprobaciones de `AGENTS.md`: ahora detectan imports `static` e imports de clases de cliente de Minecraft, NeoForge y Epic Fight fuera de paquetes `client`.
  - Comandos para leer jars en Git Bash: `tar.exe` de Windows (Git Bash no tiene `unzip`).
  - Costo de estamina escalado explícito, con prueba.
  - Ventana de invulnerabilidad que no se cierra si hay un doble salto después del dash, con prueba.
  - Modo supervivencia en las pruebas manuales.
  - Pasos manuales que contradecían las reglas (Espacio mantenido, doble salto durante el dash, W en vez de S).
  - Lista de bloqueos única en `roadmap.md`.
  - El dash no copia el paso de proyectiles del esquive de Epic Fight.
- El dueño respondió:
  - Juega en solitario: D-024 Vigente.
  - Delegó la Etapa 3: D-011, Bruma propia.
  - Pidió poderes de "magia con ciencia": D-026, en el backlog del roadmap y en la sección 15 del diseño.
  - Propuso el nombre "Doom": D-008 sigue por confirmar, con la nota de por qué el asistente lo dejó en espera.
- Plan: la prueba con dos clientes pasa a ser opcional; la invulnerabilidad se prueba contra un mob.

**Comprobado:** `/c/Windows/System32/tar.exe` es bsdtar 3.8.9 y lee zip; Git Bash no tiene `unzip` ni `jar` en el PATH.

**Leído, sin comprobar:** el mod MCDoom tiene versión NeoForge 1.21.1 (Modrinth); su identificador no se confirmó. Una búsqueda web no encontró mods llamados Doomforge, Doomwake ni Hexforge.

**Falló o quedó raro:** nada.

**Sigue:** el dueño elige nombre, aprueba diseño y plan, confirma la licencia y el modo de ejecución (`roadmap.md`, "Lo que bloquea el siguiente paso").

---

## 2026-12-19 · Preparación, investigación, diseño y plan de la Etapa 1

**Quién:** Claude Code, con el dueño del proyecto.

**Qué se hizo:**

- Se instalaron con winget: JDK Temurin 21 y 25, IntelliJ IDEA 2026.3.2 y Blockbench 5.2.4. El dueño instaló el plugin Minecraft Development.
- Se conversó la idea del mod hasta llegar a una sola: complemento de Epic Fight con niebla, enemigos duelistas, movilidad y dos cámaras.
- Se investigó el terreno con 6 investigadores y 6 verificadores independientes: armado del proyecto en NeoForge, API de Epic Fight, IA de mobs, movilidad, primera persona y zonas de niebla. Resultado en `docs/context/research/`.
- Se escribió el documento de diseño y el plan de la Etapa 1.
- Se crearon `AGENTS.md`, `CLAUDE.md` y los archivos de `docs/context/`.
- Cinco revisores independientes leyeron el diseño, el plan y el contexto, y uno confirmó en el código de NeoForge y Epic Fight las APIs que la investigación no cubría. Se corrigió todo lo que encontraron (ver "Falló o quedó raro").

**Comprobado:**

- `java -version` responde 25.0.5 y `javac` también. `JAVA_HOME` apunta al JDK 25.
- El JDK 21 está en `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`.
- La coordenada `maven.modrinth:epic-fight:21.17.3.1-mc1.21.1-neoforge` responde en el Maven de Modrinth (lo comprobaron los agentes de investigación por HTTP).

**Leído, sin comprobar:**

- Todo lo demás. Ninguna línea de código del mod existe todavía y nada se ha compilado.
- Las firmas de Epic Fight del plan vienen de leer su rama `1.21.1`, que dice ser la 21.17.3 y no la 21.17.3.1 publicada.
- Las APIs de NeoForge del plan las leyó un revisor en el código fuente de la rama `1.21.1` el 2026-12-19.

**Falló o quedó raro:**

- La investigación encontró dos cosas que cambian supuestos de la conversación:
  - Epic Fight **ya trae un doble salto** (Phantom Ascent). El nuestro se diferencia por costar estamina, funcionar siempre y venir junto con el dash aéreo.
  - **Ya existe un mod de código abierto** con niebla y altar para NeoForge 1.21.1. Queda como decisión abierta D-011.
- La carpeta del proyecto tiene un espacio en el nombre (`mod minecraft`). Puede dar problemas con Gradle.
- No hay repositorio git todavía. Lo crea la Tarea 1 del plan.
- La revisión independiente encontró errores en la primera versión del plan y del diseño, ya corregidos:
  - Una prueba no compilaba (dos enums con la constante `ON_GROUND`).
  - El manejador de red de cliente tenía la firma equivocada, y el comando de depuración iba en el bus equivocado.
  - La ruta del archivo de configuración era la de anulación por mundo, no la real (`run/config/murkfall-server.toml`).
  - En creativo, activar el vuelo también gastaba un doble salto.
  - Leer el salto de la entrada del evento fabricaba saltos falsos al terminar un ataque de Epic Fight.
  - El servidor rechazaba a clientes honestos (aterrizajes de un tick, peticiones en el borde del intervalo), y el rechazo devolvía la carga, lo que regalaba movimientos.
  - El control aéreo hacía al jugador más rápido, contra lo que dice el diseño.
  - La invulnerabilidad era más amplia que el esquive de Epic Fight y habría esquivado los ataques inesquivables de la Etapa 2.
  - Las ventanas del dash y de la invulnerabilidad duraban un tick menos de lo configurado.
- Ya confirmado leyendo código: Epic Fight esconde su barra de estamina fuera del modo batalla. Sin confirmar: si la estamina se recarga en modo normal. La Tarea 4 lo prueba antes de construir encima.

**Sigue:** lo que bloquea está en `roadmap.md`, sección "Lo que bloquea el siguiente paso". Después, la Tarea 1 del plan.
