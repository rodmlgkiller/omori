package com.omori.omorimod.crawler;

import com.omori.omorimod.faceless.FacelessEntities;
import com.omori.omorimod.faceless.FacelessMob;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.foe.book.Turns;
import com.omori.omorimod.glitch.GlitchEntities;
import com.omori.omorimod.glitch.GlitchSproutMole;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * KING CRAWLER: a head (this) and a body of pieces (CrawlerSegment) going where the head has been, as a snake's: a SPROUT MOLE each
 * piece, faceless ones caught between them (client/crawler/CrawlerModel). What it does:
 * <ul>
 *     <li>CRAWL: after OMORI, winding; near it, BITE: its head back, and at it.</li>
 *     <li>CHARGE: its way marked red on the ground, and all of it along that; come to the end of the ground, it is stunned.</li>
 *     <li>BURROW: down into the ground, under OMORI, and up out of it where the ground is marked.</li>
 *     <li>COIL: round OMORI, closer and closer, and its head at the middle.</li>
 *     <li>EAT: to one of the bodies lying there, and that gives it HEART back; hurt enough on its way, it lets it be.</li>
 *     <li>FEAST: now and then, two to six of them, one after another, whatever OMORI does meanwhile.</li>
 *     <li>SHAKE: each fifth of its HEART lost, it shakes, and SPROUT MOLES and faceless ones fall off it; its HEART back over one
 *     of those fifths, it does so again as it loses it again.</li>
 * </ul>
 * The less HEART it has, the quicker. The server moves all of it. Each of those as the settings say (omori-foes.toml:
 * foe/book/BlackSpaceSheets), but how it comes, which is watched.
 */
public class KingCrawler extends GlitchingFoe {

    public enum Act {
        COME, CRAWL, BITE, CHARGE, STUNNED, BURROW, COIL, EAT, SHAKE, FEAST
    }

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(KingCrawler.class, EntityDataSerializers.INT);
    /** What is marked on the ground: from here to there (one place: both the same). */
    private static final EntityDataAccessor<Vector3f> MARK = SynchedEntityData.defineId(KingCrawler.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> MARK_TO = SynchedEntityData.defineId(KingCrawler.class, EntityDataSerializers.VECTOR3);
    /** How open its mouth is (0 to 1). */
    private static final EntityDataAccessor<Float> MOUTH = SynchedEntityData.defineId(KingCrawler.class, EntityDataSerializers.FLOAT);
    /** How many pieces it has still (beaten, they burst one after another). */
    private static final EntityDataAccessor<Integer> PIECES = SynchedEntityData.defineId(KingCrawler.class, EntityDataSerializers.INT);
    /** What it does now seen coming for so long, as set (ticks; {@link #blowAt}: as it comes). */
    private static final EntityDataAccessor<Integer> WARNS = SynchedEntityData.defineId(KingCrawler.class, EntityDataSerializers.INT);

    public static final int SEGMENTS = 16;
    /** From one piece to the next, along where it has been (blocks). */
    public static final double APART = 1.42;
    /** How deep it is under the key as it begins (blocks). */
    public static final double UNDER = 4;
    /**
     * Coming (ticks): the ground trembling till it bursts out; up, over the key; down on it; the key in its mouth; chewed, it rears
     * up; its roar; down again; done.
     */
    public static final int BURSTS = 30, UP = 48, LUNGES = 60, SWALLOWS = 67, REARS = 82, REARED = 96, ROARS = 102, COMES_DOWN = 138, COME = 160;
    /** How high it is over the key, and as it roars; how far behind the key it comes out (blocks). */
    private static final double OVER = 4.4, RISES = 5.4, BEHIND = 5;
    /** A bite: back; at it; whoever is before it bitten; over; not again for so long. */
    public static final int BITES = 11, BITTEN = 16, BITE_LANDS = 14, BITE_OVER = 26, BITE_AGAIN = 13;
    /** Along the ground before anything else it does (ticks; and up to so many more). */
    public static final int WAIT = 46, WAIT_MORE = 24;
    /** A charge: marked; going (at most); how fast (blocks a tick), how far (blocks); all of it, about. */
    public static final int CHARGES = 26, CHARGED = 46;
    private static final double CHARGE_SPEED = 1.15, CHARGE_FAR = 24;
    public static final int CHARGE_OVER = 47;
    public static final double LANE = 1.5;
    public static final int STUN = 54;
    /** Under the ground: down; after OMORI till; the mark set, up; out of it; over. */
    public static final int DOWN = 26, SETS = 62, ERUPTS = 80, ERUPTED = 83, ERUPT_OVER = 112;
    public static final double ERUPT_HALF = 2.6;
    public static final int COILS = 84;
    private static final double COIL_FROM = 6.4, COIL_TO = 3.1;
    public static final int SHAKES = 44;
    /** A body eaten gives it so much HEART (the user's: "haz que cada cuerpo del suelo le cure 75 de vida"); hurt so much of it on its way to one, it lets it be. */
    public static final float EATEN = 75;
    /** ...the part of its HEART that is, of level 44 (719). */
    public static final float EATEN_PART = 0.104F;
    private static final float LETS_BE = 0.045F;
    /**
     * Each so much of its HEART lost, it shakes (the user's: "cuando baje de ese segmento [...] otra vez genere mas enemigos", and
     * later "el king crawler debe generara cada 15%"): the parts its HEART is of, the last the ten hundredths left.
     */
    public static final float EACH = 0.15F;
    public static final int PARTS = 7;
    /** How many of its pieces, itself one, what OMORI does to many at once reaches ({@link #atOnce}). */
    public static final int AT_ONCE = 4;
    /** A feast: so many bodies, how much quicker it goes; not again for so long (ticks), nor before it has lost so much. */
    public static final int FEAST_LEAST = 2, FEAST_MOST = 6;
    private static final double FEAST_SPEED = 1.9;
    public static final int FEAST_AGAIN = 900;
    private static final int FEAST_FIRST = 300;
    private static final float FEAST_FROM = 0.75F;
    /** What it sheds each time it shakes: so many SPROUT MOLES and faceless ones at most; its brood about at once, at most. */
    public static final int MOLES = 5, FACELESS = 2;
    private static final int BROOD = 9;
    public static final int DIES = 100;
    public static final float BITE_SHARE = 0.13F, CHARGE_SHARE = 0.18F, ERUPT_SHARE = 0.19F, TOUCH_SHARE = 0.05F;
    /** Whoever is against its body is hurt again after so long (ticks). */
    public static final int TOUCHES = 20;
    private static final double BAR_RANGE = 90, SPEED = 0.29;

    public static final Vector3f GORE = new Vector3f(0.38F, 0.2F, 0.95F), EARTH = new Vector3f(0.36F, 0.13F, 0.16F), LEAF = new Vector3f(0.8F, 0.58F, 1);

    /** For tests: what it does next; whether it does nothing by itself. */
    @Nullable
    public Act forced;
    public static boolean holdForTests;

    private final List<CrawlerSegment> pieces = new ArrayList<>();
    /** Where its head has been, the last first, each {@code STEP} from the next. */
    private final List<Vec3> trail = new ArrayList<>();
    private static final double STEP = 0.25;
    private final Map<UUID, Integer> touched = new HashMap<>();
    private final List<Mob> brood = new ArrayList<>();
    private Vec3 home = Vec3.ZERO, lair = Vec3.ZERO, toOmori = new Vec3(-1, 0, 0), way = new Vec3(-1, 0, 0), from = Vec3.ZERO, middle = Vec3.ZERO;
    private int actTicks, waits = 40, eating = -1, sheds, meals, bites;
    /** Where whoever it is after is (nobody to go after any more: where they last were). */
    private Vec3 prey = Vec3.ZERO;
    /** When a bite of its own was last over (its own tickCount). */
    private int bitten;
    private double turned;
    private boolean struck;
    /** In which fifth of its HEART it was when it last shook (or came back up to). */
    private int part = PARTS;
    private int feast, feastIn = FEAST_FIRST;
    private float heartFrom;
    private Act before = Act.CRAWL;
    private final Pace pace = new Pace();
    private final Turns turns = new Turns();
    /** Whether the bite it is at is the one its coils end with. */
    private boolean coiled;
    @Nullable
    private final ServerBossEvent bossBar;
    /** Client: when (its own tickCount) its act last changed. */
    private int actSince;

    public KingCrawler(EntityType<? extends KingCrawler> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = CrawlerKind.KING.orbs();
        bossBar = level.isClientSide ? null : new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 80).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    public FoeKind foeKind() {
        return CrawlerKind.KING;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACT, 0);
        builder.define(MARK, new Vector3f());
        builder.define(MARK_TO, new Vector3f());
        builder.define(MOUTH, 0F);
        builder.define(PIECES, SEGMENTS);
        builder.define(WARNS, 0);
    }

    public Act act() {
        return Act.values()[Mth.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
    }

    private void setAct(Act act) {
        coiled &= act == Act.BITE;
        FoeSkill skill = coiled ? BlackSpaceSheets.CRAWLER_COIL : skillOf(act);
        entityData.set(WARNS, skill == null ? 0 : rules().warning(skill, blowAt(act)));
        entityData.set(ACT, act.ordinal());
        actTicks = 0;
        pace.begins();
        struck = false;
        from = position();
        heartFrom = getHealth();
        if (act == Act.CRAWL) {
            waits = rules().wait(Math.round((WAIT + random.nextInt(WAIT_MORE)) * (1 - 0.45F * angry())));
        }
    }

    /** What of its (foe/book/BlackSpaceSheets) that is; null: none. */
    @Nullable
    private static FoeSkill skillOf(Act act) {
        return switch (act) {
            case BITE -> BlackSpaceSheets.CRAWLER_BITE;
            case CHARGE -> BlackSpaceSheets.CRAWLER_CHARGE;
            case BURROW -> BlackSpaceSheets.CRAWLER_BURROW;
            case COIL -> BlackSpaceSheets.CRAWLER_COIL;
            case EAT -> BlackSpaceSheets.CRAWLER_EAT;
            case FEAST -> BlackSpaceSheets.CRAWLER_FEAST;
            case SHAKE -> BlackSpaceSheets.CRAWLER_BROOD;
            default -> null;
        };
    }

    /** So far into it as it comes (ticks) its blow is (0: none that is seen coming). */
    private static int blowAt(Act act) {
        return switch (act) {
            case BITE -> BITE_LANDS;
            case CHARGE -> CHARGES;
            case BURROW -> ERUPTED;
            case COIL -> COILS;
            default -> 0;
        };
    }

    /** How long its charge is marked now: the less HEART it has, the less. */
    private int charges() {
        return Math.round(CHARGES * (1 - 0.25F * angry()));
    }

    /** Client: how far into what it does it is (ticks): its blow when it lands, for however long it is seen coming. */
    public float actAge(float partialTick) {
        return Pace.age(tickCount - actSince + partialTick, blowAt(act()), entityData.get(WARNS));
    }

    /** Client: whether it gets to that tick of what it does in this one of the game's. */
    public boolean reaches(int tick) {
        return actAge(0) >= tick && (tickCount == actSince || actAge(-1) < tick);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) {
            actSince = tickCount;
        }
    }

    public Vec3 mark() {
        return new Vec3(entityData.get(MARK));
    }

    public Vec3 markTo() {
        return new Vec3(entityData.get(MARK_TO));
    }

    private void mark(Vec3 at, Vec3 to) {
        entityData.set(MARK, at.toVector3f());
        entityData.set(MARK_TO, to.toVector3f());
    }

    public float mouth() {
        return entityData.get(MOUTH);
    }

    private void mouth(float open) {
        entityData.set(MOUTH, Mth.lerp(0.45F, mouth(), open));
    }

    public int piecesLeft() {
        return entityData.get(PIECES);
    }

    /** Whether it fights now: come, not beaten. */
    public boolean fights() {
        return act() != Act.COME && isAlive();
    }

    /** For tests: those it has shaken off, still there. */
    public List<Mob> broodForTests() {
        return brood;
    }

    public List<CrawlerSegment> piecesForTests() {
        return pieces;
    }

    private float angry() {
        return 1 - getHealth() / getMaxHealth();
    }

    /** How fast it goes, against how fast it does as it comes. */
    private double quick() {
        return rules().times(FoeStat.SPEED);
    }

    private double floor() {
        return home.y;
    }

    // ---------------------------------------------------------------- not a mob of the world's

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(3);
    }

    static void gore(Entity of, int many, double wide) {
        if (of.level() instanceof ServerLevel level) {
            double y = of.getY() + of.getBbHeight() / 2;
            level.sendParticles(new DustParticleOptions(GORE, 1.7F), of.getX(), y, of.getZ(), many, wide, wide * 0.7, wide, 0.02);
        }
    }

    private void earth(Vec3 at, int many, double wide) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(EARTH, 2), at.x, floor() + 0.2, at.z, many, wide, 0.25, wide, 0.05);
            level.sendParticles(new DustParticleOptions(GORE, 1.4F), at.x, floor() + 0.2, at.z, many / 2, wide, 0.25, wide, 0.05);
        }
    }

    // ---------------------------------------------------------------- its body

    /** Under there, its body straight down behind it. */
    void comes(Vec3 key, ServerPlayer near) {
        home = key;
        feastIn = rules().wait(BlackSpaceSheets.CRAWLER_FEAST, FEAST_FIRST);
        Vec3 off = near.position().subtract(key).multiply(1, 0, 1);
        toOmori = off.lengthSqr() < 0.01 ? new Vec3(-1, 0, 0) : off.normalize();
        way = toOmori;
        lair = CrawlerFight.within(key.add(toOmori.scale(-BEHIND)), 1.3);
        setPos(lair.x, key.y - UNDER, lair.z);
        for (double down = 0; down < (SEGMENTS + 2) * APART; down += STEP) {
            trail.add(position().add(0, -down, 0));
        }
        looks(toOmori);
    }

    void body(ServerLevel level) {
        for (int i = 0; i < SEGMENTS; i++) {
            CrawlerSegment piece = CrawlerEntities.SEGMENT.get().create(level);
            if (piece == null) {
                return;
            }
            piece.of(this, i);
            Vec3 at = along((i + 1) * APART + 0.35);
            piece.moveTo(at.x, at.y, at.z, 0, 0);
            piece.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null);
            piece.setOmoriLevel(omoriLevel());
            level.addFreshEntity(piece);
            pieces.add(piece);
        }
    }

    /** Where its head was so far back along where it has been. */
    private Vec3 along(double back) {
        double at = back / STEP;
        int i = Mth.clamp((int) at, 0, trail.size() - 1), next = Math.min(i + 1, trail.size() - 1);
        return trail.get(i).lerp(trail.get(next), Mth.clamp(at - i, 0, 1));
    }

    /** Its head there: where it has been kept, a place each STEP. */
    private void goes(Vec3 to) {
        Vec3 last = trail.isEmpty() ? position() : trail.get(0), off = to.subtract(last);
        int steps = (int) (off.length() / STEP);
        for (int i = 1; i <= steps; i++) {
            trail.add(0, last.add(off.scale(i * STEP / off.length())));
        }
        int most = (int) ((SEGMENTS + 3) * APART / STEP);
        while (trail.size() > most) {
            trail.remove(trail.size() - 1);
        }
        setPos(to);
    }

    /** Each piece where the head was, looking along it. */
    private void follows() {
        for (int i = 0; i < pieces.size(); i++) {
            CrawlerSegment piece = pieces.get(i);
            double back = (i + 1) * APART + 0.35;
            Vec3 at = along(back), ahead = along(back - 0.8).subtract(along(back + 0.8));
            // (Shaking: each its own way.)
            if (act() == Act.SHAKE || !isAlive()) {
                double k = 0.22, t = tickCount * 2.3 + i * 1.9;
                at = at.add(Math.sin(t) * k, Math.abs(Math.sin(t * 0.7)) * k, Math.cos(t * 1.3) * k);
            }
            float yaw = ahead.horizontalDistanceSqr() < 1e-3 ? piece.getYRot() : (float) Math.toDegrees(Math.atan2(-ahead.x, ahead.z));
            piece.moveTo(at.x, at.y, at.z, yaw, (float) -Math.toDegrees(Math.atan2(ahead.y, ahead.horizontalDistance())));
            piece.yBodyRot = yaw;
            piece.setYHeadRot(yaw);
            piece.setHealth(Math.max(1, piece.getMaxHealth() * getHealth() / getMaxHealth()));
        }
    }

    private void looks(Vec3 to) {
        if (to.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            setYRot(yaw);
            yBodyRot = yaw;
            setYHeadRot(yaw);
        }
        setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.max(1e-3, to.horizontalDistance()))));
    }

    /** On along the ground, turned towards there no faster than so many degrees a tick. */
    private void towards(Vec3 to, double speed, double turns) {
        Vec3 off = to.subtract(position()).multiply(1, 0, 1);
        if (off.lengthSqr() > 1e-3) {
            double want = Math.atan2(off.z, off.x), now = Math.atan2(way.z, way.x);
            double by = Mth.clamp(Mth.wrapDegrees(Math.toDegrees(want - now)), -turns, turns);
            now += Math.toRadians(by);
            way = new Vec3(Math.cos(now), 0, Math.sin(now));
        }
        Vec3 at = CrawlerFight.within(position().add(way.scale(speed)), 1.3);
        // (Up out of the ground, or down onto it, a little each tick.)
        double y = position().y + Mth.clamp(floor() - position().y, -0.45, 0.45);
        goes(new Vec3(at.x, y, at.z));
        looks(way);
    }

    // ---------------------------------------------------------------- every tick

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level) || bossBar == null) {
            return;
        }
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        brood.removeIf(m -> m.isRemoved() || !m.isAlive());
        if (!isAlive()) {
            follows();
            return;
        }
        ServerPlayer target = CrawlerFight.nearest(level, position(), this::after);
        if (act() == Act.COME) {
            actTicks++;
            comes(level);
        } else if (target == null && (act() == Act.CRAWL || CrawlerFight.fighters(level).isEmpty())) {
            actTicks++;
        } else {
            // (Those there none of them to go after, as set: what it is at done with all the same, up out of the ground too.)
            prey = target == null ? prey : target.position();
            leaks();
            feastIn--;
            part = Math.max(part, partNow());
            Act was = act();
            int comes = was == Act.CHARGE ? charges() : blowAt(was), set = was == Act.CHARGE ? rules().warning(BlackSpaceSheets.CRAWLER_CHARGE, comes) : entityData.get(WARNS);
            for (int n = pace.steps(actTicks, comes, set); n > 0 && act() == was; n--) {
                actTicks++;
                does(level, prey);
            }
            touches(level);
        }
        follows();
    }

    private void does(ServerLevel level, Vec3 target) {
        switch (act()) {
            case CRAWL -> crawls(target);
            case BITE -> bites();
            case CHARGE -> charges(target);
            case STUNNED -> stunned();
            case BURROW -> burrows(level, target);
            case COIL -> coils(target);
            case EAT, FEAST -> eats(level);
            case SHAKE -> shakes(level);
            default -> {
            }
        }
    }

    private void leaks() {
        if (random.nextFloat() < angry() * 0.7F) {
            gore(pieces.isEmpty() ? this : pieces.get(random.nextInt(pieces.size())), 2, 0.7);
        }
    }

    /** Up out of the ground behind the key, down on it, the key eaten; up, its roar, and down before OMORI. */
    private void comes(ServerLevel level) {
        int t = actTicks;
        if (t < BURSTS) {
            if (t % 7 == 1) {
                level.playSound(null, home.x, home.y, home.z, sound("whitespace.rumble"), net.minecraft.sounds.SoundSource.HOSTILE, 0.5F + t * 0.03F, 0.7F);
            }
            earth(lair, 2 + t / 4, 0.4 + t * 0.02);
            mouth(1);
            return;
        }
        if (t == BURSTS) {
            playSe("blackspace.se.se_impact_double", 2, 0.6F);
            playSe("blackspace.se.se_bs_creature", 2, 0.8F);
            earth(lair, 90, 1.4);
        }
        Vec3 aside = new Vec3(-toOmori.z, 0, toOmori.x);
        if (t <= UP) {
            // Out of the ground behind the key, straight up, leaning over it.
            double k = ease((t - BURSTS) / (double) (UP - BURSTS));
            goes(new Vec3(lair.x, home.y - UNDER + (UNDER + OVER) * k, lair.z).add(toOmori.scale(1.2 * k * k)));
            looks(new Vec3(toOmori.x, 2.6 * (1 - k) - 0.5 * k, toOmori.z));
            mouth(0.3F);
            return;
        }
        if (t < LUNGES) {
            // The key seen: its mouth opening over it.
            setPos(new Vec3(lair.x, home.y + OVER, lair.z).add(toOmori.scale(1.2)).add(aside.scale(Math.sin((t - UP) * 0.4) * 0.15)));
            looks(new Vec3(toOmori.x, -0.8, toOmori.z));
            mouth(1);
            if (t == UP + 2) {
                playSe("blackspace.se.se_bs_scare2", 1.4F, 0.6F);
            }
            return;
        }
        if (t <= SWALLOWS) {
            // Down on it.
            double k = (t - LUNGES) / (double) (SWALLOWS - LUNGES);
            Vec3 over = new Vec3(lair.x, home.y + OVER, lair.z).add(toOmori.scale(1.2)), to = home.add(toOmori.scale(-0.9));
            goes(over.lerp(to, k * k));
            looks(new Vec3(toOmori.x, -1.1 * (1 - k), toOmori.z));
            entityData.set(MOUTH, t == SWALLOWS ? 0F : 1F);
            if (t == SWALLOWS) {
                playSe("blackspace.se.se_impact2", 2, 0.6F);
                playSe("something.se.se_bs_popping", 1.6F, 0.5F);
                earth(home, 40, 1.2);
                glitchBurst(40);
            }
            return;
        }
        if (t < REARS) {
            // The key eaten: chewed.
            mouth((t - SWALLOWS) % 6 < 3 ? 0.5F : 0);
            if ((t - SWALLOWS) % 6 == 0) {
                playSe("blackspace.se.se_bs_glitchyoop", 1, 0.6F);
                glitchBurst(12);
            }
            return;
        }
        if (t <= REARED) {
            double k = ease((t - REARS) / (double) (REARED - REARS));
            Vec3 to = home.add(toOmori.scale(-0.9)), up = home.add(toOmori.scale(0.6)).add(0, RISES, 0);
            goes(to.lerp(up, k));
            looks(new Vec3(toOmori.x, 0.7 * (1 - k), toOmori.z));
            mouth(0);
            return;
        }
        if (t < COMES_DOWN) {
            // There, swaying; its roar.
            setPos(home.add(toOmori.scale(0.6)).add(0, RISES, 0).add(aside.scale(Math.sin((t - REARED) * 0.17) * 0.35)));
            looks(new Vec3(toOmori.x, t < ROARS ? -0.15 : -0.45, toOmori.z));
            mouth(t < ROARS - 3 ? 0.1F : 1);
            if (t == ROARS) {
                playSe("abyss.ba_roar", 3, 0.6F);
                playSe("blackspace.se.se_bs_creature", 2.4F, 0.55F);
                gore(this, 60, 1.4);
            }
            return;
        }
        if (t == COMES_DOWN) {
            from = position();
            trail.add(0, from);
        }
        double k = Math.min(1, (t - COMES_DOWN) / (double) (COME - COMES_DOWN - 3));
        Vec3 lands = CrawlerFight.within(home.add(toOmori.scale(4.6)), 1.3);
        Vec3 at = from.lerp(lands, k).add(0, (RISES) * (1 - k * k) - RISES * (1 - k), 0);
        Vec3 step = at.subtract(position());
        goes(at);
        if (step.lengthSqr() > 1e-3) {
            looks(step);
        }
        mouth(0.2F);
        if (t == COME - 3) {
            playSe("blackspace.se.se_impact_double", 1.8F, 0.7F);
            earth(lands, 50, 1.6);
        }
        if (t >= COME) {
            way = toOmori;
            setAct(Act.CRAWL);
            waits = rules().wait(30);
        }
    }

    private static double ease(double k) {
        k = Mth.clamp(k, 0, 1);
        return 1 - (1 - k) * (1 - k);
    }

    /** Which part of its HEART it is in: PARTS, whole; 1, the last. */
    private int partNow() {
        return Mth.clamp(PARTS - (int) ((1 - getHealth() / getMaxHealth()) / EACH + 1e-3F), 1, PARTS);
    }

    /**
     * Those of {@code targets} that a skill, a toy or a follow-up done to many at once reaches: of each KING CRAWLER, the
     * first {@link #AT_ONCE} pieces there are among them, no more (the user, 2026-12-24: "haz que solo 4 piezas del crawler king
     * puedan ser targeteadas al mismo tiempo por las skills o items en area del jugador"). The server's and the client's the same.
     */
    public static java.util.List<net.minecraft.world.entity.LivingEntity> atOnce(java.util.List<net.minecraft.world.entity.LivingEntity> targets) {
        java.util.Map<Object, Integer> had = new java.util.HashMap<>();
        return targets.stream().filter(t -> {
            Object king = t instanceof KingCrawler ? t : t instanceof CrawlerSegment piece ? piece.king() : null;
            return king == null || had.merge(king, 1, Integer::sum) <= AT_ONCE;
        }).toList();
    }

    /** What is next. */
    private Act next(double far) {
        FoeRules rules = rules();
        if (feastIn <= 0 && rules.may(BlackSpaceSheets.CRAWLER_FEAST) && rules.many(BlackSpaceSheets.CRAWLER_FEAST) > 0 && getHealth() / getMaxHealth() < FEAST_FROM
                && CrawlerFight.bodiesLeft() >= FEAST_LEAST && random.nextFloat() < 0.6F) {
            return Act.FEAST;
        }
        if (getHealth() / getMaxHealth() < 0.8F && meals < 2 && turns.may(rules, BlackSpaceSheets.CRAWLER_EAT, tickCount)
                && (turns.due(rules, BlackSpaceSheets.CRAWLER_EAT, tickCount) || random.nextFloat() < 0.4F) && CrawlerFight.nearestBody(position(), 26) >= 0) {
            return Act.EAT;
        }
        float r = random.nextFloat();
        Act next = far > 9 ? r < 0.55F ? Act.CHARGE : r < 0.9F ? Act.BURROW : Act.COIL : r < 0.36F ? Act.COIL : r < 0.7F ? Act.BURROW : Act.CHARGE;
        return asSet(next == before ? next == Act.CHARGE ? Act.BURROW : Act.CHARGE : next);
    }

    private static final List<Act> THREE = List.of(Act.CHARGE, Act.BURROW, Act.COIL);

    /** That one of the three, if it does it and it is its turn; else another of them; none: on along the ground, biting. */
    private Act asSet(Act next) {
        FoeRules rules = rules();
        for (Act one : THREE) {
            if (one != before && turns.due(rules, skillOf(one), tickCount)) {
                return one;
            }
        }
        if (turns.may(rules, skillOf(next), tickCount)) {
            return next;
        }
        List<Act> others = THREE.stream().filter(one -> turns.may(rules, skillOf(one), tickCount)).toList();
        return others.stream().filter(one -> one != before).findFirst().orElse(others.isEmpty() ? Act.CRAWL : others.getFirst());
    }

    private void crawls(Vec3 target) {
        mouth(0.12F + 0.12F * Mth.sin(tickCount * 0.3F));
        double far = target.subtract(position()).horizontalDistance();
        if (partNow() < part && !rules().may(BlackSpaceSheets.CRAWLER_BROOD)) {
            part = partNow();
        } else if (partNow() < part) {
            setAct(Act.SHAKE);
            return;
        }
        if (forced != null) {
            Act next = forced;
            forced = null;
            starts(next, target);
            return;
        }
        if (holdForTests) {
            return;
        }
        if (actTicks % 26 == 1) {
            playSe("blackspace.se.se_bs_strange_movement", 0.7F, 0.5F);
        }
        // Winding, as a snake goes.
        double side = Math.sin(tickCount * 0.16) * Math.min(3, far * 0.35);
        Vec3 to = target.subtract(position()).multiply(1, 0, 1).normalize();
        towards(target.add(new Vec3(-to.z, 0, to.x).scale(side)), SPEED * (1 + 0.5 * angry()) * quick(), 9);
        // (A bite: so long after the last of them, as set, whatever it has been at since; along the ground first, as it comes.)
        int again = rules().waitBasic(BITE_AGAIN), first = Math.min(again, rules().wait(BITE_AGAIN));
        if (far < 4.4 && way.dot(to) > 0.6 && actTicks >= first && tickCount - bitten >= again && bites < 2) {
            starts(Act.BITE, target);
        } else if (actTicks >= waits || bites >= 2 && actTicks >= rules().wait(BITE_AGAIN)) {
            starts(next(far), target);
        }
    }

    private void starts(Act act, Vec3 target) {
        bites = act == Act.BITE ? bites + 1 : 0;
        if (act != Act.BITE) {
            meals = act == Act.EAT ? meals + 1 : 0;
            before = act;
        }
        if (skillOf(act) != null) {
            turns.done(skillOf(act), tickCount);
        }
        setAct(act);
        Vec3 to = target.subtract(position()).multiply(1, 0, 1);
        Vec3 at = to.lengthSqr() < 0.01 ? way : to.normalize();
        switch (act) {
            case BITE -> {
                way = at;
                playSe("blackspace.se.se_bs_scare2", 1, 0.7F);
            }
            case CHARGE -> {
                way = at;
                mark(position(), CrawlerFight.within(position().add(at.scale(CHARGE_FAR)), 1.3));
                playSe("blackspace.se.se_bs_creature", 1.8F, 1.1F);
            }
            case BURROW -> {
                mark(Vec3.ZERO, Vec3.ZERO);
                playSe("whitespace.rumble", 1.4F, 0.8F);
            }
            case COIL -> {
                middle = CrawlerFight.within(target, 4.2);
                Vec3 out = position().subtract(middle);
                turned = Math.atan2(out.z, out.x);
                mark(middle, middle);
                playSe("blackspace.se.se_bs_strange_movement", 1.6F, 0.4F);
            }
            case EAT, FEAST -> {
                feast = act == Act.FEAST ? rules().many(BlackSpaceSheets.CRAWLER_FEAST, FEAST_LEAST + random.nextInt(FEAST_MOST - FEAST_LEAST + 1)) : 1;
                eating = CrawlerFight.nearestBody(position(), act == Act.FEAST ? 200 : 60);
                if (eating < 0) {
                    setAct(Act.CRAWL);
                } else if (act == Act.FEAST) {
                    feastIn = rules().wait(BlackSpaceSheets.CRAWLER_FEAST, FEAST_AGAIN);
                    playSe("abyss.ba_roar", 2, 0.8F);
                }
            }
            default -> {
            }
        }
    }

    private void over() {
        setAct(Act.CRAWL);
    }

    /** Its head's mouth there: whoever is in it hurt, thrown that way. */
    private boolean hits(Vec3 at, double reach, float share, Vec3 along, double up) {
        boolean any = false;
        for (ServerPlayer player : CrawlerFight.fighters((ServerLevel) level())) {
            if (strikes(player) && player.position().subtract(at).horizontalDistance() < reach && Math.abs(player.getY() - at.y) < 2.6
                    && player.hurt(damageSources().mobAttack(this), damageTo(player, share))) {
                player.setDeltaMovement(along.x, up, along.z);
                player.hurtMarked = true;
                gore(player, 14, 0.4);
                any = true;
            }
        }
        return any;
    }

    private void bites() {
        if (actTicks <= BITES) {
            // Its head back and up, its mouth open.
            double k = ease(actTicks / (double) BITES);
            setPos(from.add(way.scale(-1.1 * k)).add(0, 1.2 * k, 0));
            looks(way.add(0, -0.3 * k, 0));
            mouth(1);
        } else if (actTicks <= BITTEN) {
            double k = (actTicks - BITES) / (double) (BITTEN - BITES);
            Vec3 at = CrawlerFight.within(from.add(way.scale(-1.1 + 4.2 * k)), 1.3);
            setPos(at.x, floor() + 1.2 * (1 - k), at.z);
            looks(way);
            if (!struck && k > 0.4) {
                struck = hits(position().add(way.scale(1.1)), 2, rules().share(coiled ? BlackSpaceSheets.CRAWLER_COIL : BlackSpaceSheets.CRAWLER_BITE), way.scale(0.7), 0.32);
            }
            if (actTicks == BITTEN) {
                mouth(0);
                playSe("blackspace.se.se_impact2", 1.4F, 0.8F);
                Vec3 now = position();
                setPos(from);
                goes(now);
            }
        } else {
            mouth(0);
            if (actTicks >= BITE_OVER) {
                bitten = coiled ? bitten : tickCount;
                over();
            }
        }
    }

    private void charges(Vec3 target) {
        int sets = charges();
        if (actTicks < sets) {
            // Drawn back, its lane marked; after OMORI till the last of it.
            if (actTicks < sets - 9) {
                Vec3 to = target.subtract(from).multiply(1, 0, 1);
                if (to.lengthSqr() > 0.5) {
                    way = way.lerp(to.normalize(), 0.3).normalize();
                }
                mark(from, CrawlerFight.within(from.add(way.scale(CHARGE_FAR)), 1.3));
            }
            setPos(from.add(way.scale(-0.9 * ease(actTicks / (double) sets))).add(Math.sin(actTicks * 2.1) * 0.07, 0, 0));
            looks(way);
            mouth(0.8F);
            return;
        }
        if (actTicks == sets) {
            setPos(from);
            playSe("abyss.ba_roar", 1.6F, 1);
        }
        mouth(1);
        double speed = CHARGE_SPEED * quick();
        Vec3 to = markTo(), left = to.subtract(position()).multiply(1, 0, 1);
        boolean ends = left.length() <= speed;
        Vec3 at = ends ? to : position().add(left.normalize().scale(speed));
        goes(new Vec3(at.x, floor(), at.z));
        looks(way);
        earth(position(), 6, 0.9);
        // (All along where it has gone in this tick: a step of its, as it comes, or more.)
        for (double back = 0; back == 0 || back < speed - 0.5; back += 1.5) {
            hits(position().add(way.scale(0.8 - back)), 2, rules().share(BlackSpaceSheets.CRAWLER_CHARGE), way.scale(1.1).add(way.z * 0.3, 0, -way.x * 0.3), 0.45);
        }
        if (ends || actTicks > CHARGED / Mth.clamp(quick(), 0.25, 1) + sets) {
            // (Its lane cut short: the end of the ground there, and its head against it.)
            boolean wall = ends && to.subtract(from).horizontalDistance() < CHARGE_FAR - 0.5;
            if (wall) {
                playSe("blackspace.se.se_impact_double", 2.2F, 0.6F);
                earth(position(), 50, 1.4);
                setAct(Act.STUNNED);
            } else {
                over();
            }
        }
    }

    private void stunned() {
        mouth(0.5F);
        setXRot(12);
        if (level() instanceof ServerLevel level && actTicks % 4 == 0) {
            double a = actTicks * 0.35;
            level.sendParticles(ParticleTypes.CRIT, getX() + Math.cos(a) * 1.2, getY() + 3.3, getZ() + Math.sin(a) * 1.2, 4, 0.1, 0.1, 0.1, 0.02);
        }
        if (actTicks >= rules().lasts(BlackSpaceSheets.CRAWLER_CHARGE, STUN)) {
            way = way.scale(-1);
            over();
        }
    }

    private void burrows(ServerLevel level, Vec3 target) {
        int t = actTicks;
        if (t <= DOWN) {
            // Up a little and over, head first into the ground.
            double k = t / (double) DOWN;
            Vec3 flat = CrawlerFight.within(from.add(way.scale(3.4 * k)), 1.3);
            double y = floor() + (k < 0.35 ? 1.5 * Math.sin(k / 0.35 * Math.PI / 2) : 1.5 - 7.5 * (k - 0.35) / 0.65);
            Vec3 at = new Vec3(flat.x, y, flat.z), step = at.subtract(position());
            goes(at);
            looks(step);
            mouth(0.6F);
            if (y < floor() + 0.8) {
                earth(at, 10, 1);
            }
            return;
        }
        if (t < ERUPTS) {
            // Under the ground, after OMORI: the earth over it; the mark, set, where it will come up.
            Vec3 to = CrawlerFight.within(t < SETS ? target : mark(), 2), off = to.subtract(position()).multiply(1, 0, 1);
            double step = Math.min(off.length(), t < SETS ? (0.42 + 0.2 * angry()) * quick() : 0.6);
            Vec3 at = off.length() < 0.05 ? position() : position().add(off.normalize().scale(step));
            // (Its body all under before its head goes on up: deeper till then.)
            goes(new Vec3(at.x, Math.max(floor() - 9, position().y - 0.4), at.z));
            if (t < SETS) {
                Vec3 on = new Vec3(at.x, floor(), at.z);
                mark(on, on);
            }
            earth(mark(), 4, 0.8);
            if (t % 8 == 0) {
                level.playSound(null, mark().x, floor(), mark().z, sound("whitespace.rumble"), net.minecraft.sounds.SoundSource.HOSTILE, 1.1F, 0.9F);
            }
            mouth(1);
            if (t == ERUPTS - 1) {
                goes(new Vec3(mark().x, position().y, mark().z));
            }
            return;
        }
        int up = t - ERUPTS;
        Vec3 on = mark();
        if (up <= 8) {
            double k = ease(up / 8.0), y = Mth.lerp(k, floor() - 9, floor() + 5);
            goes(new Vec3(on.x, y, on.z));
            looks(new Vec3(way.x * 0.05, 1, way.z * 0.05));
            if (up == 3) {
                playSe("blackspace.se.se_impact_double", 2.2F, 0.7F);
                playSe("blackspace.se.se_bs_creature", 1.8F, 0.9F);
                earth(on, 90, 1.7);
                hits(on, ERUPT_HALF + 0.3, rules().share(BlackSpaceSheets.CRAWLER_BURROW), new Vec3(random.nextGaussian() * 0.25, 0, random.nextGaussian() * 0.25), 0.95);
                Vec3 to = target.subtract(on).multiply(1, 0, 1);
                way = to.lengthSqr() < 0.2 ? way : to.normalize();
                from = on;
            }
            return;
        }
        // Over, and down along the ground again.
        double k = Math.min(1, (up - 8) / 14.0);
        Vec3 flat = CrawlerFight.within(from.add(way.scale(5.5 * k)), 1.3);
        Vec3 at = new Vec3(flat.x, floor() + 5 * (1 - k * k) + 1.4 * Math.sin(k * Math.PI), flat.z), step = at.subtract(position());
        goes(at);
        if (step.lengthSqr() > 1e-3) {
            looks(step);
        }
        mouth(0.3F);
        if (k == 1 && up == 22) {
            earth(at, 30, 1.2);
            playSe("blackspace.se.se_impact2", 1.4F, 0.6F);
        }
        if (t >= ERUPT_OVER) {
            over();
        }
    }

    private void coils(Vec3 target) {
        double k = actTicks / (double) COILS, r = Mth.lerp(Math.min(1, k), COIL_FROM, COIL_TO), speed = (0.62 + 0.2 * angry()) * quick();
        turned += speed / r;
        Vec3 ring = middle.add(Math.cos(turned) * r, 0, Math.sin(turned) * r);
        // (To its ring first, if it is far from it.)
        Vec3 off = ring.subtract(position()).multiply(1, 0, 1);
        double step = Math.min(off.length(), speed + 0.25);
        Vec3 at = off.length() < 1e-3 ? position() : position().add(off.normalize().scale(step));
        goes(new Vec3(CrawlerFight.within(at, 1.3).x, floor(), CrawlerFight.within(at, 1.3).z));
        way = off.length() < 1e-3 ? way : off.normalize();
        looks(way);
        mouth(0.3F);
        if (actTicks % 20 == 1) {
            playSe("blackspace.se.se_bs_strange_movement", 1.1F, 0.5F + 0.3F * (float) k);
        }
        if (actTicks >= COILS) {
            // At its middle, wherever OMORI is of it.
            Vec3 to = middle.subtract(position()).multiply(1, 0, 1);
            Vec3 there = target.distanceTo(middle) < COIL_TO + 1 ? target.subtract(position()).multiply(1, 0, 1) : to;
            way = there.lengthSqr() < 0.1 ? way : there.normalize();
            coiled = true;
            setAct(Act.BITE);
            playSe("blackspace.se.se_bs_scare2", 1.2F, 0.6F);
        }
    }

    private void eats(ServerLevel level) {
        boolean feasts = act() == Act.FEAST;
        List<Vec3> bodies = CrawlerFight.bodies();
        if (eating < 0 || eating >= bodies.size() || !CrawlerFight.thereStill(eating) && !struck || actTicks > (feasts ? 240 : 160)
                || !feasts && heartFrom - getHealth() > getMaxHealth() * LETS_BE) {
            if (!feasts && heartFrom - getHealth() > getMaxHealth() * LETS_BE) {
                playSe("blackspace.se.se_bs_little_scream", 1.2F, 0.5F);
            }
            over();
            return;
        }
        Vec3 at = bodies.get(eating);
        if (!struck) {
            towards(at, SPEED * (feasts ? FEAST_SPEED : 1.35) * (1 + 0.4 * angry()) * quick(), feasts ? 24 : 15);
            double far = at.subtract(position()).horizontalDistance();
            mouth(far < 5 ? 1 : 0.4F);
            if (far < 1.7) {
                struck = true;
                actTicks = 100;
                CrawlerFight.eats(level, eating);
                // (As HEART is shown.)
                heal(eaten(feasts ? BlackSpaceSheets.CRAWLER_FEAST : BlackSpaceSheets.CRAWLER_EAT) / heartScale());
                feast--;
                heartFrom = getHealth();
                playSe("something.se.se_bs_popping", 1.8F, 0.5F);
                playSe("blackspace.se.se_bs_glitchyoop", 1.2F, 0.7F);
                level.sendParticles(new DustParticleOptions(GORE, 2), at.x, at.y + 0.5, at.z, 40, 0.7, 0.3, 0.7, 0.05);
                level.sendParticles(ParticleTypes.HEART, getX(), getY() + 3, getZ(), 6, 1, 0.4, 1, 0);
                level.sendParticles(new DustParticleOptions(LEAF, 1.6F), getX(), getY() + 1.4, getZ(), 40, 1.4, 1, 1.4, 0);
            }
            return;
        }
        // Chewing.
        mouth(actTicks % 6 < 3 ? 0.7F : 0);
        if (actTicks % 6 == 0) {
            gore(this, 6, 0.6);
            playSe("something.se.se_bs_popping", 0.8F, 0.7F);
        }
        if (feasts && feast > 0 && actTicks >= 110) {
            // On to the next.
            eating = CrawlerFight.nearestBody(position(), 200);
            struck = false;
            actTicks = 0;
        } else if (actTicks >= 122) {
            over();
        }
    }

    /** The HEART a body gives it back: the same part of its own whatever its level and its HEART are set to. */
    private float eaten(FoeSkill eats) {
        float level = omoriLevel() == CrawlerKind.LEVEL ? 1 : omoriHit(OmoriStats.defaultsForLevel(omoriLevel())) / omoriHit(OmoriStats.defaultsForLevel(CrawlerKind.LEVEL));
        return EATEN * level * rules().times(FoeStat.HEART) * rules().power(eats);
    }

    /** Shaking all over: some of those it is made of come off, and get up. */
    private void shakes(ServerLevel level) {
        if (actTicks == 1) {
            part--;
            sheds = 0;
            playSe("abyss.ba_roar", 2, 1.2F);
            playSe("mari.distort", 1.2F, 0.7F);
        }
        setPos(from.add(Math.sin(actTicks * 2.2) * 0.25, Math.abs(Math.sin(actTicks * 0.9)) * 0.3, Math.cos(actTicks * 2.7) * 0.25));
        mouth(1);
        if (actTicks % 3 == 0) {
            gore(pieces.get(random.nextInt(pieces.size())), 10, 0.9);
        }
        if (actTicks == 14) {
            FoeSkill shakes = BlackSpaceSheets.CRAWLER_BROOD;
            int moles = rules().many(shakes, 1 + random.nextInt(MOLES)), faceless = rules().many(shakes, 1 + random.nextInt(FACELESS));
            for (int i = 0; i < moles + faceless && brood.size() < rules().many(shakes, BROOD); i++) {
                sheds(level, i < faceless);
            }
            glitchBurst(40);
        }
        if (actTicks >= SHAKES) {
            setPos(from);
            over();
        }
    }

    private void sheds(ServerLevel level, boolean faceless) {
        CrawlerSegment of = pieces.get(random.nextInt(pieces.size()));
        double turn = random.nextDouble() * Math.PI * 2;
        Vec3 out = new Vec3(Math.cos(turn), 0, Math.sin(turn)), at = CrawlerFight.within(of.position().add(out.scale(1.7)), 0.8);
        Mob one;
        if (faceless) {
            FacelessMob mob = FacelessEntities.FACELESS.get().create(level);
            if (mob == null) {
                return;
            }
            mob.shaken(FacelessMob.Who.values()[random.nextInt(FacelessMob.Who.values().length)]);
            one = mob;
        } else {
            one = GlitchEntities.SPROUT_MOLE.get().create(level);
        }
        if (one == null) {
            return;
        }
        one.moveTo(at.x, at.y + 1.1, at.z, random.nextFloat() * 360, 0);
        if (one instanceof GlitchSproutMole mole) {
            mole.setOmoriLevel(mole.rules().level(FoePlace.CALLED, mole.getRandom()));
            mole.setRewardTimes(1);
        } else if (one instanceof FacelessMob mob) {
            mob.setOmoriLevel(mob.rules().level(FoePlace.CALLED, mob.getRandom()));
        }
        one.finalizeSpawn(level, level.getCurrentDifficultyAt(blockOf(at)), MobSpawnType.MOB_SUMMONED, null);
        one.setHealth(one.getMaxHealth());
        one.setPersistenceRequired();
        one.setDeltaMovement(out.x * 0.3, 0.42, out.z * 0.3);
        level.addFreshEntity(one);
        brood.add(one);
        sheds++;
        gore(one, 16, 0.4);
        playSe("something.se.se_bs_popping", 1, 0.8F + random.nextFloat() * 0.3F);
    }

    private static net.minecraft.core.BlockPos blockOf(Vec3 at) {
        return net.minecraft.core.BlockPos.containing(at);
    }

    /** Whoever is against its body is pushed off, and hurt a little, not each tick. */
    private void touches(ServerLevel level) {
        touched.values().removeIf(until -> until < tickCount);
        for (ServerPlayer player : CrawlerFight.fighters(level)) {
            if (!strikes(player)) {
                continue;
            }
            Entity against = null;
            for (int i = -1; i < pieces.size() && against == null; i++) {
                Entity piece = i < 0 ? this : pieces.get(i);
                Vec3 off = player.position().subtract(piece.position());
                if (off.horizontalDistance() < (i < 0 ? 1.6 : 1.3) && off.y < piece.getBbHeight() - 0.3 && off.y > -1.6) {
                    against = piece;
                }
            }
            if (against == null) {
                continue;
            }
            Vec3 off = player.position().subtract(against.position()).multiply(1, 0, 1);
            Vec3 out = off.lengthSqr() < 1e-3 ? new Vec3(-way.z, 0, way.x) : off.normalize();
            if (act() != Act.STUNNED && act() != Act.SHAKE && rules().may(BlackSpaceSheets.CRAWLER_TOUCH) && !touched.containsKey(player.getUUID())) {
                touched.put(player.getUUID(), tickCount + rules().wait(BlackSpaceSheets.CRAWLER_TOUCH, TOUCHES));
                player.hurt(damageSources().mobAttack(this), damageTo(player, rules().share(BlackSpaceSheets.CRAWLER_TOUCH)));
            }
            if (tickCount % 3 == 0) {
                player.setDeltaMovement(out.x * 0.42, 0.12, out.z * 0.42);
                player.hurtMarked = true;
            }
        }
    }

    // ---------------------------------------------------------------- hits, its bar, beaten

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if ((!fights() || getY() < floor() - 2) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            gore(this, 10, 1);
        }
        return hurt;
    }

    void bar(List<ServerPlayer> fighters) {
        if (bossBar == null) {
            return;
        }
        boolean shown = fights();
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (!shown || !fighters.contains(player)) {
                bossBar.removePlayer(player);
            }
        }
        if (shown) {
            fighters.stream().filter(p -> !bossBar.getPlayers().contains(p) && p.distanceToSqr(this) < BAR_RANGE * BAR_RANGE).forEach(bossBar::addPlayer);
        }
    }

    private void broodGone() {
        for (Mob one : brood) {
            if (one instanceof GlitchingFoe foe) {
                foe.glitchBurst(20);
            }
            one.discard();
        }
        brood.clear();
    }

    /** Nobody left there: it is gone. */
    void vanish() {
        pieces.forEach(Entity::discard);
        broodGone();
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && isDeadOrDying()) {
            playSe("abyss.ba_roar", 2.6F, 0.5F);
            mark(Vec3.ZERO, Vec3.ZERO);
            from = new Vec3(getX(), Math.max(getY(), floor()), getZ());
            broodGone();
        }
    }

    /** Beaten: it trembles, and its body bursts, piece after piece, from its tail to its head. */
    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        double k = deathTime / (double) DIES;
        setPos(from.add(Math.sin(deathTime * 2.2) * 0.2 * k, Math.abs(Math.sin(deathTime * 0.8)) * 0.4 * k, Math.cos(deathTime * 2.7) * 0.2 * k));
        entityData.set(MOUTH, (float) Math.abs(Math.sin(deathTime * 0.4)));
        int left = Mth.clamp((int) Math.ceil(SEGMENTS * (DIES - 14 - deathTime) / (double) (DIES - 34)), 0, SEGMENTS);
        while (pieces.size() > left) {
            CrawlerSegment last = pieces.remove(pieces.size() - 1);
            Vec3 at = last.position().add(0, 1, 0);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0);
            level.sendParticles(new DustParticleOptions(GORE, 2.6F), at.x, at.y, at.z, 60, 1, 0.8, 1, 0.2);
            last.playSe("something.se.se_bs_popping", 1.6F, 0.5F + 0.7F * (float) k);
            last.playSe("blackspace.se.se_impact2", 1, 0.8F);
            last.discard();
        }
        entityData.set(PIECES, pieces.size());
        if (deathTime == DIES - 14) {
            playSe("mari.distort", 1.6F, 0.8F);
        }
        if (deathTime >= DIES && !isRemoved()) {
            Vec3 at = position().add(0, 1.4, 0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            level.sendParticles(new DustParticleOptions(GORE, 3.4F), at.x, at.y, at.z, 380, 2.6, 2, 2.6, 0.4);
            level.sendParticles(new DustParticleOptions(LEAF, 2), at.x, at.y, at.z, 80, 2.2, 1.8, 2.2, 0.3);
            playSe("blackspace.se.se_impact_double", 2.4F, 0.5F);
            playSe("blackspace.se.se_bs_little_scream", 1.6F, 0.5F);
            gone();
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void gone() {
        CrawlerFight.won(this);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        super.remove(reason);
    }
}
