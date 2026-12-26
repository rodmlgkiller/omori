package com.omori.omorimod.client;

import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * TV GIRL's scenes (SceneScreen plays them; headspace/LadderStory): her house touched (who is she, where is she), its
 * cord plugged into the world, her monitors and her REMOTE EXECUTOR's request, her reminder of it and her word on it,
 * some gameplay on her screen, and what she made of THE ABYSS's red sphere (OMORI's follow-ups). She moves on her
 * screen as each line is said (TvHouseRenderer), and as a scene has her do besides (its cue).
 */
final class TvGirlScenes extends SceneScreen {

    /** What it has TV GIRL do on her screen besides its lines' moves (a key of her moves, tv_house/tv_girl.json), or null. */
    @Nullable
    private String girlCue;

    /** TV GIRL's lines when her house is touched; how long her picture takes to come (its static, then her). */
    private static final int TV_GIRL_LINES = 4, TV_GIRL_COMES = 45;
    /** With "Mari?" there, what they say after (who says each: hers, or TV GIRL's). */
    private static final boolean[] TV_GIRL_MARI_SAYS = {true, false, true, false, false, true, false, false};
    /** The camera out of OMORI's head round the house to its cord at the end (frames, 60 a second), and on it. */
    private static final int TV_CABLE_GLIDE = 150, TV_CABLE_HOLD = 120;
    /**
     * The way round (the house's pixels: across its front, up, out of its front): over its left (seen from the front), to
     * behind it, its eyes going from its screen to the cord.
     */
    private static final net.minecraft.world.phys.Vec3 TV_SCREEN = new net.minecraft.world.phys.Vec3(0, 30, 17),
            TV_CABLE_VIA = new net.minecraft.world.phys.Vec3(-76, 100, 10),
            TV_CABLE_SHOT = new net.minecraft.world.phys.Vec3(-12, 52, -86), TV_CABLE_LOOK = new net.minecraft.world.phys.Vec3(-26, 2, -32);

    private TvGirlScenes(String beat) {
        super(Scene.STORY, false);
        this.beat = beat;
    }

    /** Her beat of the story (headspace/ForestStory), or null: not one of hers. */
    @Nullable
    static SceneScreen forBeat(String beat) {
        TvGirlScenes screen = new TvGirlScenes(beat);
        switch (beat) {
            case "tv_girl" -> screen.tvGirl(false);
            case "tv_girl_mari" -> screen.tvGirl(true);
            case "tv_cord" -> screen.tvCord();
            case "tv_girl_monitors" -> screen.tvGirlMonitors();
            case "tv_girl_remind" -> screen.tvGirlRemind();
            case "tv_girl_executor" -> screen.tvGirlExecutor(false);
            case "tv_girl_executor_again" -> screen.tvGirlExecutor(true);
            case "tv_girl_cool" -> screen.tvGirlCool();
            case "tv_girl_gameplay" -> screen.tvGirlGameplay();
            case "tv_girl_followups" -> screen.tvGirlFollowUps();
            case "tv_girl_vulnerability" -> screen.tvGirlVulnerability(false);
            case "tv_girl_vulnerability_mari" -> screen.tvGirlVulnerability(true);
            default -> {
                return null;
            }
        }
        return screen;
    }

    /** As a beat of hers is over or closed: her cord, her monitors and her window as they were, nothing more for her to do. */
    @Override
    void putBack() {
        TvCordClient.stop();
        TvGirlMonitors.reset();
        TvGirlEdit.stop();
        girlCue = null;
    }

    /**
     * TV GIRL's house touched (LadderStory.touchTv): shaking, static, then TV GIRL on its screen; OMORI, startled, hops
     * back from it to before its screen's middle (LadderStory.hopBack: as far as one sees it all from), its eyes on the
     * screen; she looks out at OMORI, asking where she is (her name over each line). With "Mari?" there ({@code mari}),
     * their talk after (TV GIRL can't see them: glitches, screens, computers; a giant television fallen on the VAST FOREST;
     * too much coffee; how does she get out; "I'm Mari, and he's my little bro-" "OMORI?": a "players" tab on a screen,
     * stuck on "waiting for server"; what does it all mean?); the camera out of OMORI's head round the house to its cord,
     * unplugged behind it: over. (TV GIRL moving as each line is said: TvHouseRenderer, tv_house/tv_girl.json.)
     */
    private void tvGirl(boolean mari) {
        // (Its message box down low: where it usually is, it would cover her.)
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> {
                var player = Minecraft.getInstance().player;
                ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30);
                if (player != null) {
                    net.minecraft.world.phys.Vec3 hop = com.omori.omorimod.headspace.LadderStory.hopBack(tv, player.position());
                    if (hop.lengthSqr() > 0) {
                        player.setDeltaMovement(hop);
                    }
                }
            }));
        }
        girlComes();
        for (int i = 0; i < TV_GIRL_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl." + i)));
        }
        if (mari) {
            for (int i = 0; i < TV_GIRL_MARI_SAYS.length; i++) {
                then(message(TV_GIRL_MARI_SAYS[i] ? null : Component.literal("TV GIRL"), storyLine("tv_girl.with_mari." + i)));
            }
            if (tv != null) {
                then(call(() -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null) {
                        ForestStoryClient.cinematic(player.getEyePosition(), TvHouseRenderer.world(tv, TV_CABLE_VIA), TvHouseRenderer.world(tv, TV_CABLE_SHOT),
                                TvHouseRenderer.world(tv, TV_SCREEN), TvHouseRenderer.world(tv, TV_CABLE_LOOK), TV_CABLE_GLIDE * 1000L / 60);
                    }
                }), wait(TV_CABLE_GLIDE + TV_CABLE_HOLD));
            }
        }
        then(call(ForestStoryClient::endCinematic), call(ForestStoryClient::unfocus));
    }

    /**
     * TV GIRL's house's cord's scene (frames, 60 a second): the screen going black and back; OMORI's walk with the plug (at
     * most); its arm reaching out; everything glitching till it holds; after.
     */
    private static final int TV_CORD_FADE = 20, TV_CORD_WALK_MOST = 420, TV_CORD_REACH = 20, TV_CORD_SURGE = 300, TV_CORD_AFTER = 80;
    /** How long the camera's eyes take to go from where OMORI takes the plug to where it plugs it in (ms: the walk's). */
    private static final long TV_CORD_PAN_MS = 1800;
    /**
     * The camera on it (the house's pixels): before the house, off to its left a little, up (its screen on the right, the
     * grass block on the left, OMORI coming along between them from behind its left side); its eyes from where OMORI takes
     * the plug (behind the house's left side) to between the house and the block, where it plugs it in.
     */
    private static final net.minecraft.world.phys.Vec3 TV_CORD_CAMERA = new net.minecraft.world.phys.Vec3(-58, 42, 104),
            TV_CORD_LOOK_FROM = new net.minecraft.world.phys.Vec3(-40, 14, -40), TV_CORD_LOOK = new net.minecraft.world.phys.Vec3(-46, 14, 6);

    /**
     * The red hand's plug touched (LadderStory.touchPlug): "Connect to" the world being played (its name as the file it is,
     * glitched as can be: TvCordClient.worldName)? YES, or NO, which can't be (it glitches into YES, as when "Mari?" asks
     * OMORI to join her). Black; OMORI behind the house, its plug in hand (TV_CORD_TAKE); the camera before the house's
     * left side as OMORI walks with it to the grass block by it, the cord after it; its arm out: plugged in (TV_CORD_PLUG).
     * Everything glitching, the house and the block hardest, dying down till they hold (TvCordClient.surge); calm.
     */
    private void tvCord() {
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        Component where = storyLine("tv_cord.ask", TvCordClient.worldName());
        Step ask = message(where, List.of(line("yes"), line("no")), -1, null);
        then(f -> {
            boolean done = ask.update(f);
            Message m = message;
            if (m != null && m.text == where) {
                m.forbidden = 1;
                m.instead = 0;
                glitching(m);
            }
            return done;
        });
        if (tv == null) {
            return;
        }
        then(fade(1, TV_CORD_FADE), send(SceneActionPayload.Action.TV_CORD_TAKE), wait(TV_CORD_FADE),
                call(() -> {
                    net.minecraft.world.phys.Vec3 camera = TvHouseRenderer.world(tv, TV_CORD_CAMERA);
                    ForestStoryClient.cinematic(camera, null, camera, TvHouseRenderer.world(tv, TV_CORD_LOOK_FROM), TvHouseRenderer.world(tv, TV_CORD_LOOK),
                            TV_CORD_PAN_MS);
                    TvCordClient.walk(com.omori.omorimod.headspace.LadderStory.cordStand(tv), com.omori.omorimod.headspace.LadderStory.cordBlock());
                }),
                fade(0, TV_CORD_FADE),
                // (Its own pace, as the walk's: not the scene's.)
                f -> TvCordClient.arrived() || f > TV_CORD_WALK_MOST * speed,
                call(() -> {
                    var player = Minecraft.getInstance().player;
                    if (player != null) {
                        // (Its left hand, the plug's: TvHouseRenderer.)
                        player.swing(net.minecraft.world.InteractionHand.OFF_HAND);
                    }
                    TvCordClient.reach((long) (TV_CORD_REACH * 1000 / 60F / speed));
                }), wait(TV_CORD_REACH), send(SceneActionPayload.Action.TV_CORD_PLUG),
                call(() -> TvCordClient.surge((long) (TV_CORD_SURGE * 1000 / 60F / speed))), wait(TV_CORD_SURGE),
                sound(ModSounds.HEADSPACE_CALM_DOWN, 1), wait(TV_CORD_AFTER), call(ForestStoryClient::endCinematic));
    }

    /**
     * Her monitors' scene (frames, 60 a second): her coming up to her screen; static, then her camera's picture; her
     * cameras going round (at most: they go on); her typing (at most), its error read; the camera gliding to the RECYCLING
     * MACHINE; her request typed over it (at most), read.
     */
    private static final int MONITORS_CLOSE = 130, MONITORS_TUNE = 50, MONITORS_ROUND = 90, MONITORS_TYPE_MOST = 420, MONITORS_ERROR = 110,
            MONITORS_GLIDE = 150, MONITORS_EDIT_MOST = 900, MONITORS_EDIT_HOLD = 70;
    /**
     * The camera on the RECYCLING MACHINE (its pixels: across, up, out of its front): before it, a little up; its eyes on
     * its top, under her window over it.
     */
    private static final net.minecraft.world.phys.Vec3 MACHINE_SHOT = new net.minecraft.world.phys.Vec3(com.omori.omorimod.recycle.RecycleMachine.MIDDLE_PX, 44, 104),
            MACHINE_LOOK = new net.minecraft.world.phys.Vec3(com.omori.omorimod.recycle.RecycleMachine.MIDDLE_PX, 58, -6);

    /**
     * TV GIRL's house touched once its cord is plugged into the grass block (LadderStory.touchTv): she doesn't know what
     * happened, all her monitors came on; let her try to... she comes up to her screen till only her head shows: static all
     * over it, its sound, then OMORI from behind on it, as in third person, an old television's picture (TvGirlMonitors,
     * TvFeed): it's working, is that OMORI? Static again: other players' cameras (from their eyes,
     * behind them, before them) if there are others about, else OMORI's from all round; then anywhere in the VAST FOREST.
     * She can see everything, better than old re-runs; she can read all the data, as in video games; she wonders if she
     * can... her keys: "/gamemode creative @s" typed into the game's chat on her screen, sent: the error anyone gets without
     * the permissions. She needs perms; OMORI's work is useless unless things are edited from the root; she knows how to
     * restore things, but OMORI will have to do some; for now, it does its thing, she helps meanwhile. Perfect... the camera
     * glides to the RECYCLING MACHINE: over it, she types her REMOTE EXECUTOR's request into its class (TvGirlEdit); there
     * it goes: find the materials, drop them on the machine (most aren't needed, but it will be extra fancy). Over: the
     * machine asks for it (LadderStory.finished: RecycleMachine.typeIn).
     */
    private void tvGirlMonitors() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        net.minecraft.world.phys.Vec3 screen = tv == null ? null : TvHouseRenderer.world(tv, TV_SCREEN);
        if (tv != null) {
            then(call(() -> {
                var player = Minecraft.getInstance().player;
                ForestStoryClient.focus(screen, 30);
                if (player != null) {
                    net.minecraft.world.phys.Vec3 hop = com.omori.omorimod.headspace.LadderStory.hopBack(tv, player.position());
                    if (hop.lengthSqr() > 0) {
                        player.setDeltaMovement(hop);
                    }
                }
            }));
        }
        girlComes();
        then(girlSays(0));
        if (tv != null) {
            then(cue("tv_girl.monitors.close"), wait(MONITORS_CLOSE), call(() -> {
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    TvGirlMonitors.tuneIn(screen, List.of(new TvGirlMonitors.Take(TvGirlMonitors.behind(player), 0)), null);
                }
            }), wait(MONITORS_TUNE));
        }
        then(girlSays(1));
        if (tv != null) {
            then(call(() -> TvGirlMonitors.tuneIn(screen, monitorTakes(), TvGirlScenes::forestTake)), wait(MONITORS_ROUND));
        }
        then(girlSays(2), girlSays(3));
        if (tv != null) {
            then(wait(10), call(TvGirlMonitors::type), f -> TvGirlMonitors.sent() || f > MONITORS_TYPE_MOST * speed, wait(MONITORS_ERROR),
                    cue(null), call(() -> TvGirlMonitors.off(screen)));
        }
        then(girlSays(4), girlSays(5), girlSays(6));
        if (tv != null) {
            then(call(() -> {
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    net.minecraft.world.phys.Vec3 shot = machine(MACHINE_SHOT), eyes = player.getEyePosition();
                    ForestStoryClient.cinematic(eyes, eyes.lerp(shot, 0.5).add(0, 5, 0), shot, screen, machine(MACHINE_LOOK),
                            MONITORS_GLIDE * 1000L / 60);
                }
            }), wait(MONITORS_GLIDE), call(TvGirlEdit::start), f -> TvGirlEdit.done() || f > MONITORS_EDIT_MOST * speed, wait(MONITORS_EDIT_HOLD));
        }
        then(girlSays(7), call(TvGirlEdit::fade));
        if (tv != null) {
            // (Its window gone first.)
            then(wait(60));
        }
        then(call(ForestStoryClient::endCinematic), call(ForestStoryClient::unfocus));
    }

    /** After her monitors' scene, touched again: TV GIRL looks out and reminds OMORI of the machine. */
    private void tvGirlRemind() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        then(message(Component.literal("TV GIRL"), storyLine("tv_girl.remind.0")), call(ForestStoryClient::unfocus));
    }

    /** TV GIRL's lines in her REMOTE EXECUTOR's talk (for now: the user writes them later). */
    private static final int EXECUTOR_LINES = 3;

    /**
     * OMORI has her REMOTE EXECUTOR, touched again: TV GIRL talks it through (the first time: only then can it be used,
     * LadderStory.finished); after that, a word of hers ({@code again}).
     */
    private void tvGirlExecutor(boolean again) {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        if (again) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.executor_again.0")));
        } else {
            for (int i = 0; i < EXECUTOR_LINES; i++) {
                then(message(Component.literal("TV GIRL"), storyLine("tv_girl.executor." + i)));
            }
        }
        then(call(ForestStoryClient::unfocus));
    }

    /**
     * Her REMOTE EXECUTOR used once, touched again: TV GIRL asks if OMORI saw how cool it is; more to come as she learns
     * how this world works; meanwhile, come to her to see others' gameplay (LadderStory.finished: her offer from now on).
     */
    private void tvGirlCool() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        then(message(Component.literal("TV GIRL"), storyLine("tv_girl.cool.0")),
                message(Component.literal("TV GIRL"), storyLine("tv_girl.cool.1")), call(ForestStoryClient::unfocus));
    }

    /** YES to some gameplay: the camera's glide up to her screen (frames), and where it ends (the house's pixels: before it, filling the view). */
    private static final int TV_ZOOM = 50;
    private static final net.minecraft.world.phys.Vec3 TV_ZOOM_TO = new net.minecraft.world.phys.Vec3(0, 30, 17 + 12);

    /**
     * After her word on it, touched again: nothing new yet; does OMORI want to see some sick gameplay? NO: "Boring...".
     * YES: the camera glides up to her screen, into it: her TV's channels (TvStreamClient: once this is over).
     */
    private void tvGirlGameplay() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        net.minecraft.world.phys.Vec3 screen = tv == null ? null : TvHouseRenderer.world(tv, TV_SCREEN);
        if (screen != null) {
            then(call(() -> ForestStoryClient.focus(screen, 30)));
        }
        girlComes();
        then(message(Component.literal("TV GIRL"), storyLine("tv_girl.gameplay.0"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice != 0 || tv == null) {
                now(message(Component.literal("TV GIRL"), storyLine("tv_girl.gameplay.no")), call(ForestStoryClient::unfocus));
                return;
            }
            now(call(() -> {
                var player = Minecraft.getInstance().player;
                if (player != null) {
                    TvStreamClient.zoom();
                    ForestStoryClient.cinematic(player.getEyePosition(), TvHouseRenderer.world(tv, TV_ZOOM_TO), screen, TV_ZOOM * 1000L / 60);
                }
            }), wait(TV_ZOOM), call(() -> TvStreamClient.lookInto(tv)));
        }));
    }

    /**
     * Her word on DADDY LONGLEGS due (ForestStoryClient: "fx:tv_girl_daddy", the server's, just before her scene: the first
     * time this player talks to her since he came to the playground, headspace/DaddyLongLegs.tvGirlAsks).
     */
    private static boolean girlOnDaddy;

    public static void girlOnDaddy() {
        girlOnDaddy = true;
    }

    /** TV GIRL coming to her screen; if her word on DADDY LONGLEGS is due, it first (then what she says as ever). */
    private void girlComes() {
        then(wait(TV_GIRL_COMES));
        if (girlOnDaddy) {
            girlOnDaddy = false;
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.daddy")));
        }
    }

    /** TV GIRL's line {@code n} in her monitors' scene (her name over it). */
    private Step girlSays(int n) {
        return message(Component.literal("TV GIRL"), storyLine("tv_girl.monitors." + n));
    }

    /** A point of the RECYCLING MACHINE's model in the world. */
    private static net.minecraft.world.phys.Vec3 machine(net.minecraft.world.phys.Vec3 px) {
        return com.omori.omorimod.recycle.RecycleMachine.world(px.x, px.y, px.z);
    }

    /**
     * Her cameras going round: other players' about (each from their eyes, behind them, before them), else OMORI's from
     * all round (before it, beside it, high over it, its own eyes, far off).
     */
    private static List<TvGirlMonitors.Take> monitorTakes() {
        Minecraft mc = Minecraft.getInstance();
        var me = mc.player;
        List<TvGirlMonitors.Take> takes = new java.util.ArrayList<>();
        if (me == null || mc.level == null) {
            return takes;
        }
        List<? extends net.minecraft.world.entity.player.Player> others = mc.level.players().stream()
                .filter(p -> p != me && !p.isSpectator()).limit(4).toList();
        if (!others.isEmpty()) {
            for (var other : others) {
                takes.add(new TvGirlMonitors.Take(TvGirlMonitors.eyes(other), 2000));
                takes.add(new TvGirlMonitors.Take(TvGirlMonitors.behind(other), 2000));
                takes.add(new TvGirlMonitors.Take(TvGirlMonitors.before(other), 2000));
            }
        } else {
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.before(me), 2200));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.aside(me), 2000));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.over(me), 2000));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.eyes(me), 1600));
            takes.add(new TvGirlMonitors.Take(TvGirlMonitors.far(me), 2200));
        }
        return takes;
    }

    /** Somewhere in the VAST FOREST (nowhere found: far off behind OMORI). */
    private static TvGirlMonitors.Take forestTake() {
        TvFeed.Shot shot = TvGirlMonitors.forest(RANDOM);
        var me = Minecraft.getInstance().player;
        return new TvGirlMonitors.Take(shot != null || me == null ? shot : TvGirlMonitors.far(me), 2400);
    }

    /** It has TV GIRL do her moves for that (a key of tv_house/tv_girl.json's lines, after story's; null: none). */
    private Step cue(@Nullable String key) {
        return call(() -> girlCue = key == null ? null : STORY + key);
    }

    /** What it has TV GIRL do besides its lines' moves (a key of her moves), or null. */
    @Nullable
    public String girlCue() {
        return girlCue;
    }

    /** The house nearest OMORI, or null (none near). */
    @Nullable
    private static com.omori.omorimod.headspace.TvHouseEntity nearestTv() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }
        com.omori.omorimod.headspace.TvHouseEntity nearest = null;
        for (var tv : player.level().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class, player.getBoundingBox().inflate(24))) {
            if (nearest == null || tv.distanceToSqr(player) < nearest.distanceToSqr(player)) {
                nearest = tv;
            }
        }
        return nearest;
    }

    /** Her lines at her TV about the vulnerability (LadderStory, "tv_girl_vulnerability"). */
    private static final int VULNERABILITY_LINES = 5;
    /** With "Mari?" there, what is said after (who says each: hers, or TV GIRL's). */
    private static final boolean[] VULNERABILITY_MARI_SAYS = {true, false, true};

    /**
     * TV GIRL's house touched after STRANGER (her call: ForestScenes.stranger; the user's, 2026-12-26): a vulnerability in
     * the code, hidden down below, connected to the house OMORI just got into; OMORI's job to find it and bring it back, for
     * her to get full access and replace the anomaly colliding with their world. With "Mari?" there ({@code mari}): so close
     * to seeing everyone again; "you are just repeating what I said"; "Rude..." (her face stern). Over: her sign gone.
     */
    private void tvGirlVulnerability(boolean mari) {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        for (int i = 0; i < VULNERABILITY_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.vulnerability." + i)));
        }
        if (mari) {
            for (int i = 0; i < VULNERABILITY_MARI_SAYS.length; i++) {
                then(message(VULNERABILITY_MARI_SAYS[i] ? null : Component.literal("TV GIRL"),
                        storyLine("tv_girl.vulnerability." + (VULNERABILITY_LINES + i))));
            }
        }
        then(call(ForestStoryClient::unfocus));
    }

    /** Her lines at her TV about what she made of the red sphere (LadderStory, "tv_girl_followups"). */
    private static final int FOLLOW_UPS_LINES = 5;
    /** ...and those she adds for one that has her REMOTE EXECUTOR (what she did to it, and to DADDY LONGLEGS's search). */
    private static final int FOLLOW_UPS_EXECUTOR_LINES = 2;

    /**
     * TV GIRL's house touched with the red sphere absorbed (LadderStory.touchTv; the user's): finally, she waited for
     * ages; she analysed all the code OMORI recovered; that ENERGY bar that charges when it gets hit was supposed to be
     * for strong follow-ups; their format was corrupted, so she remade them with what she had; they are used as its other
     * skills are, with no conventional outcome. To one that has her REMOTE EXECUTOR, two more (the user's, word for word but
     * for their spelling): the new thingy she added to it to go with "the weirdo" (PASSIVE CLEANUP, tvgirl/PassiveCleanup), and
     * his search timer sped up by 4 (DaddyLongLegs.fast). Over: OMORI has its follow-ups (LadderStory.finished), her sign gone.
     */
    private void tvGirlFollowUps() {
        boxLow = true;
        com.omori.omorimod.headspace.TvHouseEntity tv = nearestTv();
        if (tv != null) {
            then(call(() -> ForestStoryClient.focus(TvHouseRenderer.world(tv, TV_SCREEN), 30)));
        }
        girlComes();
        for (int i = 0; i < FOLLOW_UPS_LINES; i++) {
            then(message(Component.literal("TV GIRL"), storyLine("tv_girl.followups." + i)));
        }
        var player = Minecraft.getInstance().player;
        if (player != null && com.omori.omorimod.tvgirl.RemoteExecutor.has(player)) {
            for (int i = FOLLOW_UPS_LINES; i < FOLLOW_UPS_LINES + FOLLOW_UPS_EXECUTOR_LINES; i++) {
                then(message(Component.literal("TV GIRL"), storyLine("tv_girl.followups." + i)));
            }
        }
        then(sound(ModSounds.ITEM_GET, 1), message(storyLine("tv_girl.followups.got")), call(ForestStoryClient::unfocus));
    }
}
