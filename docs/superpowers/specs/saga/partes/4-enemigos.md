# Parte 4. Enemigos y jefes

## En corto

- **Con las manos:** cada enemigo pide otra respuesta: desviar, saltar, pasar por debajo o apartarte. Y puedes retar a un soldado a un solo golpe, quietos los dos.
- **Verás** el dibujo de cada golpe antes de que caiga, soldados con una vela en la frente, estatuas que solo ven a quien se para y un enemigo que repite tu último ataque.
- **Cambia respecto a hoy:** algunos golpes de monstruos que ya conoces pasan altos, y rodar por debajo te salva. A los jefes nuevos los hiere moverte bien, no machacar.
- **Tú juzgas** si distingues un golpe alto de uno bajo sin pensarlo, y si te ríes con el caballero que nunca admite haber perdido.
- **Se puede quitar** la campana del sargento, el del garfio en el asedio y la sala del monstruo que come días.

**Golpes:** `aviso/descanso·daño`, en ticks y puntos de vida en Normal, sin armadura; `+` une los de una serie. **V** verde, **R** rojo, **M** violeta; sin letra, normal. **Respuesta:** G guardia, P parry, D dash, S saltar, B pasar por debajo, rodando o deslizándote.

**Certeza.** Lo de hoy está **leído**; *(sj)*, **coincide con el sources.jar**; lo demás, propuesta sin probar. Las duraciones salen de `cuentas/sim_enemigos.py`: al Oren de hoy le da 78 s y el simulador del mod, 68.

**Tamaños.** *Común:* 40 de vida o menos y sin postura. *Duro:* más de 40, o con postura. *Guardián:* Oren, Ysra y Gorm de hoy, Keshna, Tovrel, y los Ysra y Oren del IV. *Gran jefe:* Vhal, Ulmarro y Ondrasa.

## 1. Lo que se añade a `Blow` y `Attack`

| Pieza | Hoy (leído) | Se añade | Entrega |
|---|---|---|---|
| Altura | `BlowShape` solo tiene límite superior | `from` y `above(1.2)`, como fija `nucleo-arena.md` | E1 |
| Silueta | Solo color | `BlowCue`: `PLAIN, THRUST, SWEEP_LOW, SWEEP_HIGH, RING`, que salen de la forma; `GRAB` (E2), `HOOK` (E3), `HANGING` (E4) | E1 |
| Amago | – | `Blow.feint(id, 8)`: sin daño, destello ni sonido. No es un aviso: no rompe el mínimo de 9 | E1 |
| Aviso al cliente | `FoeMove`: gesto, tiempos y color | `cue` y `firm`, al final. Los pide la predicción del núcleo | E1 |
| Lo que sabe la mente | `Senses` y `Trick`: distancia, golpe y espera | `Foe` (pies, altura, detrás, quieto, guardia) y `Against`: `ANY, HIGH, BEHIND, GUARDING, STILL, CASTING` | E1 |
| Agarre | – | `Blow.grab(12, 5)`: sujeta 12 ticks, cámara libre, lanza 5 bloques, nunca a una caída mortal | E2, para su lección |
| Martilleo | Todo parry llama a `Stagger.apply`, que corta la serie | `Attack.firm()`: en `ServerGuard.parry`, si no es el último golpe, no aturde | E3 |
| Hacia arriba | `upTo` admite más altura que el atacante; `Strikes.inReach` corta en la suya | `inReach` pregunta a la forma | E3 |
| Tiro recto | `LINE` no apunta en vertical | `Kind.RAY`, al final de la lista | E3 |
| Marcas de suelo | `FloorMark`, solo de Vhal | Sirven a todos | E4 |

**Se ve en el mundo:** línea fina (estocada), arco al ras o al pecho, dos arcos que se cierran (agarre), círculo (onda), hilo tenso (garfio). Blanco si admite parry; rojo si no.

## 2. Reglas de todos

1. **Turnos,** como hoy: 1 en Fácil, 2 en lo demás. Flechas y garfios también los piden. [E1]
2. **En alto** contesta quien tenga golpe `HIGH`. Si nadie, a los 60 ticks el grupo se cubre a 8 bloques. [E1]
3. **Por la espalda** nadie gira de golpe: comunes, 12° por tick; duros, 18°. [E1]
4. **Agarre:** 18/24·6 **R**, solo si tuviste la guardia arriba 30 de los últimos 60 ticks. Lo usan Mellado, Tovrel y Oren. [E3]

**Escarmiento** [E3] (`foe/core/Lesson`). Tres veces la misma jugada en 200 ticks, sin otra en medio, y el enemigo asiente 10 ticks, con una línea blanca en los ojos y `NOTE_BLOCK_BASS`; la cuarta recibe respuesta. Dos jugadas distintas lo borran. No cuentan la cadena, el parry, la guardia ni un dash sin golpe; un Reguero entero cuenta como una.

| Repites | Te contesta |
|---|---|
| Golpe de dash | Medio paso atrás y corte, 12. G P D |
| Rodar, deslizarte | Barrido bajo, 14. S |
| Levantar, aire, pared, cuello | Tajo ascendente hasta 3,5 bloques, 13. P, D |
| Picada | Se aparta y corta al aterrizar, 14. G P D |
| El mismo hechizo | Paso lateral |

Lo usan duros y jefes nuevos. El Cabo lo grita a 16 bloques. Keshna y Ondrasa contestan **a la segunda** en su último tramo, con el mismo aviso.

## 3. Barridos altos [E1]

`foes.highSweeps`, activo; sin él, o sin `combat.newCore`, todo como hoy. Límite inferior de 1,2 y el mismo daño. Ni agacharte ni saltar bastan.

- **Caballero rúnico:** `knight_slash_2`, el del núcleo.
- **Oren de hoy:** el mismo tajo. `OrenBlows.four` lo construye aparte (leído): lleva su propio `above`.
- **Zombi adulto:** uno de cada tres, nunca el primero: `zombie_wide`, 16/16, 140°, brazo atrás a la altura del hombro.
- **Vindicador:** `vindicator_second`, hachazo de lado, 10/20.
- **Esqueleto del Nether:** `wither_sweep`, 12/16, 130°.

## 4. Cara a cara [E1]

| | Regla |
|---|---|
| Aceptan | Cirio y Cabo [E1]; Mellado y Keshna [E3]; Oren sin voluntad [E5]. Nunca arqueros, magos ni bestias |
| Empieza | Te ve y todavía no te ha atacado, ni tú a él. A **4–8 bloques,** quieto y con la guardia arriba **20 ticks.** Desde el 5 deja de acercarse |
| Señal | Barras negras finas arriba y abajo, silencio y `LODESTONE_COMPASS_LOCK` *(sj)*. Cámara libre |
| Qué hace | Camina hasta 2,4 bloques. **Uno o dos amagos de 8,** en que el brazo no pasa del hombro, a 6–14 ticks uno de otro. Luego, golpe **V** con aviso **14,** brazo atrás y destello |
| Tú | Parry. Soltar la guardia no lo anula: hay que volver a pulsarla. Si picas en un amago, te quedan los 3 ticks de la segunda pulsación (núcleo) |
| Si aciertas | El común cae. Duro o jefe pierde media postura en total. Los comunes a 8 bloques retroceden 20 ticks |
| Si fallas | Ese golpe y nada más: Cirio 8, Cabo 11, Mellado 9, Keshna 12, Oren 14 |
| Se anula | Te mueves, atacas, un amigo lo hiere o pasan 160 ticks: pelea normal, **sin castigo** |
| Los demás | Nadie más empieza un golpe contra ti mientras dura |

**Debuta** con el Cirio que guarda la puerta del Bastión ocupado. En los **Duelos de los Remansos** [E4] (Parte 6), quien aguarda turno tiene la vela en alto.

## 5. Enemigos de campo

| Enemigo | Idea | Aspecto, por código | Vida · armadura · postura | Entrega |
|---|---|---|---|---|
| **Cirio** `candle` | Enseña normal y alto | Túnica corta, vela en la frente | 24·2·no | E1 |
| **Cirio alto** `candle_archer` | Te baja del muro | Delgado, capucha, arco | 20·0·no | E1 |
| **Cabo** `candle_sergeant` | Si cae primero, nadie viene | Tres velas en corona, vara, campana | 70·8·80, duro | E1 |
| **Ganchero** `gaffman` | Te arranca de la pared | Brazo derecho enorme, garfio con cadena | 30·2·no | E3 |
| **Mellado** `nicked_blade` | Eres tú, con un defecto | Tu estatura, acero mate, muesca de luz | 80·4·100, duro | E3 |
| **Quieto** `still_one` | Solo ve lo que se detiene | Figura de yeso; se mueve a saltos de 4 ticks | 28·4·no | E4 |
| **Remendón** `mender` | Mátalo antes que a los suyos | Encorvado, aguja de un metro, hilos de luz | 56·2·no, duro | E4 |
| **Apagador** `candle_snuffer` | No viene por ti | Vela sin llama, pértiga, hilo de humo | 22·0·no | E5 |
| **Cirio lancero** `candle_lancer` | El de Zarza | Más alto, lanza de 3 bloques, llama blanca | 24·2·no | E5 |
| **Ayer** `yesterday` | Repite tu último ataque | Tu propia piel en azul ceniza | 95·4·100, duro | E6 |

Con el arma de su capítulo, un común cae en 3 a 5 golpes de espada, 2 o 3 de mandoble o 4 a 6 de dagas.

**Sentidos** (Parte 2): Quieto, `STILL`; Ulmarro, `HEARING`; Apagador, lancero y los demás jefes, `NONE`; el resto, `HUMAN`. A Keshna y a Ondrasa solo se las sorprende donde lo dice su fase.

| Enemigo | Golpe | Tiempos | Forma y respuesta |
|---|---|---|---|
| Cirio | Tajo y revés | 14/0·6+11/16·6 | 2,6 bloques; el revés es alto. G P D, y B en él |
| Cirio alto | Flecha; cuchillo | 22/38·5; 12/16·4 | Como las de hoy; G P D |
| Cabo | Vara alta y baja | 14/2·8+13/20·8 | B, luego S; G P D en las dos |
| | Estocada | 20/28·11 **R** | Línea 3,4. D |
| | Campana, una vez | 30/20 | Llegan 3; la corta cualquier golpe |
| Ganchero | Garfio | 18/22·3 **V** | `RAY` de 9, fijo 5 antes. P, D o soltarte |
| | Rueda | 15/18·6 | Alto, 4 bloques, 180°. B |
| Mellado | Martilleo de 3 | 12/0·7+12/0·7+12/24·9; cojo, último 18 | P P P, o D |
| | Paso y tajo | 14/20·9 **V** | Carga de 5. P, D |
| | Barrido bajo | 16/24·10 **R** | S |
| | Caída | 18/30·10 **V** | Radio 1,8. P, D |
| Quieto | Mazazo; abrazo | 15/18·7; 18/24·5 **R** | G P D; solo si llevas 20 ticks parado, D |
| Remendón | Aguja larga | 14/18·5 | Línea 4. Con P se enreda: abierto 40 |
| Apagador | Apagavelas | 12/14·5 | Solo si le estorbas a 4 bloques. Todo golpe le corta el soplido (Parte 5) |
| Lancero | Estocada | **60**/40·12 **V** | Línea 4,25. P, D |
| Ayer | Tu última jugada | Tu tiempo + 9, mínimo 14 | La de esa jugada |

- **Si estás en pared o aire:** el Cirio tira un cabo de vela, 16/18·4; el alto dispara cada 40 ticks y no cada 60; el Cabo lo manda disparar; el garfio te deja ante él, de pie y con control; el Mellado salta 4 bloques y corta; el Remendón lanza una puntada, 16/18·4; al Quieto, colgado le pareces quieto y te ve.
- **Si estás detrás:** codazo del Cirio y patada del Ganchero, 10/12·3; cuchillo del alto; vara baja del Cabo; el Mellado gira y se cubre; el Remendón huye a 9 bloques.
- **Mellado: nueve en toda la saga,** y vencido no vuelve. Dos en la plaza del Faro 1 cuando se abren los Terrados, tres en «Diez antes», uno en la tercera oleada y tres en la calzada. A los seis primeros les falta una pieza, y la muesca dice cuál. *Hombro:* no desvía. *Pierna:* no salta. *Pecho:* su serie acaba en dos. Los de la calzada están completos.
- **Quieto:** golpear, desviar, esquivar y lanzar cuentan como moverse; **mantener la guardia, no.** Despierto va adonde paraste. Tras 60 ticks sin verte se congela.
- **Remendón:** 40 ticks para coser a quien cayó hace menos de 100, a 10 bloques. Vuelve con media vida, una vez. **Quien murió callado no se cose.** Golpearlo o cruzar el hilo con dash lo corta.
- **Cirio lancero:** uno en todo el mundo. Entra cuando no queda nadie más de la tercera oleada y camina hacia Zarza, sin mirarte. Nada lo aturde y su vida no baja de 1. «Hoy sí» empieza cuando está a 4 bloques de ella **o cuando llega a 1:** pegarle sirve. Su golpe se detiene en el tick 58, dos antes del contacto. En el final se repite entero, con contacto en el tick 100 de la escena.
- **Ayer:** copia tu última jugada completa; sin ninguna, la cadena. Los hechizos, como bola de ceniza 16/16·6. Dale una picada y castiga su descanso de 26.
- **En grupo:** dos Cirios rodean y uno avisa; dos Mellados se turnan; el Remendón cose a dos; hay un Ganchero por tejado y un Ayer por jugador; un Quieto despierto alerta a 6 bloques.
- **Revancha:** Mellado y Ayer te esperan donde te mataron, como hoy el Caballero.

**El Cerco** [E5]. Ocho vivos como mucho; diez en la tercera. +40 % por amigo. Los tuyos no tocan a los Cirios lentos: son para tu parry.

1. 6 Cirios, 2 Apagadores.
2. 4 Cirios, **uno lento** (aviso 20) que va por Yesca, 2 altos, 3 Apagadores, 1 Ganchero.
3. 12 Cirios, **uno lento** por Cálamo, 2 altos, 4 Apagadores, Cabo, 1 Mellado; al final, el lancero.

**La calzada** [E7]. Primero, tres grupos de 4 Cirios y 1 alto; después, parejas: Cirio y Quieto; Cirio alto y Ganchero; Mellado y Remendón; Ayer y Cabo.

**Sonidos** *(sj)*: `CANDLE_EXTINGUISH`, Cirio que muere; `BELL_BLOCK`, Cabo; `CHAIN_PLACE`, garfio; `GRINDSTONE_USE`, Mellado; `SAND_FALL`, Quieto que despierta; `SHEEP_SHEAR`, costura.

## 6. Clavo, Jamás Vencido

Caballero de casco torcido. **No puede matarte:** si te deja en 1 de vida, baja la espada 60 ticks, te devuelve 10 y sigue.

### El duelo del puente [E1]

Tres bloques de ancho. Vida 100, armadura 10, postura 100 que no se recupera. Empieza al pisar el puente; si te vas, espera. Dura 45 a 90 s (cálculo).

| Asalto | Qué hace | Termina cuando |
|---|---|---|
| 1. Por debajo | Solo su tajo alto, 20/30·4 | Ruedas bajo uno |
| 2. A tiempo | Tajo verde, 24/**40**·4 **V** | Parry y crítico |
| 3. El remate | Serie de tres del Caballero, con 6 ticks más de aviso en cada golpe, a 4 de daño | **Quiebre,** prestado para este duelo. Se sienta: «¡Empate!» |

- **Nadie se atasca:** tras tres intentos fallidos pasa al siguiente asalto; tras el tercero se sienta igual.
- Su postura no se rompe antes del tercer asalto, y su vida no baja de 25 hasta el Quiebre.

### Después: medio minuto por capítulo

- **Faro 3** [E3]: intenta tu Estribo sobre un Ganchero, falla y cae a un toldo.
- **Reloj 3** [E4]: posa quieto; dos Quietos lo abrazan y no lo hieren.
- **Puerta interior del Bastión** [E5]: es la contraseña, y el Cirio de guardia se aparta. Cada paso suyo suena a 10 bloques.
- **Vías de la Veta** [E6]: espalda con espalda contra un Ayer, que le copia la caída del toldo.
- **Calzada** [E7]: lo tumban tres veces y se levanta tres.

## 7. Los jefes

**Reglas de todo jefe nuevo**

- *Cerrado:* de pie y peleando, solo frena la **cadena a destiempo:** pasa la parte de la tabla. Los golpes a compás y los de movimiento, las respuestas, los críticos y los hechizos entran enteros. Con parry, rotura o un descanso suyo de 20 ticks o más, entra todo. Oren y Vhal conservan sus reglas de hoy.
- **Tope por golpe: 8 % de su vida, nunca más de 60.** El Quiebre queda fuera. Se mide tras la armadura, como el de Vhal (leído).
- Escenas en plena pelea: 40 ticks como mucho, sin daño y con piernas y cámara libres; al repetir, la mitad.
- **Sonidos** *(sj)*: `AMETHYST_BLOCK_CHIME`, destello de Keshna; `BELL_BLOCK` grave, Tovrel; `PLAYER_BREATH`, vaho de Ysra; `WARDEN_SNIFF`, Ulmarro; `LIGHTNING_BOLT_THUNDER`, tormenta.

| Jefe | Vida · armadura · postura | Tope | Cerrado | Lector / Maestro | Bailarín |
|---|---|---|---|---|---|
| **Keshna** `keshna` | 360·6·140 | 29 | 45 % | 88 / 44 s | 99 s |
| **Tovrel** `tovrel` | 370·8·150 | 30 | 45 % | 118 / 50 s | 94 s |
| **Ysra** `ysra_hunter` | 310·4·no | 25 | 50 % | 61 / 31 s | 42 s |
| **Oren** `oren_bound` | 550·10·170 | 44 | 30 % | 73 / 40 s, y el hilo | 142 s |
| **Ulmarro** `ulmarro` | 420·6·no | 34 | 35 % | 102 / 61 s, y la huida | 78 s |
| **Ondrasa** `ondrasa` | 280·8·200 y 720·4·220 | 60 | 45 % | 4 / 2,3 min | 4,3 min |

*Lector, Maestro y Bailarín* son los estilos del núcleo.

**Guardianes de hoy, vencidos.** Si falta dar su don, el golpe mortal los deja 200 ticks con 1 de vida, sin atacar ni recibir daño. *Oren* [E1], de rodillas y la postura rota: un Quiebre lo acaba. *Gorm* [E2], manos juntas, que valen como Estribo. Luego mueren como hoy.

### Keshna, la Desenvainada [E3]

Azotea de 26 × 26, dos cornisas a +4, depósito central de 4 × 4 × 5 y un lado abierto con toldo 6 más abajo.

| Fase | Pausa | Ataques |
|---|---|---|
| **Saludo,** 100–60 % | 10–20 | Gira la muñeca y ofrece Cara a cara. Martilleo 12·7+12·7+12/24·9; estocada 20/28·12 **R** (D); barrido bajo 16/24·10 **R** (S) |
| **Tejados,** 60–25 % | 24–46 | Se esfuma a una cornisa. Destello y, 20 ticks después, cae: 20/34·12 **V**, radio 1,8. Con P, abierta 40. Hasta tres veces; luego Martilleo cojo 12·7+12·7+12·7+18/26·10 |
| **Espejo,** 25–0 % | 6–14 | Martilleo doble 12+18+12+18+12/28, de 7 y el último 10 |

- En *Tejados* puedes subir y sorprenderla: vale como Golpe callado.
- **Final:** en su última rotura cae el borde. Decide el gesto de la Parte 1.

### Tovrel, el Velador [E4]

Loma de 36 × 36 con doce bloques suspendidos entre 1,5 y 5 de alto y **doce flechas** paradas entre ellos; Remanso salvo el círculo que él pisa. Mide 2,6 y lleva un farol en un palo.

| Fase | Pausa | Ataques |
|---|---|---|
| **Ronda,** 100–65 % | 16–28 | Martilleo lento 16·8+18·8+24/28·11; farol alto y bajo 17/2·9+15/24·9 (B, S); campana 26/26·8 **R** (S) |
| **Alto el tiempo,** 65–30 % | 20–34 | Martilleo lento; **cortes colgados:** tres líneas al pecho que caen a los 24·9 **M** (B, D); agarre |
| **Cabezadas,** 30–0 % | 24–40 | Se duerme de pie 40 ticks, abierto. Despierta con 34/40·14 **V** |

- **Su llama** cambia cada 160 ticks y avisa 40 antes. Baja, solo ve lo que se detiene: si te mueves, golpea donde estabas.
- **Las flechas** son lo único que Lejanía abierta recoge y devuelve allí: 15 de postura cada una, 60 en total.

### Ysra cazando [E5]

Galería de 30 × 30 a oscuras, dos pisos, ocho pilares, seis braseros. Va antes que Oren.

| Ataque | Tiempos | Respuesta |
|---|---|---|
| Aguja desde lo oscuro | 20/34·11 **V**, carga de 8 | Vaho y tañido por su lado. P: abierta 40 y **la chispa alumbra** 8 bloques, 60 ticks |
| Tres agujas | 12·6+10·6+10/24·6 | P la corta |
| Abanico | 18/16·7 **M** | Entre dos rayos |
| Corte de hechizo | 12/18·4 **M** | Solo si cargas a 8 bloques. Pierdes la carga, no la esencia |

- **Su figura,** cada 200 ticks. **No echa vaho: Ysra está viva.** Golpearla te cuesta 2 de estamina.
- Clic derecho de pie enciende un brasero 200 ticks. **Usar el Ascua** manda su aguja siguiente a donde la usaste, una vez cada 400.
- **Final:** al 35 % se va, sin premio.

### Oren, sin voluntad [E5]

Patio de radio 16,5; espera en el centro. Ojos apagados, un hilo de luz de la nuca al cielo. Cerrado, también bloquea por detrás.

| Fase | Pausa | Ataques |
|---|---|---|
| **Orden,** 100–50 % | 6–12, sin amagos | Martilleo 12·8+12·8+12·8+12/22·10; estocada 20/28·14 **R**; agarre |
| **Duda,** 50–20 % | 6–12 | Martilleo cojo, último 18/24·11: esa espera es él resistiendo; onda 30/26·8 **R** (S) |
| **El hilo,** 20 % | 6 | Su vida ya no baja. Martilleo de cinco, 12+12+12+12+18/30 |

- En *El hilo* cuentan tres parrys **tuyos** al **último** golpe, no seguidos: el hilo se deshilacha, la espada tiembla, la suelta. Tras tres series sin sumar, el último avisa 22.
- **Final:** la escena de la otra mano (Parte 1).

### Ulmarro, el que come días [E6]

3,2 × 4,6 bloques, a cuatro manos, sin ojos, vientre abierto donde brillan mediodías.

- **Huida:** cuatro rectas de 25 con giros de 90°, 20 a 30 s. Va a 5,0 bloques por segundo, y a 5,8 si en los últimos 40 ticks hiciste un ruido de radio 12 o más; corriendo vas a 5,6. Si te alcanza, 8 de daño y te lanza 6 bloques **hacia delante**.
- **Sala** de 34 × 26 × 14, cornisas a +4 y +7, seis columnas de días. Va al ruido más fuerte de los últimos 40 ticks y gira 4° por tick. Si se corta, la huida acaba con él atascado.

| Ataque | Tiempos | Respuesta |
|---|---|---|
| Dos manotazos | 20/3·10+16/30·10 | B, luego S |
| Palmada | 24/28·9 **R** | Onda, S |
| Mordisco | 26/56·15 **R**, línea 6 | D. **Si muerde una columna, abierto 80** |
| Aspirar, desde el 50 % | 24/30·8 **R** | Tira de ti 30 ticks; D de lado |

Las columnas vuelven a los 600 ticks. **Final:** se abre y los días suben flotando.

### La última revancha: el Eco [E6]

`vhal_ember`, el Vhal de hoy en brasa, en la cima. Tus golpes lo atraviesan. No hay barra: se agrieta el martillo. Dura 45–90 s; el Maestro, 30. **No mata:** con 1 de vida te arrodillas 40 ticks, recuperas 10 y repites la ronda.

1. Yunque 22/40·8 **V**. Cuenta ese parry.
2. Martilleo 14+12+12/40·6. Cuenta el parry al último.
3. Martilleo 12+18+12+18+12/44·6. Cuenta el parry al último, y se parte.

Tres fallos en una ronda: ese golpe avisa 4 ticks más.

### Ondrasa [E7]

Patio redondo de 40, sin vacío.

**1. La carga** (280 de vida; 75 / 36 s). Encorvada, 2,6 bloques; con la carga, 4. Pausa 16–30.

- Peso 22/30·14 **V** (P, D). Revuelo alto y bajo 18/3·10+15/26·10 (B, S).
- Cada 240 ticks arroja un día sobre un tercio del suelo, 100 ticks. *Mediodía:* avisa 26, quema 3 cada 10. *Tormenta:* tres rayos, 24·8 **M**. *Noche:* no hiere; ahí te pierde y cabe un Golpe callado.

**2. El Remanso** (sin barra; 50 a 80 s). Nueve restos, bloques del dibujo entre 2 y 9 de altura, y tres correas a 3, 6 y 9: dos golpes o una picada cada una. **También desde el suelo:** cada Peso baja la carga a 2 bloques durante 30 ticks y ofrece la siguiente. Te arroja cascotes con 24 de aviso (D).

**3. Sin peso** (720 de vida; 98 / 49 s), tras los cinco segundos en que te empuña. Erguida, 2,2 bloques; pelea con **la Cinta,** la correa que cortaste.

| Tramo | Pausa | Ataques |
|---|---|---|
| 100–50 % | 8–16 | Martilleo 12·8+12·8+12·8+12/24·11; cojo, último 18; látigo bajo 16/22·11 **R** (S); Cinta recta 18/24·13 **R**, línea 5 (D) |
| 50–0 % | 6–12 | Martilleo doble 12+18+12+18+12/28, de 8 y el último 12 |

- Al cortar el arnés recuperas 2 frascos. **Desde entonces, cada intento empieza en *Sin peso*:** no vuelve a cargarla. En grupo basta que uno lo haya cortado.
- **Final:** con 1 de vida se arrodilla, invulnerable, y deja de contar como enemigo para el clic derecho. Sigue la Parte 1.

## 8. [Después]

- **Ecos,** uno por jefe tras el final. Cada victoria, hasta 5: +10 % de aguante, +12 % de daño y pausas 8 % más cortas. El de Vhal conserva su regla de hoy.
- **Heraldo,** 75·6·80, duro: grita a 24 bloques la jugada que repites, a la segunda.
- **Caballero de ronda,** 110·10·100, duro: el de hoy, con Martilleo.

## 9. Casos límite

- **Mueres:** el jefe vuelve entero si no queda nadie vivo dentro. La lápida, en la entrada (`Vigil.grave`, leído).
- **Sales de la sala o del mundo:** a los 100 ticks sin nadie, se reinicia. Con la pelea en marcha se entra hasta el 50 % de su vida.
- **Amigos:** por cada extra, hasta 3: +50 % de aguante, +25 % de postura. Cambia de objetivo tras cada ataque; vale el parry de aquel a quien apunta o de quien lo cubre (Parte 5). El aguante reduce el daño recibido: Minecraft no pasa de 1024 de vida *(sj)*.
- **Guardia apagada (`GuardTuning.enabled`, leído):** donde se cuentan parrys, y en el Cara a cara, vale un paso justo.
- **`foes.<id>.enabled=false`:** no aparece; `foes.lesson=false`, sin Escarmiento. Un jefe apagado se da por vencido, sin premio. Sin lancero, «Hoy sí» usa solo su dibujo.
- **Pacífico:** los jefes ni atacan ni desaparecen; los demás no salen.
- **Mala conexión:** el golpe cuerpo a cuerpo lleva la espera del núcleo; ondas, flechas, garfio, marcas de suelo y cargas, no.

## 10. Pruebas

`FoeTableTest` (núcleo) recorre todas las tablas: aviso de 9 o más, salvo amagos; 12 entre impactos de un Martilleo y descanso final de 22; una respuesta de suelo por golpe.

| Escena del robot | Comprueba |
|---|---|
| `foe-<id>` | Daño entero al quieto y 0 con cada respuesta. Lámina en aviso y contacto |
| `sweep-high` | Los cinco: rodar 0; agacharse y saltar, entero; apagado, como hoy |
| `face-<id>` | 19 y 20 ticks; 4 y 8 bloques; amago sin daño; moverse no castiga; nadie más golpea |
| `clavo-bridge` | Tres asaltos con y sin fallos; nunca mueres; irse y volver; mundo viejo |
| `firm-chain`, `gaff-wall`, `lesson`, `still-guard`, `mender`, `yesterday`, `oren-thread`, `ember-three`, `ondrasa-ground` | La regla propia de cada uno; las correas, sin subir |
| `lancer` | No muere; «Hoy sí» por distancia y por vida; se detiene en 58 |
| `<jefe>-phases`, `-reset`, `-shut`, `-two` | Umbrales; reinicio; qué frena la defensa cerrada y el tope; dos jugadores, en `runPlaytestPair` |
| `duels` | `PlayerSim`, 2000 por jefe: Lector, Maestro y Bailarín en las metas del núcleo; tiempos a un 25 % de la tabla |

**Juegas antes:** II, un Mellado en el trozo de los Terrados (Parte 6); III, tres Quietos y un Cirio; V, Ayer con cinco jugadas; VI, Ondrasa 2 con cubos, por arriba y por el suelo.

## 11. Con las otras partes

**Ofrezco:** `FoeRank.of(mob)`, el tamaño de todo enemigo, también de Minecraft; `FaceOff`; aviso ajustable para el Molde.

**Necesito:**

- **Parte 1:** textos de jefe, de Clavo y de sus tres asaltos.
- **Parte 2:** `SenseKind`; `Awareness.loudest`.
- **Parte 3:** `Acts` con tick y `ON_BEAT`. Vidas calculadas con su arma *justa*.
- **Parte 5:** regla de bandos única, usada por `Strikes.within` y `FloorMark`; `fireTargets`; cuerpo aliado para Clavo.
- **Parte 6:** salas con su `Arena`; `harness_cut` por jugador.
