package com.omori.omorimod.fear;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsFear;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.FearBlackoutPayload;
import com.omori.omorimod.network.FearTakesPayload;
import com.omori.omorimod.network.WorldFearPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.spider.SmallSpider;
import com.omori.omorimod.spider.SpiderNest;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * OMORI's three fears out in Minecraft's world (the user, 2026-12-24; every dimension not this mod's own, and set in
 * FearConfig, 2026-12-25): an OMORI that has not overcome one out there
 * (Headspace.overcomeElsewhere: not the same as in the Vast Forest) grows afraid while near what it fears, and slowly calms
 * down away from it. At its fullest it trembles, and something takes it to that fear's fight (FearArena); beaten, OMORI is
 * back where it was, never again afraid of it out there.
 * <ul>
 *     <li>DROWNING: by deep water it grows uneasy (no more than its shore's most); in it, more and more, sooner with its head under. A
 *     black hand comes up from the bottom and drags it down.</li>
 *     <li>HEIGHTS (SOMETHING IN THE DARK's): in the dark, quickest in the pitch dark of a closed place, then in dim light
 *     with no sky, then out at night. A hand out of the dark takes it.</li>
 *     <li>SPIDERS: near spiders, and with each hurt from whatever the BANE OF ARTHROPODS is for. Meanwhile small spiders
 *     (spider/SmallSpider) dig their way out of the ground about it, each adding to it: more and more of them unless
 *     beaten. They cover it.</li>
 * </ul>
 * In survival and adventure (creative if set). Beaten by the fear instead, OMORI is as afraid of it as ever (FearConfig may set a truce).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WorldFears {

    /** How often it is reckoned (ticks). */
    private static final int EVERY = 5;
    private static final double DIG_NEAR = 3.5, DIG_FAR = 8, LEFT = 26;

    /** Being taken, in ticks from its fullest: when what takes it shows, when it has it, when the dark comes, the fight. */
    private record Times(int shows, int has, int darkens, int goes) {
    }

    private static final Map<HsFear.Kind, Times> TIMES = new EnumMap<>(Map.of(
            HsFear.Kind.DROWNING, new Times(24, 76, -1, -1),
            HsFear.Kind.HEIGHTS, new Times(30, 40, 46, 84),
            HsFear.Kind.SPIDERS, new Times(14, 40, 62, 104)));
    /** All black that long after getting there (the place loading); coming back. */
    private static final int HOLD = 24, LIGHTENS = 24;
    private static final double DRAG = 0.55, AHEAD = 5;
    /** The water's: about so many ticks going down to the bottom; no longer than that; all black there so long. */
    private static final int SINKS = 50, SINKS_MOST = 120, AT_BOTTOM = 10;

    /** How afraid one OMORI is, of each (HsFear.Kind). */
    private static final class Afraid {
        final float[] of = new float[HsFear.Kind.values().length];
        /** How fast each was last gained (a second). */
        final float[] gained = new float[HsFear.Kind.values().length];
        /** What its client was last told. */
        int toldKind = -1;
        float told;
        long nextSmall;
        final List<SmallSpider> small = new ArrayList<>();
    }

    /** One being taken: by what, since when, where it was, where the hand comes out of. */
    private static final class Taken {
        final HsFear.Kind kind;
        final ReturnPoint was;
        int ticks;
        Vec3 from = Vec3.ZERO;
        /** The water's: how fast it is dragged down; since when it is at the bottom (ticks; -1: not yet). */
        double drag = DRAG;
        int bottom = -1;

        Taken(HsFear.Kind kind, ReturnPoint was) {
            this.kind = kind;
            this.was = was;
        }
    }

    private static final Map<UUID, Afraid> AFRAID = new HashMap<>();
    private static final Map<UUID, Taken> TAKEN = new HashMap<>();
    /** Those a fear brought to its arena from the overworld, not beaten yet; until when each is left alone (game time). */
    private static final Set<UUID> BROUGHT = new HashSet<>();
    private static final Map<UUID, Long> ALONE = new HashMap<>();

    /** For tests: nothing grows by itself. */
    public static boolean holdForTests;

    private WorldFears() {
    }

    // ---------------------------------------------------------------- who, and how afraid

    /** Whether {@code dimension} is out in Minecraft's world (or another mod's): the mod's own have fears of their own. */
    public static boolean out(net.minecraft.resources.ResourceKey<Level> dimension) {
        return !dimension.location().getNamespace().equals(OmoriMod.MOD_ID);
    }

    /** Whether fears may come to {@code player} now: an OMORI out there, playing, not being taken anywhere. */
    private static boolean vulnerable(ServerPlayer player) {
        return out(player.level().dimension()) && player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && (!player.isCreative() || FearConfig.inCreative())
                && !(player instanceof com.omori.omorimod.twoside.MirrorOmori) && JuiceUtil.isOmori(player) && !OmoriDefeat.active(player)
                && !com.omori.omorimod.stalker.SomethingStalker.playing(player)
                && ALONE.getOrDefault(player.getUUID(), 0L) <= player.level().getGameTime();
    }

    /** Whether the small spiders are after {@code player} in the overworld (SpiderNest). */
    public static boolean spidersAfter(ServerPlayer player) {
        return vulnerable(player) && !taking(player) && !com.omori.omorimod.stalker.SomethingStalker.taking(player) &&!Headspace.overcomeElsewhere(player, HsFear.Kind.SPIDERS);
    }

    /** Whether a fear is taking {@code player} to its fight now. */
    public static boolean taking(Player player) {
        return TAKEN.containsKey(player.getUUID());
    }

    /** Whether a fear brought {@code player} to its arena from the overworld (FearArena: what is said as it is beaten). */
    static boolean brought(Player player) {
        return BROUGHT.contains(player.getUUID());
    }

    /** How afraid {@code player} is of that out there now (0 to 1). */
    public static float fear(ServerPlayer player, HsFear.Kind kind) {
        Afraid afraid = AFRAID.get(player.getUUID());
        return afraid == null ? 0 : afraid.of[kind.ordinal()];
    }

    /** For tests: as afraid as that, now. */
    public static void setForTests(ServerPlayer player, HsFear.Kind kind, float fear) {
        Afraid afraid = AFRAID.computeIfAbsent(player.getUUID(), u -> new Afraid());
        afraid.of[kind.ordinal()] = fear;
        afraid.gained[kind.ordinal()] = 0;
    }

    /** The small spiders about {@code player}. */
    public static List<SmallSpider> small(ServerPlayer player) {
        Afraid afraid = AFRAID.get(player.getUUID());
        return afraid == null ? List.of() : afraid.small.stream().filter(s -> s.isAlive() && !s.isRemoved()).toList();
    }

    /** What {@code player} is near: how fast its fear grows (a second), up to how much; null, none of it there. */
    private record Near(float grows, float most) {
    }

    @Nullable
    private static Near near(ServerPlayer player, HsFear.Kind kind, Afraid afraid) {
        return switch (kind) {
            case DROWNING -> FearConfig.drowning() ? nearWater(player) : null;
            case HEIGHTS -> FearConfig.dark() ? inTheDark(player) : null;
            case SPIDERS -> FearConfig.spiders() ? nearSpiders(player, afraid) : null;
        };
    }

    @Nullable
    private static Near nearWater(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (player.isInWater() && deep(level, player.blockPosition())) {
            return new Near(1 / (player.isEyeInFluid(FluidTags.WATER) ? FearConfig.underSeconds() : FearConfig.swimmingSeconds()), 1);
        }
        int reach = FearConfig.shoreDistance();
        double nearest = Double.MAX_VALUE;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx += 2) {
            for (int dz = -reach; dz <= reach; dz += 2) {
                double far = Math.sqrt(dx * dx + dz * dz);
                if (far > reach || far >= nearest) {
                    continue;
                }
                for (int dy = 1; dy >= -4; dy--) {
                    at.set(player.getBlockX() + dx, player.getBlockY() + dy, player.getBlockZ() + dz);
                    if (level.isLoaded(at) && level.getFluidState(at).is(FluidTags.WATER)) {
                        if (deep(level, at)) {
                            nearest = far;
                        }
                        break;
                    }
                }
            }
        }
        return nearest > reach ? null
                : new Near(1 / FearConfig.shoreSeconds(), FearConfig.shoreMost() * (1 - 0.6F * (float) nearest / Math.max(1, reach)));
    }

    /** Whether the water at {@code at} is deep: so many blocks of it over and under. */
    private static boolean deep(ServerLevel level, BlockPos at) {
        int blocks = 0, enough = FearConfig.deepBlocks();
        BlockPos.MutableBlockPos p = at.mutable();
        while (blocks < enough && level.getFluidState(p).is(FluidTags.WATER)) {
            blocks++;
            p.move(0, -1, 0);
        }
        p.set(at.getX(), at.getY() + 1, at.getZ());
        while (blocks < enough && level.getFluidState(p).is(FluidTags.WATER)) {
            blocks++;
            p.move(0, 1, 0);
        }
        return blocks >= enough;
    }

    @Nullable
    private static Near inTheDark(ServerPlayer player) {
        if (player.hasEffect(MobEffects.NIGHT_VISION)) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        // (Its light: where it stands, as F3 shows it; on a slab or the like, at its eyes.)
        int light = Math.max(level.getMaxLocalRawBrightness(player.blockPosition()), level.getMaxLocalRawBrightness(eyes));
        if (light > FearConfig.darkLight()) {
            return null;
        }
        if (level.getBrightness(LightLayer.SKY, eyes) >= FearConfig.skyLight()) {
            return new Near(1 / FearConfig.openNightSeconds(), FearConfig.openNightMost());
        }
        return new Near(1 / (light == 0 ? FearConfig.pitchDarkSeconds() : FearConfig.noSkySeconds()), 1);
    }

    @Nullable
    private static Near nearSpiders(ServerPlayer player, Afraid afraid) {
        float grows = 0, reach = FearConfig.spiderDistance();
        for (Spider spider : player.level().getEntitiesOfClass(Spider.class, player.getBoundingBox().inflate(reach), Entity::isAlive)) {
            double far = spider.distanceTo(player);
            if (far < reach && (far < 4 || player.hasLineOfSight(spider))) {
                grows += spiderGrows(far, reach);
            }
        }
        for (SmallSpider one : afraid.small) {
            grows += one.isAlive() && one.distanceTo(player) < reach ? 1 / FearConfig.smallSpiderSeconds() : 0;
        }
        return grows <= 0 ? null : new Near(Math.min(grows, 1 / FearConfig.fewestSpiderSeconds()), 1);
    }

    /** A second's fear of one spider {@code far} blocks off: from right by, through halfway, to {@code reach}. */
    private static float spiderGrows(double far, float reach) {
        float half = reach / 2, halfway = 1 / FearConfig.spiderHalfwaySeconds();
        return far <= half ? Mth.lerp((float) (far / half), 1 / FearConfig.spiderSeconds(), halfway)
                : Mth.lerp((float) Math.min(1, (far - half) / half), halfway, 1 / FearConfig.spiderFarSeconds());
    }

    /** What a fear gained by nothing near (a hurt, a command) is lost by. */
    private static float usualGrows(HsFear.Kind kind) {
        return 1 / switch (kind) {
            case DROWNING -> FearConfig.swimmingSeconds();
            case HEIGHTS -> FearConfig.noSkySeconds();
            case SPIDERS -> FearConfig.spiderSeconds();
        };
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        List<ServerPlayer> players = new ArrayList<>();
        event.getServer().getAllLevels().forEach(level -> players.addAll(level.players()));
        Set<UUID> there = new HashSet<>();
        for (ServerPlayer player : players) {
            ServerLevel level = player.serverLevel();
            there.add(player.getUUID());
            Taken taken = TAKEN.get(player.getUUID());
            if (taken != null && taken.was.dimension() != level.dimension()) {
                // (Gone elsewhere meanwhile: not taken after all.)
                over(player);
            } else if (taken != null) {
                take(level, player, taken);
            } else if (level.getDifficulty() != Difficulty.PEACEFUL && vulnerable(player)) {
                grow(level, player);
            } else {
                calm(player);
            }
        }
        // (Gone: nothing left of it.)
        for (UUID id : List.copyOf(AFRAID.keySet())) {
            if (!there.contains(id)) {
                AFRAID.remove(id).small.forEach(Entity::discard);
            }
        }
        TAKEN.keySet().removeIf(id -> !there.contains(id));
    }

    /** No fear at all, at once (creative, being taken by the red hands...). */
    private static void calm(ServerPlayer player) {
        Afraid afraid = AFRAID.remove(player.getUUID());
        if (afraid != null) {
            afraid.small.forEach(Entity::discard);
            tell(player, afraid, true);
        }
    }

    private static void grow(ServerLevel level, ServerPlayer player) {
        long now = level.getGameTime();
        Afraid afraid = AFRAID.computeIfAbsent(player.getUUID(), u -> new Afraid());
        afraid.small.removeIf(s -> {
            if (s.isAlive() && (s.level() != player.level() || s.state() != SmallSpider.State.ON && s.distanceTo(player) > LEFT)) {
                s.discard();
            }
            return s.isRemoved();
        });
        if (now % 20 == 0 && !SpiderNest.allOn(player).isEmpty()) {
            SpiderNest.keepSlow(player);
        }
        if ((now + player.getId()) % EVERY != 0) {
            return;
        }
        for (HsFear.Kind kind : HsFear.Kind.values()) {
            int i = kind.ordinal();
            if (Headspace.overcomeElsewhere(player, kind)) {
                afraid.of[i] = 0;
                continue;
            }
            Near near = holdForTests ? null : near(player, kind, afraid);
            float most = near == null ? 0 : near.most, had = afraid.of[i], step = EVERY / 20F;
            if (!holdForTests) {
                if (had < most) {
                    afraid.gained[i] = near.grows;
                    afraid.of[i] = Math.min(most, had + near.grows * step);
                } else {
                    // (Lost so many times as fast as it was last gained.)
                    float lost = (afraid.gained[i] > 0 ? afraid.gained[i] : usualGrows(kind)) * FearConfig.losesTimes();
                    afraid.of[i] = Math.max(most, had - step * lost);
                }
            }
            if (kind == HsFear.Kind.SPIDERS) {
                if (near != null && had >= FearConfig.smallSpidersFrom()) {
                    dig(level, player, afraid, now);
                } else if (had <= 0) {
                    afraid.small.forEach(Entity::discard);
                }
            }
            if (afraid.of[i] >= 1 && !FearArena.ending(FearArena.Arena.of(kind))) {
                begin(level, player, afraid, kind);
                return;
            }
        }
        tell(player, afraid, false);
    }

    /** Its client told of the fear it feels the most, as it changes. */
    private static void tell(ServerPlayer player, Afraid afraid, boolean none) {
        int most = 0;
        for (int i = 1; i < afraid.of.length; i++) {
            most = afraid.of[i] > afraid.of[most] ? i : most;
        }
        float fear = none ? 0 : afraid.of[most];
        if (fear != afraid.told || fear > 0 && most != afraid.toldKind) {
            afraid.told = fear;
            afraid.toldKind = most;
            PacketDistributor.sendToPlayer(player, new WorldFearPayload(most, fear, false));
        }
    }

    /** One more small spider out of the ground about it, if it is time: the more afraid, the sooner. */
    private static void dig(ServerLevel level, ServerPlayer player, Afraid afraid, long now) {
        if (now < afraid.nextSmall) {
            return;
        }
        afraid.nextSmall = now + (long) Mth.lerp(fear(player, HsFear.Kind.SPIDERS), FearConfig.digTicksSlow(), FearConfig.digTicksFast());
        if (afraid.small.stream().filter(Entity::isAlive).count() >= FearConfig.mostSmallSpiders()) {
            return;
        }
        Vec3 at = ground(level, player);
        SmallSpider one = at == null ? null : SpiderNest.oneMore(level, at, Math.max(1, OmoriExp.getLevel(player)));
        if (one != null) {
            afraid.small.add(one);
        }
    }

    /** Ground about it for a small spider to come out of. */
    @Nullable
    private static Vec3 ground(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 16; i++) {
            double turn = level.random.nextDouble() * Math.PI * 2, far = DIG_NEAR + level.random.nextDouble() * (DIG_FAR - DIG_NEAR);
            double x = player.getX() + Math.cos(turn) * far, z = player.getZ() + Math.sin(turn) * far;
            for (int dy = 2; dy >= -4; dy--) {
                BlockPos under = BlockPos.containing(x, player.getY() + dy - 1, z);
                if (level.isLoaded(under) && level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) {
                    Vec3 at = new Vec3(x, under.getY() + 1, z);
                    if (level.getFluidState(under.above()).isEmpty()
                            && level.noCollision(new AABB(x - 0.35, at.y + 0.05, z - 0.35, x + 0.35, at.y + 0.6, z + 0.35))) {
                        return at;
                    }
                }
            }
        }
        return null;
    }

    /** Hurt by a spider, or anything the BANE OF ARTHROPODS is for: more afraid of them. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0 && event.getSource().getEntity() != null
                && event.getSource().getEntity().getType().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS) && spidersAfter(player)
                && player.level().getDifficulty() != Difficulty.PEACEFUL) {
            Afraid afraid = AFRAID.computeIfAbsent(player.getUUID(), u -> new Afraid());
            int i = HsFear.Kind.SPIDERS.ordinal();
            afraid.of[i] = Math.min(1, afraid.of[i] + (event.getSource().getEntity() instanceof SmallSpider ? FearConfig.smallHurtAdds() : FearConfig.hurtAdds()));
        }
    }

    // ---------------------------------------------------------------- at its fullest: taken

    private static void begin(ServerLevel level, ServerPlayer player, Afraid afraid, HsFear.Kind kind) {
        AFRAID.remove(player.getUUID());
        Taken taken = new Taken(kind, new ReturnPoint(level.dimension(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        TAKEN.put(player.getUUID(), taken);
        player.closeContainer();
        player.stopUsingItem();
        PacketDistributor.sendToPlayer(player, new WorldFearPayload(kind.ordinal(), 1, true));
        for (SmallSpider one : afraid.small) {
            // (Those on it come down; the rest stay about it till it goes.)
            if (one.state() == SmallSpider.State.ON) {
                one.discard();
            }
        }
        LEFT_ABOUT.put(player.getUUID(), afraid.small.stream().filter(s -> !s.isRemoved()).toList());
        sound(level, player, switch (kind) {
            case DROWNING -> ModSounds.SKILL_SUFFOCATE.get();
            case HEIGHTS -> ModSounds.SKILL_VERTIGO.get();
            case SPIDERS -> ModSounds.SKILL_CRIPPLE.get();
        }, 1, 1);
    }

    /** The small spiders about each one being taken. */
    private static final Map<UUID, List<SmallSpider>> LEFT_ABOUT = new HashMap<>();

    /** How fast the water's hand drags one down (blocks a tick): the deeper the faster. */
    private static double dragFrom(Vec3 at, Vec3 bottom) {
        return Mth.clamp((at.y - bottom.y) / SINKS, 0.06, DRAG);
    }

    /** About how many ticks that takes (never more than it does): the others see it covered in dark by then. */
    private static int sinking(Vec3 at, Vec3 bottom) {
        return (int) Math.min(SINKS_MOST, Math.max(0, at.distanceTo(bottom) - 0.7) / dragFrom(at, bottom));
    }

    private static void take(ServerLevel level, ServerPlayer player, Taken taken) {
        if (!player.isAlive() || OmoriDefeat.active(player)) {
            // (Something else has it already.)
            over(player);
            return;
        }
        Times times = TIMES.get(taken.kind);
        int t = ++taken.ticks;
        player.fallDistance = 0;
        if (t == times.shows) {
            taken.from = from(level, player, taken.kind);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new FearTakesPayload(player.getId(), taken.kind.ordinal(),
                    taken.from.x, taken.from.y, taken.from.z, times.has - times.shows,
                    taken.kind == HsFear.Kind.DROWNING ? sinking(player.position(), taken.from) + AT_BOTTOM + HOLD : times.goes - times.has + HOLD));
            sound(level, player, se(taken.kind == HsFear.Kind.SPIDERS ? "se_bugs4" : "se_bs_creature"), 1, 0.7F);
        }
        if (t == times.has) {
            player.stopRiding();
            taken.drag = dragFrom(player.position(), taken.from);
            switch (taken.kind) {
                case DROWNING -> {
                    sound(level, player, se("ba_grab"), 1, 0.8F);
                    sound(level, player, se("se_bs_drowning"), 1, 0.8F);
                }
                case HEIGHTS -> {
                    sound(level, player, se("ba_grab"), 1, 0.8F);
                    sound(level, player, se("se_bs_scare5"), 1, 1);
                }
                case SPIDERS -> sound(level, player, se("se_bs_scare6"), 0.8F, 1);
            }
        }
        if (taken.kind == HsFear.Kind.SPIDERS && t > times.shows && t % 9 == 0) {
            sound(level, player, se("se_bugs4"), 0.4F + 0.6F * t / times.goes, 0.8F + level.random.nextFloat() * 0.6F);
        }
        if (t == times.darkens) {
            PacketDistributor.sendToPlayer(player, new FearBlackoutPayload(times.goes - times.darkens - 4, HOLD + 4, LIGHTENS));
        }
        // What it does to it: down to the bottom; into the dark; still, under them.
        if (t >= times.has && taken.kind != HsFear.Kind.SPIDERS) {
            Vec3 way = taken.from.subtract(player.position());
            double far = way.length(), most = taken.kind == HsFear.Kind.DROWNING ? taken.drag : 0.09;
            if (taken.kind == HsFear.Kind.DROWNING && taken.bottom < 0 && (far < 0.7 || t >= times.has + SINKS_MOST)) {
                taken.bottom = t;
                PacketDistributor.sendToPlayer(player, new FearBlackoutPayload(AT_BOTTOM - 4, HOLD + 4, LIGHTENS));
            }
            player.setDeltaMovement(far < 0.4 ? Vec3.ZERO : way.scale(Math.min(most, far) / far));
            player.hurtMarked = true;
        }
        if (taken.kind == HsFear.Kind.DROWNING ? taken.bottom >= 0 && t >= taken.bottom + AT_BOTTOM : t >= times.goes) {
            HsFear.Kind kind = taken.kind;
            dark(level, player);
            over(player);
            BROUGHT.add(player.getUUID());
            FearArena.enter(player, FearArena.Arena.of(kind), taken.was);
        }
    }

    /** Where {@code player} goes from, or comes back to, seen by those about it: gone into dark, that comes apart in the air. */
    public static void dark(ServerLevel level, ServerPlayer player) {
        double x = player.getX(), y = player.getY() + player.getBbHeight() * 0.5, z = player.getZ(), tall = player.getBbHeight() * 0.27;
        for (ServerPlayer other : level.players()) {
            if (other != player) {
                level.sendParticles(other, new DustParticleOptions(new Vector3f(0, 0, 0), 1.9F), true, x, y, z, 130, 0.22, tall, 0.22, 0.02);
                level.sendParticles(other, new DustParticleOptions(new Vector3f(0.03F, 0.02F, 0.06F), 1), true, x, y, z, 90, 0.34, tall * 1.2, 0.34, 0.05);
                level.sendParticles(other, ParticleTypes.SQUID_INK, true, x, y, z, 34, 0.2, tall, 0.2, 0.05);
            }
        }
    }

    /** For tests: that fear takes {@code player}, now. */
    public static void takeForTests(ServerPlayer player, HsFear.Kind kind) {
        begin(player.serverLevel(), player, AFRAID.computeIfAbsent(player.getUUID(), u -> new Afraid()), kind);
    }

    /** No longer being taken (gone to the fight, or not after all). */
    private static void over(ServerPlayer player) {
        if (TAKEN.remove(player.getUUID()) != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, FearTakesPayload.over(player.getId()));
            PacketDistributor.sendToPlayer(player, new WorldFearPayload(0, 0, false));
        }
        LEFT_ABOUT.getOrDefault(player.getUUID(), List.of()).forEach(Entity::discard);
        LEFT_ABOUT.remove(player.getUUID());
    }

    /** Where what takes it comes out of: the water's bottom under it; the dark behind it, to one side (or the wall there); the ground. */
    private static Vec3 from(ServerLevel level, ServerPlayer player, HsFear.Kind kind) {
        if (kind == HsFear.Kind.SPIDERS) {
            return player.position();
        }
        if (kind == HsFear.Kind.HEIGHTS) {
            Vec3 chest = player.position().add(0, 1.1, 0), back = Vec3.directionFromRotation(0, player.getYRot() + 118).scale(5).add(0, 0.7, 0);
            HitResult hit = level.clip(new ClipContext(chest, chest.add(back), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return hit.getLocation();
        }
        // (The bottom a little before it, that it is seen coming from there; as far that way as the water is deep.)
        // (Before it if there is room, else wherever there is the most: its eyes turn there.)
        Vec3 best = bottom(level, player.position());
        double most = 0;
        for (int turn : new int[]{0, 40, -40, 80, -80, 130, -130, 180}) {
            Vec3 way = Vec3.directionFromRotation(0, player.getYRot() + turn);
            for (double far = 1; far <= AHEAD; far += 0.5) {
                Vec3 at = player.position().add(way.scale(far)), next = bottom(level, at);
                if (next.y > player.getY() - 1.5 || !level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER)) {
                    break;
                }
                if (far > most) {
                    most = far;
                    best = next;
                }
            }
            if (most >= AHEAD) {
                break;
            }
        }
        return best;
    }

    /** The water's bottom under there. */
    private static Vec3 bottom(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        while (p.getY() > level.getMinBuildHeight() && level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
            p.move(0, -1, 0);
        }
        return new Vec3(at.x, p.getY() + 1, at.z);
    }

    /** Being taken, nothing else hurts it nor goes after it. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && taking(player) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && taking(player)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- after

    /** No longer left alone (/fear ... afraid world: afraid of it again now). */
    public static void forgive(ServerPlayer player) {
        ALONE.remove(player.getUUID());
    }

    /** The fear beaten (FearArena.win): nothing owed. */
    static void beaten(ServerPlayer player) {
        BROUGHT.remove(player.getUUID());
    }

    /** Back in the overworld with the fear that took it not beaten: left alone a while. */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (out(event.getTo()) && event.getEntity() instanceof ServerPlayer player && BROUGHT.remove(player.getUUID())) {
            ALONE.put(player.getUUID(), player.level().getGameTime() + FearConfig.respiteTicks());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TAKEN.remove(player.getUUID());
            LEFT_ABOUT.getOrDefault(player.getUUID(), List.of()).forEach(Entity::discard);
            LEFT_ABOUT.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AFRAID.clear();
        TAKEN.clear();
        LEFT_ABOUT.clear();
        BROUGHT.clear();
        ALONE.clear();
    }

    /** One of OMORI's sounds, as it was deaf to the rest: at the one taken, heard by those about it too. */
    private static void sound(ServerLevel level, ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    private static SoundEvent se(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "something.se." + name));
    }
}
