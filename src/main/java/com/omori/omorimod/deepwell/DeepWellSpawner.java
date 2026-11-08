package com.omori.omorimod.deepwell;

import com.omori.omorimod.OmoriMod;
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
            if (level.getEntitiesOfClass(GlitchMob.class, player.getBoundingBox().inflate(40)).size() >= GlitchConfig.mostAround()) {
                continue;
            }
            spawnNear(level, player, random);
        }
    }

    /** One glitch a little way off a player (out of the ship's ground); null if nowhere fit. */
    @Nullable
    public static GlitchMob spawnNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        for (int i = 0; i < 8; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI, distance = 14 + random.nextFloat() * 14;
            double x = player.getX() + Mth.cos(angle) * distance, z = player.getZ() + Mth.sin(angle) * distance;
            if (x * x + z * z < SAFE * SAFE) {
                continue;
            }
            GlitchMob glitch = spawn(level, pick(level, x, z, random), x, z, player.getY(), random);
            if (glitch != null) {
                return glitch;
            }
        }
        return null;
    }

    /** Which comes out there. */
    static GlitchKind pick(ServerLevel level, double x, double z, RandomSource random) {
        if (random.nextInt(SNALEY_ONE_IN) == 0 && level.getEntitiesOfClass(GlitchSnaley.class,
                new AABB(x - SNALEY_ALONE, -64, z - SNALEY_ALONE, x + SNALEY_ALONE, 320, z + SNALEY_ALONE)).isEmpty()) {
            return GlitchKind.SNALEY;
        }
        return KINDS[random.nextInt(KINDS.length)];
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
        glitch.setOmoriLevel(kind.fewestLevel + random.nextInt(kind.mostLevel - kind.fewestLevel + 1));
        glitch.finalizeSpawn(level, level.getCurrentDifficultyAt(glitch.blockPosition()), MobSpawnType.NATURAL, null);
        level.addFreshEntity(glitch);
        return glitch;
    }
}
