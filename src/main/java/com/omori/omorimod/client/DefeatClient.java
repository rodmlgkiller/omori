package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.DefeatKind;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.network.DefeatPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * A defeated OMORI being taken back to WHITE SPACE (battle/OmoriDefeat), as everyone sees it: knocked back by the blow,
 * its legs give way and it goes down onto its knees and then its hands, panting; as the WHITE DOOR comes it lifts its
 * head, pushes itself back up onto its knees and watches it open; one of OMORI's red hands reaches out of the doorway,
 * OMORI's left hand goes out to it, and it is yanked off the floor and in (client/DefeatMotion: how it moves through
 * all of that); it is gone once in the door. Its own player also gets DefeatScreen (the camera, the dark) and is moved
 * along the drag here. Falling into the void, it falls instead, arms up, into its door lying under it (on the way it
 * was going), and on through it, the air streaking past it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class DefeatClient {

    private static final ResourceLocation ARM = OmoriSprites.rl("textures/effect/defeat_arm.png");
    /** defeat_arm.png: 192 x 120; its hand starts this far along it. */
    private static final float HAND_U = 0.45F;
    /** The arm's width (the picture's 120 px) and its hand's length (the picture's last 105 px), in blocks. */
    private static final float ARM_WIDTH = 0.78F, HAND_LENGTH = 0.62F;
    /** Lying on its face: how far its middle is off the ground (half its head's depth, its face on the floor). */
    private static final float LYING_LIFT = 0.25F;
    /**
     * Its legs and arms bend at the knee and the elbow (BentLimbs), and it sinks as low as its legs so bent take it
     * (drop). On its knees (taken, STAB, RISE): its thighs a little forward, its shins flat on the floor behind it. On one
     * knee (WHITE SPACE, RISE): its right thigh a little back, that shin flat behind it; its left thigh forward and down,
     * that shin straight down to its foot (its hips as high over the floor on either leg, KNEEL_HIPS pixels).
     */
    static final float KNEES_THIGH = -0.12F, KNEES_KNEE = Mth.HALF_PI - KNEES_THIGH;
    static final float KNEEL_BACK_THIGH = 0.2F, KNEEL_BACK_KNEE = Mth.HALF_PI - KNEEL_BACK_THIGH;
    static final float KNEEL_HIPS = 6 * Mth.cos(KNEEL_BACK_THIGH) + 2;
    static final float KNEEL_FRONT_THIGH = -(float) Math.acos((KNEEL_HIPS - 6) / 6), KNEEL_FRONT_KNEE = -KNEEL_FRONT_THIGH;

    /** A defeat as the server told it (DefeatPayload). */
    public record Sequence(long start, Vec3 origin, boolean hasDoor, Vec3 door, float doorYaw, DefeatKind kind, int fallIn) {

        /** When it is all over (all dark). */
        float end() {
            return switch (kind) {
                case STAND -> OmoriDefeat.STAND_END;
                case FALL -> fallIn + OmoriDefeat.FALL_AFTER;
                case STAB -> OmoriDefeat.STAB_END;
                case RISE -> OmoriDefeat.RISE_END;
                case GROUND -> hasDoor ? OmoriDefeat.END : OmoriDefeat.END_WITHOUT_DOOR;
            };
        }

        public boolean fall() {
            return kind == DefeatKind.FALL;
        }

        public boolean stand() {
            return kind == DefeatKind.STAND;
        }

        public boolean stab() {
            return kind == DefeatKind.STAB;
        }

        public boolean rise() {
            return kind == DefeatKind.RISE;
        }

        /** The way the door faces (towards OMORI). */
        Vec3 doorFacing() {
            float yaw = doorYaw * Mth.DEG_TO_RAD;
            return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        }

        /** Where OMORI is, dragged, as its left hand (ahead of it) gets to its doorway: off its feet before it. */
        Vec3 dragEnd() {
            return door.add(doorFacing().scale(TAKEN.flown));
        }

        /**
         * How far it has gone on its way to its door and in at it (blocks), {@code t} ticks from its blow: none until
         * the yank has it off the floor (LAUNCH after GRAB); then as fast, from that first moment, as the yank always was
         * (twice the way to where its hand is at its door in DRAG_TICKS), and kept up: all of it through its doorway FLIGHT
         * ticks later, whatever the way.
         */
        double travel(float t) {
            double first = dragEnd().subtract(origin).horizontalDistance(), all = first + TAKEN.flown + IN;
            float d = Mth.clamp((t - OmoriDefeat.GRAB - LAUNCH) / FLIGHT, 0, 1);
            double kept = 2 * first * FLIGHT / DRAG_TICKS;
            return kept * d + (all - kept) * d * d;
        }

        /** Where it is that far along: on its way to where its hand is at its door (up or down to its door's own ground on the way), then straight in. */
        private Vec3 along(double far) {
            Vec3 end = dragEnd();
            double first = end.subtract(origin).horizontalDistance();
            return far <= first ? origin.add(end.subtract(origin).scale(first < 1e-4 ? 1 : far / first)) : end.subtract(doorFacing().scale(far - first));
        }

        /** The way from where it all happens to its door (degrees, as a body faces). */
        float towardsDoor() {
            return (float) Math.toDegrees(Math.atan2(-(door.x - origin.x), door.z - origin.z));
        }

        float time(float partialTick) {
            if (timeForTests != null) {
                return timeForTests;
            }
            Minecraft mc = Minecraft.getInstance();
            return mc.level == null ? 0 : mc.level.getGameTime() - start + partialTick;
        }

        /** Where it is seen (on its knees; dragged; going in at its door) at {@code t}. (Falling, its client just lets it fall on.) */
        public Vec3 position(float t) {
            return !hasDoor || t < OmoriDefeat.GRAB ? origin : along(travel(t));
        }

        /**
         * Where its own body is meanwhile (what the game has of it: what its shadow lies under, what is in the way of
         * things): with what is seen of it, but never nearer its door than BODY_CLEAR (what is seen of it goes on through
         * its doorway; its body does not go into whatever its door stands before).
         */
        Vec3 body(float t) {
            if (!hasDoor || t < OmoriDefeat.GRAB) {
                return origin;
            }
            double first = dragEnd().subtract(origin).horizontalDistance();
            return along(Math.min(travel(t), Math.max(0, first + TAKEN.flown - BODY_CLEAR)));
        }

        /**
         * Whether the middle of it is in at its doorway already (its own body stays where that was, BODY_CLEAR before its
         * door, and the last of it goes on in): no shadow under it any more (it lay there alone on the floor before its
         * door, with nothing over it, for the last tick of it: seen in the game).
         */
        boolean halfIn(float t) {
            return hasDoor && kind == DefeatKind.GROUND && t >= OmoriDefeat.GRAB
                    && travel(t) >= dragEnd().subtract(origin).horizontalDistance() + TAKEN.flown - BODY_CLEAR;
        }

        /** Whether it is all in at its door: nothing of it to be seen any more. */
        public boolean gone(float t) {
            return hasDoor && kind == DefeatKind.GROUND && t >= OmoriDefeat.GRAB + LAUNCH + FLIGHT;
        }
    }

    private static final Map<Integer, Sequence> ACTIVE = new HashMap<>();
    /** Who got pushed down this frame (popped in Post). */
    private static final Set<Integer> LOWERED = new HashSet<>();

    static {
        DefeatPayload.clientHandler = DefeatClient::handle;
        OmoriDefeat.clientTaken = player -> ACTIVE.containsKey(player.getId());
    }

    private DefeatClient() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    private static void handle(DefeatPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.player != null && payload.playerId() == mc.player.getId();
        // (When it came down to the ground, if it was off its feet, and when it falls into its door: of this defeat only.)
        LANDED.remove(payload.playerId());
        FALLS_IN.remove(payload.playerId());
        THROUGH.remove(payload.playerId());
        STRIDE.remove(payload.playerId());
        if (payload.active()) {
            Sequence sequence = new Sequence(payload.start(), payload.origin(), payload.hasDoor(), payload.door(), payload.doorYaw(),
                    payload.kind(), payload.fallIn());
            ACTIVE.put(payload.playerId(), sequence);
            if (mine && !sequence.stand()) {
                mc.setScreen(new DefeatScreen(sequence));
            }
        } else {
            ACTIVE.remove(payload.playerId());
            if (mine && mc.screen instanceof DefeatScreen screen) {
                screen.end();
            }
        }
    }

    @Nullable
    public static Sequence of(Entity entity) {
        return ACTIVE.get(entity.getId());
    }

    /**
     * For tests: {@code entity} in a defeat of {@code kind} as the server would tell it (where it is; its door, if it has
     * one, 4 blocks before it), its time held at timeForTests; null: none.
     */
    public static void showForTests(Entity entity, @Nullable DefeatKind kind, boolean hasDoor) {
        LANDED.remove(entity.getId());
        FALLS_IN.remove(entity.getId());
        THROUGH.remove(entity.getId());
        if (kind == null) {
            ACTIVE.remove(entity.getId());
            return;
        }
        Vec3 at = entity.position(), door = at.add(Vec3.directionFromRotation(0, entity.getYRot()).scale(4));
        ACTIVE.put(entity.getId(), new Sequence(0, at, hasDoor, door, entity.getYRot() + 180, kind, 30));
    }

    /** For tests: whether the local player is being taken. */
    public static boolean taken() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && ACTIVE.containsKey(mc.player.getId());
    }

    // ---------------------------------------------------------------- the timeline

    /**
     * Taken on the ground, after the blow (OmoriDefeat's timeline): down onto its knees and its hands, panting; its head
     * up at its door as that comes, kept on it as it opens, and back up onto its knees just before the red hand comes out;
     * its left hand out to that, reaching it just as the red hand does (over REACH_TICKS, up to GRAB), its right let hang;
     * yanked in at once (over DRAG_TICKS). How all of it moves through that: client/DefeatMotion.
     */
    private static final float REACH_TICKS = 6;
    /**
     * The yank's own time (ticks), as the user set it ("haz mas rapido el tiron", "un 25% mas rapido": seven ticks, then
     * these): how long OMORI takes from kneeling to flying flat behind its hand (client/DefeatMotion), and how fast it goes
     * (Sequence.travel: twice the way to where its hand is at its door, in this long, from the first moment).
     */
    static final float DRAG_TICKS = 5.6F;
    /**
     * How the yank goes, in what is seen of it. For LAUNCH ticks from GRAB only its arm and its chest go, where it kneels
     * (it always was so: its body was moved by its own client at the end of a tick, and seen two ticks behind its pose;
     * now it is said, and the same for whoever looks). Then all of it goes, and FLIGHT ticks later the last of it is
     * through its doorway. It used to slow down on its way and stop before its door, and was gone there all at once, with
     * no more than its hand in it; now it never slows, and goes in: what of it is through its doorway is not seen
     * (throughDoor), the rest is, until none is left.
     */
    static final float LAUNCH = 2, FLIGHT = 4.6F;
    /** How far past its doorway where it stands is taken (blocks): the last of it, its feet trailing after it, in. */
    private static final float IN = 0.45F;
    /** Its own body is kept this far before its door, at the least (blocks). */
    private static final float BODY_CLEAR = 0.9F;
    /** The red hand's fingers: this far back along OMORI's left forearm from its hand's end and lower, under it and round it to the wrist. */
    private static final float GRIP_BACK = 0.45F, GRIP_UNDER = 0.1F, GRIP_UP = 0.9F;
    /** Its motion, taken where it fell (client/DefeatMotion), by OmoriDefeat's own ticks. */
    public static final DefeatMotion.Taken TAKEN = DefeatMotion.taken(OmoriDefeat.DOOR_OPENS, OmoriDefeat.HANDS_OUT, OmoriDefeat.GRAB, REACH_TICKS, DRAG_TICKS);
    /** How long its motion takes to have all of it, from however it was at the blow (ticks). */
    private static final float TAKES_OVER = 1.5F;

    /** Its left arm up to the red hand: 0 on its knee to 1 out to it, just as the red hand gets there. */
    public static float reach(float t) {
        return OmoriDefeat.ease((t - (OmoriDefeat.GRAB - REACH_TICKS)) / REACH_TICKS);
    }

    /**
     * Struck off its feet (mid-jump, thrown up), it comes down to the ground under it first (battle/OmoriDefeat), and only
     * there do its legs give way: up in the air its motion goes no further than the blow itself (AIRBORNE ticks of it:
     * knocked back, its arms and legs loose), and goes on from there, twice as fast, once it is down, until it is where
     * the time has it (never later than CAUGHT_UP: its hand goes out to the red hand when that comes, whatever). When each
     * came down (ticks from its blow).
     */
    private static final float AIRBORNE = 3, CAUGHT_UP = OmoriDefeat.GRAB - 8;
    private static final Map<Integer, Float> LANDED = new HashMap<>();

    /** How far into its motion a taken OMORI is, {@code t} ticks from its blow: {@code t}, but held back while it is still coming down to the ground. */
    static float groundTime(Entity entity, Sequence s, float t, float partial) {
        if (timeForTests != null) {
            return t;
        }
        Float landed = LANDED.get(entity.getId());
        if (landed == null && (entity.onGround() || entity.getPosition(partial).y <= s.origin.y + 0.08)) {
            landed = Math.max(0, t);
            LANDED.put(entity.getId(), landed);
        }
        float held = landed == null ? AIRBORNE : AIRBORNE + (t - landed) * 2;
        return Math.min(t, Math.max(held, 2 * t - CAUGHT_UP));
    }

    /**
     * The way a taken OMORI is drawn facing (degrees): its door, turned to it from however its body was in the first
     * moments (its door comes before its body wherever that can be, battle/OmoriDefeat.doorSpot; where it could not, its
     * hand would go out to one side of the red hand that takes it).
     */
    static float groundYaw(Entity entity, Sequence s, float t, float partial) {
        float body = entity instanceof LivingEntity living ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : entity.getYRot();
        return s.hasDoor ? body + Mth.wrapDegrees(s.towardsDoor() - body) * OmoriDefeat.ease(t / 8) : body;
    }

    /**
     * The game throws about the arms and legs of whatever is hurt for a few ticks (its walk made as wide as a walk goes,
     * all at once): of an OMORI struck down where it stood, that was its legs flung apart, one out before it and one
     * behind, for the first tick of being taken, before its own motion has all of it (TAKES_OVER); seen in the game.
     * None of that: while its motion takes it over, its walk is no wider than it was walking as the blow came (how far it
     * went in its last tick, as the game itself reckons a walk's width from that), dying away as a walk does that stops.
     * STRIDE: how wide each one's was. Called before each frame of it is posed.
     */
    private static final Map<Integer, Float> STRIDE = new HashMap<>();
    private static final float STRIDE_DIES = 0.6F;

    private static void steady(LivingEntity entity, float t) {
        if (timeForTests != null || t > TAKES_OVER + 0.5F) {
            return;
        }
        Float stride = STRIDE.get(entity.getId());
        if (stride == null) {
            double dx = entity.getX() - entity.xo, dz = entity.getZ() - entity.zo;
            stride = Math.min(1, (float) Math.sqrt(dx * dx + dz * dz) * 4);
            STRIDE.put(entity.getId(), stride);
        }
        float most = stride * (float) Math.pow(STRIDE_DIES, Math.max(0, Mth.floor(t)));
        if (entity.walkAnimation.speed() > most + 1e-3F || entity.walkAnimation.speed(0) > most + 1e-3F) {
            // (Both what it is and what it was a tick ago: it is drawn between the two.)
            entity.walkAnimation.setSpeed(most);
            entity.walkAnimation.update(most, 1);
        }
    }

    /** Its pose at this moment, taken where it fell or falling into the void (client/FollowUpMotion's things). */
    static float[] motion(Entity entity, Sequence s, float t, float partial) {
        float[] v = new float[FollowUpMotion.CHANNELS];
        if (s.fall()) {
            DefeatMotion.fall(t, s.fallIn, fallsIn(entity, s), v);
        } else {
            TAKEN.sample(groundTime(entity, s, t, partial), s.hasDoor, v);
        }
        return v;
    }

    /** Falling into the void: its arms up, 0 to 1, at once as it starts falling. */
    static float fallRaise(Sequence s, float t) {
        return OmoriDefeat.ease(t / DefeatMotion.raiseTicks(s.fallIn));
    }

    /**
     * Falling into the void: when each one goes through its doorway (ticks from its start, parts of a tick too), as THIS
     * client has it falling: reckoned again every tick from where it is and how fast it falls, the way the game itself
     * makes a body fall, until it is through; kept from then on. The server says when it reckoned it would
     * (Sequence.fallIn), by its own clock and its own word of where OMORI was: a tick or two off what is seen here at the
     * best, more through a slow line. What is seen of it going in goes by this one: its knees drawn up for the landing,
     * the air's streaks gone, the dark closing over its own eyes. THROUGH: those that are through already.
     */
    private static final Map<Integer, Float> FALLS_IN = new HashMap<>();
    private static final Set<Integer> THROUGH = new HashSet<>();
    /** One seen from another client (its place comes in steps, a little late): its time moved no more than this a tick. */
    private static final float FALLS_IN_STEP = 0.25F;

    /** When {@code entity}, falling, goes through its doorway as this client has it (ticks from its start); until reckoned, the server's own word. */
    public static float fallsIn(Entity entity, Sequence s) {
        Float in = FALLS_IN.get(entity.getId());
        return in != null ? in : s.fallIn;
    }

    private static void reckonFalls(Minecraft mc) {
        if (mc.level == null || ACTIVE.isEmpty()) {
            return;
        }
        for (Map.Entry<Integer, Sequence> entry : ACTIVE.entrySet()) {
            Sequence s = entry.getValue();
            Entity entity = s.fall() && s.hasDoor && !THROUGH.contains(entry.getKey()) ? mc.level.getEntity(entry.getKey()) : null;
            if (entity == null) {
                continue;
            }
            // (Drawn at where it was a tick ago as this tick's frames begin, at where it is now as they end.)
            float now = mc.level.getGameTime() - s.start;
            double y = entity.getY(), was = entity.yOld, door = s.door.y;
            float in;
            if (y <= door) {
                in = now + (was > door && was > y ? (float) ((was - door) / (was - y)) : 0);
                THROUGH.add(entry.getKey());
            } else {
                double gravity = entity instanceof LivingEntity living ? living.getGravity() : 0.08, fall = y - was, before = y;
                if (entity instanceof LivingEntity living && living.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) {
                    gravity = Math.min(gravity, 0.01);
                }
                int ticks = 0;
                while (y > door && ticks < 400) {
                    fall = (fall - gravity) * 0.98;
                    before = y;
                    y += fall;
                    ticks++;
                }
                in = now + ticks + (before > y ? (float) ((before - door) / (before - y)) : 0);
            }
            Float had = FALLS_IN.get(entry.getKey());
            if (had != null && entity != mc.player && !THROUGH.contains(entry.getKey())) {
                in = had + Mth.clamp(in - had, -FALLS_IN_STEP, FALLS_IN_STEP);
            }
            FALLS_IN.put(entry.getKey(), in);
        }
    }

    /** The red hand out of the doorway: 0 to 1, faster and faster (still coming as it takes OMORI's hand at GRAB). */
    public static float handsOut(float t) {
        float d = Mth.clamp((t - OmoriDefeat.HANDS_OUT) / (OmoriDefeat.GRAB - OmoriDefeat.HANDS_OUT), 0, 1);
        return d * (0.5F + 0.5F * d);
    }

    /**
     * Its opacity: never see-through; just gone once it is in its door (dragged in through its doorway, all of it, or
     * fallen through it far enough not to be seen under it).
     */
    public static float alpha(Entity entity, float partialTick) {
        Sequence s = of(entity);
        if (s == null) {
            return 1;
        }
        float t = s.time(partialTick);
        if (s.fall()) {
            // All of it under its doorway (its hands too, up over its head): gone in. (Until then what of it is under it
            // is left out: throughDoor.)
            return entity.getPosition(partialTick).y + FALL_TALL < s.door.y ? 0 : 1;
        }
        return s.gone(t) ? 0 : 1;
    }

    /** Whether it has no shadow on the ground now (EntityRenderDispatcherMixin): gone into its door, or the middle of it in at its doorway already. */
    public static boolean shadowless(Entity entity, float partialTick) {
        if (FearExitClient.inside(entity)) {
            return true;
        }
        Sequence s = of(entity);
        return s != null && (alpha(entity, partialTick) <= 0 || s.halfIn(s.time(partialTick)));
    }

    /** Its light: falling into the void (no light there), lit as if by its door. */
    public static int light(Entity entity, int light) {
        Sequence s = of(entity);
        return s != null && s.fall() ? LightTexture.FULL_BRIGHT : light;
    }

    /**
     * Falling into the void: from this far over its door (blocks) what is drawn of it is cut at its doorway; and how
     * high it is, its arms up over its head (turning a little as it falls).
     */
    private static final double FALL_CUT_FROM = 4, FALL_TALL = 2.8;

    /**
     * What a taken OMORI is drawn into (LivingEntityRendererMixin: its model, its limbs that bend, what it holds): as it
     * goes in at its door, buffers that leave out what of it is through its doorway (client/CutBuffers), so that it is
     * seen going in, less and less of it left this side, from wherever one looks; else those given. Dragged in by the red
     * hand: its door's own plane, what is before it drawn. Fallen into the void: the door lying under it, what is over it
     * drawn (all of it was seen until all of it was under its door, and what was under it showed beside its door's edge).
     */
    public static MultiBufferSource throughDoor(Entity entity, float partialTick, MultiBufferSource buffers) {
        // (OMORI's shell out of its door of BLACK SPACE, after STRANGER's last stand: nothing of it behind its doorway.)
        MultiBufferSource shell = LastStandClient.throughDoor(entity, partialTick, buffers);
        if (shell != null) {
            return shell;
        }
        // (Out of the door over it after a fear: nothing of it above the doorway.)
        Vec3 portal = FearExitClient.portal(entity);
        if (portal != null && !(buffers instanceof CutBuffers)) {
            return new CutBuffers(buffers, portal.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()), new Vec3(0, -1, 0));
        }
        Sequence s = of(entity);
        if (s == null || buffers instanceof CutBuffers) {
            return buffers;
        }
        Vec3 kept;
        if (s.fall()) {
            if (entity.getPosition(partialTick).y > s.door.y + FALL_CUT_FROM) {
                return buffers;
            }
            kept = new Vec3(0, 1, 0);
        } else if (s.kind == DefeatKind.GROUND && s.hasDoor && s.time(partialTick) >= OmoriDefeat.GRAB) {
            kept = s.doorFacing();
        } else {
            return buffers;
        }
        // (Vertices are put in buffers as they are from the camera, the world's own way round.)
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new CutBuffers(buffers, s.door.subtract(camera), kept);
    }

    // ---------------------------------------------------------------- its pose

    /** How much its limbs bend now (BentLimbs), by who: right knee, left knee, right elbow, left elbow; its arms drawn so (1) or not (0). */
    private static final Map<Integer, float[]> BENDS = new HashMap<>();
    /** Those of whoever's model was posed last (its things in hand on its forearms, PlayerModelMixin); null: none bending. */
    @Nullable
    public static float[] posedBends;

    /** BentLimbs: how much {@code entity}'s limbs bend now (right knee, left knee, right elbow, left elbow, arms drawn); null: none. */
    @Nullable
    public static float[] bends(Entity entity) {
        return BENDS.get(entity.getId());
    }

    /**
     * What a pose of the mod's may have moved of a model and the game never puts back by itself (HumanoidModel.setupAnim
     * sets how high its head and its chest are, its chest's turn about itself, its arms' and legs' places and turns:
     * nothing of these): its chest and its head back where they stand, forward and to its sides, and upright; its
     * shoulders where they are.
     */
    static void unposed(HumanoidModel<?> model) {
        if (model.body.z != 0 || model.head.z != 0 || model.body.x != 0 || model.head.x != 0 || model.body.zRot != 0 || model.head.zRot != 0
                || model.rightArm.x != -5 || model.leftArm.x != 5 || model.rightArm.z != 0 || model.leftArm.z != 0) {
            model.body.z = 0;
            model.head.z = 0;
            model.body.x = 0;
            model.head.x = 0;
            model.body.zRot = 0;
            model.head.zRot = 0;
            model.rightArm.z = 0;
            model.leftArm.z = 0;
            model.rightArm.x = -5;
            model.leftArm.x = 5;
            model.hat.copyFrom(model.head);
        }
    }

    /** For tests: how far from where the game has them that model's head and chest are left (pixels to their side, radians tilted): the most of them. */
    public static float leftoverForTests(HumanoidModel<?> model) {
        return Math.max(Math.max(Math.abs(model.head.x), Math.abs(model.body.x)), Math.max(Math.abs(model.body.zRot), Math.abs(model.head.zRot)));
    }

    /** HumanoidModelMixin: its pose at this moment. */
    public static void pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Sequence s = entity instanceof Player ? of(entity) : null;
        if (s == null) {
            // (The model is shared, and the game itself never puts these back: nothing left over from someone else's pose,
            // nor from one of its own that ended all at once. Its head and its chest to one side, its chest tilted: a
            // chest leaning and turned at once has its neck off to its side, and that stayed for good; the user's: "algunas
            // veces al terminar la animacion omori se queda bugeado".)
            unposed(model);
            // Its own pose otherwise: in one of OMORI's follow-ups (FollowUpClient: cutting, shoving, shoved over), in WHITE
            // SPACE's chase (WhiteSpaceChaseClient), an OMORI sitting on the ground (SitClient), "Mari?" at her basket or
            // throwing (MariPoses); what bends drawn by BentLimbs too.
            float[] bends = !(entity instanceof Player) ? MariPoses.pose(model, entity, ageInTicks)
                    : SomethingPoseClient.acting(entity) ? SomethingPoseClient.pose(model, entity, ageInTicks)
                    : StrangerStabPose.acting(entity) ? StrangerStabPose.pose(model, entity, ageInTicks)
                    : StrangerDuelClient.acting(entity) ? StrangerDuelClient.pose(model, entity, ageInTicks)
                    : StrangerSweepPose.acting(entity) ? StrangerSweepPose.pose(model, entity, ageInTicks)
                    : FearExitClient.acting(entity) ? FearExitClient.pose(model, entity, ageInTicks)
                    : BasilHoleClient.falling(entity) ? BasilHoleClient.pose(model)
                    : FollowUpClient.acting(entity) ? FollowUpClient.pose(model, entity, ageInTicks)
                    : AngryClient.acting(entity) ? AngryClient.pose(model, entity, ageInTicks)
                    : MementoClient.acting(entity) ? MementoClient.pose(model, entity, ageInTicks)
                    : SadClient.acting(entity) ? SadClient.pose(model, entity, ageInTicks)
                    : HappyClient.acting(entity) ? HappyClient.pose(model, entity, ageInTicks)
                    : WhiteSpaceChaseClient.involved(entity) ? WhiteSpaceChaseClient.pose(model, entity, ageInTicks)
                    : SomethingChaseClient.running(entity) ? SomethingChaseClient.pose(model, (LivingEntity) entity, ageInTicks)
                    // (STRANGER worn out in its second phase, doing nothing else.)
                    : StrangerDuelClient.weary(entity) ? StrangerDuelClient.wearyPose(model, entity, ageInTicks)
                    : SitClient.pose(model, entity, ageInTicks);
            if (bends == null) {
                BENDS.remove(entity.getId());
                // (Nothing poses it: an ANGRY OMORI that keeps its wrath is shaken with it over however the game has it.)
                if (entity instanceof Player) {
                    AngryClient.shudder(model, entity, ageInTicks);
                }
            } else {
                BENDS.put(entity.getId(), bends);
            }
            posedBends = bends;
            return;
        }
        float partial = ageInTicks - entity.tickCount;
        float t = s.time(partial);
        // (Nothing left over from another pose of the shared model: bent at the waist or not, each puts its own.)
        unposed(model);
        if (s.fall() || s.kind == DefeatKind.GROUND) {
            // Taken where it fell, or falling into the void: all of it as its motion has it (client/DefeatMotion), from
            // however it was at the blow; its head too, wherever its player looks.
            float w = OmoriDefeat.ease(t / TAKES_OVER);
            model.head.xRot *= 1 - w;
            model.head.yRot *= 1 - w;
            float[] bends = FollowUpClient.posed(model, motion(entity, s, t, partial), w, w);
            BENDS.put(entity.getId(), bends);
            posedBends = bends;
            return;
        }
        float[] legs = legs(s, t), elbows = new float[2];
        if (s.stand()) {
            standPose(model, t, ageInTicks);
        } else {
            stabPose(model, s, t, ageInTicks, elbows);
        }
        model.rightLeg.xRot = legs[0];
        model.leftLeg.xRot = legs[2];
        // Its limbs drawn bending instead (BentLimbs): its legs always; its arms but in WHITE SPACE, where it may be seen
        // through its own eyes, and in its STAB, where its arms hold its knife as they are.
        boolean arms = !s.stand() && !s.stab();
        model.rightLeg.visible = false;
        model.leftLeg.visible = false;
        if (arms) {
            model.rightArm.visible = false;
            model.leftArm.visible = false;
        }
        if (model instanceof net.minecraft.client.model.PlayerModel<?> player) {
            player.rightPants.visible = false;
            player.leftPants.visible = false;
            if (arms) {
                player.rightSleeve.visible = false;
                player.leftSleeve.visible = false;
            }
        }
        float[] bends = {legs[1], legs[3], arms ? elbows[0] : 0, arms ? elbows[1] : 0, arms ? 1 : 0};
        BENDS.put(entity.getId(), bends);
        posedBends = bends;
    }

    /**
     * Its legs at {@code t}: right thigh (from the hip), right knee, left thigh, left knee (radians; a knee bending its
     * foot back). WHITE SPACE: on one knee. STAB: on its knees, straightening as it falls on its face; RISE: the other
     * way, then onto one knee, then up. (Taken where it fell, and falling into the void: its motion has them,
     * client/DefeatMotion.)
     */
    static float[] legs(Sequence s, float t) {
        if (s.stand()) {
            float a = standKneel(t);
            return new float[]{a * KNEEL_BACK_THIGH, a * KNEEL_BACK_KNEE, a * KNEEL_FRONT_THIGH, a * KNEEL_FRONT_KNEE};
        }
        float fold = stabKneel(s, t) * (1 - lying(s, t)), one = s.rise() ? riseOneKnee(t) : 0;
        return new float[]{fold * Mth.lerp(one, KNEES_THIGH, KNEEL_BACK_THIGH), fold * Mth.lerp(one, KNEES_KNEE, KNEEL_BACK_KNEE),
                fold * Mth.lerp(one, KNEES_THIGH, KNEEL_FRONT_THIGH), fold * Mth.lerp(one, KNEES_KNEE, KNEEL_FRONT_KNEE)};
    }

    /** How far under where it stands its hips are (blocks), its legs so bent ({@link #legs}): as low as the leg reaching lowest lets them. */
    static float drop(float[] legs) {
        return Math.max(0, 12 - Math.max(legReach(legs[0], legs[1]), legReach(legs[2], legs[3]))) / 16;
    }

    /** How far under its hip a leg reaches (pixels): its thigh, then its shin and that's thickness (2 pixels each side). */
    private static float legReach(float thigh, float knee) {
        float shin = thigh + knee;
        return 6 * Mth.cos(thigh) + Math.max(0, 6 * Mth.cos(shin)) + 2 * Math.abs(Mth.sin(shin));
    }

    /** Its middle, where it turns a little round, falling (blocks up from its feet). */
    private static final float FALL_MIDDLE = 0.9F;

    // ---------------------------------------------------------------- STAB (OmoriDefeat.STAB_*, RISE_*)

    /** On its knees: 0 standing to 1 (STAB: after the blow; RISE: until it gets up). */
    static float stabKneel(Sequence s, float t) {
        if (s.stab()) {
            return OmoriDefeat.ease((t - OmoriDefeat.STAB_KNEES) / 12);
        }
        return s.rise() ? 1 - OmoriDefeat.smoother((t - OmoriDefeat.RISE_STANDS) / (OmoriDefeat.RISE_STOOD - OmoriDefeat.RISE_STANDS)) : 0;
    }

    /**
     * On its face: 0 (on its knees) to 1 (lying flat). STAB: going over slowly, gathering speed and slowing again as it
     * comes down (no sudden drop); RISE: pushing itself up off the floor the same way.
     */
    public static float lying(Sequence s, float t) {
        if (s.stab()) {
            return OmoriDefeat.smoother((t - OmoriDefeat.STAB_DOWN) / (OmoriDefeat.STAB_LYING - OmoriDefeat.STAB_DOWN));
        }
        return s.rise() ? 1 - OmoriDefeat.smoother((t - OmoriDefeat.RISE_UP) / (OmoriDefeat.RISE_FOURS - OmoriDefeat.RISE_UP)) : 0;
    }

    /** STAB: slumping further over on its knees, its head hanging lower, before it goes over: 0 to 1. */
    static float stabSlump(float t) {
        return OmoriDefeat.ease((t - OmoriDefeat.STAB_SLUMPS) / (OmoriDefeat.STAB_DOWN + 6 - OmoriDefeat.STAB_SLUMPS));
    }

    /** RISE: its back straightening as it gets up, a little after its legs: 0 to 1. */
    static float riseStraight(float t) {
        return OmoriDefeat.smoother((t - (OmoriDefeat.RISE_STANDS + 4)) / (OmoriDefeat.RISE_STOOD - OmoriDefeat.RISE_STANDS));
    }

    /** Whether {@code entity} is in its STAB with its knife out (both its hands on it: nothing else in its other hand). */
    public static boolean stabbing(Entity entity) {
        Sequence s = of(entity);
        return s != null && s.stab();
    }

    /** Whether {@code entity} is lying on the ground (its name tag not drawn then: it would lie down with it). */
    public static boolean lyingDown(Entity entity, float partialTick) {
        Sequence s = of(entity);
        return s != null && lying(s, s.time(partialTick)) > 0.05F;
    }

    /**
     * Its arms gripping the knife (radians: raised forward, turned in): both fists touching before it, a little over
     * its chest, the knife between them pointing down at it (StabKnife). Worked out from the model (scratchpad
     * lp/StabSim3): the fists touching (4 px apart, 3 slim), their middle 3 px above where its chest is aimed at (the
     * blade going down 40 degrees into it: seen under its fists from in front, under its arms from the side).
     */
    private static final float GRIP_RAISE = -1.870F, GRIP_IN = 0.452F;
    /**
     * Driving it in: its fists 2.75 px nearer its chest along the knife, together, its shoulders drawn back (and in)
     * to reach (its arms can't bend): the tip 1.75 px into it.
     */
    private static final float THRUST_RAISE = -1.334F, THRUST_IN = 0.628F, THRUST_BACK = 2.0F, THRUST_SHOULDERS_IN = 0.3F;
    /**
     * The knife's size in its STAB (of what it is held at anyway): its blade from the middle of its handle as long as
     * from between its fists to its chest less 1 px (its tip just short of its chest, gripped).
     */
    public static final float KNIFE_SCALE = 0.544F;

    /** The knife's size in its STAB (KNIFE_SCALE; for tests, gripForTests' third). */
    static float knifeScale() {
        return gripForTests != null && gripForTests.length > 2 ? gripForTests[2] : KNIFE_SCALE;
    }

    /** Drawn: its right arm raised a little forward, the knife hanging from it. */
    private static final float DRAWN_RAISE = -0.55F;

    /** Its knife: 0 as held anyway, 1 drawn (StabKnife). */
    static float knifeDrawn(float t) {
        return OmoriDefeat.ease((t - 10) / 20);
    }

    /** Its knife: 0 in its one hand, 1 gripped with both (StabKnife), as its arms move. */
    static float knifeGripped(float t) {
        return OmoriDefeat.ease((t - OmoriDefeat.STAB_GRIP) / 6);
    }

    /** Driving it in: 0 to 1. */
    private static float stabThrust(float t) {
        return OmoriDefeat.ease((t - (OmoriDefeat.STAB_HIT - 1)) / 2);
    }

    /** For tests: its arms gripping the knife {raise, in} (and the knife's size), whatever the above. */
    @Nullable
    public static float[] gripForTests;

    /** For tests: every defeat's time held at this. */
    @Nullable
    public static Float timeForTests;

    /** RISE: from both knees to one (its left foot ahead), before it is up: 0 to 1. */
    static float riseOneKnee(float t) {
        return OmoriDefeat.smoother((t - OmoriDefeat.RISE_KNEE) / (OmoriDefeat.RISE_KNEE_DONE - OmoriDefeat.RISE_KNEE));
    }

    /** STAB: how much further over it slumps before it goes over (radians at its waist; its head this much lower). */
    private static final float SLUMP_HUNCH = 0.25F, SLUMP_HEAD = 0.15F;
    /** RISE: how far over it is bent at its waist on its knees and hands, pushing itself up (its hands just on the floor, its arms straight down). */
    private static final float FOURS_HUNCH = 1.3F;

    /**
     * OMORI's STAB (OmoriSource's DW_OMORI frames): it draws its knife and holds it low, hesitating, head down; grips it
     * with both hands at its chest, the blade towards itself; drives it in (bent over it); sinks to its knees, slumps
     * further over them and goes over onto its face, slowly (lying straight, its face just off the floor). RISE: from its
     * face onto its knees (hands pushing), a breath, onto one knee (its left foot ahead, a hand on that knee), then up.
     */
    private static void stabPose(HumanoidModel<?> model, Sequence s, float t, float ageInTicks, float[] elbows) {
        float k = stabKneel(s, t), l = lying(s, t), oneKnee = s.rise() ? riseOneKnee(t) : 0;
        float breath = Mth.sin(ageInTicks * 0.3F) * 0.03F;
        float rx, lx, ry, ly, hunch, head;
        float back = 0, shouldersIn = 0;
        if (s.stab()) {
            float draw = knifeDrawn(t), grip = knifeGripped(t), thrust = stabThrust(t);
            float gripRaise = gripForTests != null ? gripForTests[0] : GRIP_RAISE, gripIn = gripForTests != null ? gripForTests[1] : GRIP_IN;
            rx = Mth.lerp(thrust, Mth.lerp(grip, draw * DRAWN_RAISE + breath, gripRaise), THRUST_RAISE);
            lx = Mth.lerp(thrust, Mth.lerp(grip, 0, gripRaise), THRUST_RAISE);
            ry = -Mth.lerp(thrust, grip * gripIn, THRUST_IN);
            ly = -ry;
            back = thrust * THRUST_BACK;
            shouldersIn = thrust * THRUST_SHOULDERS_IN;
            float slump = stabSlump(t);
            hunch = Mth.lerp(thrust, draw * 0.06F + breath, 0.45F) + SLUMP_HUNCH * slump;
            head = Mth.lerp(thrust, Mth.lerp(grip, draw * 0.45F, 0.5F), 0.7F) + SLUMP_HEAD * slump;
            // Lying: its arms in under it.
            rx = Mth.lerp(l, rx, -0.3F);
            lx = Mth.lerp(l, lx, -0.3F);
        } else {
            // On its hands and knees pushing itself up (bent far over them, its arms straight down to the floor); onto
            // one knee, its left hand on that knee, its right arm hanging a little bent; then up, its back and head
            // coming up a little after its legs. (Lying: its arms in under it.)
            float bent = 1 - riseStraight(t);
            rx = Mth.lerp(l, -0.12F * k, -0.3F);
            lx = Mth.lerp(l, Mth.lerp(oneKnee, -0.12F, -0.3F) * k, -0.3F);
            elbows[0] = -0.35F * oneKnee * k;
            elbows[1] = -0.1F * oneKnee * k;
            ry = 0;
            ly = 0.15F * oneKnee * k;
            hunch = Mth.lerp(oneKnee, FOURS_HUNCH, 0.35F) * bent + breath * k;
            head = Mth.lerp(oneKnee, 0.6F, 0.3F) * bent;
        }
        // Lying on its face: straight, its face turned a little up off the floor.
        hunch *= 1 - l;
        head = Mth.lerp(l, head, -0.25F);
        model.rightArm.xRot = rx;
        model.leftArm.xRot = lx;
        model.rightArm.yRot = ry;
        model.leftArm.yRot = ly;
        model.rightArm.zRot = 0.05F;
        model.leftArm.zRot = -0.05F;
        bend(model, hunch);
        // Driving the knife in: its shoulders drawn back into it, and in (as its body leans: back is along it).
        back *= 1 - l;
        shouldersIn *= 1 - l;
        model.rightArm.x = -5 + shouldersIn;
        model.leftArm.x = 5 - shouldersIn;
        model.rightArm.y -= back * Mth.sin(hunch);
        model.leftArm.y -= back * Mth.sin(hunch);
        model.rightArm.z += back * Mth.cos(hunch);
        model.leftArm.z += back * Mth.cos(hunch);
        model.head.xRot = head;
        model.head.yRot = 0;
        model.head.zRot = 0;
        // On its knees (legs: straightening as it lies down; on one knee, its left leg ahead), a little apart.
        float fold = k * (1 - l);
        model.rightLeg.yRot = 0;
        model.leftLeg.yRot = 0;
        model.rightLeg.zRot = 0.08F * fold;
        model.leftLeg.zRot = -0.08F * fold;
        model.hat.copyFrom(model.head);
    }

    /**
     * Bent forward {@code angle} radians at its waist: its body, head and arms moved with it (bent round its neck, as
     * the model would, its hips would swing out behind it, off its legs).
     */
    static void bend(HumanoidModel<?> model, float angle) {
        float sin = Mth.sin(angle), cos = Mth.cos(angle);
        model.body.xRot = angle;
        // Its neck where the body's top goes, bent round its hips (12 pixels under it).
        model.body.y = 12 * (1 - cos);
        model.body.z = -12 * sin;
        model.head.y = model.body.y;
        model.head.z = model.body.z;
        // Its shoulders 2 pixels down the body.
        model.rightArm.y = model.leftArm.y = model.body.y + 2 * cos;
        model.rightArm.z = model.leftArm.z = model.body.z + 2 * sin;
    }

    /** Defeated in WHITE SPACE: on one knee (0 standing to 1), then up again. */
    static float standKneel(float t) {
        return OmoriDefeat.ease(t / 8) * (1 - OmoriDefeat.ease((t - OmoriDefeat.STAND_RISES) / 12));
    }

    /**
     * On one knee, hurt: its right knee on the ground (that thigh straight down, the shin flat behind it), its left foot
     * flat ahead (that thigh forward, the shin straight down: the knees bending, BentLimbs), slumped, its head down,
     * breathing hard, its left hand on its left knee, its right arm hanging; then it gets up.
     */
    private static void standPose(HumanoidModel<?> model, float t, float ageInTicks) {
        float a = standKneel(t);
        float breath = Mth.sin(ageInTicks * 0.3F) * 0.05F;
        model.rightLeg.yRot = Mth.lerp(a, model.rightLeg.yRot, 0);
        model.rightLeg.zRot = Mth.lerp(a, model.rightLeg.zRot, 0.04F);
        model.leftLeg.yRot = Mth.lerp(a, model.leftLeg.yRot, 0);
        model.leftLeg.zRot = Mth.lerp(a, model.leftLeg.zRot, -0.04F);
        bend(model, Mth.lerp(a, 0, 0.35F + breath));
        model.head.xRot = Mth.lerp(a, model.head.xRot, 0.5F + breath * 0.5F);
        model.head.yRot = Mth.lerp(a, model.head.yRot, 0);
        model.rightArm.xRot = Mth.lerp(a, model.rightArm.xRot, -0.1F + breath);
        model.rightArm.zRot = Mth.lerp(a, model.rightArm.zRot, 0.12F);
        model.leftArm.xRot = Mth.lerp(a, model.leftArm.xRot, -0.35F);
        model.leftArm.yRot = Mth.lerp(a, model.leftArm.yRot, 0.15F);
        model.leftArm.zRot = Mth.lerp(a, model.leftArm.zRot, -0.05F);
        model.hat.copyFrom(model.head);
    }

    /** Sunk to its knees: the whole of it lower (its legs fold back under it). */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        Sequence s = of(event.getEntity());
        if (s == null || event.isCanceled()) {
            return;
        }
        if (alpha(event.getEntity(), event.getPartialTick()) <= 0) {
            // In its door: not drawn at all (nor its knife, nor its name).
            event.setCanceled(true);
            return;
        }
        event.getPoseStack().pushPose();
        float t = s.time(event.getPartialTick());
        if (s.fall() || s.kind == DefeatKind.GROUND) {
            steady(event.getEntity(), t);
        }
        if (s.fall()) {
            // Turning a little in the air as it falls, round its middle: pitching and rolling, slowly, each its own way.
            float raise = fallRaise(s, t);
            float yaw = Mth.rotLerp(event.getPartialTick(), event.getEntity().yBodyRotO, event.getEntity().yBodyRot);
            PoseStack pose = event.getPoseStack();
            pose.translate(0, FALL_MIDDLE, 0);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(4 * Mth.sin(t * 0.21F) * raise));
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(5 * Mth.sin(t * 0.17F + 1.3F) * raise));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
            pose.translate(0, -FALL_MIDDLE, 0);
            LOWERED.add(event.getEntity().getId());
            return;
        }
        if (s.stab() || s.rise()) {
            // On its knees, then on its face (tipped forward round the ground under it, its legs straightening).
            float l = lying(s, t);
            float yaw = Mth.rotLerp(event.getPartialTick(), event.getEntity().yBodyRotO, event.getEntity().yBodyRot);
            PoseStack pose = event.getPoseStack();
            pose.translate(0, LYING_LIFT * l, 0);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90 * l));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
            pose.translate(0, -drop(legs(s, t)), 0);
        } else if (s.stand()) {
            // On one knee in WHITE SPACE: as low as its legs so bent take it.
            event.getPoseStack().translate(0, -drop(legs(s, t)), 0);
        } else {
            // Taken where it fell: the whole of it where its motion has it at this moment (client/DefeatMotion: down as far
            // as its legs so bent take it, forward as its knees go, its feet where they stood; tipped over and up off the
            // floor, yanked in), in the way it faces: its door (groundYaw).
            LivingEntity entity = event.getEntity();
            float[] v = motion(entity, s, t, event.getPartialTick());
            float w = OmoriDefeat.ease(t / TAKES_OVER);
            float body = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
            PoseStack pose = event.getPoseStack();
            if (s.hasDoor && t >= OmoriDefeat.GRAB) {
                // Yanked: seen where the yank has it at this very moment (Sequence.position), wherever its own body is
                // by now (a little behind that on its own client, more for whoever else looks; kept before its door
                // while this goes in at it). (Nothing of it is seen that is through its doorway: throughDoor.)
                Vec3 has = entity.getPosition(event.getPartialTick()), is = s.position(t);
                pose.translate(is.x - has.x, is.y - has.y, is.z - has.z);
            }
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-groundYaw(entity, s, t, event.getPartialTick())));
            pose.translate(v[FollowUpMotion.ROOT_X] * w, v[FollowUpMotion.ROOT_Y] * w, v[FollowUpMotion.ROOT_Z] * w);
            pose.mulPose(com.mojang.math.Axis.YP.rotation(v[FollowUpMotion.ROOT_YAW] * w));
            pose.mulPose(com.mojang.math.Axis.XP.rotation(v[FollowUpMotion.ROOT_PITCH] * w));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(body));
        }
        LOWERED.add(event.getEntity().getId());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (LOWERED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    /** Its own camera, placed each frame before the world is drawn. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (mc.screen instanceof DefeatScreen screen) {
            screen.frame(partial);
        }
        // On one knee in WHITE SPACE: its own eyes lower too (back up as it gets up, the camera easing back after).
        Sequence s = mc.player == null ? null : of(mc.player);
        if (s != null && s.stand() && mc.getCameraEntity() == mc.player) {
            float eye = mc.player.getEyeHeight() - drop(legs(s, s.time(partial)));
            com.omori.omorimod.mixin.client.CameraAccessor camera = (com.omori.omorimod.mixin.client.CameraAccessor) mc.gameRenderer.getMainCamera();
            camera.omori$setEyeHeight(eye);
            camera.omori$setEyeHeightOld(eye);
        }
    }

    /** Stabbed itself, on its way to WHITE SPACE: its loading screen black too (all black from the dark to the light). */
    @SubscribeEvent
    public static void onScreenRender(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Sequence s = mc.player == null ? null : of(mc.player);
        if (event.getScreen() instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen && s != null && (s.stab() || s.rise())) {
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, 0xFF000000);
        }
    }

    /**
     * Its player doesn't move, jump or crouch meanwhile, whatever of it is being seen (falling into its door, on its
     * knees, dragged, its STAB, getting up, on one knee in WHITE SPACE): its body is the sequence's. (It was only so on
     * one knee: on its knees or dragged, its keys still moved it a little each tick, and jumping made it hop; the user's:
     * "las animaciones estan conservando los imputs de movimientos del jugador".)
     */
    @SubscribeEvent
    public static void onMovementInput(net.neoforged.neoforge.client.event.MovementInputUpdateEvent event) {
        Sequence s = of(event.getEntity());
        if (s != null) {
            event.getInput().forwardImpulse = 0;
            event.getInput().leftImpulse = 0;
            event.getInput().up = event.getInput().down = event.getInput().left = event.getInput().right = false;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
        }
    }

    /** Nor hits nor uses anything (its arm's swing would be over its pose, its body turned to where it looks). */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGH)
    public static void onInteraction(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && of(mc.player) != null) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- dragged along (its own player)

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        Sequence s = of(player);
        if (s == null) {
            return;
        }
        float t = s.time(0);
        float yaw = s.towardsDoor();
        if (s.stand()) {
            // On one knee where it is.
            player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
            return;
        }
        if (s.fall()) {
            // Falling straight down into its door (right under it, OmoriDefeat), never slowed down: nothing of the way it
            // was going takes it sideways (a little nearer over the door each tick, if it is off it).
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(0, v.y, 0);
            double toX = s.door.x - player.getX(), toZ = s.door.z - player.getZ();
            if (toX * toX + toZ * toZ > 1e-4) {
                player.setPos(player.getX() + toX * 0.35, player.getY(), player.getZ() + toZ * 0.35);
            }
            player.fallDistance = 0;
            return;
        }
        // Going nowhere, but coming down if it was off its feet (to where it all happens, the sequence's origin).
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() != player && mc.getConnection() != null && t < OmoriDefeat.GRAB && player.getY() > s.origin.y - 0.5) {
            // (Its client says nothing of where it goes while the camera is off it: where it comes down to, told here.)
            mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos(
                    player.getX(), player.getY(), player.getZ(), player.onGround()));
        }
        if (s.hasDoor && t >= OmoriDefeat.GRAB) {
            // (Moved here, at the end of its tick, it is seen where this puts it only two ticks from now: where it is to be then.)
            Vec3 at = s.body(t + 2);
            player.setPos(at.x, at.y, at.z);
            player.setYRot(yaw);
            player.setYBodyRot(yaw);
            player.setYHeadRot(yaw);
        }
    }

    // ---------------------------------------------------------------- the red hands

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || ACTIVE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drew = false, streaked = false;
        for (Map.Entry<Integer, Sequence> entry : ACTIVE.entrySet()) {
            Sequence s = entry.getValue();
            float t = s.time(partial);
            if (s.fall()) {
                // Falling into the void: the air streaking past it.
                Entity falling = mc.level.getEntity(entry.getKey());
                if (falling != null && t < fallsIn(falling, s) + STREAKS_GONE) {
                    drawStreaks(pose, buffers, camera, s, falling, partial, t);
                    streaked = true;
                }
                continue;
            }
            if (!s.hasDoor || t < OmoriDefeat.HANDS_OUT || t > OmoriDefeat.END + 2) {
                continue;
            }
            Entity entity = mc.level.getEntity(entry.getKey());
            // (Where it is seen: yanked, where the yank has it, as its model is drawn.)
            Vec3 body = entity != null && t < OmoriDefeat.GRAB ? entity.getPosition(partial) : s.position(t);
            float alpha = Mth.clamp((t - OmoriDefeat.HANDS_OUT) / 4, 0, 1) * (1 - Mth.clamp((t - (OmoriDefeat.END - 6)) / 8, 0, 1));
            // (Its pose and the way it faces: as it is drawn. Not there to be seen: as the time alone has it, facing its door.)
            float[] v = new float[FollowUpMotion.CHANNELS];
            TAKEN.sample(entity != null ? groundTime(entity, s, t, partial) : t, true, v);
            drawHands(pose, buffers, camera, s, body, v, entity != null ? groundYaw(entity, s, t, partial) : s.towardsDoor(), t, alpha);
            drew = true;
        }
        if (drew) {
            buffers.endBatch(RenderType.entityTranslucent(ARM));
        }
        if (streaked) {
            buffers.endBatch(RenderType.debugQuads());
        }
    }

    /**
     * Falling into the void, nothing there says that it falls: it hung in the dark while its door grew under it. So the
     * air it falls through is seen: thin pale streaks standing in the dark round the way it falls (STREAKS of them, each
     * in its own place round that way, one above another every STREAK_EVERY blocks, as long as it has length), still
     * where they are, so that OMORI, and its own eyes after it, go down past them as fast as it falls; only those near
     * it are seen, the fainter the further above or under it they are, and the slower it falls; gone as it is in its
     * door (over STREAKS_GONE ticks). Thin to whoever looks, however near them it is (as wide as STREAK_THIN of its way
     * to them, never under STREAK_LEAST nor over STREAK_WIDTH: of one width whatever the way, those by OMORI's own eyes,
     * which fall after it in among them, were bars across its screen), and none right by those eyes (within
     * STREAKS_BY_EYES, coming over STREAKS_BY_EYES_FADE more).
     */
    private static final int STREAKS = 34;
    private static final float STREAK_EVERY = 11, STREAKS_NEAR = 1.7F, STREAKS_FAR = 6.5F, STREAKS_SEEN = 10, STREAK_WIDTH = 0.035F, STREAKS_GONE = 4;
    private static final float STREAK_THIN = 0.0026F, STREAK_LEAST = 0.004F, STREAKS_BY_EYES = 1.2F, STREAKS_BY_EYES_FADE = 1.8F;

    /** A number from 0 to 1 that is always the same for the same two (a streak's own, and which of its things). */
    private static float chance(int i, int what) {
        float x = Mth.sin(i * 12.9898F + what * 78.233F) * 43758.547F;
        return x - Mth.floor(x);
    }

    private static void drawStreaks(PoseStack pose, MultiBufferSource buffers, Vec3 camera, Sequence s, Entity entity, float partial, float t) {
        Vec3 body = entity.getPosition(partial);
        // (How fast it falls, blocks a tick: nothing to see of the air round what hardly moves.)
        float speed = (float) Math.abs(entity.getY() - entity.yOld);
        float seen = Mth.clamp(speed / 1.2F, 0, 1) * OmoriDefeat.ease(t / 3) * (1 - Mth.clamp((t - fallsIn(entity, s)) / STREAKS_GONE, 0, 1));
        if (seen <= 0.01F) {
            return;
        }
        VertexConsumer consumer = buffers.getBuffer(RenderType.debugQuads());
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < STREAKS; i++) {
            float angle = i * 2.39996F + chance(i, 1), far = Mth.lerp(Mth.sqrt(chance(i, 2)), STREAKS_NEAR, STREAKS_FAR);
            double x = s.door.x + Mth.cos(angle) * far, z = s.door.z + Mth.sin(angle) * far;
            float length = 1.2F + 2.2F * chance(i, 3), from = chance(i, 4) * STREAK_EVERY, bright = 0.45F + 0.55F * chance(i, 5);
            // Turned to face whoever looks, about its own length (straight up).
            double ax = z - camera.z, az = -(x - camera.x), across = Math.sqrt(ax * ax + az * az);
            if (across < 1e-4) {
                continue;
            }
            ax /= across;
            az /= across;
            int first = Mth.floor((body.y - STREAKS_SEEN - from) / STREAK_EVERY), last = Mth.floor((body.y + STREAKS_SEEN + 2 - from) / STREAK_EVERY);
            for (int k = first; k <= last; k++) {
                double low = from + k * STREAK_EVERY, high = low + length;
                // (Its middle's height off OMORI's own middle.)
                float off = (float) Math.abs((low + high) / 2 - (body.y + 0.9));
                // (How near whoever looks the nearest of it is.)
                double over = Math.max(0, Math.max(low - camera.y, camera.y - high));
                float near = (float) Math.sqrt(across * across + over * over);
                float alpha = seen * bright * 0.5F * Mth.clamp(1 - off / STREAKS_SEEN, 0, 1) * Mth.clamp((near - STREAKS_BY_EYES) / STREAKS_BY_EYES_FADE, 0, 1);
                if (alpha <= 0.01F) {
                    continue;
                }
                int a = (int) (alpha * 255);
                float half = Mth.clamp(STREAK_THIN * near, STREAK_LEAST, STREAK_WIDTH), wx = (float) ax * half, wz = (float) az * half;
                float lx = (float) (x - camera.x), lz = (float) (z - camera.z), ly = (float) (low - camera.y), hy = (float) (high - camera.y);
                // (Sharp at its ends: brightest along its middle, nothing at its tips.)
                float my = (ly + hy) / 2;
                consumer.addVertex(m, lx - wx, ly, lz - wz).setColor(255, 255, 255, 0);
                consumer.addVertex(m, lx + wx, ly, lz + wz).setColor(255, 255, 255, 0);
                consumer.addVertex(m, lx + wx, my, lz + wz).setColor(255, 255, 255, a);
                consumer.addVertex(m, lx - wx, my, lz - wz).setColor(255, 255, 255, a);
                consumer.addVertex(m, lx - wx, my, lz - wz).setColor(255, 255, 255, a);
                consumer.addVertex(m, lx + wx, my, lz + wz).setColor(255, 255, 255, a);
                consumer.addVertex(m, lx + wx, hy, lz + wz).setColor(255, 255, 255, 0);
                consumer.addVertex(m, lx - wx, hy, lz - wz).setColor(255, 255, 255, 0);
            }
        }
    }

    /**
     * A red arm out of the doorway to OMORI's wrists (in front of it, at its arms' height once they
     * are pulled out): stretched as far as it needs, the hand keeping its size, a slow wave along it.
     */
    private static void drawHands(PoseStack pose, MultiBufferSource buffers, Vec3 camera, Sequence s, Vec3 body, float[] v, float yaw, float t,
                                  float alpha) {
        Vec3 facing = s.doorFacing();
        float e = t >= OmoriDefeat.GRAB ? 1 : handsOut(t);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(ARM));
        // One arm, low out of the doorway, to OMORI's left hand held out to it.
        Vec3 from = s.door.add(facing.scale(0.04)).add(0, GRIP_UP, 0);
        // (Where its left hand's end is and the way its forearm goes, as its pose has them at this very moment
        // (DefeatMotion.hand, forearm: the same pose its model is drawn in): on its knee, out to the red hand, yanked,
        // flying in. The red fingers under it and round it to the wrist.)
        Vec3 hand = body.add(inWorld(DefeatMotion.hand(v, true).div(16), yaw)), along = inWorld(DefeatMotion.forearm(v, true), yaw);
        Vec3 wrist = hand.subtract(along.scale(GRIP_BACK)).subtract(0, GRIP_UNDER, 0);
        if (wrist.subtract(from).dot(facing) <= 0) {
            // Back in at its door with what it holds: no more of it out here.
            return;
        }
        Vec3 to = from.add(wrist.subtract(from).scale(Math.min(1, e)));
        drawArm(consumer, pose, camera, from, to, t, alpha, true);
    }

    /** A way in a body's own frame (to its left, up, forward), that body facing {@code yaw} degrees: in the world. */
    private static Vec3 inWorld(org.joml.Vector3f own, float yaw) {
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        return new Vec3(own.x * cos - own.z * sin, own.y, own.x * sin + own.z * cos);
    }

    /** One arm from the doorway to {@code to}, facing the camera around its own length. */
    private static void drawArm(VertexConsumer consumer, PoseStack pose, Vec3 camera, Vec3 from, Vec3 to, float t, float alpha,
                                boolean mirror) {
        Vec3 along = to.subtract(from);
        double length = along.length();
        if (length < 0.05 || alpha <= 0) {
            return;
        }
        Vec3 dir = along.scale(1 / length);
        Vec3 toCamera = camera.subtract(from.add(along.scale(0.5)));
        Vec3 across = dir.cross(toCamera);
        across = across.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : across.normalize();
        Vec3 normalCam = toCamera.normalize();
        float hand = (float) Math.min(HAND_LENGTH, length * 0.6);
        float forearm = (float) length - hand;
        int color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        float v0 = mirror ? 1 : 0, v1 = mirror ? 0 : 1;
        // The forearm in pieces (a wave runs along it), then the hand whole.
        int pieces = 6;
        Vec3 prev = null;
        float prevU = 0;
        for (int i = 0; i <= pieces; i++) {
            float f = i / (float) pieces;
            float wave = Mth.sin(t * 0.45F + f * 4.5F) * 0.035F * (1 - f);
            Vec3 at = from.add(dir.scale(forearm * f)).add(across.scale(wave));
            float u = HAND_U * f;
            if (prev != null) {
                quad(consumer, pose, camera, prev, at, across, ARM_WIDTH, prevU, u, v0, v1, color, normalCam);
            }
            prev = at;
            prevU = u;
        }
        quad(consumer, pose, camera, prev, to, across, ARM_WIDTH, HAND_U, 1, v0, v1, color, normalCam);
    }

    private static void quad(VertexConsumer consumer, PoseStack pose, Vec3 camera, Vec3 a, Vec3 b, Vec3 across, float width,
                             float u0, float u1, float v0, float v1, int color, Vec3 normal) {
        Vec3 half = across.scale(width / 2);
        Matrix4f m = pose.last().pose();
        vertex(consumer, pose, m, a.add(half).subtract(camera), u0, v0, color, normal);
        vertex(consumer, pose, m, a.subtract(half).subtract(camera), u0, v1, color, normal);
        vertex(consumer, pose, m, b.subtract(half).subtract(camera), u1, v1, color, normal);
        vertex(consumer, pose, m, b.add(half).subtract(camera), u1, v0, color, normal);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f m, Vec3 p, float u, float v, int color, Vec3 normal) {
        consumer.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), (float) normal.x, (float) normal.y, (float) normal.z);
    }

    /** The way its body faces, last told the server (BodyYawPayload: its door comes before it, as this client shows it). */
    private static float sentBodyYaw = Float.NaN;

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        reckonFalls(mc);
        if (mc.player == null || mc.getConnection() == null) {
            return;
        }
        float body = mc.player.yBodyRot;
        if (Float.isNaN(sentBodyYaw) || Math.abs(Mth.wrapDegrees(body - sentBodyYaw)) > 2) {
            sentBodyYaw = body;
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.omori.omorimod.network.BodyYawPayload(body));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        sentBodyYaw = Float.NaN;
        ACTIVE.clear();
        LANDED.clear();
        FALLS_IN.clear();
        THROUGH.clear();
        STRIDE.clear();
        LOWERED.clear();
        BENDS.clear();
        posedBends = null;
    }
}
