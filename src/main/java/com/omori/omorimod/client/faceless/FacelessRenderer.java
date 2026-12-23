package com.omori.omorimod.client.faceless;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.friends.FriendRenderer;
import com.omori.omorimod.client.friends.GlitchSprites;
import com.omori.omorimod.faceless.FacelessEntities;
import com.omori.omorimod.faceless.FacelessMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * MEAT ROOM's faceless ones: OMORI's mannequins walking (bs_mannequins), and half out of a hole, their arms on its edge
 * (bs_faceless: tools/headspace/FacelessArt), rising out of it, trembling; let go, falling down it. As KEL?, AUBREY? and
 * HERO? are drawn (GlitchSprites).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class FacelessRenderer extends MobRenderer<FacelessMob, EntityModel<FacelessMob>> {

    private static final ResourceLocation WALKING = FriendRenderer.sheet("bs_mannequins"), CLIMBING = FriendRenderer.sheet("bs_faceless");
    private static final int CELL = 32;
    private static final int[] STEPS = {0, 1, 2, 1};
    /** Half out: the rows of its cell under the floor's edge, by the side seen. */
    private static final int[] BELOW = {7, 8, 8, 7};
    /** A hole's half width and half depth (blocks), how far in from its edge one hangs on. */
    private static final double HOLE_X = 0.875, HOLE_Z = 0.53, IN = 0.12;

    public FacelessRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(FacelessMob entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0.4F);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FacelessEntities.FACELESS.get(), FacelessRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(FacelessMob entity) {
        return WALKING;
    }

    @Override
    protected boolean shouldShowName(FacelessMob entity) {
        return false;
    }

    @Override
    protected float getShadowRadius(FacelessMob entity) {
        return entity.inHole() ? 0 : super.getShadowRadius(entity);
    }

    @Override
    public void render(FacelessMob entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        draw(entity, partialTick, pose, buffers);
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    private static void draw(FacelessMob entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), at = entity.getPosition(partialTick);
        float age = entity.stateAge() + partialTick, ticks = entity.tickCount + partialTick;
        Vec3 way = Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
        // How far to the edge of its hole it faces, along its way.
        double edge = 1 / Math.sqrt(way.x * way.x / (HOLE_X * HOLE_X) + way.z * way.z / (HOLE_Z * HOLE_Z)) - IN;
        double along = 0, up = 0;
        float shake = 0;
        int step;
        boolean half = false;
        switch (entity.state()) {
            case CLIMB -> {
                half = true;
                float k = Math.min(1, age / FacelessMob.RISES), out = 1 - (1 - k) * (1 - k) * (1 - k);
                along = edge * out;
                up = -1.5 * (1 - out);
                // (Heaving itself up, slowly, its arms as in the water; trembling more and more.)
                step = STEPS[(int) (age / 7) % 4];
                shake = k < 1 ? 0 : 0.022F + 0.03F * Math.min(1, (age - FacelessMob.RISES) / 45);
            }
            case FALL -> {
                half = true;
                along = edge * Math.max(0, 1 - age / 4);
                up = -0.035 * age * age;
                step = STEPS[(int) (age / 2) % 4];
            }
            case JUMP -> {
                along = edge * Math.max(0, 1 - age / 6);
                up = -0.6 * Math.max(0, 1 - age / 4);
                step = 0;
            }
            case HIT -> {
                along = 0.45 * Mth.sin(Mth.PI * Math.min(1, age / FacelessMob.HIT_TICKS));
                step = 2;
            }
            default -> step = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo) > 0.015 ? STEPS[(int) (ticks * FacelessMob.QUICKER / 4) % 4] : 1;
        }
        Vec3 off = new Vec3(way.x * along, up, way.z * along), there = at.add(off);
        int side = GlitchSprites.side(entity, partialTick, camera, there);
        FacelessMob.Who who = entity.who();
        GlitchSprites.Frame frame = half
                ? new GlitchSprites.Frame(CLIMBING, 480, 128, (who.ordinal() * 3 + step) * CELL, side * CELL, CELL, BELOW[side])
                : new GlitchSprites.Frame(WALKING, 384, 256, (who.column + step) * CELL, (who.row + side) * CELL, CELL, 1);
        pose.pushPose();
        pose.translate(off.x, off.y, off.z);
        GlitchSprites.draw(entity, partialTick, pose, buffers, camera, there, frame, 0xFFFFFFFF, shake);
        pose.popPose();
    }
}
