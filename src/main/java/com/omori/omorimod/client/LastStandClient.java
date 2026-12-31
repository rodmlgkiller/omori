package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.stranger.LastStandRenderer;
import com.omori.omorimod.mixin.client.CameraAccessor;
import com.omori.omorimod.network.StrangerLastPayload;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.stranger.LastScene;
import com.omori.omorimod.stranger.OmoriShell;
import com.omori.omorimod.stranger.StrangerLastStand;
import com.omori.omorimod.stranger.StrangerStain;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.util.TriState;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * This client's side of STRANGER's last stand (stranger/StrangerLastStand): when each part of it began (the world's own
 * ticks); the camera of its cutscene (its player's own eyes, turned up to where the ceiling breaks and down on their
 * knees, their keys nothing to them); its line; how much the red beyond the ceiling lights the room; OMORI's faces in its
 * portrait (EmotionPortraitLayer). What is seen in the world is client/stranger/LastStandRenderer's.
 *
 * <p>And of what follows (the user, 2026-12-31; its clock: stranger/LastScene): their eyes down onto all fours, then flat
 * on the floor, their head tilted, on STRANGER still; each thing of their HUD thrown about on its own ("se agiten
 * individualmente lo elementos de la gui como los corazones o la portrait de omori"); what they see breaking up
 * (client/stranger/LastGlitch) and darkening under their HUD to 60 %; STRANGER's eleven lines; black over all of it, four
 * numbers on it; and their eyes again: on the door it is being taken out by (client/stranger/LastSceneExit), as they get
 * up onto their knees; and up, once that is shut.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastStandClient {

    private static final ResourceLocation LINE_LAYER = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "last_stand_line");
    private static final ResourceLocation DARK_LAYER = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "last_stand_dark");
    private static final ResourceLocation BLACK_LAYER = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "last_stand_black");
    private static final Component LINE = Component.translatable("headspace.omori.story.stranger.duel.have_you");
    private static final Component NAME = Component.literal("STRANGER");
    /** Ticks its line stays up. */
    private static final int LINE_FOR = 44;
    /** The faces its portrait changes between as everything shakes (LastStandClient#face), every 2 ticks. */
    private static final int[] FACES = {1, 2, 0, 1, 2, 2, 0, 1, 1, 2, 0, 2};
    /** Its lines once it has them (stranger/LastScene#LINES). */
    private static final Component[] LINES = new Component[LastScene.LINES.length];

    static {
        for (int i = 0; i < LINES.length; i++) {
            LINES[i] = Component.translatable("headspace.omori.story.stranger.last." + (i + 1));
        }
    }

    /** How high their eyes are: on their knees, on all fours, flat on the floor (blocks under where they stand: 1.62). */
    private static final float KNELT_LOWER = 0.38F, FOURS_LOWER = 0.54F, LAIN_LOWER = 0.42F;
    /** Flat on the floor: how far over their head lies (degrees); and how long it takes to be upright again, from as they begin to get up. */
    private static final float TILT = 46, UPRIGHT = 26;
    /** How big the four numbers are on the black (GUI pixels a sprite pixel), and how far each newer one pushes the others up. */
    private static final float NUMBERS = 0.75F;
    private static final int NUMBERS_STACK = 34, NUMBERS_BOUNCE = 12;
    /** How long each is up before it fades (ms): long enough for the four to be seen together. */
    private static final int NUMBERS_UP = 1600;

    /**
     * The things of the HUD thrown about each on its own, as wholes (those of the game itself but what covers the whole
     * screen; these of the mod's): what is made of pieces has each of them thrown about besides (the hearts, OMORI's
     * portrait: OmoriStatusBars, EmotionPortraitLayer).
     */
    private static final Set<String> THROWN = Set.of("emotion_portrait", "heart_bar", "juice_bar", "exp_bar", "exp_level", "plain_hearts", "energy_bar",
            "frenzy_bar", "strike_bar", "now_playing", "follow_up_ready");
    private static final Set<String> NOT_THROWN = Set.of("camera_overlays", "sleep_overlay", "debug_overlay", "demo_overlay", "tab_list",
            "saving_indicator");

    /** STRANGER (its entity), and when (the world's tick) its attack, its look up and its cutscene began (-1: not). */
    private static int stranger = -1;
    private static long attackAt = -1, lookAt = -1, cutAt = -1;
    private static Vec3 center = Vec3.ZERO, crack = Vec3.ZERO, axis = new Vec3(0, 0, 1), min = Vec3.ZERO, max = Vec3.ZERO;
    /**
     * Hauled there as it fell (stranger/StrangerLastStand#hauled): where from, since when (the world's tick; -1: not), for
     * how many ticks it is pulled; whether its SOMETHING's tendrils have been put up over it there yet.
     */
    private static Vec3 hauledFrom = Vec3.ZERO;
    private static long hauledAt = -1;
    private static int haul;
    private static boolean sheltered;
    private static int[] players = {};
    /** Whom STRANGER speaks to (their entity; -1: not known); how the cutscene ends (stranger/LastScene). */
    private static int main = -1, steps = LastScene.STEPS_LEAST;
    private static float pace = 0.36F, stride = 1;
    /** The door OMORI's shell comes through: its foot's middle, the way it faces (degrees). */
    private static Vec3 door = Vec3.ZERO;
    private static float doorYaw;
    /** The door STRANGER is taken out by, at the end of its black's trail: its foot's middle. */
    private static Vec3 exit = Vec3.ZERO;
    /**
     * The black this scene leaves on the floor (NONE: none). Those it holds have it for good, from the server
     * (network/StrangerStainPayload); one who only looked on has this, until they leave the game.
     */
    private static StrangerStain leaves = StrangerStain.NONE;
    /** This client's player is in the cutscene. */
    private static boolean mine;
    /** Where it looked as the cutscene began; its camera mode before (null: not changed). */
    private static float yaw0, pitch0;
    private static double seenWith;
    private static boolean turned;
    @Nullable
    private static CameraType before;
    private static int typed;
    /** Which of its eleven lines is being written, and how much of it is. */
    private static int lineAt = -1, lineTyped;
    /** The room's own again (STRANGER taken): nothing of its last stand left to see in it. */
    private static boolean roomGone;
    /** This frame: how hard each thing of the HUD is thrown about; how far over the camera lies; whether a layer is being drawn thrown. */
    private static float thrown, roll;
    private static boolean thrownLayer;
    /** For tests: the last of its numbers drawn on the black, and how many layers were thrown about in the last frame. */
    private static int numbersDrawn, layersThrown, layersThrownNow;
    /** For tests: how many times a knife has been left out of a hand or a hotbar. */
    private static int knivesHidden, shellKnives;

    static {
        StrangerLastPayload.clientHandler = LastStandClient::receive;
    }

    private LastStandClient() {
    }

    // ---------------------------------------------------------------- where it is

    public static int stranger() {
        return stranger;
    }

    public static Vec3 center() {
        return center;
    }

    /** The middle of where the ceiling breaks, over it. */
    public static Vec3 crack() {
        return crack;
    }

    /** The way that break is long (level). */
    public static Vec3 axis() {
        return axis;
    }

    /** The world's tick its cutscene began at (-1: none). */
    public static long cutAt() {
        return cutAt;
    }

    public static Vec3 min() {
        return min;
    }

    public static Vec3 max() {
        return max;
    }

    public static int[] players() {
        return players;
    }

    /** Whom STRANGER speaks to (their entity; -1: not known). */
    public static int main() {
        return main;
    }

    /** How many steps OMORI's shell takes back to whom it was; how long its paces to STRANGER's side and those strides are (blocks). */
    public static int steps() {
        return steps;
    }

    public static float pace() {
        return pace;
    }

    public static float stride() {
        return stride;
    }

    /** The world's tick its attack began at (-1: none; none again once STRANGER is taken): the seed of what it throws about. */
    public static long attackAt() {
        return attackAt;
    }

    /** Ticks since its attack began (-1: none). */
    public static float attackAge(float partial) {
        return age(attackAt, partial);
    }

    /** Ticks since its cutscene began (-1: none). */
    public static float cutAge(float partial) {
        return age(cutAt, partial);
    }

    /** Ticks since it fell to be hauled to its place (-1: it was not), and for how many of them it is pulled; where from. */
    public static float haulAge(float partial) {
        return haul <= 0 ? -1 : age(hauledAt, partial);
    }

    public static int haul() {
        return haul;
    }

    public static Vec3 hauledFrom() {
        return hauledFrom;
    }

    private static float age(long since, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (since < 0 || mc.level == null) {
            return -1;
        }
        return Math.max(0, mc.level.getGameTime() - since + partial);
    }

    /** Whether this client's player is held in its cutscene now. */
    public static boolean locked() {
        float t = cutAge(0);
        return mine && t >= 0 && t < LastScene.ends(steps);
    }

    /**
     * Whether what its cutscene does to their eyes is to be drawn now (the dark, the black, what is seen breaking up,
     * their HUD thrown about): this client's player held, and looked out of through their own eyes (not through another's,
     * as one watching does).
     */
    public static boolean ownEyes() {
        Minecraft mc = Minecraft.getInstance();
        return mine && cutAt >= 0 && mc.player != null && mc.getCameraEntity() == mc.player;
    }

    /** Whether this client looks on at its cutscene, its eyes not those of one it holds (or not looked out of now). */
    public static boolean onlooks() {
        return cutAt >= 0 && !ownEyes();
    }

    /** The door STRANGER is taken out by: its foot's middle. */
    public static Vec3 exit() {
        return exit;
    }

    /** The way that door faces: back along that trail (degrees). */
    public static float exitYaw() {
        return leaves.yaw() + 180;
    }

    /**
     * Where on the floor STRANGER is at that tick, from its last line on: where it was stabbed, and hauled from there to
     * that door by the RED HANDS (at the last, before its doorway: only a leg of it is left out of it).
     */
    public static Vec3 taken(float t) {
        return new Vec3(leaves.x(), leaves.y(), leaves.z()).lerp(exit.add(Vec3.directionFromRotation(0, exitYaw()).scale(0.3)), LastScene.dragged(t, steps));
    }

    /** The black this scene leaves on the floor, or left (NONE: none). */
    public static StrangerStain leaves() {
        return leaves;
    }

    /** Whether that one is among those its cutscene holds. */
    public static boolean holds(int entity) {
        if (cutAt < 0) {
            return false;
        }
        for (int id : players) {
            if (id == entity) {
                return true;
            }
        }
        return false;
    }

    /** OMORI's face in its portrait now: 0 AFRAID, 1 SUNNY's AFRAID, 2 SUNNY's STRESSED OUT, -1 as ever. */
    public static int face() {
        float t = cutAge(0);
        if (!mine || t < StrangerLastStand.AFRAID || t >= LastScene.meets(steps)) {
            return -1;
        }
        if (t < StrangerLastStand.SHAKES) {
            return 0;
        }
        return FACES[(int) ((t - StrangerLastStand.SHAKES) / 2) % FACES.length];
    }

    /** How flat on the floor those it holds are now (0 to 1; none again as they get up). */
    public static float lain(float partial) {
        float t = cutAge(partial);
        return t < 0 ? 0 : LastScene.lain(t) * (1 - FollowUpMotion.ease((t - LastScene.rises(steps)) / UPRIGHT));
    }

    /**
     * How high over their feet the eyes of one it holds are now (on their knees, on all fours, flat, getting up); -1 for
     * anyone else, or with none held.
     */
    public static float eyesOf(Entity entity, float partial) {
        float t = cutAge(partial);
        if (t < 0 || !holds(entity.getId())) {
            return -1;
        }
        return eyes(t, entity.getEyeHeight());
    }

    private static float eyes(float t, float standing) {
        int rises = LastScene.rises(steps);
        float knelt = standing - KNELT_LOWER, fours = knelt - FOURS_LOWER, flat = fours - LAIN_LOWER;
        if (t >= rises) {
            // (Up again: onto their hands and knees, onto their knees, there for a while; onto their feet.)
            float up = t - rises;
            return up < LastScene.UP_FOURS ? Mth.lerp(FollowUpMotion.ease(up / LastScene.UP_FOURS), flat, fours)
                    : up < LastScene.UP_KNEES ? Mth.lerp(FollowUpMotion.ease((up - LastScene.UP_FOURS) / (LastScene.UP_KNEES - LastScene.UP_FOURS)), fours, knelt)
                    : Mth.lerp(FollowUpMotion.ease((up - LastScene.UP_KNEES - LastScene.WATCHES) / LastScene.UP_FEET), knelt, standing);
        }
        return standing - KNELT_LOWER * LastScene.knelt(t) - FOURS_LOWER * LastScene.onFours(t) - LAIN_LOWER * LastScene.lain(t);
    }

    /**
     * What OMORI's shell is drawn into as it comes through its door (LivingEntityRendererMixin, by DefeatClient.throughDoor):
     * buffers that leave out what of it is still behind its doorway (client/CutBuffers), so that it is seen coming out of
     * it as out of a hole in the air, from wherever one looks; null for anyone else, or once it is out.
     */
    @Nullable
    public static net.minecraft.client.renderer.MultiBufferSource throughDoor(Entity entity, float partial,
                                                                              net.minecraft.client.renderer.MultiBufferSource buffers) {
        if (cutAt < 0 || !(entity instanceof AbstractClientPlayer player) || !OmoriShell.is(player.getUUID()) || buffers instanceof CutBuffers) {
            return null;
        }
        float t = cutAge(partial);
        if (t >= LastScene.WALKS + 2 * LastScene.PACE) {
            return null;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return new CutBuffers(buffers, door.subtract(camera), Vec3.directionFromRotation(0, doorYaw));
    }

    /**
     * Its shell's skin: that of whom it was the OMORI of, as their OMORI has it (client/AvatarSkins), full of holes; with
     * that one not known here, its own.
     */
    public static net.minecraft.client.resources.PlayerSkin shellSkin(AbstractClientPlayer shell, net.minecraft.client.resources.PlayerSkin own) {
        Minecraft mc = Minecraft.getInstance();
        Entity whose = mc.level == null || main < 0 ? null : mc.level.getEntity(main);
        net.minecraft.client.resources.PlayerSkin skin = whose instanceof AbstractClientPlayer player && !OmoriShell.is(player.getUUID())
                ? AvatarSkins.of(player, player.getSkin()) : AvatarSkins.of(shell, own);
        return AvatarSkins.holed(skin);
    }

    /**
     * Whether that knife is not to be seen with that one now: one the cutscene holds, while they are seen as of no OMORI
     * class (the user, 2026-12-31: "cuando el jugador deja de "ser omori" en el contexto de la escena tambien desaparece su
     * cuchillo haz que desaparezca y reaparezca seguna alternan en la escena"): gone from their hand and from their hotbar
     * each time they are themselves, back each time they are OMORI; gone for good from the RED HAND's touch (OMORI's shell
     * comes through its door with it), and theirs again as they are OMORI again.
     */
    public static boolean knifeGone(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack stack) {
        boolean gone = knifeHidden(entity, stack);
        if (gone) {
            knivesHidden++;
        }
        return gone;
    }

    /** For tests: OMORI's shell's knife handed to be drawn in its hand, once more. */
    public static void shellKnife(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack stack) {
        if (com.omori.omorimod.stranger.OmoriShell.is(entity.getUUID()) && com.omori.omorimod.item.KnifeRules.isKnife(stack)) {
            shellKnives++;
        }
    }

    /** The same, asked by nothing that draws it. */
    public static boolean knifeHidden(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack stack) {
        return cutAt >= 0 && !stack.isEmpty() && entity instanceof net.minecraft.world.entity.player.Player player && holds(player.getId())
                && com.omori.omorimod.item.KnifeRules.isKnife(stack)
                && com.omori.omorimod.classes.ClassUtil.hasClass(player, com.omori.omorimod.classes.OmoriClassRules.OMORI)
                && com.omori.omorimod.classes.OmoriUnmask.plain(player);
    }

    /** The door OMORI's shell comes through: its foot's middle, and the way it faces (degrees). */
    public static Vec3 door() {
        return door;
    }

    public static float doorYaw() {
        return doorYaw;
    }

    // ---------------------------------------------------------------- told

    private static void receive(StrangerLastPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (p.kind() == StrangerLastPayload.END) {
            over();
            return;
        }
        if (p.kind() == StrangerLastPayload.HIT) {
            LastStandRenderer.struck(p.other(), p.at());
            return;
        }
        if (p.kind() == StrangerLastPayload.ATTACK) {
            over();
            leaves = StrangerStain.NONE;
        }
        stranger = p.stranger();
        center = p.center();
        crack = p.crack();
        axis = p.axis().lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : p.axis();
        min = p.min();
        max = p.max();
        hauledFrom = p.from();
        hauledAt = p.hauledAt();
        haul = p.hauledAt() < 0 ? 0 : p.haul();
        switch (p.kind()) {
            case StrangerLastPayload.ATTACK -> {
                attackAt = p.at();
                sheltered = false;
                if (haul > 0) {
                    StrangerDuelClient.lastHauled(p.stranger());
                }
            }
            case StrangerLastPayload.LOOK -> {
                lookAt = p.at();
                typed = 0;
                StrangerDuelClient.lastLooks(p.stranger(), p.other());
            }
            case StrangerLastPayload.CUTSCENE -> {
                if (cutAt != p.at()) {
                    turned = false;
                    lineAt = -1;
                    numbersDrawn = 0;
                }
                cutAt = p.at();
                players = p.players();
                steps = Mth.clamp(p.steps(), LastScene.STEPS_LEAST, LastScene.STEPS_MOST);
                pace = p.pace();
                stride = p.stride();
                door = p.door();
                doorYaw = p.doorYaw();
                exit = p.exit();
                leaves = p.stain();
                if (p.other() >= 0) {
                    main = p.other();
                }
                mine = false;
                for (int id : players) {
                    mine |= mc.player != null && id == mc.player.getId();
                }
                if (mine && mc.screen != null && !(mc.screen instanceof ChatScreen) && !(mc.screen instanceof PauseScreen)) {
                    mc.setScreen(null);
                }
            }
            default -> {
            }
        }
    }

    private static void over() {
        Minecraft mc = Minecraft.getInstance();
        if (cutAt >= 0 && (mine || cutAge(0) < LastScene.TAKEN)) {
            // (One it held has their own; and one cut short leaves nothing.)
            leaves = StrangerStain.NONE;
        }
        if (stranger >= 0) {
            StrangerDuelClient.lastOver(stranger, players);
            com.omori.omorimod.client.stranger.LashRenderer.clear(stranger);
        }
        stranger = -1;
        attackAt = lookAt = cutAt = -1;
        hauledAt = -1;
        haul = 0;
        sheltered = false;
        players = new int[0];
        main = -1;
        mine = turned = roomGone = false;
        lineAt = -1;
        thrown = roll = 0;
        ownView(mc, false);
        LastStandRenderer.clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        over();
        leaves = StrangerStain.NONE;
        com.omori.omorimod.network.StrangerStainPayload.clientClear();
    }

    // ---------------------------------------------------------------- each tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (locked()) {
            // (Nothing to it now: no inventory, no hotbar.)
            while (mc.options.keyInventory.consumeClick()) {
            }
            for (var key : mc.options.keyHotbarSlots) {
                while (key.consumeClick()) {
                }
            }
            while (mc.options.keyDrop.consumeClick()) {
            }
        }
        float t = cutAge(0), hauled = haulAge(0);
        if (hauled >= 0 && attackAt >= 0 && mc.level.getEntity(stranger) instanceof net.minecraft.world.entity.LivingEntity one) {
            float pulled = hauled - StrangerLastStand.HAUL_FALLS;
            if (pulled >= -2 && pulled <= haul + StrangerLastStand.HAUL_RISES) {
                // (Its body the way it is turned, at once: along its way as it is pulled, not left behind by its turning.)
                one.yBodyRot = one.yHeadRot = one.getYRot();
                one.yBodyRotO = one.yHeadRotO = one.yRotO;
            }
            if (!sheltered && pulled >= haul + 1) {
                // (There: its SOMETHING's tendrils up over it, as at its LITTLE ONES', while it pushes itself up.)
                sheltered = true;
                com.omori.omorimod.client.stranger.LashRenderer.shelter(stranger);
            }
        }
        if (t >= StrangerLastStand.KNEEL && t < LastScene.ends(steps)) {
            // (Their bodies by the scene's own clock, from their knees to getting up: StrangerDuelClient, LastSceneMotion.)
            for (int id : players) {
                StrangerDuelClient.lastHeld(id);
            }
        }
        if (t >= LastScene.SHELL - 2) {
            for (AbstractClientPlayer player : mc.level.players()) {
                if (OmoriShell.is(player.getUUID())) {
                    StrangerDuelClient.lastShell(player.getId());
                    // (Its body the way it is turned, at once: not left behind by its head as it turns on the spot.)
                    player.yBodyRot = player.yHeadRot = player.getYRot();
                    player.yBodyRotO = player.yHeadRotO = player.yRotO;
                }
            }
        }
        if (t >= LastScene.TAKEN + 1 && !roomGone) {
            // (STRANGER taken, and all of its with it: the room its own again under the black.)
            roomGone = true;
            attackAt = -1;
            if (stranger >= 0) {
                com.omori.omorimod.client.stranger.LashRenderer.clear(stranger);
            }
            LastStandRenderer.clear();
        }
        if (t >= 0 && mc.player.position().distanceTo(center) < 40) {
            // (The ceiling giving, harder each time; and breaking.)
            for (int k = 0; k < StrangerLastStand.CRACKING.length; k++) {
                if ((int) t == StrangerLastStand.CRACKING[k]) {
                    CameraShake.shake(170, 45, 0.45F + 0.13F * k, true);
                }
            }
            if ((int) t == StrangerLastStand.SHATTER) {
                CameraShake.shake(800, 60, 3.4F, true);
            }
        }
        if (mine && t >= 0) {
            // (Each thing done to them; the RED HAND on their back; down onto the floor.)
            for (int at : LastScene.HURTS) {
                if ((int) t == at) {
                    CameraShake.shake(220, 55, at == LastScene.TOUCH ? 2.6F : 1.1F, true);
                }
            }
            if ((int) t == LastScene.SINKS + 11) {
                CameraShake.shake(260, 40, 1.3F, true);
            }
            if ((int) t == LastScene.lifts(steps) + LastScene.EXIT_SHUT) {
                // (That door, shut.)
                CameraShake.shake(200, 40, 0.7F, true);
            }
        }
        float a = attackAge(0);
        if (a >= StrangerLastStand.THIRD && a < StrangerLastStand.ENDS && (int) (a - StrangerLastStand.THIRD) % 9 == 0
                && mc.player.position().distanceTo(center) < 34) {
            float on = (a - StrangerLastStand.THIRD) / (StrangerLastStand.ENDS - StrangerLastStand.THIRD);
            CameraShake.shake(620, 80, 1.4F + 1.1F * on, true);
        }
    }

    // ---------------------------------------------------------------- the camera

    /**
     * Its cutscene's eyes: turned up to where the ceiling breaks, down on its knees; onto all fours and to STRANGER;
     * flat on the floor, their head over to a side, on it still; and up again.
     */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        handAsItIs();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float t = cutAge(partial);
        roll = 0;
        if (me == null || !mine || t < 0 || t >= LastScene.ends(steps) || mc.getCameraEntity() != me) {
            ownView(mc, false);
            return;
        }
        ownView(mc, true);
        if (!turned) {
            turned = true;
            yaw0 = me.getYRot();
            pitch0 = me.getXRot();
        }
        float eye = eyes(t, me.getEyeHeight());
        for (float[] thud : new float[][]{{StrangerLastStand.KNEEL + 9, 0.09F}, {LastScene.FOURS + 7, 0.07F}, {LastScene.SINKS + 10, 0.05F}}) {
            float into = (t - thud[0]) / 7;
            if (into > 0 && into < 1) {
                eye -= thud[1] * Mth.sin(Mth.PI * into);
            }
        }
        CameraAccessor camera = (CameraAccessor) mc.gameRenderer.getMainCamera();
        camera.omori$setEyeHeight(eye);
        camera.omori$setEyeHeightOld(eye);

        Vec3 from = me.getPosition(partial).add(0, eye, 0);
        float[] up = looks(crack.subtract(from));
        float k = FollowUpMotion.ease(t / 24F);
        float yaw = yaw0 + Mth.wrapDegrees(up[0] - yaw0) * k, pitch = Mth.lerp(k, pitch0, up[1]);
        // (Onto their hands: down to STRANGER, and on it from then; where it was, once it is gone.)
        float back = FollowUpMotion.ease((t - LastScene.FOURS) / 14F);
        if (back > 0) {
            float[] down = looks(center.add(0, 0.75, 0).subtract(from));
            yaw += Mth.wrapDegrees(down[0] - yaw) * back;
            pitch = Mth.lerp(back, pitch, down[1]);
        }
        // (In the black, to where it is being taken: that is what they see as it lifts. Their head alone turns there, as
        // far as it can; the rest of them comes round as they stand up.)
        float body = yaw, away = FollowUpMotion.ease((t - LastScene.TAKEN) / 12F);
        if (away > 0) {
            float[] there = looks(exit.add(0, 0.7, 0).subtract(from));
            yaw += Mth.wrapDegrees(there[0] - yaw) * away;
            pitch = Mth.lerp(away, pitch, there[1]);
            float off = Mth.wrapDegrees(yaw - body), round = FollowUpMotion.ease((t - LastScene.ends(steps) + LastScene.UP_FEET + 4) / LastScene.UP_FEET);
            body = Mth.lerp(round, yaw - Mth.clamp(off, -50, 50), yaw);
        }
        // (The light on it: trembling; hardly, once they lie.)
        float shake = FollowUpMotion.ease((t - StrangerLastStand.LIGHT - 8) / 10F) * (1 - 0.85F * FollowUpMotion.ease((t - LastScene.LAIN) / 24F))
                * (1 - LastScene.blackness(t, steps));
        body += 0.45F * shake * Mth.sin(t * 2.1F);
        yaw += 0.45F * shake * Mth.sin(t * 2.1F);
        pitch += 0.4F * shake * Mth.sin(t * 2.7F + 1);
        pitch = Mth.clamp(pitch, -89, 89);
        roll = TILT * lain(partial) + 1.6F * shake * Mth.sin(t * 1.7F + 2) * LastScene.onFours(t);
        me.setYRot(yaw);
        me.setXRot(pitch);
        me.yRotO = yaw;
        me.xRotO = pitch;
        me.yHeadRot = me.yHeadRotO = yaw;
        me.yBodyRot = me.yBodyRotO = body;
    }

    /** Their head over to a side as they lie. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAngles(ViewportEvent.ComputeCameraAngles event) {
        if (roll != 0 && locked()) {
            event.setRoll(event.getRoll() + roll);
        }
    }

    /** The game's yaw and pitch looking along {@code way}. */
    private static float[] looks(Vec3 way) {
        return new float[]{(float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)))};
    }

    /** Seen from its own eyes (not third person) while the cutscene holds it. */
    private static void ownView(Minecraft mc, boolean on) {
        if (on && before == null && mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (!on && before != null) {
            mc.options.setCameraType(before);
            before = null;
        }
    }

    /**
     * What they see with (degrees of field of view), whatever theirs is: as the black lifts, STRANGER's black, its trail
     * and the door at the end of it; and closer and closer on that door as it shuts on its leg. Ticks from the black's
     * lifting between which it closes in.
     */
    private static final float WATCHED = 43, WATCHED_ON = 28;
    private static final int CLOSES_FROM = 16, CLOSES_TO = 50;

    /**
     * Their field of view, {@code own} by their options: narrower, all of them on that door and on what is left out of it,
     * from before the black lifts until they get to their feet (some 8 blocks from them: a leg hardly to be made out).
     */
    private static double narrowed(float t, double own) {
        float s = t - LastScene.lifts(steps), wide = FollowUpMotion.ease((s - LastScene.EXIT_SHUT - 4) / 26F);
        return s < -4 ? own : Mth.lerp(wide, Math.min(own, Mth.lerp(FollowUpMotion.ease((s - CLOSES_FROM) / (CLOSES_TO - CLOSES_FROM)), WATCHED, WATCHED_ON)), own);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov() && locked() && ownEyes()) {
            event.setFOV(narrowed(cutAge((float) event.getPartialTick()), event.getFOV()));
            seenWith = event.getFOV();
        }
    }

    /** Nothing in the middle of their eyes in its cutscene (it is on STRANGER, and on that door)... */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCrosshair(RenderGuiLayerEvent.Pre event) {
        if (locked() && event.getName().equals(VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

    /** ...nor anyone's name over them. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onNameTag(RenderNameTagEvent event) {
        if (locked()) {
            event.setCanRender(TriState.FALSE);
        }
    }

    // ---------------------------------------------------------------- its keys and hands

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(InputEvent.InteractionKeyMappingTriggered event) {
        if (locked()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Nothing else in their hand by the wheel, as by no key of their hotbar's. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (locked()) {
            event.setCanceled(true);
        }
    }

    /** No hands in its cutscene; and, after it, their own in the room's red (what is drawn of the level has it already). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHand(RenderHandEvent event) {
        if (locked()) {
            event.setCanceled(true);
            return;
        }
        float light = light(event.getPartialTick());
        if (light > 0.01F && !handReddened) {
            handReddened = true;
            float[] now = RenderSystem.getShaderColor();
            RenderSystem.setShaderColor(now[0], now[1] * (1 - LastStandRenderer.LIGHT_CUT_GREEN * light),
                    now[2] * (1 - LastStandRenderer.LIGHT_CUT_BLUE * light), now[3]);
        }
    }

    /** Whether the hands of this frame have been made red (from then to the screen's own things). */
    private static boolean handReddened;

    private static void handAsItIs() {
        if (handReddened) {
            handReddened = false;
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    // ---------------------------------------------------------------- the screen

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(DARK_LAYER, LastStandClient::renderDark);
        event.registerAboveAll(LINE_LAYER, LastStandClient::renderLine);
        event.registerAboveAll(BLACK_LAYER, LastStandClient::renderBlack);
    }

    /**
     * How much the red beyond the broken ceiling lights the room, for whoever looks from here (0 to 1): on as it breaks,
     * all over alike (client/stranger/LastStandRenderer lays it over the level); none far from the room, nor once
     * STRANGER is taken.
     */
    public static float light(float partial) {
        float t = cutAge(partial);
        if (t < StrangerLastStand.LIGHT || attackAt < 0) {
            return 0;
        }
        return FollowUpMotion.ease((t - StrangerLastStand.LIGHT) / 4F) * near();
    }

    /** The white of the ceiling breaking, for a moment (0 to 1). */
    public static float burst(float partial) {
        float since = cutAge(partial) - StrangerLastStand.SHATTER;
        return cutAt < 0 || since < 0 || since >= 9 ? 0 : (1 - since / 9F) * (1 - since / 9F) * near();
    }

    /** How broken up what this client's player sees is now (0 to 1): client/stranger/LastGlitch. */
    public static float glitch(float partial) {
        float t = cutAge(partial);
        return mine && t >= 0 ? LastScene.glitch(t) : 0;
    }

    /** How dark the world is under their HUD (0 to 1), and how much black there is over all of it. */
    public static float dark(float partial) {
        float t = cutAge(partial);
        return mine && t >= 0 && t < LastScene.BLACK ? LastScene.dark(t, steps) : 0;
    }

    public static float blackness(float partial) {
        float t = cutAge(partial);
        return mine && t >= 0 ? LastScene.blackness(t, steps) : 0;
    }

    /** How much in the room the camera is (1: in it or by it; 0: far from it). */
    private static float near() {
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = Math.max(0, Math.max(min.x - eye.x, eye.x - max.x)), dy = Math.max(0, Math.max(min.y - eye.y, eye.y - max.y));
        double dz = Math.max(0, Math.max(min.z - eye.z, eye.z - max.z));
        return 1 - FollowUpMotion.ease((float) ((Math.sqrt(dx * dx + dy * dy + dz * dz) - 6) / 14));
    }

    /** The world darker and darker under their HUD ("se oscurece mas la pantalla del jugador hasta llegar a un 60%"). */
    private static void renderDark(GuiGraphics graphics, DeltaTracker delta) {
        float dark = dark(delta.getGameTimeDeltaPartialTick(false));
        if (dark > 0.003F && ownEyes()) {
            graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(dark * 255) << 24);
        }
    }

    private static void renderLine(GuiGraphics graphics, DeltaTracker delta) {
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (Minecraft.getInstance().options.hideGui) {
            return;
        }
        float since = age(lookAt, partial);
        if (since >= 0 && since < LINE_FOR) {
            int length = LINE.getString().length();
            int now = Math.min(length, Math.max(typed, (int) ((since - 2) * 0.8F)));
            if (now > typed && now % 2 == 0) {
                OmoriMessageBox.letterSound();
            }
            typed = Math.max(typed, now);
            box(graphics, LINE, typed, Math.min(1, Math.min(since / 4F, (LINE_FOR - since) / 4F)));
            return;
        }
        // Its eleven lines, one after the other, its box left up between them.
        float t = cutAge(partial);
        int index = t < 0 ? -1 : LastScene.line(t);
        if (index < 0 || !mine && near() < 0.5F) {
            return;
        }
        LastScene.Line line = LastScene.LINES[index];
        int length = LINES[index].getString().length();
        int now = LastScene.typed(line, length, t - line.from());
        if (index != lineAt) {
            lineAt = index;
            lineTyped = 0;
        }
        if (now > lineTyped) {
            // (A sound to every other letter; to each of those that come slowly.)
            if (now % 2 == 0 || now > length - line.slow()) {
                OmoriMessageBox.letterSound();
            }
            lineTyped = now;
        }
        box(graphics, LINES[index], lineTyped, Math.min(1, Math.min((t - LastScene.SPEAKS) / 4F, (LastScene.BLACK - t) / 3F)));
    }

    private static void box(GuiGraphics graphics, Component line, int letters, float alpha) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        OmoriMessageBox.toBox(graphics, true);
        OmoriMessageBox.draw(graphics, NAME, line, letters, Math.max(0, alpha));
        pose.popPose();
    }

    /**
     * Black over all of it, their HUD too ("se pone la pantalla en negro"), and on it four numbers over where STRANGER
     * was ("se ven 4 props de daño critico"), as its props come: up with a jump, a moment, and gone, the older pushed up
     * by the newer.
     */
    private static void renderBlack(GuiGraphics graphics, DeltaTracker delta) {
        float partial = delta.getGameTimeDeltaPartialTick(false);
        float black = blackness(partial);
        if (black <= 0.003F || !ownEyes()) {
            return;
        }
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 400);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), Math.round(black * 255) << 24);
        pose.translate(graphics.guiWidth() / 2F, graphics.guiHeight() * 0.46F, 1);
        pose.scale(NUMBERS, NUMBERS, 1);
        numbersDrawn = Math.max(numbersDrawn, numbers(SpriteSink.gui(graphics), cutAge(partial), black));
        pose.popPose();
    }

    /**
     * Those four numbers in the world, on the black square that covers the same from one who looks on
     * (client/stranger/LastSceneCensor): {@code pose} at the bottom of the newest's middle, facing the camera with y down, a
     * unit a sprite's pixel. How many of them have come.
     */
    public static int numbersAt(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, float t) {
        return numbers(SpriteSink.world(pose.last().pose(), buffers), t, 1);
    }

    private static int numbers(SpriteSink sink, float t, float black) {
        int newer = 0, drawn = 0;
        for (int k = LastScene.STABS.length - 1; k >= 0; k--) {
            float age = (t - LastScene.STABS[k]) * 50;
            if (age < 0) {
                continue;
            }
            float alpha = age < NUMBERS_UP ? 1 : 1 - (age - NUMBERS_UP) / 300F;
            if (alpha >= 0.05F) {
                float jump = age >= 400 ? 0 : 4 * NUMBERS_BOUNCE * (age / 400F) * (1 - age / 400F);
                sink.alpha(alpha * black);
                OmoriSprites.drawPopup(sink, Popup.HP_CRITICAL, LastScene.STAB_DAMAGE[k], 0, -Math.round(jump) - newer * NUMBERS_STACK);
                drawn = Math.max(drawn, k + 1);
            }
            newer++;
        }
        sink.alpha(1);
        return drawn;
    }

    // ---------------------------------------------------------------- their HUD, each thing of it on its own

    /** How far that thing of the HUD is thrown now (GUI pixels: across, down): each its own way, another every 30 ms or so. */
    public static float[] jolt(int thing) {
        if (thrown <= 0) {
            return STILL;
        }
        long h = (Util.getMillis() / 30) * 0x9E3779B97F4A7C15L ^ thing * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return new float[]{((h & 0xFFFF) / 32767.5F - 1) * thrown, ((h >>> 16 & 0xFFFF) / 32767.5F - 1) * thrown};
    }

    private static final float[] STILL = {0, 0};

    /** That thing of the HUD drawn thrown about (until {@link #settled}), {@code unit} of its own pixels a GUI pixel. */
    public static void thrown(PoseStack pose, int thing, float unit) {
        float[] by = jolt(thing);
        pose.pushPose();
        pose.translate(by[0] * unit, by[1] * unit, 0);
    }

    public static void settled(PoseStack pose) {
        pose.popPose();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGuiPre(RenderGuiEvent.Pre event) {
        handAsItIs();
        float t = cutAge(0);
        thrown = t >= 0 && ownEyes() ? LastScene.shake(t) : 0;
        thrownLayer = false;
        layersThrown = layersThrownNow;
        layersThrownNow = 0;
    }

    /** Each layer of the HUD as a whole, its own way (the last to be asked: one that draws nothing is left be). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        if (thrownLayer) {
            // (A layer whose end was never told: its throw taken back here.)
            thrownLayer = false;
            event.getGuiGraphics().pose().popPose();
        }
        ResourceLocation name = event.getName();
        if (thrown <= 0 || !(name.getNamespace().equals("minecraft") ? !NOT_THROWN.contains(name.getPath())
                : name.getNamespace().equals(OmoriMod.MOD_ID) && THROWN.contains(name.getPath()))) {
            return;
        }
        float[] by = jolt(name.hashCode());
        event.getGuiGraphics().pose().pushPose();
        event.getGuiGraphics().pose().translate(by[0] * 0.7F, by[1] * 0.7F, 0);
        thrownLayer = true;
        layersThrownNow++;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLayerPost(RenderGuiLayerEvent.Post event) {
        if (thrownLayer) {
            thrownLayer = false;
            event.getGuiGraphics().pose().popPose();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onGuiPost(RenderGuiEvent.Post event) {
        if (thrownLayer) {
            thrownLayer = false;
            event.getGuiGraphics().pose().popPose();
        }
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: the field of view it was last seen with in its cutscene (degrees). */
    public static double seenWithForTests() {
        return seenWith;
    }

    /**
     * For tests: how hard each thing of the HUD is thrown about now; how much the red lights the room; how dark the world
     * is under the HUD; how much black is over all of it; how broken up it is; how far over the camera lies (degrees).
     */
    public static float[] screenForTests() {
        float t = cutAge(0);
        return new float[]{mine && t >= 0 ? LastScene.shake(t) : 0, light(0), dark(0), blackness(0), glitch(0), roll};
    }

    /** For tests: which of its eleven lines is up (-1: none) and how many of its letters are written. */
    public static int[] lineForTests() {
        float t = cutAge(0);
        int index = t < 0 ? -1 : LastScene.line(t);
        return new int[]{index, index >= 0 && index == lineAt ? lineTyped : 0};
    }

    /**
     * For tests: how many of its four numbers have been drawn on the black; how many layers of the HUD were thrown about
     * last frame; how many times a knife has been left out of a hand or a hotbar so far.
     */
    public static int[] drawnForTests() {
        return new int[]{numbersDrawn, layersThrown, knivesHidden, shellKnives};
    }
}
