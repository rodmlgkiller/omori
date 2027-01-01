package com.omori.omoritest;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.client.ByYourSideMusic;
import com.omori.omorimod.client.ByYourSideScenes;
import com.omori.omorimod.client.MariFaces;
import com.omori.omorimod.client.NowPlaying;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.client.stairs.HandStairsClient;
import com.omori.omorimod.headspace.ByYourSide;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.LadderStory;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.headspace.MariStory;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.mixin.client.SoundEngineAccessor;
import com.omori.omorimod.mixin.client.SoundManagerAccessor;
import com.omori.omorimod.sit.Sitting;
import com.omori.omorimod.stairs.HandStairs;
import com.omori.omorimod.stairs.HandStairsStory;
import com.omori.omorimod.stranger.StrangerFight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.openal.AL10;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section of what the RED HANDS' staircase leads to (the user, 2027-01-01): the same white from its top on,
 * OMORI and "Mari?" sat at the playground's picnic, what she says in it with "By Your Side." coming up, slowed, stopped at
 * her first "ever" and back; the white gone, free; and however it is cut short, nobody held by it.
 */
final class ByYourSideTests {

    private static final String LINE = "headspace.omori.story.by_your_side.", SONG = "music.theme_basil";

    /** The screen looked at frame by frame while this is on: how dark it has been at its darkest (its upper part: no box there), over how many frames. */
    private static boolean watching, listening;
    private static int darkest, frames;
    private static String darkestAt = "";
    /** What the song has been, tick by tick: how loud, how fast, and how fast for its very source (OpenAL's). */
    private static final List<float[]> SONG_WAS = new ArrayList<>();
    private static volatile float real = -1;
    private static Field source;
    /** While she says the line it stops in: the letters typed, its speed, how loud; when its last letter was there (ms), and when it was gone on from. */
    private static final List<float[]> STOPPING = new ArrayList<>();
    private static long typedAt, goneAt;

    private ByYourSideTests() {
    }

    private static ByYourSideScenes her() {
        return Minecraft.getInstance().screen instanceof ByYourSideScenes screen ? screen : null;
    }

    private static String where() {
        Minecraft mc = Minecraft.getInstance();
        Component line = her() == null ? null : her().line();
        return (mc.level == null ? "no level" : mc.level.dimension().location()) + ", " + (mc.screen == null ? "no screen" : mc.screen.getClass().getSimpleName())
                + ", " + (line == null ? "no line" : line.getString());
    }

    /** Each frame as it is on the screen: five places of its upper part. */
    private static void frame(RenderFrameEvent.Post event) {
        if (!watching) {
            return;
        }
        RenderTarget screen = Minecraft.getInstance().getMainRenderTarget();
        int was = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, screen.frameBufferId);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer pixel = stack.malloc(4);
            for (float[] at : new float[][]{{0.03F, 0.97F}, {0.5F, 0.97F}, {0.97F, 0.97F}, {0.2F, 0.8F}, {0.5F, 0.7F}}) {
                GL11.glReadPixels((int) (at[0] * screen.width), (int) (at[1] * screen.height), 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                int least = Math.min(pixel.get(0) & 255, Math.min(pixel.get(1) & 255, pixel.get(2) & 255));
                if (least < darkest) {
                    darkest = least;
                    darkestAt = where();
                }
            }
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, was);
        frames++;
    }

    /** Each tick: what the song is, and what its source really is. */
    private static void listen() {
        if (!listening) {
            return;
        }
        SONG_WAS.add(new float[]{ByYourSideMusic.loudForTests(), ByYourSideMusic.speedForTests(), real});
        var channels = ((SoundEngineAccessor) ((SoundManagerAccessor) Minecraft.getInstance().getSoundManager()).omori$soundEngine()).omori$channels();
        channels.forEach((sound, channel) -> {
            if (sound.getLocation().getPath().equals(SONG)) {
                channel.execute(ByYourSideTests::source);
            }
        });
    }

    private static void source(Channel channel) {
        try {
            if (source == null) {
                source = Channel.class.getDeclaredField("source");
                source.setAccessible(true);
            }
            real = AL10.alGetSourcef(source.getInt(channel), AL10.AL_PITCH);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("[OMORITEST] the song's source", e);
        }
    }

    private static boolean turnedTo(Player player, MariEntity mari) {
        double to = Math.toDegrees(Math.atan2(-(mari.getX() - player.getX()), mari.getZ() - player.getZ()));
        return Math.abs(Mth.wrapDegrees(player.getYRot() - to)) < 5 && Math.abs(Mth.wrapDegrees(mari.yBodyRot - to - 180)) < 15;
    }

    /** Both sat there, OMORI in its place, she in hers, each turned to the other. */
    private static boolean bothSat(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        boolean ok = Headspace.isIn(player.level()) && player.position().distanceTo(LadderStory.omoriSeat()) < 0.1 && Sitting.sitting(player)
                && mari != null && mari.level() == player.level() && mari.isPassenger() && !mari.isToast() && !mari.isInvisible()
                && mari.position().distanceTo(MariStory.picnic()) < 0.8 && turnedTo(player, mari) && player.getUUID().equals(mari.tiedTo());
        if (!ok) {
            LOGGER.info("[OMORITEST] (not so: {} in {}, sitting {}; she {} riding {} turned {} tied {})", player.position(), player.level().dimension().location(),
                    Sitting.sitting(player), mari == null ? null : mari.position(), mari != null && mari.isPassenger(), mari != null && turnedTo(player, mari),
                    mari == null ? null : mari.tiedTo());
        }
        return ok;
    }

    /** Nobody held by it: no scene, no white, no song of it; neither sat down nor safe; she on her feet. */
    private static void free(String what, boolean there) {
        until(160, what + ": its screen gone, and the song and the white with it", () -> her() == null && !ByYourSideMusic.soundingForTests()
                && HandStairsClient.whiteForTests() == 0);
        serverUntil(40, "..." + what + ": it is over, no one sat by it, she is up", player -> {
            MariEntity mari = MariStory.find(player.server);
            return !ByYourSide.with(player) && !ByYourSide.BEAT.equals(ForestStory.playing(player)) && (there || !Sitting.sitting(player))
                    && (there || mari == null || !mari.isPassenger());
        });
    }

    /** From wherever it is to the picnic, and there as she says her first line. */
    private static void toPicnic(String what) {
        commands(1, "blackspace picnic");
        until(400, "(" + what + ": she speaks)", () -> sceneLineIs(LINE + 0));
    }

    private static void typedOut(int line) {
        until(600, "(line " + line + " typed out)", () -> her() != null && sceneLineIs(LINE + line)
                && her().typedForTests() >= Component.translatable(LINE + line).getString().length());
    }

    /** A picture of it as her face (three drawings of it, flickering) is the least broken. */
    private static void picture(String name) {
        until(20, "(a picture: " + name + ")", () -> {
            if (MariFaces.frame() != 0) {
                return false;
            }
            screenshot("omoritest_side_" + name + ".png");
            return true;
        });
    }

    static void sectionsByYourSide(Minecraft mc) {
        section("by_your_side.setup");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "emotion @s neutral", "gamerule doMobSpawning false");
        step(1, () -> {
            StrangerFight.holdForTests = true;
            SceneScreen.speed = 1;
            NeoForge.EVENT_BUS.addListener(ByYourSideTests::frame);
            alongside = ByYourSideTests::listen;
        });

        section("by_your_side.scene");
        serverCheck(1, "(to the staircase, with the KEY)", player -> {
            HandStairsStory.toHall(player);
            HandStairsStory.give(player);
            return true;
        });
        until(200, "(there)", () -> HandStairsClient.shownForTests() == 0 && mc.screen == null);
        serverCheck(20, "(near its top)", player -> {
            Vec3 at = HandStairs.on(HandStairs.TOP - 18);
            player.connection.teleport(at.x, at.y, at.z, 0, 0);
            return true;
        });
        serverCheck(60, "(hurt, and tired)", player -> {
            player.setHealth(4);
            JuiceUtil.setAndSync(player, JuiceUtil.get(player).withCurrent(3));
            return !HandStairsStory.climbed(player);
        });
        step(1, () -> {
            darkest = 255;
            frames = 0;
            SONG_WAS.clear();
            mc.options.keyUp.setDown(true);
        });
        until(200, "up it, and all of it white", () -> HandStairsClient.arriving() && HandStairsClient.whiteForTests() >= 1);
        serverCheck(1, "nothing hurts it on its way there", player -> {
            float was = player.getHealth();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 2);
            return player.getHealth() == was && HandStairsStory.goingUp(player);
        });
        // (From the next frame on.)
        step(2, () -> watching = true);
        until(200, "the playground, and she is to speak in the same white", () -> her() != null);
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            check("...white of its own from its first frame", her().whiteForTests() >= 1);
            listening = true;
        });
        serverUntil(20, "both sat at the playground's picnic, each turned to the other", ByYourSideTests::bothSat);
        serverCheck(1, "...up the staircase, whole", HandStairsStory::climbed);
        until(200, "\"By Your Side.\" begins, from nothing", () -> ByYourSideMusic.soundingForTests() && ByYourSideMusic.loudForTests() < 0.05F);
        step(1, () -> check("...before she says anything", her() != null && her().line() == null));
        step(16, () -> {
            check("...its name in the corner, over the white", "By Your Side.".equals(NowPlaying.shownForTests()));
            screenshot("omoritest_side_song.png");
        });
        until(200, "\"OMORI, you don't look very good.\"", () -> sceneLineIs(LINE + 0));
        step(1, () -> {
            LOGGER.info("[OMORITEST] the song at her first word: {} loud", ByYourSideMusic.loudForTests());
            check("...the song low still", ByYourSideMusic.loudForTests() > 0.01F && ByYourSideMusic.loudForTests() < 0.3F);
        });
        serverCheck(1, "nothing hurts it there", player -> {
            float was = player.getHealth();
            player.hurt(player.damageSources().generic(), 2);
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().lava(), 2);
            return player.getHealth() == was && ByYourSide.with(player);
        });
        step(1, () -> press(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE));
        step(4, () -> check("ESC takes nobody out of it", her() != null && sceneLineIs(LINE + 0)));
        for (int i = 0; i <= 2; i++) {
            int line = i;
            typedOut(i);
            picture("" + i);
            step(12, () -> check("line " + line + ": \"MARI?\", with her face, nothing to choose", her() != null && MariFaces.of(her().line()) != null && her().choices().isEmpty()));
            advance(LINE + i);
        }
        step(40, () -> {
            check("she gives it something to eat: nothing said, nothing asked", her() != null && her().line() == null && her().choices().isEmpty());
            screenshot("omoritest_side_eating.png");
        });
        serverCheck(1, "(not well yet)", player -> player.getHealth() < 5);
        until(400, "\"There, you look much better already!\"", () -> sceneLineIs(LINE + 3));
        serverCheck(1, "...and it is: its HEART and its JUICE full", player -> player.getHealth() == player.getMaxHealth()
                && JuiceUtil.get(player).current() == JuiceUtil.get(player).max());
        for (int i = 3; i <= 5; i++) {
            int line = i;
            typedOut(i);
            picture("" + i);
            step(12, () -> check("line " + line + ": at its own speed", ByYourSideMusic.speedForTests() == 1 && real == 1));
            advance(LINE + i);
        }
        until(60, "\"It's not like you need anyone else...\"", () -> sceneLineIs(LINE + 6));
        typedOut(6);
        step(2, () -> {
            LOGGER.info("[OMORITEST] line 6: the song at {} (its source at {}), {} loud", ByYourSideMusic.speedForTests(), real, ByYourSideMusic.loudForTests());
            check("...the song at three quarters of its speed, for its very source", Math.abs(ByYourSideMusic.speedForTests() - 0.75F) < 1e-4 && Math.abs(real - 0.75F) < 1e-3);
        });
        picture("6");
        step(30, () -> check("...and it is all there by now", ByYourSideMusic.loudForTests() > 0.95F));
        advance(LINE + 6);
        until(60, "\"So even if they aren't coming back...\"", () -> sceneLineIs(LINE + 7));
        step(1, () -> {
            STOPPING.clear();
            typedAt = goneAt = 0;
            alongside = () -> {
                listen();
                ByYourSideScenes screen = her();
                if (screen != null && sceneLineIs(LINE + 7)) {
                    int typed = screen.typedForTests(), all = screen.line().getString().length();
                    STOPPING.add(new float[]{typed, ByYourSideMusic.speedForTests(), ByYourSideMusic.loudForTests(), real});
                    if (typed >= all && typedAt == 0) {
                        typedAt = net.minecraft.Util.getMillis();
                    }
                    // (Whoever can't wait.)
                    if (typed > 0) {
                        screen.confirm();
                    }
                } else if (typedAt > 0 && goneAt == 0) {
                    goneAt = net.minecraft.Util.getMillis();
                }
            };
        });
        until(300, "(at her first \"ever\")", () -> her() != null && her().typedForTests() >= her().stopsAtForTests() - 2);
        step(1, () -> screenshot("omoritest_side_7_ever.png"));
        until(300, "(...past it)", () -> her() != null && her().typedForTests() >= her().stopsAtForTests());
        step(2, () -> {
            LOGGER.info("[OMORITEST] past her first \"ever\": the song at {} (its source at {}), {} loud", ByYourSideMusic.speedForTests(), real, ByYourSideMusic.loudForTests());
            check("...the song has stopped: nothing is heard", ByYourSideMusic.speedForTests() == 0 && ByYourSideMusic.loudForTests() == 0 && real < 0.02F);
        });
        typedOut(7);
        picture("7");
        until(200, "\"Sorry, I'm getting carried away...\"", () -> sceneLineIs(LINE + 8));
        step(1, () -> {
            alongside = ByYourSideTests::listen;
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < STOPPING.size(); i += 6) {
                float[] s = STOPPING.get(i);
                out.append(String.format(java.util.Locale.ROOT, " %d:%.2f/%.2f", (int) s[0], s[1], s[2]));
            }
            LOGGER.info("[OMORITEST] letters:speed/loud of the line it stops in:{}", out);
            boolean slower = true, hurried = false;
            for (int i = 1; i < STOPPING.size(); i++) {
                slower &= STOPPING.get(i)[1] <= STOPPING.get(i - 1)[1] + 1e-4;
                hurried |= STOPPING.get(i)[0] - STOPPING.get(i - 1)[0] > 4;
            }
            check("...slower and slower, with its letters", slower && STOPPING.get(0)[1] > 0.7F && STOPPING.stream().anyMatch(s -> s[1] > 0.1F && s[1] < 0.4F));
            check("...that line not to be hurried", !hurried);
            LOGGER.info("[OMORITEST] ...gone on from {} ms after its last letter", goneAt - typedAt);
            check("...nor gone on from for four seconds", goneAt - typedAt >= 4000 && goneAt - typedAt < 4700);
        });
        typedOut(8);
        step(2, () -> {
            check("...the song at its own speed again", ByYourSideMusic.speedForTests() == 1 && real == 1 && ByYourSideMusic.loudForTests() > 0.95F && ByYourSideMusic.soundingForTests());
        });
        picture("8");
        advance(LINE + 8);
        until(60, "\"Be safe...\"", () -> sceneLineIs(LINE + 9));
        typedOut(9);
        picture("9");
        serverCheck(1, "(both sat there still)", ByYourSideTests::bothSat);
        step(1, () -> {
            watching = false;
            LOGGER.info("[OMORITEST] white from the staircase's top on: {} frames, the darkest {} ({})", frames, darkest, darkestAt);
            check("all of it white till now, every frame of it, from the staircase's top on", darkest >= 250 && frames > 300);
            boolean rising = true;
            float was = 0;
            for (float[] s : SONG_WAS.subList(0, Math.min(150, SONG_WAS.size()))) {
                rising &= s[0] >= was - 1e-4;
                was = s[0];
            }
            check("the song came up little by little", rising && was > 0.3F && was < 0.95F);
        });
        advance(LINE + 9);
        step(24, () -> screenshot("omoritest_side_white_goes.png"));
        until(100, "the white goes, and it is there, free", () -> mc.screen == null);
        step(1, () -> {
            darkest = 255;
            watching = true;
        });
        step(3, () -> {
            watching = false;
            LOGGER.info("[OMORITEST] the white gone: the darkest {}", darkest);
            check("...nothing white over it any more, the staircase's neither", darkest < 128 && HandStairsClient.whiteForTests() == 0);
            screenshot("omoritest_side_there.png");
        });
        serverCheck(1, "...sitting on by her as long as it likes", player -> bothSat(player) && !ByYourSide.with(player));
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> cameraAt(MariStory.picnic().add(-1, 1.9, 4.2), MariStory.picnic().add(-1, 0.6, 0)));
        step(4, () -> screenshot("omoritest_side_both.png"));
        step(1, () -> cameraAt(MariStory.picnic().add(-3.6, 2.6, -2.8), MariStory.picnic().add(-1, 0.5, 0)));
        step(4, () -> screenshot("omoritest_side_both_2.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        serverCheck(1, "...and no safer than anyone there, nor made well by asking for it again", player -> {
            float was = player.getHealth();
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().generic(), 2);
            float hurt = player.getHealth();
            com.omori.omorimod.whitespace.WhiteSpaceStory.act(player, com.omori.omorimod.network.SceneActionPayload.Action.BY_YOUR_SIDE_EAT);
            boolean ok = hurt < was && player.getHealth() == hurt;
            player.setHealth(player.getMaxHealth());
            return ok;
        });
        until(200, "her song gone, the playground's own again", () -> !ByYourSideMusic.soundingForTests() && ByYourSideMusic.loudForTests() == 0
                && mc.getMusicManager().isPlayingMusic(new net.minecraft.sounds.Music(com.omori.omorimod.sound.ModSounds.HEADSPACE_MUSIC.get("vf_stump"), 0, 0, true)));
        step(1, () -> mc.options.keyDown.setDown(true));
        step(14, () -> mc.options.keyDown.setDown(false));
        serverUntil(40, "it walks off: up, and she gets up too, to wait for it at her picnic", player -> {
            MariEntity mari = MariStory.find(player.server);
            return !Sitting.sitting(player) && player.position().distanceTo(LadderStory.omoriSeat()) > 1 && mari != null && !mari.isPassenger()
                    && player.getUUID().equals(mari.waitingFor()) && mari.owner() == null && mari.onGround();
        });
        step(10, () -> screenshot("omoritest_side_after.png"));
        serverCheck(1, "(the way home is WHITE SPACE's)", player -> !player.getData(ModAttachments.BLACK_SPACE_RETURN).known());

        // Cut short, whatever by: nobody is held by it.
        section("by_your_side.broken");
        step(1, () -> SceneScreen.speed = 3);
        toPicnic("to another dimension");
        commands(10, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        free("another dimension", false);
        toPicnic("to BLACK SPACE");
        commands(10, "blackspace");
        free("/blackspace", false);
        serverCheck(1, "...in BLACK SPACE", player -> com.omori.omorimod.blackspace.BlackSpace.isIn(player.level()));
        toPicnic("the same again, in the middle of it");
        commands(10, "blackspace picnic");
        step(10, () -> check("she goes on as she was", sceneLineIs(LINE + 0) && her().typedForTests() > 20));
        serverCheck(1, "...both sat there", player -> bothSat(player) && ByYourSide.with(player));
        step(1, () -> mc.setScreen(null));
        free("its screen closed by anything", true);
        step(1, () -> mc.options.keyDown.setDown(true));
        step(12, () -> mc.options.keyDown.setDown(false));
        serverUntil(40, "...and it walks off", player -> !Sitting.sitting(player) && player.position().distanceTo(LadderStory.omoriSeat()) > 1);
        // (/kill: nothing else can. An OMORI is not killed by it, but taken to WHITE SPACE as by any defeat.)
        toPicnic("an OMORI's defeat");
        commands(10, "kill @s");
        until(60, "an OMORI struck down: its defeat's screen", () -> mc.screen instanceof com.omori.omorimod.client.DefeatScreen);
        serverCheck(5, "...it is over", player -> !ByYourSide.with(player));
        serverUntil(1200, "...taken to WHITE SPACE", player -> com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level())
                && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        commands(20, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        step(40, () -> mc.setScreen(null));
        free("taken, and out of there", false);
        toPicnic("dying as anyone does");
        commands(1, "class @s none");
        commands(10, "kill @s");
        until(60, "killed: its screen is death's", () -> mc.screen instanceof DeathScreen);
        serverCheck(5, "...it is over", player -> !ByYourSide.with(player));
        step(1, () -> mc.player.respawn());
        commands(40, "class @s omori");
        free("dead, and back", false);
        serverCheck(1, "...on its feet", player -> player.isAlive() && !Sitting.sitting(player));
        toPicnic("leaving the game");
        step(20, () -> rejoin());
        until(1200, "left the game in the middle of it, and back", () -> mc.player != null && mc.level != null && her() == null && mc.screen == null && mc.player.tickCount > 40);
        free("back in the game", false);
        serverCheck(1, "...there, at the picnic", player -> ByYourSide.there(player) && player.onGround());
        step(1, () -> mc.options.keyDown.setDown(true));
        step(12, () -> mc.options.keyDown.setDown(false));
        serverUntil(40, "...free to go", player -> player.position().distanceTo(LadderStory.omoriSeat()) > 1);
        step(1, () -> screenshot("omoritest_side_back.png"));

        // Whatever had become of her, there she is.
        section("by_your_side.her");
        step(1, () -> SceneScreen.speed = 3);
        serverCheck(1, "(never met: none of her in the world)", player -> {
            MariStory.reset(player);
            return MariStory.find(player.server) == null && !MariStory.appeared(player.server);
        });
        toPicnic("never met");
        serverCheck(1, "never met: there all the same, and has come", player -> bothSat(player) && MariStory.appeared(player.server) && MariStory.countForTests(player.server) == 1);
        step(1, () -> mc.setScreen(null));
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(with it in the OVERWORLD, TOAST)", player -> {
            MariEntity mari = MariStory.summonFor(player);
            mari.setToast(true);
            return mari.level() == player.level();
        });
        toPicnic("TOAST, far away");
        serverCheck(1, "TOAST and far away: there, and well; one of her", player -> bothSat(player) && MariStory.countForTests(player.server) == 1);
        step(1, () -> mc.setScreen(null));
        free("her", true);

        section("by_your_side.end");
        step(1, () -> {
            alongside = null;
            watching = listening = false;
            SceneScreen.speed = 1;
            StrangerFight.holdForTests = false;
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(false);
        });
        commands(1, "blackspace @s reset", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "(all of it to come again)", player -> !HandStairsStory.climbed(player));
    }
}
