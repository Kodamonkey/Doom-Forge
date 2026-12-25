# Sigilo: «La sombra también se mueve»

> **Antecedente, no manda.** Se escribió antes de cerrar el diseño. Si choca con `nucleo.md`, `historia-y-entregas.md` o las partes, valen ellos.

Diseño, 2026-12-25. Se apoya en `columna.md` y en los informes `seam-*`. No se compiló ni se jugó nada.

**Etiquetas.** *leído*: visto en el código de DoomForge. *coincide con el sources.jar*: visto en NeoForge 21.1.268. Todo número sin etiqueta es un valor inicial propuesto, por probar. Tamaños S a XL, con la escala de `seam-movimiento.md`.

---

## 1. Las siete decisiones

1. **Una sola regla para matar en silencio:** si no te ha descubierto y estás a 3 bloques, tu clic de siempre lo mata. De dónde vengas solo cambia el gesto.
2. **Ser visto no se castiga: es el arranque de la pelea.** Quien venía cazando empieza con la racha llena y los enemigos sobresaltados. Ninguna misión falla.
3. **Ser visto tampoco es instantáneo.** Primero duda, luego descubre y luego grita. Cortar ese grito es la jugada más emocionante del sistema.
4. **Se camina agachado casi a paso normal** y se mata encadenando. Esperar quieto nunca es la mejor opción.
5. **No hay cadáveres que esconder.** Queda ceniza, y la ceniza atrae a otros: es un cebo, no una tarea.
6. **Retar de frente y cazar en la sombra dan el mismo premio.** Cambian lo que te cuentan de ti, sin medidor de bondad.
7. **El Ascua guía te delata.** Es la mejor pista del giro de la saga, y se juega antes de entenderse.

**Regla de la saga, conservada:** el héroe es movimiento. La sombra es otra forma de moverse, no de pararse.

---

## 2. Qué hay hoy

| Hecho | Consecuencia | Certeza |
|---|---|---|
| Los monstruos ven en 360 grados; agacharse solo baja la distancia a 0,8 | Hay que añadir cono y duda | coincide con el sources.jar |
| `TargetingConditions.test` mira la distancia **antes** de trazar la línea de visión | Con `LivingVisibilityEvent` en 0, Minecraft se ahorra ese trazado: el sigilo devuelve parte de lo que cuesta | coincide con el sources.jar |
| La distancia mínima de visión es 2 bloques | Hay que cortar también `LivingChangeTargetEvent` | coincide con el sources.jar |
| `LookAtPlayerGoal` hace que un monstruo tranquilo gire a mirarte a 8 bloques, y usa la misma visibilidad | El mismo evento lo arregla. Sin eso, el cono sería injusto | coincide con el sources.jar |
| `HurtByTargetGoal` puede avisar a los de su clase sin que te vean | Ese aviso pasa por `setTarget`: se convierte en "van a mirar" | coincide con el sources.jar |
| Agachado en el suelo, el jugador no emite el suceso `STEP`; de pie sí | El oído sale gratis de `VanillaGameEvent` | coincide con el sources.jar |
| `Attributes.SNEAKING_SPEED` existe y el cliente lo usa | Agacharse rápido sin mixin | coincide con el sources.jar |
| La línea de visión va de ojos a ojos y solo la cortan bloques con choque | Ni la hierba ni un muro de 1 bloque te tapan: trazado propio, hacia el pecho | coincide con el sources.jar |
| Los rivales pasan 30 ticks mirándote (`Mood.STARING`) antes de pelear | Ya tienen su "descubrir" | leído |
| Cuatro sitios fijan objetivo a mano: `EmberTrapEntity`, `MurkHeartEntity`, `Cinderling`, `Vhal` | Deben llamar antes a "ya te vio", o el sigilo los dejaría dormidos | leído |
| `ThreatArcs` y `EdgeSight` señalan en el borde a quien no ves | Se reutilizan para "te están viendo" | leído |
| `StreakState.charge` llena la racha de golpe | Premio de arranque ya hecho | leído |
| `Murk.veil` da la Bruma aunque sea dorada; `Murk.at` da 0 | La Bruma dorada puede esconder en mundos con Vhal muerto | leído |

---

## 3. Lo que ven

**Cada enemigo guarda una sospecha de 0 a 100 por jugador** (los 4 más cercanos). Regla pura en `foe/core/Awareness`.

| Estado | Sospecha | Qué hace |
|---|---|---|
| **Calma** | 0 a 29 | Su ronda |
| **Duda** | 30 a 99 | Se detiene y gira hacia ti. Desde 60 camina hasta el lugar y mira alrededor |
| **Sobresalto** | llega a 100 | 14 ticks tomando aire. Los recios, 8. **Matarlo aquí corta el grito** |
| **Pelea** | tras el grito | Te fija como objetivo. Desde aquí, todo es lo de hoy: avisos y turnos |
| **Búsqueda** | te pierde | 200 ticks alrededor de donde te vio. Van 2 como mucho. Después, calma |

**Bulto** = postura × luz × escondite × ángulo × paso, entre 0,05 y 1,2.

| Factor | Valores |
|---|---|
| Postura | corriendo 1,2 · de pie 1 · planeando 0,6 · agachado 0,5 · colgado de cornisa 0,3 |
| Luz en tu cabeza | 10 a 15: 1 · 5 a 9: 0,7 · 0 a 4: 0,4 |
| Escondite | nada 1 · hierba alta agachado 0,3 · hierba alta de pie 0,7 · entre estatuas 0,2 · dentro de humo: no te ven |
| Ángulo | de frente (hasta 35° a cada lado) 1 · de lado (hasta 80°) 0,5 · detrás 0 |
| Altura | más de 35° por encima de sus ojos 0,25 · más de 60°: no te ven |
| Paso | 10 ticks tras dash, salto de pared o subir una cornisa: 0,6 |

- **Distancia aparente** = distancia ÷ bulto. Si pasa de 24, no te ve.
- **Ticks hasta descubrirte** = el mayor entre 6 y (2 × distancia aparente − 2).
- La línea se traza de sus ojos a tu **pecho**: agachado tras 1 bloque estás tapado.
- Baja 0,8 por tick después de 20 ticks sin verte.

| Situación, de frente | Te descubre en |
|---|---|
| De pie, de día, a 16 bloques | 1,5 s |
| Corriendo, de día, a 8 | 0,6 s |
| Agachado, de día, a 8 | 1,5 s; a 13 ya no te ve |
| De pie, de noche, a 8 | 1,9 s |
| Agachado, de noche | solo a menos de 4,8 bloques |
| Agachado en hierba alta, de día | solo a menos de 3,6 |
| De pie en un muro de 7, a 6 del enemigo | no te ve |

## 4. Lo que oyen

Sale de `VanillaGameEvent`, solo si lo causó un jugador o algo suyo. Sin línea libre, el radio baja a 0,6.

| Ruido | Radio |
|---|---|
| Agachado · caer sobre ceniza, heno, lana o musgo | 0 |
| Caminar · correr | 5 · 10 |
| Saltos en el aire, dash | 5 · 6 |
| Caída de más de 3 bloques · picada que falla | 8 · 14 |
| Abrir cofre o puerta · romper bloque | 6 · 14 |
| Flecha que cae · Descarga | 8 · 12 |
| Silbido | 14 |
| Choque de acero o parry · grito de alarma | 16 · 14 |
| Explosión | 32 |

- Un paso suma hasta 12 de sospecha; un golpe, hasta 55. **El ruido solo llega a 90:** hace mirar, nunca te descubre.
- **El grito no contagia la pelea:** quien lo oye queda en 90 y corre a mirar. Los Cenizos son la excepción, porque cazan en manada.

## 5. Cómo lo lee el jugador

1. **La marca sobre su cabeza,** un párpado de brasa: cerrado no se dibuja, se abre en ámbar con la duda, y rojo y abierto con un golpe seco al descubrirte. Cambia forma además de color.
2. **El borde de la pantalla:** el arco de `ThreatArcs`, en ámbar, con quien te está viendo desde fuera de tu vista.
3. **Tu ascua.** Una brasa junto a la mira, y la misma en tu pecho: viva si se te ve, tenue a medias, apagada si estás oculto. Solo aparece agachado o con un enemigo a 24 bloques.
4. **Marca de muerte:** un punto claro en la nuca cuando tu clic mata. Es la única señal que hace falta aprender.
5. **Sonido:** un latido grave que sube con la sospecha. Sonidos de Minecraft con otro tono.
6. **Murmullos escritos,** cortos, sobre quien duda: «¿Zarza?», «Otra vez el viento», «Yo no me levanto».
7. **Opción de cliente:** dibujar los conos en el suelo. Activa en el patio de práctica, apagada fuera.

La sospecha viaja en 8 escalones y solo cuando cambia de escalón.

---

## 6. Moverse en la sombra

- **Agachado:** velocidad de 0,3 a **0,75** (3,2 bloques por segundo). Gratis y desde el inicio.
- **Dash agachado:** 4,8 bloques, el hueco normal entre dos escondites.
- Agacharse ya impide caerse de un borde; soltarse para quedar colgado es del Cuerpo suelto.

**Escondites**

| Lugar | Regla | Tamaño |
|---|---|---|
| Hierba alta | Etiqueta de datos `hides`: hierba y helecho altos, caña, telas de ceniza y un bloque nuevo, **juncos de ceniza** | S |
| Altura | No es zona especial: sale del ángulo | incluido |
| Ceniza honda | Caer no suena ni duele. Hoy ya amortigua (*leído*) | S |
| Estatuas | A 1,5 bloques de dos caballeros de piedra | S |
| Bruma | A los humanos les baja el bulto a 0,5. A los mobs de la Bruma, nada | S |

**Luz**

- Braseros y lámparas **del mod** se apagan con clic agachado, Repulsión a 5 bloques o una Descarga. Vuelven a los 60 s. Nunca toca las antorchas del jugador.
- El Filo arcano ilumina: con él encendido cuentas como luz 10.
- **Bruma esconde, Quietud delata.** En la Quietud no hay sombras: la luz siempre vale 1.
- **La Bruma dorada también esconde y ya no quita aliento.** Le da uso en mundos terminados.

---

## 7. Matar en silencio

**Condición:** arma de combo en mano, enemigo sin descubrirte (o en sobresalto), a 3 bloques, 1,5 de altura y línea libre.

| Gesto | Cuándo | Detalle |
|---|---|---|
| **Espalda** | caso normal | 9 ticks, impacto en el 4 |
| **Arriba** | cayendo 1,5 bloques o más sobre él, con o sin picada | Sin daño de caída ni ruido |
| **Esquina** | pegado a una pared o dentro de hierba | Lo metes contigo |
| **Cornisa** | colgado, él a 1,6 del borde | Lo arrancas y sigues colgado. Necesita Cuerpo suelto |

- Desde el tick 5 se corta con dash, salto u otro golpe. 8 ticks invulnerable, como el dash.
- **Comunes** (hasta 40 de vida): mueren, con cualquier armadura.
- **Recios** (Caballero, Arcanista, Centinela, Cabo): pierden 35 % de su vida y quedan abiertos 40 ticks. Al Centinela le rompe el escudo. Una vez por pelea.
- **Jefes:** nunca pierden vida así (sección 9).
- **Jugadores:** nunca.
- El Cenizo muerto en la sombra no revienta.

### El hilo: cadenas

- Tras una muerte silenciosa, **40 ticks** en que otro enemigo sin alertar, a **7 bloques** y a la vista, muestra la marca. Clic: vuelas hasta él y lo matas.
- Hasta **3 seguidas**. Cada salto cuesta 1,5 de estamina. Alcanza 3 bloques arriba y 8 abajo.
- También vale contra quien está en sobresalto: así se corta un grito desde lejos.

### Si te ven: el arranque

Si mataste a alguien en silencio en los últimos 30 s y nadie peleaba contigo:

- racha llena, así que el primer crítico está listo;
- 5 de estamina;
- los que te descubren, 20 ticks sobresaltados;
- el Calor empieza con lo que ya cazaste.

Sin muertes previas, la pelea empieza como hoy. Nunca peor.

### Con magia y con los poderes de la saga

| Poder | En la sombra |
|---|---|
| Descarga | Apaga una luz a 40 bloques, y el ruido atrae |
| Repulsión | Tirar a un desprevenido desde 6 bloques cuenta como silencio |
| Carrera por pared | Pasas sobre la ronda y sales en golpe desde arriba |
| **Tajo pendiente** | Cuelgas el corte en su camino y él lo cruza solo |
| **Cadena de brasa** | Traes a un ligero hasta tu esquina |
| Al blanco | Brillas: no hay sombra mientras dura |

---

## 8. Engañar y desaparecer

**Una tecla nueva: G.** Libre mientras se juega; hoy solo la usa un botón de creativo dentro del árbol (*leído*). Falta repartirla con los demás diseños.

| Gesto | Qué hace |
|---|---|
| Toque, agachado | **Silbido.** El más cercano que oiga viene a mirar. Cada 3 s |
| Toque, de pie | **Desafío** (sección 11) |
| Mantener 5 ticks | **Soplo de ceniza:** humo a tus pies |

**Soplo de ceniza.** 30 de esencia, recarga de 12 s. Nube de 4 bloques, 5 s.

- Nada se ve a través. Los de dentro te pierden y tosen 20 ticks.
- Dentro, un común muere en silencio **aunque ya peleara contigo**.
- Recios y jefes no tosen; solo pierden de vista. Cubre también a tus amigos.
- Usa esencia para no crear objetos que guardar. Es el aliento de quienes apagaron la Fragua.

**Ceniza en vez de cuerpos.** Quien muere en silencio deja una mancha 30 s. Otro guardia que la vea sube 60 y va a mirarla. Un dash por encima la borra.

**También distraen, sin construir nada:** flechas, bolas de nieve, bloques musicales y bloques rotos, porque Minecraft ya los anuncia.

---

## 9. Los fuertes y los jefes

**Aprenden.** Tras 3 muertes del mismo tipo en un campamento, el Cabo lo grita y los demás se cuidan 60 s:

- desde arriba: «¡Miren arriba!», y se anula la ventaja de altura;
- en hierba: la pisan al pasar;
- por silbido: van de dos en dos.

| Quién | Qué hace con la sombra |
|---|---|
| Caballero que te venció y espera | Puedes emboscarlo. La próxima vez espera con la espalda en un muro |
| Acechante | Usa tu mismo juego: no se le puede sorprender. Sin cambios |
| Oren, Ysra, Gorm y Vhal de hoy | Sin cambios. Te esperan despiertos |
| Eco de Ysra | Cuando apaga la luz, tú también desapareces. Un golpe desde la sombra por apagón: postura, no vida |
| **Keshna** | Se esconde en los tejados e intenta matarte en silencio. Un destello avisa. Con parry, la cazas |
| **Tovrel** | Donde pisa corre el tiempo: ahí hay sombra y puedes esconderte de sus Velas |
| **Oren, sin voluntad** | No busca: espera en el centro. Atacarlo por la espalda se bloquea solo |
| **Ulmarro** | Huida a oscuras: no te ve, te oye |
| **Ondrasa** | En su noche, un golpe desde la sombra le quita postura. En la Quietud no hay dónde esconderse |

---

## 10. Los Velas y sus campamentos

**Los Velas**, gente que juró no dormir para que el último día no acabara. Llevan una **vela encendida en la frente**. Tovrel, el Velador, les enseñó.

- **La vela es el indicador, dentro del mundo:** llama corta y pálida en calma, larga y ámbar en duda, alta y roja al descubrirte. Matarlos es apagarla.
- Alumbran: a 5 bloques de uno cuentas como luz 12.
- Reutilizan el cuerpo humano articulado de los rivales y los golpes con aviso.

| Papel | Vida | Qué hace |
|---|---|---|
| **Vela** | 24 | Ronda y espada. Dos golpes, avisos de 14 y 11 |
| **Vela alta** | 20 | Arco, en altura |
| **Cabo de Vela** | 70, recio | Manda, aprende y toca la campana **una vez**: llegan 3 más. Si cae antes, nadie viene |

### El primer campamento no se construye: se ocupa

**Los Velas ocupan Bastiones ya vencidos.** Sirve en mundos viejos, también en tierra explorada: las posiciones vencidas ya se guardan (`ClearedPlaces`, *leído*). No cambia un bloque.

- **Por arriba:** contrafuertes y muro de 7, con dos torres de 14 a 17.
- **Por la brecha:** los tramos caídos del muro.
- **Por la puerta:** 5 bloques de ancho y seis braseros. Es la del desafío.
- Dentro hay hasta diez caballeros de piedra: escondite entre estatuas.
- Guarnición: 3 Velas, 1 alta, 1 Cabo. Los muertos siguen muertos aunque descanses o mueras.

### Reglas para fortalezas nuevas

1. Tres entradas: alta, baja y abierta. Ninguna exige las otras.
2. De 24 a 32 bloques, 5 a 7 enemigos.
3. Un escondite cada 8 bloques o menos; un dash une dos.
4. Cada ronda deja un hueco de 4 s cada 12.
5. Sobre cada ronda, un apoyo de 4 a 8 bloques de alto. Dos rondas a menos de 7 bloques: ahí vive el hilo.
6. Nunca más de dos conos sobre el mismo punto.
7. El centro siempre es una arena donde pelear bien si te ven.

**`ShadowRoute`**, comprobador puro como `Climb`: recorre lugar y tiempo, y demuestra con miles de semillas que cada entrada tiene un camino sin ser visto. M.

### Por capítulos

| Cap. | Sombra |
|---|---|
| I | Todo lo básico. Bastiones ocupados. El primer zombi sobre el que caes es la lección |
| II | Tres faros, cada uno mejor por una entrada distinta |
| III | **El compás.** Los Velas ven lo que se mueve y los Quietos lo que se detiene. Cruzas un ejército parado alternando las dos cosas |
| IV | Al revés: **Apagadores** se cuelan hacia tus tres fuegos y tú los cazas desde tus tejados |
| V | Sin Ascua: bulto × 0,8 para siempre |
| VI | Un tramo en sombra con Ysra y otro de frente con Oren |

---

## 11. De frente o en la sombra

**Desafío.** De pie, sin pelea en curso, enemigos a 16 bloques. Alzas la hoja y todos se detienen.

1. Sale uno y queda a 3,5 bloques. Los demás forman círculo a 8.
2. Amaga de 0 a 2 veces y ataca de verdad. Avisos de 14, 11 y 9 ticks, uno por contrincante.
3. **Parry:** el común cae; el Cabo queda abierto y pierde 35 %. Hasta 3 seguidos.
4. Si fallas, recibes el golpe × 1,25 y empieza la pelea normal.
5. Al terminar: el mismo arranque que en la sombra, y 40 ticks en que nadie ataca.

Golpear a un espectador rompe el trato. Los zombis no entienden de honor: simplemente vienen.

### Lo que dice la historia

| | Sombra | Desafío |
|---|---|---|
| Maestro | **Ysra**, que apagó las lámparas para que nadie la viera dudar | **Oren**, que juró de pie |
| Qué le das | **Sueño.** Lleva siglos despierto. «¿Ya es mañana?» | **Memoria.** Dice su nombre antes de pelear |
| Qué queda | Una vela apagada en tu arboleda | Su nombre grabado en ella |
| Lo que cree el maestro | «Que no lo sepan es lo único amable que nos queda» | «Que lo sepan. Es lo único justo» |

- Ninguno tiene razón del todo. **No hay castigo, final distinto ni premio mayor.**
- Cálamo escribe cada campamento según cómo fue: «Se durmieron todos a la vez», «Llamó a la puerta» o «Entró en silencio. Salió con ruido».
- Los vecinos repiten versiones cada vez más exageradas.

### El giro que se juega antes de entenderse

1. **Cap. I y II:** si usas el Ascua guía cerca de los Velas, **todos giran hacia ti** (sospecha 60, a 24 bloques). Alguien explica: «Son de la misma lumbre». Es verdad, y es media mentira.
2. Una Vela dice al dormirse: «Ella te ve por la luz que llevas».
3. **Cap. III:** Ysra reconoce la luz. Cada vez que te encontraron cobra sentido.
4. **Cap. V:** dejas el Ascua en el yunque. Los siguientes Velas no se giran. **Por primera vez, ella no sabe dónde estás.** El juego lo dice sin texto.

---

## 12. Aprenderlo

- **Un consejo por cosa, una vez,** con el sistema `Hints` que ya existe: primera duda, primera marca de muerte, primer hilo, primer sobresalto y primer «te vieron». El último dice: «Te vieron. Tu racha está llena: aprovéchala».
- **Patio de Ysra** en el refugio: tres muñecos con vela, conos dibujados en el suelo y un circuito de 20 s. M.
- **Todo lo básico es gratis.** Cuatro nodos dentro de los 12 del segundo árbol:

| Nodo | Horas | Qué cambia |
|---|---|---|
| Hilo largo | 2 | Cadena de 5; cada muerte devuelve 1 de estamina |
| Caída doble | 2 | Desde arriba mata a los dos más cercanos |
| Paso hueco | 1 | Dash y caídas de hasta 8 bloques sin ruido |
| Soplo caminante | 2 | El humo te sigue 3 s |

---

## 13. Varios jugadores, Minecraft y servidor

**Amigos**

- Cada enemigo sospecha de cada uno por separado. Que vean a tu amigo no te descubre.
- Quien pelea con tu amigo y no te ha visto es sorprendible. Uno reta en la puerta mientras otro entra por arriba.
- Cadena, arranque y desafío son de cada jugador. El campamento vencido es de todos.
- El servidor decide cada muerte. Acepta el clic si el enemigo estaba sin alertar en los 4 ticks anteriores.

**Monstruos de Minecraft.** Etiqueta `senses_shadow`: zombis y variantes, esqueletos y variantes, creeper, bruja, vindicador y saqueador.

- Fuera: warden, enderman, arañas, piglins, blaze, ravager y mobs de otros mods.
- En una incursión activa no se aplica.
- Efecto buscado: de noche se puede cazar en cualquier parte. Efecto secundario: el mundo es algo más fácil, y puede cambiar granjas que usan al jugador como cebo. Clave de servidor `stealth.world`: `ALL` (por defecto), `CAMPS` u `OFF`.
- En Difícil, un zombi herido puede llamar refuerzos aunque muera en silencio (*coincide con el sources.jar*). Llegan sin saber dónde estás.

**Rendimiento**

- Cada enemigo mira cada 4 ticks, repartidos. Con 100 enemigos: 25 por tick.
- Orden: distancia, ángulo, luz (una lectura por jugador cada 4 ticks) y, solo al final, **un** trazado.
- Tope de 40 trazados por tick; lo que sobra espera al siguiente.
- Meta: menos de 0,3 ms por tick con 100 enemigos y 4 jugadores. **Sin medir.**
- Manchas de ceniza: 16 por mundo. Nubes: 8. Nada de esto se guarda, salvo la guarnición.

**Mundos viejos.** No cambia ningún dato guardado. Al brasero se le añade "encendido", activo por defecto; comprobar que los ya puestos siguen ardiendo.

---

## 14. Tamaños y orden

| Pieza | Tamaño | Depende de |
|---|---|---|
| Sospecha, cono, luz, eventos y "ir a mirar" | **M** | |
| Oído | S | sospecha |
| Marca, arco, ascua, latido | **M** | sospecha |
| Agachado rápido y hierba | S | |
| Muerte por espalda, arriba y esquina | **M** | sospecha |
| Hilo | S a M | muerte |
| Sobresalto, grito, arranque | S | sospecha |
| Ceniza y silbido | S | oído |
| Soplo de ceniza | M | sospecha |
| Apagar luces | S | |
| Desafío | M | |
| Vela, primer cuerpo · cada papel más | M · S | |
| Bastión ocupado | M | Vela |
| Fortaleza nueva, cada una | L | `ShadowRoute` |
| `ShadowRoute` | M | sospecha |
| El compás | M | Quietos |
| Muerte desde cornisa | S | Cuerpo suelto |

**Todo junto: XL. Sin mixins.**

### La versión más pequeña que ya encanta (L)

**«Primera sombra»**, en el mundo de hoy, sin lugares ni enemigos nuevos:

- cono, duda y sobresalto en zombis, esqueletos, creepers y Cenizos;
- marca sobre la cabeza y marca de muerte;
- agachado rápido, hierba alta y pasos que suenan;
- muerte por la espalda y desde arriba, con hilo de 3;
- arranque al ser visto;
- tres consejos.

**El momento:** de noche, cuatro zombis. Caes sobre uno, vuelas al segundo, el tercero toma aire para gritar, le cortas el grito y el cuarto te ve con la racha llena. Diez segundos.

**Después:** 2) Velas, Bastión ocupado, ceniza y silbido. 3) Soplo, luces y desafío. 4) Fortalezas con sus capítulos.

**Si hay que recortar,** en este orden: aprendizaje del Cabo, Soplo caminante, estatuas, murmullos. No se recorta el sobresalto ni el hilo.

---

## 15. Prototipos

| # | Prueba | Mide el robot | Juzga el dueño |
|---|---|---|---|
| **P1** | Cuatro zombis: cono, marca, muerte, hilo. Sin arte | Ticks hasta ser descubierto contra la tabla; muertes; cadena | **¿Da ganas de repetirlo?** Decide todo |
| **P2** | Sobresalto de 10, 14 y 18 ticks | Que se corta y que no | Cuál se siente justo |
| **P3** | Que el objetivo se bloquea bien: heridos, trampas, Corazón, manada, incursión | Todo | Nada |
| **P4** | 100 enemigos y 4 jugadores falsos en servidor dedicado | Milisegundos por tick, con y sin sigilo | Nada |
| **P5** | Bastión ocupado con cubos por Velas | `ShadowRoute` por las tres entradas | ¿Se entiende por qué te vieron? |
| **P6** | Desafío contra un Caballero | Amagos, parry, fallo | ¿Tensión o espera? |
| **P7** | Dos personas reales: una reta, otra entra | | La armonía y el retraso |

**Escenas en `ShadowScenes.java`:** cada fila de la tabla de visión; muro de 1 bloque; hierba; luz apagada; ruido que no pasa de 90; grito cortado y no cortado; cadena de 3; recio al 35 %; jefe intacto; arranque; humo; amigo visto y tú no; trampas que siguen despertando; y **todas las escenas de pelea de hoy otra vez**.

---

## 16. Riesgos

1. **Que un enemigo quede dormido** porque se bloqueó su objetivo. Es el fallo más probable. P3 va antes que nada bonito.
2. **Que matar en un clic vacíe las peleas.** Solo comunes, solo sin alertar, 3 seguidas. Si aun así sobra, se baja la cadena a 2, no la diversión de la primera.
3. **Que no se entienda por qué te vieron.** De ahí la marca, el arco y los conos opcionales.
4. **Que G haga tres cosas.** Si confunde, el desafío pasa a la guardia mantenida.
5. **Tirones con mala conexión** al volar hacia el siguiente. Mismo camino que el dash; se prueba en P7.
6. **Que los animales y vecinos cuenten como testigos.** No cuentan: solo miran los enemigos.

**Preguntas de gusto para el dueño.** Si no dice nada, vale lo elegido.

- ¿El mundo entero con sigilo, o solo campamentos? *Elijo: entero.*
- ¿Matar a un común de un clic? *Elijo: sí.*
- ¿Que el Ascua te delate desde el capítulo I? *Elijo: sí.* Cambia lo que ya conoce, y ese es el golpe.

**Cambio en `columna.md`:** "Misiones que fallan si te ven" sigue fuera. *Vela*, *Cabo de Vela* y *Apagador* son palabras comunes; falta buscar que no pisen nombres ajenos.
