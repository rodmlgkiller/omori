package com.omori.omorimod.client;

import com.mojang.math.Axis;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.network.StrangerDuelInputPayload;
import com.omori.omorimod.network.StrangerDuelPayload;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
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

    private enum Kind { ATTACK, STAGGER, PARRY, FALL, TIRED, REMEDY, RISE, BRACED, SHOVED, STAB_KICK, PUSHING, SLASH, STABBED }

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
        final float[] last = new float[CHANNELS];
        float lastW;

        Move(Kind kind, @Nullable FollowUpMotion.Clip clip) {
            this.kind = kind;
            this.start = ticks;
            this.clip = clip;
        }

        /** How fast it plays (its attack's, as the server has it come). */
        float pace = 1;

        float time(float partial) {
            return (ticks - start + partial) * pace;
        }

        /** Its channels at {@code t} into {@code v}; how much of them shows. */
        float sample(float t, float[] v) {
            float w;
            if (clip == null) {
                if (kind == Kind.TIRED) {
                    StrangerMotion.tired(t, v);
                } else if (kind == Kind.BRACED) {
                    StrangerMotion.braced(t, (score - 0.5F) * 2, v);
                } else {
                    StrangerMotion.pushing(t, (0.5F - score) * 2, v);
                }
                w = 1;
            } else {
                clip.sample(Math.min(t, clip.length), v);
                w = clip.out > 0 ? clip.weight(t) : t < 0 ? 0 : clip.in > 0 ? FollowUpMotion.ease(t / clip.in) : 1;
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
            // (One that holds its last pose waits for the next; not for ever.)
            return clip != null && (clip.out > 0 ? (ticks - start) * pace > clip.length + 1 : (ticks - start) * pace > clip.length + 400)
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
    private static int endStart, endWon = -1;
    /**
     * Its right click parries until then (client ticks; 0: nothing coming), from {@link #parryOpens}; when the attack
     * began. Pressed before it opens: too early, that attack not to be turned aside any more.
     */
    private static int parryUntil, parryFrom, parryOpens;
    private static boolean parryEarly;
    private static int ownParryAt = -1000;
    private static boolean chasing, parrySent;
    private static int dust, parriesSent;
    /** Those the duel stands facing each other (client ticks): STRANGER to whom it strikes or clashes with. */
    private static int facing = -1, facingWho = -1, facingUntil;

    static {
        StrangerDuelPayload.clientHandler = StrangerDuelClient::receive;
    }

    private static final FollowUpMotion.Clip OMORI_PARRY = SadMotion.parry(SadFollowUps.PARRY_CUT, SadFollowUps.PARRY_TICKS);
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
                int windUp = p.next();
                float pace = com.omori.omorimod.stranger.StrangerDuel.STRIKE / (float) windUp;
                start(stranger, Kind.ATTACK, StrangerMotion.ATTACK).pace = pace;
                // (BASIL's attack over whom it strikes, its burst when the hit lands.)
                SlashEffects.shears(other, pace);
                face(stranger, other, windUp + 8);
                if (mine && omori(me)) {
                    parryFrom = ticks;
                    parryUntil = ticks + windUp;
                    parryOpens = parryUntil - Math.round(p.value());
                    parrySent = false;
                    parryEarly = false;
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
            case StrangerDuelPayload.HERBAL -> {
                start(stranger, Kind.REMEDY, p.next() == StrangerDuelPayload.KNEELING ? StrangerMotion.REMEDY_KNEELING
                        : p.next() == StrangerDuelPayload.RISING ? StrangerMotion.REMEDY_RISING : StrangerMotion.REMEDY_STANDING);
                SkillAnimations.herbal(stranger);
            }
            case StrangerDuelPayload.RISE -> start(stranger, Kind.RISE, StrangerMotion.RISE);
            case StrangerDuelPayload.CLASH -> {
                score = p.value();
                key = mark = presses = 0;
                OVER.clear();
                start(stranger, Kind.BRACED, null);
                start(other, Kind.PUSHING, null);
                face(stranger, other, 100000);
                if (mine) {
                    clashWith = stranger;
                    endWon = -1;
                    parryUntil = 0;
                    mc.setScreen(new ClashScreen());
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
                // (Until it is all over: others than its player are not told when that one is its own again.)
                face(stranger, other, won ? com.omori.omorimod.stranger.StrangerDuel.WIN_OVER : com.omori.omorimod.stranger.StrangerDuel.LOSE_OVER);
                PUSHED.put(stranger, null);
                PUSHED.put(other, null);
                endStart = ticks;
                endWon = won ? 1 : 0;
                if (mine) {
                    clashWith = stranger;
                    score = won ? 1 : 0;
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
            }
            case StrangerDuelPayload.STOP -> stop(mc, stranger);
            default -> {
            }
        }
    }

    private static Move start(int entityId, Kind kind, @Nullable FollowUpMotion.Clip clip) {
        Move was = MOVES.get(entityId), next = new Move(kind, clip);
        if (was != null && was.lastW > 0.01F) {
            next.from = was.last.clone();
            next.fromW = was.lastW;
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
        if (mc.screen instanceof ClashScreen) {
            mc.setScreen(null);
        }
    }

    private static void stop(Minecraft mc, int stranger) {
        MOVES.remove(stranger);
        OVER.remove(stranger);
        for (Map.Entry<Integer, Move> one : Set.copyOf(MOVES.entrySet())) {
            Kind kind = one.getValue().kind;
            if (kind == Kind.PUSHING || kind == Kind.SLASH || kind == Kind.STABBED) {
                MOVES.remove(one.getKey());
            }
        }
        PUSHED.clear();
        parryUntil = 0;
        face(-1, -1, 0);
        release(mc);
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
        turn(mc);
        if (endWon >= 0) {
            ending(mc.level);
        }
    }

    /** Both facing each other (their bodies turned at once, not as a player's turns after it). */
    private static void turn(Minecraft mc) {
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
        TerrainParticle particle = StageDustParticle.bit(level, x, y, z, 0, 0, 0);
        particle.setParticleSpeed(dx, dy, dz);
        Particle shown = particle.scale(0.8F + level.random.nextFloat() * 0.5F);
        Minecraft.getInstance().particleEngine.add(shown);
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
        return w;
    }

    /** How much of its legs' motion shows: all, but for OMORI's parry while it walks. */
    private static float legs(LivingEntity entity, float w, float partial) {
        Move move = MOVES.get(entity.getId());
        if (move != null && move.kind == Kind.PARRY) {
            return w * (1 - Mth.clamp(entity.walkAnimation.speed(partial) * 2, 0, 1));
        }
        return w;
    }

    /** Its pose (DefeatClient's chain): its knees' and elbows' bends, or null. */
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        float partial = ageInTicks - entity.tickCount;
        float[] v = new float[CHANNELS];
        float w = channels(entity, partial, v);
        return w <= 0 ? null : FollowUpClient.posed(model, v, w, legs(entity, w, partial));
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
        ItemStack held = KnifeDisplay.shown(me, InteractionHand.MAIN_HAND, me.getMainHandItem());
        if (!held.isEmpty()) {
            pose.pushPose();
            pose.mulPose(AngryOwnEyes.knife(v));
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(1 / 16F, 0.125F, -0.625F);
            mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(me, held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose,
                    event.getMultiBufferSource(), event.getPackedLight());
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- the camera

    /** Through the clash and what ends it: beside the two of them, OMORI on the left of what is seen, STRANGER on the right. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        Entity stranger = me == null || clashWith < 0 ? null : mc.level.getEntity(clashWith);
        if (stranger == null || me.isSpectator()) {
            if (chasing) {
                chasing = false;
                ChaseCamera.end();
            }
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 mine = me.getPosition(partial), theirs = stranger.getPosition(partial);
        Vec3 axis = mine.subtract(theirs).multiply(1, 0, 1);
        axis = axis.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, me.getYRot() + 180) : axis.normalize();
        Vec3 side = new Vec3(axis.z, 0, -axis.x), middle = mine.lerp(theirs, 0.5);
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
        if (chasing) {
            chasing = false;
            ChaseCamera.end();
        }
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
        if (move.kind != Kind.STAB_KICK) {
            return;
        }
        int age = ticks - move.start;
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

    public static int nextKeyForTests() {
        return key;
    }
}
