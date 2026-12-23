package com.omori.omorimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A sequence's scene played out as OMORI's event page did (Bs.scene: PLAYGROUND's end, KEL's balls and AUBREY's hammer
 * for BASIL): its actors (the map's events in it, the one going along with OMORI, OMORI) standing as before it, then
 * moving, jumping, turning and through their pictures' frames at OMORI's 60 frames a second, its lines said (waited
 * for), its sounds, the screen shaken; and as it left them once over (or when coming back after it). Played as a film
 * (cinematic): its own camera, the player's HUD gone and nothing of his to do till it is over.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BlackSpaceScene {

    private BlackSpaceScene() {
    }

    /** One frame of OMORI's (ms). */
    private static final float FRAME_MS = 1000 / 60F;
    /** OMORI's own move speed (4: a tile in 16 frames). */
    private static final int PLAYER_SPEED = 4;

    /** Someone in it: their picture (sheet, its size, frame size, where their block starts), facing, frame, tile. */
    private static final class Actor {
        final String id;
        final String name;
        String sheet;
        int sw, sh, fw, fh, bx, by;
        int dir, pattern, standing;
        @Nullable
        int[] frame;
        /** Where they are going (tiles) and where they are drawn. */
        float x, y, realX, realY;
        int speed;
        final boolean walks;
        @Nullable
        int[] needsVar;
        int needsSwitch;
        /** Their route, how far through it, waiting (frames), walking to a tile (or null). */
        @Nullable
        JsonArray route;
        int at, wait;
        boolean repeat;
        @Nullable
        int[] walkingTo;
        /** A jump: frames left, its peak (OMORI's jumpPeak); how far through their walk's frames. */
        int jumpCount, jumpPeak;
        float walked;
        /** Facing as it is whatever way it goes (OMORI's Direction Fix); stepping through its frames standing still. */
        boolean fixed, steps;
        float opacity = 255, fading;
        boolean darker, trembling;
        int lowered;
        /** Coming down to the ground over the jump it is in (pixels under it in its picture's frame: a ball thrown); there after it. */
        int falling;
        int frames;

        Actor(String id, String name, boolean walks) {
            this.id = id;
            this.name = name;
            this.walks = walks;
        }

        void looks(JsonObject o) {
            sheet = o.get("sheet").getAsString();
            sw = o.get("sw").getAsInt();
            sh = o.get("sh").getAsInt();
            fw = o.get("fw").getAsInt();
            fh = o.get("fh").getAsInt();
            bx = o.get("bx").getAsInt();
            by = o.get("by").getAsInt();
        }

        void at(float tx, float ty) {
            x = realX = tx;
            y = realY = ty;
            walkingTo = null;
            jumpCount = 0;
        }

        /**
         * Where someone stands who is on no tile's middle (OMORI, walking as in Minecraft): going to the middle of the tile
         * it is on. (OMORI's moves go from tile to tile: from between two, "to (10, 24)" was never there, OMORI going to and
         * fro past it for ever and the scene never over; the user, 2026-12-22: "la animacion bugea al jugador y mantiene las
         * teclas presionadas del jugador al iniciar la animacion".)
         */
        void standing(float tx, float ty) {
            at(Math.round(tx), Math.round(ty));
            realX = tx;
            realY = ty;
        }

        boolean moving() {
            return jumpCount > 0 || realX != x || realY != y;
        }

        boolean routeDone() {
            return route == null || !repeat && at >= route.size() && wait <= 0 && walkingTo == null && !moving();
        }

        float jumpHeight() {
            return jumpCount <= 0 ? 0 : (jumpPeak * jumpPeak - (jumpCount - jumpPeak) * (jumpCount - jumpPeak)) / 2F;
        }

        /** How far under its tile's middle its picture is drawn (pixels): what is under its feet in it, and a ball come down. */
        float down() {
            return lowered + under(sheet) + (jumpCount <= 0 ? falling : falling * (1 - jumpCount / (2F * jumpPeak)));
        }
    }

    /**
     * The pixels of nothing under someone's feet in their picture's frames: AUBREY's with her bat are 64 px, her feet on
     * their row 56 (drawn from the frame's bottom she floated, before the scene and after it: the user, 2026-12-23).
     */
    public static int under(@Nullable String sheet) {
        return "tag_aubrey_hammer".equals(sheet) ? 7 : 0;
    }

    /** A scene of one map: its event, actors, what it does next, and how far it is (not yet, PENDING, running, over). */
    private static final class Played {
        final int map;
        final String key;
        final JsonArray ops;
        final Map<String, Actor> actors = new LinkedHashMap<>();
        final Map<Integer, Integer> vars = new HashMap<>();
        final Set<Integer> switches = new HashSet<>();
        int pc, wait;
        boolean saying, started, pending, over, followerThere = true;
        /** Whether who goes along in it ("follower") is there of its own, before it begins too. */
        boolean waits;
        @Nullable
        String waitingFor;
        long ticked;
        /** Who OMORI's screen is on (watched from so many tiles south of them), or null; a ride's length (frames, or 0), how far in. */
        @Nullable
        String camera;
        int cameraBack, ends, elapsed;
        /**
         * A ride or its arrival (its end told to the server, OMORI drawn on the raft and not where he is meanwhile, its
         * actors gone once it is over); whether its arrival follows (the screen kept black after it); told already.
         */
        boolean film, continues, reported;
        /** Map events not there while it plays (its landing's raft, the raft coming in instead). */
        final Set<String> hiding = new HashSet<>();
        /** Waiting for someone to be at least so far east (tiles), or null. */
        @Nullable
        String untilWho;
        float untilX;
        /** Its arrival: where OMORI is kept meanwhile; a ride: the server asked to take him back to its start. */
        @Nullable
        Vec3 pin;
        boolean backAsked;
        /**
         * Seen by OMORI, out of its own eyes (PLAYGROUND's; the user, 2026-12-23: "la camara de la animacion sea en primera
         * persona del jugador mirando desde el frente"): so far aside and back from its tile's middle (tiles); or null.
         */
        @Nullable
        final float[] eyes;

        Played(int map, String key, JsonObject scene) {
            this.map = map;
            this.key = key;
            this.ops = scene.getAsJsonArray("ops");
            this.eyes = scene.has("eyes") ? new float[]{scene.getAsJsonArray("eyes").get(0).getAsFloat(), scene.getAsJsonArray("eyes").get(1).getAsFloat()} : null;
            if (scene.has("hides")) {
                scene.getAsJsonArray("hides").forEach(h -> hiding.add(h.getAsString()));
            }
            for (Map.Entry<String, JsonElement> v : scene.getAsJsonObject("vars").entrySet()) {
                vars.put(Integer.parseInt(v.getKey()), v.getValue().getAsInt());
            }
            for (JsonElement e : scene.getAsJsonArray("actors")) {
                JsonObject o = e.getAsJsonObject();
                Actor a = new Actor(o.get("id").getAsString(), o.get("name").getAsString(), o.get("walks").getAsBoolean());
                if (o.has("sheet")) {
                    a.looks(o);
                }
                a.dir = o.get("dir").getAsInt();
                a.pattern = a.standing = o.get("pattern").getAsInt();
                a.at(o.get("x").getAsInt(), o.get("y").getAsInt());
                a.speed = o.get("speed").getAsInt();
                a.fixed = o.has("fixed") && o.get("fixed").getAsBoolean();
                a.steps = o.has("steps") && o.get("steps").getAsBoolean();
                if (o.has("needsVar")) {
                    a.needsVar = new int[]{o.getAsJsonArray("needsVar").get(0).getAsInt(), o.getAsJsonArray("needsVar").get(1).getAsInt()};
                }
                a.needsSwitch = o.has("needsSwitch") ? o.get("needsSwitch").getAsInt() : 0;
                actors.put(a.id, a);
            }
            if (scene.has("follower")) {
                // (Who is in it with nobody having brought him: PLAYGROUND's BASIL, waiting there.)
                JsonObject o = scene.getAsJsonObject("follower");
                Actor a = new Actor("follower", "", true);
                a.looks(o);
                a.dir = o.get("dir").getAsInt();
                a.pattern = a.standing = 1;
                a.speed = PLAYER_SPEED;
                a.at(o.get("x").getAsInt(), o.get("y").getAsInt());
                actors.put(a.id, a);
                waits = true;
            }
        }

        boolean shown(Actor a) {
            if (a.id.equals("player")) {
                return false;
            }
            if (a.id.equals("follower")) {
                return (started || waits) && followerThere;
            }
            return (a.needsVar == null || vars.getOrDefault(a.needsVar[0], 0) >= a.needsVar[1])
                    && (a.needsSwitch == 0 || switches.contains(a.needsSwitch)) && a.opacity > 0;
        }
    }

    @Nullable
    private static Played played;

    /** Nothing played yet (coming into a sequence). */
    public static void clear() {
        played = null;
    }

    /** That event's scene, to be played once nothing is said (BlackSpaceEffectPayload.SCENE). */
    public static void start(BlackSpaceSequence sequence, BlackSpaceSequence.Event event) {
        played = new Played(sequence.map(), event.key(sequence.map()), event.scene());
        played.pending = true;
    }

    /** A sequence's ride (BlackSpaceEffectPayload.RIDE), or its arrival: its scene, on its own map, so long. */
    public static void startRide(BlackSpaceSequence.Ride ride) {
        played = new Played(ride.map(), "ride", ride.scene());
        played.pending = true;
        played.ends = ride.ends();
        played.film = true;
        played.continues = ride.arrival() != null;
    }

    /** For tests: whether a scene is being played now (cinematic), and whether this map's is over. */
    public static boolean running() {
        return cinematic();
    }

    /**
     * Whether a scene is being played as a film now: started and not over (a ride: until its end, the raft going on and
     * on till then), OMORI still on its map. Meanwhile its own camera (OMORI's screen, {@link #onRenderFrame}), and
     * nothing of the player's to do (CinematicScreen) nor shown (Cinematic).
     */
    public static boolean cinematic() {
        Played p = played;
        Minecraft mc = Minecraft.getInstance();
        if (p == null || !p.started || mc.player == null || !BlackSpaceClient.inSequence()
                || Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) != p.map) {
            return false;
        }
        return p.film ? !filmDone(p) : !p.over;
    }

    /** Whether a scene is being played now that OMORI sees out of its own eyes. */
    public static boolean ownEyes() {
        return played != null && played.eyes != null && cinematic();
    }

    /** For tests: whether the last ride (or its arrival) was played to its end before the server went on. */
    public static boolean rideSeenToEnd() {
        return played != null && played.film && played.reported;
    }

    /** For tests: whether what is played now is a ride's arrival (on the sequence's own map, OMORI coming in on the raft). */
    public static boolean arriving() {
        return played != null && played.film && played.ends <= 0;
    }

    /** A ride (or its arrival) played to its end: the raft at the river's far end (or in), all of it said and done. */
    private static boolean filmDone(Played p) {
        return p.elapsed >= p.ends && p.pc >= p.ops.size() && p.wait <= 0 && !p.saying && p.untilWho == null && p.waitingFor == null;
    }

    public static boolean over(int map) {
        return played != null && played.map == map && played.over;
    }

    /** For tests: who of the scene there is seen now (their events' names; the one going along with OMORI: "follower"). */
    public static List<String> shown() {
        List<String> out = new ArrayList<>();
        if (played != null) {
            for (Actor a : played.actors.values()) {
                if (played.shown(a) && a.sheet != null) {
                    out.add(a.id.equals("follower") ? "follower" : a.name);
                }
            }
        }
        return out;
    }

    /** Whether that map's event is drawn by its scene instead (one of its actors). */
    public static boolean hides(BlackSpaceSequence sequence, String name) {
        Played p = forMap(sequence);
        if (p == null) {
            return false;
        }
        if (p.film && p.hiding.contains(name) && !filmDone(p)) {
            return true;
        }
        for (Actor a : p.actors.values()) {
            if (a.name.equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the one going along with OMORI is the scene's now (in it, or gone after it). */
    public static boolean ownsFollower(int map) {
        return played != null && played.map == map && played.started;
    }

    /** The scene of that map as it is now: not played yet, being played, or over (also coming back after it). */
    @Nullable
    private static Played forMap(BlackSpaceSequence sequence) {
        if (played != null && played.map == sequence.map()) {
            return played;
        }
        for (BlackSpaceSequence.Event e : sequence.events()) {
            if (e.scene() == null) {
                continue;
            }
            played = new Played(sequence.map(), e.key(sequence.map()), e.scene());
            if (BlackSpaceClient.wasSwitched(e.key(sequence.map())) || BlackSpace.clientProgress.keyFound(sequence.index())) {
                // (Over before coming back: as it left them.)
                played.started = true;
                finish(played);
            }
            return played;
        }
        return null;
    }

    /** The scene's actors where they are now, its next frames played first. */
    static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, BlackSpaceSequence sequence) {
        Played p = forMap(sequence);
        if (p != null) {
            draw(pose, buffers, camera, p, sequence);
        }
    }

    /** The same on a map with no sequence of its own, a ride's (RAFT STUMP). */
    static void drawRide(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, int map) {
        if (played != null && played.map == map) {
            draw(pose, buffers, camera, played, null);
        }
    }

    private static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Played p, @Nullable BlackSpaceSequence sequence) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        long now = Util.getMillis();
        if (p.pending && mc.screen == null && BlackSpaceClient.quiet()) {
            p.pending = false;
            p.started = true;
            p.ticked = now;
            Actor follower = new Actor("follower", "", true);
            BlackSpaceSequence.Sprite looks = sequence == null || p.waits ? null : BlackSpaceClient.followerLooks(sequence);
            if (looks != null) {
                follower.sheet = looks.sheet();
                follower.sw = looks.sw();
                follower.sh = looks.sh();
                follower.fw = looks.fw();
                follower.fh = looks.fh();
                follower.bx = looks.frames()[0][0];
                follower.by = looks.frames()[0][1];
                follower.dir = 2;
                follower.pattern = follower.standing = 1;
                follower.speed = PLAYER_SPEED;
                Vec3 at = BlackSpaceClient.followerAt();
                Vec3 from = at != null ? at : mc.player.position();
                follower.standing(Headspace.tileX(p.map, from.x) - 0.5F, Headspace.tileY(p.map, from.z) - 0.5F);
                p.actors.put("follower", follower);
            }
            Actor player = new Actor("player", "", false);
            player.speed = PLAYER_SPEED;
            player.standing(Headspace.tileX(p.map, mc.player.getX()) - 0.5F, Headspace.tileY(p.map, mc.player.getZ()) - 0.5F);
            player.dir = 8;
            p.actors.put("player", player);
            if (!p.film) {
                // (Whatever he was doing, over: no key held on into it, no step nor jump of his going on under it.)
                net.minecraft.client.KeyMapping.releaseAll();
                still(mc.player);
            }
        }
        if (p.started && (!p.over || p.actors.values().stream().anyMatch(a -> a.repeat))) {
            // (Over, but someone going on and on: RAFT STUMP's raft down its river.)
            int frames = (int) Math.min(30, (now - p.ticked) / FRAME_MS);
            p.ticked += (long) (frames * FRAME_MS);
            for (int f = 0; f < frames; f++) {
                frame(p, mc);
            }
        }
        HsWorld.Placement place = HsWorld.placement(p.map);
        for (Actor a : p.actors.values()) {
            // (A ride's raft gone with it, once over.)
            if (!p.shown(a) || a.sheet == null || p.film && p.reported) {
                continue;
            }
            if (p.map == com.omori.omorimod.friends.FriendsFight.MAP && FRIENDS.contains(a.name)
                    && com.omori.omorimod.client.friends.FriendsClient.takenOver()) {
                // (KEL?, AUBREY? and HERO? themselves there now, or beaten.)
                continue;
            }
            int u, v;
            if (a.frame != null) {
                u = a.frame[0] * a.fw;
                v = a.frame[1] * a.fh;
            } else {
                u = a.bx + Mth.clamp(a.pattern == 3 ? 1 : a.pattern, 0, 2) * a.fw;
                v = a.by + Math.max(0, a.dir / 2 - 1) * a.fh;
            }
            Vec3 feet = new Vec3(place.blockX(0) + 2 * (a.realX + 0.5), place.y() + 1, place.blockZ(0) + 2 * (a.realY + 0.5));
            float alpha = a.opacity / 255;
            float right = a.trembling ? (a.frames % 2 == 0 ? 1 : -1) : 0;
            BlackSpaceClient.standingFrame(pose, buffers, camera, feet, OmoriSprites.rl("textures/blackspace/characters/" + a.sheet + ".png"),
                    a.sw, a.sh, u, v, a.fw, a.fh, right, a.jumpHeight() - a.down(), 0, 2, false, alpha, a.darker ? 0.35F : 1);
        }
    }

    private static final Set<String> FRIENDS = Set.of("KEL", "AUBREY", "HERO");

    /** For tests: how far over the ground that one's picture's lowest pixel is drawn (its feet, a ball's bottom), in pixels, or NaN. */
    public static float overGround(String name, int bottomRow) {
        if (played != null) {
            for (Actor a : played.actors.values()) {
                if (a.name.equals(name) && a.sheet != null) {
                    return a.jumpHeight() - a.down() + a.fh - 1 - bottomRow;
                }
            }
        }
        return Float.NaN;
    }

    /** One of OMORI's frames of it: what it does next (unless waiting), then everyone's moves. */
    private static void frame(Played p, Minecraft mc) {
        if (p.wait > 0) {
            p.wait--;
        }
        if (p.saying && BlackSpaceClient.quiet()) {
            p.saying = false;
        }
        if (p.waitingFor != null && (p.actors.get(p.waitingFor) == null || p.actors.get(p.waitingFor).routeDone())) {
            p.waitingFor = null;
        }
        if (p.untilWho != null && (p.actors.get(p.untilWho) == null || p.actors.get(p.untilWho).realX >= p.untilX)) {
            p.untilWho = null;
        }
        while (p.pc < p.ops.size() && p.wait <= 0 && !p.saying && p.waitingFor == null && p.untilWho == null) {
            run(p, p.ops.get(p.pc++).getAsJsonObject(), mc, false);
        }
        for (Actor a : p.actors.values()) {
            move(p, a, mc, false);
        }
        watch(p, mc);
        p.elapsed++;
        if (p.eyes != null && p.actors.containsKey("player")) {
            place(p, p.actors.get("player"), mc);
        }
        if (p.film && !p.reported && filmDone(p)) {
            // (Seen to its end, all of it said, the screen black: the server goes on, to its arrival or the room.)
            p.reported = true;
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.omori.omorimod.network.RideOverPayload());
        }
        if (p.pc >= p.ops.size() && p.wait <= 0 && !p.saying && p.waitingFor == null && p.untilWho == null
                && p.actors.values().stream().allMatch(a -> a.routeDone() || a.repeat)) {
            if (!p.over && !p.film) {
                // (Seen to its end: what comes after it there, friends/FriendsFight.)
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.omori.omorimod.network.SceneOverPayload());
            }
            p.over = true;
        }
    }

    /** As it leaves them once over, at once (nothing heard nor said): coming back after it. */
    private static void finish(Played p) {
        Minecraft mc = Minecraft.getInstance();
        for (JsonElement op : p.ops) {
            run(p, op.getAsJsonObject(), mc, true);
            for (Actor a : p.actors.values()) {
                for (int guard = 0; guard < 2000 && !a.routeDone(); guard++) {
                    move(p, a, mc, true);
                }
            }
        }
        p.wait = 0;
        p.saying = false;
        p.waitingFor = null;
        p.over = true;
    }

    private static void run(Played p, JsonObject op, Minecraft mc, boolean quietly) {
        switch (op.get("op").getAsString()) {
            case "wait" -> p.wait = quietly ? 0 : op.get("frames").getAsInt();
            case "say" -> {
                if (!quietly) {
                    List<String[]> lines = new ArrayList<>();
                    for (JsonElement l : op.getAsJsonArray("lines")) {
                        lines.add(new String[]{l.getAsJsonArray().get(0).getAsString(), l.getAsJsonArray().get(1).getAsString()});
                    }
                    BlackSpaceClient.sayHere(lines);
                    p.saying = true;
                }
            }
            case "se" -> {
                if (!quietly) {
                    play(mc, op.getAsJsonObject("sound"));
                }
            }
            case "shake" -> {
                if (!quietly) {
                    // (OMORI's Shake Screen: so strong, so fast, so long.)
                    CameraShake.shake((long) (op.get("frames").getAsInt() * FRAME_MS), (long) (600F / op.get("speed").getAsInt()),
                            op.get("power").getAsInt() * 0.5F, true);
                }
            }
            case "place" -> {
                Actor a = p.actors.get(op.get("who").getAsString());
                if (a != null) {
                    a.at(op.get("x").getAsInt(), op.get("y").getAsInt());
                }
            }
            case "route" -> {
                Actor a = p.actors.get(op.get("who").getAsString());
                if (a != null) {
                    a.route = op.getAsJsonArray("moves");
                    a.at = 0;
                    a.wait = 0;
                    a.repeat = op.get("repeat").getAsBoolean();
                    if (op.get("wait").getAsBoolean() && !quietly) {
                        p.waitingFor = a.id;
                    }
                }
            }
            case "var" -> p.vars.put(op.get("id").getAsInt(), op.get("value").getAsInt());
            case "switch" -> {
                if (op.get("on").getAsBoolean()) {
                    p.switches.add(op.get("id").getAsInt());
                } else {
                    p.switches.remove(op.get("id").getAsInt());
                }
            }
            case "followerGone" -> p.followerThere = false;
            case "followerThere" -> p.followerThere = true;
            case "until" -> {
                // (Waiting till someone is so far east: the raft at the river's far end.)
                if (!quietly) {
                    p.untilWho = op.get("who").getAsString();
                    p.untilX = op.get("x").getAsFloat();
                }
            }
            case "fade" -> {
                // (OMORI's Fadeout Screen / Fadein Screen.)
                if (!quietly) {
                    BlackSpaceClient.fade(op.get("out").getAsBoolean(), (long) (op.get("frames").getAsInt() * FRAME_MS));
                }
            }
            case "camera" -> {
                p.camera = op.has("who") && p.actors.containsKey(op.get("who").getAsString()) ? op.get("who").getAsString() : null;
                p.cameraBack = op.has("back") ? op.get("back").getAsInt() : 0;
                if (p.camera != null && mc.player != null && !quietly && p.eyes == null) {
                    // (OMORI watching it, facing north, as OMORI's screen shows it.)
                    mc.player.setYRot(180);
                }
            }
            default -> {
            }
        }
    }

    /** One frame of someone: a jump or a step going on, else the next of their route's moves. */
    private static void move(Played p, Actor a, Minecraft mc, boolean quietly) {
        a.frames++;
        if (a.fading > 0) {
            a.opacity = Math.max(0, a.opacity - a.fading);
        }
        if (a.steps && !a.moving()) {
            // (OMORI's Stepping: through its frames standing still, the raft on the water.)
            a.walked += 1;
            if (a.walked >= (9 - a.speed) * 3) {
                a.walked = 0;
                a.pattern = (a.pattern + 1) % 4;
            }
        }
        if (a.jumpCount > 0) {
            a.jumpCount = quietly ? 0 : a.jumpCount - 1;
            a.realX = quietly ? a.x : (a.realX * a.jumpCount + a.x) / (a.jumpCount + 1);
            a.realY = quietly ? a.y : (a.realY * a.jumpCount + a.y) / (a.jumpCount + 1);
            place(p, a, mc);
            return;
        }
        if (a.realX != a.x || a.realY != a.y) {
            float step = quietly ? 1000 : (float) (Math.pow(2, a.speed) / 256);
            a.realX = a.realX < a.x ? Math.min(a.x, a.realX + step) : Math.max(a.x, a.realX - step);
            a.realY = a.realY < a.y ? Math.min(a.y, a.realY + step) : Math.max(a.y, a.realY - step);
            if (a.walks || a.steps) {
                // (OMORI's walk: its frames 0, 1, 2, 1 on, each (9 - speed) * 3 frames, half again as fast walking.)
                a.walked += 1.5F;
                if (a.walked >= (9 - a.speed) * 3) {
                    a.walked = 0;
                    a.pattern = (a.pattern + 1) % 4;
                }
            }
            place(p, a, mc);
            return;
        }
        if (a.walks && !a.steps && a.pattern != a.standing && a.walkingTo == null) {
            a.pattern = a.standing;
        }
        if (a.walkingTo != null) {
            if (a.x == a.walkingTo[0] && a.y == a.walkingTo[1]) {
                a.walkingTo = null;
            } else {
                float dx = a.walkingTo[0] - a.x, dy = a.walkingTo[1] - a.y;
                step(a, Math.abs(dx) >= Math.abs(dy) ? dx > 0 ? 6 : 4 : dy > 0 ? 2 : 8, true);
                return;
            }
        }
        if (a.wait > 0) {
            a.wait = quietly ? 0 : a.wait - 1;
            return;
        }
        while (a.route != null && a.walkingTo == null && !a.moving() && a.wait <= 0) {
            if (a.at >= a.route.size()) {
                if (!a.repeat || a.route.isEmpty() || quietly) {
                    return;
                }
                a.at = 0;
            }
            JsonObject m = a.route.get(a.at++).getAsJsonObject();
            switch (m.get("op").getAsString()) {
                case "step" -> step(a, m.get("dir").getAsInt(), true);
                case "back" -> step(a, 10 - a.dir, false);
                case "jump" -> jump(a, m.get("dx").getAsInt(), m.get("dy").getAsInt());
                case "jumpTo" -> jump(a, m.get("x").getAsInt() - Math.round(a.x), m.get("y").getAsInt() - Math.round(a.y));
                case "to" -> a.walkingTo = new int[]{m.get("x").getAsInt(), m.get("y").getAsInt()};
                case "wait" -> a.wait = quietly ? 0 : m.get("frames").getAsInt();
                case "face" -> {
                    if (!a.fixed) {
                        a.dir = m.get("dir").getAsInt();
                    }
                }
                case "fix" -> a.fixed = m.get("on").getAsBoolean();
                case "facePlayer" -> {
                    Actor omori = p.actors.get("player");
                    if (omori != null && !a.fixed) {
                        float dx = omori.x - a.x, dy = omori.y - a.y;
                        a.dir = Math.abs(dx) > Math.abs(dy) ? dx > 0 ? 6 : 4 : dy > 0 ? 2 : 8;
                    }
                }
                case "speed" -> a.speed = m.get("speed").getAsInt();
                case "image" -> a.looks(m);
                case "frame" -> a.frame = m.has("col") ? new int[]{m.get("col").getAsInt(), m.get("row").getAsInt()} : null;
                case "opacity" -> a.opacity = m.get("value").getAsInt();
                case "blend" -> a.darker = m.get("mode").getAsInt() != 0;
                case "fade" -> a.fading = 255F / Math.max(1, m.get("frames").getAsInt());
                case "tremble" -> a.trembling = m.get("on").getAsBoolean();
                case "lower" -> a.lowered += m.get("px").getAsInt();
                case "fall" -> a.falling = m.get("px").getAsInt();
                case "se" -> {
                    if (!quietly) {
                        play(mc, m.getAsJsonObject("sound"));
                    }
                }
                default -> {
                }
            }
            if (a.id.equals("player") && !quietly) {
                place(p, a, mc);
            }
            if (quietly && (a.walkingTo != null || a.moving())) {
                // (At once: there.)
                if (a.walkingTo != null) {
                    a.x = a.walkingTo[0];
                    a.y = a.walkingTo[1];
                    a.walkingTo = null;
                }
                a.at(a.x, a.y);
                place(p, a, mc);
            }
        }
    }

    /** A tile on that way (turning that way, or backing away facing as before). */
    private static void step(Actor a, int dir, boolean turning) {
        if (turning && !a.fixed) {
            a.dir = dir;
        }
        a.x += dir == 6 ? 1 : dir == 4 ? -1 : 0;
        a.y += dir == 2 ? 1 : dir == 8 ? -1 : 0;
    }

    /** OMORI's jump: so high and so long by how far and how fast. */
    private static void jump(Actor a, int dx, int dy) {
        if ((dx != 0 || dy != 0) && !a.fixed) {
            a.dir = Math.abs(dx) > Math.abs(dy) ? dx > 0 ? 6 : 4 : dy > 0 ? 2 : 8;
        }
        a.x += dx;
        a.y += dy;
        int distance = (int) Math.round(Math.sqrt(dx * dx + dy * dy));
        a.jumpPeak = 10 + distance - a.speed;
        a.jumpCount = a.jumpPeak * 2;
    }

    /** OMORI himself where his actor is now, facing its way (he walks there in it; seen walking, from the film's camera). */
    private static void place(Played p, Actor a, Minecraft mc) {
        if (!a.id.equals("player") || mc.player == null || p.ends > 0) {
            return;
        }
        HsWorld.Placement place = HsWorld.placement(p.map);
        var player = mc.player;
        // (Seen out of its eyes: a little aside and back, stepping there as it begins, so that who is before it hides nobody.)
        float aside = p.eyes == null ? 0 : (float) Mth.smoothstep(Math.min(1, p.elapsed / EYES_STEP));
        player.setPos(place.blockX(0) + 2 * (a.realX + 0.5 + (p.eyes == null ? 0 : p.eyes[0] * aside)), player.getY(),
                place.blockZ(0) + 2 * (a.realY + 0.5 + (p.eyes == null ? 0 : p.eyes[1] * aside)));
        if (p.eyes != null) {
            // (Its look: onRenderFrame.)
            player.xo = player.xOld = player.getX();
            player.zo = player.zOld = player.getZ();
            return;
        }
        player.setYRot(a.dir == 8 ? 180 : a.dir == 2 ? 0 : a.dir == 4 ? 90 : -90);
        // (He is there now, not on his way there from where the last tick left him: he shook, seen so.)
        player.xo = player.xOld = player.getX();
        player.zo = player.zOld = player.getZ();
        player.yRotO = player.yHeadRot = player.yHeadRotO = player.yBodyRot = player.yBodyRotO = player.getYRot();
    }

    /** Nothing of his own moving him any more (he falls, if he was in the air). */
    private static void still(net.minecraft.client.player.LocalPlayer player) {
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        player.xxa = player.zza = 0;
        player.setSprinting(false);
    }

    /** Its steps back and aside, in frames; how fast its look turns to what there is to see (a share of what is left, a second). */
    private static final float EYES_STEP = 70, EYES_TURN = 3.2F;
    /** How much of its view is left then (what is seen as if nearer), and now: eased in and out. */
    private static final float EYES_ZOOM = 0.47F;
    private static float zoom = 1;
    private static long zoomed;

    @SubscribeEvent
    public static void onFov(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov event) {
        long now = Util.getMillis();
        zoom = Mth.lerp(1 - (float) Math.exp(-2.6F * Math.min(200, now - zoomed) / 1000F), zoom, ownEyes() ? EYES_ZOOM : 1);
        zoomed = now;
        if (zoom < 0.995F && event.usedConfiguredFov()) {
            event.setFOV(event.getFOV() * zoom);
        }
    }

    /** How high (blocks) what it looks at is over the ground: whoever stands there, about their middle. */
    private static final float EYES_LOOK = 1.0F;
    private static long looked;

    /** A frame of a scene seen out of OMORI's eyes: turned, little by little, to where OMORI's own screen was on. */
    private static void look(Played p, Minecraft mc) {
        Actor on = p.camera == null ? null : p.actors.get(p.camera);
        var player = mc.player;
        long now = Util.getMillis();
        float k = 1 - (float) Math.exp(-EYES_TURN * Math.min(200, now - looked) / 1000F);
        looked = now;
        HsWorld.Placement place = HsWorld.placement(p.map);
        Vec3 at = on == null ? player.getEyePosition().add(0, -0.4, -6)
                : new Vec3(place.blockX(0) + 2 * (on.realX + 0.5), place.y() + 1 + EYES_LOOK, place.blockZ(0) + 2 * (on.realY + 0.5));
        Vec3 to = at.subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        player.setYRot(player.getYRot() + Mth.wrapDegrees(yaw - player.getYRot()) * k);
        player.setXRot(Mth.lerp(k, player.getXRot(), pitch));
        player.yRotO = player.yHeadRot = player.yHeadRotO = player.yBodyRot = player.yBodyRotO = player.getYRot();
        player.xRotO = player.getXRot();
    }

    /** Each tick of a scene (not a ride: see watch): OMORI still but for where his actor takes him, his legs walking then. */
    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Played p = played;
        if (p == null || p.film || mc.player == null || !cinematic()) {
            return;
        }
        still(mc.player);
        Actor a = p.actors.get("player");
        if (a != null && a.jumpCount <= 0 && a.moving()) {
            mc.player.walkAnimation.update(1, 0.4F);
        }
    }

    /**
     * A ride: OMORI carried along under the camera (out of its sight), the world about it kept there (what is far from
     * him isn't sent to him). Walking pace: the server takes it as his own moving; back to the river's start (its
     * second time down it), the server takes him there (RideBackPayload). Its arrival: OMORI kept still on the landing
     * the server put him on (not falling through it before it is there for him).
     */
    private static void watch(Played p, Minecraft mc) {
        if (mc.player == null || !p.film || !cinematic()) {
            return;
        }
        if (p.ends <= 0) {
            if (p.pin == null) {
                p.pin = mc.player.position();
            }
            mc.player.setPos(p.pin);
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.resetFallDistance();
            return;
        }
        Actor on = p.camera == null ? null : p.actors.get(p.camera);
        if (on == null) {
            return;
        }
        HsWorld.Placement place = HsWorld.placement(p.map);
        Vec3 under = new Vec3(place.blockX(0) + 2 * (on.realX + 0.5), mc.player.getY(), place.blockZ(0) + 2 * (on.realY + p.cameraBack + 0.5));
        if (under.distanceTo(mc.player.position()) > FAR) {
            if (!p.backAsked) {
                p.backAsked = true;
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.omori.omorimod.network.RideBackPayload());
            }
            mc.player.setDeltaMovement(Vec3.ZERO);
            return;
        }
        p.backAsked = false;
        mc.player.setPos(under);
        mc.player.setDeltaMovement(Vec3.ZERO);
    }

    /** Further than this (blocks) from under the camera: not walked there (the server takes him). */
    private static final double FAR = 16;

    // ---------------------------------------------------------------- the film's camera

    /** OMORI's screen on the scene: a camera of its own, the player left where he is (CameraFix). */
    @Nullable
    private static Marker eye;
    /** With no one else's to be on: on OMORI, from so far south (tiles). */
    private static final int FILM_BACK = 5;
    /** ...and so high over his feet (blocks). */
    private static final float FILM_UP = 8;
    /** So far to one side and so high, to see past OMORI (blocks). */
    private static final float PAST_SIDE = 5.5F, PAST_UP = 5;
    /** The camera so high over the ground where whoever it is on stands, looking at them this high (blocks). */
    private static final float EYE_UP = 2.6F, LOOK_UP = 1.0F;

    /**
     * Each frame, before the world is drawn: while a scene is played as a film, its camera where OMORI's screen is now
     * (south of whoever it is on, looking north at them), nothing to do meanwhile (CinematicScreen; a line said shows
     * over it, then it again); once over, back in OMORI's own eyes, his to move again.
     */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            eye = null;
            return;
        }
        Played p = played;
        if (p != null && p.eyes != null && cinematic()) {
            if (mc.screen == null) {
                mc.setScreen(new CinematicScreen());
            }
            look(p, mc);
            ownEyes = true;
            return;
        }
        if (ownEyes) {
            ownEyes = false;
            if (mc.screen instanceof CinematicScreen) {
                mc.setScreen(null);
            }
        }
        if (!cinematic() || p == null) {
            if (eye != null) {
                if (mc.getCameraEntity() == eye) {
                    CameraFix.cameraOn(mc.player);
                }
                eye = null;
                if (mc.screen instanceof CinematicScreen) {
                    mc.setScreen(null);
                }
                if (BlackSpaceClient.fadedOut() && !(p != null && p.film && p.continues)) {
                    // (Over, its screen gone black: back from the black, OMORI where it left him. Not between a ride
                    // and its arrival.)
                    BlackSpaceClient.fade(false, (long) (FADE_BACK * FRAME_MS));
                }
            }
            return;
        }
        if (eye == null || eye.level() != mc.level) {
            eye = new Marker(EntityType.MARKER, mc.level);
        }
        if (mc.getCameraEntity() == mc.player) {
            // (Unless a test looks from elsewhere.)
            CameraFix.cameraOn(eye);
        }
        if (mc.screen == null) {
            mc.setScreen(new CinematicScreen());
        }
        Actor on = p.camera != null ? p.actors.get(p.camera) : p.actors.get("player");
        if (on == null) {
            return;
        }
        int back = p.camera != null ? p.cameraBack : FILM_BACK;
        HsWorld.Placement place = HsWorld.placement(p.map);
        double x = place.blockX(0) + 2 * (on.realX + 0.5), z = place.blockZ(0) + 2 * (on.realY + 0.5);
        double ground = place.y() + 1 + 2 * Headspace.map(p.map).level(Math.round(on.realX), Math.round(on.realY));
        // (On OMORI himself: from higher up, as OMORI's screen looks down on it, or his own back hides who is before him.)
        // (On another with OMORI there too: from one side and higher, or his back hides who he is talking to.)
        boolean past = p.camera != null && p.actors.containsKey("player");
        Vec3 from = new Vec3(x + (past ? PAST_SIDE : 0), ground + (p.camera == null ? FILM_UP : past ? PAST_UP : EYE_UP), z + 2 * back);
        Vec3 look = new Vec3(x, ground + LOOK_UP, z - (p.camera != null ? 0 : 4));
        Vec3 to = look.subtract(from);
        eye.moveTo(from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)),
                (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z))));
        eye.setOldPosAndRot();
    }

    /** Whether the last frame was of a scene seen out of OMORI's eyes. */
    private static boolean ownEyes;

    /** The screen back from a scene's black after it, so long (OMORI's frames: its Fadein Screen, slow). */
    private static final int FADE_BACK = 60;

    /** A ride (or its arrival) played: OMORI is on the raft (its picture), not where he is left meanwhile. */
    @SubscribeEvent
    public static void onRenderPlayer(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
        Played p = played;
        if (p != null && p.film && event.getEntity() == Minecraft.getInstance().player && cinematic()) {
            event.setCanceled(true);
        }
    }

    /** For tests: whether the film's camera is the one looked through. */
    public static boolean filmed() {
        Minecraft mc = Minecraft.getInstance();
        return eye != null && mc.getCameraEntity() == eye;
    }

    private static void play(Minecraft mc, JsonObject sound) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                "blackspace.se." + sound.get("name").getAsString())), sound.get("pitch").getAsInt() / 100F, sound.get("volume").getAsInt() / 100F));
    }

    /** OMORI stays put while it plays (only his actor moves him). */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!cinematic()) {
            return;
        }
        net.minecraft.client.player.Input input = event.getInput();
        input.forwardImpulse = input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
    }
}
