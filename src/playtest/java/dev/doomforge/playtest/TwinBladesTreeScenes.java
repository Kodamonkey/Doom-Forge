package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.deep.DeepAttachments;
import dev.doomforge.murk.MurkWorld;
import dev.doomforge.path.PlayerPath;
import dev.doomforge.path.core.Hint;
import dev.doomforge.path.core.KnownPlaces;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.client.ProgressKeys;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.net.ForgeRequestPayload;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.lwjgl.glfw.GLFW;

/** The twin blades branch in the tree, and the embers that pay for it. */
final class TwinBladesTreeScenes {
    private static final List<Ability> BRANCH = List.of(Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS,
            Ability.COUNTER_EDGE, Ability.EDGE_STORM);
    /** The arrows that go from nothing chosen to the first of the branch, and from each to the next. */
    private static final int[][] ROAD = {{GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_UP}, {GLFW.GLFW_KEY_UP}, {GLFW.GLFW_KEY_LEFT},
            {GLFW.GLFW_KEY_UP}, {GLFW.GLFW_KEY_LEFT}};
    /** Half a rhombus, in the units of the tree. */
    private static final int REACH = 17;

    private final Playtest t;
    /** How high the bottom bar is. */
    private static final int BAR = 22;
    private final ProgressScenes forge;

    TwinBladesTreeScenes(Playtest t) {
        this.t = t;
        forge = new ProgressScenes(t);
    }

    List<Scene> all() {
        return Scene.tagged("poder", "c0", List.of(sizes(), texts("en_us"), texts("es_es"), mouse(), keys(), hint(), vhal(), oldState()));
    }

    // ---- What the scenes share

    /** Nothing chosen, as with the pointer out of the tree. */
    private void away() {
        t.point(1, t.mc.getWindow().getGuiScaledHeight() / 2.0);
    }

    private void walk(int to) {
        for (int key : ROAD[to]) {
            forge.stroke(key);
        }
    }

    /** The whole of it is in the window, below the header. */
    private boolean seen(Ability ability) {
        int[] at = forge.screen().place(ability);
        var window = t.mc.getWindow();
        return at[0] >= REACH && at[0] <= window.getGuiScaledWidth() - REACH && at[1] >= REACH + 20
                && at[1] <= window.getGuiScaledHeight() - REACH;
    }

    /** The two nodes whose rhombuses cover each other, if any do. */
    private String covered() {
        List<Ability> all = List.of(Ability.values());
        for (Ability a : all) {
            for (Ability b : all.subList(a.ordinal() + 1, all.size())) {
                int[] p = forge.screen().place(a);
                int[] q = forge.screen().place(b);
                if (Math.abs(p[0] - q[0]) + Math.abs(p[1] - q[1]) < 2 * REACH - 3) {
                    return a + " and " + b;
                }
            }
        }
        return "";
    }

    // ---- The tree

    /** The smallest window Minecraft allows, the usual one and a large one: as it opens, and with the end of the branch chosen. */
    private Scene sizes() {
        int[][] windows = {{640, 480, 2}, {854, 480, 2}, {1600, 900, 2}};
        Scene scene = forge.atForge("twin-tree-sizes").at(-10, () -> {
            forge.embers(12);
            t.knowOnly(Ability.DOUBLE_JUMP, Ability.BOLT, Ability.DOUBLE_EDGE, Ability.WIND_BLADE);
        });
        for (int i = 0; i < windows.length; i++) {
            int[] w = windows[i];
            String name = w[0] + "x" + w[1];
            int from = 2 + i * 40;
            scene.at(from, () -> t.mc.getWindow().setWindowed(w[0], w[1])).at(from + 4, () -> {
                t.interfaceScale(w[2]);
                away();
            }).at(from + 12, () -> {
                t.check("no node covers another at " + name, covered().isEmpty(), covered());
                t.shot(name + "-opens");
            }).at(from + 14, () -> {
                for (int step = 0; step < BRANCH.size(); step++) {
                    walk(step);
                }
            }).at(from + 24, () -> {
                t.check("the whole branch in sight at " + name, BRANCH.stream().allMatch(this::seen),
                        BRANCH.stream().filter(a -> !seen(a)).toList());
                t.shot(name + "-branch");
            });
        }
        return scene.at(122, () -> {
            t.mc.getWindow().setWindowed(854, 480);
            forge.close();
        }).at(128, () -> { });
    }

    /** What each of the five says, in the smallest window. */
    private Scene texts(String language) {
        Scene scene = forge.atForge("twin-tree-" + language).at(-10, () -> {
            forge.language(language);
            t.knowOnly(Ability.DOUBLE_EDGE);
            forge.embers(3);
        }).at(0, () -> t.mc.getWindow().setWindowed(640, 480)).at(6, this::away);
        for (int i = 0; i < BRANCH.size(); i++) {
            int step = i;
            scene.at(10 + i * 8, () -> walk(step)).at(15 + i * 8, () -> t.shot(BRANCH.get(step).name().toLowerCase(Locale.ROOT)));
        }
        return scene.at(56, () -> {
            forge.language("en_us");
            t.mc.getWindow().setWindowed(854, 480);
            forge.close();
        }).at(62, () -> { });
    }

    /** From the first ember on, each after the one before. */
    private Scene mouse() {
        Scene scene = forge.atForge("twin-tree-mouse").at(-10, () -> {
            t.knowOnly();
            forge.embers(9);
        }).at(0, () -> {
            for (int i = 0; i < 12 && !seen(Ability.EDGE_STORM); i++) {
                t.mc.screen.mouseScrolled(100, 100, 0, 1);
            }
            t.check("the wheel brings the whole branch", BRANCH.stream().allMatch(this::seen), "");
            forge.click(Ability.WIND_BLADE);
        }).at(16, () -> {
            forge.unclick();
            t.check("not the second before the first", !forge.knows(Ability.WIND_BLADE), "");
            forge.ask(ForgeRequestPayload.Action.LEARN, Ability.EDGE_STORM.ordinal());
        }).at(20, () -> t.check("nor by asking the server", !forge.knows(Ability.EDGE_STORM) && forge.embersLeft() == 9,
                forge.embersLeft()));
        // The answer to that one is read in the bar, and goes away with the next one that is pressed.
        scene.at(18, () -> t.shot("refused")).at(21, () -> {
            t.develop();
            t.check("a refusal is said in the bottom bar", complaint("refused")[1] > 0, complaint("refused")[1]);
            t.check("and covers nothing of the page", complaint("refused")[0] == 0, complaint("refused")[0]);
        }).at(24, () -> t.shot("next")).at(34, () -> {
            t.develop();
            t.check("it is gone with the next press", complaint("next")[0] + complaint("next")[1] == 0, complaint("next")[0]);
        });
        int[] left = {8, 7, 5, 3, 0};
        for (int i = 0; i < BRANCH.size(); i++) {
            Ability ability = BRANCH.get(i);
            int after = left[i];
            scene.at(22 + i * 20, () -> forge.click(ability)).at(37 + i * 20, () -> {
                forge.unclick();
                t.check("holding it learns " + ability, forge.knows(ability) && forge.embersLeft() == after, forge.embersLeft());
            });
        }
        return scene.shots(t, 28, 40, 88, 108, 126).at(130, forge::close);
    }

    /** Points of the edge of its box above the bottom bar, and in it. */
    private int[] complaint(String name) {
        try {
            var image = javax.imageio.ImageIO.read(t.picture(name).toFile());
            int bar = image.getHeight() - (int) (BAR * t.mc.getWindow().getGuiScale());
            int[] found = new int[2];
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    int c = image.getRGB(x, y);
                    if (Math.abs((c >> 16 & 255) - 0xB2) < 4 && Math.abs((c >> 8 & 255) - 0x3A) < 4 && Math.abs((c & 255) - 0x1E) < 4) {
                        found[y < bar ? 0 : 1]++;
                    }
                }
            }
            return found;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The same without a mouse, in a window where the end of the branch has to be brought into sight. */
    private Scene keys() {
        Scene scene = forge.atForge("twin-tree-keys").at(-10, () -> {
            t.knowOnly();
            forge.embers(9);
        }).at(-2, () -> t.mc.getWindow().setWindowed(640, 480)).at(4, this::away);
        for (int i = 0; i < BRANCH.size(); i++) {
            int step = i;
            Ability ability = BRANCH.get(i);
            scene.at(8 + i * 20, () -> {
                walk(step);
                t.check("the arrows bring it into sight: " + ability, seen(ability), "");
                forge.hold(GLFW.GLFW_KEY_ENTER);
            }).at(23 + i * 20, () -> {
                forge.letGo(GLFW.GLFW_KEY_ENTER);
                t.check("and enter learns it", forge.knows(ability), "");
            });
        }
        return scene.shots(t, 14, 74, 106).at(110, () -> {
            t.check("nine embers in all", forge.embersLeft() == 0, forge.embersLeft());
            t.mc.getWindow().setWindowed(854, 480);
            forge.close();
        }).at(116, () -> { });
    }

    /** The keys, told once: with the first form, not with what is always active. */
    private Scene hint() {
        return forge.atForge("twin-tree-hint").at(-10, () -> {
            t.knowOnly();
            forge.embers(4);
            t.server(p -> {
                PlayerPath path = new PlayerPath(KnownPlaces.NONE, Set.of());
                for (Hint hint : Hint.values()) {
                    path = hint == Hint.FORMS ? path : path.with(hint);
                }
                return p.setData(PlayerPath.DATA, path);
            });
        }).at(0, () -> forge.ask(ForgeRequestPayload.Action.LEARN, Ability.DOUBLE_EDGE.ordinal())).at(4, () -> t.check(
                "nothing to say of what is always active", forge.knows(Ability.DOUBLE_EDGE) && !told(), ""))
                .at(5, () -> forge.ask(ForgeRequestPayload.Action.LEARN, Ability.WIND_BLADE.ordinal())).at(9, () -> {
                    t.check("the first form tells its keys", forge.knows(Ability.WIND_BLADE) && told(), "");
                    forge.close();
                }).shots(t, 40);
    }

    private boolean told() {
        return t.server(p -> PlayerPath.of(p).told().contains(Hint.FORMS));
    }

    // ---- The embers of the last smith

    /** For everybody who stands in the hall when he falls. */
    private Scene vhal() {
        FakePlayer[] other = new FakePlayer[1];
        return new DeepScenes(t).beaten("twin-vhal-embers").at(230, () -> t.knowOnly()).at(237, () -> t.server(p -> {
            other[0] = new FakePlayer(p.serverLevel(), new GameProfile(UUID.randomUUID(), "beside"));
            other[0].setPos(p.position().add(new Vec3(2, 0, 0)));
            p.serverLevel().addNewPlayer(other[0]);
            t.check("none before", forge.embersLeft() == 0, forge.embersLeft());
            return null;
        })).at(246, () -> {
            t.check("nine for who struck him down", forge.embersLeft() == 9, forge.embersLeft());
            t.check("and nine for who was beside", t.server(p -> ProgressAttachments.of(other[0]).state().embers()) == 9,
                    t.server(p -> ProgressAttachments.of(other[0]).state().embers()));
            t.check("the client knows", ProgressAttachments.of(t.player()).state().embers() == 9, "");
        }).shots(t, 256, 280).until(284, "they are told once his end is over", 900, t::news).at(296, () -> t.shot("told")).at(298, () -> t.server(p -> {
            other[0].serverLevel().removePlayerImmediately(other[0], Entity.RemovalReason.DISCARDED);
            MurkWorld.reset(p.server);
            return null;
        }));
    }

    /** Everything that could be learnt before the branch, and Vhal beaten twice when he gave nothing. */
    private Scene oldState() {
        List<Ability> old = List.of(Ability.values()).subList(0, Ability.DOUBLE_EDGE.ordinal());
        return new Scene("twin-old-state").at(-10, () -> {
            forge.change(progress -> {
                for (EmberSource source : EmberSource.values()) {
                    for (int i = 0; i < source.times() && source != EmberSource.VHAL; i++) {
                        progress.state().award(source);
                    }
                }
                progress.state().setKnown(old);
            });
            t.server(p -> {
                CompoundTag won = new CompoundTag();
                won.putInt("victories", 2);
                return p.setData(DeepAttachments.DEEDS, DeepAttachments.read(won));
            });
        }).at(0, () -> {
            String saved = t.server(p -> p.saveWithoutId(new CompoundTag()).toString());
            t.check("saved as before the branch", saved.contains("DEEP_FLASK") && !saved.contains("DOUBLE_EDGE")
                    && !saved.contains("VHAL"), "");
            t.check("three embers left", forge.embersLeft() == 3, forge.embersLeft());
        }).at(2, t::leaveAndComeBack).at(20, () -> {
            t.check("nothing learnt is lost", old.stream().allMatch(forge::knows), "");
            t.check("nothing new is learnt", BRANCH.stream().noneMatch(forge::knows), "");
            t.check("and the nine of Vhal are there", forge.embersLeft() == 12, forge.embersLeft());
        }).shots(t, 30).at(32, () -> t.tap(ProgressKeys.TREE)).shots(t, 44).at(46, forge::close)
                .at(48, t::leaveAndComeBack).at(66, () -> t.check("given once, however many times they join",
                        forge.embersLeft() == 12, forge.embersLeft()));
    }
}
