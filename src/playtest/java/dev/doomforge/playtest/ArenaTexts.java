package dev.doomforge.playtest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * What the arena says to whoever plays it, in Spanish, for the owner of the project. A word between braces is a key
 * binding: the player reads the key they have it on.
 */
final class ArenaTexts {
    private static final int QUESTIONS_PER_PAGE = 2;
    private static final List<String> QUESTIONS = List.of(
            "1. ¿Quieres otra ronda?",
            "2. ¿Tu cuerpo hizo siempre lo que pediste?",
            "3. ¿«Ahora» se siente más ágil que «antes»?",
            "4. ¿Rodar y dash se distinguen en las manos?",
            "5. ¿Mayús para rodar sale natural?",
            "6. ¿Levantar sale solo cuando quieres?",
            "7. ¿En el aire te sientes sostenido y no flotando?",
            "8. ¿Notas el compás sin pensar en él?",
            "9. ¿El parry justo se oye y se ve distinto?",
            "10. ¿El crítico tras el parry es el mejor momento?",
            "11. ¿La pausa al golpear da fuerza y no tirón? ¿Con cuál de las tres te quedas?",
            "12. ¿Acabas sin mareo, en primera y en tercera persona?",
            "13. ¿Lanzaste sin dejar de moverte?");

    private ArenaTexts() {
    }

    /** What to try in this station. Before, only what today's combat has. */
    static Component board(ArenaStation station, boolean now) {
        MutableComponent text = Component.literal(station.title.toUpperCase() + " · ").withStyle(ChatFormatting.BOLD)
                .append(Component.literal(now ? "AHORA" : "ANTES").withStyle(now ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        for (String line : lines(station, now)) {
            text.append(Component.literal("\n").withStyle(s -> s.withBold(false)).append(withKeys(line)));
        }
        return text;
    }

    private static List<String> lines(ArenaStation station, boolean now) {
        return switch (station) {
            case EMPTY -> now ? List.of(
                    "{key.doomforge.dash} con dirección: dash",
                    "Golpea ({key.attack}) y {key.sneak} con dirección: ruedas",
                    "Corriendo, mantén {key.doomforge.quick_1} y suelta: Descarga. {key.doomforge.quick_2}: Repulsión",
                    "Detrás de ti está el panel: un botón por estación") : List.of(
                    "{key.doomforge.dash} con dirección: dash",
                    "Corriendo, mantén {key.doomforge.arcane_bolt} y suelta: Descarga. {key.doomforge.repulsion}: Repulsión",
                    "Detrás de ti está el panel: un botón por estación");
            case POST -> now ? List.of(
                    "{key.attack}, y otra vez cuando brille el filo: a compás",
                    "{key.doomforge.dash} y {key.attack}: golpe de dash",
                    "Golpea, {key.sneak} con dirección y {key.attack}: golpe de rodar",
                    "Tres aciertos y mantén {key.attack}: crítico",
                    "Sobre la barra: ticks entre golpes, compás y postura") : List.of(
                    "{key.attack} tres veces: la serie de hoy",
                    "Tres aciertos y mantén {key.attack}: crítico",
                    "Sobre la barra: ticks entre golpes y postura");
            case MASTER -> now ? List.of(
                    "Repite estos cuatro ataques y descansa entre ellos",
                    "1. Verde: {key.use} al llegar el golpe; luego {key.attack}: crítico",
                    "2. Tajo alto: {key.sneak} con dirección y pasas por debajo",
                    "3. Rojo: no se para. {key.doomforge.dash} en el último momento",
                    "4. Tres tajos: para el primero y se corta la serie") : List.of(
                    "Repite estos cuatro ataques y descansa entre ellos",
                    "1. Verde: {key.use} al llegar el golpe; luego mantén {key.attack}: crítico",
                    "2. Tajo suelto: {key.use} al llegar el golpe",
                    "3. Rojo: no se para. {key.doomforge.dash} en el último momento",
                    "4. Tres tajos: para el primero y se corta la serie");
            case ZOMBIES -> now ? List.of(
                    "Haz lo que quieras, pero no te quedes quieto",
                    "Golpe, golpe, {key.doomforge.dash}, golpe: la serie sigue donde iba",
                    "{key.doomforge.quick_2}: Repulsión, los aparta a todos") : List.of(
                    "Haz lo que quieras, pero no te quedes quieto",
                    "{key.doomforge.repulsion}: Repulsión, los aparta a todos");
            case KNIGHT -> List.of(
                    "Cubre, esquiva y castiga",
                    "Una ronda con ANTES y otra con AHORA: primera palanca del panel",
                    "Al acabar: libro de la ranura 9 y {key.use}. Son trece preguntas");
            case AIR -> now ? List.of(
                    "{key.attack} a un zombi y enseguida {key.jump}: lo levantas",
                    "Con {key.jump} pulsado subes tú también. Arriba, {key.attack} dos veces",
                    "Tras el segundo, mantén {key.attack}: azote",
                    "Cae de la plataforma y pulsa {key.sneak} justo antes del suelo: ruedas",
                    "Si pulsas {key.jump} para saltar, ¿saltas siempre?") : List.of(
                    "Golpea saltando, y cae de la plataforma: lo de hoy",
                    "{key.attack} al caer, mirando hacia abajo: picada");
        };
    }

    static Component panel() {
        return Component.literal("ELIGE ESTACIÓN").withStyle(ChatFormatting.BOLD).append(Component.literal("\n")
                .withStyle(s -> s.withBold(false)).append(withKeys("{key.use} sobre un botón o una palanca")));
    }

    static Component mode(boolean now) {
        return Component.literal(now ? "AHORA: el combate nuevo" : "ANTES: el combate de hoy");
    }

    static Component pause(int times) {
        return Component.literal("Pausa al golpear: " + switch (times) {
            case 0 -> "ninguna";
            case 1 -> "normal";
            default -> "doble";
        });
    }

    static Component beaten() {
        return Component.literal("¡Vencido! Otra ronda: el panel está detrás del punto de salida");
    }

    static WrittenBookContent questions() {
        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(page("Trece preguntas\n\nContesta sí o no a cada una, con su número.\n\nSi 1, 2, 3 y 10 son sí, se sigue."));
        for (int i = 0; i < QUESTIONS.size(); i += QUESTIONS_PER_PAGE) {
            pages.add(page(String.join("\n\n\n", QUESTIONS.subList(i, Math.min(QUESTIONS.size(), i + QUESTIONS_PER_PAGE)))));
        }
        return new WrittenBookContent(Filterable.passThrough("Trece preguntas"), "DoomForge", 0, pages, true);
    }

    private static Filterable<Component> page(String text) {
        return Filterable.passThrough(Component.literal(text));
    }

    private static Component withKeys(String line) {
        MutableComponent text = Component.empty();
        String[] parts = line.split("[{}]");
        for (int i = 0; i < parts.length; i++) {
            text.append(i % 2 == 0 ? Component.literal(parts[i])
                    : Component.keybind(parts[i]).withStyle(ChatFormatting.YELLOW));
        }
        return text;
    }
}
