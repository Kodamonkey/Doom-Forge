# Parte 6: el mundo

## En corto

- **Con las manos:** entras a cada lugar como quieras: trepando, de frente o en sombra. Si caes, vuelves arriba enseguida; si mueres, al último fuego del lugar.
- **Verás** tu mundo de siempre, con soldados acampados en ruinas que ya venciste y, más tarde, manchas de luz blanca donde las piedras flotan quietas. Y cinco lugares grandes a los que se entra por el fuego de una fragua: tejados sobre un cañón, una batalla parada en el aire, una fortaleza, una mina hondísima y un último camino.
- **Cambia respecto a hoy:** la puerta de la fragua, que lleva a un solo sitio, llevará a varios. Nada de lo que construiste se toca, y un mundo ya terminado recibe lo nuevo poco a poco.
- **Tú juzgas** si te pierdes, si dan ganas de trepar y si los lugares duran lo justo.
- **Se puede quitar:** los secretos con adorno, los trozos de otros lugares junto al último camino y lo marcado [Después].

---

**Certeza.** «Leído»: en el código de DoomForge. «Sources.jar»: coincide con las fuentes de NeoForge 21.1.268. «Calculado»: en papel o con `cuentas/cuentas-6.py`. Lo demás es diseño, sin jugar. Medidas en bloques; 20 ticks son 1 segundo.

## 1. Una sola dimensión

**`doomforge:held_days`.** Nace en E1, solo con las salas del Yunque Chico; su primer lugar es la plaza del Faro 1 [E2]. Una dimensión nueva aparece también en mundos ya creados, y cambiar su JSON los cambia (`WorldDimensions.bake`, sources.jar): por eso hay una y su JSON no se vuelve a tocar.

| Dato | Valor |
|---|---|
| Altura · hora | 0 a 256 · fija, 18000. Cada lugar pinta su cielo y su luz en el cliente |
| Reparto | 4 × 4 celdas de 768, centradas en 0; un lugar en medio de cada una |
| Generador | `doomforge:drawn`: lee un dibujo puro (`place.core.PlacePlan`); fuera, vacío. Se registra en `Registries.CHUNK_GENERATOR` (sources.jar) |
| Celdas | 0 Terrados · 1 Valle · 2 Bastión · 3 Veta · 4 Último Día · 5 Yunque Chico, 8 salas a 128 · 8 a 11 acarreo |

- **El generador dibuja el lugar intacto.** Al abrirlo se corrige lo que difiera: puentes tendidos, relojes rotos o un dibujo de versión nueva. Va a 1 chunk por tick: los Terrados son 70, unos 4 segundos (calculado).
- **Todo dibujo pasa el `RouteCheck` de la Parte 2.** La ruta baja no pide ningún nodo del árbol: hay quien venció a Vhal sin comprar el doble salto. La alta puede pedirlo todo.
- **Lo suspendido son bloques, nunca entidades.** La búsqueda de paredes solo ve bloques (`WallFinder`, `getBlockCollisions`, leído). Cuando algo cae, 40 ticks de sombra y crujido avisan; luego sus bloques se quitan y los sustituye un efecto. Quien esté encima baja sin daño.

### Reglas de lugar [E2]

La primera rige ya en el Yunque Chico [E1]. Generalizan `HallRules` (leído): nadie rompe ni coloca bloques, tampoco en creativo; sin élitros ni perlas hacia fuera; ningún monstruo nace solo. En pacífico la puerta se niega.

| Pasa | Resultado |
|---|---|
| Caes al vacío, tú o un objeto | Vuelves al último suelo firme donde estuviste 10 ticks. Cuesta 4 de vida y nunca mata |
| Mueres | Vuelves al último **fuego de paso** (`PlayerRespawnPositionEvent`, sources.jar). Tu cama o fragua guardada no cambia |
| Tu lápida | En ese último suelo; si fue en una arena, junto a su puerta |
| Enemigos muertos | Siguen muertos aunque descanses o mueras. Vuelven 10 minutos después de vaciarse el lugar, salvo Cabos, Mellados y jefes |
| Te desconectas | Vuelves donde estabas; sin suelo, al fuego de paso |

**Fuego de paso** (`wayfire`). Cura, llena el frasco y abre el Yunque Chico. No da chispas ni entra en la lista de viaje. Hay uno cada 8 a 12 minutos y a menos de 20 segundos de cada jefe, y desde cada uno se ve el siguiente objetivo.

Cada tercio completado abre un atajo. A las arenas se entra por un velo de un solo sentido.

## 2. Capítulo I: el mundo de hoy

### La primera ruta [E1]

- **La fragua de Zarza** es la fragua caída más cercana. Si no hay ninguna a 400 del inicio, el mod coloca una entre 150 y 300, como `/place structure` (sources.jar), y guarda dónde.
- **Su tejado:** un sitio del dibujo de 3 a 6 de alto. Si falta, la escena pone, solo en aire, un tablado de 3 × 3 y dos cajas.
- **El muro de la espada:** 5 de largo y 1 de alto, a 24–40 del inicio y en línea con la fragua. La espada clavada (`old_sword`) se coge al tocarla: una de hierro **por jugador.** Solo en mundos nuevos.
- **La figura del amanecer** se dibuja solo en el cliente, a 90 al este, o donde acabe tu vista.

### El puente de Clavo [E1]

Uno por mundo, a **60–120 de la fragua:** la de Zarza en una partida nueva; la tuya en un mundo viejo, al terminar el paso 2 de la cola (Yesca). Allí es un duelo ofrecido: el Ascua lo señala una vez, queda en el mapa y Clavo espera sin límite.

- **Forma:** tablero de 3 × 15 a 3 del suelo, rampas de 3 y un farol en cada punta. No necesita río. Caer 3 bloques no hace daño.
- **Dónde cabe:** un hueco de 5 × 21 × 8 con solo aire o plantas (`#minecraft:replaceable`), desnivel de 2 como mucho y debajo tierra, arena, roca natural, nieve o agua. Solo mira terreno cargado.
- **Si no cabe,** busca hasta 240. Si tampoco, solo los dos faroles, en el llano de 5 × 9 más cercano.
- **Nadie más se acerca:** a 24 no nacen monstruos, como junto a una fragua encendida (leído, `Forges`), y durante el duelo los que ya estén no te eligen.
- El puente se queda, de bloques normales. Clavo espera a quien no haya tenido su duelo.

### Bastión ocupado [E1]

Los Cirios acampan en un Bastión **ya vencido,** un día de juego después de caer su Oren. Uno a la vez: el más cercano a tu última fragua. En un mundo viejo con Bastiones vencidos (`ClearedPlaces`, leído), al amanecer siguiente al paso 1 de la cola.

| Dato | Valor |
|---|---|
| Tamaño | El que tiene: patio de radio 16,5, muro de 7 con almenas a 8 y 9, torres de 7 y de 14 a 17 (leído) |
| Guarnición | 3 Cirios, 1 Cirio alto, 1 Cabo |
| Se descarta si | Hay una fragua encendida a 96, una cama a 48 o una aldea a 64. Si así no queda ninguno, vale el más cercano sin fragua ni cama muro adentro |
| Después | Vencido, queda libre para siempre; el siguiente se ocupa a los 3 días |

- **De frente:** arco de 5 de ancho, con un Cirio solo y 8 bloques libres delante: es el **Cara a cara** de la puerta.
- **Alta:** caja de 2, contrafuerte de 5, almena de 8. Subidas de 2, 3 y 3: bastan salto y cornisa (calculado sobre el dibujo leído).
- **Sombra:** brecha, juncos, estatuas. Sin brecha a menos de 2 de alto, ese lado recibe otra escalera de cajas entre juncos.
- **Puestos:** el Cirio alto, en la torre alta; el Cabo y su campana, en el centro; un Cirio ronda el muro y otro, el patio. Se calculan rehaciendo el dibujo desde la semilla guardada en la ruina (leído, `RuinPiece`). Si alguien construyó allí, pasan al hueco más cercano a 6, o quedan vacíos.
- Traen 14 bloques propios, solo en aire, y se van con ellos. Las trampas de la puerta y de las dos torres (leído) se dan por gastadas.

### El velo de Ysra [E2]

La Torre es redonda (leído) y correr pide pared recta: el velo es un paño recto de 9 × 4 que sale de la corona hacia el lado más despejado y acaba en una repisa de 3 × 3: 12 en total, una sola carrera. Red 4 más abajo, con vuelta a la torre. Solo en aire; se quita al cruzarlo.

### La plaza del Faro 1, antes de Vhal [E2]

Con tres sellos, la puerta de los Terrados se abre **solo hasta aquí.** Es práctica: Vhal no la exige y se repite cuando quieras.

```
 ENTRADA ●─ pared 1, 9 ─ Cirio en un poste ─ pared 2, 9 ─ PLAZA 20 × 20
  y 28      (carrera)         (Estribo)         (carrera)    3 Cirios y un Cabo (Quiebre)
            ·········· red de toldos, y 24 ··········        FARO, apagado
```

La red devuelve a la entrada en 10 segundos. El resto queda tras bruma cerrada hasta después de Vhal; entonces esperan en la plaza dos Mellados [E3].

## 3. Remansos en tu mundo [E4]

**Aparecen al caer Keshna.** Cálculo puro (`stillness.core.PoolField`) con una semilla derivada, como la Bruma (`MurkField.seedOf`, leído). La forma va fija en código: la configuración nunca los mueve. Celdas de 640, con 4 candidatos en orden. Un candidato se **confirma** cuando alguien llega a 160; se prueba el siguiente si hay una fragua encendida a 160, una cama a 96, una aldea o ruina del mod a 64 o el inicio del mundo a 400; si alguien pasó 10 minutos en sus 5 × 5 chunks (`getInhabitedTime`, sources.jar); o si más del 40 % es agua o desnivel mayor de 12.

**Si después te mudas allí** (cama o fragua a 96), se cierra solo y la celda prueba otro. **Calculado** en 2000 mundos: el primero, a unos 480 del inicio; el quinto, a 850; cinco seguidos, unos 2.500 bloques.

### Cómo es

- **Radio 24, alto 32.** No cambia ni un bloque del mundo. En pacífico no se abre.
- **Se ve** desde 128: columna blanca pálida, hojas y gotas quietas. El sonido baja a un tercio.
- **Su regla.** Moverse gasta estamina aunque estés solo, y solo vuelve si actuaste hace menos de 40 ticks. Cuentan golpe, hechizo, parry acertado y todo movimiento menos caminar; un salto basta. La guardia alta no cuenta.
- **Piedras quietas** (`still_stone`): la única excepción a los bloques, porque es tu terreno. Son entidades sin guardar que se pisan, como el shulker (`canBeCollidedWith`, sources.jar). **Se usan solo saltando:** cada una a 1 de alto y 3 de largo como mucho de la anterior. Con doble salto te ahorras una de cada dos.

| Tipo | Reparto | Prueba | Minutos |
|---|---|---|---|
| **Escalera** | 40 % | 9 a 14 piedras en espiral hasta el Nudo | 2 |
| **Guardia** | 35 % | 3 Cirios y un Cabo; el Nudo, en el centro | 3 |
| **Duelo** | 25 % | Tres Cirios, de uno en uno, cada uno con su Cara a cara. [Después], el último es el Caballero de ronda | 2 |

### El Nudo

Una maraña de luz con tres hilos. Cada hilo se corta con un golpe de **otra fila** de la lista «Qué golpe sale» de `nucleo.md`: cadena, dash, aire. Repetir no corta. Sin límite de tiempo.

**Ocho Nudos enseñan una jugada.** Al cortarlo la aprende todo jugador a 48, y la usa para salir. Si te falta lo que la jugada pide, va prestado hasta que sales.

| Nodo (regla, Parte 3) | Dónde | Se sale así |
|---|---|---|
| **Repique** | Remanso | Un Cirio alto dispara: desvías en el aire y llegas |
| **Caída doble** | Remanso | Dos Cirios juntos, justo debajo |
| **Reguero largo** | Remanso | Cinco Cirios de espaldas |
| **Filo que devuelve** | Remanso | Tres flechas que hay que devolver a su dueño |
| **Quiebre encendido** | Remanso | Un Cabo de postura rota, rodeado de cuatro |
| **Vuelo rasante** | Terrados, la terraza | Un planeo largo, en picada y remonte |
| **Retroceso** | Valle, el cráter | Un pozo de 7 de hondo |
| **Paso hueco** | Veta, la galería muda [E6] | Cruzar sobre algo que oye |

- **Reparto de los cinco:** en ese orden según se confirman Remansos, y vuelta a empezar. Quien llega tarde los encuentra en los siguientes.
- **Un Nudo que no te enseña nada nuevo** da un adorno para la Lumbre (Parte 5).
- Cortado, ese Remanso se cierra para siempre.
- **Con los Remansos apagados,** sus cinco Nudos cuelgan en el Yunque Chico, uno por descanso.

## 4. Los cinco lugares

| Lugar | Tamaño | Fuegos | Secretos | Minutos |
|---|---|---|---|---|
| **II. Terrados** [E3] | 160 × 112 × 88 | 4 | Terraza; palomar | 60–70 |
| **III. Valle** [E4] | 192 × 144 × 72 | 4 | Cráter; carro volcado | 50–60 |
| **IV. Bastión como fue** [E5] | 112 × 112 × 56 | 2 | Desagüe | 60, con el Cerco |
| **V. Veta** [E6] | 80 × 80 × 240 | 4 | Galería muda; polea alta | 50 |
| **VI. Último Día** [E7] | 224 × 64 × 64 | 3 | – | 45 |

El primer secreto de II, III y V guarda su Nudo; los demás, un adorno. Medidas de cada arena, en la Parte 4.

### II. Los Terrados

Casas a los dos lados de un cañón de 28 de ancho, de noche.

```
N  FARO 1══tejados══pared larga══FARO 3 ●══AZOTEA de Keshna
   (plaza)          (6 huecos)
 ≈≈≈≈≈≈≈≈≈≈puente 1≈≈≈≈≈≈puente 2≈≈≈≈≈≈puente 3≈≈≈≈≈≈
S  ENTRADA ●══calles══mercado ●══FARO 2 ●══talleres
   y 20               y 28       y 12
```

- **Niveles:** calles 20, tejados 28 a 36, azotea 52, Faro 3 en 58.
- **Faro 1, de frente. Faro 2, en sombra:** cisterna a oscuras. **Faro 3, por arriba:** se abre con los otros dos.
- **Encender:** soplar a 4 bloques. Cada faro tiende su puente y aclara un tercio del cielo.
- **Pared larga:** siete paños de 6 en caras enfrentadas, con huecos de 4 y una repisa cada tres. Carrera, salto al cuello y Gancheros. Red 6 más abajo.
- **Rutas:** tejados, calles o bajo los aleros.
- **Toldos:** al del Faro 3 cae Clavo. Otro, 6 bajo el lado abierto de la azotea; ese borde cae al final y allí agarras a Keshna.

### III. El Valle Detenido

Una batalla parada a mediodía. Tierra, carros y muros rotos cuelgan como suelo firme. Todo el lugar es Remanso.

```
            LOMA DE TOVREL ☉  casa de la hija
           /        | puente de tierra       \
  RELOJ 2 ☉ nube de tierra  ● centro ●  ☉ RELOJ 3 campamento
           \        |                        /
        trincheras ☉ RELOJ 1 ● ══ ● ENTRADA
```

- **Reloj 1, de frente:** trincheras con techos bajos para deslizarte; Gorm se infiltra delante.
- **Reloj 2, por arriba:** 40 de subida; la ruta baja, en escalones de 3. Detrás, un fuego de paso.
- **Camino al 3:** tres Cirios y dos apoyos altos, para la caza del sello prestado.
- **Reloj 3, en sombra:** un ejército de estatuas de 40 × 24, con Quietos entre ellas; aquí abrazan a Clavo. Encima cuelga la nube de flechas que cae al romperlo.
- **Romper un reloj** pide tres golpes distintos, como el Nudo. Lo suspendido de su tercio cae; los escombros se trepan.
- **Loma:** la arena, en la Parte 4. La casa, a 12 del borde y siempre a la vista.
- **El alba** es pintura: de blanco a naranja en 800 ticks; el reloj del mundo no cambia. Después la salida sigue apagada hasta que usas el Ascua y la figura del horizonte, a 90, se gira.

### IV. El Bastión como fue

El que conoces, entero y con un recinto exterior. El Cerco ocupa su mitad sur; lo demás está cerrado hasta «Hoy sí».

```
        N      galería de Ysra 30 × 30
   cocinas  ┌── puerta norte ──┐   huerto
     muro ══╡  PATIO BLANCO    ╞══ muro divisorio
   puerta   │  r 16,5: Oren    │
  interior  └──── muro 7 ──────┘
  portillo O  ◎      ● capilla     ◎  portillo E
                     ◎ fuego sur
        S      PUERTA SUR, muralla de 10 a r 52
```

**El patio de asedio.** Las reglas de las oleadas, en la Parte 5.

| Pieza | Sitio (calculado) |
|---|---|
| **Tres fuegos** (◎) | A 32 del centro: uno al sur y uno a 60° a cada lado; 32 entre vecinos. Zócalo de 3 × 3 y 1,5 de alto: ahí no pisas el suelo |
| **Ménsulas para tus seis anclas** | Nueve, a 8 de alto: cuatro entre fuegos, cada 11, y cinco sobre el muro interior, a 10 del fuego de enfrente. Con dos por tramo ya cruzas |
| **Tres llegadas** | Puerta sur y dos portillos, al oeste y al este; de 20 a 29 hasta el fuego más cercano |
| **Los tuyos** | En la capilla, tras el fuego sur; Zarza, en su tejado. Delante, la campana y el fuego de paso |
| **Puerta sur** | 5 × 6, con hueco de 3 × 4. Es la que no cierra |

- Quien no tenga camino en 100 ticks sale por otra llegada. Al cargar el mundo se borran los que quedaran y la oleada vuelve a empezar.
- **Con la traición,** solo el patio interior se vuelve Remanso. Fuera sigue la noche, y hay sombra para cazar.
- **«Hoy sí»** abre la puerta interior. A la galería se llega de frente, con la contraseña de Clavo; en sombra, por cocinas y desagüe; o por muralla y tejados. Tras ella, el segundo fuego de paso y la puerta norte del patio.

### V. La Veta

La cima es la sala de Vhal, dibujada otra vez con su plano (`HallPlan`, leído) sin tocar la de siempre. Debajo sigue un pozo de 40 de diámetro.

```
 y 205  CIMA ● yunque; aquí espera el Eco
   150  galería de las Despedidas
   110  ● vías colgantes: Clavo, perdido
    85  lago de días
    64  SALA de Ulmarro ●  <──┐ huida: 4 rectas de 25 con
    40  FONDO ●: la verdad  ──┘ giros de 90°, hacia arriba
```

- **Tu única guía es la luz.** Siempre hay una lámpara cálida visible a 16 o menos, y todas bajan. Basta la Despedida obligatoria para ver el camino; cada otra enciende un farol más, hasta 60.
- **Rutas:** vías y poleas por el centro, rampa en espiral o galerías cerradas.
- **Vencido Ulmarro,** una columna de luz te sube a la cima; si su sala se recorta, sale del fondo.

### VI. El Último Día

El instante detenido del Cerco: una calzada, con trozos de los otros lugares a los lados.

```
 ●──1 Keshna──2 Ysra──●──3 Oren──4 Gorm──5 Cálamo──●──PATIO de 40──PUERTA
    tejados   sombra     frente  puente  sin fuego                  Zarza
```

- **Cinco tramos de 32, de 2 a 4 minutos.** El primero, ancho y sin huecos, para barrer. El quinto está a oscuras hasta que Cálamo enciende el último fuego de paso.
- **Puerta** igual a la puerta sur del Cerco. Quien va a Descansar queda a 3 bloques de Zarza, sin nada en medio.
- **Amanecer final:** el cielo del mundo toma el color de la escena durante 1200 ticks, solo pintado. El epílogo se juega en tu Lumbre.

## 5. Entrar y salir [E2]

La pestaña **Descender** pasa a llamarse **Caminos** y lista los abiertos. Hoy admite una sola puerta (`Progress.setGate`, leído): se vuelve lista.

| Camino | Se abre | Se ve al cruzar |
|---|---|---|
| Fragua Honda | Tres sellos | Igual que hoy |
| Terrados | Tres sellos, la plaza; entero, con «Tres sillas» [E3] | Las chispas suben |
| Valle | Vencida Keshna | La llama se queda quieta |
| Bastión | En el descanso tras volver del Valle | La llama se parte en tres |
| Veta | Oren libre y Cálamo confesó | El fuego se hunde |
| Último Día | El Eco parte su martillo | El fuego se inclina hacia ti |

- **Salir:** la luz de la entrada, apagada dentro de una arena. Te deja en tu fragua de partida; si la destruyeron, en tu punto de aparición.
- Puedes volver a un lugar terminado, sin escenas.

## 6. Mapa y Ascua guía

| Momento | Ascua | Mapa |
|---|---|---|
| **I** [E1] | Como hoy; además, el puente y el Bastión ocupado | Puente y campamento |
| **II a IV, fuera** [E3] | Tu fragua con camino abierto. Agachado, el Remanso más cercano que te enseñe algo [E4] | Remansos vistos: rombo blanco; cortados, gris |
| **Dentro de un lugar** [E2] | El siguiente objetivo | Fuegos de paso y objetivo |
| **V, ya dejada, y VI** [E6] | No existe. Ningún descanso la devuelve; una guardada en un cofre está fría | V: solo lo que ya viste. VI: nada |
| **Ascua nueva** [E7] | Agachado, marca donde miras, hasta 128; cinco marcas. De pie, señala la más cercana | Tus marcas, en verde |

- `Keepsakes` devuelve hoy el Ascua al descansar, al revivir y al entrar sin fraguas (leído). Los tres preguntan antes por el estado `ember` de tu ficha.
- `Road.next` manda hoy a los Corazones tras Vhal (leído). La saga pasa delante.

## 7. Lo que se guarda [E1]

No se toca ningún dato actual, y **`Seal` sigue con tres valores:** la puerta de Vhal los cuenta (leído). **Una sola ficha por jugador: `doomforge:saga`.** Se conserva al morir. Cada sección se lee por separado y tiene valor por defecto: una ausente o dañada no borra las demás.

| Sección | Contiene |
|---|---|
| `story` | `chapter`, `scenes_seen`, `missions`, `oren_seal_given`, cola pendiente |
| `gifts` | Dones, nodos, grado del arma y lo elegido al descansar: X y C, a quién llamas, tu crítico |
| `lessons` | Hechas, ofrecidas y saltadas |
| `folk` · `deaths` | Lo de la Parte 5, igual que el dato del mundo `doomforge_refuge` |
| `travel` | `ember`, fuego de paso, fragua de partida, Remansos vistos, marcas, `harness_cut` |

| Dato del mundo | Contiene |
|---|---|
| `doomforge_saga` | Versión, capítulo (1 a 7), escenas, `keshna`, `tovrel`, `betrayed`, `ending`, `calamo_name`; sitio de la fragua, del muro y del puente |
| `doomforge_held_places` | Por lugar: versión del dibujo, faros, relojes, atajos, jefes, Nudos, oleada |
| `doomforge_camps` | Bastión ocupado, puestos vivos, próxima fecha |
| `doomforge_stillness` | Por celda: candidato, altura, tipo, nodo, estado |

El capítulo del **mundo** abre lugares; el del **jugador** dice qué ha visto y qué le falta recibir. Lo irrepetible fuerza un guardado.

### Al abrir un mundo viejo

Cada paso se anota al terminar; repetirlo no cambia nada.

1. Datos del mundo: capítulo 2 si la Bruma ya es dorada; si no, 1.
2. Entra un jugador y cobra lo que la primera versión le debía (`LastBlade.pay`, leído).
3. Se crea su ficha, deducida de lo guardado. Si tiene victorias y la Bruma no es dorada, se dora y el mundo pasa al 2.
4. La cola se llena según «Mundos viejos y amigos» de `historia-y-entregas.md`. Un paso espera a que hagas o saltes la lección anterior. Dentro de la Fragua Honda, empieza al salir.
5. Vacía la cola, y con Vhal muerto, se abren los Terrados [E3].

| Caso | Qué pasa |
|---|---|
| `saga.enabled = false` | Puertas cerradas, sin Remansos ni campamentos. Los datos quedan |
| Se vuelve a una versión anterior | La ficha se pierde al guardar. Quien estuviera dentro aparece en el mundo normal con las mismas coordenadas (`PlayerList`, sources.jar). |

**Claves nuevas:** `saga.enabled`, `saga.stillness`, `saga.camps`, `saga.fallHarm` (4), `saga.returnMinutes` (10).

**Aviso técnico:** fuera del mundo normal, `LevelEvent.Load` entrega un nivel nulo (sources.jar): nada se engancha ahí.

## 8. Varios jugadores

Hay **una copia de cada lugar por mundo,** compartida. Las elecciones, en `historia-y-entregas.md`; entrar a un jefe en marcha, en la Parte 4.

| Situación | Regla |
|---|---|
| Empieza una escena | La dispara quien llega. Quien esté a 48 la ve desde su sitio; nadie es teletransportado, y no se espera a quien esté lejos |
| Misión, escena o premio | Para todo jugador a 48. En una arena, los vivos, como hoy (leído), y quien cayó en ese intento y sigue en el lugar |
| Se va quien disparó la escena | Sigue con otro; sin nadie en 20 ticks, vuelve a su inicio |
| Amigo nuevo en mundo avanzado | Entra a todo lugar abierto; los dones anteriores van a su cola |

## 9. El acarreo [Después]

- **Despides** un día en la Bruma dorada: se abre para siempre un claro de 48 y el día baja a la Veta. Guardas 5; el mundo abre 128 claros.
- **Lo subes** por 5 salas de 10 posibles, en 8 a 12 minutos. Llevas 5 luces: pierdes una si te hieren o pasas 60 ticks sin actuar; un parry justo devuelve una.
- **Amanece** y paga anclas, asideros y piezas de construcción.
- **Cada día cambia algo:** sin sombra a mediodía, rayos avisados 30 ticks antes, o noche con un Heraldo. **Cuesta 1 a 10:** más parejas y huecos más largos, nunca más vida. Morir no pierde el día.
- El claro se guarda como el de un farol, no como el de un Corazón (`Murk.healedNear`, leído).

## Con las otras partes

Para todas: `Places.enter(player, PlaceId)`; `SagaWorld.chapter()`, `.seen(escena)`, `.choice(nombre)`; `StillPool.at(pos)`.

| Parte | Ofrezco | Necesito |
|---|---|---|
| 1 | `SceneSpot` por lugar; `HorizonFigure`; `DawnRush`; `DawnTint(color, 1200)` | Textos de Caminos |
| 2 | `PlacePlan.centre()`, `.bounds()`, puestos y ménsulas | `RouteCheck`, `ShadowRoute`, etiquetas |
| 3 | Celda 5; cada Nudo con su salida | Los ocho nodos con estos nombres; `Acts.on` con la fila del golpe |
| 4 | Salas a medida, con `Arena` (centro, radio, entrada) | Cirios que esperan turno en el Duelo |
| 5 | Patio de asedio | Aviso del tick en que el Cerco se congela |

## Pruebas

| Entrega | El robot comprueba |
|---|---|
| E1 | Mundo de muestra con Vhal muerto, fuera de `build/`: migrar dos veces, igual; `held_days` aparece, también en `runServer`. Ficha con cada sección ausente o dañada. 1000 Bastiones con sus tres entradas. 200 puentes con una casa en medio: ni un bloque ajeno cambiado |
| E2 a E7 | Cada lugar por la ruta baja; caer en cada hueco; morir en cada fuego; desconectarse en cada arena; una lámina por zona |
| E4 | 2000 mundos sin un Remanso dentro de los límites; una cama lo cierra; tres golpes iguales no cortan; cada salida se hace con su jugada |
| E5 | Las llegadas alcanzan los fuegos; cruzar con las anclas; cerrar y abrir a media oleada |
| `runPlaytestPair` | Uno lejos, uno que cae, uno que se va; piedras quietas con retraso y sin expulsión por flotar |

**El dueño juega antes:** I, la plaza lisa; II, un trozo de los Terrados de 48 × 48 con tres rutas y un Mellado; III, un Remanso con su Nudo; IV, el patio con anclas; V, una galería sin marcas.
