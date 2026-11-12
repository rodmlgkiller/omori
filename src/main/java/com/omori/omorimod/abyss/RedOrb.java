package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * THE ABYSS's red sphere (the user's: "algo parecido a la esfera que aparece en la habitacion faces of omori pero 3d con
 * un brillo rojo", "en una etapa intermedia-profunda del abbys en una parte donde el jugador no pueda avanzar sin
 * encontrarse con ello"): on LOWER 3, hanging in the mouth of the narrow way from its west cave (where LOWER 2's ladder
 * comes down) to the cave with the only ladder further down: nobody goes deeper without coming up to it.
 * <p>
 * It is each OMORI's own (as ABBI's pools: there for whoever has not absorbed it, gone for whoever has;
 * followup/FollowUps' stage, drawn by client/RedOrbRenderer from that): nothing of it is in the world. An OMORI that has
 * not absorbed it yet coming within {@link #NEAR} blocks of it is in its scene (beat {@link #BEAT},
 * client/WhiteSpaceSceneScreen: a camera of its own; the sphere bursts into pieces, and they are drawn into OMORI,
 * quickly (the user's: "el orbe mejor haz que explote en particulas y estas sean absorvidas por omori"); then TV GIRL's
 * call: a short ring, "What did you do?..."). Meanwhile nothing hurts it, nothing takes it as its target, and what was
 * after it forgets it. Its scene over: absorbed (TV GIRL waits for it at her TV with what she makes of it).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class RedOrb {

    public static final String BEAT = "abyss_orb";
    public static final AbyssLayout.Floor FLOOR = AbyssLayout.Floor.LOWER_3;
    /** Its middle (blocks; how far over the floor's top), and how big it is. */
    public static final double X = 13.5, Z = 55.0, UP = 2.1;
    public static final float RADIUS = 1.35F;
    /** How near (blocks, along the floor) an OMORI comes before it is drawn into it. */
    public static final double NEAR = 5.5;
    /** Its scene never over (its client gone silent): let go after this long all the same (ticks). */
    private static final int AT_MOST = 20 * 90;
    private static final double FORGET_RADIUS = 48;

    /** Who is in its scene, since when (the server's ticks). Server thread only. */
    private static final Map<UUID, Long> ABSORBING = new HashMap<>();

    private RedOrb() {
    }

    public static Vec3 middle() {
        return new Vec3(X, FLOOR.y + 1 + UP, Z);
    }

    /** Whether its place is as it was meant (its floor under it, the narrow way beside it): tests. */
    public static boolean placed() {
        AbyssLayout.FloorMap map = FLOOR.map();
        return map.cell(13, 54) == AbyssLayout.FLOOR && map.cell(13, 55) == AbyssLayout.FLOOR && map.cell(15, 54) == AbyssLayout.FLOOR
                && map.cell(15, 53) == AbyssLayout.SOLID && map.cell(15, 56) == AbyssLayout.SOLID;
    }

    /** Whether that player is in its scene now. */
    public static boolean absorbing(ServerPlayer player) {
        return ABSORBING.containsKey(player.getUUID());
    }

    /** Whether it is there for that player (not absorbed yet). */
    public static boolean thereFor(ServerPlayer player) {
        return FollowUps.stage(player) == FollowUps.NONE;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();
        Long since = ABSORBING.get(id);
        if (since != null) {
            long now = player.server.getTickCount();
            if (now - since > AT_MOST || !BEAT.equals(ForestStory.playing(player))) {
                // (Its scene gone some other way than by ending: as ended.)
                absorbed(player);
            } else if ((now - since) % 10 == 0) {
                forgottenBy(player);
            }
            return;
        }
        if (!TheAbyss.isIn(player.level()) || player.isSpectator() || !player.isAlive() || !JuiceUtil.isOmori(player) || !thereFor(player)) {
            return;
        }
        if (Math.abs(player.getY() - (FLOOR.y + 1)) > 2.5) {
            return;
        }
        double dx = player.getX() - X, dz = player.getZ() - Z;
        if (dx * dx + dz * dz > NEAR * NEAR || ForestStory.playing(player) != null || OmoriDefeat.active(player)) {
            return;
        }
        ABSORBING.put(id, (long) player.server.getTickCount());
        forgottenBy(player);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        ForestStory.beat(player, BEAT);
    }

    /** ForestStory: a beat is over; whether it was this one (absorbed: TV GIRL waits for it now). */
    public static boolean finished(ServerPlayer player, String beat) {
        if (!BEAT.equals(beat)) {
            return false;
        }
        absorbed(player);
        return true;
    }

    private static void absorbed(ServerPlayer player) {
        ABSORBING.remove(player.getUUID());
        if (FollowUps.stage(player) < FollowUps.ABSORBED) {
            FollowUps.setStage(player, FollowUps.ABSORBED);
        }
    }

    /** What was after it forgets it (angry ones calm down). */
    private static void forgottenBy(ServerPlayer player) {
        for (Mob mob : player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FORGET_RADIUS), mob -> mob.getTarget() == player)) {
            mob.setTarget(null);
            if (mob instanceof NeutralMob neutral) {
                neutral.stopBeingAngry();
            }
        }
    }

    /** Nothing takes it as its target meanwhile. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && absorbing(player)) {
            event.setCanceled(true);
        }
    }

    /** Nor does anything hurt it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && absorbing(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        // (Gone in the middle of it: it is there for it again when it comes back.)
        ABSORBING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ABSORBING.clear();
    }
}
