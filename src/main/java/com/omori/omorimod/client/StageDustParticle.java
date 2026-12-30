package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.stranger.StrangerArena;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * A bit of the RECITAL STAGE's boards (effect/ModParticles.STAGE_DUST; the user, 2026-12-27): oak planks' own light and
 * dark, their colour taken out, down to the stage floor's tone; thrown as they are sent, falling as a block's bits do.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StageDustParticle {

    /** For tests: how many have been made so far. */
    private static int made;

    private StageDustParticle() {
    }

    /** A bit thrown just that way, a little bigger or smaller: the dust of STRANGER's feet. */
    static Particle thrown(ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        // (Off the stage, the egg's STRANGER: bits of the ground there, as they are.)
        boolean stage = StrangerArena.onStage(level, x, y, z);
        TerrainParticle particle = new TerrainParticle(level, x, y, z, 0, 0, 0, stage ? Blocks.OAK_PLANKS.defaultBlockState()
                : under(level, x, y, z));
        if (stage) {
            particle.setColor(0.36F, 0.45F, 0.72F);
        }
        particle.setParticleSpeed(dx, dy, dz);
        made++;
        return particle.scale(0.8F + level.random.nextFloat() * 0.5F);
    }

    /** The block underfoot there (up to two below), or dirt. */
    private static BlockState under(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos at = BlockPos.containing(x, y - 0.05, z).mutable();
        for (int i = 0; i < 3; i++, at.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && !state.getCollisionShape(level, at).isEmpty()) {
                return state;
            }
        }
        return Blocks.DIRT.defaultBlockState();
    }

    /** For tests: how many have been made so far. */
    public static int madeForTests() {
        return made;
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpecial(ModParticles.STAGE_DUST.get(), (type, level, x, y, z, vx, vy, vz) -> thrown(level, x, y, z, vx, vy, vz));
    }
}
