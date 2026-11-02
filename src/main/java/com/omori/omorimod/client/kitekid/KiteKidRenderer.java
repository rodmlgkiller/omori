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
 * so he is seen turning round, and his steps as he runs). Corrupted almost past knowing, a new way every tick: cut in
 * rows of pixels and in columns, the rows torn sideways (now and then far), gone, from another way or step, mirrored, in
 * a glitch colour; the columns slid up or down, blocks of him from elsewhere in his sheet, ghosts of him aside, his
 * colours split, bits of his battle drawing (kite_kid_battle.png, its glitched row) torn through him, blocks of noise over
 * him; more as the fight goes on and the more he does. What he is about to do still shows: red winding up a blow or a RUSH
 * (and its line on the ground, steady once he won't turn), his colours flickering as he calls kites or mends one, reeling
 * dizzy. Beaten, the glitch takes all of him, and his picture goes as a television's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class KiteKidRenderer extends MobRenderer<KiteKidEntity, EntityModel<KiteKidEntity>> {

    static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/kite_kid.png");
    static final ResourceLocation BATTLE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/kite_kid_battle.png");
    static final ResourceLocation MARKS = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/marks.png");
    /** MARKS's white square (its right third), a little in from its edges. */
    static final float WHITE_U0 = 2 / 3F + 0.01F, WHITE_U1 = 1 - 0.01F;
    /**
     * His sprite: 32 px frames, 3 a row (RPG Maker's walk 0 1 2), rows down, left, right, up; how tall a frame is drawn (a
     * little over OMORI's own size: the user's).
     */
    private static final int FRAME = 32;
    static final float HEIGHT = 2.08F;
    /** His battle drawing's frames (146 x 174, 4 a row; rows idle, hurt, glitched). */
    private static final int BATTLE_W = 146, BATTLE_H = 174;
    /** His sprite cut for the glitch: in rows of pixels, and in columns 4 pixels wide. */
    private static final int BANDS = 32, COLUMNS = 8;
    /** The glitch's colours: TV GIRL's pink and cyan, a violet, a dark purple (no red: red is what he is about to do). */
    static final float[] PINK = {1, 0.45F, 0.8F}, CYAN = {0.35F, 0.95F, 1};
    private static final float[][] TINTS = {PINK, CYAN, {0.6F, 0.45F, 1}, {0.3F, 0.18F, 0.45F}};
    /** Its blocks of noise: black, white, pink, cyan, purple. */
    static final float[][] NOISE = {{0.03F, 0.02F, 0.06F}, {1, 1, 1}, PINK, CYAN, {0.5F, 0.25F, 0.85F}};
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

    /** How much the glitch has him now (0 none .. 1 all): nearly all of him always, more as the fight goes on; all beaten. */
    static float glitch(KiteKidEntity entity, float partialTick) {
        float age = entity.stateAge() + partialTick;
        return switch (entity.state()) {
            case IDLE -> 0.85F;
            case REVEAL -> age < KiteKidEntity.REVEAL_GLITCH ? 0.85F + 0.15F * age / KiteKidEntity.REVEAL_GLITCH : 1;
            case FIGHT -> {
                float g = 0.88F + 0.08F * (1 - entity.getHealth() / Math.max(1, entity.getMaxHealth())) + (entity.worse() ? 0.06F : 0);
                yield Math.min(1, g + switch (entity.action()) {
                    case CALL, REPAIR, STUNNED -> 0.12F;
                    case SWIPE, RUSH_AIM -> 0.06F;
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
        // A new glitch every tick (every other while it has a little less of him).
        int moment = (int) ((entity.level().getGameTime() + entity.getId() * 13L) / (glitch >= 0.9F ? 1 : 2));
        RandomSource random = RandomSource.create(moment * 341873128712L + entity.getId());
        // Stretched or squashed a moment; now and then gone a moment altogether.
        float wide = 1, tall = 1, white = 0;
        if (random.nextFloat() < glitch * 0.3F) {
            wide = 0.7F + random.nextFloat() * 0.8F;
            tall = 0.8F + random.nextFloat() * 0.4F;
        }
        if (random.nextFloat() < glitch * 0.08F) {
            alpha *= 0.25F;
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
        if (random.nextFloat() < glitch * 0.25F) {
            // Slipped up or down a few pixels.
            pose.translate(0, (random.nextInt(7) - 3) * px, 0);
        }
        if (lean != 0) {
            // Leaning into a run, reeling: turned about his feet.
            pose.mulPose(Axis.ZP.rotation(row == 1 ? lean : row == 2 ? -lean : lean * 0.4F));
        }
        Matrix4f m = pose.last().pose();
        // Torn through, a band of rows or two: his battle drawing there instead (drawn after his sprite: see below).
        int[][] tears = new int[random.nextFloat() < glitch * 0.5F ? random.nextFloat() < glitch * 0.4F ? 2 : 1 : 0][];
        for (int i = 0; i < tears.length; i++) {
            int from = random.nextInt(BANDS - 6);
            tears[i] = new int[]{from, from + 1 + random.nextInt(6)};
        }
        // His columns slid up or down; a block or two of him from elsewhere in his sheet (another way, another step):
        // columns from, to, rows from, to; then from how many columns aside, how many rows up or down, its row, its frame.
        int[] slid = new int[COLUMNS];
        for (int c = 0; c < COLUMNS; c++) {
            slid[c] = random.nextFloat() < glitch * 0.3F ? random.nextInt(9) - 4 : 0;
        }
        int[][] blocks = new int[random.nextFloat() < glitch * 0.8F ? 1 + random.nextInt(3) : 0][];
        for (int i = 0; i < blocks.length; i++) {
            int c = random.nextInt(COLUMNS), band = random.nextInt(BANDS);
            blocks[i] = new int[]{c, c + random.nextInt(3), band, band + 2 + random.nextInt(8), random.nextInt(5) - 2, random.nextInt(13) - 6,
                    random.nextInt(4), random.nextInt(3)};
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(SHEET));
        float cell = 2 * half / COLUMNS, cellU = 1 / 3F / COLUMNS, bandV = 1 / 4F / BANDS;
        for (int band = 0; band < BANDS; band++) {
            boolean missing = random.nextFloat() < glitch * 0.12F;
            int bandRow = random.nextFloat() < glitch * 0.4F ? random.nextInt(4) : row;
            int bandFrame = random.nextFloat() < glitch * 0.35F ? random.nextInt(3) : frame;
            float shift = random.nextFloat() < glitch * 0.85F ? (random.nextInt(17) - 8) * px : 0;
            if (random.nextFloat() < glitch * 0.1F) {
                shift += (random.nextBoolean() ? 1 : -1) * (10 + random.nextInt(10)) * px;
            }
            boolean mirrored = random.nextFloat() < glitch * 0.15F;
            int from = random.nextFloat() < glitch * 0.2F ? band + random.nextInt(11) - 5 : band;
            float[] tint = random.nextFloat() < glitch * 0.35F ? TINTS[random.nextInt(TINTS.length)] : null;
            if (missing || torn(tears, band)) {
                continue;
            }
            float top = height * (1 - band / (float) BANDS), bottom = height * (1 - (band + 1) / (float) BANDS);
            int colour = tint == null ? colour(r, g, b, alpha) : colour(r * tint[0], g * tint[1], b * tint[2], alpha);
            for (int c = 0; c < COLUMNS; c++) {
                int column = mirrored ? COLUMNS - 1 - c : c, sourceBand = from + slid[c], sourceRow = bandRow, sourceFrame = bandFrame;
                for (int[] block : blocks) {
                    if (c >= block[0] && c <= block[1] && band >= block[2] && band <= block[3]) {
                        column = c + block[4];
                        sourceBand = band + block[5];
                        sourceRow = block[6];
                        sourceFrame = block[7];
                    }
                }
                float u0 = sourceFrame / 3F + Mth.clamp(column, 0, COLUMNS - 1) * cellU, u1 = u0 + cellU;
                float v0 = sourceRow / 4F + Mth.clamp(sourceBand, 0, BANDS - 1) * bandV;
                float x0 = -half + c * cell + shift;
                quad(out, pose, m, x0, top, x0 + cell, bottom, mirrored ? u1 : u0, v0, mirrored ? u0 : u1, v0 + bandV, colour, overlay);
            }
        }
        for (int i = random.nextFloat() < glitch * 0.7F ? 1 + random.nextInt(2) : 0; i > 0; i--) {
            // A ghost of him aside, another way or step of him, pink or cyan.
            int ghostRow = random.nextBoolean() ? row : random.nextInt(4), ghostFrame = random.nextInt(3);
            float dx = (random.nextBoolean() ? 1 : -1) * (2 + random.nextInt(7)) * px, dy = (random.nextInt(5) - 2) * px;
            float[] tint = TINTS[random.nextInt(2)];
            quad(out, pose, m, -half + dx, height + dy, half + dx, dy, ghostFrame / 3F, ghostRow / 4F, (ghostFrame + 1) / 3F, (ghostRow + 1) / 4F,
                    colour(tint[0], tint[1], tint[2], alpha * (0.25F + random.nextFloat() * 0.25F)), overlay);
        }
        if (random.nextFloat() < 0.4F + glitch * 0.5F) {
            // His colours split: a red and a cyan of him, aside.
            float split = (1 + random.nextInt(4)) * px;
            float v0 = row * FRAME / (4F * FRAME), v1 = (row + 1) * FRAME / (4F * FRAME), u0 = frame / 3F, u1 = (frame + 1) / 3F;
            quad(out, pose, m, -half - split, height, half - split, 0, u0, v0, u1, v1, colour(1, 0.2F, 0.3F, alpha * 0.4F), overlay);
            quad(out, pose, m, -half + split, height, half + split, 0, u0, v0, u1, v1, colour(0.2F, 0.9F, 1, alpha * 0.4F), overlay);
        }
        if (tears.length > 0) {
            // Torn through: his battle drawing (mostly glitched) in those bands, as wide as it is drawn. (After all of his
            // sprite's: another texture's buffer ends that one, which is not drawn into after this.)
            VertexConsumer battle = buffers.getBuffer(RenderType.entityTranslucent(BATTLE));
            for (int[] tear : tears) {
                int battleRow = random.nextFloat() < 0.7F ? 2 : random.nextInt(2), battleFrame = random.nextInt(4);
                float width = height * BATTLE_W / BATTLE_H * wide, shift = (random.nextInt(13) - 6) * px;
                float v0 = (battleRow + tear[0] / (float) BANDS) / 3F, v1 = (battleRow + (tear[1] + 1) / (float) BANDS) / 3F;
                float top = height * (1 - tear[0] / (float) BANDS), bottom = height * (1 - (tear[1] + 1) / (float) BANDS);
                quad(battle, pose, m, -width / 2 + shift, top, width / 2 + shift, bottom, battleFrame / 4F, v0, (battleFrame + 1) / 4F, v1,
                        colour(r, g, b, alpha * 0.95F), overlay);
            }
        }
        int noise = (int) (glitch * 7) + random.nextInt(4);
        if (noise > 0 || white > 0) {
            VertexConsumer marks = buffers.getBuffer(RenderType.entityTranslucent(MARKS));
            for (int i = 0; i < noise; i++) {
                // Blocks of noise over him (and about him).
                float w = (1 + random.nextInt(7)) * px, h = (1 + random.nextInt(3)) * px;
                float x = -half * 1.25F + random.nextFloat() * (half * 2.5F - w), y = random.nextFloat() * Math.max(0, height - h);
                float[] c = NOISE[random.nextInt(NOISE.length)];
                quad(marks, pose, m, x, y + h, x + w, y, 0.01F, WHITE_U0, 0.01F, WHITE_U1, 0.99F, colour(c[0], c[1], c[2], alpha * 0.9F), overlay);
            }
            if (white > 0) {
                // Going: white over him, as a picture going off.
                quad(marks, pose, m, -half * 0.8F, height, half * 0.8F, 0, 0.02F, WHITE_U0, 0.01F, WHITE_U1, 0.99F, colour(1, 1, 1, white), overlay);
            }
        }
        pose.popPose();
    }

    private static boolean torn(int[][] tears, int band) {
        for (int[] tear : tears) {
            if (band >= tear[0] && band <= tear[1]) {
                return true;
            }
        }
        return false;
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
        ground(out, last, m, sx * half, y, sz * half, WHITE_U0, 0, colour, overlay);
        ground(out, last, m, sx * half + wx * length, y, sz * half + wz * length, WHITE_U0, 1, colour, overlay);
        ground(out, last, m, -sx * half + wx * length, y, -sz * half + wz * length, WHITE_U1, 1, colour, overlay);
        ground(out, last, m, -sx * half, y, -sz * half, WHITE_U1, 0, colour, overlay);
    }

    static int colour(float r, float g, float b, float a) {
        return (int) (Mth.clamp(a, 0, 1) * 255) << 24 | (int) (Mth.clamp(r, 0, 1) * 255) << 16 | (int) (Mth.clamp(g, 0, 1) * 255) << 8
                | (int) (Mth.clamp(b, 0, 1) * 255);
    }

    /** A quad standing up (x across, y up), its drawing's left on the camera's left. */
    static void quad(VertexConsumer out, PoseStack pose, Matrix4f m, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1,
                     int colour, int overlay) {
        quad(out, pose, m, x0, y0, x1, y1, 0, u0, v0, u1, v1, colour, overlay);
    }

    /** One {@code z} nearer the camera (over what is drawn there). */
    static void quad(VertexConsumer out, PoseStack pose, Matrix4f m, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1,
                     float v1, int colour, int overlay) {
        vertex(out, pose.last(), m, x0, y0, z, u0, v0, colour, overlay);
        vertex(out, pose.last(), m, x0, y1, z, u0, v1, colour, overlay);
        vertex(out, pose.last(), m, x1, y1, z, u1, v1, colour, overlay);
        vertex(out, pose.last(), m, x1, y0, z, u1, v0, colour, overlay);
    }

    static void ground(VertexConsumer out, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float u, float v, int colour, int overlay) {
        vertex(out, last, m, x, y, z, u, v, colour, overlay);
    }

    /** Lit as drawn (the Vast Forest's flat drawings: full light, facing up). */
    static void vertex(VertexConsumer out, PoseStack.Pose last, Matrix4f m, float x, float y, float z, float u, float v, int colour, int overlay) {
        out.addVertex(m, x, y, z).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }
}
