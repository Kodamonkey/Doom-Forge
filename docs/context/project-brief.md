# Resumen del proyecto

## En una frase

**DoomForge** es un complemento de Epic Fight para Minecraft 1.21.1 donde el mundo tiene zonas de niebla corrupta, y dentro viven enemigos que pelean como el jugador.

## Por qué existe

El dueño del proyecto quiere que pelear en Minecraft se sienta como un RPG de acción:

- El movimiento normal es tosco. Quiere un personaje ágil.
- El combate con espada es aburrido. Quiere parry, bloqueos, golpes especiales y fluidez.
- Los enemigos deben estar a la altura, para que el jugador mejore con práctica frente a enemigos más letales.

Decidió construir sobre mods existentes y entrar donde ellos no han llegado.

## El corazón

**Peleas estilo souls que se ganan por habilidad** (D-052, palabras del dueño en `decisions.md`). El jugador supera mobs difíciles, rápidos e inteligentes porque se mueve, lee, hace parry y encadena espada y magia sin cortes. Todo lo demás (equipo, hechizos, niebla) existe para servir a esas peleas.

## Los cuatro pilares

| Pilar | Qué aporta | Qué había ya |
|---|---|---|
| **Movilidad** | Doble salto, dash aéreo y control en el aire, cobrados a la estamina de Epic Fight | ParCool ya cobra estamina de Epic Fight por sus acciones de parkour, y existe un complemento oficial que los une. Epic Fight trae un doble salto propio con tiempo de recarga y un esquive solo en el suelo. No se encontró un dash aéreo ni un doble salto pagado con estamina para Epic Fight en NeoForge 1.21.1 |
| **Enemigos duelistas** | Mobs que esquivan, guardan, hacen parry, anuncian sus golpes y castigan | Epic Fight no trae defensa para mobs. Los complementos que la añaden en 1.21.1 son cerrados |
| **La Bruma** | Zonas de niebla con temporizador, enemigos duros, mejor botín y un bloque que crea zona segura | Existe un mod de código abierto con una mecánica parecida. La nuestra es propia; ese mod solo se lee como referencia (D-011) |
| **Dos cámaras** | Todo jugable en primera y tercera persona | Epic Fight ya dibuja primera persona, con limitaciones visuales |

## Cómo se juega

- **Afuera de la Bruma:** Minecraft normal. Construyes y te preparas.
- **Adentro:** el tiempo es limitado. Están los enemigos difíciles y el mejor botín.
- **Una sola barra de estamina** paga la movilidad y el combate. Cada acción cuenta.
- **Ganas porque mejoras tú**, no solo tu equipo.

## Para quién

Jugadores de Minecraft Java que ya usan o quieren usar Epic Fight y buscan combate exigente. El mod debe funcionar en solitario y en servidor.

## Qué no es

- No reemplaza el combate de Epic Fight.
- No es un sistema anti-trampas.
- No es un mod de construcción de base ni NPCs. Eso queda para después de las cuatro etapas. (El árbol de habilidades estaba en esta lista; el dueño lo pidió el 2026-12-24, D-061.)
- No usa nombres, arte ni contenido de juegos existentes.

## Glosario

| Término | Significado |
|---|---|
| **Epic Fight** | Mod del que dependemos. Aporta estamina, animaciones de combate, guardia, parry y esquive. Identificador `epicfight` |
| **Complemento (addon)** | Un mod que necesita otro mod para funcionar |
| **Modo batalla / modo normal** | Epic Fight tiene dos modos por jugador. En modo batalla usa sus animaciones y combate; en modo normal ("vanilla" o "minería") el jugador se comporta como en Minecraft. Se cambia con R |
| **Parche (patch)** | El objeto que Epic Fight adjunta a cada entidad para guardar su estado de combate |
| **Puente** | Nuestro paquete `compat/epicfight`, el único que habla con Epic Fight |
| **Núcleo puro** | Código de reglas sin dependencias de Minecraft, que se prueba sin abrir el juego |
| **La Bruma** | Nuestra zona de niebla corrupta. En código: `murk` |
| **Farol de guarda** | Bloque que crea una esfera segura dentro de la Bruma. En código: `WardLantern` |
| **Duelista** | Enemigo humanoide del mod que usa las mecánicas del jugador. En código: `duelist` |
| **Cargas** | Cuántos dobles saltos y dashes quedan antes de tocar el suelo |
| **Invulnerabilidad (i-frames)** | Instante en que los ataques no hacen daño |
| **Anunciar (telegraph)** | Avisar un ataque con una preparación visible o audible |
| **Postura** | Medidor que baja al bloquear. En cero, el que guarda queda aturdido |
| **Predicción** | El cliente aplica el movimiento de inmediato y el servidor lo confirma después |
| **NeoForge** | El cargador de mods que usamos |
| **ModDevGradle** | El plugin de Gradle que arma el entorno de desarrollo de NeoForge |
| **Mixin** | Técnica para modificar el código de Minecraft directamente. La evitamos |

## Dónde seguir

- Diseño completo: `docs/superpowers/specs/2026-12-19-doomforge-design.md`
- Estado y próximos pasos: `roadmap.md`
