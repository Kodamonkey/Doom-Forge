# Parte 1. Historia

## En corto

- **Con las manos:** cada misión es una carrera, una caza o un duelo. Nadie te para para hablar: escuchas andando.
- **Verás** a gente que vuelve a tu mundo, te gasta bromas y después te rompe el corazón con esas mismas bromas.
- **Cambia respecto a hoy:** el juego te da una espada al empezar, alguien te enseña cada jugada y la historia sigue tras el último jefe actual. Lo ya escrito en las piedras no cambia ni una letra.
- **Tú juzgas** si los chistes hacen gracia, si la traición se entiende y si el final te aprieta la garganta.
- **Se puede quitar** toda misión opcional: ninguna hace falta para entender el final.

**Decide:** misiones, frases, pistas y ritmo. Verdad, dones, elecciones y finales, en `historia-y-entregas.md`. *Leído*: en el código. *J*: coincide con el sources.jar. Lo demás, sin jugar. 20 ticks, un segundo.

## 1. Lo que concreto del canon

- **Fue hace doce años.** Zarza tenía nueve cuando vio forjar su día.
- Quien sopló aguantó hasta el anochecer. Esa tarde juraron los tres y se rompió la escalera de Ysra.
- La hija de Tovrel se llama **Alba.** Nadie señala la coincidencia.
- Los tres martillazos al vencer a Vhal (leído: `EndingScript`, ticks 78, 98 y 122) son fuego, ceniza y nombre. Falta el cuarto.

## 2. Cómo se cuenta [E1]

- **Línea:** 60 letras como mucho, en dos renglones, y tres seguidas como mucho. Sobre la barra de objetos, con el nombre y sin ventana. Dura 30 ticks más 1 por letra; suena una página (`item.book.page_turn`, J).
- **Pasarla:** clic derecho sobre quien habla. **Irse:** a 16 bloques se corta; lo importante va al cuaderno.
- **Peligro:** espera 40 ticks de calma. En pelea, seis palabras.
- **Segunda vez:** solo la última línea; ante un jefe, nada.
- **Control:** siempre tuyo, salvo el brazo cuando Ondrasa te empuña.
- **Misión:** oída, aceptada (clic derecho), hecha, contada. Nunca fracasa; morir conserva lo hecho.
- **Con amigos:** quién ve y cobra cada escena, en la Parte 6.

El **Ascua** usa seis palabras como mucho hasta el final del III. Nadie explica teclas ni sabe que es gracioso.

## 3. Voces

- **Yesca** [E1]: rápida; trata al hierro como a gente. «Esto no me lo encargó nadie. Se nota, ¿verdad?» «Si humea, está pensando.»
- **Zarza** [E1]: corta, ya se está yendo. «Mañana me voy.» «Tengo la mochila hecha desde niña. Las manzanas las cambio.»
- **Clavo** [E1]: heráldico; jamás pierde. «Te he dejado ganar un poco.»
- **Cálamo** [E2]: de usted; crítico de tus muertes. «Araña. Araña. Esta fue pequeña; no quise ponerlo.» «Yo solo apunto. Eso decimos los que callamos.»
- **Oren** [E2]: formal; duda ante lo pequeño. «Hoy elegí la sopa. Yo. Nadie me lo dijo.»
- **Ysra** [E2]: baja; lo cuenta tarde. «Ayer alguien se cayó del tejado. Lo digo hoy, que ya se ríe.»
- **Gorm** [E2]: pocas palabras, muy serio. «Les dije: a casa. Quise ser amable.»
- **Keshna** [E3]: lleva el marcador. «Siete a cuatro. Ese no contó.»
- **Tovrel** [E4]: despacio. «Doce años dándole las buenas noches.»
- **Eco de Vhal** [E6]: confiesa como quien mide. «Esa guardia la hizo alguien con prisa. Yo.»

## 4. Los primeros 30 minutos [E1]

| Min. | Detalle | Palabras |
|---|---|---|
| **0–3** | **La espada,** de hierro de Minecraft, clavada en un muro bajo camino de la fragua (sitio y reparto, Parte 6). Se coge al tocarla. Si la pierdes antes de la fragua, Zarza te da otra | Ascua: «Sigue.» Primer salto: «Bien.» Zarza: «Toma. Esta ya la rompí yo.» |
| **3–8** | **Humo.** Los zombis llevan casco de hierro: el sol gasta el casco y no los quema (J). Dos dan la espalda; el tercero mira la puerta. Si te ven, peleas: vale igual | «No subas. O sube, pero callando.» Tras tu parry, dos pasos atrás: «Llegas temprano.» |
| **8–11** | Enciendes. Tos y ceniza (`minecraft:ash`, J). Yesca mira su propia yesca y se queda el nombre | «¿Hay fuego? Bien. ¿Y yo quién soy?» «Pues esa.» |
| **11–17** | **El puente de Clavo.** Repite cada gesto; cuándo pasa al siguiente, en la Parte 4 | «¡Alto! ¡Nadie cruza sin perder contra mí!» «¡Te agachas porque me temes!» «¡Esa te la he regalado!» «¡Empate!» Si no cupo el puente: «Huyó al verme.» |
| **17–20** | **Primera Vigilia:** clic derecho junto a Zarza; 400 ticks sin barras. No mira a la figura del horizonte: te mira a ti | «Si gano, me quedo hasta mañana.» Y se queda igual. «Miro todos los amaneceres. Por si acaso.» |
| **20–30** | Camino al Bastión, en silencio | Ante la puerta, el Ascua: «Bien.» |

**El reloj de la Vigilia.** Si aún no amanece, corre ×100 hasta la hora 22800, 12 segundos como mucho, y sigue normal. Lo hace `ServerLevel.setDayTimePerTick`, de NeoForge (J); al acabar, y al cargar el mundo, vuelve el valor anterior. No corre con `doDaylightCycle` apagado ni con otro jugador lejos, a más de 48.

**Fragua ya encendida:** Zarza espera en su techo, con los tres zombis abajo.

## 5. Del minuto 30 a Vhal

Guardianes en cualquier orden: **cada escena viaja con el suyo.**

| Tramo | Paso a paso | Palabras |
|---|---|---|
| **Oren** [E1] | Con 1 de vida se arrodilla 200 ticks, la postura rota, y un icono pide mantener clic. Si no lo haces, se deshace solo y el don es tuyo igual | «Con todo el peso. Por favor.» |
| **La profecía** [E2] | Primer descanso con un guardián vencido | Sección 6 |
| **Ysra** [E2] | Un velo queda prendido 12 bloques por el muro, con red debajo, hasta que lo cruces | «Arriba no hay escalera. Nunca hizo falta.» |
| **El Bastión que no duerme** [E1] | Un día después de Oren sale humo de su torre. Un Cirio guarda la puerta y levanta la espada: quieto, hay Cara a cara. No cierra el camino a Vhal | Zarza: «Han encendido el Bastión. Y Oren ya no está.» «¿Por la puerta y saludando? Yo usaría el muro.» |
| **Gorm** [E2] | Junta las manos, pisas, subes. Fuera espera una manada de Cenizos | «Pisa.» «Tú, pum. Luego no estás.» |
| **La plaza** [E2] | Con tres sellos, el Ascua lleva al primer tejado. El faro no prende por mucho que soples | Ascua: «Todavía no.» |
| **Vhal** [E2] | Eliges descender y la chispa tiembla por primera vez. Combate y final, como hoy | «Dile que ya puede salir.» |

## 6. La profecía, en sus tres sitios

Una sola clave de texto: `saga.doomforge.prophecy`.

| Vez | Escena | Palabras |
|---|---|---|
| **I** [E2] | Cálamo abre el libro de encargos; todos dejan lo que hacen. Al acabar lo cierra demasiado deprisa | «Encargo once. Sin firma.» **«La última hoja traerá el día en que ella descanse.»** Yesca: «¿Y quién es ella?» |
| **III** [E4] | Descanso tras salir del Valle. Todos miran el Ascua que llevas | Ysra: **la frase.** Yesca: «Descansar es… Ah.» Zarza: «¿Alguien quiere una manzana?» |
| **VI** [E7] | Ondrasa, de rodillas | «Esta la dicté yo.» **La frase.** «Pero hoy no. Quédate una tarde que no acabe.» |

- **Tras la primera** te tratan por ella. Yesca: «¿Puedo tocarla? Solo el pomo.» Zarza: «¿Y pone la hora?» Los demás te hacen sitio y te miran las manos. Tras la segunda bajan la voz al verte.
- **En V, Cálamo confiesa:** «Me la dictó ella. Yo solo puse el punto.»

## 7. Escenas principales

Gestos y efectos, en `historia-y-entregas.md`; ticks de la traición, en la Parte 5.

| Escena: dispara | Palabras | Se ve, dura |
|---|---|---|
| **I [E2]. El Libro**: llega Cálamo | «Las lápidas las pongo yo. ¿No lo sabía?» Sin muertes: «Ni una. Traje el libro para nada.» | Te da el cuaderno, 10 s |
| **Tres sillas**: descanso tras Vhal | Oren, con su ceniza en las manos: «¿Puedo sentarme?» «Rodilla al suelo. Y esperas.» Vhal, al despedirlo: «Dile que el pan estaba bueno.» | Una luz baja por el fuego. Ysra, en la puerta, no toca su cuenco, 20 s |
| **II [E3]. Contestan**: primer faro | Oren, detrás de ti: «No sabía si podía venir sin que me llamaras.» | Llamada contra dos Mellados; lejos se enciende una ventana |
| **El saludo**: azotea | Keshna gira la muñeca como el Molde: «¿A ti también te decía *bien*?» | 5 s |
| **La mano**: rota su última postura | «Suelta. No soy una deuda.» | 200 ticks; sin tecla, la subes |
| **Se giran**: último descanso del II | Cálamo: «Chispa, la sopa. Yesca, digo.» «Qué raro. Se giran cuando la usa.» | Dibuja Cirios, 5 s |
| **III [E4]. La estatua**: Reloj 1 | Guardia: «¿Esa estatua estaba ayer?» Gorm: «No nos vieron.» | Pasas mientras tres lo miran |
| **Un sello prestado**: tras el Reloj 2 | Ysra: «Tú el de la izquierda. Yo ya he ido.» Al salvarte: «Ese iba a gritar.» Al final: «Déjame el sello de Oren. Para guardarlo.» | Tres Cirios camino del Reloj 3. Ella mira a Gorm, que aquí no se deshace. Darlo es un gesto: tu progreso no cambia (`Seal` es un dato, leído) |
| **El alba**: Tovrel | Antes: «Le pedí a ella que no amaneciera.» «Fue la primera vez que lo hizo.» Vencido: «Quédate hasta que aclare.» Al clarear: «Buenas noches, Alba.» | 800 ticks, a 12 bloques |
| **La luz**: al salir | Sección 8 | 12 s |
| **IV [E5]. La víspera**: cruzas las seis anclas | Yesca: «Yo soplé la primera. Creí que era un cumpleaños.» Zarza suelta la mochila: «Hoy me quedo.» Ascua: «Nadie más. Te lo prometo.» | Nadie ataca hasta que tocas la campana. Yesca, al lado: «¿Ya?» |
| **La traición** | Ysra: «Aquí la ceniza no cae. Déjamelo aquí.» | Se lleva a Oren |
| **Hoy sí**: el Cirio lancero (cuándo, Parte 4) | Zarza: «Hoy sí.» | Blanco y quieto, 6 s |
| **La otra mano**: tercer parry a Oren | «Ahora pesa menos. Pruébalo.» | Toma la mano de Ysra, 8 s |
| **V [E6]. «¡Soplen!»**: descanso tras el IV | Cálamo: «Lo grité yo.» «Y me guardé el aire.» | Yesca sale sin mirarlo, 10 s |
| **Déjala aquí**: Ascua en el yunque | «Aquí hace calor.» «Ve.» | El suelo se abre |
| **Vigilia del fondo**: bajo Ulmarro | Vhal: «¿Quién la encargó?» Nadie contesta. Cálamo: «¡Soplen!» | Ella, en la puerta, con la carga a la espalda, 40 s |
| **La última revancha**: arriba | Antes: «Eran dos mitades. Tú eres la que anda.» Tras el tercer parry: «Falta uno. Ese no te lo puedo dar yo.» Ascua: «Yo te mandé.» Eco: «No fue culpa tuya.» | El Ascua se apaga |

**Clavo, dentro de lo principal.** Cada vez lleva un parche más, solo dibujado; con los cinco, también su placa.

- II, toldo [E3]: «¡Me ha empujado!» «Empate con el toldo.»
- III, Quietos [E4]: «¡Suéltenme! Bueno. Un poco más.»
- IV, puerta interior [E5]. Cirio: «¿Contraseña?» Clavo, detrás: «¡Clavo!» Cirio: «…Pasen.»
- V, vías [E6]: «No me he perdido. Exploro muy despacio.»

## 8. La luz: el acto que descubre al Ascua [E4]

1. La salida del Valle está apagada y un consejo dice: «Usa el Ascua guía». Si no la llevas, aparece en tu inventario, como al descansar (leído: `Keepsakes`).
2. La usas. La chispa no va a la puerta: cruza el valle a 1,5 bloques por tick.
3. Llega a la figura encorvada del horizonte. Callan viento y pasos 20 ticks.
4. La figura se gira y levanta su luz. Es como la tuya, y laten a la vez.
5. A los 40 ticks suena en tu mano la voz de siempre: **«Bien.»**
6. Otros 40 de silencio. Ysra: «Se llama Ondrasa.» La salida se enciende.

Con amigos basta uno.

**En IV habla entera,** solo al descansar: «No voy a pedirte perdón. Come algo.» «Sí, te ven por mí. Úsalo.» La segunda enseña que sirve de señuelo contra Ysra.

## 9. Misiones

**Negrita,** principal. Las habilidades que dan, en `historia-y-entregas.md`.

| Misión: quién, por qué | Qué divierte, o su sección | Cuaderno |
|---|---|---|
| **I [E1]. Humo**: Ascua | 4 | «Al parecer, llego temprano.» |
| **Alguien tose**: Zarza | 4 | «Se llama como lo primero que vio.» |
| **El puente de Clavo**: le tapas la gloria | 4 | «Empate, dice.» |
| **El Bastión que no duerme**: Zarza quiere su atajo | Puerta, muro o brecha | «Entré callando. Salí con ruido.» |
| **Tres candados**: los sellos [E1, Oren; E2, los otros] | 5 | «Ninguno me odiaba.» |
| **Abajo martillan**: Ascua [E2] | Plaza y Vhal | «Se arrodilló él.» |
| Papel y carbón: Zarza no entiende unas piedras [E2] | Carrera de estela en estela sobre la Bruma | «Alguien borró algo.» |
| **II [E3]. Tres faros**: ¿queda gente? | Tejados, sombra, altura | «Contestaron desde el tercero.» |
| **La que saludó**: una figura lejana | Keshna | «Me conocía de memoria.» |
| **Diez antes**: Keshna, o su nota | Tres Mellados en los talleres, cada uno con una jugada tuya | «Ninguna preguntó. Yo tampoco.» |
| Siete a cuatro: Keshna | Revancha casi sin tocar suelo; ganas su saludo | «Siete a cinco.» |
| La escalera rota: Ysra olvidó un velo | Escalar la Torre por fuera. Arriba, **un cuenco vacío y migas** | «¿La ceniza come?» |
| **III [E4]. La estatua**: Gorm insiste | Infiltración a compás | «Lleva un abrigo.» |
| **Tres relojes**: abrir el centro | Pelea entre escombros parados | «El sol dudó tres veces.» |
| **Un sello prestado**: Ysra | Caza en sombra, a dúo | «Se lo di.» / «No se lo di. Asintió.» |
| **Buenas noches**: parar el Valle | Tovrel, alba y luz | «Se llamaba Alba.» |
| Los de casa: Gorm busca a los suyos | Tres Centinelas; despedirlos con él | «Cerraba el horno. Dos veces.» |
| **IV [E5]. La víspera**: Yesca | Volar de fuego en fuego | «Zarza soltó la mochila.» |
| **El Cerco**: tu campana | Tres oleadas | «Hoy sí, dijo.» |
| **Por Oren**: nadie contesta | Caza con Ysra y duelo | «Al fin supo qué hacer con esa mano.» |
| Tejas sueltas: Keshna cronometra | La ruta de los fuegos, contra su tiempo | «Humea. Funciona.» |
| A oscuras: Ysra quiere practicar | Quién toca antes; solo antes de la campana | «Casi la toco.» |
| **V [E6]. Lo gritó él**: Cálamo huye | Perseguirlo; corre fatal | «Doce años sin suspirar.» |
| **Bajar sin luz**: la estela lo pedía | Veta y Ulmarro | «Me guiaron los que despedí.» |
| **Sin frasco**: el Eco | Tres parrys | «Falta uno.» |
| Un apodo por cabeza: Cálamo repara | Alcanzar a tres vecinos en lo alto; vuelven a hablarle | «A Yesca la llamaban Chispa.» |
| El farol de Zarza: Gorm lo cuelga | La última ruta que marcó; da su mapa | «Al final había una manzana.» |
| **VI [E7]. La calzada**: todos | Cinco tramos | «Cada uno pagó algo.» |
| **El último encargo** | Ondrasa | «Mañana no lo encargó nadie.» |
| Once a once: Keshna | A primera sangre; su Llamada aprende tu cuarto golpe | «Hoy gané yo.» |
| Permiso: Oren pelea porque quiere | Él pone sitio y reglas; ganas su saludo | «Eligió él.» |
| Pan para dos: Yesca horneó | Bajar a Vhal con pan en la mano: solo moverte y parar | «Sobró una mitad.» |

- **Alcanzado Cálamo:** «Y añadió: si me equivoco, que venga por mí.»
- **Partido el pan,** el Eco: «Yo sabía quién. Esperé a que me lo dijera.»
- **Lo de Zarza avisa** antes de la campana: «Lo que quieras hacer con ella, hazlo hoy.» Lo de Ysra desaparece sin aviso; tras la traición, «Casi la toco» pasa a «Practicaba para algo».

## 10. El final [E7]

**La calzada.** Yesca: «Esto sí me lo encargó alguien. Tú.» Keshna: «Quince. Diez son míos.» Ysra: «No me perdones todavía. Agáchate.» Oren: «Con permiso de nadie.» Gorm: «Puente hecho. No saltes. Bueno, salta.» Cálamo, al soplar: «Doce años. Ya está bien.» Clavo: «Si no vuelvo, fue empate.»

**Ondrasa**

- **Llegada,** con Zarza detenida a la vista: «No la dejé caer.» «Aquí nadie se va.»
- **La carga.** A tu parry justo se le escapa: «Bien.»
- **El Remanso.** Al cortar el arnés: «No mires dentro.»
- **Te empuña,** 100 ticks: «Ahora.» Una línea blanca en el horizonte, silencio, y nada se corta. «No estás terminada.» «Ay, Vhal.»
- **Sin peso:** «¡Esa no te la enseñé!»
- **De rodillas:** tus golpes la atraviesan. La profecía, sección 6.

**La decisión** empieza 40 ticks después, sin aviso.

- **La tarde quieta,** a los 200 ticks quieto. Todos cenan en la Lumbre. Zarza: «Mañana…», y no termina. A los 600 ticks, o al dar un paso, vuelves ante ella. Cuaderno: «Era bonito.»
- **Descansar.** A 3 bloques, clic derecho 40 ticks. Soltar antes deja la cuenta de quietud en cero. Se sienta: «¿Y quién la lleva?» Todos, detrás: «Trae.»

**La lanza.** Ventanas y distancia, en `historia-y-entregas.md`; el hilo, en la Parte 5. **Tick 0,** has soltado el botón: ruido, lluvia, media campanada. **40:** el Cirio lancero arranca su estocada verde y se enciende el hilo. **100:** contacto.

| | Alguien para | Nadie para |
|---|---|---|
| Suena | Un yunque solo (`block.anvil.land`, J, tono 1,3) | Nada |
| Zarza | «Pues no era hoy.» «¿Y ahora qué hago yo mañana?» | «Pues sí era hoy.» «No pongas esa cara.» «Quédate las manzanas.» |
| Luego | Mira su mochila como si pesara | Espera a que la despidas. Si te alejas 16 bloques, Yesca: «Ya voy yo.» |
| Tovrel, si vino | Baja las manos, callado | «A mí también me faltó un instante.» |
| Amanece | Azul tinta | Del color de su mochila |

**Epílogo,** en el orden que quieras salvo lo último:

1. **Ondrasa,** al sol: «¿Qué día es?» Quien pase: «Hoy.» Cada mañana lleva pan al yunque: «Se te enfrió el pan, Vhal.»
2. **Cálamo** lee tu número real de muertes (Minecraft lo guarda, en total y por criatura, J): «Qué desastre maravilloso.» «Quien escribió esto lo quería mucho.» Con cero: «Ni una. Qué cronista tan aburrido.» Luego te mira: «¿Cómo se llama? Qué casualidad. Yo también.»
3. **La placa.** Quince segundos a solas. Llega Clavo: «¿Tan pequeña? Yo soy más alto que esto.»
4. **Zarza** vacía la mochila. Si murió, cuelga de un árbol, con nota: «Llegaste tarde. No pasa nada. Yo también corría.»
5. Cálamo abre un libro en blanco: **«Mañana no lo encargó nadie».** Sin Zarza, ya estaba escrito al pie de su nota.

## 11. Los giros y sus pistas

**Negrita:** camino obligatorio. Las que ya están en el juego, en `historia-y-entregas.md`.

- **1, Hoja anterior.** I, la muñeca del Molde; **II, la de los Mellados del Faro 1;** raspada de `forge_1`.
- **2, Ascua.** **I, su luz al amanecer, «Dile que ya puede salir» y el pan;** «Te han visto. Por mí.»; **II, «Se giran cuando la usa»**.
- **3, Cada mañana es alguien.** **I, la luz de Vhal baja; III, donde nadie muere no amanece**.
- **4, Ysra.** **I, no come;** II, las migas; raspada de `tower_1`; **III, mira a Gorm y pide el sello**.
- **5, «¡Soplen!».** **I, cierra el libro deprisa; II, llama Chispa a Yesca y se corrige;** raspadas.
- **6, Falta un parry.** **I, Vhal arrodillado;** al arma del Molde le falta un trazo; **V, «Falta uno»**.
- **7, Zarza.** **I, «Llegas temprano» y su paso atrás; «Hoy no es» en el puente, el Faro 3 y la campana; IV, «Hoy sí»;** V, su mapa: tú con la hoja en alto y una interrogación.

## 12. Las once estelas [E2]

Textos en `es_es.json`, intactos (leído). Las escribió Cálamo, salvo las dos de Gorm, `foundry_2` y `foundry_3`, sin raspar. Con la estela abierta, **mantener G 20 ticks** saca lo borrado.

- `forge_1`: *Y alguna hoja. Diez, antes de la última.*
- `forge_2`: *Una sí supo. Bajó los ojos.*
- `forge_3`: *Alguien lo gritó primero.*
- `bastion_1`: *Ninguno preguntó qué guardaba.*
- `bastion_2`: *Se lo pedí yo. Pareció aliviado.*
- `hollow`: *No es maldad. Le falta el nombre.*
- `tower_1`: *Subió respirando.*
- `tower_2`: *Esperaba una luz que no se enfría.*
- `foundry_1`: *No fue Vhal. Y ninguno llegó.*

- **Mienten** `forge_1` («no se hacían espadas»), `forge_2` («ninguno supo») y `forge_3` («todos a la vez»). `foundry_1` culpa a Vhal y choca con `forge_3`.
- **Mundos viejos:** la estela envía solo su clave (leído: `StelePayload`); basta añadir `stele.doomforge.<clave>.scraped`.
- Hoy cualquier tecla cierra esa pantalla (leído: `SteleScreen`); G, ya no.
- Cada fragua caída saca al azar una de tres (leído: `FallenForge`); «Papel y carbón» da las otras.

## 13. Textos que debo

- **Los tres faros** [E3]: el Madrugador, el Callado y el Contestón.
- **Caminos cerrados.** Terrados [E2]: «Pide los tres sellos.» Con ellos, sin Vhal: «El fuego solo llega hasta la plaza.» Valle [E4]: «La llama no se está quieta.» Bastión [E5]: «El fuego aún no se parte. Descansa primero.» Veta [E6]: «El fuego no se hunde. Alguien calla.» Último Día [E7]: «El martillo sigue entero.» Acarreo [Después]: «No queda ningún día por subir.» Pacífico: «Hoy no vendría nadie.»
- **Velos lisos** [E1]: «Un velo lo cubre todo. La mano resbala.» Vencida Ysra: «El velo cede.»
- **El Ascua, por lección.** [E1] compás, «Con ritmo»; dash, «A través»; rodar, «Por debajo»; parry, «No huyas»; crítico y Quiebre, «Todo tuyo». [E2] levantar, «Hacia arriba»; paso justo, «Espera. Ya»; rojos, «Mira primero»; golpe callado, «Sin ruido»; Estribo y pared, «Sin suelo». [E3] Calor, «Mezcla todo». [E5] parar por otro, «Por otro».
- **Cada maestro, al dar su don:**
  - Zarza [E1]: «Las manos, arriba. Y no mires abajo.» «Uno, dos, tres. Y nadie se enteró.» Al cuello [E3]: «Del muro no se baja. Se cae encima.»
  - Yesca, Aliento [E1]: «La llama se asusta. La brasa se despierta.» Cadena [E5]: «Seis anclas. La séptima explotó.» Al cubrirla: «¡Eso venía para mí! Qué detalle.» Si fallas: «Estoy bien. Era mi rodilla mala.»
  - Keshna [E3]: «Te barren los pies. Pues sin pies.» Arma: «Falta un golpe. Siempre faltó.»
  - Ysra, Muda [E4]: «Déjales algo que mirar.» Tovrel, arma [E4]: «Acaba pronto. No los hagas esperar.»
  - El Ascua, Rescoldo [E3]: «Otra vez.»
  - Ayer [E6]: «Esto lo aprendí de ti.» Eco, si Ulmarro se corta: «Tráela. Le falta filo.»
- **Despedidas** [E2]. Caballero: «¿Ya puedo soltarla?» Arcanista: «Se me olvidó la última palabra.» Cirio: «¿Ya es mañana?» Mellado [E3]: «¿Serví?» Centinela ante Gorm [E4]: «Maestro, ¿a casa?»
- **Nombres de despedidos,** sin repetir hasta agotarlos: Nerea, Tasio, Bruna, Olmo, Iria, Celso, Dalia, Rufo, Inés, Marcial, Lúa, Eloy, Petra, Gaspar, Noa, Fermín, Aldara, Simón, Greta, Blas, Vera, Ciro, Amparo, Lope.
- **Sombra** [E1]. Usas el Ascua y se giran: «Te han visto. Por mí.» Cirio que se duerme: «La cera no se entera.» Duda: «¿Quién anda?», «Será el viento.», «Otra rata con capa.»
- **Jefes.** Keshna, Espejo [E3]: «Esa es mía. Esa también.» Tovrel, Cabezadas [E4]: «No duermo. Descanso los ojos.» Ysra, al irse [E5]: «Aquí no se deshace. Míralo tú.» Oren [E5], parrys 1 y 2: «No. Sí. No sé.», «Esta mano no es suya.»
- **Vecinos.** Alerta [E1]: «¡Ahí!» Dormido [E2]: «Mmm. Dile que mañana.» De rodillas [E5]: «Estoy bien. Estoy casi bien.»
- **Guardianes que queden** [E2], Cálamo: «Ese no es Oren. Es su promesa, que no se enteró.»
- **Aldea** [Después]. Teja: «Esta piedra miente. Esa otra, no.» Candil: «Once faroles. Anoche, once. Bien.» Hogaza: «Quemado por fuera. Como todos aquí.» Surco: «Riego a quien despides. Salen torcidos.»

## 14. Casos límite

- **Morir:** vuelves sin repetir palabras. En una escena sin pelea nada te hiere.
- **Salir a medias:** la escena se repite. El final vuelve a «De rodillas»; la lanza, al tick 0.
- **Llegar tarde:** Cálamo resume cada escena en tres líneas. **Con amigos,** toma el nombre de quien hizo Descansar.
- **Mundo viejo:** la cola de `historia-y-entregas.md`, con estas escenas. Zarza: «Llegas temprano. Para lo mío, digo.»
- **Soltaste a Keshna:** su nota, «No pienso darte las gracias. Diez antes que tú.», abre «Diez antes».
- **El sello,** en IV: «Gracias. No lo merezco.» o «Entré igual. Ojalá me lo hubieras dado.»
- **Te vas del alba:** Tovrel muere al clarear, sentado. Puedes despedirlo.
- **Historia apagada:** sin escenas ni misiones; los dones llegan al descansar.

**Vigilias** [Después], 20 segundos: II, Keshna esperando en su vaina; IV, Oren jurando ante Cálamo.

## 15. Pruebas

- `saga_lines`: 60 letras, tres líneas, caben a 320×240 en dos idiomas.
- `saga_first30`: espada antes de la fragua, ningún zombi arde de día, la Vigilia ve salir el sol y el reloj recupera su ritmo.
- `saga_guardians`: los seis órdenes; la profecía, una vez en I.
- `saga_light`: sin usar el Ascua no hay salida; con ella en un cofre, aparece.
- `saga_betrayal`: las tres maneras de llegar; cero daño.
- `saga_steles`: once textos idénticos, nueve raspadas, G no cierra.
- `saga_dawn`, `saga_quiet`, `saga_rest`: 799 y 800; 199 y 200, girando la cámara; soltar en 39 y en 40.
- `saga_spear`: tras seis pulsaciones, a 10 ticks sí y a 11 no; con Tovrel, 20 y 21; mantener, no.
- `saga_old_world`: Vhal muerto: cuatro descansos y los Terrados.

**El dueño, con prototipo:** la traición [E5], con alguien que no la conozca. La lanza [E7], ¿se entiende que hay que parar? **Al cerrar la entrega:** Clavo [E1], ¿ríes? Cuarenta segundos con Tovrel [E4], ¿pesan o aburren?

## 16. Ofrezco y necesito

**Ofrezco:** textos `saga.doomforge.<capítulo>.<escena>.<n>`. Mundo: `keshna`, `tovrel`, `betrayed`, `ending`, `calamo_name`. Jugador: `chapter`, `scenes_seen`, `missions`, `oren_seal_given`. Zarza falta desde «Hoy sí» hasta la lanza; Oren, desde la traición hasta su rescate; Ysra, desde la traición hasta la calzada.

- **De la 2:** tres guardias que miren a Gorm 60 ticks; callar con la estela abierta.
- **De la 4:** Clavo pide sus gestos en orden; Oren espera arrodillado 200 ticks; el lancero arranca en 40 y toca en 100.
- **De la 5:** sentarse, dar la mano, comer, dar la espalda; el Cerco espera a tu campana.
- **De la 6:** espada, puente, tejado y velo colocados por la escena; `HorizonFigure` que se gira y levanta la luz; salida del Valle apagada hasta usar el Ascua; cielo fijo 1200 ticks.
