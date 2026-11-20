package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * DADDY LONGLEGS's scenes (SceneScreen plays them; headspace/DaddyLongLegs, deepwell/DeepWellDaddy): what he says on
 * the glitched bridge before he glitches away, his lines at the playground (his question, his goodbye as he goes for
 * what was asked of him, what he has to say after), and what he says down in the DEEP WELL.
 */
final class DaddyScenes extends SceneScreen {

    /** DADDY LONGLEGS's lines (headspace/DaddyLongLegs): on the glitched bridge, ten of them. */
    private static final String DADDY = "headspace." + OmoriMod.MOD_ID + ".daddy.";
    private static final int DADDY_BRIDGE_LINES = 10;

    private static Component daddyName() {
        return Component.translatable(DADDY + "name");
    }

    private DaddyScenes(String beat) {
        super(Scene.STORY, false);
        this.beat = beat;
    }

    /** His beat of the story (headspace/ForestStory), or null: not one of his. */
    @Nullable
    static SceneScreen forBeat(String beat) {
        DaddyScenes screen = new DaddyScenes(beat);
        switch (beat) {
            case com.omori.omorimod.headspace.DaddyLongLegs.BRIDGE -> screen.daddyBridge();
            case com.omori.omorimod.headspace.DaddyLongLegs.ASK -> screen.daddyLine("ask");
            case com.omori.omorimod.headspace.DaddyLongLegs.GOODBYE -> screen.daddyGoodbye();
            case com.omori.omorimod.headspace.DaddyLongLegs.BACK -> screen.daddyLine("back");
            case com.omori.omorimod.headspace.DaddyLongLegs.BUSY -> screen.daddyLine("busy");
            case com.omori.omorimod.headspace.DaddyLongLegs.NOTHING -> screen.daddyLine("nothing");
            default -> {
                if (!beat.startsWith(com.omori.omorimod.deepwell.DeepWellDaddy.BEAT)) {
                    return null;
                }
                screen.daddyDeepWell(Integer.parseInt(beat.substring(com.omori.omorimod.deepwell.DeepWellDaddy.BEAT.length())));
            }
        }
        return screen;
    }

    /**
     * Up to the glitched bridge's break: OMORI's eyes on DADDY LONGLEGS past it, his back to it; what he says; he glitches
     * away (as "Mari?" is deleted: client/DaddyLongLegsClient, GlitchBridgeClient), to the playground; then back.
     */
    private void daddyBridge() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 head = com.omori.omorimod.headspace.GlitchBridge.daddy().add(0, 4.4, 0);
        then(call(() -> ForestStoryClient.focus(head, 50)), wait(60));
        for (int i = 0; i < DADDY_BRIDGE_LINES; i++) {
            then(message(daddyName(), Component.translatable(DADDY + "bridge." + i)));
        }
        then(send(SceneActionPayload.Action.DADDY_LEAVE_BRIDGE), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 40),
                call(ForestStoryClient::unfocus), wait(10));
    }

    /** One of his lines at the playground (his question; what he found; that he is keeping it for someone; nothing lost). */
    private void daddyLine(String key) {
        boxLow = true;
        net.minecraft.world.phys.Vec3 head = com.omori.omorimod.headspace.DaddyLongLegs.spot().add(0, 4.2, 0);
        then(call(() -> ForestStoryClient.focus(head, 25)), wait(10), message(daddyName(), Component.translatable(DADDY + key)),
                call(ForestStoryClient::unfocus));
    }

    /** Asked for something: his goodbye; he glitches away, OMORI's eyes on him; the countdown left where he stood. */
    private void daddyGoodbye() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 head = com.omori.omorimod.headspace.DaddyLongLegs.spot().add(0, 4.2, 0);
        then(call(() -> ForestStoryClient.focus(head, 25)), wait(10), message(daddyName(), Component.translatable(DADDY + "goodbye")),
                send(SceneActionPayload.Action.DADDY_LEAVE), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 30),
                call(ForestStoryClient::unfocus), wait(10));
    }

    /**
     * DADDY LONGLEGS down in the DEEP WELL (deepwell/DeepWellDaddy): glitching into being as at the playground, OMORI's eyes
     * snapping round to him as he comes; what he says about this place, its holes, the two realms; glitching away as there.
     */
    private void daddyDeepWell(int id) {
        boxLow = true;
        // (A moment for him to be here on this client too: his scene's word can come before he does. Then OMORI's eyes on
        // him, and nothing of the sea's between them and him meanwhile: DeepWellDecor.)
        then(wait(8), call(() -> {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.entity.Entity daddy = mc.level == null ? null : mc.level.getEntity(id);
            net.minecraft.world.phys.Vec3 head = daddy != null ? daddy.position().add(0, 4.0, 0)
                    : mc.player == null ? net.minecraft.world.phys.Vec3.ZERO : mc.player.getEyePosition().add(mc.player.getLookAngle().scale(6));
            ForestStoryClient.focus(head, 12);
            DeepWellDecor.clearFor(id);
        }), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 20));
        for (int i = 0; i < com.omori.omorimod.deepwell.DeepWellDaddy.LINES; i++) {
            then(message(daddyName(), Component.translatable(DADDY + "deep_well." + i)));
        }
        then(send(SceneActionPayload.Action.DADDY_DEEP_WELL_LEAVE), wait(com.omori.omorimod.headspace.DaddyLongLegsEntity.GLITCH_TICKS * 3 + 30),
                call(() -> {
                    ForestStoryClient.unfocus();
                    DeepWellDecor.clearFor(-1);
                }), wait(10));
    }
}
