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
 * A defeated OMORI being taken back to WHITE SPACE (battle/OmoriDefeat), as everyone sees it: it sinks to its knees
 * (legs folded under it, slumped, its head hanging, trembling more and more), looks up as the WHITE DOOR opens, one of
 * OMORI's red hands reaches out of the doorway, seizes its hands (its arms pulled straight out; no more trembling) and
 * drags it in on its knees;
 * it is gone once in the door. Its own player also gets DefeatScreen (the camera,
 * the dark, the skip button) and is moved along the drag here. Falling into the void, it falls instead, arms up, into
 * its door lying under it (on the way it was going), and on through it.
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
    /** Pulled to its door: its thighs going forward this much more (its shins still on the floor). */
    private static final float PULLED_LEAN = 0.3F;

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

        /** Where OMORI ends up being dragged: off its feet before the doorway, its hands (ahead of it) in it. */
        Vec3 dragEnd() {
            return door.add(doorFacing().scale(HAND_FLYING));
        }

        float time(float partialTick) {
            if (timeForTests != null) {
                return timeForTests;
            }
            Minecraft mc = Minecraft.getInstance();
            return mc.level == null ? 0 : mc.level.getGameTime() - start + partialTick;
        }

        /** Where it is (on its knees, being dragged) at {@code t}. (Falling, its client just lets it fall on.) */
        Vec3 position(float t) {
            if (!hasDoor || t < OmoriDefeat.GRAB) {
                return origin;
            }
            float d = dragProgress(t);
            return origin.add(dragEnd().subtract(origin).scale(d));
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

    /** On its knees: 0 standing to 1 (coming down onto them softly: no bounce). */
    static float kneel(float t) {
        return OmoriDefeat.ease(t / 14);
    }

    /**
     * Taken on the ground, after the blow (OmoriDefeat's timeline): on its knees and hands, its head hanging, breathing
     * hard; its head up at its door (LOOK_UP_AT, over LOOK_UP_TICKS) before it opens; its left hand up off the floor to
     * the red hand coming out, reaching it just as the red hand does (over REACH_TICKS, up to GRAB), its right let hang;
     * yanked in at once.
     */
    private static final float LOOK_UP_AT = 17, LOOK_UP_TICKS = 8, REACH_TICKS = 6;
    /**
     * How far over it is bent at its waist on its knees and hands (its hands just on the floor, its arms straight down),
     * and reaching out to the red hand; how far in its left arm goes then (its hand before its face, a little to its left:
     * LEFT_HAND blocks).
     */
    static final float FOURS_HUNCH = 1.3F, GRAB_HUNCH = 0.55F, LEFT_IN = 0.15F, LEFT_HAND = 0.22F;

    /** Its head up at its door: 0 hanging to 1 up. */
    static float lookUp(float t) {
        return OmoriDefeat.ease((t - LOOK_UP_AT) / LOOK_UP_TICKS);
    }

    /** Its left arm up off the floor to the red hand: 0 on the floor to 1 out to it, just as the red hand gets there. */
    public static float reach(float t) {
        return OmoriDefeat.ease((t - (OmoriDefeat.GRAB - REACH_TICKS)) / REACH_TICKS);
    }

    /** Taken by the red hand, pulled: 0 to 1 (the yank). */
    static float pulled(float t) {
        return OmoriDefeat.ease((t - OmoriDefeat.GRAB) / FLIGHT_TICKS);
    }

    /**
     * Yanked in: from GRAB, over FLIGHT_TICKS, tipped forward round its knees (flightTilt: about FLIGHT_TILT degrees,
     * rocking a little once it is flying) and, from a tick on, up off the floor (FLIGHT_LIFT blocks, flightLift): its legs
     * straightening, then kicking; its left arm kept pointing at the red hand all along (so up over its head once it is
     * flying), its right trailing along it, swinging.
     */
    static final float FLIGHT_TICKS = 5, FLIGHT_TILT = 75, FLIGHT_LIFT = 0.5F;
    /** Its left arm out to the red hand (radians forward off straight down: all but level). */
    static final float LEFT_OUT = Mth.HALF_PI - 0.05F;
    /** The red hand's fingers: this far back along OMORI's left arm from its hand's end and lower, under it and round it to the wrist. */
    private static final float GRIP_BACK = 0.45F, GRIP_UNDER = 0.1F, GRIP_UP = 0.9F;
    /** How long the drag takes, from the yank to its door (ticks; OmoriDefeat.DRAG_END is the tick after). */
    static final float DRAG_TICKS = 5.6F;

    /** Tipped forward, flying in: 0 (on its knees) to 1. */
    static float flight(float t) {
        return OmoriDefeat.ease((t - OmoriDefeat.GRAB) / FLIGHT_TICKS);
    }

    /** Up off the floor: 0 to 1 (from a tick after the yank, as it is tipped over). */
    static float flightLift(float t) {
        return OmoriDefeat.ease((t - OmoriDefeat.GRAB - 1) / (FLIGHT_TICKS - 1));
    }

    /** How far forward it is tipped once flying in (degrees): rocking a little as it goes. */
    static float rockedTilt(float t) {
        return FLIGHT_TILT + 5 * Mth.sin((t - OmoriDefeat.GRAB) * 0.8F);
    }

    /** How far forward it is tipped, flying in (degrees; 0 on its knees). */
    static float flightTilt(float t) {
        return rockedTilt(t) * flight(t);
    }

    /** How far it is bent at its waist, taken on the ground (its breath aside: none once it reaches out). */
    static float groundHunch(Sequence s, float t) {
        float k = kneel(t), r = s.hasDoor ? reach(t) : 0, up = s.hasDoor ? lookUp(t) : 0;
        return Mth.lerp(s.hasDoor ? flight(t) : 0, Mth.lerp(r, FOURS_HUNCH - 0.12F * up, GRAB_HUNCH) * k, 0);
    }

    /** Its left arm, taken on the ground: radians forward off straight down, as the world sees it (its body's tilt aside). */
    static float groundLeftArm(Sequence s, float t) {
        return Mth.lerp(s.hasDoor ? reach(t) : 0, 0.1F * kneel(t), LEFT_OUT);
    }

    /**
     * Where its left hand's end is (blocks: out before its feet, up), bent {@code hunch} at its waist, its left arm
     * {@code arm} radians forward off straight down as the world sees it, sunk {@code drop}, tipped {@code tilt} radians
     * forward round its feet and {@code lift} up (as onRenderLivingPre does it): its hips 12 pixels up, its shoulder 10
     * over them along its body, its arm 10 long.
     */
    static float[] leftHand(float hunch, float arm, float drop, float tilt, float lift) {
        float shoulderOut = 0.625F * Mth.sin(hunch), shoulderUp = 0.75F + 0.625F * Mth.cos(hunch);
        // (In its body the arm is turned by its tilt as well: arm + tilt.)
        float out = shoulderOut + 0.625F * Mth.sin(arm + tilt), up = shoulderUp - 0.625F * Mth.cos(arm + tilt) - drop;
        return new float[]{out * Mth.cos(tilt) + up * Mth.sin(tilt), lift + up * Mth.cos(tilt) - out * Mth.sin(tilt)};
    }

    /** Its left hand flying (blocks out before its feet): how far before its door it is dragged to, its hand in the doorway. */
    static final float HAND_FLYING = leftHand(0, LEFT_OUT, 0, FLIGHT_TILT * Mth.DEG_TO_RAD, FLIGHT_LIFT)[0];

    /** How far along the drag: a yank, fast from the start, to its door. */
    static float dragProgress(float t) {
        float d = Mth.clamp((t - OmoriDefeat.GRAB) / DRAG_TICKS, 0, 1);
        return 1 - (1 - d) * (1 - d);
    }

    /** The red hand out of the doorway: 0 to 1, faster and faster (still coming as it takes OMORI's hand at GRAB). */
    public static float handsOut(float t) {
        float d = Mth.clamp((t - OmoriDefeat.HANDS_OUT) / (OmoriDefeat.GRAB - OmoriDefeat.HANDS_OUT), 0, 1);
        return d * (0.5F + 0.5F * d);
    }

    /**
     * Its opacity: never see-through; just gone once it is in its door (dragged up to the doorway, or fallen through
     * it far enough not to be seen under it).
     */
    public static float alpha(Entity entity, float partialTick) {
        Sequence s = of(entity);
        if (s == null) {
            return 1;
        }
        float t = s.time(partialTick);
        if (s.fall()) {
            // All of it under its doorway: gone in.
            return entity.getPosition(partialTick).y + entity.getBbHeight() < s.door.y ? 0 : 1;
        }
        return s.hasDoor && t >= OmoriDefeat.GRAB + DRAG_TICKS ? 0 : 1;
    }

    /** Its light: falling into the void (no light there), lit as if by its door. */
    public static int light(Entity entity, int light) {
        Sequence s = of(entity);
        return s != null && s.fall() ? LightTexture.FULL_BRIGHT : light;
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
                    : FollowUpClient.acting(entity) ? FollowUpClient.pose(model, entity, ageInTicks)
                    : AngryClient.acting(entity) ? AngryClient.pose(model, entity, ageInTicks)
                    : MementoClient.acting(entity) ? MementoClient.pose(model, entity, ageInTicks)
                    : SadClient.acting(entity) ? SadClient.pose(model, entity, ageInTicks)
                    : HappyClient.acting(entity) ? HappyClient.pose(model, entity, ageInTicks)
                    : WhiteSpaceChaseClient.involved(entity) ? WhiteSpaceChaseClient.pose(model, entity, ageInTicks)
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
        float[] legs = legs(s, t), elbows = new float[2];
        if (s.fall()) {
            fallPose(model, s, t, elbows);
        } else if (s.stand()) {
            standPose(model, t, ageInTicks);
        } else if (s.stab() || s.rise()) {
            stabPose(model, s, t, ageInTicks, elbows);
        } else {
            groundPose(model, s, t, ageInTicks, elbows);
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
     * foot back). Taken: down on its knees, its thighs going forward as it is pulled to its door. Falling: its knees a
     * little bent, ready to land. WHITE SPACE: on one knee. STAB: on its knees, straightening as it falls on its face;
     * RISE: the other way, then onto one knee, then up.
     */
    static float[] legs(Sequence s, float t) {
        if (s.fall()) {
            float raise = fallRaise(s, t);
            // (Drifting a little, one leg then the other.)
            float drift = Mth.sin(t * 0.3F);
            return new float[]{(-0.3F + 0.08F * drift) * raise, (0.6F + 0.15F * drift) * raise, (0.12F - 0.08F * drift) * raise,
                    (0.35F - 0.15F * drift) * raise};
        }
        if (s.stand()) {
            float a = standKneel(t);
            return new float[]{a * KNEEL_BACK_THIGH, a * KNEEL_BACK_KNEE, a * KNEEL_FRONT_THIGH, a * KNEEL_FRONT_KNEE};
        }
        if (s.stab() || s.rise()) {
            float fold = stabKneel(s, t) * (1 - lying(s, t)), one = s.rise() ? riseOneKnee(t) : 0;
            return new float[]{fold * Mth.lerp(one, KNEES_THIGH, KNEEL_BACK_THIGH), fold * Mth.lerp(one, KNEES_KNEE, KNEEL_BACK_KNEE),
                    fold * Mth.lerp(one, KNEES_THIGH, KNEEL_FRONT_THIGH), fold * Mth.lerp(one, KNEES_KNEE, KNEEL_FRONT_KNEE)};
        }
        float k = kneel(t), lean = s.hasDoor ? PULLED_LEAN * pulled(t) : 0, f = s.hasDoor ? flight(t) : 0;
        // (Off the floor: its legs trailing, kicking, one then the other, its feet up behind it.)
        float kick = Mth.sin((t - OmoriDefeat.GRAB) * 0.9F);
        return new float[]{Mth.lerp(f, (KNEES_THIGH - lean) * k, 0.1F + 0.15F * kick), Mth.lerp(f, (KNEES_KNEE + lean) * k, 0.45F + 0.3F * kick),
                Mth.lerp(f, (KNEES_THIGH - lean) * k, 0.1F - 0.15F * kick), Mth.lerp(f, (KNEES_KNEE + lean) * k, 0.45F - 0.3F * kick)};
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

    /**
     * Taken where it fell: down on its knees and hands (bent far over them, its arms straight down to the floor), its
     * head hanging, looking at the floor, breathing hard, tired (slow and deep, its back rising and falling, its head
     * nodding with it; no trembling); its head up at its door before it opens; its left hand up off the floor to the red
     * hand coming out, getting to it just as it does (its elbow bending on the way up), its right let hang, relaxed;
     * then at once yanked off its feet and in, its legs kicking, its right arm swinging, its head bobbing.
     */
    private static void groundPose(HumanoidModel<?> model, Sequence s, float t, float ageInTicks, float[] elbows) {
        float k = kneel(t), r = s.hasDoor ? reach(t) : 0, up = s.hasDoor ? lookUp(t) : 0;
        float f = s.hasDoor ? flight(t) : 0, tilt = s.hasDoor ? flightTilt(t) * Mth.DEG_TO_RAD : 0;
        // Breathing hard, tired: slow and deep, in quicker than out; held as it reaches out to the red hand.
        float phase = ageInTicks * 0.24F;
        float breath = (Mth.sin(phase) + 0.3F * Mth.sin(2 * phase)) * k * (1 - r);
        float swing = Mth.sin((t - OmoriDefeat.GRAB) * 0.7F + 1);

        // Legs: on its knees (legs), a little apart; trailing, off the floor, kicking.
        model.rightLeg.yRot = 0;
        model.leftLeg.yRot = 0;
        model.rightLeg.zRot = 0.08F * k;
        model.leftLeg.zRot = -0.08F * k;
        // Body: bent far over its hands on the floor, its back rising as it breathes in (a little less bent, its head up);
        // up some, reaching out to the red hand; straight, yanked off the floor (onRenderLivingPre tips it all forward).
        bend(model, groundHunch(s, t) - 0.05F * breath);
        // Head: hanging, looking at the floor, nodding with its breath; up at its door, kept on it; flying in, up at it,
        // over its arms, bobbing.
        model.head.xRot = Mth.lerp(f, Mth.lerp(up, 1.0F, -0.25F) * k + 0.04F * breath, -0.25F) - 0.6F * tilt + 0.1F * swing * f;
        model.head.yRot = 0;
        model.head.zRot = 0;
        // Arms: straight down, its hands on the floor; then its left out to the red hand, a little in (before its face),
        // taken by it, its right let hang, relaxed, a little bent; flying in, its left up over its head, ahead of it, its
        // right trailing along it, swinging.
        float floor = -0.1F * k;
        // (Its left kept pointing where the red hand is, its body tipping over: up over its head once flying.)
        model.leftArm.xRot = -(groundLeftArm(s, t) + tilt);
        model.leftArm.yRot = Mth.lerp(r, 0, LEFT_IN);
        model.leftArm.zRot = Mth.lerp(r, -0.06F * k, 0);
        model.rightArm.xRot = Mth.lerp(f, Mth.lerp(r, floor, -0.15F), 0.25F + 0.35F * swing);
        model.rightArm.yRot = 0;
        model.rightArm.zRot = Mth.lerp(f, Mth.lerp(r, 0.06F * k, 0.1F), 0.15F);
        // (Its elbows giving a little on the floor as it breathes out; its left bending as its hand comes up off the
        // floor, straight again, taken; its right a little bent.)
        float floorElbow = -(0.07F - 0.04F * breath) * k;
        elbows[0] = Mth.lerp(f, Mth.lerp(r, floorElbow, -0.35F), -0.3F + 0.15F * swing);
        elbows[1] = (Mth.lerp(r, floorElbow, 0) - 0.6F * Mth.sin(r * Mth.PI)) * (1 - f);
        model.hat.copyFrom(model.head);
    }

    /** Falling: its arms up and its knees bent (ready to land): 0 to 1, at once as it starts falling. */
    static float fallRaise(Sequence s, float t) {
        return OmoriDefeat.ease(t / Math.min(6, Math.max(2, s.fallIn / 2F)));
    }

    /**
     * Falling, its arms up: turned out from its sides only so far round z (radians), close by its head but never into it
     * (its sleeves' inner side just outside its hat's at its ears, 4.25 pixels from its middle); fluttering a little more
     * or less than that.
     */
    static final float FALL_ARMS_OUT = 0.28F, FALL_FLUTTER = 0.05F;
    /** Its middle, where it turns a little round, falling (blocks up from its feet). */
    private static final float FALL_MIDDLE = 0.9F;

    /**
     * Falling into the void: in free fall, both arms raised up in the air as it starts falling and kept there, close by
     * its head, bent a little at the elbows, its legs held ready to land, its knees a little bent, looking down at the door
     * it falls into; all of it fluttering a little in the air rushing past, each its own way (onRenderLivingPre turns it a
     * little too, slowly).
     */
    private static void fallPose(HumanoidModel<?> model, Sequence s, float t, float[] elbows) {
        float raise = fallRaise(s, t);
        float right = Mth.sin(t * 0.35F), left = Mth.sin(t * 0.4F + 2), drift = Mth.sin(t * 0.25F + 1);
        model.rightArm.xRot = Mth.lerp(raise, 0, -Mth.PI + 0.3F + 0.06F * right);
        model.leftArm.xRot = Mth.lerp(raise, 0, -Mth.PI + 0.3F + 0.06F * left);
        model.rightArm.yRot = 0;
        model.leftArm.yRot = 0;
        // (Raised, turning round z takes its right arm out the other way than hanging: towards -x, its left to +x.)
        model.rightArm.zRot = Mth.lerp(raise, 0.1F, -FALL_ARMS_OUT - FALL_FLUTTER * left);
        model.leftArm.zRot = Mth.lerp(raise, -0.1F, FALL_ARMS_OUT + FALL_FLUTTER * right);
        elbows[0] = (-0.2F + 0.08F * right) * raise;
        elbows[1] = (-0.2F + 0.08F * left) * raise;
        // Legs ready to land (legs): one a little forward, the other a little back, apart, drifting.
        model.rightLeg.yRot = 0;
        model.leftLeg.yRot = 0;
        model.rightLeg.zRot = Mth.lerp(raise, 0, 0.14F + 0.03F * drift);
        model.leftLeg.zRot = Mth.lerp(raise, 0, -0.14F + 0.03F * drift);
        model.body.xRot = 0;
        model.head.xRot = 0.6F + 0.05F * drift * raise;
        // (Not turned aside: its head's corners would go into its arms, so close by it.)
        model.head.yRot = 0;
        model.head.zRot = 0;
        model.hat.copyFrom(model.head);
    }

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
        } else {
            // Yanked off the floor, dragged in: tipped forward round its feet, up off the floor.
            float f = s.hasDoor ? flight(t) : 0;
            if (f > 0) {
                float yaw = Mth.rotLerp(event.getPartialTick(), event.getEntity().yBodyRotO, event.getEntity().yBodyRot);
                PoseStack pose = event.getPoseStack();
                pose.translate(0, FLIGHT_LIFT * flightLift(t), 0);
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(flightTilt(t)));
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
            }
            event.getPoseStack().translate(0, -drop(legs(s, t)), 0);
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
        float yaw = (float) Math.toDegrees(Math.atan2(-(s.door.x - s.origin.x), s.door.z - s.origin.z));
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
            Vec3 at = s.position(t);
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
        boolean drew = false;
        for (Map.Entry<Integer, Sequence> entry : ACTIVE.entrySet()) {
            Sequence s = entry.getValue();
            float t = s.time(partial);
            if (s.fall() || !s.hasDoor || t < OmoriDefeat.HANDS_OUT || t > OmoriDefeat.END + 2) {
                continue;
            }
            Entity entity = mc.level.getEntity(entry.getKey());
            Vec3 body = entity != null ? entity.getPosition(partial) : s.position(t);
            float alpha = Mth.clamp((t - OmoriDefeat.HANDS_OUT) / 4, 0, 1) * (1 - Mth.clamp((t - (OmoriDefeat.END - 6)) / 8, 0, 1));
            drawHands(pose, buffers, camera, s, body, t, alpha);
            drew = true;
        }
        if (drew) {
            buffers.endBatch(RenderType.entityTranslucent(ARM));
        }
    }

    /**
     * A red arm out of the doorway to OMORI's wrists (in front of it, at its arms' height once they
     * are pulled out): stretched as far as it needs, the hand keeping its size, a slow wave along it.
     */
    private static void drawHands(PoseStack pose, MultiBufferSource buffers, Vec3 camera, Sequence s, Vec3 body, float t, float alpha) {
        Vec3 facing = s.doorFacing(), side = new Vec3(facing.z, 0, -facing.x);
        Vec3 towardDoor = s.door.subtract(body).multiply(1, 0, 1);
        towardDoor = towardDoor.lengthSqr() < 1e-4 ? facing.scale(-1) : towardDoor.normalize();
        Vec3 bodySide = new Vec3(towardDoor.z, 0, -towardDoor.x);
        float e = t >= OmoriDefeat.GRAB ? 1 : handsOut(t);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(ARM));
        // One arm, low out of the doorway, to OMORI's left hand held out to it.
        Vec3 from = s.door.add(facing.scale(0.04)).add(0, GRIP_UP, 0);
        // (Where its left hand is, as its pose has it at every moment (leftHand): on its knees, out to it, a little to its
        // left (LEFT_IN); tipped over, lifted, flying in. The red fingers under it and round it to the wrist.)
        float arm = groundLeftArm(s, t);
        float[] hand = leftHand(groundHunch(s, t), arm, drop(legs(s, t)), flightTilt(t) * Mth.DEG_TO_RAD, FLIGHT_LIFT * flightLift(t));
        Vec3 up = new Vec3(0, 1, 0), along = towardDoor.scale(Mth.sin(arm)).add(up.scale(-Mth.cos(arm)));
        Vec3 wrist = body.add(towardDoor.scale(hand[0])).add(up.scale(hand[1])).add(bodySide.scale(LEFT_HAND))
                .subtract(along.scale(GRIP_BACK)).subtract(up.scale(GRIP_UNDER));
        Vec3 to = from.add(wrist.subtract(from).scale(Math.min(1, e)));
        drawArm(consumer, pose, camera, from, to, t, alpha, true);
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
        LOWERED.clear();
        BENDS.clear();
        posedBends = null;
    }
}
