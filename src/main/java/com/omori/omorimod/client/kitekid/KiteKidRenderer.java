package com.omori.omorimod.client.kitekid;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.kitekid.KiteKidEntities;
import com.omori.omorimod.kitekid.KiteKidEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * KITE KID as OMORI draws him on the map (textures/entity/kite_kid/kite_kid.png: his sprite, a third bigger), standing
 * upright turned to the camera, lit as drawn, the way he faces shown by his sprite's rows (from behind, a side, the front:
 * so he is seen turning round, and his steps as he runs). Corrupted: his rows of pixels torn sideways now and then, a
 * row swapped for another way, colours split, bits of his battle drawing (kite_kid_battle.png, its glitched row) torn
 * through him; much of him always, more as the fight goes on and the more he does. What he is about to do shows: red
 * winding up a blow or a RUSH (and its line on the ground, steady once he won't turn), his colours flickering as he calls
 * kites or mends one, reeling dizzy. Beaten, the glitch takes all of him, and his picture goes as a television's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class KiteKidRenderer extends MobRenderer<KiteKidEntity, EntityModel<KiteKidEntity>> {

    static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/kite_kid.png");
    static final ResourceLocation BATTLE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/kite_kid_battle.png");
    static final ResourceLocation MARKS = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/marks.png");
    /**
     * His sprite: 32 px frames, 3 a row (RPG Maker's walk 0 1 2), rows down, left, right, up; how tall a frame is drawn (a
     * little over OMORI's own size: the user's).
     */
    private static final int FRAME = 32;
    static final float HEIGHT = 2.08F;
    /** His battle drawing's frames (146 x 174, 4 a row; rows idle, hurt, glitched). */
    private static final int BATTLE_W = 146, BATTLE_H = 174;
    /** His sprite cut in bands (rows of pixels, 2 each) for the glitch. */
    private static final int BANDS = 16;
    /** The glitch's colours (TV GIRL's): pink, cyan. */
    private static final float[] PINK = {1, 0.45F, 0.8F}, CYAN = {0.35F, 0.95F, 1};
    private static final int[] WALK = {0, 1, 2, 1};

    public KiteKidRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(KiteKidEntity entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0.5F);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(KiteKidEntities.KITE_KID.get(), KiteKidRenderer::new);
        event.registerEntityRenderer(KiteKidEntities.KIDS_KITE.get(), FlyingKiteRenderer::new);
        event.registerEntityRenderer(KiteKidEntities.GLITCHED_KITE.get(), FlyingKiteRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(KiteKidEntity entity) {
        return SHEET;
    }

    @Override
    public void render(KiteKidEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        // Drawn once the ground is (KiteKidClient): the Vast Forest's ground is drawn after the entities, and what is
        // see-through of him (and his RUSH's line on it) would otherwise show what was behind before it, not the ground.
        LATER.add(entity);
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    /** Those to draw once the ground is, this frame. */
    private static final java.util.List<KiteKidEntity> LATER = new java.util.ArrayList<>();

    /** This frame's, now (at the camera: {@code camera}), after the ground (KiteKidClient). */
    static void drawLater(PoseStack pose, MultiBufferSource buffers, Vec3 camera, float partialTick) {
        java.util.List<KiteKidEntity> now = java.util.List.copyOf(LATER);
        LATER.clear();
        for (KiteKidEntity entity : now) {
            if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity) instanceof KiteKidRenderer renderer) {
                Vec3 at = entity.getPosition(partialTick);
                pose.pushPose();
                pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
                if (entity.action() == KiteKidEntity.Action.RUSH_AIM) {
                    renderer.drawRushLine(entity, pose, buffers, partialTick);
                }
                renderer.draw(entity, partialTick, pose, buffers);
                pose.popPose();
            }
        }
    }

    /** How much the glitch has him now (0 none .. 1 all): much of him always, more as the fight goes on; all of him beaten. */
    static float glitch(KiteKidEntity entity, float partialTick) {
        float age = entity.stateAge() + partialTick;
        return switch (entity.state()) {
            case IDLE -> 0.55F;
            case REVEAL -> age < KiteKidEntity.REVEAL_GLITCH ? 0.55F + 0.45F * age / KiteKidEntity.REVEAL_GLITCH
                    : age < KiteKidEntity.REVEAL_GLITCH + 8 ? 1 : 0.8F;
            case FIGHT -> {
                float g = 0.6F + 0.25F * (1 - entity.getHealth() / Math.max(1, entity.getMaxHealth())) + (entity.worse() ? 0.15F : 0);
                yield Math.min(1, g + switch (entity.action()) {
                    case CALL, REPAIR -> 0.25F;
                    case STUNNED -> 0.35F;
                    case SWIPE, RUSH_AIM -> 0.15F;
                    default -> 0;
                });
            }
            case GOING -> 1;
        };
    }

    private void draw(KiteKidEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = entity.getPosition(partialTick);
        // The way he faces from where he is seen: his back, a side, his front.
        float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        float toCamera = (float) Math.toDegrees(Math.atan2(-(camera.x - at.x), camera.z - at.z));
        float facing = Mth.wrapDegrees(body - toCamera);
        int row = Math.abs(facing) <= 45 ? 0 : Math.abs(facing) >= 135 ? 3 : facing > 0 ? 1 : 2;
        double moved = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo);
        float ticks = entity.tickCount + partialTick;
        int frame = moved > 0.02 ? WALK[(int) (ticks / (moved > 0.3 ? 2.2F : 4.5F)) % 4] : 1;
        KiteKidEntity.Action action = entity.action();
        float actionAge = entity.actionAge() + partialTick;
        // What he is about to do, showing.
        float r = 1, g = 1, b = 1, alpha = 1, shake = 0, squash = 1, lean = 0;
        switch (action) {
            case SWIPE -> {
                float p = 0.5F + 0.5F * Mth.sin(actionAge * 1.2F);
                g = b = 0.45F + 0.4F * p;
                frame = actionAge < (entity.worse() ? 7 : 10) ? 0 : 2;
                shake = 0.02F;
            }
            case RUSH_AIM -> {
                float p = 0.5F + 0.5F * Mth.sin(actionAge * (entity.aimSet() ? 2.4F : 0.9F));
                g = b = 0.4F + 0.45F * p;
                shake = entity.aimSet() ? 0.05F : 0.02F;
                lean = 0.1F;
            }
            case RUSH -> {
                g = b = 0.7F;
                lean = 0.18F;
            }
            case DIZZY, STUNNED -> lean = 0.12F * Mth.sin(ticks * 0.5F);
            case CALL -> {
                boolean pink = (int) (actionAge / 3) % 2 == 0;
                r = pink ? 1 : 0.55F;
                g = pink ? 0.55F : 0.95F;
                b = 1;
                shake = 0.03F;
            }
            case REPAIR -> {
                r = 0.7F;
                g = b = 1;
                squash = 0.82F;
            }
            default -> {
            }
        }
        if (entity.state() == KiteKidEntity.State.REVEAL && entity.stateAge() < KiteKidEntity.REVEAL_GLITCH + 8) {
            shake = 0.015F + 0.05F * Math.min(1, entity.stateAge() / (float) KiteKidEntity.REVEAL_GLITCH);
        }
        float glitch = glitch(entity, partialTick);
        // A new glitch every other tick; every tick once it has all of him.
        int moment = (int) ((entity.level().getGameTime() + entity.getId() * 13L) / (glitch >= 1 ? 1 : 2));
        RandomSource random = RandomSource.create(moment * 341873128712L + entity.getId());
        // Stretched or squashed a moment; now and then gone a moment altogether.
        float wide = 1, tall = 1, white = 0;
        if (random.nextFloat() < glitch * 0.12F) {
            wide = 0.8F + random.nextFloat() * 0.5F;
            tall = 0.85F + random.nextFloat() * 0.3F;
        }
        if (random.nextFloat() < glitch * 0.06F) {
            alpha *= 0.2F;
        }
        if (entity.state() == KiteKidEntity.State.GOING) {
            // Glitching out; at the end his picture going as a television's: squeezed into a bright line, then a dot.
            shake = 0.08F;
            float off = (entity.deathTime + partialTick - (KiteKidEntity.GOING_TICKS - KiteKidEntity.GOING_OFF)) / KiteKidEntity.GOING_OFF;
            if (off > 0) {
                float k = Math.min(1, off);
                tall = Math.max(0.015F, (1 - k) * (1 - k) * (1 - k));
                wide = k < 0.6F ? 1 + k : 1.6F * (1 - (k - 0.6F) / 0.4F);
                white = Math.min(1, k * 1.6F);
                shake = 0;
                alpha = 1;
            }
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        float px = HEIGHT / FRAME, height = HEIGHT * squash * tall, half = HEIGHT / 2 * wide;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        if (entity.state() == KiteKidEntity.State.GOING && tall < 1) {
            // (Squeezed about his middle, not his feet.)
            pose.translate(0, HEIGHT * squash * (1 - tall) / 2, 0);
        }
        if (shake > 0) {
            pose.translate((random.nextFloat() - 0.5F) * 2 * shake, (random.nextFloat() - 0.5F) * shake, 0);
        }
        if (random.nextFloat() < glitch * 0.1F) {
            // Slipped up or down a pixel or two.
            pose.translate(0, (random.nextInt(5) - 2) * px, 0);
        }
        if (lean != 0) {
            // Leaning into a run, reeling: turned about his feet.
            pose.mulPose(Axis.ZP.rotation(row == 1 ? lean : row == 2 ? -lean : lean * 0.4F));
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SHEET));
        Matrix4f m = pose.last().pose();
        // His rows of pixels in bands (the glitch): torn sideways, missing, from another way or step, one pixel row
        // smeared down a band, the bands in TV GIRL's pink or cyan; bits of his battle drawing torn through him.
        int tearFrom = -1, tearTo = -1;
        if (random.nextFloat() < glitch * 0.2F) {
            tearFrom = random.nextInt(BANDS - 4);
            tearTo = tearFrom + 1 + random.nextInt(4);
        }
        float bandRows = FRAME / (float) BANDS;
        for (int band = 0; band < BANDS; band++) {
            boolean missing = random.nextFloat() < glitch * 0.06F;
            int bandRow = random.nextFloat() < glitch * 0.22F ? random.nextInt(4) : row;
            int bandFrame = random.nextFloat() < glitch * 0.18F ? random.nextInt(3) : frame;
            float shift = random.nextFloat() < glitch * 0.55F ? (random.nextInt(13) - 6) * px : 0;
            boolean smear = random.nextFloat() < glitch * 0.08F;
            float[] tint = random.nextFloat() < glitch * 0.15F ? (random.nextBoolean() ? PINK : CYAN) : null;
            if (missing || band >= tearFrom && band <= tearTo) {
                continue;
            }
            float v0 = (bandRow * FRAME + band * bandRows) / (4F * FRAME), v1 = v0 + (smear ? 0.5F : bandRows) / (4F * FRAME);
            float u0 = bandFrame / 3F, u1 = (bandFrame + 1) / 3F;
            float top = height * (1 - band / (float) BANDS), bottom = height * (1 - (band + 1) / (float) BANDS);
            int colour = tint == null ? colour(r, g, b, alpha) : colour(r * tint[0], g * tint[1], b * tint[2], alpha);
            quad(out, pose, m, -half + shift, top, half + shift, bottom, u0, v0, u1, v1, colour, overlay);
        }
        if (glitch > 0.3F && random.nextFloat() < 0.25F + glitch * 0.45F) {
            // His colours split: a red and a cyan of him, a little aside.
            float split = (1 + random.nextInt(3)) * px;
            float v0 = row * FRAME / (4F * FRAME), v1 = (row + 1) * FRAME / (4F * FRAME), u0 = frame / 3F, u1 = (frame + 1) / 3F;
            quad(out, pose, m, -half - split, height, half - split, 0, u0, v0, u1, v1, colour(1, 0.2F, 0.3F, alpha * 0.4F), overlay);
            quad(out, pose, m, -half + split, height, half + split, 0, u0, v0, u1, v1, colour(0.2F, 0.9F, 1, alpha * 0.4F), overlay);
        }
        if (tearFrom >= 0) {
            // Torn through: his battle drawing, glitched (or not), in those bands, as wide as it is drawn. (After his
            // sprite's: another texture's buffer ends that one, which is not drawn into after this.)
            VertexConsumer battle = buffers.getBuffer(RenderType.entityTranslucent(BATTLE));
            int bRow = random.nextFloat() < 0.7F ? 2 : 0, bFrame = random.nextInt(4);
            float width = height * BATTLE_W / BATTLE_H * wide, shift = (random.nextInt(9) - 4) * px;
            float v0 = (bRow + tearFrom / (float) BANDS) / 3F, v1 = (bRow + (tearTo + 1) / (float) BANDS) / 3F;
            float top = height * (1 - tearFrom / (float) BANDS), bottom = height * (1 - (tearTo + 1) / (float) BANDS);
            quad(battle, pose, m, -width / 2 + shift, top, width / 2 + shift, bottom, bFrame / 4F, v0, (bFrame + 1) / 4F, v1,
                    colour(r, g, b, alpha * 0.95F), overlay);
        }
        if (white > 0) {
            // Going: white over him, as a picture going off.
            VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucent(MARKS));
            quad(glow, pose, m, -half * 0.8F, height, half * 0.8F, 0, 2 / 3F + 0.01F, 0.01F, 1 - 0.01F, 0.99F, colour(1, 1, 1, white), overlay);
        }
        pose.popPose();
    }

    /** His RUSH's way, on the ground ahead of him: red, faint while he turns after them, bright once it is set. */
    private void drawRushLine(KiteKidEntity entity, PoseStack pose, MultiBufferSource buffers, float partialTick) {
        float age = entity.actionAge() + partialTick;
        boolean set = entity.aimSet();
        float alpha = set ? 0.5F + 0.3F * Mth.sin(age * 2.2F) : 0.18F + 0.1F * Mth.sin(age * 0.8F);
        float yaw = entity.aim() * Mth.DEG_TO_RAD;
        float wx = -Mth.sin(yaw), wz = Mth.cos(yaw), sx = -wz, sz = wx;
        float length = (float) KiteKidEntity.rushLength() + 0.8F, half = 0.6F, y = 0.04F;
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(MARKS));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        int colour = colour(1, 0.15F, 0.25F, alpha);
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        float u0 = 2 / 3F + 0.01F, u1 = 1 - 0.01F;
        ground(out, last, m, sx * half, y, sz * half, u0, 0, colour, overlay);
        ground(out, last, m, sx * half + wx * length, y, sz * half + wz * length, u0, 1, colour, overlay);
        ground(out, last, m, -sx * half + wx * length, y, -sz * half + wz * length, u1, 1, colour, overlay);
        ground(out, last, m, -sx * half, y, -sz * half, u1, 0, colour, overlay);
    }

    static int colour(float r, float g, float b, float a) {
        return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | (int) (Mth.clamp(r, 0, 1) * 255) << 16 | (int) (Mth.clamp(g, 0, 1) * 255) << 8
                | (int) (Mth.clamp(b, 0, 1) * 255);
    }

    /** A quad standing up (x across, y up), its drawing's left on the camera's left. */
    static void quad(VertexConsumer out, PoseStack pose, Matrix4f m, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1,
                     int colour, int overlay) {
        vertex(out, pose.last(), m, x0, y0, 0, u0, v0, colour, overlay);
        vertex(out, pose.last(), m, x0, y1, 0, u0, v1, colour, overlay);
        vertex(out, pose.last(), m, x1, y1, 0, u1, v1, colour, overlay);
        vertex(out, pose.last(), m, x1, y0, 0, u1, v0, colour, overlay);
    }

    static void ground(VertexConsumer out, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float u, float v, int colour, int overlay) {
        vertex(out, last, m, x, y, z, u, v, colour, overlay);
    }

    /** Lit as drawn (the Vast Forest's flat drawings: full light, facing up). */
    static void vertex(VertexConsumer out, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float u, float v, int colour, int overlay) {
        out.addVertex(m, x, y, z).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }
}
