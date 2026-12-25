# Parte 2. Sombra y altura

Mandan `nucleo.md` y, después, `historia-y-entregas.md`.

## En corto

- **Con las manos:** te agarras a un borde y subes sin parar, saltas vallas corriendo, corres por la pared y pisas a un enemigo para llegar más alto. Todo con Espacio; más tarde, un toque de R lanza una cadena que te lleva por el aire. En la sombra, tu clic mata callado y el siguiente te hace volar hasta otro.
- **Verás** enemigos que miran hacia delante, dudan y toman aire antes de gritar. Un párpado sobre su cabeza dice cuánto saben de ti; en blanco, tu clic lo mata.
- **Cambia respecto a hoy:** los monstruos dejan de verte por la espalda, agachado vas casi a paso normal y, sin pelea, moverte no cansa.
- **Tú juzgas** si te agarras cuando quieres y nunca cuando no, si entiendes por qué te vieron y si dan ganas de repetir la caza.
- **Se puede quitar,** en este orden: la campana con que piden refuerzos, los bloques para trepar y el silbido. Lo demás es el juego.

**Certeza.** "Leído": en el código de DoomForge. "Sources.jar": coincide con NeoForge 21.1.268. Alturas y tiempos de visión: calculados (`cuentas/cuentas-2.py`). Lo demás, valor inicial sin jugar. 20 ticks = 1 segundo. **Lo que no lleva marca es de [E1].**

# A. Altura

## 1. Reglas comunes

1. **Nada se agarra solo:** todo pide una tecla.
2. **Pulsar es saltar; mantener es seguir.** Un toque de Espacio junto a una pared es el salto de pared de hoy; mantenido desde el salto anterior, corre por ella.
3. **Un golpe recibido te suelta.** Si lo paras con parry, no.
4. **La estamina se cobra solo en Pelea** (sección 9), como manda el núcleo; colgarte cansa siempre. Colgado no se recupera; en pared o en la cadena, tampoco si hay Pelea. Con cero, te sueltas.
5. **En Pelea, colgado aguantas 60 ticks.** Un rival sin camino hasta ti se esconde y sana a los 100 (leído, `Moods.Tuning`).
6. Solo sirven **bloques:** las piedras flotantes de los Remansos se pisan, pero no se agarran.

Orden de Espacio, Mayús y clic derecho: sección 3 del núcleo.

## 2. Los movimientos

| Movimiento | Cómo | Ticks | Estamina |
|---|---|---|---|
| **Cornisa** | Espacio cerca de un borde. *Toque:* te cuelgas. *Mantener:* subes de un tirón | Agarrar 2, subir 8 | Colgado, 0,5 por segundo; 1,5 en Pelea |
| **Pasar obstáculo** | Corriendo contra él, Espacio | 8 | 0 |
| **Carrera por pared** [E2] | Saltar junto a ella corriendo, Espacio mantenido | 20 como mucho | 1 al entrar, 0,1 por tick |
| **Estribo** [E2] | Espacio en el aire, sobre un enemigo | 6 hasta lo más alto | 1 |
| **Descolgarse** [E2] | Agachado en un borde, mirando fuera: Espacio | 4 | 0 |
| **Asidero** [E2] | Colgado de un bloque marcado, Espacio hacia otro | 5 por brinco | 1 |
| **Estribo sobre un barrido** [E3] | Saltas el barrido y pulsas Espacio hacia quien barre | Igual | 1 |
| **Cadena de brasa** [E5] | Un toque de R | 3 de vuelo, hasta 15 de tirón | 2 |

Quién da cada uno: `historia-y-entregas.md`. Rodar y deslizarse, en el núcleo; bajo un techo de 1 bloque acabas a gatas (sources.jar).

### 2.1 Cornisa

- **Borde válido:** cara superior sólida, a 0,45 bloques o menos de ti, con sitio para estar de pie encima (0,6 × 1,8). Muros finos, rejas y vallas no valen.
- **Ventana:** el borde queda entre 1,4 y 1,9 bloques sobre tus pies. Se busca en **todo el tramo recorrido en el tick**.
- **Mantenido** solo agarra si caes, empujas hacia la pared (60° o menos) y no hay golpe en curso. **Pulsado** agarra también subiendo.
- **Subir,** desde 1,58 bajo el borde: 5 ticks en vertical y 3 adelante, y sales a 0,28 por tick.
- **Colgado:** A y D te desplazan 0,08 por tick, sin doblar esquinas. Mayús suelta. Espacio con S salta hacia fuera: cuesta como un salto de pared, pero no gasta uno de los tres.
- El mismo borde no se repite hasta pasar 10 ticks y tocar suelo u otra pared. **Colgarte no devuelve doble salto ni dash; subir, sí.**

### 2.2 Asidero [E2]

Bloque de la etiqueta `doomforge:handholds`. Se agarra a cualquier altura y desde él brincas a otro a 2,5 bloques o menos.

### 2.3 Pasar obstáculo

De 0,6 a 1,5 bloques de alto, a 1,2 o menos. Con 1 bloque de fondo o menos caes al otro lado; con más, quedas encima. Conservas 0,34 por tick. Sin sitio detrás, es un salto normal.

### 2.4 Carrera por pared [E2]

- **Entra:** en el aire, corriendo, a 0,3 de la pared y a 40° o menos de ella. Pide una cara plana de 2 de alto y 4 de largo; cruza huecos de 1.
- **Recorrido:** 0,34 por tick, 6,8 bloques. Subes hasta 0,86 en el tick 10 y vuelves a tu altura.
- **Sale:** con Espacio, salto de pared, una vez en la misma por la que corriste; con Ctrl, dash. Al acabarse la pared conservas la velocidad y 4 ticks de perdón para saltar.
- Tres carreras por vuelo; nunca dos seguidas en la misma pared.

### 2.5 Estribo [E2]

- **Dónde pisas:** hombro o cabeza. Tus pies, entre 0,9 bloques por debajo de su coronilla y 1,2 por encima; a 0,6 de lado como mucho; y 3 ticks en el aire, como el doble salto de hoy (leído). Un salto normal alcanza el hombro de un zombi.
- **Impulso** 0,50: subes 1,71 desde donde pisas. No gasta el doble salto.
- **Quita** 20 de postura; a un jefe, 10. Al común lo aturde 10 ticks. A quien no te había descubierto lo deja en sobresalto.
- No se repite sobre el mismo hasta tocar suelo, pared u otro enemigo. Con los jefes de hoy solo rebotas: 0 de postura.

**Sobre un barrido [E3].** Saltas un barrido a ras de suelo y, antes de 8 ticks desde su contacto, vuelves a pulsar Espacio empujando hacia quien barre, a 2 bloques o menos. Vale aunque tus pies solo lleguen a su cadera. Cobra lo mismo que un paso justo ante un rojo (núcleo, sección 8).

### 2.6 Cadena de brasa [E5]

- **Alcance 16,** camino libre. Elige lo más cercano a la mira: ancla a 6°, enemigo a 4°.
- **Ancla** (`doomforge:ember_anchor`) o **pesado:** vas tú, a 1,1 bloques por tick. Al llegar a un ancla recuperas dash y doble salto y sales con el 60 % de la velocidad; con Espacio mantenido, además subes 2,03.
- **Ligero** (común de 40 de vida o menos): viene él, queda a 1,5 y aturdido 12 ticks. Si no te había descubierto, llega **en sobresalto**: tu clic lo calla.
- **Contra un pesado o un jefe nuevo** llegas a 0,9 y vale como dash para el golpe (fila 7 del núcleo). A los jefes de hoy no engancha.
- Otro toque de R suelta. La misma ancla no se repite sin tocar suelo o cornisa. Entre dos tiros, 8 ticks; contra enemigos, 40.

## 3. Con espada, magia y defensa

- **Colgado:** clic, golpe de pared a una mano, y sigues colgado. Todos los hechizos; Lejanía y Convergencia te sueltan. Luego subes, o sales con golpe de aire.
- **Subiendo:** clic y hechizo se guardan y salen arriba.
- **Pasando obstáculo:** golpe de aire; al caer, dash o deslizarte.
- **Corriendo por pared** [E2]: golpe de pared, y la carrera sigue si queda; hechizos, como colgado. Luego salto y **salto al cuello** [E3].
- **Sobre un Estribo** [E2]: aire, picada desde +1,71 o cualquier hechizo.
- **En la cadena** [E5]: el clic se guarda y sale como golpe de dash al llegar. Descarga, Égida y Repulsión.

**Dos golpes en total mientras cuelgas;** lo demás, en el núcleo.

## 4. Cuerpo

Pies, manos, tronco y mezclas: sección 10 del núcleo. Aquí, lo propio; tras la barra, la primera persona [E2]:

- **Colgado:** pose 10 de `nucleo-cuerpo.md` / una mano en el borde.
- **Subir:** rodilla derecha a −100°, pisa en el tick 7; los brazos empujan hasta el 5 / dos manos bajan y la vista sube sin saltos.
- **Obstáculo:** piernas juntas a un lado, cadera 25°, brazo libre apoyado en ticks 2 a 5 / palma en el borde.
- **Pared** [E2]: pose 9; la mano toca cada 5 ticks / igual, ladeo de 1,5°.
- **Estribo** [E2]: una pierna estira, la otra a −80° / la vista baja 0,1 bloques, 2 ticks.
- **Cadena** [E5]: piernas atrás, 40° / la cuerda sale de la mano izquierda.

En pared y colgado, `BodyFacing` cede el giro del cuerpo a la pared.

**Sonido:** cada apoyo, el del bloque tocado (en pared, tono 1,2 cada 4 ticks). Agarrar, `ARMOR_EQUIP_LEATHER` 0,5; Estribo, `WOOL_FALL` 0,8; Cadena, `CHAIN_PLACE` y `CHAIN_BREAK`. Un ancla al alcance brilla.

## 5. Ruinas que no se saltan

**Zonas lisas:** sin cornisa, asidero, carrera ni cadena. Todo lo de hoy funciona igual.

- **Torre velada:** el exterior, a más de 6,4 bloques del eje, desde 3 de alto hasta encima de la corona. Dentro, libre. Hasta vencer a su guardiana; lo guarda `ClearedPlaces` (leído).
- **Arenas** del Bastión caído (radio 15), la cima de la Torre, la Fundición y la Fragua Honda: mientras dura la pelea. El muro del Bastión es libre: ya es una entrada.
- **Por qué la Torre:** su escalera exterior se corta tres veces, 3 bloques de alto cada una (leído, `VeiledTower`): con cornisa se saltaría entera.
- **Cómo se ve:** los dedos resbalan y caen dos hebras de velo gris. La primera vez sale la frase *Velos lisos* de la Parte 1.
- **Cómo se sabe:** una vez por segundo el servidor mira las estructuras a 48 bloques y manda al cliente sus zonas activas. Sirve en mundos viejos.
- **Prueba:** `Climb` (leído) gana modos por habilidades. Con 2000 semillas, los movimientos nuevos no abren hasta Ysra ni hasta Gorm ningún camino que hoy no exista.

## 6. El servidor

- **`Stance`** (el dato sincronizado del paso 2 del núcleo) vale `NONE, GLIDE, LEDGE, CLIMB_UP, VAULT, SLIDE, ROLL, WALL_LEFT, WALL_RIGHT, CHAIN`. Una tabla pura en `mobility.core` dice qué permite, qué gasta y qué la acaba.
- El cliente empieza en el acto y avisa. El servidor repite la búsqueda con 0,5 bloques y 2 ticks de margen. **Si rechaza, la postura termina y caes; nunca te devuelve de sitio** (D-030).
- El aviso de Pelea viaja al cliente cuando cambia. El servidor solo cobra si ya lo estabas 4 ticks antes: el retraso nunca te niega un salto.
- Mientras dura: velocidad vertical propia, `fallDistance` y `aboveGroundTickCount` a cero. Sin eso, un servidor dedicado te echa por flotar a los 80 ticks (sources.jar).
- Subir va **primero arriba y luego adelante**: Minecraft rechaza más de 0,25 bloques de diferencia horizontal con su cálculo, y no mira la vertical (sources.jar).

## 7. Casos límite

- **Morir, viajar, montar o tocar agua** acaba la postura. Si rompen el bloque o el ancla, caes con tu velocidad.
- **Si te desconectas colgado,** vuelves cayendo, con 40 ticks sin daño de caída.
- **Otro jugador** nunca es Estribo ni blanco de cadena.
- **Creativo o élitros puestos:** nada de lo que usa Espacio, como hoy (leído).
- **`parkour.world = SAGA`:** solo funciona en los lugares de la saga. No hay apagado total: dejaría capítulos sin salida.

## 8. Reglas para rutas libres

**Hasta dónde se sube.** Diseña con el primer número; entre paréntesis, el máximo:

- Salto y cornisa, **3** (3,15); con doble salto, **4** (4,40); y además un salto de pared, **5** (5,77).
- [E2] Una sola pared, con carrera, **6** (6,63); dos enfrentadas, con todo, **8** (9,41).
- [E2] Estribo, doble salto y cornisa, desde donde pisas, **4** (4,86).

**Largos a igual altura:** salto corriendo 3,5; con doble salto 6; con dash 9; pared de 5 a 6 y luego hueco de 4; ancla cada 10 a 14.

**Para cerrar de verdad:** muro liso de **7** sin pared enfrente, o de **10** si la hay.

1. **Tres rutas:** alta, baja y de frente. Ninguna exige las otras.
2. **La obligatoria usa solo lo que la historia ya dio,** con 1 bloque de margen.
3. **Tras 3 apoyos,** pelea, vista o descanso de 3 × 3.
4. **Caer no mata en la primera mitad de un tramo,** y se vuelve en 20 segundos o menos.
5. **Un solo idioma:** borde claro de ceniza, agarrable; raíz o cadena, asidero; brasa que brilla, ancla; velo gris, liso.
6. **Paredes de carrera rectas,** ni redondas ni diagonales: `WallFinder` solo conoce cuatro direcciones (leído).
7. **Sobre cada pelea o ronda, un apoyo de 4 a 8 de alto;** en cada arena, dos paredes de 4 de largo.
8. Las arenas de jefe nuevas se cierran con techo o muro de 10.
9. **`RouteCheck`,** puro, amplía `Climb` y prueba las tres rutas de cada capítulo con 2000 semillas, **dos veces:** sin nadie en Pelea y con todos despiertos, cobrando estamina.

# B. Sombra

## 9. Lo que ven

**Sospecha de 0 a 100, por enemigo y por jugador** (los 4 más cercanos). Regla en `foe/core/Awareness`.

| Estado | Entra | Hace |
|---|---|---|
| **Calma** | 0 a 29 | Su ronda |
| **Duda** | 30 a 99 | Se para y gira hacia ti. Desde 60 va a mirar |
| **Sobresalto** | 100 | Toma aire **14 ticks**; un duro, 8. Matarlo aquí corta el grito |
| **Pelea** | Tras el grito | Lo de hoy: avisos y turnos |
| **Búsqueda** | 100 ticks sin verte ni oírte | 200 ticks cerca de donde te vio, dos como mucho. Luego, calma |

- **"No te ha descubierto"** es todo menos Pelea: puedes perderte y volver a cazar.
- **Estás en Pelea** si algún enemigo a 24 bloques lo está contigo. Quien no obedece a la sombra (sección 13) cuenta desde que te tiene como blanco.

**Bulto** = postura × luz × escondite × ángulo × altura × paso, de 0,05 a 1,2.

- **Postura:** corriendo o en pared 1,2; de pie 1; planeando 0,6; agachado 0,5; deslizándote o rodando 0,4; colgado 0,3.
- **Luz en tu cabeza:** 10 a 15, 1; 5 a 9, 0,7; 0 a 4, 0,4. Con el Filo arcano encendido, 10 como mínimo.
- **Escondite:** hierba alta, agachado 0,3 y de pie 0,7; en la Bruma 0,5.
- **Ángulo:** hasta 35° por lado 1; hasta 80° 0,5; detrás 0.
- **Altura sobre sus ojos:** más de 35° 0,25; más de 60° 0.
- **Paso:** 0,6 en los 10 ticks tras dash, subir o saltar de pared.

**Distancia aparente** = distancia ÷ bulto; sobre 24, no te ve. **Ticks hasta 100** = 2 × esa distancia − 2, nunca menos de 6. Miran a tu pecho: agachado tras 1 bloque estás tapado. Tras 20 ticks sin verte, la sospecha baja 0,8 por tick. Chocar con él suma 25.

**De frente, te descubre:**

- **De día:** corriendo a 8, en 0,6 s; de pie a 16, en 1,5; agachado a 8, en 1,5, y a más de 12, nunca; agachado en hierba, solo a menos de 3,6.
- **De noche:** de pie a 8, en 1,9 s, y a más de 9,6, nunca; agachado, solo a menos de 4,8.
- **De pie en un muro de 7,** a 6: nunca.

**Agachado vas a 0,75** (atributo `SNEAKING_SPEED`, sources.jar), hoy 0,3. Todos, desde el inicio.

## 10. Lo que oyen

Sale de `VanillaGameEvent`; agachado en el suelo, Minecraft no emite pasos (sources.jar). Con pared en medio, radio × 0,6.

- **0:** agachado; caer en ceniza, heno, lana o musgo; colgarte. **2:** subir cornisa. **3:** dash agachado.
- **5:** caminar, doble salto, Estribo. **6:** dash, puerta, cofre. **8:** flecha que cae, caída de más de 3 bloques, cadena.
- **10:** correr. **12:** Descarga. **14:** silbido, picada, romper bloque, grito. **16:** acero contra acero. **32:** explosión.

Un paso suma hasta 12; un golpe, hasta 55. **El ruido llega a 90 como mucho: hace mirar, nunca descubre.** Quien oye el grito queda en 90; los Cenizos cazan en manada y pasan a Pelea.

## 11. Golpe callado

**Condición:** arma de combo en mano, no descubierto, a 3 bloques, 1,5 de desnivel (cayendo, cualquiera) y camino libre. **9 ticks, contacto en 4.**

- **Espalda,** lo normal: los pies cubren hasta 3 bloques en 4 ticks; el brazo libre va a su hombro.
- **Arriba,** cayendo 1,5 o más: rodillas a su pecho, sin daño de caída.
- **Cornisa,** colgado y él a 1,6 del borde: lo arrancas a una mano y sigues colgado.

**Qué le pasa:**

- **Común de 40 de vida o menos:** muere. El Cenizo no revienta; el creeper no explota.
- **Duro:** pierde 35 % de su vida y queda abierto 40 ticks. Una vez por pelea.
- **Jefe nuevo:** 35 de postura, nada de vida, una vez por fase. Si no tiene postura, queda abierto 20 ticks.
- **Jefes de hoy y jugadores:** nunca.
- **Defender corta siempre;** antes del contacto, la víctima queda en sobresalto. Desde el 5, todo corta. Nadie empieza un golpe contra ti en esos 9 ticks, pero no eres invulnerable.
- **Picada:** el de la mira muere callado, pero el impacto suena. Un golpe de lejos hace su daño normal y empieza la Pelea.
- Suena `PLAYER_ATTACK_CRIT` a 0,25 y `SOUL_ESCAPE`.

**Reguero.** Tras matar callado, **40 ticks** para otro clic sobre quien no te descubrió, a **7 bloques** (3 arriba, 8 abajo), a la vista. Vuelas a 1,1 por tick, contacto al llegar, sin daño de caída. 1,5 de estamina, solo en Pelea. **Tres muertes en total.** Vale contra quien toma aire: corta un grito de lejos.

**Si te ven.** Con una muerte callada en los últimos 30 s y nadie peleando contigo, **el Calor se llena**. Sin muertes, como hoy. Nada falla.

## 12. Aliento, cebos y luz

- **Callar** (mantener G): 12 s con barra llena; gasta 25 por tick de los 6000 de hoy (leído). Sin ruido de pasos, saltos ni caídas de hasta 8, también corriendo. Dash, golpe normal o daño lo cortan; matar callado no, pero gasta 1 s.
- **Soplar** (toque de G): un cuarto de barra; cono de 4. Común: 30 ticks ciego y su sospecha a 60. Duro: pierde un amago. Quien pelea pasa a Búsqueda si al acabar no te ve.
- **Lanzar algo o un bloque musical:** Minecraft ya lo anuncia y van a mirar.
- **Silbar** [E2] (toque de G, agachado): el más cercano que oiga queda en 60 y viene. Cada 60 ticks.

**La llama se asusta; la brasa se despierta.** Tu soplo **apaga** solo braseros y lámparas del mod, a 4 bloques. Faros, fuegos del Cerco, fuegos de paso y fraguas son brasa honda: los **enciende o aviva,** nunca los apaga.

A braseros y lámparas también los apagan la Repulsión a 5 y la Descarga. Vuelven a los 60 s. Nunca se tocan luces puestas por un jugador. El brasero gana la propiedad `lit`; los ya guardados sin ella salen encendidos (sources.jar, `StateDefinition`).

## 13. Quién obedece a la sombra

- **Todo** (etiqueta `doomforge:senses_shadow`): zombis, esqueletos y variantes, creeper, bruja, vindicador, saqueador, Cirio, Cirio alto, Cabo, Cenizo, Ánima, Centinela, Caballero, Arcanista y los `HUMAN` nuevos de la Parte 4. A los de la Bruma no los ciega la Bruma.
- **Duros:** Cabo, Centinela, Caballero, Arcanista y los de la Parte 4. Caballero y Arcanista conservan, tras el sobresalto, sus 30 ticks de mirarte (leído).
- **Como en Minecraft,** y tu clic es un golpe normal: araña, enderman, piglins, blaze, warden, devastador, otros mods y cualquier incursión activa.
- **Como hoy:** Acechante, Oren, Ysra, Gorm y Vhal. No se les sorprende.
- **Quietos** [E4]: sentido al revés. Quieto 8 ticks, aun con la guardia alta, bulto 1; moviéndote, 0. **Ulmarro** [E6]: solo oído, a radio doble.
- **En un Remanso** [E4] la luz vale siempre 1.

**El Ascua te delata** desde I hasta que la dejas en V: usarla deja en 60 a todo Cirio a 24 bloques, y van **a donde la usaste.** En IV es tu señuelo. Sin ella, bulto × 0,8.

### Cómo se engancha

**No se cancela ningún evento:** `GoalSelector` detiene la meta en marcha antes de fijar la nueva, así que cancelar dejaría sin presa al zombi que persigue a un aldeano (sources.jar).

- **Un filtro.** Al entrar al mundo cada enemigo de `senses_shadow` (`EntityJoinLevelEvent`), se envuelve el filtro de sus `NearestAttackableTargetGoal` de tipo jugador: conserva el que tenía y añade «está en Pelea con él». Se mira antes que la distancia: vale también a 2 bloques, donde Minecraft detecta siempre (sources.jar).
- **El mismo filtro, desde Duda,** en `LookAtPlayerGoal`. Sin él, un enemigo en calma se giraría a mirarte porque sí; el saqueador, siempre, a 15 bloques (sources.jar).
- **Access transformer:** `TargetingConditions.selector`, `NearestAttackableTargetGoal.targetConditions` y `targetType`, `LookAtPlayerGoal.lookAtContext` y `lookAtType`.
- **Entrar en Pelea:** al acabar el grito, `Awareness` le pone el blanco con `setTarget`.
- **Salir:** en Búsqueda detiene sus metas de blanco en marcha (`WrappedGoal.stop`). Ponerlo a nulo no basta: `HurtByTargetGoal` recuerda el suyo (sources.jar). Caballero y Arcanista guardan su presa aparte (`Rival#opponent`, leído): su Pelea acaba cuando ellos la sueltan.

**Que nadie quede dormido.** `Awareness` escucha `LivingChangeTargetEvent` sin tocarlo: si un enemigo recibe a un jugador como blanco por otro camino, pasa a Pelea. Así despiertan las trampas, el Corazón de Bruma, la manada de Cenizos y los que llama Vhal (leído: fijan blanco a mano). Todo daño tuyo que no mate, también. **Herir a un zombi, vindicador o saqueador sin matarlo despierta a los de su clase,** como en Minecraft (sources.jar).

## 14. Cómo se lee

- **Párpado** sobre su cabeza: ámbar y abriéndose con la duda; rojo, redondo y con golpe seco en el sobresalto; **blanco** si tu clic mata callado o alcanza el Reguero. En calma no se dibuja.
- **Arco en el borde,** ámbar: te mira alguien de fuera. Reusa `EdgeSight` (leído).
- **Sonido:** latido `WARDEN_HEARTBEAT` a 0,3, más rápido con la sospecha. Al tomar aire, su voz, aguda.

## 15. Campamentos

1. Tres entradas (sección 8), 24 a 32 bloques, 5 a 7 enemigos. El primero, el Bastión ocupado, está en la Parte 6.
2. Un escondite cada 8 bloques. Cada ronda deja 80 ticks de hueco cada 240. Dos conos por punto como mucho; dos rondas a menos de 7 bloques, para el Reguero.
3. El Cabo toca la campana **una vez**: llegan 3. Si cae antes, nadie.
4. **El Cabo aprende** [E3]: tras 3 muertes calladas con el mismo gesto lo grita, y 60 s lo previenen: miran arriba, pisan la hierba o van de dos en dos. **Un Reguero entero cuenta como una sola muerte.**
5. Los muertos siguen muertos si mueres o descansas; las sospechas vuelven a cero. Vencido, vale para todos.
6. El centro es una arena. **Nada falla por ser visto.**
7. `ShadowRoute` prueba con 2000 semillas que cada entrada tiene un paso sin ser visto.

## 16. Amigos, interruptores y peso

- Que vean a tu amigo no te descubre. **Quien pelea con él y no te ha visto es sorprendible.** Reguero, Calor y Pelea son de cada uno.
- El servidor acepta el clic si no estabas descubierto en los 4 ticks anteriores. Si niega, el gesto pasa a Cadena 1 con `ComboCorrectedPayload` (núcleo, sección 11).
- **`stealth.world`:** `ALL` (de fábrica), `CAMPS` u `OFF`. En `OFF` todos ven como hoy y no hay muerte callada.
- **Peso:** la sospecha viaja en 8 escalones, solo si cambia. Cada enemigo mira cada 4 ticks, repartidos, y traza al final: 40 trazados por tick como mucho. Meta sin medir: 0,3 ms por tick con 100 enemigos y 4 jugadores.

## 17. Robot y dueño

Etiquetas `altura` y `sombra`. **[2]**: solo cuenta en `runPlaytestPair` (núcleo, sección 12). Pasa si:

- **Alturas** de la sección 8: sube lo previsto; 0,5 más, no. **Salidas** de la 3: el golpe previsto.
- **Pelea junto a un muro,** 60 s: 0 agarres sin Espacio.
- **Tres paredes y dos dashes:** en calma, 0 de estamina; en Pelea, el costo escrito.
- **Colgado ante un Caballero:** caes a los 60 ticks y él no se esconde.
- **[2] Cada postura,** 100 ticks o su máximo: nadie expulsado, y quien llega tarde la ve.
- **[2] Hueco de 1 bloque,** y 200 ms de retraso: ninguna corrección de posición.
- **Torre:** con velos no agarra. **Estribo** con salto normal: pisa a un zombi y a un Cenizo.
- **Visión:** cada caso de la sección 9, ± 4 ticks.
- **Zombi tras un aldeano,** tú agachado a 1,5: no lo suelta en 200 ticks.
- **Saqueador en calma,** tú detrás a 6: no se gira.
- **Grito** cortado en el tick 13, calla; en el 15, alerta. **Cuatro zombis:** tres con Reguero; el cuarto te ve y el Calor está lleno.
- **Trampas, Corazón, manada, incursión:** todos despiertan. **Búsqueda** tras haberle pegado: suelta el blanco.
- **Soplar:** el brasero se apaga; el fuego de paso se aviva.

**Prototipos que juega el dueño, sin arte:**

- [E1] **El patio:** cuatro zombis entre muros de 3. ¿Te agarras cuando quieres? ¿Es justo el tiempo para cortar el grito? ¿Sabes por qué te vieron? ¿Quieres otra noche? **Sin un sí a la última, esta parte se replantea.**
- [E2] **La plaza del Faro 1** en bloques lisos. ¿Marea la pared? ¿Cae el pie donde esperas?
- [E5] **El patio con anclas** (Parte 6). ¿Gusta la cadena?

**Nunca se recortan** cornisa, Estribo, sobresalto ni Reguero.

## Lo que ofrezco a otras partes

- **Todas:** `Stance`; `Awareness.inFight(jugador)`.
- **1:** cómo venciste cada campamento: `SHADOW`, `FRONT` o `MIXED`; `Awareness.watch(mob, punto, ticks)`, para los guardias de Gorm; callar con una estela abierta.
- **3:** dones para `Gift`, consultados con `Gifts.has`: `LOOSE_BODY`, `SILENT_STRIKE`, `BREATH`, `WALL_RUN`, `FOOTHOLD`, `FOOTHOLD_SWEEP`, `EMBER_CHAIN`. `Ability` no recibe ninguno: el logro del árbol completo cuenta sus valores (leído, `PastDeeds`). Avisos: `ledge`, `vault`, `wall_run`, `foothold`, `chain`, `silent_kill`, `reguero`, `cry_cut`, `seen`.
- **4:** `SenseKind` (`HUMAN`, `MURK`, `STILL`, `HEARING`, `NONE`); `Awareness.reveal(mob, jugador)`, `.suspect(mob, jugador, valor)` y `.loudest(mob, ticks)`: sitio, radio y tick del ruido más fuerte que oyó.
- **6:** sección 8, `RouteCheck`, `ShadowRoute`; etiquetas `handholds`, `ember_anchor`, `hides`, `soft_landing`.

## Lo que necesito de otras partes

- **1:** murmullos de duda de los Cirios, de 25 letras o menos.
- **3:** recetas de ancla y asidero; que Muda llame a `suspect`; no ofrecer Golpe callado con `stealth.world = OFF`.
- **4:** `SenseKind` y tamaño de cada enemigo; qué golpes barren a ras; que el tirón del Ganchero acabe la postura.
- **5:** vecinos y aliados sin ruido ni sospecha.
- **6:** centro y límites de cada lugar; bordes, anclas y juncos; rutas que pasen `RouteCheck`; en `held_days`, trepar solo bloques.
