package com.omori.omorimod.stranger;

import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.headspace.LooseStranger;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.StrangerDuelPayload;
import com.omori.omorimod.network.StrangerLastPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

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
 */
public final class StrangerLastStand {

    /** Where it is: not yet; lashing; down, waiting; speaking; the cutscene; over, until the fight begins again. */
    public enum Stage { NONE, ATTACK, DOWN, SPEAKS, CUTSCENE, AFTER }

    /** What of its HEART it is never taken under in its second phase. */
    public static final float FLOOR = 20;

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
    public static final float[] SHARE = {0.12F, 0.16F, 0.20F};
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
     * knees, OMORI AFRAID, the faces changing and everything shaking, flickering to no OMORI's, the light less, up again,
     * over.
     */
    public static final int STIR = 6, SHATTER = 56, LIGHT = 57, KNEEL = 72, AFRAID = 84, SHAKES = 94, FLICKER = 140, FADE = 212,
            UP = 226, CUTSCENE = 250;
    /** The ticks of it at which the ceiling cracks further, sooner each time, the last as it breaks. */
    public static final int[] CRACKING = {18, 26, 33, 39, 44, 48, 51, 54};

    private Stage stage = Stage.NONE;
    private int t;
    private long at;
    private long cutAt;
    private Vec3 center = Vec3.ZERO, crack = Vec3.ZERO, axis = new Vec3(0, 0, 1);
    private AABB room = new AABB(0, 0, 0, 0, 0, 0);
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

    public Stage stage() {
        return stage;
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

    // ---------------------------------------------------------------- it begins

    void begin(StrangerPlayer self) {
        ServerLevel level = self.serverLevel();
        center = self.position();
        room = room(self);
        // (The ceiling breaks over it, where its tendrils go into it all round: not right by a wall.)
        double inX = Math.min(4.5, room.getXsize() / 2 - 0.5), inZ = Math.min(4.5, room.getZsize() / 2 - 0.5);
        crack = new Vec3(Mth.clamp(center.x, room.minX + inX, room.maxX - inX), room.maxY, Mth.clamp(center.z, room.minZ + inZ, room.maxZ - inZ));
        axis = new Vec3(0, 0, 1);
        watched = null;
        cast.clear();
        struckAt.clear();
        flings.clear();
        waves = struck = 0;
        stage(Stage.ATTACK);
        at = level.getGameTime();
        send(self, StrangerLastPayload.ATTACK, -1, at, new int[0]);
        down(self);
        sound(self, SoundEvents.PLAYER_BIG_FALL, 1, 0.7F);
        sound(self, "something.se.ba_something_engulf", 0.8F, 0.6F);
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
        t++;
        self.zza = self.xxa = 0;
        self.setSprinting(false);
        self.setDeltaMovement(0, Math.min(0, self.getDeltaMovement().y), 0);
        flungOn(self.serverLevel());
        switch (stage) {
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
                    || !player.hurt(OmoriDamageTypes.lash(self), StrangerFight.hitOn(player, SHARE[ring]))) {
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
        stage(Stage.CUTSCENE);
        int[] ids = there.stream().mapToInt(Entity::getId).toArray();
        send(self, StrangerLastPayload.CUTSCENE, main.getId(), cutAt, ids);
        for (ServerPlayer player : there) {
            if (JuiceUtil.isOmori(player)) {
                OmoriUnmask.put(player, cutAt + FLICKER);
            }
        }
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
        } else if (t == FLICKER) {
            soundAt(level, crack, "mari.static", 1.2F, 0.8F);
        } else if (t == FLICKER + 22 || t == FLICKER + 44) {
            soundAt(level, crack, "hangman.glitch", 0.9F, 0.9F);
        }
        breathes(self);
        if (t >= CUTSCENE) {
            stage(Stage.AFTER);
            OmoriUnmask.settle(level.getServer());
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
        PacketDistributor.sendToPlayer(to, new StrangerDuelPayload(StrangerDuelPayload.DRAIN, self.getId(), -1, 0, 0,
                self.getX(), self.getY(), self.getZ()));
        if (stage == Stage.CUTSCENE || stage == Stage.AFTER) {
            to(to, self, StrangerLastPayload.CUTSCENE, -1, cutAt, new int[0]);
        }
    }

    /** The fight over or begun again: nothing of it left, OMORI again. */
    void clear(MinecraftServer server, @Nullable Entity self) {
        if (on()) {
            PacketDistributor.sendToAllPlayers(payload(StrangerLastPayload.END, self == null ? -1 : self.getId(), -1, 0, new int[0]));
        }
        stage = Stage.NONE;
        t = 0;
        cast.clear();
        struckAt.clear();
        flings.clear();
        watched = null;
        OmoriUnmask.clear(server);
    }

    private StrangerLastPayload payload(int kind, int stranger, int other, long when, int[] players) {
        return new StrangerLastPayload(kind, stranger, other, when, center, crack, axis,
                new Vec3(room.minX, room.minY, room.minZ), new Vec3(room.maxX, room.maxY, room.maxZ), players);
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
