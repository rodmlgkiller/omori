package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.RoseGripPayload;
import com.omori.omorimod.network.RosePayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.level.block.Blocks;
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
 */
public final class Roses {

    /** Ticks: the red mark; a bush coming up; up; going back into the boards. */
    public static final int MARKED = 13, GROWS = 3, STAYS = 16, SINKS = 6;
    /** How long a grip holds (ticks: the user's 15 seconds). */
    public static final int GRIPS = 300;
    /** Blocks: how far about STRANGER they come up; how near a bush one is caught (beyond the body's box, its height). */
    public static final double RADIUS = 6.2, REACH = 0.45, TALL = 0.95;
    /** Between two punishments of one gripped (ticks): one attack is punished once. */
    private static final int ONCE = 8;

    /** One bush: on the boards at {@code at}, marked {@code delay} ticks after the call, its seed. */
    public record Bush(Vec3 at, int delay, int seed) {

        /** How far up it is {@code age} ticks after the call (0..1). */
        public double up(float age) {
            float t = age - delay - MARKED;
            if (t <= 0 || t >= GROWS + STAYS + SINKS) {
                return 0;
            }
            if (t < GROWS) {
                return t / GROWS;
            }
            return t < GROWS + STAYS ? 1 : 1 - (t - GROWS - STAYS) / SINKS;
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

    /**
     * The marks: all over the boards about {@code middle} (within RADIUS), a few right about whoever is near
     * ({@code near}: their feet, or null), coming up in a wave outward.
     */
    public static List<Bush> aim(Vec3 middle, Vec3 near, AABB stage, RandomSource random) {
        List<Bush> bushes = new ArrayList<>();
        if (near != null && near.distanceTo(middle) < RADIUS + 0.5) {
            add(bushes, new Vec3(near.x, stage.minY, near.z), middle, stage, random);
            for (int tries = 0; tries < 30 && bushes.size() < 3; tries++) {
                double angle = random.nextDouble() * Math.PI * 2, far = 1.1 + random.nextDouble() * 0.9;
                add(bushes, new Vec3(near.x + Math.cos(angle) * far, stage.minY, near.z + Math.sin(angle) * far), middle, stage, random);
            }
        }
        int wanted = 20 + random.nextInt(7);
        for (int tries = 0; tries < 400 && bushes.size() < wanted; tries++) {
            double angle = random.nextDouble() * Math.PI * 2, far = 1.2 + Math.sqrt(random.nextDouble()) * (RADIUS - 1.2);
            add(bushes, new Vec3(middle.x + Math.cos(angle) * far, stage.minY, middle.z + Math.sin(angle) * far), middle, stage, random);
        }
        return bushes;
    }

    /** One more bush at {@code at}, if on the boards and not on another's. */
    private static void add(List<Bush> bushes, Vec3 at, Vec3 middle, AABB stage, RandomSource random) {
        if (at.x < stage.minX + 0.4 || at.x > stage.maxX - 0.4 || at.z < stage.minZ + 0.4 || at.z > stage.maxZ - 0.4
                || bushes.stream().anyMatch(b -> b.at.distanceTo(at) < 1.05)) {
            return;
        }
        int delay = (int) (at.distanceTo(new Vec3(middle.x, at.y, middle.z)) * 1.1) + random.nextInt(3);
        bushes.add(new Bush(at, delay, random.nextInt()));
    }

    /** The call made (and every client on the level told to draw it). */
    public void cast(StrangerPlayer stranger, List<Bush> bushes) {
        calls.add(new Call(stranger.level().getGameTime(), bushes));
        ServerLevel level = stranger.serverLevel();
        PacketDistributor.sendToPlayersInDimension(level, new RosePayload(bushes));
        play(level, stranger.position(), "something.se.se_bs_popping", 0.8F, 0.7F);
    }

    /** Every tick of the fight: the bushes up and whom they catch; the grips' time. */
    public void tick(StrangerPlayer stranger, List<ServerPlayer> targets) {
        ServerLevel level = stranger.serverLevel();
        long now = level.getGameTime();
        calls.removeIf(call -> call.bushes.stream().allMatch(b -> now - call.start >= b.delay + MARKED + GROWS + STAYS + SINKS));
        for (Call call : calls) {
            float age = now - call.start;
            for (int i = 0; i < call.bushes.size(); i++) {
                Bush bush = call.bushes.get(i);
                if (age == bush.delay + MARKED) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                            bush.at.x, bush.at.y + 0.1, bush.at.z, 6, 0.25, 0.05, 0.25, 0.08);
                    if (i % 4 == 0) {
                        play(level, bush.at, "blackspace.se.se_tree_rustle", 0.5F, 1.1F);
                    }
                }
                if (call.taken[i] || bush.up(age) <= 0.3) {
                    continue;
                }
                for (ServerPlayer target : targets) {
                    if (!grips.containsKey(target.getUUID()) && touches(target, bush, bush.up(age))) {
                        call.taken[i] = true;
                        grip(stranger, target, bush);
                        break;
                    }
                }
            }
        }
        for (var entry : List.copyOf(grips.entrySet())) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            // (Gone as well from one beaten, or no longer on the boards.)
            if (player == null || !player.isAlive() || player.isSpectator() || player.level() != level || OmoriDefeat.active(player)
                    || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != Headspace.RECITAL_STAGE
                    || now >= entry.getValue().until) {
                release(level, entry.getKey(), player);
            } else if (now % 10 == 0) {
                level.sendParticles(new DustParticleOptions(new Vector3f(0.25F, 0.45F, 0.95F), 0.8F), player.getX(),
                        player.getY() + 0.9, player.getZ(), 2, 0.35, 0.45, 0.35, 0);
            }
        }
    }

    /** Whether a bush so far up reaches {@code whom}. */
    public static boolean touches(ServerPlayer whom, Bush bush, double up) {
        AABB box = whom.getBoundingBox().inflate(0.05);
        return box.intersects(new AABB(bush.at.x - REACH, bush.at.y, bush.at.z - REACH, bush.at.x + REACH, bush.at.y + TALL * up,
                bush.at.z + REACH));
    }

    /** It wraps {@code target}: ATTACK and SPEED one tier down for a minute; held for 15 seconds. */
    private void grip(StrangerPlayer stranger, ServerPlayer target, Bush bush) {
        ServerLevel level = stranger.serverLevel();
        Grip grip = new Grip();
        grip.until = level.getGameTime() + GRIPS;
        grips.put(target.getUUID(), grip);
        StatDowns.lower(target, ModEffects.ATTACK_DOWN, 1, stranger);
        StatDowns.lower(target, ModEffects.SPEED_DOWN, 1, stranger, false);
        PacketDistributor.sendToPlayersInDimension(level, new RoseGripPayload(target.getUUID(), GRIPS, false, bush.at));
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
        if (player.hurt(OmoriDamageTypes.roseThorns(stranger), StrangerFight.hitOn(player, StrangerFight.ROSE))) {
            StrangerFight.bleed(player, stranger);
            PacketDistributor.sendToPlayersInDimension(level,
                    new RoseGripPayload(player.getUUID(), (int) (grip.until - now), true, player.position()));
            level.playSound(null, player.getX(), player.getY() + 1, player.getZ(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                    SoundSource.HOSTILE, 0.9F, 0.55F);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 4, 0.25, 0.3, 0.25, 0.1);
        }
    }

    private void release(ServerLevel level, UUID id, ServerPlayer player) {
        grips.remove(id);
        PacketDistributor.sendToPlayersInDimension(level, new RoseGripPayload(id, 0, false, Vec3.ZERO));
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
