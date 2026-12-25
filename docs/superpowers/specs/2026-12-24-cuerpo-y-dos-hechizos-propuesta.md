# Propuesta: un cuerpo que se mueve como una persona, y dos hechizos

- **Fecha:** 2026-12-24
- **Estado:** aprobada completa por el dueño el 2026-12-24 (D-051). La reemplaza el diseño `2026-12-24-cuerpo-hechizos-equipo-design.md`; este archivo queda como registro.
- **Qué pidió el dueño (2026-12-24):** que Steve se articule más y se animen las habilidades, pensando en cómo se mueve una persona; y dos hechizos inspirados en un personaje de anime y en un video, con el gesto de la mano. Se toma la idea. El nombre, los símbolos y las frases del personaje no se usan (regla 8).

## 1. El cuerpo

**Hoy:** solo se animan los tres tajos, de la cintura para arriba. Cada brazo y cada pierna de Steve es una sola pieza.

**Propuesta:**
- **Codos y rodillas.** Partir cada brazo y cada pierna en dos piezas que se doblan, con la misma skin del jugador. La armadura y el arma en la mano siguen el doblez. Debería poder hacerse sin mixins, porque el modelo del jugador ya es nuestro (`AnimatedPlayerModel`); **sin comprobar**, y es lo primero que hay que ensayar.
- **Reglas de movimiento para toda animación:**
  1. anticipación: el cuerpo se carga hacia el lado contrario antes de actuar;
  2. el golpe nace en la cadera, sigue en los hombros y termina en la mano, cada parte un instante después de la anterior;
  3. recuperación: el peso sigue de largo y vuelve;
  4. los pies sostienen: un paso o una flexión, no un cuerpo flotando.
- **La respuesta no se retrasa.** La anticipación dura 1 o 2 ticks, y el momento del impacto no cambia.

| Acción | Movimiento |
|---|---|
| Tres tajos | Se rehacen con cadera, codo y paso adelante |
| Dash | Cuerpo inclinado hacia donde va, rodillas dobladas, frenada al salir |
| Doble salto | Rodillas al pecho, brazos que empujan hacia abajo, cuerpo que se estira |
| Caída fuerte | Rodillas que absorben el golpe |
| Descarga (V) | Brazo atrás mientras carga, palma al frente al soltar, retroceso del hombro |
| Égida (B) | Antebrazo cruzado al frente y pie atrás |
| Repulsión (N) | Se encoge y abre los brazos de golpe |

## 2. Los dos hechizos

Nombres provisionales. Los números son un punto de partida y van a la configuración.

**Lejanía** (la barrera). Mientras se mantiene, lo que se acerca por cualquier lado va cada vez más lento y no llega a tocarte: flechas suspendidas en el aire, enemigos que caminan sin alcanzarte. Al soltarla, las flechas caen.
- Gesto: una mano levantada, con dos dedos juntos.
- Costo: 12 de esencia por segundo (unos 8 segundos con la barra llena), para que no te haga intocable.
- La Égida sigue sirviendo: es barata, instantánea y devuelve las flechas.

**Convergencia** (el disparo violeta), siguiendo el video:

| Momento | Lo que se ve |
|---|---|
| Se aprieta la tecla | Se levanta la mano y una luz azul nace en la punta de un dedo |
| Medio segundo | Un segundo dedo en V, con una luz roja |
| Un segundo | Los dedos se juntan y las luces se funden en una esfera violeta |
| Hasta 2 segundos | Un anillo claro se abre alrededor mientras termina de cargar |
| Se suelta | La mano da el golpe y la esfera sale, creciendo; atraviesa a los enemigos |
| Después | Rayos cortos en el camino y la mano abierta |

- Costo: 80 de esencia, 20 segundos de recarga, 30 de daño (la Descarga cargada hace 12).
- Si se suelta antes de fundirse, se cancela y no cuesta nada.
- No rompe bloques, salvo que se encienda en la configuración.

**La mano:** la de Minecraft es un bloque sin dedos. Para estos gestos hace falta una mano propia con dedos, en el mismo estilo de bloques y con los colores de la skin. En primera persona se vería siempre que se lance un hechizo.

## 3. Orden propuesto

1. **Cuerpo articulado**, con los tres tajos y las habilidades de hoy.
2. **Los dos hechizos**, que ya nacen con gesto completo.

Al revés, los gestos de los hechizos se harían dos veces: con el brazo rígido y con el articulado. Las herramientas, armas y armaduras propias son independientes y pueden ir antes o después.
