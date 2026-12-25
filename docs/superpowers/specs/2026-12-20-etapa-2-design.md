# DoomForge: Etapa 2, hechicería y duelistas — documento de diseño

- **Fecha:** 2026-12-20
- **Estado:** aprobado por el dueño el 2026-12-20. Revisado por un lector-constructor el 2026-12-20; sus preguntas se resolvieron como decisiones del asistente (marcadas en el texto)
- **Reemplaza:** la sección 8 ("Etapa 2: enemigos duelistas") del diseño general `2026-12-19-doomforge-design.md`, que estaba a nivel de enfoque.
- **Incluye:** el diseño de hechicería ya aprobado, `2026-12-20-hechiceria-design.md`, como Parte 2a. Ese documento sigue valiendo tal cual, salvo lo que cambia la sección 6 de este.

> **Reemplazado en parte el 2026-12-25** por `2026-12-25-peleas-design.md` (aprobado): las secciones 8 a 12 (sistema de duelo, Caballero, Arcanista, aparición y mobs de Minecraft). El Filo arcano (sección 7) espera al árbol de habilidades.

> **Desde D-063 el mod no usa Epic Fight.** Lo que este documento dice de su puente, su estamina, su modo batalla o su bloqueo de movimiento ya no aplica. Las etiquetas son `doomforge:bypass_dodge` y `doomforge:unblockable`; las defensas se deciden en `DefenseListener`.

## 1. Intención

El dueño aprobó la hechicería (tres hechizos que salen del jugador) y pidió, el mismo día, aprovechar el momento para:

- **Mejorar mucho los enemigos**, que la Etapa 2 ya preveía: enemigos que pelean como el jugador.
- **Añadir dos enemigos nuevos** que estén por el mapa siempre, de día o de noche, uno con espada y otro con magia.
- **Mejorar las peleas con espada**, con una habilidad que encante la espada unos segundos y dé ataques especiales.

Sus palabras: "aplícale todo, y hazlo en la etapa 2, usaremos esa etapa para todo esto". La Etapa 2 pasa a ser la etapa de **hechicería y duelistas**. El tono es el de la hechicería aprobada: un hechicero soberano que une runas y circuitos, energía verde, sin copiar ningún personaje.

Lo que se busca: que cada pelea pida técnica (esquivar, cubrirse, castigar) y que la magia del jugador tenga rivales que reaccionen a ella.

## 2. Qué incluye

| Parte | Qué es | Se juega al terminar |
|---|---|---|
| **2a. Hechicería** | Esencia arcana, Descarga arcana, Égida, Repulsión. Diseño ya aprobado | Sí |
| **2b. Filo arcano** | Cuarto hechizo: encanta la espada unos segundos; daño extra y un corte de energía | Sí |
| **2c. Caballero rúnico** | El sistema de duelo para mobs (guardia, postura, parry, esquive, avisos, castigo) y el primer enemigo nuevo, con su aparición natural | Sí |
| **2d. Arcanista renegado** | El enemigo mágico, que usa los hechizos de la 2a | Sí |
| **2e. Mobs de Minecraft más listos** | Zombis, vindicadores y esqueletos esquivan a veces. Propuesta del asistente; configurable | Sí |

Cada parte tiene su propio plan y se prueba en el juego antes de empezar la siguiente (sección 15).

## 3. Metas, no-metas y anti-metas

**Metas**

1. Los dos enemigos nuevos pelean con las mismas reglas que el jugador: se cubren, hacen parry, esquivan, avisan sus golpes fuertes y castigan los errores.
2. Se pueden leer: cada ataque fuerte tiene una señal visible y audible, y los imbloqueables tienen una señal distinta.
3. El Filo arcano hace que la espada se sienta más poderosa sin quitarle el papel a la técnica.
4. Los enemigos aparecen de día y de noche, pero son raros: no inundan el mundo.
5. Todo funciona en modo normal y en modo batalla, en primera y tercera persona.
6. Todos los números van a la configuración.

**No-metas**

- Animaciones nuevas hechas a mano. Se reutilizan las de Epic Fight en tiempo de ejecución, re-cronometradas (sin copiar sus archivos).
- Modelos 3D nuevos. Los enemigos son humanoides con forma de jugador.
- Jefes, grupos de enemigos, estructuras propias o botín propio (objetos nuevos). Quedan para la Bruma (Etapa 3) o después.
- Mobs con "cerebro" de Minecraft (piglins).
- Industria y máquinas.

**Anti-metas (sería un fracaso aunque funcione)**

- Enemigos que bloquean o esquivan todo: frustran en vez de enseñar. Toda defensa tiene probabilidad, tiempo de recarga y una forma de romperla.
- Golpes que no se ven venir.
- Que los enemigos llenen el mundo o aparezcan dentro de tu casa.
- Que el Filo arcano convierta cada pelea en "aprieta el botón y gana".
- Copiar nombres, aspecto o poderes de un personaje existente.

## 4. Restricciones

Las de `AGENTS.md`: un solo puente a Epic Fight, núcleo puro con pruebas, cliente separado, sin mixins, sin recursos de Epic Fight copiados, nombres propios, versiones fijadas. Un jugador (D-024), pero un servidor dedicado debe arrancar.

Texturas: los dos enemigos necesitan una piel propia (formato de jugador, 64×64). No se copian pieles de Minecraft ni de otros mods. El asistente las genera como pixel art simple y original con un script guardado en el repositorio, para que se puedan rehacer. El dueño puede reemplazarlas después con un editor de imágenes.

## 5. Enfoques considerados

**Para los enemigos**

| Enfoque | Qué es | A favor | En contra |
|---|---|---|---|
| **A. Entidades propias con parche de Epic Fight (elegido)** | Dos tipos de mob nuevos. Cada uno con un parche propio de Epic Fight que decide guardia, parry y esquive en cada tick | Control total; no choca con datapacks ni con otros complementos de Epic Fight; es lo que recomendó la investigación del 2026-12-19 | Hay que registrar entidad, renderizador, armadura de Epic Fight y aparición |
| B. Solo datapack de Epic Fight (`epicfight_mobpatch`) | Configurar mobs con JSON | Sin código | Un datapack solo reproduce animaciones; no puede leer el ataque del jugador ni bloquear |
| C. Mejorar solo los mobs de Minecraft | Añadir guardia y esquive a zombis y vindicadores | No hay que crear entidades | No cumple "dos enemigos nuevos"; reemplazar sus parches choca con otros complementos |

Elegido **A** por el asistente; la Parte 2e toma lo útil de **C**, por composición (eventos globales), sin reemplazar parches.

**Para el Filo arcano**

| Enfoque | A favor | En contra |
|---|---|---|
| **Hechizo con tecla propia que potencia la espada (elegido)** | Funciona en ambos modos; usa la misma esencia | Hay que detectar el "ataque especial" en dos modos |
| Habilidad de Epic Fight en su pantalla K | Interfaz de Epic Fight | Solo en modo batalla; ocupa un espacio de habilidad |
| Encantamiento de Minecraft en la mesa | Familiar | No es temporal ni "sale de ti" |

## 6. Parte 2a: hechicería

Se construye como dice `2026-12-20-hechiceria-design.md`, con estos añadidos para que los enemigos la reutilicen:

- **El proyectil de la Descarga puede tener como dueño a un mob**, no solo a un jugador. Sus reglas de daño no dependen de quién lo lanza.
- **La regla de la Égida** (el cono y lo que bloquea) vive en el núcleo y la usan tanto el jugador como el Arcanista.
- **Imbloqueables:** la Égida tampoco bloquea el daño marcado por Epic Fight como imbloqueable o que rompe la guardia (`epicfight:unblockable`, `epicfight:guard_puncture`). Así los golpes imbloqueables de los enemigos (sección 8.5) se ven igual contra la guardia de Epic Fight y contra la Égida.
- **Tipos de daño:** `doomforge:arcane_bolt` para la Descarga y el Corte arcano (cuenta como proyectil) y `doomforge:arcane` para la Repulsión (no es proyectil). Ninguno es el daño `minecraft:magic` exacto, así que **la invulnerabilidad del dash y la esquiva de Epic Fight sí los evitan** (ambas solo dejan pasar ese tipo exacto; ver `research/2026-12-20-etapa-2.md`). La Égida bloquea los dos.
- **Proyectiles que no se pueden devolver:** el escupitajo de llama y la bala de shulker no aceptan el rebote (uno ignora el cambio de velocidad, la otra persigue a su objetivo). La Égida los **destruye** en vez de devolverlos.
- **Cooldowns y muerte:** al morir se llenan la esencia y se reinician todas las recargas.
- **La Repulsión siempre empuja** (decisión del asistente): la Égida y la guardia pueden parar su daño, pero no el empujón. Vale para el jugador contra el Arcanista y al revés.

## 7. Parte 2b: Filo arcano

**Qué hace:** gastas esencia y tu arma cuerpo a cuerpo se carga de energía verde durante unos segundos.

| Valor | Inicial |
|---|---|
| Tecla | H (cambiable en Controles, categoría "DoomForge: hechicería") |
| Costo | 40 de esencia |
| Duración | 8 s (160 ticks) |
| Recarga | 15 s (300 ticks) desde que se activa |
| Daño extra por golpe | +3, sumado al golpe |
| Corte arcano | 6 de daño a cada enemigo que atraviesa; viaja 8 bloques |
| Corte disponible | uno cada 2 s (40 ticks); el primero, al activar |

- **Requisito:** tener en la mano principal un arma cuerpo a cuerpo (espada, hacha, o cualquier objeto que Epic Fight trate como arma de ese tipo). Sin arma, se rechaza.
- **Mientras dura:**
  - Cada golpe cuerpo a cuerpo que conecta suma el daño extra.
  - Lanza **Cortes arcanos**: medias lunas de energía verde que salen hacia donde miras, atraviesan enemigos (golpean a cada uno una vez) y se disipan a los 8 bloques. No rompen bloques.
  - **Cuándo sale un corte** (decisión del asistente, para que rinda lo mismo en ambos modos): hay un corte disponible al activar y otro cada 2 s. El siguiente **ataque especial** gasta el corte disponible y lo lanza. Así salen unos 4 cortes por activación en cualquier modo. Si no hay corte disponible, el ataque especial es un golpe normal con el daño extra.
  - Partículas verdes con glifos salen del arma y un sonido grave acompaña la activación y el final.
- **Qué es "el ataque especial":**
  - En **modo batalla**: la habilidad propia del arma de Epic Fight (clic derecho por defecto), cuando de verdad se lanza (Epic Fight cobró su costo). Si esa habilidad se mantiene apretada, el corte sale al empezar, una sola vez.
  - En **modo normal**: un golpe con la barra de ataque cargada **que acierta a un enemigo**. Un golpe al aire no lanza el corte: Minecraft solo avisa al servidor de los golpes que conectan, y detectar golpes al aire exigiría un mensaje propio del cliente, que no compensa.
- **Daño extra:** se suma al propio golpe cuerpo a cuerpo directo del jugador (no a flechas ni hechizos): el golpe sigue siendo un golpe de jugador, la armadura del enemigo lo reduce entero, y si el golpe se bloquea, el extra también. No es un segundo daño aparte (Minecraft lo anularía por la invulnerabilidad breve tras cada golpe). Los ataques de Epic Fight que golpean varias veces suman el extra en cada golpe; por eso es un valor plano y bajo (decisión del asistente).
- **Cambiar de arma** no termina el hechizo, pero sin arma cuerpo a cuerpo en la mano no hay daño extra ni corte.
- **Morir, desconectarse o cambiar de dimensión** termina el hechizo.
- El Corte arcano puede ser bloqueado por la Égida de un Arcanista y por la guardia de un Caballero (cuenta como golpe a la postura).

## 8. Sistema de duelo para mobs

Reglas comunes a los enemigos nuevos. Viven en el núcleo puro con pruebas, salvo la ejecución (animaciones, red), que vive en el puente con Epic Fight.

### 8.1 Cómo deciden

Cada enemigo decide sus reacciones **en cada tick del servidor**, no con las metas de IA de Minecraft (que corren cada dos ticks). Lee del jugador objetivo, por Epic Fight, la fase de su ataque: 1 preparación, 2 golpe, 3 recuperación. En modo normal (sin animaciones de Epic Fight) no hay fases: se usa el inicio del golpe de Minecraft como "fase 2" y no hay castigo por recuperación.

Un enemigo **no reacciona** si está aturdido, en medio de su propio ataque, o en el aire.

### 8.2 Guardia y postura

- **Guardia:** se cubre de frente (cono de 120°). Mientras se cubre, los golpes de frente no le hacen daño: cuerpo a cuerpo y también proyectiles (flechas, Descarga, Corte arcano), como un escudo. Cada uno gasta postura. Así la Descarga sirve para romperle la guardia a distancia, y rodearlo sigue siendo la forma de golpearlo directo (decisión del asistente).
- **Postura:** un medidor de 100. Cada golpe bloqueado le resta `20 + 10 × impacto` (el impacto lo da Epic Fight; un golpe de espada normal resta unos 30). Se recupera 15 por segundo tras 2 s sin recibir golpes.
- **Rotura de guardia:** en 0 queda desarmado (la animación de desarme de Epic Fight, cuya duración fija Epic Fight) y, además, **3 s sin poder cubrirse, hacer parry ni esquivar**. La postura vuelve a 100 al terminar esos 3 s. Es la recompensa por presionar.
- La guardia no para: daño sin origen, explosiones, ni lo marcado como imbloqueable (sección 6).
- **La postura se ve** (decisión del asistente, para cumplir la meta 2): una barra fina sobre la cabeza del enemigo, que aparece cuando su postura no está llena y se pone roja por debajo de un tercio. Desaparece al llenarse.

### 8.3 Parry

Cuando el enemigo bloquea un **golpe cuerpo a cuerpo**, puede convertirlo en **parry** con su propia probabilidad (Caballero: 25 %) y una recarga de 5 s. En un parry no gasta postura, el atacante queda desarmado (la animación de desarme de Epic Fight; su duración la fija Epic Fight) y el enemigo contraataca de inmediato con un golpe rápido.

Decisión del asistente, tras la revisión: la primera versión usaba una ventana de 6 ticks después de levantar la guardia, pero como el enemigo levanta la guardia en reacción al ataque del jugador, casi todo bloqueo caía dentro de la ventana y se volvía parry. Con probabilidad y recarga propias, el parry es un castigo ocasional y la postura sigue siendo el centro del duelo. Los proyectiles nunca provocan parry. Una señal (destello y sonido metálico distinto) lo distingue del bloqueo normal.

### 8.4 Esquive

Cuando el objetivo entra en fase 1 o 2 a menos de 4 bloques, el enemigo puede esquivar con un paso hacia atrás o hacia un lado (animaciones de paso de Epic Fight, que traen su propia invulnerabilidad). Tiene probabilidad y recarga propias de cada enemigo.

### 8.5 Avisos e imbloqueables

- **Golpe fuerte:** preparación larga (0,8 s) con un destello **verde** en el arma y un sonido de carga. Se puede bloquear, hacer parry o esquivar.
- **Golpe imparable:** preparación igual de larga, con destello **rojo** y otro sonido. No se puede bloquear: atraviesa la guardia de Epic Fight del jugador (sin desarmarlo) y la Égida. **Sí se puede esquivar** con el dash o la esquiva. Enseña a usar la movilidad.
- Todo aviso tiene sonido posicional, para que se pueda leer en primera persona aunque el enemigo esté fuera de la vista (sección 10 del diseño general).

### 8.6 Castigo

Si el objetivo está en recuperación (fase 3) o usando un objeto (comiendo, tensando el arco) a menos de 5 bloques, el enemigo prioriza un ataque rápido (preparación de 0,3 s).

## 9. Caballero rúnico (Parte 2c)

Un guerrero con armadura oscura cruzada de runas verdes. Pelea con espada.

| Valor | Inicial |
|---|---|
| Vida | 40 (un zombi tiene 20) |
| Armadura | 8 |
| Daño de su golpe normal | 6; golpe fuerte 11; imparable 13 |
| Velocidad | como un vindicador |
| Arma | espada de hierro (animaciones de espada de Epic Fight) |
| Guardia | la levanta con 60 % de probabilidad cuando el objetivo empieza un ataque a menos de 4 bloques o le apunta un proyectil de frente; también al azar mientras rodea al jugador; dura hasta 2 s |
| Parry | 25 % de los golpes cuerpo a cuerpo bloqueados; recarga 5 s |
| Esquive | 20 % de probabilidad, recarga 4 s |
| Golpe fuerte | cada 6 a 10 s; 1 de cada 4 es imparable |
| Botín | 1 a 3 pepitas de hierro; 8,5 % de soltar su espada; 20 de experiencia |

**Cómo pelea:** se acerca con calma, rodea al jugador a media distancia y alterna golpes normales con guardia. Si el jugador ataca sin pensar, bloquea y castiga. Si el jugador lo presiona bien, rompe su guardia y queda expuesto.

## 10. Arcanista renegado (Parte 2d)

Un hechicero rival con túnica oscura, capucha y ojos verdes. Usa la misma magia que el jugador.

| Valor | Inicial |
|---|---|
| Vida | 30 |
| Armadura | 2 |
| Distancia preferida | entre 8 y 14 bloques del objetivo |
| Descarga | cada 2,5 s; 5 de daño |
| Descarga cargada | cada 10 a 14 s: 1 s de carga con el círculo de glifos visible (aviso); 10 de daño |
| Égida | la levanta si le llega un proyectil a menos de 6 bloques o si el objetivo empieza un ataque cuerpo a cuerpo a menos de 3 bloques; recarga 6 s; mismas reglas que la del jugador |
| Repulsión | si el objetivo pasa más de 0,5 s a menos de 3 bloques; recarga 8 s; después retrocede |
| Esquive | 30 % contra ataques cuerpo a cuerpo, recarga 4 s |
| Golpe cuerpo a cuerpo | débil: 2 de daño |
| Botín | 1 a 3 lapislázuli; 0 a 1 fragmento de amatista; 20 de experiencia |

No tiene postura ni guardia con arma: se defiende con la Égida y la distancia. No usa esencia: sus hechizos solo tienen recargas.

**Cómo pelea:** mantiene la distancia y dispara. Acercarse exige esquivar sus descargas o bloquearlas con tu Égida. Cuando llegas, te repele y huye. Se le gana cerrando distancia con el dash después de que use su Égida, o devolviéndole proyectiles.

## 11. Aparición

- **Dónde:** en todo el Overworld, en suelo firme, de día y de noche, también en cuevas. No en biomas de hongos ni en el océano.
- **Cuánto:** raros, más o menos como una bruja. Peso inicial 4 cada uno en la lista de monstruos (la bruja tiene 5). Uno por vez.
- **De día:** Minecraft impide que los monstruos aparezcan bajo el sol y los hace buscar la sombra. Los duelistas anulan las dos cosas: pueden aparecer al sol y caminan sin preferir la sombra.
- **Dónde no:**
  - donde haya cualquier luz de bloques (antorchas, faroles), igual que los monstruos de Minecraft en el Overworld, así que no aparecen en tus zonas iluminadas. La luz del sol no cuenta;
  - dentro de una aldea (toda su área, no solo sus casas);
  - a menos de 32 bloques de otro Caballero o Arcanista;
  - en dificultad Pacífica.
- **Desaparición:** como cualquier monstruo, si el jugador se aleja mucho.
- **Huevos de generación** para pruebas, en la pestaña creativa de huevos.

De día, en la superficie, los duelistas son casi los únicos monstruos que pueden aparecer, así que se verán más que una bruja aunque tengan su mismo peso. Por eso existen el límite de 32 bloques, el peso configurable y un interruptor por enemigo (sección 13). El número final se ajusta tras probarlo en el juego. Minecraft hace desaparecer antes a los monstruos lejanos bajo luz fuerte, lo que ayuda a que sean raros.

## 12. Parte 2e: mobs de Minecraft más listos

Propuesta del asistente, para cumplir "mejorar mucho los enemigos" también con los que ya existen. Se hace con eventos globales, sin reemplazar los parches de Epic Fight de esos mobs:

- Zombis (y sus variantes), vindicadores y esqueletos pueden **esquivar** con 10 % de probabilidad cuando el jugador empieza un ataque cerca, con recarga de 5 s.
- Nada de guardia ni parry en ellos: eso queda para los duelistas.
- Un interruptor en la configuración del servidor, activado por defecto.

Si el dueño prefiere no tocar los mobs de Minecraft, esta parte se quita sin afectar a las demás.

## 13. Configuración

**Servidor** (`doomforge-server.toml`):

- Sección `sorcery`: lo de la Parte 2a y el Filo arcano.
- Sección `duelists`: vida, daño, probabilidades, recargas y aparición (peso, distancia mínima, interruptor) de cada enemigo.
- Sección `vanillaMobs`: el interruptor y la probabilidad de esquive de la Parte 2e.

**Cliente:** lo de la Parte 2a.

## 14. Cómo funciona por dentro

- `dev.doomforge.sorcery.core`: reglas de hechizos (Parte 2a) y del Filo arcano.
- `dev.doomforge.duel.core`: reglas puras del duelo: postura, parry, decisión de reacciones (guardia, esquive, castigo) según la fase del objetivo, distancias y probabilidades, con un generador de azar inyectado para poder probarlas.
- `dev.doomforge.duel` (común): las entidades, sus atributos, aparición y botín.
- `dev.doomforge.compat.epicfight.duel`: los parches de Epic Fight de los enemigos, la lectura de la fase del jugador, las animaciones re-cronometradas y el bloqueo de golpes.
- `dev.doomforge.duel.client`: renderizadores y pieles.

Un enemigo es una entidad con su parche de Epic Fight (la base es `HumanoidMobPatch`, con el esqueleto y la malla bípeda de Epic Fight referenciados en tiempo de ejecución). El parche corre un controlador de reacciones en cada tick del servidor, que consulta las reglas del núcleo y ejecuta animaciones de Epic Fight. Los datos que ven los clientes (guardia levantada, postura) se sincronizan con datos de entidad de Epic Fight propios del mod.

## 15. Orden y planes

1. Parte 2a, con su plan. Al terminar, el dueño la prueba.
2. Parte 2b, con su plan.
3. Parte 2c. Empieza con una **prueba corta** (un Caballero en un mundo de pruebas con esquive, guardia, rotura de guardia y un golpe fuerte) para medir los tiempos de reacción en primera y tercera persona antes de ajustar números.
4. Parte 2d.
5. Parte 2e.

Cada plan se escribe justo antes de su parte, para que use lo que se aprendió en la anterior (regla 9 de `AGENTS.md`: una etapa con su diseño; cada parte con su plan).

## 16. Pruebas

**Unitarias (núcleo):** postura (resta, recuperación, rotura, reinicio); parry (probabilidad con azar fijo, recarga, nunca con proyectiles); decisión de reacciones con azar fijo (guardia, esquive, castigo, sin reacción si aturdido o atacando); cono de guardia; Filo arcano (costo, duración, recarga, corte disponible al activar y cada 2 s, sin arma); reglas de aparición que se puedan expresar sin Minecraft (luz de bloques, distancia a otro duelista).

**En el juego (el dueño), lista completa en cada plan.** Como mínimo:
- pelear contra cada enemigo en modo normal y en modo batalla, en primera y tercera persona;
- romper la guardia del Caballero;
- recibir un parry;
- esquivar un imparable con el dash;
- bloquear una Descarga enemiga con la Égida;
- matar a un Arcanista con su propio proyectil devuelto;
- usar el Filo arcano en ambos modos;
- comprobar que aparecen de día y no dentro de casa;
- servidor dedicado.

## 17. Riesgos

- **Reaccionar a armas rápidas:** una espada conecta en 0,1 a 0,2 s. Las defensas son probabilísticas o anticipadas; si se sienten injustas, se bajan las probabilidades.
- **Animaciones re-cronometradas:** alargar una preparación sin animación nueva se ve como cámara lenta. Si se ve mal, hará falta una animación propia (Blender), fuera de esta etapa.
- **Pieles generadas:** el aspecto será simple. Si el dueño quiere más, hay que dibujarlas.
- **Modo normal sin fases de ataque:** el duelo se apoya en Epic Fight; en modo normal los enemigos reaccionan peor. Está aceptado.
- **Aparición de día:** el límite de monstruos puede repartir mal; se ajusta con el peso y la distancia mínima.
- **Detección del ataque especial** en ambos modos para el Filo arcano: depende de ganchos de Epic Fight y NeoForge que se confirman en el plan.

## 18. Base técnica

Todo lo anterior se comprobó como posible sin mixins contra los jars fijados (Epic Fight 21.17.3.1 con `javap`, NeoForge 21.1.268 con sus fuentes). Detalle, con los datos refutados por el verificador: `docs/context/research/2026-12-20-etapa-2.md`. Lo que más condiciona el plan:

- El registro del parche de los enemigos va en el constructor del mod, y el esqueleto bípedo se registra en ambos lados; si falta, el juego se cae al crear el mob.
- Un datapack `epicfight_mobpatch` para nuestros mobs reemplazaría en silencio el parche en Java.
- La pose de guardia visible en un mob no está confirmada; puede requerir registrar la animación a mano.
- El ataque especial de Epic Fight se detecta con su evento de consumo de habilidad, del lado del servidor; en creativo ese evento no se dispara y hace falta un respaldo.
- La esencia usa la sincronización de datos adjuntos de NeoForge 21.1.268; no hace falta un mensaje propio para la barra.

## 19. Lo que queda a quien construye

- Los nombres de clases y la forma exacta de los paquetes de red, siguiendo la movilidad.
- Qué animaciones de Epic Fight usa cada ataque, dentro de "espada" para el Caballero y "manos" para el Arcanista.
- Las partículas y sonidos de Minecraft de cada aviso, respetando verde para fuerte y rojo para imparable.
- Cómo se dibujan las pieles, dentro de la estética de la sección 1.
- El detalle de la IA de movimiento (rodear, retroceder), dentro de lo que dicen las secciones 9 y 10.
