package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sit.Sitting;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The way up to OTHERWORLD (map 117) in OMORI's story.
 * <ul>
 * <li>Afraid of heights in the Vast Forest (Headspace.overcome: not elsewhere), an OMORI against its fear's wall with
 * "Mari?" (following it, near): she comes to its side: "Don't be scared, OMORI. Nothing can hurt you, as long as you're
 * with me."; the fear holds, then bursts away (OMORI's own Ladder Scene: map 117, event 3, page 5): "You are no longer
 * afraid of heights." (client beat "heights"; FEAR_OVERCOME). Its ladder is climbed then (Headspace:
 * TALL_LADDER times as tall as drawn). The same before the web on PYREFLY FOREST's way in (map 152; beat "spiders"; her
 * words there ours: in OMORI it is the party's): then OMORI cuts the web walking up to it (Headspace.web).</li>
 * <li>Near its top (SKY_BELOW blocks under it), once: holding on, OMORI looks up at the sky: "OMORI remembers the
 * nostalgic feeling of looking at this sky."; "OMORI learned OBSERVE!" (LADDER_OBSERVE: the skill given); the sky
 * glitching, the screen shaking harder and harder; "OMORI, watch out!" from "Mari?" below; TV GIRL's house glitching into
 * being over it and coming down on it: black (LADDER_FALLEN: taken to the playground's picnic, sat by "Mari?" at a tenth
 * of its HEART; the house there now, by the way out: TvHouseEntity). Ten seconds black, the light coming back: she throws
 * it cookies until it is well (LADDER_COOKIES), and says what happened; the camera on the house; OMORI still sat (beat
 * "sky"). Once it gets up: "Wait, OMORI, there's no rush. Take it easy!" (beat "rush"), and she gets up too.</li>
 * <li>The house touched (touchTv): it shakes a little, crackling; its picture changes, static a moment: TV GIRL looking
 * out at OMORI, asking where she is (beat "tv_girl"; with "Mari?" there, she and TV GIRL talk on, and the camera ends on
 * the house's cord, unplugged behind it: beat "tv_girl_mari"); its colour bars again once it is over.</li>
 * <li>Its cord plugged into the grass block by it (beat "tv_cord"), touched again: TV GIRL's monitors on, her cameras
 * on its screen, her command refused, her REMOTE EXECUTOR typed into the RECYCLING MACHINE (beat
 * "tv_girl_monitors": then RecycleMachine.typeIn); after, she reminds OMORI of it (beat "tv_girl_remind"). Once OMORI has
 * it (tvgirl/RemoteExecutor), she talks it through (beat "tv_girl_executor", once: only then can it be used); after that
 * a word of hers (beat "tv_girl_executor_again") until it has been used; used, how cool it is (beat "tv_girl_cool", once);
 * after that, her offer of others' gameplay (beat "tv_girl_gameplay": YES, her TV's channels, tvgirl/TvStream).</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class LadderStory {

    /** The way up to OTHERWORLD's map. */
    public static final int MAP = 117;
    /** Its sky scene: from this far under the ladder's top (blocks). */
    public static final int SKY_BELOW = 8;
    /** "Mari?" this near (blocks) is with OMORI at its fear. */
    private static final double MARI_NEAR = 12;
    /** Her cookies: one every this many ticks until OMORI is well. */
    private static final int COOKIE_EVERY = 40;
    /**
     * The house's place: by the playground's way out, over the banana there, its grass block (the portal) on its left as
     * seen from the playground, a little way off (tiles: its middle), facing north (the playground).
     */
    public static final float TV_X = 16.97F, TV_Y = 36.5F;
    /**
     * Touching the house nearer than TV_HOP_NEAREST (blocks in front of its screen), OMORI hops back to before its screen's
     * middle, TV_STEP_BACK in front of it (as far as one sees it all from), unless that is further than TV_HOP_FURTHEST
     * away; how far a hop goes for each block a tick it starts with (up HOP_UP: its first tick still on the ground, slowed
     * as on it; some 7 in the air; a little slide after: as measured).
     */
    private static final double TV_HOP_NEAREST = 2.7, TV_STEP_BACK = 3, TV_HOP_FURTHEST = 3.5, HOP_REACH = 4.7, HOP_UP = 0.3;
    /** At the picnic after its fall: OMORI sits this far west of "Mari?" (blocks: both on its blanket), facing her. */
    public static final double SEAT_WEST = 2;
    private static final String SEAT_TAG = OmoriMod.MOD_ID + ".ladder_seat";

    /** Who is being given cookies (sat at the picnic after its fall): when the next comes (game time). */
    private static final Map<UUID, Long> COOKIES = new HashMap<>();
    /** Who woke at the picnic, still sitting: "Mari?" has something to say when it gets up. */
    private static final Set<UUID> SAT = new HashSet<>();
    /** Whether "Mari?" sits on her seat at the picnic by OMORI now (this server run: a seat left from before isn't). */
    private static boolean mariSeated;
    /** The OMORI she sits by (gone: she gets up), or null. */
    @Nullable
    private static UUID seatedBy;

    private LadderStory() {
    }

    /** Whether that is "Mari?"'s seat by OMORI at the picnic after its fall, and she is to stay on it (MariEntity). */
    public static boolean seatedWithOmori(@Nullable Entity vehicle) {
        return mariSeated && vehicle != null && vehicle.getTags().contains(SEAT_TAG);
    }

    /** Where the ladder's top is (blocks), or -1 (no ladder). */
    public static int ladderTop() {
        HsMap.Thing ladder = Headspace.tallLadder(MAP);
        return ladder == null ? -1 : Headspace.tallLadderBottom(MAP, ladder) + ladder.h() * Headspace.TALL_LADDER / 16;
    }

    /**
     * Where OMORI sits at the picnic after its fall: on its blanket with "Mari?" (her place at it: MariStory.picnic, near
     * its east side; OMORI west of her, facing her).
     */
    public static Vec3 omoriSeat() {
        return MariStory.picnic().subtract(SEAT_WEST, 0, 0);
    }

    /**
     * Where "Mari?" waits while OMORI is up the ladder (at its foot, in front of it a little aside), or null if it isn't
     * up it: she doesn't catch up with it up there (MariEntity).
     */
    @Nullable
    public static Vec3 waitingSpot(net.minecraft.world.entity.player.Player owner) {
        HsMap.Thing ladder = Headspace.tallLadder(MAP);
        if (ladder == null || !Headspace.isIn(owner.level()) || Headspace.mapAt(owner.getX(), owner.getY(), owner.getZ()) != MAP) {
            return null;
        }
        HsWorld.Placement at = HsWorld.placement(MAP);
        double x = at.blockX(0) + (ladder.left() + ladder.w() / 2.0) / 16, z = at.blockZ(0) + ladder.planeZ() / 16.0;
        int bottom = Headspace.tallLadderBottom(MAP, ladder);
        if (Math.abs(owner.getX() - x) > 3 || Math.abs(owner.getZ() - z) > 3 || owner.getY() < bottom + 2.5) {
            return null;
        }
        return new Vec3(x + 1.5, bottom, z + 3);
    }

    /**
     * Where "Mari?" waits with her OMORI gone up to KITE KID's island (map 100) or up its ladder (map 99's: HsWorld.SKY)
     * before it has beaten him: by the ladder's foot, a little south of it (she goes up only once he is beaten); else null.
     */
    @Nullable
    public static Vec3 islandWaitingSpot(net.minecraft.world.entity.player.Player owner) {
        if (!(owner instanceof ServerPlayer player) || !Headspace.isIn(owner.level())
                || com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player)) {
            return null;
        }
        int[] sky = HsWorld.SKY[0];
        HsWorld.Placement below = HsWorld.placement(sky[0]);
        if (below == null) {
            return null;
        }
        double x = below.blockX(sky[2]) + 1, z = below.blockZ(sky[3]) + 1;
        int bottom = below.y() + 1 + 2 * Headspace.map(sky[0]).level(sky[2], sky[3]);
        boolean up = Headspace.mapAt(owner.getX(), owner.getY(), owner.getZ()) == sky[1]
                || Math.abs(owner.getX() - x) < 2.5 && Math.abs(owner.getZ() - z) < 2.5 && owner.getY() > bottom + 2.5;
        return up ? MariStory.safeSpot(player.serverLevel(), new Vec3(x, bottom, z + 3)) : null;
    }

    /** Whether that is in the long ladder's column (its blocks, any height). */
    public static boolean onTallLadder(Entity entity) {
        if (!Headspace.isIn(entity.level())) {
            return false;
        }
        HsMap.Thing ladder = Headspace.tallLadder(MAP);
        if (ladder == null) {
            return false;
        }
        HsWorld.Placement at = HsWorld.placement(MAP);
        BlockPos p = entity.blockPosition();
        return p.getZ() == at.blockZ(0) + Math.floorDiv(ladder.planeZ(), 16) && p.getX() >= at.blockX(0) + Math.floorDiv(ladder.left(), 16)
                && p.getX() <= at.blockX(0) + Math.floorDiv(ladder.left() + ladder.w() - 1, 16);
    }

    /** Where the house stands (its feet's middle). */
    public static Vec3 tvSpot() {
        HsWorld.Placement at = HsWorld.placement(Headspace.PLAYGROUND);
        HsMap map = Headspace.map(Headspace.PLAYGROUND);
        return new Vec3(at.blockX(0) + 2 * TV_X, at.y() + 1 + 2 * map.level((int) TV_X, (int) TV_Y), at.blockZ(0) + 2 * TV_Y);
    }

    /** Each tick of a player in the Vast Forest (Headspace). */
    static void tick(ServerPlayer player, int id, float x, float y) {
        UUID uuid = player.getUUID();
        long now = player.level().getGameTime();
        boolean playing = ForestStory.playing(player) != null;
        // Its cookies, one after the other until it is well.
        Long next = COOKIES.get(uuid);
        if (next != null && now >= next) {
            if (player.getHealth() >= player.getMaxHealth() - 0.01F) {
                COOKIES.remove(uuid);
            } else {
                MariEntity mari = MariStory.find(player.server);
                if (mari != null && !mari.isToast() && mari.level() == player.level() && mari.distanceTo(player) < 8) {
                    MariPicnic.cookieFor(mari, player);
                } else {
                    com.omori.omorimod.stats.AsItComes.heal(player, player.getMaxHealth() * 0.25F);
                }
                COOKIES.put(uuid, now + COOKIE_EVERY);
            }
        }
        // Woke at the picnic: up again, "Mari?" says something.
        if (SAT.contains(uuid) && !playing) {
            if (player.distanceToSqr(omoriSeat()) > 20 * 20) {
                SAT.remove(uuid);
                standMari(player.server);
            } else if (!Sitting.sitting(player)) {
                SAT.remove(uuid);
                ForestStory.beat(player, "rush");
            }
        }
        if (now % 200 == 0 && id == Headspace.PLAYGROUND && data(player.server).tv) {
            placeTv(player.serverLevel());
        }
        if (playing || player.isSpectator() || !JuiceUtil.isOmori(player)) {
            return;
        }
        if (id == Headspace.WEB_MAP) {
            if (!Headspace.overcome(player, HsFear.Kind.SPIDERS)) {
                fearWithMari(player, id, x, y, HsFear.Kind.SPIDERS, "spiders");
            }
            return;
        }
        if (id == com.omori.omorimod.deepwell.DeepWell.BEACH_MAP) {
            // NORTH COAST's pier, out over the sea: afraid of drowning there until "Mari?" is with it (then the sea
            // under it: deepwell/DeepWell).
            if (!Headspace.overcome(player, HsFear.Kind.DROWNING)) {
                fearWithMari(player, id, x, y, HsFear.Kind.DROWNING, "drowning");
            }
            return;
        }
        if (id != MAP) {
            return;
        }
        if (!Headspace.overcome(player, HsFear.Kind.HEIGHTS)) {
            fearWithMari(player, id, x, y, HsFear.Kind.HEIGHTS, "heights");
            return;
        }
        int top = ladderTop();
        if (top > 0 && !data(player.server).fell.contains(uuid) && player.onClimbable() && player.getY() >= top - SKY_BELOW) {
            player.fallDistance = 0;
            ForestStory.beat(player, "sky");
        }
    }

    /** OMORI against that fear's wall with "Mari?" (following it, near): she comes to its side (its left, a little behind), turned to it; its scene. */
    private static void fearWithMari(ServerPlayer player, int id, float x, float y, HsFear.Kind kind, String beat) {
        HsFear fear = HsFear.in(id, x, y);
        MariEntity mari = mariWith(player);
        if (fear == null || fear.kind() != kind || fear.at(x, y) < 0.98F || mari == null) {
            return;
        }
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 left = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)), ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 at = MariStory.safeSpot(player.serverLevel(), player.position().add(left.scale(1.3)).subtract(ahead.scale(0.4)));
        mari.getNavigation().stop();
        mari.moveTo(at.x, at.y, at.z, yawTo(at, player.position()), 0);
        mari.setYHeadRot(mari.getYRot());
        ForestStory.beat(player, beat);
    }

    /** What its scenes do (each only while its scene plays). */
    public static void act(ServerPlayer player, SceneActionPayload.Action action) {
        String beat = ForestStory.playing(player);
        switch (action) {
            case FEAR_OVERCOME -> {
                if ("heights".equals(beat)) {
                    Headspace.setOvercome(player, HsFear.Kind.HEIGHTS, true);
                } else if ("spiders".equals(beat)) {
                    Headspace.setOvercome(player, HsFear.Kind.SPIDERS, true);
                } else if ("drowning".equals(beat)) {
                    Headspace.setOvercome(player, HsFear.Kind.DROWNING, true);
                }
            }
            case LADDER_OBSERVE -> {
                if ("sky".equals(beat)) {
                    SkillUtil.grant(player, Skill.OBSERVE);
                }
            }
            case LADDER_FALLEN -> {
                if ("sky".equals(beat)) {
                    fallen(player);
                }
            }
            case LADDER_COOKIES -> {
                if ("sky".equals(beat)) {
                    COOKIES.put(player.getUUID(), player.level().getGameTime());
                }
            }
            case TV_CORD_TAKE -> {
                if ("tv_cord".equals(beat)) {
                    takeCord(player);
                }
            }
            case TV_CORD_PLUG -> {
                if ("tv_cord".equals(beat)) {
                    plugCord(player);
                }
            }
            default -> {
            }
        }
    }

    /** The client says a beat is over: whether it was one of these. */
    static boolean finished(ServerPlayer player, String beat) {
        switch (beat) {
            case "heights", "spiders", "drowning" -> {
                return true;
            }
            case "sky" -> {
                // Its scene over, OMORI still sat: up when it moves (and "Mari?" says something).
                COOKIES.remove(player.getUUID());
                Sitting.letGo(player);
                if (data(player.server).fell.contains(player.getUUID())) {
                    SAT.add(player.getUUID());
                }
                return true;
            }
            case "rush" -> {
                standMari(player.server);
                return true;
            }
            case "tv_cord" -> {
                // ("Mari?"'s eyes off it. Over before it was plugged in: the cord back where it lay.)
                MariEntity mari = MariStory.find(player.server);
                if (mari != null) {
                    mari.watch(null, 0);
                }
                for (TvHouseEntity tv : player.level().getEntitiesOfClass(TvHouseEntity.class, player.getBoundingBox().inflate(24))) {
                    if (tv.cord() == TvHouseEntity.CORD_CARRIED) {
                        tv.setCord(TvHouseEntity.CORD_LYING, -1);
                    }
                    syncCord(player.serverLevel(), tv);
                }
                return true;
            }
            case "tv_girl", "tv_girl_mari", "tv_girl_monitors", "tv_girl_remind", "tv_girl_executor", "tv_girl_executor_again", "tv_girl_cool",
                 "tv_girl_gameplay", "tv_girl_followups", "tv_girl_vulnerability", "tv_girl_vulnerability_mari" -> {
                // She has said it: its bars again ("Mari?"'s eyes off it). With "Mari?": its cord to be plugged in (the red
                // hand over it). Her monitors' scene over: the RECYCLING MACHINE asks for what she typed into it.
                MariEntity mari = MariStory.find(player.server);
                if (mari != null) {
                    mari.watch(null, 0);
                }
                Data data = data(player.server);
                if (beat.equals("tv_girl_mari") && !data.cordPlugged && !data.cordHint) {
                    data.cordHint = true;
                    data.setDirty();
                }
                if (beat.equals("tv_girl_monitors") && !data.monitors) {
                    data.monitors = true;
                    data.setDirty();
                    com.omori.omorimod.recycle.RecycleMachine.typeIn(player.server);
                }
                if (beat.equals("tv_girl_executor")) {
                    // She has talked OMORI through her REMOTE EXECUTOR: it can be used now.
                    com.omori.omorimod.tvgirl.RemoteExecutor.set(player, com.omori.omorimod.tvgirl.RemoteExecutor.data(player).withTalked(true));
                }
                if (beat.equals("tv_girl_cool")) {
                    // She has said how cool it is: from now on, her offer of others' gameplay.
                    com.omori.omorimod.tvgirl.RemoteExecutor.set(player,
                            com.omori.omorimod.tvgirl.RemoteExecutor.data(player).atLeast(com.omori.omorimod.tvgirl.ExecutorData.BRAGGED));
                }
                if (beat.startsWith("tv_girl_vulnerability")) {
                    // She has told OMORI of the vulnerability: her sign gone.
                    Stranger.vulnerabilityHeard(player, true);
                }
                if (beat.equals("tv_girl_followups")
                        && com.omori.omorimod.followup.FollowUps.stage(player) == com.omori.omorimod.followup.FollowUps.ABSORBED) {
                    // She has said what she made of THE ABYSS's red sphere: OMORI has its follow-ups (followup/FollowUps).
                    com.omori.omorimod.followup.FollowUps.setStage(player, com.omori.omorimod.followup.FollowUps.UNLOCKED);
                }
                player.serverLevel().getEntitiesOfClass(TvHouseEntity.class, player.getBoundingBox().inflate(24))
                        .forEach(tv -> syncCord(player.serverLevel(), tv));
                for (TvHouseEntity tv : player.level().getEntitiesOfClass(TvHouseEntity.class, player.getBoundingBox().inflate(24))) {
                    tv.setScreen(TvHouseEntity.BARS);
                }
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /**
     * The house came down on it: taken to the playground's picnic, sat by "Mari?" (sat there too, turned to it) at a tenth
     * of its HEART; the house there now, by the way out.
     */
    private static void fallen(ServerPlayer player) {
        Data data = data(player.server);
        data.fell.add(player.getUUID());
        data.tv = true;
        data.setDirty();
        ServerLevel level = player.server.getLevel(Headspace.LEVEL);
        if (level == null) {
            return;
        }
        Vec3 seat = omoriSeat(), mariAt = MariStory.picnic();
        level.getChunk(BlockPos.containing(seat));
        player.teleportTo(level, seat.x, seat.y, seat.z, yawTo(seat, mariAt), 10);
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(Math.max(com.omori.omorimod.stats.AsItComes.last(player), player.getMaxHealth() * 0.1F));
        Sitting.holdSitting(player);
        MariEntity mari = MariStory.find(player.server);
        if (mari != null) {
            sitMari(level, mari, mariAt, yawTo(mariAt, seat));
            seatedBy = player.getUUID();
        }
        placeTv(level);
    }

    /** "Mari?" sat there by that OMORI, sat at its own place ({@link #omoriSeat}), each turned to the other, till {@link #upFrom} (headspace/ByYourSide). */
    static void sitWith(ServerPlayer player, MariEntity mari) {
        Vec3 at = MariStory.picnic();
        sitMari(player.serverLevel(), mari, at, yawTo(at, omoriSeat()));
        seatedBy = player.getUUID();
    }

    /** That OMORI sits by her there no more: she gets up (if it was by it she sat). */
    static void upFrom(ServerPlayer player) {
        if (player.getUUID().equals(seatedBy)) {
            standMari(player.server);
        }
    }

    /** "Mari?" sat at the picnic (on a seat of her own there, as at her picnics), turned to OMORI. */
    private static void sitMari(ServerLevel level, MariEntity mari, Vec3 at, float yaw) {
        standMari(level.getServer());
        if (mari.level() != level) {
            Entity moved = mari.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(level, at, Vec3.ZERO, yaw, 0,
                    net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
            if (!(moved instanceof MariEntity there)) {
                return;
            }
            mari = there;
        }
        mari.getNavigation().stop();
        Display.ItemDisplay seat = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        // (A sitting body's hips are 0.6 over its seat's point: on the ground.)
        seat.moveTo(at.x, at.y - 0.55, at.z, yaw, 0);
        seat.addTag(SEAT_TAG);
        level.addFreshEntity(seat);
        mari.moveTo(at.x, at.y, at.z, yaw, 0);
        mari.setYBodyRot(yaw);
        mari.setYHeadRot(yaw);
        mari.startRiding(seat, true);
        mariSeated = true;
    }

    /** "Mari?" up from her seat at the picnic (if she was on it), following OMORI again. */
    private static void standMari(MinecraftServer server) {
        mariSeated = false;
        seatedBy = null;
        MariEntity mari = MariStory.find(server);
        if (mari != null && mari.getVehicle() instanceof Display.ItemDisplay seat && seat.getTags().contains(SEAT_TAG)) {
            mari.stopRiding();
            Vec3 at = MariStory.picnic();
            mari.moveTo(mari.getX(), at.y, mari.getZ(), mari.getYRot(), mari.getXRot());
        }
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            Vec3 at = MariStory.picnic();
            for (Display.ItemDisplay seat : level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(at, at).inflate(4),
                    e -> e.getTags().contains(SEAT_TAG))) {
                seat.discard();
            }
        }
    }

    /**
     * OMORI touches the house: it shakes a little, crackling; its screen on its bars and OMORI in no scene, its picture
     * changes too, OMORI hopping back from it (to before its screen's middle, TV_STEP_BACK out): TV GIRL looking out at
     * it, asking where she is (beat "tv_girl"); with "Mari?" following it, near, she comes to its side, turned to the
     * screen, and they talk on (beat "tv_girl_mari"); its bars again once it is over.
     */
    public static void touchTv(ServerPlayer player, TvHouseEntity tv) {
        tv.shake();
        if (tv.screen() != TvHouseEntity.BARS || ForestStory.playing(player) != null || player.isSpectator()) {
            return;
        }
        tv.setScreen(TvHouseEntity.TV_GIRL);
        // (Startled, OMORI hops back from it, to see it all: its client's scene, hopBack. Where it lands.)
        Vec3 stand = player.position().add(hopBack(tv, player.position()).multiply(HOP_REACH, 0, HOP_REACH));
        MariEntity mari = mariWith(player);
        // Its cord plugged in: her monitors on (once; after, she reminds OMORI of the machine). Once OMORI has her REMOTE
        // EXECUTOR, she talks it through (once: only then can it be used); after that, a word of hers until it has been used;
        // used, how cool it is (once); after that, her offer of others' gameplay (tvgirl/TvStream).
        Data data = data(player.server);
        // (Her monitors on, and THE ABYSS's red sphere absorbed by this OMORI, her call made: before anything else of hers,
        // what she has made of it, followup/FollowUps: her sign over her TV until then.)
        String beat = !data.cordPlugged ? mari == null ? "tv_girl" : "tv_girl_mari" : !data.monitors ? "tv_girl_monitors"
                : com.omori.omorimod.followup.FollowUps.stage(player) == com.omori.omorimod.followup.FollowUps.ABSORBED ? "tv_girl_followups"
                : Stranger.tvGirlWaits(player) ? mari == null ? "tv_girl_vulnerability" : "tv_girl_vulnerability_mari"
                : !com.omori.omorimod.tvgirl.RemoteExecutor.has(player) ? "tv_girl_remind"
                : !com.omori.omorimod.tvgirl.RemoteExecutor.data(player).talked() ? "tv_girl_executor"
                : !com.omori.omorimod.tvgirl.RemoteExecutor.data(player).used() ? "tv_girl_executor_again"
                : !com.omori.omorimod.tvgirl.RemoteExecutor.data(player).bragged() ? "tv_girl_cool" : "tv_girl_gameplay";
        // The first time since DADDY LONGLEGS came to the playground: her word on him first (the client's scene).
        if (DaddyLongLegs.tvGirlAsks(player)) {
            ForestStory.fx(player, "tv_girl_daddy");
        }
        if (mari == null) {
            ForestStory.beat(player, beat);
            return;
        }
        // At its side away from the house's middle (the camera on the screen is aside the other way), a little behind it.
        Vec3 screen = tv.position().add(0, TvHouseEntity.SCREEN_UP, 0);
        Vec3 toScreen = screen.subtract(stand).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-toScreen.z, 0, toScreen.x);
        Vec3 across = new Vec3(Math.cos(Math.toRadians(tv.getYRot())), 0, Math.sin(Math.toRadians(tv.getYRot())));
        if (stand.subtract(tv.position()).dot(across) * side.dot(across) < 0) {
            side = side.scale(-1);
        }
        Vec3 at = MariStory.safeSpot(player.serverLevel(), stand.add(side.scale(1.3)).subtract(toScreen.scale(0.4)));
        mari.getNavigation().stop();
        mari.moveTo(at.x, at.y, at.z, yawTo(at, screen), 0);
        mari.setYHeadRot(mari.getYRot());
        mari.watch(screen, TvHouseEntity.GIRL_AT_MOST);
        ForestStory.beat(player, beat);
    }

    /**
     * OMORI touching the house from there, startled: how it hops back from it, to before its screen's middle (its motion as
     * it starts: none when it is far enough already, not in front of it, or too far from there; landing about HOP_REACH
     * times as far as it goes a tick).
     */
    public static Vec3 hopBack(TvHouseEntity tv, Vec3 from) {
        Vec3 front = Vec3.directionFromRotation(0, tv.getYRot());
        double ahead = from.subtract(tv.position()).dot(front) - TvHouseEntity.SCREEN_OUT;
        Vec3 to = tv.position().add(front.scale(TvHouseEntity.SCREEN_OUT + TV_STEP_BACK)).subtract(from).multiply(1, 0, 1);
        if (ahead >= TV_HOP_NEAREST || ahead < -0.5 || to.length() > TV_HOP_FURTHEST) {
            return Vec3.ZERO;
        }
        return new Vec3(to.x / HOP_REACH, HOP_UP, to.z / HOP_REACH);
    }

    /** Whether someone near that house is in its scene now (TV GIRL is talking to them: she stays on). */
    static boolean tvGirlWatched(TvHouseEntity tv) {
        for (ServerPlayer player : tv.level().getEntitiesOfClass(ServerPlayer.class, tv.getBoundingBox().inflate(32))) {
            String beat = ForestStory.playing(player);
            if (beat != null && beat.startsWith("tv_girl")) {
                return true;
            }
        }
        return false;
    }

    /** The house by the playground's way out (once it has come down), if it isn't there (one from elsewhere moved there). */
    public static void placeTv(ServerLevel level) {
        Vec3 at = tvSpot();
        level.getChunk(BlockPos.containing(at));
        List<TvHouseEntity> there = level.getEntitiesOfClass(TvHouseEntity.class, new AABB(at, at).inflate(32));
        if (!there.isEmpty()) {
            TvHouseEntity tv = there.get(0);
            if (tv.distanceToSqr(at) > 0.01) {
                tv.moveTo(at.x, at.y, at.z, 180, 0);
            }
            there.stream().skip(1).forEach(Entity::discard);
            syncCord(level, tv);
            return;
        }
        TvHouseEntity tv = ModEntities.TV_HOUSE.get().create(level);
        if (tv != null) {
            tv.moveTo(at.x, at.y, at.z, 180, 0);
            level.addFreshEntity(tv);
            syncCord(level, tv);
        }
    }

    // ---------------------------------------------------------------- the house's power cord

    /**
     * Where its plug lies unplugged (its pixels, its middle on the ground: tools/TvHouse's CABLE_WAY's end, its plug on);
     * where OMORI takes it from, before its left side's back (pixels); how far before the grass block (blocks) OMORI stands
     * to plug it in, how far out of the block's middle (blocks) the plug goes in.
     */
    private static final Vec3 PLUG_PX = new Vec3(-38.4, 0, -43.1), CORD_TAKE_PX = new Vec3(-40, 0, -54);
    private static final double CORD_STAND = 1.3;
    /** (Well in: the block turns, its sides coming and going as it does.) */
    public static final double CORD_BLOCK_FACE = 0.3;
    /**
     * Where "Mari?" (following OMORI) watches it from (the house's pixels: past the grass block from it; out of the way of
     * OMORI's walk and the camera's eyes; near enough where OMORI plugs it in that she stays there after, not walking
     * under the block to it), how long at most (ticks: its scene's over before).
     */
    private static final Vec3 CORD_MARI_PX = new Vec3(-90, 0, 8);
    private static final int CORD_MARI_WATCH = 600;

    /** The grass block (the way out) the house's cord is plugged into: its middle. */
    public static Vec3 cordBlock() {
        return ForestStory.portal();
    }

    /** Where OMORI stands to take the plug (on the ground behind the house, by its left side). */
    public static Vec3 cordTake(TvHouseEntity tv) {
        return tv.modelToWorld(CORD_TAKE_PX);
    }

    /** Where OMORI stands to plug it into the grass block (before it, the house's way, on the ground). */
    public static Vec3 cordStand(TvHouseEntity tv) {
        Vec3 block = cordBlock(), toHouse = tv.position().subtract(block).multiply(1, 0, 1).normalize();
        return new Vec3(block.x + toHouse.x * CORD_STAND, tv.getY(), block.z + toHouse.z * CORD_STAND);
    }

    /**
     * The house's cord as its story has it: plugged into the grass block by it; else lying unplugged behind it, a place to
     * touch where its plug lies (TvPlugEntity: one, there), the red hand over it once TV GIRL and "Mari?" have talked.
     */
    static void syncCord(ServerLevel level, TvHouseEntity tv) {
        Data data = data(level.getServer());
        Vec3 at = tv.modelToWorld(PLUG_PX);
        List<TvPlugEntity> plugs = level.getEntitiesOfClass(TvPlugEntity.class, new AABB(at, at).inflate(8));
        if (data.cordPlugged) {
            if (tv.cord() != TvHouseEntity.CORD_PLUGGED) {
                tv.setCord(TvHouseEntity.CORD_PLUGGED, -1);
            }
            plugs.forEach(Entity::discard);
            return;
        }
        if (tv.cord() == TvHouseEntity.CORD_PLUGGED || tv.cord() == TvHouseEntity.CORD_CARRIED && !carrying(level, tv)) {
            tv.setCord(TvHouseEntity.CORD_LYING, -1);
        }
        TvPlugEntity plug = plugs.isEmpty() ? ModEntities.TV_PLUG.get().create(level) : plugs.get(0);
        if (plug == null) {
            return;
        }
        if (plugs.isEmpty()) {
            plug.moveTo(at.x, at.y, at.z, 0, 0);
            level.addFreshEntity(plug);
        } else if (plug.distanceToSqr(at) > 0.01) {
            plug.moveTo(at.x, at.y, at.z, 0, 0);
        }
        plugs.stream().skip(1).forEach(Entity::discard);
        plug.setHinted(data.cordHint && tv.cord() == TvHouseEntity.CORD_LYING);
    }

    /** Whether someone carrying that house's plug is still in its cord's scene. */
    private static boolean carrying(ServerLevel level, TvHouseEntity tv) {
        return level.getEntity(tv.carrier()) instanceof ServerPlayer player && "tv_cord".equals(ForestStory.playing(player));
    }

    /**
     * OMORI touches the plug: once the red hand is over it (TV GIRL and "Mari?" have talked), what to connect it to is asked
     * (beat "tv_cord": the world's name, glitched; YES, or NO glitching into YES), then OMORI plugs it into the grass block
     * by the house (TV_CORD_TAKE, TV_CORD_PLUG), everything glitching till it holds.
     */
    public static void touchPlug(ServerPlayer player, TvPlugEntity plug) {
        Data data = data(player.server);
        if (!plug.hinted() || data.cordPlugged || ForestStory.playing(player) != null || player.isSpectator()) {
            return;
        }
        ForestStory.beat(player, "tv_cord");
    }

    /**
     * Its cord's scene: OMORI behind the house by its plug, the plug in its hand (the cord carried), turned to the grass
     * block; "Mari?" (with it) stood by to watch, past the block (if there's room there), her eyes on it.
     */
    private static void takeCord(ServerPlayer player) {
        for (TvHouseEntity tv : player.serverLevel().getEntitiesOfClass(TvHouseEntity.class, player.getBoundingBox().inflate(24))) {
            if (tv.cord() != TvHouseEntity.CORD_LYING) {
                continue;
            }
            MariEntity mari = mariWith(player);
            Vec3 at = cordTake(tv), to = cordStand(tv);
            player.teleportTo(player.serverLevel(), at.x, tv.getY(), at.z, yawTo(at, to), 0);
            player.setDeltaMovement(Vec3.ZERO);
            tv.setCord(TvHouseEntity.CORD_CARRIED, player.getId());
            syncCord(player.serverLevel(), tv);
            if (mari != null) {
                Vec3 spot = tv.modelToWorld(CORD_MARI_PX);
                AABB there = mari.getBoundingBox().move(spot.x - mari.getX(), tv.getY() - mari.getY(), spot.z - mari.getZ());
                if (player.serverLevel().noCollision(mari, there)
                        && player.serverLevel().getBlockState(BlockPos.containing(spot.x, tv.getY() - 0.5, spot.z)).isSolid()) {
                    mari.getNavigation().stop();
                    mari.moveTo(spot.x, tv.getY(), spot.z, yawTo(spot, cordBlock()), 0);
                    mari.setYHeadRot(mari.getYRot());
                }
                mari.watch(cordBlock(), CORD_MARI_WATCH);
            }
            return;
        }
    }

    /** Its cord's scene: plugged into the grass block (kept), OMORI before the block (where it walked to), facing it. */
    private static void plugCord(ServerPlayer player) {
        Data data = data(player.server);
        for (TvHouseEntity tv : player.serverLevel().getEntitiesOfClass(TvHouseEntity.class, player.getBoundingBox().inflate(24))) {
            if (tv.cord() != TvHouseEntity.CORD_CARRIED || tv.carrier() != player.getId()) {
                continue;
            }
            data.cordPlugged = true;
            data.cordHint = false;
            data.setDirty();
            Vec3 at = cordStand(tv);
            player.teleportTo(player.serverLevel(), at.x, tv.getY(), at.z, yawTo(at, cordBlock()), 0);
            syncCord(player.serverLevel(), tv);
            return;
        }
    }

    /** For tests: whether the house's cord is plugged in (kept), and whether its red hand is to be over its plug. */
    public static boolean[] cordForTests(MinecraftServer server) {
        Data data = data(server);
        return new boolean[]{data.cordPlugged, data.cordHint};
    }

    /** For tests: whether TV GIRL's monitors' scene has been (set: so, or to come again). */
    public static boolean monitorsForTests(MinecraftServer server) {
        return data(server).monitors;
    }

    public static void monitorsForTests(MinecraftServer server, boolean been) {
        Data data = data(server);
        data.monitors = been;
        data.setDirty();
    }

    /** "Mari?" following that player, near it. */
    @Nullable
    private static MariEntity mariWith(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        return mari != null && !mari.isToast() && player.getUUID().equals(mari.owner()) && mari.level() == player.level()
                && mari.distanceTo(player) < MARI_NEAR ? mari : null;
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
    }

    /** How far OMORI has come with the house, for "Mari?"'s ADVICE. */
    public enum TvStep {
        /** Its house hasn't come down on it yet (up the ladder). */
        LADDER,
        /** It has: TV GIRL to be talked to, with "Mari?". */
        TALK,
        /** They have talked: its cord to be plugged in (the red hand over its plug). */
        CORD,
        /** Plugged in: TV GIRL's monitors to be seen (touching it again). */
        MONITORS,
        /** All that has been: her request typed into the machine. */
        DONE
    }

    /** How far that player has come with the house. */
    public static TvStep tvStep(ServerPlayer player) {
        Data data = data(player.server);
        return data.monitors ? TvStep.DONE : !data.fell.contains(player.getUUID()) && !data.cordPlugged ? TvStep.LADDER
                : data.cordPlugged ? TvStep.MONITORS : data.cordHint ? TvStep.CORD : TvStep.TALK;
    }

    /** For tests: that far with the house. */
    public static void tvStepForTests(ServerPlayer player, TvStep step) {
        Data data = data(player.server);
        if (step == TvStep.LADDER) {
            data.fell.remove(player.getUUID());
        } else {
            data.fell.add(player.getUUID());
        }
        data.cordHint = step.ordinal() >= TvStep.CORD.ordinal();
        data.cordPlugged = step.ordinal() >= TvStep.MONITORS.ordinal();
        data.monitors = step == TvStep.DONE;
        data.setDirty();
    }

    /** For tests: the house by the way out (come down for that player), its cord plugged in, her monitors' scene been. */
    public static void readyForExecutorForTests(ServerPlayer player) {
        Data data = data(player.server);
        data.fell.add(player.getUUID());
        data.tv = true;
        data.cordHint = true;
        data.cordPlugged = true;
        data.monitors = true;
        data.setDirty();
        ServerLevel level = player.server.getLevel(Headspace.LEVEL);
        if (level != null) {
            placeTv(level);
        }
    }

    /** For tests: whether that player's house has come down (its sky scene played). */
    public static boolean fellForTests(ServerPlayer player) {
        return data(player.server).fell.contains(player.getUUID());
    }

    /** For tests (and /vastforest story): all of it to come again; the house gone. */
    public static void reset(MinecraftServer server) {
        Data data = data(server);
        data.fell.clear();
        data.tv = false;
        data.cordHint = false;
        data.cordPlugged = false;
        data.monitors = false;
        data.setDirty();
        com.omori.omorimod.recycle.RecycleMachine.untype(server);
        COOKIES.clear();
        SAT.clear();
        standMari(server);
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        if (level != null) {
            Vec3 at = tvSpot();
            level.getChunk(BlockPos.containing(at));
            level.getEntitiesOfClass(TvHouseEntity.class, new AABB(at, at).inflate(32)).forEach(Entity::discard);
            level.getEntitiesOfClass(TvPlugEntity.class, new AABB(at, at).inflate(32)).forEach(Entity::discard);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        COOKIES.remove(id);
        if ((SAT.remove(id) || id.equals(seatedBy)) && event.getEntity() instanceof ServerPlayer player) {
            standMari(player.server);
        }
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_ladder_story");
    }

    static final class Data extends SavedData {
        /** Who has had its sky scene (the house came down on it). */
        final Set<UUID> fell = new HashSet<>();
        /** Whether the house stands by the playground's way out. */
        boolean tv;
        /** Whether its cord can be touched (the red hand over it: TV GIRL and "Mari?" have talked); whether it is plugged in. */
        boolean cordHint, cordPlugged;
        /** Whether TV GIRL's monitors' scene has been (her REMOTE EXECUTOR typed into the RECYCLING MACHINE). */
        boolean monitors;

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            for (Tag t : tag.getList("Fell", Tag.TAG_STRING)) {
                try {
                    d.fell.add(UUID.fromString(t.getAsString()));
                } catch (IllegalArgumentException ignored) {
                }
            }
            d.tv = tag.getBoolean("Tv");
            d.cordHint = tag.getBoolean("CordHint");
            d.cordPlugged = tag.getBoolean("CordPlugged");
            d.monitors = tag.getBoolean("Monitors");
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag fell = new ListTag();
            this.fell.forEach(id -> fell.add(StringTag.valueOf(id.toString())));
            tag.put("Fell", fell);
            tag.putBoolean("Tv", tv);
            tag.putBoolean("CordHint", cordHint);
            tag.putBoolean("CordPlugged", cordPlugged);
            tag.putBoolean("Monitors", monitors);
            return tag;
        }
    }
}
