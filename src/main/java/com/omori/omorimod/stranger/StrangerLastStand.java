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
import java.util.List;
import java.util.UUID;

/**
 * STRANGER's last stand, the end of its second phase as far as it goes yet (the user, 2026-12-30: "en la fase 2 stranger
 * no podra bajar de 20 de vida, cuando llegue a 20 de vida se caera al suelo con la misma animacion de la parte de los
 * little ones pero esta vez solo saldra un indicador de area de peligro alrededor de stranger, 1 segundo despues
 * something gritara y con sus tentaculos golpeara a todas las direcciones [...] por ahora haz hasta aqui mientras yo
 * pienso el resto"): down on its hands and knees; its SOMETHING lashing all round it in three rings, each twice as wide
 * as the last and harder, the third shaking everything and leaving tendrils stuck in the floor, the walls and the ceiling;
 * then waiting; "I have you now" as one comes near; and a cutscene: a crack torn in the ceiling onto a red void, its
 * light down on whoever is there, who falls to their knees and, OMORI, ends up seen and seeing as one of no OMORI class
 * (classes/OmoriUnmask). There it stays until the fight begins again. What is seen of it is the client's
 * (client/stranger/LastStandClient), from the ticks it sends.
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
     * Of the HEART of an OMORI of its level, what each wave takes, by ring (StrangerFight#hitOn: DEFENSE and STRESSED
     * OUT's ATTACK counted); ticks between its waves; ticks from its ring's attack beginning to its first blow landing.
     */
    public static final float[] SHARE = {0.05F, 0.07F, 0.07F};
    public static final int[] EVERY = {15, 12, 10};
    public static final int LANDS = 4;
    /** Ticks down before one who is near is spoken to, and how long at most before the nearest is, near or not. */
    public static final int LEAST = 40, WAITS = 200;
    /** Blocks: how near one must come ("cuando el jugador se acerque a 15 bloques"). */
    public static final double NEAR = 15;
    /** Ticks from its line to the cutscene ("medio segundo despues"). */
    public static final int SPEAKS = 10;
    /**
     * Ticks of the cutscene: its tendrils up, the crack torn open, its light down, onto their knees, OMORI AFRAID, the
     * faces changing and everything shaking, flickering to no OMORI's, its light gone, up again, over.
     */
    public static final int RISE_TENDRILS = 6, TEAR = 32, TORN = 52, LIGHT = 56, KNEEL = 72, AFRAID = 84, SHAKES = 94,
            FLICKER = 140, FADE = 212, UP = 226, CUTSCENE = 250;

    private Stage stage = Stage.NONE;
    private int t;
    private long at;
    private long cutAt;
    private Vec3 center = Vec3.ZERO, crack = Vec3.ZERO;
    private AABB room = new AABB(0, 0, 0, 0, 0, 0);
    @Nullable
    private UUID watched;
    private final List<UUID> cast = new ArrayList<>();
    /** For tests: waves of lashes so far; how many of them struck someone. */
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
        watched = null;
        cast.clear();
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
        if (ring >= 0 && t >= from(ring) + LANDS && (t - from(ring) - LANDS) % EVERY[ring] == 0) {
            wave(self, ring);
        }
        if (t >= ENDS) {
            stage(Stage.DOWN);
        }
    }

    /** One blow of its tendrils all round, to its ring's edge. */
    private void wave(StrangerPlayer self, int ring) {
        ServerLevel level = self.serverLevel();
        double reach = radius(ring);
        waves++;
        sound(self, "something.se.ba_something_bite", 0.7F + ring * 0.35F, 0.55F + self.getRandom().nextFloat() * 0.12F);
        sound(self, "something.se.gen_just_smash", 0.45F + ring * 0.35F, 0.75F - ring * 0.12F);
        for (ServerPlayer player : StrangerFight.fighters(level)) {
            if (player.isCreative() || Math.abs(player.getY() - center.y) > 6) {
                continue;
            }
            Vec3 to = player.position().subtract(center).multiply(1, 0, 1);
            if (to.length() > reach + player.getBbWidth() / 2
                    || !player.hurt(OmoriDamageTypes.lash(self), StrangerFight.hitOn(player, SHARE[ring]))) {
                continue;
            }
            struck++;
            push(player, to, 0.28F + 0.14F * ring);
        }
    }

    /** Flung outward, not past the edge of what they stand on. */
    private void push(ServerPlayer player, Vec3 out, float speed) {
        Vec3 away = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
        Vec3 end = StrangerFight.arena().toward(player.position(), player.position().add(away.scale(2)));
        float room = (float) Mth.clamp(end.subtract(player.position()).multiply(1, 0, 1).length() / 2, 0.1, 1);
        Vec3 own = player.getDeltaMovement();
        player.setDeltaMovement(away.x * speed * room, 0.3, away.z * speed * room);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.hurtMarked = false;
        player.setDeltaMovement(own);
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
        crack = crackOver(main.position());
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

    /** Where the ceiling is torn open for the one at {@code them}: a little before them, toward STRANGER. */
    private Vec3 crackOver(Vec3 them) {
        Vec3 toward = center.subtract(them).multiply(1, 0, 1);
        double far = Math.min(4, toward.length() * 0.4);
        Vec3 over = toward.lengthSqr() < 1e-4 ? them : them.add(toward.normalize().scale(far));
        return new Vec3(Mth.clamp(over.x, room.minX + 1, room.maxX - 1), room.maxY, Mth.clamp(over.z, room.minZ + 1, room.maxZ - 1));
    }

    private void cutscene(StrangerPlayer self) {
        turnTo(self);
        ServerLevel level = self.serverLevel();
        if (t == RISE_TENDRILS) {
            sound(self, "something.se.se_bs_creature", 1.2F, 0.6F);
        } else if (t == TEAR) {
            soundAt(level, crack, "blackspace.se.se_glass_break", 2.2F, 0.55F);
            soundAt(level, crack, "something.se.ba_something_engulf", 2.0F, 0.5F);
            soundAt(level, crack, "whitespace.rumble", 2.0F, 0.6F);
        } else if (t == LIGHT) {
            soundAt(level, crack, "something.se.se_bs_airbeam", 2.0F, 0.7F);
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
        watched = null;
        OmoriUnmask.clear(server);
    }

    private StrangerLastPayload payload(int kind, int stranger, int other, long when, int[] players) {
        return new StrangerLastPayload(kind, stranger, other, when, center, crack,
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
