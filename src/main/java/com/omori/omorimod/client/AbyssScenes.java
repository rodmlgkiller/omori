package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * THE ABYSS's scenes (SceneScreen plays them): one of its rays of light (leave it?: abyss/TheAbyss), its red sphere
 * bursting and drawn into OMORI, and TV GIRL's call after it (abyss/RedOrb), and ABBI beaten, forgiven or not
 * (abyss/AbbiEntity).
 */
final class AbyssScenes extends SceneScreen {

    private static final String ABYSS = "abyss." + OmoriMod.MOD_ID + ".";

    /**
     * The red sphere's scene (frames, 60 a second): the camera's glide out to one side; held on it; after it is gone;
     * back in OMORI's head before TV GIRL's ring; her ring before she speaks.
     */
    private static final int ORB_GLIDE = 75, ORB_HOLD = 50, ORB_AFTER = 92, ORB_BACK = 35, ORB_RING = 45;
    /** TV GIRL's lines when she calls after it. */
    private static final int ORB_CALL_LINES = 2;

    private AbyssScenes(String beat) {
        super(Scene.STORY, false);
        this.beat = beat;
    }

    /** Its beat of the story (headspace/ForestStory), or null: not one of THE ABYSS's. */
    @Nullable
    static SceneScreen forBeat(String beat) {
        AbyssScenes screen = new AbyssScenes(beat);
        switch (beat) {
            case com.omori.omorimod.abyss.RedOrb.BEAT -> screen.abyssOrb();
            case com.omori.omorimod.abyss.TheAbyss.LIGHT_BEAT -> screen.abyssLight();
            default -> {
                if (!beat.startsWith(com.omori.omorimod.abyss.AbbiEntity.BEAT)) {
                    return null;
                }
                screen.abbiBeaten(Integer.parseInt(beat.substring(com.omori.omorimod.abyss.AbbiEntity.BEAT.length())));
            }
        }
        return screen;
    }

    /** A ray of light down in THE ABYSS (abyss/TheAbyss, where OMORI's HITCHHIKER waits): leave it? (yes: abyss/TheAbyss.up). */
    private void abyssLight() {
        boxLow = true;
        then(message(Component.translatable(ABYSS + "light.0")));
        then(message(Component.translatable(ABYSS + "light.1"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(send(SceneActionPayload.Action.ABYSS_LEAVE));
            }
        }));
    }

    /**
     * THE ABYSS's red sphere come up to (abyss/RedOrb; the user's): the camera out of OMORI's head to one side of the two
     * of them, OMORI's eyes on it; it gathers itself, shaking, and bursts (glass breaking, the cave shaken hard), its
     * pieces thrown about where it hung; then, the camera going in to before OMORI, they are drawn into it, quickly (client/RedOrbRenderer.absorb,
     * client/OrbBurst; OMORI itself unmoved by any of it: client/FollowUpClient.absorbing; everything round it glitching, more
     * and more: client/glitch/AbsorbGlitch); a red flash where the last of them went in, errors across the screen; back in
     * OMORI's head. TV GIRL's call: a very short ring; what did OMORI do? Her computer's screen is flooded with errors;
     * come back when there is time (her sign over her TV until then: client/TvGirlQuest; LadderStory.touchTv).
     */
    private void abyssOrb() {
        boxLow = true;
        net.minecraft.world.phys.Vec3 orb = com.omori.omorimod.abyss.RedOrb.middle();
        // (Frames: until it bursts; from then until its pieces begin to be drawn in; from then until the last of them is in.)
        int gathers = OrbBurst.CHARGE_MS * 60 / 1000, hangs = OrbBurst.HANG_MS * 60 / 1000;
        int drawn = (int) (RedOrbRenderer.ABSORB_MS * 60 / 1000) - gathers - hangs;
        then(call(() -> {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            net.minecraft.world.phys.Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0);
            ForestStoryClient.focus(orb, 25);
            ForestStoryClient.cinematic(player.getEyePosition(), null, orbShot(player, orb), orb, chest.lerp(orb, 0.45), ORB_GLIDE * 1000L / 60);
            play(ModSounds.MARI_DISTORT, 0.6F);
        }), wait(ORB_GLIDE + ORB_HOLD), call(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                RedOrbRenderer.absorb(player.position().add(0, player.getBbHeight() * 0.65, 0));
                FollowUpClient.absorbing(player);
            }
            // It gathers itself: the cave shaking more and more.
            CameraShake.shake((long) (OrbBurst.CHARGE_MS / speed), 45, 0.9F, false);
            play(ModSounds.WHITE_SPACE_RUMBLE, 0.5F);
        }), wait(gathers), call(() -> {
            // It bursts: white over everything for a moment, glass breaking, the cave shaken hard.
            white.to(0.45F, 1);
            CameraShake.shake((long) (340 / speed), 40, 3.2F, true);
            named("blackspace.se.se_glass_break", 0.8F, 1);
            named("blackspace.se.ba_scatter", 1, 0.9F);
        }), wait(3), call(() -> {
            white.to(0, 10);
            // In on OMORI meanwhile, round to before it: not a thing of it in its face.
            var player = Minecraft.getInstance().player;
            net.minecraft.world.phys.Vec3 from = ForestStoryClient.cameraNow();
            if (player != null && from != null) {
                net.minecraft.world.phys.Vec3 chest = player.position().add(0, player.getBbHeight() * 0.65, 0), to = orbNear(player, orb, from);
                if (to != null) {
                    ForestStoryClient.cinematic(from, null, to, chest.lerp(orb, 0.45), chest.add(0, 0.12, 0), (hangs + drawn * 3L / 4) * 1000L / 60);
                }
            }
        }), wait(hangs - 3), call(() -> {
            // Its pieces drawn into OMORI.
            CameraShake.shake((long) ((RedOrbRenderer.ABSORB_MS - OrbBurst.CHARGE_MS - OrbBurst.HANG_MS) / speed), 60, 1.3F, false);
            named("something.se.ba_something_engulf", 1.1F, 1);
        }), wait(drawn), call(() -> {
            ForestStoryClient.screenErrors(900);
            CameraShake.shake((long) (400 / speed), 50, 2.6F, true);
            named("blackspace.se.se_impact2", 1, 1);
        }), wait(ORB_AFTER), call(ForestStoryClient::endCinematic), call(ForestStoryClient::unfocus), wait(ORB_BACK),
                call(() -> named("headspace.tv_girl_call", 1, 1)), wait(ORB_RING));
        for (int i = 0; i < ORB_CALL_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.orb_call." + i)));
        }
    }

    /**
     * Where the camera goes to see OMORI and the sphere from one side (client/SideShot): a little up, a little behind OMORI
     * too (the sphere beyond it, three quarters on), as far out as the cave lets it.
     */
    private static net.minecraft.world.phys.Vec3 orbShot(net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.Vec3 orb) {
        return SideShot.of(player, player.position().add(0, player.getBbHeight() * 0.65, 0), orb, com.omori.omorimod.abyss.RedOrb.FLOOR.y + 3.3,
                0.35, 6.5, 5.5, 4.5, 3.5, 2.6);
    }

    /**
     * ...and then near OMORI, before it and to the side of it the camera is on already (the sphere's pieces going by to it),
     * level with its face; null: something in the way.
     */
    @Nullable
    private static net.minecraft.world.phys.Vec3 orbNear(net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.Vec3 orb,
                                                         net.minecraft.world.phys.Vec3 from) {
        net.minecraft.world.phys.Vec3 feet = player.position(), along = orb.subtract(feet).multiply(1, 0, 1).normalize(), aside = new net.minecraft.world.phys.Vec3(-along.z, 0, along.x);
        double side = from.subtract(feet).dot(aside) < 0 ? -1 : 1;
        net.minecraft.world.phys.Vec3 at = feet.add(along.scale(2.7)).add(aside.scale(1.05 * side)).add(0, 1.45, 0);
        return player.level().getBlockState(net.minecraft.core.BlockPos.containing(at)).isAir() && SideShot.seen(player, from, at)
                && SideShot.seen(player, at, feet.add(0, 1.2, 0)) ? at : null;
    }

    /**
     * ABBI beaten (abyss/AbbiEntity), as in OMORI (sidequest_dreamworld_tentacle): OMORI's eyes on her; she is sorry, she is
     * eight small pools across HEADSPACE, she brings offerings there; she begs to be forgiven: YES or NO (no way out of it).
     * Forgiven, she thanks it ("Thank you... DREAMER..." in OMORI; here she calls it OMORI: the user's); not, she fades away
     * (ABBI'S EYE left: abyss/AbbiEntity).
     */
    private void abbiBeaten(int id) {
        boxLow = true;
        Component name = Component.translatable(ABYSS + "abbi.name");
        then(wait(6), call(() -> {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.entity.Entity abbi = mc.level == null ? null : mc.level.getEntity(id);
            net.minecraft.world.phys.Vec3 face = abbi != null ? abbi.position().add(0, com.omori.omorimod.abyss.AbbiEntity.EYE, 0)
                    : mc.player == null ? net.minecraft.world.phys.Vec3.ZERO : mc.player.getEyePosition().add(mc.player.getLookAngle().scale(6));
            ForestStoryClient.focus(face, 12);
        }), wait(16));
        then(message(name, Component.translatable(ABYSS + "abbi.sorry")));
        then(message(name, Component.translatable(ABYSS + "abbi.pools")));
        then(message(name, Component.translatable(ABYSS + "abbi.offerings")));
        then(message(name, Component.translatable(ABYSS + "abbi.beg"), List.of(line("yes"), line("no")), -1, choice -> {
            if (choice == 0) {
                now(send(SceneActionPayload.Action.ABBI_FORGIVE), message(name, Component.translatable(ABYSS + "abbi.thanks")),
                        call(ForestStoryClient::unfocus), wait(6));
            } else {
                now(send(SceneActionPayload.Action.ABBI_KILL), wait(com.omori.omorimod.abyss.AbbiEntity.DIE * 3 - 30),
                        call(ForestStoryClient::unfocus), wait(6));
            }
        }));
    }

    /** One of the mod's sounds by its name (sounds.json: most of OMORI's own are only there, not registered). */
    private static void named(String name, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(com.omori.omorimod.abyss.TheAbyss.sound(name), pitch, volume));
    }
}
