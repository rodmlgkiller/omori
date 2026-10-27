package com.omori.omorimod.hector;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.HectorPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * HECTOR, KEL's pet rock, in OMORI's IMPORTANT things ("Mari?" gave it on the FOGGY BRIDGE's pier): he tells OMORI, in
 * his small voice (OMORI's smaller text), when another player is within {@link #NEAR} blocks ("someone is near") and when
 * one is looking at OMORI ("someone is watching"), each at most once every {@link #COOLDOWN_TICKS}; not while OMORI is in
 * a combat another player started or keeps going (OmoriBattle.inPlayerCombat), nor in WHITE SPACE. The player chooses
 * what he tells (HectorSettings: OMORI menu, POCKET, IMPORTANT, HECTOR).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Hector {

    /** How near (blocks) another player is for "someone is near". */
    public static final double NEAR = 200;
    /** Each of his lines at most once every 30 s. */
    public static final int COOLDOWN_TICKS = 600;
    /** How far off a player's eyes point from OMORI and still look at it (degrees): about the middle of its screen. */
    public static final double WATCH_ANGLE = 40;
    /** How often he looks round (ticks). */
    private static final int EVERY = 10;
    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".hector.";

    /** What he tells. */
    public enum Line {
        NEAR, WATCHING;

        public String key() {
            return KEY + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** When each player was last told each line (server ticks). */
    private static final Map<UUID, Long> NEAR_AT = new HashMap<>(), WATCHING_AT = new HashMap<>();

    private Hector() {
    }

    /** Whether the player has him (in its IMPORTANT things). */
    public static boolean has(Player player) {
        return PocketUtil.get(player).count(PocketItem.HECTOR) > 0;
    }

    public static HectorSettings settings(Player player) {
        return player.getData(ModAttachments.HECTOR);
    }

    /** What he tells, chosen (/hector set, tests): kept, and the player's client told. */
    public static void set(ServerPlayer player, HectorSettings settings) {
        player.setData(ModAttachments.HECTOR, settings);
        HectorPayload.sync(player);
    }

    /** Another player near the OMORI (within NEAR, same level, playing), or null: the nearest. */
    @Nullable
    public static ServerPlayer near(ServerPlayer omori) {
        ServerPlayer nearest = null;
        double best = NEAR * NEAR;
        for (ServerPlayer other : omori.serverLevel().players()) {
            if (other == omori || other.isSpectator() || !other.isAlive()) continue;
            double d = other.distanceToSqr(omori);
            if (d <= best) {
                best = d;
                nearest = other;
            }
        }
        return nearest;
    }

    /** Another player near the OMORI looking at it (its eyes on it, nothing in between, and it can be seen), or null. */
    @Nullable
    public static ServerPlayer watching(ServerPlayer omori) {
        for (ServerPlayer other : omori.serverLevel().players()) {
            if (other == omori || other.isSpectator() || !other.isAlive() || other.distanceToSqr(omori) > NEAR * NEAR || omori.isInvisibleTo(other)) {
                continue;
            }
            // (Where the player looks: its own turn, as its client sent it.)
            Vec3 eyes = other.getEyePosition(), at = omori.getBoundingBox().getCenter().subtract(eyes);
            double cos = at.normalize().dot(other.getLookAngle());
            if (cos >= Math.cos(Math.toRadians(WATCH_ANGLE)) && other.hasLineOfSight(omori)) {
                return other;
            }
        }
        return null;
    }

    /** His line, said to the OMORI now (his face and name over his small words). */
    public static void tell(ServerPlayer player, Line line) {
        OmoriMessages.show(player, Component.literal("HECTOR"), Component.translatable(line.key()));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EVERY != 0 || player.isSpectator()
                || !JuiceUtil.isOmori(player) || !has(player) || OmoriBattle.inPlayerCombat(player)
                || com.omori.omorimod.whitespace.WhiteSpace.isIn(player.level())) {
            return;
        }
        HectorSettings settings = settings(player);
        long now = player.server.getTickCount();
        UUID id = player.getUUID();
        if (settings.watching() && ready(WATCHING_AT, id, now) && watching(player) != null) {
            // (Watched is near too: not both at once.)
            WATCHING_AT.put(id, now);
            NEAR_AT.put(id, now);
            tell(player, Line.WATCHING);
        } else if (settings.near() && ready(NEAR_AT, id, now) && near(player) != null) {
            NEAR_AT.put(id, now);
            tell(player, Line.NEAR);
        }
    }

    private static boolean ready(Map<UUID, Long> told, UUID id, long now) {
        Long last = told.get(id);
        return last == null || now - last >= COOLDOWN_TICKS;
    }

    /** How long (ticks) before he can say that line to the player again (0: now). */
    public static long cooldownLeft(ServerPlayer player, Line line) {
        Long last = (line == Line.NEAR ? NEAR_AT : WATCHING_AT).get(player.getUUID());
        return last == null ? 0 : Math.max(0, COOLDOWN_TICKS - (player.server.getTickCount() - last));
    }

    /** Both his lines ready again for the player (/hector cooldown reset, tests). */
    public static void resetCooldowns(ServerPlayer player) {
        NEAR_AT.remove(player.getUUID());
        WATCHING_AT.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NEAR_AT.remove(event.getEntity().getUUID());
        WATCHING_AT.remove(event.getEntity().getUUID());
    }
}
