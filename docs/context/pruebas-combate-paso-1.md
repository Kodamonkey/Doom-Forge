# Pruebas en el juego del combate propio, paso 1

Lista para el dueño. Junta los pasos **[Persona]** de las Tareas 4 y 5 del plan `docs/superpowers/plans/2026-12-21-combate-propio-paso-1.md`. Las de las Tareas 6 y 7 (animaciones) y la matriz final se agregan cuando estén hechas.

**Todavía no hay animación.** El personaje no mueve el brazo al pegar. El golpe se reconoce por el sonido del tajo, la partícula blanca y el daño.

**Cómo:** `.\gradlew runClient`, un mundo nuevo en supervivencia con trucos activados. Para generar mobs, pasa a creativo, usa huevos de generación y vuelve con `/gamemode survival`. Marca cada casilla; si algo falla, anota qué hiciste y qué viste.

**Ojo con las pruebas de la Parte 2a:** las de `pruebas-etapa-2a.md` que piden modo batalla solo se pueden hacer con `combatEnabled = false` (sección 7).

## 1. Epic Fight callado (Tarea 4)

- [ ] Apretar R varias veces: no pasa nada. Ni modo batalla, ni barras de Epic Fight, ni cambio de cámara.
- [ ] Con una espada en la mano y en tercera persona (F5): se ve el Steve de Minecraft y la cámara de Minecraft.
- [ ] El dash y los hechizos funcionan como antes. La barra de estamina aparece cuando no está llena.

## 2. El combo (Tarea 5)

- [ ] Con una espada de hierro, clic repetido contra un zombi: tres tajos seguidos, el tercero más lento, y empuja más.
- [ ] Pegar caminando, corriendo y saltando: el personaje no se frena.
- [ ] Un clic durante un golpe sale apenas termina ese golpe.
- [ ] Hacer clic sin parar no acelera el combo.
- [ ] Después de más de medio segundo sin pegar, el combo vuelve al primer golpe.
- [ ] En creativo funciona igual, también apuntando al pasto o a una flor (ahí pega, no los rompe).

## 3. Cortar un golpe

- [ ] Dash a mitad de un golpe: el dash sale y el golpe no hace daño si todavía no había pegado.
- [ ] Repulsión (N) a mitad de un golpe: lo mismo.
- [ ] Con V mantenida (cargando la Descarga), el clic no pega.
- [ ] Mantener V y abrir el inventario para cancelar la carga; cerrarlo y hacer clic: la espada pega enseguida.
- [ ] Cambiar de casilla a mitad de un golpe y volver a la espada: el siguiente golpe espera un momento (D-047). Anota si se siente mal.

## 4. A quién le pega

- [ ] Con varios zombis delante, el que está en la mira recibe más daño que los de al lado.
- [ ] Un lobo tuyo o un aldeano al lado no recibe daño de los tajos, tampoco si pegas al aire (D-048).
- [ ] Apuntando a una vaca, recibe el golpe completo.

## 5. Lo que la espada sigue haciendo como en Minecraft

- [ ] No pica piedra: ni grieta ni bloque roto. Con un pico se pica normal.
- [ ] Sí rompe telaraña, bambú, pasto y flores.
- [ ] Con la espada en la mano se abren puertas y cofres (clic derecho).
- [ ] Contra el dragón del End, si llegas a probarlo: apuntándole, la espada le pega como en Minecraft, sin combo.
- [ ] Con pan en la otra mano se come.
- [ ] Rompe un marco y un soporte de armadura.

## 6. Encantamientos y desgaste

- [ ] Filo, Aspecto ígneo y Retroceso funcionan.
- [ ] Cada golpe que conecta gasta 1 de durabilidad (`F3+H` la muestra). Un golpe al aire no gasta.

## 7. El interruptor

- [ ] Salir del mundo, abrir `run/config/doomforge-server.toml` y, en la sección `[combat]`, poner `combatEnabled = false`. Volver a entrar: la espada pega como en Minecraft, y la R vuelve a poner el modo batalla de Epic Fight, con su modelo y su cámara.
- [ ] Volver a ponerlo en `true`.

## Lo que ya comprobó un agente

El 2026-12-24, con un jugador simulado en el servidor de desarrollo y una espada de hierro. No hace falta repetirlo; lo que falta es verlo y sentirlo:
- los tres golpes quitan 4,5, 4,5 y 6,6, aunque caigan cada 8 ticks;
- el objetivo de al lado recibe la mitad;
- el aldeano, el lobo propio y la vaca que no están en la mira no reciben daño;
- Filo, Aspecto ígneo, Retroceso y la durabilidad;
- un dash en el mismo instante que el clic corta el golpe y conserva su invulnerabilidad;
- después de cancelar una carga, el siguiente clic pega;
- un tajo al aire al lado del dragón no le hace daño.
