# DoomForge: hechicería (primera versión) — documento de diseño

- **Fecha:** 2026-12-20
- **Estado:** aprobado por el dueño el 2026-12-20. El mismo día pidió sumar enemigos nuevos, la Etapa 2 y una espada encantada; eso se diseña aparte y se enlaza aquí. Revisado por un lector-constructor el 2026-12-20; sus preguntas están resueltas en las secciones 7.2 y 7.3
- **Viene de:** backlog "Hechicería tecnológica" (D-026, sección 15 del diseño general `2026-12-19-doomforge-design.md`)
- **Orden:** el dueño eligió hacerla **antes** de la Etapa 2 (enemigos duelistas). Esto cambia el orden que proponía D-026.

> **Desde D-063 el mod no usa Epic Fight.** Lo que este documento dice de su puente, su estamina, su modo batalla o su bloqueo de movimiento ya no aplica. Las etiquetas son `doomforge:bypass_dodge` y `doomforge:unblockable`; las defensas se deciden en `DefenseListener`.

## 1. Intención

El dueño quiere poderes de hechicero que mezclan magia y tecnología, inspirados en un villano de cómic que une hechicería y ciencia. Sus palabras: "quiero que la magia salga desde mí". A largo plazo imagina un "mod de industria, pero con magia", con máquinas que crean cosas. Para empezar pidió un concepto más pequeño: **solo la magia que sale del jugador**.

Se toma el **género** y el **tono**: un hechicero soberano, oscuro y autoritario, cuya energía arcana mezcla runas y circuitos. No se toma el personaje: nada de su nombre, su máscara, su armadura, su país, ni sus poderes o frases concretas (regla 8 de `AGENTS.md`).

## 2. Qué es esta versión

Tres hechizos que el jugador lanza desde la mano, con una energía propia, la **esencia arcana**:

1. **Descarga arcana:** un proyectil de energía. Si se mantiene la tecla, se carga y pega más fuerte.
2. **Égida:** un escudo de fuerza frontal y breve que bloquea golpes y desvía proyectiles.
3. **Repulsión:** una onda que sale del jugador y lanza lejos a los enemigos cercanos.

**Estética:** energía verde arcana con glifos de runas y trazos de circuito; tono oscuro y solemne. El color verde es de uso común en la fantasía y no identifica por sí solo al personaje; la forma (glifos más circuitos) es propia.

## 3. Metas, no-metas y anti-metas

**Metas**

1. Los tres hechizos se lanzan con la espada en la mano, sin cambiar de objeto.
2. Funcionan en modo normal y en modo batalla de Epic Fight, en primera y tercera persona.
3. La esencia es un recurso propio: la magia no le quita estamina al dash ni a la esquiva.
4. El servidor tiene la autoridad. Un cliente no puede lanzar sin esencia ni saltarse las recargas.
5. Cada hechizo se siente y se ve distinto: partículas y sonido propios de cada uno.

**No-metas en esta versión**

- Máquinas, industria, fabricación de artefactos (la visión grande, para después).
- Teletransporte, constructos invocados, armadura con núcleo, guantelete como objeto.
- Animaciones nuevas del personaje (se usan partículas y sonido; animaciones, después).
- Cómo se consigue la magia: en esta versión el jugador la tiene desde el inicio.
- Árbol de mejoras o niveles de hechizos.

**Anti-metas (sería un fracaso aunque funcione)**

- Que se parezca a una copia del personaje de cómic.
- Que la Égida o la Repulsión se puedan encadenar sin pausa y hagan al jugador intocable.
- Que lanzar hechizos rompa el dash, el movimiento ágil o el combate de Epic Fight.
- Que exija el modo batalla de Epic Fight.

## 4. Restricciones

- Las mismas reglas de `AGENTS.md` que la Etapa 1: un solo puente a Epic Fight, núcleo puro con pruebas, cliente separado, sin mixins, sin recursos de Epic Fight copiados, nombres propios.
- NeoForge 1.21.1 y Epic Fight 21.17.3.1, como en `docs/context/tech-stack.md`.
- Un jugador (D-024), pero un servidor dedicado debe arrancar (`runServer` hasta `Done (`).
- Sin texturas ni modelos nuevos en esta versión: solo partículas de Minecraft con color propio y sonidos de Minecraft. Así no hace falta Blockbench todavía.

## 5. Enfoques considerados

| Enfoque | Qué es | A favor | En contra |
|---|---|---|---|
| **A. Sistema propio (elegido)** | Esencia, teclas, reglas y red propias, con la misma estructura que la movilidad (núcleo puro, servidor con autoridad). Epic Fight solo se usa por el puente, para que la Égida bloquee golpes | Funciona en cualquier modo; la magia "sale de ti"; repite una estructura ya probada | Hay que hacer barra, recargas y red propias |
| B. Habilidades de Epic Fight | Cada hechizo es una habilidad en un espacio de Epic Fight (pantalla K) | Se integra con la interfaz de Epic Fight | Solo funciona en modo batalla; un espacio por categoría; su sistema de teclas está marcado como experimental; añadir espacios toca la interfaz de Epic Fight |
| C. Objeto foco | Un guantelete u objeto en la mano lanza el hechizo con clic derecho | Fácil de entender | Ocupa la mano que lleva la espada; contradice "la magia sale de mí" |

Elegido **A** por el asistente, porque el dueño describió el resultado ("que salga de mí") y dejó el cómo en sus manos.

## 6. La esencia arcana

| Valor | Inicial | Rango configurable |
|---|---|---|
| Máximo | 100 | 10–1000 |
| Recarga por segundo | 4 (unos 25 s de vacío a lleno) | 0–100 |
| Pausa antes de recargar, tras lanzar | 1,5 s (30 ticks) | 0–200 ticks |

- La esencia vive en el servidor (dato adjunto al jugador) y se sincroniza con el cliente para dibujar la barra.
- Al morir se llena de nuevo. Al salir y volver a entrar al mundo se conserva.
- **Barra:** pequeña, verde, al lado de la barra de estamina del mod (sección 8.2 de la Etapa 1 la sitúa sobre la experiencia). Se muestra cuando no está llena o durante 2 s después de lanzar. Se oculta con F1. Una opción de cliente la apaga.

## 7. Los hechizos

Todos los números son iniciales y van a la configuración del servidor.

### 7.1 Reglas comunes para lanzar

Un hechizo se rechaza si:

1. El jugador está muerto, en espectador o durmiendo.
2. Epic Fight tiene el movimiento bloqueado (en medio de un ataque o una animación), o el jugador está usando un objeto (comiendo, tensando el arco).
3. El hechizo está en recarga.
4. No hay esencia suficiente.

Se puede lanzar en el suelo, en el aire, en el agua y durante un dash. Lanzar no detiene el movimiento.

Cada hechizo tiene su tecla, cambiable en Controles, en una categoría "DoomForge: hechicería":

| Hechizo | Tecla inicial |
|---|---|
| Descarga arcana | V |
| Égida | B |
| Repulsión | N |

Ninguna choca con Minecraft ni con Epic Fight (comprobado contra sus teclas por defecto en `epicfight-integration.md`).

### 7.2 Descarga arcana

- **Tocar la tecla:** dispara un proyectil desde la mano derecha hacia donde mira la cámara. El cliente envía la dirección; el servidor la acepta con la misma tolerancia de 60° que la Égida (sección 7.3).
- **Mantener la tecla:** carga el disparo hasta 1 s (20 ticks); un círculo de glifos verdes crece en la mano. Al soltar, dispara. Mantener más de 1 s no carga más. Mantener más de 3 s cancela sin gastar.
- **Proyectil:** viaja recto, sin gravedad, a 2,5 bloques por tick, hasta 40 bloques. Golpea al primer ser vivo o bloque que toca. No rompe bloques. Deja una estela de partículas verdes con glifos.
- **Daño:** 5 sin cargar, hasta 12 con carga completa (interpolación lineal con los ticks de carga). Un empujón pequeño.
- **Costo:** 15 de esencia sin cargar, hasta 35 con carga completa (lineal). Se cobra al disparar.
- **Recarga:** 0,5 s (10 ticks) entre disparos.
- **Tipo de daño:** uno propio, `doomforge:arcane`, que cuenta como mágico y como proyectil. No ignora armadura. *(Nota del 2026-12-21: el de la Descarga es `doomforge:arcane_bolt` (ver sección 6 del diseño de la Etapa 2); `doomforge:arcane` es el de la Repulsión.)*

### 7.3 Égida

- **Al apretar:** aparece frente al jugador un escudo de glifos y circuitos verdes durante 1 s (20 ticks).
- **Frente:** la dirección de la cámara en el momento de activarla. El cono **no gira** durante el segundo que dura: queda fijo donde apuntaste (decisión del asistente: así funciona igual en primera y tercera persona y con el objetivo fijado de Epic Fight, y el cliente manda la dirección una sola vez). El cliente envía la dirección; el servidor la acepta solo si está a menos de 60° de la mirada que él conoce del jugador y, si no, usa la suya.
- **Qué bloquea:** todo daño cuyo origen esté en un cono de 120° frente a esa dirección, incluido el daño mágico con origen (pociones de bruja, colmillos de invocador, rayo de guardián). El origen es la posición de quien causa el daño o, si es un proyectil, la del proyectil. La dirección se mide entre los centros de los cuerpos, y los colmillos de invocador cuentan desde el invocador (ver D-043).
- **Qué no bloquea** (decisión del asistente, para cuidar la anti-meta "intocable"): daño sin origen (caída, fuego, veneno, ahogo, vacío), explosiones, y el daño marcado como imbloqueable: las etiquetas `minecraft:bypasses_shield` (salvo `minecraft:magic` e `minecraft:indirect_magic`, que entran en esa etiqueta por `bypasses_armor`; ver D-041) y `minecraft:bypasses_invulnerability`, y el tipo `epicfight:bypass_dodge` que usarán los ataques imbloqueables de la Etapa 2.
- **No es la invulnerabilidad del dash.** Tiene su propia regla en el núcleo. A diferencia del dash (D-014), la Égida **sigue activa mientras atacas** con animaciones de Epic Fight: está pensada para pelear detrás de ella.
- **Proyectiles:** los que lleguen por el frente se desvían: rebotan en sentido contrario con la mitad de velocidad y **pasan a ser del jugador** (decisión del dueño, 2026-12-20). Una flecha devuelta puede herir o matar al esqueleto que la disparó, y esa muerte cuenta como del jugador. Al jugador no le hacen daño. Excepciones (ver D-044): las flechas y tridentes devueltos conservan su regla de recogida; los anzuelos y las perlas de ender no se desvían; las pociones arrojadizas, el escupitajo de llama y las balas de shulker se destruyen en vez de volver.
- **Costo:** 25 de esencia al activarla.
- **Recarga:** 4 s (80 ticks) desde que se activa.
- **Mientras está activa:** el jugador se puede mover y atacar; no hay ralentización.

### 7.4 Repulsión

- **Al apretar:** una onda de energía verde sale del jugador en todas direcciones.
- **Alcance:** 5 bloques de radio.
- **Efecto:** a cada ser vivo dentro del radio (no al jugador, ni a sus mascotas, ni a aldeanos o golems de hierro), un empujón hacia afuera de fuerza 1,5 en horizontal y 0,4 hacia arriba, más 2 de daño `doomforge:arcane`. Los que están más cerca reciben el empujón completo; no se reduce con la distancia en esta versión.
- **Costo:** 30 de esencia.
- **Recarga:** 6 s (120 ticks).

## 8. Cómo funciona por dentro

### 8.1 Flujo de un hechizo

1. El cliente detecta la tecla (con flanco de subida, como el dash: mantener no repite).
2. El cliente comprueba las reglas con los datos que tiene. Si pasan, muestra al instante el efecto local (partículas en la mano, sonido) y envía una petición al servidor.
3. El servidor vuelve a comprobar las reglas con sus datos. Si pasan, cobra la esencia, arranca la recarga y ejecuta el efecto real: crea el proyectil, activa la Égida o aplica la Repulsión. El resultado lo ven todos los clientes.
4. Si el servidor rechaza, avisa al cliente para que corrija su barra y su recarga. No hay efecto real.

### 8.2 Paquetes

- `dev.doomforge.sorcery.core`: reglas puras con pruebas (reglas de lanzamiento, esencia con recarga y pausa, recargas, matemática de carga de la Descarga, el cono de la Égida, el empujón de la Repulsión).
- `dev.doomforge.sorcery` (común): datos adjuntos, lectura de hechos del jugador, el proyectil, la red.
- `dev.doomforge.sorcery.server`: ejecución de los hechizos y bloqueo de daño de la Égida.
- `dev.doomforge.sorcery.client`: teclas, barra, partículas.
- El bloqueo de la Égida engancha en los mismos puntos que la invulnerabilidad del dash (el gancho `TAKE_DAMAGE_INCOME` de Epic Fight por el puente `compat.epicfight`, y `LivingIncomingDamageEvent` de NeoForge como respaldo), pero con su propia regla del núcleo (sección 7.3), no con la del dash.

### 8.3 Relación con lo que ya existe

- Esta versión reemplaza la idea de D-026 de usar un guantelete como foco: la magia sale del jugador, sin objeto. El guantelete puede volver más adelante como mejora.

- La esencia es independiente de la estamina de Epic Fight.
- Los hechizos no interfieren con el dash ni con el doble salto, y se pueden lanzar durante ellos.
- La Égida y la invulnerabilidad del dash pueden coincidir: si cualquiera de las dos bloquea, no hay daño.

## 9. Configuración

**Servidor** (`doomforge-server.toml`, sección `sorcery`): todos los números de las secciones 6 y 7, más un interruptor `sorceryEnabled` (por defecto activado).

**Cliente** (`doomforge-client.toml`, sección `hud`): `showEssenceBar` (por defecto activado).

## 10. Pruebas

**Unitarias (núcleo puro):** reglas de lanzamiento en orden y con cada motivo de rechazo; esencia (cobro, pausa, recarga, tope, muerte); recargas; daño y costo de la Descarga según la carga, con los límites (0, 20, más de 20 ticks, cancelación a los 60); cono de la Égida (dentro, borde, fuera, sin origen); dirección y fuerza de la Repulsión, incluido un ser vivo justo encima del jugador.

**En el juego (el dueño):** la lista se escribe en el plan. Como mínimo: cada hechizo en modo normal y en modo batalla, en primera y tercera persona; la Égida contra un esqueleto y contra un zombi; la Repulsión rodeado de mobs; quedarse sin esencia; las recargas; servidor dedicado.

## 11. Riesgos

- **Bloqueo de la Égida con Epic Fight:** el gancho de daño ya funciona para el dash, pero el cono depende de dónde está el origen del daño. Los ataques de área de Epic Fight pueden tener un origen raro. Se prueba en el juego.
- **Desviar proyectiles:** depende del evento de impacto de proyectiles de NeoForge; algunos proyectiles de otros mods pueden no rebotar.
- **Teclas:** V, B y N están libres en Minecraft y Epic Fight, pero otros mods pueden usarlas.
- **Equilibrio:** contra mobs normales los hechizos pueden ser demasiado fuertes. Todos los números son configurables, y la Etapa 2 traerá enemigos que esquiven.

## 12. Lo que queda a quien construye

- La forma exacta de sincronizar la esencia con el cliente.
- Cómo se dibuja el proyectil sin textura (por ejemplo, un renderizador vacío más partículas).
- Las partículas y sonidos exactos de Minecraft para cada efecto, dentro de la estética de la sección 2.
- Los nombres de clases y la forma de los paquetes de red, siguiendo los de la movilidad.
- Cómo se comunica la carga de la Descarga al servidor, siempre que el servidor no acepte más carga que el tiempo real transcurrido.
