# La primera versión: plan

> **Para agentes:** cada tarea la hace un agente en su propia copia del repositorio. El asistente principal une las ramas, juega todo junto y encarga la revisión.

**Meta:** un mod con principio, camino y final, según `docs/superpowers/specs/2026-12-25-primera-version-design.md` (D-064).

**Arquitectura:** un paquete por parte (`foe`, `grave`, `progress`, `murk`, `ruin`, `rival`, `bestiary`, `deep`), cada uno con su `core` puro, su `client` y una clase `XModule.register(modBus)` que ya llama `DoomForge`. Las partes solo se hablan por los contratos de abajo.

**Diseños:** el de arriba manda sobre lo nuevo; `2026-12-25-peleas-design.md` ("peleas") sobre guardia, avisos, turnos, lápida y rivales; `2026-12-21-combate-propio-design.md` y `2026-12-20-etapa-2-design.md` sobre crítico y Filo arcano. Base técnica leída: `docs/context/research/2026-12-25-peleas-base-tecnica.md`.

## Reglas para todas las tareas

- Las de `AGENTS.md`. En especial: `core` puro y con pruebas primero; código de cliente solo en paquetes `client`; sin mixins (se puede ampliar el access transformer); cada llamada a Minecraft se confirma en las fuentes; nada copiado de otros juegos o mods.
- Cada parte escribe solo en su paquete, su clase de configuración (`config/XConfig`), sus escenas (`XScenes`) y sus recursos. Fuera de eso, el cambio más chico posible.
- El registro va en `XModule`, nunca en `DoomForge`.
- Textos en `en_us.json` y `es_es.json`, los dos completos.
- Las texturas son originales y las genera un programa en `tools/art/<parte>.py` (Python con PIL), que se guarda en el repositorio.
- Un mundo viejo tiene que abrir: datos guardados con lectura tolerante.
- Un agente no acepta el EULA ni corre `runServer`: eso lo hace el asistente principal al unir.

## Contratos

| Quién lo da | Qué | Quién lo usa |
|---|---|---|
| `progress` | `Abilities.has(Player, Ability)`; hoy responde siempre sí | movilidad, combate, magia |
| `progress` | `Progress.award(ServerPlayer, EmberSource)`, `grantSeal`, `hasSeal` | corazón, rivales, guardianes, final |
| `progress` | bloque `doomforge:forge`, propiedad booleana `lit` | ruinas, mazmorra |
| `foe` | `Stagger.apply(LivingEntity, int)`, `Stagger.active` | combate, rivales, mobs |
| `foe` | `ReactsToBlows` | `combate` le pregunta antes de cada daño del jugador; lo implementan rivales, mobs y jefes |
| `foe` | golpe de tres fases y su aviso en el cliente, reutilizable por mobs propios | rivales, mobs, jefes |
| `combate` | `ParryRule` y la llamada `onParried(ServerPlayer)` a quien fue parado | rivales, mobs, jefes |
| `murk` | `Murk.at`, `clear`, `restore`, `turnGolden`, `golden`; bloque `doomforge:murk_heart` | fragua, estructuras, mobs, final |
| `ruin` | bloque `doomforge:ember_trap` (Rescoldo), con la lista de mobs en sus datos | estructuras y mazmorra |

**Identificadores de mobs:** `cinderling` (Cenizo), `stalker` (Acechante), `slag_sentinel` (Centinela de escoria), `lantern_wraith` (Ánima del farol), `rune_knight`, `renegade_arcanist`, `oren`, `ysra`, `gorm`, `vhal`.

**Identificadores de estructuras:** `fallen_forge`, `fallen_bastion`, `veiled_tower`, `sunken_foundry`, `heart_hollow`.

## Tanda 1

### 1. Enemigos que avisan (`foe`)
Peleas, secciones 7 y 8 enteras. Golpe puro (`StrikeCycle`: preparación, impacto, recuperación, corte), turnos puros (`GroupTurns`), aturdido (`Stagger`), portero que corre antes que las metas del mob, aviso en el cliente por mob, silueta y arco fuera de la vista. La parte de aviso y ciclo tiene que servir a un mob propio sin copiar código.
Escenas: un aviso por cada mob de la tabla, dash que esquiva, aturdido, grupo de cinco zombis con dos turnos, bebé, daño a aldeano.

### 2. Guardia, parry y crítico (`combat`)
Peleas, secciones 5 y 6, y las reglas base que cita. Guardia, parry, racha, crítico, animaciones de cuerpo y primera persona, sonidos, medidor. Nodos `FIRM_GUARD`, `STEADY_PULSE`, `DEEP_FINISH`. Toda herida que hace el jugador, de espada o magia, pregunta antes a `ReactsToBlows`. Arregla lo pendiente de la estamina con retraso de red.
Escenas: cada caso de la tabla de guardia, parry a tiempo y tarde, crítico tras tres golpes, guardia que corta el combo, excepciones del clic derecho.

### 3. Movimiento (`mobility`)
Diseño, sección 6, menos la picada. Salto de pared, manto de ceniza, impulso y cámara detrás del hombro. Pide `DOUBLE_JUMP`, `AIR_DASH`, `WALL_JUMP`, `ASH_GLIDE`.
Escenas: cada movimiento visto de lado, encadenado completo, rechazo sin habilidad, cámara contra una pared.

### 4. Árbol, fragua, frasco y temple (`progress`)
Diseño, secciones 7 y 8 menos Filo arcano y armas de guardián; Ascua guía (sección 3.1). Datos que sobreviven a la muerte, compras en el servidor, pantalla de la fragua con pestañas, tecla K, botones de creativo.
Escenas: encender, descansar, comprar, volver a fundir, pantalla en dos tamaños, frasco entero y cortado, templar, viajar, creativo.

### 5. La Bruma (`murk`)
Diseño, sección 9, menos la hondonada y los mobs. Campo puro, aliento, niebla de cliente, farol, corazón con sus oleadas, dorado.
Escenas: borde, dentro, subir para salir, farol, corazón roto, aliento agotado, dorada.

### 6. Lápida y mapa (`grave`)
Peleas, sección 9; diseño, sección 14. El mapa muestra marcas que otras partes le dan por una interfaz chica (`MapMarks`).
Escenas: morir con equipo, recoger, morir dos veces, en lava, en el vacío, inventario lleno, mapa en tres modos.

## Tanda 2

### 7. Picada, Filo arcano y armas (`combat`, `sorcery`, `gear`)
### 8. Mobs de la Bruma (`bestiary`), diseño, sección 10
### 9. Caballero, Arcanista y revancha (`rival`), peleas, sección 10
### 10. Ruinas (`ruin`): Rescoldo, estelas, fragua caída, bastión, torre, hondonada; diseño, sección 11
### 11. Fundición hundida (`ruin`): trazado puro, piezas, trampas, crisoles; diseño, sección 11

## Tanda 3

### 12. Los tres guardianes (`rival`), diseño, sección 12
### 13. La Fragua Honda, Vhal y el final (`deep`), diseño, sección 13
### 14. Marcas del mapa, chispa guía y logros, que atan todo; diseño, secciones 3, 14 y 15

## Cierre

### 15. Partida entera, mundo viejo y servidor dedicado
### 16. Revisión por agentes que no lo construyeron, y arreglos
### 17. Documentos, bitácora y lista de pruebas del dueño

## Lo que más puede fallar

- Dos partes que escuchan el mismo daño o el mismo clic y se pisan.
- Un mundo viejo, o un jugador que muere, que pierde ascuas, sellos o su lápida.
- La Bruma distinta en el servidor y en el cliente.
- Una estructura que no aparece o queda enterrada, flotando o inundada.
- Quedar encerrado en la sala final, o vencer a Vhal y no recibir el final.
- Avisos que no se ven con niebla, de noche o fuera de la pantalla.
