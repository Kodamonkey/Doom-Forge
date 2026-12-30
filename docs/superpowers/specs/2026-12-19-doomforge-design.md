# DoomForge: documento de diseño

- **Fecha:** 2026-12-19
- **Estado:** aprobado por el dueño el 2026-12-20. Incluye las correcciones de dos revisiones independientes del 2026-12-19
- **Nombre:** DoomForge, identificador `doomforge` (D-008, elegido por el dueño el 2026-12-20)
- **Base de hechos:** `docs/context/research/` (investigación verificada del 2026-12-19). Nada de esa investigación se compiló ni se ejecutó; son lecturas de código fuente y documentación.

> **Desde D-063 el mod no usa Epic Fight.** Lo que este documento dice de su puente, su estamina, su modo batalla o su bloqueo de movimiento ya no aplica. Las etiquetas son `doomforge:bypass_dodge` y `doomforge:unblockable`; las defensas se deciden en `DefenseListener`.

## 1. Intención

Convertir el combate de Minecraft en el de un RPG de acción: el jugador gana porque mejora él, no solo su equipo.

El dueño del proyecto lo describió así:

- Los movimientos de Minecraft son toscos. Quiere un personaje ágil: dash, doble salto, control en el aire, movimiento más fluido.
- Las peleas con espada son aburridas. Quiere parry, bloqueos, golpes especiales, mejores animaciones y más rapidez.
- Los mobs deben estar a la altura: igual o mejor movimiento y ataques, para que haya una curva de aprendizaje frente a enemigos más letales.
- La referencia de sensación es un RPG de acción y supervivencia con zonas de niebla peligrosa.
- Las peleas deben poder jugarse en primera y en tercera persona.
- Prefiere construir sobre mods existentes y entrar donde ellos no han explorado.

## 2. La idea en una frase

Un complemento de Epic Fight donde el mundo tiene zonas de niebla corrupta (la Bruma), y dentro viven enemigos que pelean como el jugador.

- **Afuera:** Minecraft normal. Construyes y te preparas.
- **Adentro de la Bruma:** tienes tiempo limitado. Ahí están los enemigos difíciles y el mejor botín.
- **Para sobrevivir adentro** hace falta técnica. La movilidad y el combate gastan una sola barra de estamina.
- **Los enemigos** esquivan, bloquean, anuncian sus golpes y castigan al que ataca sin pensar.

## 3. Metas, no-metas y anti-metas

**Metas**

1. Movilidad aérea que se siente bien y cuesta estamina: doble salto, dash aéreo, control en el aire.
2. Enemigos humanoides que usan las mismas mecánicas que el jugador: esquive, guardia, parry, ataques anunciados, castigo.
3. Zonas de Bruma con temporizador, enemigos más duros, mejor botín y un objeto que crea zona segura.
4. Todo jugable en primera y en tercera persona.
5. Cada etapa se puede jugar por sí sola.

**No-metas**

- Reemplazar el sistema de combate de Epic Fight. Lo usamos tal como es.
- Soportar Fabric, Forge u otra versión de Minecraft que no sea 1.21.1.
- Un sistema anti-trampas. El movimiento en Minecraft lo decide el cliente; el servidor solo lleva la cuenta de estamina y cargas.
- Animaciones nuevas en la Etapa 1.
- Sistema de NPCs, construcción de base o árbol de habilidades. Quedan fuera hasta que las cuatro etapas existan.

**Anti-metas** (sería un fracaso aunque funcione)

- Que la movilidad rompa el combate de Epic Fight: por ejemplo, cancelar ataques con un dash sin costo.
- Que los enemigos sean difíciles solo por tener más vida o daño.
- Que la Bruma sea injugable en primera persona porque la niebla tapa los avisos de ataque.
- Copiar nombres, arte o contenido de un juego existente. Los nombres y recursos del mod son propios.
- Incluir en el mod archivos de Epic Fight (animaciones, modelos, texturas). Su licencia lo prohíbe.

## 4. Restricciones

| Tema | Valor | Por qué |
|---|---|---|
| Minecraft | 1.21.1 | Única versión de NeoForge con Epic Fight publicado |
| Loader | NeoForge, desarrollo contra 21.1.268 | Última de la línea 21.1.x |
| NeoForge mínimo para jugadores | 21.1.219 | Es el mínimo que declara Epic Fight |
| Java | 21 | Lo exige Minecraft 1.21.1 |
| Plugin de build | `net.neoforged.moddev` 2.0.150, Gradle wrapper 9.2.1 | Los valores de la plantilla oficial |
| Mapeos | Parchment 1.21.1 / 2024.11.17 | Última versión para 1.21.1 |
| Epic Fight | `maven.modrinth:epic-fight:21.17.3.1-mc1.21.1-neoforge`, rango `[21.17.3.1,21.18)` | Última versión publicada; su API no es estable, así que el rango es cerrado |
| Licencia del código | GPL-3.0-or-later | Decisión del asistente, ver sección 13 |
| Recursos | Propios. Los de Epic Fight solo se referencian en tiempo de ejecución | Sus recursos son "todos los derechos reservados" |

Hechos del entorno que condicionan el diseño:

- **La línea 1.21.1 de Epic Fight está congelada.** No publica desde el 2026-05-31. Ventaja: la API no cambiará. Desventaja: los errores que encontremos no se arreglarán; hay que rodearlos.
- **La referencia exacta de la API es el `-sources.jar` de la versión 21.17.3.1**, no la rama de GitHub (la rama no tiene ese parche).
- **Epic Fight no expone una API estable.** Casi todo lo que necesitamos está fuera de su paquete `api`.
- **El movimiento del jugador lo decide el cliente.** El servidor acepta la posición que el cliente informa, con dos excepciones de Minecraft: si el movimiento choca con un bloque que el servidor ve distinto ("moved wrongly", más de 0,25 bloques de diferencia) o es demasiado rápido ("moved too quickly", que no se revisa en una partida en solitario), el servidor devuelve al jugador a su posición anterior.

## 5. Enfoques considerados

### Para el proyecto completo

| Enfoque | Qué es | Resultado |
|---|---|---|
| Desde cero | Sistema de combate y animación propio | Descartado. Es reconstruir Epic Fight: meses de trabajo antes de tener algo jugable |
| Sobre Better Combat | Animaciones de ataque y combos, sin parry propio | Descartado. Habría que construir parry, estamina y la IA de mobs sin base. (Lo que trae Better Combat salió de la conversación con el dueño; la investigación verificada no lo cubrió) |
| **Sobre Epic Fight** | Complemento que usa su estamina, animaciones y daño | **Elegido por el dueño del proyecto.** Ya trae estamina, guardia, parry, esquive y un sistema de daño que los mobs pueden aprovechar |

### Para la movilidad (Etapa 1)

**A. Sistema de habilidades propio, con un puente a Epic Fight.** Teclas, mensajes de red y reglas propias. Epic Fight se toca solo para leer y gastar estamina, saber si el jugador está en modo batalla y si tiene el movimiento bloqueado.

- A favor: funciona en modo batalla y en modo normal. No compite por ranuras de habilidad. Las reglas son código puro que se prueba sin abrir el juego. El contacto con Epic Fight cabe en un archivo.
- En contra: no aparece en el editor de habilidades de Epic Fight ni se consigue con sus libros.

**B. Habilidades de Epic Fight en categoría pasiva.** Registrar doble salto y dash como `Skill` pasivas.

- A favor: se integra con libros de habilidad y con los parámetros por datapack.
- En contra: solo funcionan en modo batalla y con la habilidad equipada. Compiten por 3 ranuras pasivas. Dependen de más partes internas de Epic Fight.

**C. Habilidades de Epic Fight en las ranuras de movimiento y esquive.** Es lo que sugiere la documentación.

- Descartado. La tecla de movimiento comparte Espacio con el salto, y Epic Fight convierte un toque en "mantener presionado" cuando la habilidad se puede lanzar. Además compite con el doble salto que Epic Fight ya trae (Phantom Ascent).

**Elegido: A.** Decisión del asistente, delegada por el dueño del proyecto. Razón: la movilidad es una capacidad básica del personaje y debe estar siempre disponible. A es además el enfoque más fácil de probar y el menos expuesto a cambios de Epic Fight.

## 6. Arquitectura

```
dev.doomforge
├── DoomForge                    punto de entrada del mod
├── config/                     configuración de servidor y de cliente
├── compat/epicfight/           ÚNICO lugar que importa clases de Epic Fight
├── mobility/
│   ├── core/                   reglas puras: sin imports de Minecraft ni de Epic Fight
│   ├── net/                    mensajes de red
│   ├── server/                 autoridad: valida, cobra estamina, da invulnerabilidad
│   └── client/                 teclas, predicción, efectos locales, HUD
├── duelist/                    (Etapa 2) enemigos
└── murk/                       (Etapa 3) la Bruma
```

Reglas de arquitectura:

1. **Un solo puente.** Solo `compat/epicfight/` importa `yesman.epicfight.*`. Las clases de cliente de Epic Fight se usan solo desde `compat/epicfight/client/EpicFightClientBridge`.
2. **Núcleo puro.** Toda regla de juego (¿puede saltar?, ¿cuánto cuesta?, ¿está invulnerable?) vive en `core/` sin dependencias, con pruebas unitarias.
3. **El servidor lleva la cuenta.** El cliente predice para que el movimiento se sienta inmediato; el servidor valida cargas y estamina y puede rechazar.
4. **Código de cliente separado.** La redacción que manda es la regla 3 de `AGENTS.md`, con su única excepción. Un servidor dedicado debe arrancar sin errores.
5. **Sin mixins en la Etapa 1.**

## 7. Etapa 1: movilidad

### 7.1 Lo que el jugador experimenta

- **Doble salto.** En el aire, presiona saltar otra vez. Sube como en un salto normal. Tiene 1 por cada vez que deja el suelo. Solo cuenta si lleva al menos 3 ticks en el aire, para que bajar escaleras o caer de un borde no lo gaste por accidente.
- **Dash aéreo.** En el aire, presiona la tecla de dash (por defecto **Ctrl izquierdo**, D-032; antes **V**). Sale disparado horizontalmente unos 7,5 bloques (D-034) en la dirección en que se mueve, o hacia donde mira si no toca ninguna dirección. Durante el dash no cae. Tiene 1 por cada vez que deja el suelo, y un instante de invulnerabilidad contra ataques.
- **Dash en el suelo** (D-033). De pie o corriendo, la misma tecla da un dash por el suelo, hacia donde se mueve o, sin dirección, hacia donde mira la cámara. No gasta la carga aérea, tiene una recarga de 15 ticks (unos 0,75 s) y la misma invulnerabilidad. Mantiene la gravedad: se puede saltar durante el dash y se cae al pasar un borde.
- **Control aéreo.** En el aire gira y frena con más fuerza que en Minecraft normal. ~~**No lo hace más rápido:** la ayuda nunca sube la velocidad horizontal por encima de la que tenía.~~ Desde el 2026-12-20 (D-036, modifica D-022) responde rápido y llega en el aire a la velocidad de caminar o correr, nunca a más; detalle en 7.8.
- **Movimiento ágil en el suelo** (D-035). Al apretar WASD el personaje arranca a su velocidad máxima de inmediato y se detiene al soltar, sin la inercia de Minecraft. La velocidad máxima es la de Minecraft; detalle en 7.8.
- **Caída.** Un doble salto o un dash aceptado reinicia la distancia de caída. Usarlos justo antes de tocar el suelo evita el daño.
- **Estamina.** El doble salto y el dash gastan la barra de estamina de Epic Fight. Sin estamina no hay movimiento. Gastar estamina retrasa su recarga, igual que las acciones de Epic Fight.
- **Funciona en modo batalla y en modo normal.** Fuera del modo batalla Epic Fight esconde su barra (la desliza fuera de la pantalla; leído en su código), así que el mod muestra una barra pequeña propia mientras la estamina no esté llena.

> Nota (D-032, D-034): la tecla por defecto es Ctrl izquierdo, a pedido del dueño, que corre con doble toque de W; choca con "Correr" de Minecraft, que se puede desasignar en Controles. El dash dura ahora 6 ticks: unos 7,5 bloques en el aire y unos 5 en el suelo.

**Por qué V y no Alt izquierdo** (decisión del asistente, D-019, reemplazada por D-032): Alt izquierdo es el esquive de Epic Fight. En modo batalla, si se presiona en el aire, Epic Fight guarda la pulsación 8 ticks y lanza su esquive terrestre al aterrizar, cobrando estamina otra vez. Con una tecla propia eso no pasa. El jugador puede reasignarla en Controles.

### 7.2 Reglas

Una petición de movimiento se evalúa en este orden. La primera regla que falla decide el rechazo.

| # | Condición | Rechazo |
|---|---|---|
| 1 | Espectador, volando en creativo, planeando con élitros, montado, en agua o lava, trepando | `BAD_STATE` |
| 2 | **Solo doble salto:** tiene élitros equipados, puede volar (creativo u otro mod que lo permita), o tiene activo el doble salto propio de Epic Fight | `BAD_STATE` |
| 3 | La configuración exige modo batalla y el jugador no está en él | `WRONG_MODE` |
| 4 | **Solo doble salto:** está en el suelo, o lleva menos de `minAirTicks` en el aire. El dash sí se acepta en el suelo (D-033) | `ON_GROUND` |
| 5 | Epic Fight tiene el movimiento bloqueado (en medio de un ataque, aturdido, derribado) | `LOCKED` |
| 6 | No pasó el intervalo mínimo desde el último movimiento aceptado (ver abajo). **Dash en el suelo:** o pasaron menos de `groundDashCooldownTicks` desde el último dash, de cualquier tipo | `TOO_SOON` |
| 7 | Ya usó sus cargas de ese movimiento en este vuelo. **No se aplica a un dash en el suelo**, que no gasta carga (D-033) | `NO_CHARGES` |
| 8 | Estamina menor que el costo | `NO_STAMINA` |

- **Costo efectivo:** costo base multiplicado por el factor de peso de Epic Fight (armadura pesada cuesta más).
- **Estamina justa:** si la estamina es igual al costo, se acepta.
- **Intervalo mínimo (regla 6):** `minTicksBetweenMoves`. Si el último movimiento fue un dash, el intervalo es el mayor entre ese valor y `dashTicks`, para que un doble salto no pise un dash en curso.
- **Las cargas se recuperan** al tocar el suelo, entrar al agua o a la lava, trepar o montar.
- **Regla 2, élitros y vuelo:** con élitros equipados, saltar en el aire empieza a planear. Con permiso de vuelo, la segunda pulsación de Espacio activa el vuelo; Minecraft procesa eso después de que nuestro código lee la tecla. En ambos casos el doble salto se desactiva. El dash sigue disponible.
- **Regla 2, Phantom Ascent:** si el jugador tiene equipado el doble salto de Epic Fight y está en modo batalla (el único modo donde actúa), el nuestro se desactiva para que una pulsación no dispare dos saltos.
- **Regla 4, tiempo en el aire:** solo lo mide el cliente. El servidor no puede medirlo con precisión y no lo aplica.
- **Dash en el suelo (D-033):** un dash es "en el suelo" si el jugador está en el suelo al pedirlo. No gasta carga ni cuenta para `maxAirDashes`, así que después se puede saltar y hacer un dash en el aire. Su recarga (`groundDashCooldownTicks`) se cuenta desde el último dash de cualquier tipo; el servidor descuenta `serverTimingSlack`, sin bajar de 0. Cuesta `airDashCost` y abre la misma ventana de invulnerabilidad.
- **Regla 5:** no se puede cancelar un ataque con un dash. Es intencional (ver anti-metas). Al revés tampoco: si el jugador empieza una acción de Epic Fight durante un dash, el dash termina y la invulnerabilidad se cierra.

### 7.3 Valores iniciales

Todos configurables en la configuración de servidor, que se sincroniza a los clientes.

| Parámetro | Valor | Rango | Nota |
|---|---|---|---|
| `requireBattleMode` | `false` | | |
| `maxAirJumps` | 1 | 0–3 | 0 desactiva el doble salto |
| `maxAirDashes` | 1 | 0–3 | 0 desactiva el dash en el aire; el dash en el suelo no usa cargas (D-033) |
| `minTicksBetweenMoves` | 4 | 0–40 | |
| `minAirTicks` | 3 | 0–10 | Solo doble salto, solo en el cliente. 0 lo desactiva |
| `serverTimingSlack` | 2 | 0–10 | Ticks de tolerancia del servidor en la regla 6 |
| `doubleJumpCost` | 2.0 | 0–100 | La estamina máxima por defecto es 15 |
| `dashCost` | 1.5 | 0–100 | Costo de todo dash, en el suelo o en el aire (D-033). Era `airDashCost`, 3.0, hasta D-076 |
| `doubleJumpVelocity` | 0.42 | 0.2–1.0 | Igual que un salto normal |
| `dashSpeed` | 0.8 bloques/tick | 0.2–2.0 | |
| `dashTicks` | 6 | 1–10 | Duración del impulso sostenido. Era 4 (D-034) |
| `dashExitSpeed` | 0.25 bloques/tick | 0–1.0 | Velocidad horizontal máxima al terminar |
| `dashIFrameTicks` | 8 | 0–20 | 0,4 segundos. Era 6 (D-034) |
| `airResponsiveness` | 0.5 | 0–1.0 | Fracción del camino hacia la velocidad objetivo que el control aéreo recorre cada tick: con 0.5, unas tres cuartas partes en 2 ticks. 0 lo desactiva. Reemplaza a `airControlBoost` (0.015) y `airControlMaxSpeed` (0.35) (D-036, 7.8) |
| `groundDashCooldownTicks` | 15 | 0–40 | Mínimo entre dos dashes empezados en el suelo, contado desde el último dash de cualquier tipo, unos 0,75 s. Era 10: con 8 ticks de invulnerabilidad el jugador quedaba invulnerable casi todo el tiempo (D-033) |

Valores de cliente (`doomforge-client.toml`, sección `movement`, preferencias del jugador, no ajustes de servidor): `responsiveGroundMovement` y `responsiveAirMovement`, las dos `true` por defecto (D-035, D-036, 7.8).

### 7.4 Cómo fluye un movimiento

1. El cliente detecta la pulsación y evalúa las reglas con su copia del estado.
2. Si pasan: aplica el movimiento de inmediato, descuenta la carga en su copia, pone en cero su propia distancia de caída, reproduce el sonido y envía la petición al servidor. La petición lleva el número de vuelo del cliente (cuántas veces ha despegado).
3. El servidor evalúa las mismas reglas con su propio estado, con dos tolerancias:
   - **Tiempo:** en la regla 6 descuenta `serverTimingSlack` ticks. Las peticiones llegan con retraso variable y un cliente honesto no debe ser rechazado por eso.
   - **Aterrizajes:** el servidor no puede perderse un aterrizaje. Además de revisar cada tick si el jugador está en el suelo, recupera las cargas cuando NeoForge le avisa de una caída (`LivingFallEvent`), que se dispara al procesar el paquete de movimiento que aterriza.
4. **Si acepta:** cobra estamina, registra la carga, reinicia la distancia de caída, abre la ventana de invulnerabilidad si es un dash, y emite sonido y partículas para los demás jugadores.
5. **Si rechaza:** le responde al cliente con el motivo, el número de vuelo que recibió y **las cargas usadas según el servidor**. Si el cliente sigue en ese mismo vuelo, mezcla sus cargas con las del servidor usando el máximo; si ya aterrizó, ignora la respuesta. Si hay un dash en curso, termina en ese momento. El movimiento ya aplicado no se deshace (lo decide el cliente), pero un movimiento rechazado no reinicia la caída en el servidor ni da invulnerabilidad.

> Nota (D-030): el cliente mezcla las cargas con el máximo y no las reemplaza; un rechazo nunca devuelve un movimiento.

Por qué el rechazo corrige en vez de devolver la carga: si el servidor dice "no te quedan cargas" y el cliente se la devuelve, el cliente puede repetir el movimiento gratis una y otra vez hasta aterrizar.

### 7.5 Invulnerabilidad del dash

Usa el mismo filtro de daño que el esquive de Epic Fight (el validador `DODGEABLE_SOURCE_VALIDATOR` de su `DodgeAnimation`; leído en el código). No copia que su esquive deje pasar todos los proyectiles: un proyectil sin dueño (de un dispensador) sí golpea durante el dash.

- Dura `dashIFrameTicks` ticks de juego desde que el servidor acepta el dash, contando el último.
- Bloquea el daño solo si **todas** estas condiciones se cumplen:
  - la fuente tiene una entidad causante (un golpe o un proyectil con dueño);
  - no es explosión;
  - no es daño mágico;
  - no ignora armadura;
  - no ignora invulnerabilidad;
  - no tiene la etiqueta `epicfight:bypass_dodge`. La Etapa 2 usará esa etiqueta para los ataques inesquivables.
- No bloquea si el jugador tiene el movimiento bloqueado por Epic Fight (empezó un ataque durante el dash).
- Caída, fuego, ahogo y vacío no tienen entidad causante, así que nunca se bloquean.
- Para jugadores con parche de Epic Fight el golpe cuenta como fallado (`MISSED`) para el atacante, igual que con su esquive.

### 7.6 Dirección del dash

- Sale hacia la dirección de movimiento presionada, relativa a la cámara.
- Sin dirección presionada, sale hacia el frente.
- Con la cámara de tercera persona de Epic Fight activa, "el frente" es el de la cámara, no el del cuerpo. Esa cámara depende de una opción de cliente de Epic Fight (`camera_mode`), no del modo batalla.
- El control aéreo y el movimiento ágil en el suelo (7.8, D-035, D-036) no usan esta dirección: usan la misma que Minecraft usará ese tick (el giro del cuerpo y la entrada ya modificada por Epic Fight), para no empujar hacia un lado distinto del que Minecraft mueve.

### 7.7 Lo que la Etapa 1 no incluye

- Animaciones de doble salto y dash. Se usan sonido y partículas. Motivo: reutilizar las de Epic Fight trae bloqueos de movimiento y desplazamientos que hay que desarmar, y crear las propias requiere Blender.
- ~~Dash en el suelo. Epic Fight ya tiene su esquive terrestre.~~ Incluido desde el 2026-12-20 a pedido del dueño (D-033).
- ~~Cambios al movimiento en el suelo (aceleración, frenado).~~ Incluido desde el 2026-12-20 a pedido del dueño (D-035, 7.8).
- Cancelar ataques con dash.

### 7.8 Movimiento ágil

Pedido por el dueño el 2026-12-20 (D-035, D-036): al apretar WASD el personaje tardaba en arrancar y resbalaba al soltar. Es la inercia de Minecraft: en el suelo, cada tick la velocidad se multiplica por unos 0,546 y la entrada suma una aceleración pequeña, así que tarda 4 o 5 ticks en llegar a la velocidad máxima.

Todo ocurre en el cliente, como el movimiento normal de Minecraft. El servidor no cambia. Las velocidades no superan las de Minecraft, así que no salta su aviso de "moved too quickly". Dos opciones de cliente (`doomforge-client.toml`, sección `movement`) lo apagan: `responsiveGroundMovement` y `responsiveAirMovement`, las dos activas por defecto.

**Suelo (D-035).** Minecraft hace cada tick `v' = (v + a) * f`, con `f = fricción del bloque * 0.91` y `a` la aceleración de la entrada (`moveRelative`). La velocidad converge a `v* = a * f / (1 - f)`. Antes de que Minecraft mueva al jugador, el mod pone la velocidad horizontal:

- con entrada, en `v*`: ese mismo tick avanza a la velocidad máxima de Minecraft (`|a| / (1 - f)`) y, tras el rozamiento, la velocidad sigue en `v*`;
- sin entrada, en 0: se detiene en el acto.

`a` se calcula igual que Minecraft ese tick: incluye agacharse, usar un objeto (arco, comida: x0,2), correr, pociones y atributos de Epic Fight. La velocidad vertical nunca se toca, así que el salto (y el impulso de saltar corriendo) es el de Minecraft.

No se aplica, y queda el comportamiento de Minecraft:

- en un bloque con fricción distinta de 0,6 (hielo, slime) o factor de velocidad distinto de 1 (arena de almas, miel), o atascado en un bloque (telaraña, arbusto de bayas, nieve polvo);
- con retroceso de un golpe (`hurtTime > 0`);
- si la velocidad horizontal supera 1,5 veces la de régimen con entrada completa: cargas de viento, explosiones, la salida de un dash;
- si la velocidad vertical apunta hacia arriba (en el suelo vale unos -0,078; el salto propio llega después): una carga de viento o una explosión que lanza sobre todo hacia arriba conserva su parte horizontal;
- durante un dash de DoomForge o con el movimiento bloqueado por Epic Fight (un ataque);
- en fluido, trepando, montado, volando, planeando o en espectador.

Costo aceptado: en suelo normal se pierden los empujones pequeños de mobs y otras entidades (el paso siguiente los reemplaza por `v*` o por 0). Ver D-035.

**Aire (D-036, modifica D-022).** Con entrada y las mismas condiciones de siempre (en el aire, sin dash, sin bloqueos, puerta del modo batalla), y sin retroceso de un golpe:

- Velocidad objetivo `T`: la dirección de la entrada por la velocidad máxima que tendría en suelo normal con esa entrada (caminar o correr), menos la aceleración que Minecraft ya suma en el aire ese tick, para que la distancia por tick en el aire sea la del suelo.
- Si la velocidad horizontal no pasa de `T`: se acerca a `T` en la fracción `airResponsiveness` (0,5) cada tick.
- Si la pasa (impulso de saltar corriendo, salida de un dash): nunca suma velocidad. Con la entrada a 90° o menos del movimiento, gira la dirección hacia la entrada en la misma fracción, conservando la rapidez. Si la entrada apunta en contra (S, S+A, S+D), mezcla ese giro con el acercamiento directo a `T` en la dirección de la entrada (el mismo de la línea anterior), con peso `-cos` del ángulo entre la entrada y el movimiento: con S frena a lo largo del movimiento aunque la entrada no sea exactamente opuesta, y a 90° no hay salto.
- Sin entrada: Minecraft (inercia y rozamiento del aire), como antes.

## 8. Etapa 2: enemigos duelistas

Diseño a nivel de enfoque. Tendrá su propia revisión de diseño y su propio plan cuando llegue.

**Qué son:** tipos de enemigo propios del mod, humanoides, que aparecen sobre todo en la Bruma.

**Qué hacen:**

- **Esquivan** cuando el jugador empieza a atacar, con probabilidad y tiempo de recarga.
- **Guardan** de frente. Cada golpe bloqueado baja su medidor de postura. En cero quedan aturdidos (rotura de guardia).
- **Hacen parry** en una ventana corta y contraatacan.
- **Anuncian** sus ataques con una preparación larga, sonido y un destello.
- **Castigan** cuando el jugador está en la recuperación de un ataque o usando un objeto.
- **Ataques imbloqueables o inesquivables**, con una señal distinta.

**Cómo, según la investigación:**

- Una clase propia que extiende la de mobs humanoides de Epic Fight y sobreescribe el punto donde se resuelve cada golpe recibido. Epic Fight ya permite devolver "bloqueado" o "fallado".
- Las reacciones se deciden en el tick del parche del mob, no en las metas de IA de Minecraft (que corren un tick sí y uno no).
- La fase del ataque del jugador se lee del estado de Epic Fight: 1 preparación, 2 golpe, 3 recuperación.
- Guardia y postura usan datos sincronizados propios. No se reutiliza el "escudo de aturdimiento" de Epic Fight, porque trae efectos secundarios.
- Para la primera versión, los ataques anunciados reutilizan archivos de animación de Epic Fight con tiempos distintos, referenciados en tiempo de ejecución.
- Para mobs de Minecraft (zombi, esqueleto) se prefiere añadir comportamiento con eventos globales en vez de reemplazar su parche, y siempre como opción configurable.

**Límites conocidos:**

- Reaccionar a armas rápidas es poco fiable: una espada conecta en 0,1 a 0,2 segundos. La defensa tiene que ser anticipada o probabilística.
- Un mob en medio de su propio ataque no puede defenderse.
- Si el jugador pelea en modo normal (sin animaciones de Epic Fight), la detección por fase puede no funcionar. Está sin verificar.
- Los mobs con cerebro (piglins) quedan para después.

**Referencia:** el complemento Indestructible (GPL-3.0, rama 1.18) implementa guardia, parry y postura para mobs de esta forma.

## 9. Etapa 3: la Bruma

Diseño a nivel de enfoque.

**Reglas del mundo (primera versión jugable):**

- Una posición está en la Bruma si la dimensión está habilitada, **y** está dentro de una franja de altura configurada **o** en un bioma con la etiqueta `#doomforge:murky`, **y** no está dentro de la esfera de un Farol de guarda.
- **Temporizador por jugador.** Baja dentro de la Bruma y se recarga afuera. En cero, el jugador recibe daño (propuesta provisional; se decide al diseñar la Etapa 3). Morir lo reinicia. Salir del juego no lo recarga.
- **Farol de guarda.** Un bloque que crea una esfera segura. Se puede mejorar para ampliarla. Sigue protegiendo aunque su chunk no esté cargado.
- **Enemigos y botín.** Dentro aparecen duelistas y los mobs nacidos ahí son más fuertes. Los cofres y enemigos de la Bruma dan mejor botín. No aparecen mobs hostiles dentro de las esferas seguras.
- **Niebla.** Densa y de color propio, con transición suave en los bordes. Nunca más cerca de unos 12 a 16 bloques, para que los avisos de ataque se vean.

**Cómo, según la investigación:**

- La regla "¿está en la Bruma?" es una función pura compartida por cliente y servidor.
- La niebla usa los eventos de niebla de NeoForge. El evento de distancia tiene que cancelarse para que los valores se apliquen.
- El temporizador es un dato adjunto al jugador con sincronización incluida.
- Los faroles se guardan en un índice persistente por dimensión.
- Sin mixins, salvo que se quiera recolorear el cielo.

**Mod parecido que ya existe:** `Gustavaopere/Enshrouded` (NeoForge 1.21.1, código abierto, BSD-2-Clause) implementa niebla y altar, con compatibilidad opcional con Epic Fight.

**Decisión (D-011, 2026-12-20):** la Bruma es propia. Ese mod solo se lee como referencia. Razones: la Bruma es donde se juntan nuestros enemigos, botín y movilidad; en solitario no hace falta convivir con él; y su índice de faroles pierde la protección al descargarse el chunk, cosa que el nuestro evita desde el inicio. Si algún día se adapta código suyo, hay que conservar su aviso de copyright.

## 10. Etapa 4: primera persona

**Desde el primer día:** Epic Fight ya dibuja primera persona en modo batalla. Las cuatro etapas funcionan en ambas cámaras sin trabajo extra. La limitación es visual: en los ataques cuerpo a cuerpo se ven solo los brazos con la animación de tercera persona.

**Decisiones que valen para todas las etapas:**

- **Las ventanas de parry y esquive son iguales en ambas cámaras.** La cámara es un dato del cliente; el servidor no la conoce, y diferenciarlas sería explotable.
- **La legibilidad no puede depender de ver al enemigo.** Todo ataque enemigo se anuncia también con sonido posicional.
- La dirección de los movimientos se toma de la cámara, no del cuerpo.

**Trabajo propio de la Etapa 4:**

- Indicador en el borde de la pantalla para ataques que vienen de fuera del campo de visión.
- Archivos de punto de vista para las animaciones propias del mod.
- Opciones de comodidad: intensidad del movimiento de cámara, sin giro lateral.
- Una prueba corta para ver si un ajuste de punto de vista solo con datos mejora los ataques cuerpo a cuerpo.

**Límite:** una cámara anclada a la cabeza del modelo es cara y frágil. Se recomienda como compatibilidad con complementos existentes, no como desarrollo propio.

## 11. Pruebas

| Nivel | Qué cubre | Cómo |
|---|---|---|
| Unitarias | Reglas, matemática de dash, invulnerabilidad, predicción | JUnit 5 sobre `core/`, sin arrancar Minecraft. `gradlew test` |
| Arranque de servidor | Que no se carguen clases de cliente en el servidor | `gradlew runServer` debe llegar a "Done" |
| Manual en juego | Sensación, cámaras, efectos | Lista de comprobación en el plan. La ejecuta una persona |
| Dos clientes | Que otros jugadores vean efectos y que la invulnerabilidad funcione | Servidor dedicado local |

Lo que **no** se automatiza en la Etapa 1: pruebas con el entorno de Minecraft cargado (`unitTest` de ModDevGradle y GameTest). No está verificado que Epic Fight cargue dentro de ese entorno.

## 12. Riesgos

| Riesgo | Efecto | Mitigación |
|---|---|---|
| Las firmas de Epic Fight no coinciden con lo investigado | El puente no compila | La primera tarea que lo toca las confirma contra el `-sources.jar` |
| Clases de cliente referenciadas desde código común | El servidor dedicado no arranca | Regla de arquitectura 4 y prueba de arranque |
| El dash se siente mal con latencia | El jugador ve correcciones de posición | Nuestro código de servidor no mueve al jugador. Minecraft sí lo devuelve si el dash choca con un bloque que el servidor ve distinto; se prueba en servidor dedicado contra paredes |
| El servidor se pierde un aterrizaje o un rechazo llega tarde | Rechazos `NO_CHARGES` o `TOO_SOON` a un cliente honesto | Tolerancia de tiempo, aterrizaje por `LivingFallEvent`, rechazo que corrige con número de vuelo (7.4). Prueba manual de saltos encadenados |
| La estamina de Epic Fight no se recarga fuera del modo batalla | La movilidad en modo normal agota la barra para siempre | Se comprueba en la Tarea 4 del plan antes de construir encima. Si falla, el dueño elige entre recarga propia o `requireBattleMode = true` por defecto |
| Un cliente modificado se mueve sin gastar estamina | Trampa | Aceptado como no-meta |
| La ruta del proyecto tiene un espacio (`mod minecraft`) | Alguna herramienta de Gradle puede fallar | Si la primera compilación falla por la ruta, mover el proyecto a una carpeta sin espacios |
| La línea 1.21.1 de Epic Fight no recibe arreglos | Errores permanentes | Rodearlos en el mod; documentarlos en `docs/context/epicfight-integration.md` |
| El ecosistema migra a Minecraft 26.x | El mod queda en una versión vieja | Aceptado. El núcleo puro y el puente único facilitan un port |
| Licencia | Publicar con una licencia incompatible | Código GPL-3.0-or-later; ningún recurso de Epic Fight en el jar |

## 13. Decisiones tomadas por el asistente

El dueño del proyecto pidió el plan sin responder las últimas preguntas. Estas decisiones las tomó el asistente y están abiertas a corrección. El registro completo, con su estado, está en `docs/context/decisions.md`; los identificadores D-xxx apuntan ahí.

| ID | Decisión | Razón | Costo de cambiarla después |
|---|---|---|---|
| D-008 | Nombre DoomForge, identificador `doomforge` | Elegido por el dueño el 2026-12-20 entre las alternativas que el asistente propuso a "Doom" | **Alto** una vez que existan mundos guardados: no se cambia |
| D-006 | Orden: movilidad, enemigos, Bruma, primera persona | El combate depende del movimiento; los enemigos se diseñan contra ambos | Bajo |
| D-020 | La Bruma es el centro del mundo; el progreso es por habilidad y por equipo | Es la lectura más directa de lo conversado | Medio. Se revisa al diseñar la Etapa 3 |
| D-007 | Movilidad como sistema propio (enfoque A) | Sección 5 | Medio |
| D-013 | La movilidad funciona también fuera del modo batalla | El pedido original era mejorar el movimiento en general | Bajo (es una opción de configuración) |
| D-014 | No se cancelan ataques con dash, ni se ataca con invulnerabilidad de dash | Protege el balance del combate | Bajo |
| D-009 | Licencia GPL-3.0-or-later | Extenderemos clases de Epic Fight, que es GPL-3.0. No es asesoría legal | Medio |
| D-017 | Documentación en español; código, identificadores y commits en inglés | El dueño lee español; el ecosistema de modding es en inglés | Bajo |
| D-010 | Nombres propios: "la Bruma", "Farol de guarda", "duelista" | Evita usar nombres de un juego existente | Bajo |
| D-019 | Tecla de dash por defecto: V. **Reemplazada por D-032** (Ctrl izquierdo, decisión del dueño) | Alt izquierdo provoca un esquive terrestre extra al aterrizar en modo batalla (7.1) | Bajo |
| D-021 | El doble salto exige 3 ticks en el aire | Evita gastarlo al bajar escaleras o caer de un borde | Bajo (configurable) |
| D-022 | El control aéreo no aumenta la velocidad. **Modificada por D-036** (llega a la velocidad de caminar o correr, nunca a más; pedido del dueño) | El dueño pidió agilidad, no velocidad; más velocidad gratis rompe distancias de combate | Bajo |
| D-023 | Invulnerabilidad del dash igual al esquive de Epic Fight | El diseño lo pedía y deja libres los ataques inesquivables de la Etapa 2 | Bajo |

**Respondidas por el dueño el 2026-12-20:**

- D-024: se juega en solitario. Las ventanas de parry de la Etapa 2 se ajustan para un jugador; el mod sigue funcionando en servidor dedicado.
- D-011: el dueño delegó la decisión. La Bruma es propia; el mod existente solo se lee como referencia (sección 9).
- D-026: la hechicería tecnológica entra al backlog, con poderes y nombres propios (sección 15).

- D-008: nombre DoomForge (`doomforge`). El dueño propuso primero "Doom"; ver la nota en `docs/context/decisions.md`.

## 14. Lo que queda a quien construye

- Los cuerpos de los métodos. El plan fija nombres, firmas, valores y pruebas.
- Confirmar contra el `-sources.jar` cada llamada a Epic Fight.
- El aspecto exacto de partículas y de la barra de estamina, dentro de lo descrito.
- Sonidos: en la Etapa 1 se usan sonidos de Minecraft.

## 15. Backlog: hechicería tecnológica (D-026)

Idea del dueño del 2026-12-20: poderes que mezclan magia y ciencia. Se toma el género, no un personaje: nada de nombres, aspecto, armadura ni poderes concretos de Marvel ni de otra franquicia.

Borrador para la sesión de diseño que tendrá antes de su plan:

- **Equipo:** un guantelete-foco (circuitos y runas) y una armadura con un núcleo de energía que se mejora.
- **Poderes que encajan con lo ya diseñado:**
  - Disparo de energía: ataque a distancia que los duelistas pueden esquivar.
  - Égida: escudo de fuerza breve que desvía proyectiles; un parry a distancia.
  - Paso de fase: teletransporte corto que reemplaza o mejora el dash aéreo.
  - Constructos: invocaciones temporales que pelean a tu lado.
  - Faro arcano: mejora del Farol de guarda que amplía la zona segura en la Bruma.
- **Preguntas para su diseño:** ¿energía propia o la estamina de Epic Fight?; ¿cómo se consigue el equipo (botín de la Bruma, fabricación)?; ¿va antes o después de la primera persona?

Encaja mejor después de la Etapa 2: los poderes necesitan enemigos que reaccionen a ellos.
