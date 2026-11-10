package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbbiTentacle;
import com.omori.omorimod.abyss.AbyssEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * One of ABBI's TENTACLES (abyss/AbbiTentacle) as OMORI draws it fought (its battler, !battle_abbi_tentacle:
 * tools/abyss/AbyssOriginals), standing up out of the ground, its four frames going round: neutral; a moment hurt when
 * hit; its emotion's own row (ANGRY: its red outline; SAD: blue; HAPPY: yellow); beaten, its defeated row (white),
 * sinking away. It comes up out of the ground. Each kind its own way:
 * <ul>
 * <li>one that fights beside her: turned to whoever looks; before each of its attacks it rears back (the moment to step
 * away), then lunges;</li>
 * <li>a guard: two of them crossed in front of the part of her body they guard, facing as she does (never turned);</li>
 * <li>the one that grabs: turned to whoever looks, rearing back before it grabs; holding someone, coiled round its body
 * (the user's: "cuando un tentaculo atrape a omori este se enrollara sobre su cuerpo"): no flat picture then but the
 * TENTACLE itself, of blocks (the user's again: round as a tube it was "demasiado redondeado para minecraft"): square
 * across, each stretch of it a cuboid along the world's own lines (OMORI's picture of it straightened and laid round its
 * four faces: tools/abyss/AbyssCoil), up out of the floor where it stands, over to whoever it holds and round and round
 * it in a square from its shins to its chest, its tip up by its shoulder; winding on as it grabs, tightening at each
 * squeeze. One of those that fight beside her, its GRAB's moment: such a coil too, up out of the floor beside the feet
 * of whoever it holds.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbbiTentacleRenderer extends LivingEntityRenderer<AbbiTentacle, EntityModel<AbbiTentacle>> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/tentacle.png");
    /** Its sheet: its cells (pixels), how many frames across and rows down (neutral, hurt, defeated, sad, angry, happy). */
    static final int CELL_W = 84, CELL_H = 242, FRAMES = 4, ROWS = 6;
    /** How tall it stands (blocks); a guard's two; the one that grabs. */
    public static final float TALL = 7, GUARD_TALL = 7.6F, GRABBER_TALL = 5.8F;
    /** How far a guard's two lean across each other (degrees), how far apart their feet are (of half the part they guard). */
    private static final float GUARD_LEAN = 17, GUARD_APART = 0.42F;
    /** The TENTACLE as a strip, to wrap round the one coiled round whoever it holds: its six rows side by side, its tip at the top. */
    static final ResourceLocation COIL = OmoriSprites.rl("textures/entity/abyss/tentacle_coil.png");
    /**
     * Its coils, of blocks (the user's: "demasiado redondeado para minecraft"): how far from the middle of whoever it holds
     * each side of the square they go round in lies (blocks, to the TENTACLE's own middle), from how high to how high up
     * it, how many sides after the first (four a turn: all under the eyes of whoever it holds: its topmost side just in
     * sight at the foot of what that one sees looking straight on, the rest round its body looking down, none of it right
     * before its face); how thick the TENTACLE is (its half) at its foot, over to the body, round it at first and at last,
     * at its tip; how tall its tip stands; how long it takes winding on (ticks).
     */
    private static final float COIL_SIDE = 0.44F, COIL_FROM = 0.2F, COIL_TO = 1.28F;
    private static final float COIL_FOOT = 0.19F, COIL_REACH = 0.14F, COIL_THICK = 0.12F, COIL_THIN = 0.08F, COIL_TIP = 0.05F, COIL_TIP_TALL = 0.3F;
    private static final int COIL_SIDES = 11, COIL_WINDS = 7;

    public AbbiTentacleRenderer(EntityRendererProvider.Context context) {
        // (A living one's renderer with no model: its picture is drawn by hand, the living's events still sent, so its
        // HEART bar is drawn over it: client/EntityOverlays.)
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(AbbiTentacle entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.TENTACLE.get(), AbbiTentacleRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbbiTentacle tentacle) {
        return SHEET;
    }

    @Override
    public boolean shouldRender(AbbiTentacle tentacle, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return tentacle.distanceToSqr(x, y, z) < 96 * 96;
    }

    @Override
    public void render(AbbiTentacle tentacle, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(tentacle, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        AbbiTentacle.Role role = tentacle.role();
        float tall = role == AbbiTentacle.Role.GUARD ? GUARD_TALL : role == AbbiTentacle.Role.GRABBER ? GRABBER_TALL : TALL;
        float wide = tall * CELL_W / CELL_H;
        boolean dying = tentacle.deathTime > 0 || !tentacle.isAlive();
        float dead = dying ? Mth.clamp((tentacle.deathTime + partialTick) / 20F, 0, 1) : 0;
        // Coming up out of the ground; beaten, sinking back into it (what is under the floor, unseen).
        float rise = Mth.clamp((tentacle.tickCount + partialTick) / tentacle.riseTicks(), 0, 1);
        float lift = -(1 - rise * rise * (3 - 2 * rise)) * tall - dead * tall * 0.8F;
        int row = dying ? 2 : tentacle.hurtTime > 0 ? 1 : AbbiRenderer.emotionRow(tentacle);
        boolean holding = tentacle.holding() && !dying;
        int frame = (int) ((net.minecraft.Util.getMillis() / (holding ? 80 : 190) + tentacle.slot()) % FRAMES);
        // Rearing back before it strikes; lunging as it does. Holding someone: bent over it, writhing.
        float lean = 0, grow = 1;
        if (holding) {
            lean = 20 + 5 * Mth.sin((tentacle.tickCount + partialTick) * 0.9F);
        } else if (tentacle.act() != AbbiTentacle.Act.IDLE && !dying) {
            float t = tentacle.actTicks() + partialTick;
            if (t < AbbiTentacle.TELL) {
                float k = t / AbbiTentacle.TELL;
                lean = -14 * k;
                grow = 1 + 0.08F * k;
            } else if (t < AbbiTentacle.TELL + 6) {
                float k = 1 - (t - AbbiTentacle.TELL) / 6;
                lean = 10 * k;
            }
        }
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES, v0 = row / (float) ROWS, v1 = (row + 1) / (float) ROWS;
        int alpha = (int) (255 * (1 - dead));
        if (holding) {
            // Coiled round whoever it holds.
            coil(tentacle, partialTick, pose, buffers, tentacle.hurtTime > 0 ? 1 : AbbiRenderer.emotionRow(tentacle));
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SHEET));
        pose.pushPose();
        if (holding && role == AbbiTentacle.Role.GRABBER) {
            // (All of it is that coil: no picture of it standing.)
        } else if (role == AbbiTentacle.Role.GUARD) {
            // Two of them crossed in front of the part of her they guard, facing as she does (west).
            double[] across = AbbiEntity.partAcross(tentacle.slot());
            float apart = (float) (across[1] - across[0]) / 2 * GUARD_APART;
            pose.mulPose(Axis.YP.rotationDegrees(-90));
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * apart, lift, side * 0.04F);
                pose.mulPose(Axis.ZP.rotationDegrees(side * GUARD_LEAN));
                AbbiRenderer.sprite(out, pose, -wide / 2, 0, wide / 2, tall, side < 0 ? u0 : u1, v0, side < 0 ? u1 : u0, v1, alpha);
                pose.popPose();
            }
        } else {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 at = tentacle.getPosition(partialTick);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
            pose.translate(0, lift, 0);
            pose.mulPose(Axis.XP.rotationDegrees(lean));
            pose.scale(grow, grow, grow);
            AbbiRenderer.sprite(out, pose, -wide / 2, 0, wide / 2, tall, u0, v0, u1, v1, alpha);
        }
        pose.popPose();
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(tentacle, this, partialTick, pose, buffers, light));
    }

    /**
     * The TENTACLE coiled round whoever it holds (round where that one is seen; else at its {@link AbbiTentacle#aim}), of
     * blocks (the user's: "no esta mal el diseño pero es demasiado redondeado para minecraft"): square across, each
     * stretch of it a cuboid lying along the world's own lines: a post up out of the floor at its foot (the one that grabs:
     * where it stands; one of the others: beside the feet of whoever it holds, on the side it stands), a beam over to the
     * body, then round and round it in a square going up, each side of the square a little higher than the one before, its
     * tip a small post up by the shoulder; thinner as it goes. OMORI's picture of it (its {@code row}) round its four
     * faces, its suckers inwards and up. As much of it as has wound on by now; tighter a moment at each squeeze.
     */
    private static void coil(AbbiTentacle tentacle, float partialTick, PoseStack pose, MultiBufferSource buffers, int row) {
        Vec3 at = tentacle.getPosition(partialTick), held = tentacle.aim();
        // (Round where whoever it holds is seen: in the middle of its coils, however it was jolted.)
        net.minecraft.world.entity.Entity who = tentacle.heldOne();
        if (who != null && who.position().distanceToSqr(held) < 1.5 * 1.5) {
            held = who.getPosition(partialTick);
        }
        float since = tentacle.heldTicks(partialTick);
        double fx = at.x - held.x, fz = at.z - held.z;
        boolean alongX = Math.abs(fx) >= Math.abs(fz);
        double side = COIL_SIDE * (1 - 0.1 * Math.max(0, 1 - since % AbbiTentacle.SQUEEZE_EVERY / 4F));
        double nearest = COIL_SIDE + COIL_FOOT + 0.2;
        if (tentacle.role() != AbbiTentacle.Role.GRABBER || Math.max(Math.abs(fx), Math.abs(fz)) < nearest) {
            // (Not standing by it: up out of the floor beside its feet, on the side it stands.)
            if (alongX) {
                fx = fx < 0 ? -nearest : nearest;
                fz = Mth.clamp(fz, -side, side);
            } else {
                fz = fz < 0 ? -nearest : nearest;
                fx = Mth.clamp(fx, -side, side);
            }
        }
        java.util.List<double[]> runs = new java.util.ArrayList<>();
        // Up out of the floor at its foot (its suckers towards the body).
        run(runs, fx, 0, fz, fx, COIL_FROM, fz, COIL_FOOT, 0, 0, alongX ? (fx < 0 ? 1 : -1) : 0, 0, alongX ? 0 : (fz < 0 ? 1 : -1));
        // Over to the body, to the side of it it stands on (its suckers down).
        double x, z;
        int first;
        if (alongX) {
            x = fx < 0 ? -side : side;
            z = Mth.clamp(fz, -side + 0.06, side - 0.06);
            if (Math.abs(fz - z) > 0.02) {
                run(runs, fx, COIL_FROM, fz, fx, COIL_FROM, z, COIL_REACH, 0, COIL_REACH, 0, -1, 0);
            }
            run(runs, fx, COIL_FROM, z, x, COIL_FROM, z, COIL_REACH, 0, COIL_REACH, 0, -1, 0);
            first = fx < 0 ? 2 : 0;
        } else {
            z = fz < 0 ? -side : side;
            x = Mth.clamp(fx, -side + 0.06, side - 0.06);
            if (Math.abs(fx - x) > 0.02) {
                run(runs, fx, COIL_FROM, fz, x, COIL_FROM, fz, COIL_REACH, 0, COIL_REACH, 0, -1, 0);
            }
            run(runs, x, COIL_FROM, fz, x, COIL_FROM, z, COIL_REACH, 0, COIL_REACH, 0, -1, 0);
            first = fz < 0 ? 3 : 1;
        }
        // Round and round the body in a square (its east side, south, west, north: each ends at its corner), each side a
        // little higher and thinner than the one before; each leaves its corner to the one before it.
        double[][] corner = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}}, inward = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};
        float before = COIL_REACH;
        double y = COIL_FROM;
        for (int i = 0; i <= COIL_SIDES; i++) {
            int s = (first + i) % 4;
            float half = Mth.lerp(i / (float) COIL_SIDES, COIL_THICK, COIL_THIN);
            y = Mth.lerp(i / (float) COIL_SIDES, COIL_FROM, COIL_TO);
            double toX = corner[s][0] * side, toZ = corner[s][1] * side;
            run(runs, x, y, z, toX, y, toZ, half, before, half, inward[s][0], 0, inward[s][1]);
            x = toX;
            z = toZ;
            before = half;
        }
        // Its tip: a small post up by the shoulder, on its last corner.
        int last = (first + COIL_SIDES) % 4;
        run(runs, x, y + COIL_THIN, z, x, y + COIL_THIN + COIL_TIP_TALL, z, COIL_TIP, 0, 0, inward[last][0], 0, inward[last][1]);
        double all = 0;
        for (double[] r : runs) {
            all += Math.abs(r[3] - r[0]) + Math.abs(r[4] - r[1]) + Math.abs(r[5] - r[2]);
        }
        // As much of it as has wound on by now.
        double shown = Mth.clamp(since / COIL_WINDS, 0, 1) * all, done = 0;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(COIL));
        pose.pushPose();
        pose.translate(held.x - at.x, held.y - at.y, held.z - at.z);
        PoseStack.Pose top = pose.last();
        for (double[] r : runs) {
            double length = Math.abs(r[3] - r[0]) + Math.abs(r[4] - r[1]) + Math.abs(r[5] - r[2]);
            if (done >= shown) {
                break;
            }
            double part = Math.min(1, (shown - done) / Math.max(1e-6, length));
            cuboid(out, top, r, part, row, (float) (1 - done / all), (float) (1 - (done + length * part) / all));
            done += length;
        }
        pose.popPose();
    }

    /**
     * A stretch of the coiled TENTACLE: from (x0, y0, z0) to (x1, y1, z1) along one of the world's lines, {@code half} thick
     * to each side, begun {@code skip} on from its start (what it starts in is another's) and going {@code on} past its end
     * (its corner); its suckers' face towards (inX, inY, inZ).
     */
    private static void run(java.util.List<double[]> runs, double x0, double y0, double z0, double x1, double y1, double z1, double half, double skip,
                            double on, double inX, double inY, double inZ) {
        runs.add(new double[]{x0, y0, z0, x1, y1, z1, half, skip, on, inX, inY, inZ});
    }

    /**
     * One of those stretches drawn ({@code part} of it: what has wound on): a cuboid, its four long faces each a quarter of
     * OMORI's picture of the TENTACLE across (its suckers' face first, then the one over it), {@code v0} to {@code v1} of
     * it along; its two ends its body's dark; each face lit as a block's (its own way out).
     */
    private static void cuboid(VertexConsumer out, PoseStack.Pose top, double[] r, double part, int row, float v0, float v1) {
        Vec3 from = new Vec3(r[0], r[1], r[2]), to = new Vec3(r[3], r[4], r[5]);
        double length = from.distanceTo(to);
        if (length < 1e-4) {
            return;
        }
        Vec3 way = to.subtract(from).scale(1 / length), in = new Vec3(r[9], r[10], r[11]), over = in.cross(way);
        double start = Math.min(r[7], length), end = part >= 1 ? length + r[8] : Math.max(start, length * part);
        if (end - start < 1e-4) {
            return;
        }
        Vec3 a = from.add(way.scale(start)), b = from.add(way.scale(end));
        // (Its four long edges, going round: each face between two of them.)
        Vec3[] edge = {in.subtract(over).scale(r[6]), in.add(over).scale(r[6]), over.subtract(in).scale(r[6]), in.add(over).scale(-r[6])};
        Vec3[] faces = {in, over, in.scale(-1), over.scale(-1)};
        for (int f = 0; f < 4; f++) {
            Vec3 k0 = edge[f], k1 = edge[(f + 1) % 4];
            float u0 = (row + f / 4F) / ROWS, u1 = (row + (f + 1) / 4F) / ROWS;
            corner(out, top, a.add(k0), u0, v0, faces[f]);
            corner(out, top, b.add(k0), u0, v1, faces[f]);
            corner(out, top, b.add(k1), u1, v1, faces[f]);
            corner(out, top, a.add(k1), u1, v0, faces[f]);
        }
        float u0 = (row + 0.56F) / ROWS, u1 = (row + 0.7F) / ROWS, bit = (v1 - v0) * 0.1F;
        for (int e = 0; e < 2; e++) {
            Vec3 p = e == 0 ? a : b, face = e == 0 ? way.scale(-1) : way;
            float v = e == 0 ? v0 : v1 - bit;
            corner(out, top, p.add(edge[0]), u0, v, face);
            corner(out, top, p.add(edge[1]), u1, v, face);
            corner(out, top, p.add(edge[2]), u1, v + bit, face);
            corner(out, top, p.add(edge[3]), u0, v + bit, face);
        }
    }

    private static void corner(VertexConsumer out, PoseStack.Pose top, Vec3 at, float u, float v, Vec3 face) {
        out.addVertex(top, (float) at.x, (float) at.y, (float) at.z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT)
                .setNormal(top, (float) face.x, (float) face.y, (float) face.z);
    }

    @Override
    protected boolean shouldShowName(AbbiTentacle tentacle) {
        return false;
    }
}
