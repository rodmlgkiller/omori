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
 * (bs_faceless: tools/headspace/FacelessArt), rising out of it, trembling; let go, falling down it; running, diving at OMORI,
 * on top of it. As KEL?, AUBREY? and
 * HERO? are drawn (GlitchSprites).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class FacelessRenderer extends MobRenderer<FacelessMob, EntityModel<FacelessMob>> {

    private static final ResourceLocation WALKING = FriendRenderer.sheet("bs_mannequins"), CLIMBING = FriendRenderer.sheet("bs_faceless"),
            RUNNING = FriendRenderer.sheet("bs_faceless_run"), DIVING = FriendRenderer.sheet("bs_faceless_dive");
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
        boolean half = false, flat = false, runs = false;
        int below = -1;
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
            case GRAB -> {
                // (Out of it at once, both its hands round OMORI's leg, pulling at it.)
                half = true;
                float k = Math.min(1, age / 4), out = 1 - (1 - k) * (1 - k);
                along = edge * out + 0.05 * Mth.sin(age * 0.6F);
                up = -1.3 * (1 - out);
                step = 0;
                shake = 0.03F;
            }
            case CROUCH -> {
                along = -0.12 * Math.min(1, age / 5);
                up = -0.12 * Math.min(1, age / 5);
                step = 1;
                shake = 0.05F;
            }
            case DIVE -> {
                flat = true;
                up = 0.35;
                step = 0;
            }
            case MISS -> {
                flat = true;
                step = (int) (age / 5) % 2;
                shake = age < 4 ? 0.04F : 0;
            }
            case PIN -> {
                // (Its legs past OMORI, unseen: its arms on it, its face over it; its blow a lurch at it.)
                half = true;
                float blow = entity.getAttackAnim(partialTick);
                along = 0.16 * Mth.sin(Mth.PI * blow) + 0.03 * Mth.sin(age * 0.5F);
                up = -0.16 + 0.04 * Mth.sin(age * 0.35F) - 0.1 * Mth.sin(Mth.PI * blow);
                step = blow > 0 ? 1 : (int) (age / 9) % 2;
                below = 2;
            }
            default -> {
                boolean goes = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo) > 0.015;
                runs = goes && entity.runs();
                step = runs ? (int) (ticks / 1.15F) % 8 : goes ? STEPS[(int) (ticks * FacelessMob.QUICKER / 4) % 4] : 1;
            }
        }
        Vec3 off = new Vec3(way.x * along, up, way.z * along), there = at.add(off);
        int side = GlitchSprites.side(entity, partialTick, camera, there);
        FacelessMob.Who who = entity.who();
        // (Laid flat, seen from its sides; from before and behind, its head and arms coming, as one swims.)
        boolean across = side == 1 || side == 2;
        GlitchSprites.Frame frame = half || flat && !across
                ? new GlitchSprites.Frame(CLIMBING, 480, 128, (who.ordinal() * 3 + step) * CELL, side * CELL, CELL, below >= 0 ? below : BELOW[side])
                : flat ? new GlitchSprites.Frame(DIVING, 320, 64, (who.ordinal() * 2 + step) * CELL, (side - 1) * CELL, CELL, 1)
                : runs ? new GlitchSprites.Frame(RUNNING, 1280, 128, (who.ordinal() * 8 + step) * CELL, side * CELL, CELL, 1)
                : new GlitchSprites.Frame(WALKING, 384, 256, (who.column + step) * CELL, (who.row + side) * CELL, CELL, 1);
        pose.pushPose();
        pose.translate(off.x, off.y, off.z);
        GlitchSprites.draw(entity, partialTick, pose, buffers, camera, there, frame, 0xFFFFFFFF, shake);
        pose.popPose();
    }
}
