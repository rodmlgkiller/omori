package com.omori.omorimod.deepwell;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.DaddyLongLegsEntity;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * DADDY LONGLEGS down in the DEEP WELL, once for each player: when it has been down there over half a minute, the next
 * time it is on the floor he glitches into being by it (as he does at the playground), its eyes snapped round to him
 * (client: the scene's "daddy_deep_well:<his id>"), and says what he has to say about this place and its holes, and about
 * the two realms; then he glitches away (as there too). Meanwhile nothing down there goes after it (OmoriFoe.prey) nor
 * hurts it.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DeepWellDaddy {

    public static final String BEAT = "daddy_deep_well:";
    /** How many lines he says (lang: headspace.omori.daddy.deep_well.N). */
    public static final int LINES = 7;
    /** Down there this long (ticks) before he comes. */
    public static final int AFTER = 30 * 20;
    /** His scene at most this long (ticks), then over anyway. */
    private static final int MOST = 20 * 150;
    /** How far from it he comes (blocks), and where round it (degrees from the way it looks: aside, behind). */
    private static final double FAR = 6;
    private static final int[] ROUND = {130, -130, 155, -155, 105, -105, 180, 80, -80, 0};

    /** How long each player has been down this time (ticks). */
    private static final Map<UUID, Integer> DOWN = new HashMap<>();
    /** Whom he is talking to (by the one he is: his entity's UUID), since when (game time). */
    private static final Map<UUID, Visit> VISITS = new HashMap<>();

    record Visit(UUID daddy, long start) {
    }

    private DeepWellDaddy() {
    }

    /** Each tick of a player down in the DEEP WELL (DeepWell). */
    static void tick(ServerPlayer player) {
        int down = DOWN.merge(player.getUUID(), 1, Integer::sum);
        Visit visit = VISITS.get(player.getUUID());
        long now = player.level().getGameTime();
        if (visit != null) {
            if (now - visit.start > MOST || ForestStory.playing(player) == null && now - visit.start > 40) {
                end(player);
            } else {
                spare(player);
            }
            return;
        }
        if (down < AFTER || !player.onGround() || player.isSpectator() || ForestStory.busy(player) || seen(player)
                || com.omori.omorimod.battle.OmoriDefeat.active(player) || DeepWell.diving(player)) {
            return;
        }
        come(player);
    }

    /** He comes to that player now (tests: at once). */
    public static void come(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 spot = spot(player);
        DaddyLongLegsEntity daddy = ModEntities.DADDY_LONG_LEGS.get().create(level);
        if (daddy == null) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-(player.getX() - spot.x), player.getZ() - spot.z));
        daddy.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        long now = level.getGameTime();
        daddy.visit();
        daddy.times(now, -1, -1);
        level.addFreshEntity(daddy);
        VISITS.put(player.getUUID(), new Visit(daddy.getUUID(), now));
        spare(player);
        ForestStory.beat(player, BEAT + daddy.getId());
    }

    /** Where he comes: aside from it or behind it, on the floor there, seen from where it is. */
    private static Vec3 spot(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int angle : ROUND) {
            double a = Math.toRadians(player.getYRot() + angle);
            double x = player.getX() - Math.sin(a) * FAR, z = player.getZ() + Math.cos(a) * FAR;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            double y = DeepWellTerrain.top(bx, bz) + 1;
            if (Math.abs(y - player.getY()) > 4) {
                continue;
            }
            AABB box = new AABB(x - DaddyLongLegsEntity.WIDE / 2, y, z - DaddyLongLegsEntity.WIDE / 2,
                    x + DaddyLongLegsEntity.WIDE / 2, y + DaddyLongLegsEntity.TALL, z + DaddyLongLegsEntity.WIDE / 2);
            if (!level.noCollision(box)) {
                continue;
            }
            Vec3 head = new Vec3(x, y + 3.5, z);
            if (level.clip(new ClipContext(player.getEyePosition(), head, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getType() == HitResult.Type.MISS) {
                return new Vec3(Math.floor(x) + 0.5, y, Math.floor(z) + 0.5);
            }
        }
        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(FAR);
        return player.position().add(ahead);
    }

    /** Nothing down there after that player while he talks to it: those that were, after nothing now. */
    private static void spare(ServerPlayer player) {
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48),
                m -> m instanceof com.omori.omorimod.foe.OmoriFoe)) {
            if (mob.getTarget() == player) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
    }

    /** Whether DADDY LONGLEGS is talking to that one (nothing goes after it, nothing hurts it meanwhile). */
    public static boolean spared(LivingEntity entity) {
        return entity instanceof Player && VISITS.containsKey(entity.getUUID());
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (spared(event.getEntity()) && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    /** What came of his scene: he is done talking: he glitches away. */
    public static void act(ServerPlayer player, WhiteSpaceActionPayload.Action action) {
        if (action == WhiteSpaceActionPayload.Action.DADDY_DEEP_WELL_LEAVE) {
            leave(player);
        }
    }

    private static void leave(ServerPlayer player) {
        Visit visit = VISITS.get(player.getUUID());
        if (visit == null) {
            return;
        }
        Entity daddy = player.serverLevel().getEntity(visit.daddy);
        if (daddy instanceof DaddyLongLegsEntity d && d.left() < 0) {
            d.times(d.came(), player.level().getGameTime(), -1);
        }
    }

    /** His scene over (the client says so, or it lasted too long): seen, he is gone. */
    public static boolean finished(ServerPlayer player, String beat) {
        if (!beat.startsWith(BEAT)) {
            return false;
        }
        end(player);
        return true;
    }

    private static void end(ServerPlayer player) {
        leave(player);
        VISITS.remove(player.getUUID());
        Data data = data(player.server);
        if (data.seen.add(player.getUUID())) {
            data.setDirty();
        }
    }

    /** Each tick of him down there (DaddyLongLegsEntity): gone once he has glitched out, or if he is nobody's. */
    public static void check(DaddyLongLegsEntity daddy) {
        if (daddy.left() >= 0 && daddy.level().getGameTime() >= daddy.left() + daddy.leavingTicks()) {
            daddy.discard();
            return;
        }
        if (daddy.tickCount % 20 == 0 && VISITS.values().stream().noneMatch(v -> v.daddy.equals(daddy.getUUID()))) {
            daddy.discard();
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        gone(event.getEntity());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        gone(event.getEntity());
    }

    private static void gone(Player player) {
        DOWN.remove(player.getUUID());
        if (player instanceof ServerPlayer server && VISITS.containsKey(player.getUUID())) {
            leave(server);
            VISITS.remove(player.getUUID());
        }
    }

    // ---------------------------------------------------------------- who has seen him there

    public static boolean seen(ServerPlayer player) {
        return data(player.server).seen.contains(player.getUUID());
    }

    /** For tests: as if that player had (not) seen him there; how long it has been down. */
    public static void seenForTests(ServerPlayer player, boolean seen) {
        Data data = data(player.server);
        if (seen ? data.seen.add(player.getUUID()) : data.seen.remove(player.getUUID())) {
            data.setDirty();
        }
    }

    public static void downForTests(ServerPlayer player, int ticks) {
        DOWN.put(player.getUUID(), ticks);
    }

    public static boolean visitingForTests(ServerPlayer player) {
        return VISITS.containsKey(player.getUUID());
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_deep_well_daddy");
    }

    static final class Data extends SavedData {
        final Set<UUID> seen = new HashSet<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            for (Tag t : tag.getList("Seen", Tag.TAG_INT_ARRAY)) {
                d.seen.add(NbtUtils.loadUUID(t));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            for (UUID id : seen) list.add(NbtUtils.createUUID(id));
            tag.put("Seen", list);
            return tag;
        }
    }
}
