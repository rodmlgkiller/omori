package com.omori.omorimod.stranger;

import com.omori.omorimod.battle.BlackDoorSpit;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.LooseStranger;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.StrangerDuelPayload;
import com.omori.omorimod.network.StrangerLastPayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's last stand, the end of its second phase as far as it goes yet (the user, 2026-12-30: "en la fase 2 stranger
 * no podra bajar de 20 de vida, cuando llegue a 20 de vida se caera al suelo con la misma animacion de la parte de los
 * little ones pero esta vez solo saldra un indicador de area de peligro alrededor de stranger, 1 segundo despues
 * something gritara y con sus tentaculos golpeara a todas las direcciones [...] por ahora haz hasta aqui mientras yo
 * pienso el resto"): down on its hands and knees; its SOMETHING lashing all round it in three rings, each twice as wide
 * as the last and harder, the third shaking everything and leaving tendrils stuck in the floor, the walls and the ceiling;
 * then waiting; "I have you now" as one comes near; and a cutscene: the ceiling broken onto a red void, its light on
 * whoever is there, who falls to their knees and, OMORI, ends up seen and seeing as one of no OMORI class
 * (classes/OmoriUnmask). There it stays until the fight begins again. What is seen of it is the client's
 * (client/LastStandClient, client/stranger/LastStand...), from the ticks it sends.
 *
 * <p>As the user had it changed the same day: its tendrils whip the air every way, at nobody ("el ataque de los
 * tentaculos debe ser azotar al aire indiscriminadamente"), and go on striking whoever is within its ring ("que los
 * tentaculos sigan golpeando y sus ataques hagan mucho daño pero sobretodo que alejen muchisimo a los objetivos
 * golpeados"): a blow takes much and flings them far. And the ceiling is not torn open: the tendrils left in it shake,
 * it cracks and breaks as glass would ("en vez de abrir una grieta los tentaculos que ya haya en el techo comienzen a
 * agitarse y el techo se empieze a agritar hasta fracturarse como si estubiera hecho de cristal"), and the red beyond
 * lights the whole room ("que la luz roja ilumine toda la habitacion sin mostrar un degradado de luz entrando").
 *
 * <p>And what follows (the user, 2026-12-31, whole in docs/REVISION.md; its clock: {@link LastScene}): seven seconds from
 * the light in which they are hurt again and again, never under half a heart, onto all fours and flat on the floor, one of
 * BLACK SPACE's RED HANDS taking OMORI out of them at their back; STRANGER's lines to whoever is left; a door of BLACK
 * SPACE behind it, out of which OMORI's shell comes ({@link OmoriShell}), to its side, its knife raised; black; four
 * numbers; the RED HANDS; STRANGER gone, its black on the floor for those who were there ({@link StrangerStain}), its fight
 * won; OMORI's steps to whom it was, and they are OMORI again.
 *
 * <p>And, that all of it be laid out the same each time (the user, 2026-12-31: "entiendo que es muy dificil esta parte si
 * stranger se puede quedarse donde quiera asique creo que sera mas conveniente que hagas que something arrastre a
 * stranger siempre a la misma posicion cuando este caiga al suelo asi puedes medir bien lo que ocurre"): as it falls its
 * SOMETHING's tendrils go out to the middle of the stage and into its boards, and pull it there along them on its belly;
 * there it pushes itself up onto its hands and knees, and only then does its ring show and its attack's clock begin.
 */
public final class StrangerLastStand {

    /**
     * Where it is: not yet; fallen, and hauled to the middle of the stage; lashing; down, waiting; speaking; the cutscene;
     * what is left of it once STRANGER is taken (its own tick gone with it: StrangerFight's from then).
     */
    public enum Stage { NONE, HAULED, ATTACK, DOWN, SPEAKS, CUTSCENE, TAIL }

    /** What of its HEART it is never taken under in its second phase. */
    public static final float FLOOR = 20;

    /**
     * Hauled as it falls. Ticks: it drops, its SOMETHING's tendrils out to the middle of the stage meanwhile and into its
     * boards ({@link #HAUL_STRIKES}); it is pulled there, {@link #HAUL_SPEED} blocks a tick (for never fewer ticks than
     * {@link #HAUL_LEAST} nor more than {@link #HAUL_MOST}); it pushes itself up onto its hands and knees. Its attack's
     * own clock begins after that ({@link #prelude}). Nearer its place than {@link #HAUL_NEAR} blocks it is there already;
     * out of its egg it has no such place and falls where it is.
     */
    public static final int HAUL_FALLS = 10, HAUL_STRIKES = 8, HAUL_LEAST = 8, HAUL_MOST = 34, HAUL_RISES = 14;
    public static final double HAUL_SPEED = 0.5, HAUL_NEAR = 0.05;
    /** Degrees a tick it is swung round by as it is pulled, to trail after its hips: its head to where it came from. */
    public static final float HAUL_TURNS = 30;
    /** How many of its tendrils pull it. */
    public static final int HAUL_TENDRILS = 3;

    /**
     * Ticks of its attack: its SOMETHING's scream (its first ring's lashes from then), the second ring shown, lashed at,
     * the third shown, lashed at, the end of it ("este ultimo ataque durara 5 segundos").
     */
    public static final int SCREAM = 20, RING_TWO = 40, SECOND = 80, RING_THREE = 100, THIRD = 140, ENDS = 240;
    /** Blocks: the first ring's radius; each next twice the one before ("el doble de grande"). */
    public static final double RADIUS = 3.75;
    /**
     * Of the HEART of an OMORI of its level, what a blow of its tendrils takes, by ring (StrangerFight#hitOn: DEFENSE and
     * STRESSED OUT's ATTACK counted; "sus ataques hagan mucho daño").
     */
    public static final float SHARE_ONE = 0.12F, SHARE_TWO = 0.16F, SHARE_THREE = 0.20F;
    public static final float[] SHARE = {SHARE_ONE, SHARE_TWO, SHARE_THREE};
    /**
     * Ticks: between its blows at whoever is within its ring; from its ring's lashing beginning to the first; how long one
     * struck is left be (flung, in the air).
     */
    public static final int EVERY = 6, LANDS = 4, AGAIN = 30;
    /**
     * One struck is flung away from it ("pero sobretodo que alejen muchisimo a los objetivos golpeados"): blocks a tick,
     * by ring, and up off the floor; and again {@link #FLUNG} ticks on, in the air by then (the floor's hold halves what
     * is given on it): some 17, 23 and 29 blocks with nothing in the way.
     */
    public static final double[] THROW = {1.8, 2.4, 3.0};
    public static final double LIFT = 0.45, LIFT_ON = 0.3;
    public static final int FLUNG = 2;
    /** Ticks down before one who is near is spoken to, and how long at most before the nearest is, near or not. */
    public static final int LEAST = 40, WAITS = 200;
    /** Blocks: how near one must come ("cuando el jugador se acerque a 15 bloques"). */
    public static final double NEAR = 15;
    /** Ticks from its line to the cutscene ("medio segundo despues"). */
    public static final int SPEAKS = 10;
    /**
     * Ticks of the cutscene: the tendrils in the ceiling begin to shake, it breaks, the red lights the room, onto their
     * knees, OMORI AFRAID, the faces changing and everything shaking, flickering to no OMORI's (and onto all fours). What
     * follows: {@link LastScene}.
     */
    public static final int STIR = 6, SHATTER = 56, LIGHT = 57, KNEEL = 72, AFRAID = 84, SHAKES = 94, FLICKER = 112;
    /** The ticks of it at which the ceiling cracks further, sooner each time, the last as it breaks. */
    public static final int[] CRACKING = {18, 26, 33, 39, 44, 48, 51, 54};

    private Stage stage = Stage.NONE;
    private int t;
    private long at;
    private long cutAt;
    private Vec3 center = Vec3.ZERO, crack = Vec3.ZERO, axis = new Vec3(0, 0, 1);
    private AABB room = new AABB(0, 0, 0, 0, 0, 0);
    /** Hauled as it fell: where from, since when (the world's tick; -1: not), for how many ticks it is pulled (0: not). */
    private Vec3 hauledFrom = Vec3.ZERO;
    private long hauledAt = -1;
    private int haul;
    @Nullable
    private UUID watched;
    private final List<UUID> cast = new ArrayList<>();
    /** The tick of its attack each was last struck at. */
    private final Map<UUID, Integer> struckAt = new HashMap<>();

    /** One struck, to be flung on once in the air: whom, which way, how fast, at which tick of its attack. */
    private record Fling(UUID who, Vec3 away, double speed, int due) {
    }

    private final List<Fling> flings = new ArrayList<>();
    /** For tests: its blows so far; how many of them struck someone. */
    private int waves, struck;

    /** The server's tick its own tick last counted in (its tail's, StrangerFight's, never counts the same one). */
    private int tickedAt = -1;
    /** The world it is in. */
    private ResourceKey<Level> where = Level.OVERWORLD;
    /**
     * What follows, laid out as the cutscene begins: the door (where, facing whom it is for), OMORI's shell in its doorway
     * and just out of it, at STRANGER's side (and the way it faces there), by whom it was (and in how many steps); the
     * black STRANGER leaves on the floor, and the door at the end of its trail.
     */
    private Vec3 doorAt = Vec3.ZERO, inDoor = Vec3.ZERO, out = Vec3.ZERO, stand = Vec3.ZERO, meet = Vec3.ZERO, exitAt = Vec3.ZERO;
    private float doorYaw, standYaw;
    private StrangerStain stain = StrangerStain.NONE;
    /** How long each of its paces to STRANGER's side, and each of its strides back to whom it was, is (blocks). */
    private float pace = 0.4F, stride = 1;
    private int steps = LastScene.STEPS_LEAST;
    @Nullable
    private WhiteDoorEntity door;
    @Nullable
    private OmoriShell shell;
    /**
     * The knife each of those it holds had in its hand when it was OMORI for the last time ({@link LastScene#TOUCH}): the
     * one its shell comes with (the user, 2026-12-31: "el cuchillo que lleva el npc de omori debe ser el que tenia el
     * jugador durante la cinematica antes de perderlo al volver a aparentar a un jugador no omori").
     */
    private final Map<UUID, ItemStack> knives = new HashMap<>();
    /** STRANGER, to be taken away at the end of this tick (StrangerFight: not in the middle of its own). */
    @Nullable
    private StrangerPlayer taking;

    /** Blocks: how far behind STRANGER the door comes; how far to its side and ahead of its knees OMORI's shell stops. */
    private static final double DOOR_AWAY = 6.5, STAND_ASIDE = 0.95, STAND_AHEAD = 0.35;
    /** OMORI's shell through its door: from this far behind its plane to this far before it, this far to its own left of its middle. */
    private static final double DOOR_BEHIND = 0.6, DOOR_BEFORE = 0.46, DOOR_LEFT = 0.1;
    /** Degrees off straight behind it the door is tried at, the first that leaves it far enough. */
    private static final int[] DOOR_ANGLES = {38, -38, 62, -62, 90, -90};
    /** Blocks: how near whom it was OMORI's shell comes; how far STRANGER's black trails off, to the door it is taken out by. */
    private static final double MEET_AT = 0.8, TRAIL = 4.25;
    /**
     * Degrees off straight away from whom it is for that trail is tried at, the first the room lets lie its whole length:
     * nearly across what they see, so that its door is no further from them than STRANGER was, and seen half from its
     * side (nothing behind it); and first to the side on which the door's leaf, standing open, is behind the leg that is
     * left out of it and not before it.
     */
    private static final int[] TRAIL_ANGLES = {-78, -62, -95, -45, 78, 62, 95, 45};
    private static final Vector3f WHITE = new Vector3f(1, 1, 1), BLACK = new Vector3f(0.02F, 0.02F, 0.02F);

    public Stage stage() {
        return stage;
    }

    /** Whether the ceiling has broken: its cutscene from then on, and what is left of it once STRANGER is taken. */
    public boolean broken() {
        return stage == Stage.CUTSCENE && t >= SHATTER || stage == Stage.TAIL;
    }

    /** Whether its cutscene holds that one. */
    public boolean holds(ServerPlayer player) {
        return (stage == Stage.CUTSCENE || stage == Stage.TAIL) && cast.contains(player.getUUID());
    }

    public boolean on() {
        return stage != Stage.NONE;
    }

    public int ticks() {
        return t;
    }

    public Vec3 center() {
        return center;
    }

    public int[] wavesForTests() {
        return new int[]{waves, struck};
    }

    /** For tests: its attack's or cutscene's tick at once (only forward, what would have happened on the way does not). */
    public void skipForTests(int to) {
        t = Math.max(t, to);
    }

    /** Whether that one is held in its cutscene now: nothing else gets to them (StrangerFight). */
    public boolean holds(UUID id) {
        return (stage == Stage.CUTSCENE || stage == Stage.TAIL) && cast.contains(id);
    }

    /** OMORI's shell, out of its door (null: not yet, or gone). */
    @Nullable
    public OmoriShell shell() {
        return shell;
    }

    /** The door it comes out of (null: not yet, or gone). */
    @Nullable
    public WhiteDoorEntity door() {
        return door;
    }

    /** How many steps OMORI's shell takes back to whom it was. */
    public int steps() {
        return steps;
    }

    /** STRANGER, if it is to be taken away now (once: StrangerFight does it, at the end of the tick). */
    @Nullable
    StrangerPlayer taking() {
        StrangerPlayer gone = taking;
        taking = null;
        return gone;
    }

    // ---------------------------------------------------------------- it begins

    void begin(StrangerPlayer self) {
        ServerLevel level = self.serverLevel();
        where = level.dimension();
        room = room(self);
        // (Down in the same place each time, if it has one: its SOMETHING hauls it there.)
        Vec3 spot = spot(self);
        hauledFrom = self.position();
        hauledAt = -1;
        haul = 0;
        center = hauledFrom;
        if (spot != null) {
            center = spot;
            double far = spot.subtract(hauledFrom).horizontalDistance();
            if (far >= HAUL_NEAR) {
                haul = Mth.clamp(Mth.ceil(far / HAUL_SPEED), HAUL_LEAST, HAUL_MOST);
                hauledAt = level.getGameTime();
            } else {
                self.setPos(spot.x, self.getY(), spot.z);
            }
        }
        // (The ceiling breaks over it, where its tendrils go into it all round: not right by a wall.)
        double inX = Math.min(4.5, room.getXsize() / 2 - 0.5), inZ = Math.min(4.5, room.getZsize() / 2 - 0.5);
        crack = new Vec3(Mth.clamp(center.x, room.minX + inX, room.maxX - inX), room.maxY, Mth.clamp(center.z, room.minZ + inZ, room.maxZ - inZ));
        axis = new Vec3(0, 0, 1);
        watched = null;
        cast.clear();
        struckAt.clear();
        flings.clear();
        waves = struck = 0;
        // (Nothing of the blow that felled it carries it on.)
        self.setDeltaMovement(0, Math.min(0, self.getDeltaMovement().y), 0);
        boolean lashes = haul > 0 || lashes();
        stage(haul > 0 ? Stage.HAULED : lashes ? Stage.ATTACK : Stage.DOWN);
        // (Its attack's clock: from when it is up on its hands and knees in its place; over already, if it makes none.)
        at = level.getGameTime() + (lashes ? prelude(haul) : -ENDS);
        send(self, StrangerLastPayload.ATTACK, -1, at, new int[0]);
        if (haul == 0) {
            down(self);
        }
        sound(self, SoundEvents.PLAYER_BIG_FALL, 1, 0.7F);
        sound(self, "something.se.ba_something_engulf", 0.8F, 0.6F);
    }

    /** The place it is always hauled to as it falls: the middle of the stage's boards (null: out of its egg, it has none). */
    @Nullable
    private static Vec3 spot(StrangerPlayer self) {
        if (LooseStranger.is(self)) {
            return null;
        }
        AABB stage = StrangerFight.stage();
        return new Vec3((stage.minX + stage.maxX) / 2, stage.minY, (stage.minZ + stage.maxZ) / 2);
    }

    /** Ticks from its fall to its attack's own clock, pulled for {@code haul} ticks (0: not pulled, none). */
    public static int prelude(int haul) {
        return haul <= 0 ? 0 : HAUL_FALLS + haul + HAUL_RISES;
    }

    /** How far along its way it is {@code t} ticks after its fall (0 to 1): jerked off its hands, slowing as it comes there. */
    public static float hauled(float t, int haul) {
        if (haul <= 0) {
            return 1;
        }
        float k = Mth.clamp((t - HAUL_FALLS) / haul, 0, 1);
        return 1 - (1 - k) * (1 - k);
    }

    /**
     * Where its tendril {@code i} goes into the boards to pull it from {@code from} to {@code to}: past that place, one
     * straight on and one to each side of it.
     */
    public static Vec3 anchor(Vec3 from, Vec3 to, int i) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        way = way.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : way.normalize();
        Vec3 side = new Vec3(-way.z, 0, way.x);
        return i == 0 ? to.add(way.scale(1.5)) : to.add(way.scale(0.9)).add(side.scale(i == 1 ? 1.05 : -1.05));
    }

    /**
     * Fallen: its SOMETHING's tendrils out to the middle of the stage and into its boards, and it pulled there along them
     * on its belly, swung round to trail after its hips, its hands dragging; there, up onto its hands and knees.
     */
    private void hauled(StrangerPlayer self) {
        ServerLevel level = self.serverLevel();
        int pulled = t - HAUL_FALLS;
        if (t == 2) {
            sound(self, "something.se.ba_something_bite", 0.9F, 0.75F);
        } else if (t == HAUL_STRIKES) {
            for (int i = 0; i < HAUL_TENDRILS; i++) {
                Vec3 in = anchor(hauledFrom, center, i);
                StrangerDust.burst(level, in.x, center.y + 0.04, in.z, 0.18, 7);
            }
            soundAt(level, center, "blackspace.se.se_impact2", 0.9F, 0.8F);
        }
        if (pulled >= -2 && pulled <= haul) {
            // (Swung round: its head to where it came from.)
            Vec3 back = hauledFrom.subtract(center).multiply(1, 0, 1);
            float yaw = self.getYRot() + Mth.clamp(Mth.wrapDegrees(yawOf(back) - self.getYRot()), -HAUL_TURNS, HAUL_TURNS);
            self.setYRot(yaw);
            self.setYHeadRot(yaw);
            self.yBodyRot = yaw;
        }
        if (pulled == 0) {
            level.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.2F, 0.5F);
        }
        if (pulled > 0 && pulled <= haul) {
            Vec3 to = hauledFrom.lerp(center, hauled(t, haul));
            self.setPos(to.x, Math.max(center.y, self.getY()), to.z);
            if (pulled < haul) {
                // (Over the boards: their dust, and its own weight knocking on them.)
                StrangerDust.burst(level, to.x, center.y + 0.04, to.z, 0.3, 2);
                if (pulled % 3 == 1) {
                    level.playSound(null, to.x, to.y, to.z, SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 1.0F, 0.5F + self.getRandom().nextFloat() * 0.15F);
                }
            } else {
                sound(self, SoundEvents.PLAYER_SMALL_FALL, 1, 0.6F);
            }
        }
        if (t >= prelude(haul)) {
            self.setPos(center.x, Math.max(center.y, self.getY()), center.z);
            if (lashes()) {
                stage(Stage.ATTACK);
                return;
            }
            // (Its tendrils where its attack would have left them, all at once, at one scream.)
            at = level.getGameTime() - ENDS;
            send(self, StrangerLastPayload.ATTACK, -1, at, new int[0]);
            StrangerDuel.scream(self, 1.5F);
            stage(Stage.DOWN);
        }
    }

    /** Whether it lashes all round it, as the settings have it: if not, it goes down and waits at once. */
    private static boolean lashes() {
        return StrangerFight.does(StrangerSheets.LAST_STAND);
    }

    /** Onto its hands and knees, its SOMETHING's tendrils over it (as at its LITTLE ONES'). */
    private void down(StrangerPlayer self) {
        PacketDistributor.sendToPlayersTrackingEntity(self, new StrangerDuelPayload(StrangerDuelPayload.DRAIN, self.getId(), -1, 0, 0,
                self.getX(), self.getY(), self.getZ()));
    }

    /** The room it is in: the stage's, or about it (its egg's, anywhere). */
    private static AABB room(StrangerPlayer self) {
        if (LooseStranger.is(self)) {
            Vec3 p = self.position();
            return new AABB(p.x - 14, p.y, p.z - 14, p.x + 14, p.y + 9, p.z + 14);
        }
        AABB stage = StrangerFight.stage();
        return new AABB(stage.minX, stage.minY, stage.minZ, stage.maxX, stage.minY + 9, stage.maxZ);
    }

    // ---------------------------------------------------------------- each tick

    void tick(StrangerPlayer self) {
        if (stage == Stage.TAIL) {
            return;
        }
        t++;
        tickedAt = self.server.getTickCount();
        self.zza = self.xxa = 0;
        self.setSprinting(false);
        self.setDeltaMovement(0, Math.min(0, self.getDeltaMovement().y), 0);
        // (In its place, whatever pushes it: where it fell until its tendrils pull it, the same place of the stage after.)
        Vec3 held = stage != Stage.HAULED ? center : t <= HAUL_FALLS ? hauledFrom : null;
        if (held != null && (self.getX() != held.x || self.getZ() != held.z)) {
            self.setPos(held.x, self.getY(), held.z);
        }
        flungOn(self.serverLevel());
        switch (stage) {
            case HAULED -> hauled(self);
            case ATTACK -> attack(self);
            case DOWN -> wait(self);
            case SPEAKS -> speaking(self);
            case CUTSCENE -> cutscene(self);
            default -> breathes(self);
        }
    }

    private void stage(Stage next) {
        stage = next;
        t = 0;
    }

    /** Its ring {@code ring}'s radius (0, 1, 2). */
    public static double radius(int ring) {
        return RADIUS * (1 << ring);
    }

    /** The ring it lashes at that tick of its attack (-1: none yet). */
    public static int lashing(float t) {
        return t < SCREAM ? -1 : t < SECOND ? 0 : t < THIRD ? 1 : t < ENDS ? 2 : -1;
    }

    /** The tick its ring {@code ring}'s lashes began at. */
    public static int from(int ring) {
        return ring == 0 ? SCREAM : ring == 1 ? SECOND : THIRD;
    }

    private void attack(StrangerPlayer self) {
        if (t == SCREAM) {
            StrangerDuel.scream(self, 1);
        } else if (t == SECOND) {
            StrangerDuel.scream(self, 1.2F);
            sound(self, "something.se.se_bs_scare6", 1.4F, 0.7F);
        } else if (t == THIRD) {
            StrangerDuel.scream(self, 1.5F);
            sound(self, "something.se.se_bs_scare3", 1.6F, 0.6F);
            sound(self, "whitespace.rumble", 2.0F, 0.7F);
        } else if (t == THIRD + 45) {
            sound(self, "recycle.rumble", 2.0F, 0.55F);
        }
        int ring = lashing(t);
        if (ring >= 0 && t >= from(ring) + LANDS && (t - from(ring) - LANDS) % EVERY == 0) {
            blows(self, ring);
        }
        if (ring >= 0 && (t - SCREAM) % 13 == 6) {
            sound(self, "something.se.ba_something_bite", 0.55F + ring * 0.3F, 0.55F + self.getRandom().nextFloat() * 0.12F);
        }
        if (t >= ENDS) {
            stage(Stage.DOWN);
        }
    }

    /**
     * Its tendrils whip the air all the while, at nobody; whoever is within its ring then is struck by one, and flung:
     * each again only once {@link #AGAIN} ticks have gone.
     */
    private void blows(StrangerPlayer self, int ring) {
        ServerLevel level = self.serverLevel();
        double reach = radius(ring);
        waves++;
        for (ServerPlayer player : StrangerFight.fighters(level)) {
            Integer last = struckAt.get(player.getUUID());
            if (player.isCreative() || Math.abs(player.getY() - center.y) > 6 || last != null && t - last < AGAIN) {
                continue;
            }
            Vec3 to = player.position().subtract(center).multiply(1, 0, 1);
            if (to.length() > reach + player.getBbWidth() / 2
                    || !player.hurt(OmoriDamageTypes.lash(self), StrangerFight.hitOf(StrangerSheets.LAST_STAND, player, SHARE[ring]))) {
                continue;
            }
            struck++;
            struckAt.put(player.getUUID(), t);
            Vec3 away = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, self.getRandom().nextFloat() * 360) : to.normalize();
            fling(player, away, THROW[ring], LIFT);
            flings.add(new Fling(player.getUUID(), away, THROW[ring], t + FLUNG));
            send(self, StrangerLastPayload.HIT, player.getId(), level.getGameTime(), new int[]{player.getId()});
            soundAt(level, player.position(), "something.se.gen_just_smash", 1.1F + 0.2F * ring, 0.85F - 0.1F * ring);
            soundAt(level, player.position(), "blackspace.se.se_impact2", 1.0F, 0.7F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.HOSTILE, 1.2F, 0.55F);
        }
    }

    /**
     * Thrown that way at that many blocks a tick (sent at once, as Player#attack does: left for the tick's end, the
     * server's own step would have dragged it along the floor first).
     */
    private static void fling(ServerPlayer player, Vec3 away, double speed, double up) {
        Vec3 own = player.getDeltaMovement();
        player.setDeltaMovement(away.x * speed, up, away.z * speed);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.hurtMarked = false;
        player.setDeltaMovement(own);
    }

    /** Those struck a moment ago, in the air by now: flung on. */
    private void flungOn(ServerLevel level) {
        if (flings.isEmpty()) {
            return;
        }
        for (Iterator<Fling> it = flings.iterator(); it.hasNext(); ) {
            Fling f = it.next();
            if (stage == Stage.ATTACK && t < f.due) {
                continue;
            }
            it.remove();
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(f.who);
            if (player != null && player.isAlive() && player.level() == level) {
                fling(player, f.away, f.speed, LIFT_ON);
            }
        }
    }

    /** Down, its breath; spoken to as one comes near (or, after long, to the nearest). */
    private void wait(StrangerPlayer self) {
        breathes(self);
        if (t < LEAST) {
            return;
        }
        ServerPlayer nearest = StrangerFight.fighters(self.serverLevel()).stream()
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(self))).orElse(null);
        if (nearest == null || t < WAITS && nearest.distanceTo(self) > NEAR) {
            return;
        }
        watched = nearest.getUUID();
        stage(Stage.SPEAKS);
        send(self, StrangerLastPayload.LOOK, nearest.getId(), self.serverLevel().getGameTime(), new int[0]);
        sound(self, "something.se.se_bs_scare5", 0.7F, 0.45F);
    }

    private void speaking(StrangerPlayer self) {
        turnTo(self);
        if (t < SPEAKS) {
            return;
        }
        ServerLevel level = self.serverLevel();
        List<ServerPlayer> there = StrangerFight.fighters(level);
        if (there.isEmpty()) {
            return;
        }
        ServerPlayer main = there.stream().filter(p -> p.getUUID().equals(watched)).findFirst().orElse(there.get(0));
        // (The break long the way they look at it: from them toward it.)
        Vec3 toward = crack.subtract(main.position()).multiply(1, 0, 1);
        axis = toward.lengthSqr() > 0.25 ? toward.normalize() : Vec3.directionFromRotation(0, main.getYRot());
        cutAt = level.getGameTime();
        cast.clear();
        there.forEach(p -> cast.add(p.getUUID()));
        watched = main.getUUID();
        plan(level, self, main);
        door = null;
        shell = null;
        taking = null;
        stage(Stage.CUTSCENE);
        int[] ids = there.stream().mapToInt(Entity::getId).toArray();
        send(self, StrangerLastPayload.CUTSCENE, main.getId(), cutAt, ids);
        for (ServerPlayer player : there) {
            if (JuiceUtil.isOmori(player)) {
                OmoriUnmask.put(player, cutAt + FLICKER);
            }
        }
    }

    /**
     * What follows laid out, from where STRANGER and whom it speaks to are: the door behind it as they see it, well to
     * one side ("en una posicion en la que stranger no la este mirando"), within the room; OMORI's shell's way from it to
     * STRANGER's side, and from there to whom it was; STRANGER's black trailing off across what they see, to the door it
     * is taken out by.
     */
    private void plan(ServerLevel level, StrangerPlayer self, ServerPlayer main) {
        Vec3 f = main.position().subtract(center).multiply(1, 0, 1);
        f = f.lengthSqr() < 0.04 ? Vec3.directionFromRotation(0, self.getYRot()) : f.normalize();
        Vec3 r = new Vec3(-f.z, 0, f.x);
        int side = 1;
        double best = -1e9;
        for (int angle : DOOR_ANGLES) {
            double a = Math.toRadians(angle);
            Vec3 p = within(center.add(f.scale(-Math.cos(a) * DOOR_AWAY)).add(r.scale(Math.sin(a) * DOOR_AWAY)), 1.3);
            double score = p.subtract(center).horizontalDistance() - Math.abs(angle) * 0.012;
            if (score > best + 1e-6) {
                best = score;
                doorAt = p;
                side = angle > 0 ? 1 : -1;
            }
        }
        doorAt = onFloor(level, doorAt);
        doorYaw = yawOf(main.position().subtract(doorAt));
        Vec3 front = Vec3.directionFromRotation(0, doorYaw);
        // (Through its doorway as through a hole in the air: from behind its door's plane, where nothing of it is drawn
        // (client/LastStandClient#throughDoor), to a step before it; a little to its left, off the leaf that stands
        // open at its right.)
        Vec3 left = new Vec3(Math.cos(Math.toRadians(doorYaw)), 0, Math.sin(Math.toRadians(doorYaw)));
        inDoor = doorAt.add(front.scale(-DOOR_BEHIND)).add(left.scale(DOOR_LEFT));
        out = doorAt.add(front.scale(DOOR_BEFORE)).add(left.scale(DOOR_LEFT));
        stand = within(center.add(f.scale(STAND_AHEAD)).add(r.scale(side * STAND_ASIDE)), 0.4);
        standYaw = yawOf(center.add(f.scale(0.5)).subtract(stand));
        Vec3 to = stand.subtract(main.position()).multiply(1, 0, 1);
        meet = to.length() < MEET_AT + 0.2 ? stand : main.position().add(to.normalize().scale(MEET_AT));
        steps = Mth.clamp(Mth.ceil(stand.subtract(meet).horizontalDistance() / LastScene.STRIDE_BLOCKS), LastScene.STEPS_LEAST, LastScene.STEPS_MOST);
        pace = (float) (out.subtract(stand).horizontalDistance() / LastScene.PACES);
        stride = (float) (stand.subtract(meet).horizontalDistance() / steps);
        // (Cut off dead at that door, and never through a wall: as far as the room lets it.)
        Vec3 trail = f.scale(-1);
        double length = 0;
        for (int angle : TRAIL_ANGLES) {
            double b = Math.toRadians(angle), far = TRAIL;
            Vec3 way = f.scale(-Math.cos(b)).add(r.scale(Math.sin(b)));
            while (far > 1.5 && !within(center.add(way.scale(far)), 0.6).equals(center.add(way.scale(far)))) {
                far -= 0.25;
            }
            if (far > length + 0.01) {
                length = far;
                trail = way;
            }
        }
        exitAt = onFloor(level, center.add(trail.scale(length)));
        Vec3 pool = onFloor(level, center);
        stain = new StrangerStain(level.dimension(), pool.x, pool.y, pool.z, yawOf(trail), (float) length, level.getRandom().nextLong());
    }

    /** That place, no nearer the room's walls than {@code margin} (level). */
    private Vec3 within(Vec3 p, double margin) {
        double mx = Math.min(margin, room.getXsize() / 2), mz = Math.min(margin, room.getZsize() / 2);
        return new Vec3(Mth.clamp(p.x, room.minX + mx, room.maxX - mx), p.y, Mth.clamp(p.z, room.minZ + mz, room.maxZ - mz));
    }

    private static float yawOf(Vec3 way) {
        return (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    /** That place on the floor there is under it (about STRANGER's own height; as it is, with none found). */
    private Vec3 onFloor(ServerLevel level, Vec3 p) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = 2; dy >= -4; dy--) {
            at.set(Mth.floor(p.x), Mth.floor(center.y) + dy, Mth.floor(p.z));
            VoxelShape shape = level.getBlockState(at).getCollisionShape(level, at);
            if (!shape.isEmpty()) {
                return new Vec3(p.x, at.getY() + shape.max(Direction.Axis.Y), p.z);
            }
        }
        return new Vec3(p.x, center.y, p.z);
    }

    /** It turns, on its hands and knees, to whom it speaks to. */
    private void turnTo(StrangerPlayer self) {
        ServerPlayer to = watched == null ? null : self.serverLevel().getServer().getPlayerList().getPlayer(watched);
        if (to == null) {
            return;
        }
        Vec3 way = to.position().subtract(self.position());
        if (way.horizontalDistanceSqr() < 1e-4) {
            return;
        }
        float wanted = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        float yaw = self.getYRot() + Mth.clamp(Mth.wrapDegrees(wanted - self.getYRot()), -18, 18);
        self.setYRot(yaw);
        self.setYHeadRot(yaw);
        self.yBodyRot = yaw;
    }

    private void cutscene(StrangerPlayer self) {
        turnTo(self);
        ServerLevel level = self.serverLevel();
        for (int k = 0; k < CRACKING.length; k++) {
            if (t == CRACKING[k]) {
                // (Glass giving, louder and lower each time.)
                level.playSound(null, crack.x, crack.y, crack.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.1F + 0.2F * k, 1.9F - 0.09F * k);
                if (k % 2 == 1) {
                    soundAt(level, crack, "vulnerable.break", 0.9F + 0.1F * k, 1.5F - 0.06F * k);
                }
            }
        }
        if (t == STIR) {
            sound(self, "something.se.se_bs_creature", 1.2F, 0.6F);
        } else if (t == SHATTER) {
            soundAt(level, crack, "blackspace.se.se_glass_break", 2.4F, 0.55F);
            level.playSound(null, crack.x, crack.y, crack.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2.4F, 0.5F);
            soundAt(level, crack, "something.se.ba_something_engulf", 2.0F, 0.5F);
            soundAt(level, crack, "whitespace.rumble", 2.0F, 0.6F);
        } else if (t == LIGHT + 2) {
            soundAt(level, crack, "something.se.se_bs_airbeam", 2.0F, 0.6F);
        } else if (t == KNEEL + 8) {
            for (UUID id : cast) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
                if (player != null) {
                    soundAt(level, player.position(), "something.se.gen_just_smash", 0.8F, 0.6F);
                }
            }
        } else if (t == AFRAID || t == SHAKES + 20) {
            soundAt(level, crack, "hangman.heartbeat", 2.0F, t == AFRAID ? 0.9F : 1.15F);
        }
        seven(level);
        if (t == FLICKER + OmoriUnmask.SETTLED) {
            OmoriUnmask.settle(level.getServer());
        }
        comes(level);
        stabbed(level, self);
        if (t < LastScene.BLACK) {
            breathes(self);
        }
        if (t >= LastScene.TAKEN) {
            taken(level, self);
        }
    }

    // ---------------------------------------------------------------- the seven seconds

    /** Those the cutscene holds, who are there. */
    private List<ServerPlayer> held(ServerLevel level) {
        List<ServerPlayer> there = new ArrayList<>();
        for (UUID id : cast) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.isAlive() && player.level() == level) {
                there.add(player);
            }
        }
        return there;
    }

    /** Heard by those it holds alone (what breaks up is what they see). */
    private void heard(ServerLevel level, String name, float volume, float pitch) {
        SoundEvent sound = com.omori.omorimod.abyss.TheAbyss.sound(name);
        for (ServerPlayer player : held(level)) {
            player.playNotifySound(sound, SoundSource.HOSTILE, volume, pitch);
        }
    }

    /**
     * The seven seconds from the light: what is done to them, and what they hear of what they see breaking up
     * ("añeda efectos de glitch en la pantalla y sonidos mientras ocurra").
     */
    private void seven(ServerLevel level) {
        if (t < LIGHT || t > LastScene.OVER + 14) {
            return;
        }
        for (int k = 0; k < LastScene.HURTS.length; k++) {
            if (t == LastScene.HURTS[k]) {
                hurts(level, k);
            }
        }
        RandomSource random = level.getRandom();
        float broken = LastScene.glitch(t);
        if (broken > 0 && random.nextFloat() < 0.06F + 0.38F * broken) {
            heard(level, "hangman.glitch", 0.3F + 0.5F * broken, 0.55F + random.nextFloat() * 0.95F);
        }
        if (t == LIGHT + 8) {
            heard(level, "mari.distort", 0.45F, 1.1F);
        } else if (t == FLICKER || t == FLICKER + 24 || t == FLICKER + 48) {
            heard(level, "mari.static", 0.75F + 0.005F * (t - FLICKER), 0.8F + 0.004F * (t - FLICKER));
        } else if (t == FLICKER + 12 || t == FLICKER + 40) {
            heard(level, "mari.glitch", 0.8F, t == FLICKER + 12 ? 1 : 0.85F);
        } else if (t == FLICKER + 20) {
            heard(level, "mari.distort", 0.75F, 0.85F);
        } else if (t == LastScene.TOUCH) {
            // (The hand on their back: OMORI out of them, and its knife with it.)
            heard(level, "blackspace.se.se_impact2", 1.0F, 0.75F);
            heard(level, "mari.tv_off", 1.0F, 0.7F);
            for (ServerPlayer player : held(level)) {
                knives.put(player.getUUID(), OmoriShell.knifeOf(player));
            }
        }
        if (t == LastScene.FOURS + 7 || t == LastScene.SINKS + 11) {
            for (ServerPlayer player : held(level)) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_SMALL_FALL, SoundSource.PLAYERS, 0.8F,
                        t == LastScene.FOURS + 7 ? 0.9F : 0.65F);
            }
        }
    }

    /**
     * Much of their HEART at once, and never the last of it: what is left them is half a heart, and it goes on being
     * taken ("seguira recibiendo daño aunque este a 1 de vida pero este no le matara").
     */
    private void hurts(ServerLevel level, int index) {
        for (ServerPlayer player : held(level)) {
            if (player.isCreative() || player.isSpectator()) {
                continue;
            }
            float share = LastScene.HURTS[index] == LastScene.TOUCH ? LastScene.HURT_TOUCH
                    : Mth.lerp(player.getRandom().nextFloat(), LastScene.HURT_LEAST, LastScene.HURT_MOST);
            // (Whole points of the HEART it has as it comes: with other tables than OMORI's own, the same share of it.)
            float times = com.omori.omorimod.stats.AsItComes.heartTimes(player), amount = Math.max(2, Math.round(player.getMaxHealth() / times * share)) * times;
            player.setHealth(Math.max(LastScene.LEFT * com.omori.omorimod.stats.AsItComes.last(player), player.getHealth() - amount));
            level.broadcastDamageEvent(player, player.damageSources().magic());
            Popups.showAround(player, Popup.HP_DAMAGE, Popup.displayAmount(amount));
            hurtsForTests++;
        }
    }

    /** For tests: how many times it has taken of someone's HEART; how many of OMORI's steps have been heard. */
    private int hurtsForTests, stepsHeardForTests;

    public int stepsHeardForTests() {
        return stepsHeardForTests;
    }

    public int hurtsForTests() {
        return hurtsForTests;
    }

    // ---------------------------------------------------------------- the door, and OMORI's shell out of it

    /** The door behind STRANGER, without a sound; OMORI's shell in its doorway, then on its way. */
    private void comes(ServerLevel level) {
        long now = level.getGameTime();
        if (t == LastScene.DOOR && door == null) {
            door = BlackDoorSpit.standing(level, doorAt, doorYaw);
            if (door != null) {
                door.quiet(LastScene.DOOR_SLOW);
                door.schedule(now, now + LastScene.DOOR_OPENS - LastScene.DOOR, now + LastScene.DOOR_SHUTS - LastScene.DOOR);
            }
        }
        if (t == LastScene.SHELL && shell == null) {
            // (Whose OMORI it is: whom STRANGER speaks to; or, gone, another of them.)
            List<ServerPlayer> there = held(level);
            ServerPlayer whose = there.stream().filter(p -> p.getUUID().equals(watched)).findFirst().orElse(there.isEmpty() ? null : there.get(0));
            if (whose != null) {
                ItemStack knife = knives.get(whose.getUUID());
                shell = OmoriShell.of(whose, knife == null ? OmoriShell.knifeOf(whose) : knife, inDoor, doorYaw);
            }
        }
        moves(level);
    }

    /** OMORI's shell where the tick has it, and what comes off it. */
    private void moves(ServerLevel level) {
        if (shell == null || shell.isRemoved()) {
            return;
        }
        Vec3 at;
        float yaw;
        if (t < LastScene.WALKS) {
            at = inDoor.lerp(out, ease((t - LastScene.SHELL) / 30F));
            yaw = doorYaw;
        } else if (t < LastScene.TAKEN) {
            at = out.lerp(stand, LastScene.walked(t));
            yaw = Mth.rotLerp(ease((t - LastScene.WALKS) / 22F), doorYaw, yawOf(stand.subtract(out)));
            yaw = Mth.rotLerp(ease((t - (LastScene.ARRIVES - 22)) / 22F), yaw, standYaw);
        } else {
            at = stand.lerp(meet, LastScene.neared(t, steps));
            yaw = stand.distanceToSqr(meet) < 0.01 ? standYaw : Mth.rotLerp(ease((t - LastScene.TAKEN) / 12F), standYaw, yawOf(meet.subtract(stand)));
        }
        shell.put(onFloor(level, at), yaw);
        sheds(level, shell);
    }

    private static float ease(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /**
     * White and black off it all the while, left behind it ("dejando una trail de particulas blancas y negras como si se
     * estubierda desaciendo"): dust of both off its body, flakes of both that stay in the air where it has been. Shown
     * whatever one's particles are set to.
     */
    private void sheds(ServerLevel level, OmoriShell shell) {
        RandomSource random = shell.getRandom();
        Vec3 p = shell.position();
        for (int i = 0; i < 2; i++) {
            ParticleOptions dust = new DustParticleOptions(i == 0 ? WHITE : BLACK, 0.6F + random.nextFloat() * 0.5F);
            shed(level, dust, p.x + (random.nextDouble() - 0.5) * 0.5, p.y + 0.1 + random.nextDouble() * 1.7, p.z + (random.nextDouble() - 0.5) * 0.5);
        }
        if (t % 2 == 0) {
            shed(level, t % 4 == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH, p.x + (random.nextDouble() - 0.5) * 0.4, p.y + 0.3 + random.nextDouble() * 1.2,
                    p.z + (random.nextDouble() - 0.5) * 0.4);
        }
    }

    private static void shed(ServerLevel level, ParticleOptions particle, double x, double y, double z) {
        for (ServerPlayer watcher : level.players()) {
            if (watcher.distanceToSqr(x, y, z) < 64 * 64) {
                level.sendParticles(watcher, particle, true, x, y, z, 1, 0.02, 0.02, 0.02, 0);
            }
        }
    }

    // ---------------------------------------------------------------- black: its knife, the RED HANDS, its steps

    /**
     * In the black: four numbers over where STRANGER is ("4 props de daño critico"), OMORI's knife heard in it each time
     * (those it holds see theirs over the black: client/LastStandClient); then the RED HANDS ("el sonido que hacen las
     * manos rojas al spawnear").
     */
    private void stabbed(ServerLevel level, StrangerPlayer self) {
        for (int k = 0; k < LastScene.STABS.length; k++) {
            if (t == LastScene.STABS[k]) {
                Popups.showAround(self, Popup.HP_CRITICAL, LastScene.STAB_DAMAGE[k]);
                level.broadcastDamageEvent(self, self.damageSources().generic());
                level.playSound(null, center.x, center.y + 0.8, center.z, ModSounds.KNIFE_HIT.get(), SoundSource.PLAYERS, 1.1F, 0.9F + 0.05F * k);
                level.playSound(null, center.x, center.y + 0.8, center.z, ModSounds.CRITICAL_HIT.get(), SoundSource.PLAYERS, 0.9F, 1);
                soundAt(level, center, "defeat.stab_gross", 1.0F, 0.9F + 0.08F * k);
            }
        }
        if (t == LastScene.HANDS) {
            soundAt(level, center, "blackspace.se.se_red_hands", 1.6F, 1);
        }
    }

    /**
     * STRANGER taken: its black on the floor and its trail, for each of those it held and for good; itself gone at the end
     * of this tick, its fight won (StrangerFight#taken); what is left of this goes on by the server's own tick ({@link #tail}).
     */
    private void taken(ServerLevel level, StrangerPlayer self) {
        for (ServerPlayer player : held(level)) {
            StrangerStain.leave(player, stain);
        }
        stage = Stage.TAIL;
        taking = self;
    }

    /**
     * What is left of it, STRANGER gone: OMORI's shell to whom it was, a stride to each step heard ("se oscuchara estos
     * sonidos de pisadas mientras omori se acerca a la posicion del jugador": the user's own two, one foot and the other);
     * there, a sound, itself gone and they OMORI again; over as they get up.
     */
    void tail(MinecraftServer server) {
        if (stage != Stage.TAIL || server.getTickCount() == tickedAt) {
            return;
        }
        t++;
        tickedAt = server.getTickCount();
        ServerLevel level = server.getLevel(where);
        if (level == null || held(level).isEmpty()) {
            clear(server, null);
            return;
        }
        moves(level);
        leaves(level);
        for (int k = 0; k < steps; k++) {
            if (t == LastScene.STEPS + k * LastScene.STEP) {
                Vec3 at = shell != null && !shell.isRemoved() ? shell.position() : stand.lerp(meet, (k + 1F) / steps);
                level.playSound(null, at.x, at.y, at.z, com.omori.omorimod.abyss.TheAbyss.sound(k % 2 == 0 ? "stranger.shell_step_a" : "stranger.shell_step_b"),
                        SoundSource.PLAYERS, 1.3F, 1);
                stepsHeardForTests++;
            }
        }
        if (t == LastScene.meets(steps)) {
            soundAt(level, meet.add(0, 1, 0), "blackspace.se.se_impact2", 0.9F, 1.3F);
            heard(level, "mari.tv_off", 1.0F, 1.2F);
            if (shell != null) {
                TestPlayers.leave(shell);
                shell = null;
            }
            for (ServerPlayer player : held(level)) {
                OmoriUnmask.remove(player);
            }
        }
        if (t >= LastScene.ends(steps)) {
            clear(server, null);
        }
    }

    /**
     * STRANGER out of it, hauled along the floor by the RED HANDS and through its door (all of it seen by the clock alone:
     * client/stranger/LastSceneExit): the dust of the boards as it goes, and nothing heard of it in the black; and, as the
     * black lifts, that door swinging shut on its leg, the leg jerked in, and the door shut.
     */
    private void leaves(ServerLevel level) {
        Vec3 way = Vec3.directionFromRotation(0, stain.yaw());
        if (t > LastScene.DRAGS && t < LastScene.through(steps) && t % 2 == 0) {
            float now = LastScene.dragged(t, steps);
            if (now - LastScene.dragged(t - 2, steps) > 0.004F) {
                Vec3 at = new Vec3(stain.x(), stain.y() + 0.04, stain.z()).lerp(exitAt, now);
                StrangerDust.burst(level, at.x, at.y, at.z, 0.35, 2);
            }
        }
        int since = t - LastScene.lifts(steps);
        Vec3 before = exitAt.subtract(way.scale(0.4));
        if (since == LastScene.EXIT_SWINGS) {
            level.playSound(null, exitAt.x, exitAt.y + 1, exitAt.z, ModSounds.DEFEAT_DOOR_OPEN.get(), SoundSource.HOSTILE, 0.9F, 0.55F);
        } else if (since == LastScene.EXIT_SHUT) {
            level.playSound(null, exitAt.x, exitAt.y + 1, exitAt.z, ModSounds.DEFEAT_DOOR_CLOSE.get(), SoundSource.HOSTILE, 1.4F, 0.85F);
            soundAt(level, exitAt, "blackspace.se.se_impact2", 0.8F, 0.7F);
        }
        for (int k = 0; k < LastScene.LEG_PULLS.length; k++) {
            int into = since - LastScene.LEG_PULLS[k];
            if (into == 0) {
                level.playSound(null, before.x, before.y, before.z, SoundEvents.WOOD_HIT, SoundSource.HOSTILE, 1.3F, 0.5F + 0.06F * k);
                level.playSound(null, before.x, before.y, before.z, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.HOSTILE, 1.2F, 0.55F);
            } else if (into == 4) {
                level.playSound(null, before.x, before.y, before.z, SoundEvents.PLAYER_SMALL_FALL, SoundSource.HOSTILE, 0.9F, 0.55F);
            }
            // (Little of it: the leg is what is to be seen.)
            if (into == 0 || into == 3) {
                StrangerDust.burst(level, before.x, before.y + 0.04, before.z, 0.2, 1);
            }
        }
    }

    private void breathes(StrangerPlayer self) {
        if (self.tickCount % 24 == 0) {
            sound(self, SoundEvents.PLAYER_BREATH, 0.9F, 0.55F + self.getRandom().nextFloat() * 0.05F);
        }
    }

    // ---------------------------------------------------------------- told, and over

    /** One who begins to see it is told how it is. */
    void tell(StrangerPlayer self, ServerPlayer to) {
        if (!on()) {
            return;
        }
        to(to, self, StrangerLastPayload.ATTACK, -1, at, new int[0]);
        if (haul == 0) {
            // (Hauled, it is down by that clock: client/LastStandClient.)
            PacketDistributor.sendToPlayer(to, new StrangerDuelPayload(StrangerDuelPayload.DRAIN, self.getId(), -1, 0, 0,
                    self.getX(), self.getY(), self.getZ()));
        }
        if (stage == Stage.CUTSCENE) {
            // (Whom it holds, as they are: one of them seeing it anew is held still.)
            int[] ids = held(self.serverLevel()).stream().mapToInt(Entity::getId).toArray();
            ServerPlayer main = watched == null ? null : self.serverLevel().getServer().getPlayerList().getPlayer(watched);
            to(to, self, StrangerLastPayload.CUTSCENE, main == null ? -1 : main.getId(), cutAt, ids);
        }
    }

    /** The fight over or begun again: nothing of it left, OMORI again. */
    void clear(MinecraftServer server, @Nullable Entity self) {
        if (on()) {
            PacketDistributor.sendToAllPlayers(payload(StrangerLastPayload.END, self == null ? -1 : self.getId(), -1, 0, new int[0]));
        }
        stage = Stage.NONE;
        t = 0;
        haul = 0;
        hauledAt = -1;
        cast.clear();
        struckAt.clear();
        flings.clear();
        knives.clear();
        watched = null;
        taking = null;
        if (shell != null) {
            TestPlayers.leave(shell);
            shell = null;
        }
        if (door != null) {
            door.discard();
            door = null;
        }
        OmoriUnmask.clear(server);
    }

    private StrangerLastPayload payload(int kind, int stranger, int other, long when, int[] players) {
        return new StrangerLastPayload(kind, stranger, other, when, center, crack, axis,
                new Vec3(room.minX, room.minY, room.minZ), new Vec3(room.maxX, room.maxY, room.maxZ), players, steps, doorAt, doorYaw, pace, stride,
                hauledFrom, hauledAt, haul, exitAt, stain);
    }

    private void send(StrangerPlayer self, int kind, int other, long when, int[] players) {
        StrangerLastPayload payload = payload(kind, self.getId(), other, when, players);
        PacketDistributor.sendToPlayersTrackingEntity(self, payload);
        // (Whom it is for, seeing it or not.)
        for (int id : players) {
            if (self.serverLevel().getEntity(id) instanceof ServerPlayer player && !player.getChunkTrackingView().contains(self.chunkPosition())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    private void to(ServerPlayer player, StrangerPlayer self, int kind, int other, long when, int[] players) {
        PacketDistributor.sendToPlayer(player, payload(kind, self.getId(), other, when, players));
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY() + 1, at.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    private static void sound(Entity at, String name, float volume, float pitch) {
        sound(at, com.omori.omorimod.abyss.TheAbyss.sound(name), volume, pitch);
    }

    private static void soundAt(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, com.omori.omorimod.abyss.TheAbyss.sound(name), SoundSource.HOSTILE, volume, pitch);
    }
}
