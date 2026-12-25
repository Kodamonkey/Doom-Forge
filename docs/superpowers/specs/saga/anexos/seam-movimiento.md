# Movimiento, parkour, cuerpo, cámara y sigilo: qué permite el código

> **Antecedente, no manda.** Se escribió antes de cerrar el diseño. Si choca con `nucleo.md`, `historia-y-entregas.md` o las partes, valen ellos.

Fecha: 2026-12-25. Código mirado: `main` en `ad15e10`. No se compiló ni se jugó nada.

**Etiquetas.** *leído*: visto en el código de DoomForge. *coincide con el sources.jar*: visto en las fuentes de NeoForge 21.1.268. *sin comprobar*: deducción mía o valor propuesto; hay que probarlo.

Rutas cortas: `mobility/...`, `anim/...` cuelgan de `src/main/java/dev/doomforge/`.

**Escala de tamaños**, medida contra lo ya construido (*leído*):

| Tamaño | Equivale a |
|---|---|
| S | El impulso: una regla pequeña, un clip, dos o tres escenas |
| M | El salto de pared: `WallFinder` + `Wall` + `WallJump`, cuatro clips, unas ocho escenas |
| L | El planeo: un estado que dura, red, aspecto visto por otros, unas 500 líneas y una decena larga de escenas |
| XL | Un sistema nuevo, o algo que obliga a rehacer contenido que ya existe |

---

## 1. Conclusión

- **Nada de lo deseado necesita un mixin.** Todo sale con eventos, métodos públicos y, si acaso, una línea más de access transformer.
- **El problema no es mover al jugador, es lo que hay alrededor:** animar dos cosas a la vez, que los enemigos sepan responder a alguien colgado, y que las ruinas no se salten.
- **Primero van dos cimientos** (secciones 3.1 y 3.2). Sin ellos cada movimiento nuevo repite código y se ve roto al pegar.
- **Lo que más da por lo que cuesta:** agarrar cornisa y subir, deslizarse, saltar obstáculos, rodar al caer, y golpe por sorpresa.
- **Lo que recomiendo recortar:** trepar cualquier pared, balanceo físico con cuerda, pelear montado.

---

## 2. Cómo se mueve hoy el jugador

### 2.1 El camino de un movimiento

1. `mobility/client/ClientMobility#onMovementInput` escucha `MovementInputUpdateEvent`, decide con `MobilityRules.decide` y cambia la velocidad en el acto (*leído*).
2. Manda `MobilityRequestPayload` con el movimiento, la dirección y el número de vuelo (*leído*).
3. `mobility/server/ServerMobility#request` repite las mismas reglas, cobra estamina, reinicia la caída y avisa a los demás con `AnimNetwork.show` (*leído*).
4. Si rechaza, `MobilityRejectedPayload` corrige los contadores y nunca devuelve un movimiento, D-030 (*leído*).

`MovementInputUpdateEvent` sale dentro de `LocalPlayer.aiStep`, después de leer las teclas y antes de `super.aiStep()`, que es quien salta y desplaza (*coincide con el sources.jar*). Por eso poner la velocidad ahí basta para colgarse, trepar o correr por la pared.

### 2.2 El servidor confía en la posición del cliente

`ServerGamePacketListenerImpl.handleMovePlayer` (*coincide con el sources.jar*):

| Control de Minecraft | Qué significa para el parkour |
|---|---|
| Rechaza más de 10 bloques de golpe entre dos ticks (100 al cuadrado), salvo al dueño de una partida de un jugador | Un gancho rápido cabe de sobra |
| "moved wrongly": si el servidor, al repetir el movimiento, queda a más de 0,25 bloques en horizontal | Subir una cornisa en pasos cortos, primero arriba y después adelante. Un salto único en diagonal contra la esquina puede fallar |
| Si la caja del jugador choca con algo nuevo, lo devuelve | El servidor tiene que saber que la caja es baja **antes** de que el jugador entre al hueco |
| Echa por flotar tras 80 ticks si no hay bloques alrededor (caja más 0,0625, y 0,55 hacia abajo) | Pegado a una pared casi nunca aplica; en una cuerda sí. Ya resuelto: `aboveGroundTickCount = 0`, abierto en el access transformer |
| Un paquete que sube reinicia `fallDistance` | Subir ya es seguro. Bajar deslizándose por una pared, no: hay que reiniciarla a mano |

El servidor hace caer su copia del jugador en cada tick y después la devuelve a su sitio (`ServerGamePacketListenerImpl.tick`: `doTick()` y luego `absMoveTo(firstGood...)`) (*coincide con el sources.jar*). Si no se le pone velocidad, esa copia "toca suelo" muy abajo. `ServerMobility.fallSpeed` ya lo corrige para planeo y picada (*leído*). **Todo estado que quite la gravedad necesita lo mismo.**

### 2.3 Lo que se reaprovecha

| Pieza | Archivo | Sirve para |
|---|---|---|
| Reglas en orden, con motivo de rechazo | `mobility/core/MobilityRules`, `RejectReason` | Todo movimiento nuevo |
| Contadores por vuelo, ventanas de tiempo | `mobility/core/MobilityState` | Cargas, última pared, caída, recuperación |
| Buscar pared a un lado, en cliente y servidor | `mobility/WallFinder`, `mobility/core/Wall` | Cornisa, correr por pared, trepar |
| Salir de una pared sin que la tecla te devuelva a ella | `mobility/core/WallJump#launch`, `#steer` | Saltar desde cualquier agarre |
| Estado que dura, con gasto por tick y cierre desde cualquier lado | `mobility/client/ClientGlide`, `ServerMobility#tick`, `GlideEndPayload` | Molde para colgarse, trepar, cuerda |
| Que todos vean ese estado, también quien llega tarde | `MobilityAttachments.GLIDING` (dato sincronizado) | Igual |
| Pulsación guardada unos ticks | `mobility/core/PressBuffer` | Que el agarre y el rodar no se sientan duros |
| Empuje sostenido | `mobility/core/DashRun`, `DashMath` | Deslizarse, saltar obstáculos, tirón del gancho |
| Bloquear el movimiento un rato | `MobilityState#recoverUntil`, marca `MOVEMENT_LOCKED` | Caída mal hecha, remate |
| Caída fuerte y daño de caída | `mobility/MobilityTicker#onFall`, `mobility/core/Landing` | Rodar, zambullirse |
| Golpe desde arriba | `combat/server/ServerPlunge`, `combat/client/ClientPlunge` | Remate aéreo por sorpresa |
| Ángulo respecto a hacia dónde mira | `rival/RivalEyes#inFront`, `rival/core/GormCrust#behind` | Golpe por la espalda |
| Clips de cuerpo entero escritos como poses de pies | `tools/player_clips.py`, `anim/core/*` | Todas las poses nuevas |
| Inclinar la vista respetando la opción de Minecraft | `ClientPlunge#onCameraAngles` | Alabeo al correr por pared |
| Dibujar en el mundo por código | `mobility/client/AimReticle`, `sorcery/client/WorldEffects` | Cuerda, marca de agarre |
| Agente que juega con cámara que gira | `src/playtest/.../MoveScenes.java`, `Playtest#orbit` | Medir altura, avance y ver poses |

### 2.4 Lo que se guarda y los mundos viejos

- Las habilidades y las ascuas se guardan **por nombre**, no por número (`PlayerProgress#write`) (*leído*). Añadir es seguro. Cambiar un nombre o quitar una borra ese dato del jugador.
- `MobilityMove` y `RejectReason` viajan **por número** (*leído*): los nuevos van siempre al final.
- El estado de movimiento no se guarda (`MobilityAttachments.STATE` sin `serialize`) (*leído*). Quien salga colgado vuelve cayendo: hay que decidir si eso hiere.
- Una prueba exige que el árbol cueste 27 y que haya 30 ascuas (`AbilityTreeTest`) (*leído*). **Sobran 3.** Más nodos piden más fuentes de ascuas, también para quien ya venció a Vhal y gastó todo.
- El dibujo del árbol tiene posiciones y bordes fijos (`TreeLayout`) (*leído*): una rama más larga obliga a rehacer esa pantalla.
- Las ruinas ya generadas no cambian. Un puzle de parkour solo existe en tierra nueva o en una dimensión propia.

---

## 3. Los dos cimientos

### 3.1 Un solo sistema de "posturas" · M

Hoy el planeo y la picada son dos casos especiales, repartidos por `ClientMobility`, `ServerMobility#tick`, `MobilityState` y `AirControl` (*leído*). Colgarse, trepar, correr por pared, deslizarse y la cuerda serían cinco más.

**Hace falta:**

- En `core`: un valor `Stance` (ninguna, planeo, colgado, trepando, corriendo por pared, deslizándose, cuerda) y una tabla pura: qué permite cada una (saltar, dash, pegar, lanzar hechizo, recuperar estamina), cuánto cuesta por tick y qué la termina.
- Un dato sincronizado, como `GLIDING`, con la postura y el lado de la pared.
- Un solo tick de servidor que ponga la velocidad vertical, reinicie la caída y ponga `aboveGroundTickCount` a cero.
- Mensajes de inicio y fin, con rechazo. Subir la versión de red `"1"`: el rechazo lleva contadores fijos (*leído*).

**Trampas ya vistas:**

- `ClientMobility#onMovementInputLate` corre al final y reescribe la velocidad horizontal en el aire (*leído*). Cada postura tiene que salir antes, como hace el planeo.
- En el suelo, `GroundMotion.respond` frena en un tick todo lo que vaya a menos de 1,5 veces la velocidad de régimen (*leído*). Un deslizamiento sin excepción se corta solo.
- La estamina se recupera siempre que no haya guardia (`Stamina#onPlayerTick`) (*leído*). **Colgado de una cornisa se llenaría gratis** si no se decide lo contrario.
- `FactsReader#groundedForTick` devuelve las cargas al trepar una escalera (*leído*). Si colgarse también las devuelve, se sube cualquier pared sin fin. Hay que decidirlo a propósito.

### 3.2 Dos animaciones a la vez · M

`PlayerAnimations` guarda **un solo clip por jugador**, más un bucle interrumpido (*leído*). Un tajo reemplaza al planeo, y las piernas pasan a la marcha normal o a la pose de aire (`AnimatedPlayerModel.Pose#of`, `ClipPlayback#legShare`) (*leído*).

Consecuencia: **pegar, cubrirse o lanzar un hechizo mientras corres por la pared o te deslizas hoy se vería mal.** El cuerpo se pondría derecho en medio de la pared. Y eso es justo lo que pide el dueño.

**Hace falta:** una capa de base (la postura: caderas y piernas) debajo de la capa de acción (torso y brazos). Los clips ya declaran su capa (`Layer.UPPER`, `ARMS`, `FULL`), así que el formato no cambia (*leído*).

**Otra pieza que choca:** con un arma del combo en la mano, `BodyFacing` gira el cuerpo hacia la mira en cada tick (*leído*). Colgado o en la pared el cuerpo debe seguir la pared: necesita una excepción.

---

## 4. Cada movimiento

### 4.1 Agarrar cornisa y subir · M (con 3.1)

**Reutiliza:** `WallFinder` (cara de la pared), `PressBuffer`, clips de `player_clips.py`.

**Necesita**

- Un `LedgeFinder` junto a `WallFinder`: altura del borde frente al jugador, y sitio libre encima para la caja (0,6 x 1,8; de pie). Regla pura en `core/Ledge`.
- Colgarse: velocidad cero y teclas a cero en cada tick, desde el mismo evento.
- Subir: 8 a 10 ticks, primero vertical y después adelante (*sin comprobar*).
- Tres clips: colgado, subir, soltarse. En primera persona, las dos manos en el borde; el formato ya tiene brazo derecho e izquierdo (*leído*).

**Decidir**

- **Automático o con tecla.** Automático al caer mirando a la pared con W se siente fluido, pero en una pelea junto a un muro agarraría sin querer. Propuesta a probar: automático solo si caes y mantienes Espacio; nunca con un golpe en curso.
- Qué manda primero con Espacio en el aire. Hoy: salto de pared, doble salto, planeo (*leído*). La cornisa debería ir antes de todos.

**Riesgo:** bajo en lo técnico. El jugador colgado queda fuera del alcance de casi todo (sección 5).

**Soltarse desde arriba hasta quedar colgado** (Mayús en el borde): S. **Moverse de lado colgado:** S a M; las esquinas son lo difícil.

### 4.2 Trepar

| Versión | Tamaño | Opinión |
|---|---|---|
| Solo superficies marcadas (bloques propios o una etiqueta de datos: raíces de ceniza, cadenas, grietas) | **M** | **Recomendada** |
| Impulso vertical: dos o tres pasos hacia arriba por una pared y agarrar el borde | **S** (con 4.1) | **Recomendada**: da casi toda la sensación |
| Cualquier pared, gastando estamina | **L** en código, **XL** en consecuencias | No ahora |

**Cómo:** igual que colgarse, con velocidad vertical propia. No conviene fingir una escalera: en un bloque trepable Minecraft limita la velocidad horizontal a 0,15 (*coincide con el sources.jar*) y `MobilityRules` prohíbe ahí todo movimiento (*leído*).

**Por qué no cualquier pared**

- La Torre velada está hecha para subirse por repisas y `ruin/core/Climb` prueba que se puede sin habilidades (*leído*). Trepar por fuera se salta la torre entera.
- Hay que decidir qué pasa en cada ruina, en las salas de jefe y en construcciones ajenas de un servidor.
- Quita valor al planeo, al salto de pared y al gancho.

### 4.3 Correr por la pared · M (con 3.1 y 3.2)

**Reutiliza:** `WallFinder`, `WallJump.steer`, `ComputeCameraAngles` (admite alabeo, `setRoll`: *coincide con el sources.jar*).

**Necesita:** entrar con velocidad mínima y ángulo rasante; caída vertical casi nula que crece; tope de 20 a 25 ticks (*sin comprobar*); terminar al acabarse la pared; salto de pared al final. Un clip en bucle y su espejo.

**Riesgos**

- **`WallFinder` solo conoce cuatro direcciones** y pide pared a la altura de piernas y hombros (*leído*). Una muralla en diagonal o redonda es una escalera de esquinas: se cortaría cada bloque.
- El terreno natural es de escalones. *Sin comprobar*, pero espero pocas paredes útiles fuera de ruinas, casas y acantilados. **Hay que medirlo antes de darle un lugar en el árbol.**
- Una inclinación fuerte de cámara marea: opción para quitarla.

Si la medida sale mal, sirve como herramienta de lugares diseñados y no de mundo abierto.

### 4.4 Saltar obstáculos (vault) · M

Pasar corriendo sobre un bloque sin frenar, y empalmar con espada o dash.

**Cómo:** detectar un obstáculo de hasta 1 bloque con sitio detrás y dar un arco corto con `DashRun`.

**No subir el atributo de escalón para siempre.** `STEP_HEIGHT` existe y funciona, pero agacharse en un borde usa ese mismo número para decidir si te frena (`Player.maybeBackOffFromEdge`) (*coincide con el sources.jar*). Con escalón de 1 te caerías agachado de un bloque. Además la subida ocurre en un solo tick, sin arco.

**Riesgo:** que salte cuando querías pelear pegado a un muro. Solo corriendo o en dash.

### 4.5 Deslizarse · M (con 3.1)

**Cómo:** NeoForge añade `Player.setForcedPose` (*coincide con el sources.jar*). Da una caja baja sin mixin.

- **Usar `Pose.SPIN_ATTACK`, no `SWIMMING`.** Las dos miden 0,6 de alto. Con `SWIMMING` sube `swimAmount`: Minecraft acuesta el cuerpo y nuestro modelo suelta las piernas (`specialPose`). El giro del tridente depende de otra marca, no de la pose (*coincide con el sources.jar*; lo de `specialPose`, *leído*).
- La altura de ojos sería 0,4 (*coincide con el sources.jar*). Se puede subir con `EntityEvent.Size`.
- La pose se fuerza **en los dos lados**, y en el servidor también con `setPose` al recibir la petición. Si no, su caja sigue alta, choca con el techo y te devuelve.
- Al soltarla bajo un techo bajo, Minecraft pasa solo a gatear (*coincide con el sources.jar*). Bien.

**En pelea, hoy no serviría para esquivar por debajo.** `BlowShape.catches` solo tiene límite **de arriba**: un golpe toca todo desde los pies del atacante (*leído*). Un barrido alto que se pase por debajo necesita un límite de abajo, y su aviso propio en `ThreatArcs`. Es S, pero toca cada golpe que quiera usarlo. **Vale mucho:** es el espejo de la onda que se salta.

**Tecla:** Mayús durante un dash o corriendo. La guardia no se levanta agachado (`ClientGuard#claimsUse`) (*leído*): decidir si deslizarse la permite.

### 4.6 Rodar al caer · S

`MobilityTicker#onFall` ya cambia el daño de caída con `setDamageMultiplier` (*leído*).

- El cliente avisa al pulsar; el servidor guarda el momento; si aterriza dentro de la ventana, reduce el daño y conserva velocidad.
- El aviso sale antes que el paquete de aterrizaje del mismo tick, porque la posición se envía al final (`LocalPlayer.tick`) (*coincide con el sources.jar*). Con mala conexión, la tolerancia es `serverTimingSlack`.
- Reutiliza `HARD_LANDING`, que es lo que se ve si fallas.
- **Decidir** si el rodar es invulnerable. Recomiendo que no: ya está el dash.

### 4.7 Zambullirse en algo blando · S la regla, M con pose y lugares

- El heno ya deja pasar solo el 20 % del daño; el slime, nada (*coincide con el sources.jar*).
- Una etiqueta propia de bloques blandos y el mismo `onFall` alcanzan para 0 daño.
- La pose de caída de cabeza es un clip. La cámara puede acompañar.
- **Sin mundo no luce:** hacen falta sitios altos con algo blando abajo. Eso es de ruinas y va aparte.
- No confundir con la picada: misma situación (caer mirando abajo), distinta tecla. La picada es clic (*leído*).

### 4.8 Gancho · L (anclas), XL (balanceo y enemigos)

**Reutiliza:** `level.clip`, `AimReticle`, dibujo en `RenderLevelStageEvent`, el molde de postura.

| Versión | Tamaño |
|---|---|
| Tirón recto hacia un ancla marcada (bloque propio), con salida en salto | **L** |
| Igual, hacia cualquier bloque | L, pero salta puertas, torres y paredes de jefe |
| Balanceo de péndulo | XL: la sensación no la juzga el agente |
| Tirar de un enemigo o hacia él | M aparte. Buena sinergia con pelea; prohibido con jefes |

**Riesgos:** la cuerda la calcula el cliente y los demás ven al jugador con retraso, así que en la vista de otros se separa de la mano. En una cuerda no hay bloques cerca: `aboveGroundTickCount` a cero es obligatorio.

**Recomendación:** anclas, y solo si las zonas nuevas se construyen con ellas.

### 4.9 Equilibrio · S

Agacharse ya impide caer (*coincide con el sources.jar*). Basta una pose de brazos abiertos cuando pisas algo estrecho. Un medidor de equilibrio sería castigo sin premio: no lo haría.

### 4.10 Ataque por sorpresa y sigilo

**Golpe por la espalda o desde arriba a quien no te ha visto · M**

- "No te ha visto": `mob.getTarget() == null`, más el ángulo de `RivalEyes#inFront`.
- Entra en `StrikeExecutor#strike` y `ServerPlunge#strike`, que ya calculan daño y aturdido (*leído*).
- Un `BlowKind` nuevo pasa por todos los que implementan `onBlow`: Centinela, Acechante, rivales, Gorm, Vhal y su sombra (*leído*). Es más barato un dato extra en el golpe existente.
- Tope de daño contra jefes. Los guardianes te esperan despiertos.

**Que los enemigos puedan no verte · M para comunes, L completo**

- Hay dos palancas sin mixin: `LivingVisibilityEvent` (multiplica la distancia a la que te ven) y `LivingChangeTargetEvent` (se puede cancelar) (*coincide con el sources.jar*).
- **Los monstruos de Minecraft no tienen campo de visión:** te detectan igual por la espalda. Agacharse solo baja la distancia a 80 % (*coincide con el sources.jar*).
- La visibilidad nunca baja de **2 bloques** (`TargetingConditions`) (*coincide con el sources.jar*). El remate debe alcanzar desde algo más, o cancelar también el cambio de objetivo.
- Cancelar no apaga la búsqueda: el objetivo se vuelve a intentar mientras te tenga cerca (`TargetGoal`) (*coincide con el sources.jar*). Sirve, y vuelve a preguntar solo.
- Los mobs de la Bruma usan la búsqueda de Minecraft y los rivales añaden `notices` (*leído*): las mismas palancas valen para todos.
- Falta lo que hace justo el sigilo: que el enemigo muestre "¿qué fue eso?" antes de verte, y que oiga. Sin aviso visible es adivinar.

**Recomiendo** la oportunidad de abrir la pelea con ventaja, no un juego de infiltración: el corazón son las peleas (D-052).

### 4.11 Montura y viaje

| Pieza | Tamaño | Nota |
|---|---|---|
| Viaje entre fraguas encendidas | hecho | `ForgeRequests#travel`; se niega si te persiguen (*leído*) |
| Más puntos de viaje (hitos, puertos) | S a M | Mismo código, otro bloque |
| Corrientes que levantan el planeo | S a M | Hoy las alas nunca suben, a propósito (`Glide#sink`) (*leído*). Hay que calcular la corriente igual en ambos lados |
| Montura propia, solo para viajar | **L** | `AbstractHorse` ya trae montar, saltar, silla y control del cliente (*coincide con el sources.jar*). Lo caro es modelo, animación, llamarla y que no se pierda |
| Pelear montado | **XL** | Hoy montado no hay combo, guardia, dash ni saltos (`CombatFacts`, `ClientGuard`, `MobilityRules`) (*leído*). Son otras reglas, otras poses y otros enemigos |

**Recomendación:** corrientes de aire y más hitos primero. Encajan con el parkour; la montura lo deja sin uso.

---

## 5. Lo que esto le hace a las peleas

Es el punto que más puede dañar el mod.

- Un golpe cuerpo a cuerpo solo empieza si los cuerpos se cruzan en altura (`Strikes#inReach`) (*leído*). Colgado a 3 bloques, casi nadie te toca.
- Un monstruo sin camino te marca como inalcanzable y espera (`WarnedMelee#noticeNoWay`) (*leído*).
- Un rival sin camino durante 100 ticks se esconde y sana (`Moods.Tuning`, `RivalConfig`) (*leído*). Pelear desde la pared **rompe el duelo**.
- Los duelos simulados son en un suelo plano, sin altura (`Duel`) (*leído*). No miden nada de esto.

**Reglas que propongo (sin comprobar)**

1. Toda postura en pared cuesta estamina y es corta: sirve para reposicionarse, no para quedarse.
2. Colgado no se recupera estamina ni se devuelven cargas mientras alguien te persigue.
3. Desde cada postura sale un ataque: picada desde la pared, tajo al terminar el deslizamiento, impulso tras el obstáculo.
4. Cada familia de enemigos nueva trae **una** respuesta a la altura. M por familia. En los que existen, empezar por quienes ya disparan: Arcanista, Ánima y esqueletos.
5. Los jefes nuevos se diseñan con altura desde el principio. A los viejos no se les exige.

---

## 6. Teclas

Ocupadas por el mod: Ctrl (dash), V, B, N, Z, Y, H, K, M (*leído*). Una tecla compartida activa todo lo que la usa (*coincide con el sources.jar*).

**Casi nada necesita tecla nueva:**

| Tecla | En el suelo | En el aire | Colgado o en pared |
|---|---|---|---|
| Espacio | Saltar; corriendo contra un bloque, pasarlo | Cornisa > pared > doble salto > planeo | Subir, o saltar hacia fuera |
| Mayús | Agacharse; en dash o corriendo, deslizarse; en un borde, descolgarse | Justo antes de caer, rodar | Soltarse |
| Clic izquierdo | Combo | Combo; mirando abajo, picada | Ataque de esa postura |
| Una nueva | Gancho, si se hace | | |

**Riesgo:** Espacio ya hace cuatro cosas y pasaría a seis. Es lo primero que debe probar el dueño.

---

## 7. Tamaños, juntos

| Función | Tamaño | Depende de | ¿Mixin? |
|---|---|---|---|
| Posturas | M | | No |
| Dos capas de animación | M | | No |
| Agarrar cornisa y subir | M | posturas | No |
| Descolgarse desde un borde | S | cornisa | No |
| Moverse de lado colgado | S a M | cornisa | No |
| Impulso vertical por la pared | S | cornisa | No |
| Trepar superficies marcadas | M | posturas | No |
| Trepar cualquier pared | L, y XL por sus consecuencias | posturas, rehacer ruinas | No |
| Correr por la pared | M | posturas, capas | No |
| Saltar obstáculos | M | | No |
| Deslizarse | M | posturas | No |
| Golpes que se pasan por debajo | S, más cada golpe | deslizarse | No |
| Rodar al caer | S | | No |
| Zambullirse | S la regla, M con lugares | | No |
| Gancho a anclas | L | posturas | No |
| Balanceo | XL | gancho | No |
| Equilibrio, solo pose | S | capas | No |
| Golpe por sorpresa | M | | No |
| Sigilo con aviso visible | L | golpe por sorpresa | No |
| Corrientes para planear | S a M | | No |
| Montura de viaje | L | arte | No |
| Pelear montado | XL | montura | No |
| Que cada familia de enemigos responda a la altura | M por familia | | No |

**Imposible o casi, sin mixin:** no encontré nada de la lista. Lo que sí queda fuera de alcance es una prueba de sensación por parte del agente.

---

## 8. Qué probar antes de decidir

En una rama desechable, en este orden:

| Prototipo | Pregunta | Lo mide el agente | Lo juzga el dueño |
|---|---|---|---|
| **P1. Cornisa y subir**, sin arte | ¿Automático o con tecla? ¿Se agarra cuando no quiero? | Alturas, ticks, agarres accidentales durante escenas de pelea | La sensación. **Es la prueba que decide todo** |
| **P2. Censo de paredes** | ¿Cuántas paredes útiles de 6 o más bloques hay en mundos reales? | Todo: con `runPlaytest -Pterrain` en varias semillas y en cada ruina | Nada |
| **P3. Caja baja** | ¿`SPIN_ATTACK` forzada va bien en servidor dedicado, sin tirones ni vista rara? | Pasar por un hueco de 1 bloque, posiciones en ambos lados, láminas | Si marea |
| **P4. Tajo sobre postura** | ¿Dos capas de animación se ven bien? | Láminas con `orbit` | Si se ve fluido |
| **P5. Un barrido alto** | ¿Se entiende el aviso y da gusto pasar por debajo? | Que esquiva y que falla | Si se lee |
| **P6. Gancho** | Solo si P1 gusta | Límite de velocidad, ida y vuelta | La sensación |

**Límites de la prueba automática:** el agente juega con un solo cliente; nadie ha probado dos jugadores de verdad ni una conexión lenta (*leído*, `worklog.md`). El parkour es lo más sensible al retraso: conviene una prueba con un amigo antes de cerrar.

**Orden de construcción que propongo:** posturas y capas; cornisa, descolgarse e impulso vertical; rodar y deslizarse con un golpe que se pase por debajo; saltar obstáculos; golpe por sorpresa. Correr por la pared, según P2. Gancho, corrientes y trepar superficies marcadas, junto con las zonas nuevas que los usen.
