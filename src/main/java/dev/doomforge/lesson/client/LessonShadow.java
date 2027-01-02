package dev.doomforge.lesson.client;

import com.mojang.authlib.GameProfile;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.lesson.LessonView;
import dev.doomforge.lesson.Mould;
import dev.doomforge.lesson.core.Phase;
import dev.doomforge.lesson.core.Show;
import dev.doomforge.lesson.core.Show.Act;
import dev.doomforge.lesson.core.Show.Cue;
import dev.doomforge.lesson.core.Show.Place;
import dev.doomforge.mobility.MobilityClips;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;

/**
 * Does each step of a lesson in front of whoever has to do it next, with the very gestures of a player. It is only drawn: no
 * level has it, so nothing finds it, hits it or hears it.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class LessonShadow {
    /** No entity of a level has a negative number. */
    private static final int ID = -7129;
    /** Blocks to the east of the line between the two, so that nobody covers anybody. */
    private static final double ASIDE = 1.5;

    private static final class Body extends RemotePlayer {
        private static final PlayerSkin SKIN =
                new PlayerSkin(LessonClient.texture("shadow"), null, null, null, PlayerSkin.Model.WIDE, true);

        private Body(ClientLevel level) {
            super(level, new GameProfile(new UUID(0, ID), "shadow"));
            setId(ID);
        }

        @Override
        public PlayerSkin getSkin() {
            return SKIN;
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return false;
        }
    }

    @Nullable
    private static Body body;
    private static long since;
    /** The last tick of the show that has been seen. */
    private static int seen;

    private LessonShadow() {
    }

    /** For the playtest: where it is, or null if it is not there. */
    @Nullable
    public static Vec3 at() {
        return body == null ? null : body.position();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        LessonView view = mc.player == null || mc.level == null ? null : LessonView.of(mc.player).orElse(null);
        Show show = view == null || view.phase() != Phase.SHOW ? null : view.show().orElse(null);
        Mould mould = show == null ? null : LessonClient.mould(mc.player).orElse(null);
        if (mould == null) {
            vanish();
            return;
        }
        int tick = (int) (mc.level.getGameTime() - view.since());
        boolean comes = body == null || body.level() != mc.level;
        if (comes) {
            body = new Body(mc.level);
        }
        if (comes || since != view.since()) {
            since = view.since();
            seen = -1;
        }
        Place place = show.at(tick);
        Vec3 before = comes ? null : body.position();
        body.setPos(mould.getX() + ASIDE, mould.getY() + place.up(), mould.getZ() + place.away());
        Vec3 last = before == null ? body.position() : before;
        body.xo = body.xOld = last.x;
        body.yo = body.yOld = last.y;
        body.zo = body.zOld = last.z;
        body.tickCount++;
        body.setOnGround(place.up() <= 0);
        float yaw = (float) (Mth.atan2(mould.getZ() - body.getZ(), mould.getX() - body.getX()) * Mth.RAD_TO_DEG) - 90;
        body.setYRot(yaw);
        body.yRotO = body.yBodyRot = body.yBodyRotO = body.yHeadRot = body.yHeadRotO = yaw;
        body.setItemSlot(EquipmentSlot.MAINHAND, mc.player.getMainHandItem().copy());
        for (Cue cue : show.cues()) {
            if (cue.tick() > seen && cue.tick() <= tick) {
                PlayerAnimations.play(ID, clip(cue.act()), false);
            }
        }
        seen = Math.max(seen, tick);
        if (comes) {
            smoke();
        }
    }

    private static String clip(Act act) {
        return switch (act) {
            case SLASH_1 -> CombatClips.hit(0);
            case SLASH_2 -> CombatClips.hit(1);
            case SLASH_3 -> CombatClips.hit(2);
            case DASH -> MobilityClips.DASH_FORWARD;
            case LEAP -> MobilityClips.DASH_JUMP;
            case DASH_STRIKE -> CombatClips.DASH_HIT;
            case ROLL -> MobilityClips.ROLL_FORWARD;
            case ROLL_BACK -> MobilityClips.ROLL_BACK;
            case ROLL_STRIKE -> CombatClips.ROLL_HIT;
            case GUARD -> CombatClips.guard(CombatWeapons.kind(body.getMainHandItem()));
            case PARRY -> CombatClips.guard(CombatWeapons.kind(body.getMainHandItem())) + "_parry";
            case CRITICAL -> CombatClips.hit(ComboState.CRITICAL);
        };
    }

    private static void vanish() {
        if (body != null) {
            if (body.level() == Minecraft.getInstance().level) {
                smoke();
            }
            PlayerAnimations.drop(ID);
            body = null;
        }
    }

    private static void smoke() {
        for (int i = 0; i < 14; i++) {
            body.level().addParticle(i % 3 == 0 ? ParticleTypes.SMOKE : ParticleTypes.ASH, body.getRandomX(0.6), body.getRandomY(),
                    body.getRandomZ(0.6), 0, 0.02, 0);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (body == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || body.level() != Minecraft.getInstance().level) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 at = body.getPosition(partial).subtract(event.getCamera().getPosition());
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        mc.getEntityRenderDispatcher().render(body, at.x, at.y, at.z, body.getYRot(), partial, event.getPoseStack(), buffers,
                LightTexture.FULL_BRIGHT);
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onName(RenderNameTagEvent event) {
        if (event.getEntity() == body) {
            event.setCanRender(TriState.FALSE);
        }
    }
}
