package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "Mari?" making a picnic, asked by OMORI: not with monsters within 16 blocks ("too dangerous"); a free 5 x 7 place, 5
 * high, with ground under it, that she can walk to, near her (else "no room"). She stops following, walks there slowly,
 * puts her basket down (a player's arm swing) and stands looking at it; once no OMORI looks her way, the picnic is all
 * there at once (her glitch over all of it) and she sits on it. Talked to before that: "don't rush me".
 * <p>
 * Made, it is a safe place: nobody in it can be a mob's target (those after them give up), "Mari?" in it can't be hurt
 * and is kept whole, its food heals OMORI (not while a player who isn't OMORI fights it), and nobody breaks or builds
 * anything in it. A player who isn't OMORI fighting an OMORI where "Mari?" sees it (32 blocks) makes her angry: she
 * shouts at the bullies (the chat, 64 blocks), kneels by her basket for things (rummaging in it, one out in her hand)
 * and throws them overarm, 5 at a time, a second apart (now and then cookies to a hurt OMORI instead), until the fight is
 * over; then a word about it.
 * <p>
 * Gone (all of it) when she stops: told to follow, TOAST, gone, gone elsewhere, her OMORI dead or away.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MariPicnic {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.";
    private static final String SEAT_TAG = "omori_mari_seat";
    /**
     * Her things from the basket in a fight (ticks from kneeling by it, MariEntity#gatherAt; client/MariPoses): down on
     * one knee by then, rummaging in it, one out in her hand then, up again by then. Her arm back this long before each
     * throw (MariEntity#throwAt).
     */
    public static final int KNELT = 7, TAKE_OUT = 22, GATHER_TICKS = 34, WIND_UP = 6;

    public enum Stage {
        NONE, GOING, BASKET, COMPLETE
    }

    /** A "Mari?"'s picnic, from her asked to make it to its end. */
    public static final class State {
        Stage stage = Stage.NONE;
        Vec3 center = Vec3.ZERO;
        boolean alongX;
        @Nullable
        UUID picnic, seat;
        /** Her MAILBOX in a corner of it (MariShop), once it is her shop. */
        @Nullable
        UUID mailbox;
        long since;
        int unwatched;
        @Nullable
        UUID talker;
        long talkUntil;
        // Her fight.
        boolean fighting;
        final Map<UUID, Long> bullies = new HashMap<>();
        int held;
        long next;
        boolean gathering;
        /** What she throws next (in her hand), at whom (chosen as her arm goes back), when the next is in her hand. */
        MariThrown.Kind kind = MariThrown.Kind.CANDY;
        @Nullable
        LivingEntity aim;
        long inHandAt = Long.MAX_VALUE;
        /** Things thrown since she was asked for the picnic. */
        int thrown;

        public Stage stage() {
            return stage;
        }

        public boolean fighting() {
            return fighting;
        }

        public Vec3 center() {
            return center;
        }

        public int thrown() {
            return thrown;
        }
    }

    /** Picnics standing now (the server's). */
    private static final List<PicnicEntity> STANDING = new ArrayList<>();
    /** OMORI players' fights with players who aren't (each side: the other, when last hit). */
    private static final Map<UUID, Map<UUID, Long>> FIGHTS = new HashMap<>();

    private MariPicnic() {
    }

    private static void say(ServerPlayer player, String key) {
        OmoriMessages.show(player, Component.literal("MARI?"), Component.translatable(KEY + key));
    }

    // ---------------------------------------------------------------- asked

    /** OMORI asks for a picnic. */
    public static void start(ServerPlayer player, MariEntity mari) {
        State s = mari.picnic;
        if (s.stage != Stage.NONE || !(mari.level() instanceof ServerLevel level)) {
            return;
        }
        if (!level.getEntitiesOfClass(Mob.class, mari.getBoundingBox().inflate(16), m -> m instanceof Enemy && m.isAlive()).isEmpty()) {
            say(player, "picnic.danger");
            return;
        }
        Spot spot = find(level, mari);
        if (spot == null) {
            say(player, "picnic.no_room");
            return;
        }
        say(player, "picnic.ok");
        mari.setOwner(null);
        mari.setWaitingFor(player.getUUID());
        s.stage = Stage.GOING;
        s.center = spot.center;
        s.alongX = spot.alongX;
        s.since = level.getGameTime();
        s.unwatched = 0;
        s.thrown = 0;
        walk(mari);
    }

    private record Spot(Vec3 center, boolean alongX) {
    }

    /** A free 5 x 7 place, 5 high, ground under all of it, near her (12 blocks), that she can walk to: the nearest. */
    @Nullable
    private static Spot find(ServerLevel level, MariEntity mari) {
        BlockPos base = mari.blockPosition();
        int paths = 0;
        for (int r = 0; r <= 12; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = 0; dy <= 4; dy++) {
                        for (int sy : dy == 0 ? new int[]{0} : new int[]{dy, -dy}) {
                            BlockPos c = base.offset(dx, sy, dz);
                            for (boolean alongX : new boolean[]{false, true}) {
                                if (!free(level, c, alongX)) continue;
                                if (++paths > 40) return null;
                                Path path = mari.getNavigation().createPath(c, 1);
                                if (path != null && path.canReach()) {
                                    return new Spot(new Vec3(c.getX() + 0.5, c.getY(), c.getZ() + 0.5), alongX);
                                }
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    /** Whether the 5 x 7 place round {@code c} (its middle, on the ground) is free: ground under it, nothing in it. */
    private static boolean free(ServerLevel level, BlockPos c, boolean alongX) {
        int hx = alongX ? 3 : 2, hz = alongX ? 2 : 3;
        for (int x = -hx; x <= hx; x++) {
            for (int z = -hz; z <= hz; z++) {
                BlockPos ground = c.offset(x, -1, z);
                if (!level.getBlockState(ground).isFaceSturdy(level, ground, net.minecraft.core.Direction.UP)) return false;
                for (int y = 0; y < PicnicEntity.HIGH; y++) {
                    BlockPos p = c.offset(x, y, z);
                    if (!level.getBlockState(p).isAir() || !level.getFluidState(p).isEmpty()) return false;
                }
            }
        }
        for (PicnicEntity other : STANDING) {
            if (other.level() == level && other.area().inflate(1).contains(Vec3.atCenterOf(c))) return false;
        }
        return true;
    }

    /** Where she stands while she sets it up: at one end, facing the basket. */
    private static Vec3 standing(State s) {
        return s.center.add(s.alongX ? 2.4 : 0, 0, s.alongX ? 0 : 2.4);
    }

    private static Vec3 basket(State s) {
        return s.center.add(s.alongX ? -1.2 : 0, 0, s.alongX ? 0 : -1.2);
    }

    private static void walk(MariEntity mari) {
        Vec3 to = standing(mari.picnic);
        // Slowly: half her own pace.
        mari.getNavigation().moveTo(to.x, to.y, to.z, 0.5);
    }

    // ---------------------------------------------------------------- her picnic, each tick

    static void tick(MariEntity mari) {
        State s = mari.picnic;
        if (s.stage == Stage.NONE || !(mari.level() instanceof ServerLevel level)) {
            return;
        }
        ServerPlayer omori = s.talker == null ? null : (ServerPlayer) level.getPlayerByUUID(s.talker);
        ServerPlayer waitedFor = mari.waitingFor() == null ? null : level.getServer().getPlayerList().getPlayer(mari.waitingFor());
        // Failsafes: TOAST, told to follow, her OMORI dead or away, she taken elsewhere (on her way: the place may be
        // up to 12 blocks off each way).
        int away = s.stage == Stage.GOING ? 24 : 14;
        if (mari.isToast() || mari.owner() != null || waitedFor == null || !waitedFor.isAlive()
                || mari.position().distanceToSqr(s.center) > away * away) {
            cancel(mari);
            return;
        }
        long now = level.getGameTime();
        boolean talking = omori != null && now < s.talkUntil;
        if (!talking) {
            s.talker = null;
        }
        switch (s.stage) {
            case GOING -> {
                if (talking) {
                    mari.getLookControl().setLookAt(omori, 30, 30);
                }
                Vec3 to = standing(s);
                if (mari.position().distanceToSqr(to) < 0.8 * 0.8 || now - s.since > 400) {
                    // (Stuck on the way: there anyway.)
                    if (mari.position().distanceToSqr(to) > 1) {
                        mari.moveTo(to.x, to.y, to.z, mari.getYRot(), 0);
                    }
                    mari.getNavigation().stop();
                    putBasket(mari, level);
                } else if (mari.getNavigation().isDone() && mari.position().distanceToSqr(to) < 3 * 3) {
                    // (Her path's end is only near it: the last steps straight there.)
                    mari.getMoveControl().setWantedPosition(to.x, to.y, to.z, 0.5);
                } else if (now % 20 == 0) {
                    walk(mari);
                }
            }
            case BASKET -> {
                Vec3 b = basket(s);
                if (talking) {
                    mari.getLookControl().setLookAt(omori, 30, 30);
                } else {
                    mari.getLookControl().setLookAt(b.x, b.y + 0.4, b.z, 20, 40);
                }
                if (now % 5 == 0) {
                    s.unwatched = watched(level, mari) ? 0 : s.unwatched + 5;
                    if (s.unwatched >= 40 && !talking) {
                        complete(mari, level);
                    }
                }
            }
            case COMPLETE -> {
                PicnicEntity picnic = picnic(level, s);
                if (picnic == null) {
                    cancel(mari);
                    return;
                }
                if (now % 20 == 0) {
                    // Kept whole while she is in it.
                    if (picnic.holds(mari)) {
                        mari.setHealth(mari.getMaxHealth());
                        mari.fullJuice();
                    }
                    calmMobs(level, picnic);
                }
                if (s.fighting) {
                    fight(mari, level, picnic, now);
                } else if (talking) {
                    // Sitting, she turns to OMORI and looks it in the eyes.
                    turnTo(mari, omori.getX(), omori.getZ());
                    mari.getLookControl().setLookAt(omori.getX(), omori.getEyeY(), omori.getZ(), 40, 60);
                } else {
                    Vec3 b = basket(s);
                    if (mari.isPassenger()) {
                        turnTo(mari, b.x, b.z);
                    }
                    mari.getLookControl().setLookAt(b.x, b.y + 0.3, b.z, 20, 40);
                    if (!mari.isPassenger()) {
                        sit(mari, level);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Talked to while she sets it up: she looks at OMORI ("don't rush me") until the talk is over. */
    static boolean busy(MariEntity mari, ServerPlayer player) {
        State s = mari.picnic;
        if (s.stage != Stage.GOING && s.stage != Stage.BASKET) {
            return false;
        }
        s.talker = player.getUUID();
        s.talkUntil = player.level().getGameTime() + 400;
        return true;
    }

    /** Talked to at her picnic, made: she turns to OMORI until the talk is over. */
    static void listen(MariEntity mari, ServerPlayer player) {
        State s = mari.picnic;
        if (s.stage == Stage.COMPLETE) {
            s.talker = player.getUUID();
            s.talkUntil = player.level().getGameTime() + 400;
        }
    }

    /** Her body (sitting: all of her) a little more towards a place, 15 degrees a tick at most. */
    private static void turnTo(MariEntity mari, double x, double z) {
        float want = (float) Math.toDegrees(Math.atan2(-(x - mari.getX()), z - mari.getZ()));
        float body = net.minecraft.util.Mth.approachDegrees(mari.yBodyRot, want, 15);
        mari.setYBodyRot(body);
        mari.setYRot(body);
    }

    static void talkOver(MariEntity mari) {
        mari.picnic.talker = null;
    }

    /** Whether an OMORI looks her way (within 60 degrees of where it looks, and in sight). */
    private static boolean watched(ServerLevel level, MariEntity mari) {
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !JuiceUtil.isOmori(p) || p.distanceToSqr(mari) > 64 * 64) continue;
            Vec3 to = mari.getEyePosition().subtract(p.getEyePosition());
            if (to.lengthSqr() < 1e-4) return true;
            if (to.normalize().dot(p.getViewVector(1)) > Math.cos(Math.toRadians(60)) && p.hasLineOfSight(mari)) {
                return true;
            }
        }
        return false;
    }

    private static void putBasket(MariEntity mari, ServerLevel level) {
        State s = mari.picnic;
        Vec3 b = basket(s);
        mari.getLookControl().setLookAt(b.x, b.y, b.z, 90, 90);
        mari.swing(InteractionHand.MAIN_HAND);
        PicnicEntity picnic = ModEntities.PICNIC.get().create(level);
        if (picnic == null) {
            cancel(mari);
            return;
        }
        picnic.moveTo(s.center.x, s.center.y, s.center.z, 0, 0);
        picnic.setAlongX(s.alongX);
        picnic.setMari(mari.getUUID());
        level.addFreshEntity(picnic);
        STANDING.add(picnic);
        level.playSound(null, b.x, b.y, b.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1, 1);
        s.picnic = picnic.getUUID();
        s.stage = Stage.BASKET;
        s.unwatched = 0;
    }

    /** No OMORI looking: all of it there at once, with her glitch over all of it; she sits on it. */
    private static void complete(MariEntity mari, ServerLevel level) {
        State s = mari.picnic;
        PicnicEntity picnic = picnic(level, s);
        if (picnic == null) {
            cancel(mari);
            return;
        }
        picnic.setComplete(true);
        AABB area = picnic.area();
        int[] colours = {0x54E8FF, 0xFF3CC8, 0x6C0EFF, 0xFFFFFF};
        for (int c : colours) {
            Vector3f rgb = new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
            level.sendParticles(new DustParticleOptions(rgb, 1.6F), area.getCenter().x, area.minY + 1.5, area.getCenter().z, 60,
                    area.getXsize() / 3, 0.7, area.getZsize() / 3, 0);
        }
        Vec3 c = area.getCenter();
        level.playSound(null, c.x, c.y, c.z, ModSounds.MARI_GLITCH.get(), SoundSource.NEUTRAL, 1, 0.8F);
        level.playSound(null, c.x, c.y, c.z, ModSounds.MARI_STATIC.get(), SoundSource.NEUTRAL, 0.6F, 1);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(c) < 24 * 24) {
                PacketDistributor.sendToPlayer(p, new ShakePayload());
            }
        }
        // Her MAILBOX in a corner (once she took the playground's), turned to the picnic.
        if (MariShop.mailboxTaken(level.getServer())) {
            MariMailboxEntity mailbox = com.omori.omorimod.hangman.ModEntities.MARI_MAILBOX.get().create(level);
            if (mailbox != null) {
                Vec3 m = mailbox(s);
                float yaw = (float) Math.toDegrees(Math.atan2(-(s.center.x - m.x), s.center.z - m.z));
                mailbox.moveTo(m.x, m.y, m.z, yaw, 0);
                level.addFreshEntity(mailbox);
                s.mailbox = mailbox.getUUID();
            }
        }
        s.stage = Stage.COMPLETE;
        sit(mari, level);
    }

    /** Where her MAILBOX stands at it: a corner, a block in (it is 2 blocks wide), on the basket's side. */
    static Vec3 mailbox(State s) {
        double along = -(PicnicEntity.LONG / 2.0 - 1), across = PicnicEntity.WIDE / 2.0 - 1;
        return s.center.add(s.alongX ? along : across, 0, s.alongX ? across : along);
    }

    /** Sat down on the blanket by the basket (on a seat nobody sees), facing it. */
    private static void sit(MariEntity mari, ServerLevel level) {
        State s = mari.picnic;
        standUp(mari, level);
        Vec3 at = s.center.add(s.alongX ? 1.6 : 0, 0, s.alongX ? 0 : 1.6);
        Vec3 b = basket(s);
        float yaw = (float) Math.toDegrees(Math.atan2(-(b.x - at.x), b.z - at.z));
        Display.ItemDisplay seat = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        // (A sitting player's hips are 0.6 over its seat's point: on the ground.)
        seat.moveTo(at.x, at.y - 0.55, at.z, yaw, 0);
        seat.addTag(SEAT_TAG);
        level.addFreshEntity(seat);
        mari.moveTo(at.x, at.y, at.z, yaw, 0);
        mari.setYBodyRot(yaw);
        mari.startRiding(seat, true);
        s.seat = seat.getUUID();
    }

    static boolean isSeat(Entity vehicle) {
        return vehicle instanceof Display.ItemDisplay && vehicle.getTags().contains(SEAT_TAG);
    }

    private static void standUp(MariEntity mari, ServerLevel level) {
        State s = mari.picnic;
        if (mari.isPassenger()) {
            mari.stopRiding();
            // (Off the seat onto the blanket: not where the seat is, under the ground's top.)
            mari.moveTo(mari.getX(), s.center.y, mari.getZ(), mari.getYRot(), mari.getXRot());
        }
        if (s.seat != null && level.getEntity(s.seat) instanceof Entity seat) {
            seat.discard();
        }
        s.seat = null;
    }

    @Nullable
    private static PicnicEntity picnic(ServerLevel level, State s) {
        return s.picnic != null && level.getEntity(s.picnic) instanceof PicnicEntity p && p.isAlive() ? p : null;
    }

    /** All of it gone, she on her feet (and calm). */
    public static void cancel(MariEntity mari) {
        State s = mari.picnic;
        if (s.stage == Stage.NONE || !(mari.level() instanceof ServerLevel level)) {
            s.stage = Stage.NONE;
            return;
        }
        PicnicEntity picnic = picnic(level, s);
        if (picnic != null) {
            STANDING.remove(picnic);
            picnic.discard();
        }
        if (s.mailbox != null && level.getEntity(s.mailbox) instanceof MariMailboxEntity mailbox) {
            mailbox.discard();
        }
        s.mailbox = null;
        standUp(mari, level);
        if (s.fighting) {
            EmotionUtil.setAndSync(mari, Emotion.NEUTRAL);
            stopFighting(mari);
        }
        s.stage = Stage.NONE;
        s.picnic = null;
        s.fighting = false;
        s.bullies.clear();
        s.talker = null;
        mari.getNavigation().stop();
    }

    /** A picnic whose "Mari?" isn't making it (or is gone): gone. */
    static void check(PicnicEntity picnic) {
        if (!(picnic.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = picnic.mari();
        if (id == null || !(level.getEntity(id) instanceof MariEntity mari) || !picnic.getUUID().equals(mari.picnic.picnic)
                || mari.picnic.stage == Stage.NONE) {
            STANDING.remove(picnic);
            picnic.discard();
        }
    }

    /** Whether she is at her picnic, made (she can't be hurt there). */
    static boolean safe(MariEntity mari) {
        if (mari.picnic.stage != Stage.COMPLETE || !(mari.level() instanceof ServerLevel level)) {
            return false;
        }
        PicnicEntity picnic = picnic(level, mari.picnic);
        return picnic != null && picnic.holds(mari);
    }

    // ---------------------------------------------------------------- a safe place

    /** Whether an entity is at one of her picnics: in it, or by it (2 blocks round). OMORI sits down there (sit/Sitting). */
    public static boolean near(Entity entity) {
        STANDING.removeIf(p -> !p.isAlive());
        for (PicnicEntity p : STANDING) {
            if (p.level() == entity.level() && p.area().inflate(2, 0, 2).contains(entity.position().add(0, 0.1, 0))) return true;
        }
        return false;
    }

    @Nullable
    private static PicnicEntity holding(Entity entity, boolean madeOnly) {
        STANDING.removeIf(p -> !p.isAlive());
        for (PicnicEntity p : STANDING) {
            if (p.level() == entity.level() && (!madeOnly || p.complete()) && p.holds(entity)) return p;
        }
        return null;
    }

    @Nullable
    private static PicnicEntity holding(net.minecraft.world.level.LevelAccessor level, BlockPos pos) {
        STANDING.removeIf(p -> !p.isAlive());
        for (PicnicEntity p : STANDING) {
            if (p.level() == level && p.holds(pos)) return p;
        }
        return null;
    }

    /** Mobs after someone in the picnic give up. */
    private static void calmMobs(ServerLevel level, PicnicEntity picnic) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, picnic.area().inflate(32))) {
            LivingEntity target = mob.getTarget();
            if (target != null && picnic.holds(target)) {
                mob.setTarget(null);
            }
        }
    }

    /** Nobody in a made picnic (nor "Mari?" TOAST) becomes a mob's target. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target == null || target.level().isClientSide) {
            return;
        }
        if (target instanceof MariEntity mari && (mari.isToast() || mari.vanished()) || holding(target, true) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (holding(event.getLevel(), event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (holding(event.getLevel(), event.getPos()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> holding(event.getLevel(), pos) != null);
    }

    /** Its food used: OMORI's picnic (only OMORI's, and not while a player who isn't OMORI fights it). */
    static void eat(ServerPlayer player, PicnicEntity picnic) {
        if (!picnic.complete()) {
            return;
        }
        if (!JuiceUtil.isOmori(player)) {
            OmoriMessages.show(player, Component.translatable(KEY + "picnic.not_for_you"));
            return;
        }
        if (inFight(player)) {
            OmoriMessages.show(player, Component.translatable(KEY + "picnic.no_eating"));
            return;
        }
        Headspace.eatPicnic(player);
    }

    /** Her OMORI dead: her picnic gone. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        FIGHTS.remove(player.getUUID());
        MariEntity mari = MariStory.find(player.server);
        if (mari != null && player.getUUID().equals(mari.tiedTo())) {
            cancel(mari);
        }
    }

    // ---------------------------------------------------------------- fights

    /** Whether a player who isn't OMORI has fought this OMORI in the last 10 seconds. */
    static boolean inFight(ServerPlayer omori) {
        Map<UUID, Long> foes = FIGHTS.get(omori.getUUID());
        if (foes == null) {
            return false;
        }
        long now = omori.level().getGameTime();
        foes.values().removeIf(t -> now - t > 200 || t > now);
        return !foes.isEmpty();
    }

    /**
     * A player hitting another: an OMORI and one who isn't? A fight (and "Mari?" may see it). With MariConfig ALL, any
     * other creature hurting an OMORI is a bully to her too.
     */
    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == attacker || victim instanceof MariEntity || attacker instanceof MariEntity) {
            return;
        }
        long now = level.getGameTime();
        LivingEntity bully;
        if (victim instanceof ServerPlayer v && attacker instanceof ServerPlayer a) {
            boolean vo = JuiceUtil.isOmori(v), ao = JuiceUtil.isOmori(a);
            if (vo == ao) {
                return;
            }
            bully = vo ? a : v;
            FIGHTS.computeIfAbsent((vo ? v : a).getUUID(), k -> new HashMap<>()).put(bully.getUUID(), now);
        } else if (JuiceUtil.isOmori(victim) && !(attacker instanceof Player) && MariConfig.defendAgainst() == MariConfig.DefendAgainst.ALL) {
            bully = attacker;
        } else {
            return;
        }
        MariEntity mari = MariStory.find(level.getServer());
        if (mari == null || mari.level() != level || mari.picnic.stage != Stage.COMPLETE) {
            return;
        }
        boolean seen = mari.distanceTo(victim) <= 32 && mari.hasLineOfSight(victim) || mari.distanceTo(attacker) <= 32 && mari.hasLineOfSight(attacker);
        if (!seen) {
            return;
        }
        State s = mari.picnic;
        s.bullies.put(bully.getUUID(), now);
        if (!s.fighting) {
            s.fighting = true;
            s.gathering = true;
            s.held = 0;
            s.next = now + 10;
            standUp(mari, (ServerLevel) mari.level());
            // Angry, this once (she feels nothing else).
            EmotionUtil.forceAndSync(mari, Emotion.ANGRY);
            shout(mari, Component.translatable(KEY + "fight.start"));
        }
    }

    /** Said in the chat as a player would, to everyone within 64 blocks (TOAST says nothing). */
    private static void shout(MariEntity mari, Component what) {
        if (mari.isToast()) {
            return;
        }
        Component line = Component.translatable("chat.type.text", Component.literal(MariEntity.NAME), what);
        for (ServerPlayer p : ((ServerLevel) mari.level()).players()) {
            if (p.distanceTo(mari) <= 64) {
                p.sendSystemMessage(line);
            }
        }
    }

    /** Her fight, each tick: to the basket for things, then 5 throws a second apart; over when the bullies are. */
    private static void fight(MariEntity mari, ServerLevel level, PicnicEntity picnic, long now) {
        State s = mari.picnic;
        s.bullies.entrySet().removeIf(e -> {
            LivingEntity p = bully(level, e.getKey());
            return now - e.getValue() > 200 || p == null || !p.isAlive() || p.level() != level || p.distanceTo(mari) > 32;
        });
        if (s.bullies.isEmpty()) {
            s.fighting = false;
            stopFighting(mari);
            EmotionUtil.setAndSync(mari, Emotion.NEUTRAL);
            shout(mari, Component.translatable(KEY + "fight.end." + mari.getRandom().nextInt(4)));
            sit(mari, level);
            return;
        }
        Vec3 b = basket(s);
        if (s.gathering) {
            gather(mari, level, s, b, now);
            return;
        }
        // The next thing in her hand a moment after the last one went.
        if (s.held > 0 && now >= s.inHandAt) {
            s.inHandAt = Long.MAX_VALUE;
            hold(mari, s.kind);
        }
        // Her arm back before each throw: at whom it goes chosen then (a hurt OMORI's is a cookie).
        if (now >= s.next - WIND_UP && mari.throwAt() != s.next) {
            s.aim = target(mari, level, s);
            if (s.aim != null) {
                if (JuiceUtil.isOmori(s.aim)) {
                    s.kind = MariThrown.Kind.COOKIE;
                }
                hold(mari, s.kind);
                mari.setThrowAt(s.next);
            }
        }
        LivingEntity target = s.aim != null && s.aim.isAlive() && s.aim.level() == level ? s.aim : nearestBully(mari, level, s);
        if (target != null) {
            mari.getLookControl().setLookAt(target, 60, 60);
        }
        if (now < s.next) {
            return;
        }
        boolean woundUp = mari.throwAt() == s.next;
        s.next = now + 20;
        s.aim = null;
        if (!woundUp || target == null) {
            // (Nobody to throw it at: kept for the next.)
            return;
        }
        s.thrown++;
        // (Cookies only for an OMORI.)
        throwAt(mari, level, target, JuiceUtil.isOmori(target) ? MariThrown.Kind.COOKIE : s.kind == MariThrown.Kind.COOKIE ? anyKind(mari) : s.kind);
        hold(mari, null);
        s.kind = anyKind(mari);
        if (--s.held <= 0) {
            s.gathering = true;
            s.next = now + 15;
        } else {
            s.inHandAt = now + 6;
        }
    }

    /**
     * To her basket (the last steps straight there: her path stops short); there, down on one knee by it, facing it,
     * rummaging in it, five things from it (one in her hand), up again.
     */
    private static void gather(MariEntity mari, ServerLevel level, State s, Vec3 b, long now) {
        Vec3 by = b.add(s.alongX ? 0.9 : 0, 0, s.alongX ? 0 : 0.9);
        double dx = by.x - mari.getX(), dz = by.z - mari.getZ(), d = dx * dx + dz * dz;
        if (mari.gatherAt() < 0) {
            mari.getLookControl().setLookAt(b.x, b.y, b.z, 30, 30);
            // (Not quite there after 3 seconds: from where she is.)
            if (d > 0.35 * 0.35 && now < s.next + 60) {
                if (d > 4 * 4) {
                    if (now % 10 == 0) mari.getNavigation().moveTo(by.x, by.y, by.z, 1.0);
                } else {
                    // (In her picnic, nothing in the way: straight there; a path would end short of it.)
                    mari.getNavigation().stop();
                    mari.getMoveControl().setWantedPosition(by.x, by.y, by.z, 1.0);
                }
                return;
            }
            mari.getNavigation().stop();
            mari.setDeltaMovement(0, mari.getDeltaMovement().y, 0);
            if (now < s.next) {
                return;
            }
            // (Facing it from where she kneels.)
            float yaw = (float) Math.toDegrees(Math.atan2(-(b.x - by.x), b.z - by.z));
            mari.setYRot(yaw);
            mari.setYHeadRot(yaw);
            mari.setYBodyRot(yaw);
            mari.setGatherAt(now);
            return;
        }
        long t = now - mari.gatherAt();
        if (t < KNELT && d > 1e-4) {
            // The last of the way as she kneels (her steps never end quite there).
            mari.move(MoverType.SELF, new Vec3(dx, 0, dz).scale(1.0 / (KNELT - t)));
        }
        mari.getLookControl().setLookAt(b.x, b.y + 0.5, b.z, 30, 60);
        if (t == KNELT + 3 || t == KNELT + 8 || t == KNELT + 13) {
            // Rummaging in it.
            level.playSound(null, b.x, b.y, b.z, SoundEvents.BUNDLE_INSERT, SoundSource.NEUTRAL, 0.6F, 0.8F + 0.3F * mari.getRandom().nextFloat());
        }
        if (t == TAKE_OUT) {
            s.held = 5;
            s.kind = anyKind(mari);
            hold(mari, s.kind);
            level.playSound(null, b.x, b.y, b.z, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.NEUTRAL, 1, 1);
        }
        if (t >= GATHER_TICKS) {
            s.gathering = false;
            mari.setGatherAt(-1);
            s.next = now + 8;
        }
    }

    /** What she has in her hand (null: nothing), as everyone sees it: what she throws next. */
    private static void hold(MariEntity mari, @Nullable MariThrown.Kind kind) {
        mari.setItemSlot(EquipmentSlot.MAINHAND, kind == null ? ItemStack.EMPTY : new ItemStack(kind.item()));
    }

    /**
     * A cookie for a hurt OMORI, as at her picnics (headspace/LadderStory: after its fall): in her hand, her arm back
     * (WIND_UP ticks), then thrown at it (MariThrown: a quarter of its HEART back).
     */
    public static void cookieFor(MariEntity mari, LivingEntity target) {
        if (!(mari.level() instanceof ServerLevel level)) {
            return;
        }
        long at = level.getGameTime() + WIND_UP;
        hold(mari, MariThrown.Kind.COOKIE);
        mari.setThrowAt(at);
        mari.getLookControl().setLookAt(target, 60, 60);
        com.omori.omorimod.skill.SkillEffects.later(WIND_UP, () -> {
            if (mari.isAlive() && target.isAlive() && target.level() == level) {
                throwAt(mari, level, target, MariThrown.Kind.COOKIE);
            }
            hold(mari, null);
        });
    }

    /** Her fight over (or her picnic): nothing in her hand, nothing she was doing at her basket or throwing. */
    private static void stopFighting(MariEntity mari) {
        State s = mari.picnic;
        hold(mari, null);
        mari.setGatherAt(-1);
        mari.setThrowAt(-1);
        s.gathering = false;
        s.aim = null;
        s.inHandAt = Long.MAX_VALUE;
    }

    private static MariThrown.Kind anyKind(MariEntity mari) {
        return MariThrown.Kind.AT_BULLIES[mari.getRandom().nextInt(MariThrown.Kind.AT_BULLIES.length)];
    }

    /** Who she throws at: a hurt OMORI (half its HEART or less) one time in five, else the nearest bully she sees. */
    @Nullable
    private static LivingEntity target(MariEntity mari, ServerLevel level, State s) {
        if (mari.getRandom().nextFloat() < 0.2F) {
            for (ServerPlayer p : level.players()) {
                if (JuiceUtil.isOmori(p) && p.isAlive() && p.getHealth() <= p.getMaxHealth() / 2 && p.distanceTo(mari) <= 32
                        && mari.hasLineOfSight(p)) {
                    return p;
                }
            }
        }
        return nearestBully(mari, level, s);
    }

    /** The nearest bully she sees, or null. */
    @Nullable
    private static LivingEntity nearestBully(MariEntity mari, ServerLevel level, State s) {
        LivingEntity nearest = null;
        for (UUID id : s.bullies.keySet()) {
            LivingEntity p = bully(level, id);
            if (p != null && p.level() == level && mari.hasLineOfSight(p) && (nearest == null || mari.distanceTo(p) < mari.distanceTo(nearest))) {
                nearest = p;
            }
        }
        return nearest;
    }

    /** A bully by its id: a player of the level, or (MariConfig ALL) any creature there. */
    @Nullable
    private static LivingEntity bully(ServerLevel level, UUID id) {
        Player p = level.getPlayerByUUID(id);
        if (p != null) {
            return p;
        }
        return level.getEntity(id) instanceof LivingEntity l ? l : null;
    }

    private static void throwAt(MariEntity mari, ServerLevel level, LivingEntity target, MariThrown.Kind kind) {
        MariThrown thrown = new MariThrown(level, mari, kind);
        double dx = target.getX() - mari.getX(), dz = target.getZ() - mari.getZ();
        double dy = target.getY(0.5) - thrown.getY();
        double flat = Math.sqrt(dx * dx + dz * dz);
        thrown.shoot(dx, dy + flat * 0.12, dz, 1.3F, 1.5F);
        // (Her arm over: client/MariPoses, from her throwAt.)
        level.playSound(null, mari.getX(), mari.getY(), mari.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL, 0.8F, 0.9F);
        level.addFreshEntity(thrown);
    }

    /** For tests: her picnic's stage. */
    public static Stage stage(MariEntity mari) {
        return mari.picnic.stage;
    }

    /** For tests: asked for a picnic, all of it made at once where she would make it, she sitting on it. */
    public static boolean makeForTests(ServerPlayer player, MariEntity mari) {
        start(player, mari);
        State s = mari.picnic;
        if (s.stage != Stage.GOING || !(mari.level() instanceof ServerLevel level)) {
            return false;
        }
        Vec3 to = standing(s);
        mari.moveTo(to.x, to.y, to.z, mari.getYRot(), 0);
        mari.getNavigation().stop();
        putBasket(mari, level);
        complete(mari, level);
        return s.stage == Stage.COMPLETE;
    }

    /** For tests: her picnic. */
    public static State state(MariEntity mari) {
        return mari.picnic;
    }
}
