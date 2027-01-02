package com.omori.omorimod.deepwell;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.glitch.GlitchConfig;
import com.omori.omorimod.glitch.GlitchEntities;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.glitch.GlitchSnaley;
import com.omori.omorimod.glitch.GlitchSwimmer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.function.BiFunction;
import javax.annotation.Nullable;

/**
 * The DEEP WELL's glitches, as OMORI's DEEP WELL's enemies (its maps' encounters): MUSSELS and SHARK FINS the most, FISH
 * BUNNIES and REVERSE MERMAIDS, and now and then SNALEY (one at a time). They come out a little way off each player down
 * there, a few at most round each (GlitchConfig: mostAround, everySeconds; deepWellSpawn), never round the sunken ship
 * (where OMORI comes down and goes back up); the swimmers in the water a little over the floor (about as high as the
 * player), the others on it. Each of the OMORI level it is met at there (its kind's).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DeepWellSpawner {

    private static final GlitchKind[] KINDS = {GlitchKind.MUSSEL, GlitchKind.MUSSEL, GlitchKind.MUSSEL, GlitchKind.SHARK_FIN,
            GlitchKind.SHARK_FIN, GlitchKind.SHARK_FIN, GlitchKind.FISH_BUNNY, GlitchKind.FISH_BUNNY, GlitchKind.REVERSE_MERMAID,
            GlitchKind.REVERSE_MERMAID};
    /** One in this many is SNALEY, if none is about already (this far round). */
    private static final int SNALEY_ONE_IN = 30;
    private static final double SNALEY_ALONE = 96;
    /** Nothing comes out this near the ship (blocks). */
    public static final double SAFE = DeepWellTerrain.HUB + 8;

    private DeepWellSpawner() {
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DeepWell.isIn(level) || level.getGameTime() % 20 != 0
                || !GlitchConfig.deepWellSpawn() || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        RandomSource random = level.getRandom();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || random.nextInt(GlitchConfig.everySeconds()) != 0) {
                continue;
            }
            int room = GlitchConfig.mostAround() - level.getEntitiesOfClass(GlitchMob.class, player.getBoundingBox().inflate(40)).size();
            if (room <= 0) {
                continue;
            }
            if (random.nextFloat() * ABYSS_ONE_IN < (often(com.omori.omorimod.something.SomethingKind.LILLI) + often(com.omori.omorimod.something.SomethingKind.MERCI)) / 2
                    && abyssNear(level, player, random) != null) {
                continue;
            }
            // (One of them; more or none, as often as they are set to come out: never more about than there may be. Or SNALEY
            // instead of one: looked at once, whatever the rest are set to.)
            int coming = Math.min(room, FoeRules.coming(KINDS, random));
            if (snaley(random) && near(level, player, random, (x, z) -> alone(level, x, z) ? GlitchKind.SNALEY : null) != null) {
                coming--;
            }
            for (int n = coming; n > 0; n--) {
                near(level, player, random, (x, z) -> FoeRules.which(KINDS, random));
            }
        }
    }

    /**
     * Now and then (rarely), instead of a glitch, one of THE ABYSS's SOMETHINGS (OMORI's: LILI or MERCI, its shadowy
     * creatures that give nothing beaten): more of them, stronger than the DEEP WELL's glitches, of higher levels; beaten,
     * nothing at all (no CLAMS, no EXP, no orbs). One at a time this far round.
     */
    private static final int ABYSS_ONE_IN = 28;
    private static final double ABYSS_ALONE = 80;
    public static final int ABYSS_FEWEST = 33, ABYSS_MOST = 38;
    public static final float ABYSS_HEART_TIMES = 2;
    private static final com.omori.omorimod.something.SomethingKind[] ABYSS_KINDS = {com.omori.omorimod.something.SomethingKind.LILLI,
            com.omori.omorimod.something.SomethingKind.MERCI};

    private static float often(com.omori.omorimod.something.SomethingKind kind) {
        return FoeRules.of(kind).times(FoeStat.OFTEN);
    }

    /** One of THE ABYSS's SOMETHINGS a little way off a player (none if one is about already, or nowhere fit): null if none. */
    @Nullable
    public static com.omori.omorimod.something.SomethingMob abyssNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        if (!level.getEntitiesOfClass(com.omori.omorimod.something.SomethingMob.class, player.getBoundingBox().inflate(ABYSS_ALONE, 256, ABYSS_ALONE)).isEmpty()) {
            return null;
        }
        for (int i = 0; i < 8; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI, distance = 16 + random.nextFloat() * 14;
            double x = player.getX() + Mth.cos(angle) * distance, z = player.getZ() + Mth.sin(angle) * distance;
            if (x * x + z * z < SAFE * SAFE) {
                continue;
            }
            com.omori.omorimod.something.SomethingKind kind = FoeRules.which(ABYSS_KINDS, random);
            com.omori.omorimod.something.SomethingMob something = kind == null ? null : abyss(level, kind, x, z, random);
            if (something != null) {
                return something;
            }
        }
        return null;
    }

    /** One glitch a little way off a player (out of the ship's ground); null if nowhere fit. */
    @Nullable
    public static GlitchMob spawnNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        return near(level, player, random, (x, z) -> pick(level, x, z, random));
    }

    /** ...of the kind that comes out there (none: nowhere). */
    @Nullable
    private static GlitchMob near(ServerLevel level, ServerPlayer player, RandomSource random, BiFunction<Double, Double, GlitchKind> which) {
        for (int i = 0; i < 8; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI, distance = 14 + random.nextFloat() * 14;
            double x = player.getX() + Mth.cos(angle) * distance, z = player.getZ() + Mth.sin(angle) * distance;
            if (x * x + z * z < SAFE * SAFE) {
                continue;
            }
            GlitchKind kind = which.apply(x, z);
            GlitchMob glitch = kind == null ? null : spawn(level, kind, x, z, player.getY(), random);
            if (glitch != null) {
                return glitch;
            }
        }
        return null;
    }

    /** One of THE ABYSS's SOMETHINGS on the floor at (x, z): tougher, of higher levels, giving nothing; null if it doesn't fit. */
    @Nullable
    public static com.omori.omorimod.something.SomethingMob abyss(ServerLevel level, com.omori.omorimod.something.SomethingKind kind,
                                                                  double x, double z, RandomSource random) {
        com.omori.omorimod.something.SomethingMob something = com.omori.omorimod.something.SomethingEntities.type(kind).create(level);
        if (something == null) {
            return null;
        }
        x = Mth.floor(x) + 0.5;
        z = Mth.floor(z) + 0.5;
        something.moveTo(x, DeepWellTerrain.top(Mth.floor(x), Mth.floor(z)) + 1, z, random.nextFloat() * 360, 0);
        if (!level.noCollision(something)) {
            return null;
        }
        something.setHeartTimes(ABYSS_HEART_TIMES);
        something.setOmoriLevel(FoeRules.of(kind).level(FoePlace.DEEP_WELL, random));
        something.finalizeSpawn(level, level.getCurrentDifficultyAt(something.blockPosition()), MobSpawnType.NATURAL, null);
        something.markSummoned();
        level.addFreshEntity(something);
        return something;
    }

    /** Which comes out there (null: none ever does, as they are set). */
    @Nullable
    public static GlitchKind pick(ServerLevel level, double x, double z, RandomSource random) {
        return snaley(random) && alone(level, x, z) ? GlitchKind.SNALEY : FoeRules.which(KINDS, random);
    }

    /** Whether it is SNALEY's turn. */
    private static boolean snaley(RandomSource random) {
        return random.nextFloat() * SNALEY_ONE_IN < FoeRules.of(GlitchKind.SNALEY).times(FoeStat.OFTEN);
    }

    /** Whether there is no other SNALEY anywhere near. */
    private static boolean alone(ServerLevel level, double x, double z) {
        return level.getEntitiesOfClass(GlitchSnaley.class, new AABB(x - SNALEY_ALONE, -64, z - SNALEY_ALONE, x + SNALEY_ALONE, 320, z + SNALEY_ALONE)).isEmpty();
    }

    /**
     * One of a kind at (x, z): a swimmer in the water over the floor there (about {@code nearY}, between a little over the
     * floor and some way up), anyone else standing on the floor (a rock's top, or the sand); null if it doesn't fit there.
     */
    @Nullable
    public static GlitchMob spawn(ServerLevel level, GlitchKind kind, double x, double z, double nearY, RandomSource random) {
        GlitchMob glitch = GlitchEntities.type(kind).create(level);
        if (glitch == null) {
            return null;
        }
        x = Mth.floor(x) + 0.5;
        z = Mth.floor(z) + 0.5;
        int floor = DeepWellTerrain.top(Mth.floor(x), Mth.floor(z)) + 1;
        double y = glitch instanceof GlitchSwimmer
                ? Mth.clamp(nearY + random.nextGaussian() * 3, floor + 1.5, Math.min(floor + 14, DeepWellTerrain.SURFACE - 8))
                : floor;
        glitch.moveTo(x, y, z, random.nextFloat() * 360, 0);
        if (!level.noCollision(glitch)) {
            return null;
        }
        glitch.setOmoriLevel(FoeRules.of(kind).level(FoePlace.DEEP_WELL, random));
        glitch.finalizeSpawn(level, level.getCurrentDifficultyAt(glitch.blockPosition()), MobSpawnType.NATURAL, null);
        level.addFreshEntity(glitch);
        return glitch;
    }
}
