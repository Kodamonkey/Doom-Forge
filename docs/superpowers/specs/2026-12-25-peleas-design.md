# DoomForge: peleas estilo souls — documento de diseño

- **Fecha:** 2026-12-25
- **Estado:** **aprobado por el dueño el 2026-12-25.** Revisado antes por cuatro lectores (tres como constructores y uno haciendo las cuentas de las peleas); sus hallazgos están incorporados.
- **Decisiones de fondo:** D-052, D-058, D-059, D-060, D-061, D-062.
- **Base técnica:** `docs/context/research/2026-12-25-peleas-base-tecnica.md` (leída y verificada contra las fuentes de NeoForge 21.1.268; nada jugado todavía).
- **Se apoya en** `2026-12-21-combate-propio-design.md` ("el diseño del combate"). Sus secciones 8 (racha y crítico), 10 (guardia y parry) y 13, pasos 2 y 3, siguen valiendo con los cambios de la sección 6 de este documento.
- **Reemplaza:**
  - el paso 7 del diseño del combate y las secciones 8 a 12 de `2026-12-20-etapa-2-design.md` (sistema de duelo, Caballero, Arcanista, aparición y mobs de Minecraft);
  - el orden de D-046: la cámara detrás del hombro pasa a después de esta etapa.

Las marcas **(decisión del asistente)** señalan lo que el dueño no dijo. Son propuestas que puede corregir. Los números son iniciales, todos configurables, y se ajustan jugando.

## 1. Intención

Palabras del dueño (D-052): lo que más le interesa son las peleas; que con su habilidad para moverse, pelear y coordinarse pueda superar mobs "difíciles y complicados, estilo un soul", más rápidos, más inteligentes y con mejores dinámicas, con parry, y con "armonía brutal en la movilidad y peleas".

Hoy el jugador ya se mueve y pega bien, pero los enemigos no están a la altura: el golpe de un zombi llega sin aviso, así que no hay nada que leer, y ganar es cuestión de aporrear. Esta etapa les da a los enemigos golpes que se leen, y al jugador, con qué contestarlos.

## 2. Cómo se juega (resumen para el jugador)

Un enemigo **avisa** (levanta el brazo, suena), **golpea** en un momento fijo y **queda abierto** un instante. Tú eliges:

| Respuesta | Qué pasa |
|---|---|
| Clic derecho justo antes del golpe (**parry**) | No te hace daño, queda aturdido y tu crítico se carga |
| Clic derecho mantenido (**guardia**) | Lo paras gastando estamina |
| Ctrl (**dash**) | Lo atraviesas sin daño |
| Caminar hacia atrás o a un lado | Los golpes lentos fallan. Los rápidos, las embestidas y los rivales piden guardia, parry o dash |
| Seguir pegando | Lo hieres, pero el golpe te llega |

- **Monstruos de Minecraft:** todos avisan, cada tipo con su ritmo. En grupo atacan de a uno o dos y los demás te rodean.
- **Rivales:** pocos y nuevos. El **Caballero rúnico** pelea con espada, se cubre y castiga. El **Arcanista renegado** pelea con tu misma magia.
- **Si un rival te mata,** se queda ahí con la vida llena hasta que vuelvas.
- **Si mueres,** tus cosas quedan juntas en una **lápida** que solo tú ves. Al tocarla, todo vuelve a su sitio, con la armadura puesta.

## 3. Metas, no-metas y anti-metas

**Metas**

1. Guardia, parry, racha y crítico funcionando contra enemigos que avisan.
2. Todo golpe cuerpo a cuerpo de un monstruo común se puede leer y evitar.
3. Los grupos presionan sin ser injustos.
4. Dos rivales que exigen leer, con revancha.
5. La lápida: no pierdes nada y sabes a dónde volver.
6. **Toda pelea se puede ganar solo con el equipo inicial:** combo, guardia, parry y dash en el suelo (D-061). Se demuestra con una simulación y con un duelo jugado por un agente (sección 14).
7. El mod funciona sin Epic Fight.

**No-metas (en esta etapa)**

- El árbol de habilidades (D-061), el minimapa (D-060), los jefes y la Bruma. Cada uno tiene su propio diseño después.
- El **Filo arcano**: es un premio del Caballero en el árbol, así que se construye con el árbol (decisión del asistente). La tecla H sigue reservada.
- La cámara detrás del hombro: va después de esta etapa.
- Guardia, parry o esquive en monstruos comunes. Eso distingue a los rivales.
- Equilibrar el combate entre jugadores (D-024).

**Anti-metas (sería un fracaso aunque funcione)**

- Un golpe que no se puede evitar de ninguna forma.
- Que aporrear sea la mejor manera de ganar.
- Un aviso que no se distingue de la pose normal del monstruo, o que no se nota en primera persona.
- Un parry que depende de la suerte.
- Que salir de noche a hacer otra cosa sea agotador.
- Perder objetos o duplicarlos con la lápida.
- Granjas de monstruos, incursiones y aldeas que dejan de funcionar.

## 4. Restricciones

- Las de `AGENTS.md`: núcleo puro con pruebas primero, cliente separado, sin mixins, nombres y arte propios, versiones fijadas, el servidor manda. Se permiten líneas en el *access transformer*.
- Minecraft corre a 20 ticks por segundo. Los tiempos están en ticks (20 = 1 segundo).
- El zombi que avisa **no puede llegar antes de quitar Epic Fight**: Epic Fight quita el ataque de vanilla de los mobs que modifica.

## 5. Enfoques considerados

### 5.1 En qué orden se construye (lo eligió el dueño, D-062)

| Enfoque | A favor | En contra |
|---|---|---|
| **Una pelea completa primero (elegido):** parry con el zombi que avisa, se juega y se ajusta; después el resto | El parry se ajusta contra alguien que avisa antes de construir encima | El primer duelo tarda más |
| Primero el duelo | Llega antes lo más emocionante | El enemigo más difícil sobre un parry sin ajustar |
| Por capas: todas las defensas, luego todos los enemigos | Ordenado | Media etapa haciendo parry a ciegas |

### 5.2 Cómo hacer que un monstruo avise (decisión del asistente)

| Enfoque | A favor | En contra |
|---|---|---|
| **Un "portero" en cada monstruo (elegido):** deja que Minecraft lo acerque y le impide pegar; el portero avisa, golpea y descansa | Conserva lo que cada monstruo tiene de propio (veneno, hambre, condiciones); sirve igual para los del Nether, que piensan de otra forma; aguanta el cambio de arma de los esqueletos | Depende del orden interno en que Minecraft revisa las metas de un mob |
| Reemplazar la meta de ataque de cada monstruo | Más control | Se copia el comportamiento de cada uno; falla en silencio con los esqueletos; no sirve en el Nether |
| Cancelar el daño y repetirlo más tarde | Vale para cualquier mod | Minecraft ya mostró el golpe: se verían dos |

### 5.3 Dónde vive la lápida (decisión del asistente)

| Enfoque | A favor | En contra |
|---|---|---|
| **En los datos del jugador (elegido);** su cliente la dibuja en el mundo | Se guarda en el mismo archivo que el inventario: un cierre brusco no pierde ni duplica. Nada la puede romper | Otros jugadores no la ven |
| Un bloque en el mundo | Todos la ven | Se guarda aparte del jugador: un cierre brusco pierde o duplica todo. Agua, pistones, explosiones y la plataforma del End la pueden romper |

## 6. Lo que hace el jugador: cambios al diseño del combate

Las secciones 8 y 10 del diseño del combate se construyen como están, con estos cambios (decisiones del asistente, porque el mod creció desde entonces):

- **Qué armas se cubren:** todas las de `doomforge:combo_weapons`: espadas, dagas y mandoble, con la misma ventana de parry. Hachas y herramientas no. Cada clase tiene su pose de guardia.
- **El crítico** usa los multiplicadores de su clase de arma, como los demás golpes.
- **Ventana de parry:** cuenta un golpe que llega de 1 a 5 ticks después de la pulsación. El 6 ya es guardia.
- **Apretar a ciegas no sirve:** si una pulsación no para nada, la siguiente ventana de parry se abre recién a los 20 ticks. Después de un parry logrado bastan 10. (Con los 10 de antes, apretar a ritmo fijo tenía la ventana abierta la mitad del tiempo.)
- **El parry aturde 30 ticks, no 20.** Con 20, el crítico que el parry acaba de cargar no cabía con el mandoble y apenas con la espada.
- **Orden de las defensas:** Lejanía, Égida, dash, parry, guardia. Un solo punto lo decide, para cualquier ser vivo.
- **Costo de la guardia:** la mitad del daño del golpe **sin contar la dificultad** del mundo. Así en Difícil duele más fallar, pero cubrirse cuesta lo mismo.
- **Con la guardia arriba no recuperas estamina.** Si no, quedarse cubierto sería gratis. Con la guardia rota tampoco se abre ventana de parry.
- **Levantar la guardia corta tu golpe, pero no te deja pegar antes:** el siguiente golpe espera lo que faltaba del cortado. Si no, alternar los dos botones pegaría más rápido que el combo.
- **Golpe que Minecraft habría ignorado** (llega muy pegado a otro): la guardia lo para sin cobrar. El parry siempre cuenta.
- **Cubrirse y magia:** cargar la Descarga o la Convergencia, o levantar Lejanía, baja la guardia. Égida y Repulsión no. Al terminar, la guardia vuelve si sigues apretando, sin abrir ventana de parry.
- **Clic guardado y además mantenido, con la racha cargada:** sale el crítico.
- **A quién se le puede hacer parry:** a cualquier ser vivo que pegue cuerpo a cuerpo, avise o no. El golpe se anula y la racha se carga siempre; el dragón, el Wither y el warden no se aturden.
- **Guardia y parry nunca paran proyectiles ni magia** (como ya estaba aprobado). Para eso están moverse, el dash y la Égida.
- **Clic derecho sobre un ser vivo:** hay guardia si es un monstruo, un jugador o una criatura que está atacando (un lobo enojado). Si no, hace lo de Minecraft.
- **Destello del parry:** blanco, no verde. El verde queda para avisar golpes fuertes (sección 7.2).
- **Una sola pregunta por habilidad:** el código consulta en un único lugar si un jugador tiene guardia, parry, dash en el aire, doble salto o cada hechizo. Hoy la respuesta es siempre sí. El árbol la cambiará después.

## 7. Cómo pega un enemigo

Regla común a todos los que avisan, sean monstruos o rivales.

### 7.1 Las tres fases

| Fase | Qué hace |
|---|---|
| **Aviso** | Se planta, levanta el arma o el cuerpo y suena. Gira contigo y, poco antes del impacto, **fija la dirección** y ya no corrige: 4 ticks antes en los avisos de 14 o más, 2 ticks antes en los demás y en los rivales |
| **Impacto** | Un solo tick. Avanza hasta 0,8 bloques en la dirección fijada durante los últimos 4 ticks. Te da si estás a su alcance, dentro de un cono de 90° y sin pared en medio, medido desde donde queda tras avanzar hasta tu centro |
| **Recuperación** | Quieto y sin defenderse. Es tu momento |

- **Empieza a avisar** cuando te tiene a su alcance más lo que avanza: en un zombi, unos 2,2 bloques entre centros.
- **Fijar la dirección** es lo que hace útil moverse de lado contra los lentos. Dar vueltas a ciegas no alcanza contra los rápidos.
- **Aguanta:** desde que le toca atacar y está a 3,5 bloques o menos, tus golpes normales lo hieren pero no lo empujan ni lo cortan. Tú pegas desde más lejos que él; sin esto, aporrear lo mantiene fuera de su alcance y nunca llega a avisar.
- **Lo cortan** el parry, el crítico y la Repulsión, que además lo empujan (en los rivales, con los límites de la sección 10.2). Así la magia también tiene su papel en la pelea.
- **Si el golpe entra,** conserva todo lo que ese monstruo hace en Minecraft: veneno, hambre, fuego, encantamientos.
- Si el objetivo muere, se va lejos o cambia, el aviso se abandona sin golpe.

### 7.2 Cómo se ve y se oye

- **Golpe normal:** la pose y un sonido corto de esfuerzo. Sin destello.
- **Golpe fuerte de arma (solo rivales):** destello **verde** y sonido de carga grave. Se puede cubrir, hacer parry o esquivar.
- **Golpe imparable (solo rivales):** destello **rojo** y un sonido agudo distinto. Atraviesa la guardia, el parry, la Égida y el escudo. Se esquiva con el dash o saliendo de su alcance. Lejanía sí lo para, como para todo.
- **Magia enemiga:** círculo de runas **violeta** en la mano y un sonido propio. No la paran la guardia ni el parry: muévete, usa el dash o la Égida.
- **Cada aviso se distingue también por el sonido y la forma,** no solo por el color.
- **Monstruos con forma de persona** (zombis, esqueletos, piglins, vindicador, enderman): mueven el brazo y el torso. El zombi ya camina con los brazos estirados, así que su aviso va mucho más atrás: un solo brazo por encima de la cabeza y el cuerpo echado hacia atrás.
- **Los demás** (arañas, hoglins, endermites): se inclina el cuerpo entero, se agachan y suenan. La araña además levanta las patas delanteras.
- **Si otro mod cambió el modelo de un monstruo,** queda la inclinación y el sonido.
- **Fuera de tu vista:** un arco en el borde de la pantalla señala de dónde viene, solo si el golpe es para ti y no lo ves. El sonido sale del monstruo.

### 7.3 Aturdido

- Dura 30 ticks tras un parry: no se mueve, no ataca, no hace daño por contacto y pierde el golpe que hacía. Al terminar corre su pausa normal, así que un parry siempre te da más tiempo que esquivar. Tiene su pose: cabeza caída y brazos sueltos.
- El crítico y la Repulsión aturden 10 ticks a un monstruo común, lo justo para cortarle el golpe. A los rivales, según la sección 10.
- Un creeper aturdido deja de inflarse, salvo que lo hayan encendido con un mechero. Un enderman aturdido no se teletransporta.
- Un enemigo aturdido sigue cayendo y recibe empujones. Si va montado, su montura también se detiene.

## 8. Los monstruos de Minecraft

Se aplica cuando su objetivo es un **jugador**. Contra aldeanos, gólems y otros mobs pelean como siempre, para no romper aldeas, incursiones ni granjas.

### 8.1 El zombi (el primero)

| Valor | Inicial |
|---|---|
| Aviso | 14 ticks (0,7 s) |
| Recuperación | 16 ticks (0,8 s) |
| Pausa mínima hasta el siguiente aviso | 10 ticks |
| Daño | el de Minecraft x1,5 (4,5 en Normal, sin armadura) |
| Velocidad al acercarse | x1,4: 4,5 bloques por segundo. Caminando hacia atrás (4,3) te alcanza; corriendo (5,6) te escapas |

El daño sube porque ahora el golpe se puede evitar (decisión del asistente). La vida no cambia: que dure más no lo hace más interesante.

### 8.2 Los demás

| Monstruo | Aviso / recuperación | Qué lo hace distinto |
|---|---|---|
| Husk, zombi aldeano | 14 / 16 | Como el zombi; el husk da hambre |
| Ahogado | 14 / 16 | En el agua pelea como en Minecraft. El tridente no cambia |
| Zombi bebé | 9 / 12 | Rápido de siempre; no se acelera |
| Piglin zombificado | 12 / 14 | Pega fuerte por su espada. Llegan en grupo: la regla de turnos es la pelea |
| Esqueleto, stray, bogged | arco de Minecraft | Un sonido de cuerda y un destello en la punta 6 ticks antes de soltar la flecha. La flecha se esquiva; la guardia no la para. Con espada: 11 / 14 |
| Esqueleto del Wither | 12 / 16 | 0,8 bloques más de alcance que un zombi; da wither |
| Araña, araña de cueva | mordida 9 / 12; salto 12 / 16 | **Salta** si estás entre 2 y 4 bloques: se agacha 12 ticks, fija la dirección y salta. Hiere una vez, al tocarte en el aire, y ahí se le hace parry. Se recupera al caer, acierte o no |
| Vindicador | 10, segundo tajo 10 / 20 | **Dos tajos seguidos**, cada uno con el 60 % de su daño de Minecraft. Enseña a no bajar la guardia tras el primero |
| Piglin (espada) | 11 / 14 | Con ballesta no cambia |
| Piglin bruto | 16 / 20 | Lento y muy fuerte: el parry vale oro |
| Hoglin, zoglin | 14 / 22 | Embiste: avanza 2 bloques en vez de 0,8. Levanta por los aires |
| Enderman | 9 / 14 | El más rápido de los fuertes. No se teletransporta desde que avisa hasta que se recupera, para que mirarlo no lo haga desaparecer; el resto del tiempo, como siempre |
| Endermite, silverfish | 9 / 8 | Chicos y de a muchos |
| Devastador | 16 / 20 | Cubrirse frena el golpe, pero cuesta mucha estamina |
| Blaze (solo su golpe de cerca) | 12 / 14 | En Minecraft pega sin mostrarlo. Sus bolas de fuego no cambian |

- **Daño x1,5** solo para los que en Normal pegan 6 o menos, contando su arma: zombis sin arma, arañas, endermites y silverfish. Con un tope de 8. Los demás pegan como en Minecraft, y las flechas y tridentes no cambian.
- **Velocidad:** x1,4 para los lentos, con un tope de 4,7 bloques por segundo. De ellos siempre puedes escapar corriendo (5,6). Los que ya son rápidos no cambian.
- **Quedan como en Minecraft,** porque su salto, picada, carga o rayo ya avisa: creeper, slime, cubo de magma, phantom, vex, guardián, pillager, evocador, bruja y ghast. **El warden es una excepción a la meta 2:** pega sin aviso y se queda así, porque está hecho para huir de él. Tampoco cambian lobos, abejas, osos ni gólems.
- **Mobs de otros mods:** quedan como están. La lista de quién avisa es una etiqueta de datos, así que se pueden añadir los que usen el ataque estándar de Minecraft.
- **Montados** (jinete de araña o de gallina): la primera versión los deja como en Minecraft (decisión del asistente).

### 8.3 En grupo

- **Turnos:** cada jugador tiene 1 turno de ataque en Fácil y 2 en Normal y Difícil. Solo quien tiene turno avisa y golpea.
- **Los golpes de dos enemigos nunca caen juntos:** entre los impactos de atacantes **distintos** pasan al menos 15 ticks, para que alcances a contestar cada uno. Una cadena de un mismo enemigo cuenta como un bloque: nadie más pega hasta 15 ticks después de su último tajo. Dentro de una cadena, 10 ticks entre tajos; con menos, Minecraft ignora el segundo si el primero te dio.
- **Los que esperan** te rodean a unos 4,5 bloques, moviéndose de lado y separándose entre sí. Giran los 6 más cercanos; el resto se queda a 7 a 9 bloques.
  - Si no pueden rodear (pasillo, escalera, agua, borde), se quedan quietos mirando. Nunca se tiran por un barranco por rodearte.
  - Los del Nether que piensan distinto (piglins, bruto, hoglin, zoglin) respetan los turnos, pero esperan sin rodear.
- **El turno se devuelve** al terminar la recuperación, al quedar aturdido, morir, alejarse a más de 10 bloques o tardar más de 60 ticks en llegar. Nunca se queda trabado: si el monstruo desaparece, el turno se libera solo.
- **Quien acaba de atacar** descansa 40 ticks si hay otros esperando.
- **Si no hay camino hasta ti** (torre, granja), nadie rodea y se amontonan como en Minecraft. Así las granjas siguen funcionando. El aviso, los turnos y la separación se mantienen. Alejarte caminando no cuenta como "sin camino": quien no llega solo pierde el turno.
- **Los arqueros** no usan turno. Si su flecha fuera a llegar a menos de 15 ticks de un golpe ya en marcha, aguantan el tiro hasta 20 ticks más. Las flechas nunca retrasan un golpe ni se separan entre sí.

## 9. La lápida

- **Cuándo aparece:** en cualquier muerte en la que se te caería algo o tendrías experiencia que perder. Con la regla `keepInventory` encendida no hay lápida. En modo extremo (hardcore) la muerte es la de Minecraft.
- **Qué guarda:** todos los objetos, cada uno con su casilla, incluidos los que tenías en el cursor o en la cuadrícula de fabricación, y **toda** la experiencia (Minecraft solo devuelve una parte).
  - Lo encantado con Desvanecimiento se pierde, como siempre.
  - Lo que suelten otros mods en esa muerte también entra.
- **Dónde:** donde moriste. Si fue en lava o en el vacío, en el último suelo firme que pisaste. En el agua o en el aire queda flotando ahí.
- **Cómo se ve:** piedra oscura con runas verdes, propia del mod, sin cuerpo sólido. Sale de ella una **columna de luz verde** que se ve de lejos. Solo la ve su dueño.
- **Al reaparecer,** un mensaje dice las coordenadas, la dimensión si es otra, y quién te espera si te mató un rival.
- **Al tocarla** (pasar a menos de 1,5 bloques):
  - cada cosa vuelve a su casilla de una vez, con la armadura puesta;
  - si la casilla está ocupada, lo que tenías ahora pasa a un hueco libre;
  - lo que no quepa **se queda en la lápida**, nunca cae al suelo;
  - la experiencia se suma a la que tengas.
- **No se vence.** Puedes tener varias a la vez.
- **Nadie más la abre** ni la puede romper.
- **Si un objeto no se puede leer** (quitaste el mod que lo traía), se conserva guardado y no arrastra a los demás.

## 10. Los rivales

### 10.1 Lo que comparten

- **Aspecto:** cuerpo articulado como el del jugador, con piel y animaciones propias.
- **Leen lo que haces:** saben si estás empezando un golpe, recuperándote, cargando un hechizo o comiendo.
- **Vida y postura visibles:** una barra de vida con su nombre arriba de la pantalla mientras peleas, y una barra fina de postura sobre su cabeza cuando no está llena.
- **Turnos:** un rival siempre ocupa uno de los dos turnos, así que mientras peleas con él solo puede atacarte un monstruo más.
- **Ningún golpe inevitable:** todo lo que hacen se puede evitar con guardia, parry, dash o moviéndote. Vale también tras un parry suyo.
- **Pegarle a su guardia rebota:** tu combo vuelve al primer golpe y tardas 6 ticks más en volver a pegar. El dash y la guardia siguen disponibles. Lo mismo contra la Égida del Arcanista. Es lo que hace que aporrear no sirva.
- **Contra trucos:**
  - Si no puede alcanzarte durante 5 segundos (torre, foso), se cubre de los proyectiles, se va de tu vista y recupera 2 de vida por segundo. Lejanía no cuenta: mientras la tengas arriba se queda fuera de su borde, rodeándote, sin curarse y sin disparar, y puede atacar cuando caiga.
  - Si huyes y te persigue 40 bloques, te deja, vuelve y se cura. Lo que retrocede él no cuenta (D-074).
- **Curarse en combate:** comer o beber a menos de 5 bloques le invita a un golpe rápido. Es posible, pero hay que ganarse el momento.
- **Peleando con varios jugadores** funciona, sin equilibrar.

### 10.2 Postura

Solo la tiene el Caballero. **El parry es la forma principal de romperla:** unos cuatro seguidos la vacían, o dos si después de cada uno le das el crítico. Aporrear la guardia, no.

- Medidor de 100. Baja cuando **bloquea** un golpe tuyo o cuando le haces **parry**. Recupera 15 por segundo tras 40 ticks sin bajar.
- **En 0 se rompe:** queda aturdido 60 ticks (3 s), sin defenderse. Al terminar vuelve a 100.

| Qué le haces | Postura |
|---|---|
| Golpe 1 o 2 de la espada, bloqueado | -8 |
| Golpe 3, bloqueado | -12 |
| Dagas / mandoble | x0,5 / x1,25 |
| Parry | -35, y queda aturdido 30 ticks |
| Crítico contra su guardia | -60, y el daño entra |
| Crítico sin guardia | -30, corta cualquier golpe suyo y lo aturde 10 ticks |
| Repulsión | lo empuja y corta sus golpes, menos el imparable; no aturde; -20 si estaba en guardia |
| Descarga / cargada, bloqueada | -10 / -25 |
| Convergencia, bloqueada | -100, y entra un tercio del daño |

- Su guardia cubre el frente (cono de 120°), también contra proyectiles. Por la espalda o el costado, el golpe entra.

### 10.3 El Caballero rúnico

Guerrero de armadura oscura cruzada de runas verdes, con espada.

| Valor | Inicial |
|---|---|
| Vida / armadura | 80 / 8 (el diseño anterior decía 40: aporreando caía antes de poder pelear) |
| Velocidad | 4 bloques por segundo al rodearte, 4,8 al entrar a atacar |
| Alcance | 2,6 bloques entre centros; el primer tajo avanza hasta 1,5 y los siguientes 0,8 |
| Golpe normal | 6 de daño; cadenas de 1 a 3 tajos con avisos de 11, 10 y 10; recuperación 16 |
| Pausa entre ataques | 10 a 20 ticks |
| Golpe fuerte (verde) | 11 de daño; aviso de 16 **o** 22, para castigar el dash apurado; recuperación 22; cada 6 a 10 s |
| Imparable (rojo) | 13 de daño; aviso de 20; recuperación 28; uno de cada cuatro fuertes, nunca dos seguidos |
| Castigo | 5 de daño; aviso de 9; solo si comes, bebes, tensas un arco o fallas un crítico cerca |
| Experiencia y botín | 20 de experiencia; 1 a 3 pepitas de hierro; 8,5 % de soltar su espada |

**Cómo se defiende**

- Cuando empiezas un golpe a menos de 4 bloques, 60 % de las veces levanta la guardia a tiempo, y 15 % de las veces se aparta con un paso (recarga de 4 s). El resto le entra.
- Se cubre hasta 40 ticks. Tras bloquear tres golpes seguidos, contesta con un golpe normal.
- **Guardia brillante:** a veces, mientras te rodea sin que le estés pegando, levanta la espada con un brillo **blanco** durante 18 ticks (recarga de 5 s). Si **empiezas** un golpe cuando el brillo lleva 7 ticks o más, te hace parry a ti: tu golpe se corta, quedas frenado 8 ticks y él contesta con un golpe de aviso de 16, así que todavía puedes defenderte.
  - Un golpe que ya venía en camino solo se bloquea: nadie puede reaccionar tan rápido.
  - Reemplaza al parry al azar del diseño anterior: ahora se ve y es tu error si caes (decisión del asistente).
- No se defiende mientras ataca, se recupera o está aturdido.

**Cómo pelea:** se acerca sin correr, te rodea a 3 a 5 bloques y alterna guardia y ataques. A quien aporrea lo bloquea y lo castiga. A quien lee y contesta se le rompe la postura.

### 10.4 El Arcanista renegado

Hechicero de túnica oscura, capucha y ojos verdes. Usa la misma magia que tú.

| Valor | Inicial |
|---|---|
| Vida / armadura | 40 / 2 |
| Distancia y velocidad | se mantiene entre 8 y 14 bloques; se mueve a 4 bloques por segundo, así que corriendo lo alcanzas |
| Descarga | cada 50 ticks; aviso de 12 con el círculo de runas en la mano; 5 de daño |
| Descarga cargada (círculo más grande y sonido más grave) | cada 10 a 14 s; aviso de 24; 10 de daño |
| Égida | 20 ticks, recarga de 4 s; si le llega un proyectil o empiezas un golpe a menos de 3 bloques |
| Repulsión | aviso de 12; si pasas más de 10 ticks a menos de 3 bloques; recarga de 5 s; después retrocede |
| Retirada | tras recibir 3 golpes seguidos salta unos 5 bloques hacia atrás; recarga de 4 s |
| Paso lateral | 30 % contra un golpe, recarga de 4 s |
| Golpe de mano | 2 de daño, aviso de 10 |
| Experiencia y botín | 20 de experiencia; 1 a 3 lapislázulis; 0 o 1 fragmento de amatista |

- **Sus proyectiles van más lentos que los tuyos** (1,2 bloques por tick) y apuntan a donde estás, no a donde vas a estar. Correr de lado los esquiva a distancia media o larga; de cerca, el dash.
- No tiene guardia ni postura. Un parry a su golpe de mano lo aturde 30 ticks; un crítico, 20; tu Repulsión le corta el hechizo y lo aturde 10.
- **Tu guardia y tu parry solo sirven contra su golpe de mano.** El resto es magia: este duelo se gana moviéndote.
- Mientras tiene la Égida puesta, esperar es la respuesta. Sus defensas gastadas son tu momento de acercarte con el dash.
- **Con tu Égida** puedes devolverle la Descarga, y le hace daño.
- **Su Égida deshace la Convergencia** en vez de devolverla: devuelta te mataría de un golpe.
- Sus hechizos no hieren a otros monstruos.
- Si lo encierras en una esquina, se queda a pelear con Repulsión y golpe de mano.

### 10.5 Dónde aparecen

- En todo el Overworld, sobre suelo firme, de día, de noche y en cuevas. No en biomas de hongos ni en el océano.
- **Raros de verdad:** como mucho un rival a unos 128 bloques de ti, y al menos 20 minutos entre la aparición de uno y la del siguiente cerca del mismo jugador. Los que te esperan para la revancha no cuentan. (De día casi nada más puede aparecer en la superficie, así que un peso bajo no alcanza para hacerlos raros.)
- **Nunca** donde haya luz de antorchas, dentro de una aldea ni en Pacífico.
- **El primer encuentro avisa:** suena un tono grave y sale su nombre cuando te ve (decisión del asistente).
- No te atacan por sorpresa: antes del primer golpe te miran 30 ticks y sacan el arma.
- El que no te mató desaparece si te alejas, como cualquier monstruo.
- Huevos de aparición en el modo creativo, y un interruptor por rival en la configuración.

### 10.6 La revancha

- **El rival que te mata** vuelve a su último suelo firme, recupera toda la vida y la postura al instante, y **te espera ahí**. También cuenta si te empujó a la lava o te remató una caída en plena pelea.
- **Las veces que haga falta.** Solo deja de esperar si un jugador lo derrota.
- **Mientras espera:**
  - no desaparece al alejarte, al cerrar el mundo ni en Pacífico (ahí espera sin atacar);
  - solo un jugador puede hacerle daño: ni el sol, la lava, los gólems ni una caída te roban la revancha;
  - está de pie, mirando hacia tu lápida;
  - te ataca cuando te acercas a menos de 12 bloques y te ve.
- **No te persigue lejos:** si huyes, a los 24 bloques te deja, vuelve y se cura (D-074). Así siempre puedes retirarte a prepararte.
- **Tu lápida queda cerca de él.** Llegar, esquivarlo, tocarla y pelear ya armado es parte de la revancha.
- **Dos rivales distintos** pueden esperarte a la vez.
- **Tus victorias quedan anotadas** por tipo de rival. Hoy no dan nada más; cuando llegue el árbol, lo que ya venciste cuenta (decisión del asistente).

## 11. Configuración

Servidor (`doomforge-server.toml`):

- `combat`: guardia, parry, racha, crítico y estamina, como dice la sección 14 del diseño del combate.
- `enemies`: interruptor general, turnos por dificultad, separación de impactos, multiplicadores de daño y velocidad, y aviso y recuperación de cada tipo.
- `rivals`: vida, daño, tiempos, probabilidades, aparición y revancha de cada uno.
- `grave`: interruptor, y si guarda la experiencia.

Cliente: el arco del borde de la pantalla y la columna de luz, cada uno con su interruptor.

- `enemies` apagado: los monstruos vuelven a ser los de Minecraft.
- `combat.enabled` apagado: también se apaga `enemies`, porque sin guardia ni parry no hay con qué contestar.

## 12. Orden de construcción

Cada parte tiene su plan, escrito justo antes (D-040), y termina probada en el juego por el agente. **El primer plan es solo la Parte 1.**

| Parte | Qué entrega | Qué puedes jugar al terminar |
|---|---|---|
| **1. Fuera Epic Fight** | Estamina propia; un solo punto de defensas; quitar la dependencia, sus datos y su documentación | Lo mismo que hoy, sin contornos ni flechas sobre los enemigos y sin la rueda de gestos |
| **2. Una pelea completa** | Guardia, parry, racha y crítico con sus animaciones; las tres fases; el zombi que avisa (y el husk, que es igual); aturdido; arco en el borde de la pantalla | **Tú contra un zombi.** Aquí paramos: lo juegas y ajustamos antes de seguir |
| **3. Todos los monstruos** | El resto de la tabla 8.2 y los turnos en grupo | Una noche entera |
| **4. El Caballero** | La lápida; el Caballero; la revancha | El primer duelo |
| **5. El Arcanista** | El segundo rival | El duelo de magia |

Después: la cámara detrás del hombro, el árbol de habilidades (con el Filo arcano) y el minimapa, cada uno con su diseño. El dueño decide el orden al terminar esta etapa.

**Antes de la Parte 1:** el dueño hace una copia de sus mundos. Se crearon con Epic Fight instalado y quitar un mod es un paso sin vuelta fácil. La Parte 1 comprueba que un mundo creado con Epic Fight abre sin él, con un mundo de prueba.

## 13. Cómo funciona por dentro

Lo que condiciona el plan. El detalle y las trampas están en la base técnica.

- **Núcleo puro**, con el azar recibido desde fuera para poder simular duelos:
  - guardia, parry, racha, crítico y orden de las defensas;
  - máquina de fases de un golpe (aviso, impacto, recuperación, aturdido);
  - reparto de turnos;
  - postura y decisiones de los rivales;
  - estamina.
- **Un escucha de daño** (`LivingIncomingDamageEvent`) para cualquier ser vivo. Al quitar Epic Fight, el orden Égida antes que dash deja de estar garantizado si no se hace esto.
- **El portero** es una meta propia que corre primero en cada mob, al entrar al mundo, y sirve también para los mobs del Nether. El aturdido puede llegar desde dentro de su propio golpe: no puede tocar la lista de metas en ese momento.
- **Quieto o aturdido** se hace con modificadores pasajeros de velocidad, salto y empuje, nunca con `setNoAi`, que se guarda en disco y apaga la gravedad.
- **La animación de un mob** viaja como dato sincronizado del propio mob, así también la ve quien llega a mitad del golpe. Los modelos de vanilla se cambian con la misma técnica que el del jugador, sin codos ni rodillas en los monstruos.
- **La lápida** se arma con la lista final de objetos soltados, con la casilla de cada uno. Hay que restar la experiencia que haya absorbido un catalizador de sculk y proteger el guardado objeto por objeto.
- **La revancha** se guarda en el propio rival. Al matar se escribe todo de una vez, porque el jugador puede reaparecer lejos y descargar la zona.

## 14. Pruebas

**Unitarias, primero:** todo lo que está en el núcleo, con los bordes de la ventana de parry (1, 5 y 6 ticks), la separación de impactos, los turnos que se liberan solos y el orden de las defensas.

**Simulación de duelos:** miles de peleas en segundos, un rival contra un jugador simulado que solo usa combo, guardia, parry y dash en el suelo, con espada y armadura de hierro:

| Jugador simulado | Contra el Caballero y contra el Arcanista |
|---|---|
| Lee los avisos y reacciona en 5 a 7 ticks, con fallos ocasionales | gana al menos el 70 % |
| Aporrea sin mirar | gana como mucho el 10 % |

Se mira también con piedra, diamante, dagas y mandoble: aporrear no puede pasar del 25 % con ninguna. Una cuenta previa del revisor da 5 % con diamante y 21 % con mandoble contra el Caballero de 80 de vida.

**En el juego, por el agente (D-049):**

- El aviso de cada monstruo visto de frente, de lado y en primera persona, y cada lámina mirada.
- Aporrear a un zombi sin moverse recibe al menos un golpe. Parry dentro y fuera de la ventana; guardia que cuesta y se rompe; salir del alcance durante el aviso; crítico y Repulsión que cortan un golpe.
- Seis zombis: nunca más de dos avisando a la vez, y todos terminan atacando.
- Un aldeano, un gólem y una granja siguen funcionando.
- La lápida devuelve 41 casillas distintas y la experiencia, tras morir en tierra, lava y vacío, y tras cerrar y abrir el mundo.
- La revancha: morir, volver y encontrar al mismo rival con la vida llena, dos veces seguidas.
- Un duelo completo contra cada rival con teclas reales, leyendo solo lo que se ve.
- Servidor dedicado hasta `Done (`.

**Lo que solo juzga el dueño:** si el parry se siente justo, si los avisos se entienden sin pensarlo, si los grupos agobian y si el Caballero es difícil pero justo.

## 15. Riesgos

- **La ventana de parry de 5 ticks** puede sentirse corta o larga. Por eso la Parte 2 termina con el dueño jugando.
- **Los brazos del zombi:** si el aviso no se distingue, se exagera la pose o se alarga el aviso.
- **Reaccionar a un golpe rápido:** un golpe del jugador conecta en 3 ticks. El Caballero decide en ese tiempo o no se cubre; con dagas, casi nunca llega. Es una ventaja de las dagas.
- **Cada cuánto aparece un rival** solo se sabe jugando.
- **Mods que cambien las metas o los modelos de los mobs** pueden chocar. Quedan los interruptores.
- **Mobs que caminan de lado** pueden trabarse en terreno irregular. Se quedan quietos antes que caer.
- **Quitar Epic Fight** puede dejar restos en mundos viejos. Se prueba antes y se pide una copia.

## 16. Lo que queda a quien construye

- Nombres de clases, paquetes y mensajes de red, siguiendo los que hay.
- Las poses exactas, sonidos y partículas, dentro de las secciones 7.2 y 10.
- El dibujo de la lápida, las pieles de los rivales y las barras, con el estilo del mod (oscuro con verde).
- La forma del arco en el borde de la pantalla.
- Cómo rodean y retroceden los rivales, dentro de las secciones 10.3 y 10.4.
- Ajustar los números de los rivales hasta cumplir la tabla de la sección 14, anotando el cambio. Si con números no alcanza, se cambia la regla y se le avisa al dueño.
