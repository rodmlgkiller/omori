package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.network.WhiteSpaceIntroPayload;
import com.omori.omorimod.network.WhiteSpaceScenePayload;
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
        WhiteSpaceScenePayload.clientHandler = payload -> Minecraft.getInstance().setScreen(
                new WhiteSpaceSceneScreen(payload.scene(), payload.canOpen()));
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

    /** In WHITE SPACE, NEIGHBOR'S ROOM or the Vast Forest. */
    public static boolean inOmoriPlace() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && (WhiteSpace.isIn(mc.level) || NeighborsRoom.isIn(mc.level) || Headspace.isIn(mc.level));
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && NeighborsRoom.isIn(mc.level)) {
            event.setMusic(NEIGHBORS_MUSIC);
            return;
        }
        if (inWhiteSpace() && Minecraft.getInstance().player != null) {
            event.setMusic(WhiteSpaceIntroScreen.beforeArrival() ? null : MUSIC);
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
