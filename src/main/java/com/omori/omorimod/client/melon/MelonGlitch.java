package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * The air torn about the mimic as it comes to be: bars and squares of red, cyan, magenta, white and black jumping on a grid
 * of pixels, squares of Minecraft's missing texture, the mod's glitch curtains standing up out of the ground. Where each is,
 * is a matter of the tick alone.
 */
final class MelonGlitch {

    private static final int[] COLORS = {0xFFFF2344, 0xFF22EEFF, 0xFFFF2344, 0xFF22EEFF, 0xFFFF22DC, 0xFFFFFFFF, 0xFF08080C, 0xFF08080C};
    private static final ResourceLocation TRACE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/glitch_trace.png");
    private static final int BARS = 70, CURTAINS = 14, FRAMES = 16;

    private MelonGlitch() {
    }

    static float chance(long moment, int thing, int what) {
        long seed = moment * 1_000_003L + thing * 8191L + what * 131L + 458;
        seed = (seed ^ seed >>> 33) * 0xFF51AFD7ED558CCDL;
        seed = (seed ^ seed >>> 33) * 0xC4CEB9FE1A85EC53L;
        return (float) ((seed ^ seed >>> 33) >>> 40) / (1 << 24);
    }

    /**
     * About where the pose is (the entity's, not turned with it), {@code force} (0 to 1, more in the cut) how much of it,
     * {@code wide} blocks out and {@code tall} up.
     */
    static void air(PoseStack pose, MultiBufferSource buffers, long moment, float force, float wide, float tall) {
        if (force <= 0.02F) {
            return;
        }
        Matrix4f m = pose.last().pose();
        // (Towards whoever looks, along the ground, and to the right as they see it.)
        float nx = -m.m30(), nz = -m.m32(), length = Mth.sqrt(nx * nx + nz * nz);
        if (length < 1e-3F) {
            nx = 0;
            nz = 1;
        } else {
            nx /= length;
            nz /= length;
        }
        float rx = nz, rz = -nx;
        RenderType missing = RenderType.entityCutoutNoCull(MissingTextureAtlasSprite.getLocation()), plain = RenderType.debugQuads();
        for (int pass = 0; pass < 2; pass++) {
            VertexConsumer c = buffers.getBuffer(pass == 0 ? plain : missing);
            for (int k = 0; k < BARS; k++) {
                long stay = (moment + k * 7L) / (1 + k % 3);
                if (chance(stay, k, 1) > force * 0.8F || (k % 8 == 0) != (pass == 1)) {
                    continue;
                }
                float high = grid(tall * chance(stay, k, 2)), aside = (chance(stay, k, 3) * 2 - 1) * wide * (0.5F + 0.5F * Math.min(1, force));
                float deep = (chance(stay, k, 4) * 2 - 1) * wide * 0.7F;
                boolean square = pass == 1 || chance(stay, k, 6) < 0.3F;
                float w = grid(square ? 0.12F + 0.35F * chance(stay, k, 5) : 0.4F + 2.2F * chance(stay, k, 5) * force);
                float t = square ? w : grid(0.05F + 0.2F * chance(stay, k, 7));
                float x = nx * deep + rx * aside, z = nz * deep + rz * aside, ax = rx * w / 2, az = rz * w / 2;
                if (pass == 1) {
                    textured(c, pose, x - ax, high + t, z - az, -1, 0, 0);
                    textured(c, pose, x - ax, high, z - az, -1, 0, 1);
                    textured(c, pose, x + ax, high, z + az, -1, 1, 1);
                    textured(c, pose, x + ax, high + t, z + az, -1, 1, 0);
                } else {
                    int color = COLORS[(int) (chance(stay, k, 8) * COLORS.length) % COLORS.length];
                    c.addVertex(m, x - ax, high + t, z - az).setColor(color);
                    c.addVertex(m, x - ax, high, z - az).setColor(color);
                    c.addVertex(m, x + ax, high, z + az).setColor(color);
                    c.addVertex(m, x + ax, high + t, z + az).setColor(color);
                }
            }
        }
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TRACE));
        for (int k = 0; k < CURTAINS; k++) {
            long stay = (moment + k * 5L) / 3;
            if (chance(stay, k + 100, 1) > force * 0.75F) {
                continue;
            }
            float round = (k + chance(stay, k + 100, 3)) / CURTAINS * Mth.TWO_PI, far = wide * (0.45F + 0.55F * chance(stay, k + 100, 4));
            float x = Mth.cos(round) * far, z = Mth.sin(round) * far, before = (x * nx + z * nz) / far;
            float half = 0.3F + 0.55F * chance(stay, k + 100, 5), up = 0.8F + tall * 0.8F * chance(stay, k + 100, 6);
            if (before > 0.2F) {
                up = Math.min(up, 0.7F);
            }
            int frame = (int) (chance(moment, k + 100, 8) * FRAMES) % FRAMES;
            float u0 = chance(stay, k + 100, 9) * 0.5F, u1 = u0 + Math.min(0.5F, half), v1 = (frame + 1F) / FRAMES, v0 = v1 - Math.min(1, up / 2.6F) / FRAMES;
            textured(c, pose, x - rx * half, up, z - rz * half, 0xD0FFFFFF, u0, v0);
            textured(c, pose, x - rx * half, 0.02F, z - rz * half, 0xD0FFFFFF, u0, v1);
            textured(c, pose, x + rx * half, 0.02F, z + rz * half, 0xD0FFFFFF, u1, v1);
            textured(c, pose, x + rx * half, up, z + rz * half, 0xD0FFFFFF, u1, v0);
        }
    }

    /** On a grid of Minecraft's own pixels (at least one). */
    private static float grid(float x) {
        return Math.max(1, Math.round(x * 16)) / 16F;
    }

    private static void textured(VertexConsumer c, PoseStack pose, float x, float y, float z, int color, float u, float v) {
        c.addVertex(pose.last().pose(), x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
