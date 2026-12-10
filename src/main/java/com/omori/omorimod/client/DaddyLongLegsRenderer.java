package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.DaddyLongLegsEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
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

/**
 * DADDY LONGLEGS at the playground (headspace/DaddyLongLegsEntity): OMORI's $DW_NPC_18, facing whoever looks (turned to the
 * camera as OMORI's pictures are), a little glitched (a shake, his colours apart, a slice slid aside, gone a moment);
 * glitching away and into being as "Mari?" is deleted (client/glitch/MariDeletion, backwards as he comes); away, only the
 * countdown till he is back where he stood, glitching.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class DaddyLongLegsRenderer extends EntityRenderer<DaddyLongLegsEntity> {

    static final ResourceLocation DADDY = OmoriSprites.rl("textures/headspace/daddy_longlegs.png");
    /** His sheet: 3 x 4 frames of 64 x 96 (rows: facing down, left, right, up); OMORI's pixels, 16 a block. */
    static final int SHEET_W = 192, SHEET_H = 384, FRAME_W = 64, FRAME_H = 96, STANDING = 1;
    static final float PIXEL = 1 / 16F, HIGH = FRAME_H * PIXEL;
    /** The "quicker" sign (two plain arrows, tools/DaddyFast), its size; TV GIRL's pink, a countdown she sped up shown in it. */
    static final ResourceLocation FAST = OmoriSprites.rl("textures/headspace/daddy_fast.png");
    static final int FAST_W = 11, FAST_H = 9, FAST_PINK = 0xFFFF6EC7;

    public DaddyLongLegsRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.DADDY_LONG_LEGS.get(), DaddyLongLegsRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(DaddyLongLegsEntity entity) {
        return DADDY;
    }

    private static float h(int a, int b) {
        int x = a * 0x9E3779B1 ^ b * 0x85EBCA77;
        x ^= x >>> 15;
        x *= 0x2C1B3C6D;
        x ^= x >>> 12;
        x *= 0x297A2D39;
        x ^= x >>> 15;
        return (x >>> 8) / (float) (1 << 24);
    }

    @Override
    public void render(DaddyLongLegsEntity daddy, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        long now = daddy.level().getGameTime();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = daddy.getPosition(partialTick);
        float turn = (float) Math.atan2(camera.x - at.x, camera.z - at.z);
        DaddyLongLegsEntity.Doing doing = daddy.doing(now);
        switch (doing) {
            case NOT_YET -> {
            }
            case AWAY -> {
                // (Down in the DEEP WELL he only comes to say his word: no countdown left behind there.)
                if (!daddy.visiting()) {
                    countdown(daddy, now, partialTick, pose, buffers);
                }
            }
            case LEAVING, COMING, RETURNING -> {
                float t = daddy.glitching(now, partialTick);
                // (Coming, the same backwards: put together out of the glitch.)
                float shown = doing == DaddyLongLegsEntity.Doing.LEAVING ? t : 1 - t;
                if (shown < 0.995F) {
                    com.omori.omorimod.client.glitch.MariDeletion.render(daddy.getId(), shown, turn, HIGH, DADDY, SHEET_W, DaddyLongLegsRenderer::drawn,
                            pose, buffers, LightTexture.FULL_BRIGHT);
                }
                if (doing == DaddyLongLegsEntity.Doing.LEAVING && t > 0.85F && !daddy.visiting()) {
                    countdown(daddy, now, partialTick, pose, buffers);
                }
            }
            case THERE -> standing(daddy.getId(), now, partialTick, turn, 0, pose, buffers);
        }
    }

    /** Him in his drawing ({@code row}: 0 facing on, 3 his back), from his feet up, turned as the pose is. */
    private static void drawn(PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer out, int light, int overlay) {
        pose.scale(PIXEL, PIXEL, PIXEL);
        CutOutSprites.draw(out, pose, DADDY, SHEET_W, SHEET_H, STANDING * FRAME_W, 0, FRAME_W, FRAME_H, 2, 0xFFFFFFFF);
    }

    /**
     * Standing there (facing on, or his back: {@code row}), a little glitched: a shake now and then, his colours apart, a
     * slice of him slid aside, gone a moment.
     */
    static void standing(int seed, long now, float partialTick, float turn, int row, PoseStack pose, MultiBufferSource buffers) {
        int tick = (int) now, moment = (int) now / 2;
        if (h(moment * 31 + seed, 504) < 0.015F) {
            return;
        }
        int u = STANDING * FRAME_W, v = row * FRAME_H;
        pose.pushPose();
        if (h(tick + seed, 501) < 0.12F) {
            pose.translate((h(tick, 506) - 0.5F) * 2 * PIXEL, 0, (h(tick, 507) - 0.5F) * 2 * PIXEL);
        }
        pose.mulPose(Axis.YP.rotation(turn));
        pose.scale(PIXEL, PIXEL, PIXEL);
        RenderType solid = RenderType.entityCutoutNoCull(DADDY);
        if (h(moment + seed, 503) < 0.05F) {
            int cut = new int[]{40, 52, 64}[(int) (h(moment, 508) * 3) % 3];
            float shift = (h(moment, 509) < 0.5F ? -1 : 1) * (3 + 4 * h(moment, 510));
            CutOutSprites.draw(buffers.getBuffer(solid), pose, DADDY, SHEET_W, SHEET_H, u, v + cut, FRAME_W, FRAME_H - cut, 2, 0xFFFFFFFF);
            pose.pushPose();
            pose.translate(shift, FRAME_H - cut, 0);
            CutOutSprites.draw(buffers.getBuffer(solid), pose, DADDY, SHEET_W, SHEET_H, u, v, FRAME_W, cut, 2, 0xFFFFFFFF);
            pose.popPose();
        } else {
            CutOutSprites.draw(buffers.getBuffer(solid), pose, DADDY, SHEET_W, SHEET_H, u, v, FRAME_W, FRAME_H, 2, 0xFFFFFFFF);
        }
        if (h(moment + seed, 502) < 0.12F) {
            RenderType see = RenderType.entityTranslucent(DADDY);
            for (int pass = 0; pass < 2; pass++) {
                pose.pushPose();
                pose.translate(pass == 0 ? 1.5F : -1.5F, 0, -0.5F);
                CutOutSprites.draw(buffers.getBuffer(see), pose, DADDY, SHEET_W, SHEET_H, u, v, FRAME_W, FRAME_H, 0.5F,
                        pass == 0 ? 0x80FF2B4E : 0x802BF6FF);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    /** What a figure of his countdown glitches into, now and then. */
    private static final String GLITCHED = "#$%&@?/\\|<>*+=~";

    /** The countdown as it shows at that moment of the world's time: its figures, one or another glitched now and then. */
    static String glitched(String time, int moment) {
        StringBuilder shown = new StringBuilder();
        for (int i = 0; i < time.length(); i++) {
            char c = time.charAt(i);
            // (One of them, whichever: by how many there are. There are fifteen, picked as if sixteen once: the game went
            // down the first time the sixteenth came up, a few seconds into any countdown.)
            shown.append(c != ':' && h(moment * 13 + i, 520) < 0.08F
                    ? GLITCHED.charAt(Math.min(GLITCHED.length() - 1, (int) (h(moment + i, 521) * GLITCHED.length()))) : c);
        }
        return shown.toString();
    }

    /** For tests: the countdown's figures at every moment of that many, none of them failing (how many glitched ones came up). */
    public static int glitchedForTests(int moments) {
        int glitched = 0;
        for (int moment = 0; moment < moments; moment++) {
            String shown = glitched("12:34:56", moment);
            for (int i = 0; i < shown.length(); i++) {
                glitched += GLITCHED.indexOf(shown.charAt(i)) >= 0 ? 1 : 0;
            }
        }
        return glitched;
    }

    /**
     * Where he stood, while he is away: how long till he is back (hours, minutes, seconds), glitching. For one he is
     * quicker for (DaddyLongLegsEntity.fast): in TV GIRL's pink, the "quicker" sign beside it.
     */
    private void countdown(DaddyLongLegsEntity daddy, long now, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        long left = Math.max(0, daddy.back() - now);
        long seconds = (left + 19) / 20;
        String time = String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
        int moment = (int) (now / 3);
        String shown = glitched(time, moment);
        Font font = Minecraft.getInstance().font;
        net.minecraft.network.chat.Component text = OmoriMenuScreen.text(net.minecraft.network.chat.Component.literal(shown));
        boolean fast = daddy.fast();
        int wide = font.width(text), main = fast ? FAST_PINK : 0xFFFFFFFF;
        float x = -(wide + (fast ? 3 + FAST_W : 0)) / 2F;
        pose.pushPose();
        pose.translate((h(moment, 522) - 0.5F) * 0.04, HIGH * 0.45 + Mth.sin((now + partialTick) / 30F) * 0.05, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(0.06F, -0.06F, 0.06F);
        org.joml.Matrix4f m = pose.last().pose();
        // Its colours apart now and then, red one way and cyan the other.
        if (h(moment, 523) < 0.3F) {
            font.drawInBatch(text, x - 1, 0, 0xFFFF2B4E, false, m, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            font.drawInBatch(text, x + 1, 0, 0xFF2BF6FF, false, m, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
        pose.translate(0, 0, -0.01F);
        font.drawInBatch(text, x, 0, main, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0x80000000, LightTexture.FULL_BRIGHT);
        if (fast) {
            // (Its dark ground on under its sign too: the sign on it as its figures are, not out over whatever is behind.)
            org.joml.Matrix4f under = pose.last().pose();
            com.mojang.blaze3d.vertex.VertexConsumer ground = buffers.getBuffer(RenderType.textBackground());
            float g0 = x + wide + 1, g1 = x + wide + 3 + FAST_W + 2;
            ground.addVertex(under, g0, 9, 0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            ground.addVertex(under, g1, 9, 0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            ground.addVertex(under, g1, -1, 0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            ground.addVertex(under, g0, -1, 0.01F).setColor(0x80000000).setLight(LightTexture.FULL_BRIGHT);
            // (Its pink over its dark ground, not under it, where the ground, drawn last of all, dims it: the ground drawn
            // now, then its figures once more, a hair nearer (towards the eye is up this way), as its sign is.)
            if (buffers instanceof MultiBufferSource.BufferSource all) {
                all.endBatch();
            }
            pose.translate(0, 0, 0.04F);
            org.joml.Matrix4f at = pose.last().pose();
            font.drawInBatch(text, x, 0, main, false, at, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            com.mojang.blaze3d.vertex.VertexConsumer out = buffers.getBuffer(RenderType.text(FAST));
            float x0 = x + wide + 3, y0 = -1, x1 = x0 + FAST_W, y1 = y0 + FAST_H;
            out.addVertex(at, x0, y0, 0).setColor(main).setUv(0, 0).setLight(LightTexture.FULL_BRIGHT);
            out.addVertex(at, x0, y1, 0).setColor(main).setUv(0, 1).setLight(LightTexture.FULL_BRIGHT);
            out.addVertex(at, x1, y1, 0).setColor(main).setUv(1, 1).setLight(LightTexture.FULL_BRIGHT);
            out.addVertex(at, x1, y0, 0).setColor(main).setUv(1, 0).setLight(LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRender(DaddyLongLegsEntity daddy, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return true;
    }
}
