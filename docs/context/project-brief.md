# Resumen del proyecto

## En una frase

**DoomForge** es un mod de Minecraft 1.21.1 con peleas estilo souls que se ganan con movimiento, espada y magia. Más adelante, el mundo tendrá zonas de niebla corrupta con enemigos que pelean como el jugador.

## Por qué existe

El dueño del proyecto quiere que pelear en Minecraft se sienta como un RPG de acción:

- El movimiento normal es tosco. Quiere un personaje ágil.
- El combate con espada es aburrido. Quiere parry, bloqueos, golpes especiales y fluidez.
- Los enemigos deben estar a la altura, para que el jugador mejore con práctica frente a enemigos más letales.

Empezó construyendo sobre otro mod de combate, Epic Fight. Desde la D-063 todo es propio.

## El corazón

**Peleas estilo souls que se ganan por habilidad** (D-052, palabras del dueño en `decisions.md`). El jugador supera mobs difíciles, rápidos e inteligentes porque se mueve, lee, hace parry y encadena espada y magia sin cortes. Todo lo demás (equipo, hechizos, niebla) existe para servir a esas peleas.

## Los cuatro pilares

| Pilar | Qué aporta | Estado |
|---|---|---|
| **Movilidad** | Doble salto, dash aéreo y control en el aire, cobrados a una estamina propia | Construido |
| **Enemigos duelistas** | Mobs que esquivan, guardan, hacen parry, anuncian sus golpes y castigan | Diseñado (`2026-12-25-peleas-design.md`) |
| **La Bruma** | Zonas de niebla con temporizador, enemigos duros, mejor botín y un bloque que crea zona segura | Sin empezar. Existe un mod de código abierto con una mecánica parecida; solo se lee como referencia (D-011) |
| **Dos cámaras** | Todo jugable en primera y tercera persona | Lo construido se ve en las dos; falta la cámara detrás del hombro |

## Cómo se juega

- **Afuera de la Bruma:** Minecraft normal. Construyes y te preparas.
- **Adentro:** el tiempo es limitado. Están los enemigos difíciles y el mejor botín.
- **Una sola barra de estamina** paga la movilidad y el combate. Cada acción cuenta.
- **Ganas porque mejoras tú**, no solo tu equipo.

## Para quién

Jugadores de Minecraft Java que buscan combate exigente. El mod debe funcionar en solitario y en servidor.

## Qué no es

- No es un sistema anti-trampas.
- No es un mod de construcción de base ni NPCs. Eso queda para después de las cuatro etapas. (El árbol de habilidades estaba en esta lista; el dueño lo pidió el 2026-12-24, D-061.)
- No usa nombres, arte ni contenido de juegos existentes.

## Glosario

| Término | Significado |
|---|---|
| **Estamina** | Lo que gastan el dash y el doble salto. Se recupera sola tras un segundo sin gastar. En código: `stamina` |
| **Esencia** | Lo que gastan los hechizos. Aparte de la estamina. En código: `essence` |
| **Epic Fight** | Mod de combate del que dependíamos hasta la D-063. Sale en los documentos viejos |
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
