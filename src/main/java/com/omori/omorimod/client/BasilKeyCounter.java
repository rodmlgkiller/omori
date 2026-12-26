package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.Stranger;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The count of KEYS floating in the middle of BASIL's house once STRANGER has gone (the user, 2026-12-26): a KEY and
 * "3/12", the right KEYS of WELCOME TO BLACK SPACE found so far, bobbing and turned to whoever looks. Each OMORI sees its
 * own.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BasilKeyCounter {

    /** How high over STRANGER's feet it floats (blocks), how far up and down, and the size of one of its pixels. */
    private static final double HIGH = 2, BOB = 0.1;
    private static final float PIXEL = 0.028F;
    /** It comes out over this long (ms). */
    private static final long POP_MS = 600;
    /** The KEY drawn: W, the word's first. */
    private static final char LETTER = 'W';

    private static long shownSince = -1;
    /** Kept back while STRANGER's scene plays, until it comes out. */
    private static boolean held;

    private BasilKeyCounter() {
    }

    static void hold() {
        held = true;
        shownSince = -1;
    }

    static void reveal() {
        held = false;
        shownSince = Freeze.now();
    }

    static void release() {
        held = false;
    }

    /** Where it floats. */
    static Vec3 place() {
        return StrangerClient.feet().add(0, HIGH, 0);
    }

    private static boolean shown() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !held && (shownSince >= 0 || StrangerClient.stateForTests() > Stranger.UNMET)
                && JuiceUtil.isOmori(player) && Headspace.isIn(player.level())
                && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == Stranger.MAP;
    }

    private static String count() {
        long all = Hangman.correctLetters();
        LocalPlayer player = Minecraft.getInstance().player;
        return (player == null ? 0 : all - Hangman.correctLeft(Hangman.get(player))) + "/" + all;
    }

    /** For tests: what it says, or null (not shown). */
    public static String shownForTests() {
        return shown() ? count() : null;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        // (After the house, whose rooms are block entities.)
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || !shown()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition(), at = place();
        if (at.distanceToSqr(camera) > 32 * 32) {
            return;
        }
        long now = Freeze.now();
        float pop = shownSince < 0 ? 1 : Mth.clamp((now - shownSince) / (float) POP_MS, 0, 1);
        // (Out past its size and back.)
        float p = pop - 1, scale = 1 + 2.7F * p * p * p + 1.7F * p * p;
        if (scale <= 0.001F) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y + BOB * Math.sin(now / 520.0), at.z - camera.z);
        pose.mulPose(event.getCamera().rotation());
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(3 * Mth.sin(now / 830F)));
        pose.scale(PIXEL * scale, -PIXEL * scale, PIXEL * scale);
        Font font = mc.font;
        Component text = Component.literal(count()).withStyle(style -> style.withFont(OmoriFont.MENU_ID));
        int size = 32, gap = 4;
        float textScale = 2.2F, textWidth = font.width(text) * textScale, left = -(size + gap + textWidth) / 2;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int[] uv = KeySprites.mapFrame(LETTER, KeySprites.steppingFrame(now));
        VertexConsumer quad = buffers.getBuffer(RenderType.text(KeySprites.MAP));
        Matrix4f m = pose.last().pose();
        float u0 = uv[0] / (float) KeySprites.MAP_W, v0 = uv[1] / (float) KeySprites.MAP_H;
        float u1 = u0 + KeySprites.SIZE / (float) KeySprites.MAP_W, v1 = v0 + KeySprites.SIZE / (float) KeySprites.MAP_H;
        float top = -size / 2F, bottom = size / 2F;
        quad.addVertex(m, left, top, 0).setColor(-1).setUv(u0, v0).setLight(LightTexture.FULL_BRIGHT);
        quad.addVertex(m, left, bottom, 0).setColor(-1).setUv(u0, v1).setLight(LightTexture.FULL_BRIGHT);
        quad.addVertex(m, left + size, bottom, 0).setColor(-1).setUv(u1, v1).setLight(LightTexture.FULL_BRIGHT);
        quad.addVertex(m, left + size, top, 0).setColor(-1).setUv(u1, v0).setLight(LightTexture.FULL_BRIGHT);
        pose.pushPose();
        pose.translate(left + size + gap, -font.lineHeight * textScale / 2, 0);
        pose.scale(textScale, textScale, 1);
        font.drawInBatch8xOutline(text.getVisualOrderText(), 0, 0, 0xFFFFFFFF, 0xFF000000, pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        pose.popPose();
        pose.popPose();
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        shownSince = -1;
        held = false;
    }
}
