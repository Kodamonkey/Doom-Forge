package dev.doomforge.playtest.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The game refuses to play anything while a scene lacks its tags, and never hears of a file nobody added to the list.
 * This says so without opening it. It reads the sources: the scenes themselves need Minecraft.
 */
class SceneFilesTest {
    private static final Path FOLDER = Path.of("src", "playtest", "java", "dev", "doomforge", "playtest");
    private static final String GIVES_SCENES = "List<Scene> all()";
    private static final Pattern OF_ALL = Pattern.compile("Scene\\.tagged\\(\\s*\"([^\"]*)\",\\s*\"([^\"]*)\"");
    private static final Pattern OF_ONE = Pattern.compile("\\.tags\\(((?:\\s*\"[^\"]*\"\\s*,?)+)\\)");

    /** @param player the source of Playtest, which lists the files */
    private static List<String> faults(String file, String source, String player) {
        List<String> faults = new ArrayList<>();
        Matcher one = OF_ONE.matcher(source);
        int tagged = 0;
        while (one.find()) {
            tagged++;
            add(faults, file, one.group(1).replaceAll("[\"\\s]", "").split(","));
        }
        if (source.contains(GIVES_SCENES)) {
            Matcher all = OF_ALL.matcher(source);
            boolean found = false;
            while (all.find()) {
                found = true;
                List<String> missing = add(faults, file, all.group(1), all.group(2)).missing();
                if (!missing.isEmpty()) {
                    faults.add(file + " lacks " + missing);
                }
            }
            if (!found) {
                faults.add(file + " does not end its all() with Scene.tagged(system, chapter, scenes)");
            }
            if (!player.contains("new " + file + "(this).all()")) {
                faults.add(file + " is not in the list of Playtest");
            }
        } else if (source.split("new Scene\\(", -1).length - 1 > tagged) {
            faults.add(file + " has a scene that says nothing of itself, and no all() to say it");
        }
        return faults;
    }

    private static SceneTags add(List<String> faults, String file, String... written) {
        SceneTags tags = new SceneTags();
        try {
            for (String tag : written) {
                tags.add(tag);
            }
        } catch (IllegalArgumentException e) {
            faults.add(file + ": " + e.getMessage());
        }
        return tags;
    }

    @Test
    void everyFileOfScenesIsTaggedAndPlayed() throws IOException {
        String player = Files.readString(FOLDER.resolve("Playtest.java"));
        List<String> faults = new ArrayList<>();
        List<String> files = new ArrayList<>();
        try (Stream<Path> all = Files.list(FOLDER)) {
            for (Path path : all.filter(p -> p.toString().endsWith("Scenes.java")).sorted().toList()) {
                String file = path.getFileName().toString().replace(".java", "");
                files.add(file);
                faults.addAll(faults(file, Files.readString(path), player));
            }
        }
        assertFalse(files.isEmpty());
        assertEquals(List.of(), faults);
    }

    @Test
    void seesWhatIsWrong() {
        String player = "all.addAll(new GoodScenes(this).all());";
        String good = GIVES_SCENES + " { return Scene.tagged(\"altura\", \"c1\", List.of(a().tags(\"red\", \"pair\"))); }";
        assertEquals(List.of(), faults("GoodScenes", good, player));
        assertEquals(List.of("LostScenes is not in the list of Playtest"), faults("LostScenes", good, player));
        assertEquals(1, faults("GoodScenes", GIVES_SCENES + " { return List.of(a()); }", player).size());
        assertEquals(1, faults("GoodScenes", good.replace("\"red\"", "\"rde\""), player).size());
        assertEquals(1, faults("GoodScenes", good.replace("\"red\", \"pair\"", "\"red\", \"core\""), player).size());
        String loose = "Scene open() { return new Scene(\"a\").tags(\"mundo\", \"c0\"); }";
        assertEquals(List.of(), faults("LooseScenes", loose, player));
        assertEquals(1, faults("LooseScenes", loose + " Scene other() { return new Scene(\"b\"); }", player).size());
        assertEquals(List.of("GoodScenes lacks [a chapter]"), faults("GoodScenes", good.replace("\"c1\"", "\"pair\""), player));
    }
}
