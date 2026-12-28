package dev.doomforge.playtest;

import com.mojang.authlib.GameProfile;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.gear.GearItems;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.client.SorceryKeys;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Sword, spells and movement one into another: what cuts what, what goes on, and that nothing jumps on the way. */
final class FlowScenes {
    private static final String CHARGING_BOLT = SpellClips.charge(Spell.BOLT);
    private static final String CHARGING_SPHERE = SpellClips.charge(Spell.CONVERGENCE);
    private static final int OTHER = -78;

    private final Playtest t;
    private final Options keys;
    private Mob target;

    FlowScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
    }

    List<Scene> all() {
        return Scene.tagged("core", "c0", List.of(aegisInABolt("flow-bolt-aegis", false), aegisInABolt("flow-bolt-aegis-body", true),
                dashAndAegisInABolt(), repulsionInABolt(), spellCutsHit("flow-hit-spell", false, false), spellCutsHit("flow-hit-spell-body", true, false),
                spellCutsHit("flow-landed-hit-spell", false, true), hitCutsSpell(),
                chargeCutsHit("flow-hit-bolt", SorceryKeys.BOLT, CHARGING_BOLT),
                chargeCutsHit("flow-hit-convergence", SorceryKeys.CONVERGENCE, CHARGING_SPHERE),
                doubleJumpInAHit("flow-hit-double-jump", false), doubleJumpInAHit("flow-hit-double-jump-body", true),
                daggers("flow-daggers-dash", false), daggers("flow-daggers-dash-body", true), poorBolt(),
                releaseInADash("flow-bolt-dash-release", Items.AIR), releaseInADash("flow-bolt-dash-release-sword", Items.IRON_SWORD),
                releaseInAJump(), boltAfterAegis(), dashInAGestureInABolt("flow-bolt-aegis-dash", Items.IRON_SWORD, SorceryKeys.AEGIS),
                dashInAGestureInABolt("flow-bolt-repulsion-dash", Items.AIR, SorceryKeys.REPULSION), hitAfterCut(), dashAfterCut(),
                tapCutsHit(), stopAndDashAtOnce(), otherLeftBehind()));
    }

    private String playing() {
        return playing(t.player().getId());
    }

    private static String playing(int entity) {
        return PlayerAnimations.get(entity).map(Playing::id).orElse("nothing");
    }

    private void expect(String what, String clip) {
        t.check(what, playing().equals(clip), playing());
    }

    private Scene hold(String name, ItemLike item, boolean outside) {
        return new Scene(name).at(-10, () -> {
            t.give(0, new ItemStack(item));
            if (outside) {
                t.orbit(140, 8, 3.8);
            }
        });
    }

    private Scene film(Scene scene, int from, int to) {
        return scene.shots(t, IntStream.rangeClosed(from, to).toArray());
    }

    /** The two short spells do not end the bolt being charged. */
    private Scene aegisInABolt(String name, boolean outside) {
        return hold(name, Items.AIR, outside).at(0, () -> t.press(SorceryKeys.BOLT)).at(5, () -> t.tap(SorceryKeys.AEGIS))
                .at(9, () -> expect("the aegis shows", SpellClips.cast(Spell.AEGIS)))
                .at(32, () -> expect("the charge comes back after it", CHARGING_BOLT))
                .at(36, () -> t.release(SorceryKeys.BOLT)).at(39, () -> expect("and leaves", SpellClips.cast(Spell.BOLT)))
                .at(56, () -> expect("for good", "nothing"))
                .shots(t, 4, 6, 7, 8, 12, 22, 24, 25, 26, 27, 28, 29, 30, 35, 37, 38, 42);
    }

    private Scene dashAndAegisInABolt() {
        return hold("flow-bolt-dash-aegis", Items.IRON_SWORD, false).at(0, () -> t.press(SorceryKeys.BOLT))
                .at(4, () -> t.tap(MobilityKeys.DASH)).at(8, () -> t.tap(SorceryKeys.AEGIS))
                .at(11, () -> expect("the aegis cuts the dash's movement", SpellClips.cast(Spell.AEGIS)))
                .at(36, () -> expect("the charge comes back after both", CHARGING_BOLT))
                .at(38, () -> t.release(SorceryKeys.BOLT)).at(58, () -> expect("and ends", "nothing"))
                .shots(t, 3, 6, 9, 10, 14, 24, 28, 30, 32, 36, 40);
    }

    private Scene repulsionInABolt() {
        return film(hold("flow-bolt-repulsion", Items.AIR, false).at(0, () -> t.press(SorceryKeys.BOLT))
                .at(5, () -> t.tap(SorceryKeys.REPULSION)).at(26, () -> expect("the charge comes back", CHARGING_BOLT))
                .at(28, () -> t.release(SorceryKeys.BOLT)), 16, 27);
    }

    /** The sword goes back to its place, it does not appear there. */
    private Scene spellCutsHit(String name, boolean outside, boolean landed) {
        int spell = landed ? 4 : 2;
        return film(hold(name, Items.IRON_SWORD, outside).at(-9, () -> {
            if (landed) {
                target = t.spawn(EntityType.HUSK, 2.3, 0, false);
            }
        }).at(0, () -> t.tap(keys.keyAttack)).at(spell, () -> t.tap(SorceryKeys.REPULSION)), 1, 12);
    }

    private Scene hitCutsSpell() {
        return film(hold("flow-spell-hit-body", Items.IRON_SWORD, true).at(0, () -> t.tap(SorceryKeys.REPULSION))
                .at(6, () -> t.tap(keys.keyAttack)), 4, 15);
    }

    /** No blow without a sword to be seen. */
    private Scene chargeCutsHit(String name, KeyMapping spell, String clip) {
        return hold(name, GearItems.VESPERITE_GREATSWORD, false).at(-9, () -> target = t.spawn(EntityType.HUSK, 2.3, 0, false))
                .at(0, () -> t.tap(keys.keyAttack)).at(2, () -> t.press(spell)).shots(t, 1, 2, 3, 4, 5, 6, 8, 11)
                .at(12, () -> {
                    t.check("the hit it cuts does no damage", t.health(target) == 20, t.health(target));
                    expect("the charge goes on", clip);
                }).at(13, () -> t.release(spell));
    }

    /** Jumping does not cut a hit, so the hit has to be seen. */
    private Scene doubleJumpInAHit(String name, boolean outside) {
        return film(hold(name, GearItems.VESPERITE_GREATSWORD, outside).at(0, () -> t.tap(keys.keyJump))
                .at(4, () -> t.tap(keys.keyAttack)).at(6, () -> t.tap(keys.keyJump)).at(8, () -> {
                    int used = MobilityAttachments.state(t.player()).airJumpsUsed();
                    t.check("the second jump happens", used == 1, used);
                    expect("and the hit goes on", CombatClips.hit(0));
                }), 4, 14);
    }

    /** The second dagger is put away for as long as the hand is casting, and comes back up by itself. */
    private Scene daggers(String name, boolean outside) {
        return hold(name, GearItems.VESPERITE_DAGGERS, outside).at(0, () -> t.press(SorceryKeys.CONVERGENCE))
                .at(8, () -> t.tap(MobilityKeys.DASH)).at(28, () -> t.release(SorceryKeys.CONVERGENCE))
                .shots(t, 0, 1, 2, 3, 6, 10, 14, 18, 20, 22, 26, 44, 46, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58);
    }

    /** The hand that held the bolt is the one that throws it, also in the middle of a dash. */
    private Scene releaseInADash(String name, ItemLike item) {
        return film(hold(name, item, false).at(0, () -> t.press(SorceryKeys.BOLT)).at(8, () -> t.tap(MobilityKeys.DASH))
                .at(12, () -> t.release(SorceryKeys.BOLT)).at(14, () -> expect("the bolt leaves", SpellClips.cast(Spell.BOLT))), 7, 18);
    }

    private Scene releaseInAJump() {
        return film(hold("flow-bolt-jump-release", Items.AIR, false).at(0, () -> t.press(SorceryKeys.BOLT))
                .at(4, () -> t.tap(keys.keyJump)).at(10, () -> t.tap(keys.keyJump)).at(13, () -> t.release(SorceryKeys.BOLT))
                .at(15, () -> expect("the bolt leaves", SpellClips.cast(Spell.BOLT))), 9, 19);
    }

    /** A charge that starts while the hand of the last spell is still in view takes over from it. */
    private Scene boltAfterAegis() {
        return film(hold("flow-aegis-then-bolt", Items.AIR, false).at(0, () -> t.tap(SorceryKeys.AEGIS))
                .at(20, () -> t.press(SorceryKeys.BOLT)).at(23, () -> expect("the bolt charges", CHARGING_BOLT))
                .at(28, () -> t.release(SorceryKeys.BOLT)), 17, 26);
    }

    private Scene dashInAGestureInABolt(String name, ItemLike item, KeyMapping spell) {
        return film(hold(name, item, false).at(0, () -> t.press(SorceryKeys.BOLT)).at(5, () -> t.tap(spell))
                .at(10, () -> t.tap(MobilityKeys.DASH)).at(30, () -> expect("the charge comes back", CHARGING_BOLT))
                .at(32, () -> t.release(SorceryKeys.BOLT)), 9, 16);
    }

    /** The sword on its way back goes into the next slash from where it is. */
    private Scene hitAfterCut() {
        return film(hold("flow-hit-spell-hit", Items.IRON_SWORD, false).at(0, () -> t.tap(keys.keyAttack))
                .at(4, () -> t.tap(SorceryKeys.REPULSION)).at(5, () -> t.tap(keys.keyAttack))
                .at(7, () -> expect("the next hit goes at once", CombatClips.hit(0))), 3, 10);
    }

    private Scene dashAfterCut() {
        return film(hold("flow-hit-spell-dash", Items.IRON_SWORD, false).at(0, () -> t.tap(keys.keyAttack))
                .at(4, () -> t.tap(SorceryKeys.REPULSION)).at(5, () -> t.tap(MobilityKeys.DASH)), 3, 10);
    }

    /** A tap too short for the sphere takes the sword away all the same: no blow without a sword to be seen. */
    private Scene tapCutsHit() {
        return hold("flow-hit-convergence-tap", GearItems.VESPERITE_GREATSWORD, false)
                .at(-9, () -> target = t.spawn(EntityType.HUSK, 2.3, 0, false)).at(0, () -> t.tap(keys.keyAttack)).at(2, () -> {
                    t.press(SorceryKeys.CONVERGENCE);
                    t.release(SorceryKeys.CONVERGENCE);
                }).shots(t, 1, 2, 3, 4, 5, 6, 8)
                .at(12, () -> t.check("the hit it cuts does no damage", t.health(target) == 20, t.health(target)));
    }

    /** With 20 of essence only a quarter of the charge can be paid: the sphere in the hand has to say so. */
    private Scene poorBolt() {
        return new Scene("flow-bolt-poor").at(-2, () -> t.server(p -> {
            p.setData(SorceryAttachments.STATE, new SorceryState(20, 200, null, 0, Vec.ZERO));
            p.syncData(SorceryAttachments.STATE);
            return null;
        })).at(0, () -> t.press(SorceryKeys.BOLT)).shots(t, 5, 12, 21).at(22, () -> t.release(SorceryKeys.BOLT)).shots(t, 24);
    }

    private void show(String clip, boolean stop) {
        PlayerAnimations.onPayload(new PlayerAnimPayload(OTHER, clip, stop, 0, stop ? 0 : 12, false));
    }

    private void bringOther() {
        RemotePlayer other = new RemotePlayer(t.mc.level, new GameProfile(UUID.randomUUID(), "Other"));
        other.setId(OTHER);
        other.moveTo(t.x, t.y, t.z + 4, 180, 0);
        t.mc.level.addEntity(other);
    }

    /** Both messages of another player arrive together. */
    private Scene stopAndDashAtOnce() {
        return new Scene("flow-other-stop-dash").at(-5, this::bringOther).at(0, () -> show(CHARGING_SPHERE, false))
                .at(6, () -> {
                    show(CHARGING_SPHERE, true);
                    show(MobilityClips.DASH_LEFT, false);
                }).shots(t, 5, 8, 30).at(30, () -> t.check("a spell that ended does not come back",
                        playing(OTHER).equals("nothing"), playing(OTHER)))
                .at(31, () -> t.mc.level.removeEntity(OTHER, Entity.RemovalReason.DISCARDED));
    }

    /** Nobody tells this client that the spell ended while it was in another dimension. */
    private Scene otherLeftBehind() {
        return new Scene("flow-other-left-behind").at(-5, this::bringOther).at(0, () -> show(CHARGING_SPHERE, false))
                .at(5, () -> travel(Level.NETHER)).at(60, () -> {
                    t.check("in another dimension", t.mc.level.dimension() == Level.NETHER, t.mc.level.dimension());
                    t.check("the others are forgotten", playing(OTHER).equals("nothing"), playing(OTHER));
                    travel(Level.OVERWORLD);
                }).at(110, () -> t.check("and back", t.mc.level.dimension() == Level.OVERWORLD, t.mc.level.dimension()));
    }

    private void travel(ResourceKey<Level> to) {
        t.server(p -> {
            ServerLevel level = p.server.getLevel(to);
            p.teleportTo(level, t.x, to == Level.NETHER ? 130 : t.y, t.z, 0, 0);
            return null;
        });
    }
}
