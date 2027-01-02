package dev.doomforge.camp.core;

import dev.doomforge.candle.core.ArcherMind;
import dev.doomforge.foe.core.Bulk;
import dev.doomforge.ruin.core.Cell;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.Mat;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.RuinPlan;
import dev.doomforge.ruin.core.Spot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Who stands where in a held bastion, what they brought and how one gets in. It comes out of the drawing of the ruin and
 * nothing else, so the same bastion is always held the same way. Of all the ways of placing them, the first one in which
 * {@link ShadowRoute} finds how to get to the sergeant by each of the three entrances without anybody seeing it.
 */
public final class CampPlan {
    /** Blocks that they bring, at most. */
    public static final int BLOCKS = 14;
    /** The wall of the bastion: its inner face, its outer one and the buttresses. */
    static final double INNER = 16.5;
    static final double OUTER = 19.4;
    private static final double PIERS = 20.4;
    /** How high one walks on it, and the top of a buttress. */
    private static final int WALK = 14;
    private static final int PIER = 10;
    private static final int GATE = 17;
    /** How far the merlons of a tower are from its middle, at most. */
    private static final int RIM = 6;
    /** Fewest cells of the yard, of those it is asked about, that are worth standing there for. */
    private static final int WORTH = 20;
    /** Fewest blocks of wall that are worth walking. */
    private static final int STRETCH = 6;
    private static final int TRIES = 8;
    private static final int PLACES = 14;

    private final List<Post> posts;
    private final Map<Way, Entrance> ways;
    private final boolean proved;
    private final Spot tower;

    /** @param from outside of it, on the ground, where it begins; @param own what it needs to be there */
    public record Entrance(Spot from, List<Own> own, List<ShadowRoute.Step> unseen) {
        Entrance turned(int quarters) {
            return new Entrance(from.turned(quarters), own.stream().map(o -> o.turned(quarters)).toList(),
                    unseen.stream().map(s -> s.turned(quarters)).toList());
        }
    }

    private CampPlan(List<Post> posts, Map<Way, Entrance> ways, boolean proved, Spot tower) {
        this.posts = List.copyOf(posts);
        this.ways = ways;
        this.proved = proved;
        this.tower = tower;
    }

    /** In the order of {@link Post.Duty}. */
    public List<Post> posts() { return posts; }

    public Entrance way(Way way) { return ways.get(way); }

    /** Whether each entrance has its way without being seen. */
    public boolean proved() { return proved; }

    /** The middle of the last floor of the tall tower. */
    public Spot tower() { return tower; }

    /** All that they bring. */
    public List<Own> own() {
        return Stream.concat(Stream.of(new Own(Own.Thing.BELL, bell(posts))), ways.values().stream().flatMap(w -> w.own().stream())).toList();
    }

    private static Spot bell(List<Post> posts) {
        Spot at = posts.getLast().round().stops().getFirst().at();
        return new Spot(at.x() + 1, at.y(), at.z());
    }

    /** @param quarters how far the bastion is turned */
    public static CampPlan of(long seed, int quarters) {
        CampPlan plan = drawn(RuinPlan.draw(RuinKind.FALLEN_BASTION, seed, 0));
        Map<Way, Entrance> turned = new EnumMap<>(Way.class);
        plan.ways.forEach((way, entrance) -> turned.put(way, entrance.turned(quarters)));
        return new CampPlan(plan.posts.stream().map(p -> p.turned(quarters)).toList(), turned, plan.proved, plan.tower.turned(quarters));
    }

    private static CampPlan drawn(RuinPlan ruin) {
        return new Draft(ruin).plan();
    }

    private static final class Draft {
        private final RuinPlan ruin;
        private final Grounds bare;
        private final Spot tower;
        private final Spot lookout;
        private final List<List<Spot>> stretches;

        Draft(RuinPlan ruin) {
            this.ruin = ruin;
            bare = new Grounds(ruin.canvas(), ruin.marks(), List.of());
            tower = ruin.marks(Mark.Kind.TRAP).stream().filter(m -> m.y() > 8).findFirst().map(m -> new Spot(m.x(), m.y(), m.z())).orElseThrow();
            Spot near = lookout(true);
            lookout = overlooks(near) < WORTH ? lookout(false) : near; // One tower in twenty: whoever wants to get up there brings a block.
            stretches = stretches();
        }

        CampPlan plan() {
            CampPlan first = null;
            for (int i = 0; i < TRIES; i++) {
                List<Post> posts = posts(i);
                Map<Way, Entrance> ways = new EnumMap<>(Way.class);
                boolean all = true;
                for (Way way : Way.values()) {
                    Entrance found = entrance(way, posts, ways.get(Way.WALL));
                    all &= !found.unseen().isEmpty();
                    ways.put(way, found);
                }
                CampPlan plan = new CampPlan(posts, ways, all, tower);
                if (all) {
                    return plan;
                }
                first = first == null ? plan : first;
            }
            return first;
        }

        private List<Post> posts(int turn) {
            int side = (turn & 1) == 0 ? 1 : -1;
            List<Post> posts = new ArrayList<>();
            posts.add(new Post(Post.Duty.GATE, Round.turning(new Spot(-side, 0, GATE), new Spot(0, 0, 40), new Spot(-side * 14, 0, 14))));
            posts.add(new Post(Post.Duty.WALL, along(stretches.get(turn / 2 % stretches.size()))));
            posts.add(new Post(Post.Duty.YARD, yard(side, turn / 2)));
            posts.add(new Post(Post.Duty.TOWER, Round.turning(lookout, new Spot(0, 0, 0), new Spot(0, 0, GATE))));
            posts.add(new Post(Post.Duty.COMMAND, Round.turning(new Spot(0, 0, 0), new Spot(0, 0, 30), new Spot(side * 30, 0, 0))));
            return posts;
        }

        /**
         * On top of its merlons, which hide all the rest from whoever stands on the floor below: from where most of the yard is within sight and
         * bow.
         * @param reached only where a jump and the hands get to from that floor; otherwise, one block higher too
         */
        private Spot lookout(boolean reached) {
            record On(int x, int h, int z) {}
            Spot best = tower;
            int most = 0;
            ArrayDeque<On> open = new ArrayDeque<>(List.of(new On(tower.x(), 2 * tower.y(), tower.z())));
            Set<On> been = new HashSet<>(open);
            while (!open.isEmpty()) {
                On at = open.poll();
                Spot here = new Spot(at.x(), at.h() / 2, at.z());
                if (at.h() % 2 == 0 && ruin.canvas().mat(here.x(), here.y() - 1, here.z()).shape() == Mat.Shape.FULL) {
                    int sees = overlooks(here);
                    best = sees > most ? here : best;
                    most = Math.max(sees, most);
                }
                for (int i = 0; i < 4; i++) {
                    int x = at.x() + Cell.stepX(i);
                    int z = at.z() + Cell.stepZ(i);
                    int top = at.h() + Grounds.CLIMBS + (reached ? 0 : 2);
                    for (int h = Math.max(2 * tower.y(), at.h() - Grounds.DROPS); h <= top && Math.hypot(x - tower.x(), z - tower.z()) < RIM; h++) {
                        On next = new On(x, h, z);
                        if (bare.stands(x, h, z) && (!reached || bare.passes(at.x(), at.h(), at.z(), x, h, z)) && been.add(next)) {
                            open.add(next);
                        }
                    }
                }
            }
            return best;
        }

        /** Of every other cell of the yard. */
        private int overlooks(Spot from) {
            int all = 0;
            for (int x = -14; x <= 14; x += 2) {
                for (int z = -14; z <= 14; z += 2) {
                    if (Math.hypot(x, z) < INNER - 1 && Math.hypot(x - from.x(), z - from.z()) <= ArcherMind.FAR && bare.stands(x, 0, z)
                            && bare.sees(from.x() + 0.5, from.y() + ShadowRoute.EYES, from.z() + 0.5, x + 0.5, Bulk.chest(1.8, false), z + 0.5)) {
                        all++;
                    }
                }
            }
            return all;
        }

        /** A quarter of the yard, between the arena and the statues. */
        private Round yard(int side, int turn) {
            double from = Math.PI * (1.1 + 0.25 * turn);
            List<Spot> way = new ArrayList<>();
            for (int i = 0; i <= 4; i++) {
                double at = from + side * i * 0.25;
                way.add(clear((int) Math.round(9 * Math.cos(at)), (int) Math.round(9 * Math.sin(at))));
            }
            return along(way);
        }

        private Spot clear(int x, int z) {
            for (int far = 0; far <= 3; far++) {
                for (int i = -far; i <= far; i++) {
                    for (int j = -far; j <= far; j++) {
                        if (bare.stands(x + i, 0, z + j)) {
                            return new Spot(x + i, 0, z + j);
                        }
                    }
                }
            }
            return new Spot(x, 0, z);
        }

        /** There and back, with a rest at each end. */
        private static Round along(List<Spot> way) {
            double length = 0;
            for (int i = 1; i < way.size(); i++) {
                length += Grounds.away(way.get(i - 1), way.get(i));
            }
            if (length < 1) {
                return Round.standing(way.getFirst(), new Spot(0, 0, 0));
            }
            int going = Math.min(Round.PERIOD / 2 - 10, (int) Math.ceil(length * Round.PACE));
            List<Round.Stop> stops = new ArrayList<>();
            leg(stops, way, 0, going, length);
            leg(stops, way.reversed(), Round.PERIOD / 2, going, length);
            return new Round(stops);
        }

        private static void leg(List<Round.Stop> stops, List<Spot> way, int from, int going, double length) {
            double done = 0;
            for (int i = 1; i < way.size(); i++) {
                done += Grounds.away(way.get(i - 1), way.get(i));
                int at = from + (int) Math.round(going * done / length);
                boolean last = i == way.size() - 1;
                Spot here = way.get(i);
                Spot before = way.get(i - 1);
                Spot ahead = new Spot(here.x() + 4 * (here.x() - before.x()), here.y(), here.z() + 4 * (here.z() - before.z()));
                stops.add(new Round.Stop(here, ahead, at, last ? from + Round.PERIOD / 2 : at));
            }
        }

        /** What is left of the walk on the wall, the longest first. If there is nothing worth walking, somewhere on it to stand. */
        private List<List<Spot>> stretches() {
            List<List<Spot>> all = new ArrayList<>();
            List<Spot> now = new ArrayList<>();
            for (int i = 0; i <= 360; i++) {
                double a = Math.toRadians(90 + i);
                Spot at = new Spot((int) Math.round(17.4 * Math.cos(a)), WALK / 2, (int) Math.round(17.4 * Math.sin(a)));
                if (!now.isEmpty() && now.getLast().equals(at)) {
                    continue;
                }
                boolean holds = i < 360 && bare.stands(at.x(), WALK, at.z()) && Math.abs(at.x()) > 6 | at.z() < 0;
                if (holds) {
                    now.add(at);
                }
                if (!holds || now.size() > 9) {
                    if (!now.isEmpty()) {
                        all.add(now);
                    }
                    now = new ArrayList<>();
                }
            }
            all.sort(Comparator.comparingInt(s -> -s.size()));
            if (all.isEmpty()) {
                return List.of(List.of(clear(-10, -10)));
            }
            List<List<Spot>> good = all.stream().filter(s -> s.size() > STRETCH).toList();
            return good.isEmpty() ? all.subList(0, 1) : good;
        }

        private Entrance entrance(Way way, List<Post> posts, Entrance wall) {
            Entrance first = null;
            for (List<Own> own : places(way, wall)) {
                Spot foot = own.isEmpty() ? new Spot(5, 0, 25) : own.getFirst().at();
                double far = Math.hypot(foot.x(), foot.z());
                Spot from = own.isEmpty() ? foot : new Spot((int) Math.round(foot.x() * 25 / far), 0, (int) Math.round(foot.z() * 25 / far));
                List<ShadowRoute.Step> unseen = ShadowRoute.find(new Grounds(ruin.canvas(), ruin.marks(), own), posts, way, from);
                Entrance here = new Entrance(from, own, unseen);
                if (!unseen.isEmpty()) {
                    return here;
                }
                first = first == null ? here : first;
            }
            return first == null ? new Entrance(new Spot(0, 0, 25), List.of(), List.of()) : first;
        }

        private List<List<Own>> places(Way way, Entrance wall) {
            return switch (way) {
                case GATE -> List.of(List.of());
                case WALL -> apart(buttresses(), null);
                case BREACH -> apart(Stream.concat(breaches().stream(), buttresses().stream()).toList(), // Where nothing has fallen, one more buttress.
                        wall.own().isEmpty() ? null : wall.own().getFirst().at());
            };
        }

        /** Some of them, not all on the same side and none next to the other way up. */
        private List<List<Own>> apart(List<List<Own>> all, Spot other) {
            List<List<Own>> some = new ArrayList<>();
            for (List<Own> each : all) {
                Spot at = each.getFirst().at();
                if (some.size() < PLACES && (other == null || Grounds.away(at, other) > 8)
                        && some.stream().allMatch(s -> Grounds.away(s.getFirst().at(), at) > 6)) {
                    List<Own> down = down(each);
                    if (down != null) {
                        some.add(down);
                    }
                }
            }
            return some;
        }

        /** With straw on the other side of the wall, if it is too high there to let go. Null if there is no way down. */
        private List<Own> down(List<Own> up) {
            Grounds grounds = new Grounds(ruin.canvas(), ruin.marks(), up);
            Own top = up.stream().filter(o -> o.thing() == Own.Thing.BOX).max(Comparator.comparingInt(o -> o.at().y())).orElseThrow();
            record On(int x, int h, int z) {}
            ArrayDeque<On> open = new ArrayDeque<>(List.of(new On(top.at().x(), top.at().y() * 2 + 2, top.at().z())));
            Set<On> been = new HashSet<>(open);
            while (!open.isEmpty()) {
                On at = open.poll();
                for (int i = 0; i < 4; i++) {
                    int x = at.x() + Cell.stepX(i);
                    int z = at.z() + Cell.stepZ(i);
                    boolean yard = Math.hypot(x, z) < INNER;
                    if (yard && grounds.stands(x, 0, z)) {
                        if (grounds.passes(at.x(), at.h(), at.z(), x, 0, z)) {
                            return up;
                        }
                        if (at.h() <= Grounds.DROPS_SOFTLY && grounds.free(x, 0, z, at.h() + Grounds.BODY)) {
                            List<Own> all = new ArrayList<>(up);
                            all.add(new Own(Own.Thing.BALE, new Spot(x, 0, z)));
                            return all;
                        }
                    }
                    for (int h = at.h() - Grounds.DROPS; h <= at.h() + Grounds.CLIMBS && !yard && Math.hypot(x, z) <= PIERS + 0.6; h++) {
                        On next = new On(x, h, z);
                        if (h > 1 && grounds.stands(x, h, z) && grounds.passes(at.x(), at.h(), at.z(), x, h, z) && been.add(next)) {
                            open.add(next);
                        }
                    }
                }
            }
            return null;
        }

        private interface Outside { void at(int x, int z, int inX, int inZ); }

        /** The cells of open ground that touch what is built, and which way that is. */
        private void outside(Outside each) {
            for (int x = -22; x <= 22; x++) {
                for (int z = -22; z <= 22; z++) {
                    if (Math.hypot(x, z) <= OUTER || Math.abs(x) <= 7 && z > 0 || !bare.stands(x, 0, z)) {
                        continue;
                    }
                    boolean wide = Math.abs(x) > Math.abs(z);
                    each.at(x, z, wide ? -Integer.signum(x) : 0, wide ? 0 : -Integer.signum(z));
                }
            }
        }

        /** Three boxes beside a buttress and one on top of it, which ends in a stair that no hand can hold on to. From there, onto the wall. */
        private List<List<Own>> buttresses() {
            List<List<Own>> all = new ArrayList<>();
            outside((x, z, inX, inZ) -> {
                int px = x + inX;
                int pz = z + inZ;
                if (Math.hypot(px, pz) <= OUTER || Math.hypot(px, pz) > PIERS + 0.6 || !bare.stands(px, PIER, pz)) {
                    return;
                }
                int top = PIER + 2;
                int rim = bare.floor(px + inX, top, top + Grounds.CLIMBS, pz + inZ);
                if (rim >= top && bare.passes(px, top, pz, px + inX, rim, pz + inZ)) {
                    all.add(List.of(new Own(Own.Thing.BOX, new Spot(x, 0, z)), new Own(Own.Thing.BOX, new Spot(x, 1, z)),
                            new Own(Own.Thing.BOX, new Spot(x, 2, z)), new Own(Own.Thing.BOX, new Spot(px, PIER / 2, pz))));
                }
            });
            all.sort(Comparator.comparingInt(o -> o.getFirst().at().z())); // The side away from the gate first.
            return all;
        }

        /** As many boxes as it takes to get onto the lowest of the wall, with cloth around them. */
        private List<List<Own>> breaches() {
            record Low(int height, List<Own> own) {}
            List<Low> all = new ArrayList<>();
            outside((x, z, inX, inZ) -> {
                int top = bare.floor(x + inX, 1, 4 + Grounds.CLIMBS, z + inZ);
                if (top < 0 || Math.hypot(x + inX, z + inZ) > OUTER) {
                    return;
                }
                int many = IntStream.of(2, 1, 3).filter(n -> top >= 2 * n && bare.passes(x, 2 * n, z, x + inX, top, z + inZ)).findFirst().orElse(0);
                for (int side = -1; side <= 1 && many > 0; side += 2) {
                    int bx = x + side * inZ;
                    int bz = z + side * inX;
                    if (!bare.stands(bx, 0, bz) || !bare.free(x, 0, z, top + Grounds.BODY)) {
                        continue;
                    }
                    List<Own> own = new ArrayList<>();
                    if (many == 2) { // Two steps for whoever has nothing but a jump.
                        own.add(new Own(Own.Thing.BOX, new Spot(bx, 0, bz)));
                    }
                    for (int y = 0; y < many; y++) {
                        own.add(new Own(Own.Thing.BOX, new Spot(x, y, z)));
                    }
                    for (Spot veil : List.of(new Spot(x - inX, 0, z - inZ), new Spot(bx - inX, 0, bz - inZ))) {
                        if (bare.stands(veil.x(), 0, veil.z())) {
                            own.add(new Own(Own.Thing.VEIL, new Spot(veil.x(), 1, veil.z())));
                            own.add(new Own(Own.Thing.VEIL, veil));
                        }
                    }
                    all.add(new Low(top, own));
                    return;
                }
            });
            all.sort(Comparator.comparingInt(Low::height));
            return all.stream().map(Low::own).toList();
        }
    }
}
