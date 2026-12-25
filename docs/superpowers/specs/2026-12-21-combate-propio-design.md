# DoomForge: combate propio — documento de diseño

- **Fecha:** 2026-12-21
- **Estado:** aprobado por el dueño el 2026-12-21. Revisado antes por tres lectores-constructores; sus preguntas menores se resolvieron como decisiones del asistente (marcadas en el texto) y dos las decidió el dueño (orden de los pasos y destino del ensayo).
- **Decisión de fondo:** D-045. DoomForge deja de depender de Epic Fight, de a poco.
- **Base técnica:** `docs/context/research/2026-12-21-combate-propio-base-tecnica.md` (verificada contra las fuentes de NeoForge 21.1.268) y `docs/context/research/2026-12-21-animaciones-y-combate-fluido.md`.
- **Reemplaza:**
  - D-014: el dash ahora sí corta un ataque (sección 7.3).
  - El papel de Epic Fight en el diseño general (`2026-12-19-doomforge-design.md`) y en la Etapa 2 (`2026-12-20-etapa-2-design.md`).
  - Las Partes 2b a 2e de la Etapa 2 quedan en pausa y se rediseñan sobre este sistema (sección 13, paso 7).
  - La Parte 2a (hechicería) sigue valiendo; solo se le agregan gestos (paso 6).

> **Cambiado en parte el 2026-12-25** por `2026-12-25-peleas-design.md` (aprobado): su sección 6 ajusta la guardia, el parry y el crítico; su sección 12 reemplaza el orden de los pasos 5 y 7.

Las marcas **(decisión del asistente)** señalan lo que el dueño no dijo: son propuestas que puede corregir. Lo demás lo pidió o lo aprobó el dueño en la conversación del 2026-12-21.

> **Desde D-063 el mod no usa Epic Fight.** Lo que este documento dice de su puente, su estamina, su modo batalla o su bloqueo de movimiento ya no aplica. Las etiquetas son `doomforge:bypass_dodge` y `doomforge:unblockable`; las defensas se deciden en `DefenseListener`.
>
> Los pasos 2 y 3 están hechos (2026-12-25), y con ellos terminó la convivencia de la sección 15.

## 1. Intención

El dueño se cansó de depender de Epic Fight. Sus palabras: "dejémoslo de inspiración, pero cuando hagamos algo, que sea nuestro propio". Eligió un **reemplazo gradual**, con una condición: "que no falten los combos y moverme pegando".

El combate de Minecraft es tosco: un golpe, esperar la barra, otro golpe, y el personaje se siente pesado. Lo que se busca es que pelear con espada se sienta **rápido y fluido**:
- encadenas golpes mientras te mueves;
- cortas cualquier golpe con el dash;
- defenderte bien (parry en el momento justo) se premia con un golpe fuerte.

Cada pieza nueva tiene que poder jugarse apenas está lista, y al final Epic Fight sale del mod.

## 2. Cómo se juega (resumen para el jugador)

Con un **arma de combo** en la mano principal (en el paso 1, cualquier espada):

| Acción | Qué pasa |
|---|---|
| Clic izquierdo | Golpe del combo: tres golpes encadenados. Te mueves libremente mientras pegas |
| Clic izquierdo mantenido, con la racha cargada | **Crítico**: golpe fuerte que empuja y rompe guardias |
| Clic derecho mantenido | **Guardia**: cubre los golpes cuerpo a cuerpo de frente, gastando estamina |
| Clic derecho justo antes de un golpe | **Parry**: no recibes daño, el atacante queda aturdido y tu racha se carga |
| Ctrl izquierdo (dash) | Corta cualquier golpe y te vuelve invulnerable unos instantes, como hoy |
| V, B, N | Los hechizos de la Parte 2a, como hoy (la Égida sigue siendo la defensa contra proyectiles y magia) |

- **No hay modo batalla.** Con un arma de combo en la mano, el clic izquierdo siempre hace combos y no pica bloques. Para picar cambias a una herramienta, y con ella todo es como en Minecraft normal.
- **En tercera persona la cámara va detrás del hombro.** El personaje siempre mira hacia la mira.
- **En primera persona** se ven los brazos y el arma con su propio movimiento.

## 3. Metas, no-metas y anti-metas

**Metas**

1. Combos de tres golpes con la espada, sin quedarte quieto: el cuerpo de arriba pega y las piernas siguen caminando.
2. El dash corta cualquier golpe, con su invulnerabilidad de siempre.
3. Guardia, parry con tiempo justo, y un crítico ganado encadenando golpes o con un parry.
4. Animaciones propias, visibles en primera y tercera persona y para los demás jugadores.
5. Cámara detrás del hombro en tercera persona, con mira y puntería correctas.
6. Estamina propia para la movilidad y el combate.
7. Al terminar el paso 3, DoomForge funciona sin Epic Fight instalado.
8. Todo número ajustable en la configuración.

**No-metas (en este diseño)**

- Enemigos que peleen con este sistema. El sistema se construye pensando en ellos (sección 12), pero los enemigos se rediseñan después, en el paso 7.
- Armas distintas de la espada en los pasos 1 a 7. El hacha, la daga y la lanza vienen después, sobre el mismo sistema (sección 14).
- Fijar un objetivo (*lock-on*) o cámara libre estilo Souls. El dueño eligió detrás del hombro.
- Animaciones hechas en Blender. Las animaciones son archivos de texto propios con fotogramas clave escritos a mano (sección 9).
- Ajuste fino del combate entre jugadores (JcJ). Se juega en solitario (D-024); el JcJ debe funcionar, pero no se equilibra.

**Anti-metas (sería un fracaso aunque funcione)**

- **Retraso al apretar.** El golpe tiene que empezar en pantalla en el mismo instante del clic, no cuando responde el servidor.
- Un combo que te deja clavado en el sitio, o que no se puede cortar.
- Un parry que se gana apretando el botón sin parar.
- Perder cosas de Minecraft que no tienen que ver: abrir puertas y cofres con la espada en la mano, comer, picar con herramientas, los encantamientos.
- Que el juego en un servidor dedicado no arranque.
- Copiar animaciones, nombres o arte de Epic Fight o de cualquier otro juego.

## 4. Restricciones

- Las de `AGENTS.md`:
  - núcleo puro con pruebas primero;
  - código de cliente solo en paquetes `client`;
  - sin mixins salvo que el plan los pida;
  - sin recursos de Epic Fight copiados;
  - nombres propios;
  - versiones fijadas.
- Mientras Epic Fight siga instalado, solo `dev.doomforge.compat.epicfight` lo toca (regla 1).
- **Sin mixins.** Toda la investigación confirmó que no hacen falta. Se usan dos líneas en `META-INF/accesstransformer.cfg`, el archivo que ya existe desde D-035. Ese archivo es una lista de miembros de Minecraft que el mod pide abrir; no es un mixin (decisión del asistente, sección 5.2).
  - `public net.minecraft.client.renderer.entity.LivingEntityRenderer model` (paso 1).
  - `public net.minecraft.client.Camera move(FFF)V` (paso 5).
- Se juega en solitario (D-024), pero el código es de servidor con autoridad: el servidor decide los golpes y el daño. Así un servidor dedicado y el JcJ funcionan.
- Minecraft corre a 20 ticks por segundo. Todos los tiempos de este documento están en ticks (1 tick = 0,05 s).

## 5. Enfoques considerados

### 5.1 Cómo hacer el cambio (lo eligió el dueño)

| Enfoque | Qué es | A favor | En contra |
|---|---|---|---|
| **A. Construir lo propio con Epic Fight instalado pero callado (elegido)** | Mientras el combate propio está encendido, DoomForge apaga el modo batalla de Epic Fight, su dibujo del jugador y su cámara, con los interruptores del propio Epic Fight. Epic Fight se quita en el paso 3 | Nunca te quedas sin combos; cada pieza se prueba en el juego apenas está | Por un tiempo conviven dos sistemas; la estamina de Epic Fight y sus mobs siguen activos hasta el paso 2 y el paso 3 |
| B. Sacar Epic Fight primero y después construir | Quitar la dependencia y reconstruir | Más limpio por dentro | Un buen tiempo sin combos, contra lo que pidió el dueño |

El dueño eligió **A** el 2026-12-21.

### 5.2 Cómo animar a Steve (decisión del asistente)

| Enfoque | A favor | En contra |
|---|---|---|
| **Cambiar el modelo del jugador por uno propio (elegido)** | Sin mixin; armadura, objetos en mano y capas de otros mods siguen la pose; una línea en el *access transformer* | El modelo es compartido entre jugadores: hay que reiniciar la pose cada vez (sección 9.4) |
| Un mixin al final de `PlayerModel.setupAnim` | Es lo que usan otros mods de animación | Va contra la regla 7 sin necesidad |
| Dibujar al jugador con un renderizador propio | Sin *access transformer* | Hay que rehacer lo que vanilla ya hace bien |

### 5.3 Cómo se aplica el golpe (decisión del asistente)

| Enfoque | A favor | En contra |
|---|---|---|
| **Golpe propio en el servidor, con piezas públicas de vanilla (elegido)** | Daño completo en golpes rápidos; encantamientos, durabilidad, estadísticas, experiencia y JcJ se respetan | Más código que llamar a una función |
| `player.attack` de vanilla | Una sola llamada | Escala el daño con la barra de recarga y la reinicia: tres golpes rápidos harían casi nada |

### 5.4 Quién elige a quién golpear (decisión del asistente)

| Enfoque | A favor | En contra |
|---|---|---|
| **El servidor elige los objetivos con la mirada del jugador (elegido)** | No se puede hacer trampa; un solo lugar decide | El servidor ve la mirada con 1 o 2 ticks de atraso; en solitario no se nota |
| El cliente dice a quién golpeó | Exactitud visual | Un cliente modificado golpea a quien quiera |

## 6. El arma de combo

- Un arma es "de combo" si está en la etiqueta de objetos `doomforge:combo_weapons`. En los pasos 1 a 7 esa etiqueta solo incluye `#minecraft:swords`, que trae todas las espadas, también las de otros mods que se etiqueten así.
- Con un arma de combo en la **mano principal**:
  - El clic izquierdo nunca pica bloques ni hace el ataque de vanilla. Siempre lanza un golpe del combo, apunte a lo que apunte.
  - **Excepción** (decisión del asistente): si la mira está sobre una entidad que no es un ser vivo (bote, vagoneta, marco, cuadro, cristal del End, soporte de armadura), el clic izquierdo hace el ataque de vanilla. Así se pueden romper esas cosas.
  - La barra de recarga de ataque de Minecraft no se usa y no se dibuja. El ritmo lo da el combo.
  - **Excepción de bloques** (decisión del asistente, para no perder lo que la espada hace en vanilla): si la mira está sobre un bloque de la etiqueta `doomforge:weapon_breakable` o sobre un bloque que se rompe al instante, el clic izquierdo pica como en vanilla. La etiqueta trae telarañas y bambú; los que se rompen al instante son pasto, flores y similares.
- Con cualquier otra cosa en la mano principal, Minecraft funciona como siempre.
- **Espectador, montado, nadando bajo el agua o con una pantalla abierta:** el combate propio no actúa y Minecraft funciona como siempre (decisión del asistente). Montado y nadando quedan para más adelante.
- **Usando un objeto** (comiendo, bebiendo, con el escudo de vanilla levantado, tensando un arco): no se puede empezar un golpe, igual que en vanilla (decisión del asistente).
- **Aturdido por un mob de Epic Fight** (mientras Epic Fight siga instalado, hasta el paso 3): no se puede empezar un golpe ni cubrirse, igual que hoy no se puede usar el dash ni lanzar hechizos (decisión del asistente).
- **Modo creativo:** el combo funciona igual. En creativo vanilla tampoco pica con espada.

## 7. El combo

### 7.1 Los tres golpes

Cada golpe tiene tres fases:
- **preparación**: el arma se mueve, todavía no golpea;
- **impacto**: el tick en que se buscan objetivos;
- **recuperación**: el arma vuelve.

| Golpe | Animación | Impacto en el tick | Duración total | Daño |
|---|---|---|---|---|
| 1 | Tajo diagonal de derecha a izquierda | 3 | 8 ticks | 75 % del daño del arma |
| 2 | Revés, de izquierda a derecha | 3 | 8 ticks | 75 % |
| 3 | Tajo descendente, más pesado | 5 | 12 ticks | 110 % |

(Números y animaciones: decisión del asistente.)

- **Los tiempos mandan desde la configuración del servidor** (decisión del asistente). El impacto y la duración de cada golpe están en `doomforge-server.toml`, que NeoForge envía a cada cliente al conectarse.
  - Cada animación trae su propia duración y una marca de "contacto".
  - El cliente estira o encoge la animación para que el contacto caiga en el tick de impacto configurado y el final, en la duración configurada.
  - Así lo que se ve y el daño del servidor nunca se desfasan. Con F3+T se retoca cómo se ve un golpe, no cuándo pega.
- **"Daño del arma"** es el atributo de daño de ataque del jugador con esa arma en la mano: una espada de hierro da 6 y una de diamante 7. Después se suman los encantamientos.
- Un combo completo dura 28 ticks (1,4 s) y hace 2,6 veces el daño del arma. Un jugador de vanilla, con la barra llena cada 12,5 ticks, hace unas 2,24 veces en ese tiempo. El combo es apenas más fuerte que vanilla bien cronometrado, pero mucho más fluido.

### 7.2 Encadenar

- **Guardado de clic (buffer):** un clic izquierdo durante cualquier momento de un golpe se guarda, y el siguiente golpe sale apenas termina el actual. Guarda uno solo; los clics extra se ignoran.
- Si después de un golpe pasan 10 ticks sin clic, el combo vuelve al golpe 1.
- Después del golpe 3 el combo vuelve al golpe 1. No hay pausa extra.
- El golpe empieza en el cliente en el mismo tick del clic, con su animación. El servidor corre la misma regla y aplica el daño en el tick de impacto (sección 11).

### 7.3 Moverse y cortar con el dash

- **Moverse mientras pegas:** el combo no frena ni detiene al jugador. Caminar, correr y saltar siguen igual. Atacar no quita el correr (decisión del asistente).
- **El dash corta el golpe:** apretar el dash durante cualquier fase de un golpe lo termina al instante. Si el impacto todavía no había ocurrido, ese golpe no hace daño. El dash sale con su invulnerabilidad de siempre (D-023, D-034). El combo vuelve al golpe 1. **Reemplaza a D-014.**
  - Solo corta un dash **aceptado**: si te falta estamina, carga en el aire o la recarga del suelo, el golpe sigue. El servidor decide con las mismas reglas que el cliente. Si el servidor rechaza un dash que el cliente aceptó, el golpe del servidor sí pega y el cliente se corrige. En solitario casi no pasa.
- **Atacar durante el dash** (decisión del asistente, mantiene el espíritu de D-014): un clic durante el dash se guarda y el golpe sale apenas termina el empuje del dash (6 ticks).
  - Empezar un golpe **cierra lo que quede de invulnerabilidad** del dash. Así nunca se ataca siendo invulnerable.
  - Hoy ese cierre lo hace el "movimiento bloqueado" de Epic Fight. Con el combo propio lo hace el combo.
- Las condiciones para usar el dash (estamina, cargas en el aire, recarga en el suelo) no cambian.

### 7.3b Qué más corta o frena un golpe (decisión del asistente)

| Situación | Qué pasa |
|---|---|
| Lanzar un hechizo (V, B, N) durante un golpe | El hechizo sale y corta el golpe, como el dash. Antes del impacto, el golpe no hace daño |
| Cargando la Descarga (V mantenida) | No se puede empezar un golpe. Un clic se ignora |
| Con la Égida puesta | Se puede pegar y cubrirse; la Égida es del brazo izquierdo |
| Apretar el clic derecho durante un golpe (paso 4) | Corta el golpe, como el dash, y levanta la guardia. Así siempre se puede cancelar un golpe para hacer parry |
| Recibir un golpe sin bloquearlo | Tu golpe sigue: el jugador no se tambalea. Que los golpes frenen al que los recibe queda para el rediseño de los enemigos |

### 7.4 A quién le pega

- En el tick de impacto, el servidor busca los **seres vivos** delante del jugador:
  - dentro de su alcance de interacción con entidades, que vale 3 bloques por defecto y se mide como lo mide Minecraft, desde los ojos hasta la caja del objetivo;
  - dentro de un **arco de 100°** centrado en la dirección en que mira, tanto horizontal como vertical;
  - con línea de visión (no se golpea a través de paredes).
- El alcance es exactamente el de interacción; el ajuste de "alcance extra" de la configuración vale 0 por defecto.
- **Varios objetivos** (decisión del asistente):
  - El **objetivo principal** es el más cercano al centro de la mira. Recibe el daño completo, sea lo que sea: si apuntas a una vaca, le pegas a la vaca.
  - Los **demás** del arco reciben el 50 %, o lo que dé el encantamiento de barrido de vanilla si es más.
  - Como secundarios solo cuentan los monstruos, los jugadores (con el JcJ encendido) y cualquier mob que te esté atacando.
  - Nunca son secundarios tus mascotas, tus aliados, los aldeanos, los gólems ni los animales pacíficos.
- No se golpea a uno mismo, ni a la montura propia, ni a lo que Minecraft no deja atacar (`isAttackable`). Cada objetivo recibe un solo golpe por golpe del combo.
- **JcJ:** si el servidor tiene el JcJ apagado o el otro jugador es de tu equipo, no recibe daño. Minecraft ya lo controla así.
- **Un golpe al aire** es igual de válido: se ve, suena y sigue el combo, pero no carga la racha.

### 7.5 Qué hace un golpe que conecta

- Daño de tipo propio `doomforge:strike`.
  - Lleva las etiquetas `minecraft:bypasses_cooldown`, para que los golpes rápidos no se pierdan por la invulnerabilidad breve de Minecraft, y `minecraft:no_knockback`, porque el empujón lo pone el combo.
  - El causante es el jugador: cuenta para la experiencia, el botín de "matado por jugador" y la ira de los mobs neutrales.
- Se aplican los encantamientos del arma como en un golpe de vanilla: daño (filo, castigo, perdición de los artrópodos), aspecto ígneo, retroceso y los efectos posteriores al golpe.
- **Empujón:** 0,25 en los golpes 1 y 2, y 0,5 en el golpe 3, más lo que sume el encantamiento de retroceso (decisión del asistente).
- **Durabilidad:** 1 punto por golpe que conecta, como en vanilla, aunque alcance a varios objetivos. Un golpe al aire no gasta.
- Partículas y sonido de golpe. Los críticos de vanilla por caer **no** existen con armas de combo: el crítico es el de la sección 8.

## 8. Racha y crítico

- **Racha:** cada golpe del combo que conecta con al menos un rival suma 1.
  - Un rival es un monstruo, un jugador o un mob que te está atacando. Pegarle a una gallina o a un soporte de armadura no suma (decisión del asistente).
  - Con 3, la racha queda **cargada**: el arma brilla con partículas leves y suena un aviso corto.
  - Un parry exitoso carga la racha de una (sección 10.2) y reinicia su reloj.
- **Se pierde** si pasan 40 ticks (2 s) sin conectar un golpe a un rival, o si un ser vivo te hace daño que no bloqueaste, con un golpe o con su proyectil.
  - Caer, quemarse, el veneno o ahogarse no la quitan (decisión del asistente).
- **El crítico** (decisión del asistente sobre cómo se suelta, para no agregar retraso al clic):
  - El clic siempre empieza un golpe normal del combo al instante.
  - Si mantienes el clic apretado hasta que ese golpe termina y la racha está cargada, el crítico sale enseguida, como remate.
  - Si sueltas antes, no pasa nada especial y el combo sigue normal.
  - Sin racha cargada, mantener el clic no hace nada.
- **Qué hace el crítico:**
  - Preparación de 6 ticks y duración de 16. La animación es un giro con tajo amplio.
  - 200 % del daño del arma al objetivo principal y 100 % a los demás del arco.
  - Empujón de 1,0.
  - **Rompe guardias:** contra un enemigo que se cubre, en el rediseño de la Etapa 2.
  - Gasta la racha y 4 de estamina **al empezar**, y no se devuelven aunque falle o lo cortes (decisión del asistente). Sin estamina suficiente no sale, y el combo sigue normal.
  - El dash también lo corta: es una salida cara, no una finta gratis.
- Después del crítico el combo vuelve al golpe 1.

## 9. Animaciones propias

### 9.1 Qué se anima

- **Tercera persona:**
  - el **cuerpo de arriba** (torso, brazos y cabeza) sigue la animación;
  - las **piernas** siguen caminando como en Minecraft;
  - la armadura, el arma en la mano y las capas de otros mods siguen la pose.
- **Primera persona:** el brazo y el arma tienen su propia pista dentro de la misma animación, para que se vean bien desde los ojos.
- **Los demás jugadores** ven tus animaciones (sección 11.3).
- **El cuerpo mira hacia la mira:** con un arma de combo en la mano, el torso gira siempre hacia donde mira el jugador, aunque camine de lado o hacia atrás. Cada cliente lo calcula con el objeto en la mano de ese jugador, que Minecraft ya sincroniza, así que no hace falta red.

### 9.2 Animaciones del paso 1 y siguientes

| Animación | Paso | Capa |
|---|---|---|
| Golpe 1, 2 y 3 de espada | 1 | cuerpo de arriba |
| Crítico | 4 | cuerpo de arriba |
| Guardia (pose sostenida) y parry | 4 | cuerpo de arriba |
| Gestos de la Descarga, la Égida y la Repulsión | 6 | brazos |

### 9.3 Formato

- Cada animación es un archivo JSON propio en `assets/doomforge/player_animations/<nombre>.json`. El asistente las escribe a mano.
- Cada archivo trae:
  - la duración en ticks;
  - la capa (`upper` o `arms`);
  - si se repite (`loop`);
  - la marca de **contacto** (el tick en que el arma pega), que el cliente alinea con el impacto configurado (sección 7.1);
  - por cada parte del modelo (`head`, `body`, `right_arm`, `left_arm`), fotogramas clave con un tick, una rotación en grados (x, y, z), un desplazamiento opcional y una curva (`linear`, `ease_in`, `ease_out`, `ease_in_out`);
  - por cada parte, un **modo** (decisión del asistente):
    - `add` suma la animación sobre la pose de Minecraft. Es el modo por defecto de la cabeza y el torso, para que la cabeza siga mirando donde miras y agacharse siga funcionando.
    - `set` reemplaza la pose. Es el modo por defecto de los brazos.
  - una pista `first_person` con el brazo derecho, el brazo izquierdo y el objeto.
- El dueño puede retocar un archivo y recargarlo en el juego con F3+T, sin volver a compilar.
- No se usa el sistema de animación de Minecraft (`KeyframeAnimations`), porque exige un tipo de modelo que el del jugador no es (base técnica, sección 1).
- La regla que calcula la pose de cada parte en un instante (interpolación, curvas, bordes, repetición) vive en el núcleo puro, con pruebas.

### 9.4 Cuidados que el constructor debe respetar

Base técnica, sección 1:
- **El modelo es compartido.** Hay que llamar a `resetPose()` antes de aplicar la pose, o lo de un jugador se filtra al siguiente.
- `renderHand` también llama a `setupAnim` con todo en cero, y esa llamada no debe animar.
- Después de la pose hay que volver a copiar mangas, pantalón, chaqueta y sombrero.
- La capa (*cape*) no sigue el giro del torso. Se acepta (sección 16).

## 10. Guardia y parry (paso 4)

### 10.1 Guardia

- **Cómo se levanta:** se mantiene el clic derecho con un arma de combo en la mano principal. La guardia queda puesta a los 2 ticks y dura mientras el clic siga apretado.
- **Qué cubre:** los golpes cuerpo a cuerpo de frente.
  - El frente es un cono de 120° (60° a cada lado de donde mira el cuerpo).
  - Un golpe cuerpo a cuerpo es daño directo de un ser vivo que no es un proyectil, ni magia, ni una explosión.
  - Los proyectiles y la magia son trabajo de la Égida (B). La guardia no los para.
- **Costo:**
  - Cada golpe bloqueado gasta estamina igual a la mitad de su daño, con un mínimo de 1 (decisión del asistente).
  - Si el golpe cuesta más estamina de la que queda, la guardia **se rompe**: el golpe igual se bloquea, pero quedas sin poder cubrirte 30 ticks (1,5 s), con un sonido y un destello de rotura.
- **Mientras te cubres:**
  - caminas a paso de caminar, sin correr;
  - el combo se interrumpe;
  - un clic izquierdo baja la guardia y empieza un golpe;
  - el dash baja la guardia y sale normal.
- **Clic derecho que no levanta guardia** (decisión del asistente, para no perder Minecraft):
  - Si la mira está sobre una entidad con la que se puede interactuar y que no es hostil (aldeano, animal, montura, marco), el clic derecho hace lo de siempre.
  - Lo mismo si la mira está sobre un bloque de la etiqueta `doomforge:use_with_weapon`. La etiqueta trae puertas, trampillas, portones, botones, palancas, cofres, barriles, mesas de trabajo, hornos, yunques, camas y similares.
  - Si la mano secundaria tiene algo de la etiqueta `doomforge:offhand_over_guard` (comida que se puede comer en ese momento, poción, escudo, arco, ballesta, tridente), el clic derecho lo usa como siempre, y no hay guardia.
  - Con una antorcha, un bloque u otra cosa en la mano secundaria gana la guardia.
  - **Agachado + clic derecho hace siempre lo de Minecraft:** sirve para poner la antorcha de la otra mano y para cualquier bloque que la etiqueta haya olvidado.
  - El escudo de vanilla funciona como siempre.
- **La ventana de parry empieza al apretar** el clic derecho, no cuando la guardia queda puesta.
- Si sigues apretando el clic derecho después de un golpe o de un dash, la guardia vuelve sola, pero **no abre ventana de parry**. Solo una pulsación nueva la abre.

### 10.2 Parry

- **Cuándo:** si un golpe cuerpo a cuerpo de frente llega en los primeros **5 ticks** (0,25 s) después de que apretaste el clic derecho, es un parry.
- **Contra el abuso:** la ventana de parry solo se abre si pasaron al menos 10 ticks desde la última vez que apretaste el clic derecho. Apretar sin parar no da parry, solo guardia. La idea viene de Epic Fight, que reabre la ventana solo tras el doble de su duración.
- **Qué hace:**
  - no recibes daño y no gastas estamina;
  - el atacante queda **aturdido** 20 ticks (1 s): no se mueve ni ataca, y si es un mob, el golpe que estaba haciendo no cuenta;
  - tu racha queda **cargada** al instante;
  - suena un golpe metálico distinto, con un destello verde.
- La guardia queda puesta después del parry si sigues apretando.
- **Contra mobs de Minecraft:** como los mobs de vanilla no avisan su golpe, el parry reacciona al daño que llega. Funciona, pero hay que anticipar.
- **Contra otro jugador:** aturdido significa que su combo se corta y queda frenado 20 ticks.
- La ventana es la misma en primera y tercera persona (D-012).

### 10.3 Orden de las defensas

Cuando te llega daño, el servidor lo revisa en este orden:

1. Égida;
2. invulnerabilidad del dash;
3. parry;
4. guardia.

La primera que actúa decide. Es el orden que ya usa el código de hoy, donde la Égida va antes que el dash, para que una flecha se desvíe en vez de solo atravesar.

En el paso 3, al quitar Epic Fight, el dash y la Égida pasan del gancho de daño entrante de Epic Fight a un solo escucha propio de NeoForge. En el paso 4 la guardia y el parry se suman a ese mismo escucha (decisión del asistente).

## 11. Red y autoridad

### 11.1 Entradas

- El cliente toma los clics del arma de combo antes que Minecraft y que Epic Fight.
  - Escucha con prioridad alta y cancela el evento del clic sin balanceo de vanilla.
  - Vacía los clics pendientes y lee si el botón sigue apretado.
  - Base técnica, sección 3.
- El cliente envía al servidor mensajes cortos:
  - "empecé un golpe";
  - "sigo apretando" o "solté", para el crítico;
  - "levanté la guardia" y "bajé la guardia".
- Cualquier cosa de Minecraft que reinicie el tiempo de inactividad del jugador también se reinicia con estos mensajes.

### 11.2 Servidor

- El servidor corre la misma regla del combo (núcleo puro), elige los objetivos y aplica el daño en el tick de impacto.
- Rechaza lo imposible: golpes más rápidos que el combo, con una tolerancia de 2 ticks como la movilidad (D-030); guardia sin arma de combo; crítico sin racha cargada.
- Un rechazo corrige al cliente: corta su animación y su estado. Nunca lo devuelve atrás en el tiempo.
- La guardia, la ventana de parry, la racha y el aturdido viven en el servidor. La racha y la guardia se sincronizan al dueño (para el HUD y la animación) y a quienes lo ven (para la pose de guardia).

### 11.3 Animaciones de los demás

- Cuando el servidor acepta un golpe, crítico o parry, avisa a los jugadores que ven al atacante (no al atacante mismo, que ya la predijo) con:
  - qué animación;
  - de qué entidad;
  - en qué tick empezó.
- Cada cliente guarda las animaciones en curso de cada jugador visible y las aplica al dibujarlo.
- La guardia es una pose sostenida, así que viaja como estado sincronizado, no como mensaje.

## 12. Pensado para los enemigos futuros

El rediseño de los enemigos de la Etapa 2 (paso 7) debe poder reutilizar, sin reescribirlas:
- las reglas del núcleo: combo, arco de golpe, guardia, parry, racha, aturdido;
- el sistema de animación, sobre un modelo humanoide.

Por eso:
- las reglas no dependen de que quien pega sea un jugador;
- el aturdido es un efecto propio que vale para jugadores y para mobs;
- el escucha de daño de la sección 10.3 trabaja con cualquier ser vivo.

Nada de esto se usa con enemigos en los pasos 1 a 6.

## 13. Orden de construcción

Cada paso tiene su propio plan, escrito justo antes de construirlo, y se prueba en el juego antes del siguiente (D-040). **El primer plan es solo el paso 1.**

El dueño eligió el 2026-12-21 sacar Epic Fight **antes** de la guardia y el parry. Así el parry se construye y se prueba contra mobs que nuestro aturdido sí detiene, sin parches temporales sobre Epic Fight.

### Paso 1. Combo de espada

Entrega:
- Epic Fight callado (sección 15).
- La etiqueta de armas de combo.
- La toma de clics y las excepciones de la sección 6.
- El combo de tres golpes con su guardado de clic.
- El corte con el dash, que reemplaza a D-014, y el corte al lanzar un hechizo (sección 7.3b).
- El golpe propio en el servidor, con su tipo de daño.
- El sistema de animación: formato, núcleo de fotogramas, cambio de modelo y primera persona.
- Las tres animaciones de golpe.
- Las animaciones visibles para los demás.
- El cuerpo hacia la mira.
- Un interruptor de configuración que apaga todo el combate propio y devuelve el control a Epic Fight.

En el paso 1 el clic derecho no cambia: la guardia llega en el paso 4.

Con eso se juega: espada en mano, tres golpes encadenados moviéndote, el dash corta y no se pica.

### Paso 2. Estamina propia

Reemplaza la estamina de Epic Fight:

| Valor | Inicial |
|---|---|
| Máximo | 15 (el mismo máximo de Epic Fight hoy) |
| Recuperación | 3 por segundo, después de 20 ticks sin gastar |

- **Qué gasta estamina:**
  - el dash: 3, como hoy;
  - el doble salto: 2, como hoy;
  - desde el paso 4, cada golpe bloqueado con la guardia y el crítico (4).
- **Qué no gasta:** los golpes del combo.
- La barra de estamina de la Etapa 1 pasa a leer la estamina propia, y se ve siempre que no esté llena.
- El multiplicador por peso de la armadura de Epic Fight desaparece: cada acción cuesta lo mismo con cualquier armadura.
- Al morir, la estamina se llena.

(Valores nuevos: decisión del asistente.)

### Paso 3. Quitar Epic Fight

- Reemplazar lo que queda del puente:
  - las etiquetas `epicfight:bypass_dodge`, `epicfight:unblockable` y `epicfight:guard_puncture` pasan a etiquetas propias, `doomforge:bypass_dodge` y `doomforge:unblockable`;
  - el "movimiento bloqueado" de Epic Fight desaparece, y con él la regla de la sección 6 sobre su aturdido;
  - el dash y la Égida pasan del gancho de daño entrante de Epic Fight a un solo escucha propio de NeoForge (sección 10.3);
  - se elimina la comprobación del doble salto nativo de Epic Fight.
- Borrar el código del modo batalla de la Etapa 1 (`requireBattleMode` y lo que cuelga de él) y el silenciador de Epic Fight.
- Quitar la dependencia de `build.gradle`, `gradle.properties` y el `neoforge.mods.toml`.
- Reescribir la documentación que asume Epic Fight:
  - las reglas 1 y 4 de `AGENTS.md` y sus comprobaciones;
  - `project-brief.md`;
  - `tech-stack.md`;
  - `epicfight-integration.md`, que pasa a histórico.
- Comprobar que el mod arranca sin Epic Fight, en el cliente y en el servidor dedicado.

Al quitar Epic Fight, los mobs de Minecraft vuelven a pelear como en Minecraft normal: pierden las animaciones que les daba Epic Fight. El interruptor `combat.enabled` pasa a volver al combate de vanilla.

### Paso 4. Guardia, parry, racha y crítico

Secciones 8 y 10, con:
- el aturdido;
- el orden de las defensas;
- las animaciones de guardia, parry y crítico;
- el aviso de racha cargada.

El parry se prueba contra los mobs de Minecraft. No avisan su golpe, así que hay que anticipar; los enemigos con aviso llegan en el paso 7.

### Paso 5. Cámara detrás del hombro

- **Detrás del hombro:**
  - Al apretar F5, la vista de tercera persona de espaldas pasa a ser la de hombro. El orden sigue siendo primera persona → hombro → de frente.
  - La cámara se corre 0,75 bloques hacia el hombro derecho y sube 0,15. La distancia baja de 4 a 2,75 bloques, y la cámara no atraviesa paredes ni hacia atrás ni hacia el lado. (Números: decisión del asistente.)
  - Una tecla sin asignar por defecto, "Cambiar de hombro", pasa la cámara al hombro izquierdo y de vuelta.
- **La mira:**
  - Se dibuja una mira propia en tercera persona.
  - Lo que se apunta (bloque o entidad) sale de un rayo desde la cámara hacia la mira, no desde los ojos del jugador. Así la mira acierta.
  - Los golpes y los hechizos salen de los ojos del jugador hacia el punto que marca la mira.
- **Con una herramienta o la mano vacía,** la cámara se centra detrás de la cabeza, con una transición suave. Así picar apunta al bloque correcto.
- **Al cubrirte,** un zoom leve.

### Paso 6. Gestos de los hechizos

- **Descarga:** el brazo derecho se extiende con la palma adelante. Mientras se carga, el brazo queda arriba con la mano abierta.
- **Égida:** el brazo izquierdo adelante con la palma abierta, sostenido mientras dura.
- **Repulsión:** los dos brazos empujan hacia adelante.

Se ven en primera y tercera persona, y los demás también los ven.

### Paso 7. Rediseñar los enemigos

Una sesión de diseño nueva, sobre este sistema, para:
- el Filo arcano;
- el Caballero rúnico;
- el Arcanista;
- los mobs de Minecraft más listos.

Reemplaza las Partes 2b a 2e del diseño de la Etapa 2.

### Después

Más armas sobre el mismo sistema, cada una con su combo:
- el hacha, más lenta y pesada;
- la daga, rápida, con cuatro golpes;
- la lanza, con más alcance.

Cada una tiene su propio diseño corto. El hacha también es herramienta: hay que decidir cómo se pica con ella.

## 14. Configuración

**Servidor** (`doomforge-server.toml`), sección nueva `combat`:
- el interruptor general `enabled`, activado por defecto;
- los tiempos y el daño de cada golpe;
- la ventana de encadenar;
- el alcance extra (0 por defecto) y el ángulo del arco;
- el porcentaje para los objetivos secundarios;
- la racha (golpes y tiempo);
- el crítico (preparación, daño, costo, empujón);
- la guardia (costo, rotura) y el parry (ventana, espera, aturdido);
- la estamina (máximo, espera, recuperación), desde el paso 2.

**Cliente** (`doomforge-client.toml`): la cámara de hombro (corrimiento, altura, distancia, encendida o no), desde el paso 5.

**Si `enabled` está apagado:**
- Mientras Epic Fight siga instalado (pasos 1 y 2), Minecraft y Epic Fight funcionan como antes de este diseño: Epic Fight recupera su modo batalla.
- Desde el paso 3, las armas vuelven al combate de vanilla.
- La cámara de hombro no se aplica.

Es la salida de emergencia si algo del combate propio falla.

## 15. Convivir con Epic Fight (pasos 1 y 2)

Mientras `combat.enabled` esté encendido, el puente `compat.epicfight` usa los interruptores del propio Epic Fight. Todo está confirmado con javap; base técnica, sección 4.

| Qué | Cómo |
|---|---|
| Nadie entra en modo batalla | Cancelar `TOGGLE_MODE` cuando el destino es el modo batalla (en código común), y `TICK_EPICFIGHT_MODE` |
| Epic Fight no dibuja al jugador con su esqueleto | `VALIDATE_PLAYER_MODEL_TO_RENDER` → `setShouldRender(false)` |
| Epic Fight no toma los clics | Nuestro escucha de clics con prioridad alta cancela el evento, y el de Epic Fight no recibe eventos cancelados |
| La cámara de Epic Fight no se activa con F5 | Cancelar `ACTIVATE_TPS_CAMERA` |

Consecuencias aceptadas hasta el paso 3:
- **La R de Epic Fight deja de hacer nada.** Su barra de modo batalla puede asomarse un instante al apretarla; el dueño lo verá en la prueba.
- **Hasta el paso 2**, la estamina sigue siendo la de Epic Fight. Epic Fight la recupera también en el modo normal.
- **Los mobs de Minecraft siguen con las animaciones y ataques de Epic Fight.** Si un mob de Epic Fight aturde al jugador, Epic Fight frena su movimiento.
- **Al apagar `enabled`**, Epic Fight devuelve solo a los jugadores a su modo batalla.

## 16. Riesgos

- **Animaciones rígidas.**
  - El modelo de Steve no tiene codos ni rodillas, y las animaciones se escriben a mano. Pueden verse simples.
  - Se ajustan con F3+T. Si no alcanza, una herramienta de edición queda como trabajo aparte.
- **La capa no sigue el torso.** Se ve rara con giros fuertes. Se acepta por ahora.
- **Otros mods que tocan el modelo del jugador** pueden chocar con el cambio de modelo. El dueño juega con pocos mods; se revisa si aparece.
- **El servidor ve la mirada con atraso.** En solitario no se nota. En un servidor con latencia alta, el arco puede elegir un objetivo un poco distinto del que se ve.
- **Equilibrio frente a vanilla.**
  - El combo es algo más fuerte que vanilla bien cronometrado, y el parry carga críticos.
  - Los mobs de vanilla no tienen defensa: se sentirán más fáciles hasta el rediseño de los enemigos.
  - Todo es configurable.
- **El clic derecho con espada** levanta guardia desde el paso 4. Si la etiqueta `doomforge:use_with_weapon` olvida un bloque, se usa agachado o se agrega a la etiqueta.
- **Parry sin aviso:** contra los mobs de Minecraft el parry exige anticipar. Puede sentirse difícil hasta que lleguen enemigos que avisan (paso 7).
- **Los mobs de Epic Fight** siguen pudiendo aturdir al jugador y frenarlo hasta el paso 3.

## 17. Pruebas

**Unitarias (núcleo, primero):**
- combo: fases, impacto, guardado de clic, reinicio a los 10 ticks, vuelta al golpe 1 después del 3, corte por dash antes y después del impacto, clic guardado durante el dash;
- arco: ángulo, alcance a la caja, objetivo principal y secundarios;
- daño: porcentajes por golpe y para secundarios;
- racha: carga a 3, pérdida por tiempo y por daño, carga por parry;
- crítico: sale solo manteniendo, solo con racha cargada, solo con estamina;
- guardia: cono, costo, rotura y espera;
- parry: ventana de 5 ticks, espera de 10, nunca contra proyectiles;
- orden de las defensas;
- muestreo de animaciones: interpolación, curvas, antes del primer y después del último fotograma, repetición, partes sin pista;
- lectura del formato JSON con archivos válidos e inválidos;
- cámara (paso 5): corrimiento, recorte contra paredes, descomposición en los ejes de la cámara;
- estamina (paso 2): gasto, espera, recuperación, máximo.

**En el juego (el dueño), lista completa en cada plan.** Como mínimo, en el paso 1:
- combo completo caminando, corriendo y saltando, en primera y tercera persona;
- el dash corta un golpe;
- no se pica con la espada y sí con el pico;
- abrir una puerta y un cofre con la espada en la mano;
- comer con comida en la otra mano;
- romper un marco con la espada;
- encantamientos de filo, aspecto ígneo y retroceso;
- durabilidad;
- R de Epic Fight sin efecto;
- `combat.enabled` apagado devuelve el combate de Epic Fight;
- servidor dedicado hasta `Done (`;
- un segundo jugador ve las animaciones (si el dueño puede abrir dos clientes; si no, se marca como no comprobado).

## 18. Lo que queda a quien construye

- Los nombres de clases y paquetes, siguiendo los de la movilidad y la hechicería:
  - `combat.core`, `combat`, `combat.net`, `combat.server`, `combat.client`;
  - `anim.core`, `anim.client`;
  - `camera.core`, `camera.client`.
- La forma exacta de los mensajes de red, siguiendo `MobilityNetwork` y `SorceryNetwork`.
- Las poses de cada animación, dentro de lo que dice la sección 9.2. El asistente las escribe y el dueño las juzga en el juego.
- Las partículas y sonidos de Minecraft para golpe, racha cargada, rotura de guardia y parry.
- La lista exacta de la etiqueta `doomforge:use_with_weapon`, dentro de lo que dice la sección 10.1.
- Cómo se dibuja la mira de tercera persona.
