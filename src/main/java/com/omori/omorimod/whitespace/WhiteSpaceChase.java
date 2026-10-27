package com.omori.omorimod.whitespace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.WhiteSpaceChasePayload;
import com.omori.omorimod.network.WhiteSpaceFightPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chased into WHITE SPACE: someone who isn't an OMORI comes through a defeated OMORI's WHITE DOOR after it (OmoriDefeat,
 * battle/WhiteDoorEntity). The moment OMORI is there and someone after it has come, it is cut to (OMORI's arrival cut
 * short, as BASIL's photo falling cuts OMORI to WHITE SPACE in OMORI): OMORI's face, looking ahead, a second; then the
 * camera draws back from it, and whoever came is there, 20 blocks behind it (its own head had hidden them), the door
 * they came out of open behind them (its way back), while OMORI turns round to them, its arms relaxed, its knife in its
 * hand. Once each time an OMORI flees there and is followed. Everyone in WHITE SPACE sees it (whoever comes in
 * meanwhile, from where it has got to), and nobody moves, fights or uses anything meanwhile.
 * client/WhiteSpaceChaseClient plays it, from WhiteSpaceChasePayload. Then the fight: OMORI's boss music for everyone in
 * WHITE SPACE (its phase: its first, for now) until none who came is left in it (beaten or gone), then it fades away,
 * quiet, and WHITE SPACE's own comes back up (WhiteSpaceFightPayload, client/WhiteSpaceFightMusic).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WhiteSpaceChase {

    /**
     * Its timeline, in ticks from the cut: its glitch a moment (FLASH: OMORI's 11 frames), black (BLACK), OMORI's face
     * (FACE: a second), the camera drawing back as OMORI turns round (TURNED), held, over (END).
     */
    public static final int FLASH = 4, BLACK = 12, FACE = 32, TURNED = 92, END = 112;
    /** Whoever came: this far behind OMORI (blocks), side by side this far apart, 5 to a row, each row this much further back. */
    private static final double BEHIND = 20, APART = 2.2, ROW = 3;
    /** The door they came out of: this far behind them, this far aside (the camera's side: none of them in front of it). */
    private static final double DOOR_BEHIND = 4.5, DOOR_ASIDE = 3.3;
    /** Someone come after OMORI before it is in WHITE SPACE: given up on after this long (ticks). */
    private static final int WAIT_FOR_OMORI = 20 * 60;
    /**
     * After it, the fight (WhiteSpaceFightPayload; client/WhiteSpaceFightMusic): its boss music until none who came is left
     * in it; then the music fades away (FIGHT_FADE ticks), quiet (FIGHT_QUIET), WHITE SPACE's comes back up (FIGHT_BACK).
     */
    public static final int FIGHT_FADE = 100, FIGHT_QUIET = 200, FIGHT_BACK = 100;
    /** OMORI's boss fight's phase it is in: only its first for now (it can't be beaten in WHITE SPACE). */
    public static final int PHASE = 1;

    private static final class Chase {
        /** When it was first known of (game time): someone come after OMORI before it is there, it may never be. */
        final long created;
        /** Its door closes then: nobody comes after OMORI after that. */
        long until = Long.MAX_VALUE;
        /** OMORI in WHITE SPACE (come through its door). */
        boolean in;
        /** When it was cut to (game time), or -1: not yet. */
        long start = -1;
        boolean done;
        /** Its fight going on (from its end), and when it was over (game time), or -1. */
        boolean fighting;
        long fightOver = -1;
        /** Where OMORI stands meanwhile and the way it faced (whoever came is behind it). */
        Vec3 at = Vec3.ZERO;
        float yaw;
        /** Who came after it, in the order they came (their places). */
        final List<UUID> chasers = new ArrayList<>();
        /** Where everyone else in WHITE SPACE is kept meanwhile. */
        final Map<UUID, Vec3> kept = new HashMap<>();

        Chase(long created) {
            this.created = created;
        }
    }

    /** By the OMORI chased. */
    private static final Map<UUID, Chase> CHASES = new HashMap<>();

    private WhiteSpaceChase() {
    }

    /** OMORI come into WHITE SPACE through its door (OmoriDefeat), which stays open until {@code until}. */
    public static void fled(ServerPlayer omori, long until) {
        Chase c = CHASES.get(omori.getUUID());
        if (c == null || c.start >= 0) {
            // (Chased again: anew.)
            c = new Chase(omori.level().getGameTime());
            CHASES.put(omori.getUUID(), c);
        }
        c.until = until;
        c.in = true;
        if (!c.chasers.isEmpty()) {
            begin(omori, c);
        }
    }

    /** {@code chaser} come into WHITE SPACE through the door of the OMORI {@code omoriId} (battle/WhiteDoorEntity). */
    public static void chaserCame(ServerPlayer chaser, UUID omoriId) {
        if (JuiceUtil.isOmori(chaser) || chaser.getUUID().equals(omoriId)) {
            return;
        }
        // (Come before OMORI is there: it begins once it is.)
        Chase c = CHASES.computeIfAbsent(omoriId, id -> new Chase(chaser.level().getGameTime()));
        if (c.done) {
            return;
        }
        if (!c.chasers.contains(chaser.getUUID())) {
            c.chasers.add(chaser.getUUID());
        }
        ServerPlayer omori = omori(chaser.server, omoriId);
        if (c.start >= 0) {
            // Meanwhile: where it is, with the others; everyone told.
            place(chaser, c, c.chasers.indexOf(chaser.getUUID()));
            tell(chaser.serverLevel(), omoriId, c);
        } else if (c.in && omori != null && WhiteSpace.isIn(omori.level())) {
            begin(omori, c);
        }
    }

    // ---------------------------------------------------------------- /whitespace chase

    /** /whitespace chase: how many come after the OMORI, and when (game time). */
    private record Trial(int count, long comeAt) {
    }

    private static final Map<UUID, Trial> TRIALS = new HashMap<>();
    /** /whitespace chase's chasers (fake players, drawn by stand-ins on the clients), by the OMORI they came after. */
    private static final Map<UUID, List<FakePlayer>> MADE_UP = new HashMap<>();
    /** The most /whitespace chase makes come. */
    public static final int MOST_TRIED = 5;
    /** Its arrival shown this long (ticks) before they come, if it was not in WHITE SPACE yet; else this long. */
    private static final int TRY_AFTER_ARRIVAL = 100, TRY_AFTER = 20;
    /** They stay in its fight this long (ticks), then are gone (its music fading away after it). */
    private static final int TRIED_FIGHT = 30 * 20;

    /**
     * /whitespace chase: the OMORI chased into WHITE SPACE as if it had fled there through its door, by {@code count} who
     * aren't really there (made up, drawn as stand-ins): to WHITE SPACE first if it isn't there (its arrival, cut short
     * when they come), they come through a moment later. False: it isn't an OMORI.
     */
    public static boolean tryOut(ServerPlayer omori, int count) {
        if (!JuiceUtil.isOmori(omori)) {
            return false;
        }
        boolean there = WhiteSpace.isIn(omori.level());
        if (!there) {
            WhiteSpace.send(omori);
        }
        // (The door they came out of: its way back to where it was before WHITE SPACE.)
        OmoriDefeat.wayBackForChase(omori);
        TRIALS.put(omori.getUUID(), new Trial(Math.max(1, Math.min(MOST_TRIED, count)),
                omori.level().getGameTime() + (there ? TRY_AFTER : TRY_AFTER_ARRIVAL)));
        return true;
    }

    /** Time for /whitespace chase's chasers to come: through OMORI's (pretend) door, one after the other. */
    private static void tryNow(ServerPlayer omori, Trial trial) {
        ServerLevel level = omori.serverLevel();
        fled(omori, level.getGameTime() + 20 * 60);
        List<FakePlayer> made = MADE_UP.computeIfAbsent(omori.getUUID(), id -> new ArrayList<>());
        for (int i = 0; i < trial.count; i++) {
            String name = "Chaser" + (i + 1);
            FakePlayer chaser = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(
                    UUID.nameUUIDFromBytes((OmoriMod.MOD_ID + ":chaser:" + i).getBytes(java.nio.charset.StandardCharsets.UTF_8)), name));
            chaser.moveTo(WhiteSpace.SPAWN.x, WhiteSpace.SPAWN.y, WhiteSpace.SPAWN.z, 0, 0);
            if (!level.players().contains(chaser)) {
                level.players().add(chaser);
            }
            made.add(chaser);
            chaserCame(chaser, omori.getUUID());
        }
    }

    /** For tests: /whitespace chase's chasers after the OMORI gone now (not 30 seconds into its fight). */
    public static void leaveForTests(Player omori) {
        List<FakePlayer> made = MADE_UP.remove(omori.getUUID());
        Chase c = CHASES.get(omori.getUUID());
        for (FakePlayer chaser : made == null ? List.<FakePlayer>of() : made) {
            chaser.serverLevel().players().remove(chaser);
            if (c != null) {
                c.chasers.remove(chaser.getUUID());
            }
        }
    }

    /** Whether a chase is being played in {@code level} now (nobody moves or fights). */
    public static boolean playing(net.minecraft.world.level.Level level) {
        if (!WhiteSpace.isIn(level)) {
            return false;
        }
        for (Chase c : CHASES.values()) {
            if (c.start >= 0 && !c.done) {
                return true;
            }
        }
        return false;
    }

    /** For tests: when the OMORI's chase was cut to (game time), -1: not (yet). */
    public static long startedAt(Player omori) {
        Chase c = CHASES.get(omori.getUUID());
        return c == null ? -1 : c.start;
    }

    /** For tests: where whoever came {@code index}th after the OMORI stands. */
    public static Vec3 placeForTests(Player omori, int index) {
        Chase c = CHASES.get(omori.getUUID());
        return c == null ? Vec3.ZERO : spot(c, index);
    }

    /** The OMORI (or whoever) by its id: in the game, or a level's own (tests' fake players). */
    @Nullable
    private static ServerPlayer omori(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) {
            return p;
        }
        ServerLevel whiteSpace = server.getLevel(WhiteSpace.LEVEL);
        return whiteSpace != null && whiteSpace.getPlayerByUUID(id) instanceof ServerPlayer sp ? sp : null;
    }

    /** Cut to: OMORI where it is, whoever came behind it, the door they came out of behind them; everyone told. */
    private static void begin(ServerPlayer omori, Chase c) {
        ServerLevel level = omori.serverLevel();
        c.start = level.getGameTime();
        c.at = omori.position();
        c.yaw = omori.getYRot();
        put(omori, c.at, c.yaw);
        for (int i = 0; i < c.chasers.size(); i++) {
            ServerPlayer chaser = omori(level.getServer(), c.chasers.get(i));
            if (chaser != null && chaser.level() == level) {
                place(chaser, c, i);
            }
        }
        Vec3 ahead = ahead(c.yaw), back = c.at.subtract(ahead.scale(BEHIND + DOOR_BEHIND)).subtract(new Vec3(-ahead.z, 0, ahead.x).scale(DOOR_ASIDE));
        OmoriDefeat.wayBackAt(omori, back, yawTo(back, c.at));
        tell(level, omori.getUUID(), c);
    }

    /** OMORI's facing (yaw): Minecraft's 0 south, 90 west. */
    private static Vec3 ahead(float yaw) {
        double r = Math.toRadians(yaw);
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    /** {@code from}'s yaw to look at {@code to}. */
    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    /**
     * Where the {@code index}th who came stands: behind OMORI, the first right behind it (its head hides them all, from
     * before its face), the next ones beside, 5 to a row; further rows a little further back, between the ones before
     * them (none hiding another).
     */
    private static Vec3 spot(Chase c, int index) {
        Vec3 ahead = ahead(c.yaw), side = new Vec3(-ahead.z, 0, ahead.x);
        double across, back;
        if (index < 5) {
            across = new double[]{0, 1, -1, 2, -2}[index] * APART;
            back = BEHIND;
        } else {
            int row = (index - 5) / 4 + 1;
            across = new double[]{0.5, -0.5, 1.5, -1.5}[(index - 5) % 4] * APART;
            back = BEHIND + row * ROW;
        }
        return c.at.subtract(ahead.scale(back)).add(side.scale(across));
    }

    private static void place(ServerPlayer chaser, Chase c, int index) {
        Vec3 at = spot(c, index);
        put(chaser, at, yawTo(at, c.at));
    }

    /** {@code player} there, facing {@code yaw}, not moving. */
    private static void put(ServerPlayer player, Vec3 at, float yaw) {
        player.setDeltaMovement(Vec3.ZERO);
        if (player instanceof FakePlayer) {
            // (Made up, /whitespace chase's or tests': no client to tell.)
            player.moveTo(at.x, at.y, at.z, yaw, 0);
        } else {
            player.connection.teleport(at.x, at.y, at.z, yaw, 0);
        }
        player.setYHeadRot(yaw);
        player.setYBodyRot(yaw);
    }

    /** Everyone in WHITE SPACE told of OMORI's chase as it is. */
    private static void tell(ServerLevel level, UUID omoriId, Chase c) {
        PacketDistributor.sendToPlayersInDimension(level, payload(level, omoriId, c));
    }

    private static WhiteSpaceChasePayload payload(ServerLevel level, UUID omoriId, Chase c) {
        ServerPlayer omori = omori(level.getServer(), omoriId);
        List<Integer> chasers = new ArrayList<>();
        List<WhiteSpaceChasePayload.StandIn> standIns = new ArrayList<>();
        for (UUID id : c.chasers) {
            ServerPlayer chaser = omori(level.getServer(), id);
            if (chaser != null && chaser.level() == level) {
                chasers.add(chaser.getId());
                if (chaser instanceof FakePlayer) {
                    // (No client has it: drawn there as a stand-in.)
                    standIns.add(new WhiteSpaceChasePayload.StandIn(chaser.getId(), chaser.getGameProfile().getName(), chaser.position(),
                            chaser.getYRot()));
                }
            }
        }
        return new WhiteSpaceChasePayload(omori == null ? -1 : omori.getId(), c.start, c.at, c.yaw, chasers, standIns);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel level = server.getLevel(WhiteSpace.LEVEL);
        // /whitespace chase: they come when it is time (OMORI still in WHITE SPACE); gone again once it is over.
        for (Iterator<Map.Entry<UUID, Trial>> it = TRIALS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Trial> entry = it.next();
            ServerPlayer omori = server.getPlayerList().getPlayer(entry.getKey());
            if (omori == null || !WhiteSpace.isIn(omori.level())) {
                // (Not there after all: still on its way, or gone.)
                if (omori == null || omori.level().getGameTime() > entry.getValue().comeAt + 200) it.remove();
                continue;
            }
            if (omori.level().getGameTime() >= entry.getValue().comeAt) {
                it.remove();
                tryNow(omori, entry.getValue());
            }
        }
        for (Iterator<Map.Entry<UUID, List<FakePlayer>>> it = MADE_UP.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, List<FakePlayer>> entry = it.next();
            Chase c = CHASES.get(entry.getKey());
            // (They stay a while into its fight, then they are gone: the fight over.)
            if (c == null || c.done && server.overworld().getGameTime() - c.start >= END + TRIED_FIGHT) {
                for (FakePlayer chaser : entry.getValue()) {
                    chaser.serverLevel().players().remove(chaser);
                    if (c != null) {
                        c.chasers.remove(chaser.getUUID());
                    }
                }
                it.remove();
            }
        }
        for (Iterator<Map.Entry<UUID, Chase>> it = CHASES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Chase> entry = it.next();
            Chase c = entry.getValue();
            ServerPlayer omori = omori(server, entry.getKey());
            long now = server.overworld().getGameTime();
            boolean there = omori != null && level != null && omori.level() == level;
            if (c.start < 0) {
                // Its door closed with nobody after it, or OMORI gone from WHITE SPACE: no chase.
                if (now > c.until || c.in && !there || !c.in && now - c.created > WAIT_FOR_OMORI) {
                    it.remove();
                }
                continue;
            }
            if (c.done) {
                if (c.fighting && (!there || nobodyLeft(server, level, c))) {
                    // None who came left in it (beaten, gone), or OMORI gone: its music fades away for everyone there.
                    c.fighting = false;
                    c.fightOver = now;
                    if (level != null) {
                        tellFight(level, c);
                    }
                }
                if (!c.fighting && (now > c.until || !there) && now > c.fightOver + FIGHT_FADE + FIGHT_QUIET + FIGHT_BACK) {
                    it.remove();
                }
                continue;
            }
            if (!there) {
                // OMORI gone before its end: over at once for everyone.
                if (level != null) {
                    PacketDistributor.sendToPlayersInDimension(level, WhiteSpaceChasePayload.over(omori == null ? -1 : omori.getId()));
                }
                it.remove();
                continue;
            }
            if (now - c.start >= END) {
                // Over: OMORI turned round to whoever came, as it was last seen; the fight on (its boss music).
                c.done = true;
                put(omori, c.at, c.yaw + 180);
                c.fighting = true;
                tellFight(level, c);
                continue;
            }
            // Nobody moves meanwhile: OMORI where it is, whoever came in their places, anyone else where they were.
            for (ServerPlayer p : List.copyOf(level.players())) {
                if (p.isSpectator()) continue;
                int index = c.chasers.indexOf(p.getUUID());
                Vec3 keep = p == omori ? c.at : index >= 0 ? spot(c, index) : c.kept.computeIfAbsent(p.getUUID(), id -> p.position());
                if (p.position().distanceToSqr(keep) > 0.01) {
                    put(p, keep, p == omori ? c.yaw : index >= 0 ? yawTo(keep, c.at) : p.getYRot());
                } else {
                    p.setDeltaMovement(Vec3.ZERO);
                }
            }
        }
    }

    /** Come into WHITE SPACE while it is played: shown it from where it has got to. */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() != WhiteSpace.LEVEL || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        for (Map.Entry<UUID, Chase> entry : CHASES.entrySet()) {
            Chase c = entry.getValue();
            if (c.start >= 0 && !c.done) {
                PacketDistributor.sendToPlayer(player, payload(player.serverLevel(), entry.getKey(), c));
            } else if (c.done && (c.fighting || now <= c.fightOver + FIGHT_FADE + FIGHT_QUIET + FIGHT_BACK)) {
                // (Its fight, or its music fading after it.)
                PacketDistributor.sendToPlayer(player, fightPayload(c));
            }
        }
    }

    /** Whether none who came after OMORI is left in its fight (in WHITE SPACE, alive, playing). */
    private static boolean nobodyLeft(MinecraftServer server, @Nullable ServerLevel level, Chase c) {
        for (UUID id : c.chasers) {
            ServerPlayer chaser = omori(server, id);
            if (chaser != null && chaser.level() == level && chaser.isAlive() && !chaser.isSpectator()) {
                return false;
            }
        }
        return true;
    }

    private static WhiteSpaceFightPayload fightPayload(Chase c) {
        return new WhiteSpaceFightPayload(PHASE, c.start + END, c.fightOver);
    }

    /** Everyone in WHITE SPACE told of the fight as it is. */
    private static void tellFight(ServerLevel level, Chase c) {
        PacketDistributor.sendToPlayersInDimension(level, fightPayload(c));
    }

    // ---------------------------------------------------------------- nobody fights meanwhile

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (playing(event.getEntity().level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player && playing(event.getEntity().level())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (playing(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (playing(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (playing(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (playing(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        Chase own = CHASES.get(id);
        if (own != null && own.start >= 0 && !own.done && event.getEntity().level() instanceof ServerLevel level) {
            PacketDistributor.sendToPlayersInDimension(level, WhiteSpaceChasePayload.over(event.getEntity().getId()));
        }
        CHASES.remove(id);
        for (Chase c : CHASES.values()) {
            c.kept.remove(id);
        }
    }
}
