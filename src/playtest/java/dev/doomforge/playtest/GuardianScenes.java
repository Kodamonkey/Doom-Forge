package dev.doomforge.playtest;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.server.DefenseRewards;
import dev.doomforge.config.GormConfig;
import dev.doomforge.deep.FloorMark;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.grave.Graves;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.rival.Arena;
import dev.doomforge.rival.Gorm;
import dev.doomforge.rival.GormEntities;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RivalRecord;
import dev.doomforge.rival.core.GormBlows;
import dev.doomforge.rival.core.GormGround;
import dev.doomforge.rival.core.GormMind;
import dev.doomforge.rival.core.GormTuning;
import dev.doomforge.rival.core.Mood;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.ruin.EmberTrapEntity;
import dev.doomforge.ruin.core.TrapClock;
import dev.doomforge.ruin.core.TrapPlan;
import dev.doomforge.ruin.foundry.CrucibleBlock;
import dev.doomforge.ruin.foundry.FoundryBlocks;
import dev.doomforge.ruin.foundry.FoundryDoorBlock;
import dev.doomforge.ruin.foundry.FoundryDoorEntity;
import dev.doomforge.ruin.foundry.Pillar;
import dev.doomforge.ruin.foundry.PlateBlock;
import dev.doomforge.ruin.foundry.RoomBuilder;
import dev.doomforge.ruin.foundry.core.FoundryLayout;
import dev.doomforge.ruin.foundry.core.Room;
import dev.doomforge.ruin.foundry.core.RoomKind;
import dev.doomforge.ruin.foundry.core.Rooms;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** The three guardians. Gorm is played in a real foundry, hung in the air away from the other scenes. */
final class GuardianScenes {
    private record Hit(LivingEntity target, Entity by, long at, float amount, String what) {}

    private record Trap(BlockPos pos, TrapPlan plan, @Nullable Arena arena) {}

    private static final int RISE = 20;
    private static final long SEED = 4;

    private final Playtest t;
    private final Options keys;
    private final List<Hit> hits = new ArrayList<>();
    private final List<Trap> traps = new ArrayList<>();
    private List<Room> rooms;
    private BlockPos origin;
    private Arena arena;
    private Gorm gorm;
    private ArmorStand mark;
    private Vec3 spot = Vec3.ZERO;
    private long since;
    private float before;
    private int seen;
    private boolean over;

    GuardianScenes(Playtest t) {
        this.t = t;
        this.keys = t.mc.options;
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (!t.playing("gorm-") || e.getEntity().level().isClientSide) {
                return;
            }
            Strikes.Landing landing = Strikes.landing(e.getSource());
            hits.add(new Hit(e.getEntity(), e.getSource().getEntity(), e.getEntity().level().getGameTime(), e.getNewDamage(),
                    landing != null ? landing.blow().id() : e.getSource().getMsgId()));
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (arrives != null && !e.getLevel().isClientSide && e.getEntity() instanceof Mob mob) {
                arrives.accept(mob);
            }
        });
    }

    List<Scene> all() {
        List<Scene> all = new ArrayList<>(List.of(poses(), death(), items(), door(), blows(), runs(), hurts(), loses(), leaves(), home(), saved(), pit(),
                pillarHugged(), wins(), duel(1), duel(2), duel(3), stepped().tags("c1"), walls()));
        for (RoomKind kind : List.of(RoomKind.GALLERY, RoomKind.BARRACKS, RoomKind.CRUCIBLE, RoomKind.TREASURE, RoomKind.JETS, RoomKind.PIT)) {
            all.add(company(kind));
        }
        return Scene.tagged("jefes", "c0", all);
    }

    private void begin() {
        hits.clear();
        since = 0;
        seen = 0;
        over = false;
    }

    // How he looks.

    /** One that does only what he is told, where the player is, who is not seen. */
    private void doll() {
        t.server(p -> {
            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 600, 0, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
            gorm = new Gorm(GormEntities.GORM.get(), p.serverLevel()) {
                @Override
                protected void customServerAiStep() {}

                @Override
                protected void registerGoals() {}
            };
            gorm.setPersistenceRequired();
            gorm.moveTo(t.x, t.y, t.z, 0, 0);
            gorm.setYHeadRot(0);
            p.serverLevel().addFreshEntity(gorm);
            mark = new ArmorStand(p.serverLevel(), t.x, t.y, t.z + 8);
            mark.setInvisible(true);
            p.serverLevel().addFreshEntity(mark);
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    private static <V> void show(Class<?> of, Gorm who, String field, V value) {
        try {
            var key = of.getDeclaredField(field);
            key.setAccessible(true);
            who.getEntityData().set((EntityDataAccessor<V>) key.get(null), value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private void act(Gorm.Act act, Stance stance, boolean loose) {
        gorm.moveTo(t.x, t.y, t.z, 0, 0);
        mark.setPos(t.x, t.y, t.z + 8);
        show(Gorm.class, gorm, "ACT", (byte) act.ordinal());
        show(Gorm.class, gorm, "LOOSE", loose);
        show(Rival.class, gorm, "STANCE", (byte) stance.ordinal());
        show(Rival.class, gorm, "DRAWN", act != Gorm.Act.SEATED);
    }

    private void still(Scene scene, int at, String name, int wait, Gorm.Act act, Stance stance, boolean loose, int stagger) {
        scene.at(at, () -> {
            t.orbit(155, 8, 6.5);
            t.server(p -> {
                act(act, stance, loose);
                if (stagger > 0) {
                    try {
                        var yields = Gorm.class.getDeclaredField("yields");
                        yields.setAccessible(true);
                        yields.setBoolean(gorm, true);
                        Stagger.apply(gorm, stagger);
                        yields.setBoolean(gorm, false);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
                return null;
            });
        }).at(at + wait, () -> t.shot(name + "-front")).at(at + wait + 1, () -> t.orbit(65, 8, 6.5))
                .at(at + wait + 3, () -> t.shot(name + "-side")).at(at + wait + 4, () -> t.orbit(20, 14, 6.5))
                .at(at + wait + 6, () -> t.shot(name + "-back"));
    }

    private void blow(Scene scene, int at, String name, Attack attack) {
        int impact = attack.firstImpact();
        scene.at(at, () -> {
            t.orbit(155, 8, 7);
            t.server(p -> {
                act(Gorm.Act.UP, Stance.FREE, false);
                Strikes.of(gorm).start(attack, mark);
                return null;
            });
        }).at(at + impact - 4, () -> t.shot(name + "-raised")).at(at + impact - 3, () -> t.orbit(75, 8, 7))
                .at(at + impact - 1, () -> t.shot(name + "-raised-side")).at(at + impact + 1, () -> t.shot(name + "-swing"))
                .at(at + impact + 3, () -> t.shot(name + "-struck"));
    }

    private Scene poses() {
        GormBlows b = new GormBlows(1);
        Scene scene = new Scene("gorm-poses").at(-10, () -> {
            begin();
            doll();
        });
        still(scene, 0, "seated", 18, Gorm.Act.SEATED, Stance.FREE, false, 0);
        still(scene, 30, "looks", 11, Gorm.Act.RISING, Stance.FREE, false, 0);
        still(scene, 50, "up", 8, Gorm.Act.UP, Stance.FREE, false, 0);
        still(scene, 70, "roars", 32, Gorm.Act.RISING, Stance.FREE, false, 0);
        still(scene, 120, "loose", 8, Gorm.Act.UP, Stance.FREE, true, 0);
        still(scene, 140, "open", 9, Gorm.Act.UP, Stance.BROKEN, false, 60);
        still(scene, 210, "parried", 7, Gorm.Act.UP, Stance.FREE, false, 30);
        Attack stomps = b.stomp(true);
        Attack sweeps = b.sweep(true);
        blow(scene, 260, "stomp", b.stomp(false));
        blow(scene, 330, "stomp2", new Attack(stomps.blows().subList(1, 2)));
        blow(scene, 400, "sweep", b.sweep(false));
        blow(scene, 460, "sweep2", new Attack(sweeps.blows().subList(1, 2)));
        blow(scene, 520, "rain", b.rain());
        blow(scene, 590, "charge", b.charge());
        return scene.at(640, () -> t.check("the doll is he", gorm.getType() == GormEntities.GORM.get(), gorm));
    }

    /** What the guide says of some of the great ones: a dash in time out of his red blow fills the streak, and does not open him. */
    private Scene stepped() {
        return new Scene("gorm-stepped").at(-10, () -> {
            begin();
            doll();
            ArenaSettings.newCore(true);
        }).at(2, () -> t.orbit(155, 8, 7)).at(4, () -> t.server(p -> {
            act(Gorm.Act.UP, Stance.FREE, false);
            Strikes.of(gorm).start(new GormBlows(1).charge(), p);
            return null;
        })).at(10, () -> t.server(p -> {
            CombatAttachments.data(p).dashed(p.position(), new Dir(1, 0));
            DefenseRewards.stepped(p, gorm, new GormBlows(1).charge().blows().getFirst());
            return null;
        })).shots(t, 12).at(14, () -> {
            t.check("the streak is full", CombatAttachments.streak(t.player()) == 3, CombatAttachments.streak(t.player()));
            t.check("he goes on with his blow", t.server(p -> Strikes.of(gorm).busy() && !Stagger.active(gorm)), "");
            t.check("and nobody sees him open", FoeMove.of(gorm) == null || !FoeMove.of(gorm).open(), FoeMove.of(gorm));
        });
    }

    private Scene death() {
        Scene scene = new Scene("gorm-death").at(-10, () -> {
            begin();
            doll();
        }).at(2, () -> {
            t.orbit(140, 8, 7);
            t.server(p -> {
                act(Gorm.Act.UP, Stance.FREE, true);
                return null;
            });
        }).at(10, () -> t.server(p -> {
            gorm.kill();
            return null;
        })).shots(t, 16, 22, 30, 36, 40, 50, 62, 72, 80, 86, 92);
        return scene.at(100, () -> t.check("nothing is left of him", gorm.isRemoved(), gorm.getRemovalReason()));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("doomforge", path);
    }

    private Scene items() {
        return new Scene("gorm-items").at(-10, () -> {
            begin();
            t.give(0, new ItemStack(GormEntities.EGG.get()));
        }).at(4, () -> {
            t.shot("egg");
            String egg = t.player().getInventory().getItem(0).getHoverName().getString();
            String name = GormEntities.GORM.get().getDescription().getString();
            t.check("he and his egg have a name", !egg.contains(".") && !name.contains("."), egg + ", " + name);
            t.check("the config gives the numbers of the design", GormConfig.gorm().equals(GormTuning.defaults()) && GormConfig.enabled(),
                    GormConfig.gorm());
            t.check("he is a boss for everybody", GormEntities.GORM.get().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES), "");
            t.pitch = 40;
        }).at(6, () -> t.tap(keys.keyUse)).at(14, () -> {
            t.shot("out");
            List<Gorm> out = t.server(p -> p.serverLevel().getEntitiesOfClass(Gorm.class, p.getBoundingBox().inflate(12)));
            t.check("he comes out of it", out.size() == 1, out);
            if (out.isEmpty()) {
                return;
            }
            Gorm he = out.getFirst();
            t.check("with his numbers", t.server(p -> he.getHealth() == 180 && he.getArmorValue() == 14 && he.getBbHeight() == 3.4F),
                    he.getHealth() + " " + he.getArmorValue());
            t.check("no portal, no lead, no boat, no end", t.server(p -> !he.canUsePortal(true) && !he.canBeLeashed() && he.requiresCustomPersistence()
                    && !he.startRiding(EntityType.BOAT.create(p.serverLevel()))), "");
            t.server(p -> {
                p.server.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
                return null;
            });
            gorm = he;
        }).at(24, () -> {
            t.check("in Peaceful there is nobody", gorm.isRemoved(), gorm.getRemovalReason());
            t.server(p -> {
                p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                return null;
            });
        });
    }

    // A real foundry.

    private void build() {
        if (origin != null) {
            return;
        }
        FoundryLayout layout = FoundryLayout.of(SEED);
        rooms = new ArrayList<>(layout.rooms());
        rooms.set(rooms.indexOf(layout.entrance()), DungeonScenes.gated(layout.entrance(), RISE));
        origin = t.server(p -> DungeonScenes.dry(rooms, BlockPos.containing(t.x + 400, 60, t.z + 1200)));
        whole();
    }

    /** As the world would make it: with traps and stones. */
    private void whole() {
        traps.clear();
        t.server(p -> {
            ServerLevel level = p.serverLevel();
            p.setNoGravity(true);
            p.teleportTo(level, origin.getX(), origin.getY() + 60, origin.getZ(), 0, 0);
            int[] heart = Rooms.doorHeart(find(RoomKind.HALL));
            level.setBlockAndUpdate(origin.offset(heart[0], heart[1], heart[2]), Blocks.AIR.defaultBlockState());
            RoomBuilder.buildAll(level, rooms, origin, new RoomBuilder.Dressing() {
                @Override
                public void trap(ServerLevelAccessor in, BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
                    RoomBuilder.Dressing.REAL.trap(in, pos, plan, arena);
                    traps.add(new Trap(pos, plan, arena));
                }

                @Override
                public void stele(ServerLevelAccessor in, BlockPos pos, Direction facing, String text) {
                    RoomBuilder.Dressing.REAL.stele(in, pos, facing, text);
                }
            });
            return null;
        });
        arena = traps.stream().map(Trap::arena).filter(a -> a != null).findFirst().orElseThrow();
    }

    private Room find(RoomKind kind) {
        return rooms.stream().filter(r -> r.kind() == kind).findFirst().orElseThrow();
    }

    /** In the hall: blocks from its middle, away from the door and to the right of whoever comes in. */
    private Vec3 in(double ahead, double right) {
        Vec3 centre = Vec3.atBottomCenterOf(arena.centre());
        Vec3 way = centre.subtract(Vec3.atBottomCenterOf(arena.entrance())).multiply(1, 0, 1).normalize();
        return centre.add(way.scale(ahead)).add(-way.z * right, 0, way.x * right);
    }

    private static float yaw(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90;
    }

    private void stand(Vec3 at, Vec3 looks, float pitch) {
        t.server(p -> {
            p.setNoGravity(false);
            p.teleportTo(p.serverLevel(), at.x, at.y, at.z, yaw(at, looks), pitch);
            return null;
        });
    }

    private Scene hall(String name) {
        return new Scene(name).at(-10, () -> {
            begin();
            t.renderDistance(6);
            t.holdLook = false;
            gorm = null;
            build();
            traps.stream().filter(trap -> trap.arena() != null).forEach(trap -> t.server(p -> {
                // Also after he has died in the scene before.
                RoomBuilder.Dressing.REAL.trap(p.serverLevel(), trap.pos(), trap.plan(), trap.arena());
                return null;
            }));
            armoured();
            mending();
            stand(Vec3.atBottomCenterOf(arena.entrance()), in(0, 0), 0);
            awake = 0;
        // Whoever is put in a chunk that is still on its way out goes to the disk with it, and comes back as somebody
        // else: a Gorm who thinks, in place of the one who only does what he is told.
        }).until(-1, "the hall is awake", 200, () -> {
            awake = t.server(p -> p.serverLevel().isPositionEntityTicking(BlockPos.containing(in(0, 0)))
                    && p.serverLevel().areEntitiesLoaded(ChunkPos.asLong(BlockPos.containing(in(0, 0))))) ? awake + 1 : 0;
            return awake >= 5;
        });
    }

    /** Ticks in a row in which the middle of the hall has been alive. */
    private int awake;

    private void end() {
        for (KeyMapping key : List.of(keys.keyUp, keys.keyDown, keys.keyLeft, keys.keyRight, keys.keyUse, keys.keyAttack, keys.keyJump,
                keys.keySprint)) {
            t.release(key);
        }
        t.renderDistance(4);
        if (gorm != null) {
            t.server(p -> {
                gorm.discard();
                return null;
            });
        }
    }

    private void armoured() {
        t.give(0, new ItemStack(t.playing("gorm-duel") ? Items.DIAMOND_SWORD : Items.IRON_SWORD));
        t.server(p -> {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
            return null;
        });
    }

    /** He only walks: a blow in between would hide that he cannot. */
    private void quiet() {
        t.server(p -> {
            try {
                var next = GormMind.class.getDeclaredField("nextAt");
                next.setAccessible(true);
                var mind = Rival.class.getDeclaredMethod("mind");
                mind.setAccessible(true);
                next.setLong(mind.invoke(gorm), p.level().getGameTime() + 20);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            return null;
        });
    }

    private void tough() {
        t.server(p -> {
            p.setHealth(20);
            return null;
        });
    }

    /** Nothing hurts whoever has just come into a world. */
    private static void mortal(ServerPlayer p) {
        try {
            var spared = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            spared.setAccessible(true);
            spared.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        p.invulnerableTime = 0;
    }

    /** His pillars as when they were built. */
    private void mending() {
        t.server(p -> {
            for (BlockPos foot : arena.pillars()) {
                each((x, row, z) -> p.serverLevel().setBlockAndUpdate(foot.offset(x, row, z), Pillar.state(x, row, z)));
            }
            return null;
        });
    }

    private interface Place {
        void at(int x, int row, int z);
    }

    private static void each(Place place) {
        for (int row = 0; row < Pillar.HEIGHT; row++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    place.at(x, row, z);
                }
            }
        }
    }

    /** Blocks of that pillar that are as they were built, out of ninety. */
    private int left(BlockPos foot) {
        return t.server(p -> {
            int[] count = {0};
            each((x, row, z) -> count[0] += p.serverLevel().getBlockState(foot.offset(x, row, z)).equals(Pillar.state(x, row, z)) ? 1 : 0);
            return count[0];
        });
    }

    private int whole(List<BlockPos> feet) {
        return (int) feet.stream().filter(foot -> left(foot) == 90).count();
    }

    @Nullable
    private Gorm he() {
        return t.server(p -> p.serverLevel().getEntitiesOfClass(Gorm.class, new AABB(arena.centre()).inflate(40)).stream()
                .findFirst().orElse(null));
    }

    private Gorm shown() {
        return t.mc.level.getEntity(gorm.getId()) instanceof Gorm g ? g : gorm;
    }

    /** Straight into the hall without the way down: he is there and settled, and the trap is his. */
    private void bring(boolean thinks) {
        t.server(p -> {
            p.serverLevel().setBlockAndUpdate(arena.trap(), Blocks.AIR.defaultBlockState());
            gorm = thinks ? new Gorm(GormEntities.GORM.get(), p.serverLevel()) : new Gorm(GormEntities.GORM.get(), p.serverLevel()) {
                @Override
                protected void customServerAiStep() {
                    try {
                        for (String name : List.of("rain")) {
                            var method = Gorm.class.getDeclaredMethod(name, ServerLevel.class);
                            method.setAccessible(true);
                            method.invoke(this, (ServerLevel) level());
                        }
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }

                @Override
                protected void registerGoals() {}
            };
            Vec3 at = in(0, 0);
            gorm.moveTo(at.x, at.y, at.z, 0, 0);
            gorm.setPersistenceRequired();
            p.serverLevel().addFreshEntity(gorm);
            gorm.settle(arena);
            if (!thinks) {
                show(Gorm.class, gorm, "ACT", (byte) Gorm.Act.UP.ordinal());
                show(Rival.class, gorm, "DRAWN", true);
            }
            return null;
        });
    }

    private void put(Vec3 at, Vec3 looks) {
        t.server(p -> {
            Strikes.of(gorm).cut();
            gorm.getNavigation().stop(); // Or he goes on along the way he had from where he was.
            gorm.setDeltaMovement(Vec3.ZERO);
            gorm.moveTo(at.x, at.y, at.z, yaw(at, looks), 0);
            gorm.setYHeadRot(gorm.getYRot());
            gorm.setYBodyRot(gorm.getYRot());
            return null;
        });
    }

    private void strike(Attack attack) {
        t.server(p -> {
            gorm.setTarget(p);
            t.check("he can strike", Strikes.of(gorm).start(attack, p), attack.blows().getFirst().id() + " " + gorm.getRemovalReason()
                    + " of " + p.serverLevel().getEntitiesOfClass(Gorm.class, new AABB(arena.centre()).inflate(40)).size());
            return null;
        });
    }

    private float took(String what) {
        return (float) hits.stream().filter(h -> h.target() instanceof ServerPlayer && h.what().equals(what)).mapToDouble(Hit::amount).sum();
    }

    private int times(String what) {
        return (int) hits.stream().filter(h -> h.target() instanceof ServerPlayer && h.what().equals(what)).count();
    }

    private BlockState state(BlockPos pos) {
        return t.server(p -> p.serverLevel().getBlockState(pos));
    }

    private int count(java.util.function.Predicate<BlockState> what) {
        Rooms.Box b = Rooms.box(find(RoomKind.HALL));
        return t.server(p -> (int) BlockPos.betweenClosedStream(origin.offset(b.minX(), b.minY(), b.minZ()),
                origin.offset(b.maxX(), b.maxY(), b.maxZ())).filter(at -> what.test(p.serverLevel().getBlockState(at))).count());
    }

    private EmberTrapEntity trap() {
        return t.server(p -> (EmberTrapEntity) p.serverLevel().getBlockEntity(arena.trap()));
    }

    /** Both fires, the great door, a walk in, the smoke, and he gets up. */
    private Scene door() {
        List<BlockPos> fires = new ArrayList<>();
        Scene scene = hall("gorm-door").at(-9, () -> {
            fires.clear();
            rooms.stream().filter(r -> r.kind() == RoomKind.CRUCIBLE).forEach(r -> {
                int[] at = Rooms.crucible(r);
                fires.add(origin.offset(at[0], at[1], at[2]));
            });
            stand(Vec3.atBottomCenterOf(arena.entrance()), in(0, 0), 0);
        }).at(20, () -> {
            t.shot("shut");
            t.check("the door is shut", count(s -> s.getBlock() instanceof FoundryDoorBlock && !s.getValue(FoundryDoorBlock.OPEN)) == 30, "");
            t.check("nobody woke behind it", trap().phase() == TrapClock.Phase.ARMED, trap().phase());
        });
        for (int i = 0; i < 2; i++) {
            int n = i;
            scene.at(22 + 50 * i, () -> {
                BlockPos fire = fires.get(n);
                Vec3 at = t.server(p -> {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        BlockPos foot = fire.relative(side, 2);
                        for (int down = 0; down < 3; down++) {
                            BlockPos here = foot.below(down);
                            if (p.serverLevel().getBlockState(here).isAir() && p.serverLevel().getBlockState(here.above()).isAir()
                                    && p.serverLevel().getBlockState(here.below()).isSolid()) {
                                return Vec3.atBottomCenterOf(here);
                            }
                        }
                    }
                    return Vec3.atBottomCenterOf(fire.above());
                });
                stand(at, Vec3.atBottomCenterOf(fire), 40);
                t.server(p -> {
                    // Whoever guards it is of another scene.
                    traps.stream().filter(trap -> trap.arena() == null && trap.pos().closerThan(fire, 14))
                            .forEach(trap -> p.serverLevel().setBlockAndUpdate(trap.pos(), Blocks.AIR.defaultBlockState()));
                    return null;
                });
            }).at(44 + 50 * i, () -> t.tap(keys.keyUse)).at(48 + 50 * i, () -> {
                t.shot("fire" + n);
                t.check("fire " + n + " burns", state(fires.get(n)).getValue(CrucibleBlock.LIT), state(fires.get(n)));
            });
        }
        return scene.at(122, () -> stand(Vec3.atBottomCenterOf(arena.entrance()), in(0, 0), 0)).at(230, () -> {
            t.shot("open");
            t.check("the way is free", count(s -> s.getBlock() instanceof FoundryDoorBlock) == 1, "");
        }).during(231, 267, () -> t.press(keys.keyUp)).at(268, () -> t.release(keys.keyUp)).during(232, 330, () -> {
            tough();
            if (since == 0 && trap().phase() == TrapClock.Phase.RISING) {
                since = 1;
                t.shot("smoke");
            }
            if (gorm == null) {
                gorm = he();
                if (gorm != null) {
                    seen = 0;
                    t.shot("comes");
                }
            } else {
                seen++;
                if (seen == 4 || seen == 14 || seen == 24 || seen == 34 || seen == 48) {
                    t.shot("he" + seen);
                }
                if (seen == 40) {
                    t.check("he gets up before he does anything", t.server(p -> gorm.mood()) == Mood.STARING
                            && !t.server(p -> Strikes.of(gorm).busy()), t.server(p -> gorm.mood()));
                }
            }
        }).at(330, () -> {
            t.check("the trap woke him", gorm != null && trap().phase() == TrapClock.Phase.OUT, trap().phase());
            t.check("in the middle of his hall", gorm != null && gorm.arena() != null && gorm.arena().equals(arena), gorm);
        }).during(331, 420, this::tough).shots(t, 345, 370, 395, 420).at(421, () -> {
            t.check("and he fights", t.server(p -> gorm.mood()) == Mood.FIGHTING, t.server(p -> gorm.mood()));
            end();
        });
    }

    /** Each blow by itself, with its numbers: on whoever stands there and on whoever does what it asks for. */
    private Scene blows() {
        GormBlows b = new GormBlows(1);
        double[] walked = new double[1];
        // Iron armour, 15 points: what Minecraft leaves of 11, 10, 6, 7 and 14.
        Scene scene = hall("gorm-blows").at(0, () -> bring(false));
        int at = 30;
        at = one(scene, at, "stomp", b.stomp(false), 2.5, 0, 60, (n) -> { });
        // It lands on 24 and its ring is under them until 29: the feet are high enough from the 2nd tick of a jump to the 9th.
        at = one(scene, at, "stomp-jumped", b.stomp(false), 2.5, 0, 60, jumpAt(21));
        at = one(scene, at, "wave", b.stomp(false), 7, 0, 60, n -> { });
        // The ring gets this far on 36 and 37.
        at = one(scene, at, "wave-jumped", b.stomp(false), 7, 0, 60, jumpAt(31));
        at = one(scene, at, "sweep", b.sweep(false), 3, 0, 50, n -> { });
        at = one(scene, at, "sweep-behind", b.sweep(false), -2.4, 0, 50, n -> { });
        at = one(scene, at, "rain", b.rain(), 8, 0, 130, n -> { });
        Set<Integer> balls = new HashSet<>();
        at = one(scene, at, "rain-walked", b.rain(), -9, -1.8, 115, n -> {
            if (n == 1) {
                balls.clear();
            }
            // A walk past him from one side of the hall to the other, between him and the pillars, without running. Not around
            // him: a lap is short, and whoever comes back to where they were finds the embers of what fell there.
            if (n > 20 && n < 110) {
                t.player().setYRot(yaw(t.player().position(), in(14, -1.8)));
                t.press(keys.keyUp);
            }
            balls.addAll(t.server(p -> p.serverLevel().getEntitiesOfClass(FloorMark.class, new AABB(arena.centre()).inflate(40)).stream()
                    .map(Entity::getId).toList()));
            if (n == 110) {
                walked[0] = t.player().position().distanceTo(in(-11, -1.8));
                t.release(keys.keyUp);
            }
        });
        at = one(scene, at, "charge", b.charge(), 9, 0, 115, n -> { });
        at = one(scene, at, "charge-dodged", b.charge(), 9, 0, 115, n -> {
            if (n == 28) {
                t.player().setYRot(yaw(t.player().position(), shown().position()));
                t.press(keys.keyRight);
                t.tap(MobilityKeys.DASH);
            }
            if (n == 36) {
                t.release(keys.keyRight);
            }
        });
        scene.at(at, () -> {
            t.check("the stomp hits who is under it, and its wave not again", near(got("stomp"), 11) && times.get("stomp") == 1, sums);
            t.check("one jump clears both", got("stomp-jumped") == 0, sums);
            t.check("the wave reaches further", near(got("wave"), 6), sums);
            t.check("and is jumped", got("wave-jumped") == 0, sums);
            t.check("the arm hits who is in front", near(got("sweep"), 10), sums);
            t.check("and not who is behind", got("sweep-behind") == 0, sums);
            t.check("the slag falls on who stands still", got("rain") > 0, sums);
            t.check("it is thrown at who walks too", balls.size() >= 3 && walked[0] > 15, balls.size() + " in " + walked[0] + " blocks");
            t.check("and never on who walks", got("rain-walked") == 0, sums);
            t.check("the charge runs over who stands there, once", near(got("charge"), 14) && times.get("charge") == 1, sums);
            t.check("and not who steps aside at the last moment", got("charge-dodged") == 0, sums);
            end();
        });
        return scene;
    }

    private final Map<String, Float> sums = new TreeMap<>();
    private final Map<String, Integer> times = new TreeMap<>();

    private float got(String name) {
        return sums.getOrDefault(name, -1F);
    }

    /** That much before an armour of fifteen points without toughness. */
    private static boolean near(float got, float blow) {
        float left = blow * (1 - Math.max(15F / 5, 15 - blow / 2) / 25);
        return Math.abs(got - left) < 0.15;
    }

    private interface Turn {
        void tick(int n);
    }

    /** A jump that far into the blow, by his own clock: the scene and he do not count together for so long. */
    private Turn jumpAt(int elapsed) {
        boolean[] jumped = new boolean[1];
        return n -> {
            if (n == 1) {
                jumped[0] = false;
            }
            if (!jumped[0] && t.server(p -> Strikes.of(gorm).busy() && Strikes.of(gorm).elapsed() >= elapsed)) {
                jumped[0] = true;
                t.tap(keys.keyJump);
            }
        };
    }

    /** @return the tick at which the next one can begin */
    private int one(Scene scene, int at, String name, Attack attack, double ahead, double aside, int lasts, Turn player) {
        scene.at(at, () -> {
            put(in(-2, 0), in(5, 0));
            stand(in(-2 + ahead, aside), in(-2, 0), 5);
        }).at(at + 6, () -> t.server(p -> {
            p.setHealth(20);
            mortal(p);
            hits.clear();
            return null;
        })).until(at + 8, "he has rested", 60, () -> t.server(p -> Strikes.of(gorm).ready())).at(at + 8, () -> strike(attack)).during(at + 9, at + 8 + lasts, () -> { });
        for (int n = 1; n <= lasts; n++) {
            int tick = n;
            scene.at(at + 8 + n, () -> player.tick(tick));
        }
        int impact = attack.firstImpact();
        scene.at(at + 8 + impact - 3, () -> t.shot(name + "-warns"));
        scene.at(at + 8 + impact + (name.startsWith("charge") ? 6 : name.startsWith("rain") ? 34 : 4), () -> t.shot(name));
        return scene.at(at + 9 + lasts, () -> {
            List<Hit> on = hits.stream().filter(h -> h.target() instanceof ServerPlayer).toList();
            sums.put(name, (float) on.stream().mapToDouble(Hit::amount).sum());
            times.put(name, on.size());
            t.server(p -> {
                p.serverLevel().getEntitiesOfClass(FloorMark.class, p.getBoundingBox().inflate(40)).forEach(Entity::discard);
                return null;
            });
        }) == null ? 0 : at + 10 + lasts;
    }

    /** Into a pillar of each side of the hall, and then with none left. */
    private Scene runs() {
        GormBlows b = new GormBlows(1);
        Scene scene = hall("gorm-runs").at(0, () -> {
            // Somebody who does not think but whose mind is asked: a real one, kept quiet.
            bring(false);
        });
        int at = 80;
        for (int i = 0; i < 3; i++) {
            int n = i;
            scene.at(at, () -> {
                Vec3 foot = Vec3.atBottomCenterOf(arena.pillars().get(n));
                Vec3 from = foot.add(in(0, 0).subtract(foot).multiply(1, 0, 1).normalize().scale(10));
                put(from, foot);
                spot = foot;
                Vec3 way = foot.subtract(from).multiply(1, 0, 1).normalize();
                t.film(foot.subtract(way.scale(7)).add(way.z * 6, 4.5, -way.x * 6), foot.add(0, 2.5, 0));
                stand(foot.subtract(way.scale(2.6)), from, 5);
                before = left(arena.pillars().get(n));
                hits.clear();
            }).at(at + 6, () -> t.server(p -> {
                p.setHealth(20);
                mortal(p);
                return null;
            })).at(at + 8, () -> strike(b.charge())).at(at + 8 + 28, () -> {
                t.player().setYRot(yaw(t.player().position(), shown().position()));
                t.press(keys.keyRight);
                t.tap(MobilityKeys.DASH);
            }).at(at + 8 + 33, () -> t.release(keys.keyRight)).during(at + 40, at + 60, () -> {
                t.player().setYRot(yaw(t.player().position(), spot));
                t.player().setXRot(-5);
            }).at(at + 8 + 28, () -> t.shot("ready" + n)).at(at + 8 + 36, () -> t.shot("run" + n)).at(at + 48, () -> t.shot("hits" + n))
                    .at(at + 52, () -> t.shot("falls" + n)).at(at + 58, () -> t.shot("down" + n)).at(at + 70, () -> t.shot("open" + n)).at(at + 60, () -> {
                t.check("pillar " + n + " stood and is gone", before == 90 && left(arena.pillars().get(n)) == 0,
                        before + " -> " + left(arena.pillars().get(n)));
                t.check("he is on his knees with the core in sight", t.server(p -> Stagger.active(gorm)), "");
                t.check("and nobody beside it was hurt", hits.stream().noneMatch(h -> h.target() instanceof ServerPlayer), summary());
                t.check("nothing is left on the floor", t.server(p -> p.serverLevel().getEntitiesOfClass(ItemEntity.class,
                        new AABB(arena.centre()).inflate(20)).size()) == 0, "");
            });
            at += 150;
        }
        return scene.at(at, () -> t.server(p -> {
            for (BlockPos foot : arena.pillars()) {
                each((x, row, z) -> p.serverLevel().setBlockAndUpdate(foot.offset(x, row, z), Blocks.AIR.defaultBlockState()));
            }
            return null;
        })).at(at + 3, () -> t.film(in(8, 9).add(0, 4, 0), in(9, 0).add(0, 1.5, 0))).at(at + 5, () -> wall(b)).at(at + 42, () -> t.shot("wall")).at(at + 50, () -> t.shot("stops")).at(at + 115, () -> {
            t.check("into a wall he does not kneel", !t.server(p -> Stagger.active(gorm)), "");
            wall(b);
        }).at(at + 225, () -> wall(b)).during(at + 230, at + 350, () -> {
            if (!over && t.server(p -> Stagger.active(gorm))) {
                over = true;
                t.shot("breaks");
            }
        }).at(at + 350, () -> {
            t.check("with none left, the third one breaks him", over, "");
            t.check("he is still in his hall", t.server(p -> gorm.position().distanceTo(in(0, 0))) < 17, gorm.position());
            end();
        });
    }

    private void wall(GormBlows b) {
        put(in(4, 0), in(12, 0));
        stand(in(12, 0), in(4, 0), 5);
        t.server(p -> {
            p.setHealth(20);
            return null;
        });
        strike(b.charge());
        t.server(p -> {
            try {
                // It was not he who thought of it, and he would still count the last pillar as his.
                var brought = GormMind.class.getDeclaredField("brought");
                brought.setAccessible(true);
                brought.setBoolean(mindOf(gorm), false);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            return null;
        });
    }

    private static GormMind mindOf(Gorm gorm) {
        try {
            var mind = Gorm.class.getDeclaredMethod("gorm");
            mind.setAccessible(true);
            return (GormMind) mind.invoke(gorm);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The same sword against each part of his crust. */
    private Scene hurts() {
        Map<String, Float> lost = new TreeMap<>();
        Scene scene = hall("gorm-hurts").at(0, () -> {
            bring(false);
            lost.clear();
        });
        int at = 30;
        for (String how : List.of("front", "behind", "open")) {
            scene.at(at, () -> {
                put(in(0, 0), in(-5, 0));
                stand(in(how.equals("behind") ? 2.6 : -2.6, 0), in(0, 0), 0);
                if (how.equals("open")) {
                    t.server(p -> {
                        try {
                            var kneel = Gorm.class.getDeclaredMethod("kneel", int.class);
                            kneel.setAccessible(true);
                            kneel.invoke(gorm, mindOf(gorm).crashed(p.level().getGameTime()));
                            show(Rival.class, gorm, "STANCE", (byte) Stance.BROKEN.ordinal());
                        } catch (ReflectiveOperationException e) {
                            throw new IllegalStateException(e);
                        }
                        return null;
                    });
                }
            }).at(at + 14, () -> {
                before = t.health(gorm);
                t.tap(keys.keyAttack);
            }).at(at + 20, () -> t.shot(how)).at(at + 26, () -> lost.put(how, before - t.health(gorm)));
            at += 40;
        }
        return scene.at(at, () -> {
            t.check("from the front almost nothing", lost.get("front") > 0 && lost.get("front") < 1, lost);
            t.check("from behind, a good part", lost.get("behind") > lost.get("front") * 2.5, lost);
            t.check("open, all of it", lost.get("open") > lost.get("behind") * 1.4, lost);
            t.check("arrows from outside do nothing", t.server(p -> {
                float had = gorm.getHealth();
                Vec3 out = Vec3.atBottomCenterOf(arena.entrance());
                p.teleportTo(p.serverLevel(), out.x, out.y, out.z, 0, 0);
                gorm.invulnerableTime = 0;
                gorm.hurt(p.damageSources().playerAttack(p), 50);
                return gorm.getHealth() == had;
            }), "");
            end();
        });
    }

    /** He kills: the tombstone waits outside, and he and his hall are as new. */
    private Scene loses() {
        return hall("gorm-loses").at(0, () -> {
            stand(in(-8, 0), in(0, 0), 0);
        }).during(1, 90, () -> {
            tough();
            gorm = gorm == null ? he() : gorm;
        }).at(91, () -> t.server(p -> {
            gorm.setHealth(60);
            for (BlockPos foot : arena.pillars().subList(0, 2)) {
                each((x, row, z) -> p.serverLevel().setBlockAndUpdate(foot.offset(x, row, z), Blocks.AIR.defaultBlockState()));
            }
            t.give(3, new ItemStack(Items.DIAMOND, 7));
            mortal(p);
            p.setHealth(1);
            Strikes.harm(gorm, new GormBlows(1).stomp(false).blows().getFirst(), p);
            return null;
        })).at(94, () -> {
            t.check("he killed", t.player().isDeadOrDying(), t.player().getHealth());
            t.server(p -> {
                var graves = Graves.of(p).all();
                t.check("one tombstone, in the vestibule", graves.size() == 1 && graves.getFirst().spot().at()
                        .distanceTo(Vec3.atBottomCenterOf(arena.entrance())) < 2, graves.isEmpty() ? "none" : graves.getFirst().spot());
                return null;
            });
        }).at(100, () -> {
            t.player().respawn();
            t.mc.gui.getChat().clearMessages(true);
        }).at(106, () -> {
            t.mc.setScreen(null);
            stand(Vec3.atBottomCenterOf(arena.entrance()), in(0, 0), 0);
            t.server(p -> {
                // To look from inside without being seen.
                p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                return null;
            });
        }).at(107, () -> t.watch(in(-9, 0).add(0, 4, 0), in(0, 0).add(0, 1.5, 0))).shots(t, 130, 160, 190, 230).at(300, () -> {
            // The hall was unloaded when its player came back to life far away.
            gorm = he();
            t.shot("again");
            t.check("the same one is there, whole and seated", t.server(p -> !gorm.isRemoved() && gorm.getHealth() == gorm.getMaxHealth()
                    && gorm.mood() == Mood.IDLE) && shown().act() == Gorm.Act.SEATED, t.server(p -> gorm.mood() + " " + gorm.getHealth()));
            t.check("in the middle", t.server(p -> gorm.position().distanceTo(in(0, 0))) < 2.5, gorm.position());
            t.check("and his six pillars stand", whole(arena.pillars()) == 6, whole(arena.pillars()));
        }).at(305, () -> {
            // Not in the same tick: the picture is taken in the next frame, and this throws away the land.
            t.server(p -> {
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.removeData(Graves.DATA);
                return null;
            });
            end();
        });
    }

    /** Whoever has had enough goes out through the door, and he does not follow them. */
    private Scene leaves() {
        return hall("gorm-leaves").at(0, () -> stand(in(-8, 0), in(0, 0), 0)).during(1, 120, () -> {
            tough();
            gorm = gorm == null ? he() : gorm;
        }).at(121, () -> t.server(p -> {
            gorm.setHealth(60);
            Vec3 at = in(6, 6);
            gorm.moveTo(at.x, at.y, at.z);
            for (BlockPos foot : arena.pillars().subList(0, 3)) {
                each((x, row, z) -> p.serverLevel().setBlockAndUpdate(foot.offset(x, row, z), Blocks.AIR.defaultBlockState()));
            }
            hits.clear();
            return null;
        })).at(122, () -> stand(Vec3.atBottomCenterOf(arena.entrance()).add(in(-2, 0).subtract(in(0, 0))), in(0, 0), 0)).at(240, () -> {
            t.shot("walks");
            t.check("he lets go of whoever has left", t.server(p -> gorm.getTarget() == null), t.server(p -> gorm.mood()));
        }).at(420, () -> {
            t.shot("sits");
            t.check("he is home, whole and seated", t.server(p -> !gorm.isRemoved() && gorm.getHealth() == gorm.getMaxHealth()
                    && gorm.mood() == Mood.IDLE), t.server(p -> gorm.mood() + " " + gorm.getHealth() + " " + gorm.position()));
            t.check("in the middle", t.server(p -> gorm.position().distanceTo(in(0, 0))) < 1.5, gorm.position());
            t.check("nothing of his came through the door", hits.stream().noneMatch(h -> h.target() instanceof ServerPlayer), summary());
            t.check("and his six pillars stand", whole(arena.pillars()) == 6, whole(arena.pillars()));
        }).at(425, this::end);
    }

    /** Wherever he was left and wherever he looks, he walks to his place: he does not go round and round on the way. */
    private Scene home() {
        double[][] from = {{-5, 5, 90}, {5, -5, 180}, {-3, 5.5, 90}, {0.5, 5.5, 0}, {5.4, 6, 270}, {-11, 3, 90}, {5.5, 0, 270}, {10, 10, 270}};
        int[] at = new int[2];
        List<Integer> took = new ArrayList<>();
        List<String> round = new ArrayList<>();
        Scene scene = hall("gorm-home").at(0, () -> {
            bring(true);
            took.clear();
            round.clear();
        });
        for (int i = 0; i < from.length; i++) {
            double[] place = from[i];
            int tick = 20 + 10 * i;
            scene.at(tick, () -> {
                at[0] = 0;
                t.server(p -> {
                    Vec3 to = in(place[0], place[1]);
                    gorm.getNavigation().stop();
                    gorm.setDeltaMovement(Vec3.ZERO);
                    gorm.moveTo(to.x, to.y, to.z, (float) place[2], 0);
                    return null;
                });
            }).until(tick + 5, "he is home", 400, () -> {
                at[0]++;
                return t.server(p -> gorm.mood() == Mood.IDLE);
            }).at(tick + 5, () -> {
                took.add(at[0]);
                // Straight home he goes three blocks in a second at the very least, and he turns right round in a second and a half.
                double most = 45 + Math.hypot(place[0], place[1]) / 0.15;
                if (at[0] > most) {
                    round.add("from " + place[0] + " " + place[1] + ": " + at[0] + " of " + Math.round(most));
                }
            });
        }
        return scene.at(20 + 10 * from.length, () -> {
            t.check("he walks home without going round", round.isEmpty(), round + " in " + took);
            end();
        });
    }

    /** The world is closed in the middle of the fight. */
    private Scene saved() {
        return hall("gorm-saved").at(0, () -> stand(in(-8, 0), in(0, 0), 0)).during(1, 90, () -> {
            tough();
            gorm = gorm == null ? he() : gorm;
        }).at(91, () -> t.server(p -> {
            gorm.setHealth(60);
            for (BlockPos foot : arena.pillars().subList(2, 4)) {
                each((x, row, z) -> p.serverLevel().setBlockAndUpdate(foot.offset(x, row, z), Blocks.AIR.defaultBlockState()));
            }
            Vec3 at = in(-13, 0);
            p.teleportTo(p.serverLevel(), at.x, at.y, at.z, 0, 0);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 600, 9, false, false));
            return null;
        })).at(93, t::leaveAndComeBack).at(94, () -> gorm = null).at(150, () -> {
            gorm = he();
            List<Gorm> all = t.server(p -> p.serverLevel().getEntitiesOfClass(Gorm.class, new AABB(arena.centre()).inflate(40)));
            t.check("one, and only one, is there", all.size() == 1, all.size());
            t.check("he began again", gorm != null && t.health(gorm) == 180 && arena.equals(gorm.arena()), gorm == null ? "" : t.health(gorm));
            t.check("the trap knows him", trap().phase() == TrapClock.Phase.OUT, trap().phase());
            t.shot("back");
        }).at(220, () -> {
            t.shot("later");
            t.check("the pillars came back", whole(arena.pillars()) == 6, whole(arena.pillars()));
        }).at(225, this::end);
    }

    /** Somebody has dug under the place where he sits. */
    private Scene pit() {
        double[] lowest = new double[1];
        return hall("gorm-pit").at(0, () -> {
            lowest[0] = 0;
            t.server(p -> {
                for (BlockPos at : BlockPos.betweenClosed(arena.centre().offset(-1, -2, -1), arena.centre().offset(1, -1, 1))) {
                    p.serverLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                }
                return null;
            });
            stand(in(-8, 0), in(0, 0), 0);
        }).during(1, 200, () -> {
            tough();
            gorm = gorm == null ? he() : gorm;
            if (gorm != null) {
                lowest[0] = Math.min(lowest[0], t.server(p -> gorm.getY()) - arena.centre().getY());
            }
        }).at(60, () -> t.shot("pit")).at(196, () -> t.watch(in(-9, 0).add(0, 4, 0), t.server(p -> gorm.position()).add(0, 1.5, 0))).at(201, () -> {
            t.shot("out");
            t.check("he fell into it", lowest[0] < -1.5, lowest[0]);
            double now = t.server(p -> gorm.getY()) - arena.centre().getY();
            t.check("and came out", now > -0.1, now);
            t.check("nobody else will", state(arena.centre().below()).isSolid(), state(arena.centre().below()));
        }).at(205, this::end);
    }

    /** Whoever presses against a pillar, at any side of it, is within his reach like anybody else. */
    private Scene pillarHugged() {
        int each = 400;
        Vec3[] sides = new Vec3[4];
        Scene scene = hall("gorm-pillar-hugged").at(0, () -> {
            Vec3 foot = Vec3.atBottomCenterOf(arena.pillars().getFirst());
            Vec3 out = foot.subtract(in(0, 0)).multiply(1, 0, 1).normalize();
            Vec3 aside = new Vec3(-out.z, 0, out.x);
            sides[0] = foot.add(out.scale(2.1));
            sides[1] = foot.add(aside.scale(2.1));
            sides[2] = foot.add(out.scale(-2.1));
            sides[3] = foot.add(aside.scale(-2.1));
            stand(in(-8, 0), in(0, 0), 0);
        }).during(1, 80 + 4 * each, () -> {
            tough();
            gorm = gorm == null ? he() : gorm;
        });
        for (int i = 0; i < 4; i++) {
            int side = i;
            int from = 80 + each * i;
            scene.at(from, () -> {
                mending();
                hits.clear();
                stand(sides[side], Vec3.atBottomCenterOf(arena.pillars().getFirst()), 0);
            }).at(from + each - 20, () -> t.shot("side" + side)).at(from + each - 1, () -> {
                var taken = hits.stream().filter(h -> h.target() instanceof ServerPlayer && h.amount() > 0).map(Hit::what).toList();
                t.check("no side of a pillar is safe: " + side, taken.size() >= 2, taken + " he at "
                        + t.server(p -> String.format(Locale.ROOT, "%.1f %s", gorm.position().distanceTo(p.position()), gorm.stance())));
            });
        }
        return scene.at(80 + 4 * each + 1, this::end);
    }

    private Scene wins() {
        boolean[] news = new boolean[1];
        return hall("gorm-wins").during(87, 164, () -> news[0] |= t.news() && t.mc.level.getEntity(gorm.getId()) != null)
                .at(0, () -> stand(in(-8, 0), in(0, 0), 0)).during(1, 85, () -> {
            tough();
            gorm = gorm == null ? he() : gorm;
        }).at(86, () -> {
            t.server(p -> {
                gorm.setHealth(1);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60, 9, false, false));
                gorm.invulnerableTime = 0;
                gorm.hurt(p.damageSources().playerAttack(p), 500);
                return null;
            });
            t.check("he falls", t.server(p -> gorm.isDeadOrDying()), t.health(gorm));
        }).shots(t, 90, 104, 116, 130, 150, 165).at(170, () -> {
            t.check("no news before his fall", !news[0], "");
            t.check("and after it, the embers", t.news(), "");
            t.check("his seal", t.server(p -> Progress.hasSeal(p, Seal.GORM)), "");
            t.check("his embers", t.server(p -> p.getInventory().countItem(BuiltInRegistries.ITEM.get(id("ember")))) >= 1
                    || t.server(p -> RivalRecord.victories(p, EmberSource.GORM)) == 1, "");
            Map<String, Integer> left = t.server(p -> {
                Map<String, Integer> all = new TreeMap<>();
                p.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(arena.centre()).inflate(20)).forEach(i ->
                        all.merge(BuiltInRegistries.ITEM.getKey(i.getItem().getItem()).getPath(), i.getItem().getCount(), Integer::sum));
                p.getInventory().items.forEach(i -> all.merge(BuiltInRegistries.ITEM.getKey(i.getItem()).getPath(), i.getCount(), Integer::sum));
                return all;
            });
            t.check("his weapon and something else", left.containsKey("anvilbreaker") && left.containsKey("vesperite_ingot"), left);
            t.check("the walls give in", count(s -> s.is(FoundryBlocks.PLATE.get()) && s.getValue(PlateBlock.SEALED)) == 0, "");
            int[] heart = Rooms.doorHeart(find(RoomKind.HALL));
            t.check("the way out opens", t.server(p -> p.serverLevel().getBlockEntity(origin.offset(heart[0], heart[1], heart[2]))
                    instanceof FoundryDoorEntity door && door.isOpen()), "");
            t.check("and nobody comes out again", trap().phase() == TrapClock.Phase.SPENT, trap().phase());
            end();
        }).at(171, () -> {
            // For the scenes that come after.
            whole();
            end();
        });
    }

    // Who lives in the other rooms.

    /** Who is told of each mob as it appears; null when no scene asks. On the server. */
    private volatile Consumer<Mob> arrives;

    /**
     * Walks into the room of that kind as anybody would, and looks at who comes out and where. Each is measured as it
     * appears: a game that stops to draw the room would find them already on their way.
     */
    private Scene company(RoomKind kind) {
        List<Mob> all = new CopyOnWriteArrayList<>();
        List<Trap> near = new ArrayList<>();
        Scene scene = new Scene("gorm-foundry-" + kind.name().toLowerCase(Locale.ROOT)).at(-10, () -> {
            begin();
            t.renderDistance(6);
            t.holdLook = false;
            all.clear();
            near.clear();
            gorm = null;
            build();
            armoured();
        });
        return scene.at(0, () -> {
            Rooms.Box b = Rooms.box(find(kind));
            AABB box = new AABB(b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1).move(origin);
            traps.stream().filter(trap -> box.contains(Vec3.atCenterOf(trap.pos()))).forEach(trap -> {
                near.add(trap);
                t.server(p -> {
                    RoomBuilder.Dressing.REAL.trap(p.serverLevel(), trap.pos(), trap.plan(), null);
                    return null;
                });
            });
            // Whoever waits next door has been met already.
            traps.stream().filter(trap -> trap.arena() == null && !near.contains(trap)).forEach(trap -> t.server(p ->
                    p.serverLevel().setBlockAndUpdate(trap.pos(), Blocks.AIR.defaultBlockState())));
            Room room = find(kind);
            Vec3 from = inside(room, 0, -8);
            stand(from, inside(room, 0, 8), 5);
            t.check("somebody waits in it", !near.isEmpty() || kind == RoomKind.PIT, near.size());
            arrives = mob -> {
                if (!box.intersects(mob.getBoundingBox())) {
                    return;
                }
                all.add(mob);
                var p = mob.level().players().getFirst();
                t.check(mob.getType().toShortString() + " comes out where it fits",
                        mob.level().noCollision(mob, mob.getBoundingBox().deflate(0.01)),
                        mob.position() + ", " + String.format(Locale.ROOT, "%.1f from the player", mob.distanceTo(p)));
                t.check("and not on top of anybody", mob.distanceTo(p) > 2.5, mob.distanceTo(p));
            };
        }).until(18, "the room is drawn", 200, t::loaded).at(24, () -> t.shot("in")).during(1, 260, () -> tough()).at(30, () -> {
            // To the embers, slowly.
            if (!near.isEmpty() && all.isEmpty()) {
                Vec3 to = Vec3.atBottomCenterOf(near.getFirst().pos());
                Vec3 from = t.player().position();
                Vec3 way = to.subtract(from);
                double stops = Math.max(0, way.length() - near.getFirst().plan().wake() + 1.5);
                Vec3 there = from.add(way.normalize().scale(stops));
                if (kind == RoomKind.PIT) {
                    // The first of the leaps that it can see.
                    there = Rooms.leaps(find(kind)).stream().map(pad -> Vec3.atBottomCenterOf(origin.offset(pad[0], pad[1], pad[2])))
                            .filter(pad -> pad.distanceTo(to) < near.getFirst().plan().wake() - 1).findFirst().orElseThrow();
                }
                stand(kind == RoomKind.PIT ? there : new Vec3(there.x, from.y, there.z), to, 5);
            }
        }).at(70, () -> t.shot("out")).at(110, () -> t.shot("near")).at(180, () -> t.shot("fight")).at(255, () -> t.shot("after")).at(261, () -> {
            arrives = null;
            int asked = near.stream().flatMap(trap -> trap.plan().groups().stream()).mapToInt(TrapPlan.Group::count).sum();
            t.check("all of them came", all.size() == asked, all.size() + " of " + asked);
            t.check("none is stuck in a wall", t.server(p -> all.stream().allMatch(m -> !m.isAlive() || !m.isInWall())), "");
            t.check("they fight whoever came", t.server(p -> all.stream().anyMatch(m -> m.getTarget() == p)), summary());
            t.server(p -> {
                all.forEach(Entity::discard);
                return null;
            });
            end();
        });
    }

    private Vec3 inside(Room room, double a, double c) {
        var right = room.in().turn(1);
        var ahead = room.ahead();
        return new Vec3(origin.getX() + 0.5 + room.cx() * Room.PITCH + right.dx * a + ahead.dx * c,
                origin.getY() + (room.lower() ? -Room.DROP : 0),
                origin.getZ() + 0.5 + room.cz() * Room.PITCH + right.dz * a + ahead.dz * c);
    }

    // A whole fight, with the keys and with nothing but what can be seen.

    private int clock;
    private int dashReady;
    private int nextStrike;
    private int strikeUntil;
    private int guardUntil;
    private int drinks;
    private int opened;
    private int runsSeen;
    private boolean wasOpen;
    private boolean wasRun;
    private int restSince;
    private double lastGap;
    private int waveSince;
    private Vec3 waveFrom = Vec3.ZERO;
    private float lowest;

    private Scene duel(int attempt) {
        return hall(attempt == 1 ? "gorm-duel" : "gorm-duel-again-" + attempt).at(0, () -> {
            duelWon &= attempt > 1;
            if (duelWon) {
                over = true;
                end();
                t.endScene();
                return;
            }
            lastDuel = attempt == 3;
            clock = dashReady = nextStrike = strikeUntil = guardUntil = drinks = opened = runsSeen = inHisWay = inHisWayAt = wentThrough = 0;
            waveSince = -100;
            wasOpen = wasRun = false;
            gains.clear();
            aimed.clear();
            lowest = 20;
            stand(in(-8, 0), in(0, 0), 0);
        }).during(1, 79, () -> gorm = gorm == null ? he() : gorm).during(80, 5600, this::play)
                .at(5601, () -> {
                    if (!duelWon && !over) {
                        falls();
                        t.check(lastDuel ? "the fight ends" : "it can last too long: the player tries again", !lastDuel, story());
                    }
                    end();
                });
    }

    /**
     * Wherever a run leaves him, he walks out of it; and wherever somebody stands, he gets to them. Along the axes of the
     * world and not of the hall: Minecraft looks for paths from the corner of a body, so one side is not like the other.
     */
    private Scene walls() {
        record Spot(String name, Vec3 his, Vec3 mine) {}
        List<Spot> spots = new ArrayList<>();
        Scene scene = hall("gorm-walls").at(0, () -> {
            Vec3 centre = in(0, 0);
            GormGround ground = new GormGround(arena.radius());
            for (int[] way : new int[][] {{15, 0}, {15, 8}, {8, 15}, {0, 15}, {-8, 15}, {-15, 8}, {-15, 0}, {-15, -8}, {-8, -15}, {0, -15},
                    {8, -15}, {15, -8}}) {
                double[] at = ground.within(way[0], way[1], 1);
                spots.add(new Spot("from " + way[0] + " " + way[1], centre.add(at[0], 0, at[1]), centre));
            }
            Vec3 foot = Vec3.atBottomCenterOf(arena.pillars().getFirst());
            for (int[] way : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
                spots.add(new Spot("beside a pillar " + way[0] + " " + way[1], centre, foot.add(way[0] * 1.9, 0, way[1] * 1.9)));
            }
            stand(in(-8, 0), in(0, 0), 0);
        }).during(1, 79, () -> gorm = gorm == null ? he() : gorm);
        for (int i = 0; i < 16; i++) {
            int which = i;
            int from = 80 + i * 110;
            // How near he has been since he last did anything but come, for how long he has not bettered it, and the longest.
            double[] walk = {99, 0, 0};
            scene.at(from, () -> put(spots.get(which).his(), spots.get(which).mine())).during(from + 1, from + 105, () -> {
                Spot spot = spots.get(which);
                tough();
                quiet();
                stand(spot.mine(), gorm.position(), 0);
                Vec3 now = gorm.position();
                boolean walks = t.server(p -> !Strikes.of(gorm).busy() && !gorm.open())
                        && now.subtract(spot.mine()).horizontalDistance() > 3.8;
                double far = now.subtract(spot.mine()).horizontalDistance();
                if (!walks || far < walk[0] - 0.5) {
                    walk[0] = walks ? far : 99;
                    walk[1] = 0;
                }
                walk[2] = Math.max(walk[2], ++walk[1]);
            }).at(from + 106, () -> t.check("he walks " + spots.get(which).name(), walk[2] < 45,
                    String.format(Locale.ROOT, "%.0f ticks without coming nearer", walk[2])));
        }
        // A run along a wall, at somebody who has his back to it.
        for (int i = 0; i < 8; i++) {
            int[] way = new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}[i];
            int from = 1850 + i * 90;
            Vec3[] start = new Vec3[1];
            Vec3[] aim = new Vec3[1];
            double[] far = new double[1];
            scene.at(from, () -> {
                Vec3 centre = in(0, 0);
                double wall = arena.radius() + 0.5;
                boolean corner = way[0] != 0 && way[1] != 0;
                // The corners are cut in steps of a block, and whoever leans on one stands in a notch of it.
                start[0] = corner ? centre.add(way[0] * 13.5, 0, way[1] * 8.5)
                        : centre.add(way[0] * (wall - 1) - way[1] * 6, 0, way[1] * (wall - 1) - way[0] * 6);
                Vec3 mine = corner ? centre.add(way[0] * 9.1, 0, way[1] * 14.1)
                        : centre.add(way[0] * (wall - 0.31) + way[1] * 5, 0, way[1] * (wall - 0.31) + way[0] * 5);
                aim[0] = mine;
                stand(mine, start[0], 0);
                Vec3 half = start[0].add(mine).scale(0.5);
                t.film(half.add(centre.subtract(half).normalize().scale(corner ? 4.5 : 7)).add(0, corner ? 5.5 : 4.5, 0), half.add(0, 1, 0));
            }).during(from + 1, from + 80, () -> {
                tough();
                if (aim[0] != null) {
                    // As soon as he is done with whatever he was doing.
                    put(start[0], aim[0]);
                    aim[0] = t.server(p -> {
                        gorm.setTarget(p);
                        return Strikes.of(gorm).start(new GormBlows(1).charge(), p);
                    }) ? null : aim[0];
                }
                double was = far[0];
                far[0] = Math.max(far[0], gorm.position().subtract(start[0]).horizontalDistance());
                for (int blocks : new int[] {1, 5}) {
                    if (was < blocks && far[0] >= blocks) {
                        t.shot("run " + way[0] + " " + way[1] + " after " + blocks);
                    }
                }
            }).at(from + 81, () -> t.check("he runs along the wall " + way[0] + " " + way[1], aim[0] == null && far[0] > 5.5,
                    String.format(Locale.ROOT, "%.1f blocks", far[0])));
        }
        return scene.at(2580, this::end);
    }

    /**
     * Three attempts: the player of these scenes reads him well, not perfectly. But every time he runs with a pillar right
     * in his way he has to fall, whoever wins.
     */
    private boolean duelWon;
    private boolean lastDuel;
    /** Runs with a pillar right in his way, when the one under way began or 0, and those that did not open him. */
    private int inHisWay;
    private int inHisWayAt;
    private int wentThrough;

    private void falls() {
        t.check("a pillar in his way always opens him", wentThrough == 0, wentThrough + " did not, of " + inHisWay);
    }

    private final List<Float> gains = new ArrayList<>();
    /** When he is about to run, how far from his way the nearest pillar is. */
    private final List<String> aimed = new ArrayList<>();

    private String story() {
        return String.format(Locale.ROOT, "%d s, lowest %.1f, %d drinks, opened %d of %d runs %s %s, %d pillars left, he has %.0f; %s",
                clock / 20, lowest, drinks, opened, runsSeen, gains, aimed, whole(arena.pillars()), t.health(gorm), summary());
    }

    private void play() {
        if (over) {
            return;
        }
        clock++;
        var me = t.player();
        Gorm it = shown();
        lowest = Math.min(lowest, me.getHealth());
        if (gorm.isDeadOrDying() || me.isDeadOrDying()) {
            over = true;
            falls();
            duelWon = !me.isDeadOrDying();
            t.check(duelWon || lastDuel ? "whoever reads him wins" : "he can win, too: the player tries again", duelWon || !lastDuel, story());
            end();
            if (me.isDeadOrDying()) {
                me.respawn();
            }
            t.mc.setScreen(null);
            t.endScene();
            return;
        }
        if (clock % 160 == 0 && clock < 1500) {
            t.shot("t" + clock);
        }
        FoeMove move = FoeMove.of(it);
        boolean open = it.open();
        if (open && !wasOpen) {
            opened++;
            inHisWayAt = 0;
            before = it.getHealth();
            t.shot("open" + opened);
        } else if (wasOpen && !open) {
            gains.add(before - it.getHealth());
        }
        wasOpen = open;
        if (inHisWayAt > 0 && clock - inHisWayAt > 60) {
            inHisWayAt = 0;
            wentThrough++;
        }
        boolean warns = move != null && move.phase(it, 0) == StrikePhase.WINDUP;
        int left = warns ? move.windup() - (int) move.elapsed(it, 0) : 99;
        boolean run = move != null && move.id().equals(GormBlows.CHARGE);
        runsSeen += run && !wasRun ? 1 : 0;
        wasRun = run;
        for (KeyMapping key : List.of(keys.keyUp, keys.keyDown, keys.keyLeft, keys.keyRight)) {
            t.release(key);
        }
        double apart = Math.hypot(it.getX() - me.getX(), it.getZ() - me.getZ());
        if (me.getHealth() < 11 && drinks < 4 && !warns && apart > 6) {
            drinks++;
            t.server(p -> {
                p.heal(8); // What a flask gives.
                return null;
            });
        }
        if (move != null && move.id().startsWith("gorm_stomp") && move.elapsed(it, 0) >= move.windup() && clock - waveSince > 12) {
            waveSince = clock;
            waveFrom = it.position();
        }
        if (guardUntil > clock) {
            look(it);
            return;
        }
        t.release(keys.keyUse);
        // What comes along the floor, and what comes from above.
        double front = (clock - waveSince) * GormBlows.WAVE.speed();
        double toWave = Math.hypot(waveFrom.x - me.getX(), waveFrom.z - me.getZ());
        double gap = toWave - front;
        double closing = Math.clamp(lastGap - gap, 0.2, 0.9);
        lastGap = gap;
        if (front < 11 && toWave < 11.5 && gap > -0.5 && gap < closing * 3.6 && me.onGround()) {
            t.tap(keys.keyJump);
        }
        if (!me.onGround() && clock - waveSince < 20) {
            return; // To run in the air is to go with the wave.
        }
        if (warns && move.id().startsWith("gorm_stomp") && left <= 2 && apart < 4 && me.onGround()) {
            t.tap(keys.keyJump);
        }
        FloorMark slag = t.mc.level.getEntitiesOfClass(FloorMark.class, me.getBoundingBox().inflate(3)).stream()
                .min(Comparator.comparingDouble(m -> m.distanceToSqr(me))).orElse(null);
        if (slag != null && slag.distanceTo(me) < 2.4) {
            Vec3 away = me.position().subtract(slag.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? in(0, 0).subtract(me.position()) : away;
            go(me.position().add(away.normalize().scale(3)));
            return;
        }
        // Open, or with nothing to do but straighten up after a blow.
        boolean rests = move != null && move.phase(it, 0) == StrikePhase.RECOVERY && !run && apart < 5 && me.getHealth() > 8
                && clock - restSince < 16;
        if (move == null || move.phase(it, 0) != StrikePhase.RECOVERY) {
            restSince = clock;
        }
        if (open || rests) {
            look(it);
            if (apart > 2.5) {
                t.press(keys.keyUp);
                me.setSprinting(apart > 4);
            }
            if (strikeUntil > clock) {
                hold(keys.keyAttack);
            } else {
                t.release(keys.keyAttack);
                if (apart < 3.6 && CombatAttachments.streak(me) >= 3) {
                    strikeUntil = clock + 16;
                } else if (apart < 3.6) {
                    t.tap(keys.keyAttack);
                }
            }
            return;
        }
        t.release(keys.keyAttack);
        if (warns && run) {
            if (left == 5) {
                Vec3 from = it.position();
                double off = arena.pillars().stream().filter(foot -> !t.mc.level.getBlockState(foot.above()).isAir()).mapToDouble(foot -> {
                    Vec3 way = me.position().subtract(from).multiply(1, 0, 1).normalize();
                    Vec3 to = Vec3.atBottomCenterOf(foot).subtract(from);
                    return to.x * way.x + to.z * way.z < 0 ? 99 : Math.abs(to.x * way.z - to.z * way.x);
                }).min().orElse(99);
                aimed.add(String.format(Locale.ROOT, "%d:%.1f", clock, off));
                if (off < 1.25) {
                    inHisWay++;
                    inHisWayAt = clock;
                }
            }
            if (left > 9 && me.position().distanceTo(post(it)) > 1) {
                go(post(it));
                return;
            }
            look(it);
            if (left <= 4 && dashReady <= clock) {
                t.press(keys.keyRight);
                t.tap(MobilityKeys.DASH);
                dashReady = clock + 14;
            }
            return;
        }
        if (warns && move.power() == BlowPower.NORMAL && apart < 6.2 && left <= 4) {
            look(it);
            hold(keys.keyUse);
            guardUntil = clock + left + 4;
            return;
        }
        Vec3 goal = post(it);
        if (me.position().distanceTo(goal) > 1) {
            go(goal);
        } else {
            look(it);
        }
    }

    /** Between him and the nearest pillar that is not beside him: that is how he is called. */
    private Vec3 post(Gorm it) {
        var me = t.player();
        Vec3 best = null;
        for (BlockPos pillar : arena.pillars()) {
            Vec3 foot = Vec3.atBottomCenterOf(pillar);
            Vec3 way = it.position().subtract(foot).multiply(1, 0, 1);
            if (t.mc.level.getBlockState(pillar.above()).isAir() || way.length() < 7) {
                continue;
            }
            Vec3 post = foot.add(way.normalize().scale(3.2));
            if (best == null || post.distanceTo(me.position()) < best.distanceTo(me.position())) {
                best = post;
            }
        }
        if (best != null) {
            return best;
        }
        Vec3 centre = in(0, 0);
        return centre.add(centre.subtract(it.position()).multiply(1, 0, 1).normalize().scale(11));
    }

    /** That way, around the pillars and around him. */
    private void go(Vec3 to) {
        var me = t.player();
        Vec3 way = to.subtract(me.position()).multiply(1, 0, 1);
        Vec3 dir = way.normalize();
        List<Vec3> round = new ArrayList<>(arena.pillars().stream().filter(foot -> !t.mc.level.getBlockState(foot.above()).isAir())
                .map(Vec3::atBottomCenterOf).toList());
        round.add(shown().position());
        for (Vec3 thing : round) {
            Vec3 there = thing.subtract(me.position()).multiply(1, 0, 1);
            double ahead = there.dot(dir);
            double room = thing == round.getLast() ? 5 : 2.6;
            if (ahead > 0 && ahead < way.length() && ahead < room + 2.5) {
                double aside = there.x * dir.z - there.z * dir.x;
                if (Math.abs(aside) < room) {
                    // To the side it leaves free.
                    double sign = aside > 0 ? -1 : 1;
                    dir = dir.add(new Vec3(dir.z, 0, -dir.x).scale(sign * (room - Math.abs(aside)) / Math.max(1, ahead) * 1.6)).normalize();
                }
            }
        }
        me.setYRot((float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90);
        t.press(keys.keyUp);
        me.setSprinting(true);
    }

    private void look(Entity it) {
        var me = t.player();
        me.setYRot(yaw(me.position(), it.position()));
        Vec3 to = it.position().add(0, 1.5, 0).subtract(me.getEyePosition());
        me.setXRot((float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    private void hold(KeyMapping key) {
        if (!key.isDown()) {
            t.press(key);
        }
    }

    private String summary() {
        Map<String, Integer> taken = new TreeMap<>();
        hits.stream().filter(h -> h.target() instanceof ServerPlayer).forEach(h -> taken.merge(h.what(), 1, Integer::sum));
        double dealt = hits.stream().filter(h -> h.target() instanceof Gorm).mapToDouble(Hit::amount).sum();
        return "taken " + taken + ", dealt " + hits.stream().filter(h -> h.target() instanceof Gorm).count() + " blows of "
                + String.format(Locale.ROOT, "%.0f", dealt) + " before the crust";
    }
}
