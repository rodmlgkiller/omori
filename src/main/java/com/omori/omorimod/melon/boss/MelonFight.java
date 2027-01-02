package com.omori.omorimod.melon.boss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.foe.FightRewards;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.pocket.PocketItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * WATERMELON's end (map 458, BLACK SPACE's seventh sequence; the user, 2026-12-24): the last of its melons, used, does not
 * break: watched (client/melon/MelonScene), it glitches, becomes two, four, eight... and all of them one mimic, that roars, and
 * the fight is on (MelonMimic). Everyone there is in it. Nobody left in it for AWAY_TICKS: it is gone; OMORI back there, all
 * its melons used and no key had, and it comes together again before it. Beaten, it leaves the BLACK KEY for each who fought it,
 * ten WATERMELON JUICES, EXP and CLAMS.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MelonFight {

    public static final int MAP = 458;
    public static final int JUICES = 10;
    private static final int AWAY_TICKS = 100;
    /** Its rows of ground (WATERMELON's way: Headspace.asDrawn), and how near OMORI it comes back (blocks). */
    private static final double FIRST_ROW = 11, LAST_ROW = 25;
    private static final double BACK_AT = 9;

    @Nullable
    private static MelonMimic boss;
    private static final Set<UUID> fought = new HashSet<>();
    private static int away, backIn;

    private MelonFight() {
    }

    private static BlackSpaceSequence sequence() {
        return BlackSpaceSequence.onMap(MAP);
    }

    static boolean there(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !OmoriDefeat.active(player)
                && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP;
    }

    public static List<ServerPlayer> fighters(ServerLevel level) {
        return level.players().stream().filter(MelonFight::there).toList();
    }

    @Nullable
    public static MelonMimic boss() {
        return boss == null || boss.isRemoved() ? null : boss;
    }

    /** Whether anyone's BLACK KEY there is to be won still, all its melons used. */
    private static boolean toFight(ServerPlayer player) {
        return BlackSpace.keyIn(player, sequence()) == null && DroppedKeys.at(player, MAP) == null
                && !BlackSpace.progress(player).keyFound(sequence().index());
    }

    /** That place as near to {@code at} as it can be with its middle still on the ground there. */
    static Vec3 within(Vec3 at, double off) {
        HsWorld.Placement place = HsWorld.placement(MAP);
        HsMap map = Headspace.map(MAP);
        return new Vec3(Mth.clamp(at.x, place.blockX(0) + off, place.blockX(0) + 2 * map.width - off), place.y() + 1,
                Mth.clamp(at.z, place.blockZ(0) + 2 * FIRST_ROW + off, place.blockZ(0) + 2 * LAST_ROW - off));
    }

    /** {@code player} has used the last of the melons, on that tile: from there. */
    public static void begin(ServerPlayer player, int tx, int ty) {
        if (boss() == null) {
            come(player.serverLevel(), BlackSpace.tileCentre(MAP, new int[]{tx, ty}), 0);
        }
    }

    /** It there, coming together from so far on (ticks), watched by everyone there. */
    private static void come(ServerLevel level, Vec3 at, int from) {
        MelonMimic one = MelonEntities.MIMIC.get().create(level);
        if (one == null) {
            return;
        }
        Vec3 stands = within(at, 2.2);
        ServerPlayer near = fighters(level).stream().min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(stands))).orElse(null);
        float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(stands.x - near.getX(), near.getZ() - stands.z));
        one.moveTo(stands.x, stands.y, stands.z, yaw, 0);
        one.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(stands)), MobSpawnType.EVENT, null);
        one.setOmoriLevel(one.rules().level(FoePlace.WATERMELON, FoeRules.strongest(fighters(level))));
        one.setHealth(one.getMaxHealth());
        one.forms(from, yaw);
        level.addFreshEntity(one);
        boss = one;
        away = 0;
        fought.clear();
        for (ServerPlayer player : fighters(level)) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.MELON, new Vec3(one.getId(), from, 0)));
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(Headspace.levelOf(MAP));
        if (level == null || boss == null && level.players().isEmpty()) {
            return;
        }
        List<ServerPlayer> there = fighters(level);
        if (boss() == null) {
            boss = null;
            // (Beaten by it, or gone from there, and back: it is there again.)
            ServerPlayer back = there.stream().filter(p -> p.onGround() && toFight(p)).findFirst().orElse(null);
            if (back == null) {
                backIn = 60;
            } else if (--backIn <= 0) {
                Vec3 eyes = Vec3.directionFromRotation(0, back.getYRot());
                come(level, back.position().add(eyes.scale(BACK_AT)), MelonMimic.FUSES);
            }
            return;
        }
        there.forEach(p -> fought.add(p.getUUID()));
        if (there.isEmpty() ? ++away > AWAY_TICKS : (away = 0) > 0) {
            boss.vanish();
            boss = null;
            backIn = 60;
            return;
        }
        boss.bar(there);
    }

    /** It is gone, beaten: what it leaves. */
    static void won(MelonMimic one) {
        ServerLevel level = (ServerLevel) one.level();
        Vec3 at = within(one.position(), 1);
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player == null || Headspace.mapAt(player.getX(), player.getY(), player.getZ()) != MAP) {
                continue;
            }
            if (!BlackSpace.progress(player).keyFound(sequence().index())) {
                DroppedKeys.drop(player, MAP, at);
            }
            FightRewards.give(player, one.rules().exp(MelonKind.EXP), one.rules().clams(MelonKind.CLAMS));
        }
        one.playSe("whitespace.knife_drop", 1, 1.3F);
        for (int i = 0; i < JUICES; i++) {
            double turn = i * Math.PI * 2 / JUICES;
            ItemEntity juice = new ItemEntity(level, at.x, at.y + 1, at.z, new ItemStack(ModItems.snack(PocketItem.WATERMELON_JUICE.id())));
            juice.setDeltaMovement(Math.cos(turn) * 0.16, 0.36, Math.sin(turn) * 0.16);
            juice.setDefaultPickUpDelay();
            level.addFreshEntity(juice);
        }
        fought.clear();
        boss = null;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        boss = null;
        fought.clear();
        away = backIn = 0;
    }
}
