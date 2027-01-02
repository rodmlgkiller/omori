package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.RoseGripPayload;
import com.omori.omorimod.network.RosePayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * STRANGER's ROSE (the user, 2026-12-27): "empiezan a salir por todo el suelo cerca de stranger marcas rojas en el suelo
 * y seguido de ellas rapidamente salen matas de rosas azules con espinas [...] y se ocultaran de nuevo, si una de estas
 * toca a un enemigo en vez de ocultarse de nuevo se enrollara en su cuerpo applicando 1 amplificacion del efecto de
 * reducir ataque por 60 segundos y otro de velocidad se agarrara al cuerpo del objetivo por 15 segundos en los cuales cada
 * vez que ataque la entidad atrapada recibira un daño y 5 segundos de sangrado despues de los 15 segundos se desharan".
 * <p>
 * The server keeps the bushes and the grips and does their harm; each client draws them (client/stranger/RosesRenderer,
 * RoseGripClient).
 * <p>
 * Dry (its second phase, the user, 2026-12-28: harder and more disorderly): more of them, wider, coming up when they
 * will; some tear loose and roll about the floor like tumbleweeds, bouncing off the stage's edges, toward whom they are
 * after. A dry one holds for less, but its thorns dig in at a jump too, not only at an attack.
 */
public final class Roses {

    /** Ticks: the red mark; a bush coming up; up; going back into the boards. */
    public static final int MARKED = 13, GROWS = 3, STAYS = 16, SINKS = 6;
    /** As many bushes a call, at least and at most. */
    public static final int LEAST = 20, MOST = 26, LEAST_DRY = 30, MOST_DRY = 37;
    /** How long a grip holds (ticks: the user's 15 seconds). */
    public static final int GRIPS = 300;
    /** Blocks: how far about STRANGER they come up; how near a bush one is caught (beyond the body's box, its height). */
    public static final double RADIUS = 6.2, REACH = 0.45, TALL = 0.95;
    /** Between two punishments of one gripped (ticks): one attack is punished once. */
    private static final int ONCE = 8;
    /** Dry: ticks up before it rolls; up if it stays; between two points of its way; crumbling; how long its grip holds. */
    public static final int STAYS_DRY = 10, STILL_DRY = 26, ROLLS_EVERY = 5, CRUMBLES = 8, GRIPS_DRY = 200;
    /** Dry: blocks about STRANGER; as many rolling a call at most; blocks a tick they roll; how near one catches. */
    public static final double RADIUS_DRY = 8, ROLL_SPEED = 0.24, ROLL_REACH = 0.55;
    private static final int ROLLERS = 9, ROLL_POINTS = 11;

    /**
     * One bush: on the boards at {@code at}, marked {@code delay} ticks after the call, its seed; dry ones their way as
     * they roll ({@code path}: a point every ROLLS_EVERY ticks; none: it stays); {@code marked}: the ticks its mark shows alone.
     */
    public record Bush(Vec3 at, int delay, int seed, boolean dry, List<Vec3> path, int marked) {

        public Bush(Vec3 at, int delay, int seed) {
            this(at, delay, seed, false, List.of());
        }

        public Bush(Vec3 at, int delay, int seed, boolean dry, List<Vec3> path) {
            this(at, delay, seed, dry, path, MARKED);
        }

        /** How far up it is {@code age} ticks after the call (0..1). */
        public double up(float age) {
            float t = age - delay - marked;
            if (t <= 0 || t >= ends()) {
                return 0;
            }
            if (t < GROWS) {
                return t / GROWS;
            }
            if (dry && !path.isEmpty()) {
                float rolls = GROWS + STAYS_DRY + rollTicks();
                return t < rolls ? 1 : 1 - (t - rolls) / CRUMBLES;
            }
            float stays = dry ? STILL_DRY : STAYS;
            return t < GROWS + stays ? 1 : 1 - (t - GROWS - stays) / SINKS;
        }

        /** Ticks from the end of its mark's wait till it is gone. */
        private int ends() {
            return GROWS + (!dry ? STAYS + SINKS : path.isEmpty() ? STILL_DRY + SINKS : STAYS_DRY + rollTicks() + CRUMBLES);

        }

        /** Ticks after the call by which it is gone. */
        public int life() {
            return delay + marked + ends();
        }

        /** Ticks it rolls. */
        public int rollTicks() {
            return path.isEmpty() ? 0 : (path.size() - 1) * ROLLS_EVERY;
        }

        /** Ticks it has been rolling {@code age} ticks after the call (under 0: not yet). */
        public float rolled(float age) {
            return age - delay - marked - GROWS - STAYS_DRY;
        }

        /** Where it is {@code age} ticks after the call. */
        public Vec3 where(float age) {
            float t = rolled(age);
            if (path.isEmpty() || t <= 0) {
                return at;
            }
            int i = (int) (t / ROLLS_EVERY);
            return i >= path.size() - 1 ? path.get(path.size() - 1)
                    : path.get(i).lerp(path.get(i + 1), (t - i * ROLLS_EVERY) / ROLLS_EVERY);
        }
    }

    private static final class Call {
        final long start;
        final List<Bush> bushes;
        /** Those that wrapped someone: no more on the boards. */
        final boolean[] taken;

        Call(long start, List<Bush> bushes) {
            this.start = start;
            this.bushes = bushes;
            this.taken = new boolean[bushes.size()];
        }
    }

    private static final class Grip {
        long until;
        long punished;
        boolean dry;
    }

    private final List<Call> calls = new ArrayList<>();
    private final Map<UUID, Grip> grips = new HashMap<>();

    /** Whether any bush is still marked or up. */
    public boolean any() {
        return !calls.isEmpty();
    }

    /** Whether {@code player} is wrapped. */
    public boolean gripped(UUID player) {
        return grips.containsKey(player);
    }

    /** Whether dry ones hold {@code player}. */
    public boolean dryGripped(UUID player) {
        Grip grip = grips.get(player);
        return grip != null && grip.dry;
    }

    /** For tests: the bushes of the last call still standing. */
    public List<Bush> lastForTests() {
        return calls.isEmpty() ? List.of() : calls.get(calls.size() - 1).bushes;
    }

    /** For tests: how many ticks old the last call is. */
    public long ageForTests(ServerLevel level) {
        return calls.isEmpty() ? -1 : level.getGameTime() - calls.get(calls.size() - 1).start;
    }

    /**
     * The marks: all over the boards about {@code middle} (within RADIUS), a few right about whoever is near
     * ({@code near}: their feet, or null), coming up in a wave outward.
     */
    public static List<Bush> aim(Vec3 middle, Vec3 near, StrangerArena arena, RandomSource random) {
        List<Bush> bushes = new ArrayList<>();
        if (near != null && near.distanceTo(middle) < RADIUS + 0.5) {
            add(bushes, near.x, near.z, near.y, middle, arena, random);
            for (int tries = 0; tries < 30 && bushes.size() < 3; tries++) {
                double angle = random.nextDouble() * Math.PI * 2, far = 1.1 + random.nextDouble() * 0.9;
                add(bushes, near.x + Math.cos(angle) * far, near.z + Math.sin(angle) * far, near.y, middle, arena, random);
            }
        }
        int wanted = many(LEAST + random.nextInt(MOST - LEAST + 1));
        for (int tries = 0; tries < 400 && bushes.size() < wanted; tries++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 1.2 + Math.sqrt(random.nextDouble()) * (RADIUS - 1.2);
            add(bushes, middle.x + Math.cos(angle) * far, middle.z + Math.sin(angle) * far, middle.y, middle, arena, random);
        }
        return bushes.size() > wanted ? new ArrayList<>(bushes.subList(0, wanted)) : bushes;
    }

    /** As many of them as the settings have it call (no more than one is told of at once). */
    private static int many(int comes) {
        return Math.min(200, StrangerFight.rules().many(StrangerSheets.ROSES, comes));
    }

    /**
     * Its second phase's: marked all about {@code middle}, wider, when they will, and about whom it is after; some of
     * them rolling off toward {@code toward} (their feet, or null: the middle) as they come up.
     */
    public static List<Bush> aimDry(Vec3 middle, Vec3 toward, StrangerArena arena, RandomSource random) {
        List<Bush> marked = new ArrayList<>();
        if (toward != null && toward.distanceTo(middle) < RADIUS_DRY + 0.5) {
            add(marked, toward.x, toward.z, toward.y, middle, arena, random);
            for (int tries = 0; tries < 30 && marked.size() < 4; tries++) {
                double angle = random.nextDouble() * Math.PI * 2, far = 1.1 + random.nextDouble() * 1.4;
                add(marked, toward.x + Math.cos(angle) * far, toward.z + Math.sin(angle) * far, toward.y, middle, arena, random);
            }
        }
        int near = marked.size(), wanted = many(LEAST_DRY + random.nextInt(MOST_DRY - LEAST_DRY + 1));
        for (int tries = 0; tries < 500 && marked.size() < wanted; tries++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 1.2 + Math.sqrt(random.nextDouble()) * (RADIUS_DRY - 1.2);
            add(marked, middle.x + Math.cos(angle) * far, middle.z + Math.sin(angle) * far, middle.y, middle, arena, random);
        }
        List<Bush> bushes = new ArrayList<>(marked.size());
        int rollers = 0, seen = seen();
        Vec3 after = toward == null ? middle : toward;
        for (int i = 0; i < Math.min(wanted, marked.size()); i++) {
            Bush bush = marked.get(i);
            List<Vec3> path = List.of();
            if (i >= near && rollers < ROLLERS && random.nextInt(3) == 0) {
                path = roll(bush.at, after, arena, random);
                rollers += path.isEmpty() ? 0 : 1;
            }
            bushes.add(new Bush(bush.at, random.nextInt(36), bush.seed, true, path, seen));
        }
        return bushes;
    }

    /** How long a bush's mark shows alone. */
    private static int seen() {
        return StrangerFight.rules().warning(StrangerSheets.ROSES, MARKED);
    }

    /** One's way as it rolls from {@code from} about toward {@code after}, turned back at the edges; empty: nowhere to. */
    private static List<Vec3> roll(Vec3 from, Vec3 after, StrangerArena arena, RandomSource random) {
        List<Vec3> path = new ArrayList<>(List.of(from));
        double heading = Math.atan2(after.z - from.z, after.x - from.x) + (random.nextDouble() - 0.5) * 2.0;
        Vec3 at = from;
        for (int i = 1; i < ROLL_POINTS; i++) {
            double step = ROLL_SPEED * ROLLS_EVERY;
            Vec3 next = at.add(Math.cos(heading) * step, 0, Math.sin(heading) * step);
            if (!arena.holds(next.x, next.z, 0.6)) {
                heading += Math.PI + (random.nextDouble() - 0.5) * 1.2;
                next = at.add(Math.cos(heading) * step, 0, Math.sin(heading) * step);
            }
            double ground = arena.holds(next.x, next.z, 0.6) ? arena.ground(next.x, next.z, at.y) : Double.NaN;
            if (Double.isNaN(ground) || Math.abs(ground - at.y) > 1.05) {
                break;
            }
            at = new Vec3(next.x, ground, next.z);
            path.add(at);
            heading += (random.nextDouble() - 0.5) * 0.8;
        }
        return path.size() < 3 ? List.of() : path;
    }

    /** One more bush at (x, z) on the ground about height {@code near}, if on it and not on another's. */
    private static void add(List<Bush> bushes, double x, double z, double near, Vec3 middle, StrangerArena arena, RandomSource random) {
        if (!arena.holds(x, z, 0.4) || bushes.stream().anyMatch(b -> Math.hypot(b.at.x - x, b.at.z - z) < 1.05)) {
            return;
        }
        double ground = arena.ground(x, z, near);
        if (Double.isNaN(ground)) {
            return;
        }
        Vec3 at = new Vec3(x, ground, z);
        int delay = (int) (Math.hypot(x - middle.x, z - middle.z) * 1.1) + random.nextInt(3);
        bushes.add(new Bush(at, delay, random.nextInt(), false, List.of(), seen()));
    }

    /** The call made (and every client on the level told to draw it). */
    public void cast(StrangerPlayer stranger, List<Bush> bushes) {
        calls.add(new Call(stranger.level().getGameTime(), bushes));
        ServerLevel level = stranger.serverLevel();
        PacketDistributor.sendToPlayersInDimension(level, new RosePayload(bushes));
        boolean dry = !bushes.isEmpty() && bushes.get(0).dry;
        play(level, stranger.position(), "something.se.se_bs_popping", 0.8F, dry ? 0.5F : 0.7F);
        if (dry) {
            play(level, stranger.position(), "whitespace.mess_paper", 1.0F, 0.6F);
        }
    }

    /** Every tick of the fight: the bushes up and whom they catch; the grips' time. */
    public void tick(StrangerPlayer stranger, List<ServerPlayer> targets) {
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        calls.removeIf(call -> call.bushes.stream().allMatch(b -> now - call.start >= b.life()));
        for (Call call : calls) {
            float age = now - call.start;
            for (int i = 0; i < call.bushes.size(); i++) {
                Bush bush = call.bushes.get(i);
                if (age == bush.delay + bush.marked) {
                    StrangerDust.burst(level, bush.at.x, bush.at.y + 0.04, bush.at.z, 0.2, 6);
                    if (i % 4 == 0) {
                        play(level, bush.at, "blackspace.se.se_tree_rustle", 0.5F, 1.1F);
                    }
                }
                if (call.taken[i] || bush.up(age) <= 0.3) {
                    continue;
                }
                if (bush.dry && !bush.path.isEmpty() && bush.rolled(age) > 0 && bush.rolled(age) < bush.rollTicks()) {
                    Vec3 at = bush.where(age);
                    if (now % 3 == 0) {
                        StrangerDust.burst(level, at.x, at.y + 0.04, at.z, 0.12, 3);
                    }
                    if ((now + i * 3) % 16 == 0) {
                        play(level, at, "whitespace.mess_paper", 0.35F, 1.3F);
                    }
                }
                for (ServerPlayer target : targets) {
                    if (!grips.containsKey(target.getUUID()) && touches(target, bush, age)) {
                        call.taken[i] = true;
                        grip(stranger, target, bush);
                        break;
                    }
                }
            }
        }
        for (var entry : List.copyOf(grips.entrySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            // (Gone as well from one beaten, or no longer in the fight: off the boards, or far.)
            if (player == null || !player.isAlive() || player.isSpectator() || player.level() != level || OmoriDefeat.active(player)
                    || !StrangerFight.fighters(level).contains(player) || now >= entry.getValue().until) {
                release(level, entry.getKey(), player);
            } else if (now % 10 == 0) {
                level.sendParticles(new DustParticleOptions(new Vector3f(0.25F, 0.45F, 0.95F), 0.8F), player.getX(),
                        player.getY() + 0.9, player.getZ(), 2, 0.35, 0.45, 0.35, 0);
            }
        }
    }

    /** Whether a bush reaches {@code whom} {@code age} ticks after its call (a rolling one where it is then). */
    public static boolean touches(ServerPlayer whom, Bush bush, float age) {
        AABB box = whom.getBoundingBox().inflate(0.05);
        Vec3 at = bush.where(age);
        double reach = bush.dry && bush.rolled(age) > 0 && !bush.path.isEmpty() ? ROLL_REACH : REACH;
        return box.intersects(new AABB(at.x - reach, at.y, at.z - reach, at.x + reach, at.y + TALL * bush.up(age), at.z + reach));
    }

    /** It wraps {@code target}: ATTACK and SPEED one tier down for a minute; held for 15 seconds. */
    private void grip(StrangerPlayer stranger, ServerPlayer target, Bush bush) {
        ServerLevel level = stranger.serverLevel();
        Grip grip = new Grip();
        grip.dry = bush.dry;
        int holds = StrangerFight.rules().lasts(StrangerSheets.ROSES, grip.dry ? GRIPS_DRY : GRIPS);
        grip.until = level.getGameTime() + holds;
        grips.put(target.getUUID(), grip);
        StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, stranger);
        StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, stranger, false);
        PacketDistributor.sendToPlayersInDimension(level, new RoseGripPayload(target.getUUID(), holds, false, bush.at, grip.dry));
        play(level, target.position(), "blackspace.se.se_red_hands", 0.9F, 1.2F);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                SoundSource.HOSTILE, 1.0F, 0.7F);
    }

    /** One gripped attacked something: the thorns into them, and 5 seconds of BLEEDING (once an attack). */
    public void attacked(StrangerPlayer stranger, ServerPlayer player) {
        Grip grip = grips.get(player.getUUID());
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        if (grip == null || now - grip.punished < ONCE) {
            return;
        }
        grip.punished = now;
        if (player.hurt(OmoriDamageTypes.roseThorns(stranger), StrangerFight.hitOf(StrangerSheets.ROSES, player, StrangerFight.ROSE))) {
            StrangerFight.bleed(player, stranger);
            PacketDistributor.sendToPlayersInDimension(level,
                    new RoseGripPayload(player.getUUID(), (int) (grip.until - now), true, player.position(), grip.dry));
            level.playSound(null, player.getX(), player.getY() + 1, player.getZ(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.HOSTILE, 0.9F, 0.55F);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 4, 0.25, 0.3, 0.25, 0.1);
        }
    }

    private void release(ServerLevel level, UUID id, ServerPlayer player) {
        grips.remove(id);
        PacketDistributor.sendToPlayersInDimension(level, new RoseGripPayload(id, 0, false, Vec3.ZERO, false));

        if (player != null) {
            play(level, player.position(), "blackspace.se.se_tree_rustle", 0.6F, 1.6F);
        }
    }

    /** All gone at once, everyone let go (the fight over, or begun again). */
    public void clear(ServerLevel level) {
        if (!calls.isEmpty()) {
            calls.clear();
            PacketDistributor.sendToPlayersInDimension(level, new RosePayload(List.of()));
        }
        for (UUID id : List.copyOf(grips.keySet())) {
            release(level, id, null);
        }
    }

    private static void play(ServerLevel level, Vec3 at, String id, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z,
                SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)),
                SoundSource.HOSTILE, volume, Mth.clamp(pitch, 0.5F, 2));
    }
}
