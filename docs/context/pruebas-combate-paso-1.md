# Pruebas en el juego del combate propio, paso 1

Dos partes: lo que solo puede juzgar el dueño y lo que un agente ya comprobó jugando con `./gradlew runPlaytest` (D-049).

## Para el dueño

**Cómo:** `.\gradlew runClient`, un mundo en supervivencia con trucos activados y una espada de hierro. Unos 10 minutos. Marca cada casilla; si algo no te gusta, anota qué y en qué golpe.

- [ ] **Ritmo:** tres clics seguidos contra un zombi. ¿Los tajos salen cuando los pides? ¿Alguno es lento o rápido?
- [ ] **Se distinguen:** el primero cruza, el segundo vuelve, el tercero cae de arriba. ¿Se ven distintos en primera y en tercera persona (F5)?
- [ ] **Moviéndote:** pega caminando, corriendo y saltando, en las dos vistas. ¿Se siente pegado al movimiento?
- [ ] **Cortar:** un dash (Ctrl izquierdo) en medio de un tajo, en las dos vistas. ¿Responde al instante?
- [ ] **Sonido:** el tajo al aire y el que acierta.
- [ ] **Cambiar de arma** a mitad de un tajo y volver: el siguiente espera un momento (D-047). ¿Molesta?
- [ ] **Tu perro o un aldeano al lado** no reciben el tajo si no les apuntas (D-048). ¿Está bien así?

~~Epic Fight todavía pinta un contorno rojo, una flecha y una barra de vida pequeña sobre el enemigo.~~ Se fueron con Epic Fight (D-063).

## Lo que ya comprobó un agente jugando

Se repite solo con `./gradlew runPlaytest`; cada punto es una escena.

- ~~Epic Fight callado: la R no hace nada; sin su barra, su modelo ni su cámara.~~ Epic Fight ya no está (D-063). Con `combatEnabled = false` la espada pega como en Minecraft, y al reactivarlo vuelve el combo.
- Los tres golpes hacen su daño y gastan 1 de durabilidad cada uno.
- Se ven en primera y tercera persona, con armadura, con la mano izquierda, agachado y caminando de lado, con el cuerpo hacia la mira.
- Un clic durante un golpe se guarda. Tras una pausa el combo vuelve a empezar. Funciona después de morir.
- El lobo propio y el aldeano no reciben daño.
- La espada no pica piedra, corta telaraña y deja abrir puertas. En creativo pega apuntando al pasto.
- Cambiar del pico a la espada deja de picar, y un clic en ese mismo instante cuenta.
- El dash y la Repulsión cortan un golpe sin que haga daño. Una carga cancelada de la Descarga no cuesta nada y la espada pega enseguida.

Con un jugador simulado en el servidor (2026-12-24, código desechable): objetivo secundario con la mitad del daño, Filo, Aspecto ígneo, Retroceso y el dragón del End.

**Sin comprobar por nadie:** cómo se ve el combo de otro jugador en una partida de dos, el pan o el escudo en la otra mano, y romper marcos y soportes de armadura.
