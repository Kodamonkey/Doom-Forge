# Pruebas en el juego de la Parte 2a (hechicería)

Lista para el dueño. El código de las Tareas 1 a 6 está hecho, revisado y compila; lo que sigue solo se puede comprobar jugando (D-042). Junta los pasos **[Persona]** de las Tareas 3 a 7 del plan `docs/superpowers/plans/2026-12-21-etapa-2a-hechiceria.md`, ya ajustados a las correcciones de las revisiones.

**Cómo:** `.\gradlew runClient`, un mundo en supervivencia con trucos activados. Para generar mobs, pasa a creativo, usa huevos de generación y vuelve con `/gamemode survival`. Marca cada casilla; si algo falla, anota qué hiciste y qué viste.

**Teclas:** V = Descarga arcana (tocar o mantener), B = Égida, N = Repulsión. Comandos de ayuda: `/doomforge debug essence status`, `/doomforge debug essence set <n>`, `/doomforge debug drain <n>` (estamina).

**Ya comprobado por un agente jugando** (`./gradlew runPlaytest`, 2026-12-24; D-049), no hace falta que lo repitas:
- la Descarga tocada y cargada, con su daño y su costo;
- la Repulsión contra dos zombis, sin herir a tu lobo;
- la Égida contra una flecha de frente, y sin ella una por la espalda;
- las dos barras juntas, y que al morir la esencia se llena.

Las pruebas que piden modo batalla solo se pueden hacer con `combatEnabled = false`.

## 1. Esencia y barra verde (Tarea 3)

- [ ] `/doomforge debug essence status` dice `essence=100.00/100.00`. No se ve ninguna barra verde.
- [ ] `/doomforge debug essence set 40`: aparece una barra verde centrada, encima de donde va la barra de estamina. Se llena en unos 15 s y desaparece al llenarse.
- [ ] Gastar estamina (`/doomforge debug drain 5`, fuera del modo batalla) y repetir el paso anterior: la barra verde queda justo **encima** de la azul, sin taparla.
- [ ] `essence set 40`, salir del mundo y volver a entrar: la esencia sigue cerca de 40 (más lo que se recargó).
- [ ] `essence set 40` y morir (`/kill`): al renacer, `status` dice 100.
- [ ] F1 oculta la barra.

## 2. Teclas y Repulsión (Tarea 4)

- [ ] En Opciones → Controles aparece la categoría "DoomForge: hechicería" con V, B y N. Anota si alguna choca con una tecla de Epic Fight.
- [ ] Rodeado de 3 o 4 zombis, apretar N: salen despedidos hacia afuera y un poco hacia arriba, con un anillo verde y un sonido. La barra verde baja 30.
- [ ] Apretar N otra vez enseguida: suena el chasquido y no pasa nada (6 s de recarga).
- [ ] Con un lobo domesticado y un aldeano al lado: la Repulsión no los mueve.
- [ ] Montado en un cerdo con montura, un strider o un caballo, apretar N: la montura no recibe daño ni sale empujada; los mobs cercanos, sí.
- [ ] Con la esencia en 20 (`essence set 20`), apretar N: chasquido, no pasa nada.
- [ ] En modo batalla, en medio de un ataque con espada, apretar N: suena el chasquido, no empuja ni gasta esencia. Al terminar el ataque, sí funciona.
- [ ] Matar a un zombi con la Repulsión: el mensaje de muerte en el chat se lee bien (no muestra una clave como `death.attack.doomforge...`).

## 3. Descarga arcana (Tarea 5)

- [ ] Tocar V mirando a un zombi a 10 bloques: sale un proyectil verde recto, sin caer, y le hace daño (unos 5). La barra baja 15.
- [ ] Mantener V un segundo: aparece y crece el círculo verde en la mano; al soltar, el disparo hace más daño (unos 12) y cuesta 35.
- [ ] Mantener V más de 3 segundos: se cancela con un chasquido y la esencia no baja.
- [ ] Con unos 30 de esencia, mantener V más de 1 s y soltar: el círculo deja de crecer antes de llenarse y al soltar sale la Descarga (no el chasquido). Con menos de 15, V falla.
- [ ] **A quemarropa:** deja que un zombi te esté pegando y toca V apuntándole. Recibe el golpe (partículas verdes, pierde vida); no sale un proyectil por detrás de él. Repite con carga completa.
- [ ] Disparar a una pared: el proyectil desaparece con partículas y no rompe nada.
- [ ] Disparar al cielo: desaparece a unos 40 bloques.
- [ ] Disparar seguido: como máximo dos disparos por segundo.
- [ ] **Cámara de Epic Fight:** en tercera persona y modo batalla, disparar hacia donde apunta la cámara. Anota si a veces sale hacia el frente del personaje en vez de hacia la cámara (si pasa, se sube `aimToleranceDegrees` en la configuración).
- [ ] (Opcional, si tienes un mundo en el End) una Descarga contra el dragón le hace daño.

## 4. Égida (Tarea 6)

- [ ] Un esqueleto a unos 8 a 10 bloques, de frente. Apretar B justo cuando dispara: aparece el arco verde y la flecha rebota hacia él (a media velocidad; desde más lejos puede caer antes de llegar). Si lo mata, el chat dice que lo mataste tú.
- [ ] La flecha devuelta que cae al suelo **no** se puede recoger (las flechas de esqueleto nunca se recogen).
- [ ] Un zombi de frente, pegado a ti: con la Égida arriba no hace daño y suena el escudo agudo. De espaldas al zombi, sí hace daño.
- [ ] Con la Égida arriba, atacar con la espada en modo batalla: sigue bloqueando mientras dura el ataque.
- [ ] Caer desde 10 bloques con la Égida arriba: el daño de caída entra igual.
- [ ] Un creeper que explota de frente con la Égida arriba: el daño de la explosión entra.
- [ ] Una bruja te lanza una poción de daño de frente: la poción desaparece con la señal de bloqueo, sin volver hacia la bruja y sin salpicarte (D-041, D-044).
- [ ] Un invocador a unos 10 bloques lanza su fila de colmillos mientras lo miras con la Égida arriba: los mordiscos se bloquean. De espaldas, te hacen daño (D-043).
- [ ] Apretar B dos veces seguidas: la segunda suena a chasquido (4 s de recarga).
- [ ] Una Descarga con la Égida arriba sale normal y no rebota en tu propia Égida.

## 5. Barras del HUD (revisión final)

La barra de estamina de la Etapa 1 también subió unos píxeles.

- [ ] Gasta esencia y cambia de casilla en la barra rápida: el nombre del objeto se ve entero, debajo de la barra verde.
- [ ] Con armadura, come una manzana dorada (dos filas de corazones): las barras verde y azul suben y quedan por encima, sin taparla.
- [ ] Bajo el agua (burbujas) y montado a caballo (corazones del caballo): las barras quedan por encima.
- [ ] En modo batalla, la barra de estamina propia de Epic Fight (abajo a la derecha) no choca con la verde.
- [ ] Anota si un mensaje breve sobre la barra rápida (por ejemplo "Pulsa Mayús para desmontar") queda tapado por las barras mientras se muestra.

## 6. Matriz (Tarea 7)

Cada hechizo en las cuatro combinaciones. Marca cada celda.

| Hechizo | Normal, 1.ª persona | Normal, 3.ª persona | Batalla, 1.ª persona | Batalla, 3.ª persona |
|---|---|---|---|---|
| Descarga tocada | [ ] | [ ] | [ ] | [ ] |
| Descarga cargada | [ ] | [ ] | [ ] | [ ] |
| Égida | [ ] | [ ] | [ ] | [ ] |
| Repulsión | [ ] | [ ] | [ ] | [ ] |

## 7. Convivencia con la Etapa 1 (Tarea 7)

- [ ] Lanzar cada hechizo durante un dash y en el aire tras un doble salto: el movimiento no se corta.
- [ ] Lanzar la Repulsión mientras corres: no te detienes.

## 8. Configuración (opcional)

- [ ] En `run/config/doomforge-server.toml`, con `boltSpeed = 0.1`, una Descarga lenta desaparece sola a los pocos segundos (unos 21 s con el alcance por defecto) y no se queda en el mundo.

## Decisiones que el dueño debe revisar

Tomadas por el asistente durante la construcción; están en `decisions.md`, marcadas "pendiente de ver por el dueño":

- **D-041:** la Égida bloquea la magia de vainilla que tiene origen (pociones de bruja, colmillos, rayo de guardián), aunque vainilla la marque como "ignora escudos". El estallido sónico del Warden sigue sin bloquearse.
- **D-042:** las pruebas en el juego se juntaron en esta lista, al final, en vez de una pausa por tarea.
- **D-043:** la dirección del golpe se mide entre los centros de los cuerpos; el origen es el proyectil o, si no hay, quien causa el daño.
- **D-044:** las flechas y tridentes devueltos conservan si se pueden recoger; las cañas de pescar y las perlas de ender no se desvían; las pociones arrojadizas, la saliva de llama y las balas de shulker se destruyen.

Preguntas abiertas: ¿la Repulsión debe empujar a otros jugadores aunque el PvP esté desactivado? ¿Está bien que la Descarga dañe al dragón del End?
