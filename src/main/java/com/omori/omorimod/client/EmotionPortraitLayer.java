package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Bottom-left OMORI battle portrait for players with the omori class: emotion background, animated face,
 * portrait frame, emotion label and the heart / juice bars. Everything is drawn in sprite pixels and scaled so one sprite pixel is a whole
 * number of screen pixels (see {@link OmoriClientConfig#PORTRAIT_PIXEL_SCALE}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EmotionPortraitLayer {

    static final ResourceLocation LAYER_ID = OmoriSprites.rl("emotion_portrait");

    // combat.png: the party portrait frame. Its portrait window is transparent.
    private static final int FRAME_U = 22, FRAME_V = 753, FRAME_W = 114, FRAME_H = 164;
    /** Transparent window of the frame where background and face go, relative to the frame. */
    private static final int WINDOW_X = 8, WINDOW_Y = 27, WINDOW_W = 98, WINDOW_H = 90;
    /** Black box at the top of the frame where the emotion name goes. */
    private static final int LABEL_BOX_X = 10, LABEL_BOX_Y = 4, LABEL_BOX_W = 94, LABEL_BOX_H = 19;
    /** The frame already has the heart / juice slots; these are their top-left corners. */
    private static final int SLOT_X = 27, HEART_SLOT_Y = 126, JUICE_SLOT_Y = 145;

    // emotions.png (679x450): 100x100 backgrounds in a grid, plus the emotion names on black.
    private static final ResourceLocation EMOTIONS = OmoriSprites.rl("textures/emotions.png");
    private static final int EMOTIONS_W = 679, EMOTIONS_H = 450;
    private static final int[] BG_COLUMN_U = {19, 122, 225, 328, 431};
    private static final int[] BG_ROW_V = {93, 217, 341};
    /** Where the 98x90 window starts inside a 100x100 background (centered). */
    private static final int BG_INSET_U = 1, BG_INSET_V = 5;

    // omori.png (966x619): 106x106 faces, 3 animation frames per emotion, 3 emotions per row.
    private static final ResourceLocation FACES = OmoriSprites.rl("textures/omori.png");
    private static final int FACES_W = 966, FACES_H = 619;
    private static final int[] FACE_COLUMN_U = {1, 108, 215, 323, 430, 537, 645, 752, 859};
    private static final int FACE_ROW_V0 = 14, FACE_ROW_STRIDE = 121;
    /** Where the 98x90 window starts inside a 106x106 face (keeps the hair, crops the neck). */
    private static final int FACE_INSET_U = 4, FACE_INSET_V = 4;
    private static final int FACE_FRAMES = 3;
    private static final long FACE_FRAME_MS = 200;
    private static final Face HURT_FACE = new Face(1, 0);

    /** OMORI's "did not succumb" and TOAST faces and their backgrounds (from OmoriSource, see tools/DefeatAssets.java). */
    private static final ResourceLocation EXTRA_FACES = OmoriSprites.rl("textures/battle/omori_extra_faces.png");
    private static final ResourceLocation EXTRA_BACKS = OmoriSprites.rl("textures/battle/faceset_extra.png");
    /** SUNNY's AFRAID and STRESSED OUT (tools/LastStandArt.java), STRANGER's last stand's. */
    private static final ResourceLocation SUNNY_FACES = OmoriSprites.rl("textures/battle/sunny_faces.png");
    /**
     * OMORI's own AFRAID: a face the game has and never shows (the user, 2026-12-30: "omori si tiene una cara de afraid"),
     * row 7 of its battle faces (tools/LastStandArt.java). That stand's, and its portrait's whenever it is AFRAID (the
     * OMORI of the mod cannot be, EmotionUtil.canFeel: that stand is where it is seen).
     */
    private static final ResourceLocation OMORI_AFRAID = OmoriSprites.rl("textures/battle/omori_afraid.png");
    /** For tests: the face drawn last (as {@code extra} of {@link #draw}). */
    private static int drawnExtra = -1;
    /** The PLOT ARMOR badge's gap to the frame. */
    private static final int BADGE_GAP = 2;

    /** Space between the top of the frame and the player's own damage props. */
    private static final int POPUP_GAP = 2;

    /** Gap to the screen edges, in screen pixels. */
    private static final int MARGIN_PX = 4;
    /** The portrait never takes more than this share of the window height. */
    private static final double MAX_HEIGHT_SHARE = 0.45;

    private EmotionPortraitLayer() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        // Below the chat so chat text stays readable over the portrait.
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, EmotionPortraitLayer::render);
    }

    /** For tests: the face it drew last (as {@code extra} of {@link #draw}; -1: its emotion's). */
    public static int drawnExtraForTests() {
        return drawnExtra;
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || !OmoriClientConfig.SHOW_PORTRAIT.get()
                || !OmoriUnmask.looksOmori(player)) {
            return;
        }

        // Being taken back to WHITE SPACE: its TOAST face (UNCONSCIOUS); just saved by its PLOT ARMOR: "did not
        // succumb" (OmoriSource: statusFaceIndex 3, statusBackIndex 11 while $gameTemp._secondChance).
        int extra = DefeatClient.taken() ? 1 : PlotArmorClient.justSaved() ? 0 : -1;
        Emotion emotion = EmotionUtil.get(player);
        boolean hurt = player.hurtTime > 0;
        // STRANGER's last stand: AFRAID, then SUNNY's faces and OMORI's one after another (LastStandClient#face).
        int felled = LastStandClient.face();
        if (felled >= 0) {
            extra = 2 + felled;
            emotion = felled == 2 ? Emotion.STRESSED_OUT : Emotion.AFRAID;
            hurt = false;
        }
        drawnExtra = extra;
        draw(graphics, emotion, hurt, extra, player.getHealth(), player.getMaxHealth(), JuiceUtil.get(player),
                player.getId(), true);
    }

    /**
     * The portrait at the screen's bottom left: {@code emotion}'s, hurt or not, OMORI's {@code extra} face (-1: none; 0
     * "did not succumb", 1 TOAST, 2 its own AFRAID; 3, 4: SUNNY's AFRAID and STRESSED OUT), that
     * HEART and JUICE, the skills of {@code entityId} played over its face. {@code own}: the player's own (its PLOT ARMOR's
     * badge, its damage props too); else someone else's, as TV GIRL's TV shows it (TvStreamScreen).
     */
    static void draw(GuiGraphics graphics, Emotion emotion, boolean hurt, int extra, float heart, float maxHeart, Juice juice, int entityId,
                     boolean own) {
        Minecraft mc = Minecraft.getInstance();
        Sprites sprites = Sprites.of(emotion);
        Face face = hurt ? HURT_FACE : sprites.face();
        int animationFrame = (int) (Util.getMillis() / FACE_FRAME_MS % FACE_FRAMES);

        double guiScale = mc.getWindow().getGuiScale();
        double screenHeight = graphics.guiHeight() * guiScale;
        int pixelScale = OmoriClientConfig.PORTRAIT_PIXEL_SCALE.get();
        while (pixelScale > 1 && FRAME_H * pixelScale > screenHeight * MAX_HEIGHT_SHARE) {
            pixelScale--;
        }

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(MARGIN_PX / guiScale, (screenHeight - MARGIN_PX - FRAME_H * pixelScale) / guiScale, 0);
        pose.scale((float) (pixelScale / guiScale), (float) (pixelScale / guiScale), 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // (STRANGER's last stand: each piece of it thrown about on its own, "se agiten individualmente lo elementos de la gui
        // como [...] la portrait de omori": its ground, its face, its frame, its emotion's name, each of its bars. The
        // player's own only; and still at any other time.)
        float unit = own ? (float) (guiScale / pixelScale) : 0;
        if (extra == 0 || extra == 1) {
            LastStandClient.thrown(pose, 0x90A7, unit);
            graphics.blit(EXTRA_BACKS, WINDOW_X, WINDOW_Y, extra * 100 + BG_INSET_U, BG_INSET_V, WINDOW_W, WINDOW_H, 200, 100);
            LastStandClient.settled(pose);
            LastStandClient.thrown(pose, 0x90A8, unit);
            graphics.blit(EXTRA_FACES, WINDOW_X, WINDOW_Y, animationFrame * 106 + FACE_INSET_U, extra * 106 + FACE_INSET_V,
                    WINDOW_W, WINDOW_H, 318, 212);
        } else {
            LastStandClient.thrown(pose, 0x90A7, unit);
            graphics.blit(EMOTIONS, WINDOW_X, WINDOW_Y,
                    BG_COLUMN_U[sprites.bgColumn()] + BG_INSET_U, BG_ROW_V[sprites.bgRow()] + BG_INSET_V,
                    WINDOW_W, WINDOW_H, EMOTIONS_W, EMOTIONS_H);
            LastStandClient.settled(pose);
            LastStandClient.thrown(pose, 0x90A8, unit);
            if (extra == 2 || extra < 0 && !hurt && emotion == Emotion.AFRAID) {
                // (Its own AFRAID face: STRANGER's last stand's, and whenever it is AFRAID.)
                graphics.blit(OMORI_AFRAID, WINDOW_X, WINDOW_Y, animationFrame * 106 + FACE_INSET_U, FACE_INSET_V, WINDOW_W, WINDOW_H, 318, 106);
            } else if (extra >= 3) {
                graphics.blit(SUNNY_FACES, WINDOW_X, WINDOW_Y, animationFrame * 106 + FACE_INSET_U, (extra - 3) * 106 + FACE_INSET_V,
                        WINDOW_W, WINDOW_H, 318, 212);
            } else {
                graphics.blit(FACES, WINDOW_X, WINDOW_Y,
                        FACE_COLUMN_U[face.group() * FACE_FRAMES + animationFrame] + FACE_INSET_U,
                        FACE_ROW_V0 + FACE_ROW_STRIDE * face.row() + FACE_INSET_V,
                        WINDOW_W, WINDOW_H, FACES_W, FACES_H);
            }
        }
        // A skill being cast (SAD POEM's book...) plays over the face.
        SkillAnimations.drawOnPortrait(graphics, entityId, WINDOW_X, WINDOW_Y, WINDOW_W, WINDOW_H);
        LastStandClient.settled(pose);
        LastStandClient.thrown(pose, 0x90A9, unit);
        graphics.blit(OmoriSprites.COMBAT, 0, 0, FRAME_U, FRAME_V, FRAME_W, FRAME_H, OmoriSprites.COMBAT_W, OmoriSprites.COMBAT_H);
        LastStandClient.settled(pose);
        LastStandClient.thrown(pose, 0x90AA, unit);
        graphics.blit(EMOTIONS,
                LABEL_BOX_X + (LABEL_BOX_W - sprites.labelW()) / 2, LABEL_BOX_Y + (LABEL_BOX_H - sprites.labelH()) / 2,
                sprites.labelU(), sprites.labelV(), sprites.labelW(), sprites.labelH(), EMOTIONS_W, EMOTIONS_H);
        LastStandClient.settled(pose);

        SpriteSink sink = SpriteSink.gui(graphics);
        LastStandClient.thrown(pose, 0x90AB, unit);
        OmoriSprites.drawBar(sink, OmoriSprites.Bar.HEART, SLOT_X, HEART_SLOT_Y,
                maxHeart > 0 ? heart / maxHeart : 0, Mth.ceil(heart), Mth.ceil(maxHeart), false);
        LastStandClient.settled(pose);
        LastStandClient.thrown(pose, 0x90AC, unit);
        OmoriSprites.drawBar(sink, OmoriSprites.Bar.JUICE, SLOT_X, JUICE_SLOT_Y,
                juice.ratio(), juice.current(), juice.max(), false);
        LastStandClient.settled(pose);

        if (own) {
            // Its PLOT ARMOR, beside the frame's top right.
            PlotArmorClient.drawBadge(graphics, FRAME_W + BADGE_GAP, WINDOW_Y);

            // Damage / heal / juice props on the player itself pop up above the frame.
            DamagePopups.drawOwn(sink, FRAME_W / 2, -POPUP_GAP);
        }

        RenderSystem.disableBlend();
        pose.popPose();
    }

    /** A face in omori.png: group = which of the 3 column groups, row = which of the 5 rows. */
    private record Face(int group, int row) {
    }

    /** Top-left corner (u, v) in emotions.png of the emotion's 100x100 background. */
    static int[] backgroundUV(Emotion emotion) {
        Sprites sprites = Sprites.of(emotion);
        return new int[]{BG_COLUMN_U[sprites.bgColumn()], BG_ROW_V[sprites.bgRow()]};
    }

    /** Face, background cell (emotions.png grid) and name label rectangle (emotions.png) of one emotion. */
    private record Sprites(Face face, int bgColumn, int bgRow, int labelU, int labelV, int labelW, int labelH) {

        static Sprites of(Emotion emotion) {
            return switch (emotion) {
                case NEUTRAL -> new Sprites(new Face(0, 0), 0, 0, 584, 283, 78, 15);
                case HAPPY -> new Sprites(new Face(2, 2), 1, 0, 495, 376, 47, 15);
                case ECSTATIC -> new Sprites(new Face(2, 3), 1, 1, 482, 400, 75, 16);
                case MANIC -> new Sprites(new Face(2, 4), 1, 2, 491, 424, 59, 17);
                case SAD -> new Sprites(new Face(0, 2), 2, 0, 600, 306, 47, 15);
                case DEPRESSED -> new Sprites(new Face(0, 3), 2, 1, 578, 331, 89, 14);
                case MISERABLE -> new Sprites(new Face(0, 4), 2, 2, 578, 354, 91, 15);
                case ANGRY -> new Sprites(new Face(1, 2), 3, 0, 598, 379, 51, 14);
                case ENRAGED -> new Sprites(new Face(1, 3), 3, 1, 588, 403, 73, 14);
                case FURIOUS -> new Sprites(new Face(1, 4), 3, 2, 591, 424, 65, 16);
                // omori.png has no afraid / stressed out faces: AFRAID's is drawn from its own sheet (OMORI_AFRAID,
                // in draw); STRESSED OUT, which OMORI has no face for, keeps the neutral one.
                case AFRAID -> new Sprites(new Face(0, 0), 4, 0, 486, 329, 69, 16);
                case STRESSED_OUT -> new Sprites(new Face(0, 0), 4, 1, 477, 352, 90, 15);
            };
        }
    }
}
