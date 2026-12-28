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
 * A drop of blood (effect/ModParticles.BLOOD; the user's: "particulas de sangrado con gravedad de la entidad cayendo al
 * suelo de diferentes angulos"): a small square, one of a few sizes and reds, thrown the way it is sent, pulled down as
 * anything is, stopped where it lands and left lying there a moment before it goes. (Minecraft's own: squares, no round
 * drops.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BloodParticle extends TextureSheetParticle {

    /** How long it lies where it landed before it goes (ticks), and how long its going takes. */
    private static final int LIES = 26, GOES = 10;
    /** For tests: how many have been made so far, and of them black (STRANGER's). */
    private static int made, black;
    private int landed = -1;

    private BloodParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, boolean dark) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = 1.15F;
        this.friction = 0.985F;
        this.hasPhysics = true;
        this.lifetime = 70 + random.nextInt(40);
        this.quadSize = 0.035F + random.nextFloat() * 0.05F;
        if (dark) {
            // (Black, a glint off one drop in five: liquid, not soot.)
            float shade = 0.012F + random.nextFloat() * 0.035F + (random.nextInt(5) == 0 ? 0.13F : 0);
            setColor(shade, shade * 0.92F, shade * 1.25F);
            quadSize *= 1.15F;
            black++;
        } else {
            float red = 0.5F + random.nextFloat() * 0.42F;
            setColor(red, red * 0.06F, red * 0.09F);
        }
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

    /** For tests: how many drops of blood have been made so far. */
    public static int madeForTests() {
        return made;
    }

    /** For tests: how many of them black. */
    public static int blackForTests() {
        return black;
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.BLOOD.get(), sprites -> new Provider(sprites, false));
        event.registerSpriteSet(ModParticles.BLACK_BLOOD.get(), sprites -> new Provider(sprites, true));
    }

    private record Provider(SpriteSet sprites, boolean dark) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new BloodParticle(level, x, y, z, vx, vy, vz, sprites, dark);
        }
    }
}
