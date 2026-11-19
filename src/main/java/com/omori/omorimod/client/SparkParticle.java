package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * A spark (effect/ModParticles.SPARK; the user's, of a blow turned aside by a SAD OMORI's knife: "saldran chispas y un
 * sonido de parry metalico"): a small bright square thrown fast the way it is sent, pulled down, slowed by the air, gone
 * in a few ticks: white as it is struck, then yellow, then orange, smaller as it goes; lit by itself. (Minecraft's own:
 * squares.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SparkParticle extends TextureSheetParticle {

    /** For tests: how many have been made so far. */
    private static int made;
    private final float size;

    private SparkParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        // (Thrown harder than it is sent, each its own way: a burst.)
        double harder = 1 + random.nextDouble() * 1.4;
        this.xd = vx * harder;
        this.yd = vy * harder + 0.03;
        this.zd = vz * harder;
        this.gravity = 0.75F;
        this.friction = 0.9F;
        this.hasPhysics = true;
        this.lifetime = 5 + random.nextInt(8);
        this.size = 0.018F + random.nextFloat() * 0.03F;
        this.quadSize = size;
        setColor(1, 1, 1);
        pickSprite(sprites);
        made++;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();
        float gone = age / (float) lifetime;
        // White, yellow, orange; smaller; and out.
        setColor(1, 1 - 0.45F * gone, Math.max(0, 0.85F - 1.7F * gone));
        quadSize = size * (1 - 0.6F * gone);
        alpha = gone > 0.7F ? Math.max(0, 1 - (gone - 0.7F) / 0.3F) : 1;
    }

    /** (Lit by itself.) */
    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    /** For tests: how many sparks have been made so far. */
    public static int madeForTests() {
        return made;
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SPARK.get(), Provider::new);
    }

    private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SparkParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
