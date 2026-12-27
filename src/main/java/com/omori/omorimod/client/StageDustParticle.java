package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * A bit of the RECITAL STAGE's boards (effect/ModParticles.STAGE_DUST; the user, 2026-12-27): oak planks' own light and
 * dark, their colour taken out, down to the stage floor's tone; moving as Minecraft's bits of a broken block.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class StageDustParticle {

    /** For tests: how many have been made so far. */
    private static int made;

    private StageDustParticle() {
    }

    static TerrainParticle bit(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        TerrainParticle particle = new TerrainParticle(level, x, y, z, vx, vy, vz, Blocks.OAK_PLANKS.defaultBlockState());
        particle.setColor(0.36F, 0.45F, 0.72F);
        made++;
        return particle;
    }

    /** For tests: how many have been made so far. */
    public static int madeForTests() {
        return made;
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpecial(ModParticles.STAGE_DUST.get(), (type, level, x, y, z, vx, vy, vz) -> bit(level, x, y, z, vx, vy, vz));
    }
}
