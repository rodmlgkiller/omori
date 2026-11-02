package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.OverheadTextPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * A line over an entity (message/OverheadText), such as "OMORI did not succumb.": typed out one letter a frame (OMORI's
 * speed) in OMORI's font, white outlined in black, with OMORI's letter sound every second letter from where the entity
 * is (not for its own player: its message box types the same line), over its name tag and heart bar; held a while,
 * then faded.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OverheadLines {

    /** Its size (a name tag's is 0.025) and how long it stays once typed, then fades. */
    private static final float SCALE = 0.022F;
    private static final long HOLD_MILLIS = 3000, FADE_MILLIS = 500;

    private static final class Line {
        final Component text;
        /** Its letters as shown (not the § codes in it: colours, scrambled letters). */
        final int letters;
        final long shownAt;
        int sounded;

        Line(Component text, long shownAt) {
            this.text = text;
            this.shownAt = shownAt;
            int[] letters = {0};
            text.getVisualOrderText().accept((index, style, codePoint) -> ++letters[0] > 0);
            this.letters = letters[0];
        }
    }

    private static final Map<Integer, Line> LINES = new HashMap<>();

    static {
        OverheadTextPayload.clientHandler = payload -> {
            LINES.put(payload.entityId(), new Line(OmoriMenuScreen.text(Component.translatable(payload.key())), Util.getMillis()));
            SuccumbBlink.start(payload.entityId(), payload.blinkTicks());
        };
    }

    private OverheadLines() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    /** For tests: the letters of the line over {@code entityId} typed so far (-1: none). */
    public static int typed(int entityId) {
        Line line = LINES.get(entityId);
        return line == null ? -1 : Math.min(typed(line), line.letters);
    }

    /** For tests: the line over {@code entityId} (null: none). */
    @javax.annotation.Nullable
    public static Component lineForTests(int entityId) {
        Line line = LINES.get(entityId);
        return line == null ? null : line.text;
    }

    private static int typed(Line line) {
        return (int) ((Util.getMillis() - line.shownAt) * 60 / 1000);
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Line line = LINES.get(entity.getId());
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (line == null || me == null) {
            return;
        }
        int length = line.letters;
        int typed = Math.min(typed(line), length);
        long typedAt = line.shownAt + length * 1000L / 60;
        float alpha = 1 - Mth.clamp((Util.getMillis() - typedAt - HOLD_MILLIS) / (float) FADE_MILLIS, 0, 1);
        if (alpha <= 0) {
            LINES.remove(entity.getId());
            return;
        }
        if (entity != me && typed / OmoriMessageBox.LETTERS_PER_SOUND > line.sounded / OmoriMessageBox.LETTERS_PER_SOUND) {
            float pitch = 1 + (entity.getRandom().nextFloat() * 2 - 1) * 0.1F;
            mc.level.playLocalSound(entity.getX(), entity.getEyeY(), entity.getZ(), ModSounds.MESSAGE_TEXT.value(), SoundSource.PLAYERS,
                    0.5F, pitch, false);
        }
        line.sounded = Math.max(line.sounded, typed);
        if (entity == me && CameraFix.firstPerson()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, EntityOverlays.overlaysTop(entity, me, event.getPartialTick()), 0);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(SCALE, -SCALE, SCALE);
        Font font = mc.font;
        FormattedCharSequence all = line.text.getVisualOrderText();
        // Placed as the whole line will be (it doesn't move while it is typed).
        float x = -font.width(all) / 2F;
        FormattedCharSequence shown = sink -> {
            int[] left = {typed};
            return all.accept((index, style, codePoint) -> left[0]-- > 0 && sink.accept(index, style, codePoint));
        };
        int a = Math.max(5, Math.round(alpha * 255));
        // Its bottom at the top of what is under it.
        font.drawInBatch8xOutline(shown, x, -font.lineHeight, a << 24 | 0xFFFFFF, a << 24, pose.last().pose(), event.getMultiBufferSource(),
                LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        LINES.clear();
    }
}
