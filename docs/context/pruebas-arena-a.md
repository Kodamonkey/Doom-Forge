# Pruebas en el juego: la arena, Hojas gemelas y la guía

Un agente jugó y midió todo lo que se puede medir (D-049). Aquí está solo lo que juzgas tú. **La arena va primero:** la historia de la saga no se construye hasta saber si este combate da ganas de repetir.

## 1. La arena (unos 15 minutos)

```powershell
.\gradlew runArena
```

Se abre una sala con una espada. Usa tus teclas de siempre. Los carteles dicen qué probar.

- Detrás de ti está el panel: cinco botones eligen la estación. Una palanca cambia entre **antes** (el combate de hoy) y **ahora** (el nuevo). Otras dos cambian la pausa al golpear.
- Orden: Vacía, Poste, Maestro, Tres zombis, Caballero. Con el Caballero, haz una ronda con "antes" y otra con "ahora".
- Al acabar, abre el libro de la ranura 9: son once preguntas de sí o no. Contesta con el número.

**Se sigue si 1, 2, 3 y 10 son sí.**

Mira además:

- [ ] ¿La embestida del Caballero (2,5 bloques) se siente justa?
- [ ] ¿Rodar cuesta lo que debe?
- [ ] El Caballero corre hacia quien lanza magia de lejos. ¿Molesta o gusta?
- [ ] Dos trucos siguen siendo fuertes en la simulación: dash sin parar de golpear (gana el 62 %) y mandoble detrás de la guardia (44 %). ¿Los usarías siempre?

## 2. Hojas gemelas

La arena solo trae espada. Para probarlas:

```powershell
.\gradlew runClient
```

Crea un mundo **nuevo en creativo**, saca del inventario las **Dagas de vesperita**, pulsa **K** y elige **Tener todas**. Pasa a supervivencia (`/gamemode survival`) para que te peguen.

Todo sale del mismo gesto: mantén la guardia y pega.

| Situación | Sale |
|---|---|
| Enemigo lejos | Hoja de viento |
| Enemigo cerca | Cruz de acero |
| Justo después de un parry o de esquivar | Contrafilo |
| Racha llena y enemigo cerca | Tormenta de filos |

- [ ] ¿Se siente rápido? ¿Cubrirse y pegar sale natural?
- [ ] ¿El giro de la vista en el Contrafilo marea?
- [ ] ¿Está bien que te puedan herir durante la Tormenta?
- [ ] ¿Gustan los sonidos y el nombre?

## 3. La guía

Tecla **K**, pestaña **Guía**.

- [ ] ¿Se entiende a la primera, como si nunca hubieras jugado?
- [ ] ¿Sobra algo? Controles y Materiales son los más largos.

## Decisiones que quedan

- Un dash en el aire que acaba contra una pared mete la cabeza en los ladrillos dos ticks, visto en tercera persona. Al rodar contra un muro pasa algo parecido. ¿Se deja o se cambia la pose?
- El Arcanista que vaga por el mundo retrocede mientras pelea. Si así se aleja 40 bloques de donde empezó, abandona y se cura entero, aunque tú no hayas huido. ¿Que se cure solo si huyes tú, o que no pueda alejarse tanto?
