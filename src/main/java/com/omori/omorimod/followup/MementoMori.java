package com.omori.omorimod.followup;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.JuiceExhaustion;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.effect.Vulnerable;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.network.MementoActPayload;
import com.omori.omorimod.network.MementoStepPayload;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.stranger.StrangerFight;

import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriCombat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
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
 * MEMENTO MORI: the third follow-up of an OMORI that is SAD, DEPRESSED or MISERABLE ({@link FollowUp}; the user's: "para la
 * ultima skill de sad se llamara memento mori"), the server's side. Who has follow-ups, their ENERGY, whether one can be
 * used: {@link FollowUps}; its other two: {@link SadFollowUps}.
 * <ul>
 * <li>Used ({@link #begin}), OMORI sits down where it is, its knees drawn up, its arms round them, its head on them
 * (client/MementoClient), for {@link #HUDDLE_TICKS} ticks at most: kept where it is, what hurts it {@link #HUDDLE_TAKES} of
 * what it would be, nothing of its own to do (it hits nothing, uses nothing, its keys are its words': the user's
 * "reduciendo el daño entrante un 50% y bloqueando las acciones del jugador omori durante su duracion 20 segundos o hasta
 * que el jugador acabe el minijuego").</li>
 * <li>Meanwhile its player types {@link #PHRASES_EACH} of its words ({@link #PHRASES}: drawn here as it begins, no two
 * alike, told to its own client alone: client/MementoScreen shows each in OMORI's keys, one at a time). Each one typed
 * out ({@link #step}: its client says so; in their turn, none sooner than hands type): a stage sadder, as far as
 * MISERABLE, and seen on it by everyone ({@link MementoActPayload#PHRASE}: the shadow over its eyes, then over its face;
 * its aura bigger).</li>
 * <li>All of them typed, it gets up ({@link #primed}), and for {@link #PRIMED_TICKS} ticks (going about bowed, its head
 * hung, its arms let fall, dragging its feet: client/MementoMotion#trudge) whom its knife hits first is
 * whom it is done to ({@link #knifeLanded}, {@link #execute}): put level with its OMORI, wherever it was hit, in the air
 * or lower down ({@link #level}), cut down there, OMORI on it, its knife in both
 * hands: {@link #QUICK_STABS} stabs, quickly, and a last one, slower and far harder. All of it {@link #HARD} critical
 * knife hits' worth, its target's armor having its say once (as FINAL STRIKE's and TERMINATE's): {@link #CUT_SHARE} of it
 * the cut, {@link #QUICK_SHARE} each quick stab, the rest the last; none of them can MISS, each is shown and heard as the
 * critical hit it is worth ({@link OmoriDamageTypes#SKILL_MEMENTO}). Neither does anything meanwhile, nothing hurts OMORI,
 * and whom it is done to does not die of it before its last stab (what a blow could not take from it is that one's),
 * which leaves it JUICE EXHAUSTION for {@link #EXHAUSTION_TICKS} ticks (effect/JuiceExhaustion).</li>
 * <li>Its time up before all its words are typed: it gets up as it is, no sadder than its words made it, nothing kept.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MementoMori {

    /** Its words (the user's, as they are typed: letters alone; what is between them is not a key). */
    public static final String[] PHRASES = {
            "i really miss you",
            "i love you",
            "the sun shine brighter when she was here",
            "you are sick",
            "you say you care but you are a liar",
            "people like you dont deserve to live",
            "dont be afraid its not as scary as you think",
            "everything is going to be okay",
            "maybe one day",
            "close your eyes",
            "they will abandon you like you did them",
            "all you do is make things worse"};
    /** How many of them one use of it asks for, each another (five at first; the user's, later: "el minujuego tendra ahora 3 frases en vez de 5"). */
    public static final int PHRASES_EACH = 3;
    /** Sat down for this long at most (ticks: the user's twenty seconds); a word of its client's that it has typed one out is still taken this long after. */
    public static final int HUDDLE_TICKS = 400, HUDDLE_GRACE = 8;
    /** Sat down, what hurts it is this much of what it would be. */
    public static final float HUDDLE_TAKES = 0.5F;
    /** No hands type faster than this many letters a tick (what is said sooner is not taken). */
    private static final float LETTERS_A_TICK = 1.5F;
    /** Up again with all its words typed: whom its knife hits first within this long (ticks: the user's sixty seconds). */
    public static final int PRIMED_TICKS = 1200;
    /** What it deals in all: this many critical knife hits' worth. */
    public static final float HARD = 10;
    /** How many quick stabs before its last one (the user's six stabs: five and that one). */
    public static final int QUICK_STABS = 5;
    /** The cut that puts its target down: its share of all it deals; each quick stab's; its last stab's: the rest. */
    public static final float CUT_SHARE = 0.08F, QUICK_SHARE = 0.08F;
    /**
     * When each falls (ticks after the knife hit that sets it off): the cut that puts its target down; its first quick stab
     * and how long from one to the next; its last stab; how long all of it lasts.
     */
    public static final int EXEC_CUT = 7, EXEC_FIRST_STAB = 21, EXEC_STAB_EVERY = 4, EXEC_LAST = 55, EXEC_TICKS = 81;
    /** A player it is done to lies there until its last stab, and is this long about it all, getting up again (ticks). */
    public static final int PINNED_TICKS = EXEC_LAST + 40;
    /** How near its target OMORI cuts it down from (blocks between the two: its own client takes it there). */
    public static final double EXEC_NEAR = 0.6;
    /**
     * An OMORI in the air as its knife hits (it jumped at it) is as good as on the ground it is coming down to, if that is
     * no further under it than this (blocks: more than a jump is high); further than that, it is at the height it is at.
     */
    public static final double COMES_DOWN = 2;
    /** A player with a client of its own is put at its OMORI's height as it begins only if it is further from it than this (blocks). */
    private static final double LEVEL_SLACK = 0.05;
    /** Its last stab leaves whom it is done to JUICE EXHAUSTION for this long (ticks: the user's sixty seconds). */
    public static final int EXHAUSTION_TICKS = 1200;

    /** What of it is going on. */
    private static final int HUDDLED = 0, PRIMED = 1, EXECUTING = 2;

    /** One going on: whose is the key of {@link #GOING}. */
    private static final class Going {
        int phase = HUDDLED;
        long phaseAt, until;
        /** Its words (which of {@link #PHRASES}, in their turn), how many of them are typed out, and when the last one was. */
        final int[] phrases = new int[PHRASES_EACH];
        int done;
        long doneAt;
        /** Itself kept where it sat down; whom it is done to, kept where it is too; whether that one's mind was put off; whether it has been let go of (its last stab fallen). */
        @Nullable
        Pin self, pin;
        @Nullable
        LivingEntity target;
        boolean mindOff, letGo;
        /** A player it is done to: until when it is down (the server's ticks). */
        long downUntil;
        /** All it deals, its target's armor had its say; what its blows so far could not take from one not to die yet; whether its last stab is falling now. */
        float total, carry;
        boolean last;

        Going(long now) {
            phaseAt = doneAt = now;
            until = now + HUDDLE_TICKS;
        }
    }

    /** Server thread only. */
    private static final Map<UUID, Going> GOING = new HashMap<>();
    /**
     * For tests: that player's last one: {how many of its words were typed out, all it was to deal, how many of its blows
     * fell, how it ended: 0 not yet, 1 its last stab fell, 2 its time up sat down, 3 nobody hit in time, 4 cut short}.
     */
    private static final Map<UUID, float[]> LAST = new HashMap<>();

    private MementoMori() {
    }

    // ---------------------------------------------------------------- for FollowUps

    /** Whether it is going on for that player (no other follow-up meanwhile). */
    static boolean going(Player player) {
        return GOING.containsKey(player.getUUID());
    }

    /** To be shown as ready under its ENERGY bar (all its words typed, until its knife hits someone), or null. */
    @Nullable
    static FollowUp shown(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going != null && going.phase == PRIMED ? FollowUp.MEMENTO_MORI : null;
    }

    /** ...and how long it has left (ticks; 0: nothing to count). */
    static int shownLeft(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null || going.phase != PRIMED ? 0 : (int) Math.max(1, going.until - player.server.getTickCount());
    }

    /**
     * Whether that player can do nothing of its own now for it: its OMORI sat down, or in what it ends in; or the one that
     * is done to, until it is up again.
     */
    static boolean held(Player player) {
        Going own = GOING.get(player.getUUID());
        if (own != null && own.phase != PRIMED) {
            return true;
        }
        if (GOING.isEmpty()) {
            return false;
        }
        long now = player.level().getServer() == null ? 0 : player.level().getServer().getTickCount();
        for (Going going : GOING.values()) {
            if (going.target == player && going.phase == EXECUTING && now < going.downUntil) {
                return true;
            }
        }
        return false;
    }

    /** Whether that player is sat down with its words (its hands hit nothing and use nothing). */
    public static boolean huddled(Player player) {
        Going own = GOING.get(player.getUUID());
        return own != null && own.phase == HUDDLED;
    }

    // ---------------------------------------------------------------- bits

    private static void act(Entity who, @Nullable Entity target, int act, int ticks, int data) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who, new MementoActPayload(who.getId(), target == null ? -1 : target.getId(), act, ticks, data));
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** One of OMORI's own sounds by its name (sounds.json). */
    private static void sound(Entity at, String name, float volume, float pitch) {
        sound(at, TheAbyss.sound(name), volume, pitch);
    }

    private static boolean both(ServerPlayer caster, LivingEntity target) {
        return SkillEffects.stillThere(target) && caster.isAlive() && !caster.isRemoved() && target.level() == caster.level();
    }

    /** How many letters one of its words has (what is between them is not typed). */
    public static int letters(String phrase) {
        int count = 0;
        for (int i = 0; i < phrase.length(); i++) {
            count += Character.isLetter(phrase.charAt(i)) ? 1 : 0;
        }
        return count;
    }

    /** Its words for one use of it, each in four bits of that number (the first in its lowest). */
    private static int packed(int[] phrases) {
        int packed = 0;
        for (int i = 0; i < phrases.length; i++) {
            packed |= phrases[i] << 4 * i;
        }
        return packed;
    }

    // ---------------------------------------------------------------- how whom it is done to lies (the same for all who see it)

    /** How far along one put down on its back its chest is from its feet (of its height); how far before OMORI's hips its knife goes in, on it (blocks: client/MementoMotion's). */
    public static final float CHEST_ALONG = 0.62F;
    public static final double STAB_REACH = 13 / 16.0;

    /**
     * How whom it is done to is put down by its cut: 0 by its own motion (a player: client/MementoMotion lays it on its
     * back), 1 over on its back, away from OMORI (what is taller than wide), 2 over on its side (what is not).
     */
    public static int lies(LivingEntity target) {
        return target instanceof Player ? 0 : target.getBbHeight() >= target.getBbWidth() * 1.5F ? 1 : 2;
    }

    /** Which way whom it is done to is from its OMORI, along the ground (the way it goes down); right on it: the way OMORI looks. */
    public static Vec3 away(Entity omori, Entity target) {
        Vec3 to = target.position().subtract(omori.position()).multiply(1, 0, 1);
        return to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, omori.getYRot()) : to.normalize();
    }

    /** Where OMORI's knife goes into whom it is done to, put down as it is: its chest, as it lies (on its side: its middle). */
    public static Vec3 wound(Entity omori, LivingEntity target) {
        if (lies(target) == 2) {
            return target.position().add(0, target.getBbWidth() * 0.4, 0);
        }
        return target.position().add(away(omori, target).scale(target.getBbHeight() * CHEST_ALONG)).add(0, Math.min(0.3, target.getBbWidth() * 0.4), 0);
    }

    /** How far forward of where it stands OMORI is on whom it is done to (blocks): on its knees over it, that one's chest {@link #STAB_REACH} before its hips. */
    public static double astride(Entity omori, LivingEntity target) {
        double apart = target.position().subtract(omori.position()).multiply(1, 0, 1).length();
        return Math.max(0, apart + (lies(target) == 2 ? 0 : target.getBbHeight() * CHEST_ALONG) - STAB_REACH);
    }

    // ---------------------------------------------------------------- whom it is done to, level with its OMORI

    /**
     * The height its OMORI is at for what it ends in: where it stands; in the air as its knife hits and coming down (it
     * jumped at it), the ground it is coming down to, if that is within {@link #COMES_DOWN} under it (where it will be by
     * its cut: whom it is done to is not lifted to where it only passes); else where it is (one that flies, swims or
     * climbs; one falling a long way: followed down).
     */
    public static double stands(Player omori) {
        if (omori.onGround() || omori.getAbilities().flying || omori.isFallFlying() || omori.isInWater() || omori.isInLava() || omori.onClimbable() || omori.isPassenger()) {
            return omori.getY();
        }
        Vec3 falls = Entity.collideBoundingBox(omori, new Vec3(0, -COMES_DOWN, 0), omori.getBoundingBox(), omori.level(), List.of());
        return falls.y > -COMES_DOWN + 1e-4 ? omori.getY() + falls.y : omori.getY();
    }

    /**
     * The height nearest {@code level} that one can be put at from where it is, straight up or down: as far as nothing is
     * in its way (the ground it stands on, when that is higher than {@code level}; what is over its head, lower).
     */
    public static double reach(Entity who, double level) {
        double by = level - who.getY();
        if (Math.abs(by) < 1e-4) {
            return who.getY();
        }
        return who.getY() + Entity.collideBoundingBox(who, new Vec3(0, by, 0), who.getBoundingBox(), who.level(), List.of()).y;
    }

    /**
     * Whom it is done to, level with its OMORI (the user's: "que la animacion de memento mori nivele al objetivo a la altura
     * de omori al entrar en animacion"): its feet at the height its OMORI's are at ({@link #stands}), as near that as there
     * is room for it ({@link #reach}), and kept there ({@link Pin#level}): hit in the air (one that flies, or was jumping,
     * or thrown up), it is brought down to it; lower than its OMORI, up to it, though nothing is under it there. From the
     * moment its knife hits ({@code first}) and tick by tick after, for as long as it is held: its OMORI come down from a
     * jump, or gone up a step on its way to it, it is level with it still. Not one that rides something: that is where
     * what it rides has it.
     */
    private static void level(ServerPlayer omori, Going going, boolean first) {
        LivingEntity target = going.target;
        Pin pin = going.pin;
        if (target == null || pin == null || levelOffForTests || target.isPassenger() || target.level() != omori.level() || !SkillEffects.stillThere(target)) {
            return;
        }
        double y = reach(target, stands(omori));
        pin.level(y);
        if (first && target instanceof ServerPlayer other && Pin.ownClient(other) && Math.abs(y - other.getY()) > LEVEL_SLACK) {
            // (One with a client of its own: put there at once; its client keeps it there, in the air too: client/MementoClient.)
            other.teleportTo(other.getX(), y, other.getZ());
        }
    }

    /** Blood and JUICE out of where OMORI's knife goes into that one, every way: so many drops, thrown so fast. */
    private static void spill(Entity omori, LivingEntity from, int drops, double fast) {
        if (from.level() instanceof ServerLevel level) {
            Vec3 at = wound(omori, from);
            level.sendParticles(ModParticles.blood(from), at.x, at.y + 0.1, at.z, drops, 0.14, 0.08, 0.14, fast);
            level.sendParticles(ModParticles.JUICE.get(), at.x, at.y + 0.1, at.z, Math.max(1, drops / 3), 0.14, 0.08, 0.14, fast * 0.8);
        }
    }

    // ---------------------------------------------------------------- beginning and ending

    /**
     * Chosen on its wheel by one that can use it now (FollowUps#choose: it has it, its ENERGY bar is up with ENERGY
     * enough): its ENERGY taken, its words drawn, and it sits down.
     */
    static void begin(ServerPlayer player) {
        long now = player.server.getTickCount();
        OmoriBattle.spendEnergy(player, FollowUp.MEMENTO_MORI.energy(player));
        Going going = new Going(now);
        // Its words: so many of them, no two alike, in the turn they are drawn in.
        RandomSource random = player.getRandom();
        int[] all = new int[PHRASES.length];
        for (int i = 0; i < all.length; i++) {
            all[i] = i;
        }
        for (int i = 0; i < PHRASES_EACH; i++) {
            int pick = i + random.nextInt(all.length - i), swap = all[i];
            all[i] = all[pick];
            all[pick] = swap;
            going.phrases[i] = all[i];
        }
        going.self = new Pin(player, now);
        GOING.put(player.getUUID(), going);
        LAST.put(player.getUUID(), new float[]{0, 0, 0, 0});
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        // (Its words are its own client's alone: everyone else is told it sits down, no more.)
        PacketDistributor.sendToPlayersTrackingEntity(player, new MementoActPayload(player.getId(), -1, MementoActPayload.HUDDLE, HUDDLE_TICKS, 0));
        PacketDistributor.sendToPlayer(player, new MementoActPayload(player.getId(), -1, MementoActPayload.HUDDLE, HUDDLE_TICKS, packed(going.phrases)));
        sound(player, ModSounds.EMOTION_SAD.value(), 0.8F, 0.7F);
        sound(player, "sad.guard", 0.7F, 0.7F);
        FollowUps.sync(player);
    }

    /** Over: whoever it held let go of; {@code told}: everyone told it is (its time up, or cut short). */
    private static void end(ServerPlayer player, Going going, boolean told) {
        if (GOING.get(player.getUUID()) == going) {
            GOING.remove(player.getUUID());
        }
        going.self = null;
        // (Whatever of its hits was one hit to VULNERABLE: over, if its last one did not say so.)
        Vulnerable.over(player);
        release(going, told);
        if (told) {
            act(player, null, MementoActPayload.NONE, 0, 0);
        }
        if (!player.isRemoved() && player.connection != null) {
            FollowUps.sync(player);
        }
    }

    /** Whether a follow-up has {@code target} now. */
    public static boolean on(LivingEntity target) {
        return GOING.values().stream().anyMatch(going -> going.target == target);
    }

    /** Every follow-up that has {@code target} is cut short (stranger/StrangerCocoon, its vines bursting). */
    public static void interrupt(ServerPlayer target) {
        for (Map.Entry<UUID, Going> one : List.copyOf(GOING.entrySet())) {
            ServerPlayer player = target.server.getPlayerList().getPlayer(one.getKey());
            if (one.getValue().target == target && player != null) {
                ended(player, 4);
                end(player, one.getValue(), true);
            }
        }
    }

    /** Whoever it held let go of: its mind back on; a player told so ({@code told}: its own lying there ends there). */
    private static void release(Going going, boolean told) {
        LivingEntity target = going.target;
        going.pin = null;
        if (target == null) {
            return;
        }
        if (going.mindOff && target instanceof Mob mob) {
            mob.setNoAi(false);
            going.mindOff = false;
        }
        if (told && !going.letGo && target instanceof ServerPlayer other && !other.isRemoved()) {
            going.downUntil = 0;
            act(other, null, MementoActPayload.NONE, 0, 0);
            FollowUps.sync(other);
        }
        going.letGo = true;
    }

    private static void ended(ServerPlayer player, int how) {
        float[] last = LAST.get(player.getUUID());
        if (last != null && last[3] == 0) {
            last[3] = how;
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
            ended(player, 4);
            end(player, going, true);
            return;
        }
        switch (going.phase) {
            case HUDDLED -> {
                // (Its time up; a moment more for what its client may have said as it was.)
                if (now >= going.until + HUDDLE_GRACE) {
                    ended(player, 2);
                    sound(player, ModSounds.MISS.value(), 0.6F, 0.6F);
                    end(player, going, true);
                }
            }
            case PRIMED -> {
                if (now >= going.until) {
                    // Nobody hit in time: nothing kept.
                    ended(player, 3);
                    sound(player, ModSounds.MISS.value(), 0.7F, 0.7F);
                    end(player, going, true);
                }
            }
            default -> {
                LivingEntity target = going.target;
                // (Whom it is done to gone before its last stab: nothing left to stab. After it: its motion to its end all the same.)
                if (now >= going.until || !going.letGo && (target == null || !SkillEffects.stillThere(target) || target.level() != player.level())) {
                    if (now < going.until) {
                        ended(player, 4);
                    }
                    end(player, going, now < going.until);
                }
            }
        }
    }

    /**
     * Whoever is kept where it is (OMORI sat down; whom it is done to, level with its OMORI: {@link #level}): as each tick
     * begins and once it is done ({@link Pin}).
     */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        keepAll(event.getServer());
    }

    @SubscribeEvent
    public static void onServerTickBegins(ServerTickEvent.Pre event) {
        keepAll(event.getServer());
    }

    private static void keepAll(MinecraftServer server) {
        if (GOING.isEmpty()) {
            return;
        }
        long now = server.getTickCount();
        for (Map.Entry<UUID, Going> entry : GOING.entrySet()) {
            Going going = entry.getValue();
            if (going.self != null && going.phase == HUDDLED) {
                going.self.keep(now);
            }
            if (going.pin != null && !going.letGo) {
                ServerPlayer omori = going.phase == EXECUTING ? server.getPlayerList().getPlayer(entry.getKey()) : null;
                if (omori != null) {
                    level(omori, going, false);
                }
                going.pin.keep(now);
            }
        }
    }

    // ---------------------------------------------------------------- its words

    /**
     * What its own client says its player has done sat down (network/MementoStepPayload): one of its words typed out
     * ({@code data}: which, in their turn: each once, none sooner than hands type it).
     */
    public static void step(ServerPlayer player, int step, int data) {
        Going going = GOING.get(player.getUUID());
        if (going == null || step != MementoStepPayload.PHRASE || going.phase != HUDDLED || data != going.done || going.done >= PHRASES_EACH) {
            return;
        }
        long now = player.server.getTickCount();
        if (now - going.doneAt < letters(PHRASES[going.phrases[going.done]]) / LETTERS_A_TICK) {
            return;
        }
        typed(player, going);
    }

    /** One more of its words typed out: a stage sadder, as far as MISERABLE; seen on it; the last of them: it gets up. */
    private static void typed(ServerPlayer player, Going going) {
        going.done++;
        going.doneAt = player.server.getTickCount();
        float[] last = LAST.get(player.getUUID());
        if (last != null) {
            last[0] = going.done;
        }
        Emotion feels = EmotionUtil.get(player);
        Emotion next = feels == Emotion.SAD ? Emotion.DEPRESSED : feels == Emotion.DEPRESSED ? Emotion.MISERABLE : null;
        if (next != null) {
            EmotionUtil.setAndSync(player, next);
        } else {
            sound(player, ModSounds.EMOTION_SAD_2.value(), 0.7F, 0.85F - 0.05F * going.done);
        }
        act(player, null, MementoActPayload.PHRASE, 0, going.done);
        if (going.done >= PHRASES_EACH) {
            primed(player, going);
        }
    }

    /** All its words typed: up again, and whom its knife hits first within its time is whom it is done to. */
    private static void primed(ServerPlayer player, Going going) {
        long now = player.server.getTickCount();
        going.phase = PRIMED;
        going.phaseAt = now;
        going.until = now + PRIMED_TICKS;
        going.self = null;
        act(player, null, MementoActPayload.PRIMED, PRIMED_TICKS, going.done);
        sound(player, "angry.shine", 0.8F, 0.55F);
        sound(player, ModSounds.EMOTION_SAD_2.value(), 0.9F, 0.6F);
        FollowUps.sync(player);
    }

    // ---------------------------------------------------------------- what it ends in

    /**
     * Its OMORI's knife hit landed on someone (FollowUps#onKnifeHit): all its words typed and its time not up, that one is
     * whom it is done to ({@link #execute}). Whether it was.
     */
    static boolean knifeLanded(ServerPlayer player, LivingEntity target) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.phase != PRIMED || !FollowUps.foe(player, target) || !both(player, target)) {
            return false;
        }
        execute(player, going, target);
        return true;
    }

    /**
     * What it ends in, on whom its knife just hit: neither of them moving or doing anything meanwhile (a mob's mind off; a
     * player's client holds it, lying there), nothing hurting OMORI. All it deals is reckoned now: {@link #HARD} critical
     * knife hits' worth (each a knife hit {@link OmoriCombat#CRIT_MULTIPLIER} times over and {@link OmoriCombat#CRIT_BONUS}
     * more, as a critical hit is), its target's armor having its say once.
     */
    private static void execute(ServerPlayer player, Going going, LivingEntity target) {
        long now = player.server.getTickCount();
        going.phase = EXECUTING;
        going.phaseAt = now;
        going.until = now + EXEC_TICKS;
        going.target = target;
        going.letGo = false;
        going.carry = 0;
        going.total = SkillEffects.afterArmorOf(player, target, HARD * (AsItComes.hit(player, target) * OmoriCombat.CRIT_MULTIPLIER + OmoriCombat.critBonus(player, target)));
        OneShotGuard.begins(player, target, true);
        // (STRANGER may cover itself before its stabs: stranger/StrangerCocoon.)
        StrangerFight.threatened(player, target, SkillEffects.expected(player, target, going.total, OmoriDamageTypes.SKILL_MEMENTO), EXEC_LAST);
        float[] last = LAST.get(player.getUUID());
        if (last != null) {
            last[1] = going.total;
        }
        if (target instanceof Mob mob && !mob.isNoAi()) {
            mob.setNoAi(true);
            going.mindOff = true;
        } else if (target instanceof ServerPlayer other) {
            FollowUps.putAway(other);
            going.downUntil = now + PINNED_TICKS;
            act(other, player, MementoActPayload.PINNED, PINNED_TICKS, 0);
            FollowUps.sync(other);
        }
        target.setDeltaMovement(Vec3.ZERO);
        going.pin = new Pin(target, now);
        // (Level with its OMORI from the first: put there now, not a tick on.)
        level(player, going, true);
        going.pin.keep(now);
        player.resetAttackStrengthTicker();
        act(player, target, MementoActPayload.EXECUTE, EXEC_TICKS, 0);
        // (The knife hit that set it off and all its blows: one hit to VULNERABLE, over with its last stab.)
        Vulnerable.oneUse(player, EXEC_LAST);
        SkillEffects.later(EXEC_CUT, () -> blow(player, going, CUT_SHARE, 0));
        for (int i = 0; i < QUICK_STABS; i++) {
            int nth = i + 1;
            SkillEffects.later(EXEC_FIRST_STAB + i * EXEC_STAB_EVERY, () -> blow(player, going, QUICK_SHARE, nth));
        }
        SkillEffects.later(EXEC_LAST, () -> lastStab(player, going));
        FollowUps.sync(player);
    }

    /** One of its blows before its last: the cut that puts its target down ({@code which} 0), a quick stab (1 on): that share of all it deals. */
    private static void blow(ServerPlayer player, Going going, float share, int which) {
        LivingEntity target = going.target;
        if (GOING.get(player.getUUID()) != going || target == null || !both(player, target)) {
            return;
        }
        float[] last = LAST.get(player.getUUID());
        if (last != null) {
            last[2]++;
        }
        OneShotGuard.blow(player, target, false, () -> target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_MEMENTO), going.total * share));
        if (which == 0) {
            sound(target, "sad.cut", 1, 0.8F);
            ModSounds.playAt(target, ModSounds.KNIFE_HIT);
            // (Still on its feet as it is cut: out of its chest as it stands.)
            if (target.level() instanceof ServerLevel level) {
                level.sendParticles(ModParticles.blood(target), target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 12, target.getBbWidth() * 0.25, 0.1,
                        target.getBbWidth() * 0.25, 0.16);
            }
        } else {
            sound(target, "sad.stab", 0.9F, 0.85F + 0.06F * which);
            sound(target, "angry.crunch", 0.5F, 0.8F + 0.05F * which);
            spill(player, target, 9, 0.2);
        }
    }

    /**
     * Its last stab: the rest of all it deals, and what its blows before could not take from whom it is done to; that one
     * let go of (a mob's mind back on), and left JUICE EXHAUSTION if it lives.
     */
    private static void lastStab(ServerPlayer player, Going going) {
        LivingEntity target = going.target;
        if (GOING.get(player.getUUID()) != going || target == null) {
            return;
        }
        ended(player, 1);
        float[] last = LAST.get(player.getUUID());
        if (last != null) {
            last[2]++;
        }
        if (going.mindOff && target instanceof Mob mob) {
            mob.setNoAi(false);
            going.mindOff = false;
        }
        going.pin = null;
        if (!both(player, target)) {
            going.letGo = true;
            return;
        }
        going.last = true;
        OneShotGuard.blow(player, target, true, () -> target.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_MEMENTO),
                going.total * (1 - CUT_SHARE - QUICK_STABS * QUICK_SHARE) + going.carry));
        going.last = false;
        going.letGo = true;
        Vulnerable.over(player);
        sound(target, "sad.stab_dry", 1, 0.7F);
        sound(target, "angry.pierce", 1, 0.6F);
        sound(target, "angry.rip", 0.8F, 0.55F);
        spill(player, target, 46, 0.34);
        if (target.level() instanceof ServerLevel level) {
            Vec3 at = wound(player, target);
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.2, at.z, 26, 0.3, 0.15, 0.3, 0.9);
            // (Through it and into what it lies on: that thrown up about it too.)
            BlockPos under = BlockPos.containing(at.x, target.getY() - 0.2, at.z);
            BlockState ground = level.getBlockState(under);
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, target.getY() + 0.1, at.z, 34, 0.5, 0.05, 0.5, 0.12);
            }
        }
        PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
        if (SkillEffects.stillThere(target)) {
            JuiceExhaustion.give(target, EXHAUSTION_TICKS, player);
        }
    }

    // ---------------------------------------------------------------- meanwhile

    /** Nothing hurts OMORI in what it ends in; sat down, what does is {@link #HUDDLE_TAKES} of what it would be. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        if (going.phase == EXECUTING) {
            event.setCanceled(true);
        } else if (going.phase == HUDDLED && !event.getSource().is(OmoriDamageTypes.EXACT)) {
            // (But what is dealt as an exact amount, a glitch's: nothing changes that.)
            event.setAmount(event.getAmount() * HUDDLE_TAKES);
        }
    }

    /**
     * Whom it is done to does not die of it before its last stab: a blow before that takes no more from it than leaves it
     * its last of its HEART (shown as what it was all the same: stats/OmoriCombat#showAs), and what it could not take is its
     * last stab's.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.target == target && going.phase == EXECUTING && !going.letGo && !going.last) {
                float most = Math.max(0, target.getHealth() + target.getAbsorptionAmount() - 1);
                if (event.getNewDamage() > most) {
                    // (Its last stab is half as much again too on one VULNERABLE: what is kept for it, as it was before that.)
                    float kept = event.getNewDamage() - most;
                    going.carry += Vulnerable.has(target, event.getSource().getEntity()) ? kept / ModEffects.VULNERABLE_HIT : kept;
                    OmoriCombat.showAs(target, event.getNewDamage());
                    event.setNewDamage(most);
                }
                return;
            }
        }
    }

    /** Whom it is done to: nothing knocks it about (it lies where it was cut down). */
    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || GOING.isEmpty()) {
            return;
        }
        for (Going going : GOING.values()) {
            if (going.target == target && going.phase == EXECUTING && (!going.letGo || going.last)
                    || going.phase == HUDDLED && target instanceof ServerPlayer player && GOING.get(player.getUUID()) == going) {
                event.setCanceled(true);
                return;
            }
        }
    }

    /** Sat down it hits nothing. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide && huddled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** ...and uses nothing, nor digs. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && huddled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && huddled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && huddled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide && huddled(event.getEntity())) {
            event.setCanceled(true);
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
        // (Whoever was doing it to it: its target gone, as its tick sees.)
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GOING.clear();
        LAST.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: whom it is done to left at the height it was hit at, as it was (to see what that did: OMORI under it, or over it). */
    public static boolean levelOffForTests;

    /** For tests: what moment of it that player's is at (0 sat down, 1 up with all its words typed, 2 what it ends in; -1: none going on). */
    public static int phaseForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? -1 : going.phase;
    }

    /** For tests: that player's words for this use of it (which of {@link #PHRASES}, in their turn), or null. */
    @Nullable
    public static int[] phrasesForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? null : going.phrases.clone();
    }

    /** For tests: how many of its words that player has typed out, or -1. */
    public static int doneForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? -1 : going.done;
    }

    /** For tests: its next word typed out now, whatever the time (false: not sat down with any left). */
    public static boolean typeForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.phase != HUDDLED || going.done >= PHRASES_EACH) {
            return false;
        }
        typed(player, going);
        return true;
    }

    /** For tests: that player's time as good as up (sat down: its twenty seconds; up with its words typed: its sixty). */
    public static boolean expireForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.phase == EXECUTING) {
            return false;
        }
        // (Never further off than it was: asked again each tick, it is not put off each time.)
        going.until = Math.min(going.until, player.server.getTickCount() + (going.phase == HUDDLED ? -HUDDLE_GRACE : 0) + 2);
        return true;
    }

    /** For tests: that player's last one ({@link #LAST}), or null. */
    @Nullable
    public static float[] lastForTests(ServerPlayer player) {
        float[] last = LAST.get(player.getUUID());
        return last == null ? null : last.clone();
    }

    /** For tests: it begins now, whatever its bar says, if it has its follow-ups and nothing else is going on. */
    public static boolean beginForTests(ServerPlayer player) {
        if (!FollowUps.unlocked(player) || going(player) || SadFollowUps.going(player)) {
            return false;
        }
        begin(player);
        return true;
    }
}
