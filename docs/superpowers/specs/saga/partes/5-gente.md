# Parte 5. Gente: bandos, Llamada, vecinos y Cerco

## En corto

- **Con las manos:** peleas mezclando pasos, espada y magia; al juntar tres marcas blancas mantienes R y un amigo entra en tu combo, abre un hueco y se va. Más adelante, tu parry (desviar un golpe justo a tiempo) protege también a quien tienes detrás.
- **Verás** a tu gente trabajar, dormir y tratarte distinto según lo que hiciste. En una noche de asedio pelean a tu lado y tumban enemigos pequeños de un golpe.
- **Cambia respecto a hoy:** tus golpes y hechizos ya no hieren sin querer a mascotas ni aldeanos, y hablas con tu gente con un toque de clic derecho.
- **Tú juzgas** si llamar a un amigo se siente como un golpe más, si los vecinos hacen compañía o ruido, y si una traición a mitad del asedio asombra o parece un fallo.
- **Se puede quitar:** las casas, la guía de recetas y la llamada de dos amigos a la vez. La historia nunca te pide construir.

---

**Certeza.** "Hoy" y (L) es **leído** en el código. (J) **coincide con el sources.jar**. Lo demás es diseño sin compilar ni jugar. **Entregas** [E1] a [E7] y [Después], según `historia-y-entregas.md`. 20 ticks son un segundo. *T0*: tick en que el servidor acepta la Llamada. *×1*: daño de tu arma. *Abierto, postura, común, duro, jefe*: como en `nucleo.md`; el rango de cada enemigo lo da la Parte 4.

## 1. Bandos: una sola regla [E3]

Hoy "amigo" se decide en varios sitios con reglas distintas: un tajo que barre perdona a los aldeanos y a tu mascota, pero no a la de tu amigo; la Descarga no perdona a nadie (L).

**Fila: quien pega. Columna: quien recibe.**

| | Jugador | Aliado o compañero | Vecino | Mascota, aldeano, animal | Enemigo |
|---|---|---|---|---|---|
| **Jugador** | Si le apunta y hay PvP | Atraviesa | Atraviesa | Si le apunta | Hiere |
| **Aliado o compañero** | Atraviesa | Atraviesa | Atraviesa | Atraviesa | **Común: lo mata.** Duro o jefe: hiere, con tope |
| **Enemigo** | Hiere | Al llamado, atraviesa. Al compañero en persona, le gasta aguante (sección 7) | En el Cerco o en una escena, lo arrodilla; si no, atraviesa | Como Minecraft | Atraviesa, salvo si es su objetivo (hoy) |
| **Fuego, caída, explosión** | Como hoy | Nada | Nada | Como hoy | Como hoy |

- **Aliado:** quien viene con la Llamada. **Compañero:** el mismo personaje, presente en una misión. **Vecino:** cualquiera de los tuyos fuera de pelea.
- **Enemigo:** todo `Enemy` y cualquier ser que tenga por objetivo a ti o a un amigo.
- **Atravesar:** ni hiere, ni empuja, ni frena la hoja, ni cuenta como contacto.
- **Apuntar:** estaba en tu mira al salir el golpe o al soltar el hechizo.
- **Entre jugadores,** en la Lumbre (48 bloques) y en la dimensión de la saga nada hiere.
- **Un proyectil** es de quien lo tiró; si lo devuelves, tuyo.

**Dónde vive.** `core/Sides.mayHarm(quién, a quién, apuntado, lugar)`, con pruebas. Lo consultan los golpes, la picada y los hechizos del jugador, y los golpes, ondas y marcas del enemigo (`StrikeExecutor`, `ServerPlunge`, `ArcaneBolt`, `PiercingShot`, `FarnessField`, `SpellEffects`, `Strikes`, `GroundWave`, `FloorMark`). Red de seguridad: `EntityInvulnerabilityCheckEvent` (J).

**[E1], antes de la regla entera:** a Zarza y Yesca los golpes las atraviesan. Bastan `isAttackable`, `canBeHitByProjectile` e `isPushable` en falso (J; el tajo ya mira el primero, L) y excluirlas de Repulsión y Lejanía, que hoy empujan y frenan a cualquiera que no sea amigo (L).

## 2. La Llamada [E3]

La enseña Oren al encender el Faro 1. Se paga con los tres marcos blancos del Calor (Parte 3).

| | Valor |
|---|---|
| Tecla | Mantener **R** 8 ticks. No corta combo, guardia, pies ni golpe guardado; solo mueve el brazo libre |
| Objetivo | El de tu mira (30°, 12 bloques); si no hay, el último con quien cruzaste golpe en 60 ticks |
| Si falta algo | No gasta: las marcas tiemblan y suena `LODESTONE_COMPASS_LOCK` |
| Presencia | 120 ticks como máximo |
| **Comunes** | **Los mata: hasta tres por Llamada,** a la manera de cada uno. Cuentan como muertes tuyas |
| **Duros y jefes** | Hasta el **15 % de la vida máxima** de cada uno por pelea, sumando a todos tus aliados y compañeros. Nunca los mata: deja 1 |
| Cuerpo | Sin choque ni gravedad; los enemigos no lo ven. Sale junto al objetivo, al lado opuesto a ti |
| Tras su golpe | Acompaña **una vez** tu siguiente crítico, Quiebre o parry (×0,2 y 15 de postura), saluda y se va |

La cuenta del 15 % se reinicia si el enemigo recupera toda la vida o pasa 600 ticks sin daño.

| | Oren: clava | Ysra: corta | Gorm: te lanza | Keshna: repite |
|---|---|---|---|---|
| **Contacto** | T0+10 | T0+8 | T0+10 | Desde T0+10 |
| **Alcance** | El objetivo | Línea de 12 × 0,9 | Tú; onda de 4 | El objetivo |
| **Mata comunes** | El objetivo y los dos más cercanos a 8 bloques, uno cada 20 ticks | Los tres primeros de la línea, de un tajo | Los tres más cercanos de la onda. A los demás, de hasta 40 de vida, los sube 2,5 bloques | Uno por tajo |
| **Duro o jefe: daño · postura** | ×0,6 · 35 | ×0,4 · 15 | ×0,3 · 20 | ×0,25 por golpe · mitad de la tuya |
| **Efecto** | Lo deja clavado y **abierto** | Borra proyectiles a 6 bloques y corta el aviso en curso, salvo el rojo. Quien preparaba un hechizo queda abierto | Subes 7 bloques en 13 ticks (impulso de 1,10, calculado) y hasta 5 hacia la mira. Recuperas doble salto y dash; ese vuelo no daña al caer | Tus contactos de los últimos 60 ticks, cuatro como mucho, separados 4 ticks o más |
| **Si no aplica** | – | El próximo ataque sale 20 ticks tarde | En el aire o con menos de 5 de techo: solo la onda | Dos tajos |
| **Se ve** | Espada al suelo, grietas naranjas | Velo que se parte | Manos bajo tus pies, polvo | Giro de muñeca |
| **Suena** | `TRIDENT_HIT_GROUND` | `ILLUSIONER_MIRROR_MOVE` | `MACE_SMASH_GROUND_HEAVY` | `PLAYER_ATTACK_SWEEP` |

| Ticks abierto | Duro | Guardián nuevo | Gran jefe |
|---|---|---|---|
| Oren | 30 | 20 | 12 |
| Ysra, a quien preparaba un hechizo | 30 | 14 | 10 |

- El crítico directo hace contacto en 6: cabe siempre. Uno por apertura, y quita la postura del que sale de un parry (15; hacha, 20).
- **Dentro del combo, espada:** Clic 0 [3] · R de 0 a 8 · Clic 7 [10] · Oren [18] · Clic 19 [25, crítico directo].
- **Con Gorm:** R 0 · vuelo desde 18 · clic abajo, picada; al frente, cadena de aire y azote sobre los que subieron contigo.
- **Keshna** [E7]: tras «Once a once» remata con tu cuarto golpe.
- **Doble** [E7]: Oren en T0+10 e Ysra en T0+22, que alarga 15 ticks lo abierto.

**Al construirla:**

1. Un Caballero, hoy, decide si se cubre o esquiva ante todo golpe que no venga de un jugador, y mientras espera de piedra no le hace daño nadie más (`Rival.hurt`, `isInvulnerableTo`, L). El golpe del aliado necesita entrada propia en `Rival`, sin esa decisión; al que espera no se le llama.
2. Su daño lleva la etiqueta `no_anger`: sin ella, Minecraft haría que el herido persiguiera al aliado (J).
3. Antes de matar a un común se llama a `setLastHurtByPlayer`: así suelta su botín y su experiencia para ti (J).

**Lectura.** El aliado lleva un anillo de brasas en los pies y borde ámbar, nunca una luz sobre la cabeza: ese sitio es de los avisos enemigos. El blanco se reserva a Ondrasa y al Remanso. Llega en 4 ticks de brasas con `RESPAWN_ANCHOR_CHARGE`; se va en ceniza.

### A quién llamas y cuándo

Se elige al descansar (sección 6).

| Quién | Disponible |
|---|---|
| Oren, Ysra, Gorm | Desde el Faro 1 [E3] |
| Keshna | Al vencerla, si la subiste; si la soltaste, tras el Cerco [E3, E5] |
| Tú | Tras rescatar a Oren [E5]. La misma R enciende Al blanco (Parte 3) |

- **«Un sello prestado»** [E4]: mientras dura, tu Llamada es Ysra, elijas a quien elijas. Además va contigo en persona. **Reguero a dúo:** 12 ticks después de tu golpe callado, ella mata igual de callada a otro común a 8 bloques o menos de tu siguiente blanco. Su baja no gasta tu cuenta.
- **No se llama** en los duelos de Oren, Ysra, Gorm y Vhal ni en sus Ecos («Este es tuyo»): Vhal rechaza hoy todo daño que no venga de un jugador (L).
- **Entre la traición y el rescate de Oren** [E5], tampoco: icono tachado. Al rescatarlo vuelven todos menos Ysra, que espera al VI.

| Caso | Qué pasa |
|---|---|
| Varios llaman | Dos aliados por objetivo como mucho. Si Oren ya está a 64 bloques: «Oren ya está aquí», sin gasto |
| Un hueco abierto, con amigos | Lo aprovecha cualquiera, una vez |
| Mueres, sales o cambias de dimensión | Se deshace; nunca se guarda (`noSave`, J). Si aún no golpeó, recuperas los marcos |
| El objetivo muere antes | Pasa al más cercano a 8 bloques; si no hay, devuelve los marcos |

## 3. La traición [E5]

Ysra llega con **lo primero que pase:** tu primera Llamada del Cerco, elijas a quien elijas; la caída del segundo fuego; o el inicio de la tercera oleada. Una vez por mundo, junto a quien llamó o, sin Llamada, junto al jugador más cercano a Oren.

| Tick | Qué pasa |
|---|---|
| T0 | Con Llamada, todo normal: brasas ámbar. Sin ella, empieza en +4 |
| +4 | Las brasas se vuelven **blancas**; 10 ticks de silencio; los enemigos se detienen |
| +6 | Su aguja corta lo tuyo sin herirte: hechizo apagado, con su esencia devuelta, o golpe desviado 8 ticks. **Dash, salto y cámara siguen libres; nada hiere a ningún jugador hasta +80** |
| +10 | Su nombre en pantalla, como un jefe |
| +16 | Se agrietan uno a uno los marcos que pagaste o llevabas (`AMETHYST_BLOCK_CHIME`) |
| +24 | Toma a Oren y habla (Parte 1) |
| +80 | Se van al patio interior. El Cerco sigue; la tercera oleada entra ahora si fue ella quien la trajo |

## 4. Parar por otro [E5]

**Tu parry de siempre cubre también a quien tienes detrás.**

| | Valor |
|---|---|
| A quién | Jugador, compañero o vecino, a 4 bloques o menos |
| Dónde estás | A 60° o menos de la línea entre esa persona y el atacante, y no más lejos de él que ella más 1 bloque |
| Mirada | El atacante, en tu cono de guardia |
| Ventana y premio | Los de tu parry, normal o justo (`nucleo.md`). Si cubres a un amigo, él recupera 3 de estamina |
| Guardia sostenida | Lo tapas a tu costo normal. Si se rompe, el golpe te da a ti |
| No cubre | Rojos, flechas, ondas, explosiones |
| Orden | Primero las defensas de la víctima; después, la tuya |

Al levantar la guardia, **un hilo de brasas** une tu hoja con quien cubres. Sin hilo no hay cobertura: así se aprende la distancia. Si un golpe os alcanza a los dos, basta una pulsación.

**Se aprende en el Cerco, con Yesca.** En la segunda oleada un Cirio de aviso lento (20 ticks) va por ella, con el hilo encendido antes de que levantes la guardia. Si fallas, se arrodilla y se queja. En la tercera se repite con Cálamo, junto a la campana, y el hilo ya espera a tu guardia.

**La lanza final** [E7] usa el mismo hilo; sus distancias y ventanas, en «El final» de `historia-y-entregas.md`.

## 5. La gente

| Quién · placa | Lo que se ve | Ofrece | Desde |
|---|---|---|---|
| **Yesca** · Forja | Martilla cada 40 ticks; a veces humea y se aparta | Templar; recetas [E3] | E1 |
| **Zarza** · Ruta | Al alba se echa la mochila, da tres pasos, mira lejos y vuelve | Su misión | E1 |
| **Cálamo** · Archivo | Escribe; tras tu muerte, tacha | El cuaderno | E2 |
| **Oren** · Patio | Entrena; ante un banco, espera permiso | Su misión | E2 |
| **Ysra** · Atalaya | Quieta en la sombra más alta | Su misión | E2 |
| **Gorm** · Obras | Carga piedra; se cree escondido tras un farol | Su misión | E2 |
| **Keshna** · Marcador | Lleva la cuenta en una pared | Su misión | E3 |

- **Sin placa:** Tovrel junto a un árbol, sin hablarte [E4]; el Eco de Vhal, en el yunque de la Fragua Honda [E6]; Ondrasa, al sol, y Clavo [E7].
- Quién falta en cada capítulo lo manda la Parte 1. Su casa queda como la dejó, con el farol encendido.

### Estados [E1; Descansa y Duerme, E2; De rodillas, E5]

| Estado | Cuándo | Qué hace |
|---|---|---|
| **Trabaja** | De día | De 2 a 4 gestos en su puesto |
| **Descansa** | Atardecer | Se sienta junto a la fragua |
| **Duerme** | Ticks 13000 a 23000 | En su cama; contesta medio dormido y ningún servicio se cierra |
| **Comenta** | Pasas a 5 bloques; uno cada 5 minutos entre todos | Una frase flotante, sin detenerte |
| **Alerta** | Enemigo a 16 con línea libre | Señala hacia él. Nadie lo ataca |
| **De rodillas** | Un golpe en el Cerco | Se levanta al acabar la oleada o si le das la mano: un toque de clic derecho, sin enemigos a 8 bloques |
| **En escena** | Lo pide la Parte 1 | Sentarse, dar la mano, comer, mirar lejos, dar la espalda |

**Zarza y tu guardia:** si la levantas a 4 bloques mirando hacia ella, da dos pasos atrás. Una vez cada 200 ticks, desde el primer día. Lo permite el orden del clic derecho de `nucleo.md`.

### Nunca estorban [E1]

1. Se atraviesan: `isPushable` falso, y Minecraft solo frena ante `canBeCollidedWith` (J).
2. Viven junto a su puesto: andan 6 bloques como mucho y no recorren tu casa. Los cambios largos (cama, fragua, Bastión) ocurren cuando nadie los mira.
3. No se detienen en puertas, escaleras ni pasos de 1 bloque.
4. Parados a 1,2 bloques de ti durante 10 ticks, se apartan dos.
5. Con un enemigo a 8 bloques, tu mira los ignora.
6. Sin jugadores a 48 bloques, no piensan.

**Se guardan como datos de la Lumbre, no como seres:** el cuerpo nace al acercarte, y `/kill` o el vacío no pierden a nadie.

### Cómo te tratan

| | Al principio [E1] | Tras la profecía [E2] | Tras el Cerco [E5] |
|---|---|---|---|
| Te acercas | Saludan sin parar | Paran y te miran las manos; uno pide tocar la espada | Te hacen sitio en el banco |
| Tu jugada más usada | – | Oren la comenta [E3] | Un vecino la ensaya, mal |

No da precios ni fuerza. En el V [E6] le dan la espalda a Cálamo durante tres días de juego; el cuaderno sigue.

## 6. La Lumbre y las pantallas

**La Lumbre** [E1] es la primera fragua que enciendes; en un mundo viejo, la última donde descansaste. Tu gente espera junto a ella, tengas casas o no. Una por mundo. Desde E2 se cambia a cualquier otra del mundo normal manteniendo 20 ticks: llegan al alba.

### Casas, por gusto [E2]

Tras tu primer guardián. **Placa:** 1 tabla y 1 hierro; la de Yesca la trae ella. A 48 bloques o menos de la fragua. Todo se mira a 6 bloques de la placa, sin reconocer cuartos; clic derecho dice qué falta:

| Pide | Regla |
|---|---|
| **Cama** | Una libre por placa |
| **Techo** | Un bloque sólido a 8 o menos sobre la placa y sobre la cama. Gorm, al revés: cielo abierto |
| **Luz** | 8 o más junto a la placa. Ysra, 7 o menos |

Se revisa cada 200 ticks con alguien cerca. Si algo falla, ese vecino vuelve junto a la fragua.

**Dos niveles.** *Fogata:* zona segura de 24, como hoy. *Casa,* con tres placas completas: zona de 32, y al atardecer cenan juntos en la fragua. Suben solos y nunca bajan. Ninguno sube daño ni vida.

**Adornos** [E4], de los Nudos y secretos que no enseñan jugada: veleta, farol de cera, reloj de sol, campanilla, maceta gris y banderín. Salen sin repetir hasta agotarlos.

### Pantallas

**Un toque** de clic derecho a 4 bloques habla (orden, en `nucleo.md`). En el mundo, la frase flota y no abre nada [E1]. La ventana sale solo si ese vecino ofrece algo. Ninguna pausa el juego; todas se cierran al recibir daño.

**Diálogo** [E2]. Tapa solo el tercio de abajo.

```
|                (el mundo sigue)                    |
|+--------------------------------------------------+|
|| [busto ]  YESCA, herrera                         ||
|| [ 48 x ]  Esto no me lo encargó nadie. Se nota,  ||
|| [ 56   ]  ¿verdad?                               ||
|| [1] Seguir   [2] Templar   [3] Recetas  [Esc]    ||
|+--------------------------------------------------+|
```

- Una línea de **60 letras** a la vez, en dos renglones. Sin ramas: Seguir y hasta dos servicios, siempre en el mismo sitio.
- El busto es la propia persona, con su gesto (`InventoryScreen.renderEntityInInventory`, J).
- Se cierra a 6 bloques y recuerda la línea. Cada jugador habla por su cuenta.

**Gente** [E2; «A quién llamas», E3]. Botón dentro de Viajar, en la fragua.

```
| < Viajar      LA LUMBRE · Fogata (1 de 2)          |
|----------------------------------------------------|
| A QUIÉN LLAMAS               mantén R              |
| [Oren*] [Ysra] [Gorm] [Keshna] [Tú: aún no]        |
|----------------------------------------------------|
| VECINOS               | PARA SER CASA              |
|  Yesca    en casa     |  Con placa completa 2 / 3  |
|  Cálamo   falta cama  |                            |
|----------------------------------------------------|
| [Enter] mantener: hacer de esta fragua tu Lumbre   |
```

**Cuaderno** [E2]. Botón en la pantalla del árbol (K) o hablando con Cálamo. Hojas a la izquierda, contenido a la derecha; en Camino, Enter pide al Ascua que señale esa misión.

Hojas: Camino, Gente y Piedras (copias de estelas), con texto de la Parte 1; Muertes, el Libro de Cálamo; Golpes [E3], de la Parte 3; Oficio [E3]. Minecraft ya cuenta tus muertes, en total y por criatura (`Stats.DEATHS`, `ENTITY_KILLED_BY`, J): Cálamo lee las viejas sin fecha. De las nuevas se guardan causa y capítulo, las últimas 100.

**Oficio** [E3], la guía de crear cosas: a la izquierda, la lista, con filtro «Me falta poco»; a la derecha, la receta dibujada, cuánto tienes y dónde se encuentra lo que falta.

- **Lee las recetas del juego** (`RecipeManager.getRecipes`, J), no las copia. Templar y despertar el arma llevan ficha escrita.
- Fijar una deja en el borde lo que falta. Se oculta en pelea y se quita al fabricarla.

## 7. El Cerco, en el Bastión [E5]

**Se juega siempre en el patio exterior del Bastión como fue** (dibujo y coordenadas, Parte 6). No pide casa, material ni nivel.

**La campana** cuelga en ese patio. Yesca y Zarza te esperan allí para «La víspera». Mantener clic derecho 40 ticks la toca: tus vecinos se mudan al patio y empieza la noche. Al terminar el capítulo IV vuelven a la Lumbre.

**Tres fuegos,** ya puestos (sitio, Parte 6): dos anclas de las seis cubren cada tramo.

| | Regla |
|---|---|
| Forma | 3 oleadas de 150 s como máximo y 20 s de calma. Quién viene: Parte 4 |
| Apagar un fuego | Un Apagador que sople **100 ticks**. Golpearlo reinicia la cuenta |
| Reencender | Tu soplo, toque de G a 4 bloques. Nunca apaga un fuego tuyo (Parte 2) |
| Caen los tres | Los enemigos se retiran; repites **desde esa oleada** |
| Mueres | Vuelves al fuego de paso del patio en 5 segundos y el Cerco sigue |
| Sales, o se van todos 60 s | Los enemigos se borran, la oleada se guarda y vuelves a tocar |
| Final | El último en caer es el Cirio lancero, y empieza «Hoy sí» (Partes 1 y 4) |

**Tu gente pelea de verdad.** En persona, cada compañero mata comunes de un golpe, uno cada 60 ticks y a 10 bloques o menos de su sitio. **Nunca toca a un Apagador: ese es tuyo.**

| Quién | Hace | Comunes que tumba: oleadas 1 y 2 · 3 |
|---|---|---|
| **Yesca** | Reenciende un fuego por oleada, en 200 ticks | – |
| **Zarza** | Desde el techo señala quién va a un fuego; su flecha corta un soplido cada 20 s | – · 3 |
| **Cálamo** | En la campana. Un toque: vienen. Dos: fuego en peligro | – |
| **Oren** | Retiene a uno junto al fuego más amenazado, hasta la traición | 1 · – |
| **Gorm** | Empuja al que cruza la puerta | 1 · 3 |
| **Keshna** | Va por libre; si la soltaste, entra en la tercera | 1 · 3 |
| **Ysra** | Mira desde lo más alto de la muralla | – |

- **En persona aguantan 3 golpes por oleada;** luego, de rodillas. A duros y jefes, el 15 % de la sección 2.
- **En la calzada** [E7] rige lo mismo: hasta 4 comunes cada uno en su tramo.

## 8. Después del final [Después]

Nada de esto se construye antes; el orden, en `historia-y-entregas.md`.

- **Cuatro vecinos,** uno por cada Corazón de Bruma roto; los ya rotos cuentan, porque su claro se guarda para siempre (`MurkData`, L). Vuelven sin nombre y toman el de lo primero que ven. **Teja** corta piezas de construcción, **Candil** prende faroles, **Hogaza** cocina lo que le das y **Surco** cuida la arboleda.
- **Nivel 3, Aldea:** 5 con placa y 1 obra; zona de 40. **Nivel 4, Villa:** 7 y 3 obras; zona de 48.
- **Obras de Gorm:** patio con muñecos y muro de carrera; puente, para correr y deslizarte; torre con asideros, para subir y planear. Se fijan solo sobre aire, hierba o nieve: **nunca quitan un bloque.**
- **Arboleda:** cada Despedida de alguien con nombre planta un renuevo que lo muestra.
- **Un vecino te pide una lección.**

## 9. Casos, configuración y pruebas

| Caso | Regla |
|---|---|
| Mundo viejo | Una persona por descanso, en el orden de `historia-y-entregas.md` |
| Rompen la fragua | La Lumbre duerme; otra encendida a 48 bloques la despierta entera. Sin ninguna, la próxima que enciendas |
| `refuge.enabled` apagado | Sin placas ni casas |
| `calls.enabled` apagado | No hay Llamada; la traición llega por el segundo fuego o la tercera oleada |
| `coverParry` apagado | Solo te cubres tú; la lanza final funciona igual |
| `sides.new` apagado | Mascotas y aldeanos, como hoy. Aliados y vecinos obedecen siempre la sección 1 |
| Creativo · pacífico | Llamada y placas gratis · la campana no convoca a nadie |

**Guardado.** Del mundo: fragua, placas, nivel y Cerco. Del jugador: `folk` y `deaths`, en la ficha única de la Parte 6.

**Escenas del robot.** Lo que lleva (R) solo cuenta en `runPlaytestPair`.

| Escena | Entrega | Pasa si |
|---|---|---|
| `folk_through` | E1 | Espada, picada, Descarga y Repulsión atraviesan a Zarza y Yesca; dash por un pasillo con cinco personas, igual de rápido que vacío |
| `zarza_steps_back` | E1 | Guardia a 4 bloques mirándola: sube, y ella retrocede. Un toque: habla |
| `home_rules` | E2 | La placa dice qué falta; nadie pisa un umbral más de 40 ticks |
| `screens_small` | E2 | Todas a 320×240 con 60 letras, en dos idiomas; el daño las cierra |
| `sides_matrix` | E3 | Cada casilla de la tabla, con espada, picada, hechizos y golpes de guardián |
| `call_each` | E3 | Contactos ±1 tick; ninguna pulsación perdida; un Caballero en guardia queda clavado |
| `call_commons` · `call_cap` | E3 | Caen tres comunes, sueltan botín y nadie persigue al aliado · 20 Llamadas a un duro, ≤ 15 % y vivo |
| `call_places` | E3 | En pared, planeo, borde y cueva: nunca dentro de un muro |
| `call_two` (R) | E3 | Dos llaman a la vez; un solo hueco, un solo crítico |
| `betrayal` | E5 | Con cada uno de los tres disparos, una sola vez; dash responde en cada tick; cero daño |
| `cover_parry` (R) | E5 | Ángulos y distancias límite; ticks 0, 5 y 6; víctima jugador y víctima vecino |
| `siege_bastion` | E5 | Cerrar y abrir a media oleada; ningún compañero golpea a un Apagador; en la tercera, cada uno tumba al menos 3 a la vista |
| `PlayerSim` con Llamada | E3 | El Maestro tarda como mucho 15 % menos y el Novato gana como mucho 10 puntos más |

**Prototipos que juega el dueño:**

1. **E3: Oren contra tres zombis y un Caballero,** con R a 8 ticks y a 5. Si no lo usa al tercer intento, se revisa.
2. **E5: la traición,** con alguien que no la conozca.
3. **E5: el hilo de parar por otro,** sin texto: ¿se entiende?

## 10. Costuras con las otras partes

| Parte | Le doy | Me da |
|---|---|---|
| **1** | `Folk.stage(quién, sitio, gesto, ticks)`, `Folk.say(quién, clave)`; señales `BELL`, `SIEGE_WAVE(n)`, `BETRAYED`, `COVERED`; Cerco que se congela en un tick | Frases por estado y trato; queja de Yesca; quién falta en cada capítulo |
| **2** | Vecinos y aliados sin ruido ni sospecha | Soplo que reenciende; Cadena |
| **3** | `CallRule`: contactos y ticks abierto | `Heat.payFrames()` y `returnFrames()`; `Open.set`; `Acts.favourite(player)`; Al blanco; lecciones de Llamada y de parar por otro |
| **4** | `fireTargets`, con cuenta de 0 a 100 ticks soplados; `Folk.kneel`; cuerpo de compañero para Clavo | Rango de cada enemigo, también los de Minecraft; Apagador que se corta al golpearlo; Cirio de aviso 20 en las oleadas 2 y 3; 12 Cirios en la tercera |
| **6** | Zona segura por fragua: 24 o 32; adornos; aviso `SIEGE_FROZEN` | Patio con campana, tres fuegos y un fuego de paso; sitio de cada compañero; guardado; toda la dimensión de la saga admite la Llamada |
