package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriClientConfig;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.client.glitch.GlitchedKey;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.hector.HectorSettings;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.item.LostDataItem;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.classes.OmoriAvatar;
import com.omori.omorimod.network.EquipCharmPayload;
import com.omori.omorimod.network.AvatarPayload;
import com.omori.omorimod.network.EquipSkillPayload;
import com.omori.omorimod.network.ExecutorActionPayload;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import com.omori.omorimod.network.UsePocketItemPayload;
import com.omori.omorimod.pocket.PocketData;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * OMORI's menu (TAG, EQUIP, POCKET, SKILLS, OPTIONS), laid out on OMORI's own 640x480 screen and scaled to the window
 * by whole pixels when it fits. Controlled like OMORI: arrows / WASD move, Z / Enter / Space accept, X / Esc /
 * Backspace go back; the mouse also works (left click accepts, right click goes back).
 */
public class OmoriMenuScreen extends Screen {

    /** OMORI's screen. Everything below is in its pixels. */
    private static final int W = 640, H = 480;
    /** Text size relative to the OMORI font's own size in GUI units. */
    private static final float TEXT_SCALE = 1.4F;
    private static final int WHITE = 0xFFFFFFFF, BLACK = 0xFF000000, GREY = 0xFF6F6F6F;
    private static final int LOWER = 0xFFE03C3C, HIGHER = 0xFF7CE97C;

    private static final ResourceLocation PORTRAIT = OmoriSprites.rl("textures/menu/portrait.png");
    private static final ResourceLocation HAND = OmoriSprites.rl("textures/menu/hand.png");
    private static final ResourceLocation HAND_GREY = OmoriSprites.rl("textures/menu/hand_grey.png");
    private static final ResourceLocation CLAM_ICON = OmoriSprites.rl("textures/gui/clams.png");
    private static final int CLAM_ICON_SIZE = 32;
    static final int HAND_W = 29, HAND_H = 14;
    private static final int PORTRAIT_SIZE = 106;
    /** textures/menu/portrait.png: the 3 frames of OMORI's neutral face stacked vertically, 200 ms each. */
    private static final int PORTRAIT_FRAMES = 3;
    private static final long PORTRAIT_FRAME_MS = 200;

    private static final String KEY = "menu." + OmoriMod.MOD_ID + ".";
    /** OMORI's menu writes STAB in red. */
    private static final int STAB_RED = 0xFFFF0000;

    private enum Tab {
        TAG(false), EQUIP(true), POCKET(true), SKILLS(true), OPTIONS(true);

        /** TAG needs a party: greyed out, like in OMORI when OMORI is alone. */
        final boolean enabled;

        Tab(boolean enabled) {
            this.enabled = enabled;
        }
    }

    private enum Focus { TABS, EQUIP_SLOTS, EQUIP_LIST, POCKET_CATEGORIES, POCKET_ITEMS, SKILL_SLOTS, SKILL_LIST, OPTIONS, STAB_TARGET, HECTOR, EXECUTOR }

    private enum Option {
        SHOW_PORTRAIT, OMORI_FONT, BAR_SIZE, PORTRAIT_SIZE, MESSAGE_SIZE, AVATAR,
        /** Not changed here: how strong an OMORI is, and how hard its enemies, have screens of their own (BalanceScreen, FoesScreen), these open them. */
        STRENGTH, ENEMIES;

        boolean opens() {
            return this == STRENGTH || this == ENEMIES;
        }

        String valueText() {
            return switch (this) {
                case SHOW_PORTRAIT -> onOff(OmoriClientConfig.SHOW_PORTRAIT.get());
                case OMORI_FONT -> onOff(OmoriClientConfig.USE_OMORI_FONT.get());
                case BAR_SIZE -> OmoriClientConfig.BAR_GUI_SCALE.get() == 0
                        ? Component.translatable(KEY + "option.auto").getString() : "x" + OmoriClientConfig.BAR_GUI_SCALE.get();
                case PORTRAIT_SIZE -> "x" + OmoriClientConfig.PORTRAIT_PIXEL_SCALE.get();
                case MESSAGE_SIZE -> OmoriClientConfig.MESSAGE_BOX_SIZE.get() + "%";
                case AVATAR -> Component.translatable(KEY + "option.avatar." + avatar().getSerializedName()).getString();
                case STRENGTH -> Component.translatable(KEY + "option.strength." + BalanceScreen.used()).getString();
                case ENEMIES -> FoesScreen.used().getString();
            };
        }

        void change(int direction) {
            switch (this) {
                case SHOW_PORTRAIT -> OmoriClientConfig.SHOW_PORTRAIT.set(!OmoriClientConfig.SHOW_PORTRAIT.get());
                case OMORI_FONT -> OmoriClientConfig.USE_OMORI_FONT.set(!OmoriClientConfig.USE_OMORI_FONT.get());
                case BAR_SIZE -> cycle(OmoriClientConfig.BAR_GUI_SCALE, 0, 6, direction);
                case PORTRAIT_SIZE -> cycle(OmoriClientConfig.PORTRAIT_PIXEL_SCALE, 1, 8, direction);
                case MESSAGE_SIZE -> cycle(OmoriClientConfig.MESSAGE_BOX_SIZE, 50, 200, direction * 25);
                // Not a config: the player's own choice, kept by the server and seen by everyone.
                case AVATAR -> {
                    Player player = Minecraft.getInstance().player;
                    if (player != null) {
                        player.setData(ModAttachments.AVATAR, avatar().next(direction));
                        PacketDistributor.sendToServer(new AvatarPayload(player.getId(), player.getData(ModAttachments.AVATAR)));
                    }
                }
                case STRENGTH -> {
                    Minecraft.getInstance().setScreen(new BalanceScreen(Minecraft.getInstance().screen));
                    return;
                }
                case ENEMIES -> {
                    Minecraft.getInstance().setScreen(new FoesScreen(Minecraft.getInstance().screen));
                    return;
                }
            }
            OmoriClientConfig.SPEC.save();
        }

        private static OmoriAvatar avatar() {
            Player player = Minecraft.getInstance().player;
            return player == null ? OmoriAvatar.OMORI : player.getData(ModAttachments.AVATAR);
        }

        private static void cycle(ModConfigSpec.IntValue value, int min, int max, int direction) {
            int next = value.get() + direction;
            value.set(next > max ? min : next < min ? max : next);
        }

        private static String onOff(boolean on) {
            return Component.translatable(KEY + (on ? "option.on" : "option.off")).getString();
        }
    }

    private static final String[] POCKET_CATEGORIES = {"snacks", "toys", "important"};
    private static final String[] STAT_NAMES = {"heart", "juice", "attack", "defense", "speed", "luck", "hit"};

    // Layout (OMORI pixels).
    private static final int[] TAB_CENTER_X = {68, 193, 320, 437, 563};
    private static final int LIST_ROWS = 3;

    private Tab tab = Tab.EQUIP;
    private Focus focus = Focus.TABS;
    private int equipSlot;
    private int skillSlot;
    private int listIndex;
    private int listScroll;
    private int pocketCategory;
    private int pocketIndex;
    private int optionIndex;
    /** HECTOR used in IMPORTANT: which of what he tells the hand is on (0 someone near, 1 someone watching). */
    private int hectorIndex;

    /** Screen placement: GUI units per OMORI pixel, and where OMORI's (0, 0) is. */
    private float scale = 1;
    private float originX, originY;

    private record Hit(float x0, float y0, float x1, float y1, Focus focus, int index) {
    }

    /** Clickable areas of the last frame (OMORI pixels). */
    private final List<Hit> hits = new ArrayList<>();

    public OmoriMenuScreen() {
        super(Component.translatable(KEY + "title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new OmoriMenuScreen());
        play(ModSounds.MENU_OPEN);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        // Whole screen pixels per OMORI pixel when the window is big enough (crisp sprites), else just fit it.
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        scale = (float) (pixels / guiScale);
        originX = (width - W * scale) / 2;
        originY = (height - H * scale) / 2;
    }

    @Override
    public void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !OmoriUnmask.looksOmori(player)) {
            onClose();
            return;
        }
        // (The KEY of the RECITAL STAGE's hall, looked at: heard as it breaks up, low.)
        int mood = GlitchedKey.mood(Util.getMillis());
        if (mood != keyMood) {
            keyMood = mood;
            float strength = GlitchedKey.strength(Util.getMillis());
            if (strength >= 0.3F && keyLookedAt()) {
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(),
                        0.55F + 1.1F * player.getRandom().nextFloat(), 0.16F * strength));
            }
        }
    }

    /** The KEY's mood when last heard here. */
    private int keyMood = -1;

    /** Whether the cursor is on the KEY of the RECITAL STAGE's hall, in the POCKET. */
    private boolean keyLookedAt() {
        if (focus != Focus.POCKET_ITEMS || player() == null) {
            return false;
        }
        List<PocketItem> items = pocketItems();
        return pocketIndex < items.size() && items.get(pocketIndex) == PocketItem.HALL_KEY;
    }

    /** What it is called and what is said of it: the KEY's, an error's (its name as LOST DATA's, the rest to be read all the same). */
    private static MutableComponent said(PocketItem item, Component words, float broken) {
        return item == PocketItem.HALL_KEY ? LostDataItem.glitched(words.getString(), Util.getMillis(), broken) : words.copy();
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (OmoriKeys.MENU.matches(key, scanCode)) {
            play(ModSounds.MENU_CANCEL);
            onClose();
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(0, -1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(0, 1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> move(-1, 0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> move(1, 0);
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> confirm();
            case GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_BACKSPACE -> back();
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    private void move(int dx, int dy) {
        switch (focus) {
            case TABS -> {
                if (dx != 0) {
                    tab = Tab.values()[Math.floorMod(tab.ordinal() + dx, Tab.values().length)];
                    cursorMoved();
                }
            }
            case EQUIP_SLOTS -> {
                if (dy != 0) {
                    equipSlot = 1 - equipSlot;
                    cursorMoved();
                }
            }
            case EQUIP_LIST -> {
                int size = listEntries().size();
                int next = listIndex + dx + dy * 2;
                if (next >= 0 && next < size && next != listIndex) {
                    listIndex = next;
                    scrollToCursor();
                    cursorMoved();
                }
            }
            case POCKET_CATEGORIES -> {
                if (dy != 0) {
                    pocketCategory = Math.floorMod(pocketCategory + dy, POCKET_CATEGORIES.length);
                    cursorMoved();
                }
            }
            case POCKET_ITEMS -> {
                int next = pocketIndex + dx + dy * 2;
                if (next >= 0 && next < pocketItems().size() && next != pocketIndex) {
                    pocketIndex = next;
                    cursorMoved();
                }
            }
            case HECTOR -> {
                if (dy != 0) {
                    hectorIndex = 1 - hectorIndex;
                    cursorMoved();
                } else if (dx != 0) {
                    toggleHector(hectorIndex);
                    play(ModSounds.MENU_CURSOR);
                }
            }
            case OPTIONS -> {
                if (dy != 0) {
                    optionIndex = Math.floorMod(optionIndex + dy, Option.values().length);
                    cursorMoved();
                } else if (dx != 0 && !Option.values()[optionIndex].opens()) {
                    Option.values()[optionIndex].change(dx);
                    play(ModSounds.MENU_CURSOR);
                }
            }
            case SKILL_SLOTS -> {
                // 2 x 2 grid: left/right within a row, up/down between rows.
                int next = dx != 0 ? (skillSlot ^ 1) : (skillSlot ^ 2);
                if (next != skillSlot) {
                    skillSlot = next;
                    cursorMoved();
                }
            }
            case SKILL_LIST -> {
                int next = listIndex + dx + dy * 2;
                if (next >= 0 && next < skillEntries().size() && next != listIndex) {
                    listIndex = next;
                    scrollToCursor();
                    cursorMoved();
                }
            }
        }
    }

    private void confirm() {
        switch (focus) {
            case TABS -> {
                if (tab == Tab.TAG && stabAvailable()) {
                    // STAB: whom? (Only OMORI itself.)
                    focus = Focus.STAB_TARGET;
                    play(ModSounds.MENU_SELECT);
                    return;
                }
                if (!enabled(tab) || tab == Tab.TAG) {
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                focus = switch (tab) {
                    case EQUIP -> Focus.EQUIP_SLOTS;
                    case POCKET -> Focus.POCKET_CATEGORIES;
                    case SKILLS -> Focus.SKILL_SLOTS;
                    default -> Focus.OPTIONS;
                };
                if (focus == Focus.EQUIP_SLOTS) {
                    equipSlot = 0;
                }
                if (focus == Focus.SKILL_SLOTS) {
                    skillSlot = 0;
                }
                play(ModSounds.MENU_SELECT);
            }
            case STAB_TARGET -> {
                if (!stabAvailable()) {
                    play(ModSounds.MENU_BUZZER);
                    focus = Focus.TABS;
                    return;
                }
                PacketDistributor.sendToServer(new com.omori.omorimod.network.StabSelfPayload());
                play(ModSounds.MENU_SELECT);
                onClose();
            }
            case SKILL_SLOTS -> {
                if (skillEntries().isEmpty()) {
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                focus = Focus.SKILL_LIST;
                listIndex = 0;
                listScroll = 0;
                play(ModSounds.MENU_SELECT);
            }
            case SKILL_LIST -> {
                List<Skill> entries = skillEntries();
                if (listIndex >= entries.size()) {
                    return;
                }
                Skill chosen = entries.get(listIndex);
                PacketDistributor.sendToServer(new EquipSkillPayload(skillSlot, chosen == null ? "" : chosen.id()));
                play(ModSounds.MENU_EQUIP);
                focus = Focus.SKILL_SLOTS;
            }
            case EQUIP_SLOTS -> {
                // The SHINY KNIFE is always OMORI's weapon; charms come from the list.
                if (equipSlot == 0 || listEntries().isEmpty()) {
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                focus = Focus.EQUIP_LIST;
                listIndex = 0;
                listScroll = 0;
                play(ModSounds.MENU_SELECT);
            }
            case EQUIP_LIST -> {
                List<Charm> entries = listEntries();
                if (listIndex >= entries.size()) {
                    return;
                }
                Charm chosen = entries.get(listIndex);
                PacketDistributor.sendToServer(new EquipCharmPayload(chosen == null ? "" : chosen.id()));
                play(ModSounds.MENU_EQUIP);
                focus = Focus.EQUIP_SLOTS;
            }
            case OPTIONS -> {
                Option.values()[optionIndex].change(1);
                play(ModSounds.MENU_SELECT);
            }
            // Nothing to use yet.
            case POCKET_CATEGORIES -> {
                if (pocketItems().isEmpty()) {
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                focus = Focus.POCKET_ITEMS;
                pocketIndex = 0;
                play(ModSounds.MENU_SELECT);
            }
            case HECTOR -> {
                toggleHector(hectorIndex);
                play(ModSounds.MENU_SELECT);
            }
            case EXECUTOR -> {
                // Off the hotbar (still here).
                PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.UNEQUIP));
                play(ModSounds.MENU_EQUIP);
                focus = Focus.POCKET_ITEMS;
            }
            case POCKET_ITEMS -> {
                List<PocketItem> items = pocketItems();
                // HECTOR: what he tells OMORI, each on or off.
                if (pocketIndex < items.size() && items.get(pocketIndex) == PocketItem.HECTOR) {
                    focus = Focus.HECTOR;
                    hectorIndex = 0;
                    play(ModSounds.MENU_SELECT);
                    return;
                }
                // TV GIRL's REMOTE EXECUTOR: equipped in the last hotbar slot; equipped, UNEQUIP to take it off.
                if (pocketIndex < items.size() && items.get(pocketIndex) == PocketItem.REMOTE_EXECUTOR) {
                    if (RemoteExecutor.data(player()).equipped()) {
                        focus = Focus.EXECUTOR;
                        play(ModSounds.MENU_SELECT);
                    } else {
                        PacketDistributor.sendToServer(ExecutorActionPayload.of(ExecutorActionPayload.Action.EQUIP));
                        play(ModSounds.MENU_EQUIP);
                    }
                    return;
                }
                // The EMOTION CHART: looked at, over the world; then back here.
                if (pocketIndex < items.size() && items.get(pocketIndex) == PocketItem.EMOTION_CHART) {
                    EmotionChartScreen.open(this);
                    return;
                }
                // A toy: the menu closes and its target is picked like a skill's (or it goes to every friend at once).
                Toy toy = pocketIndex < items.size() ? Toy.of(items.get(pocketIndex)) : null;
                if (toy != null) {
                    // (5 s between toys; the JAMS wait with the snacks.)
                    if (PocketUtil.onCooldown(player(), toy.pocketItem().category())) {
                        play(ModSounds.MENU_BUZZER);
                        return;
                    }
                    play(ModSounds.MENU_SELECT);
                    SkillTargeting.useToy(toy, true);
                    return;
                }
                // Snacks are eaten (5 s apart, like from the hand); nothing else can be used yet.
                if (pocketIndex >= items.size() || items.get(pocketIndex).category() != PocketItem.Category.SNACKS
                        || PocketUtil.onSnackCooldown(player())) {
                    play(ModSounds.MENU_BUZZER);
                    return;
                }
                PacketDistributor.sendToServer(new UsePocketItemPayload(items.get(pocketIndex).id()));
                play(ModSounds.MENU_SELECT);
            }
        }
    }

    private void back() {
        play(ModSounds.MENU_CANCEL);
        switch (focus) {
            case TABS -> onClose();
            case EQUIP_LIST -> focus = Focus.EQUIP_SLOTS;
            case SKILL_LIST -> focus = Focus.SKILL_SLOTS;
            case POCKET_ITEMS -> focus = Focus.POCKET_CATEGORIES;
            case HECTOR, EXECUTOR -> focus = Focus.POCKET_ITEMS;
            default -> focus = Focus.TABS;
        }
    }

    /** One of what HECTOR tells OMORI (0 someone near, 1 someone watching) turned on or off: kept by the server. */
    private void toggleHector(int index) {
        LocalPlayer player = player();
        HectorSettings now = player.getData(ModAttachments.HECTOR);
        HectorSettings next = index == 0 ? now.withNear(!now.near()) : now.withWatching(!now.watching());
        player.setData(ModAttachments.HECTOR, next);
        PacketDistributor.sendToServer(new com.omori.omorimod.network.HectorPayload(next));
    }

    private void cursorMoved() {
        play(ModSounds.MENU_CURSOR);
    }

    private void scrollToCursor() {
        int row = listIndex / 2;
        if (row < listScroll) {
            listScroll = row;
        } else if (row >= listScroll + LIST_ROWS) {
            listScroll = row - LIST_ROWS + 1;
        }
    }

    @Nullable
    private Hit hitAt(double mouseX, double mouseY) {
        float x = (float) ((mouseX - originX) / scale), y = (float) ((mouseY - originY) / scale);
        for (Hit hit : hits) {
            if (x >= hit.x0 && x < hit.x1 && y >= hit.y0 && y < hit.y1) {
                return hit;
            }
        }
        return null;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        Hit hit = hitAt(mouseX, mouseY);
        if (hit != null && hit.focus == focus && index(focus) != hit.index) {
            setIndex(focus, hit.index);
            cursorMoved();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            back();
            return true;
        }
        Hit hit = hitAt(mouseX, mouseY);
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && hit != null) {
            focus = hit.focus;
            setIndex(focus, hit.index);
            confirm();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            move(0, scrollY > 0 ? -1 : 1);
        }
        return true;
    }

    private int index(Focus of) {
        return switch (of) {
            case TABS -> tab.ordinal();
            case EQUIP_SLOTS -> equipSlot;
            case EQUIP_LIST -> listIndex;
            case POCKET_CATEGORIES -> pocketCategory;
            case POCKET_ITEMS -> pocketIndex;
            case OPTIONS -> optionIndex;
            case SKILL_SLOTS -> skillSlot;
            case SKILL_LIST -> listIndex;
            case STAB_TARGET -> 0;
            case HECTOR -> hectorIndex;
            case EXECUTOR -> 0;
        };
    }

    private void setIndex(Focus of, int index) {
        switch (of) {
            case TABS -> tab = Tab.values()[index];
            case EQUIP_SLOTS -> equipSlot = index;
            case EQUIP_LIST -> listIndex = index;
            case POCKET_CATEGORIES -> pocketCategory = index;
            case POCKET_ITEMS -> pocketIndex = index;
            case OPTIONS -> optionIndex = index;
            case SKILL_SLOTS -> skillSlot = index;
            case SKILL_LIST -> listIndex = index;
            case STAB_TARGET -> {
            }
            case HECTOR -> hectorIndex = index;
            case EXECUTOR -> {
            }
        }
    }

    private static void play(Holder<SoundEvent> sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1));
    }

    // ---------------------------------------------------------------- data

    private LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private CharmData charms() {
        return CharmUtil.get(player());
    }

    /** "REPLACE WITH?": the owned charms, then an empty entry (null) to take the worn one off. */
    private List<Charm> listEntries() {
        CharmData data = charms();
        List<Charm> entries = new ArrayList<>(data.ownedCharms());
        if (data.equippedCharm() != null) {
            entries.add(null);
        }
        return entries;
    }

    /** Skills for the chosen slot: the learned ones, then an empty entry (null) to empty the slot. */
    private List<Skill> skillEntries() {
        List<Skill> entries = new ArrayList<>(SkillUtil.learned(player()));
        if (SkillUtil.get(player()).skill(skillSlot) != null) {
            entries.add(null);
        }
        return entries;
    }

    private OmoriStats stats(@Nullable Charm charm) {
        LocalPlayer player = player();
        return OmoriStats.of(OmoriExp.getLevel(player), com.omori.omorimod.item.KnifeRules.kind(player), charm, EmotionUtil.get(player),
                OmoriBattle.energy(player));
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Like OMORI: the menu is drawn over the world, which stays visible around the boxes.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (player() == null) {
            return;
        }
        hits.clear();
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);

        drawTabs(graphics);
        switch (tab) {
            case TAG -> {
                drawCharacter(graphics);
                drawMari(graphics);
                if (focus == Focus.STAB_TARGET) {
                    // Its only target: OMORI.
                    hand(graphics, 27 - HAND_W - 2, 237 - PORTRAIT_SIZE / 2F, true);
                    hits.add(new Hit(10, 237 - PORTRAIT_SIZE, 165, 345, Focus.STAB_TARGET, 0));
                }
            }
            case EQUIP -> drawEquip(graphics);
            case POCKET -> drawPocket(graphics);
            case SKILLS -> drawSkills(graphics);
            case OPTIONS -> drawOptions(graphics);
        }

        graphics.pose().popPose();
    }

    private void drawTabs(GuiGraphics graphics) {
        box(graphics, 10, 11, 620, 54);
        for (Tab each : Tab.values()) {
            boolean stab = each == Tab.TAG && stabAvailable();
            Component label = text(Component.translatable(KEY + "tab." + (stab ? "stab" : each.name().toLowerCase())));
            int center = TAB_CENTER_X[each.ordinal()];
            int textW = width(label);
            // STAB in red, as in OMORI.
            drawText(graphics, label, center - textW / 2F, 31, stab ? STAB_RED : enabled(each) ? WHITE : GREY);
            if (each == tab) {
                hand(graphics, center - textW / 2F - HAND_W - 6, 32, focus == Focus.TABS);
            }
            hits.add(new Hit(center - 60, 11, center + 60, 65, Focus.TABS, each.ordinal()));
        }
    }

    /** OMORI's portrait above its status card (name, level, HEART, JUICE). */
    private void drawCharacter(GuiGraphics graphics) {
        LocalPlayer player = player();
        RenderSystem.enableBlend();
        // OMORI's neutral face, animated like on the battle portrait.
        int frame = (int) (Util.getMillis() / PORTRAIT_FRAME_MS % PORTRAIT_FRAMES);
        graphics.blit(PORTRAIT, 27, 237 - PORTRAIT_SIZE, 0, frame * PORTRAIT_SIZE, PORTRAIT_SIZE, PORTRAIT_SIZE,
                PORTRAIT_SIZE, PORTRAIT_SIZE * PORTRAIT_FRAMES);

        box(graphics, 10, 237, 155, 108);
        // Name plate.
        graphics.fill(14, 241, 161, 262, 0xFF9A9A9A);
        graphics.fill(15, 242, 160, 261, 0xFFE2E2E2);
        drawText(graphics, text(Component.literal("OMORI")), 22, 244, BLACK);
        // Level plate: purple to pink, like OMORI's.
        int barX0 = 14, barX1 = 161;
        for (int x = barX0; x < barX1; x++) {
            graphics.fill(x, 264, x + 1, 283, lerpColor(0xFF5B2FD6, 0xFFF59BF5, (x - barX0) / (float) (barX1 - barX0)));
        }
        drawText(graphics, text(Component.literal("LVL. " + OmoriExp.getLevel(player))), 22, 266, WHITE);

        // HEART and JUICE as on the battle portrait, a bit bigger to fill the card.
        SpriteSink sink = SpriteSink.gui(graphics);
        Juice juice = JuiceUtil.get(player);
        int health = Mth.ceil(player.getHealth()), maxHealth = Mth.ceil(player.getMaxHealth());
        drawScaledBar(graphics, sink, OmoriSprites.Bar.HEART, 17, 288, player.getHealth() / player.getMaxHealth(), health, maxHealth);
        drawScaledBar(graphics, sink, OmoriSprites.Bar.JUICE, 17, 315, juice.ratio(), juice.current(), juice.max());

        // CLAMS, where OMORI's main menu shows them: a small box under the tabs, on the right, with the amount and
        // OMORI's clam icon after it (its "Gold Icon", IconSet #12) instead of a currency name.
        box(graphics, 502, 73, 128, 40);
        RenderSystem.enableBlend();
        graphics.blit(CLAM_ICON, 620 - CLAM_ICON_SIZE, 77, 0, 0, CLAM_ICON_SIZE, CLAM_ICON_SIZE, CLAM_ICON_SIZE, CLAM_ICON_SIZE);
        drawRight(graphics, text(Component.literal(String.valueOf(ClamsUtil.get(player)))), 620 - CLAM_ICON_SIZE - 4, 85, WHITE);
    }

    /**
     * TAG has a party once "Mari?" follows (it shows the party; nothing to choose in it yet). Once OMORI has been out of
     * combat a while (not in WHITE SPACE), STAB is there instead: OMORI can stab itself, as in OMORI.
     */
    private boolean enabled(Tab each) {
        return each.enabled || each == Tab.TAG && (mari() != null || stabAvailable());
    }

    /** STAB in place of TAG: OMORI out of combat for OmoriDefeat.STAB_CALM_TICKS, not in WHITE SPACE, not being taken. */
    public static boolean stabAvailable() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && !WhiteSpaceClient.inWhiteSpace() && !DefeatClient.taken()
                && (CombatClock.ticksOutOfCombat() >= com.omori.omorimod.battle.OmoriDefeat.STAB_CALM_TICKS
                || com.omori.omorimod.blackspace.BlackSpace.stabWayOut(mc.player));
    }

    private static final ResourceLocation MARI_PORTRAIT = OmoriSprites.rl("textures/mari/portrait.png");

    /** "Mari?" following this player, if she does (the party's other member). */
    @javax.annotation.Nullable
    private com.omori.omorimod.headspace.MariEntity mari() {
        LocalPlayer player = player();
        for (net.minecraft.world.entity.Entity e : player.clientLevel.entitiesForRendering()) {
            if (e instanceof com.omori.omorimod.headspace.MariEntity m && player.getUUID().equals(m.owner())) {
                return m;
            }
        }
        return null;
    }

    /** "Mari?" next to OMORI, as one of the party: her glitched portrait, her card (TOAST in her name plate). */
    private void drawMari(GuiGraphics graphics) {
        com.omori.omorimod.headspace.MariEntity mari = mari();
        if (mari == null) {
            return;
        }
        RenderSystem.enableBlend();
        int frame = (int) (Util.getMillis() / (mari.isToast() ? 600 : 120) % 3);
        graphics.blit(MARI_PORTRAIT, 183, 237 - PORTRAIT_SIZE, 0, frame * PORTRAIT_SIZE, PORTRAIT_SIZE, PORTRAIT_SIZE,
                PORTRAIT_SIZE, PORTRAIT_SIZE * 3);
        box(graphics, 166, 237, 155, 108);
        graphics.fill(170, 241, 317, 262, 0xFF9A9A9A);
        graphics.fill(171, 242, 316, 261, 0xFFE2E2E2);
        drawText(graphics, text(Component.literal(mari.isToast() ? "MARI? (TOAST)" : "MARI?")), 178, 244, BLACK);
        for (int x = 170; x < 317; x++) {
            graphics.fill(x, 264, x + 1, 283, lerpColor(0xFF5B2FD6, 0xFFF59BF5, (x - 170) / 147F));
        }
        drawText(graphics, text(Component.literal("LVL. ??")), 178, 266, WHITE);
        SpriteSink sink = SpriteSink.gui(graphics);
        int health = Mth.ceil(mari.getHealth()), maxHealth = Mth.ceil(mari.getMaxHealth());
        drawScaledBar(graphics, sink, OmoriSprites.Bar.HEART, 173, 288, mari.isToast() ? 0 : mari.getHealth() / mari.getMaxHealth(),
                mari.isToast() ? 0 : health, maxHealth);
        Juice juice = JuiceUtil.get(mari);
        drawScaledBar(graphics, sink, OmoriSprites.Bar.JUICE, 173, 315, juice.ratio(), juice.current(), juice.max());
    }

    private void drawScaledBar(GuiGraphics graphics, SpriteSink sink, OmoriSprites.Bar bar, int x, int y,
                               float ratio, int current, int max) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(1.4F, 1.4F, 1);
        OmoriSprites.drawFullBar(sink, bar, 0, 0, ratio, current, max);
        graphics.pose().popPose();
    }

    private void drawEquip(GuiGraphics graphics) {
        drawCharacter(graphics);
        CharmData data = charms();
        Charm worn = data.equippedCharm();
        boolean inside = focus == Focus.EQUIP_SLOTS || focus == Focus.EQUIP_LIST;

        // Stats, with the change the highlighted charm would make.
        OmoriStats now = stats(worn);
        OmoriStats preview = null;
        Charm highlighted = null;
        boolean removing = false;
        if (focus == Focus.EQUIP_LIST) {
            List<Charm> entries = listEntries();
            if (listIndex < entries.size()) {
                highlighted = entries.get(listIndex);
                removing = highlighted == null;
                preview = stats(highlighted);
            }
        }
        drawStats(graphics, now, preview);

        // Slots: WEAPON (the SHINY KNIFE, fixed) and CHARM.
        box(graphics, 10, 347, 155, 31);
        box(graphics, 10, 376, 155, 35);
        box(graphics, 10, 409, 155, 31);
        box(graphics, 10, 438, 155, 37);
        drawCentered(graphics, text(Component.translatable(KEY + "equip.weapon")), 87, 355, WHITE);
        drawCentered(graphics, text(Component.translatable(KEY + "equip.charm")), 87, 417, WHITE);
        // (Its knife: whichever of OMORI's it has now, item/KnifeRules. Its name as OMORI writes it, in every language.)
        net.minecraft.world.entity.player.Player self = net.minecraft.client.Minecraft.getInstance().player;
        com.omori.omorimod.item.KnifeKind knifeKind = self == null ? com.omori.omorimod.item.KnifeKind.SHINY : com.omori.omorimod.item.KnifeRules.kind(self);
        Component knife = text(Component.literal(knifeKind.caps()));
        Component charmName = text(Component.literal(worn == null ? "" : worn.name()));
        // Right of the hand.
        drawFitted(graphics, knife, 102, 386, 104, inside && equipSlot == 0 ? WHITE : GREY);
        drawFitted(graphics, charmName, 102, 449, 104, inside && equipSlot == 1 ? WHITE : GREY);
        if (inside) {
            hand(graphics, 14, equipSlot == 0 ? 387 : 450, focus == Focus.EQUIP_SLOTS);
        }
        hits.add(new Hit(10, 376, 165, 409, Focus.EQUIP_SLOTS, 0));
        hits.add(new Hit(10, 438, 165, 475, Focus.EQUIP_SLOTS, 1));

        // Description of what the cursor is on.
        if (focus == Focus.EQUIP_LIST) {
            if (!removing) {
                drawDescription(graphics, highlighted);
            } else {
                box(graphics, 166, 237, 464, 108);
                drawText(graphics, text(Component.translatable(KEY + "equip.remove_description")), 178, 252, WHITE);
            }
            List<Component> labels = new ArrayList<>();
            for (Charm charm : listEntries()) {
                labels.add(text(charm == null ? Component.translatable(KEY + "equip.remove") : Component.literal(charm.name())));
            }
            drawReplaceList(graphics, labels, Focus.EQUIP_LIST);
        } else if (inside) {
            if (equipSlot == 0) {
                box(graphics, 166, 237, 464, 108);
                drawText(graphics, knife, 178, 247, WHITE, 1.25F);
                // (What OMORI says of it; what it gives, and that the WEAPON is never another thing than its knife.)
                drawFitted(graphics, text(Component.translatable("knife.omori." + knifeKind.id() + ".description")), 178, 277, 440, WHITE, false);
                drawFitted(graphics, text(Component.translatable(KEY + "equip.knife_effect", knifeKind.stats(true, player()))), 178, 300, 440, WHITE, false);
            } else {
                drawDescription(graphics, worn);
            }
        }
    }

    private void drawStats(GuiGraphics graphics, OmoriStats now, @Nullable OmoriStats preview) {
        doubleBox(graphics, 181, 67, 235, 166);
        double[] current = values(now);
        double[] next = preview == null ? null : values(preview);
        for (int i = 0; i < STAT_NAMES.length; i++) {
            int y = 80 + i * 21;
            drawText(graphics, text(Component.translatable(KEY + "stat." + STAT_NAMES[i])), 192, y, WHITE);
            long value = Math.round(current[i]);
            drawRight(graphics, text(Component.literal(String.valueOf(value))), 342, y, WHITE);
            if (next != null) {
                long after = Math.round(next[i]);
                triangleRight(graphics, 353, y + 3, 4, WHITE);
                int color = after < value ? LOWER : after > value ? HIGHER : WHITE;
                drawRight(graphics, text(Component.literal(String.valueOf(after))), 402, y, color);
            }
        }
    }

    private static double[] values(OmoriStats stats) {
        return new double[]{stats.heart(), stats.juice(), stats.attack(), stats.defense(), stats.speed(), stats.luck(), stats.hit()};
    }

    private void drawDescription(GuiGraphics graphics, @Nullable Charm charm) {
        box(graphics, 166, 237, 464, 108);
        if (charm == null) {
            return;
        }
        drawText(graphics, text(Component.literal(charm.name())), 178, 247, WHITE, 1.25F);
        drawFitted(graphics, text(Component.literal(charm.description())), 178, 277, 440, WHITE, false);
        drawFitted(graphics, text(Component.literal(com.omori.omorimod.stats.StatWords.gives(charm.effect(), player()))), 178, 300, 440, WHITE, false);
    }

    /** "REPLACE WITH?" in two columns, scrolling; {@code focus} is the list's own focus (for mouse hits). */
    private void drawReplaceList(GuiGraphics graphics, List<Component> labels, Focus listFocus) {
        box(graphics, 166, 347, 464, 128);
        drawText(graphics, text(Component.translatable(KEY + "equip.replace_with")), 178, 356, WHITE);
        int rows = (labels.size() + 1) / 2;
        for (int i = listScroll * 2; i < Math.min(labels.size(), (listScroll + LIST_ROWS) * 2); i++) {
            int row = i / 2 - listScroll, column = i % 2;
            int x = 214 + column * 208, y = 386 + row * 30;
            drawFitted(graphics, labels.get(i), x, y, 170, WHITE, false);
            if (i == listIndex) {
                hand(graphics, x - HAND_W - 6, y + 1, true);
            }
            hits.add(new Hit(x - 40, y - 6, x + 180, y + 22, listFocus, i));
        }
        if (listScroll > 0) {
            triangleUp(graphics, 612, 357, 5, WHITE);
        }
        if (listScroll + LIST_ROWS < rows) {
            triangleDown(graphics, 612, 462, 5, WHITE);
        }
    }

    /**
     * POCKET: categories, the items of the chosen one (two columns, with how many there are) and the description of
     * the item the cursor is on. It holds OMORI's own items (put there from the hand), not the Minecraft inventory.
     */
    private void drawPocket(GuiGraphics graphics) {
        boolean hector = focus == Focus.HECTOR, executor = focus == Focus.EXECUTOR;
        boolean inCategories = focus == Focus.POCKET_CATEGORIES, inItems = focus == Focus.POCKET_ITEMS || hector || executor;
        List<PocketItem> items = pocketItems();
        if (hector && (pocketIndex >= items.size() || items.get(pocketIndex) != PocketItem.HECTOR)) {
            // (HECTOR gone from the POCKET meanwhile.)
            focus = Focus.POCKET_ITEMS;
            hector = false;
        }
        if (executor && (pocketIndex >= items.size() || items.get(pocketIndex) != PocketItem.REMOTE_EXECUTOR
                || !RemoteExecutor.data(player()).equipped())) {
            // (Unequipped meanwhile.)
            focus = Focus.POCKET_ITEMS;
            executor = false;
        }
        if (inItems && items.isEmpty()) {
            // The last one was just eaten.
            focus = Focus.POCKET_CATEGORIES;
            inItems = false;
            inCategories = true;
        }
        pocketIndex = Math.min(pocketIndex, Math.max(0, items.size() - 1));

        box(graphics, 10, 67, 155, 100);
        for (int i = 0; i < POCKET_CATEGORIES.length; i++) {
            int y = 80 + i * 28;
            drawText(graphics, text(Component.translatable(KEY + "pocket." + POCKET_CATEGORIES[i])), 52, y,
                    !(inCategories || inItems) || i == pocketCategory ? WHITE : GREY);
            if ((inCategories || inItems) && i == pocketCategory) {
                hand(graphics, 14, y + 1, inCategories);
            }
            hits.add(new Hit(10, y - 6, 165, y + 22, Focus.POCKET_CATEGORIES, i));
        }

        box(graphics, 166, 67, 464, 278);
        if (items.isEmpty()) {
            drawText(graphics, text(Component.translatable(KEY + "pocket.empty")), 190, 82, GREY);
        }
        PocketData pocket = PocketUtil.get(player());
        for (int i = 0; i < items.size(); i++) {
            int x = 214 + (i % 2) * 208, y = 86 + (i / 2) * 30;
            PocketItem item = items.get(i);
            // (IMPORTANT things are one each: no count, their names the whole column.)
            boolean important = item.category() == PocketItem.Category.IMPORTANT;
            drawFitted(graphics, text(said(item, item.displayName(), 1)), x, y, important ? 185 : 130, WHITE, false);
            if (!important) {
                drawRight(graphics, text(Component.literal("x" + pocket.count(item))), x + 175, y, WHITE);
            }
            if (inItems && i == pocketIndex) {
                hand(graphics, x - HAND_W - 6, y + 1, !hector && !executor);
            }
            if (!hector && !executor) {
                hits.add(new Hit(x - 40, y - 6, x + 180, y + 22, Focus.POCKET_ITEMS, i));
            }
        }
        if (hector) {
            drawHector(graphics);
        }
        if (executor) {
            drawExecutor(graphics);
        }

        box(graphics, 10, 347, 620, 128);
        if (inItems) {
            PocketItem item = items.get(pocketIndex);
            int wide = item == PocketItem.HALL_KEY ? 430 : 590;
            drawText(graphics, text(said(item, item.displayName(), 1)), 22, 357, WHITE, 1.25F);
            // (The KEY's: one sentence on the two lines, the user's.)
            String whole = item.description().getString();
            int cut = item == PocketItem.HALL_KEY ? whole.indexOf(", ") + 1 : 0;
            drawFitted(graphics, text(said(item, cut > 0 ? Component.literal(whole.substring(0, cut)) : item.description(), 0.15F)), 22, 387, wide, WHITE, false);
            // (HECTOR's: what he does for OMORI, once he is used.)
            drawFitted(graphics, text(hector ? Component.translatable(KEY + "hector.hint") : said(item, cut > 0 ? Component.literal(whole.substring(cut + 1)) : item.effect(), 0.15F)),
                    22, 410, wide, WHITE, false);
            // (TV GIRL's REMOTE EXECUTOR's: whether it is equipped, in the last hotbar slot.)
            if (item == PocketItem.REMOTE_EXECUTOR) {
                drawFitted(graphics, text(Component.translatable(KEY + (RemoteExecutor.data(player()).equipped() ? "executor.equipped" : "executor.equip"))),
                        22, 433, 590, GREY, false);
            }
            if (item == PocketItem.EMOTION_CHART) {
                drawFitted(graphics, text(Component.translatable(KEY + "emotion_chart.look")), 22, 433, 590, GREY, false);
            }
            // Snacks wait 5 s between bites, toys 5 s between uses, from the hand or from here.
            float cooldown = player().getCooldowns().getCooldownPercent(item.item(), 0);
            if (cooldown > 0) {
                String seconds = String.format(Locale.ROOT, "%.1f", cooldown * PocketUtil.cooldownTicks(item.category()) / 20F);
                drawRight(graphics, text(Component.translatable(KEY + "skills.wait", seconds)), 612, 357, GREY);
            }
            if (item == PocketItem.HALL_KEY) {
                drawKey(graphics);
            }
        }
    }

    /** The KEY itself, an error there as in the hall: breaking up over its description's right end, and out of its box. */
    private void drawKey(GuiGraphics graphics) {
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(546, 397, 200);
        float size = 152 / GlitchedKey.TALL;
        graphics.pose().scale(size, -size, size);
        GlitchedKey.draw(graphics.pose(), graphics.bufferSource(), 0, Util.getMillis(), 0);
        graphics.pose().popPose();
    }

    private List<PocketItem> pocketItems() {
        return PocketUtil.get(player()).items(PocketItem.Category.values()[pocketCategory]);
    }

    /** TV GIRL's REMOTE EXECUTOR used while equipped: UNEQUIP, in a window over the items. */
    private void drawExecutor(GuiGraphics graphics) {
        box(graphics, 290, 280, 330, 58);
        int y = 296;
        drawText(graphics, text(Component.translatable(KEY + "executor.unequip")), 340, y, WHITE);
        hand(graphics, 340 - HAND_W - 8, y + 1, true);
        hits.add(new Hit(290, y - 8, 620, y + 26, Focus.EXECUTOR, 0));
    }

    /** HECTOR used: what he tells OMORI (someone near, someone watching), each ON or OFF, in a window over the items. */
    private void drawHector(GuiGraphics graphics) {
        HectorSettings settings = player().getData(ModAttachments.HECTOR);
        box(graphics, 290, 246, 330, 92);
        String[] lines = {"near", "watching"};
        boolean[] on = {settings.near(), settings.watching()};
        for (int i = 0; i < lines.length; i++) {
            int y = 262 + i * 34;
            drawText(graphics, text(Component.translatable(KEY + "hector." + lines[i])), 340, y, WHITE);
            drawRight(graphics, text(Component.translatable(KEY + (on[i] ? "option.on" : "option.off"))), 604, y, on[i] ? WHITE : GREY);
            if (i == hectorIndex) {
                hand(graphics, 340 - HAND_W - 8, y + 1, true);
            }
            hits.add(new Hit(290, y - 8, 620, y + 26, Focus.HECTOR, i));
        }
    }

    /** SKILLS: the 4 slots (2 x 2) under the description of the skill the cursor is on, and the learned skills to pick. */
    private void drawSkills(GuiGraphics graphics) {
        drawCharacter(graphics);
        boolean inside = focus == Focus.SKILL_SLOTS || focus == Focus.SKILL_LIST;
        SkillData slots = SkillUtil.get(player());

        box(graphics, 166, 237, 464, 108);
        for (int slot = 0; slot < SkillData.SLOTS; slot++) {
            int x = 214 + (slot % 2) * 208, y = 258 + (slot / 2) * 40;
            Skill skill = slots.skill(slot);
            Component label = text(skill == null ? Component.literal("-----") : skill.displayName().copy());
            drawFitted(graphics, label, x, y, 170, !inside || slot == skillSlot ? WHITE : GREY, false);
            if (inside && slot == skillSlot) {
                hand(graphics, x - HAND_W - 6, y + 1, focus == Focus.SKILL_SLOTS);
            }
            hits.add(new Hit(x - 40, y - 8, x + 180, y + 26, Focus.SKILL_SLOTS, slot));
        }
        if (SkillUtil.learned(player()).isEmpty()) {
            drawText(graphics, text(Component.translatable(KEY + "skills.empty")), 190, 352, GREY);
        }

        Skill described = null;
        boolean removing = false;
        if (focus == Focus.SKILL_LIST) {
            List<Skill> entries = skillEntries();
            if (listIndex < entries.size()) {
                described = entries.get(listIndex);
                removing = described == null;
            }
            List<Component> labels = new ArrayList<>();
            for (Skill skill : entries) {
                labels.add(text(skill == null ? Component.translatable(KEY + "equip.remove") : skill.displayName().copy()));
            }
            drawReplaceList(graphics, labels, Focus.SKILL_LIST);
        } else if (focus == Focus.SKILL_SLOTS) {
            described = slots.skill(skillSlot);
        }
        if (inside) {
            box(graphics, 181, 67, 449, 166);
            if (removing) {
                drawText(graphics, text(Component.translatable(KEY + "skills.remove_description")), 193, 80, WHITE);
            } else if (described != null) {
                drawText(graphics, text(described.displayName().copy()), 193, 78, WHITE, 1.25F);
                drawFitted(graphics, text(described.description().copy()), 193, 112, 425, WHITE, false);
                drawText(graphics, text(Component.translatable(KEY + "skills.cost_line", described.juiceCost())), 193, 140, WHITE);
            }
        }
    }

    private void drawOptions(GuiGraphics graphics) {
        boolean inside = focus == Focus.OPTIONS;
        box(graphics, 10, 67, 620, 408);
        Option[] options = Option.values();
        for (int i = 0; i < options.length; i++) {
            Option option = options[i];
            int y = 90 + i * 34;
            boolean selected = inside && i == optionIndex;
            int color = !inside || selected ? WHITE : GREY;
            drawText(graphics, text(Component.translatable(KEY + "option." + option.name().toLowerCase())), 60, y, color);
            drawCentered(graphics, text(Component.literal(option.valueText())), 480, y, color);
            if (selected) {
                hand(graphics, 20, y + 1, true);
                if (!option.opens()) {
                    triangleLeft(graphics, 420, y + 2, 5, WHITE);
                    triangleRight(graphics, 536, y + 2, 5, WHITE);
                }
            }
            hits.add(new Hit(10, y - 8, 630, y + 24, Focus.OPTIONS, i));
        }
    }

    // ---------------------------------------------------------------- primitives

    /** OMORI's window: black with a white border. */
    static void box(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, WHITE);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, BLACK);
    }

    /** The stats window has a second, thin inner border. */
    private static void doubleBox(GuiGraphics graphics, int x, int y, int w, int h) {
        box(graphics, x, y, w, h);
        graphics.fill(x + 5, y + 5, x + w - 5, y + h - 5, WHITE);
        graphics.fill(x + 6, y + 6, x + w - 6, y + h - 6, BLACK);
    }

    static void hand(GuiGraphics graphics, float x, float y, boolean active) {
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.blit(active ? HAND : HAND_GREY, 0, 0, 0, 0, HAND_W, HAND_H, HAND_W, HAND_H);
        graphics.pose().popPose();
    }

    static MutableComponent text(MutableComponent component) {
        return component.withStyle(style -> style.withFont(OmoriFont.MENU_ID));
    }

    private int width(Component text) {
        return Math.round(font.width(text) * TEXT_SCALE);
    }

    private void drawText(GuiGraphics graphics, Component text, float x, float y, int color) {
        drawText(graphics, text, x, y, color, 1);
    }

    private void drawText(GuiGraphics graphics, Component text, float x, float y, int color, float size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(TEXT_SCALE * size, TEXT_SCALE * size, 1);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private void drawRight(GuiGraphics graphics, Component text, float right, float y, int color) {
        drawText(graphics, text, right - width(text), y, color);
    }

    private void drawCentered(GuiGraphics graphics, Component text, float center, float y, int color) {
        drawText(graphics, text, center - width(text) / 2F, y, color);
    }

    /** Centered on {@code x} (or starting there), shrunk if wider than {@code maxWidth}. */
    private void drawFitted(GuiGraphics graphics, Component text, float x, float y, float maxWidth, int color) {
        drawFitted(graphics, text, x, y, maxWidth, color, true);
    }

    private void drawFitted(GuiGraphics graphics, Component text, float x, float y, float maxWidth, int color, boolean centered) {
        float textWidth = width(text);
        float size = textWidth > maxWidth ? maxWidth / textWidth : 1;
        float left = centered ? x - textWidth * size / 2 : x;
        // Shrunk text stays vertically centered on its row.
        drawText(graphics, text, left, y + (1 - size) * 5, color, size);
    }

    private static void triangleRight(GuiGraphics graphics, int x, int y, int half, int color) {
        for (int i = 0; i < half; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + 2 * half - 1 - i, color);
        }
    }

    private static void triangleLeft(GuiGraphics graphics, int x, int y, int half, int color) {
        for (int i = 0; i < half; i++) {
            graphics.fill(x + half - 1 - i, y + i, x + half - i, y + 2 * half - 1 - i, color);
        }
    }

    private static void triangleUp(GuiGraphics graphics, int x, int y, int half, int color) {
        for (int i = 0; i < half; i++) {
            graphics.fill(x - i, y + i, x + i + 1, y + i + 1, color);
        }
    }

    private static void triangleDown(GuiGraphics graphics, int x, int y, int half, int color) {
        for (int i = 0; i < half; i++) {
            graphics.fill(x - i, y + half - 1 - i, x + i + 1, y + half - i, color);
        }
    }

    private static int lerpColor(int from, int to, float t) {
        int r = Math.round(Mth.lerp(t, (from >> 16) & 0xFF, (to >> 16) & 0xFF));
        int g = Math.round(Mth.lerp(t, (from >> 8) & 0xFF, (to >> 8) & 0xFF));
        int b = Math.round(Mth.lerp(t, from & 0xFF, to & 0xFF));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
