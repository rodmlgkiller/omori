package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.skill.SkillSight;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * ABBI (OMORI's), the wisest of the three great creatures, down at the bottom of THE ABYSS, in OMORI's own picture of
 * her fought (client/AbbiRenderer), lying across her lair from wall to wall: a wall herself, nobody gets past her (the
 * user's; an unseen wall in front of her, AbyssBuilder.barrier), her tentacles rising in front of her. Asleep, unseen in
 * the dark of her lair, until someone comes near (whatever it plays as, but watching: what can't be hurt isn't, the rest
 * is the same); then the dark goes, she wakes (OMORI's se_evil9) without a word, a wall of her TENTACLES up behind
 * whoever woke her from wall to wall (the user's: nobody gets out till it is over; AbyssBuilder.cage), and fights (her
 * bar over the screen as the fears', a hard fight for one OMORI of level 43: AbyssFoeKind), with four TENTACLES of hers
 * (AbbiTentacle), on her own turns as OMORI's AI picks:
 * <ul>
 * <li>REVIVE TENTACLES ("focuses her HEART"): one beaten rises again (fewer than four up: seven times in ten);</li>
 * <li>ATTACK ORDER ("stretches her tentacles", not alone: a third of the time; animation 188 over each): she and they
 * ANGRY, hitting harder;</li>
 * <li>ATTACK: OMORI's animation 144 over someone, striking on its eleventh frame (got far enough away by then:
 * missed).</li>
 * </ul>
 * And, the user's (a fight to move about in, not OMORI's turns):
 * <ul>
 * <li>her body is hit where whoever hits her looks (OMORI's skills too: she is aimed at wherever of her is before its
 * eyes, seen through her own unseen wall, SkillSight): one of its three parts across her lair. A part hit enough, she
 * crosses two TENTACLES in front of it (a guard: AbbiTentacle.Role.GUARD); what would hit her there hits them, till they
 * are broken (nothing of that reaches her: the user's; that part is only not guarded again for a while) or drawn back;
 * no more than two parts guarded at once (a third: the oldest guard goes), so there is always somewhere else to hit
 * her;</li>
 * <li>SEIZE: a TENTACLE up out of the floor in front of someone (AbbiTentacle.Role.GRABBER), which grabs whoever has not
 * got away from it, coils round it, holds it there and squeezes till it is broken or lets go;</li>
 * <li>ERUPT: the floor goes dark in a row from wall to wall where someone stands, all but a gap in it; a moment later
 * TENTACLES burst up all along it: whoever is still on the row, not in its gap, is hit and thrown up (ANGRY or half
 * beaten: a second row straight after, where that one is by then);</li>
 * <li>LUNGE: spots of the floor round someone light up, one after another (a few, a while apart; or many, in a burst);
 * out of each, a moment later, a TENTACLE shoots slanting at where that one stood as it lit, and is back under the floor
 * at once, hit or missed: whoever is in its way is hit and shoved.</li>
 * </ul>
 * Half beaten: "Ngh...". Someone beaten by her: "Goodbye...". Her HEART gone she doesn't die (her tentacles do): she begs
 * whoever beat her for forgiveness (its scene: "abbi_beaten:<her id>", WhiteSpaceSceneScreen), and those who fought her
 * get what she gave in OMORI. Forgiven (TheAbyss.Abbi.SPARED): she stays, thankful, her tentacles across HEADSPACE to
 * give OMORI and its friends her offerings (not yet: the tentacles are to come); talked to, she has forgotten the truth.
 * Not forgiven (TheAbyss.Abbi.GONE): she fades away without a sound, her lair silent from then on, her EYE left where she
 * was (AbyssFigure.Who.EYE: taken, the CHARM); her ladder leads straight back to the ENTRANCE; nothing in the way any more
 * where she lay. /abyss abbi revive (TheAbyss.revive): however she was left, she is as before she was ever fought.
 */
public class AbbiEntity extends OmoriFoe implements SkillSight {

    public enum State {
        ASLEEP, WAKING, FIGHT, BEATEN, SPARED, DYING
    }

    public enum Act {
        NONE, ATTACK, REVIVE, ORDER, SEIZE, ERUPT, LUNGE
    }

    /** One of her LUNGE's TENTACLES: where it comes out of the floor, where it shoots at, when its spot lit up (the world's time). */
    public record Lunge(Vec3 from, Vec3 at, int lit) {
        /** Where its tip gets to: past where it was aimed. */
        public Vec3 end() {
            return at.add(at.subtract(from).normalize().scale(LUNGE_PAST));
        }
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_AT = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT_AT = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.VECTOR3);
    /** Her ERUPT's second row (x; nothing; its gap's z), x = 0: none. */
    private static final EntityDataAccessor<Vector3f> AIM_2 = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.BOOLEAN);
    /** Her wall of TENTACLES: the world's time it rose (over 0), minus the time it began to sink (under 0), or 0: never up. */
    private static final EntityDataAccessor<Integer> CAGE = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    /** Her LUNGE's TENTACLES now ("L": each its six numbers and when it lit), for whoever sees them. */
    private static final EntityDataAccessor<CompoundTag> LUNGES = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.COMPOUND_TAG);

    /** Her picture's plane across her lair (x): she faces west, towards whoever comes down her ladder, from wall to wall. */
    public static final double FACE_X = AbyssLayout.ABBI_X;
    /** The unseen wall in front of her (its blocks' x): nobody gets past her. */
    public static final int BARRIER_X = (int) Math.floor(FACE_X) - 2;
    /**
     * Her wall of TENTACLES behind whoever fights her (its blocks' x, unseen and solid from floor to roof while it stands:
     * AbyssBuilder.cage; its TENTACLES are drawn: client/AbbiRenderer): a little behind where she is woken from; how long it
     * takes coming up and going back down (ticks).
     */
    public static final int CAGE_X = (int) Math.floor(FACE_X) - 24;
    public static final int CAGE_RISE = 10, CAGE_SINK = 24;
    /** How far a skill is aimed at her from (blocks). */
    private static final double SIGHT = 32;
    /** What of her is hit: so tall (blocks), from this far in front of her picture to this far behind it. */
    public static final double BODY_TALL = 8, BODY_FRONT = 0.7, BODY_BACK = 0.4;
    /** Her body's parts across her lair (north, middle, south): each hit, and guarded, on its own. */
    public static final int PARTS = 3;
    /**
     * Her guards: a part of her that has taken this share of her HEART since it was last guarded is guarded (two TENTACLES
     * crossed in front of it, AbbiTentacle.Role.GUARD), no more than so many parts at once. A guard broken: nothing of it
     * reaches her (the user's: "que abbi no reciba daño adicional al romperse los tentaculos que usa como escudo": no hurt
     * of hers for it, that part hit no harder after); that part is only not guarded again for a while (ticks).
     */
    public static final float GUARD_AFTER = 0.06F;
    public static final int MOST_GUARDS = 2, NO_GUARD = 20 * 12;
    /**
     * Her ERUPT: the floor dark along its row this long (ticks: the time to get off it, or into its gap), then TENTACLES
     * up all along it; a second row this long after the first; how long they stay up; how far to each side of the row
     * they reach, how wide its gap is (blocks); its share of a level 43 OMORI's HEART.
     */
    public static final int ERUPT_TELL = 24, ERUPT_AGAIN = 18, ERUPT_UP = 22;
    public static final double ERUPT_HALF = 1.2, ERUPT_GAP = 3.6;
    static final float ERUPT_SHARE = 0.2F;
    /**
     * Her LUNGE (the user's): each of its spots alight this long (ticks: the time to step away from where one stood as it
     * lit), then its TENTACLE out along its slant in LUNGE_OUT ticks (whoever is in its way then is hit), there
     * LUNGE_STAYS, back under the floor in LUNGE_BACK; how far from whoever it is after its spots light up (blocks: from,
     * to), how near its line one must be to be hit, how far past where it aimed its tip goes, how wide its spot glows; its
     * share of a level 43 OMORI's HEART; how many of them and how long apart (ticks: fewest, most, apart), one by one and
     * in a burst (ANGRY or half beaten: so many more).
     */
    public static final int LUNGE_TELL = 14, LUNGE_OUT = 3, LUNGE_STAYS = 4, LUNGE_BACK = 4;
    public static final double LUNGE_NEAR = 2.6, LUNGE_FAR = 4.6, LUNGE_HIT = 0.85, LUNGE_PAST = 1.2, LUNGE_SPOT = 0.95;
    static final float LUNGE_SHARE = 0.1F;
    static final int[] LUNGE_SLOW = {3, 4, 18}, LUNGE_BURST = {5, 6, 6};
    static final int LUNGE_MORE = 2;

    /** Waking (ticks: the dark in her lair going meanwhile); her turns (each so long, give or take); her ATTACK ORDER's while. */
    public static final int WAKE = 60, TURN = 80, TURN_SPREAD = 20, ORDER = 20 * 15, DIE = 70, REVIVE_AT = 20;
    /**
     * Her ATTACK: she shudders a moment (TELL, ticks), then OMORI's animation 144 over whoever she picked, striking on its
     * eleventh frame (ticks from its start); gone this far from where it was (blocks) by either, it missed. Its share of a level 43 OMORI's HEART (OMORI's would be a third: fairer
     * here, where she never waits her turn), ANGRY more.
     */
    public static final int TELL = 16, ATTACK_STRIKE = Math.round(11 * 4 / 3F), ATTACK_LASTS = 26;
    public static final double DODGE = 2.5;
    static final float ATTACK_SHARE = 0.15F, ANGRY_HIT = 1.2F;
    /** How high her eye is over her feet (on her picture: client/AbbiRenderer). */
    public static final double EYE = 4.5;
    /** Where her TENTACLES rise (x, z), in front of her. */
    public static final double[][] SLOTS = {{AbyssLayout.ABBI_X - 13, AbyssLayout.ABBI_Z - 4}, {AbyssLayout.ABBI_X - 13, AbyssLayout.ABBI_Z + 4},
            {AbyssLayout.ABBI_X - 7, AbyssLayout.ABBI_Z - 5}, {AbyssLayout.ABBI_X - 7, AbyssLayout.ABBI_Z + 5}};
    /** Nobody fighting her this long (ticks): she settles again, whole. */
    private static final int RESET_AFTER = 20 * 10;
    private static final String SPEAKER = "abyss." + OmoriMod.MOD_ID + ".abbi.name";

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable(SPEAKER), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_12);
    /** Those fighting her now; those who hit her or hers (to be given what she gives); those she has said goodbye to. */
    private final Set<UUID> fighters = new HashSet<>(), fought = new HashSet<>(), goodbye = new HashSet<>();
    @Nullable
    private UUID lastHit, decider, attacked;
    private int nobodySince = -1, nextTurn;
    private boolean halfSaid, rewarded;
    /** Each part of her body: what it has taken since it was last guarded; till when it is not guarded again. */
    private final float[] pain = new float[PARTS];
    private final int[] noGuardUntil = new int[PARTS];
    /** Whom her ERUPT is after (its second row goes where that one is by then). */
    @Nullable
    private UUID erupted;
    /** Her LUNGE: whom it is after, how many of its spots are still to light and how long apart, when the next does (her act's ticks). */
    @Nullable
    private UUID lunged;
    private int lungesLeft, lungeEvery, nextLunge;
    /** Its TENTACLES now (lit, shooting, going back), and those of them that have struck already. */
    private final List<Lunge> lunges = new ArrayList<>();
    private final Set<Lunge> struck = new HashSet<>();
    /** The last /abyss abbi revive she has answered (TheAbyss.revived; -1: just made, whatever it is). */
    private int revivedSeen = -1;

    public AbbiEntity(EntityType<? extends AbbiEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        bar.setVisible(false);
        xpReward = 0;
    }

    /** What of her is hit: across her lair from wall to wall, in front of her picture (not the square of her kind's size). */
    @Override
    protected AABB makeBoundingBox() {
        return new AABB(FACE_X - BODY_FRONT, getY(), AbyssLayout.LAIR_Z0, FACE_X + BODY_BACK, getY() + BODY_TALL, AbyssLayout.LAIR_Z1 + 1);
    }

    /** The part of her body (0 north .. PARTS - 1 south) at that z of her lair. */
    public static int partAt(double z) {
        double share = (z - AbyssLayout.LAIR_Z0) / (AbyssLayout.LAIR_Z1 + 1 - AbyssLayout.LAIR_Z0);
        return Math.max(0, Math.min(PARTS - 1, (int) Math.floor(share * PARTS)));
    }

    /** From where to where (z) that part of her body goes across her lair. */
    public static double[] partAcross(int part) {
        double wide = (AbyssLayout.LAIR_Z1 + 1 - AbyssLayout.LAIR_Z0) / (double) PARTS;
        return new double[]{AbyssLayout.LAIR_Z0 + wide * part, AbyssLayout.LAIR_Z0 + wide * (part + 1)};
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0);
        builder.define(STATE_AT, 0);
        builder.define(ACT, 0);
        builder.define(ACT_AT, 0);
        builder.define(AIM, new Vector3f());
        builder.define(AIM_2, new Vector3f());
        builder.define(ANGRY, false);
        builder.define(CAGE, 0);
        builder.define(LUNGES, new CompoundTag());
    }

    @Override
    public FoeKind foeKind() {
        return AbyssFoeKind.ABBI;
    }

    @Override
    protected void registerGoals() {
        // (She lies where she is; her turns are her own: tick.)
    }

    @Override
    protected void addAttackGoals() {
    }

    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    public boolean givesNothing() {
        // (What she gives, she gives beaten, not dying: beaten().)
        return true;
    }

    // ---------------------------------------------------------------- what she is, for her renderer and her TENTACLES

    /** The world's time (as an int: its differences stay right), what her timings are counted by. */
    private int now() {
        return (int) level().getGameTime();
    }

    public State state() {
        State[] all = State.values();
        return all[Math.floorMod(entityData.get(STATE), all.length)];
    }

    /** Ticks since her state began (the world's time: the same on the server and every client). */
    public int stateTicks() {
        return now() - entityData.get(STATE_AT);
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
        entityData.set(STATE_AT, now());
    }

    public Act act() {
        Act[] all = Act.values();
        return all[Math.floorMod(entityData.get(ACT), all.length)];
    }

    public int actTicks() {
        return now() - entityData.get(ACT_AT);
    }

    public Vec3 aim() {
        Vector3f v = entityData.get(AIM);
        return new Vec3(v.x(), v.y(), v.z());
    }

    /** Her ERUPT's second row (x, nothing, its gap's z), or null. */
    @Nullable
    public Vec3 secondRow() {
        Vector3f v = entityData.get(AIM_2);
        return v.x() == 0 ? null : new Vec3(v.x(), v.y(), v.z());
    }

    public boolean angry() {
        return entityData.get(ANGRY);
    }

    /**
     * How far up her wall of TENTACLES is (0: none, under the floor .. 1: standing), {@code partial} of a tick on: coming up
     * as she wakes, going back down once her fight is over.
     */
    public float cageUp(float partial) {
        int cage = entityData.get(CAGE);
        if (cage == 0) {
            return 0;
        }
        float since = now() - Math.abs(cage) + partial;
        return cage > 0 ? Math.max(0, Math.min(1, since / CAGE_RISE)) : 1 - Math.max(0, Math.min(1, since / CAGE_SINK));
    }

    /** Whether her wall of TENTACLES stands (nobody gets out). */
    public boolean caged() {
        return entityData.get(CAGE) > 0;
    }

    /** Her LUNGE's TENTACLES now (each: where it comes out of the floor, where it shoots at, when its spot lit up). */
    public List<Lunge> lunges() {
        if (!level().isClientSide) {
            return lunges;
        }
        CompoundTag tag = entityData.get(LUNGES);
        if (tag != lungesRead) {
            lungesRead = tag;
            lungesSeen = new ArrayList<>();
            net.minecraft.nbt.ListTag list = tag.getList("L", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag l = list.getCompound(i);
                lungesSeen.add(new Lunge(new Vec3(l.getDouble("x"), l.getDouble("y"), l.getDouble("z")),
                        new Vec3(l.getDouble("ax"), l.getDouble("ay"), l.getDouble("az")), l.getInt("t")));
            }
        }
        return lungesSeen;
    }

    /** (A client's: what it was last told of her LUNGE, read once.) */
    @Nullable
    private CompoundTag lungesRead;
    private List<Lunge> lungesSeen = List.of();

    /** Whoever sees her told of her LUNGE's TENTACLES as they are now. */
    private void tellLunges() {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (Lunge l : lunges) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("x", l.from().x);
            tag.putDouble("y", l.from().y);
            tag.putDouble("z", l.from().z);
            tag.putDouble("ax", l.at().x);
            tag.putDouble("ay", l.at().y);
            tag.putDouble("az", l.at().z);
            tag.putInt("t", l.lit());
            list.add(tag);
        }
        CompoundTag all = new CompoundTag();
        all.put("L", list);
        entityData.set(LUNGES, all);
    }

    private void act(Act act, Vec3 aim) {
        entityData.set(ACT, act.ordinal());
        entityData.set(ACT_AT, now());
        entityData.set(AIM, new Vector3f((float) aim.x, (float) aim.y, (float) aim.z));
    }

    /** Whether she is fighting (waking or awake). */
    public boolean fighting() {
        State s = state();
        return s == State.WAKING || s == State.FIGHT;
    }

    // ---------------------------------------------------------------- her lair

    /** Whether (that point) is in her lair. */
    public static boolean inLair(Vec3 p) {
        int fy = AbyssLayout.Floor.FINAL.y;
        return p.x >= AbyssLayout.LAIR_X0 && p.x <= AbyssLayout.LAIR_X1 + 1 && p.z >= AbyssLayout.LAIR_Z0 && p.z <= AbyssLayout.LAIR_Z1 + 1
                && p.y >= fy && p.y <= fy + AbyssLayout.LAIR_TALL;
    }

    /**
     * Whether that one could fight her: in her lair in front of her, no further back than her wall of TENTACLES stands,
     * alive, not just watching. (Whatever it plays as: one that can't be hurt wakes her and is gone after as any other,
     * so she is there to be seen and fought by whoever comes, and /abyss abbi revive shows at once; her hits do nothing
     * to it.)
     */
    private static boolean canFight(Player player) {
        return TheAbyss.there(player) && inLair(player.position()) && player.getX() >= CAGE_X + 1 && player.getX() < BARRIER_X + 0.2;
    }

    /**
     * Whoever is in her lair past her unseen wall (where she lay, come there while she was gone) set down in front of it:
     * nobody is left behind her as she comes back (AbyssSpawns, as it puts her wall up).
     */
    static void clearBehind(ServerLevel level) {
        int fy = AbyssLayout.Floor.FINAL.y;
        for (ServerPlayer player : level.players()) {
            if (TheAbyss.there(player) && inLair(player.position()) && player.getX() > BARRIER_X - 0.25) {
                double z = Math.max(AbyssLayout.LAIR_Z0 + 0.5, Math.min(AbyssLayout.LAIR_Z1 + 0.5, player.getZ()));
                player.teleportTo(level, BARRIER_X - 1.5, fy + 1, z, -90, 0);
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0;
            }
        }
    }

    /** One of OMORI's animations (client/SkillAnimations' "something:" ones) played over {@code on}, for whoever sees it. */
    static void animate(Entity from, Entity on, int animation) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(from.getId(), on.getId(), "something:" + animation, 0));
    }

    /** A hit's shake of the screen (OMORI's "doShake"), for whoever was hit. */
    static void shake(Entity hit) {
        if (hit instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
        }
    }

    private List<ServerPlayer> near() {
        List<ServerPlayer> out = new ArrayList<>();
        for (Player p : level().getEntitiesOfClass(Player.class, new AABB(AbyssLayout.LAIR_X0, AbyssLayout.Floor.FINAL.y, AbyssLayout.LAIR_Z0,
                AbyssLayout.LAIR_X1 + 1, AbyssLayout.Floor.FINAL.y + AbyssLayout.LAIR_TALL, AbyssLayout.LAIR_Z1 + 1))) {
            if (p instanceof ServerPlayer sp && canFight(sp)) {
                out.add(sp);
            }
        }
        return out;
    }

    /** Whom one of hers goes for (the nearest of those fighting her to {@code from}), or null. */
    @Nullable
    ServerPlayer targetFor(Vec3 from) {
        ServerPlayer best = null;
        double far = Double.MAX_VALUE;
        for (ServerPlayer p : near()) {
            if (OmoriDefeat.active(p)) {
                continue;
            }
            double d = p.position().distanceToSqr(from);
            if (d < far) {
                far = d;
                best = p;
            }
        }
        return best;
    }

    /** Someone hit her or hers, or was hit by them: in the fight. */
    void hit(ServerPlayer player) {
        fighters.add(player.getUUID());
        fought.add(player.getUUID());
    }

    /** All her TENTACLES up now (those that fight beside her, her guards, the one that grabs). */
    List<AbbiTentacle> tentacles() {
        return level().getEntitiesOfClass(AbbiTentacle.class, new AABB(AbyssLayout.LAIR_X0, AbyssLayout.Floor.FINAL.y - 8, AbyssLayout.LAIR_Z0,
                AbyssLayout.LAIR_X1 + 1, AbyssLayout.Floor.FINAL.y + AbyssLayout.LAIR_TALL, AbyssLayout.LAIR_Z1 + 1),
                t -> t.isAlive() && getUUID().equals(t.owner()));
    }

    /** Those that fight beside her (OMORI's four). */
    List<AbbiTentacle> fighters() {
        return tentacles().stream().filter(t -> t.role() == AbbiTentacle.Role.FIGHTER).toList();
    }

    /** Her guards, the oldest first. */
    public List<AbbiTentacle> guards() {
        return tentacles().stream().filter(t -> t.role() == AbbiTentacle.Role.GUARD)
                .sorted(java.util.Comparator.comparingInt((AbbiTentacle t) -> -t.tickCount)).toList();
    }

    /** The guard of that part of her body, or null. */
    @Nullable
    public AbbiTentacle guardOf(int part) {
        for (AbbiTentacle t : guards()) {
            if (t.slot() == part) {
                return t;
            }
        }
        return null;
    }

    /** The one that grabs, if it is up, or null. */
    @Nullable
    public AbbiTentacle grabber() {
        for (AbbiTentacle t : tentacles()) {
            if (t.role() == AbbiTentacle.Role.GRABBER) {
                return t;
            }
        }
        return null;
    }

    /** Whether one of her TENTACLES holds that one now (it can't step away: nothing else of hers goes for it meanwhile). */
    public boolean seized(Entity who) {
        for (AbbiTentacle t : tentacles()) {
            if (t.holds(who)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- her turns

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        TheAbyss.Abbi fate = TheAbyss.abbi(level.getServer());
        if (fate == TheAbyss.Abbi.GONE && state() != State.DYING) {
            discard();
            return;
        }
        // (Her kind's level, whatever she was made of before: an ABBI of an older version of the mod.)
        if (omoriLevel() != AbyssFoeKind.ABBI.fewestLevel()) {
            setOmoriLevel(AbyssFoeKind.ABBI.fewestLevel());
            setHealth(getMaxHealth());
        }
        // /abyss abbi revive since she last heard of one: as before she was ever fought, however she was left (fighting,
        // beaten with nothing said yet, forgiven, fading away).
        int revived = TheAbyss.revived(level.getServer());
        if (revivedSeen < 0) {
            revivedSeen = revived;
        } else if (revivedSeen != revived) {
            revivedSeen = revived;
            asNew();
        }
        if (fate == TheAbyss.Abbi.SPARED && state() != State.SPARED) {
            // (Forgiven by command, whatever she was at.)
            for (AbbiTentacle t : tentacles()) {
                t.withdraw();
            }
            calm();
            lunges.clear();
            struck.clear();
            tellLunges();
            act(Act.NONE, position());
            setHealth(getMaxHealth());
            setState(State.SPARED);
        }
        if (fate == TheAbyss.Abbi.THERE && state() == State.SPARED) {
            // (Forgiven no more, some other way than by /abyss abbi revive.)
            asNew();
        }
        switch (state()) {
            case ASLEEP -> {
                if (tickCount % 10 == 0 && near().stream().anyMatch(p -> p.getX() >= AbyssLayout.ABBI_WAKES_AT)) {
                    wake();
                }
            }
            case WAKING -> {
                if (stateTicks() >= WAKE / 2 && fighters().size() < SLOTS.length) {
                    // Her TENTACLES up. (Each slot once: raise skips one already up.)
                    for (int i = 0; i < SLOTS.length; i++) {
                        raise(i);
                    }
                }
                if (stateTicks() >= WAKE) {
                    setState(State.FIGHT);
                    nextTurn = tickCount + 30;
                }
            }
            case FIGHT -> fight(level);
            case BEATEN -> {
                ServerPlayer who = decider == null ? null : level.getServer().getPlayerList().getPlayer(decider);
                if (who == null || who.level() != level || ForestStory.playing(who) == null && stateTicks() > 40) {
                    // (Whoever was to say left, or closed it without a word: whoever comes near says.)
                    decider = null;
                    for (ServerPlayer p : near()) {
                        if (p.distanceToSqr(this) < 20 * 20 && ForestStory.playing(p) == null) {
                            ask(p);
                            break;
                        }
                    }
                }
            }
            case DYING -> {
                if (stateTicks() % 4 == 0) {
                    level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2.5, getZ(), 18, 3, 2, 3, 0.02);
                }
                if (stateTicks() >= DIE) {
                    gone(level);
                }
            }
            default -> {
            }
        }
        // (Her fight over, however: her wall of TENTACLES back down.)
        if (!fighting()) {
            cage(false);
        }
        boolean shown = fighting();
        bar.setVisible(shown);
        if (shown) {
            bar.setProgress(Math.max(0, Math.min(1, (getHealth() - 1) / Math.max(1, getMaxHealth() - 1))));
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                boolean close = p.level() == level && p.distanceToSqr(this) < 48 * 48;
                if (close && !bar.getPlayers().contains(p)) {
                    bar.addPlayer(p);
                } else if (!close && bar.getPlayers().contains(p)) {
                    bar.removePlayer(p);
                }
            }
        } else if (!bar.getPlayers().isEmpty()) {
            bar.removeAllPlayers();
        }
    }

    private void wake() {
        setState(State.WAKING);
        fighters.clear();
        goodbye.clear();
        halfSaid = false;
        for (ServerPlayer p : near()) {
            fighters.add(p.getUUID());
        }
        // (OMORI's: se_evil9, as she opens her eye; here, as the dark goes.)
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("abyss.se_evil9"), SoundSource.HOSTILE, 3F, 1F);
        cage(true);
    }

    /**
     * Her wall of TENTACLES behind whoever fights her, from wall to wall and from floor to roof: up (nobody gets out: the
     * user's), or back down (not up: nothing).
     */
    private void cage(boolean up) {
        int cage = entityData.get(CAGE);
        if (up == cage > 0) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        entityData.set(CAGE, up ? Math.max(1, now()) : -Math.max(1, now()));
        AbyssBuilder.cage(level, up);
        double x = CAGE_X + 0.5, y = AbyssLayout.Floor.FINAL.y + 1;
        for (double z = AbyssLayout.LAIR_Z0 + 1; z < AbyssLayout.LAIR_Z1 + 1; z += 2) {
            level.sendParticles(ParticleTypes.SQUID_INK, x, y + 0.2, z, up ? 14 : 6, 0.3, 0.1, 0.7, 0.05);
        }
        if (up) {
            level.playSound(null, x, y, getZ(), TheAbyss.sound("something.se.ba_something_engulf"), SoundSource.HOSTILE, 1.6F, 0.6F);
            level.playSound(null, x, y, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.7F);
        }
    }

    /** One of her TENTACLES up out of the ground at that slot (one already there: not again). */
    private void raise(int slot) {
        for (AbbiTentacle t : fighters()) {
            if (t.slot() == slot) {
                return;
            }
        }
        up(AbbiTentacle.Role.FIGHTER, slot, new Vec3(SLOTS[slot][0], AbyssLayout.Floor.FINAL.y + 1, SLOTS[slot][1]), null, "tentacle_" + slot);
    }

    /** A TENTACLE of that kind up out of the floor there (ink, its sound), hers. */
    @Nullable
    private AbbiTentacle up(AbbiTentacle.Role role, int slot, Vec3 at, @Nullable UUID after, String key) {
        AbbiTentacle t = AbyssEntities.TENTACLE.get().create(level());
        if (t == null) {
            return null;
        }
        t.moveTo(at.x, at.y, at.z, 90, 0);
        t.setOmoriLevel(omoriLevel());
        if (role == AbbiTentacle.Role.FIGHTER) {
            t.setSlot(slot, getUUID());
        } else {
            t.setRole(role, slot, getUUID(), after);
        }
        t.addTag(AbyssSpawns.tag(key));
        if (angry()) {
            t.setAngry(true);
        }
        level().addFreshEntity(t);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.2, at.z, 30, 0.6, 0.1, 0.6, 0.05);
        level().playSound(null, at.x, at.y, at.z, TheAbyss.sound("something.se.ba_something_engulf"), SoundSource.HOSTILE, 0.8F,
                role == AbbiTentacle.Role.FIGHTER ? 0.7F : 1.1F);
        return t;
    }

    // ---------------------------------------------------------------- her guards

    /**
     * Which part of her body a hit lands on (0 north .. PARTS - 1 south): where whoever dealt it by hand is looking, on
     * her; else in front of wherever it came from. -1: from nowhere.
     */
    private int partOf(DamageSource source) {
        Entity by = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (by == null) {
            return -1;
        }
        return partAt(by instanceof net.minecraft.world.entity.LivingEntity living ? aimedAt(living.getEyePosition(), living.getLookAngle()).z : by.getZ());
    }

    /**
     * What of her one looking from {@code eye} along {@code look} has before its eyes: where they are on her; not on her,
     * what of her is in front of where it stands. (What one of OMORI's skills is aimed at, and where a hit lands.)
     */
    @Override
    public Vec3 aimedAt(Vec3 eye, Vec3 look) {
        AABB box = getBoundingBox();
        java.util.Optional<Vec3> on = box.clip(eye, eye.add(look.scale(SIGHT)));
        return on.orElseGet(() -> new Vec3(box.minX, Math.max(box.minY + 0.5, Math.min(box.maxY - 0.5, eye.y)),
                Math.max(box.minZ + 0.3, Math.min(box.maxZ - 0.3, eye.z))));
    }

    /** Seen by whoever has nothing between its eyes and her but her own unseen wall (asleep, unseen in her dark: by nobody). */
    @Override
    public boolean seenBy(net.minecraft.world.entity.LivingEntity viewer) {
        return state() != State.ASLEEP && seenPastWall(viewer, aimedAt(viewer.getEyePosition(), viewer.getViewVector(1)));
    }

    /**
     * Whether that one sees that point of her (or of one of her guards): nothing in the way from its eyes as far as the
     * unseen wall she lies behind, which is hers.
     */
    static boolean seenPastWall(net.minecraft.world.entity.LivingEntity viewer, Vec3 point) {
        Vec3 eye = viewer.getEyePosition(), to = point;
        if (eye.x < BARRIER_X && to.x > BARRIER_X) {
            to = eye.add(to.subtract(eye).scale((BARRIER_X - 0.02 - eye.x) / (to.x - eye.x)));
        }
        return viewer.level().clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, viewer)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    /** That part of her has taken that much: enough since it was last guarded (and not open), she guards it. */
    private void pained(int part, float took) {
        pain[part] += took;
        if (pain[part] >= getMaxHealth() * GUARD_AFTER && guardOf(part) == null && tickCount >= noGuardUntil[part]) {
            guard(part);
        }
    }

    /** Two TENTACLES crossed in front of that part of her (a third part guarded: her oldest guard drawn back). */
    private void guard(int part) {
        pain[part] = 0;
        List<AbbiTentacle> up = guards();
        if (up.size() >= MOST_GUARDS) {
            up.get(0).withdraw();
        }
        double[] across = partAcross(part);
        up(AbbiTentacle.Role.GUARD, part, new Vec3(FACE_X - AbbiTentacle.GUARD_FRONT, AbyssLayout.Floor.FINAL.y + 1, (across[0] + across[1]) / 2), null,
                "guard_" + part);
    }

    /**
     * Her guard of that part was broken: nothing of it reaches her (the user's: no hurt of hers for it, that part hit no
     * harder for it); that part is only not guarded again for a while.
     */
    void guardBroken(int part) {
        if (state() != State.FIGHT || part < 0 || part >= PARTS) {
            return;
        }
        noGuardUntil[part] = tickCount + NO_GUARD;
        pain[part] = 0;
        double[] across = partAcross(part);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SQUID_INK, FACE_X - 1, getY() + 3, (across[0] + across[1]) / 2, 60, 0.3, 2, 1.8, 0.08);
        level().playSound(null, FACE_X, getY() + 3, (across[0] + across[1]) / 2, TheAbyss.sound("something.se.se_bs_scare3"), SoundSource.HOSTILE, 1.3F, 0.8F);
    }

    private void fight(ServerLevel level) {
        List<ServerPlayer> there = near();
        for (ServerPlayer p : there) {
            fighters.add(p.getUUID());
        }
        // Nobody left to fight (gone, beaten): after a while she settles, whole again.
        if (there.isEmpty() || there.stream().allMatch(OmoriDefeat::active)) {
            if (nobodySince < 0) {
                nobodySince = tickCount;
            } else if (tickCount - nobodySince > RESET_AFTER) {
                settle();
                return;
            }
        } else {
            nobodySince = -1;
        }
        // Whoever she beat: "Goodbye..."
        for (UUID id : fighters) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && OmoriDefeat.active(p) && goodbye.add(id)) {
                say(p, "goodbye");
            }
        }
        if (!halfSaid && getHealth() <= getMaxHealth() / 2) {
            halfSaid = true;
            for (ServerPlayer p : there) {
                say(p, "ngh");
            }
        }
        if (angry() && tickCount - lastOrder > ORDER) {
            calm();
        }
        // What she does, as she does it.
        int t = actTicks();
        switch (act()) {
            case ATTACK -> {
                if (t == TELL) {
                    showAttack(level);
                } else if (t == TELL + ATTACK_STRIKE) {
                    strike(level);
                }
                if (t > TELL + ATTACK_LASTS) {
                    act(Act.NONE, aim());
                }
            }
            case REVIVE -> {
                if (t == REVIVE_AT) {
                    for (int i = 0; i < SLOTS.length; i++) {
                        int slot = i;
                        if (fighters().stream().noneMatch(x -> x.slot() == slot)) {
                            raise(slot);
                            break;
                        }
                    }
                }
                if (t > REVIVE_AT + 10) {
                    act(Act.NONE, aim());
                }
            }
            case ORDER, SEIZE -> {
                if (t > 30) {
                    act(Act.NONE, aim());
                }
            }
            case ERUPT -> erupting(level, t);
            default -> {
            }
        }
        lunging(level, t);
        if (tickCount >= nextTurn && act() == Act.NONE) {
            nextTurn = tickCount + TURN + random.nextInt(TURN_SPREAD);
            turn(there);
        }
    }

    // ---------------------------------------------------------------- SEIZE, ERUPT

    /**
     * Her SEIZE: a TENTACLE up out of the floor in front of that one (between it and her; right in front of her, where there
     * is no room for that: beside it, on the side there is more room), which grabs (AbbiTentacle).
     */
    private void seize(ServerPlayer target) {
        act(Act.SEIZE, target.position());
        double x = target.getX() + 1.6, z = target.getZ();
        if (x > BARRIER_X - 0.7) {
            x = Math.min(target.getX(), BARRIER_X - 0.7);
            z += z < AbyssLayout.ABBI_Z ? 1.6 : -1.6;
        }
        z = Math.max(AbyssLayout.LAIR_Z0 + 0.8, Math.min(AbyssLayout.LAIR_Z1 + 0.2, z));
        up(AbbiTentacle.Role.GRABBER, 0, new Vec3(x, AbyssLayout.Floor.FINAL.y + 1, z), target.getUUID(), "grabber");
        ((ServerLevel) level()).sendParticles(WARNING, x, AbyssLayout.Floor.FINAL.y + 1.15, z, 14, 0.5, 0.04, 0.5, 0);
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.8F);
    }

    /** Her ERUPT begun: a row across her lair where that one stands, all but a gap in it (AIM: its x, its gap's z). */
    private void erupt(ServerPlayer target) {
        erupted = target.getUUID();
        act(Act.ERUPT, row(target));
        entityData.set(AIM_2, new Vector3f());
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.3F, 0.5F);
        level().playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.ba_something_engulf"), SoundSource.HOSTILE, 1.2F, 0.5F);
    }

    /** A row for her ERUPT where that one stands (x, the floor, its gap's z: somewhere along it, not where that one is). */
    private Vec3 row(ServerPlayer target) {
        double x = Math.min(target.getX(), BARRIER_X - 0.5);
        double z0 = AbyssLayout.LAIR_Z0 + ERUPT_GAP / 2, z1 = AbyssLayout.LAIR_Z1 + 1 - ERUPT_GAP / 2;
        double gap = z0 + random.nextDouble() * (z1 - z0);
        // (Not right where it stands: it has to move, off the row or along it to the gap. Nor too far to get to.)
        for (int i = 0; i < 12 && (Math.abs(gap - target.getZ()) < ERUPT_GAP / 2 + 0.5 || Math.abs(gap - target.getZ()) > 6.5); i++) {
            gap = z0 + random.nextDouble() * (z1 - z0);
        }
        return new Vec3(x, AbyssLayout.Floor.FINAL.y + 1, gap);
    }

    /** Her ERUPT going on: the floor dark along its row (all but its gap), then her TENTACLES up along it; maybe a second row. */
    private void erupting(ServerLevel level, int t) {
        Vec3 first = aim(), second = secondRow();
        boolean twice = angry() || getHealth() <= getMaxHealth() / 2;
        if (t < ERUPT_TELL && t % 2 == 0) {
            ink(level, first);
        }
        if (t == ERUPT_TELL) {
            burst(level, first);
            if (twice) {
                ServerPlayer target = erupted == null ? null : level.getServer().getPlayerList().getPlayer(erupted);
                if (target != null && target.level() == level && TheAbyss.there(target)) {
                    Vec3 row = row(target);
                    entityData.set(AIM_2, new Vector3f((float) row.x, (float) row.y, (float) row.z));
                }
            }
        }
        if (second != null && t > ERUPT_TELL && t < ERUPT_TELL + ERUPT_AGAIN && t % 2 == 0) {
            ink(level, second);
        }
        if (second != null && t == ERUPT_TELL + ERUPT_AGAIN) {
            burst(level, second);
        }
        if (t > ERUPT_TELL + ERUPT_UP + (second != null ? ERUPT_AGAIN : 0)) {
            act(Act.NONE, position());
            entityData.set(AIM_2, new Vector3f());
        }
    }

    /** Whether (x, z) of her lair is on that row of her ERUPT, not in its gap. */
    public static boolean onRow(Vec3 row, double x, double z) {
        return Math.abs(x - row.x) <= ERUPT_HALF && Math.abs(z - row.z) > ERUPT_GAP / 2;
    }

    /** What marks where her TENTACLES are about to come up (her lair's floor is black: ink alone is not seen on it). */
    private static final net.minecraft.core.particles.DustParticleOptions WARNING =
            new net.minecraft.core.particles.DustParticleOptions(new Vector3f(0.85F, 0.06F, 0.06F), 1.5F);

    /** The floor going dark along that row (ink welling up all along it but in its gap, red in it: where not to stand). */
    private void ink(ServerLevel level, Vec3 row) {
        for (double z = AbyssLayout.LAIR_Z0 + 0.5; z < AbyssLayout.LAIR_Z1 + 1; z += 1) {
            if (Math.abs(z - row.z) > ERUPT_GAP / 2) {
                level.sendParticles(ParticleTypes.SQUID_INK, row.x, row.y + 0.15, z, 2, 0.45, 0.02, 0.3, 0.004);
                level.sendParticles(WARNING, row.x, row.y + 0.12, z, 3, 0.5, 0.03, 0.32, 0);
            }
        }
    }

    /** Her TENTACLES up all along that row: whoever stands on it (not in its gap) is hit and thrown up. */
    private void burst(ServerLevel level, Vec3 row) {
        level.playSound(null, row.x, row.y, getZ(), TheAbyss.sound("something.se.ba_basic_attack_solid"), SoundSource.HOSTILE, 1.4F, 0.7F);
        level.playSound(null, row.x, row.y, getZ(), TheAbyss.sound("something.se.ba_something_engulf"), SoundSource.HOSTILE, 1.2F, 1.3F);
        for (ServerPlayer p : near()) {
            if (onRow(row, p.getX(), p.getZ()) && p.getY() < row.y + 3 && !OmoriDefeat.active(p)
                    && p.hurt(damageSources().mobAttack(this), damageTo(p, ERUPT_SHARE * (angry() ? ANGRY_HIT : 1)))) {
                hit(p);
                shake(p);
                p.setDeltaMovement(p.getDeltaMovement().x * 0.3, 0.75, p.getDeltaMovement().z * 0.3);
                p.hurtMarked = true;
            }
        }
    }

    // ---------------------------------------------------------------- LUNGE

    /**
     * Her LUNGE begun on that one: spots of the floor round it to light up one after another ({@code burst}: many, close
     * together; else a few, a while apart; ANGRY or half beaten: more of them), a TENTACLE out of each (lunging).
     */
    private void lunge(ServerPlayer target, boolean burst) {
        int[] kind = burst ? LUNGE_BURST : LUNGE_SLOW;
        lunge(target, kind[0] + random.nextInt(kind[1] - kind[0] + 1) + (angry() || getHealth() <= getMaxHealth() / 2 ? LUNGE_MORE : 0), kind[2]);
    }

    private void lunge(ServerPlayer target, int spots, int apart) {
        act(Act.LUNGE, target.position());
        lunged = target.getUUID();
        lungesLeft = spots;
        lungeEvery = apart;
        nextLunge = 0;
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 1.2F);
    }

    /**
     * Her LUNGE going on ({@code t}: her act's ticks): its next spot lit when it is time, round wherever whoever it is after
     * stands by then; each one alight a moment, then its TENTACLE out (whoever is in its way: hit), and back under.
     */
    private void lunging(ServerLevel level, int t) {
        boolean on = act() == Act.LUNGE;
        if (on && lungesLeft > 0 && t >= nextLunge) {
            ServerPlayer target = lunged == null ? null : level.getServer().getPlayerList().getPlayer(lunged);
            if (target != null && target.level() == level && canFight(target) && !OmoriDefeat.active(target)) {
                light(level, target);
                lungesLeft--;
                nextLunge = t + lungeEvery;
            } else {
                // (Whoever it was after is gone, or beaten: no more of them.)
                lungesLeft = 0;
            }
        }
        if (lunges.isEmpty()) {
            if (on && lungesLeft <= 0) {
                act(Act.NONE, position());
            }
            return;
        }
        int now = now();
        for (Lunge l : lunges) {
            int since = now - l.lit();
            if (since == LUNGE_TELL) {
                level.playSound(null, l.from().x, l.from().y, l.from().z, TheAbyss.sound("blackspace.se.gen_swish"), SoundSource.HOSTILE, 1.1F, 1.3F);
                level.sendParticles(ParticleTypes.SQUID_INK, l.from().x, l.from().y + 0.2, l.from().z, 10, 0.3, 0.1, 0.3, 0.06);
            }
            if (since >= LUNGE_TELL + LUNGE_OUT && struck.add(l)) {
                pierce(level, l);
            }
        }
        if (lunges.removeIf(l -> now - l.lit() > LUNGE_TELL + LUNGE_OUT + LUNGE_STAYS + LUNGE_BACK)) {
            struck.retainAll(lunges);
            tellLunges();
        }
    }

    /**
     * A spot of the floor lit up near that one (somewhere round it, in the room there is between her wall of TENTACLES,
     * herself and her lair's walls), its TENTACLE to shoot at where that one stands now (its middle).
     */
    private void light(ServerLevel level, ServerPlayer target) {
        double y = AbyssLayout.Floor.FINAL.y + 1;
        Vec3 from = null;
        for (int i = 0; i < 16 && from == null; i++) {
            double angle = random.nextDouble() * Math.PI * 2, far = LUNGE_NEAR + random.nextDouble() * (LUNGE_FAR - LUNGE_NEAR);
            double x = target.getX() + Math.cos(angle) * far, z = target.getZ() + Math.sin(angle) * far;
            if (x > CAGE_X + 1.6 && x < BARRIER_X - 0.6 && z > AbyssLayout.LAIR_Z0 + 0.6 && z < AbyssLayout.LAIR_Z1 + 0.4) {
                from = new Vec3(x, y, z);
            }
        }
        if (from == null) {
            // (No room round it: towards her lair's middle.)
            double dx = (CAGE_X + BARRIER_X) / 2.0 - target.getX(), dz = AbyssLayout.ABBI_Z - target.getZ(), far = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
            from = new Vec3(target.getX() + dx / far * LUNGE_NEAR, y, target.getZ() + dz / far * LUNGE_NEAR);
        }
        lunges.add(new Lunge(from, new Vec3(target.getX(), Math.max(y, target.getY()) + 0.9, target.getZ()), now()));
        lungesLit++;
        tellLunges();
        level.playSound(null, from.x, from.y, from.z, TheAbyss.sound("something.se.ba_something_engulf"), SoundSource.HOSTILE, 0.9F, 1.7F);
    }

    /** How far (blocks) that point is from that LUNGE's TENTACLE, out as far as it goes. */
    public static double offLine(Lunge l, Vec3 point) {
        Vec3 a = l.from(), ab = l.end().subtract(a);
        double k = Math.max(0, Math.min(1, point.subtract(a).dot(ab) / ab.lengthSqr()));
        return point.distanceTo(a.add(ab.scale(k)));
    }

    /** That LUNGE's TENTACLE is out: whoever is in its way (near enough its line, its middle) is hit, and shoved the way it went. */
    private void pierce(ServerLevel level, Lunge l) {
        Vec3 way = l.at().subtract(l.from()).normalize();
        boolean any = false;
        for (ServerPlayer p : near()) {
            if (OmoriDefeat.active(p) || offLine(l, p.position().add(0, 0.9, 0)) > LUNGE_HIT) {
                continue;
            }
            if (p.hurt(damageSources().mobAttack(this), damageTo(p, LUNGE_SHARE * (angry() ? ANGRY_HIT : 1)))) {
                any = true;
                hit(p);
                shake(p);
                p.setDeltaMovement(p.getDeltaMovement().add(way.x * 0.55, 0.28, way.z * 0.55));
                p.hurtMarked = true;
            }
        }
        if (any) {
            level.playSound(null, l.at().x, l.at().y, l.at().z, TheAbyss.sound("something.se.ba_basic_attack_solid"), SoundSource.HOSTILE, 1.2F, 1.1F);
        }
    }

    private int lastOrder = -100000;

    /**
     * Her turn, as OMORI's AI tries them: REVIVE TENTACLES (not all up), ATTACK ORDER (not alone), ATTACK; and, before
     * that last one, the user's: SEIZE (no TENTACLE of hers grabbing already: a quarter of the time), ERUPT (a fifth),
     * LUNGE (a quarter and a bit: one by one or in a burst, as likely).
     */
    private void turn(List<ServerPlayer> there) {
        List<AbbiTentacle> mine = fighters();
        if (mine.size() < SLOTS.length && random.nextFloat() < 0.7F) {
            act(Act.REVIVE, position());
            level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.ba_repair"), SoundSource.HOSTILE, 1, 0.6F);
            return;
        }
        if (!mine.isEmpty() && !angry() && random.nextFloat() < 0.35F) {
            order(tentacles());
            return;
        }
        List<ServerPlayer> up = there.stream().filter(p -> !OmoriDefeat.active(p)).toList();
        if (up.isEmpty()) {
            return;
        }
        ServerPlayer target = up.get(random.nextInt(up.size()));
        // (Whoever one of her TENTACLES holds can't step away: left alone by her meanwhile, her turn a moment later.)
        if (seized(target)) {
            nextTurn = tickCount + 20;
            return;
        }
        float chance = random.nextFloat();
        if (chance < 0.25F && grabber() == null) {
            seize(target);
            return;
        }
        if (chance < 0.45F) {
            erupt(target);
            return;
        }
        if (chance < 0.72F) {
            lunge(target, random.nextBoolean());
            return;
        }
        act(Act.ATTACK, target.position());
        attacked = target.getUUID();
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    /** Whom her ATTACK is on, if still where it was (else it missed), or null. */
    @Nullable
    private ServerPlayer attackedStill(ServerLevel level) {
        ServerPlayer target = attacked == null ? null : level.getServer().getPlayerList().getPlayer(attacked);
        if (target == null || target.level() != level || !TheAbyss.there(target)) {
            return null;
        }
        Vec3 at = aim();
        double dx = target.getX() - at.x, dz = target.getZ() - at.z;
        return dx * dx + dz * dz <= DODGE * DODGE ? target : null;
    }

    /** Her ATTACK after her shudder: OMORI's animation 144 over whoever she picked (got away already: a swish, missed). */
    private void showAttack(ServerLevel level) {
        ServerPlayer target = attackedStill(level);
        if (target == null) {
            level.playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("blackspace.se.gen_swish"), SoundSource.HOSTILE, 1, 0.7F);
            return;
        }
        animate(this, target, 144);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 1);
    }

    /** Her ATTACK ORDER (OMORI's animation 188 over each of her TENTACLES): she and they ANGRY a while, hitting harder. */
    private void order(List<AbbiTentacle> mine) {
        act(Act.ORDER, position());
        entityData.set(ANGRY, true);
        lastOrder = tickCount;
        EmotionUtil.setAndSync(this, Emotion.ANGRY);
        for (AbbiTentacle t : mine) {
            t.setAngry(true);
            animate(this, t, 188);
        }
        level().playSound(null, getX(), getY() + 3, getZ(), com.omori.omorimod.sound.ModSounds.EMOTION_ANGRY_2.get(), SoundSource.HOSTILE, 1.2F, 1);
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_scare6"), SoundSource.HOSTILE, 1.0F, 1);
    }

    /** Her ATTACK lands (its eleventh frame): on whoever she picked, unless it got away from where it was. */
    private void strike(ServerLevel level) {
        ServerPlayer target = attackedStill(level);
        if (target == null) {
            return;
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.se_bs_airbeam"), SoundSource.HOSTILE, 1.2F, 1);
        if (target.hurt(damageSources().mobAttack(this), damageTo(target, ATTACK_SHARE * (angry() ? ANGRY_HIT : 1)))) {
            hit(target);
            shake(target);
        }
    }

    private void calm() {
        entityData.set(ANGRY, false);
        EmotionUtil.setAndSync(this, Emotion.NEUTRAL);
        for (AbbiTentacle t : tentacles()) {
            t.setAngry(false);
        }
    }

    /** Nobody to fight: whole again, asleep, her TENTACLES gone back down, her wall of them too. */
    private void settle() {
        for (AbbiTentacle t : tentacles()) {
            t.discard();
        }
        calm();
        setHealth(getMaxHealth());
        setState(State.ASLEEP);
        act(Act.NONE, position());
        entityData.set(AIM_2, new Vector3f());
        cage(false);
        lunges.clear();
        struck.clear();
        lungesLeft = 0;
        tellLunges();
        fighters.clear();
        nobodySince = -1;
        for (int part = 0; part < PARTS; part++) {
            pain[part] = 0;
            noGuardUntil[part] = 0;
        }
    }

    /**
     * As before she was ever fought (/abyss abbi revive), however she was left: asleep, whole, nobody having fought her
     * (what she gives, to be given again).
     */
    private void asNew() {
        settle();
        rewarded = false;
        halfSaid = false;
        fought.clear();
        goodbye.clear();
        lastHit = decider = attacked = erupted = lunged = null;
    }

    // ---------------------------------------------------------------- beaten

    /**
     * Hit: on the part of her body it lands on. Guarded there, her TENTACLES take it instead (their guard up); a part that
     * has taken enough, she guards.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (state() != State.FIGHT || source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            return false;
        }
        int part = partOf(source);
        AbbiTentacle guard = part < 0 ? null : guardOf(part);
        if (guard != null && !guard.rising()) {
            guard.hurt(source, amount);
            return false;
        }
        float before = getHealth();
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            lastHit = player.getUUID();
            hit(player);
        }
        if (hurt && part >= 0 && getHealth() > 1) {
            pained(part, before - getHealth());
        }
        if (getHealth() <= 1 && state() == State.FIGHT) {
            beaten();
        }
        return hurt;
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(state() == State.DYING ? health : Math.max(1, health));
    }

    /** Her HEART gone: her tentacles sink, she begs; those who fought her get what she gave. */
    private void beaten() {
        ServerLevel level = (ServerLevel) level();
        setState(State.BEATEN);
        act(Act.NONE, position());
        entityData.set(AIM_2, new Vector3f());
        calm();
        cage(false);
        lunges.clear();
        struck.clear();
        lungesLeft = 0;
        tellLunges();
        for (AbbiTentacle t : tentacles()) {
            t.withdraw();
        }
        level.playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.8F);
        if (!rewarded) {
            rewarded = true;
            for (UUID id : fought.isEmpty() ? fighters : fought) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null) {
                    continue;
                }
                if (JuiceUtil.isOmori(p)) {
                    int[] gives = foeKind().gives(EmotionUtil.get(this), omoriLevel());
                    OmoriExp.addAndSync(p, gives[0]);
                    ClamsUtil.add(p, gives[1]);
                } else {
                    p.giveExperiencePoints(1395);
                }
            }
        }
        ServerPlayer who = lastHit == null ? null : level.getServer().getPlayerList().getPlayer(lastHit);
        if (who == null || !inLair(who.position())) {
            List<ServerPlayer> there = near();
            who = there.isEmpty() ? null : there.get(0);
        }
        if (who != null) {
            ask(who);
        }
    }

    /** That one is to say: her scene (she begs; forgive her or not). */
    private void ask(ServerPlayer player) {
        decider = player.getUUID();
        entityData.set(STATE_AT, now());
        ForestStory.beat(player, BEAT + getId());
    }

    public static final String BEAT = "abbi_beaten:";

    /** What that one said, in her scene: forgiven, or not. */
    public void decide(ServerPlayer player, boolean forgive) {
        if (state() != State.BEATEN || decider != null && !decider.equals(player.getUUID())) {
            return;
        }
        if (forgive) {
            TheAbyss.setAbbi(player.server, TheAbyss.Abbi.SPARED);
            setState(State.SPARED);
            setHealth(getMaxHealth());
        } else {
            decider = player.getUUID();
            // (As in OMORI: no sound at all, her lair silent from now on.)
            setState(State.DYING);
        }
    }

    /** Faded away: gone, her EYE left where she was (AbyssSpawns: AbyssFigure.Who.EYE), her ladder leading back to the ENTRANCE (TheAbyss.climb). */
    private void gone(ServerLevel level) {
        TheAbyss.setAbbi(level.getServer(), TheAbyss.Abbi.GONE);
        // (Nothing in the way any more.)
        AbyssBuilder.barrier(level, false);
        discard();
    }

    /** Forgiven: what she says, talked to. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && state() == State.SPARED && player instanceof ServerPlayer sp) {
            say(sp, "truth");
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    private static void say(ServerPlayer player, String line) {
        OmoriMessages.show(player, Component.translatable(SPEAKER), Component.translatable("abyss." + OmoriMod.MOD_ID + ".abbi." + line));
    }

    // ---------------------------------------------------------------- the rest

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("State", state() == State.BEATEN ? "BEATEN" : state() == State.SPARED ? "SPARED" : "ASLEEP");
        tag.putBoolean("Rewarded", rewarded);
        if (revivedSeen >= 0) {
            tag.putInt("Revived", revivedSeen);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        State s = switch (tag.getString("State")) {
            case "BEATEN" -> State.BEATEN;
            case "SPARED" -> State.SPARED;
            default -> State.ASLEEP;
        };
        entityData.set(STATE, s.ordinal());
        rewarded = tag.getBoolean("Rewarded");
        // (Saved before there was such a thing: none heard of yet.)
        revivedSeen = tag.getInt("Revived");
    }

    /** For tests: her HEART down to that share at once (as if hit), and her turns sooner. */
    public void hurtForTests(float leftShare) {
        setHealth(Math.max(1, getMaxHealth() * leftShare));
        if (getHealth() <= 1 && state() == State.FIGHT) {
            beaten();
        }
    }

    public void turnNowForTests() {
        nextTurn = tickCount;
    }

    /** For tests: that act of hers now, at that (her ATTACK: where the ground goes dark); her turns held off meanwhile. */
    public void actForTests(Act act, Vec3 at) {
        nextTurn = tickCount + 20 * 60 * 10;
        if (act == Act.ORDER) {
            order(tentacles());
            return;
        }
        ServerPlayer target = targetFor(at);
        if (act == Act.SEIZE || act == Act.ERUPT || act == Act.LUNGE) {
            if (target != null && act == Act.SEIZE) {
                seize(target);
            } else if (target != null && act == Act.ERUPT) {
                erupt(target);
            } else if (target != null) {
                lunge(target, false);
            }
            return;
        }
        if (act == Act.ATTACK && target != null) {
            attacked = target.getUUID();
        }
        act(act, at);
    }

    /** How many spots her LUNGES have lit since she was made (the tests count them). */
    private int lungesLit;

    public int lungesLitForTests() {
        return lungesLit;
    }

    /** For tests: her LUNGE now on whoever is nearest {@code at}: that many spots, so many ticks apart; her turns held off meanwhile. */
    public void lungeForTests(Vec3 at, int spots, int apart) {
        nextTurn = tickCount + 20 * 60 * 10;
        ServerPlayer target = targetFor(at);
        if (target != null) {
            lunge(target, spots, apart);
        }
    }

    /** For tests: her ERUPT's row now, with its gap at that z (instead of wherever it fell). */
    public void eruptGapForTests(double gapZ) {
        Vec3 row = aim();
        entityData.set(AIM, new Vector3f((float) row.x, (float) row.y, (float) gapZ));
    }

    /** For tests: her turns held off (or let go again). */
    public void holdTurnsForTests(boolean hold) {
        nextTurn = hold ? tickCount + 20 * 60 * 10 : tickCount + 20;
    }

    /** For tests: her anger (her ATTACK ORDER's) over now. */
    public void calmForTests() {
        calm();
    }

    /** For tests: whether her bar is over that one's screen. */
    public boolean barShownForTests(ServerPlayer player) {
        return bar.isVisible() && bar.getPlayers().contains(player);
    }
}
