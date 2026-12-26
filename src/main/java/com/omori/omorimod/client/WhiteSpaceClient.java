package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.network.WhiteSpaceIntroPayload;
import com.omori.omorimod.network.ScenePayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.sounds.Music;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import javax.annotation.Nullable;

/**
 * WHITE SPACE on the client: its sky (WhiteSpaceEffects), its things' sprites, its music (OMORI's white_space, looping),
 * no rain, no shadows under anything, no coordinates in F3, and OMORI's intro once the player is there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class WhiteSpaceClient {

    /** Replaces any other music at once and plays again as soon as it ends. */
    public static final Music MUSIC = new Music(ModSounds.WHITE_SPACE_MUSIC, 0, 0, true);
    /** NEIGHBOR'S ROOM's (dw_neighbors_room). */
    public static final Music NEIGHBORS_MUSIC = new Music(ModSounds.NEIGHBORS_ROOM_MUSIC, 0, 0, true);

    /** The intro arrived (maybe while the world was still loading): shown as soon as nothing else is on screen. */
    @Nullable
    private static Boolean introPending;

    private WhiteSpaceClient() {
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(WhiteSpace.LEVEL.location(), new WhiteSpaceEffects());
        event.register(NeighborsRoom.LEVEL.location(), new NeighborsRoomEffects());
        WhiteSpaceIntroPayload.clientHandler = payload -> introPending = payload.first();
        ScenePayload.clientHandler = payload -> Minecraft.getInstance().setScreen(
                SceneScreen.of(payload.scene(), payload.canOpen(), payload.skippable()));
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(WhiteSpaceBlocks.OBJECT_ENTITY.get(), context -> new WhiteSpaceObjectRenderer());
        event.registerBlockEntityRenderer(WhiteSpaceBlocks.FLOOR_DRAWING_ENTITY.get(), context -> new FloorDrawingRenderer());
    }

    public static boolean inWhiteSpace() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && WhiteSpace.isIn(mc.level);
    }

    /**
     * WHITE SPACE's background is its fog (WhiteSpaceEffects draws no sky): its biome's white, which the game darkens
     * near the bottom of the world by the square of the eye's height over it times 1/32 in any main world that isn't
     * superflat (FogRenderer.setupColor, ClientLevelData.getClearColorScale; a superflat one: times 1, so never seen while
     * playing in one). Its floor is at the bottom, so in a normal world it came out black (the user's report of
     * 2026-12-15): the fog is set white again here, after that darkening (ClientHooks.getFogColor posts this event last).
     */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (inWhiteSpace()) {
            float white = 0xFC / 255F;   // its biome's fog_color, 0xFCFCFC
            event.setRed(white);
            event.setGreen(white);
            event.setBlue(white);
        }
    }

    /** In WHITE SPACE, NEIGHBOR'S ROOM, the Vast Forest or BLACK SPACE. */
    public static boolean inOmoriPlace() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && (WhiteSpace.isIn(mc.level) || NeighborsRoom.isIn(mc.level) || Headspace.isIn(mc.level)
                || com.omori.omorimod.blackspace.BlackSpace.anywhere(mc.level));
    }

    /** For tests: whether WHITE SPACE's music is still waiting for the arrival to be over. */
    public static boolean musicWaits() {
        return arrivalPending || WhiteSpaceIntroScreen.beforeArrival() || DefeatClient.taken();
    }

    /** Music in WHITE SPACE once its arrival is over (see onSelectMusic). */
    @javax.annotation.Nullable
    private static net.minecraft.world.level.Level musicLevel;
    private static boolean arrivalPending, sawIntro;
    private static int quietTicks;
    private static final int QUIET_TICKS = 40;

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && NeighborsRoom.isIn(mc.level)) {
            event.setMusic(NEIGHBORS_MUSIC);
            return;
        }
        if (inWhiteSpace() && mc.player != null) {
            // Just there (its loading screen too): no music until its arrival says so (OMORI's intro reaching WHITE SPACE,
            // or getting up after its STAB); a little while for anyone who gets no arrival.
            if (mc.level != musicLevel) {
                musicLevel = mc.level;
                arrivalPending = true;
                quietTicks = 0;
                sawIntro = false;
            }
            boolean intro = mc.screen instanceof WhiteSpaceIntroScreen, arriving = intro || DefeatClient.taken();
            sawIntro |= arriving;
            if (intro && !WhiteSpaceIntroScreen.beforeArrival() || !arriving && sawIntro) {
                // (Its intro reached WHITE SPACE or was skipped, or it is up again after its STAB.)
                arrivalPending = false;
            } else if (!intro && !DefeatClient.taken() && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)
                    && ++quietTicks > QUIET_TICKS) {
                arrivalPending = false;
            }
            // (Its chase: cut off, as BASIL's photo falling cuts it off in OMORI; its fight: its own, WhiteSpaceFightMusic.)
            event.setMusic(arrivalPending || WhiteSpaceIntroScreen.beforeArrival() || DefeatClient.taken() || WhiteSpaceChaseClient.running()
                    || WhiteSpaceFightMusic.ownsMusic() ? null : MUSIC);
        } else {
            musicLevel = null;
        }
    }

    /**
     * Nobody knows where they are in WHITE SPACE (or NEIGHBOR'S ROOM): F3 shows "?" for the position, block, chunk and targeted
     * block / fluid (creative players too).
     */
    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        if (!inOmoriPlace()) {
            return;
        }
        event.getLeft().replaceAll(line -> line.startsWith("XYZ:") ? "XYZ: ? / ? / ?"
                : line.startsWith("Block:") ? "Block: ? ? ? [? ? ?]"
                : line.startsWith("Chunk:") ? "Chunk: ? ? ? [? ? in r.?.?.mca]"
                : line);
        event.getRight().replaceAll(line -> line.contains("Targeted Block: ") || line.contains("Targeted Fluid: ")
                ? line.substring(0, line.indexOf(": ") + 2) + "?, ?, ?" : line);
    }

    /** "Sin sombras": no round shadow under anyone there. */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft.getInstance().getEntityRenderDispatcher().setRenderShadow(!inOmoriPlace());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!inWhiteSpace()) {
            return;
        }
        // The weather is shared with the overworld: never seen here.
        mc.level.setRainLevel(0);
        mc.level.setThunderLevel(0);
        // Straight over the loading screen, so the room isn't seen before the intro.
        if (introPending != null && mc.player != null && (mc.screen == null || mc.screen instanceof ReceivingLevelScreen)) {
            mc.setScreen(new WhiteSpaceIntroScreen(introPending));
            introPending = null;
        }
    }
}
