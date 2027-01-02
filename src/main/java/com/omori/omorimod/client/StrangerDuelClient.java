package com.omori.omorimod.client;

import com.mojang.math.Axis;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.network.StrangerDuelInputPayload;
import com.omori.omorimod.network.StrangerDuelPayload;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;

/**
 * The client's side of what goes on between STRANGER and OMORI (stranger/StrangerDuel): their motions
 * (client/StrangerMotion; DefeatClient's pose chain), its right click to parry, the clash's minigame (client/ClashScreen),
 * the camera beside them through it and what ends it, where OMORI is put, its keys held, the shears' parry before its own
 * eyes, the boards' dust under their feet as they are thrown.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StrangerDuelClient {

    private enum Kind {
        ATTACK, STAGGER, PARRY, FALL, TIRED, REMEDY, RISE, BRACED, SHOVED, STAB_KICK, PUSHING, SLASH, STABBED,
        // (Low in HEART: its second and third clashes, and what comes of the third.)
        LEAP, CAUGHT, BEARING, BLOCKING, TACKLE, TACKLED, PINNING, PINNED, PLUNGE, STABBED_DOWN, FURY, RECOILS, FALLEN,
        AFTER, LOWERS,
        // (Its second phase: its parry, with both arms; on its hands and knees, its JUICE spent.)
        GUARD, DRAINED,
        // (Its last stand: hauled to the middle of the stage as it falls; it looks up at whom it speaks to; one falls on
        // their knees, and gets up.)
        HAULED, LOOKS, FELLED, GOT_UP,
        // (What follows it, each by the scene's own clock (client/LastSceneMotion): one it holds; OMORI's shell.)
        HELD, SHELL
    }

    /** OMORI's motions of its second and third clashes (gone with it, when it is its own again). */
    private static final java.util.EnumSet<Kind> OMORI_KINDS = java.util.EnumSet.of(Kind.PUSHING, Kind.SLASH, Kind.STABBED, Kind.CAUGHT,
            Kind.BLOCKING, Kind.TACKLED, Kind.PINNED, Kind.STABBED_DOWN, Kind.FURY, Kind.AFTER, Kind.LOWERS);

    /** Where this client's player is in it (its own clash, its screen and camera): the clash, a leap to the next, the plunge, the STAB. */
    public enum Phase { NONE, CLASH, LEAP, PLUNGE, FINALE }

    /** Ticks a motion takes to come out of the one before. */
    private static final float BLEND = 3;

    /** A motion of one of them, since {@link #start} (client ticks); {@code clip} null: one that goes on by itself. */
    private static final class Move {
        final Kind kind;
        final int start;
        @Nullable
        final FollowUpMotion.Clip clip;
        @Nullable
        float[] from;
        float fromW;
        /** How its shears were aimed in the motion before (shearsAim), or null. */
        @Nullable
        float[] aimed;
        final float[] last = new float[CHANNELS];
        float lastW;

        Move(Kind kind, @Nullable FollowUpMotion.Clip clip) {
            this.kind = kind;
            this.start = ticks;
            this.clip = clip;
        }

        /** How fast it plays (its attack's, as the server has it come). */
        float pace = 1;
        /** The ticks from its start to its blow: as it comes, and as the settings of OMORI's enemies have it seen coming. */
        int comes, seen;

        float time(float partial) {
            return Pace.age(ticks - start + partial, comes, seen) * pace;
        }

        /** Its channels at {@code t} into {@code v}; how much of them shows. */
        float sample(float t, float[] v) {
            float w;
            if (clip == null) {
                float winning = (score - 0.5F) * 2, shows = 1;
                switch (kind) {
                    case HELD -> {
                        // (The scene's own tick at this frame: the same for all who see it.)
                        float at = LastStandClient.cutAge(t - (ticks - start));
                        shows = at < 0 ? 0 : LastSceneMotion.held(at, LastStandClient.steps(), v);
                    }
                    case SHELL -> {
                        float at = LastStandClient.cutAge(t - (ticks - start));
                        LastSceneMotion.shell(Math.max(0, at), LastStandClient.pace(), LastStandClient.stride(), LastStandClient.steps(), v);
                        shows = at < 0 ? 0 : 1;
                    }
                    case HAULED -> {
                        // (By its last stand's own clock, as the tendrils that pull it are.)
                        float at = LastStandClient.haulAge(t - (ticks - start));
                        LastSceneMotion.hauled(Math.max(0, at), LastStandClient.haul(), v);
                        shows = at < 0 ? 0 : 1;
                    }
                    case TIRED -> StrangerMotion.tired(t, v);
                    case DRAINED -> StrangerMotion.drained(t, v);
                    case LOOKS -> StrangerMotion.looking(t, v);
                    case BRACED -> StrangerMotion.braced(t, winning, v);
                    case BEARING -> StrangerMotion.bearing(t, winning, v);
                    case BLOCKING -> StrangerMotion.blocking(t, -winning, v);
                    case PINNING -> StrangerMotion.pinning(t, -winning, strength(), v);
                    case PINNED -> StrangerMotion.pinned(t, -winning, StrangerMotion.struck(t, strength()), v);
                    case FALLEN -> {
                        if (roseAt < start) {
                            StrangerMotion.fallen(t, v);
                        } else {
                            // (Getting up as it says it is tired: from then, to the frame.)
                            StrangerMotion.risen(t, start + t, ticks - roseAt + t - (ticks - start), v);
                        }
                    }
                    case AFTER -> StrangerMotion.after(t, v);
                    default -> StrangerMotion.pushing(t, -winning, v);
                }
                w = shows;
            } else {
                clip.sample(Math.min(t, clip.length), v);
                // (Worn out, it trembles through its attack and its parry.)
                if (clip == StrangerMotion.ATTACK_WEARY) {
                    StrangerMotion.strain(t, v);
                } else if (clip == StrangerMotion.BRACE) {
                    StrangerMotion.shudder(t, v);
                }
                w = clip == OMORI_PARRY ? t < 0 ? 0 : 1 - FollowUpMotion.ease(Mth.clamp((t - clip.length) / PARRY_BACK, 0, 1))
                        : clip.out > 0 ? clip.weight(t) : t < 0 ? 0 : clip.in > 0 ? FollowUpMotion.ease(t / clip.in) : 1;
            }
            if (from != null && t < BLEND) {
                float k = FollowUpMotion.ease(t / BLEND);
                for (int c = 0; c < CHANNELS; c++) {
                    v[c] = Mth.lerp(k, from[c], v[c]);
                }
                w = Mth.lerp(k, fromW, w);
            }
            return w;
        }

        boolean over() {
            if (kind == Kind.LOOKS) {
                // (Until its fight begins again: lastOver.)
                return false;
            }
            if (kind == Kind.HELD || kind == Kind.SHELL) {
                // (As long as the scene they are of: one it holds, until they are up again.)
                float at = LastStandClient.cutAge(0);
                return at < 0 || kind == Kind.HELD && at >= com.omori.omorimod.stranger.LastScene.ends(LastStandClient.steps());
            }
            if (clip == OMORI_PARRY) {
                return time(0) > clip.length + PARRY_BACK;
            }
            // (STRANGER on the boards or getting up: till BASIL's SOMETHING is round it, then its own stance again.)
            if (kind == Kind.FALLEN && wrapStart > start) {
                return ticks - wrapStart > com.omori.omorimod.stranger.StrangerDuel.WRAPS;
            }
            // (One that holds its last pose waits for the next; not for ever.)
            return clip != null && (clip.out > 0 ? time(0) > clip.length + 1 : time(0) > clip.length + 400)
                    || clip == null && ticks - start > 1200;
        }
    }

    private static final Map<Integer, Move> MOVES = new HashMap<>();
    /** STRANGER's parry, over whatever it was doing. */
    private static final Map<Integer, Move> OVER = new HashMap<>();
    /** Those the clash's end throws, and where each was a tick ago (for the dust under their feet). */
    private static final Map<Integer, Vec3> PUSHED = new HashMap<>();
    /** Where this client's player stands now, as the duel puts it (at the end of the tick, so it glides there). */
    @Nullable
    private static Vec3 standAt;

    private static int ticks;
    /** OMORI's share of the clash's bar; the key it asks; what the last press was (1 right, -1 wrong); presses so far. */
    private static float score = 0.5F;
    private static int key, mark, presses;
    private static long markAt;
    /** This client's OMORI in a clash or what ends it: with whom (-1: not), since when, how it ends (-1: still clashing). */
    private static int clashWith = -1;
    private static int endStart, endWon = -1, endOmori = -1;

    /**
     * Its right click parries until then (client ticks; 0: nothing coming), from {@link #parryOpens}; when the attack
     * began. Pressed before it opens: too early, that attack not to be turned aside any more.
     */
    private static int parryUntil, parryFrom, parryOpens;
    private static boolean parryEarly;
    /** Whether what comes is the tendril of BASIL's SOMETHING (after its shears); whom the swing coming is at, till when. */
    private static boolean parryTendril;
    private static int swingAt = -1, swingUntil;
    /** STRANGER sliding back from its parry: which, till when, where it was a tick ago (the dust under its heels). */
    private static int slider = -1, slideUntil;
    private static Vec3 slidAt = Vec3.ZERO;
    /** When STRANGER began to get up, saying it is tired (client ticks). */
    private static int roseAt = -100000;
    private static int ownParryAt = -1000;
    private static boolean chasing, parrySent;
    private static int dust, parriesSent;
    /** Those the duel stands facing each other (client ticks): STRANGER to whom it strikes or clashes with. */
    private static int facing = -1, facingWho = -1, facingUntil;

    // (Low in HEART.)
    /** The clash's round now, since when; where this client's player is in it, since when. */
    private static int round, roundStart;
    private static Phase phase = Phase.NONE;
    private static int phaseStart;
    /** The OMORI of the duel going on, as everyone sees it (-1: none). */
    private static int duelOmori = -1;
    /** Both turned as the third clash has them, until then. */
    private static int heldUntil, heldStranger = -1, heldOmori = -1;
    private static float strangerYaw, omoriYaw;
    /** The leap going on: since when, into which round (for the boards' dust). */
    private static int leapStart = -1000, leapInto;
    /** Whose leap onto OMORI's knife is going on, down where (null: none), up from where (null: not up yet). */
    private static int leaper = -1;
    @Nullable
    private static Vec3 leapTo, leapFrom;
    /** What it says now (-1: nothing; 0: in the third clash; 1, 2: after), since when; whether this player read it already. */
    private static int say = -1, sayStart;
    private static boolean sayRead;
    /** The STAB after the third clash: since when (-1: none), whose, what it takes. */
    private static int finaleStart = -1, finaleStranger = -1, finaleTakes;
    /** Its head: broken open, BASIL's SOMETHING round it (entity number and StrangerDuelPayload's flags); when that came out. */
    private static int flagsId = -1, flags;
    private static int wrapStart = -100000;
    /** Where its right eye is in the world (its layers say each frame), when last seen; where its broken head bleeds from. */
    private static Vec3 eyeAt = Vec3.ZERO, dripAt = Vec3.ZERO, headAt = Vec3.ZERO;
    /** Where its SOMETHING's back was last drawn in the world (null: not since the fight was begun again). */
    @Nullable
    private static Vec3 backAt;
    private static int eyeSeen = -1000, dripSeen = -1000, headSeen = -1000;
    /** Where the eye was on the screen as it went black (of its width and height). */
    private static float eyeX = 0.5F, eyeY = 0.4F;
    /** For tests: black drops of its broken head so far. */
    private static int drips;

    static {
        StrangerDuelPayload.clientHandler = StrangerDuelClient::receive;
    }

    private static final FollowUpMotion.Clip OMORI_PARRY = SadMotion.parry(SadFollowUps.PARRY_CUT, SadFollowUps.PARRY_TICKS);
    /**
     * Ticks OMORI takes, its parry done, to be back as it was: the clip ends in the guard of its DEFENSIVE RECOVERY's stance,
     * which here is not to be kept (the user's: "que omori no este haciendo la animacion de parrear todo el rato").
     */
    private static final float PARRY_BACK = 5;
    private static final AngryOwnEyes.Take OWN_PARRY = SadOwnEyes.parry(SadFollowUps.PARRY_CUT, SadFollowUps.PARRY_TICKS);
    private static final ResourceLocation LAYER = OmoriSprites.rl("stranger_parry");
    /** client/SkillTargeting's two 11 x 15 mice: left button lit, then right button lit, 1 pixel apart. */
    private static final ResourceLocation MOUSE = OmoriSprites.rl("textures/gui/mouse.png");
    private static final int MOUSE_W = 11, MOUSE_H = 15;

    private StrangerDuelClient() {
    }

    // ---------------------------------------------------------------- what happens

    private static void receive(StrangerDuelPayload p) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) {
            return;
        }
        int stranger = p.stranger(), other = p.other();
        boolean mine = other == me.getId();
        switch (p.kind()) {
            case StrangerDuelPayload.STRIKE -> {
                // (Its ticks to its hit, faster after each of OMORI's parries; value: the right click's window.)
                int windUp = p.next(), comes = Math.max(1, (int) p.x());
                float pace = com.omori.omorimod.stranger.StrangerDuel.STRIKE / (float) comes;
                Entity striker = mc.level.getEntity(stranger);
                Move swing = start(stranger, Kind.ATTACK, striker instanceof LivingEntity living && weary(living)
                        ? StrangerMotion.ATTACK_WEARY : StrangerMotion.ATTACK);
                swing.pace = pace;
                swing.comes = comes;
                swing.seen = windUp;
                // (BASIL's attack over whom it strikes, its burst when the hit lands.)
                SlashEffects.shears(other, pace, comes, windUp);
                swingAt = other;
                swingUntil = ticks + windUp + 2;
                face(stranger, other, windUp + 8);
                if (mine && omori(me)) {
                    expect(windUp, Math.round(p.value()), false);
                }
            }
            case StrangerDuelPayload.BRACE -> {
                start(stranger, Kind.GUARD, StrangerMotion.BRACE);
                // (The knife's cut over it came with the swing, before this.)
                SlashEffects.dropKnife(stranger);
                // (Its own swing, if one was coming, broken off: nothing of it to parry.)
                if (ticks < swingUntil) {
                    SlashEffects.dropShears(swingAt);
                    if (swingAt == me.getId() && !parryTendril) {
                        parryUntil = 0;
                    }
                    swingUntil = 0;
                }
                face(stranger, other, p.next() + 4);
                if (mc.level.getEntity(stranger) instanceof LivingEntity braced) {
                    skid(mc.level, braced, mc.level.getEntity(other));
                    slider = stranger;
                    slideUntil = ticks + com.omori.omorimod.stranger.StrangerDuel.BRACE_SLIDES + 2;
                    slidAt = braced.position();
                }
            }
            case StrangerDuelPayload.LASH -> {
                int windUp = p.next();
                com.omori.omorimod.client.stranger.LashRenderer.start(stranger, other, Math.max(1, (int) p.x()), windUp);
                if (mine && omori(me)) {
                    expect(windUp, Math.round(p.value()), true);
                }
            }
            case StrangerDuelPayload.LASH_TURNED -> {
                com.omori.omorimod.client.stranger.LashRenderer.turned(stranger);
                start(other, Kind.PARRY, OMORI_PARRY);
                if (mine) {
                    parryUntil = 0;
                    ownParryAt = ticks;
                }
            }
            case StrangerDuelPayload.PARRIED -> {
                OVER.put(stranger, new Move(Kind.PARRY, StrangerMotion.PARRY));
                // (The knife's cut over it came with the swing, before this.)
                SlashEffects.dropKnife(stranger);
            }
            case StrangerDuelPayload.TURNED -> {
                start(stranger, Kind.STAGGER, StrangerMotion.STAGGER);
                start(other, Kind.PARRY, OMORI_PARRY);
                SlashEffects.dropShears(other);
                if (mine) {
                    parryUntil = 0;
                    ownParryAt = ticks;
                }
            }
            case StrangerDuelPayload.FALL -> start(stranger, Kind.FALL, StrangerMotion.FALL);
            case StrangerDuelPayload.TIRED -> start(stranger, Kind.TIRED, null);
            case StrangerDuelPayload.DRAIN -> {
                start(stranger, Kind.DRAINED, null);
                com.omori.omorimod.client.stranger.LashRenderer.shelter(stranger);
            }
            case StrangerDuelPayload.HERBAL -> {
                boolean slow = p.next() == StrangerDuelPayload.FROM_ALL_FOURS;
                Move eats = start(stranger, Kind.REMEDY, slow ? StrangerMotion.REMEDY_DRAINED
                        : p.next() == StrangerDuelPayload.KNEELING ? StrangerMotion.REMEDY_KNEELING
                        : p.next() == StrangerDuelPayload.RISING ? StrangerMotion.REMEDY_RISING : StrangerMotion.REMEDY_STANDING);
                if (slow) {
                    eats.pace = com.omori.omorimod.stranger.StrangerDuel.SLOW_PACE;
                    com.omori.omorimod.client.stranger.LashRenderer.unshelter(stranger);
                }
                SkillAnimations.herbal(stranger, slow);
            }
            case StrangerDuelPayload.RISE -> {
                boolean worn = mc.level.getEntity(stranger) instanceof LivingEntity living && weary(living);
                start(stranger, Kind.RISE, p.next() == StrangerDuelPayload.FROM_ALL_FOURS ? StrangerMotion.RISE_DRAINED
                        : worn ? StrangerMotion.RISE_WORN : StrangerMotion.RISE);
                com.omori.omorimod.client.stranger.LashRenderer.unshelter(stranger);
            }

            case StrangerDuelPayload.CLASH -> {
                score = p.value();
                key = mark = presses = 0;
                OVER.clear();
                com.omori.omorimod.client.stranger.LashRenderer.clear(stranger);
                round = p.next();
                roundStart = ticks;
                duelOmori = other;
                say = -1;
                if (round == 2) {
                    start(stranger, Kind.BEARING, null);
                    start(other, Kind.BLOCKING, null);
                } else if (round == 3) {
                    start(stranger, Kind.PINNING, null);
                    start(other, Kind.PINNED, null);
                } else {
                    start(stranger, Kind.BRACED, null);
                    start(other, Kind.PUSHING, null);
                }
                // (The third: held as FACE turned them; OMORI's feet are not where it looks from STRANGER's knees.)
                if (round < 3) {
                    face(stranger, other, 100000);
                }
                if (mine) {
                    clashWith = stranger;
                    endWon = -1;
                    parryUntil = 0;
                    phase = Phase.CLASH;
                    phaseStart = ticks;
                    if (!(mc.screen instanceof ClashScreen)) {
                        mc.setScreen(new ClashScreen());
                    }
                }
            }
            case StrangerDuelPayload.FACE -> {
                face(-1, -1, 0);
                heldStranger = stranger;
                heldOmori = other;
                strangerYaw = p.value();
                omoriYaw = Float.intBitsToFloat(p.next());
                heldUntil = ticks + 800;
            }
            case StrangerDuelPayload.LEAP -> {
                leapStart = ticks;
                leapInto = p.next();
                leaper = stranger;
                leapTo = leapInto == 2 ? new Vec3(p.x(), p.y(), p.z()) : null;
                leapFrom = null;
                score = 0.5F;
                duelOmori = other;
                if (leapInto == 2) {
                    start(stranger, Kind.LEAP, StrangerMotion.LEAP);
                    start(other, Kind.CAUGHT, StrangerMotion.CAUGHT);
                    face(stranger, other, 100000);
                } else {
                    start(stranger, Kind.TACKLE, StrangerMotion.TACKLE);
                    start(other, Kind.TACKLED, StrangerMotion.TACKLED);
                }
                if (mine) {
                    round = leapInto;
                    phase = Phase.LEAP;
                    phaseStart = ticks;
                }
            }
            case StrangerDuelPayload.SAY -> {
                say = p.next();
                sayStart = ticks;
                sayRead = false;
                if (say == 2) {
                    roseAt = ticks;
                }
            }
            case StrangerDuelPayload.FINALE -> {
                start(stranger, Kind.RECOILS, StrangerMotion.RECOILS);
                start(other, Kind.FURY, StrangerMotion.FURY);
                finaleStart = ticks;
                finaleStranger = stranger;
                finaleTakes = p.next();
                duelOmori = other;
                say = -1;
                if (mine) {
                    phase = Phase.FINALE;
                    phaseStart = ticks;
                }
            }
            case StrangerDuelPayload.WRAP -> {
                // (No reaction of its own to it, the user's: STRANGER stands on as it was.)
                wrapStart = ticks;
                Move omori = MOVES.get(duelOmori);
                if (omori != null && omori.kind == Kind.AFTER) {
                    start(duelOmori, Kind.LOWERS, StrangerMotion.LOWERS);
                }
                heldUntil = ticks + com.omori.omorimod.stranger.StrangerDuel.WRAPS + 2;
                say = -1;
            }
            case StrangerDuelPayload.PIN_STAB -> {
                start(stranger, Kind.PLUNGE, StrangerMotion.PLUNGE);
                start(other, Kind.STABBED_DOWN, StrangerMotion.STABBED_DOWN);
                say = -1;
                heldUntil = ticks + com.omori.omorimod.stranger.StrangerDuel.PIN_RELEASE + 1;
                if (mine) {
                    phase = Phase.PLUNGE;
                    phaseStart = ticks;
                }
            }
            // (Its last clip left it on its feet.)
            case StrangerDuelPayload.STANDS -> MOVES.remove(stranger);
            case StrangerDuelPayload.STATE -> {
                flagsId = stranger;
                flags = p.next();
                if ((flags & StrangerDuelPayload.WRAPPED) == 0) {
                    wrapStart = -100000;
                }
            }
            case StrangerDuelPayload.CLASH_STATE -> {
                if (p.value() != score) {
                    score = p.value();
                }
                int said = (p.next() >>> 4) & 0xFFFF;
                key = p.next() & 3;
                if (said != presses) {
                    mark = ((p.next() >> 2) & 3) - 1;
                    markAt = ticks;
                    presses = said;
                }
                stand(p.x(), p.y(), p.z());
            }
            case StrangerDuelPayload.WIN, StrangerDuelPayload.LOSE -> {
                boolean won = p.kind() == StrangerDuelPayload.WIN;
                start(stranger, won ? Kind.SHOVED : Kind.STAB_KICK, won ? StrangerMotion.SHOVED : StrangerMotion.STAB_KICK);
                start(other, won ? Kind.SLASH : Kind.STABBED, won ? StrangerMotion.SHOVE_SLASH : StrangerMotion.STABBED);
                // (Until it is all over, or won until OMORI is its own again: others than its player are not told when.)
                face(stranger, other, won ? com.omori.omorimod.stranger.StrangerDuel.WIN_RELEASE : com.omori.omorimod.stranger.StrangerDuel.LOSE_OVER);
                PUSHED.put(stranger, null);
                PUSHED.put(other, null);
                endOmori = other;
                endStart = ticks;
                endWon = won ? 1 : 0;
                say = -1;
                if (mine) {
                    clashWith = stranger;
                    score = won ? 1 : 0;
                    phase = Phase.NONE;
                    if (mc.screen instanceof ClashScreen) {
                        mc.setScreen(null);
                    }
                }
            }
            case StrangerDuelPayload.PLACE -> stand(p.x(), p.y(), p.z());
            case StrangerDuelPayload.RELEASE -> {
                stand(p.x(), p.y(), p.z());
                release(mc);
                face(-1, -1, 0);
                heldUntil = 0;
            }
            case StrangerDuelPayload.STOP -> {
                stop(mc, stranger);
                // (Its attack broken off by its cocoon of vines: what was coming over that one, gone.)
                if (p.other() >= 0) {
                    SlashEffects.dropShears(p.other());
                }
            }

            default -> {
            }
        }
    }

    private static Move start(int entityId, Kind kind, @Nullable FollowUpMotion.Clip clip) {
        Move was = MOVES.get(entityId), next = new Move(kind, clip);
        if (was != null && was.lastW > 0.01F) {
            next.from = was.last.clone();
            next.fromW = was.lastW;
            next.aimed = aim(was, was.time(0));
        }
        MOVES.put(entityId, next);
        return next;
    }

    private static void face(int who, int at, int forTicks) {
        facing = who;
        facingWho = at;
        facingUntil = ticks + forTicks;
    }

    private static void release(Minecraft mc) {
        clashWith = -1;
        endWon = -1;
        phase = Phase.NONE;
        say = -1;
        // (A pose its own would hold on to: gone.)
        if (mc.player != null) {
            Move own = MOVES.get(mc.player.getId());
            if (own != null && (own.kind == Kind.AFTER || own.kind == Kind.PINNED || own.kind == Kind.BLOCKING || own.kind == Kind.PUSHING)) {
                MOVES.remove(mc.player.getId());
            }
        }
        if (mc.screen instanceof ClashScreen) {
            mc.setScreen(null);
        }
    }

    private static void stop(Minecraft mc, int stranger) {
        MOVES.remove(stranger);
        OVER.remove(stranger);
        for (Map.Entry<Integer, Move> one : Set.copyOf(MOVES.entrySet())) {
            if (OMORI_KINDS.contains(one.getValue().kind)) {
                MOVES.remove(one.getKey());
            }
        }
        PUSHED.clear();
        parryUntil = 0;
        swingUntil = slideUntil = 0;
        com.omori.omorimod.client.stranger.LashRenderer.clear(stranger);
        face(-1, -1, 0);
        heldUntil = 0;
        finaleStart = -1;
        release(mc);
    }

    /** What that STAB takes, for the black screen (client/ClashScreen). */
    static int finaleTakes() {
        return finaleTakes;
    }

    private static boolean omori(LocalPlayer me) {
        return ClassUtil.hasClass(me, OmoriClassRules.OMORI);
    }

    /** This client's player put there by the duel (the server moves the other; its own it moves itself). */
    private static void stand(double x, double y, double z) {
        standAt = new Vec3(x, y, z);
    }

    // ---------------------------------------------------------------- each tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        if (mc.level == null || mc.player == null) {
            return;
        }
        MOVES.values().removeIf(Move::over);
        OVER.values().removeIf(Move::over);
        if (parryUntil != 0 && ticks > parryUntil) {
            parryUntil = 0;
        }
        LocalPlayer me = mc.player;
        if (standAt != null) {
            me.setDeltaMovement(Vec3.ZERO);
            me.setPos(standAt.x, standAt.y, standAt.z);
            standAt = null;
        }
        if (clashWith >= 0 && (!me.isAlive() || mc.level.getEntity(clashWith) == null)) {
            release(mc);
        }
        if (clashWith >= 0 && endWon < 0 && !(mc.screen instanceof ClashScreen) && me.isAlive()) {
            // (Something else took the screen for a moment: its keys back with it.)
            if (mc.screen == null) {
                mc.setScreen(new ClashScreen());
            }
        }
        flying(mc.level);
        turn(mc);
        if (endWon >= 0) {
            ending(mc.level);
        }
        leaping(mc.level);
        stabbing();
        sliding(mc.level);
        dripping(mc.level);
    }

    /** Its parry window on what is coming: {@code windUp} ticks away, open for the last {@code window} of them. */
    private static void expect(int windUp, int window, boolean tendril) {
        parryFrom = ticks;
        parryUntil = ticks + windUp;
        parryOpens = parryUntil - window;
        parrySent = false;
        parryEarly = false;
        parryTendril = tendril;
    }

    /** Its heels dragging back over the boards as it parries: their dust behind them. */
    private static void sliding(ClientLevel level) {
        if (ticks > slideUntil || !(level.getEntity(slider) instanceof LivingEntity one)) {
            return;
        }
        trail(level, one, one.position().subtract(slidAt).multiply(1, 0, 1));
        slidAt = one.position();
    }

    /** As its parry takes the blow: the boards' dust bursting from under both its feet, away from {@code from}. */
    private static void skid(ClientLevel level, LivingEntity one, @Nullable Entity from) {
        Vec3 back = from == null ? Vec3.directionFromRotation(0, one.getYRot() + 180) : one.position().subtract(from.position()).multiply(1, 0, 1);
        back = back.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, one.getYRot() + 180) : back.normalize();
        Vec3 side = new Vec3(-back.z, 0, back.x);
        var random = level.random;
        for (int foot = -1; foot <= 1; foot += 2) {
            Vec3 at = one.position().add(side.scale(0.18 * foot)).add(back.scale(0.15));
            for (int i = 0; i < 14; i++) {
                double out = 0.03 + random.nextDouble() * 0.1, aside = foot * random.nextDouble() * 0.06 + (random.nextDouble() - 0.5) * 0.04;
                dust(level, at.x + (random.nextDouble() - 0.5) * 0.2, at.y + 0.04, at.z + (random.nextDouble() - 0.5) * 0.2,
                        back.x * out + side.x * aside, 0.04 + random.nextDouble() * 0.12, back.z * out + side.z * aside);
            }
        }
    }

    /**
     * Its leap onto OMORI's knife by this client's own clock, as its motion is: what is told of its place shows some four
     * ticks late, and the shears would come down on the knife with its body still in the air behind them.
     */
    private static void flying(ClientLevel level) {
        if (leapTo == null) {
            return;
        }
        // (Where it is to be as the next tick begins.)
        int t = ticks - leapStart + 1;
        Move move = MOVES.get(leaper);
        if (t > com.omori.omorimod.stranger.StrangerDuel.LEAP_TWO + 8 || move == null || move.kind != Kind.LEAP && move.kind != Kind.BEARING
                || !(level.getEntity(leaper) instanceof LivingEntity one)) {
            leapTo = null;
            return;
        }
        if (t <= com.omori.omorimod.stranger.StrangerDuel.LEAP_FROM) {
            return;
        }
        if (leapFrom == null) {
            leapFrom = one.position();
        }
        Vec3 at = com.omori.omorimod.stranger.StrangerDuel.over(leapFrom, leapTo, t);
        one.setPos(at.x, at.y, at.z);
    }

    /** The boards' dust as STRANGER lands from its leap, takes OMORI off its feet, drives the shears down. */
    private static void leaping(ClientLevel level) {
        int t = ticks - leapStart;
        if (leapInto == 2 && t == com.omori.omorimod.stranger.StrangerDuel.LEAP_LANDS
                || leapInto == 3 && (t == com.omori.omorimod.stranger.StrangerDuel.TACKLE_HITS
                        || t == com.omori.omorimod.stranger.StrangerDuel.TACKLE_HITS + 6)) {
            Entity omori = level.getEntity(duelOmori);
            if (omori != null) {
                for (int i = 0; i < 26; i++) {
                    double turn = level.random.nextDouble() * Math.PI * 2, far = 0.25 + level.random.nextDouble() * 0.45;
                    dust(level, omori.getX() + Math.cos(turn) * far, omori.getY() + 0.04, omori.getZ() + Math.sin(turn) * far,
                            Math.cos(turn) * 0.09, 0.06 + level.random.nextDouble() * 0.09, Math.sin(turn) * 0.09);
                }
            }
        }
    }

    /** After the third clash held: as OMORI's STAB lands, STRANGER flung to the boards and OMORI stood (unseen: the screen black). */
    private static void stabbing() {
        if (finaleStart < 0) {
            return;
        }
        if (ticks - finaleStart == com.omori.omorimod.stranger.StrangerDuel.STRIKE_AT) {
            start(finaleStranger, Kind.FALLEN, null);
            start(duelOmori, Kind.AFTER, null);
        }
        if (ticks - finaleStart > 600) {
            finaleStart = -1;
        }
    }

    /** Black blood from its broken head, drop by drop (the user's: "goteara un liquido negro"). */
    private static void dripping(ClientLevel level) {
        if ((flags & StrangerDuelPayload.BROKEN) == 0 || ticks - dripSeen > 3 || ticks % 4 != 0) {
            return;
        }
        var random = level.random;
        for (int i = 0; i < 1 + (random.nextInt(4) == 0 ? 2 : 0); i++) {
            level.addParticle(com.omori.omorimod.effect.ModParticles.BLACK_BLOOD.get(), dripAt.x + (random.nextDouble() - 0.5) * 0.05,
                    dripAt.y + (random.nextDouble() - 0.5) * 0.03, dripAt.z + (random.nextDouble() - 0.5) * 0.05,
                    (random.nextDouble() - 0.5) * 0.015, -0.01, (random.nextDouble() - 0.5) * 0.015);
            drips++;
        }
    }

    /** Both facing each other (their bodies turned at once, not as a player's turns after it). */
    private static void turn(Minecraft mc) {
        if (ticks <= heldUntil) {
            hold(mc.level.getEntity(heldStranger), strangerYaw);
            hold(mc.level.getEntity(heldOmori), omoriYaw);
            return;
        }
        if (facing < 0 || ticks > facingUntil) {
            return;
        }
        Entity who = mc.level.getEntity(facing), at = mc.level.getEntity(facingWho);
        if (!(who instanceof LivingEntity a) || !(at instanceof LivingEntity b)) {
            return;
        }
        look(a, b.position());
        if (locked() && b == mc.player) {
            look(b, a.position());
        }
    }

    private static void look(LivingEntity who, Vec3 at) {
        Vec3 to = at.subtract(who.position());
        if (to.horizontalDistanceSqr() < 1e-4) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        hold(who, yaw);
    }

    private static void hold(@Nullable Entity entity, float yaw) {
        if (!(entity instanceof LivingEntity who)) {
            return;
        }
        who.setYRot(yaw);
        who.setYHeadRot(yaw);
        who.yBodyRot = yaw;
        who.setXRot(0);
    }

    /** What ends the clash: the slash as it lands, the boards' dust under whoever is thrown. */
    private static void ending(ClientLevel level) {
        int t = ticks - endStart;
        if (t > 60) {
            endWon = -1;
            PUSHED.clear();
            return;
        }
        if (endWon == 1 && t == com.omori.omorimod.stranger.StrangerDuel.SLASH_AT) {
            slash(level);
        }
        // (OMORI its own again: no more dust behind it as it goes where it likes.)
        if (endWon == 1 && t == com.omori.omorimod.stranger.StrangerDuel.WIN_RELEASE) {
            PUSHED.remove(endOmori);
        }
        for (Map.Entry<Integer, Vec3> one : PUSHED.entrySet()) {
            if (level.getEntity(one.getKey()) instanceof LivingEntity living) {
                if (one.getValue() != null) {
                    trail(level, living, living.position().subtract(one.getValue()).multiply(1, 0, 1));
                }
                one.setValue(living.position());
            }
        }
    }

    private static void slash(ClientLevel level) {
        for (Map.Entry<Integer, Move> one : MOVES.entrySet()) {
            if (one.getValue().kind != Kind.SLASH) {
                continue;
            }
            Entity omori = level.getEntity(one.getKey());
            Entity stranger = facing < 0 ? null : level.getEntity(facing);
            if (omori instanceof AbstractClientPlayer mine && stranger instanceof LivingEntity whom) {
                Vec3 to = whom.position().subtract(omori.position()).multiply(1, 0, 1);
                to = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, omori.getYRot()) : to.normalize();
                KnifeKind kind = com.omori.omorimod.item.KnifeRules.kind(mine);
                SlashEffects.across(whom, mine.position().add(0, mine.getBbHeight() * 0.75, 0), to.add(0, -0.15, 0), kind.slashTint());
            }
        }
    }

    /** Dust from the boards at its feet, thrown back from where it goes (oak planks, without their colour, dark). */
    private static void trail(ClientLevel level, LivingEntity one, Vec3 moved) {
        double fast = moved.length();
        if (fast < 0.035) {
            return;
        }
        Vec3 way = moved.scale(1 / fast), side = new Vec3(-way.z, 0, way.x);
        int many = Mth.clamp((int) (fast * 18) + 1, 1, 6);
        for (int foot = -1; foot <= 1; foot += 2) {
            Vec3 at = one.position().add(side.scale(0.16 * foot)).add(way.scale(0.1));
            for (int i = 0; i < many; i++) {
                dust(level, at.x + (level.random.nextDouble() - 0.5) * 0.18, at.y + 0.04, at.z + (level.random.nextDouble() - 0.5) * 0.18,
                        -way.x * (0.04 + level.random.nextDouble() * 0.07) + side.x * foot * level.random.nextDouble() * 0.04,
                        0.04 + level.random.nextDouble() * 0.09,
                        -way.z * (0.04 + level.random.nextDouble() * 0.07) + side.z * foot * level.random.nextDouble() * 0.04);
            }
        }
    }

    private static void dust(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        Minecraft.getInstance().particleEngine.add(StageDustParticle.thrown(level, x, y, z, dx, dy, dz));
        dust++;
    }

    // ---------------------------------------------------------------- its keys

    /** Whether this client's player's keys do nothing now (FollowUpClient#locked). */
    static boolean locked() {
        return clashWith >= 0;
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() == GLFW.GLFW_PRESS && mc.screen == null && mc.options.keyUse.matchesMouse(event.getButton())) {
            parry();
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() == GLFW.GLFW_PRESS && mc.screen == null && mc.options.keyUse.matches(event.getKey(), event.getScanCode())) {
            parry();
        }
    }

    /** Its right click while STRANGER's attack is coming: the parry, if its window is open. */
    private static void parry() {
        if (parryUntil == 0 || ticks > parryUntil || parrySent) {
            return;
        }
        parrySent = true;
        if (ticks < parryOpens) {
            parryEarly = true;
            Minecraft.getInstance().player.playSound(net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, 0.6F, 1.4F);
            return;
        }
        parriesSent++;
        PacketDistributor.sendToServer(new StrangerDuelInputPayload(StrangerDuelInputPayload.PARRY));
    }

    /** As the attack comes, its right click is the parry's: nothing used with it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        // (And the moment after: the parry may be back before the click is acted on.)
        if (event.isUseItem() && (parryUntil != 0 || ticks - ownParryAt < 4)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /** The clash's keys (client/ClashScreen). */
    static void press(int which) {
        PacketDistributor.sendToServer(new StrangerDuelInputPayload(which));
    }

    static float score() {
        return score;
    }

    static int nextKey() {
        return key;
    }

    /** What the last press was (1 right, -1 wrong, 0 none yet) and how long ago (client ticks). */
    static int mark() {
        return mark;
    }

    static int presses() {
        return presses;
    }

    static float sinceMark(float partial) {
        return ticks - markAt + partial;
    }

    // ---------------------------------------------------------------- their poses

    /** Whether that one is posed by the duel now (DefeatClient's chain). */
    static boolean acting(LivingEntity entity) {
        return MOVES.containsKey(entity.getId()) || OVER.containsKey(entity.getId());
    }

    /** STRANGER in its second phase, worn out: its stance, under whatever it does. */
    static boolean weary(LivingEntity entity) {
        return com.omori.omorimod.headspace.StrangerPlayer.is(entity.getUUID()) && wrapped(entity, 0) > 0;
    }

    /** Its worn-out stance, on its own (DefeatClient's chain, nothing else posing it): its arm flung out as a skill is called. */
    static float[] wearyPose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float partial = ageInTicks - entity.tickCount;
        float[] v = new float[CHANNELS];
        float w = channels(entity, partial, v);
        // (Its steps as it walks: shorter, dragging.)
        model.rightLeg.xRot *= 0.75F;
        model.leftLeg.xRot *= 0.75F;
        float[] bends = FollowUpClient.posed(model, v, w, legs(entity, w, partial));
        model.leftArm.xRot -= 1.4F * Mth.sin(entity.getAttackAnim(partial) * Mth.PI);
        return bends;
    }

    /**
     * Its skills' poses (StrangerStabPose's, StrangerSweepPose's) when it is worn out: out of its stance and back into it
     * as they come and go ({@code k}: how much of them now).
     */
    static float[] outOfWeary(HumanoidModel<?> model, LivingEntity entity, float ageInTicks, float k, java.util.function.Supplier<float[]> skill) {
        if (!weary(entity)) {
            return skill.get();
        }
        float[] under = wearyPose(model, entity, ageInTicks);
        ModelPart[] parts = {model.head, model.hat, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        float[][] from = new float[parts.length][];
        for (int i = 0; i < parts.length; i++) {
            ModelPart part = parts[i];
            from[i] = new float[]{part.xRot, part.yRot, part.zRot, part.x, part.y, part.z};
        }
        float[] over = skill.get();
        for (int i = 0; i < parts.length; i++) {
            ModelPart part = parts[i];
            float[] a = from[i];
            part.xRot = Mth.lerp(k, a[0], part.xRot);
            part.yRot = Mth.lerp(k, a[1], part.yRot);
            part.zRot = Mth.lerp(k, a[2], part.zRot);
            part.x = Mth.lerp(k, a[3], part.x);
            part.y = Mth.lerp(k, a[4], part.y);
            part.z = Mth.lerp(k, a[5], part.z);
        }
        // (Its knees and elbows between the two; its arms still drawn bending.)
        float[] bends = under.clone();
        for (int i = 0; i < 4; i++) {
            bends[i] = Mth.lerp(k, under[i], over == null ? 0 : over[i]);
        }
        for (int i = 5; i < bends.length; i++) {
            bends[i] *= 1 - k;
        }
        return bends;
    }

    /** Its channels now into {@code v}: how much of them shows (0: none). */
    private static float channels(Entity entity, float partial, float[] v) {
        Move move = MOVES.get(entity.getId()), over = OVER.get(entity.getId());
        float w = 0;
        if (move != null) {
            w = move.sample(move.time(partial), v);
            System.arraycopy(v, 0, move.last, 0, CHANNELS);
            move.lastW = w;
        }
        if (over != null) {
            float[] u = new float[CHANNELS];
            float t = over.time(partial), more = over.sample(t, u);
            if (more > 0) {
                if (w <= 0) {
                    System.arraycopy(u, 0, v, 0, CHANNELS);
                } else {
                    for (int c = 0; c < CHANNELS; c++) {
                        v[c] = Mth.lerp(more, v[c], u[c]);
                    }
                }
                w = Math.max(w, more);
            }
        }
        // (Worn out: out of that stance and back into it, not to and from standing straight.)
        if (w < 1 && entity instanceof LivingEntity living && weary(living)) {
            float[] base = new float[CHANNELS];
            StrangerMotion.weary(ticks + partial, living.walkAnimation.position(partial), living.walkAnimation.speed(partial), base);
            for (int c = 0; c < CHANNELS; c++) {
                v[c] = Mth.lerp(Math.max(0, w), base[c], v[c]);
            }
            w = 1;
        }
        return w;
    }

    /** How much of its legs' motion shows: all, but for OMORI's parry while it walks. */
    private static float legs(LivingEntity entity, float w, float partial) {
        Move move = MOVES.get(entity.getId());
        if (weary(entity)) {
            // (Its own steps as it walks; its motion's legs as it does one.)
            float walking = Mth.clamp(entity.walkAnimation.speed(partial) * 3, 0, 1);
            return Mth.lerp(move == null ? 0 : Mth.clamp(move.lastW, 0, 1), 1 - walking, 1);
        }
        if (move != null && move.kind == Kind.PARRY) {
            return w * (1 - Mth.clamp(entity.walkAnimation.speed(partial) * 2, 0, 1));
        }
        return w;
    }

    // ---------------------------------------------------------------- its last stand

    /** Whom STRANGER looks up at (their entity). */
    private static int looksAt = -1;

    /**
     * STRANGER falls and is hauled to the middle of the stage by its SOMETHING, and is on its hands and knees there
     * (client/LastSceneMotion#hauled, by its last stand's own clock).
     */
    public static void lastHauled(int stranger) {
        start(stranger, Kind.HAULED, null);
    }

    /** STRANGER raises its head to look at that one. */
    public static void lastLooks(int stranger, int at) {
        looksAt = at;
        start(stranger, Kind.LOOKS, null);
    }

    /**
     * That one is held by its cutscene: on their knees, on all fours, flat, up again, as the scene's own clock has them
     * (client/LastSceneMotion#held). Asked every tick of it: begun once.
     */
    public static void lastHeld(int player) {
        Move move = MOVES.get(player);
        if (move == null || move.kind != Kind.HELD) {
            start(player, Kind.HELD, null);
        }
    }

    /** That one is OMORI's shell, come through its door (client/LastSceneMotion#shell). */
    public static void lastShell(int shell) {
        Move move = MOVES.get(shell);
        if (move == null || move.kind != Kind.SHELL) {
            start(shell, Kind.SHELL, null);
        }
    }

    /** Its last stand over: STRANGER's and theirs gone. */
    public static void lastOver(int stranger, int[] players) {
        looksAt = -1;
        MOVES.remove(stranger);
        MOVES.values().removeIf(move -> move.kind == Kind.HELD || move.kind == Kind.SHELL);
    }

    /** Flat on the floor: how far back off it their head is held (further than a neck's usual reach), turned and over to a side. */
    private static final float LYING_HEAD_BACK = 1.12F, LYING_HEAD_TURN = 0.12F, LYING_HEAD_TILT = 0.46F;

    /** One the scene holds, flat on the floor: their head up off it and over to a side, on STRANGER still. */
    private static void lying(HumanoidModel<?> model, LivingEntity entity, float partial) {
        Move move = MOVES.get(entity.getId());
        float k = move == null || move.kind != Kind.HELD ? 0 : LastStandClient.lain(partial);
        if (k <= 0) {
            return;
        }
        model.head.xRot = Mth.lerp(k, model.head.xRot, model.body.xRot - LYING_HEAD_BACK);
        model.head.yRot = Mth.lerp(k, model.head.yRot, LYING_HEAD_TURN);
        model.head.zRot = Mth.lerp(k, model.head.zRot, LYING_HEAD_TILT);
        model.hat.copyFrom(model.head);
    }

    /** Its eyes on whom it looks at, more than its neck's usual reach (on its hands and knees, one looks up so). */
    private static void eyesOn(HumanoidModel<?> model, LivingEntity entity, float partial) {
        Move move = MOVES.get(entity.getId());
        Entity at = move == null || move.kind != Kind.LOOKS || entity.level().getEntity(looksAt) == null ? null
                : entity.level().getEntity(looksAt);
        if (at == null) {
            return;
        }
        // (Down to them as they are: on their knees, on their hands, flat on the floor.)
        float eyes = LastStandClient.eyesOf(at, partial);
        Vec3 from = entity.getPosition(partial).add(0, 0.85, 0),
                to = at.getPosition(partial).add(0, eyes < 0 ? at.getEyeHeight() : eyes, 0).subtract(from);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float body = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        float pitch = (float) -Math.atan2(to.y, Math.hypot(to.x, to.z));
        float k = FollowUpMotion.ease(move.time(partial) / 9F);
        model.head.xRot = Mth.lerp(k, model.head.xRot, Mth.clamp(pitch, model.body.xRot - 1.25F, model.body.xRot + 0.4F));
        model.head.yRot = Mth.lerp(k, model.head.yRot, Mth.clamp((float) Math.toRadians(Mth.wrapDegrees(yaw - body)), -0.9F, 0.9F));
        model.head.zRot = 0.12F * k;
        model.hat.copyFrom(model.head);
    }

    /** Its pose (DefeatClient's chain): its knees' and elbows' bends (and the turn of its shears, if any: toForearm), or null. */
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float partial = ageInTicks - entity.tickCount;
        float[] v = new float[CHANNELS];
        float w = channels(entity, partial, v);
        if (w <= 0) {
            return null;
        }
        float[] bends = FollowUpClient.posed(model, v, w, legs(entity, w, partial));
        eyesOn(model, entity, partial);
        lying(model, entity, partial);
        float[] aim = shearsAim(entity, partial);
        if (aim == null || aim[0] <= 0.001F) {
            return bends;
        }
        float size = ownEyesNow() ? 1 + SHEARS_BIGGER * shearsRaised(entity, partial) : 1;
        // (Its shears turned in its fist to point where StrangerMotion says: their turn about their grip, for BentLimbs.)
        Quaternionf turn = shearsTurn(model, bends, v, w, aim);
        float[] with = Arrays.copyOf(bends, 13);
        with[8] = turn.x;
        with[9] = turn.y;
        with[10] = turn.z;
        with[11] = turn.w;
        with[12] = size;
        return with;
    }

    /** How much bigger than held its shears are seen from OMORI's eyes, raised over its head (about their grip). */
    private static final float SHEARS_BIGGER = 0.45F;

    /** How high its shears are over its head now in its third clash (0 to 1). */
    private static float shearsRaised(Entity entity, float partial) {
        Move move = MOVES.get(entity.getId());
        if (move == null) {
            return 0;
        }
        float t = move.time(partial);
        return switch (move.kind) {
            case PINNING -> StrangerMotion.lifted(t, strength());
            case TACKLE -> StrangerMotion.raised(t);
            case PLUNGE -> StrangerMotion.plunged(t);
            default -> 0;
        };
    }

    /** Where the shears of that one are aimed now (StrangerMotion's shears...), or null: as its hand holds them. */
    @Nullable
    private static float[] shearsAim(Entity entity, float partial) {
        Move move = MOVES.get(entity.getId());
        if (move == null) {
            return null;
        }
        float t = move.time(partial);
        float[] aim = aim(move, t);
        // (One that says nothing of them: from how they were aimed before it, turned back in its hand, not at once.)
        return aim == null && move.aimed != null && t < AIM_BLEND ? StrangerMotion.less(move.aimed, 1 - FollowUpMotion.ease(t / AIM_BLEND)) : aim;
    }

    /** Ticks its shears take to be as its hand holds them again, aimed no longer. */
    private static final float AIM_BLEND = 5;

    @Nullable
    private static float[] aim(Move move, float t) {
        return switch (move.kind) {
            case LEAP -> StrangerMotion.shearsLeap(t);
            case BEARING -> StrangerMotion.shearsBearing();
            case PINNING -> StrangerMotion.shearsPinning(t, strength());
            case TACKLE -> StrangerMotion.shearsTackle(t);
            case PLUNGE -> StrangerMotion.shearsPlunge(t);
            case RECOILS -> StrangerMotion.shearsRecoil(t);
            default -> null;
        };
    }

    /** A left hand's picture of the GARDEN SHEARS, in its forearm's space: its blades' way, and its flat face's. */
    private static final Vector3f BLADES = new Vector3f(0, -0.14F, -0.99F).normalize(), FLAT = new Vector3f(1, 0, 0);

    /** The turn about their grip that points them as {@code aim} says ({how much, blades' way, faces' way: forward, up, left}). */
    private static Quaternionf shearsTurn(HumanoidModel<?> model, float[] bends, float[] v, float w, float[] aim) {
        // Its left forearm's turn in its model: its upper arm's as posed, bent at its elbow.
        Quaternionf fore = new Quaternionf().rotationZYX(model.leftArm.zRot, model.leftArm.yRot, model.leftArm.xRot).rotateX(bends[3]);
        // From its own body's (left, up, forward) into its model's (left, down, back): its root's own turns taken off first.
        Quaternionf root = new Quaternionf().rotationX(-v[ROOT_PITCH] * w).rotateY(-v[ROOT_YAW] * w);
        Vector3f way = inForearm(fore, root, aim[3], aim[2], aim[1]);
        Vector3f flat = inForearm(fore, root, aim[6], aim[5], aim[4]);
        flat.sub(new Vector3f(way).mul(flat.dot(way))).normalize();
        Matrix3f from = new Matrix3f(BLADES, FLAT, new Vector3f(BLADES).cross(FLAT));
        Matrix3f to = new Matrix3f(way, flat, new Vector3f(way).cross(flat));
        return new Quaternionf().slerp(new Quaternionf().setFromNormalized(to.mul(from.transpose())), aim[0]);
    }

    private static Vector3f inForearm(Quaternionf fore, Quaternionf root, float left, float up, float forward) {
        Vector3f d = root.transform(new Vector3f(left, up, forward));
        return fore.conjugate(new Quaternionf()).transform(d.set(d.x, -d.y, -d.z)).normalize();
    }

    /**
     * For its SOMETHING round its hips (StrangerWounds): how far its torso leans forward now (radians) and how high its
     * hips are off the floor (its model's pixels): 0 and 12 as it stands.
     */
    static float[] stoop(LivingEntity who, float partial) {
        float[] v = new float[CHANNELS];
        float w = acting(who) ? channels(who, partial, v) : 0;
        if (w <= 0) {
            return new float[]{0, 12};
        }
        return new float[]{v[FollowUpMotion.TORSO_PITCH] * w,
                12 + (v[ROOT_Y] * w - FollowUpMotion.drop(v) * legs(who, w, partial)) * 16};
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {

        LivingEntity entity = event.getEntity();
        if (event.isCanceled() || !acting(entity)) {
            return;
        }
        float partial = event.getPartialTick();
        float[] v = new float[CHANNELS];
        float w = channels(entity, partial, v);
        if (w <= 0) {
            return;
        }
        float stands = legs(entity, w, partial);
        float yaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[ROOT_X] * stands, v[ROOT_Y] * w - FollowUpMotion.drop(v) * stands, v[ROOT_Z] * stands);
        pose.mulPose(Axis.YP.rotation(v[ROOT_YAW] * w));
        pose.mulPose(Axis.XP.rotation(v[ROOT_PITCH] * w));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        MOVED.add(entity.getId());
    }

    private static final Set<Integer> MOVED = new HashSet<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (MOVED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    // ---------------------------------------------------------------- before its own eyes

    /** Its parry before its own eyes (as its DEFENSIVE RECOVERY's: client/SadOwnEyes). */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        float t = ticks - ownParryAt + event.getPartialTick();
        if (me == null || t < 0 || t >= SadFollowUps.PARRY_TICKS) {
            return;
        }
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        if (!main && me.getMainArm() != HumanoidArm.LEFT) {
            return;
        }
        event.setCanceled(true);
        if (!main) {
            return;
        }
        float[] v = new float[AngryOwnEyes.CHANNELS];
        OWN_PARRY.sample(t, v);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(AngryOwnEyes.arm(v));
        BentLimbs.ownArm(pose, event.getMultiBufferSource(), event.getPackedLight(), me, v[AngryOwnEyes.ELBOW]);
        pose.popPose();
        ownKnife(me, KnifeDisplay.shown(me, InteractionHand.MAIN_HAND, me.getMainHandItem()), v, pose, event.getMultiBufferSource(),
                event.getPackedLight(), 1);
    }

    // ---------------------------------------------------------------- the camera

    /** Through the clash and what ends it: beside the two of them, OMORI on the left of what is seen, STRANGER on the right. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        Entity stranger = me == null || clashWith < 0 ? null : mc.level.getEntity(clashWith);
        if (stranger == null || me.isSpectator()) {
            ownView(mc, false);
            if (chasing) {
                chasing = false;
                ChaseCamera.end();
            }
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // (From its own eyes, seen as in first person whatever its camera mode (F5): its own arms are drawn with its hands.)
        ownView(mc, ownEyesNow());
        if (ownEyesNow()) {
            ownEyes(me, (LivingEntity) stranger, partial);
            chasing = true;
            return;
        }
        if (phase == Phase.FINALE) {
            faceCamera(stranger, partial);
            chasing = true;
            return;
        }
        Vec3 mine = me.getPosition(partial), theirs = stranger.getPosition(partial);
        Vec3 axis = mine.subtract(theirs).multiply(1, 0, 1);
        axis = axis.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, me.getYRot() + 180) : axis.normalize();
        Vec3 side = new Vec3(axis.z, 0, -axis.x), middle = mine.lerp(theirs, 0.5);
        if (round == 2 && endWon < 0 && (phase == Phase.LEAP || phase == Phase.CLASH)) {
            // (Its second: beside the two, close and low, both in profile: STRANGER looming over OMORI down on a knee.)
            ChaseCamera.put(middle.add(0, 1.0, 0), middle.add(side.scale(2.3)).add(0, 0.5, 0), middle.add(0, 0.9, 0));
            chasing = true;
            return;
        }
        double apart = mine.subtract(theirs).horizontalDistance(),
                far = 2.6 + Math.max(0, apart - com.omori.omorimod.stranger.StrangerDuel.APART) * 0.55;
        Vec3 looks = middle.add(0, 0.72, 0), eye = middle.add(side.scale(far)).add(0, 1.3, 0);
        if (endWon >= 0) {
            // (After whoever is thrown.)
            float t = ticks - endStart + partial, after = FollowUpMotion.ease((t - 14) / 12F);
            Vec3 thrown = endWon == 1 ? theirs : mine;
            looks = looks.lerp(thrown.add(0, 0.8, 0), 0.35 * after);
        }
        ChaseCamera.put(middle.add(0, 1.0, 0), eye, looks);
        chasing = true;
    }

    static boolean chasing() {
        return chasing && ChaseCamera.on();
    }

    /** Whether this client sees it from OMORI's own eyes now (EnergyBar: its bar out of the way of the raised shears). */
    static boolean fromOwnEyes() {
        return chasing() && ownEyesNow();
    }

    /** Whether it is seen from OMORI's own eyes now: tackled, its third clash, the shears coming down, its fury. */
    private static boolean ownEyesNow() {
        return phase == Phase.LEAP && leapInto == 3 || phase == Phase.CLASH && round == 3 || phase == Phase.PLUNGE
                || phase == Phase.FINALE && ticks - finaleStart < com.omori.omorimod.stranger.StrangerDuel.BLACK_AT;
    }

    /**
     * From OMORI's head as its motion has it (its own model not drawn: its arms drawn before it instead), looking at
     * STRANGER's face, a little down toward where the blades meet, up with its shears as they are raised to the sky;
     * shaking as STRANGER's strength grows.
     */
    private static void ownEyes(LocalPlayer me, LivingEntity stranger, float partial) {
        Vec3 eye = head(me, partial, true);
        Vec3 face = ticks - eyeSeen <= 3 ? eyeAt : stranger.getPosition(partial).add(0, 1.2, 0);
        float up = 0;
        Move move = MOVES.get(stranger.getId());
        if (move != null && move.kind == Kind.PINNING) {
            up = StrangerMotion.lifted(move.time(partial), strength());
        } else if (move != null && move.kind == Kind.TACKLE) {
            up = StrangerMotion.raised(move.time(partial));
        }
        Vec3 look = face.add(0, -(0.24 - 0.29 * up), 0);
        // (A little back from its eyes: its arms and its knife before it, not on it.)
        eye = eye.subtract(look.subtract(eye).normalize().scale(0.2));
        float time = ticks + partial;
        double power = phase == Phase.CLASH && round == 3 ? 0.006 + 0.02 * strength() : phase == Phase.LEAP ? 0.004 : 0.012;
        Vec3 shake = new Vec3(Math.sin(time * 2.9) * power, Math.sin(time * 3.7 + 1) * power * 0.7, Math.sin(time * 2.3 + 2) * power);
        ChaseCamera.put(eye, eye.add(shake), look.add(shake.scale(0.6)));
    }

    /** What its camera mode was before it was made to see from its own eyes (null: it was not). */
    @Nullable
    private static CameraType before;

    /** Seen as in first person through its own eyes (its hands drawn: what draws its arms); its camera mode back after. */
    private static void ownView(Minecraft mc, boolean on) {
        if (on && before == null && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (!on && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    private static final AngryOwnEyes.Take TACKLED_KNIFE = StrangerOwnEyes.tackledKnife(), TACKLED_HAND = StrangerOwnEyes.tackledHand(),
            PLUNGE_KNIFE = StrangerOwnEyes.plungeKnife(), PLUNGE_HAND = StrangerOwnEyes.plungeHand(),
            FURY_KNIFE = StrangerOwnEyes.furyKnife(), FURY_HAND = StrangerOwnEyes.furyHand();

    /** For tests: frames its own arms were drawn before its eyes. */
    private static int ownArms;
    /** How big OMORI's knife is seen from its own eyes in the third clash. */
    private static final float OWN_KNIFE = 0.62F;

    /** Through its own eyes: its two arms (client/StrangerOwnEyes) in place of the game's hands, its knife in its right. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderOwnArms(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || !chasing() || !ownEyesNow()) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        float[] knife = new float[AngryOwnEyes.CHANNELS], hand = new float[AngryOwnEyes.CHANNELS];
        ownTakes(me, event.getPartialTick(), knife, hand);
        PoseStack pose = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        pose.pushPose();
        pose.mulPose(AngryOwnEyes.arm(knife));
        BentLimbs.ownArm(pose, buffers, light, me, knife[AngryOwnEyes.ELBOW]);
        pose.popPose();
        ItemStack held = KnifeDisplay.shown(me, InteractionHand.MAIN_HAND, me.getMainHandItem());
        if (held.isEmpty()) {
            held = com.omori.omorimod.item.KnifeRules.knifeOf(me);
        }
        // (Smaller than it is held: at its size it covered STRANGER over OMORI.)
        ownKnife(me, held, knife, pose, buffers, light, OWN_KNIFE);
        // (Its other arm, a left one: what a right one is said, drawn the other way round.)
        pose.pushPose();
        pose.mulPose(new Matrix4f().scaling(-1, 1, 1).mul(AngryOwnEyes.arm(hand)).scale(-1, 1, 1));
        BentLimbs.ownLeftArm(pose, buffers, light, me, hand[AngryOwnEyes.ELBOW]);
        pose.popPose();
        ownArms++;
    }

    /** Its two arms now, by what is going on (the knife's into {@code knife}, the other into {@code hand}). */
    private static void ownTakes(LocalPlayer me, float partial, float[] knife, float[] hand) {
        if (phase == Phase.LEAP) {
            float t = ticks - leapStart + partial;
            TACKLED_KNIFE.sample(t, knife);
            TACKLED_HAND.sample(t, hand);
        } else if (phase == Phase.CLASH) {
            Move own = MOVES.get(me.getId());
            float t = own == null ? 0 : own.time(partial);
            StrangerOwnEyes.pinned(t, -(score - 0.5F) * 2, StrangerMotion.struck(t, strength()), knife, hand);
        } else if (phase == Phase.PLUNGE) {
            float t = ticks - phaseStart + partial;
            PLUNGE_KNIFE.sample(t, knife);
            PLUNGE_HAND.sample(t, hand);
        } else {
            float t = ticks - finaleStart + partial;
            FURY_KNIFE.sample(t, knife);
            FURY_HAND.sample(t, hand);
        }
    }

    /** A knife before its eyes where {@code v} says (as client/AngryClient holds it). */
    private static void ownKnife(LocalPlayer me, ItemStack held, float[] v, PoseStack pose, MultiBufferSource buffers, int light,
                                 float size) {
        if (held.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.mulPose(AngryOwnEyes.knife(v));
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(1 / 16F, 0.125F, -0.625F);
        pose.scale(size, size, size);
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(me, held,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffers, light);
        pose.popPose();
    }

    /**
     * After the STAB: STRANGER's face, from its broken side (its right) and before it, closing in; wrapped, further back
     * to see its chest (its own OMORI not drawn: it would stand in the way).
     */
    private static void faceCamera(Entity stranger, float partial) {
        int t = ticks - finaleStart;
        Vec3 before = Vec3.directionFromRotation(0, strangerYaw), right = new Vec3(-before.z, 0, before.x);
        Vec3 at = stranger.getPosition(partial);
        Vec3 face = ticks - eyeSeen <= 3 ? eyeAt : at.add(0, 1.0, 0);
        if (wrapStart > finaleStart) {
            ChaseCamera.put(at.add(0, 0.8, 0), at.add(before.scale(1.9)).add(right.scale(1.5)).add(0, 1.3, 0), at.add(0, 0.75, 0));
            return;
        }
        float closer = FollowUpMotion.ease((t - com.omori.omorimod.stranger.StrangerDuel.CLEAR_AT + partial) / 120F);
        Vec3 eye = face.add(before.scale(0.85 - 0.15 * closer)).add(right.scale(0.75 - 0.1 * closer)).add(0, 0.15, 0);
        Vec3 look = face.add(right.scale(-0.04)).add(0, -0.06, 0);
        // (As it says it is tired, drawn back off its face: it is seen getting up onto its feet.)
        if (roseAt > finaleStart) {
            float back = FollowUpMotion.ease((ticks - roseAt + partial) / 12F);
            eye = eye.lerp(at.add(before.scale(2.2)).add(right.scale(0.9)).add(0, 1.15, 0), back);
            look = look.lerp(at.add(0, 0.55, 0), back);
        }
        ChaseCamera.put(face, eye, look);
    }

    /**
     * Where that one's eyes are in the world as its motion has them now (the same turns and shifts as its model's render:
     * onRenderLivingPre); its own eyes if it is in none.
     */
    private static Vec3 head(LivingEntity who, float partial, boolean front) {
        float[] v = new float[CHANNELS];
        float w = channels(who, partial, v);
        if (w <= 0) {
            return who.getEyePosition(partial);
        }
        float stands = legs(who, w, partial);
        double tp = v[FollowUpMotion.TORSO_PITCH] * w, hp = v[FollowUpMotion.HEAD_PITCH] * w;
        // (In its own frame: up and forward from its feet: hips, up its chest to its neck, to its eyes at its face's front.)
        double up = 0.75 + 0.75 * Math.cos(tp), fore = 0.75 * Math.sin(tp);
        double ahead = front ? 0.2 : 0;
        up += 0.22 * Math.cos(hp) - ahead * Math.sin(hp);
        fore += 0.22 * Math.sin(hp) + ahead * Math.cos(hp);
        double rp = v[ROOT_PITCH] * w, ry = v[ROOT_YAW] * w;
        double y = up * Math.cos(rp) - fore * Math.sin(rp), z = up * Math.sin(rp) + fore * Math.cos(rp);
        double x = z * Math.sin(ry), z2 = z * Math.cos(ry);
        x += v[ROOT_X] * stands;
        y += v[ROOT_Y] * w - FollowUpMotion.drop(v) * stands;
        z2 += v[ROOT_Z] * stands;
        double yaw = Math.toRadians(ticks <= heldUntil && who.getId() == heldOmori ? omoriYaw : Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot));
        return who.getPosition(partial).add(x * Math.cos(yaw) - z2 * Math.sin(yaw), y, x * Math.sin(yaw) + z2 * Math.cos(yaw));
    }

    /** How far STRANGER's strength has grown in the third clash (0 to 1). */
    static float strength() {
        return round != 3 ? 0 : Mth.clamp((ticks - roundStart) / (float) com.omori.omorimod.stranger.StrangerDuel.PIN_HOLDS, 0, 1);
    }

    /**
     * Its own model (and its aura, its thing in hand) not drawn while it is seen from its own eyes, its arms drawn before
     * them instead; nor before STRANGER's face after its STAB.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void hideOwn(RenderLivingEvent.Pre<?, ?> event) {
        if (event.getEntity() == Minecraft.getInstance().player && chasing() && (ownEyesNow() || phase == Phase.FINALE)) {
            event.setCanceled(true);
        }
    }

    /** No names over the two seen from beside them, no crosshair. */
    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (chasing() && (event.getEntity() == Minecraft.getInstance().player || event.getEntity().getId() == clashWith)) {
            event.setCanRender(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (chasing() && event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the parry's mark

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER, StrangerDuelClient::renderPrompt);
    }

    /**
     * Its right click beside the crosshair while STRANGER's attack comes: the mod's mouse with its right button lit (as
     * its other right clicks), twice as big; the time left shrinking under it, gold where a press turns the attack aside,
     * grey before that, the gold marked where it begins. Its button grey while it is too soon, blinking when the press
     * turns it aside; green pressed; crossed out pressed too soon.
     */
    private static void renderPrompt(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (parryUntil == 0 || mc.options.hideGui || mc.screen != null) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        int all = Math.max(1, parryUntil - parryFrom);
        float left = Mth.clamp((parryUntil - ticks - partial) / all, 0, 1);
        float zone = Mth.clamp((parryUntil - parryOpens) / (float) all, 0, 1);
        float in = Mth.clamp((ticks - parryFrom + partial) / 2F, 0, 1);
        int x = graphics.guiWidth() / 2 + 16, y = graphics.guiHeight() / 2 - 16;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        float grow = 2 * (1 + 0.35F * (1 - in));
        pose.translate(x + 11, y + 15, 0);
        pose.scale(grow, grow, 1);
        pose.translate(-5.5F, -7.5F, 0);
        RenderSystem.enableBlend();
        graphics.blit(MOUSE, 0, 0, MOUSE_W + 1, 0, MOUSE_W, MOUSE_H, MOUSE_W * 2 + 1, MOUSE_H);
        RenderSystem.disableBlend();
        if (parryEarly) {
            graphics.fill(6, 1, 10, 5, 0xFF3A3A3A);
            for (int i = 0; i < 4; i++) {
                graphics.fill(6 + i, 1 + i, 7 + i, 2 + i, 0xFFFF4040);
                graphics.fill(9 - i, 1 + i, 10 - i, 2 + i, 0xFFFF4040);
            }
        } else if (parrySent) {
            graphics.fill(6, 1, 10, 5, 0xFF9BE86A);
        } else if (ticks < parryOpens) {
            graphics.fill(6, 1, 10, 5, 0xFF6E6E6E);
        } else if (((ticks / 2) & 1) != 0) {
            graphics.fill(6, 1, 10, 5, 0xFFFFE070);
        }
        pose.popPose();
        // Time left: gold within the window, grey before it, where it opens marked.
        int white = 0xFFFFFFFF, gold = 0xFFFFD040, w = Math.round(22 * left), z = Math.round(22 * zone);
        graphics.fill(x - 1, y + 33, x + 23, y + 37, 0xFF000000);
        graphics.fill(x, y + 34, x + Math.min(w, z), y + 36, gold);
        if (w > z) {
            graphics.fill(x + z, y + 34, x + w, y + 36, 0xFF8A8A8A);
        }
        if (z < 22) {
            graphics.fill(x + z, y + 32, x + z + 1, y + 38, gold);
        }
        Component parry = OmoriMenuScreen.text(Component.translatable(parryEarly ? "gui.omori.duel.parry_early" : "gui.omori.duel.parry"));
        graphics.drawString(mc.font, parry, x + 11 - mc.font.width(parry) / 2, y + 40, parryEarly ? 0xFFFF4040 : white, true);
    }

    // ---------------------------------------------------------------- over

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MOVES.clear();
        OVER.clear();
        PUSHED.clear();
        standAt = null;
        parryUntil = 0;
        clashWith = -1;
        endWon = -1;
        face(-1, -1, 0);
        ownParryAt = -1000;
        phase = Phase.NONE;
        say = -1;
        finaleStart = -1;
        heldUntil = 0;
        flagsId = -1;
        flags = 0;
        wrapStart = -100000;
        leapStart = eyeSeen = dripSeen = headSeen = -1000;
        backAt = null;
        ownView(Minecraft.getInstance(), false);
        if (chasing) {
            chasing = false;
            ChaseCamera.end();
        }
    }

    // ---------------------------------------------------------------- for its screen (client/ClashScreen)

    static Phase phase() {
        return phase;
    }

    static int round() {
        return round;
    }

    /** Client ticks into what this player is in now (the clash, the finale...). */
    static float since(float partial) {
        return ticks - phaseStart + partial;
    }

    /** What it says now (-1: nothing) and for how long it has been saying it (ticks). */
    static int said() {
        return say;
    }

    static float saidFor(float partial) {
        return ticks - sayStart + partial;
    }

    /** Its player read what it says after the STAB: on to the next. */
    static void readSaid() {
        // (A tick or two after what the server waits, its ticks and these not quite the same.)
        int least = say == 2 ? com.omori.omorimod.stranger.StrangerDuel.SECOND_LINE_LEAST + 2 : 10;
        if (say > 0 && !sayRead && ticks - sayStart >= least) {
            sayRead = true;
            PacketDistributor.sendToServer(new StrangerDuelInputPayload(StrangerDuelInputPayload.CONFIRM));
        }
    }

    /** As the screen goes black: where STRANGER's right eye was on it (of its width and height), for the STAB to go in. */
    static float stabX() {
        return eyeX;
    }

    static float stabY() {
        return eyeY;
    }

    /** While it is not yet black: where its eye is on the screen, kept. */
    @SubscribeEvent
    public static void onLevelStage(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES || phase != Phase.FINALE
                || ticks - finaleStart >= com.omori.omorimod.stranger.StrangerDuel.BLACK_AT || ticks - eyeSeen > 3) {
            return;
        }
        Vec3 from = event.getCamera().getPosition();
        org.joml.Vector4f at = new org.joml.Vector4f((float) (eyeAt.x - from.x), (float) (eyeAt.y - from.y), (float) (eyeAt.z - from.z), 1);
        event.getModelViewMatrix().transform(at);
        event.getProjectionMatrix().transform(at);
        if (at.w > 0.05F) {
            eyeX = Mth.clamp((at.x / at.w + 1) / 2, 0.12F, 0.88F);
            eyeY = Mth.clamp((1 - at.y / at.w) / 2, 0.15F, 0.8F);
        }
    }

    // ---------------------------------------------------------------- for its layers (client/stranger)

    /** Whether that one's head is broken open. */
    public static boolean broken(Entity entity) {
        return entity.getId() == flagsId && (flags & StrangerDuelPayload.BROKEN) != 0;
    }

    /** How far BASIL's SOMETHING has come out round that one (0: not at all; 1: whole). */
    public static float wrapped(Entity entity, float partial) {
        if (entity.getId() != flagsId || (flags & StrangerDuelPayload.WRAPPED) == 0) {
            return 0;
        }
        return Mth.clamp((ticks - wrapStart + partial) / com.omori.omorimod.stranger.StrangerDuel.WRAPS, 0, 1);
    }

    /** Where its right eye is in the world, this frame. */
    public static void eyeAt(Vec3 at) {
        eyeAt = at;
        eyeSeen = ticks;
    }

    /** Where the middle of its head is in the world, this frame. */
    public static void headAt(Vec3 at) {
        headAt = at;
        headSeen = ticks;
    }

    /** Where the middle of its head was last drawn in the world; null if it has not been of late. */
    @Nullable
    public static Vec3 headSeen() {
        return ticks - headSeen <= 3 ? headAt : null;
    }

    /** Where the back of its SOMETHING is in the world, this frame. */
    public static void backAt(Vec3 at) {
        backAt = at;
    }

    /**
     * Where the back of its SOMETHING was last drawn in the world (it is not drawn while STRANGER is out of sight: where
     * it was then holds, as it does not go from there); null: not since the fight was begun again.
     */
    @Nullable
    public static Vec3 backSeen() {
        return backAt;
    }

    /** Where its broken head bleeds from in the world, this frame. */
    public static void dripAt(Vec3 at) {
        dripAt = at;
        dripSeen = ticks;
    }

    /** Client ticks, going on (the layers' writhing). */
    public static float time(float partial) {
        return ticks + partial;
    }

    /** BASIL's SOMETHING coming out of STRANGER once more, to watch it from outside. */
    public static void rewrapForTests() {
        wrapStart = ticks;
    }

    public static int dripsForTests() {

        return drips;
    }

    public static String phaseForTests() {
        return phase.name().toLowerCase(java.util.Locale.ROOT) + " " + round;
    }

    public static float[] stabAtForTests() {
        return new float[]{eyeX, eyeY};
    }

    /** For tests: client ticks into the STAB after the third clash (-1: none); what it says (-1: nothing). */
    public static int finaleForTests() {
        return finaleStart < 0 ? -1 : ticks - finaleStart;
    }

    public static int saidForTests() {
        return say;
    }

    // ---------------------------------------------------------------- its shears

    /** How many times its shears have been drawn turned for its stab (tests). */
    private static int turned;

    /**
     * ItemInHandLayerMixin, before a hand's item is drawn (the pose at the hand): while STRANGER drives its stab, its shears
     * swung about the grip to lie along its arm, so they point into whom it stabs (held as usual, they pointed up); through
     * its attack's swing, most of the way, so they cut across rather than pass upright.
     */
    public static void alongTheArm(net.minecraft.world.entity.LivingEntity entity, com.mojang.blaze3d.vertex.PoseStack pose) {
        Move move = MOVES.get(entity.getId());
        if (move == null) {
            return;
        }
        if (move.kind == Kind.ATTACK) {
            float at = move.time(0);
            float share = FollowUpMotion.ease(at / 5) * (1 - FollowUpMotion.ease((at - 17) / 5));
            if (share > 0) {
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-60 * share));
            }
            return;
        }
        int age = ticks - move.start;
        // (Held overhand, the blades down out of its fists: over OMORI in its third clash; as far as they are not aimed where
        // its motion says: shearsAim, turned at its forearm.)
        float over = switch (move.kind) {
            case TACKLE -> FollowUpMotion.ease((age - com.omori.omorimod.stranger.StrangerDuel.TACKLE_HITS - 2) / 6F);
            case PINNING, RECOILS -> 1;
            case PLUNGE -> 1 - FollowUpMotion.ease((age - com.omori.omorimod.stranger.StrangerDuel.OFF_AT) / 6F);
            default -> 0;
        };
        if (over > 0) {
            float[] aim = shearsAim(entity, 0);
            float left = aim == null ? 1 : 1 - aim[0];
            if (over * left > 0) {
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-160 * over * left));
            }
            return;
        }
        if (move.kind != Kind.STAB_KICK) {
            return;
        }
        if (age >= com.omori.omorimod.stranger.StrangerDuel.STAB_AT - 5 && age < com.omori.omorimod.stranger.StrangerDuel.KICK_AT) {
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-85));
            turned++;
        }
    }

    public static int turnedForTests() {
        return turned;
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: what motion of the duel that one is in ("", none). */
    public static String moveForTests(int entityId) {
        Move move = MOVES.get(entityId);
        return move == null ? "" : move.kind.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** For tests: whether the clash's screen is up. */
    public static boolean clashScreenForTests() {
        return Minecraft.getInstance().screen instanceof ClashScreen;
    }

    /** For tests: a key pressed and let go in the clash's screen. */
    public static boolean pressForTests(int code) {
        if (!(Minecraft.getInstance().screen instanceof ClashScreen screen)) {
            return false;
        }
        screen.keyPressed(code, 0, 0);
        screen.keyReleased(code, 0, 0);
        return true;
    }

    /** For tests: what parry of STRANGER's shows over its motion ("", none). */
    public static String overForTests(int entityId) {
        Move move = OVER.get(entityId);
        return move == null ? "" : move.kind.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** For tests: whether that one stands worn out, and what its motion shows now (FollowUpMotion's channels). */
    public static boolean wearyForTests(int entityId) {
        return Minecraft.getInstance().level.getEntity(entityId) instanceof LivingEntity living && weary(living);
    }

    /** For tests: its channels now (FollowUpMotion's), all 0 if it is not there. */
    public static float[] channelsForTests(int entityId) {
        float[] v = new float[CHANNELS];
        if (Minecraft.getInstance().level.getEntity(entityId) instanceof LivingEntity living) {
            channels(living, 0, v);
        }
        return v;
    }

    /** For tests: what its right click parries now, its ticks to the blow and the window's (0, 0: nothing). */
    public static int[] comingForTests() {
        return parryUntil == 0 ? new int[2] : new int[]{parryUntil - parryFrom, parryUntil - parryOpens};
    }

    /** For tests: its right click, as pressed. */
    public static void rightClickForTests() {
        parry();
    }

    /** For tests: whether its right click would parry now; parries sent; the boards' dust so far; its keys held. */
    public static boolean promptForTests() {
        return parryUntil != 0;
    }

    public static int parriesSentForTests() {
        return parriesSent;
    }

    /** For tests: client ticks before the right click's window opens (not over 0: open). */
    public static int opensInForTests() {
        return parryOpens - ticks;
    }

    /** For tests: whether the last right click was too early. */
    public static boolean earlyForTests() {
        return parryEarly;
    }

    public static int dustForTests() {
        return dust;
    }

    public static boolean lockedForTests() {
        return locked();
    }

    /** For tests: the camera beside them. */
    public static boolean chasingForTests() {
        return chasing();
    }

    public static float scoreForTests() {
        return score;
    }

    /** For tests: frames its own arms were drawn before its eyes so far. */
    public static int ownArmsForTests() {
        return ownArms;
    }

    public static int nextKeyForTests() {
        return key;
    }

    /** For tests: how far that one's other hand is from its knife's blade (pixels; its motion's pose now). */
    public static float palmForTests(int entityId) {
        return StrangerMotion.palmOff(channelsForTests(entityId));
    }

    /** For tests: ticks since it last leapt at OMORI. */
    public static int leapForTests() {
        return ticks - leapStart;
    }

    /** For tests: how high that one's shears are over its head now (0 to 1). */
    public static float raisedForTests(int entityId) {
        Entity entity = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(entityId);
        return entity == null ? 0 : shearsRaised(entity, 0);
    }
}
