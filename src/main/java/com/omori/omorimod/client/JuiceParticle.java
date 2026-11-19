package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * A small drop of JUICE (effect/ModParticles.JUICE; the user's, of JUICE LEAK: "con particulas azules ... soltara
 * particulas de juice al suelo parecido a como funciona el sangrado"): a small square, one of a few sizes, in the colours
 * of OMORI's own drop of JUICE (the one beside its JUICE bar: its blue-green, lighter and darker), thrown the way it is
 * sent, pulled down as anything is, stopped where it lands and left lying there a moment before it goes. As a drop of
 * blood is (client/BloodParticle), and its squares the same ones.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class JuiceParticle extends TextureSheetParticle {

    /** How long it lies where it landed before it goes (ticks), and how long its going takes. */
    private static final int LIES = 20, GOES = 10;
    /** For tests: how many have been made so far. */
    private static int made;
    private int landed = -1;

    private JuiceParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = 1.1F;
        this.friction = 0.985F;
        this.hasPhysics = true;
        this.lifetime = 60 + random.nextInt(34);
        this.quadSize = 0.035F + random.nextFloat() * 0.045F;
        // (OMORI's drop: 20ABB2, a little lighter or darker, now and then its pale glint.)
        float light = 0.72F + random.nextFloat() * 0.5F;
        boolean glint = random.nextInt(6) == 0;
        setColor(Math.min(1, (glint ? 0.55F : 0.125F) * light), Math.min(1, (glint ? 0.9F : 0.67F) * light), Math.min(1, (glint ? 0.95F : 0.7F) * light));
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
        if (onGround && landed < 0) {
            landed = age;
            xd = zd = 0;
        }
        if (landed >= 0) {
            xd = zd = 0;
            int since = age - landed;
            if (since > LIES + GOES) {
                remove();
            } else if (since > LIES) {
                alpha = 1 - (since - LIES) / (float) GOES;
            }
        }
    }

    /** (Lit as the air it lies in, a little over the floor: lit as the block under it, a drop on the ground is drawn black.) */
    @Override
    protected int getLightColor(float partialTick) {
        BlockPos at = BlockPos.containing(x, y + 0.3, z);
        return level.hasChunkAt(at) ? LevelRenderer.getLightColor(level, at) : 0;
    }

    /** For tests: how many small drops of JUICE have been made so far. */
    public static int madeForTests() {
        return made;
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.JUICE.get(), Provider::new);
    }

    private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new JuiceParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
