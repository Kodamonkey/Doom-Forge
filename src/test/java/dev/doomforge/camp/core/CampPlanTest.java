package dev.doomforge.camp.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.candle.core.ArcherMind;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Bulk;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Ledge;
import dev.doomforge.mobility.core.LedgeSearch;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.Solids;
import dev.doomforge.ruin.core.Canvas;
import dev.doomforge.ruin.core.Cell;
import dev.doomforge.ruin.core.Climb;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.Mat;
import dev.doomforge.ruin.core.RouteCheck;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.RuinPlan;
import dev.doomforge.ruin.core.Spot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CampPlanTest {
    private static final int SEEDS = 1000;
    private static final int FEWER = 150;
    /** Drawing them is what takes long. */
    private static List<Drawn> few;

    private record Drawn(long seed, RuinPlan ruin, CampPlan camp) {
        Grounds with(Way way) { return new Grounds(ruin.canvas(), ruin.marks(), camp.way(way).own()); }

        String at(Object what) { return "seed " + seed + ", " + what; }
    }

    private static Stream<Drawn> bastions(int many) {
        return LongStream.range(0, many).map(i -> i * 7919).parallel()
                .mapToObj(seed -> new Drawn(seed, RuinPlan.draw(RuinKind.FALLEN_BASTION, seed, 0), CampPlan.of(seed, 0)));
    }

    @BeforeAll
    static void draw() { few = bastions(FEWER).toList(); }

    @AfterAll
    static void forget() { few = null; }

    /** The five posts and the three entrances of a thousand bastions, each with its way to the sergeant that nobody sees. */
    @Test
    void everyBastionHasThreeWaysInAndOneUnseenThroughEach() {
        AtomicInteger proved = new AtomicInteger();
        bastions(SEEDS).forEach(b -> {
            hasPlacesToStand(b);
            for (Way way : Way.values()) {
                List<ShadowRoute.Step> steps = b.camp.way(way).unseen();
                assertFalse(steps.isEmpty(), () -> b.at(way));
                Spot from = b.camp.way(way).from();
                assertEquals(from, new Spot(steps.getFirst().x(), 0, steps.getFirst().z()), () -> b.at(way));
                assertTrue(Math.hypot(from.x(), from.z()) > CampPlan.OUTER + 2, () -> b.at(way + " starts outside"));
                assertTrue(Math.hypot(steps.getLast().x(), steps.getLast().z()) <= 2, () -> b.at(way + " ends at the sergeant"));
                assertTrue(steps.getLast().tick() - steps.getFirst().tick() <= 5 * Round.PERIOD, () -> b.at(way + " takes for ever"));
                walks(b, way, steps);
                unseen(b, way, steps);
            }
            assertTrue(b.camp.proved());
            proved.incrementAndGet();
        });
        assertEquals(SEEDS, proved.get());
    }

    private static void walks(Drawn b, Way way, List<ShadowRoute.Step> steps) {
        Grounds grounds = b.with(way);
        for (int i = 1; i < steps.size(); i++) {
            ShadowRoute.Step from = steps.get(i - 1);
            ShadowRoute.Step to = steps.get(i);
            assertTrue(grounds.stands(to.x(), to.half(), to.z()), () -> b.at(way + " " + to));
            assertTrue(Math.abs(from.x() - to.x()) + Math.abs(from.z() - to.z()) <= 1, () -> b.at(way + " " + to));
            assertTrue(to.half() - from.half() <= Grounds.CLIMBS, () -> b.at(way + " " + to));
            assertTrue(to.tick() - from.tick() >= ShadowRoute.STEP, () -> b.at(way + " " + to));
        }
    }

    /** As they judge in the game, with a look every four ticks: none of them ever begins to doubt. */
    private static void unseen(Drawn b, Way way, List<ShadowRoute.Step> steps) {
        Grounds grounds = b.with(way);
        for (Post post : b.camp.posts()) {
            Awareness knows = new Awareness(false, steps.getFirst().tick());
            for (int i = 1; i < steps.size(); i++) {
                ShadowRoute.Step at = steps.get(i);
                boolean upright = at.half() - steps.get(i - 1).half() > Grounds.JUMPS;
                double chest = at.half() / 2.0 + (upright ? Bulk.chest(1.8, false) : Bulk.chest(1.5, true));
                double share = (upright ? Bulk.Posture.STANDING : Bulk.Posture.CROUCHING).share();
                for (int tick = steps.get(i - 1).tick() + 1; tick <= at.tick(); tick++) {
                    Round.Pose pose = post.round().pose(tick);
                    double dx = at.x() - pose.x();
                    double dy = chest - pose.y() - 1.7;
                    double dz = at.z() - pose.z();
                    double flat = Math.hypot(dx, dz);
                    double angle = Math.toDegrees(Math.atan2(dz, dx) - Math.atan2(pose.lookZ(), pose.lookX()));
                    double apparent = Bulk.apparent(Math.hypot(flat, dy), Bulk.of(share, Bulk.angle(angle),
                            Bulk.height(Math.toDegrees(Math.atan2(dy, flat)))));
                    if ((tick + b.seed) % 4 == 0 && apparent <= Bulk.FARTHEST
                            && grounds.sees(pose.x() + 0.5, pose.y() + 1.7, pose.z() + 0.5, at.x() + 0.5, chest, at.z() + 0.5)) {
                        knows.sees(apparent, 4, tick);
                    }
                    knows.tick(tick);
                    int now = tick;
                    assertEquals(Awareness.State.CALM, knows.state(), () -> b.at(way + " " + at + " is noticed by " + post.duty() + " at " + now));
                }
            }
        }
    }

    /** The other judge of ways: a jump and hands on an edge get up every one of them, with nothing from the tree. */
    @Test
    void aJumpAndTheEdgeAreEnough() {
        few.parallelStream().forEach(b -> {
            for (Way way : Way.values()) {
                Climb climb = new RouteCheck(b.with(way).canvas(), b.camp.way(way).from()).reaches(EnumSet.of(MobilityMove.LEDGE), false);
                List<ShadowRoute.Step> steps = b.camp.way(way).unseen();
                for (int i = 0; i < steps.size(); i++) {
                    ShadowRoute.Step at = steps.get(i);
                    if (i > 0 && steps.get(i - 1).half() - at.half() > Grounds.DROPS) {
                        break; // From here on it is straw, which that one knows nothing of.
                    }
                    assertTrue(climb.arrives(at.x(), at.half(), at.z()), () -> b.at(way + " " + at));
                }
            }
        });
    }

    /** As in the game: at some moment of a jump the hands find that very edge, with the boxes and the stairs as they are. */
    @Test
    void theHandsFindEveryEdge() {
        few.parallelStream().forEach(b -> {
            for (Way way : Way.values()) {
                Canvas canvas = b.with(way).canvas();
                List<ShadowRoute.Step> steps = b.camp.way(way).unseen();
                for (int i = 1; i < steps.size(); i++) {
                    ShadowRoute.Step from = steps.get(i - 1);
                    ShadowRoute.Step to = steps.get(i);
                    if (to.half() - from.half() > Grounds.JUMPS) {
                        assertTrue(holds(canvas, from, to), () -> b.at(way + " from " + from + " to " + to));
                    }
                }
            }
        });
    }

    private static boolean holds(Canvas canvas, ShadowRoute.Step from, ShadowRoute.Step to) {
        int dx = to.x() - from.x();
        int dz = to.z() - from.z();
        double up = 0;
        for (double vy = 0.42; up >= 0; vy = (vy - 0.08) * 0.98) {
            Ledge ledge = vy >= 0 ? null : LedgeSearch.find((x0, y0, z0, x1, y1, z1) -> solids(canvas, x0, y0, z0, x1, y1, z1),
                    from.x() + 0.5 + dx * 0.2, from.half() / 2.0 + up, from.z() + 0.5 + dz * 0.2, vy, new Dir(dx, dz), 0, null);
            if (ledge != null) {
                return ledge.top() == to.half() / 2.0;
            }
            up += vy;
        }
        return false;
    }

    private static List<Solids.Solid> solids(Canvas canvas, double x0, double y0, double z0, double x1, double y1, double z1) {
        List<Solids.Solid> all = new ArrayList<>();
        for (int x = (int) Math.floor(x0); x < x1; x++) {
            for (int y = (int) Math.floor(y0); y < y1; y++) {
                for (int z = (int) Math.floor(z0); z < z1; z++) {
                    int cell = canvas.get(x, y, z);
                    Mat.Shape shape = cell == Cell.NOTHING ? y < 0 ? Mat.Shape.FULL : Mat.Shape.OPEN : Cell.mat(cell).shape();
                    boolean over = cell != Cell.NOTHING && Cell.flag(cell);
                    if (shape == Mat.Shape.STEP) {
                        int sx = Cell.stepX(Cell.side(cell)); // Its high half is on the side it faces.
                        int sz = Cell.stepZ(Cell.side(cell));
                        all.add(new Solids.Solid(x, y + (over ? 0.5 : 0), z, x + 1, y + (over ? 1 : 0.5), z + 1, true));
                        all.add(new Solids.Solid(x + Math.max(0, sx) * 0.5, y + (over ? 0 : 0.5), z + Math.max(0, sz) * 0.5,
                                x + 1 + Math.min(0, sx) * 0.5, y + (over ? 0.5 : 1), z + 1 + Math.min(0, sz) * 0.5, true));
                    } else if (shape != Mat.Shape.OPEN) {
                        boolean half = shape == Mat.Shape.HALF;
                        all.add(new Solids.Solid(x, y + (half && over ? 0.5 : 0), z, x + 1, y + (half && !over ? 0.5 : 1), z + 1, shape != Mat.Shape.BLOCKED));
                    }
                }
            }
        }
        all.removeIf(solid -> !solid.meets(x0, y0, z0, x1, y1, z1));
        return all;
    }

    @Test
    void whatTheyBringIsLittleAndInNobodysWay() {
        few.parallelStream().forEach(b -> {
            List<Own> own = b.camp.own();
            assertTrue(own.size() <= CampPlan.BLOCKS, () -> b.at(own.size()));
            Set<Spot> taken = new HashSet<>();
            b.ruin.marks().forEach(m -> taken.add(new Spot(m.x(), m.y(), m.z())));
            b.camp.posts().forEach(p -> p.round().stops().forEach(s -> taken.add(s.at())));
            for (Own each : own) {
                Spot at = each.at();
                assertTrue(taken.add(at), () -> b.at(each));
                assertFalse(b.ruin.canvas().mat(at.x(), at.y(), at.z()).solid(), () -> b.at(each + " in place of something"));
            }
        });
    }

    private static void hasPlacesToStand(Drawn b) {
        Grounds bare = new Grounds(b.ruin.canvas(), b.ruin.marks(), List.of());
        assertEquals(List.of(Post.Duty.GATE, Post.Duty.WALL, Post.Duty.YARD, Post.Duty.TOWER, Post.Duty.COMMAND),
                b.camp.posts().stream().map(Post::duty).toList());
        for (Post post : b.camp.posts()) {
            for (Round.Stop stop : post.round().stops()) {
                Spot at = stop.at();
                assertTrue(bare.stands(at.x(), at.y() * 2, at.z()) || bare.stands(at.x(), at.y() * 2 + 1, at.z()), () -> b.at(post.duty() + " " + at));
            }
        }
        for (int tick = 0; tick < Round.PERIOD; tick += 5) {
            for (Post one : b.camp.posts()) {
                Round.Pose looks = one.round().pose(tick);
                assertTrue(Math.hypot(looks.lookX(), looks.lookZ()) > 0, () -> b.at(one.duty() + " looks nowhere"));
                for (Post other : b.camp.posts()) {
                    int now = tick;
                    assertTrue(one == other || Math.hypot(one.round().pose(now).x() - other.round().pose(now).x(),
                            one.round().pose(now).z() - other.round().pose(now).z()) >= 4, () -> b.at(one.duty() + " on top of " + other.duty()));
                }
            }
        }
    }

    /** Whoever keeps the tower is there to bring others down: it sees a good piece of the yard, near enough for its arrows. */
    @Test
    void theTowerWatchesOverTheYard() {
        AtomicInteger reached = new AtomicInteger();
        few.parallelStream().forEach(b -> {
            Grounds bare = new Grounds(b.ruin.canvas(), b.ruin.marks(), List.of());
            Spot at = b.camp.posts().get(Post.Duty.TOWER.ordinal()).round().stops().getFirst().at();
            assertTrue(at.y() > b.camp.tower().y() && Grounds.away(at, b.camp.tower()) < 6, () -> b.at(at + " is not on the tower"));
            Climb climb = new RouteCheck(b.ruin.canvas(), b.camp.way(Way.GATE).from()).reaches(EnumSet.of(MobilityMove.LEDGE), false);
            reached.addAndGet(climb.arrives(at.x(), 2 * at.y(), at.z()) ? 1 : 0);
            int yard = 0;
            int seen = 0;
            for (int x = -15; x <= 15; x++) {
                for (int z = -15; z <= 15; z++) {
                    if (Math.hypot(x, z) < CampPlan.INNER - 1 && bare.stands(x, 0, z)) {
                        yard++;
                        seen += Math.hypot(x - at.x(), z - at.z()) <= ArcherMind.FAR
                                && bare.sees(at.x() + 0.5, at.y() + 1.7, at.z() + 0.5, x + 0.5, Bulk.chest(1.8, false), z + 0.5) ? 1 : 0;
                    }
                }
            }
            int of = yard;
            int sees = seen;
            assertTrue(sees * 12 >= of, () -> b.at(at + " sees " + sees + " of " + of));
        });
        assertTrue(reached.get() * 10 >= few.size() * 9, () -> "with a jump and the hands one gets to it in " + reached + " of " + few.size());
    }

    @Test
    void turnedAsTheBastion() {
        for (int quarters = 0; quarters < 4; quarters++) {
            RuinPlan ruin = RuinPlan.draw(RuinKind.FALLEN_BASTION, 7919, quarters);
            CampPlan camp = CampPlan.of(7919, quarters);
            Mark tower = ruin.marks(Mark.Kind.TRAP).stream().filter(m -> m.y() > 8).findFirst().orElseThrow();
            assertEquals(new Spot(tower.x(), tower.y(), tower.z()), camp.tower());
            Spot keeps = camp.posts().get(Post.Duty.TOWER.ordinal()).round().stops().getFirst().at();
            assertTrue(new Grounds(ruin.canvas(), ruin.marks(), List.of()).stands(keeps.x(), 2 * keeps.y(), keeps.z()), keeps + " " + quarters);
            for (Way way : Way.values()) {
                Grounds grounds = new Grounds(ruin.canvas(), ruin.marks(), camp.way(way).own());
                assertTrue(camp.way(way).unseen().stream().allMatch(s -> grounds.stands(s.x(), s.half(), s.z())), way + " " + quarters);
            }
        }
    }

    @Test
    void theSameBastionIsAlwaysHeldTheSameWay() {
        for (long seed : new long[] {3, 99, 123456789L}) {
            assertEquals(CampPlan.of(seed, 1).own(), CampPlan.of(seed, 1).own());
            assertEquals(CampPlan.of(seed, 1).posts(), CampPlan.of(seed, 1).posts());
            assertEquals(3, Arrays.stream(Way.values()).map(CampPlan.of(seed, 1)::way).distinct().count());
        }
    }
}
