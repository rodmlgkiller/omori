package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbbiTentacle;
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

import java.util.ArrayList;
import java.util.List;

/**
 * ABBI's TENTACLES (abyss/AbbiTentacle) as OMORI draws them in her fight, made solid: tall, black, of clay, their suckers
 * down one side, tapering; swaying while they wait; rearing back and slamming down where they aimed; wrapping round whom
 * they GRAB; lashing (WEAKEN), spitting (GOOP) at them; rising out of the ground and sinking back into it (beaten); red a
 * moment when hit, ANGRY's red over them meanwhile.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbbiTentacleRenderer extends EntityRenderer<AbbiTentacle> {

    /** How tall one stands; how many pieces it is made of. */
    static final float TALL = 7.5F;
    static final int PIECES = 18;

    public AbbiTentacleRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7F;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.TENTACLE.get(), AbbiTentacleRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbbiTentacle tentacle) {
        return AbyssMesh.WHITE;
    }

    @Override
    public boolean shouldRender(AbbiTentacle tentacle, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        // (It reaches far from its foot: drawn whenever near.)
        return tentacle.distanceToSqr(x, y, z) < 96 * 96;
    }

    @Override
    public void render(AbbiTentacle tentacle, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = (tentacle.tickCount + partialTick) / 20F;
        Vec3 foot = tentacle.getPosition(partialTick);
        float up = Math.min(1, (tentacle.tickCount + partialTick) / AbbiTentacle.RISE);
        if (tentacle.deathTime > 0) {
            up = Math.max(0, 1 - (tentacle.deathTime + partialTick) / 20F);
        }
        up = up * up * (3 - 2 * up);
        List<Vec3> spine = spine(tentacle, foot, time, partialTick);
        // Rising or sinking: as much of it out of the ground (its foot down there).
        float sunk = (1 - up) * TALL;
        List<Vec3> shown = new ArrayList<>();
        for (Vec3 p : spine) {
            shown.add(p.add(0, -sunk, 0));
        }
        Vec3 aimed = tentacle.aim().subtract(foot);
        Vec3 side = new Vec3(aimed.x, 0, aimed.z);
        side = side.lengthSqr() < 1e-4 ? new Vec3(-1, 0, 0) : side.normalize();
        int tint = tentacle.hurtTime > 0 ? 0x90FF2020 : tentacle.angry() ? (int) (90 + 50 * Mth.sin(time * 5)) << 24 | 0xC01818 : 0;
        RenderType type = RenderType.entityCutoutNoCull(AbyssMesh.WHITE);
        VertexConsumer out = buffers.getBuffer(type);
        pose.pushPose();
        AbyssMesh.tentacle(out, pose.last().pose(), clipped(shown), 0.55F, 0.16F, side, tint, 255, LightTexture.FULL_BRIGHT);
        // Rearing back to slam: where it will come down, warned on the floor.
        float t = tentacle.actTicks() + partialTick;
        if (tentacle.act() == AbbiTentacle.Act.SLAM && t < AbbiTentacle.WINDUP + 2) {
            AbbiRenderer.disc(buffers, pose.last().pose(), new Vec3(aimed.x, aimed.y, aimed.z),
                    (float) AbbiTentacle.SLAM_RADIUS * Math.min(1, t / 6F), 190);
        }
        pose.popPose();
        super.render(tentacle, yaw, partialTick, pose, buffers, light);
    }

    /** Only what is out of the ground. */
    private static List<Vec3> clipped(List<Vec3> spine) {
        List<Vec3> out = new ArrayList<>();
        for (Vec3 p : spine) {
            if (p.y > -0.3) {
                out.add(p);
            }
        }
        return out;
    }

    /** Where its pieces are now (from its foot), as it does what it does. */
    static List<Vec3> spine(AbbiTentacle tentacle, Vec3 foot, float time, float partialTick) {
        int t = tentacle.actTicks();
        float tp = t + partialTick;
        Vec3 aim = tentacle.aim().subtract(foot);
        Vec3 flat = new Vec3(aim.x, 0, aim.z);
        double far = flat.length();
        Vec3 dir = far < 1e-3 ? new Vec3(-1, 0, 0) : flat.scale(1 / far);
        int seed = tentacle.getId();
        List<Vec3> out = new ArrayList<>();
        switch (tentacle.act()) {
            case SLAM -> {
                if (tp < AbbiTentacle.WINDUP) {
                    // Rearing back, away from where it will come down.
                    float back = tp / AbbiTentacle.WINDUP;
                    sway(out, time, seed, TALL * (1 + 0.15F * back), dir.scale(-2.2 * back));
                } else {
                    float s = Math.min(1, (tp - AbbiTentacle.WINDUP) / 3F);
                    float lift = Math.max(0, (tp - AbbiTentacle.WINDUP - AbbiTentacle.STRIKE_SHOWN + 4) / 4F);
                    Vec3 end = aim.add(0, 0.4 + 3 * lift, 0);
                    Vec3 top = new Vec3(0, TALL, 0).add(dir.scale(-2.2));
                    Vec3 hit = top.lerp(end, s);
                    AbyssMesh.curve(out, Vec3.ZERO, new Vec3(0, TALL * 0.95, 0).add(dir.scale(far * 0.25)), hit, PIECES);
                }
            }
            case GRAB -> {
                if (tp < AbbiTentacle.GRAB_AT) {
                    float s = tp / AbbiTentacle.GRAB_AT;
                    Vec3 reach = new Vec3(0, TALL, 0).lerp(aim.add(0, 1, 0), s);
                    AbyssMesh.curve(out, Vec3.ZERO, new Vec3(0, TALL * 0.9, 0), reach, PIECES);
                } else {
                    // Its end wound round whom it holds.
                    List<Vec3> arm = new ArrayList<>();
                    Vec3 at = aim.add(0, 1, 0);
                    AbyssMesh.curve(arm, Vec3.ZERO, new Vec3(0, TALL * 0.85, 0).add(dir.scale(far * 0.3)), at.subtract(dir.scale(0.8)), PIECES - 6);
                    out.addAll(arm);
                    for (int i = 0; i < 6; i++) {
                        double a = time * 2 + i * 1.1;
                        out.add(at.add(Math.cos(a) * 0.75, -0.4 + i * 0.22, Math.sin(a) * 0.75));
                    }
                }
            }
            case WEAKEN -> {
                float s = Mth.clamp(1 - Math.abs(tp - AbbiTentacle.WEAKEN_AT) / AbbiTentacle.WEAKEN_AT, 0, 1);
                Vec3 lash = new Vec3(0, TALL, 0).lerp(aim, s * 0.85);
                AbyssMesh.curve(out, Vec3.ZERO, new Vec3(0, TALL * 0.9, 0), lash, PIECES);
            }
            case GOOP -> {
                float s = Mth.clamp(1 - Math.abs(tp - AbbiTentacle.GOOP_AT) / AbbiTentacle.GOOP_AT, 0, 1);
                sway(out, time, seed, TALL, dir.scale(1.6 * s));
            }
            default -> sway(out, time, seed, TALL, Vec3.ZERO);
        }
        return out;
    }

    /** Up from its foot, swaying (its top {@code lean} off its foot more). */
    static void sway(List<Vec3> out, float time, int seed, float tall, Vec3 lean) {
        for (int i = 0; i < PIECES; i++) {
            float t = i / (float) (PIECES - 1);
            float bend = t * t;
            double x = Math.sin(time * 1.3 + i * 0.42 + seed) * 0.55 * bend + lean.x * bend;
            double z = Math.cos(time * 1.1 + i * 0.37 + seed * 1.7) * 0.55 * bend + lean.z * bend;
            out.add(new Vec3(x, tall * t, z));
        }
    }
}
