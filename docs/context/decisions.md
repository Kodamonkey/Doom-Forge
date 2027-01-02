# Registro de decisiones

Cada entrada dice qué se decidió, por qué y quién lo decidió. No se borran entradas: si una decisión cambia, se marca como reemplazada y se enlaza la nueva.

**Quién:** "Dueño" es el dueño del proyecto. "Asistente" es una decisión que tomó un agente de IA y que el dueño todavía puede corregir.

**Estados:** Vigente · Por confirmar · Abierta · Modificada por D-xxx (sigue vigente con el cambio que indica) · Reemplazada por D-xxx

| ID | Fecha | Decisión | Quién | Estado |
|---|---|---|---|---|
| D-001 | 2026-12-19 | Construir sobre mods existentes en vez de desde cero | Dueño | Reemplazada por D-045 |
| D-002 | 2026-12-19 | Epic Fight como base | Dueño, con recomendación del asistente | Reemplazada por D-045 y D-063 |
| D-003 | 2026-12-19 | NeoForge y Minecraft 1.21.1 | Asistente | Vigente |
| D-004 | 2026-12-19 | Peleas jugables en primera y tercera persona | Dueño | Vigente |
| D-005 | 2026-12-19 | Una sola idea: niebla + enemigos + movilidad + dos cámaras | Dueño | Vigente |
| D-006 | 2026-12-19 | Orden de etapas: movilidad, enemigos, Bruma, primera persona | Asistente | Vigente |
| D-007 | 2026-12-19 | Movilidad como sistema propio con un puente a Epic Fight | Asistente | Modificada por D-063 (sigue siendo un sistema propio; ya no hay puente) |
| D-008 | 2026-12-20 | Nombre DoomForge, identificador `doomforge`, paquete `dev.doomforge` (reemplaza al provisional `murkfall`) | Dueño | Vigente |
| D-009 | 2026-12-19 | Licencia del código GPL-3.0-or-later | Asistente; confirmada por el dueño (2026-12-20) | Vigente |
| D-010 | 2026-12-19 | Nombres propios: "la Bruma", "Farol de guarda", "duelista" | Asistente | Vigente |
| D-011 | 2026-12-19 | La Bruma es propia; el mod de niebla existente solo se lee como referencia | Asistente, delegada por el dueño (2026-12-20) | Vigente |
| D-012 | 2026-12-19 | Ventanas de parry y esquive iguales en ambas cámaras | Asistente | Vigente |
| D-013 | 2026-12-19 | La movilidad funciona fuera del modo batalla | Asistente | Reemplazada por D-063 (ya no hay modo batalla) |
| D-014 | 2026-12-19 | No se cancelan ataques con dash, ni se ataca con invulnerabilidad de dash | Asistente | Reemplazada por D-046 (construido en el paso 1) |
| D-015 | 2026-12-19 | Sin animaciones en la Etapa 1 | Asistente | Vigente |
| D-016 | 2026-12-19 | Pruebas unitarias solo sobre el núcleo puro en la Etapa 1 | Asistente | Vigente |
| D-017 | 2026-12-19 | Documentación en español; código y commits en inglés | Asistente | Vigente |
| D-018 | 2026-12-19 | Un plan por etapa | Asistente | Vigente |
| D-019 | 2026-12-19 | Tecla de dash por defecto: V | Asistente | Reemplazada por D-032 |
| D-020 | 2026-12-19 | La Bruma es el centro del mundo; el progreso es por habilidad y por equipo | Asistente | Vigente |
| D-021 | 2026-12-19 | El doble salto exige 3 ticks en el aire | Asistente | Vigente |
| D-022 | 2026-12-19 | El control aéreo no aumenta la velocidad | Asistente | Modificada por D-036 |
| D-023 | 2026-12-19 | Invulnerabilidad del dash igual al esquive de Epic Fight | Asistente | Modificada por D-063 (mismos golpes excluidos, con etiqueta propia) |
| D-024 | 2026-12-20 | Se juega en solitario: el ajuste se hace para un jugador | Dueño | Vigente |
| D-025 | 2026-12-19 | El servidor valida con tolerancia y el rechazo corrige en vez de devolver | Asistente | Modificada por D-030 |
| D-026 | 2026-12-20 | Hechicería tecnológica (magia con ciencia) al backlog, con poderes y nombres propios | Dueño (idea), asistente (alcance) | Backlog |
| D-027 | 2026-12-20 | El plan de la Etapa 1 se ejecuta con un agente por tarea y revisión entre tareas | Dueño | Vigente |
| D-028 | 2026-12-20 | El manejador de red del cliente se registra como lambda, no como referencia a método | Asistente | Vigente |
| D-029 | 2026-12-20 | La Etapa 1 cierra como "Código terminado" hasta que pasen las pruebas del dueño en el juego | Asistente | Vigente |
| D-030 | 2026-12-20 | Un rechazo mezcla las cargas con el máximo y nunca devuelve un movimiento (modifica D-025) | Asistente | Vigente |
| D-031 | 2026-12-20 | El dash termina antes al aterrizar o al entrar en un fluido | Asistente | Modificada por D-033 |
| D-032 | 2026-12-20 | Tecla de dash por defecto: Ctrl izquierdo (reemplaza D-019) | Dueño | Vigente |
| D-033 | 2026-12-20 | El dash también funciona en el suelo, quieto o corriendo, sin carga aérea y con recarga de 15 ticks (era 10) | Dueño (pedido), asistente (números) | Vigente |
| D-034 | 2026-12-20 | Dash más largo: `dashTicks` 6 y `dashIFrameTicks` 8 | Asistente | Vigente |
| D-035 | 2026-12-20 | Movimiento ágil en el suelo: arranque y frenado instantáneos a la velocidad máxima de Minecraft | Dueño | Vigente |
| D-036 | 2026-12-20 | Control aéreo más rápido, hasta la velocidad de caminar o correr (`airResponsiveness` 0.5) | Dueño pide; asistente define los números | Vigente |
| D-037 | 2026-12-20 | La Etapa 2 pasa a ser "hechicería y duelistas": hechicería (2a), Filo arcano (2b), Caballero rúnico con el sistema de duelo (2c), Arcanista renegado (2d) y esquive en mobs de Minecraft (2e) (modifica D-026 y la sección 8 del diseño) | Dueño (alcance), asistente (partes y números) | Vigente; diseño aprobado el 2026-12-20 |
| D-038 | 2026-12-20 | Diseño de hechicería aprobado: magia que sale del jugador, sistema propio (no habilidades de Epic Fight), esencia propia, teclas V, B y N, flechas devueltas por la Égida pasan a ser del jugador | Dueño | Vigente |
| D-039 | 2026-12-20 | Los duelistas aparecen en todo el Overworld, de día y de noche, raros, nunca con luz de bloques ni en aldeas (antes: sobre todo en la Bruma) | Dueño (pedido), asistente (reglas) | Vigente; diseño aprobado el 2026-12-20 |
| D-040 | 2026-12-20 | Cada parte de la Etapa 2 tiene su propio plan, escrito justo antes de construirla | Asistente | Vigente |
| D-041 | 2026-12-21 | La Égida bloquea la magia de vanilla (`magic`, `indirect_magic`) que tiene origen, aunque esté en `bypasses_shield` | Asistente (coordinador) | Modificada por D-063 (etiquetas propias); pendiente de ver por el dueño |
| D-042 | 2026-12-21 | Las pruebas [Persona] de las Tareas 3 a 7 de la Parte 2a se entregan juntas al dueño después de la revisión final | Asistente (coordinador) | Vigente; pendiente de ver por el dueño |
| D-043 | 2026-12-21 | La Égida mide la dirección entre los centros de los cuerpos; el origen es el proyectil o, si no lo hay, quien causa el daño | Asistente (coordinador) | Vigente; pendiente de ver por el dueño |
| D-044 | 2026-12-21 | Proyectiles desviados por la Égida: flechas y tridentes conservan su regla de recogida; anzuelos y perlas no se desvían; pociones, escupitajo de llama y balas de shulker se destruyen | Asistente (coordinador) | Vigente; pendiente de ver por el dueño |
| D-045 | 2026-12-21 | DoomForge deja de depender de Epic Fight: reemplazo gradual por código y arte propios; imprescindibles los combos y moverse mientras pegas | Dueño | Vigente |
| D-046 | 2026-12-21 | Combate propio: Epic Fight callado mientras se reemplaza, sin modo batalla, combo con clic izquierdo, guardia y parry con el derecho, crítico ganado con racha, cámara detrás del hombro; Epic Fight se quita antes de la guardia y el parry; el ensayo del gesto se descarta | Dueño | Vigente; diseño `2026-12-21-combate-propio-design.md` aprobado el 2026-12-21 |
| D-047 | 2026-12-24 | Combo: el cliente avisa si volvió al primer golpe; perder el arma a mitad de golpe no salta su recuperación | Asistente | Vigente; pendiente de ver por el dueño |
| D-048 | 2026-12-24 | Combo: mascotas, aldeanos y animales pacíficos solo reciben el golpe si la mira les apunta | Asistente | Vigente; pendiente de ver por el dueño |
| D-049 | 2026-12-24 | Todo lo que se ve o se juega lo prueba el agente jugando (`runPlaytest`) | Dueño | Vigente; cuándo corre completa, cambiado por D-078 |
| D-050 | 2026-12-24 | Combate propio, paso 1: detalles que el diseño no fijaba | Asistente | Vigente; pendiente de ver por el dueño |
| D-051 | 2026-12-24 | Aprobado todo lo de cuerpo, dos hechizos y equipo, con los detalles delegados; se trabaja con varios agentes a la vez | Dueño | Vigente |
| D-052 | 2026-12-24 | El corazón del mod son las peleas estilo souls, ganadas con movilidad y habilidad; es la etapa que sigue | Dueño (la dirección); asistente (el orden) | Vigente; falta el diseño |
| D-053 | 2026-12-24 | Cuerpo: cómo camina, pega, hace dash y cae | Asistente (delegado, D-051) | Vigente |
| D-054 | 2026-12-24 | Mano con dedos y gestos de los hechizos | Asistente (delegado, D-051) | Vigente |
| D-055 | 2026-12-24 | Lejanía y Convergencia: reglas que el diseño no fijaba, y la tecla Y | Asistente (delegado, D-051) | Modificada por D-063 (la Y es solo de la Convergencia; caer ya no corta la Lejanía) |
| D-056 | 2026-12-24 | Vesperita, clases de arma y esencia por armadura | Asistente (delegado, D-051) | Vigente |
| D-057 | 2026-12-24 | Qué corta a qué entre espada, magia y movimiento | Asistente (delegado, D-051) | Vigente; pendiente de ver por el dueño |
| D-058 | 2026-12-24 | Todos los enemigos se leen; los rivales duros son pocos y nuevos | Dueño | Vigente; el diseño de las peleas está en conversación |
| D-059 | 2026-12-24 | El rival que te mata te espera ahí, con la vida llena, para la revancha | Dueño | Vigente; el diseño de las peleas está en conversación |
| D-060 | 2026-12-24 | Al morir, las cosas quedan juntas en una lápida, y un minimapa la muestra | Dueño (el pedido); asistente (detalles, propuestos) | Vigente; el minimapa será propio. Los detalles de la lápida, aprobados con el diseño de las peleas (D-062) |
| D-061 | 2026-12-24 | Árbol de habilidades: el doble salto, el dash y la magia se ganan en supervivencia; en creativo, un botón los da todos | Dueño (el pedido); asistente (detalles, propuestos) | Vigente; falta su diseño |
| D-062 | 2026-12-25 | Las peleas se construyen empezando por una completa: parry y zombi que avisa | Dueño (el orden); asistente (el resto del diseño, propuesto) | Vigente; el dueño aprobó el diseño completo el 2026-12-25 |
| D-063 | 2026-12-25 | Epic Fight fuera del mod; estamina propia y un solo lugar que decide las defensas | Dueño (la salida, D-045, y el plan); asistente (los detalles) | Vigente; los números, pendientes de ver por el dueño |
| D-064 | 2026-12-25 | Construir la primera versión completa, de principio a fin, sin parar entre partes; el diseño queda delegado | Dueño (el pedido y la dirección); asistente (el diseño) | Vigente; el diseño, pendiente de ver por el dueño |
| D-065 | 2026-12-25 | Cimientos de la primera versión: lo que el diseño no decía de enemigos, guardia, movimiento, fragua, Bruma, lápida y mapa | Asistente (delegado, D-064) | Vigente |
| D-066 | 2026-12-25 | Segunda tanda de la primera versión: lo que el diseño no decía, o cambió, de armas, mobs, rivales, ruinas, mazmorra y Vhal | Asistente (delegado, D-064) | Vigente; los números, pendientes de ver por el dueño |
| D-067 | 2026-12-25 | Tercera tanda: los tres guardianes, lo que guía el camino y las correcciones de la revisión | Asistente (delegado, D-064) | Vigente; los números, pendientes de ver por el dueño |
| D-068 | 2026-12-25 | Reglas que salieron de la revisión final de la primera versión | Asistente (delegado, D-064) | Vigente |
| D-069 | 2026-12-25 | La saga: jugabilidad primero, seis capítulos, entregas que se juegan. Diseño y construcción delegados | Dueño (dirección); asistente (detalle) | Vigente; la Arena espera el juicio del dueño |
| D-070 | 2026-12-25 | Rama nueva del árbol, «Hojas gemelas» (al principio «wawi»; el dueño pidió otro nombre el 2026-12-26): dos dagas, cinco habilidades, un gesto (cubrirse y pegar) | Dueño (rama, nombre y personaje que la inspira); asistente (detalle) | Vigente; números pendientes de ver por el dueño |
| D-071 | 2026-12-27 | Arena A: lo que se decidió al construirla (crítico que se pide, trucos cerrados al Caballero, qué cuenta un parry con retraso) | Asistente (delegado, D-069) | Vigente; espera el juicio del dueño |
| D-072 | 2026-12-27 | Guía rápida dentro del juego, en una pestaña de la pantalla de la tecla K | Dueño (la pidió); asistente (detalle) | Vigente; la claridad, pendiente de ver por el dueño |
| D-073 | 2026-12-27 | Una embestida solo la corta lo que tiene delante, no lo que roza | Asistente | Vigente |
| D-074 | 2026-12-27 | Un rival solo se va y se cura si huyes tú | Dueño (la regla); asistente (detalle) | Vigente |
| D-075 | 2026-12-28 | La saga se construye entera antes de que el dueño la juegue | Dueño | Vigente |
| D-076 | 2026-12-28 | Dash a mitad de precio; jugadores, rivales y Vhal, un 20 % más rápidos | Dueño (lo pidió); asistente (números) | Vigente; espera el juicio del dueño |
| D-077 | 2026-12-29 | Golpes de espada visibles en primera persona, y estela de acero en las armas de combo | Dueño (lo pidió); asistente (cómo) | Vigente; espera el juicio del dueño |
| D-078 | 2026-12-29 | La partida completa del robot corre al cerrar cada entrega; en cada cambio, las escenas tocadas | Dueño | Reemplazada el mismo día por D-079 |
| D-079 | 2026-12-29 | Primero se construye la saga entera, solo con código; después se prueba y se mejora en rondas | Dueño | Reemplazada el mismo día por D-080 |
| D-080 | 2026-12-29 | Entregas progresivas: cada una se construye, se juega entera y se corrige antes de la siguiente | Dueño (lo dejó al juicio del asistente) | Vigente |
| D-081 | 2026-12-29 | La primera versión pública es la beta `0.1.0-beta.1`, con dash, velocidad y espadas en primera persona, y sin la saga | Dueño (qué lleva y publicarla); asistente (número y corte) | Vigente |
| D-082 | 2026-12-29 | El robot de pruebas: etiquetas obligatorias, y una partida sin escenas falla | Asistente | Vigente |
| D-083 | 2026-12-29 | Pies y manos a la vez: cómo se mezclan los gestos y cuándo corrige el servidor | Asistente | Vigente; el dueño juzga cómo se ve |
| D-084 | 2026-12-29 | Lo que la saga guarda: una ficha por jugador, y los dones pendientes se deducen, no se guardan | Asistente | Vigente |
| D-085 | 2026-12-29 | Los lugares de la saga y sus escenas: cómo se entra, cómo se sale y qué se pierde | Asistente | Vigente; el dueño juzga cómo se ve y suena |
| D-086 | 2026-12-30 | El asistente decide el orden del trabajo y sigue sin preguntar cada paso | Dueño | Vigente |
| D-087 | 2026-12-30 | En E1, las reglas de la espada (1.14) y `Acts` (1.19) van antes que el golpe callado (1.13) | Asistente | Vigente |
| D-088 | 2026-12-30 | Combate en el aire y posturas de los pies: cuándo levanta, qué cabe en un vuelo y quién manda si hay desacuerdo | Asistente | Vigente; el dueño juzga cómo se siente |
| D-089 | 2026-12-30 | Con mala conexión, el golpe enemigo espera hasta 4 ticks, y a cada jugador se le juzga con su propio retraso | Asistente | Vigente; el dueño juzga si es justo |
| D-090 | 2026-12-30 | Sentidos de los enemigos (`stealth.world`): quién duda, quién grita y qué los despierta siempre | Asistente | Vigente; el dueño juzga si se entiende |
| D-091 | 2026-12-30 | Zarza y Yesca: su cuerpo no se guarda, y con arma en mano un toque habla y mantener cubre | Asistente | Vigente; el dueño juzga su aspecto y sus frases |
| D-092 | 2026-12-30 | Cada entrega de la saga se publica como beta al cerrarla, sin volver a preguntar | Dueño | Vigente |
| D-093 | 2026-12-30 | Cornisas y Aliento: cuándo se agarra, qué no se puede colgar ni apagar, y el aire que se guarda en la Bruma | Asistente | Vigente; el dueño juzga cómo se siente |
| D-094 | 2026-12-30 | La espada tras un parry, elegir los hechizos de X y C, y un registro único de lo que hace el jugador | Asistente | Vigente; el dueño juzga cómo se siente |
| D-095 | 2026-12-30 | Barridos altos, grupos que se apartan, soldados de cera y duelo cara a cara | Asistente | Vigente; el dueño juzga si es justo |
| D-096 | 2026-12-30 | Primero toda la historia de la saga; hacha, lanza y opcionales, al final | Dueño | Vigente |
| D-097 | 2026-12-30 | Mientras se construye, cada tarea juega sus escenas una vez al terminar y otra al unirse | Asistente | Vigente |
| D-098 | 2026-12-30 | El juego del robot se abre sin ventana: no toca el ratón ni el teclado de quien usa el ordenador | Dueño | Vigente |
| D-099 | 2026-12-30 | Al construir y al unir, el robot juega cuatro veces más rápido y repite a velocidad normal lo que falle con prisa | Asistente, a petición del dueño | Vigente |
| D-100 | 2026-12-26 | GitHub Actions compila y prueba cada push, y una etiqueta `vX.Y.Z` crea la release en GitHub y, cuando el dueño ponga su clave, la sube a CurseForge. `main` es la rama de producción: solo se publica desde ella. Modrinth queda fuera | Dueño (el alcance, `main` y CurseForge); asistente (detalle) | Vigente |
| D-101 | 2027-01-02 | Las partidas del robot quedan en pausa hasta que el dueño diga | Dueño | Vigente |

---

## D-001 · Construir sobre mods existentes

**Reemplazada por D-045 (2026-12-21).**

El dueño lo propuso al conocer Epic Fight y Better Combat: "quizás lo mejor sea construir sobre esos mods, dejando claro qué cosas aún no han explorado para ver dónde podríamos entrar nosotros".

## D-002 · Epic Fight como base

**Reemplazada por D-045 (2026-12-21).**

Ya trae estamina, guardia, parry, esquive, animaciones y un sistema de daño que permite a un mob devolver "bloqueado" o "fallado". Better Combat no trae parry ni estamina (esto salió de la conversación; la investigación verificada no cubrió Better Combat).

**Costo aceptado:** Epic Fight no tiene API estable, y su línea 1.21.1 no publica desde el 2026-05-31.

## D-003 · NeoForge y Minecraft 1.21.1

Es la única combinación de NeoForge donde Epic Fight está publicado. Existe una rama `26.2` en su repositorio, sin versión publicada a la fecha.

**Consecuencia:** Java 21. Un port a 26.x es probable más adelante.

## D-004 · Dos cámaras

El dueño: "Las peleas en tercera y primera, que existan ambas opciones".

Epic Fight ya dibuja primera persona en modo batalla, así que el requisito se cumple desde el primer día a nivel básico. La mejora visual es la Etapa 4.

## D-005 · Una sola idea

El dueño pidió combinar todo en una idea: movilidad, combate, enemigos a la altura, elementos de niebla y las dos cámaras. Se resume en `project-brief.md`.

## D-006 · Orden de etapas

El combate depende de cómo se mueve el jugador, y los enemigos se diseñan contra ambos. La primera persona va al final porque es la pieza más cara y menos segura.

## D-007 · Movilidad como sistema propio

Alternativas descartadas y motivos en la sección 5 del diseño. En resumen:

- Como habilidades de Epic Fight en las ranuras de movimiento o esquive: la tecla de movimiento comparte Espacio con el salto, y Epic Fight convierte el toque en "mantener presionado". Compite además con su doble salto.
- Como habilidades pasivas: solo funcionan en modo batalla y ocupan 3 ranuras compartidas.

El sistema propio funciona siempre, se prueba sin abrir el juego y toca Epic Fight en un solo archivo.

## D-008 · Nombre del mod: DoomForge

**Decisión (2026-12-20):** el dueño eligió **DoomForge**. Identificador `doomforge`, paquete Java `dev.doomforge`, clase principal `DoomForge`. Una búsqueda web del 2026-12-20 no encontró mods con ese nombre en Modrinth ni CurseForge. Se reemplazó `murkfall` en todos los documentos salvo `research/` y las entradas antiguas de `worklog.md`. El archivo de diseño pasó a llamarse `2026-12-19-doomforge-design.md`. No cambiar el identificador una vez que exista código (regla de `AGENTS.md`).

Historia:

Hacía falta un identificador para crear el proyecto. `murkfall` es original y describe la niebla.

**Por qué importa confirmarlo pronto:** el identificador queda grabado en los mundos guardados, la configuración y los mensajes de red. Cambiarlo después rompe los mundos existentes.

**2026-12-20, el dueño propuso "Doom".** El asistente lo dejó en espera y le planteó tres problemas:

- "DOOM" es el nombre de una saga de videojuegos. La regla 8 de `AGENTS.md` pide no usar nombres de juegos existentes.
- Ya existe un mod muy conocido, MCDoom, que trae esa saga a Minecraft y tiene versión NeoForge 1.21.1. Si su identificador fuera `doom`, los dos mods no podrían instalarse juntos. Su identificador no se confirmó (leído en Modrinth y CurseForge).
- Junto con los poderes de D-026, el nombre ataría el mod a un personaje de Marvel.

Alternativas propuestas, sin coincidencias en Modrinth ni CurseForge en una búsqueda del 2026-12-20: Doomforge, Doomwake, Hexforge. Antes de confirmar cualquier nombre, revisar las dos tiendas otra vez y que el identificador no esté en uso.

**2026-12-20, segunda vuelta.** El dueño pidió algo con "Doom" que transmita magia y ciencia ("Doom Wizard", "The Doom"). Una búsqueda web no encontró mods llamados Doom Wizard, Doomwright, Doomcaster, Doomsmith, Doom Arcana ni Doomcraft. Sí existe "Doom-Like Spells", un complemento de Iron's Spells 'n Spellbooks que añade una escuela de magia DOOM: tema cercano, nombre distinto. Un compuesto como `doomwizard` no choca con el identificador de MCDoom y se aleja de la marca. "The Doom" se desaconseja: es genérico, difícil de encontrar en las tiendas y su identificador natural sería `doom`.

## D-009 · Licencia GPL-3.0-or-later

Epic Fight es GPL-3.0 en su código. En la Etapa 2 extenderemos sus clases. Su README permite complementos que lo usen como dependencia, pero copiar o adaptar su código obliga a GPL-3.0. Elegir GPL desde el principio evita el problema.

Los recursos de Epic Fight son "todos los derechos reservados": no se incluyen en el mod y un complemento que los use no se puede vender.

Esto es la lectura de un agente, no asesoría legal.

**Confirmada por el dueño el 2026-12-20.** La Tarea 1 crea el archivo `LICENSE` y fija `mod_license`.

## D-010 · Nombres propios

El mod no usa nombres, arte ni contenido de juegos existentes. La zona de niebla se llama "la Bruma" (`murk`), el bloque de zona segura "Farol de guarda" (`WardLantern`) y los enemigos "duelistas" (`duelist`).

## D-011 · El mod de niebla que ya existe (abierta)

La investigación encontró `Gustavaopere/Enshrouded`: código abierto (BSD-2-Clause), NeoForge 1.21.1, con niebla, altar y compatibilidad opcional con Epic Fight 21.17.3.1. No se evaluó su calidad ni su popularidad.

Opciones para la Etapa 3:

1. **Hacerla propia**, usando ese mod como referencia de lectura. Más trabajo, control total.
2. **Ser compatible** con él: nuestros enemigos y botín funcionan en sus zonas.
3. **Depender de él.** Menos trabajo, pero atados a un tercero.

Dato técnico de la investigación: su índice de altares vive solo en memoria y pierde la protección cuando el chunk del altar se descarga.

**Decisión (2026-12-20): opción 1, la Bruma es propia.** El dueño delegó la elección. Razones:

- Nuestros enemigos, botín y movilidad son el centro de la Bruma; depender de otro mod la ataría a decisiones ajenas.
- Juego en solitario (D-024): no hace falta interoperar con servidores que ya usen ese mod.
- Ese mod lleva el nombre de un juego existente; depender de él o anunciarse compatible choca con la regla 8 de `AGENTS.md`.
- Su índice de altares pierde la protección al descargarse el chunk; el nuestro debe ser persistente desde el inicio.

Ese mod se puede leer como referencia. Si algún día se adapta código suyo, su licencia BSD-2-Clause exige conservar su aviso de copyright.

## D-012 · Ventanas iguales en ambas cámaras

La cámara es un dato del cliente. El servidor no la conoce; enviarla sería explotable en multijugador. La primera persona se compensa con avisos por sonido y por HUD.

## D-013 · Movilidad fuera del modo batalla

El pedido original era mejorar el movimiento en general, no solo en combate. Es una opción de configuración (`requireBattleMode`, apagada por defecto).

**Consecuencia:** fuera del modo batalla hace falta una barra de estamina propia. Epic Fight dibuja la suya desplazada 60 píxeles hacia abajo en modo normal, fuera de la pantalla (leído en `BattleModeGui` y `LocalPlayerPatch.toVanillaMode` el 2026-12-19).

**Sin confirmar:** que la estamina se recargue en modo normal. La Tarea 4 del plan lo prueba. Si no se recarga, el dueño elige entre una recarga propia o `requireBattleMode = true` por defecto.

## D-014 · No se cancelan ataques con dash

Mientras Epic Fight tiene el movimiento bloqueado (en medio de un ataque, aturdido, derribado), el doble salto y el dash se rechazan. Al revés tampoco: si el jugador empieza un ataque durante un dash, el dash termina y la invulnerabilidad se cierra. Poder cancelar ataques, o atacar invulnerable, cambiaría el balance del combate de Epic Fight.

## D-015 · Sin animaciones en la Etapa 1

El doble salto y el dash usan sonido y partículas.

- Las animaciones de Epic Fight se pueden referenciar, pero traen bloqueos de movimiento y de habilidades que hay que desarmar una por una.
- Crear animaciones propias requiere Blender y su exportador.

Se retoma después de jugar la Etapa 1.

## D-016 · Pruebas unitarias solo sobre el núcleo puro

El entorno de pruebas con Minecraft cargado (`unitTest` de ModDevGradle) no está verificado con Epic Fight como dependencia obligatoria. Las reglas viven en clases sin dependencias y se prueban con JUnit normal. Lo demás se cubre con el arranque del servidor y pruebas manuales.

## D-017 · Idiomas

Documentación en español, porque el dueño lee español. Código, identificadores, comentarios y commits en inglés, porque el ecosistema de modding y los ejemplos de NeoForge y Epic Fight están en inglés.

## D-018 · Un plan por etapa

Las cuatro etapas son subsistemas independientes. Un solo plan sería demasiado largo, y los de las etapas 2 a 4 quedarían obsoletos con lo que se aprenda en la 1.

## D-019 · Tecla de dash: V

**Estado: reemplazada por D-032** (la tecla por defecto pasa a ser Ctrl izquierdo). El texto original se conserva abajo.

Alt izquierdo era la opción natural ("esquivar" con una sola tecla en el suelo y en el aire), y NeoForge sí activa todos los mapeos de una misma tecla. Pero en modo batalla, una pulsación de Alt en el aire hace que Epic Fight guarde su esquive 8 ticks y lo lance al aterrizar, cobrando estamina otra vez (leído en `ControlEngine` el 2026-12-19). Con V no pasa. El jugador puede reasignarla.

## D-020 · La Bruma en el centro

Lectura del asistente de lo conversado: el mundo de afuera es para prepararse, la Bruma es donde está el desafío y el botín. El progreso viene de la habilidad del jugador y del equipo. Se revisa al diseñar la Etapa 3.

## D-021 · Tiempo mínimo en el aire para el doble salto

Sin esto, presionar Espacio al bajar escaleras o al caer de un borde gasta el doble salto y estamina. Lo mide solo el cliente (`minAirTicks`, 3 por defecto, configurable; 0 lo desactiva).

## D-022 · El control aéreo no da velocidad

**Modificada por D-036 (2026-12-20):** el control aéreo ahora sí acelera hasta la velocidad de caminar o correr, nunca por encima. Lo que sigue es el texto original.

Con los valores iniciales, una aceleración extra sin límite real llevaba la velocidad en el aire a unos 7,7 m/s, más que correr. El control aéreo solo gira y frena: nunca deja la velocidad horizontal por encima de la que tenía.

## D-023 · Invulnerabilidad igual al esquive de Epic Fight

Solo bloquea daño con entidad causante que no sea explosión, magia, ni ignore armadura, invulnerabilidad o esquive (`epicfight:bypass_dodge`). Así los ataques inesquivables de la Etapa 2 funcionan también contra el dash. No se copia que el esquive de Epic Fight deje pasar todos los proyectiles: un proyectil sin dueño sí golpea durante el dash.

## D-024 · Se juega en solitario

El dueño jugará en solitario (2026-12-20). Consecuencias:

- **Ajuste:** las ventanas de parry y esquive de la Etapa 2 pueden ser estrechas; la latencia local es casi cero.
- **Sigue valiendo:** el mod debe funcionar en un servidor dedicado (regla 3 de `AGENTS.md`). En solitario Minecraft también corre un servidor interno, en otro hilo, así que la tolerancia de D-025 sigue haciendo falta.
- **Pruebas:** la prueba con dos clientes de la Etapa 1 pasa a ser opcional. La invulnerabilidad se prueba contra un mob.

## D-025 · Servidor tolerante y rechazo que corrige

**Estado: modificada por D-030** (el rechazo ya no copia los contadores del servidor: los mezcla con el máximo). El texto original se conserva abajo.

El servidor solo conoce el estado del jugador por los paquetes del cliente, que llegan con retraso variable. Sin tolerancia, rechaza a clientes honestos. Por eso:

- Descuenta `serverTimingSlack` ticks (2) en el intervalo mínimo.
- Recupera las cargas también con `LivingFallEvent`, que se dispara con el paquete que aterriza.
- Al rechazar, manda sus contadores. El cliente los copia si sigue en el mismo vuelo. Devolver la carga, como decía la primera versión, regalaba movimientos.

Una revisión independiente del 2026-12-19 encontró el problema.

## D-026 · Hechicería tecnológica (backlog)

El dueño, tras ver una película de superhéroes, pidió poderes de "magia con ciencia" como los de un villano de Marvel. Se acepta el **género**, no el personaje: la regla 8 de `AGENTS.md` y la política de contenido impiden copiar su nombre, su aspecto, su armadura o sus poderes concretos.

Qué es, a nivel de idea (detalle en `roadmap.md`):

- Un equipo propio que mezcla circuitos y runas: un guantelete como foco y una armadura con un núcleo de energía que se mejora.
- Poderes que encajan con lo ya diseñado: un disparo de energía, un escudo de fuerza que desvía proyectiles, un salto corto de teletransporte y constructos invocados.

Se diseña con su propia sesión de diseño, después de jugar la Etapa 2. Preguntas abiertas: si usa la estamina de Epic Fight o una energía propia, y cómo se consigue el equipo.

## D-027 · Ejecución con un agente por tarea

El dueño aprobó el 2026-12-20 ejecutar el plan con `superpowers:subagent-driven-development`: un agente nuevo implementa cada tarea y otro la revisa antes de la siguiente. Las 8 tareas comparten nombres y firmas, y un error en la red o en el puente con Epic Fight cuesta caro de rastrear si se detecta al final.

## D-028 · Manejador de red del cliente como lambda

**Decidido el 2026-12-20 por el agente controlador durante la ejecución; pendiente de revisión del dueño.**

El manejador de red del cliente se registra en `PayloadRegistrar.playToClient` como una lambda que llama a `ClientMobility.onRejected`, no como referencia a método (`ClientMobility::onRejected`).

**Por qué:** una referencia `::` hace que la JVM resuelva `ClientMobility` al ejecutar `register()`, y eso rompe un servidor dedicado (la clase es de solo cliente). El cuerpo de una lambda solo carga la clase cuando se invoca.
**Consecuencia:** la excepción de la regla 3 de `AGENTS.md` pasa a hablar de una lambda.

## D-029 · La Etapa 1 cierra como "Código terminado"

**Decidido el 2026-12-20 por el agente controlador durante la ejecución; pendiente de revisión del dueño.**

La Etapa 1 queda en "Código terminado" hasta que el dueño pase las comprobaciones en el juego. El segundo cliente de prueba opcional (`runClient2`) se omitió porque el dueño juega en solitario (D-024).

**Por qué:** lo que el jugador ve y siente solo lo puede comprobar una persona.
**Consecuencia:** el estado "Terminada" espera el visto bueno del dueño.

## D-030 · El rechazo nunca devuelve un movimiento

**Decidido el 2026-12-20 por el agente controlador durante la ejecución; pendiente de revisión del dueño.** Modifica D-025 y el paso 5 de la sección 7.4 del diseño.

Al rechazar, el cliente mezcla sus cargas con las del servidor usando el máximo (`Math.max`), y nunca las reemplaza a la baja.

**Por qué:** copiar los contadores devolvía una carga con cualquier rechazo que no fuera `NO_CHARGES` (por ejemplo `TOO_SOON`), y con las respuestas que llegan después de una predicción más nueva.
**Consecuencia:** `MobilityState.applyRejection` usa el máximo; hay pruebas `rejectionNeverRefunds` y `rejectionKeepsLaterPrediction`.

## D-031 · El dash termina al aterrizar o al entrar en un fluido

**Estado: modificada por D-033** (el corte al aterrizar solo vale para un dash que empezó en el aire; el corte al entrar en un fluido vale para los dos). El texto original se conserva abajo.

**Decidido el 2026-12-20 por el agente controlador durante la ejecución; pendiente de revisión del dueño.**

Si el dash está activo y el jugador queda en el suelo o dentro de un fluido, `ClientMobility` llama a `DASH.stop()` y el dash termina con el recorte normal de salida (EXIT).

**Por qué:** seguir empujando a velocidad de dash por el suelo o el agua no es lo que se diseñó, y es el mismo camino que ya usa el bloqueo de movimiento.
**Consecuencia:** hay que comprobarlo en el juego (dash corto cerca del suelo, dash hacia el agua).

## D-032 · Tecla de dash: Ctrl izquierdo

**Pedido por el dueño el 2026-12-20.** Reemplaza D-019.

La tecla de dash por defecto es Ctrl izquierdo (`key.doomforge.dash`, "Dash").

**Por qué:** el dueño corre con doble toque de W, así que no usa Ctrl para correr, y quiere el dash en esa tecla. Se mantiene lo que D-019 cuidaba: no es Alt izquierdo, el esquive de Epic Fight.
**Consecuencia:** Ctrl izquierdo también es la tecla de "Correr" de Minecraft. NeoForge activa todos los mapeos de una misma tecla (leído en `KeyMappingLookup` del `-sources.jar` de NeoForge 21.1.268), así que pulsar Ctrl hace el dash y además activa la carrera de Minecraft si hay dirección hacia delante. El dueño puede desasignar "Correr" en Controles. La pantalla de Controles marcará el choque en rojo.

## D-033 · El dash también funciona en el suelo

**Pedido por el dueño el 2026-12-20** ("cuando esté de pie, quiero el dash"). Los números son del asistente. Modifica D-031 y la sección 7 del diseño (7.2, regla 4 y regla 7; 7.7 ya no excluye el dash en el suelo).

El dash funciona en el suelo, quieto o corriendo, además de en el aire. Un dash en el suelo:

- No gasta la carga aérea (`maxAirDashes`): tras un dash en el suelo, se puede saltar y hacer un dash en el aire.
- Tiene una recarga propia, `groundDashCooldownTicks` (15 ticks, unos 0,75 s; al principio eran 10), contada desde el último dash de cualquier tipo. El servidor descuenta `serverTimingSlack`, como en la regla 6. El intervalo de la regla 6 sigue valiendo para todos los movimientos.
- Cuesta la misma estamina (`airDashCost`) y abre la misma ventana de invulnerabilidad que un dash aéreo.
- Mantiene la gravedad: conserva la velocidad vertical, así que se puede saltar durante el dash y se cae al pasar un borde. No termina al tocar el suelo (D-031 solo vale para el dash aéreo); sí termina al entrar en un fluido.

El doble salto sigue rechazado en el suelo (`ON_GROUND`).

**Por qué:** el dueño lo pidió así. Sin recarga, un dash en el suelo sin cargas se podría encadenar sin pausa mientras quede estamina. Al principio se eligieron 10 ticks, el menor valor que deja ver el final de un dash (6 ticks de empuje y 1 de salida) antes del siguiente.
**Cambio del 2026-12-20, tras la revisión del código (asistente):** la recarga pasa de 10 a 15 ticks. Con 10 ticks y 8 de invulnerabilidad (la ventana cubre 9 ticks, contando los dos extremos), encadenar dashes en el suelo dejaba al jugador invulnerable el 90 % del tiempo, y el servidor, que descuenta 2 ticks de holgura, aceptaba un dash cada 8 ticks sin ningún tick vulnerable entre ellos. Con 15, el servidor acepta como pronto a los 13 ticks y quedan 4 ticks vulnerables entre dos dashes. La prueba `groundDashesLeaveVulnerableGap` lo comprueba. El rango de la configuración sigue siendo 0 a 40.
**Consecuencia:** `MobilityMove.AIR_DASH` pasa a llamarse `DASH` (mismo ordinal); `MobilityState.record` recibe `grounded`; nueva clave de configuración `groundDashCooldownTicks` (0 a 40); el subcomando de depuración pasa a ser `/doomforge debug move dash`. Las claves de configuración existentes (`maxAirDashes`, `airDashCost`) no cambian de nombre.

## D-034 · Dash más largo

**Decidido por el asistente el 2026-12-20**, a pedido del dueño ("el dash un poco más largo"); el dueño puede corregir los números.

`dashTicks` pasa de 4 a 6 y `dashIFrameTicks` de 6 a 8. La velocidad (`dashSpeed`, 0.8) no cambia.

**Por qué:** alargar el empuje conserva la sensación de velocidad. La invulnerabilidad crece en la misma medida para seguir cubriendo el dash completo. Son unos 7,5 bloques en el aire y unos 5 en el suelo (el rozamiento del suelo frena más), estimados sin medir.
**Consecuencia:** el intervalo de la regla 6 tras un dash pasa a 6 ticks (`max(minTicksBetweenMoves, dashTicks)`). Ambos valores caben en los rangos de la configuración (1 a 10 y 0 a 20). Un archivo `doomforge-server.toml` ya creado conserva los valores viejos: hay que borrarlo o editarlo para ver los nuevos.

## D-035 · Movimiento ágil en el suelo

**Pedido por el dueño el 2026-12-20** ("cuando apreto awsd mi personaje se mueve con un cierto tiempo de retardo"); aprobado por el dueño el mismo día.

En el suelo normal (fricción 0,6 y factor de velocidad 1), el cliente pone la velocidad horizontal, antes de que Minecraft mueva al jugador, en la velocidad de régimen que Minecraft alcanzaría con esa entrada (`v* = a * f / (1 - f)`, con `f = 0,6 * 0,91`). Sin entrada la pone en 0. El jugador arranca y se detiene al instante, a la velocidad máxima de Minecraft. No actúa en hielo, slime, arena de almas, miel ni atascado en un bloque; tampoco con retroceso (`hurtTime > 0`), con una velocidad mayor que 1,5 veces la de régimen (cargas de viento, explosiones, salida del dash), con velocidad vertical hacia arriba (una carga de viento o una explosión que lanza sobre todo hacia arriba; añadido tras la revisión del mismo día), durante un dash, con el movimiento bloqueado por Epic Fight, en fluido, trepando, montado, volando, planeando o en espectador. Opción de cliente `movement.responsiveGroundMovement` (activa por defecto). Diseño, 7.8.

**Por qué:** el retraso es la inercia de Minecraft: cada tick la velocidad se multiplica por unos 0,546 y la entrada suma poco, así que se tarda 4 o 5 ticks en llegar a la velocidad máxima y se resbala al soltar. Saltar directo al punto fijo de la fórmula de Minecraft da respuesta inmediata sin cambiar la velocidad máxima, así que las distancias de combate y el control de "moved too quickly" del servidor no cambian. Se descartó subir la aceleración (cambia la sensación pero sigue habiendo inercia) y tocar el servidor (el movimiento del jugador lo decide el cliente, como en Minecraft).
**Consecuencia:** núcleo nuevo `GroundMotion` con pruebas; el cliente lo aplica en un segundo oyente de `MovementInputUpdateEvent` con prioridad `LOWEST` (después del dash y de Epic Fight). Para saber si el jugador está atascado se lee `Entity.stuckSpeedMultiplier`, que un *access transformer* (`src/main/resources/META-INF/accesstransformer.cfg`) hace público; NeoForge lo detecta solo, en la compilación y al cargar el mod. `FactsReader` lee la fricción, el factor de velocidad y ese campo. El servidor no cambia. Costo aceptado: en suelo normal se pierden los empujones pequeños de mobs y otras entidades (`LivingEntity.pushEntities` suma una velocidad que el paso siguiente reemplaza por `v*` o por 0), así que un jugador quieto ya no se deja empujar por un mob. Distinguir ese empujón de la inercia exigiría recordar la velocidad del tick anterior y fallaría al chocar con una pared; se descartó.

## D-036 · Control aéreo más rápido, hasta la velocidad de correr

**Pedido por el dueño el 2026-12-20** ("mejorar el movimiento aéreo, para que también sea más permisivo y rápido"). Los números son del asistente. Modifica D-022.

Con entrada en el aire, la velocidad horizontal se acerca cada tick, en la fracción `airResponsiveness` (0,5), a una velocidad objetivo `T`: la dirección de la entrada por la velocidad máxima en suelo normal con esa entrada (caminar o correr), menos la aceleración que Minecraft ya suma en el aire ese tick. Por encima de `T` (saltar corriendo, salida de un dash) nunca suma velocidad: gira hacia la entrada conservando la rapidez. Si la entrada apunta en contra (S, S+A, S+D), mezcla ese giro con el acercamiento directo a `T` en la dirección de la entrada, con un peso igual a cuánto se opone la entrada (`-cos` del ángulo): con S casi opuesta frena a lo largo del movimiento, y a 90° es solo el giro, sin saltos. Ninguna de las dos partes es más larga que la velocidad actual, así que tampoco suma velocidad. (Corregido tras la revisión del 2026-12-20: la primera versión solo frenaba con la entrada exactamente opuesta; unos grados de desvío lanzaban al jugador de lado.) Sin entrada, Minecraft. No actúa con retroceso (`hurtTime > 0`), para que un golpe siga empujando. Opción de cliente `movement.responsiveAirMovement` (activa por defecto; apagada no hay control aéreo de ningún tipo). Diseño, 7.8.

**Por qué:** el control aéreo de D-022 solo giraba y frenaba con una aceleración pequeña (0,015); el dueño lo quiere rápido y permisivo. Llegar a la velocidad de correr y no más conserva lo que D-022 cuidaba: el aire no da velocidad gratis por encima de lo que da el suelo. Con 0,5 se recorre un 75 % del camino en 2 ticks. Se resta la aceleración aérea de Minecraft para que la distancia por tick en el aire sea la del suelo y no un 9 % más.
**Consecuencia:** las claves de servidor `airControlBoost` y `airControlMaxSpeed` se reemplazan por `airResponsiveness` (0 a 1); NeoForge quita las viejas de los archivos existentes (visto en `run/config/doomforge-server.toml` al arrancar el servidor). `AirControl.steer` cambia de firma; `AirControl.targetSpeed` es nuevo. La dirección es la que usa Minecraft (el giro del cuerpo y la entrada ya modificada por Epic Fight), no la de la cámara de Epic Fight que usa el dash.

## D-037 · La Etapa 2 es "hechicería y duelistas"

El dueño aprobó la hechicería y pidió, el mismo día, sumar a la Etapa 2 enemigos mejores, dos enemigos nuevos (uno con espada y otro con magia) y una habilidad que encante la espada; luego dijo "aplícale todo, y hazlo en la etapa 2". La Etapa 2 queda en cinco partes: 2a hechicería (diseño `2026-12-20-hechiceria-design.md`), 2b Filo arcano, 2c Caballero rúnico y el sistema de duelo, 2d Arcanista renegado, 2e esquive ocasional en zombis, vindicadores y esqueletos. La 2e es propuesta del asistente y se puede quitar sola. Diseño: `docs/superpowers/specs/2026-12-20-etapa-2-design.md`. Modifica D-026, que dejaba la hechicería para después de la Etapa 2, y reemplaza la sección 8 del diseño general.

**Por qué:** los enemigos nuevos usan la misma magia y las mismas reglas de defensa que el jugador; hacerlos juntos evita diseñar dos veces. Se eligieron entidades propias con un parche de Epic Fight (no datapacks, no reemplazar los parches de mobs de Minecraft), como recomendó la investigación del 2026-12-19.
**Consecuencia:** paquetes nuevos `dev.doomforge.sorcery.*` y `dev.doomforge.duel.*`, y `dev.doomforge.compat.epicfight.duel` para lo que toca Epic Fight. Datos técnicos comprobados contra los jars: `research/2026-12-20-etapa-2.md`.

## D-038 · Diseño de hechicería aprobado

El dueño aprobó el 2026-12-20 el diseño de hechicería: la magia sale del jugador sin objeto en la mano; sistema propio con esencia propia, separada de la estamina; Descarga arcana (V), Égida (B) y Repulsión (N); estética verde de runas y circuitos, sin copiar ningún personaje. Eligió que los proyectiles devueltos por la Égida pasen a ser del jugador. El asistente eligió no usar el sistema de habilidades de Epic Fight (solo funciona en modo batalla) y no usar un guantelete como foco (reemplaza esa parte de D-026).

**Por qué:** el dueño quiere que "la magia salga de mí". Ver la sección 5 del diseño de hechicería.
**Consecuencia:** la regla de la Égida es propia, no la invulnerabilidad del dash; sigue activa mientras se ataca.

## D-039 · Los duelistas aparecen en todo el mapa

Pedido por el dueño: "estarán por el mapa siempre, da igual si es de día o de noche". El Caballero rúnico y el Arcanista aparecen en el Overworld, en suelo firme, también en cuevas, con peso 4 cada uno (la bruja tiene 5), de a uno, nunca donde haya luz de bloques, nunca dentro de una aldea ni a menos de 32 bloques de otro duelista, nunca en Pacífica. Antes el diseño los ponía sobre todo en la Bruma.

**Por qué:** el dueño los quiere siempre presentes. Las reglas de luz y aldea evitan que aparezcan en su casa.
**Consecuencia:** hay que anular dos reglas de Minecraft que impiden a los monstruos aparecer al sol y los hacen buscar sombra (detalle en el diseño, sección 11, y en la investigación). De día serán casi los únicos monstruos en superficie; el peso se ajusta tras probarlo. La Bruma (Etapa 3) podrá sumar más.

## D-040 · Un plan por parte de la Etapa 2

La Etapa 2 tiene un solo diseño y un plan por parte (2a a 2e), escrito justo antes de construir esa parte. Cada parte se prueba en el juego antes de la siguiente.

**Por qué:** la etapa es más del doble que la Etapa 1. Un plan único sería enorme y no aprovecharía lo aprendido en cada parte (por ejemplo, la prueba corta del Caballero ajusta los números del Arcanista). Cumple la regla 9 de `AGENTS.md`: nada se programa sin diseño aprobado y plan escrito.
**Consecuencia:** los planes van en `docs/superpowers/plans/` con nombres `2026-12-XX-etapa-2a-hechiceria.md` y similares.

## D-041 · La Égida bloquea la magia de vanilla con origen

Para la Égida, el daño es imbloqueable si tiene la etiqueta `minecraft:bypasses_shield` y su tipo no es `minecraft:magic` ni `minecraft:indirect_magic`; o si tiene `minecraft:bypasses_invulnerability`, `epicfight:bypass_dodge`, `epicfight:unblockable` o `epicfight:guard_puncture`. Así, una poción de daño de bruja, los colmillos del evocador o el rayo del guardián se bloquean si vienen de frente. El estallido sónico del Warden (`sonic_boom`) sigue siendo imbloqueable. La magia sin origen (el efecto de una poción) sigue entrando, porque no tiene dirección.

**Por qué:** en vanilla, `bypasses_shield` incluye `#bypasses_armor`, que contiene `magic` e `indirect_magic`. Leída tal cual, la regla de la Tarea 6 nunca bloqueaba esa magia, y el diseño de hechicería (sección 7.3) dice que la Égida la para. Manda la lista explícita del diseño. Tomada por el asistente (coordinador), pendiente de ver por el dueño, el 2026-12-21.
**Consecuencia:** `AegisDefense.unblockable` excluye esos dos tipos de la comprobación de `bypasses_shield`. El diseño, en la sección 7.3, enlaza esta decisión.

## D-042 · Las pruebas del dueño de la Parte 2a, juntas al final

Los pasos [Persona] de las Tareas 3 a 7 del plan de la Parte 2a no detienen la ejecución tarea por tarea. Cada agente copia en su informe la lista de pruebas de su tarea, sin cambios, y después de la revisión final de la rama se le entregan todas juntas al dueño. La Tarea 7 es la matriz completa.

**Por qué:** la ejecución usa un agente por tarea (como D-027) y no se detiene entre tareas; a cambio, cada tarea tuvo su propia revisión de código. La Etapa 1 cerró igual (D-029: el código queda hecho y luego van las pruebas del dueño). Se aparta de lo que dicen `AGENTS.md` ("Detente y pide al dueño") y la cabecera del plan. Tomada por el asistente (coordinador), pendiente de ver por el dueño, el 2026-12-21.
**Consecuencia:** un defecto que solo se ve en el juego aparece en la prueba final y no justo después de su tarea. La Parte 2a no se da por cerrada hasta que el dueño haga esas pruebas (`roadmap.md`).

## D-043 · Dirección y origen del golpe para la Égida

La Égida mide la dirección desde el centro de la caja del jugador hasta un punto de referencia del golpe, no desde los ojos. El punto de referencia es, en este orden: el centro de la caja de la entidad directa si es un proyectil; si no, el centro de la caja de quien causa el daño (`DamageSource.getEntity()`); si no hay ninguno, la posición del origen del daño. Lo mismo vale para desviar proyectiles (centro del proyectil menos centro del jugador).

**Por qué:** desde los ojos hasta los pies, un atacante cuerpo a cuerpo pegado al jugador queda más de 60° por debajo de una mirada horizontal, fuera del cono de 120°, y los golpes de frente pasaban. Y los colmillos de invocador no son proyectiles: la entidad directa es el colmillo bajo los pies del jugador, así que con la entidad directa casi nunca se bloqueaban; el diseño (sección 7.3) dice que el origen es quien causa el daño o el proyectil, que en ese caso es el invocador. En cuerpo a cuerpo la entidad directa y la que causa el daño son la misma, así que no cambia nada. Tomada por el asistente (coordinador), pendiente de ver por el dueño, el 2026-12-21 (reglas R5 y R8 de la ejecución).
**Consecuencia:** `AegisGeometry.damageOrigin` elige el punto y `AegisGeometry.fromBodyCentre` mide la dirección; los usan `AegisDefense` y `AegisDeflection`. El plan todavía describe "posición del origen menos los ojos": manda esta decisión. Un efecto de área sin proyectil cuyo causante está lejos se juzga por la dirección del causante.

## D-044 · Qué pasa con cada proyectil que desvía la Égida

Las flechas y los tridentes desviados pasan a ser del jugador, pero conservan su regla de recogida (una flecha de esqueleto o un tridente de ahogado siguen sin poder recogerse). Los anzuelos de pesca y las perlas de ender no se desvían: la Égida no los toca y siguen la regla de vanilla. Las pociones arrojadizas (todas), el escupitajo de llama y las balas de shulker se destruyen, con la señal de bloqueo, en vez de volver.

**Por qué:** en vanilla, poner un dueño jugador a una flecha que no se podía recoger la vuelve recogible; sin esto la Égida regalaría tridentes. En un anzuelo o una perla, el dueño decide quién recoge el sedal o quién se teletransporta, así que cambiarlo secuestraría esos objetos. Una poción devuelta, ya del jugador, caía lo bastante cerca como para alcanzarlo, y ese daño cuenta como propio, que la Égida nunca bloquea; el diseño lista las pociones de bruja entre lo que se bloquea, no entre lo que vuelve. El escupitajo de llama frena solo y las balas de shulker vuelven a perseguir al jugador. Contradice en parte la sección 7.3 ("pasan a ser del jugador"), que ahora enlaza esta decisión. Tomada por el asistente (coordinador), pendiente de ver por el dueño, el 2026-12-21 (reglas R7 y R9 de la ejecución).
**Consecuencia:** `AegisDeflection` salta `FishingHook` y `ThrownEnderpearl`, descarta `LlamaSpit`, `ShulkerBullet` y `ThrownPotion`, y guarda y repone `AbstractArrow.pickup` alrededor de `deflect`. Quien reutilice la Égida para el Arcanista (Parte 2d) debe mantener estas excepciones.

---

## D-045 · Combate propio: dejar de depender de Epic Fight, de a poco

DoomForge deja de ser un complemento de Epic Fight. Epic Fight queda como inspiración: todo lo que se construya de aquí en adelante es código y arte propios. El cambio es gradual: Epic Fight sigue instalado y en uso hasta que cada pieza (estamina, estado de combate, animaciones, combos de espada, cámara) tenga su versión propia; al final se quita la dependencia.

**Por qué:** el dueño, el 2026-12-21: "ya me aburrí de que dependamos de todo eso, dejémoslo de inspiración, pero cuando hagamos algo, que sea nuestro propio". Lo que no puede faltar en el combate propio: **los combos y moverse mientras pegas**. Eligió el reemplazo gradual (el juego sigue jugable en cada paso) frente a quitar Epic Fight de golpe (la espada volvería a la de Minecraft hasta tener la propia). La licencia lo permite: el código de Epic Fight es GPL-3.0, como el nuestro, y leerlo para inspirarse está bien; sus animaciones, modelos y texturas siguen sin poder copiarse.
**Consecuencia:** reemplaza D-001 y D-002. Nada nuevo se construye encima de Epic Fight; el puente `compat.epicfight` solo se achica. Los diseños de la Etapa 2 que se apoyan en Epic Fight (Partes 2b a 2e) quedan por rediseñar sobre el sistema propio. La prueba desechable del gesto de la Descarga (rama `spike/gesto-descarga`, sobre el animador de Epic Fight) no se continúa. El orden de reemplazo y el diseño del combate propio están en D-046.

## D-046 · Cómo es el combate propio y en qué orden se construye

Lo que el dueño eligió el 2026-12-21, en la conversación de diseño del combate propio (detalle en `docs/superpowers/specs/2026-12-21-combate-propio-design.md`):

- **Cómo se hace el cambio:** se construye lo propio con Epic Fight todavía instalado pero callado. DoomForge apaga su modo batalla, su dibujo del jugador, su toma de clics y su cámara con los interruptores del propio Epic Fight. Se descartó sacar Epic Fight primero, porque dejaba un tiempo sin combos.
- **Sin modo batalla:** con un arma en la mano, el clic izquierdo siempre hace combos. Para picar se cambia a una herramienta.
- **Clic derecho:** guardia manteniendo y parry con el tiempo justo ("onda timear y parrear al mob", palabras del dueño).
- **Golpe fuerte:** un crítico que se gana encadenando golpes y se suelta manteniendo el clic izquierdo.
- **El dash corta un ataque, con invulnerabilidad.** Reemplaza a D-014 (el dueño aprobó el diseño el 2026-12-21).
- **Cámara en tercera persona:** detrás del hombro, con el cuerpo siempre mirando hacia la mira. Se descartó la cámara libre con fijar objetivo.
- **Orden:**
  1. combo de espada;
  2. estamina propia;
  3. quitar Epic Fight;
  4. guardia, parry y crítico;
  5. cámara;
  6. gestos de los hechizos;
  7. rediseño de los enemigos.

  El dueño eligió quitar Epic Fight **antes** de la guardia y el parry. Así el aturdido del parry funciona sobre mobs normales, sin parches temporales sobre Epic Fight.
- **El ensayo del gesto de la Descarga** (rama `spike/gesto-descarga`, sin commits propios) se borró. Los documentos pasaron a la rama `combate-propio`, creada desde `etapa-2a-hechiceria`. El paso 1 no espera las pruebas de la Parte 2a.

**Por qué:** pedidos del dueño, más dos preguntas que salieron de la revisión del diseño por tres lectores-constructores.
**Consecuencia:**
- El resto de los números y reglas del diseño son propuestas del asistente, marcadas en el documento. El dueño aprobó el diseño completo el 2026-12-21.
- El primer plan es solo el paso 1.

---

## D-047 · Combo: quién decide volver al primer golpe, y perder el arma

- Cada clic del combo viaja con un dato: si el cliente volvió al primer golpe. El servidor lo respeta. Al revés no: el servidor sigue decidiendo si el combo todavía se puede continuar.
- Si el jugador pierde el arma a mitad de golpe (cambia de casilla, la tira, se rompe), el golpe se cancela, pero el siguiente espera a que pase el tiempo que le quedaba al cortado. Un clic en ese rato se guarda. El dash y los hechizos sí cortan la recuperación, como dice el diseño.

**Por qué:** salieron de la revisión de las Tareas 1 a 3 del paso 1. El servidor da 2 ticks más para encadenar, así que con un clic 11 o 12 ticks después del golpe anterior el jugador veía el golpe 1 mientras el servidor daba el siguiente. Y cambiar de arma tras el impacto permitía pegar cada 5 ticks en lugar de cada 8, con un 60 % más de daño. Tomada por el asistente el 2026-12-24, pendiente de ver por el dueño.
**Consecuencia:** `ComboState.press` recibe `startOver` y `ComboPressPayload` lo lleva (Tarea 5 del plan). Mentir en ese dato solo devuelve al golpe 1, así que no da ventaja.

---

## D-048 · Combo: los pacíficos solo reciben el golpe si les apuntas

Una mascota propia, un aliado, un aldeano o un animal pacífico que no te ataca solo puede ser el objetivo principal si la mira lo toca, o si está a 5° o menos de ella y no hay ningún enemigo en el arco. Si no, el tajo no le hace nada, tampoco cuando es el único en el arco.

**Por qué:** el diseño (sección 7.4) hace principal al más cercano a la mira "sea lo que sea". Leído tal cual, un tajo al aire con tu perro a un lado le daba el golpe completo, porque era el único en el arco. La intención del diseño es "si apuntas a una vaca, le pegas a la vaca". Tomada por el asistente el 2026-12-24, pendiente de ver por el dueño.
**Consecuencia:** `ArcRule.AIMED_DEGREES`. `StrikeExecutor` da ángulo 0 a todo objetivo cuya caja atraviesa la mirada.

---

## D-049 · Todo lo que se ve o se juega lo prueba el agente jugando

Cada función del mod tiene una escena en `src/playtest`. `./gradlew runPlaytest` abre el juego en un mundo desechable, aprieta las teclas, comprueba el resultado y guarda capturas. El agente lo hace por su cuenta, sin esperar al dueño.

**Por qué:** lo pidió el dueño el 2026-12-24 ("hazlo para todas las cosas del mod, déjalo como regla"). El primer día encontró un clic perdido que las pruebas unitarias no podían ver, y mostró otro fallo que señaló la revisión.
**Consecuencia:** reemplaza la parte de D-042 que dejaba todas las pruebas en el juego al dueño: a él le queda lo que es gusto o sensación. Es un mod aparte (`doomforge_playtest`) que no entra en el archivo publicado.

---

## D-050 · Combate propio, paso 1: detalles que el diseño no fijaba

- **Reloj:** el combo del cliente y las animaciones cuentan sus propios ticks (`AnimClock`), no la hora del mundo, que retrocede cuando el servidor va lento.
- **Encadenar:** un tajo que sigue a otro parte de la pose que se está viendo, sin volver a la de reposo. Aparece en 1 tick y se desvanece en 3.
- **Tercera persona:** el desplazamiento de los brazos se suma a donde Minecraft los puso, para que agacharse funcione. El torso se inclina poco (9° como máximo en el tercer tajo), porque más separa la cintura de las piernas.
- **Primera persona:** con un arma de combo se ve siempre el brazo, también entre golpes. Durante un tajo la mano no baja, aunque Minecraft la baje al sacar un arma o al gastarla. Sin tajo se ve el movimiento de Minecraft (cortar pasto, abrir una puerta).
- **Rechazos:** el servidor también avisa cuando corta un golpe o descarta un clic guardado, para que el cliente no muestre un tajo que no existe.
- **Daño:** `doomforge:strike` lleva etiquetas extra para comportarse como el golpe de un jugador. Los objetivos secundarios se atienden del más cercano a la mira al más lejano. Los soportes de armadura no cuentan en el arco: solo se golpean apuntándoles.

**Por qué:** salieron al construir, al mirar capturas o en las revisiones. Tomadas por el asistente el 2026-12-24.
**Consecuencia:** se quitan sin tocar el resto si el dueño prefiere otra cosa.

---

## D-051 · Cuerpo, dos hechizos y equipo: aprobado todo, detalles delegados

El dueño leyó la propuesta `docs/superpowers/specs/2026-12-24-cuerpo-y-dos-hechizos-propuesta.md` y respondió: "Todo nomas, mejora exponencialmente todo, y agrega todo lo que te pedi". Los detalles los decide el asistente y los deja escritos. También pidió "actualiza a ultracode": repartir el trabajo entre varios agentes y revisarlo con otros. Diseño: `docs/superpowers/specs/2026-12-24-cuerpo-hechizos-equipo-design.md`.

**Consecuencia:** en este trabajo no se le pregunta cada detalle; al cerrar se le entregan las decisiones tomadas y solo se le pide lo que depende del gusto.

---

## D-052 · El corazón del mod: peleas estilo souls ganadas con movilidad y habilidad

Palabras del dueño (2026-12-24): "a mí lo que más me interesa son las peleas, onda que en base a la movilidad yo pueda enfrentar mobs difíciles y complicados, estilo un soul, el parry, nuevos mobs o los mismos pero más difíciles, más inteligentes, con mejores dinámicas de peleas, más rápidos, onda que en base a mi habilidad para moverme y pelear y coordinarme pueda superarlos"; "quiero armonía brutal en la movilidad y peleas! espada y magia coordinados y fluidos con el movimiento"; "los mobs deben ser mejorados". El tono general que imagina es un RPG "onda Enshrouded". Es una referencia de sensación: no se usan nombres, arte ni contenido de ese juego ni de otros (regla 8).

Lo que pide, como criterios para el diseño:

1. **Se gana por habilidad:** moverse, leer al rival y coordinarse. La dificultad no puede venir solo de más vida o más daño.
2. **Parry** con el tiempo justo.
3. **Mobs mejores, los nuevos y los de Minecraft:** más rápidos, más inteligentes, con dinámicas de pelea propias.
4. **Espada, magia y movimiento fluyen entre sí** como una sola cosa.

Orden que propone el asistente, sin confirmar por el dueño:

1. Guardia y parry, con una postura que se rompe.
2. Mobs más rápidos y listos: ataques que se puedan leer, que esquiven, castiguen los errores y se coordinen entre ellos.
3. Espada, magia y dash encadenados sin cortes.
4. Jefes y la Bruma, para el lado RPG.

**Por qué:** hoy están las herramientas del jugador, pero no un rival que obligue a usarlas bien.
**Consecuencia:** es la etapa que sigue a cuerpo, hechizos y equipo, y el criterio para juzgar las demás. Junta el paso 4 (guardia, parry, crítico) y el paso 7 (enemigos) de D-046 con las Partes 2c, 2d y 2e. **Hay que resolver en el diseño** qué pasa con los pasos 2 y 3 de D-046 (estamina propia, quitar Epic Fight), que el dueño había puesto antes de la guardia y el parry para que el aturdido funcione sobre mobs normales. El Filo arcano (2b, espada encantada con magia) entra también aquí: no está hecho. Antes de escribir código, diseño repasado con el dueño y plan (regla 9).

---

## D-053 · Cuerpo: cómo camina, pega, hace dash y cae

- **Marcha:** se coloca el pie en el suelo y de ahí se deduce la rodilla (`anim/core/Gait`, `Leg`); no se giran ángulos a mano, para que los pies no floten ni se hundan. Un pie inclinado se apoya en el borde de la suela.
- **Clips de cuerpo entero** (dash, salto, caída, tajos): devuelven las piernas a la marcha después del contacto si el jugador se mueve, así nada patina. Sacan al jugador del agachado de Minecraft mientras duran.
- **Clips de medio cuerpo:** sentado, nadando, planeando, dormido, agachado o en el aire no tocan piernas ni cadera.
- **Cabeza:** mira siempre a donde mira el jugador; las pistas `head` de los clips son solo expresión.
- **Caída fuerte:** empieza en 2,6 de distancia de caída (3 bloques miden 2,69) y nunca interrumpe un golpe ni un hechizo.
- **Dash:** en diagonal usa el clip de adelante o atrás; en el lateral el cuerpo gira hacia la mira. El clip dura los ticks del dash más 6 de frenada.
- **Un gesto en bucle cortado** por un dash o un salto vuelve después, en el punto en el que iría.
- **Clips generados:** los tajos, dash, salto y caída salen de `tools/player_clips.py` (`python tools/player_clips.py [nombre ...]`); se edita ese archivo, no los JSON. Los gestos de hechizos sí se editan en su JSON.
- Capa, élitros y loros del hombro siguen al torso (`TorsoLayer`).

**Por qué:** salieron al construir y al mirar láminas, con otro agente revisando.

---

## D-054 · Mano con dedos y gestos de los hechizos

- Un clip en bucle admite `loop_from`: la entrada se ve una vez y se repite el resto.
- Dedos: `x` 0 es recto y 90 es puño, `z` los separa; un dedo sin pista queda a medio cerrar. En primera persona `LEFT_ARM` es la segunda mano, en espejo, y solo aparece si la otra mano está libre.
- La mano y el objeto de Minecraft se bajan con `ItemInHandRenderer.itemUsed` en cada tick, sin mixin. Un gesto cortado se hunde en 3 ticks en vez de desaparecer.
- **El proyectil sale de la mano que lanza**, no siempre de la derecha.
- Las luces de Convergencia siguen los tiempos de la configuración del servidor; los dedos, los del clip, que coinciden con los valores por defecto. Quien cambie esos tiempos verá dedos y luces a destiempo.
- Las luces de la mano y la esfera en vuelo comparten dibujo (`EnergyShapes`, `ConvergenceLook`).

**Por qué:** detalles delegados por el dueño.

---

## D-055 · Lejanía y Convergencia: reglas que el diseño no fijaba, y la tecla Y

- **Lejanía se paga no actuando:** con ella arriba no se ataca ni se lanza otro hechizo. Cae si el jugador usa un objeto (también si dispara o lanza algo en el acto), duerme o queda bloqueado. Una Repulsión ajena tampoco empuja a quien la tiene arriba. No se guarda en disco.
- Lo retenido se detiene a 1 bloque del cuerpo y se recalcula en cliente y servidor, sin marcas guardadas. Al soltar, lo que vuela sin gravedad se manda hacia abajo y una esfera de Convergencia se deshace sin dañar. Una flecha retenida que se clava en un bloque deja de estar retenida.
- Cancela también el daño de fuera causado por aliados. A un jugador hostil lo frena su propio cliente; el servidor lo empuja si no lo hace. Los vehículos no se frenan.
- **Mientras se carga Convergencia** no hay espada ni otros hechizos. Durante la carga de la Descarga, Égida y Repulsión siguen permitidas.
- **La esfera** no hiere a quien está detrás de una pared, ni al equipo ni a las mascotas de quien la lanza; la Égida la devuelve; no se guarda con el mundo; si el servidor deja romper bloques, no suelta objetos.
- **Tecla Y:** Epic Fight la usa para su rueda de gestos, que cancelaba la carga. Mientras las dos compartan tecla, DoomForge se traga la de la rueda (`EpicFightClientSilencer`); quien cambie una de las dos la recupera.

**Por qué:** detalles delegados por el dueño.
**Consecuencia:** la rueda de gestos de Epic Fight no se abre con la configuración de fábrica. Falta que el dueño diga si le importa.

---

## D-056 · Vesperita, clases de arma y esencia por armadura

- **Material** entre hierro y diamante: 750 usos, velocidad 7, +2,5 de daño, encantabilidad 20, armadura 3/7/6/2 con dureza 1. Mina lo mismo que el hierro (diamante sí, obsidiana no). La mena sale en 3 vetas de tamaño 5 por chunk, entre -64 y 16.
- **Clases de arma por etiqueta** (`doomforge:heavy_weapons`, `doomforge:light_weapons`); lo que no esté en ellas pega como espada. Pesada: tiempo x1,5, daño x1,15, empuje x1,8, alcance +1, arco x1,4. Ligera: tiempo x0,65, daño x0,9, empuje x0,4, alcance -0,75, arco x0,7. Se cambia en la configuración del servidor, sección `combat`.
- **Cambiar a otra clase de arma a mitad de golpe** lo corta, pero se respeta su recuperación: cambiar de arma no sirve para pegar más rápido. El cliente envía la casilla elegida justo antes de cada ataque.
- **Esencia:** +10 de máximo por pieza, fijo en el objeto; +25 % de recuperación con el conjunto, en `gear.vesperiteSetRegen`. Todo código que necesite el máximo o la recuperación de un jugador usa `SorceryStats.tuning(player)`, no `ServerConfig.sorcery()`.
- **Dagas:** un solo objeto con dos hojas; la segunda se dibuja si la otra mano está vacía y no lanza un hechizo. No alternan de mano: hacen falta clips propios.
- **Arte:** todas las texturas las dibuja `tools/art/vesperite.py` (Python 3 con Pillow). Los JSON de modelos, recetas y etiquetas se editan a mano.

**Por qué:** detalles delegados por el dueño.

---

## D-057 · Qué corta a qué entre espada, magia y movimiento

| Mientras... | ...esto | Pasa |
|---|---|---|
| Dura un tajo | Dash o cualquier hechizo, también **empezar a cargarlo** | Corta el tajo; antes del impacto no hace daño |
| Dura un tajo | Doble salto o caída fuerte | El tajo sigue y se ve; el salto ocurre sin su animación |
| Se mantiene un hechizo | Dash o doble salto | El cuerpo hace el movimiento; la mano y sus luces siguen a la vista y la carga no se pierde |
| Se carga la Descarga | Égida o Repulsión | Se ve su gesto y después vuelve el de la carga |

- Empezar una carga, aunque se suelte enseguida, corta el tajo pero **respeta su recuperación**: se puede soltar gratis, y si no serviría para pegar más rápido. Lanzar el hechizo sí la libera, como antes.
- **Regla general:** ningún golpe hace daño sin que se vea el arma moverse, y nada desaparece de golpe en primera persona; lo que se corta vuelve a su sitio o se hunde.

**Por qué:** salió de la revisión del conjunto. Antes, cargar un hechizo o saltar a mitad de un tajo borraba la animación, pero el golpe hacía daño igual. Es la base de "espada, magia y movimiento como una sola cosa" (D-052).
**Consecuencia:** un clip nuevo pasa por `PlayerAnimations.start`, que aplica estas reglas. La mano de un hechizo se pide con `PlayerAnimations.gesture`, no con `get`. Escenas en `FlowScenes`.

---

## D-058 · Todos los enemigos se leen, pocos son un duelo

El dueño eligió el 2026-12-24 dónde vive la dificultad de las peleas (D-052): **todos** los enemigos avisan sus golpes y son más listos; los rivales duros de verdad son **pocos y nuevos**.

**Por qué:** hay con quién practicar y a quién temer. Descartadas: que cualquier zombi sea un duelo (salir de noche o buscar minerales se vuelve agotador) y que solo cambien los enemigos nuevos (el resto del mundo se sentiría igual).
**Consecuencia:** la Parte 2e del diseño de la Etapa 2 (solo un esquive al azar en mobs de Minecraft) se queda corta: esos mobs también necesitan una preparación visible antes de pegar, sin la cual el parry es adivinar. El resto del diseño sigue en conversación con el dueño.

---

## D-059 · El rival que te mata te espera para la revancha

El dueño eligió el 2026-12-24: un rival duro que mata al jugador se queda donde lo mató, con la vida llena, hasta que el jugador vuelva.

**Por qué:** se mejora con práctica (D-052), y eso pide poder repetir la pelea. Descartadas por ahora: rivales con ruinas propias (se guarda como idea para los jefes) y un objeto que los convoque.
**Consecuencia:** reemplaza, solo para ese caso, la "Desaparición" de la sección 11 del diseño de la Etapa 2 (desaparecían como cualquier monstruo). Un rival que no te mató sigue desapareciendo si te alejas.

---

## D-060 · Lápida al morir, visible en un minimapa

Pedido del dueño (2026-12-24): que al morir "las cosas queden todas juntas", en una lápida o algo así, y tener un minimapa para verla. Responde a la pregunta de con qué se vuelve a la revancha (D-059).

Detalles propuestos por el asistente, sin confirmar: vale para cualquier muerte; no se vence; solo la abre su dueño; al tocarla, todo vuelve a su lugar de una vez, con la armadura puesta, para poder pelear en el acto; si la muerte fue en el vacío o en lava, aparece en el último suelo firme.

**Minimapa: propio** (dueño, 2026-12-24: "hagamos uno personalizado [...] para que esté a tono con el mod mío y mis ideas"). Descartados: instalar uno existente (Xaero's Minimap y JourneyMap marcan solos el lugar de la muerte; leído, sin comprobar) y una brújula sin mapa.

Propuesto por el asistente, sin confirmar: el minimapa es un proyecto con su propio diseño y va después de las peleas. Mientras tanto la lápida se encuentra por una columna de luz y un mensaje con el lugar.

---

## D-061 · Árbol de habilidades

Pedido del dueño (2026-12-24), al hablar de qué se gana al vencer a un rival: "comenzar a crear el árbol de habilidades, por ejemplo todo eso del doble jump, dash, magias, podríamos ir ganándolas"; "tener en modo creativo un botón para tenerlas todas, lo anterior aplica solo survival"; "así también hace sentido lo de los enemigos". Lo imagina "estilo enshrouded": es una referencia de estructura y sensación; nombres, arte, distribución y contenido son propios (regla 8).

**Por qué:** da un motivo para buscar a los rivales duros (D-058, D-059) y el tono RPG que pide D-052.
**Consecuencia:** cambia el resumen del proyecto, que dejaba el árbol para después de las cuatro etapas. Hoy todo está disponible desde el principio; en supervivencia dejará de estarlo.

Propuesto por el asistente, sin confirmar: el árbol es un proyecto con su propio diseño y va justo después de las peleas, que ya se construyen preguntando "¿este jugador tiene esta habilidad?".

**Con qué se empieza** (dueño, 2026-12-25): "lo justo para pelear": combo, guardia, parry y dash en el suelo. Lo aéreo (dash en el aire, doble salto) y toda la magia se ganan. Los enemigos comunes y los rivales se miden contra ese equipo inicial: toda pelea tiene que poder ganarse solo con eso.

**Abierto:** cómo se ganan los puntos.

---

## D-062 · Una pelea completa primero

El dueño eligió el 2026-12-25 el orden de la etapa de peleas: "Parry y zombi que avisa primero; lo pruebas y luego sigo con el resto". Diseño: `docs/superpowers/specs/2026-12-25-peleas-design.md`.

1. Quitar Epic Fight y estamina propia (ya estaba en D-046).
2. Guardia, parry, racha y crítico, con el zombi que avisa. **Aquí se para** y el dueño juega.
3. Los demás monstruos y los turnos en grupo.
4. Lápida, Caballero rúnico y revancha.
5. Arcanista renegado.

**Por qué:** el parry es el corazón de las peleas y solo se puede ajustar contra alguien que avisa. Descartadas: empezar por el duelo (el enemigo más difícil sobre un parry sin ajustar) y construir por capas (media etapa haciendo parry a ciegas).
**Consecuencia:** cambia el orden de D-046: la cámara detrás del hombro pasa a después de esta etapa (propuesto por el asistente, aprobado con el diseño).
**Aprobación:** el dueño aprobó el diseño completo el 2026-12-25, con las propuestas del asistente que trae marcadas, incluidas las de D-060 (lápida) y D-061 (el árbol va después de las peleas).

---

## D-063 · Epic Fight fuera, estamina propia y un solo lugar para las defensas

DoomForge ya no usa ni necesita Epic Fight. Es la Parte 1 de las peleas (D-062) y los pasos 2 y 3 de D-046. Plan: `docs/superpowers/plans/2026-12-25-peleas-parte-1.md`, aprobado por el dueño el 2026-12-25.

1. **Estamina propia:** 15 de máximo; el dash cuesta 3 (1,5 desde D-076) y el doble salto 2; vuelve a 3 por segundo después de 20 ticks sin gastar. Se guarda con el mundo y se llena al morir. La armadura no encarece nada.
2. **Defensas:** solo `DefenseListener` decide, en este orden: Lejanía, Égida, dash. La Égida va antes para que un golpe en el escudo se vea y se oiga también en medio de un dash. La guardia y el parry se suman ahí.
3. **Etiquetas propias:** `doomforge:bypass_dodge` (el dash no lo evita) y `doomforge:unblockable` (la Égida no lo para; reúne `unblockable` y `guard_puncture`, que eran de Epic Fight). Están vacías hasta que haya golpes así.
4. **Se va el modo batalla:** la opción `requireBattleMode`, sus reglas y el motivo de rechazo `WRONG_MODE`. `showStaminaOutsideBattleMode` pasa a llamarse `showStaminaBar`; quien la tuviera cambiada vuelve al valor por defecto.
5. **Los bloqueos `LOCKED` y `MOVEMENT_LOCKED` se quedan** aunque nada los encienda: los usará el aturdido de la Parte 2.

**Por qué:** la guardia y el parry se construyen sobre un golpe entrante que solo mira nuestro código. La cuenta de la estamina es la de antes en lo que cuesta; la recuperación es pareja en vez de acelerada, para que se pueda leer.
**Qué se pierde en un mundo viejo** (comprobado abriendo uno sin Epic Fight): sus objetos, en el inventario, en cofres, en cajas de shulker y en manos de los mobs; sus efectos y sus atributos. Nada más: lo de Minecraft y lo de DoomForge sigue ahí, también dentro de la misma caja.
**Qué cambia al jugar:** los enemigos vuelven a moverse y pegar como en Minecraft hasta la Parte 2, sin contorno, flecha ni barra de vida; el jugador ya no queda aturdido al caer ni al recibir golpes, así que una caída ya no corta la Lejanía.
**Consecuencia:** nada importa ni declara Epic Fight; lo vigila la primera comprobación de `AGENTS.md`. El mundo viejo de prueba está en `build/old-world` (no va en git; `gradlew clean` lo borra) y se abre con `runPlaytest -Pworld=build/old-world`. Lo creó la escena `old-world-make`, que está en el historial de git (commit `0762c09`).

---

## Plantilla para decisiones nuevas

```markdown
## D-0NN · Título corto

Qué se decidió, en una o dos frases.

**Por qué:** la razón, y qué alternativas se descartaron.
**Consecuencia:** qué cambia para quien escribe código.
```

Y una fila en la tabla del principio.

## D-064 · La primera versión completa, delegada

Pedido del dueño (2026-12-25): "continua hasta terminar todo el mod. Propon mejoras, y crea un mod con core, con ideas creativas y originales siguiendo mi intencion de hacer un Soul + enshrouded + Valheim, desde el movimiento MUY AGIL, hasta las habilidades hechiceria, armas, etc. No es necesario hacerlo gigante, pero si que esta primera version tenga un sentido de principio a fin. Esto incluye agregar mobs, y un MOB final mas dificil que la dragona, ruinas, mazmorras, etc."

**Qué cambia:**

- El diseño es `docs/superpowers/specs/2026-12-25-primera-version-design.md`. Lo escribió el asistente y el dueño todavía no lo vio: todo se puede corregir.
- Se salta la parada que las peleas tenían después de la Parte 2 para que el dueño ajustara el parry. Las partes 2 a 5 se construyen seguidas, junto con el árbol, la Bruma, las ruinas, la mazmorra y el final.
- La regla "una etapa, un plan, repasado con el dueño" se cumple con un solo plan para toda la versión, sin el repaso previo.
- El árbol, el minimapa y la cámara detrás del hombro, que iban después de las peleas, entran en esta versión (cierra lo abierto en D-060 y D-061).

## D-065 · Cimientos de la primera versión: lo que el diseño no decía

Lo que decidieron los agentes que construyeron la primera tanda, y el asistente al unirla. Todo se puede cambiar; casi todo tiene su número en la configuración.

**Enemigos que avisan**

- La Repulsión solo aturde si la lanza un jugador. Un jugador aturdido no puede caminar ni saltar, nada más.
- Los golpes de los mobs propios no dependen del interruptor `enemiesEnabled`: no tienen un ataque de Minecraft al que volver.
- Si el modelo de un monstruo lo cambió otro mod, no se reemplaza: se inclina entero.
- Con avisos de 14 ticks y golpes separados por 15, en la práctica solo un zombi avisa a la vez, aunque haya dos turnos.
- Una sola etiqueta dice a quién nada aturde: `doomforge:never_staggered` (dragona, wither, warden). Se quitó la segunda que había creado la guardia.
- Un golpe propio dice él mismo si se puede cubrir o parar (`Blow.defences`); eso manda sobre las etiquetas de daño.

**Guardia, parry y crítico**

- Con la guardia arriba se camina al 79 % de la velocidad. Un parry al jugador le cuesta 8 ticks más; el dash sigue libre como salida.
- El crítico rompe la guardia de otro jugador, pero se puede parar. La racha se pierde solo por daño de un ser vivo, no por caídas.
- El destello del parry es blanco. En primera persona la hoja queda bajo la mira para no tapar al enemigo.
- Mantener el clic es pedir el crítico: hacer clics sueltos y rápidos no lo es.

**Movimiento**

- El impulso cuenta también si se salta durante el dash, no solo después. "Misma cara" es misma dirección y mismo plano; un muro de un bloque da doble salto, no salto de pared.
- Durante 6 ticks tras el salto de pared, las teclas hacia esa pared no hacen nada. El planeo solo se abre con una pulsación hecha en el aire.
- Las pulsaciones se guardan unos ticks: salto 6, dash 4. Lanzar hechizos planeando se permite; solo los golpes cierran las alas.
- Con la cámara al hombro, la mira se dibuja donde el golpe cae de verdad: queda un poco a la izquierda del centro.

**Fragua, árbol y frasco**

- La fragua no se rompe en supervivencia. El ascua por encenderla es por jugador, también si otro la encendió antes.
- La primera vez, la pantalla se abre tras 50 ticks, para que se vea el fuego. Viajar también es descansar en la fragua de llegada.
- El frasco solo lo corta el daño de alguien; quemarse o caer no. Se rechaza con la vida llena.
- Cada fragua tiene un nombre hecho al azar. El templado cambia el nombre propio del objeto, no el que le pusiste en un yunque.

**Bruma**

- La vista se corta a 40 bloques, no a 32, para que un mob a 30 todavía se lea. El campo queda atado al primer punto de aparición del mundo: moverlo después no pone niebla sobre una casa.
- Oleadas del corazón: 3 Cenizos; después 2 Cenizos, 1 Ánima y 1 Centinela. Pasar a Pacífico durante la pelea cuenta como irse.
- Los habitantes salen de un archivo de datos con pesos, no de una etiqueta.

**Lápida y mapa**

- La lápida es de hierro con vetas de ascua, pero su runa, su luz y su marca son verdes, para no confundirla con una fragua. La luz ignora la Bruma a propósito.
- Con el inventario lleno nunca se cambia lo que llevas por lo de la lápida: lo viejo espera ahí. Morir sobre el vacío del End cuenta como el vacío.
- El mapa deja el norte arriba y pega al borde solo las tres marcas más cercanas de cada tipo.

**Por qué quedan escritas:** varias parecen errores si no se sabe que son a propósito.

## D-066 · Segunda tanda: lo que el diseño no decía, o cambió

Lo decidieron los agentes que la construyeron, y el asistente al unirla. Los números están en la configuración.

**Números que cambiaron del diseño**, porque en duelos simulados el resultado no era el que pide la sección 14 de las peleas:

- *Caballero rúnico:* vida 100 (era 80), armadura 10 (era 8), tajo 8 (era 6), pausas más cortas, y se cubre más contra quien solo aporrea.
- *Arcanista renegado:* vida 80 (era 40), armadura 4, Descarga 7, y se mueve y empuja más seguido.
- *Vhal:* su postura se recupera a 10 por segundo tras 80 ticks sin golpes (era 15 tras 40), porque un buen jugador casi nunca lo quebraba. Recibe el 70 % del golpe cuando descansa, fue parado o está quebrado, y el 25 % el resto; nunca más de 40 por golpe. Las flechas de lejos las aparta.

**Picada, Filo arcano y armas**

- La altura de la picada cuenta desde lo más alto de la caída; el doble salto la reinicia. No gasta estamina.
- El corte del Filo solo hiere a enemigos o a quien acabas de golpear. Una Égida lo devuelve con todo su alcance.
- El Filo no se guarda: se apaga al morir, al salir y al cambiar de dimensión. Sin un arma del combo se rechaza con un mensaje.
- Las cuatro armas de guardián no tienen receta. Daño y velocidad: Juramento 7,5 y 1,6; Aguja velada 5,5 y 2,4; Rompeyunques 10 y 1,0; Última Hoja 8,5 y 1,6.

**Mobs de la Bruma**

- El Acechante pierde la paciencia a los 22 segundos: mirarlo fijo no lo detiene para siempre.
- El escudo del Centinela también para flechas. Los orbes del Ánima se apagan si ella cae. En la Bruma viene siempre con dos Cenizos.
- Un mob apagado en la configuración se reemplaza por un zombi momificado en las oleadas del corazón, para que se pueda terminar.
- Usos de la ceniza: pólvora, tinte gris y compost.

**Rivales**

- Aparecen poco: tras 20 minutos sin ver uno, 4 % cada 400 ticks, a 28 o más bloques, nunca junto a la luz.
- Si te escondes, sanan; si te vas lejos, vuelven a su lugar y sanan rápido. Caer o quemarte mientras peleas con uno cuenta como que te mató él.
- Una Descarga de un mob devuelta con la Égida vuelve a toda velocidad hacia donde va quien la lanzó. Un hechizo de un monstruo no hiere a otros monstruos con los que no pelea.
- El Caballero suelta a veces una espada con runas.

**Ruinas**

- Separación en chunks: fragua 12, bastión 19, torre 22, hondonada 18. En 1.000 mundos simulados siempre hubo una fragua a menos de 700 bloques del inicio.
- La fragua caída no tiene Rescoldo: es el primer lugar de descanso. A veces guarda un mapa hacia un bastión o una torre.
- En las ruinas no aparecen monstruos de Minecraft, salvo en la fragua.
- La hondonada no tiene cofre: el premio es el corazón.

**Fundición hundida**

- Solo la sala de Gorm es irrompible, y solo mientras él vive. El resto se puede excavar. La puerta siempre se abre desde dentro y, una vez abierta, así queda.
- Los chorros de fuego los para la Égida y los cruza el dash; la guardia no.
- No cuenta como fragua para el Ascua guía: primero lleva a la fragua caída.
- Los textos de sus estelas son los de quien construyó la mazmorra; se descartaron dos de las ruinas que los contradecían.

**La Fragua Honda y Vhal**

- La fuerza de su Eco se recuerda por jugador; la Bruma dorada, por mundo. Ganan todos los que estén vivos en la sala cuando cae.
- Caer a la lava cuesta 6 de vida y te devuelve al suelo de la sala.

**Guardianes** (la base; se construyen en la tercera tanda)

- Ganan todos los que estén vivos en su sala: sello, ascuas y, la primera vez, el arma, que solo puede recoger su dueño.
- Las lápidas de quienes mata un guardián quedan en la entrada.

**Por qué quedan escritas:** cambian números que el dueño leyó en el diseño, o parecen errores si no se sabe que son a propósito.

## D-067 · Tercera tanda: guardianes, camino y correcciones

Lo decidieron los agentes que la construyeron, y el asistente al unirla. Los números están en la configuración, salvo donde se dice.

**Oren**

- Vida 160 (el diseño decía 140): con 140, un buen jugador simulado lo vencía en 60 segundos, el mínimo pedido. Con 160 son 68, y quien juega sin fallos sigue saliendo ileso.
- Su placa deja pasar el 25 % del daño mientras está de pie. Se le vence con parry, no cambiando golpes.
- Mientras clava la espada nada lo hiere; después queda de rodillas y abierto. Bajo juramento no hace golpes rojos ni guardia brillante: el juramento invita al parry. Vuelve a los 20 segundos de acabar.
- Sus primeros tajos son los del Caballero rúnico: lo aprendido con él sirve aquí.

**Ysra**

- Sus velos dejan pasar el 60 % del daño, salvo cuando conjura o está aturdida. Quien la espera donde va a aparecer la deja tambaleando.
- Apagar la luz no se puede interrumpir, pero mientras lo hace recibe el daño entero.
- Su Repulsión empuja más que la del Arcanista (no está en la configuración) porque con menos nunca pasaba el borde de la torre.
- Espera 60 segundos a quien cae y sigue vivo; después vuelve a estar entera.

**Gorm**

- Sus golpes sobre la coraza cerrada entran al 15 %; por la espalda, 60 %; crítico 50 %; picada 80 %; abierto, 100 %. Nunca más de 30 por golpe. Se le abre con los pilares: el parry solo le aparta el brazo.
- Los pilares crecen de nuevo si la pelea se corta, y esperan a quien esté encima.
- Solo pelea con quien está en su sala, y solo ellos pueden herirlo.

**Los tres**

- Salir del mundo a mitad de la pelea la termina: el guardián vuelve entero.
- Quien pelea con un guardián es solo suyo: otro rival no se mete, salvo que lo golpees. Antes, el caballero de la puerta del bastión seguía al jugador hasta el duelo con Oren.
- Apagado en la configuración, su trampa no despierta nunca, y su sello no se puede ganar en ese mundo.

**El camino**

- La brasa guía elige al guardián por distancia, sellos y habilidades. Gorm cuenta como 1,6 veces más lejos. Busca en segundo plano, hasta 6000 bloques; antes una sola pregunta podía congelar el juego un segundo.
- Los lugares vencidos siguen en el mapa, apagados. Quien ya tenía habilidades al estrenar esta versión no recibe consejos de principiante.
- La pregunta de Minecraft por "ajustes experimentales" al crear un mundo se deja: viene de tener una dimensión propia, y no se encontró una forma limpia de evitarla.

**Correcciones que cambian una regla**

- La Descarga hiere aunque acabes de dar un golpe; también la del Arcanista y el orbe devuelto.
- La onda del Rompeyunques se cubre pero no se para. Las ondas por el suelo no cruzan paredes.
- La picada también golpea a quien vuela y atraviesas al caer.
- El parry a Vhal corta también lo que su golpe iba a hacer en el suelo. En su tercera forma descansa 40 ticks tras cada cadena, un descanso que se ve.
- Cuando el final ha terminado, quien se quede en la sala vuelve a su sitio si baja otro jugador.
- En Pacífico, un corazón de la Bruma se duerme y empieza de nuevo. Una oleada cuyos mobs se pierden sale otra vez: no cuenta como ganada.
- El servidor decide la niebla que ve cada jugador.
- La Fundición cede ante aldeas, puestos de saqueadores y portales. En un mundo ya empezado, las que aún no se generaron pueden cambiar de sitio.
- Los rivales y guardianes tienen su propia barra de vida, con la postura debajo.

## D-068 · Reglas que salieron de la revisión final

Lo decidió el asistente al corregir lo que encontró la revisión final (D-064).

- **El abanico de Ysra es un solo golpe.** De cerca llegaban sus tres descargas a la vez (19,5 de daño). La Descarga sigue hiriendo aunque acabes de recibir otro golpe (D-067), pero dos descargas del mismo monstruo casi seguidas cuentan como una. Las del jugador no cambian.
- **Ysra no se deja matar desde la escalera.** Espera a quien cayó, pero si la hieren desde abajo y lo ve, contesta. Volver al borde después de una caída larga no la cura.
- **Nadie entierra a Gorm.** Si pasa un segundo por debajo de su propio suelo, la escoria tapa el hoyo y lo sube, a él y a quien esté dentro.
- **Apagar las ruinas o la Fundición en la configuración solo afecta a tierra nueva.** Las que ya están siguen en el mapa y el Ascua guía las encuentra.
- **El Corazón de Bruma se rompe con el arma en la mano,** menos mientras quede quien lo guarde: ahí el clic es para pelear.
- **El árbol dice de dónde salen las ascuas** cuando te faltan.
- **Un blaze no se eleva mientras avisa su golpe de cerca.** Antes podía avisar y pegar por encima de tu cabeza.
- **La escoria de Gorm nunca cae delante de quien camina.** Si el sitio donde estás ya tiene marca, la siguiente cae a un lado o detrás. Antes podía caer justo donde ibas a pisar.
- **El arco que avisa de un golpe por la espalda va por encima de los corazones y las barras,** nunca debajo.
- **La Descarga que alguien carga se ve en su mano desde fuera,** como ya pasaba con la Convergencia.
- **Un estanque junto a una ruina no se derrama dentro.** La orilla que la toca sube hasta la superficie del agua o la lava.
- **Donde hay una ruina no nace una laguna de lava.** Una laguna puede empezar en el trozo de mundo vecino y meterse en una ruina ya construida; ni la orilla ni los bloques de la ruina lo evitan. Se reemplazan los dos archivos de Minecraft que las colocan (`lake_lava_surface` y `lake_lava_underground`), iguales salvo por el filtro `doomforge:clear_of_ruins`. Si otro mod también reemplaza esos archivos, vale solo uno de los dos. Solo vale para tierra nueva.
- **La luz que avisa si un golpe se para o se esquiva va al lado de la cabeza** del Caballero y de Oren, del lado de la espada. Encima, a distancia de espada, la tapaba su barra de vida.
- **Un rival no se acerca a menos de 1,3 bloques al dar el paso de su golpe.** Más cerca, su cuerpo tapaba la vista de quien se cubre (`MakesBlows.stepsUpTo`).
- **Vhal golpea por encima de su yunque.** Con él en medio no puede dar el paso de cada golpe, así que alcanza sin moverse lo mismo que alcanzaría dándolo. Antes, quien se quedaba detrás pasaba casi 8 segundos sin recibir nada.
- **El español vale para todos los países.** Minecraft pasa al inglés, no al español de España, si falta la variante; al compilar se copia el mismo archivo para Argentina, Chile, Ecuador, México, Uruguay y Venezuela.

## D-069 · La saga

El dueño pidió historia, misiones, aliados, parkour, duelos de espada, sigilo, habilidades nuevas y tutoriales. Fijó la prioridad: "lo ultimo que creo que es muy relevante es la jugabilidad, eso sera nuestro fuerto, el movimiento, el movimiento con armas, saltos, dashes, parrys, rolls, secuencias de ataques articulaciones, agilidad, rapidez, timmings, golpes criticos, eso es lo que desafiara a todo!". Y delegó: "sigue hasta terminar el diseño y el plan completo; una vez lo termines comienza el desarrollo nomas".

- **La jugabilidad manda.** `docs/superpowers/specs/saga/nucleo.md` gana a cualquier otro documento de la saga.
- **Esto cambia D-064,** que dejaba fuera personajes, misiones y refugio: eso valía para la primera versión.
- **Se entrega por partes que se juegan.** Primero la Arena; si no da ganas de repetir, no se construye encima.
- Todo lo nuevo del combate va tras un interruptor apagado (`combat.newCore`) hasta cerrar la primera entrega.
- La mano izquierda (poción, escudo) sigue ganando al clic derecho, como hoy.
- **El diseño completo está cerrado** (2026-12-25): portada en `docs/superpowers/specs/saga/README.md` y orden de obra en `docs/superpowers/plans/2026-12-25-saga-hoja-de-ruta.md`. Tres críticos hallaron 78 fallos y se corrigieron antes de guardarlo.
- **Siete entregas** (E1 a E7), cada una jugable sola. Los números de las partes son cálculo: se confirman al construir.
- **D-049 sigue igual** (dueño, 2026-12-25; cambiado por D-078 el 2026-12-29). Se le propuso correr la partida completa solo al cerrar cada entrega y contestó: "No, en cada cambio". Ninguna tarea se da por terminada sin ella.

## D-070 · La rama Hojas gemelas

**Nombre:** se llamó «wawi» hasta el 2026-12-26, cuando el dueño pidió uno más adecuado. «Hojas gemelas» lo eligió el asistente. En el código es `twinblades`; ningún dato guardado usa el nombre.

El dueño pidió una rama del árbol "enfocad[a] en las habilidades" de Soshiro Hoshina, de *Kaiju No. 8*, "y llamale \"wawi\"". Diseño: `docs/superpowers/specs/2026-12-25-hojas-gemelas-design.md`.

- **Se inspira en el estilo, no copia:** nombres de técnicas, dibujos y sonidos son propios (reglas 5 y 8 de `AGENTS.md`), como se hizo con Lejanía y Convergencia.
- **Sin teclas nuevas:** la forma sale al pegar mientras te cubres, y depende de la situación.
- **Vhal da 9 ascuas:** el árbol cuesta 36 y hay 39, así siguen sobrando 3 y nadie tiene que encontrar cada fuente.
- **El árbol sí crece.** Las partes de la saga decían que no cambiaba; eso vale para los dones de la historia, que siguen fuera de él.
- **El Contrafilo sale antes que la Tormenta** cuando valen los dos. Al revés, con la racha llena el Contrafilo no se veía nunca y la rama ganaba a la espada por 12 a 30 %.
- **Números:** Doble filo repite cada golpe con un 15 %. En la simulación contra el Caballero, quien aporrea con dagas gana el 19 % (la meta era 25 % o menos) y un buen jugador tarda lo mismo que con espada.

## D-071 · Arena A: lo que se decidió al construirla

Todo va tras `combat.newCore`, apagado de fábrica. Números finales: `docs/superpowers/specs/saga/nucleo.md`, secciones 7, 8 y 12.

- **El crítico solo sale si lo pides.** Antes, un clic cualquiera cerca de un enemigo abierto lo gastaba.
- **Se cerraron los trucos que ganaban al Caballero casi sin habilidad,** como caminar hacia atrás y pegar. Quedan dos a la vista, para que los juzgue el dueño: dash sin dejar de golpear (62 %) y mandoble tras la guardia (44 %).
- **Lo que da un parry cuenta en los dos lados desde que el jugador se entera.** El servidor decide el parry y da racha, estamina y apertura en el acto; las manos libres y el contraataque valen desde que el cliente contesta (`UnheardParries`). Así pantalla y servidor muestran los mismos golpes con hasta 6 ticks de retraso por lado. El servidor cuenta los golpes por sí mismo: los números que manda el cliente no le dan ventaja.
- **En creativo, C y X no lanzan hechizos** mientras coincidan con las teclas de Minecraft para guardar la barra. V y N sí.
- **A Gorm y a Vhal no los abre un dash justo a tiempo.** Es a propósito; la guía lo dice.
- **Quien recibe un parry ya no ve la cámara acercarse de golpe.** Era un efecto de frenar al jugador, también en el combate de hoy.

**Límites conocidos:** con retraso, si un golpe te quita la racha y aún no lo sabes, un crítico o una Tormenta puede empezar en pantalla y cortarse (262 de 14.700 peleas simuladas con dagas). La esquiva justa cuenta en el servidor en el acto y quizá tenga el mismo desajuste que tenía el parry: no se simuló.

## D-072 · La guía rápida

El dueño preguntó si había una guía dentro del mod y contestó "Sí, agrégala". Diseño: `docs/superpowers/specs/2026-12-26-guia-rapida-design.md`.

- **Está en la pantalla de la tecla K,** la última pestaña, para no mover las demás. Un consejo la presenta una vez, también en mundos viejos.
- **Dice solo lo que vale en ese mundo y para ese jugador:** teclas reales, siguiente paso con la misma regla del Ascua guía, y lo que la configuración tenga encendido.
- **No adelanta la historia:** no nombra a Vhal ni a los guardianes.
- **Sin cubrir:** en modo extremo dice que vuelves a la fragua; en pacífico puede mandarte a un Corazón de Bruma, que ahí no se abre.

## D-073 · Qué corta una embestida

Antes, cualquier roce con un muro acababa la embestida de Gorm, de Vhal y de los mobs que embisten. Ponerse contra la pared era un refugio que nadie había diseñado.

- **La corta lo que tiene delante** (`Lunge.stops`): si avanza menos del 85 % de lo que quería, unos 30 grados contra el muro.
- **En muros escalonados cuenta la dirección** (`Lunge.headOn`): las esquinas de la sala de Gorm y el borde redondo de la de Vhal.
- **Un pilar siempre abre a Gorm,** aunque solo lo roce: es la regla de esa pelea.
- **Vhal no embiste, ni lanza la estocada ni da el paso, si su yunque está en medio.** Lo rodea.
- **Gorm mide 1.95 de ancho y no 2,** para que Minecraft le encuentre camino junto a los muros.

## D-074 · Un rival solo se va y se cura si huyes tú

El dueño eligió el 2026-12-27: "Curarse solo si huyo. Si es él quien retrocede, sigue peleando y no recupera vida". Antes la distancia se medía desde donde empezó la pelea, sin mirar quién la alejaba, y el Arcanista, que pelea retrocediendo, se curaba entero cuando iba perdiendo.

- **Cuenta solo lo que huyes con él detrás** (`Tether`): ni lo que retrocede él, ni lo que camina hasta quien le dispara quieto desde lejos. Los límites no cambian: 40 bloques el errante, 24 el que espera la revancha.
- **Volver a pegarle de cerca borra la cuenta:** quien se aparta de un golpe y regresa no está huyendo.
- **Vale para el Caballero y el Arcanista, errantes o en espera.** Oren, Ysra y Gorm siguen atados a su sala.
- **Si te mata a más de 24 bloques de su puesto, su puesto pasa a ser ese sitio.** Si no, quedaría lejos de tu lápida (D-059). Lo decidió el asistente.

**Sin cambiar:** si no puede alcanzarte, sigue escondiéndose y curándose (diseño de peleas, 10.1). Con varios jugadores, si huye aquel a quien persigue, se va aunque otro siga pegándole.

## D-075 · La saga se construye entera antes de que el dueño la juegue

El dueño, el 2026-12-28: "sigue entonces hasta terminarlo, pq lo probare al final ya en el mundo y con el mod listo y todo listo, y ahi ya corregire si es necesario, pero deja listo el mod!".

- **Cambia D-069 y la hoja de ruta de la saga:** los altos ("juegas tú") ya no detienen la obra. Tampoco la Arena A, que sigue sin juicio de nadie.
- **Lo que juzgaba el dueño en cada alto queda anotado,** sin darlo por aprobado, en la lista de pruebas de esa entrega. Lo que se puede medir lo mide el robot.
- **En la tabla "Lo que decides tú" de la hoja de ruta vale la columna "Elijo"** mientras el dueño no diga otra cosa. Son elecciones del asistente, no respuestas suyas.
- **No cambia:** la partida completa en cada cambio (D-049; sí cambió después, en D-078), `main` sin tocar y nada subido a GitHub hasta que lo pida.

**Riesgo que se acepta:** si el combate de la Arena no gusta, habrá que retocar también lo construido encima.

## D-076 · Dash a mitad de precio y todos los que duelan, más rápidos

El dueño, el 2026-12-28: "el dash consume demasiada energia, y los movimientos de steve son lentos, se puede hacer mas rapido a steve ?". Los números los eligió el asistente, midiendo con el simulador; el dueño aún no los ha probado.

| Qué | Antes | Ahora |
|---|---|---|
| Dash | 3 de estamina: 5 con la barra llena | 1,5: 10 con la barra llena |
| Rodar (núcleo nuevo) | 2,5 | 1,5 |
| Andar y correr | 4,3 y 5,6 bloques por segundo | 5,2 y 6,7 (+20 %) |
| Rivales y Vhal: andar y paso de cada golpe | El suyo | El suyo, +20 %. Ysra, +38 % al andar |

- **Por qué corren también los rivales:** con solo Steve más rápido, retroceder con dash y pegar ganaba al Caballero en el 77 % de los duelos, y dispararle corriendo en el 100 %, sin un rasguño. Con el mismo aumento para ambos quedan en 8 % y 1 %.
- **Por qué Ysra más:** igual de rápida que los demás, quien solo machaca el botón le ganaba en el 44 %. Con un 15 % más al andar, en el 7 %.
- **Por qué rodar no cuesta menos que el dash:** a 1, rodar y pegar sin mirar ganaba el 21 %. La meta es 10 % como mucho.
- **Los mobs corrientes no cambian.** Contra ellos Steve sí gana ventaja.
- **El campo de visión no cambia** (`SteadyView`): Minecraft lo abre con la velocidad, y aquí sería para siempre.
- **Claves nuevas,** `dashCost` y `moveSpeedBonus`, en `doomforge-server.toml`. La vieja `airDashCost` deja de leerse, para que ningún mundo guardado se quede con el precio de antes. Los rivales siguen a `moveSpeedBonus`: a 0, todo anda como en Minecraft.

**Precio que se acepta:** pegado al Caballero, a menos de 2,5 bloques, su cadena de tres ya no se esquiva entera solo con dash hacia atrás si se empieza tarde. La guardia la para siempre, y cada tajo suelto se sigue esquivando. **Con el núcleo nuevo, que sigue apagado, Vhal queda demasiado fácil para quien vive del dash:** 86 % (era 58 %), y la meta es 35 % como mucho. Con las reglas de hoy, 7 %. Hay que ajustarlo antes de encender ese núcleo.

Quien pulsa dash siempre que puede y pega gana algo más que antes al Caballero: 52 % con las reglas de hoy (era 46 %) y 70 % con el núcleo nuevo (era 62 %).

## D-077 · La espada se ve en primera persona, con una estela de acero

El dueño, el 2026-12-28: "en primera persona, o sea en el pov, no se ve mucho la animacion de las espadas...". En las láminas la hoja llegaba de canto, tapada por la barra de objetos, y el corte duraba una imagen.

- **La hoja enseña la cara y cruza el centro de la vista** en los golpes de espada, crítico, dash, rodar, rebote y Hojas gemelas. Solo cambian las pistas de primera persona: ni tiempos, ni daño, ni alcance, ni la tercera persona.
- **Las armas de combo dejan una estela pálida de 2 ticks,** en las dos vistas, siempre más débil que la violeta de las Hojas gemelas, que sigue distinguiendo a esa rama.
- **Se ve con `combat.newCore` encendido o apagado:** es solo dibujo.
- **Un hacha corriente no es arma de combo** y conserva el golpe de Minecraft.

## D-078 · La partida completa, al cerrar cada entrega

El dueño, el 2026-12-29, al preguntar cómo agilizar la obra, eligió: "Partida por entrega. Pruebo lo tocado en cada cambio y juego todo al cerrar cada entrega". Reemplaza su "No, en cada cambio" del 2026-12-25.

- **En cada cambio:** `build` en verde, las comprobaciones de `AGENTS.md`, las escenas tocadas y las de su mismo sistema sin fallos, con sus láminas miradas, y `runServer` salvo que el cambio toque solo `core` o documentación.
- **Al cerrar cada entrega (E1 a E7):** la partida completa sin fallos, el mundo con terreno, los mundos de muestra y todas las láminas miradas. Sin eso la entrega no está terminada.
- **Un cambio que toca a todos** (velocidad, estamina, dibujo del cuerpo, red) cuenta como tocar todos los sistemas que lo usan: se juegan sus escenas, no solo las nuevas.
- **Se sabe lo que cuesta:** un fallo entre sistemas puede verse más tarde y costar más encontrarlo.
- **El primer paquete** (dash, velocidad, espadas, simulador y mundos de muestra) ya tuvo su partida completa el 2026-12-29: 15 fallos de 3134. Tras corregirlos se repiten solo las escenas tocadas.

## D-079 · Primero construir todo, después probar y mejorar

El dueño, el 2026-12-29: "no quiero que pruebas de inmediato en cada entrega solo termina el mod, a base de codigo, y cada vez que lo termines, lo pruebas y ahi evalues que cosas deben mejorar o solucionarlo, necesito primero, desarrollo principio a fin, y luego testeo de las distintas cosas implementadas, ahi una mejora continua". Reemplaza a D-078 y, mientras se construye, suspende lo que D-049 pide en cada cambio.

- **Mientras se construye (E1 a E7) nadie abre el juego.** Ni `runPlaytest`, ni `runPlaytestPair`, ni láminas.
- **Sí siguen:** compilar, las pruebas unitarias, las comprobaciones de `AGENTS.md` y la lectura del código por un agente que no lo escribió. Son parte de escribir código y duran minutos (elección del asistente).
- **Cada función trae su escena escrita y compilada,** aunque no se juegue: es lo que permitirá probar todo de una vez.
- **Lo no jugado se anota** en `docs/context/pendientes-prueba-final.md`. Nada construido así se da por probado.
- **Al terminar:** partida completa, corregir, repetir, y otra vez, hasta que salga limpia; luego juega el dueño y sigue el mismo ciclo.
- **Lo que cuesta, dicho al dueño:** los fallos aparecerán juntos al final, y algunos obligarán a rehacer cosas construidas encima.
- `main` sigue sin tocar y nada se sube sin que lo pida.

## D-080 · Vuelven las entregas progresivas

El dueño, el 2026-12-29, tras leer el riesgo de D-079: "si es mala idea entonces vuelve a las entregas progresivas". El asistente juzgó que sí lo era y volvió a lo de D-078.

- **Por qué era mala idea:** el código y sus pruebas no ven lo que falla jugando. La última partida completa encontró 15 fallos con 1869 pruebas unitarias en verde. Con 97 tareas encima unas de otras, un error temprano se descubriría al final y obligaría a rehacer lo construido sobre él.
- **Vale lo que dice D-078:** en cada cambio, las escenas tocadas y las de su sistema; la partida completa, al cerrar cada entrega (E1 a E7).
- **Dentro de una entrega se construye de corrido:** las escenas tocadas se juegan una vez, al unir cada rama, no mientras se programa.
- **De D-079 queda la lista única** `docs/context/pendientes-prueba-final.md`: lo no jugado, las dudas y lo que juzga el dueño. Se vacía al cerrar cada entrega.

## D-081 · La primera versión pública es una beta

El dueño creó la cuenta de CurseForge, guardó la clave y eligió entre tres opciones: "Beta con lo nuevo: pruebo dash, velocidad y espadas; si pasan, subo todo y publico la beta".

- **Sale de `release/0.1.0-beta`:** `join/e1-first` más los arreglos de `fix/join-rivals` y `fix/join-arena` y la ficha de `ci/store-page`. Lleva también Hojas gemelas y la guía rápida, que nunca habían llegado a `main`.
- **Fuera de la beta:** las ramas de la saga (`e1/layers`, `e1/record`, `e1/folk`), que nadie ha jugado. El núcleo de combate nuevo va dentro pero apagado (`combat.newCore`).
- **Número `0.1.0-beta.1`:** el guion la marca como beta en GitHub y en CurseForge. La definitiva será `0.1.0`.
- **Condición para publicar:** partida completa del robot, mundo con terreno y servidor sin fallos del mod, y láminas miradas.

## D-082 · El robot de pruebas: etiquetas, y nunca una partida vacía

- **Una partida sin ninguna escena falla,** también con `-Pshare`. Consecuencia: repartir en dos una selección de una sola escena hace fallar la segunda parte.
- **Las etiquetas se comprueban dos veces:** `SceneFilesTest` lee los archivos y avisa en segundos; el juego, al arrancar, tiene la última palabra.
- **Los 3 segundos de protección tras morir** se quitan solo entre escenas del robot. En `runArena`, donde juega una persona, se conservan.

## D-083 · Pies y manos a la vez

Solo con `combat.newCore`, apagado de fábrica.

- **Los gestos se mezclan como giros completos,** no ángulo por ángulo: dos gestos escriben el mismo giro con números distintos y el brazo daba vueltas.
- **El servidor avisa siempre de en qué golpe se convirtió un clic guardado.** Si coincide con lo que el jugador ve, su pantalla no hace nada. Cada clic se recuerda por separado (`ToldPresses`), porque puede haber dos esperando.
- **Si la corrección llega después del contacto,** cambian los tiempos y no el gesto.
- **La picada ocupa todo el cuerpo.** Un hechizo sostenido espera y vuelve al terminar la caída.
- **Un clic en pleno planeo sigue cerrando las alas.** Dejar que el tajo salga con ellas abiertas es de otra tarea.
- **Se admite que un pie se hunda hasta 1 píxel** en el combo (medido: 0,91) hasta que se redibujen los gestos.
- **Guardar el arma cuenta como cambiar de arma:** el golpe que el jugador vio tocar se da antes (`WeaponKind.cutBy`).
- **Riesgo aceptado:** un cliente tramposo puede adelantar cada contacto 2 ticks como mucho. No puede saltarse la recuperación.

## D-084 · Lo que la saga guarda

Todo queda detrás de `saga.enabled`, apagado de fábrica. Apagado no escribe nada en el mundo.

- **Una ficha por jugador, con secciones.** Una sección dañada empieza de cero sin arrastrar a las demás. Lo que esta versión no entiende se conserva y se vuelve a escribir.
- **La cola de dones no se guarda:** cada paso sigue abierto mientras falte alguno de sus dones ya construidos. Así nadie cobra dos veces, y quien venza hoy a un guardián cobrará cuando exista su don.
- **«Llegó tarde» se decide una vez,** al crear la ficha: basta cualquier rastro de partida anterior. Recibe sus dones descansando en las fraguas.
- **El capítulo del mundo** no baja de 2 si la niebla está dorada. El del jugador pasa a 2 cuando tiene todo lo del primero, así que en E1 se queda en 1.
- **Un don cerrado por el servidor** no se borra a quien lo tenía ni detiene la cola. Con el progreso desactivado, todos se tienen.
- **Las decisiones del mundo** se toman una vez: vale la primera respuesta.

## D-085 · Los lugares de la saga y sus escenas

- **La dimensión `held_days` existe siempre,** también con la saga apagada. El interruptor solo impide entrar.
- **Una sala está ocupada si hay alguien dentro.** No se guarda nada, así que ninguna puede quedar bloqueada.
- **Se sale** de pie en las brasas medio segundo, cayendo, con el botón del menú de pausa o al volver a abrir el mundo. No cuesta vida.
- **No se entra** perseguido, muerto, como espectador, desde la sala de la Fragua Honda ni desde otra sala del mismo lugar.
- **Dentro nada se pierde:** lo tirado vuelve, el daño para en medio corazón y lo que no cabe en la mochila espera en la ficha. Límite conocido: tras un corte, si otro entra en la sala antes de que vuelva su dueño, lo que estaba en el suelo puede perderse.
- **El premio de una escena es para quien la ve entera por primera vez.** Quien ya la vio puede acompañar a un amigo.
- **Quien muere en una escena sigue desde la línea en la que murió.**
- **Con las escenas apagadas,** todos cuentan como llegados tarde y reciben los dones en las fraguas.

## D-086 · El asistente decide el orden del trabajo

**Fecha:** 2026-12-30. **Quién:** el dueño («desde ahora tu decide»).

- El asistente elige qué tarea de la hoja de ruta sigue y continúa sin preguntar cada paso.
- **No cambia lo que ya pedía un sí expreso:** subir a GitHub, publicar una versión, borrar algo que no hizo el asistente, tocar los mundos del dueño, descargar archivos o aceptar el EULA.
- Lo que solo se juzga jugando se sigue anotando en `pendientes-prueba-final.md` (D-075).

## D-087 · La espada antes que el golpe callado

La hoja de ruta ponía 1.13 antes de 1.14 solo por ir en el mismo carril. 1.13 espera a la cornisa (1.11); 1.14 no.

- 1.14 y 1.19 se construyen a la vez que 1.11. El golpe colgado de una pared, que era de 1.14, pasa a hacerse con 1.13.
- Las paradas llamadas ALTO se saltan (D-075): 1.23 se construye sin esperar al ALTO 3.

## D-088 · Combate en el aire y posturas de los pies

Solo con `combat.newCore`.

- **Levantar** no funciona con un rival a la vista a menos de 12 bloques ni con un golpe rojo encima: ahí el salto es lo que salva. No quita postura.
- **Un vuelo da golpes o picada, nunca ambos.** Los golpes de aire empiezan tras saltar o con más de 5 ticks en el aire: bajar un bordillo no cambia el combo.
- **Si cliente y servidor no coinciden** en si el jugador está en el aire, manda el cliente dentro de su margen. Un levantar rechazado devuelve la estamina y nunca mueve al jugador.
- **Rodar al caer** se reconoce por la cuenta de la pulsación, no por cuándo llega el aviso. Así un corte de red no lo pierde y machacar la tecla no sirve.
- **Mientras se espera a rodar al caer, el servidor no ve a nadie agachado.** Si lo viera, frenaría a quien cae deprisa y lo devolvería arriba (`tech-stack.md`, 2026-12-30).
- **El golpe que levanta** se lleva a quien se le pidió, aunque el jugador mire ya a otro.
- **Deslizarse** tiene 10 ticks de espera, compartidos con rodar. Mientras dura, y aunque el servidor lo rechace, deja el cuerpo bajo donde no cabe de pie; si no, Minecraft lo arrastraría hacia atrás.
- **La picada** deja a los enemigos comunes abiertos a un crítico. Un clic guardado durante la caída sale en el tick 5; uno tardío, en el 8.
- **El mandoble que se queda dos ticks sobre el enemigo** es la pausa de impacto prevista para armas pesadas, no un fallo.

## D-089 · Los golpes esperan a quien juega con retraso

Solo con `combat.newCore`.

- **El golpe hiere a todos en el mismo tick,** tras la espera más larga (4 como mucho), pero a cada jugador se le mira en el contacto más su propio retraso. Quien desvía se resuelve primero y salva a los demás.
- **El servidor mide el retraso** (mediana de 8 preguntas). Quien aloja el mundo espera 0: un solo jugador no nota nada.
- **Un tramposo gana como mucho** 4 ticks de espera, 0,6 bloques y 20 grados de alcance, nunca contra jugadores.
- **No esperan** saltos, cargas, contacto, disparos, ondas ni marcas.
- **Límite conocido:** si la red se atasca unos 150 ms entre el clic y el contacto y el jugador corta el golpe con un dash, ese golpe no hiere. El margen del servidor son 2 ticks y es también el freno a las trampas: no se afloja.
- **Límite conocido:** un tick de vaivén de la red puede cambiar una defensa hecha en el borde de su ventana. Las escenas `pair-defends-1`, `-2` y `-4` lo enseñan cerca de una vez de cada seis; no se aflojan.

## D-090 · Sentidos de los enemigos

Con `stealth.world = ALL`; de fábrica, `OFF`. `CAMPS` aún no hace nada salvo la velocidad agachado.

- **La API es `foe.Alertness`,** no `foe.core.Awareness`: el núcleo no puede conocer jugadores de Minecraft.
- **Quien toma a un jugador como objetivo por cualquier vía** (daño, trampa, manada, Corazón, otro mod) pasa directo a pelear. Es el seguro contra enemigos dormidos para siempre.
- **Un enemigo herido que sobrevive** pelea sin gritar.
- **Dos buscan andando;** los demás miran desde su sitio.
- **Coste:** 40 miradas por tick entre todos, por turno del que más lleva esperando. En pelea, cada 10 ticks a su objetivo y cada 20 a los demás.
- **Deslizarse suena como rodar** (3 bloques). Lo puso quien unió las ramas; el diseño no lo dice.
- **Rodar tras una caída suena a caída** (8 bloques), no a rodar: salva la vida, no el silencio.

## D-091 · Zarza y Yesca

- **Nadie las coloca todavía:** lo hará la 1.30 con `Folk.settle`. Sin `saga.enabled` no hay nadie.
- **Solo se guarda su casa** (`doomforge_refuge`), nunca el cuerpo. Por eso `/kill`, el vacío y los duplicados no hacen daño.
- **Un tipo de ser por persona:** añadir a alguien es una entrada en la lista, una silueta y un modelo.
- **Con el núcleo nuevo y un arma en la mano,** un toque habla y mantener cubre; tarda hasta 5 ticks en saberlo. Con el de hoy, todo igual.
- **Si no hay sitio adonde apartarse,** se quedan y se las atraviesa. Nunca se las mueve a mano.
- **Hablar con ellas calla sus comentarios sueltos** durante 5 minutos.

## D-092 · Cada entrega se publica como beta

El dueño eligió: "Publicar cada entrega / Al cerrar y probar cada una, la subo como beta sin volver a preguntarte". Vale para E1 a E7 e incluye unir `saga` a `main`, subir `main` a GitHub y subir la etiqueta.

- **Solo una entrega cerrada:** partida completa jugada, láminas miradas, fallos corregidos y vueltos a jugar, muestras de mundos viejos sin pérdidas, `build` en verde y servidor hasta `Done (`. Con algo de eso en falta, no se publica.
- **Siempre beta** (`X.Y.Z-beta.N`). Una versión estable, retirar una publicada o cambiar la página de la tienda se le pide al dueño.
- **Una tanda suelta no se publica,** aunque esté unida y probada.
- **Al publicar se le avisa,** con lo que trae y el enlace, y se comprueba que los tres trabajos de GitHub acabaron bien.

## D-093 · Cornisas y Aliento

Con `combat.newCore`, el don «Cuerpo suelto» y `parkour.world` (de fábrica, `ALL`); el Aliento pide su don.

- **Nada se agarra solo.** Un toque de salto junto al borde cuelga; mantenerlo 4 ticks sube, y solo yendo o mirando hacia el muro.
- **No se cuelga** de vallas, muretes, verjas ni barrotes, ni de un borde con menos de medio bloque de fondo. Sí se saltan corriendo, de 0,6 a 1,5 de alto.
- **Si el servidor no ve el borde, el jugador cae;** nunca lo mueve. En pelea se cuelga 60 ticks como mucho, con dos golpes.
- **La Torre velada no se trepa por fuera** mientras Ysra viva, ni la sala de un guardián vivo. Cae ceniza y una frase lo dice.
- **Quien entra al juego en el aire** no recibe daño en esa primera caída: colgarse no se guarda.
- **El último minuto de aire de la Bruma** (o un tercio, si es menos) solo sirve para respirar: ni callar ni soplar lo gastan.
- **Soplar apaga lo que puso el mundo, no el jugador:** braseros y farolas llevan la marca `placed` si los colocó alguien. Vuelven solos a los 60 segundos. Límite: los puestos antes de esta versión no la tienen.
- **Una fragua no se apaga ni se enciende soplando.**
- **Quien queda ciego olvida también a los demás,** pero solo busca a quien sopló.

## D-094 · La espada y el registro de acciones

- **Tras un parry, el cliente adivina:** contra los de la etiqueta `never_staggered` sale la Respuesta; contra el resto, el crítico. Si falla se corrige el gesto, nunca se pierde el golpe ni la estamina. Un parry da un solo golpe.
- **Si el clic llega antes que el golpe desviado,** el servidor lo guarda hasta margen + 4 ticks y lo suelta antes de cualquier otra cosa que haga el jugador. Empezarlo antes bajaba la guardia y hería a quien había desviado bien.
- **La Respuesta y el paso adelante de la cadena son solo de la espada** en E1. El paso exige andar hacia delante y un rival casi a tiro: sin eso, aporrear ganaba a Ysra una de cada tres veces.
- **X y C se eligen en el árbol,** junto a una fragua encendida, con el hechizo marcado. Se guarda en lo que ya existía (`Skills.Chosen`).
- **`Acts` cuenta cuando se sabe el resultado,** no al empezar: quien lo use ordena por `act.tick()`. Un barrido a cinco es una acción. Depende de `saga.enabled`, no del núcleo. No se guarda en disco.
- **Al unir:** el soplo cuenta (`BLOW`, útil si ciega a quien pelea) y rodar cuenta como útil si un golpe pasa por encima. Colgarse, trepar y saltar muros no son acciones.

## D-095 · Barridos altos, cera y duelo

Con `combat.newCore`; los barridos, además, con `enemies.highSweeps`.

- **Un barrido alto empieza a 1,2 bloques:** rodar o deslizarse lo evita; agacharse o saltar, no. No se usa contra quien está un bloque más abajo, porque pasaría siempre por encima.
- **Todo enemigo nuevo es una tabla** (`FoeTable`). `FoeMove` lleva dos datos más al final.
- **Los rivales con mente giran 30 grados por tick,** no los 18 del diseño: con 18, rodar a ciegas ganaba al Caballero el 28 % de las veces.
- **Un grupo que no llega a quien está en alto** se aparta a 8 bloques, salvo quien trepa, vuela, dispara o ya está arriba.
- **Los soldados de cera** (Cirio, Cirio alto y Cabo) no los coloca nadie hasta la 1.28.
- **Cara a cara:** guardia en alto y quieto 20 ticks, de 4 a 8 bloques y con menos de 1,5 de desnivel. Golpear primero lo anula. Si se agota el tiempo no se vuelve a ofrecer. El silencio nunca tapa el aviso de un creeper, un ghast o un evocador.

## D-096 · Primero la historia, los extras al final

El dueño preguntó cómo agilizar y eligió terminar antes la historia de E2 a E7. No se quita nada: se cambia el orden.

- **Pasan al final, tras cerrar E7:** 3.12 (Golpes, Oficio, opcionales), 4.11 (hacha), 5.11 (lanza como arma), la parte de adornos y tipos de 4.10, «Los de casa» de 4.12, y las misiones opcionales de 5.10, 6.09 y 7.09, con los trozos de lugares.
- **Se quedan en su entrega,** porque la historia los usa: los encuentros con Clavo (4.12, 5.10, 6.09), las lecciones 11 y 12, el mapa de los Remansos y su cierre con cama (4.10), y la lanza que amenaza a Zarza (7.06), que es una escena y no un arma.
- El cierre de cada entrega no espera a sus extras.

## D-097 · Menos partidas repetidas al construir

Medido en las dos últimas tandas: los agentes pasan cerca del 78 % del tiempo parados, y la cuarta parte del total es cola para los dos juegos.

- **Quien construye** juega sus escenas una vez al terminar y repite solo las que fallen. **Quien revisa** juega solo lo que cambie o quiera demostrar. **Al unir** se juega lo tocado y su sistema.
- **El robot juega al doble de velocidad** (`-Pspeed=2`) al construir y al unir. Comprobado: 171 escenas, las mismas 552 comprobaciones, 487 segundos en vez de 1131, aunque la lenta tenía otro juego al lado. Lo que falle así se repite a velocidad normal.
- La partida que cierra una entrega va a velocidad normal: esa manda.
- La partida completa al cerrar cada entrega (D-080) no cambia, ni la regla de que nada se une sin jugar (D-049).

## D-098 · El robot juega sin ventana

Lo pidió el dueño: cada partida le robaba el cursor.

- `runPlaytest` y `runPlaytestPair` abren el juego con una ventana que nunca se enseña (`src/hidden`, `HiddenWindow`). Windows no da el foco a una ventana oculta, y sin foco Minecraft no puede encerrar el cursor.
- **Cómo:** el cargador de NeoForge deja elegir quién crea la ventana (`ImmediateWindowProvider`). La nuestra solo añade "invisible" a lo que hace la suya. Va en un `.jar` aparte, fuera del mod publicado, y solo en esas dos tareas.
- `runArena` y `runClient` los usa una persona y siguen con su ventana normal.
- **Ningún agente abre otra ventana del juego** mientras el dueño trabaja. Si una prueba necesita verse en pantalla, se le pide antes.

## D-099 · Cuatro veces más rápido

El dueño preguntó si se podía probar más rápido. Medido con las mismas 170 escenas (546 comprobaciones, sin el duelo con Gorm):

| Cómo | Tiempo |
|---|---|
| Velocidad normal, un juego | 1131 s (con Gorm) |
| `-Pspeed=2`, un juego | 487 s (con Gorm) |
| `-Pspeed=4`, un juego | 332 s, compilar y arrancar incluidos |
| `-Pspeed=4`, dos juegos a la vez | 244 s, compilar y arrancar incluidos |

- **Tropiezos:** con prisa, cualquier pausa del ordenador dura más ticks. En esa prueba tropezaron 3 escenas de 170; el robot las repitió a velocidad normal y pasaron. Queda escrito en el informe (`HURRIED`).
- **Sigue igual:** la partida que cierra una entrega va a velocidad normal, y las de dos jugadores también. Cambia D-097, que decía el doble de velocidad y repetir a mano.
- **No hay tercer juego a la vez:** con dos, la memoria libre bajó a 3,4 GB, porque el dueño usa el ordenador para otras cosas.

## D-100 · Comprobar cada push y publicar en GitHub

El dueño preguntó dónde se suben los mods y si se podía automatizar. Eligió: "Compruebo cada push y creo releases en GitHub por versión; sin tiendas todavía". El 2026-12-29 añadió: "Solo CurseForge".

Lleva el número 100 porque nació en una rama aparte mientras otras usaban D-100 en adelante.

- **`main` es la productiva** (dueño, 2026-12-26: "la idea es que la main sea la productiva"). Lo que está a medias vive en otras ramas y llega a `main` terminado. Una etiqueta sobre un commit que no está en `main` falla sin publicar.
- **Un solo archivo,** `.github/workflows/build.yml`: la release publica el mismo `.jar` que pasó las pruebas, no uno compilado aparte.
- **La etiqueta tiene que coincidir con `mod_version`** de `gradle.properties` (`v0.1.0` para `0.1.0`); si no, falla antes de compilar. Con guion (`v0.2.0-beta.1`) sale como versión preliminar.
- **Las notas salen de `CHANGELOG.md`** (2026-12-29), en inglés y para jugadores: la release copia la sección de su versión y CurseForge copia la release. Sin esa sección la etiqueta falla antes de compilar. Una versión con guion usa su propia sección o, si no tiene, la de su versión base. Las lee `tools/release-notes.sh`. Quien suba `mod_version` escribe la sección en el mismo commit: si falta, falla cualquier push, no solo la etiqueta.
- **La página de CurseForge está escrita** en `docs/store/curseforge.md`, con su icono y sus imágenes. Dice que la mayor parte del código se hizo con asistentes de IA.
- **`runPlaytest` y `runServer` no corren ahí.** El primero abre el juego y tarda cerca de una hora; el segundo exige aceptar el EULA. D-049 sigue igual: se corren en local.
- **CurseForge está apagado** hasta que el repositorio tenga la variable `CURSEFORGE_ID` (número del proyecto) y el secreto `CURSEFORGE_TOKEN` (la clave). Los crea el dueño en GitHub, *Settings → Secrets and variables → Actions*. La clave nunca va en un archivo ni en el chat.
- **Va en un trabajo aparte,** después de la release: si CurseForge falla, la release queda y se repite solo esa parte.
- **Lo sube `mc-publish`,** fijado a un commit exacto porque recibe la clave. Saca del `.jar` el cargador y la versión de Minecraft. El tipo de versión se le dice a mano: tomaba `v0.2.0-beta.1` por estable.
- **Lo leído de las tiendas** (2026-12-26):
  - Modrinth no admite en público proyectos hechos por entero o en su mayor parte con IA, y el código cuenta ([reglas](https://modrinth.com/legal/rules), sección 6; [detalle](https://support.modrinth.com/en/articles/16551575)). Suele permitirlos sin listar. Hay que declarar el uso de IA, y el icono y las imágenes de la página no pueden ser de IA. No está claro cómo trataría a DoomForge: conviene preguntar a su soporte.
  - En la [moderación de CurseForge](https://support.curseforge.com/en/support/solutions/articles/9000197279) no se encontró una regla así. Pide la descripción en inglés primero y un icono de 400x400.

## D-101 · Las partidas del robot, en pausa

El dueño, 2027-01-02: «las pruebas están tardando absurdamente demasiado» y «mejor solo actualiza la documentación y deja las pruebas de minecraft del mod de momento».

- **Ningún agente abre Minecraft** (`runPlaytest`, `runPlaytestPair`) hasta que el dueño lo pida. Suspende por ahora D-049 y la parte de D-080 que manda jugar en cada cambio. Compilar y las pruebas unitarias siguen.
- **Lo que quede sin jugar se anota** en `pendientes-prueba-final.md`.
- **No cambia D-092:** una beta se publica solo con la partida completa jugada. Si al llegar ahí las partidas siguen en pausa, se pregunta.
- **Propuesta del asistente para cuando se retomen, sin aprobar:** jugar una vez por entrega, con las ramas ya unidas, en vez de una vez por corrección; y como mucho dos agentes a la vez. Otra idea, sin probar: jugar las escenas en los ordenadores gratuitos de GitHub. Exige subir las ramas.
