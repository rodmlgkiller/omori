package com.omori.omorimod.twoside;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import java.util.function.Predicate;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.foe.FightRewards;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * TWOSIDE's end (map 512, BLACK SPACE's fifteenth sequence; the user, 2026-12-24): its BLACK KEY is not there to be picked up.
 * Five of its six mirrors just break; out of the last an OMORI comes (OMORI's own drawings of that), stops half out of it a
 * second, and, all torn by a glitch, it is there in that mirror's place, as the one who broke it is, grey and cracked: OMORI?
 * (MirrorOmori). A moment, and they fight. Beaten it goes to pieces of glass, and leaves the key for each who fought it.
 * Nobody left there for AWAY_TICKS: gone; OMORI back there with all six broken and no key had, and it is there again.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MirrorFight {

    public static final int MAP = 512;
    public static final int EXP = 14000, CLAMS = 1400;
    /**
     * The last mirror (ticks; client/twoside/BrokenMirrors the same): OMORI coming out of it, stopped there, the glitch till it is
     * its place that OMORI? has (and as long after, dying down); and how long OMORI? stands there first.
     */
    public static final int COMES_OUT = 24, STOPS = 20, TEARS = 9, STANDS = 28;
    private static final int AWAY_TICKS = 100;

    @Nullable
    private static MirrorOmori mirror;
    @Nullable
    private static ServerBossEvent bar;
    private static final Set<UUID> fought = new HashSet<>();
    /** Who broke the last mirror, where, and how long till it falls. */
    @Nullable
    private static UUID by;
    private static Vec3 inPlace = Vec3.ZERO;
    /** Client: whether that event (its key) has been used by who plays here (client/twoside/BrokenMirrors). */
    public static Predicate<String> brokenHere = key -> false;
    private static int falls = -1, since, away, backIn = 60;

    private MirrorFight() {
    }

    private static BlackSpaceSequence sequence() {
        return BlackSpaceSequence.onMap(MAP);
    }

    static boolean there(ServerPlayer player) {
        return player.isAlive() && !player.isFakePlayer() && !player.isSpectator() && !OmoriDefeat.active(player)
                && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP;
    }

    public static List<ServerPlayer> fighters(ServerLevel level) {
        return level.players().stream().filter(MirrorFight::there).toList();
    }

    @Nullable
    public static MirrorOmori mirror() {
        return mirror == null || mirror.isRemoved() ? null : mirror;
    }

    private static boolean toFight(ServerPlayer player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI) && DroppedKeys.at(player, MAP) == null
                && !BlackSpace.progress(player).keyFound(sequence().index()) && BlackSpace.allSwitched(player, sequence());
    }

    /** A mirror of {@code player}'s broken on that tile (BlackSpace): the last of them, and OMORI? comes out of it. */
    public static void broke(ServerPlayer player, int tx, int ty) {
        if (mirror() == null && toFight(player)) {
            inPlace = within(BlackSpace.tileCentre(MAP, new int[]{tx, ty}));
            by = player.getUUID();
            falls = COMES_OUT + STOPS + TEARS;
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.MIRROR_COMES, new Vec3(tx, ty, 0)));
        }
    }

    /** Whether a mirror's block there is in nobody's way any more, for whom it is asked: broken by it; for OMORI?, any. */
    public static boolean gone(CollisionContext context, BlockPos pos) {
        if (!(context instanceof EntityCollisionContext e) || !(e.getEntity() instanceof Player player)
                || Headspace.mapAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) != MAP) {
            return false;
        }
        HsWorld.Placement at = HsWorld.placement(MAP);
        BlackSpaceSequence.Event event = sequence().talkerAt(Math.floorDiv(pos.getX() - at.blockX(0), 2), Math.floorDiv(pos.getZ() - at.blockZ(0), 2));
        return event != null && event.after() != null && (MirrorOmori.is(player) || (player.level().isClientSide ? brokenHere.test(event.key(MAP))
                : BlackSpace.switched(player, MAP, event)));
    }

    /** That place, or the nearest to it of TWOSIDE's ground. */
    static Vec3 within(Vec3 at) {
        HsWorld.Placement place = HsWorld.placement(MAP);
        double off = 1.2, w = 2 * Headspace.map(MAP).width, h = 2 * Headspace.map(MAP).height;
        return new Vec3(Mth.clamp(at.x, place.blockX(0) + off, place.blockX(0) + w - off), place.y() + 1,
                Mth.clamp(at.z, place.blockZ(0) + off, place.blockZ(0) + h - off));
    }

    static Vec3 middle() {
        HsWorld.Placement place = HsWorld.placement(MAP);
        return new Vec3(place.blockX(0) + Headspace.map(MAP).width, place.y() + 1, place.blockZ(0) + Headspace.map(MAP).height);
    }

    static void se(ServerPlayer at, String id, float volume, float pitch) {
        // (Not one of those registered by name: as sounds.json has it.)
        at.level().playSound(null, at.getX(), at.getY() + 1, at.getZ(), SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)),
                SoundSource.HOSTILE, volume, pitch);
    }

    private static void come(ServerPlayer of, Vec3 at) {
        float yaw = (float) Math.toDegrees(Math.atan2(at.x - of.getX(), of.getZ() - at.z));
        mirror = MirrorOmori.of(of, at, yaw, MirrorOmori.Version.IMPERFECT, false);
        se(mirror, "blackspace.se.se_bs_ghost_appear", 1.4F, 0.7F);
        since = 0;
        away = 0;
        falls = -1;
        fought.clear();
        bar = new ServerBossEvent(Component.literal(MirrorOmori.NAME), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().getLevel(Headspace.levelOf(MAP));
        if (level == null || mirror == null && level.players().isEmpty()) {
            return;
        }
        List<ServerPlayer> there = fighters(level);
        if (mirror() == null) {
            if (mirror != null) {
                // (Done away with by something else.)
                gone();
            }
            ServerPlayer one = falls >= 0 ? there.stream().filter(p -> p.getUUID().equals(by)).findFirst().orElse(null)
                    : there.stream().filter(p -> p.onGround() && toFight(p)).findFirst().orElse(null);
            if (one == null) {
                falls = -1;
                backIn = 60;
            } else if (falls >= 0) {
                if (--falls < 0) {
                    come(one, inPlace);
                }
            } else if (--backIn <= 0) {
                Vec3 to = within(one.position().add(Vec3.directionFromRotation(0, one.getYRot()).scale(8)));
                come(one, level.noCollision(EntityType.PLAYER.getDimensions().makeBoundingBox(to)) ? to : middle());
            }
            return;
        }
        there.forEach(p -> fought.add(p.getUUID()));
        if (there.isEmpty() ? ++away > AWAY_TICKS : (away = 0) > 0) {
            gone();
            return;
        }
        since++;
        if (since == STANDS) {
            mirror.fights(true);
            se(mirror, "blackspace.se.se_bs_shocking", 1.2F, 1.1F);
        }
        if (bar != null) {
            bar.setProgress(Mth.clamp(mirror.getHealth() / mirror.getMaxHealth(), 0, 1));
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (!there.contains(player)) {
                    bar.removePlayer(player);
                }
            }
            if (since >= STANDS) {
                there.stream().filter(p -> !bar.getPlayers().contains(p)).forEach(bar::addPlayer);
            }
        }
    }

    /** All the glass of it breaking at once: loud (the user's: "le falta un fuerte sonido de cristal rompiendose al morir"). */
    static void glass(ServerPlayer one) {
        for (float pitch : new float[]{0.6F, 0.85F, 1, 1.3F}) {
            se(one, "blackspace.se.se_glass_break", 3, pitch);
        }
        for (float pitch : new float[]{0.5F, 0.75F, 1.1F}) {
            one.level().playSound(null, one.getX(), one.getY() + 1, one.getZ(), SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 3, pitch);
        }
    }

    /** It goes to pieces: heard and seen, and the key is there. (Its body is gone once this tick is: it is in the middle of a hit.) */
    static void shattered(MirrorOmori one) {
        ServerLevel level = one.serverLevel();
        glass(one);
        Vec3 at = one.position();
        for (ServerPlayer player : fighters(level)) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.MIRROR_SHATTERS, at));
        }
        Set<UUID> all = Set.copyOf(fought);
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(), () -> {
            gone();
            for (UUID id : all) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
                if (player != null && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP) {
                    if (!BlackSpace.progress(player).keyFound(sequence().index())) {
                        DroppedKeys.drop(player, MAP, within(at));
                    }
                    FightRewards.give(player, MirrorRules.rules().exp(EXP), MirrorRules.rules().clams(CLAMS));
                }
            }
        }));
    }

    private static void gone() {
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
        if (mirror != null) {
            TestPlayers.leave(mirror);
            mirror = null;
        }
        fought.clear();
        falls = -1;
        away = 0;
        backIn = 60;
    }

    /** (None of it left among the server's players as it saves them and sends them away.) */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerStopping(ServerStoppingEvent event) {
        gone();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        mirror = null;
        bar = null;
        by = null;
        fought.clear();
    }
}
