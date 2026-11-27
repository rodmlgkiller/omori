package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.ArmFollowUpPayload;
import com.omori.omorimod.network.FollowUpStatePayload;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;

/**
 * The skill wheel: the 4 equipped skills around the crosshair (slot 1 up, 2 right, 3 down, 4 left). Point at one
 * with the mouse (or arrows / WASD / 1-4) and click it, press Z / Enter, or let go of the skill key; then pick the
 * target (see {@link SkillTargeting}). Esc, X or right click close it.
 * <p>
 * Once OMORI has its follow-ups (followup/FollowUps; the user's): their three bubbles too, as OMORI's own follow-up
 * bubbles (textures/gui/followup, tools/FollowUpArt), between its skills: ATTACK AGAIN up on the left, TRIP up on the
 * right, FINAL STRIKE down on the right, each with the ENERGY it takes, written in its emotion's colour
 * ({@link #costColour}). The ENERGY there is is not said here (it was, down on the left; the user's: "quita el
 * indicador de: energy --/-- ya que la energy ya se muestra en otro sitio": its own bar, client/EnergyBar). Pointed at
 * with the mouse over them (or 5, 6, 7) and chosen as a skill is: made ready (the one ready already: put away). They can't
 * be used while its ENERGY bar is hidden, or without ENERGY enough: drawn half see-through then. Their colour is by what
 * OMORI feels ({@link #tint}).
 */
public class SkillWheelScreen extends Screen {

    private static final String KEY = "menu." + OmoriMod.MOD_ID + ".skills.";
    private static final int BOX_W = 100, BOX_H = 30;
    /** Distance from the center to the middle of each box: up, right, down, left. */
    private static final int[][] OFFSETS = {{0, -48}, {84, 0}, {0, 48}, {-84, 0}};
    /** Below this distance from the center the mouse doesn't point at any slot. */
    private static final double DEAD_ZONE = 18;
    private static final ResourceLocation HAND = OmoriSprites.rl("textures/menu/hand.png");
    private static final int HAND_W = 29, HAND_H = 14;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF6F6F6F, JUICE_COLOR = 0xFF7FE0D8, RED = 0xFFE03C3C;
    /** How bright what a follow-up takes is written while it can't be used (of its emotion's colour: 1). */
    private static final float UNUSABLE = 0.45F;
    private static final long WARNING_MS = 1500;
    /** Its follow-ups' bubbles: their pictures' pixels; how big they are drawn; how near one the mouse points at it. */
    static final int BUBBLE_PX_W = 128, BUBBLE_PX_H = 96;
    private static final int BUBBLE_W = 64, BUBBLE_H = 48, BUBBLE_REACH = 6;
    /** From the center to the middle of each (FollowUp's order). */
    private static final int[][] BUBBLE_OFFSETS = {{-92, -47}, {92, -47}, {92, 47}};
    /**
     * What the follow-up pointed at does, in a box along the bottom: how wide at most, how much is left free at each
     * side of the screen (OMORI's portrait is down on the left), a line's height, and how tall at least (the hotbar under it
     * hidden whole).
     */
    private static final int DESCRIPTION_W = 300, DESCRIPTION_SIDE = 62, DESCRIPTION_LINE = 11, DESCRIPTION_MIN_H = 25;
    /** What is pointed at: 0 to 3 its skills' slots; from this on, its follow-ups. */
    public static final int FOLLOW_UPS = SkillData.SLOTS;
    private static final ResourceLocation[] BUBBLES = new ResourceLocation[FollowUp.values().length];
    /**
     * A HAPPY OMORI's own follow-ups' bubbles (SPRINT, TRICKSHOT, FRENZY) in each of its emotions' own colours, HAPPY's,
     * ECSTATIC's, MANIC's (the user's: "los iconos como en este caso son de la emocion happy ecstatic y manic deben ser
     * de esos colores"; tools/FollowUpArt): by follow-up, then by how strongly it feels it.
     */
    private static final Emotion[] HAPPY_ONES = {Emotion.HAPPY, Emotion.ECSTATIC, Emotion.MANIC, Emotion.ANGRY, Emotion.ENRAGED, Emotion.FURIOUS, Emotion.SAD,
            Emotion.DEPRESSED, Emotion.MISERABLE};
    private static final ResourceLocation[][] COLOURED = new ResourceLocation[FollowUp.values().length][HAPPY_ONES.length];

    static {
        for (FollowUp followUp : FollowUp.values()) {
            BUBBLES[followUp.ordinal()] = OmoriSprites.rl("textures/gui/followup/" + followUp.id() + ".png");
            for (int i = 0; i < HAPPY_ONES.length; i++) {
                // (Its own emotions' only: FINAL STRIKE, kept in a SAD one's third bubble meanwhile, stays as it is.)
                COLOURED[followUp.ordinal()][i] = followUp.ownTo(HAPPY_ONES[i])
                        ? OmoriSprites.rl("textures/gui/followup/" + followUp.id() + "_" + HAPPY_ONES[i].id() + ".png") : null;
            }
        }
    }

    private int hovered = -1;
    /** Whether the skill key was released since the wheel opened: holding it, letting go selects. */
    private boolean keyReleased;
    private long warningUntil;
    /** The last refusal's message (see {@link #unusable}; a follow-up's: FollowUps.why). */
    private String warning = "message." + OmoriMod.MOD_ID + ".skill.no_juice";
    /** The box last drawn with what a follow-up does (see {@link #describedForTests}). */
    @Nullable
    private int[] described;
    /** The colours what its follow-ups take was last written in (see {@link #costColoursForTests}). */
    private final int[] costDrawn = new int[BUBBLE_OFFSETS.length];

    public SkillWheelScreen() {
        super(Component.translatable(KEY + "wheel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The world stays visible: the wheel is a quick in-combat choice.
    }

    private SkillData slots() {
        return SkillUtil.get(Minecraft.getInstance().player);
    }

    /** Whether this OMORI has its follow-ups (their bubbles are there). */
    private static boolean followUps() {
        return FollowUpStatePayload.unlocked();
    }

    /** A follow-up's bubble, as OMORI draws its own: white. */
    static ResourceLocation bubble(FollowUp followUp) {
        return BUBBLES[followUp.ordinal()];
    }

    /** Which of a HAPPY OMORI's own bubbles' colours that emotion's are (0 HAPPY's, 1 ECSTATIC's, 2 MANIC's), or -1 (none: that bubble is white). */
    private static int coloured(FollowUp followUp, Emotion emotion) {
        for (int i = 0; i < HAPPY_ONES.length; i++) {
            if (HAPPY_ONES[i] == emotion && COLOURED[followUp.ordinal()][i] != null) {
                return i;
            }
        }
        return -1;
    }

    /** A follow-up's bubble as it is shown to one that feels that: a HAPPY OMORI's own in that emotion's own colours; the others white ({@link #tint}). */
    static ResourceLocation bubble(FollowUp followUp, Emotion emotion) {
        int own = coloured(followUp, emotion);
        return own < 0 ? BUBBLES[followUp.ordinal()] : COLOURED[followUp.ordinal()][own];
    }

    /** ...and what its white is drawn as: as its emotion has the others' ({@link #tint(Emotion)}); one in its own colours already: as it is. */
    static int tint(FollowUp followUp, Emotion emotion) {
        return coloured(followUp, emotion) < 0 ? tint(emotion) : 0xFFFFFF;
    }

    /**
     * What the white of its follow-ups' bubbles is drawn as, by what OMORI feels (the user's: "el color de las skills
     * dependera de la emocion de omori"): NEUTRAL as OMORI draws them; HAPPY yellow, SAD blue, ANGRY red, AFRAID purple,
     * deeper the stronger it feels it.
     */
    static int tint(Emotion emotion) {
        return switch (emotion) {
            case NEUTRAL -> 0xFFFFFF;
            case HAPPY -> 0xFFF07A;
            case ECSTATIC -> 0xFFE552;
            case MANIC -> 0xFFD42E;
            case SAD -> 0x8FBCFF;
            case DEPRESSED -> 0x6F9BFF;
            case MISERABLE -> 0x5578F2;
            case ANGRY -> 0xFF8A75;
            case ENRAGED -> 0xFF6450;
            case FURIOUS -> 0xF23D30;
            case AFRAID -> 0xB79AD1;
            case STRESSED_OUT -> 0x8E6FB0;
        };
    }

    /** What the mouse points at, that far from the center: a follow-up's bubble it is on (or by); else the skill that way. */
    private static int pointed(double dx, double dy) {
        if (followUps()) {
            for (int i = 0; i < BUBBLE_OFFSETS.length; i++) {
                if (Math.abs(dx - BUBBLE_OFFSETS[i][0]) <= BUBBLE_W / 2.0 + BUBBLE_REACH && Math.abs(dy - BUBBLE_OFFSETS[i][1]) <= BUBBLE_H / 2.0 + BUBBLE_REACH) {
                    return FOLLOW_UPS + i;
                }
            }
        }
        return Math.hypot(dx, dy) < DEAD_ZONE ? -1 : Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 1 : 3) : (dy > 0 ? 2 : 0);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        int next = pointed(mouseX - width / 2.0, mouseY - height / 2.0);
        if (next != hovered) {
            hovered = next;
            if (next >= 0) {
                play(ModSounds.MENU_CURSOR.value());
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            close();
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && hovered >= 0) {
            select(hovered);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_BACKSPACE -> close();
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> point(0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> point(1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> point(2);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> point(3);
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4 -> select(key - GLFW.GLFW_KEY_1);
            case GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_6, GLFW.GLFW_KEY_7 -> {
                if (followUps()) {
                    select(FOLLOW_UPS + key - GLFW.GLFW_KEY_5);
                }
            }
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (hovered >= 0) {
                    select(hovered);
                }
            }
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (OmoriKeys.SKILLS.matches(key, scanCode)) {
            // Hold the key, point, let go: selects. A quick tap just leaves the wheel open.
            if (!keyReleased && hovered >= 0) {
                select(hovered);
            }
            keyReleased = true;
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    private void point(int slot) {
        if (hovered != slot) {
            hovered = slot;
            play(ModSounds.MENU_CURSOR.value());
        }
    }

    /**
     * A slot was chosen: on to picking the target, if the skill exists, no skill is in use, it isn't cooling down
     * and there's JUICE for it. A follow-up ({@link #FOLLOW_UPS} on): made ready ({@link #selectFollowUp}).
     */
    public void select(int slot) {
        if (slot >= FOLLOW_UPS) {
            // (Which three there are: by what its OMORI feels now.)
            LocalPlayer me = Minecraft.getInstance().player;
            FollowUp followUp = followUps() && me != null ? FollowUp.of(EmotionUtil.get(me), slot - FOLLOW_UPS) : null;
            if (followUp != null) {
                selectFollowUp(followUp);
            }
            return;
        }
        Skill skill = slots().skill(slot);
        LocalPlayer player = Minecraft.getInstance().player;
        String problem = skill == null ? "" : unusable(skill, JuiceUtil.get(player));
        if (problem != null) {
            play(ModSounds.MENU_BUZZER.value());
            if (!problem.isEmpty()) {
                warning = "message." + OmoriMod.MOD_ID + ".skill." + problem;
                warningUntil = Util.getMillis() + WARNING_MS;
            }
            return;
        }
        play(ModSounds.MENU_SELECT.value());
        Minecraft.getInstance().setScreen(null);
        SkillTargeting.start(skill);
    }

    /** Why that follow-up can't be made ready now ("no_bar", "no_energy": FollowUps.why's), or null: it can. */
    @Nullable
    public static String unusable(FollowUp followUp) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null || !EnergyBar.shown() ? "no_bar" : OmoriBattle.energy(player) < followUp.energy(player) ? "no_energy" : null;
    }

    /**
     * A follow-up was chosen: the server makes it ready (FollowUps.choose: it happens on its own from there), if its
     * ENERGY bar is up with ENERGY enough for it; the one ready already: put away.
     */
    private void selectFollowUp(FollowUp followUp) {
        String problem = followUp == FollowUpStatePayload.armed() ? null : unusable(followUp);
        if (problem != null) {
            play(ModSounds.MENU_BUZZER.value());
            warning = "message." + OmoriMod.MOD_ID + ".followup." + problem;
            warningUntil = Util.getMillis() + WARNING_MS;
            return;
        }
        play(ModSounds.MENU_SELECT.value());
        Minecraft.getInstance().setScreen(null);
        if (followUp == FollowUp.TRICKSHOT) {
            // (On someone: picked as a skill's target is; it is used once one is.)
            SkillTargeting.start(followUp);
            return;
        }
        PacketDistributor.sendToServer(new ArmFollowUpPayload(followUp.ordinal()));
    }

    private void close() {
        play(ModSounds.MENU_CANCEL.value());
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        SkillData slots = slots();
        Juice juice = JuiceUtil.get(player);
        int cx = width / 2, cy = height / 2;

        for (int slot = 0; slot < SkillData.SLOTS; slot++) {
            int x = cx + OFFSETS[slot][0] - BOX_W / 2, y = cy + OFFSETS[slot][1] - BOX_H / 2;
            box(graphics, x, y, BOX_W, BOX_H);
            Skill skill = slots.skill(slot);
            if (skill == null) {
                centered(graphics, text(Component.literal("-----")), x + BOX_W / 2, y + 10, GREY);
            } else {
                long waitMs = Math.max(skill.ignoresBusy() ? 0 : SkillCooldowns.busyMs(), SkillCooldowns.cooldownMs(skill));
                boolean ready = waitMs == 0;
                centered(graphics, text(skill.displayName().copy()), x + BOX_W / 2, y + 3,
                        !ready ? GREY : slot == hovered ? WHITE : 0xFFCFCFCF);
                Component second = ready ? Component.translatable(KEY + "cost", cost(skill))
                        : Component.translatable(KEY + "wait", String.format(Locale.ROOT, "%.1f", waitMs / 1000.0));
                centered(graphics, text(second.copy()), x + BOX_W / 2, y + 16,
                        !ready ? GREY : juice.current() >= cost(skill) ? JUICE_COLOR : RED);
            }
            if (slot == hovered) {
                RenderSystem.enableBlend();
                graphics.blit(HAND, x - HAND_W + 4, y + (BOX_H - HAND_H) / 2, 0, 0, HAND_W, HAND_H, HAND_W, HAND_H);
            }
        }
        if (followUps()) {
            drawFollowUps(graphics, player, cx, cy);
        }

        // Under the wheel: the JUICE there is to spend.
        Component juiceText = text(Component.translatable(KEY + "juice", juice.current(), juice.max()));
        centered(graphics, juiceText, cx, cy + 70, JUICE_COLOR);
        if (Util.getMillis() < warningUntil) {
            centered(graphics, text(Component.translatable(warning)), cx, cy - 82, RED);
        }
    }

    /**
     * Its follow-ups' bubbles between its skills: each its colour by what OMORI feels, half see-through if it can't be
     * used now (its ENERGY bar hidden, or not ENERGY enough), bigger pointed at, beating if it is the one ready; by each,
     * the ENERGY it takes (ready: that it is), in its emotion's colour ({@link #costColour}); along the bottom, what the
     * one pointed at does ({@link #describe}).
     */
    private void drawFollowUps(GuiGraphics graphics, LocalPlayer player, int cx, int cy) {
        described = null;
        boolean bar = EnergyBar.shown();
        int energy = OmoriBattle.energy(player);
        FollowUp ready = FollowUpStatePayload.armed();
        for (FollowUp followUp : FollowUp.of(EmotionUtil.get(player))) {
            int i = followUp.slot(), x = cx + BUBBLE_OFFSETS[i][0], y = cy + BUBBLE_OFFSETS[i][1];
            boolean enough = energy >= followUp.energy(player), pointed = hovered == FOLLOW_UPS + i, isReady = followUp == ready;
            float size = (pointed ? 1.12F : 1) * (isReady ? 1 + 0.05F * Mth.sin(Util.getMillis() / 140F) : 1);
            int w = Math.round(BUBBLE_W * size), h = Math.round(BUBBLE_H * size);
            RenderSystem.enableBlend();
            int white = tint(followUp, EmotionUtil.get(player));
            graphics.setColor((white >> 16 & 255) / 255F, (white >> 8 & 255) / 255F, (white & 255) / 255F, isReady || bar && enough ? 1 : 0.5F);
            graphics.blit(bubble(followUp, EmotionUtil.get(player)), x - w / 2, y - h / 2, w, h, 0, 0, BUBBLE_PX_W, BUBBLE_PX_H, BUBBLE_PX_W, BUBBLE_PX_H);
            graphics.setColor(1, 1, 1, 1);
            Component label = isReady ? Component.translatable(KEY + "followup.ready") : Component.translatable(KEY + "followup.cost", followUp.energy(player));
            costDrawn[i] = costColour(EmotionUtil.get(player), bar && enough, isReady);
            centered(graphics, text(label.copy()), x, BUBBLE_OFFSETS[i][1] < 0 ? y - BUBBLE_H / 2 - 11 : y + BUBBLE_H / 2 + 3, costDrawn[i]);
            if (pointed) {
                RenderSystem.enableBlend();
                graphics.blit(HAND, x - w / 2 - HAND_W + 10, y - HAND_H / 2, 0, 0, HAND_W, HAND_H, HAND_W, HAND_H);
                describe(graphics, text(followUp.description().copy()));
            }
        }
    }

    /**
     * The colour of what a follow-up takes, written by its bubble: its emotion's own ({@link #tint(Emotion)}; the user's:
     * "la energia en el menu de skills tiene el texto en amarillo, haz que en su lugar tenga el texto del mismo color que
     * la emocion actual del jugador"); as dim as its bubble is if it can't be used now (its ENERGY bar hidden, or not
     * ENERGY enough: it was grey, and red); the one that is ready: white.
     */
    public static int costColour(Emotion emotion, boolean usable, boolean ready) {
        if (ready) {
            return WHITE;
        }
        int colour = tint(emotion);
        float lit = usable ? 1 : UNUSABLE;
        return 0xFF000000 | Math.round((colour >> 16 & 255) * lit) << 16 | Math.round((colour >> 8 & 255) * lit) << 8 | Math.round((colour & 255) * lit);
    }

    /** For tests: the colours what its follow-ups take was last written in, by their slots. */
    public int[] costColoursForTests() {
        return costDrawn.clone();
    }

    /**
     * What the follow-up pointed at does: in a box as its skills', along the bottom of the screen (over the hotbar, clear
     * of OMORI's portrait), on as many lines as it takes there.
     */
    private void describe(GuiGraphics graphics, Component description) {
        Font font = Minecraft.getInstance().font;
        int w = Mth.clamp(width - 2 * DESCRIPTION_SIDE, 120, DESCRIPTION_W);
        List<FormattedCharSequence> lines = font.split(description, w - 12);
        int h = Math.max(DESCRIPTION_MIN_H, lines.size() * DESCRIPTION_LINE + 8), x = (width - w) / 2, y = height - h;
        box(graphics, x, y, w, h);
        int top = y + (h - lines.size() * DESCRIPTION_LINE) / 2 + 1, widest = 0;
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            widest = Math.max(widest, font.width(line));
            graphics.drawString(font, line, (width - font.width(line)) / 2, top + i * DESCRIPTION_LINE, WHITE, false);
        }
        described = new int[]{x, y, w, h, lines.size(), widest};
    }

    /** For tests: the box last drawn with what a follow-up does (x, y, width, height, its lines, the widest of them), or null. */
    @Nullable
    public int[] describedForTests() {
        return described == null ? null : described.clone();
    }

    /** For tests: what is pointed at now (0 to 3 a skill's slot, FOLLOW_UPS on a follow-up; -1 nothing). */
    public int hoveredForTests() {
        return hovered;
    }

    /** For tests: the mouse as if there, that far from the center. */
    public void pointForTests(double dx, double dy) {
        mouseMoved(width / 2.0 + dx, height / 2.0 + dy);
    }

    /** For tests: where a follow-up's bubble's middle is from the center. */
    public static int[] bubbleOffsetForTests(FollowUp followUp) {
        return BUBBLE_OFFSETS[followUp.slot()].clone();
    }

    /** Its JUICE cost for this player now (SALES TAG halves the first one of a combat). */
    static int cost(Skill skill) {
        return OmoriBattle.skillCost(Minecraft.getInstance().player, skill);
    }

    /** Why the skill can't be cast right now ("busy", "cooldown", "no_juice"), or null if it can. */
    @Nullable
    private static String unusable(Skill skill, Juice juice) {
        if (SkillCooldowns.busyMs() > 0 && !skill.ignoresBusy()) {
            return "busy";
        }
        if (SkillCooldowns.cooldownMs(skill) > 0) {
            return "cooldown";
        }
        return juice.current() < cost(skill) ? "no_juice" : null;
    }

    // ---------------------------------------------------------------- helpers shared with SkillTargeting

    static void box(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, WHITE);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000);
    }

    static MutableComponent text(MutableComponent component) {
        return component.withStyle(style -> style.withFont(OmoriFont.MENU_ID));
    }

    static void centered(GuiGraphics graphics, Component text, int x, int y, int color) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    static void play(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1));
    }
}
