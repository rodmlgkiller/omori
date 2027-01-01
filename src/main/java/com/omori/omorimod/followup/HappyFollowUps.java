package com.omori.omorimod.followup;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.HappyActPayload;
import com.omori.omorimod.network.HappyStepPayload;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.network.SlashPayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.stranger.StrangerFight;

import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The follow-ups of an OMORI that is HAPPY, ECSTATIC or MANIC ({@link FollowUp}: SPRINT, TRICKSHOT, FRENZY; the user's:
 * "las habilidades de follow up con omori al tener la emocion feliz o superiores"), the server's side: what each is from
 * the moment it is used. Who has follow-ups, their ENERGY, whether one can be used: {@link FollowUps}.
 * <p>
 * A player's body is moved by its own client, so what of these is running and leaping is that client's doing
 * (client/HappyClient: told what is happening here, {@link HappyActPayload}, it moves its own player and says what it
 * has come to, {@link HappyStepPayload}); what is dealt, to whom, whether it happens at all, is settled here.
 * <ul>
 * <li>SPRINT ({@link #begin}): for {@link #SPRINT_TICKS} ticks, running forward, it goes {@link #SPRINT_FASTER} faster,
 * at once (the user's, having played it: "que sprint llege a su velocidad maxima instantaneamente al correr"; it came
 * little by little over a second of running at first); lost again by stopping; running so, its knife reaches twice as
 * far, and a knife hit then (its attack whole) is a dash past its target's side, cutting it as it goes by
 * ({@link #DASH_HARD} knife hits' worth, a skill's hit), nothing hurting it meanwhile.</li>
 * <li>TRICKSHOT ({@link #use}): on one {@link #TRICKSHOT_NEAREST} to {@link #TRICKSHOT_FURTHEST} blocks away, in
 * sight. Its knife thrown: {@link #KNIFE_HARD} knife hits' worth, never a MISS, knocking it back a few blocks, where it
 * is then kept ({@link Pin}); it killed by that: no more of it, its knife back in its hand with a glitch. Else OMORI
 * runs at it, faster the further it has to go, leaps and drop-kicks it: {@link #KICK_LEAST} to {@link #KICK_MOST} knife
 * hits' worth and thrown {@link #KICK_THROWS_LEAST} to {@link #KICK_THROWS_MOST} blocks by how far that was (a player:
 * down after), its knife back in its hand. Nothing hurts OMORI through it all.</li>
 * <li>FRENZY ({@link #begin}): set to take off, then off at twice its speed for {@link #RUN_TICKS} ticks, unable to
 * stop, its knife reaching three times as far; nobody hit by then: it slows down and that is all. Whom it hits it
 * drives on before it for fifteen seconds, its client's player hitting the keys as their marks come
 * ({@link FrenzyChart}): each mark hit a cut that never fails (all of them together {@link #CUTS_WORTH} knife hits'
 * worth), each mark missed nothing; one stage happier every five seconds of it; a tenth of them missed, or the last
 * (every key at once): it slips, hurt a little, and that is all; kept up to the end: a last cut,
 * {@link #FINISH_WORTH} knife hits' worth, that throws its target six blocks (a player: down after).</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class HappyFollowUps {

    // ---------------------------------------------------------------- SPRINT

    /** How long it lasts; how long it takes to lose its speed, not running (ticks: it has all of it the tick it runs). */
    public static final int SPRINT_TICKS = 100, SPRINT_BRAKES = 8;
    /** How much faster it goes, running (of its own speed). */
    public static final double SPRINT_FASTER = 0.4;
    /** Its dash past its target: how long, and when its cut falls (ticks); how hard (knife hits' worth). */
    public static final int DASH_TICKS = 9, DASH_CUTS = 4;
    public static final float DASH_HARD = 2;
    /** ...how far beside its target it goes by (blocks between the two), and how far past it it ends up. */
    public static final double DASH_BESIDE = 0.45, DASH_PAST = 3.0;
    /** Going at least this fast along the ground (blocks a tick), sprinting: running. */
    private static final double RUNS = 0.1;

    // ---------------------------------------------------------------- TRICKSHOT

    public static final double TRICKSHOT_NEAREST = 10, TRICKSHOT_FURTHEST = 50;
    /** Its throw: when its knife leaves its hand, and how long its arm takes about it all (ticks); how fast its knife flies (blocks a tick). */
    public static final int THROW_AT = 5, THROW_TICKS = 10;
    public static final double KNIFE_FLIES = 3.2;
    public static final float KNIFE_HARD = 2;
    /** How its knife knocks back whom it hits (blocks a tick, along and up: about three blocks), and how long after it is kept where it is (ticks). */
    private static final double KNIFE_SHOVES = 0.62, KNIFE_SHOVES_UP = 0.24;
    public static final int PINNED_AFTER = 9;
    /** Its run (its own client's): how fast it sets off, how much faster each tick, how fast at most (blocks a tick). */
    public static final double CHARGE_FROM = 0.3, CHARGE_FASTER = 0.026, CHARGE_FASTEST = 1.6;
    /** Its drop kick: how long after it leaps it lands (ticks), and how long its leap, its kick and its coming down take. */
    public static final int KICK_AT = 7, DROPKICK_TICKS = 26;
    /** ...how far from whom it kicks it leaps (blocks between the two): this, and as much more as it goes in this many ticks. */
    public static final double LEAPS_FROM = 1.6;
    public static final float KICK_LEAST = 2, KICK_MOST = 6;
    public static final double KICK_THROWS_LEAST = 6, KICK_THROWS_MOST = 15;
    /**
     * One thrown hard (its drop kick, FRENZY's last cut): how fast up (blocks a tick: down again {@link FollowUps#DOWN_HARD_LANDS}
     * ticks on), and how many blocks it goes for each block a tick it is thrown along the ground (from the floor, on flat
     * ground: the game's own motion of a thrown thing, gone through tick by tick).
     */
    public static final double THROWN_UP = 0.5;
    private static final double THROWN_PER = 5.68;
    /** Its knife back in its hand with a glitch: how long (ticks). */
    public static final int GLITCH_TICKS = 16;

    // ---------------------------------------------------------------- FRENZY

    /** Set to take off; its run; slowing down, nobody hit (ticks). */
    public static final int WINDUP_TICKS = 12, RUN_TICKS = 100, BRAKE_TICKS = 14;
    /** How fast it goes, of its own running speed: its run; driving its target on, at first, and how much more every second of it. */
    public static final double RUN_FASTER = 2.0, PUSH_FASTER = 1.5, PUSH_GAINS = 0.03;
    /** Whom it drives on: how far before it (blocks between the two). */
    public static final double PUSH_GAP = 0.8;
    /** Its last cut: how long it all takes, and when it falls (ticks); slipping, rolling, stopped by its knife in the ground. */
    public static final int FINISH_TICKS = 24, FINISH_CUTS = 7, FAIL_TICKS = 40;
    /** ...when its slip hurts it (ticks), how much (of its HEART; at least 2), and for how long its knife tears the ground as it slides. */
    private static final int FAIL_HURTS = 9, SLIDES_FROM = 16, SLIDES_UNTIL = 34;
    private static final float FAIL_HURT = 0.05F;
    /**
     * What it deals (knife hits' worth): all its cuts together, if every mark is hit; and its last cut, three tenths of
     * the whole of it (the user's: "un corte lateral con un 30% del daño de la habilidad").
     */
    public static final float CUTS_WORTH = 7, FINISH_WORTH = 3;
    /** How far its last cut throws (blocks). */
    private static final double FINISH_THROWS = 6;
    /** How often, driving its target on, it is a stage happier (ticks). */
    private static final int HAPPIER_EVERY = 100;

    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sprint_followup"),
            REACH_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "followup_reach"),
            STEP_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "followup_step");
    /**
     * Running flat out (TRICKSHOT's run, FRENZY's, and whom a FRENZY drives on): a block in its way is no more than a step
     * to it (how much higher it steps, blocks: over a whole one).
     */
    private static final double STEPS_HIGHER = 0.65;
    /** SPRINT: after its dash, this long before not running loses it anything (ticks: its client's dash ends a moment after the server's). */
    private static final int DASH_GRACE = 6;

    /** What of one of them is going on: TRICKSHOT's and FRENZY's moments, in turn. */
    public static final int THROWING = 0, FLYING = 1, STUCK = 2, KICKING = 3, GLITCHED = 4,
            WINDING = 10, RUNNING = 11, BRAKING = 12, PUSHING = 13, FINISHING = 14, FAILING = 15;

    /** One of them going on: whose is the key of {@link #GOING}. */
    private static final class Going {
        final FollowUp what;
        final long began;
        /** When it is over (the server's ticks), if it has a time of its own (SPRINT; a moment of the others). */
        long until;
        int phase;
        long phaseAt;
        // SPRINT: how much of its fastest it is at (0 to 1), and until when it is in a dash.
        float charge;
        long dashUntil;
        // TRICKSHOT, FRENZY: on whom; whether its mind was put off; kept where it is; from where OMORI set off.
        @Nullable
        LivingEntity target;
        boolean mindOff;
        @Nullable
        Pin pin;
        Vec3 from = Vec3.ZERO;
        double ran;
        // FRENZY: what its client has said of each mark (FrenzyChart.PENDING...), how many missed, what a cut deals,
        // how many times happier it has got, and whether what hurts it now is its own slip.
        int[] said = new int[0];
        int missed, happier;
        float cut;
        boolean ownHurt;
        /** FRENZY: whether its target is driven on before it now (from its hit until that one is let go of: its last cut, its slip). */
        boolean drives;
        /** TRICKSHOT, FRENZY: whether its last blow has fallen (its drop kick, its last cut). */
        boolean struck;

        Going(FollowUp what, long began) {
            this.what = what;
            this.began = began;
        }
    }

    /** Server thread only. */
    private static final Map<UUID, Going> GOING = new HashMap<>();
    /** For tests: how many of that player's last FRENZY's marks were dealt as cuts, and how it ended (0 not yet, 1 kept up to the end, 2 failed, 3 nobody hit, 4 its target gone). */
    private static final Map<UUID, int[]> LAST_FRENZY = new HashMap<>();

    private HappyFollowUps() {
    }

    // ---------------------------------------------------------------- for FollowUps

    /** Whether one of them is going on for that player (no other follow-up meanwhile). */
    static boolean going(Player player) {
        return GOING.containsKey(player.getUUID());
    }

    /** The one of them to be shown as going on under its ENERGY bar (SPRINT; FRENZY's run), or null. */
    @Nullable
    static FollowUp shown(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? null : going.what == FollowUp.SPRINT || going.what == FollowUp.FRENZY && going.phase == RUNNING ? going.what : null;
    }

    /** ...and how long it has left (ticks; 0: nothing to count). */
    static int shownLeft(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null || shown(player) == null ? 0 : (int) Math.max(1, going.until - player.server.getTickCount());
    }

    /**
     * Whether that player can do nothing of its own now for one of them: its OMORI in a TRICKSHOT or, in a FRENZY,
     * anything but its run; or the one its knife is in, or it drives on before it.
     */
    static boolean held(Player player) {
        Going own = GOING.get(player.getUUID());
        if (own != null && (own.what == FollowUp.TRICKSHOT || own.what == FollowUp.FRENZY && own.phase != RUNNING)) {
            return true;
        }
        for (Going going : GOING.values()) {
            if (going.target == player && (going.phase == STUCK || going.phase == PUSHING)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- beginning and ending

    private static void act(Entity who, @Nullable Entity target, int act, int ticks, int data) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who, new HappyActPayload(who.getId(), target == null ? -1 : target.getId(), act, ticks, data));
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void particles(Entity at, ParticleOptions what, double up, int count, double spread, double speed) {
        if (at.level() instanceof ServerLevel level) {
            level.sendParticles(what, at.getX(), at.getY() + up, at.getZ(), count, spread, spread * 0.5, spread, speed);
        }
    }

    /** Its knife reaching that many times as far (1: as ever). */
    private static void reach(ServerPlayer player, double times) {
        AttributeInstance reach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (reach == null) {
            return;
        }
        if (times <= 1) {
            reach.removeModifier(REACH_ID);
        } else if (reach.getModifier(REACH_ID) == null || reach.getModifier(REACH_ID).amount() != times - 1) {
            reach.addOrUpdateTransientModifier(new AttributeModifier(REACH_ID, times - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** SPRINT's: that much faster (0: as ever). */
    private static void faster(ServerPlayer player, double much) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (much <= 0) {
            speed.removeModifier(SPEED_ID);
        } else if (speed.getModifier(SPEED_ID) == null || speed.getModifier(SPEED_ID).amount() != much) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID, much, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Stepping over whole blocks as it runs ({@link #STEPS_HIGHER}), or as ever. */
    private static void steps(LivingEntity who, boolean high) {
        AttributeInstance step = who.getAttribute(Attributes.STEP_HEIGHT);
        if (step == null) {
            return;
        }
        if (!high) {
            step.removeModifier(STEP_ID);
        } else if (step.getModifier(STEP_ID) == null) {
            step.addOrUpdateTransientModifier(new AttributeModifier(STEP_ID, STEPS_HIGHER, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /**
     * Where one driven on before a FRENZY is: right before who drives it ({@code at}, facing {@code yaw}), {@link #PUSH_GAP}
     * blocks between the two; nearer, where there is no room for it there (a wall it is run at). The same here and on
     * every client (client/HappyClient shows it there, whatever word of it has come).
     */
    public static Vec3 carriedTo(LivingEntity by, Vec3 at, float yaw, LivingEntity target) {
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        double far = (by.getBbWidth() + target.getBbWidth()) / 2 + PUSH_GAP;
        for (double share = 1; share > 0.2; share -= 0.25) {
            Vec3 there = at.add(ahead.scale(far * share));
            if (target.level().noCollision(target, target.getBoundingBox().move(there.subtract(target.position())).deflate(1e-3))) {
                return there;
            }
        }
        return at;
    }

    /**
     * SPRINT or FRENZY, chosen on its wheel by one that can use it now (FollowUps#choose: it has it, its ENERGY bar is up
     * with ENERGY enough): its ENERGY taken, and it begins.
     */
    static void begin(ServerPlayer player, FollowUp what) {
        long now = player.server.getTickCount();
        OmoriBattle.spendEnergy(player, what.energy(player));
        Going going = new Going(what, now);
        GOING.put(player.getUUID(), going);
        if (what == FollowUp.SPRINT) {
            going.until = now + SPRINT_TICKS;
            act(player, null, HappyActPayload.SPRINT, SPRINT_TICKS, 0);
            sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.5F);
        } else {
            going.phase = WINDING;
            going.phaseAt = now;
            going.until = now + WINDUP_TICKS;
            LAST_FRENZY.put(player.getUUID(), new int[2]);
            act(player, null, HappyActPayload.WINDUP, WINDUP_TICKS, 0);
            sound(player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 0.6F);
        }
        FollowUps.sync(player);
    }

    /**
     * TRICKSHOT, used on someone picked as a skill's target is (network/UseFollowUpPayload): if it can be used now and
     * that one is a foe {@link #TRICKSHOT_NEAREST} to {@link #TRICKSHOT_FURTHEST} blocks away, in sight, its ENERGY is
     * taken and its knife thrown. (Not so: told why, as on its wheel, or nothing at all: its client picks no such one.)
     */
    public static void use(ServerPlayer player, FollowUp what, LivingEntity target) {
        if (what != FollowUp.TRICKSHOT || !what.fits(EmotionUtil.get(player))) {
            return;
        }
        String why = FollowUps.why(player, what);
        if (why != null) {
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".followup." + why));
            FollowUps.sync(player);
            return;
        }
        double far = player.distanceTo(target);
        if (!FollowUps.foe(player, target) || target.level() != player.level() || far < TRICKSHOT_NEAREST - 0.5 || far > TRICKSHOT_FURTHEST + 2
                || !SkillUtil.sees(player, target)) {
            FollowUps.sync(player);
            return;
        }
        long now = player.server.getTickCount();
        OmoriBattle.spendEnergy(player, what.energy(player));
        Going going = new Going(what, now);
        going.target = target;
        going.phase = THROWING;
        going.phaseAt = now;
        going.from = player.position();
        // (No word of its run by then: it has come to nothing. Its throw, its knife's flight, twice its run at its slowest.)
        int flies = (int) Math.max(2, Math.min(18, Math.ceil(far / KNIFE_FLIES)));
        going.until = now + THROW_AT + flies + (long) (2 * far / CHARGE_FROM) + 40;
        GOING.put(player.getUUID(), going);
        act(player, target, HappyActPayload.THROW, THROW_TICKS, flies);
        // (STRANGER may cover itself before its knife and its kick, by what they would take: its kick the harder the further
        // it has to run; stranger/StrangerCocoon.)
        float kick = kickHits(power(target.position().subtract(player.position()).horizontalDistance() + KNIFE_SHOVES * 4.6));
        StrangerFight.threatened(player, target, SkillEffects.expected(player, target, AsItComes.hit(player, target) * KNIFE_HARD, OmoriDamageTypes.SKILL_CERTAIN)
                + SkillEffects.expected(player, target, AsItComes.hit(player, target) * kick, OmoriDamageTypes.SKILL_CERTAIN), THROW_AT + flies);
        SkillEffects.later(THROW_AT, () -> {
            if (GOING.get(player.getUUID()) != going) {
                return;
            }
            going.phase = FLYING;
            steps(player, true);
            sound(player, SoundEvents.TRIDENT_THROW.value(), 1, 1.35F);
            act(player, target, HappyActPayload.CHARGE, (int) (going.until - player.server.getTickCount()), (int) Math.round(far * 10));
            SkillEffects.later(flies, () -> knifeLands(player, going));
        });
        FollowUps.sync(player);
    }

    /** Over: whatever it had changed put back (its speed, its reach, whoever it held); {@code told}: everyone told it is (cut short). */
    private static void end(ServerPlayer player, Going going, boolean told) {
        if (GOING.get(player.getUUID()) == going) {
            GOING.remove(player.getUUID());
        }
        // (Whatever of its hits was one hit to VULNERABLE: over, if its last one did not say so.)
        com.omori.omorimod.effect.Vulnerable.over(player);
        faster(player, 0);
        reach(player, 1);
        steps(player, false);
        release(going, told);
        if (told) {
            act(player, null, HappyActPayload.NONE, 0, 0);
        }
        if (!player.isRemoved() && player.connection != null) {
            FollowUps.sync(player);
        }
    }

    /** Whoever it held let go: its mind back on; a player told so ({@code told}: its own motion of being held ends there). */
    private static void release(Going going, boolean told) {
        LivingEntity target = going.target;
        going.pin = null;
        going.drives = false;
        if (target == null) {
            return;
        }
        if (going.mindOff && target instanceof Mob mob) {
            mob.setNoAi(false);
            going.mindOff = false;
        }
        steps(target, false);
        if (told && target instanceof ServerPlayer other && !other.isRemoved()) {
            act(other, null, HappyActPayload.NONE, 0, 0);
            FollowUps.sync(other);
        }
    }

    /** Whether a follow-up has {@code target} now. */
    public static boolean on(LivingEntity target) {
        return GOING.values().stream().anyMatch(going -> going.target == target);
    }

    /**
     * Whether one on {@code target} has a blow still to land that its player times: TRICKSHOT's kick after its knife,
     * FRENZY's cuts and the last of them (stranger/StrangerCocoon).
     */
    public static boolean coming(LivingEntity target) {
        return GOING.values().stream().anyMatch(going -> going.target == target && !going.struck && switch (going.what) {
            case TRICKSHOT -> going.phase == THROWING || going.phase == FLYING || going.phase == STUCK || going.phase == KICKING;
            case FRENZY -> going.phase == PUSHING || going.phase == FINISHING;
            default -> false;
        });
    }

    /** Every follow-up that has {@code target} is cut short (stranger/StrangerCocoon, its vines bursting). */
    public static void interrupt(ServerPlayer target) {
        for (Map.Entry<UUID, Going> one : List.copyOf(GOING.entrySet())) {
            ServerPlayer player = target.server.getPlayerList().getPlayer(one.getKey());
            if (one.getValue().target == target && player != null) {
                end(player, one.getValue(), true);
            }
        }
    }

    // ---------------------------------------------------------------- tick by tick

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        long now = player.server.getTickCount();
        if (!player.isAlive() || player.isSpectator() || OmoriDefeat.active(player)) {
            end(player, going, true);
            return;
        }
        switch (going.what) {
            case SPRINT -> sprints(player, going, now);
            case TRICKSHOT -> {
                boolean gone = going.target == null || !SkillEffects.stillThere(going.target) || going.target.level() != player.level();
                if (going.phase == GLITCHED || going.phase == KICKING) {
                    if (now >= going.until) {
                        end(player, going, false);
                    }
                } else if (going.phase != THROWING && (gone || now >= going.until)) {
                    // (Whom its knife is in gone, or its run come to nothing: its knife back in its hand.)
                    glitch(player, going);
                } else if (going.phase == THROWING && gone) {
                    end(player, going, true);
                }
            }
            case FRENZY -> frenzies(player, going, now);
            default -> end(player, going, true);
        }
    }

    /** Whoever is kept where it is (TRICKSHOT's, its knife in it): as each tick begins and once it is done ({@link Pin}). */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        keepAll(event.getServer().getTickCount());
    }

    @SubscribeEvent
    public static void onServerTickBegins(ServerTickEvent.Pre event) {
        keepAll(event.getServer().getTickCount());
    }

    private static void keepAll(long now) {
        if (GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.pin != null) {
                going.pin.keep(now);
            }
        }
    }

    // ---------------------------------------------------------------- SPRINT

    private static void sprints(ServerPlayer player, Going going, long now) {
        boolean dashing = now < going.dashUntil;
        if (now >= going.until && !dashing) {
            end(player, going, false);
            return;
        }
        // Running forward: at its fastest, at once; not: that is lost again over a few ticks. (In its dash, and for a
        // moment after it, its own client still in it: as it was.)
        if (!dashing) {
            Vec3 goes = player.getKnownMovement();
            boolean runs = player.isSprinting() && goes.x * goes.x + goes.z * goes.z > RUNS * RUNS;
            if (runs) {
                going.charge = 1;
            } else if (going.dashUntil == 0 || now >= going.dashUntil + DASH_GRACE) {
                going.charge = Math.max(0, going.charge - 1F / SPRINT_BRAKES);
            }
        }
        faster(player, SPRINT_FASTER * going.charge);
        reach(player, going.charge >= 1 ? 2 : 1);
    }

    /**
     * Its knife hit at its fastest (its attack whole, on a foe): no hit as any other, a dash past its target's side with a
     * cut as it goes by ({@link #DASH_HARD} knife hits' worth; its own client takes it there). And a FRENZY's run's hit:
     * whom it hits it drives on before it ({@link #pushes}).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null || !(event.getTarget() instanceof LivingEntity target)) {
            return;
        }
        long now = player.server.getTickCount();
        if (going.what == FollowUp.SPRINT) {
            if (now < going.dashUntil) {
                // (In its dash: nothing else of its knife.)
                event.setCanceled(true);
            } else if (going.charge >= 1 && FollowUps.foe(player, target) && player.getAttackStrengthScale(0.5F) > 0.9F) {
                event.setCanceled(true);
                dashes(player, going, target, now);
            }
        } else if (going.what == FollowUp.FRENZY) {
            event.setCanceled(true);
            if (going.phase == RUNNING && FollowUps.foe(player, target)) {
                pushes(player, going, target, now);
            }
        }
    }

    private static void dashes(ServerPlayer player, Going going, LivingEntity target, long now) {
        going.dashUntil = now + DASH_TICKS;
        player.resetAttackStrengthTicker();
        act(player, target, HappyActPayload.DASH, DASH_TICKS, 0);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.6F);
        SkillEffects.later(DASH_CUTS, () -> {
            if (GOING.get(player.getUUID()) != going || !SkillEffects.stillThere(target) || target.level() != player.level()
                    || player.distanceToSqr(target) > 12 * 12) {
                return;
            }
            // (Its slash over whom it cuts, as any swing of its knife; its knife heard as it lands: a skill's hit.)
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
                    new SlashPayload(target.getId(), com.omori.omorimod.item.KnifeRules.kind(player).ordinal()));
            if (target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL), AsItComes.hit(player, target) * DASH_HARD)) {
                ModSounds.playAt(target, ModSounds.KNIFE_HIT);
            }
        });
    }

    // ---------------------------------------------------------------- TRICKSHOT

    /** Its knife lands: what it deals (never a MISS); whom it hits knocked back, and kept where it stops; or killed by it: no more of it. */
    private static void knifeLands(ServerPlayer player, Going going) {
        LivingEntity target = going.target;
        if (GOING.get(player.getUUID()) != going || going.phase != FLYING || target == null) {
            return;
        }
        if (!SkillEffects.stillThere(target) || target.level() != player.level()) {
            glitch(player, going);
            return;
        }
        long now = player.server.getTickCount();
        sound(target, SoundEvents.TRIDENT_HIT, 1, 1.2F);
        // (Its knife and its kick after it: one hit to VULNERABLE, over with its kick.)
        com.omori.omorimod.effect.Vulnerable.oneUse(player, (int) Math.max(1, going.until - now));
        target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_CERTAIN), AsItComes.hit(player, target) * KNIFE_HARD);
        if (!SkillEffects.stillThere(target)) {
            glitch(player, going);
            return;
        }
        going.phase = STUCK;
        going.phaseAt = now;
        FollowUps.thrown(player, target, KNIFE_SHOVES, KNIFE_SHOVES_UP, null);
        going.pin = new Pin(target, now + PINNED_AFTER);
        if (target instanceof ServerPlayer other) {
            act(other, player, HappyActPayload.PINNED, (int) (going.until - now), PINNED_AFTER);
            FollowUps.sync(other);
        }
        SkillEffects.later(PINNED_AFTER, () -> {
            // (A mob whose mind is off does not move at all: it is put off once it has been knocked back.)
            if (GOING.get(player.getUUID()) == going && going.phase == STUCK && target instanceof Mob mob && !mob.isNoAi()) {
                mob.setNoAi(true);
                going.mindOff = true;
            }
        });
        // How far OMORI has to go to it from where it threw: what its kick is worth.
        going.ran = target.position().subtract(going.from).horizontalDistance() + KNIFE_SHOVES * 4.6;
    }

    /** How much of its most its drop kick is, by how far OMORI ran to it (0: {@link #TRICKSHOT_NEAREST}; 1: {@link #TRICKSHOT_FURTHEST}). */
    private static float power(double ran) {
        return (float) Math.max(0, Math.min(1, (ran - TRICKSHOT_NEAREST) / (TRICKSHOT_FURTHEST - TRICKSHOT_NEAREST)));
    }

    /** What its drop kick is worth, in knife hits, at that {@code power}. */
    private static float kickHits(float power) {
        return KICK_LEAST + (KICK_MOST - KICK_LEAST) * power;
    }

    /**
     * What its own client has come to (network/HappyStepPayload): its TRICKSHOT's run near enough to leap, or come to
     * nothing; one of its FRENZY's marks hit or missed.
     */
    public static void step(ServerPlayer player, int step, int data, int more) {
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        long now = player.server.getTickCount();
        if (going.what == FollowUp.TRICKSHOT && going.phase == STUCK && going.target != null) {
            if (step == HappyStepPayload.STUCK) {
                glitch(player, going);
            } else if (step == HappyStepPayload.LEAP && player.distanceTo(going.target) < LEAPS_FROM + CHARGE_FASTEST * (KICK_AT + 12)) {
                // (Its client asks for it that much sooner the longer its word takes to come back: from far off, on a slow line.)
                LivingEntity target = going.target;
                going.phase = KICKING;
                going.phaseAt = now;
                going.until = now + DROPKICK_TICKS;
                act(player, target, HappyActPayload.DROPKICK, DROPKICK_TICKS, Math.round(power(going.ran) * 100));
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8F);
                SkillEffects.later(KICK_AT, () -> kicks(player, going, target));
            }
        } else if (going.what == FollowUp.FRENZY && step == HappyStepPayload.NOTE && going.phase == PUSHING) {
            marked(player, going, data, more != 0, now);
        }
    }

    /**
     * Its drop kick lands: {@link #KICK_LEAST} to {@link #KICK_MOST} knife hits' worth by how far it ran (never a MISS: its
     * knife was in it), its target let go and thrown {@link #KICK_THROWS_LEAST} to {@link #KICK_THROWS_MOST} blocks (a
     * player: down after), its knife its own again; the harder, the more of it is seen and heard.
     */
    private static void kicks(ServerPlayer player, Going going, LivingEntity target) {
        if (GOING.get(player.getUUID()) != going) {
            return;
        }
        going.struck = true;
        float power = power(going.ran);
        // (A player its knife was in: let go of by its own client too, to be thrown.)
        release(going, true);
        steps(player, false);
        // (Where the server has OMORI as its kick lands is a moment behind where its own client has it, in its leap: well
        // short of its target still, on a slow line.)
        if (!SkillEffects.stillThere(target) || target.level() != player.level() || player.distanceToSqr(target) > 12 * 12) {
            return;
        }
        Vec3 away = target.position().subtract(going.from).multiply(1, 0, 1);
        target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_CERTAIN), AsItComes.hit(player, target) * kickHits(power));
        com.omori.omorimod.effect.Vulnerable.over(player);
        sound(target, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.9F - 0.3F * power);
        sound(target, SoundEvents.PLAYER_ATTACK_CRIT, 0.8F, 0.8F);
        if (power > 0.45F) {
            sound(target, SoundEvents.GENERIC_EXPLODE.value(), 0.25F + 0.45F * power, 1.5F - 0.5F * power);
        }
        particles(target, ParticleTypes.CRIT, target.getBbHeight() * 0.6, 10 + Math.round(30 * power), 0.3, 0.5 + power);
        particles(target, ParticleTypes.POOF, target.getBbHeight() * 0.5, 6 + Math.round(22 * power), 0.25, 0.08 + 0.18 * power);
        if (power > 0.6F) {
            particles(target, ParticleTypes.EXPLOSION, target.getBbHeight() * 0.5, 1, 0, 0);
        }
        PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
        if (!SkillEffects.stillThere(target)) {
            return;
        }
        double throwsFar = KICK_THROWS_LEAST + (KICK_THROWS_MOST - KICK_THROWS_LEAST) * power;
        FollowUps.thrown(player, target, throwsFar / THROWN_PER, THROWN_UP, away.lengthSqr() < 1e-4 ? null : away.normalize());
        if (target instanceof ServerPlayer down) {
            FollowUps.down(down, player, true);
        }
    }

    /** Its knife back in its hand with a glitch: it killed whom it was thrown at, or the rest of it came to nothing. */
    private static void glitch(ServerPlayer player, Going going) {
        if (GOING.get(player.getUUID()) != going || going.phase == GLITCHED) {
            return;
        }
        release(going, true);
        steps(player, false);
        going.phase = GLITCHED;
        going.phaseAt = player.server.getTickCount();
        going.until = going.phaseAt + GLITCH_TICKS;
        act(player, null, HappyActPayload.GLITCH, GLITCH_TICKS, 0);
        sound(player, ModSounds.HANGMAN_GLITCH.value(), 0.6F, 1.4F);
    }

    // ---------------------------------------------------------------- FRENZY

    private static void frenzies(ServerPlayer player, Going going, long now) {
        int[] last = LAST_FRENZY.get(player.getUUID());
        switch (going.phase) {
            case WINDING -> {
                if (now >= going.until) {
                    // Off: its run.
                    going.phase = RUNNING;
                    going.phaseAt = now;
                    going.until = now + RUN_TICKS;
                    reach(player, 3);
                    steps(player, true);
                    act(player, null, HappyActPayload.RUN, RUN_TICKS, 0);
                    sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6F);
                    sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.6F, 1.5F);
                    particles(player, ParticleTypes.CLOUD, 0.1, 12, 0.3, 0.08);
                    FollowUps.sync(player);
                }
            }
            case RUNNING -> {
                if (now >= going.until) {
                    // Nobody hit: it slows down, and that is all.
                    going.phase = BRAKING;
                    going.phaseAt = now;
                    going.until = now + BRAKE_TICKS;
                    reach(player, 1);
                    steps(player, false);
                    if (last != null) {
                        last[1] = 3;
                    }
                    act(player, null, HappyActPayload.RUN, BRAKE_TICKS, 1);
                    FollowUps.sync(player);
                }
            }
            case PUSHING -> pushing(player, going, now);
            case FAILING -> {
                int since = (int) (now - going.phaseAt);
                if (since == FAIL_HURTS) {
                    going.ownHurt = true;
                    // (2 at the least, of the HEART it has as it comes: with other tables, as much less or more of it.)
                    player.hurt(player.damageSources().generic(), Math.max(2 * AsItComes.heartTimes(player), player.getMaxHealth() * FAIL_HURT));
                    going.ownHurt = false;
                }
                if (since >= SLIDES_FROM && since <= SLIDES_UNTIL && player.level() instanceof ServerLevel level) {
                    // Its knife in the ground, tearing it as it slides.
                    BlockPos under = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
                    BlockState ground = level.getBlockState(under);
                    if (!ground.isAir()) {
                        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(0.7);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), player.getX() + ahead.x, player.getY() + 0.1,
                                player.getZ() + ahead.z, 6, 0.15, 0.05, 0.15, 0.1);
                        if ((since - SLIDES_FROM) % 4 == 0) {
                            sound(player, ground.getSoundType(level, under, player).getBreakSound(), 0.7F, 0.7F);
                        }
                    }
                }
                if (now >= going.until) {
                    end(player, going, false);
                }
            }
            default -> {
                // (Its last cut winding up: whom it cuts still right before it, until that cut throws it.)
                if (going.phase == FINISHING && going.drives && going.target != null && SkillEffects.stillThere(going.target) && !Pin.ownClient(going.target)
                        && !StrangerFight.covered(going.target)) {
                    carried(player, going.target);
                }
                if (now >= going.until) {
                    end(player, going, false);
                }
            }
        }
    }

    /**
     * Its run's knife hit landed on someone: it drives it on before it from now, for as long as its client's player keeps
     * its marks up ({@link FrenzyChart}); its first mark is this very hit: its first cut.
     */
    private static void pushes(ServerPlayer player, Going going, LivingEntity target, long now) {
        going.phase = PUSHING;
        going.phaseAt = now;
        going.target = target;
        going.drives = true;
        going.said = new int[FrenzyChart.count()];
        going.missed = 0;
        going.happier = 0;
        going.until = now + (long) Math.ceil(FrenzyChart.ends()) + FrenzyChart.waits(FrenzyChart.chord(), ping(player)) + 2;
        // (All its cuts together against its armor once, each its share of what is left: as FINAL STRIKE's.)
        going.cut = SkillEffects.afterArmorOf(player, target, AsItComes.hit(player, target) * CUTS_WORTH) / (FrenzyChart.count() - 1);
        // (All of it and its finish: STRANGER may cover itself before its cuts. It stays covered while they come (coming,
        // below), and no longer: not the whole time they could have taken, its marks missed.)
        StrangerFight.threatened(player, target, SkillEffects.expected(player, target, going.cut * (FrenzyChart.count() - 1)
                + SkillEffects.afterArmorOf(player, target, AsItComes.hit(player, target) * FINISH_WORTH), OmoriDamageTypes.SKILL_FRENZY), 0);
        reach(player, 1);
        player.resetAttackStrengthTicker();
        // (In its vines: nothing of it driven on, OMORI stays before them.)
        boolean wrapped = StrangerFight.covered(target);
        if (wrapped) {
            going.drives = false;
        } else if (target instanceof Mob mob && !mob.isNoAi()) {
            mob.setNoAi(true);
            going.mindOff = true;
        } else if (target instanceof ServerPlayer other) {
            steps(other, true);
            act(other, player, HappyActPayload.PUSHED, (int) (going.until - now), 0);
            FollowUps.sync(other);
        }
        target.setDeltaMovement(Vec3.ZERO);
        act(player, target, HappyActPayload.PUSH, (int) (going.until - now), 0);
        // (All its cuts, its last one too: one hit to VULNERABLE, over with that one, or as it slips.)
        com.omori.omorimod.effect.Vulnerable.oneUse(player, (int) (going.until - now) + FINISH_TICKS);
        for (int i = 0; i < FrenzyChart.FREE; i++) {
            going.said[i] = FrenzyChart.HIT;
            cuts(player, going, i);
        }
        FollowUps.sync(player);
    }

    private static int ping(ServerPlayer player) {
        return player.connection == null ? 0 : player.connection.latency();
    }

    /** Where whom it drives on is: right before it, the way it faces, turned to it. */
    private static void carried(ServerPlayer player, LivingEntity target) {
        Vec3 there = carriedTo(player, player.position(), player.getYRot(), target);
        target.setPos(there.x, there.y, there.z);
        target.setYRot(player.getYRot() + 180);
        target.setYBodyRot(player.getYRot() + 180);
        target.setYHeadRot(player.getYRot() + 180);
        target.setDeltaMovement(Vec3.ZERO);
        target.setOnGround(true);
        target.fallDistance = 0;
    }

    private static void pushing(ServerPlayer player, Going going, long now) {
        LivingEntity target = going.target;
        int[] last = LAST_FRENZY.get(player.getUUID());
        if (target == null || !SkillEffects.stillThere(target) || target.level() != player.level()) {
            // Whom it drove on gone: it slows down, and that is all.
            release(going, true);
            steps(player, false);
            com.omori.omorimod.effect.Vulnerable.over(player);
            going.phase = BRAKING;
            going.phaseAt = now;
            going.until = now + BRAKE_TICKS;
            if (last != null) {
                last[1] = 4;
            }
            act(player, null, HappyActPayload.RUN, BRAKE_TICKS, 1);
            return;
        }
        // (A player with a client of its own goes there itself: client/HappyClient. STRANGER wrapped in its vines is not
        // driven anywhere: OMORI stays at them.)
        if (!Pin.ownClient(target) && !StrangerFight.covered(target)) {
            carried(player, target);
        }
        int since = (int) (now - going.phaseAt);
        // One stage happier every five seconds of it, heard, not said.
        if (since / HAPPIER_EVERY > going.happier) {
            going.happier = since / HAPPIER_EVERY;
            Emotion feels = EmotionUtil.get(player);
            Emotion next = feels == Emotion.HAPPY ? Emotion.ECSTATIC : feels == Emotion.ECSTATIC ? Emotion.MANIC : null;
            if (next != null) {
                EmotionUtil.setAndSync(player, next);
            }
        }
        // Its marks nothing was said of in time: missed.
        List<FrenzyChart.Mark> marks = FrenzyChart.marks();
        int ping = ping(player);
        for (int i = FrenzyChart.FREE; i < marks.size(); i++) {
            if (going.said[i] == FrenzyChart.PENDING && since > marks.get(i).at() + FrenzyChart.waits(i, ping)) {
                marked(player, going, i, false, now);
                if (going.phase != PUSHING) {
                    return;
                }
            }
        }
    }

    /** One of its marks hit (a cut: its last one, its last cut) or missed (nothing; too many of them, or its last: it slips). */
    private static void marked(ServerPlayer player, Going going, int index, boolean hit, long now) {
        if (index < FrenzyChart.FREE || index >= going.said.length || going.said[index] != FrenzyChart.PENDING) {
            return;
        }
        going.said[index] = hit ? FrenzyChart.HIT : FrenzyChart.LATE;
        if (index == FrenzyChart.chord()) {
            if (hit) {
                finishes(player, going, now);
            } else {
                fails(player, going, now);
            }
        } else if (hit) {
            cuts(player, going, index);
        } else {
            // (The user's: "fallar las teclas aqui hara que salgan misses completos".)
            if (going.target != null && SkillEffects.stillThere(going.target)) {
                Popups.showAround(going.target, Popup.MISS, 0);
                ModSounds.playAt(going.target, ModSounds.MISS);
            }
            if (++going.missed >= FrenzyChart.mostMissed()) {
                fails(player, going, now);
            }
        }
    }

    /**
     * One of its cuts: its share of all of them (never a MISS; critical or not as any hit), seen by everyone as its knife's cut
     * over whom it lands on (which of its marks' it is says which way it goes: client/HappyClient).
     */
    private static void cuts(ServerPlayer player, Going going, int index) {
        LivingEntity target = going.target;
        if (target == null || !SkillEffects.stillThere(target)) {
            return;
        }
        int[] last = LAST_FRENZY.get(player.getUUID());
        if (last != null) {
            last[0]++;
        }
        act(player, target, HappyActPayload.CUT, 0, index);
        if (target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_FRENZY), going.cut)) {
            float through = Math.min(1, FrenzyChart.marks().get(index).at() / FrenzyChart.TICKS);
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.KNIFE_HIT, SoundSource.PLAYERS, 0.75F, 0.9F + 0.5F * through);
        }
    }

    /** Kept up to the end: its last cut, which throws its target six blocks (a player: down after). */
    private static void finishes(ServerPlayer player, Going going, long now) {
        LivingEntity target = going.target;
        going.phase = FINISHING;
        going.phaseAt = now;
        going.until = now + FINISH_TICKS;
        int[] last = LAST_FRENZY.get(player.getUUID());
        if (last != null) {
            last[1] = 1;
        }
        act(player, target, HappyActPayload.FINISH, FINISH_TICKS, 0);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.7F);
        SkillEffects.later(FINISH_CUTS, () -> {
            if (GOING.get(player.getUUID()) != going || target == null) {
                return;
            }
            going.struck = true;
            // (A player it drove on: let go of by its own client too, to be thrown.)
            release(going, true);
            steps(player, false);
            if (!SkillEffects.stillThere(target) || target.level() != player.level()) {
                return;
            }
            float worth = SkillEffects.afterArmorOf(player, target, AsItComes.hit(player, target) * FINISH_WORTH);
            if (target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_FRENZY), worth)) {
                ModSounds.playAt(target, ModSounds.KNIFE_HIT);
                ModSounds.playAt(target, ModSounds.CRITICAL_HIT);
            }
            com.omori.omorimod.effect.Vulnerable.over(player);
            particles(target, ParticleTypes.CRIT, target.getBbHeight() * 0.6, 30, 0.3, 1);
            particles(target, ParticleTypes.SWEEP_ATTACK, target.getBbHeight() * 0.6, 1, 0, 0);
            if (!SkillEffects.stillThere(target)) {
                return;
            }
            FollowUps.thrown(player, target, FINISH_THROWS / THROWN_PER, THROWN_UP, Vec3.directionFromRotation(0, player.getYRot()));
            if (target instanceof ServerPlayer down) {
                FollowUps.down(down, player, true);
            }
        });
    }

    /** Too many of its marks missed, or its last: it slips, rolls, is hurt a little, and stops itself with its knife in the ground. */
    private static void fails(ServerPlayer player, Going going, long now) {
        release(going, true);
        steps(player, false);
        com.omori.omorimod.effect.Vulnerable.over(player);
        going.phase = FAILING;
        going.phaseAt = now;
        going.until = now + FAIL_TICKS;
        int[] last = LAST_FRENZY.get(player.getUUID());
        if (last != null) {
            last[1] = 2;
        }
        act(player, null, HappyActPayload.FAIL, FAIL_TICKS, 0);
        sound(player, ModSounds.MISS.value(), 1, 0.8F);
    }

    // ---------------------------------------------------------------- meanwhile

    /**
     * Nothing hurts OMORI in its SPRINT's dash, in its TRICKSHOT, nor as it drives its FRENZY's target on and cuts it its
     * last (its slip's own hurt is its own).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null || going.ownHurt) {
            return;
        }
        boolean unhurt = switch (going.what) {
            case SPRINT -> player.server.getTickCount() < going.dashUntil;
            case TRICKSHOT -> true;
            case FRENZY -> going.phase == PUSHING || going.phase == FINISHING;
            default -> false;
        };
        if (unhurt) {
            event.setCanceled(true);
        }
    }

    /** Whom its knife is in, kept where it is, and whom it drives on before it: nothing knocks them about meanwhile. */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.target == target && (going.phase == PUSHING || going.phase == STUCK && going.pin != null
                    && target.level().getServer() != null && target.level().getServer().getTickCount() >= going.phaseAt + PINNED_AFTER)) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going own = GOING.get(player.getUUID());
        if (own != null) {
            end(player, own, true);
        }
        // (Whoever was doing one of them to it: its target gone, as its tick sees.)
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GOING.clear();
        LAST_FRENZY.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: how much of its fastest that player's SPRINT is at (0 to 1), or -1 (none going on). */
    public static float sprintForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null || going.what != FollowUp.SPRINT ? -1 : going.charge;
    }

    /** For tests: that player's SPRINT at that much of its fastest now, as if it had run for it (false: none going on). */
    public static boolean chargeForTests(ServerPlayer player, float charge) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.what != FollowUp.SPRINT) {
            return false;
        }
        going.charge = charge;
        faster(player, SPRINT_FASTER * charge);
        reach(player, charge >= 1 ? 2 : 1);
        return true;
    }

    /** For tests: which of them is going on for that player, or null. */
    @Nullable
    public static FollowUp goingForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? null : going.what;
    }

    /** For tests: what moment of it that player's TRICKSHOT or FRENZY is at (-1: none going on). */
    public static int phaseForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? -1 : going.phase;
    }

    /** For tests: {how many marks of that player's last FRENZY were dealt as cuts, how it ended}, or null. */
    @Nullable
    public static int[] lastFrenzyForTests(ServerPlayer player) {
        int[] last = LAST_FRENZY.get(player.getUUID());
        return last == null ? null : last.clone();
    }

    /** For tests: one of them begun whatever its ENERGY bar says (if it has its follow-ups). */
    public static boolean beginForTests(ServerPlayer player, FollowUp what) {
        if (!FollowUps.unlocked(player) || going(player) || what != FollowUp.SPRINT && what != FollowUp.FRENZY) {
            return false;
        }
        begin(player, what);
        return true;
    }
}
