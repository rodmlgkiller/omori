package com.omori.omorimod.stalker;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.fear.WorldFears;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.GazePayload;
import com.omori.omorimod.network.SomethingPosePayload;
import com.omori.omorimod.network.FearBlackoutPayload;
import com.omori.omorimod.network.StalkFearPayload;
import com.omori.omorimod.network.StalkerPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SOMETHING coming to watch an OMORI out of the mod's own dimensions (the user, 2026-12-24): the longer out there, the
 * likelier it shows up far off, watching; it comes apart and takes shape elsewhere, with its sound; only OMORI see it.
 * While it watches, OMORI grows afraid: more the nearer it is, far faster while looking at it; once it has shown itself,
 * seen or not, it is no rest (only the mod's own places calm it). Looked at and then kept out of sight five seconds, a
 * game of not looking at it (GazeGame): won, it is shaken off; lost, the chase. At its fullest, SOMETHING takes it to
 * its chase (SomethingChase). Then the quiet starts again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SomethingStalker {

    /** In the player's saved data: ticks spent out there since the last time. */
    private static final String OUT_THERE = OmoriMod.MOD_ID + "_something_out";
    /** Full fear after this long watched from as far as it comes, not looked at (seconds). */
    public static final float WATCHED_SECONDS = 240;
    /** How much faster near (at NEAR or nearer, against FAR or farther), and looked at. */
    private static final float NEAR_FASTER = 3, LOOKED_FASTER = 4;
    private static final double NEAR = 8, FAR = 44;
    /** Looked at: within this of the middle of its view (cosine). */
    private static final double LOOKED = 0.955;
    /** Nearer than this, stared at this long (ticks), hidden from it this long, or farther than this: elsewhere. */
    private static final double TOO_NEAR = 7, TOO_FAR = 72;
    private static final int STARED = 90, HIDDEN = 70;
    /** Ticks it surely stays after OMORI first looks at it. */
    private static final int FIRST_LOOK = 60;
    /** How long it stays, how long it is gone (ticks). */
    private static final int STAYS = 200, STAYS_MORE = 200, AWAY = 60, AWAY_MORE = 120;
    /** Its height, and the one it takes where there is no room for that. */
    public static final float TALL = 3.6F, CRAMPED = 1.9F;
    /** Taking: from its fullest to the dark over it, and to the chase (ticks). */
    private static final int DARKENS = 24, TAKEN = 40;
    /** Who is told of it: OMORI this near. */
    private static final double SEEN_WITHIN = 160;

    /** What SOMETHING is to one OMORI now. */
    private static final class Stalk {
        boolean stalking;
        /** OMORI has looked at it this time round: till then it makes no sound. */
        boolean met;
        /** It has shown itself somewhere: from then on the fear only grows. */
        boolean came;
        /** Ticks it has been out of sight, once looked at; its game, ticks played (-1: none). */
        int lost, playing = -1;
        /** The game lost: ticks of its face over the screen before the chase (-1: none). */
        int caught = -1;
        float fear, told;
        /** What being watched has added to it, over how many ticks: it is lost by that rate. */
        float gained;
        int watched;
        /** Where it watches from (its feet), or null: nowhere now. */
        @Nullable
        Vec3 spot;
        float height = TALL;
        long until, next;
        int stared, hidden;
        /** Ticks since its fullest; -1: not taken. */
        int taking = -1;
        String dimension = "";
    }

    private static final Map<UUID, Stalk> STALKS = new HashMap<>();

    /** Once looked at, this long out of sight (ticks): its game. */
    public static final int LOSE_IT = 5 * 20;
    /** The game lost: its screamer this long (ticks: OMORI torn out of its hiding and hauled into the dark), then the chase. */
    public static final int SCREAMS = 46;
    /** A game never answered counts as lost after this long (ticks). */
    private static final int UNANSWERED = 120 * 20;

    /** For tests: nothing comes, leaves nor grows by itself. */
    public static boolean holdForTests;

    private SomethingStalker() {
    }

    // ---------------------------------------------------------------- who

    /** Whether it can be watched where it is now: an OMORI out of the mod's dimensions, playing, not busy otherwise. */
    public static boolean watchable(ServerPlayer player) {
        return StalkConfig.enabled() && player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && (StalkConfig.inCreative() || !player.isCreative()) && JuiceUtil.isOmori(player)
                && !(player instanceof com.omori.omorimod.twoside.MirrorOmori)
                && !player.level().dimension().location().getNamespace().equals(OmoriMod.MOD_ID)
                && !OmoriDefeat.active(player) && !WorldFears.taking(player) && !SomethingChase.active(player);
    }

    /** Whether SOMETHING is taking {@code player} to its chase now. */
    public static boolean taking(Player player) {
        Stalk stalk = STALKS.get(player.getUUID());
        return stalk != null && stalk.taking >= 0;
    }

    /** Whether {@code player} is at its game, or being caught for losing it. */
    public static boolean playing(Player player) {
        Stalk stalk = STALKS.get(player.getUUID());
        return stalk != null && (stalk.playing >= 0 || stalk.caught >= 0);
    }

    /** How afraid of SOMETHING {@code player} is (0 to 1). */
    public static float fear(ServerPlayer player) {
        Stalk stalk = STALKS.get(player.getUUID());
        return stalk == null ? 0 : stalk.fear;
    }

    /** Where SOMETHING watches {@code player} from, or null. */
    @Nullable
    public static Vec3 spot(ServerPlayer player) {
        Stalk stalk = STALKS.get(player.getUUID());
        return stalk == null ? null : stalk.spot;
    }

    /** Whether it is after {@code player} (it has come, and not gone for good). */
    public static boolean stalking(ServerPlayer player) {
        Stalk stalk = STALKS.get(player.getUUID());
        return stalk != null && stalk.stalking;
    }

    /** Whether {@code player} has looked at it since it came. */
    public static boolean met(ServerPlayer player) {
        Stalk stalk = STALKS.get(player.getUUID());
        return stalk != null && stalk.met;
    }

    /** Ticks {@code player} has been out there since the last time. */
    public static long outThere(ServerPlayer player) {
        return player.getPersistentData().getLong(OUT_THERE);
    }

    // ---------------------------------------------------------------- from outside: the command and the tests

    /** It comes now (/something ... appear): {@code true} if there is somewhere for it to watch from. */
    public static boolean appearNow(ServerPlayer player) {
        if (!watchable(player)) {
            return false;
        }
        Stalk stalk = STALKS.computeIfAbsent(player.getUUID(), u -> new Stalk());
        stalk.stalking = true;
        if (stalk.spot != null) {
            vanish(player, stalk, StalkerPayload.VANISH);
        }
        return appear(player, stalk);
    }

    /** As afraid as that, now (/something ... fear); it comes if it had not. */
    public static void setFear(ServerPlayer player, float fear) {
        Stalk stalk = STALKS.computeIfAbsent(player.getUUID(), u -> new Stalk());
        stalk.stalking = true;
        stalk.fear = Mth.clamp(fear, 0, 1);
    }

    /** At its fullest at once (/something ... chase). */
    public static boolean takeNow(ServerPlayer player) {
        if (!watchable(player)) {
            return false;
        }
        Stalk stalk = STALKS.computeIfAbsent(player.getUUID(), u -> new Stalk());
        stalk.stalking = true;
        stalk.fear = 1;
        begin(player, stalk);
        return true;
    }

    /** Its game won: its picture gone this long after (ticks), then getting up takes so long (client/GazeMotion.UP). */
    private static final int GONE_AFTER = 26, UP_TICKS = 22;
    /** Who is getting up from it, till when (game time). */
    private static final Map<UUID, Long> RISING = new HashMap<>();

    /** Its game now (/something ... minigame). */
    public static boolean gameNow(ServerPlayer player) {
        if (!watchable(player) || playing(player) || taking(player)) {
            return false;
        }
        Stalk stalk = STALKS.computeIfAbsent(player.getUUID(), u -> new Stalk());
        stalk.stalking = stalk.came = stalk.met = true;
        game(player, stalk);
        return true;
    }

    /** OMORI got out of its sight long enough: it must not look at it. */
    private static void game(ServerPlayer player, Stalk stalk) {
        stalk.playing = 0;
        stalk.lost = 0;
        vanish(player, stalk, StalkerPayload.GONE);
        pose(player, SomethingPosePayload.COVERS, 0);
        player.closeContainer();
        player.stopUsingItem();
        player.stopRiding();
        player.setSprinting(false);
        PacketDistributor.sendToPlayer(player, new GazePayload(true, player.getRandom().nextLong()));
    }

    /** The game over: held, SOMETHING gives up and the quiet starts again; lost, it has OMORI. */
    public static void played(ServerPlayer player, boolean won) {
        Stalk stalk = STALKS.get(player.getUUID());
        if (stalk == null || stalk.playing < 0) {
            return;
        }
        // (Not won before it could have been.)
        if (won && stalk.playing >= GazeGame.TICKS / 2) {
            stalk.playing = -1;
            // (Up again once its game's picture is gone; nothing gets at it till it is.)
            pose(player, SomethingPosePayload.UP, GONE_AFTER);
            RISING.put(player.getUUID(), player.level().getGameTime() + GONE_AFTER + UP_TICKS);
            reset(player);
            return;
        }
        stalk.playing = -1;
        stalk.caught = 0;
        pose(player, SomethingPosePayload.BROKEN, 0);
        // There it is, right behind it.
        Vec3 way = Vec3.directionFromRotation(0, player.yBodyRot);
        Vec3 wall = player.level().clip(new ClipContext(player.getEyePosition(), player.getEyePosition().subtract(way.scale(1.7)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getLocation();
        double behind = Math.max(0.5, wall.subtract(player.getEyePosition()).horizontalDistance() - 0.2);
        stalk.spot = player.position().subtract(way.scale(behind));
        stalk.height = TALL;
        send(player, stalk, StalkerPayload.APPEAR, stalk.spot);
    }

    /** What that does to OMORI's body, for all who see it. */
    private static void pose(ServerPlayer player, int pose, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SomethingPosePayload(player.getId(), pose, ticks));
    }

    /** At its game (still, nothing else at it), or caught for losing it. */
    private static void held(ServerPlayer player, Stalk stalk) {
        if (!player.isAlive() || OmoriDefeat.active(player) || !watchable(player)) {
            // (Something else has it.)
            PacketDistributor.sendToPlayer(player, new GazePayload(false, 0));
            pose(player, SomethingPosePayload.END, 0);
            stalk.playing = stalk.caught = -1;
            return;
        }
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        player.fallDistance = 0;
        if (stalk.playing >= 0) {
            if (++stalk.playing > UNANSWERED) {
                played(player, false);
            }
        } else if (++stalk.caught >= SCREAMS) {
            vanish(player, stalk, StalkerPayload.GONE);
            pose(player, SomethingPosePayload.END, 0);
            STALKS.remove(player.getUUID());
            player.getPersistentData().remove(OUT_THERE);
            PacketDistributor.sendToPlayer(player, new StalkFearPayload(0, false));
            PacketDistributor.sendToPlayer(player, new GazePayload(false, 0));
            SomethingChase.begin(player);
        }
    }

    /** Gone, and the quiet starts again. */
    public static void reset(ServerPlayer player) {
        Stalk stalk = STALKS.remove(player.getUUID());
        if (stalk != null) {
            if (stalk.playing >= 0 || stalk.caught >= 0) {
                PacketDistributor.sendToPlayer(player, new GazePayload(false, 0));
            }
            if (stalk.playing >= 0 || stalk.caught >= 0 || stalk.taking >= 0) {
                pose(player, SomethingPosePayload.END, 0);
            }
            if (stalk.spot != null) {
                vanish(player, stalk, StalkerPayload.GONE);
            }
            if (stalk.told > 0 || stalk.taking >= 0) {
                PacketDistributor.sendToPlayer(player, new StalkFearPayload(0, false));
            }
        }
        player.getPersistentData().remove(OUT_THERE);
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player : List.copyOf(event.getServer().getPlayerList().getPlayers())) {
            tick(player);
        }
    }

    private static void tick(ServerPlayer player) {
        Stalk stalk = STALKS.get(player.getUUID());
        if (stalk != null && stalk.taking >= 0) {
            take(player, stalk);
            return;
        }
        if (stalk != null && (stalk.playing >= 0 || stalk.caught >= 0)) {
            held(player, stalk);
            return;
        }
        if (!watchable(player)) {
            if (stalk != null) {
                calm(player, stalk);
            }
            return;
        }
        if (!holdForTests) {
            player.getPersistentData().putLong(OUT_THERE, outThere(player) + 1);
        }
        long now = player.level().getGameTime();
        if (stalk == null || !stalk.stalking) {
            if (!holdForTests && now % 20 == 0 && comes(player)) {
                stalk = STALKS.computeIfAbsent(player.getUUID(), u -> new Stalk());
                stalk.stalking = true;
                stalk.next = now + 40;
            }
            if (stalk == null || !stalk.stalking) {
                return;
            }
        }
        watch(player, stalk, now);
    }

    /** Whether it comes this second: never before the quiet is over, then likelier and likelier, at most once a minute. */
    private static boolean comes(ServerPlayer player) {
        long over = outThere(player) - StalkConfig.quietTicks();
        return over > 0 && player.getRandom().nextDouble() < Math.min(1, over / (double) StalkConfig.growTicks()) / 60;
    }

    private static void watch(ServerPlayer player, Stalk stalk, long now) {
        String dimension = player.level().dimension().location().toString();
        if (!dimension.equals(stalk.dimension)) {
            // (Through a portal: left where it was.)
            stalk.dimension = dimension;
            if (stalk.spot != null) {
                stalk.spot = null;
                stalk.next = now + AWAY;
            }
        }
        boolean watched = false, looked = false, gets = false;
        double far = FAR;
        if (stalk.spot == null) {
            if (!holdForTests && now >= stalk.next && !appear(player, stalk)) {
                stalk.next = now + 40;
            }
        } else {
            Vec3 middle = stalk.spot.add(0, stalk.height * 0.6, 0), to = middle.subtract(player.getEyePosition());
            far = player.position().distanceTo(stalk.spot);
            watched = sees(player, stalk.spot, stalk.height);
            looked = watched && player.getViewVector(1).dot(to.normalize()) > LOOKED;
            stalk.stared = looked ? stalk.stared + 1 : 0;
            stalk.hidden = watched ? 0 : stalk.hidden + 1;
            // (Once looked at, out of its sight it waits where it is: LOSE_IT of that and it is shaken off, if OMORI
            // looks away.)
            stalk.lost = stalk.met && !watched && !holdForTests ? stalk.lost + 1 : 0;
            gets = stalk.lost >= LOSE_IT;
            if (looked && !stalk.met) {
                // (The first time: it screams into OMORI's eyes, which are drawn to it a while; it stays for that.)
                stalk.met = true;
                stalk.stared = -FIRST_LOOK;
                stalk.until = Math.max(stalk.until, now + FIRST_LOOK);
                send(player, stalk, StalkerPayload.SEEN, stalk.spot);
            }
            if (!holdForTests && stalk.lost == 0
                    && (now >= stalk.until || far < TOO_NEAR || far > TOO_FAR || stalk.stared > STARED || stalk.hidden > HIDDEN)) {
                vanish(player, stalk, StalkerPayload.VANISH);
                int gone = AWAY + player.getRandom().nextInt(AWAY_MORE);
                // (The more afraid, the sooner it is back.)
                stalk.next = now + Math.round(gone * (1 - 0.6F * stalk.fear));
            } else if (now % 40 == 0) {
                send(player, stalk, StalkerPayload.THERE, stalk.spot);
            }
        }
        if (!holdForTests) {
            // (Once it has shown itself, seen or not, it is no rest (the user's): behind something or between its places,
            // the fear goes on as if it watched from there, not looked at.)
            if (watched || stalk.came) {
                float near = (float) Mth.clamp((FAR - far) / (FAR - NEAR), 0, 1);
                float gain = (1 + NEAR_FASTER * near) * (looked ? LOOKED_FASTER : 1) / (WATCHED_SECONDS * 20);
                stalk.gained += gain;
                stalk.watched++;
                stalk.fear += gain;
            }
            stalk.fear = Mth.clamp(stalk.fear, 0, 1);
            if (stalk.fear == 0) {
                // (All gone: the next fright's rate is its own.)
                stalk.gained = stalk.watched = 0;
            }
        }
        tell(player, stalk, now);
        // (On its feet: not snatched out of a jump.)
        if (player.onGround() || player.isInWater() || player.isPassenger()) {
            if (stalk.fear >= 1) {
                begin(player, stalk);
            } else if (gets) {
                game(player, stalk);
            }
        }
    }

    private static void tell(ServerPlayer player, Stalk stalk, long now) {
        if (Math.abs(stalk.fear - stalk.told) > 0.004F || stalk.fear > 0 && now % 20 == 0 || stalk.fear == 0 && stalk.told > 0) {
            stalk.told = stalk.fear;
            PacketDistributor.sendToPlayer(player, new StalkFearPayload(stalk.fear, false));
        }
    }

    /** It cannot be watched now: whatever watched goes, and the fear slowly with it. */
    private static void calm(ServerPlayer player, Stalk stalk) {
        if (stalk.spot != null) {
            vanish(player, stalk, StalkerPayload.VANISH);
        }
        stalk.next = player.level().getGameTime() + AWAY + AWAY_MORE;
        stalk.fear = Math.max(0, stalk.fear - calms(stalk));
        // (Told to have none while it cannot be: in the mod's places nothing of it shows.)
        if (stalk.told > 0) {
            stalk.told = 0;
            PacketDistributor.sendToPlayer(player, new StalkFearPayload(0, false));
        }
    }

    /** A tick's calming: so many times (0.75) as fast as it grew, on the whole; never watched, as if watched from far. */
    private static float calms(Stalk stalk) {
        return StalkConfig.fearLosesTimes() * (stalk.watched > 0 ? stalk.gained / stalk.watched : 1 / (WATCHED_SECONDS * 20));
    }

    // ---------------------------------------------------------------- where it watches from

    private static boolean appear(ServerPlayer player, Stalk stalk) {
        Found found = find(player, stalk.fear);
        if (found == null) {
            return false;
        }
        long now = player.level().getGameTime();
        stalk.spot = found.at;
        stalk.height = found.height;
        stalk.until = now + STAYS + player.getRandom().nextInt(STAYS_MORE);
        stalk.stared = stalk.hidden = stalk.lost = 0;
        stalk.came = true;
        stalk.dimension = player.level().dimension().location().toString();
        send(player, stalk, StalkerPayload.APPEAR, found.at);
        return true;
    }

    private record Found(Vec3 at, float height) {
    }

    /** Somewhere far off it can watch from: on ground, with room, seen from OMORI's eyes; the more afraid, the nearer. */
    @Nullable
    private static Found find(ServerPlayer player, float fear) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        double most = Mth.lerp(fear, 40, 18);
        for (int attempt = 0; attempt < 90; attempt++) {
            // Far first; then nearer, then where only something small fits (a cave, a house).
            float height = attempt < 60 ? TALL : CRAMPED;
            double least = attempt < 30 ? most * 0.55 : TOO_NEAR + 2;
            double distance = least + random.nextDouble() * Math.max(1, most - least);
            // (Mostly somewhere ahead: seen.)
            double turn = attempt % 3 != 2 ? player.getYRot() + (random.nextDouble() * 2 - 1) * 65 : random.nextDouble() * 360;
            Vec3 way = Vec3.directionFromRotation(0, (float) turn);
            double x = Math.floor(player.getX() + way.x * distance) + 0.5, z = Math.floor(player.getZ() + way.z * distance) + 0.5;
            for (int i = 0; i <= 22; i++) {
                // (Its own height first, then a step up, a step down, and so on.)
                int dy = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
                BlockPos under = BlockPos.containing(x, player.getY() + dy - 1, z);
                if (!level.hasChunkAt(under) || !level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)
                        && !level.getBlockState(under).is(net.minecraft.tags.BlockTags.LEAVES)) {
                    continue;
                }
                Vec3 at = new Vec3(x, under.getY() + 1, z);
                AABB room = new AABB(x - 0.4, at.y + 0.05, z - 0.4, x + 0.4, at.y + height, z + 0.4);
                if (level.noCollision(room) && level.getFluidState(under.above()).isEmpty() && sees(player, at, height)) {
                    return new Found(at, height);
                }
            }
        }
        return null;
    }

    /** Whether OMORI's eyes reach it: its eye, or its middle. */
    private static boolean sees(ServerPlayer player, Vec3 at, float height) {
        Vec3 eyes = player.getEyePosition();
        for (double share : new double[]{0.8, 0.45}) {
            Vec3 there = at.add(0, height * share, 0);
            if (player.level().clip(new ClipContext(eyes, there, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private static void vanish(ServerPlayer player, Stalk stalk, int mode) {
        Vec3 at = stalk.spot;
        stalk.spot = null;
        if (at != null) {
            send(player, stalk, mode, at);
        }
    }

    /** Told to every OMORI about (nobody else: nobody else sees it). */
    private static void send(ServerPlayer owner, Stalk stalk, int mode, Vec3 at) {
        StalkerPayload payload = new StalkerPayload(owner.getId(), mode, at.x, at.y, at.z, stalk.height, stalk.met);
        for (ServerPlayer other : owner.serverLevel().players()) {
            if (other == owner || JuiceUtil.isOmori(other) && other.position().distanceTo(at) < SEEN_WITHIN) {
                PacketDistributor.sendToPlayer(other, payload);
            }
        }
    }

    // ---------------------------------------------------------------- at its fullest: taken

    private static void begin(ServerPlayer player, Stalk stalk) {
        stalk.taking = 0;
        stalk.fear = 1;
        player.closeContainer();
        player.stopUsingItem();
        player.stopRiding();
        player.setSprinting(false);
        PacketDistributor.sendToPlayer(player, new StalkFearPayload(1, true));
        // It is right before it, and comes at it.
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 wall = player.level().clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(way.scale(3.4)),
                ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getLocation();
        double near = Math.max(1.2, wall.subtract(player.getEyePosition()).horizontalDistance() - 0.3);
        stalk.spot = player.position().add(way.scale(near));
        stalk.height = TALL;
        send(player, stalk, StalkerPayload.LUNGE, stalk.spot);
        player.playNotifySound(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "abyss.se_evil9")),
                net.minecraft.sounds.SoundSource.HOSTILE, 1, 1);
    }

    private static void take(ServerPlayer player, Stalk stalk) {
        if (!player.isAlive() || OmoriDefeat.active(player) || !JuiceUtil.isOmori(player)) {
            // (Something else has it.)
            reset(player);
            return;
        }
        player.setDeltaMovement(0, Math.min(0, player.getDeltaMovement().y), 0);
        player.fallDistance = 0;
        int t = ++stalk.taking;
        if (t == DARKENS) {
            WorldFears.dark(player.serverLevel(), player);
            pose(player, SomethingPosePayload.TAKEN, TAKEN - DARKENS);
            PacketDistributor.sendToPlayer(player, new FearBlackoutPayload(TAKEN - DARKENS - 2, 12, 10));
        }
        if (t >= TAKEN) {
            if (stalk.spot != null) {
                vanish(player, stalk, StalkerPayload.GONE);
            }
            STALKS.remove(player.getUUID());
            player.getPersistentData().remove(OUT_THERE);
            PacketDistributor.sendToPlayer(player, new StalkFearPayload(0, false));
            pose(player, SomethingPosePayload.END, 0);
            SomethingChase.begin(player);
        }
    }

    /** Being taken, nothing else hurts it nor goes after it. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && (taking(player) || playing(player) || rising(player))
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && (taking(player) || playing(player) || rising(player))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        // (What it was to it is forgotten; how long it has been out there stays.)
        STALKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STALKS.clear();
        RISING.clear();
    }

    private static boolean rising(ServerPlayer player) {
        return player.level().getGameTime() < RISING.getOrDefault(player.getUUID(), 0L);
    }

    /** (Kept with the player however it is brought back.) */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag from = event.getOriginal().getPersistentData();
        if (from.contains(OUT_THERE)) {
            event.getEntity().getPersistentData().putLong(OUT_THERE, from.getLong(OUT_THERE));
        }
    }
}
