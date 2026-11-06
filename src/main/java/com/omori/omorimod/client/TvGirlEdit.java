package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.recycle.RecycleMachine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TV GIRL typing her REMOTE EXECUTOR into the RECYCLING MACHINE (her monitors' scene: WhiteSpaceSceneScreen): over it,
 * turned to whoever looks, an editor's window on the machine's own class, recycle/RecycleMachine.java, at its requests'
 * last lines (their own line numbers), the code as an editor colours it; its cursor at the end of the last one, two
 * characters rubbed out, then her request typed in key by key (each heard; new lines indented at once, as editors do),
 * the lines she adds marked green, the one she changed blue. What it ends up showing is that class's very lines (tests
 * hold them to it); the machine asks for it once she is done (RecycleMachine.typeIn).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class TvGirlEdit {

    /** Its file, and the line its first line is on there. */
    public static final String FILE = "RecycleMachine.java";
    public static final int FIRST_LINE = 140;
    /** Its lines as they were before her (the last request's), and as she leaves them: RecycleMachine.UP_TO_TV_GIRL's end. */
    public static final List<String> BEFORE = List.of(
            "            // The long ladder's (the LADDER segment), and the KEY E set down.",
            "            new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.LADDER, 143)),",
            "                    () -> new ItemStack(ModItems.KEYS.get('E').get()), 'E'));");
    public static final List<String> AFTER = List.of(
            "            // The long ladder's (the LADDER segment), and the KEY E set down.",
            "            new Request(List.of(Need.of(() -> net.minecraft.world.item.Items.LADDER, 143)),",
            "                    () -> new ItemStack(ModItems.KEYS.get('E').get()), 'E'),",
            "            // TV GIRL's REMOTE EXECUTOR (typed in by her: asked for once she has).",
            "            new Request(List.of(Need.of(ModItems.LOST_DATA, 1),",
            "                    Need.of(() -> net.minecraft.world.item.Items.REDSTONE, 30),",
            "                    Need.of(() -> net.minecraft.world.item.Items.DIAMOND, 5),",
            "                    Need.of(() -> net.minecraft.world.item.Items.GOLD_INGOT, 10),",
            "                    Need.of(() -> net.minecraft.world.item.Items.IRON_INGOT, 30)),",
            "                    () -> new ItemStack(ModItems.TV_GIRLS_REMOTE_EXECUTOR.get())));");
    /** The indent left out of every line shown (theirs all start with it). */
    private static final int INDENT = 8;
    /**
     * How long (ms) before she starts; each character rubbed out; each typed (a new line's indent at once); how wide the
     * window is (blocks), how far over the machine's top its bottom is (its pixels), how long it takes to go (ms).
     */
    private static final long WAIT_MS = 700, RUB_MS = 140, KEY_MS = 15;
    private static final float WIDE = 7, OVER_PX = 9;
    private static final long FADE_MS = 900;
    /** The font it is written in (the game's even one, as editors' are). */
    private static final Style CODE = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("uniform"));
    /** An editor's colours (Darcula): its window, its line numbers' side, the line being typed on; the code's. */
    private static final int BACK = 0x2B2B2B, GUTTER = 0x313335, TABS = 0x3C3F41, TAB = 0x4E5254, CARET_LINE = 0x323232, NUMBER = 0x606366,
            TEXT = 0xA9B7C6, KEYWORD = 0xCC7832, DIGITS = 0x6897BB, STRING = 0x6A8759, COMMENT = 0x808080, CONSTANT = 0x9876AA,
            ADDED = 0x629755, CHANGED = 0x6897BB, CARET = 0xBBBBBB, TAB_TEXT = 0xBBBBBB;
    private static final Pattern TOKEN = Pattern.compile("//.*|'(?:\\\\.|[^'])*'|\"(?:\\\\.|[^\"])*\"|\\b\\d+\\b|\\b[A-Za-z_][A-Za-z0-9_]*\\b|\\s+|.");
    private static final List<String> KEYWORDS = List.of("new", "return", "null", "true", "false", "this", "static", "final", "public", "private");

    /** Where its bottom's middle is (null: not there); when it came (Freeze ms); when it started going (-1: it isn't). */
    private static Vec3 at;
    private static long since, going = -1, lastKey;
    private static int keysHeard;
    private static final long KEY_SOUND_MS = 45;
    private static final Random RANDOM = new Random();

    private TvGirlEdit() {
    }

    private static long paced(long ms) {
        return Math.max(1, (long) (ms / WhiteSpaceSceneScreen.speed));
    }

    /** Over the RECYCLING MACHINE, she starts typing. */
    public static void start() {
        at = RecycleMachine.world(RecycleMachine.MIDDLE_PX, RecycleMachine.TOP_PX + OVER_PX, RecycleMachine.BACK_PX / 3);
        since = Freeze.now();
        going = -1;
        keysHeard = before().replace(" ", "").length();
    }

    /** It goes (fading). */
    public static void fade() {
        if (at != null && going < 0) {
            going = Freeze.now();
        }
    }

    /** Gone at once. */
    public static void stop() {
        at = null;
        going = -1;
    }

    /** Whether it is there now. */
    public static boolean shown() {
        return at != null;
    }

    /** Where it is (its bottom's middle), or null. */
    public static Vec3 where() {
        return at;
    }

    /** Whether she has typed it all. */
    public static boolean done() {
        return at != null && progress()[1] >= typed().length();
    }

    /** For tests: what it shows now. */
    public static String textForTests() {
        return at == null ? "" : now();
    }

    private static String before() {
        return String.join("\n", BEFORE);
    }

    private static String typed() {
        return String.join("\n", AFTER);
    }

    /** How much of the old end is rubbed out, how much of the new text there is (characters). */
    private static int[] progress() {
        String from = before(), to = typed();
        int same = 0;
        while (same < from.length() && same < to.length() && from.charAt(same) == to.charAt(same)) {
            same++;
        }
        long t = Freeze.now() - since - paced(WAIT_MS);
        if (t < 0) {
            return new int[]{0, from.length()};
        }
        int rub = from.length() - same;
        long rubbing = rub * paced(RUB_MS);
        if (t < rubbing) {
            return new int[]{(int) (t / paced(RUB_MS)), -1};
        }
        // Typed key by key, a new line's indent at once.
        long keys = (t - rubbing) / paced(KEY_MS);
        int i = same;
        while (i < to.length() && keys > 0) {
            if (to.charAt(i) == '\n') {
                i++;
                while (i < to.length() && to.charAt(i) == ' ') {
                    i++;
                }
            } else {
                i++;
            }
            keys--;
        }
        return new int[]{rub, i};
    }

    /** What it shows now. */
    private static String now() {
        int[] p = progress();
        String from = before();
        if (p[1] < 0) {
            return from.substring(0, from.length() - p[0]);
        }
        return p[1] >= from.length() && p[0] == 0 ? from : typed().substring(0, p[1]);
    }

    /** Her keys heard (one click every KEY_SOUND_MS at most: an editor typed into fast). */
    private static void keys(String shown) {
        int count = shown.replace(" ", "").length();
        long now = Freeze.now();
        if (count != keysHeard && now - lastKey >= KEY_SOUND_MS && Minecraft.getInstance().level != null && at != null) {
            boolean rubbing = count < keysHeard;
            keysHeard = count;
            lastKey = now;
            Minecraft.getInstance().level.playLocalSound(at.x, at.y, at.z, rubbing ? SoundEvents.STONE_BUTTON_CLICK_ON : SoundEvents.WOODEN_BUTTON_CLICK_ON,
                    SoundSource.NEUTRAL, 0.3F + RANDOM.nextFloat() * 0.15F, rubbing ? 1.2F : 1.5F + RANDOM.nextFloat() * 0.5F, false);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || at == null) {
            return;
        }
        float alpha = going < 0 ? 1 : 1 - (Freeze.now() - going) / (float) paced(FADE_MS);
        if (alpha <= 0.03F) {
            if (going >= 0) {
                at = null;
            }
            return;
        }
        String shown = now();
        if (!TvFeed.drawing()) {
            keys(shown);
        }
        draw(event.getPoseStack(), event.getCamera().getPosition(), shown, alpha);
    }

    /** The window over the machine, turned to the camera: its tab, its lines (numbered, coloured), the caret. */
    private static void draw(PoseStack pose, Vec3 camera, String shown, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        String[] lines = shown.split("\n", -1);
        int gutter = font.width(Component.literal("000").withStyle(CODE)) + 12;
        int width = 0;
        for (String line : AFTER) {
            width = Math.max(width, font.width(Component.literal(line.substring(INDENT)).withStyle(CODE)));
        }
        int lineH = 10, tabH = 13, pad = 5;
        int w = pad + gutter + width + pad, h = tabH + 3 + AFTER.size() * lineH + pad;
        float k = WIDE / w;
        Vec3 middle = at.add(0, h * k / 2, 0);
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - middle.x, camera.z - middle.z)));
        // (Its pixels: x right, y down from its top left; z out towards the camera.)
        pose.translate(-w * k / 2, h * k, 0);
        pose.scale(k, -k, k);
        Matrix4f m = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer back = buffers.getBuffer(RenderType.textBackground());
        int a = Math.round(alpha * 235) << 24, solid = Math.round(alpha * 255) << 24;
        box(back, m, 0, 0, w, h, -0.03F, a | BACK);
        box(back, m, 0, 0, w, tabH, -0.02F, a | TABS);
        int tabW = font.width(Component.literal(FILE).withStyle(CODE)) + 14;
        box(back, m, pad, 2, pad + tabW, tabH, -0.015F, a | TAB);
        box(back, m, pad, tabH - 1, pad + tabW, tabH, -0.01F, solid | 0x4A88C7);
        box(back, m, 0, tabH, gutter, h, -0.02F, a | GUTTER);
        int top = tabH + 3;
        int caretLine = lines.length - 1;
        box(back, m, gutter, top + caretLine * lineH - 1, w, top + (caretLine + 1) * lineH - 1, -0.015F, a | CARET_LINE);
        for (int i = 0; i < lines.length; i++) {
            // What she changed, what she added: marked at the line numbers' side.
            if (i >= BEFORE.size() - 1 && !lines[i].equals(i < BEFORE.size() ? BEFORE.get(i) : null)) {
                box(back, m, gutter - 4, top + i * lineH - 1, gutter - 2, top + (i + 1) * lineH - 1, -0.01F,
                        solid | (i < BEFORE.size() ? CHANGED : ADDED));
            }
        }
        int textAlpha = Math.max(0x08, Math.round(alpha * 255)) << 24;
        font.drawInBatch(Component.literal(FILE).withStyle(CODE), pad + 7, 4, textAlpha | TAB_TEXT, false, m, buffers, Font.DisplayMode.POLYGON_OFFSET, 0,
                LightTexture.FULL_BRIGHT);
        for (int i = 0; i < lines.length; i++) {
            String number = String.valueOf(FIRST_LINE + i);
            int y = top + i * lineH;
            font.drawInBatch(Component.literal(number).withStyle(CODE), gutter - 7 - font.width(Component.literal(number).withStyle(CODE)), y,
                    textAlpha | NUMBER, false, m, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            String line = lines[i].length() > INDENT ? lines[i].substring(INDENT) : lines[i].strip();
            font.drawInBatch(coloured(line, textAlpha), gutter + 4, y, textAlpha | TEXT, false, m, buffers, Font.DisplayMode.POLYGON_OFFSET, 0,
                    LightTexture.FULL_BRIGHT);
        }
        // The caret after what's typed (blinking once she's done).
        String last = lines[caretLine].length() > INDENT ? lines[caretLine].substring(INDENT) : lines[caretLine].strip();
        boolean blink = done() && Freeze.now() / 500 % 2 == 1;
        if (!blink) {
            int x = gutter + 4 + font.width(Component.literal(last).withStyle(CODE));
            // (Its own: the text's ended the boxes'.)
            box(buffers.getBuffer(RenderType.textBackground()), m, x, top + caretLine * lineH - 1, x + 1, top + (caretLine + 1) * lineH - 1, -0.005F,
                    solid | CARET);
        }
        buffers.endBatch();
        pose.popPose();
    }

    /** A line as an editor colours it: comments, strings and characters, numbers, keywords, constants. */
    private static Component coloured(String line, int alpha) {
        MutableComponent out = Component.empty().withStyle(CODE);
        Matcher m = TOKEN.matcher(line);
        while (m.find()) {
            String token = m.group();
            int colour = token.startsWith("//") ? COMMENT : token.startsWith("'") || token.startsWith("\"") ? STRING
                    : Character.isDigit(token.charAt(0)) ? DIGITS : KEYWORDS.contains(token) ? KEYWORD
                    : token.length() > 1 && token.equals(token.toUpperCase()) && Character.isLetter(token.charAt(0)) ? CONSTANT : TEXT;
            out.append(Component.literal(token).withStyle(CODE.withColor(colour)));
        }
        return out;
    }

    /** A box (its pixels) of one colour, at z (towards the camera). */
    private static void box(VertexConsumer out, Matrix4f m, float x0, float y0, float x1, float y1, float z, int argb) {
        out.addVertex(m, x0, y0, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        out.addVertex(m, x0, y1, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        out.addVertex(m, x1, y1, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        out.addVertex(m, x1, y0, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
