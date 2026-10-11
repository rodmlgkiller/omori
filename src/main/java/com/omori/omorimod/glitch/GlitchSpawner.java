package com.omori.omorimod.glitch;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * The glitches come out in the Vast Forest where their OMORI enemies were (OMORI's maps' encounters): LOST SPROUT MOLES on
 * the way from the stump and to BASIL's, FOREST BUNNIES in PINWHEEL FOREST (a mole now and then), DUST BUNNIES in and at
 * the OLD SHOE, BUG BUNNIES and POTTED PLANTS in PYREFLY FOREST, GHOST BUNNIES in LOST FOREST (the others come in places of
 * OMORI's not here: only from spawn eggs and /summon). Never at the playground ("Mari?"'s), nor
 * close to "Mari?". A few at most round each player (GlitchConfig), out of sight a little way off; off for now (only spawn
 * eggs and /summon). Each of the OMORI level it would be met at there (PYREFLY FOREST's moles: the stronger ones).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class GlitchSpawner {

    private static final GlitchKind[] NONE = {};
    private static final GlitchKind[] MOLES = {GlitchKind.SPROUT_MOLE};
    private static final GlitchKind[] PINWHEEL = {GlitchKind.FOREST_BUNNY, GlitchKind.FOREST_BUNNY, GlitchKind.FOREST_BUNNY, GlitchKind.SPROUT_MOLE};
    private static final GlitchKind[] OLD_SHOE = {GlitchKind.DUST_BUNNY, GlitchKind.DUST_BUNNY, GlitchKind.DUST_BUNNY, GlitchKind.FOREST_BUNNY};
    private static final GlitchKind[] PYREFLY = {GlitchKind.BUG_BUNNY, GlitchKind.BUG_BUNNY, GlitchKind.BUG_BUNNY, GlitchKind.POTTED_PLANT,
            GlitchKind.POTTED_PLANT, GlitchKind.SPROUT_MOLE};
    private static final GlitchKind[] LOST_FOREST = {GlitchKind.GHOST_BUNNY};

    private GlitchSpawner() {
    }

    /** Which glitches come in a map of the Vast Forest (as many of one as it is listed). */
    public static GlitchKind[] at(int map) {
        return switch (map) {
            case 89, 90, 95, 96, 117 -> MOLES;
            case 99, 100, 101, 102, 103, 104, 105 -> PINWHEEL;
            case 97, 98 -> OLD_SHOE;
            case 152, 153, 154, 155, 156, 157, 158, 159, 160 -> PYREFLY;
            case 161, 162, 163, 349, 350, 351, 352, 353, 354 -> LOST_FOREST;
            default -> NONE;
        };
    }

    /** The OMORI level of a glitch of a kind met in a map: its kind's, but PYREFLY FOREST's moles PYREFLY FOREST's. */
    public static int levelAt(GlitchKind kind, int map, RandomSource random) {
        GlitchKind levels = kind == GlitchKind.SPROUT_MOLE && at(map) == PYREFLY ? GlitchKind.BUG_BUNNY : kind;
        return levels.fewestLevel + random.nextInt(levels.mostLevel - levels.fewestLevel + 1);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Headspace.isIn(level) || level.getGameTime() % 20 != 0
                || !GlitchConfig.spawn() || level.getDifficulty() == Difficulty.PEACEFUL) {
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

    /** One glitch a little way off a player, of what comes in the map there; null if nowhere fit. */
    @Nullable
    public static GlitchMob spawnNear(ServerLevel level, ServerPlayer player, RandomSource random) {
        for (int i = 0; i < 8; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI, distance = 12 + random.nextFloat() * 14;
            double x = player.getX() + Mth.cos(angle) * distance, z = player.getZ() + Mth.sin(angle) * distance;
            GlitchKind[] kinds = at(Headspace.mapAt(x, player.getY(), z));
            if (kinds.length == 0 || !level.getEntitiesOfClass(MariEntity.class, new AABB(x - 24, player.getY() - 16, z - 24, x + 24, player.getY() + 16, z + 24)).isEmpty()) {
                continue;
            }
            int map = Headspace.mapAt(x, player.getY(), z);
            GlitchKind kind = kinds[random.nextInt(kinds.length)];
            GlitchMob glitch = spawn(level, kind, x, player.getBlockY(), z, levelAt(kind, map, random), random);
            if (glitch != null) {
                return glitch;
            }
        }
        return null;
    }

    /** A glitch of a kind standing on the ground about (x, z), from a few blocks over y down; null if there is none. */
    @Nullable
    public static GlitchMob spawn(ServerLevel level, GlitchKind kind, double x, int y, double z, int omoriLevel, RandomSource random) {
        GlitchMob glitch = GlitchEntities.type(kind).create(level);
        if (glitch == null) {
            return null;
        }
        x = Mth.floor(x) + 0.5;
        z = Mth.floor(z) + 0.5;
        for (int at = y + 6; at > y - 12; at--) {
            BlockPos pos = BlockPos.containing(x, at, z);
            glitch.moveTo(x, at, z, random.nextFloat() * 360, 0);
            if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) && level.noCollision(glitch)
                    && !level.containsAnyLiquid(glitch.getBoundingBox())) {
                if (kind == GlitchKind.GHOST_BUNNY) {
                    glitch.moveTo(x, at + 1, z, glitch.getYRot(), 0);
                }
                if (omoriLevel > 0) {
                    glitch.setOmoriLevel(omoriLevel);
                }
                glitch.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null);
                level.addFreshEntity(glitch);
                return glitch;
            }
        }
        return null;
    }
}
