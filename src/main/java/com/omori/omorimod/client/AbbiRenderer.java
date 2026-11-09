package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbyssEntities;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * ABBI (abyss/AbbiEntity) as OMORI draws her in her lair, made solid: a great head lying in the ground, of black clay,
 * turned towards whoever comes along her hall, one eye on it (white: shut while she sleeps, open glaring awake, squeezed
 * shut beaten, half shut forgiven), the outline of her fringe over it; eight tall tentacles swaying in front of her while
 * she sleeps (those she fights with are their own: AbbiTentacleRenderer). Her ATTACK: the ground going dark under someone,
 * a tentacle bursting up there. Hit: red a moment; ANGRY: her red; not forgiven: falling away to nothing.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbbiRenderer extends EntityRenderer<AbbiEntity> {

    /** Her head's little cubes (a quarter block): how many across (x: front to back), up, and wide (z). */
    private static final int RX = 15, RY = 22, RZ = 17;
    private static final float CUBE = 0.25F;
    /** Her eye on her face (cubes): how high, how far to one side, how big. */
    private static final double EYE_Y = 13.5, EYE_Z = -5.5, EYE_RY = 2.6, EYE_RZ = 3.6;

    private enum Eye {
        SHUT, OPEN, SQUEEZED, HALF
    }

    private record Face(float[] c, int rgb, int key) {
    }

    private static final Map<Eye, List<Face>> HEADS = new EnumMap<>(Eye.class);

    /** The eight in front of her while she sleeps (x, z from her middle). */
    private static final double[][] STILL = {{-7, -4.6}, {-8.5, -2.2}, {-9.5, 0.2}, {-8.2, 2.6}, {-7, 4.8}, {-11.5, -3.2}, {-12, 1.4}, {-11, 4.0}};

    public AbbiRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.ABBI.get(), AbbiRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbbiEntity abbi) {
        return AbyssMesh.WHITE;
    }

    @Override
    public boolean shouldRender(AbbiEntity abbi, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return abbi.distanceToSqr(x, y, z) < 128 * 128;
    }

    @Override
    public void render(AbbiEntity abbi, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = (abbi.tickCount + partialTick) / 20F;
        AbbiEntity.State state = abbi.state();
        float stateT = abbi.stateTicks() + partialTick;
        Eye eye = switch (state) {
            case ASLEEP -> Eye.SHUT;
            case WAKING -> stateT < 14 ? Eye.SHUT : Eye.OPEN;
            case FIGHT -> Eye.OPEN;
            case BEATEN, DYING -> Eye.SQUEEZED;
            case SPARED -> Eye.HALF;
        };
        RenderType type = RenderType.entityCutoutNoCull(AbyssMesh.WHITE);
        VertexConsumer out = buffers.getBuffer(type);
        pose.pushPose();
        // Trembling beaten; shaking as she wakes.
        if (state == AbbiEntity.State.BEATEN || state == AbbiEntity.State.WAKING && stateT < 20) {
            pose.translate(Mth.sin(time * 41) * 0.05, 0, Mth.cos(time * 37) * 0.05);
        }
        int tint = abbi.hurtTime > 0 ? 0x90FF2020 : abbi.angry() ? (int) (70 + 40 * Mth.sin(time * 5)) << 24 | 0xC01818 : 0;
        float gone = state == AbbiEntity.State.DYING ? Math.min(1, stateT / AbbiEntity.DIE) : 0;
        head(out, pose.last().pose(), eye, tint, gone);
        // The eight swaying in front of her while she sleeps (or is forgiven); going down as she wakes.
        float still = switch (state) {
            case ASLEEP, SPARED -> 1;
            case WAKING -> Math.max(0, 1 - stateT / (AbbiEntity.WAKE / 2F));
            default -> 0;
        };
        if (still > 0) {
            for (int i = 0; i < STILL.length; i++) {
                List<Vec3> spine = new ArrayList<>();
                AbbiTentacleRenderer.sway(spine, time * 0.7F, i * 13, 8.5F + (i % 3), Vec3.ZERO);
                List<Vec3> placed = new ArrayList<>();
                float sunk = (1 - still) * 10;
                for (Vec3 p : spine) {
                    Vec3 q = p.add(STILL[i][0], -sunk, STILL[i][1]);
                    if (q.y > -0.3) {
                        placed.add(q);
                    }
                }
                AbyssMesh.tentacle(out, pose.last().pose(), placed, 0.45F, 0.12F, new Vec3(-1, 0, 0), 0, 255, LightTexture.FULL_BRIGHT);
            }
        }
        pose.popPose();
        // Her ATTACK: where the ground went dark, a tentacle bursting up.
        if (abbi.act() == AbbiEntity.Act.ATTACK) {
            Vec3 at = abbi.aim().subtract(abbi.getPosition(partialTick));
            float t = abbi.actTicks() + partialTick;
            if (t < AbbiEntity.WARN) {
                disc(buffers, pose.last().pose(), at, (float) AbbiEntity.BURST_RADIUS * Math.min(1, t / 8F), 170);
            } else if (t < AbbiEntity.WARN + AbbiEntity.BURST) {
                float s = (t - AbbiEntity.WARN) / AbbiEntity.BURST;
                float tall = 5.5F * Mth.sin(s * Mth.PI);
                List<Vec3> spine = new ArrayList<>();
                for (int i = 0; i < 12; i++) {
                    float k = i / 11F;
                    spine.add(at.add(Math.sin(i * 0.6 + t) * 0.2 * k, tall * k, Math.cos(i * 0.5 + t) * 0.2 * k));
                }
                AbyssMesh.tentacle(buffers.getBuffer(type), pose.last().pose(), spine, 0.6F, 0.15F, new Vec3(-1, 0, 0), 0, 255, LightTexture.FULL_BRIGHT);
                disc(buffers, pose.last().pose(), at, (float) AbbiEntity.BURST_RADIUS * (1 - s), 140);
            }
        }
        super.render(abbi, yaw, partialTick, pose, buffers, light);
    }

    /** A round on the ground where something of hers comes up or down (a warning: dark red on her black floor, its rim lit). */
    static void disc(MultiBufferSource buffers, Matrix4f m, Vec3 at, float radius, int alpha) {
        VertexConsumer out = buffers.getBuffer(DeepWellRenderTypes.waterfall(AbyssMesh.WHITE));
        int n = 24;
        float y = (float) at.y + 0.04F;
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float inner = radius * 0.82F;
            float cx = (float) at.x, cz = (float) at.z;
            AbyssMesh.face(out, m, 0x4A0614, alpha, LightTexture.FULL_BRIGHT, 1, cx, y, cz, cx + c0 * inner, y, cz + s0 * inner,
                    cx + c1 * inner, y, cz + s1 * inner, cx, y, cz);
            AbyssMesh.face(out, m, 0xB0183A, Math.min(255, alpha + 40), LightTexture.FULL_BRIGHT, 1, cx + c0 * inner, y, cz + s0 * inner,
                    cx + c0 * radius, y, cz + s0 * radius, cx + c1 * radius, y, cz + s1 * radius, cx + c1 * inner, y, cz + s1 * inner);
        }
    }

    // ---------------------------------------------------------------- her head

    private static void head(VertexConsumer out, Matrix4f m, Eye eye, int tint, float gone) {
        List<Face> faces = HEADS.computeIfAbsent(eye, AbbiRenderer::build);
        for (Face f : faces) {
            if (gone > 0 && (f.key * 0x9E3779B1 >>> 8 & 0xFFFF) / 65535F < gone * 1.15F - (f.c[1] / (RY * CUBE)) * 0.15F) {
                continue;
            }
            int rgb = AbyssMesh.mix(f.rgb, tint);
            for (int k = 0; k < 4; k++) {
                out.addVertex(m, f.c[k * 3], f.c[k * 3 + 1], f.c[k * 3 + 2]).setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                        .setUv(0.5F, 0.5F).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            }
        }
    }

    /** Whether her head has a cube at (x, y, z): half of a lumpy ellipsoid lying on the ground. */
    private static boolean solid(int x, int y, int z) {
        if (y < 0) {
            return false;
        }
        double fx = (x + 0.5) / RX, fy = (y + 0.5) / RY, fz = (z + 0.5) / RZ;
        double lump = 1 + 0.045 * Math.sin(x * 0.9 + z * 0.4) * Math.cos(y * 0.7 - z * 0.3) + 0.03 * Math.sin(z * 1.3 + y * 0.5);
        // (Flatter at the back, where her head lies on the ground; her face rounder.)
        double back = x > 0 ? 1.12 : 1;
        return fx * fx * back + fy * fy + fz * fz <= lump * lump;
    }

    private static List<Face> build(Eye eye) {
        List<Face> faces = new ArrayList<>();
        int[][] dirs = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int x = -RX - 1; x <= RX; x++) {
            for (int y = 0; y <= RY; y++) {
                for (int z = -RZ - 1; z <= RZ; z++) {
                    if (!solid(x, y, z)) {
                        continue;
                    }
                    for (int[] d : dirs) {
                        if (d[1] < 0 && y == 0 || solid(x + d[0], y + d[1], z + d[2])) {
                            continue;
                        }
                        faces.add(face(x, y, z, d, colour(x, y, z, d, eye), (x * 73856093) ^ (y * 19349663) ^ (z * 83492791)));
                    }
                }
            }
        }
        return faces;
    }

    /** Her clay's black, a little lighter on top and in bumps; her fringe's outline; her eye on her face. */
    private static int colour(int x, int y, int z, int[] d, Eye eye) {
        // Her eye, on the side of her face that looks along her hall (towards -x): painted on whatever of it faces that way.
        if (x < 0 && d[0] <= 0 && d[1] >= 0) {
            double ey = (y + 0.5 - EYE_Y) / EYE_RY, ez = (z + 0.5 - EYE_Z) / EYE_RZ;
            double r = Math.sqrt(ey * ey + ez * ez);
            switch (eye) {
                case OPEN -> {
                    if (r < 1.0 && r > 0.62) {
                        return 0xF2F2F2;
                    }
                    if (r <= 0.3 && ey < 0.1) {
                        return 0xE8E8E8;
                    }
                    if (r <= 0.62) {
                        return 0x020203;
                    }
                }
                case SHUT, HALF, SQUEEZED -> {
                    // A white curve: shut, a line curving down; half shut, its upper lid lower; squeezed, curving up.
                    double curve = eye == Eye.SQUEEZED ? -0.5 * ez * ez + 0.2 : eye == Eye.HALF ? 0.15 + 0.35 * ez * ez - 0.3 : 0.45 * ez * ez - 0.25;
                    if (Math.abs(ez) < 1.05 && Math.abs(ey - curve) < 0.28) {
                        return 0xEDEDED;
                    }
                    if (eye == Eye.HALF && Math.abs(ez) < 0.95 && ey < curve && ey > curve - 0.55) {
                        return 0x020203;
                    }
                }
            }
            if (eye == Eye.SQUEEZED && Math.abs((z + 0.5 - EYE_Z) / EYE_RZ - 0.6) < 0.18 && y < EYE_Y - 1 && y > EYE_Y - 6) {
                // (A tear.)
                return 0x8FB4FF;
            }
        }
        // Her fringe's outline over her face: a ridge of lighter bumps across her forehead.
        if (y > RY * 0.66 && x < -2 && (x + z * 2 + 100) % 5 == 0) {
            return 0x3A3A46;
        }
        int base = (x * 31 + y * 17 + z * 7 & 7) < 2 ? 0x24242B : 0x18181E;
        return d[1] > 0 ? base + 0x0A0A0A : base;
    }

    private static Face face(int x, int y, int z, int[] d, int rgb, int key) {
        float x0 = x * CUBE, y0 = y * CUBE, z0 = z * CUBE, x1 = x0 + CUBE, y1 = y0 + CUBE, z1 = z0 + CUBE;
        float[] c;
        if (d[1] > 0) c = new float[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0};
        else if (d[1] < 0) c = new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1};
        else if (d[0] > 0) c = new float[]{x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1};
        else if (d[0] < 0) c = new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0};
        else if (d[2] > 0) c = new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1};
        else c = new float[]{x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0};
        float shade = d[1] > 0 ? 1 : d[1] < 0 ? 0.5F : d[0] != 0 ? 0.72F : 0.84F;
        int r = (int) ((rgb >> 16 & 255) * shade), g = (int) ((rgb >> 8 & 255) * shade), b = (int) ((rgb & 255) * shade);
        // (The white of her eye kept white.)
        if ((rgb & 0xFF) > 0xC0) {
            r = rgb >> 16 & 255;
            g = rgb >> 8 & 255;
            b = rgb & 255;
        }
        return new Face(c, r << 16 | g << 8 | b, key);
    }
}
