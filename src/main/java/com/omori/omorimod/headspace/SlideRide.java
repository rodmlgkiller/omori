package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Going up and down the FOREST PLAYGROUND's slide, as OMORI does (its SLIDE event, and its "slide auto": the screen goes
 * black, OMORI is put at the slide, climbs its ladder, sits a moment at the top, goes down with a whistle, gets up at its
 * end). Used (any of its blocks: HsBlock FRAME), the player rides a seat (SlideSeatEntity) along the way, its timeline
 * the same for the client (which moves the seat itself, smoothly) as for the server:
 * <ol>
 * <li>black a moment (the client: SlideRideClient), meanwhile taken to the ladder's foot, behind it, facing it;</li>
 * <li>up the ladder, standing (a step's sound at each rung);</li>
 * <li>over onto the platform with a little hop, turning to face down the chute;</li>
 * <li>sat down a moment;</li>
 * <li>down the chute (GEN_slide_whistle_down at 130%, as OMORI plays it), fast down its slope, easing out along its end;</li>
 * <li>up off its end, on the ground: let off there.</li>
 * </ol>
 * Anyone but a spectator; one at a time on each slide. Crouching doesn't get anyone off midway (OMORI's is a scene).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SlideRide {

    /** The timeline (ticks): dark till; at the ladder from; climbed by; over on the platform by; sat till; down by; out by; up by. */
    public static final int DARK = 10, CLIMB_FROM = 20, CLIMBED = 54, OVER = 64, SAT = 78, DOWN = 96, OUT = 108, UP = 116;
    /** The rider's feet under its hips when sat (a sitting body's thighs are level about this far over its feet). */
    private static final float SIT_DROP = 0.68F;
    /** Where the chute's slope reaches the ground's bend (x): the rider fastest there. */
    private static final float SLOPE_FOOT = -1.35F;
    /** A rider's feet under its seat (a player rides 0.6 under the point it rides on). */
    public static final double SEAT_OVER_FEET = 0.6;

    private SlideRide() {
    }

    /** A slide that is used: its map, its thing's place in the map's things, where it stands (its middle at its feet). */
    public record Slide(int map, int index, Vec3 base) {
    }

    private static volatile List<Slide> slides;

    /** The slides that are gone up and down: the FOREST PLAYGROUND's (BLACK SPACE's has its own things said instead). */
    public static List<Slide> slides() {
        List<Slide> out = slides;
        if (out == null) {
            out = new ArrayList<>();
            HsMap map = Headspace.map(Headspace.PLAYGROUND);
            HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
            for (int i = 0; i < map.things.size(); i++) {
                HsMap.Thing t = map.things.get(i);
                if (!t.slide()) continue;
                int tileX = Mth.clamp(Math.floorDiv(t.left() + t.w() / 2, 32), 0, map.width - 1);
                int tileY = Mth.clamp(Math.floorDiv(t.planeZ(), 32), 0, map.height - 1);
                out.add(new Slide(Headspace.PLAYGROUND, i, new Vec3(at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 1 + 2 * map.level(tileX, tileY),
                        at.blockZ(0) + t.planeZ() / 16.0)));
            }
            slides = out;
        }
        return out;
    }

    /** The slide that block is part of, or null. */
    @Nullable
    public static Slide slideOf(BlockPos pos) {
        for (Slide s : slides()) {
            double x = pos.getX() + 0.5 - s.base.x, y = pos.getY() + 0.5 - s.base.y, z = pos.getZ() + 0.5 - s.base.z;
            if (x > PlaygroundFrames.CHUTE_END - 1 && x < PlaygroundFrames.PLATFORM_BACK + 1 && y > -0.5 && y < 5.5
                    && z > PlaygroundFrames.LADDER_Z - 1 && z < 1) {
                return s;
            }
        }
        return null;
    }

    public static boolean slideAt(BlockPos pos) {
        return slideOf(pos) != null;
    }

    @Nullable
    public static Slide slide(int map, int index) {
        for (Slide s : slides()) {
            if (s.map == map && s.index == index) return s;
        }
        return null;
    }

    /**
     * Its block used: up the slide it goes (false if it isn't a slide's, or that can't be: a spectator, riding, someone
     * on it already).
     */
    public static boolean use(ServerPlayer player, BlockPos pos) {
        Slide slide = slideOf(pos);
        if (slide == null) {
            return false;
        }
        if (player.isSpectator() || player.isPassenger() || !(player.level() instanceof ServerLevel level) || riding(level, slide) != null) {
            return true;
        }
        SlideSeatEntity seat = ModEntities.SLIDE_SEAT.get().create(level);
        if (seat == null) {
            return true;
        }
        seat.start(slide, level.getGameTime(), player.position().subtract(slide.base), player.getYRot());
        Vec3 at = seatAt(slide.base, player.position().subtract(slide.base), 0);
        seat.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        level.addFreshEntity(seat);
        player.startRiding(seat, true);
        return true;
    }

    /** Whoever's seat is going along that slide now, or null. */
    @Nullable
    public static SlideSeatEntity riding(ServerLevel level, Slide slide) {
        for (SlideSeatEntity seat : level.getEntitiesOfClass(SlideSeatEntity.class, new AABB(slide.base, slide.base).inflate(12))) {
            if (seat.slide() == slide.index && seat.isAlive()) return seat;
        }
        return null;
    }

    // ---------------------------------------------------------------- the way (the client's as the server's)

    private static float clamp01(float f) {
        return Math.max(0, Math.min(1, f));
    }

    private static Vec3 v(PlaygroundFrames.V p, float y) {
        return new Vec3(p.x(), y, p.z());
    }

    /** Where the rider's feet are t ticks in (from the slide's base), having started from {@code from} (from its base). */
    public static Vec3 feetAt(Vec3 from, float t) {
        float high = PlaygroundFrames.platform();
        Vec3 foot = v(PlaygroundFrames.LADDER_FOOT, 0), top = v(PlaygroundFrames.ON_TOP, high);
        if (t < DARK) {
            return from;
        }
        if (t < CLIMB_FROM) {
            return foot;
        }
        if (t < CLIMBED) {
            float f = (t - CLIMB_FROM) / (CLIMBED - CLIMB_FROM);
            // (Close to the ladder, a little closer as it goes up.)
            return new Vec3(foot.x, (high + 0.02) * f, foot.z + 0.12 * f);
        }
        Vec3 climbed = new Vec3(foot.x, high + 0.02, foot.z + 0.12);
        if (t < OVER) {
            float f = (t - CLIMBED) / (OVER - CLIMBED);
            Vec3 p = climbed.lerp(top, f);
            return p.add(0, 0.45 * Math.sin(Math.PI * f), 0);
        }
        float x0 = (float) top.x, x1 = PlaygroundFrames.CHUTE_END - 0.25F;
        if (t < SAT) {
            float f = clamp01((t - OVER) / 6F);
            return new Vec3(x0, high - SIT_DROP * f, top.z);
        }
        if (t < OUT) {
            // Down it: slow away, faster and faster down the slope (fastest at its foot), slowing along its end (as far as
            // just past it): two halves of a parabola meeting there, smoothly.
            float f = (t - SAT) / (OUT - SAT), fastest = (x0 - SLOPE_FOOT) / (x0 - x1);
            float ease = f < fastest ? f * f / fastest : 1 - (1 - f) * (1 - f) / (1 - fastest);
            float x = x0 + (x1 - x0) * ease;
            return new Vec3(x, PlaygroundFrames.bed(x) - SIT_DROP, top.z);
        }
        Vec3 off = v(PlaygroundFrames.OFF, 0);
        float f = clamp01((t - OUT) / (UP - OUT));
        Vec3 sat = new Vec3(x1, PlaygroundFrames.bed(x1) - SIT_DROP, top.z);
        return sat.lerp(off, f);
    }

    /** Where the seat is (world) t ticks in: over the rider's feet. */
    public static Vec3 seatAt(Vec3 base, Vec3 from, float t) {
        return base.add(feetAt(from, t)).add(0, SEAT_OVER_FEET, 0);
    }

    /** Whether the rider sits t ticks in (on the platform and down the chute). */
    public static boolean sitting(float t) {
        return t >= OVER && t < OUT + 2;
    }

    /** Which way the rider looks t ticks in (yaw, pitch), turned from where it looked first ({@code yaw0}). */
    public static float[] look(float t, float yaw0) {
        if (t < DARK) return new float[]{yaw0, 0};
        if (t < CLIMBED) return new float[]{0, t < CLIMB_FROM ? 0 : -25};
        if (t < OVER) return new float[]{Mth.lerp(clamp01((t - CLIMBED) / (OVER - CLIMBED)), 0, 90), -5};
        if (t < SAT) return new float[]{90, 20};
        if (t < OUT) return new float[]{90, 28};
        return new float[]{90, 5};
    }

    /**
     * How long (ticks) the rider stands where it is let off before it is (its client's clock may be a tick or two behind
     * the server's: let off before its client has it standing there, its feet would still be down in the ground, sat, and
     * it would fall through it).
     */
    public static final int HOLD = 6;

    /** It is over: let off (standing off its end a moment), the seat gone. */
    public static boolean over(float t) {
        return t >= UP + HOLD;
    }

    /** The server's seat's moments: a step at each rung climbed, the whistle down, a step getting up. */
    static void sounds(SlideSeatEntity seat, float t) {
        if (!(seat.level() instanceof ServerLevel level)) return;
        Vec3 at = seat.position();
        float rung = (CLIMBED - CLIMB_FROM) * PlaygroundFrames.RUNGS / PlaygroundFrames.platform();
        if (t >= CLIMB_FROM && t < CLIMBED && (int) ((t - CLIMB_FROM) / rung) != (int) ((t - 1 - CLIMB_FROM) / rung)) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.LADDER_STEP, SoundSource.PLAYERS, 0.5F, 1);
        }
        if (t == SAT) {
            level.playSound(null, at.x, at.y, at.z, ModSounds.SLIDE_WHISTLE.get(), SoundSource.PLAYERS, 1, 1.3F);
        }
        if (t == OUT) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GRASS_STEP, SoundSource.PLAYERS, 0.6F, 1);
        }
    }

    // ---------------------------------------------------------------- nobody off midway

    /** Crouching on it doesn't get anyone off (being taken elsewhere, dying, leaving does; and its end). */
    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof SlideSeatEntity seat && !seat.lettingOff()
                && event.getEntityMounting() instanceof ServerPlayer player && player.isShiftKeyDown() && !player.hasDisconnected()) {
            event.setCanceled(true);
        }
    }

    /** Leaving midway: let off at the slide's end, on the ground. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getVehicle() instanceof SlideSeatEntity seat) {
            seat.letOff(player);
        }
    }

    /** For tests: whether that player is going along a slide now, and how far in (ticks), or -1. */
    public static float rideForTests(Entity player) {
        return player.getVehicle() instanceof SlideSeatEntity seat ? seat.time(0) : -1;
    }
}
