package com.omori.omorimod.tvgirl;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.headspace.TvHouseEntity;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.TvStreamControlPayload;
import com.omori.omorimod.network.TvStreamPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * TV GIRL's TV's channels (her offer of others' gameplay, LadderStory's beat "tv_girl_gameplay": YES): the player looks
 * into her house's screen (client/TvStreamScreen) and sees through anyone's eyes on the server, as Minecraft's spectators
 * do. Watching someone else, its body goes along with them, unseen (SPECTATOR, the camera on them: wherever they are, in
 * any dimension); watching itself again, or the TV off, it is back where it stood, looking the way it did, in its game
 * mode again (kept meanwhile: ModAttachments.TV_HOME; left meanwhile, or the server stopped, it is back there as it comes
 * in again). What it sees of whoever it watches (their slots, HEART or health, JUICE or food...) is sent to it as it goes
 * (TvStreamPayload). The first channel shown: someone else's (alone: its own); alone on the server, after watching itself
 * a while, TV GIRL says so. Hurt, defeated, gone: the TV off.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class TvStream {

    /** How near her house to look into it (blocks); how often what is seen is sent (ticks); alone, how long before she says so. */
    private static final double NEAR = 8;
    private static final int SYNC_EVERY = 4;
    public static final int ALONE_TICKS = 160;

    private static final class Session {
        final UUID watcher;
        /** Whom it watches (null: itself); for tests, any entity instead. */
        @Nullable
        UUID target;
        @Nullable
        Entity testTarget;
        /** Its body along with someone (SPECTATOR): TV_HOME kept. */
        boolean away;
        int ticks, alone;
        boolean bored;

        Session(UUID watcher) {
            this.watcher = watcher;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private TvStream() {
    }

    /** Whether that player is looking into TV GIRL's TV now. */
    public static boolean watching(Player player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void control(ServerPlayer player, TvStreamControlPayload payload) {
        switch (payload.action()) {
            case TvStreamControlPayload.START -> start(player, payload.tv());
            case TvStreamControlPayload.WATCH -> {
                Session session = SESSIONS.get(player.getUUID());
                if (session != null) {
                    watch(player, session, payload.who().filter(id -> !id.equals(player.getUUID())).orElse(null));
                }
            }
            case TvStreamControlPayload.STOP -> stop(player);
            default -> {
            }
        }
    }

    /**
     * Looked into her house's screen ({@code tv}: its id), near it, after her offer (and no scene on): on, someone else's
     * channel first (alone: its own). Not so: off again.
     */
    static void start(ServerPlayer player, int tv) {
        Entity house = player.level().getEntity(tv);
        if (SESSIONS.containsKey(player.getUUID()) || !JuiceUtil.isOmori(player) || !RemoteExecutor.data(player).bragged()
                || ForestStory.playing(player) != null || !player.isAlive() || player.isSpectator() || OmoriDefeat.active(player)
                || !(house instanceof TvHouseEntity) || house.distanceTo(player) > NEAR) {
            PacketDistributor.sendToPlayer(player, TvStreamPayload.OFF);
            return;
        }
        Session session = new Session(player.getUUID());
        SESSIONS.put(player.getUUID(), session);
        ServerPlayer first = others(player).stream().findFirst().orElse(null);
        watch(player, session, first == null ? null : first.getUUID());
    }

    /** That channel: whose ({@code target}; null: its own). */
    private static void watch(ServerPlayer player, Session session, @Nullable UUID target) {
        session.target = target;
        session.testTarget = null;
        session.alone = 0;
        show(player, session);
    }

    /** Its body along with whoever it watches now (or back home: itself), and what it sees sent. */
    private static void show(ServerPlayer player, Session session) {
        Entity seen = seen(player, session);
        if (seen == null || seen == player) {
            home(player, session);
        } else {
            away(player, session, seen);
        }
        sync(player, session);
    }

    /** Off: back where it stood, as it was; the TV closed. */
    public static void stop(ServerPlayer player) {
        end(player);
        PacketDistributor.sendToPlayer(player, TvStreamPayload.OFF);
    }

    private static void end(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        home(player, session);
    }

    /** Whom it watches now: itself, a player on the server (null: gone), or the entity a test told it to. */
    @Nullable
    private static Entity seen(ServerPlayer player, Session session) {
        if (session.testTarget != null) {
            return session.testTarget.isRemoved() && !(session.testTarget instanceof Player) ? null : session.testTarget;
        }
        return session.target == null ? player : player.server.getPlayerList().getPlayer(session.target);
    }

    /** Its body along with {@code seen}, unseen (SPECTATOR, the camera on them), its place and game mode kept the first time. */
    private static void away(ServerPlayer player, Session session, Entity seen) {
        if (!session.away) {
            player.setData(ModAttachments.TV_HOME, new TvHome(new ReturnPoint(player.level().dimension(), player.getX(), player.getY(), player.getZ(),
                    player.getYRot(), player.getXRot()), player.gameMode.getGameModeForPlayer()));
            session.away = true;
            player.setGameMode(GameType.SPECTATOR);
        }
        player.setCamera(player);
        player.setCamera(seen);
    }

    /** Back in its own eyes; if it was away, back where it stood, looking that way, in its game mode again. */
    private static void home(ServerPlayer player, @Nullable Session session) {
        player.setCamera(player);
        TvHome home = player.getData(ModAttachments.TV_HOME);
        if (home.known()) {
            player.setData(ModAttachments.TV_HOME, TvHome.NONE);
            ServerLevel level = player.server.getLevel(home.at().dimension());
            if (level != null) {
                player.teleportTo(level, home.at().x(), home.at().y(), home.at().z(), home.at().yRot(), home.at().xRot());
            }
            player.setGameMode(home.mode());
        }
        if (session != null) {
            session.away = false;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (Session session : List.copyOf(SESSIONS.values())) {
            ServerPlayer player = server.getPlayerList().getPlayer(session.watcher);
            if (player == null) {
                SESSIONS.remove(session.watcher);
            } else {
                tick(player, session);
            }
        }
    }

    private static void tick(ServerPlayer player, Session session) {
        session.ticks++;
        if (!player.isAlive() || OmoriDefeat.active(player) || !session.away && player.hurtTime > 0) {
            // (Hurt in front of it, defeated: no more TV.)
            stop(player);
            return;
        }
        if (session.target != null || session.testTarget != null) {
            Entity seen = seen(player, session);
            if (seen == null) {
                // Gone from the server: back to its own channel.
                watch(player, session, null);
                return;
            }
            if (seen.isAlive() && (player.getCamera() != seen || player.level() != seen.level())) {
                // Somewhere else now (another dimension), or back (dead, come back): along with them again.
                player.setCamera(player);
                player.setCamera(seen);
            }
            session.alone = 0;
        } else if (player.server.getPlayerCount() == 1) {
            if (++session.alone == ALONE_TICKS && !session.bored) {
                session.bored = true;
                ModSounds.playAt(player, ModSounds.HEADSPACE_TV_BLIP);
                OmoriMessages.show(player, Component.literal("TV GIRL"), Component.translatable("message." + OmoriMod.MOD_ID + ".tv_stream.alone"));
            }
        } else {
            session.alone = 0;
        }
        if (session.ticks % SYNC_EVERY == 0) {
            sync(player, session);
        }
    }

    /** Everyone else on the server, by name. */
    private static List<ServerPlayer> others(ServerPlayer player) {
        return player.server.getPlayerList().getPlayers().stream().filter(p -> p != player)
                .sorted(Comparator.comparing(p -> p.getGameProfile().getName().toLowerCase(java.util.Locale.ROOT))).toList();
    }

    /** Its channels (itself first, then everyone else by name), whom it watches and what it sees of them. */
    private static void sync(ServerPlayer player, Session session) {
        List<TvStreamPayload.Channel> channels = new ArrayList<>();
        channels.add(channel(player));
        others(player).stream().limit(TvStreamPayload.MAX_CHANNELS - 1).forEach(p -> channels.add(channel(p)));
        Entity seen = seen(player, session);
        Entity shown = seen == null ? player : seen;
        PacketDistributor.sendToPlayer(player, new TvStreamPayload(true, channels, Optional.of(shown.getUUID()), shown.getId(),
                Optional.of(watched(shown))));
    }

    private static TvStreamPayload.Channel channel(ServerPlayer player) {
        return new TvStreamPayload.Channel(player.getUUID(), player.getGameProfile().getName(), JuiceUtil.isOmori(player));
    }

    /** What is seen of {@code entity}: all of it for a player; its health for any other living thing. */
    private static TvStreamPayload.Watched watched(Entity entity) {
        net.minecraft.resources.ResourceLocation dimension = entity.level().dimension().location();
        if (!(entity instanceof ServerPlayer player)) {
            float health = entity instanceof LivingEntity living ? living.getHealth() : 0, max = entity instanceof LivingEntity living ? living.getMaxHealth() : 0;
            return new TvStreamPayload.Watched(entity.getDisplayName().getString(), false, false, health, max, 0, 0, 0, entity.getAirSupply(),
                    entity.getMaxAirSupply(), 0, 0, dimension, entity.blockPosition(), 0, List.of(), List.of(), 0, 0, 0, 0, 0, 0);
        }
        Inventory inventory = player.getInventory();
        List<ItemStack> items = new ArrayList<>(TvStreamPayload.SLOTS);
        for (int i = 0; i < TvStreamPayload.SLOTS; i++) {
            items.add(inventory.getItem(i).copy());
        }
        List<MobEffectInstance> effects = player.getActiveEffects().stream()
                .sorted(Comparator.comparing(e -> BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect().value()) + ""))
                .map(MobEffectInstance::new).limit(TvStreamPayload.MAX_EFFECTS).toList();
        boolean omori = JuiceUtil.isOmori(player);
        Juice juice = omori ? JuiceUtil.get(player) : new Juice(0, 0);
        int total = omori ? OmoriExp.getTotal(player) : 0;
        return new TvStreamPayload.Watched(player.getGameProfile().getName(), true, omori, player.getHealth(), player.getMaxHealth(),
                player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel(), player.getArmorValue(), player.getAirSupply(),
                player.getMaxAirSupply(), player.experienceLevel, player.experienceProgress, dimension, player.blockPosition(),
                inventory.selected, items, effects, omori ? EmotionUtil.get(player).ordinal() : 0, juice.current(), juice.max(),
                omori ? OmoriExp.getLevel(player) : 0, omori ? OmoriLevels.progress(total) : 0, omori ? ClamsUtil.get(player) : 0);
    }

    // ---------------------------------------------------------------- never left away

    /**
     * Gone (or the server stopping): its TV off. Away, it isn't moved while it goes: its place is kept with it (TV_HOME),
     * and it is back there as it comes in again.
     */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SESSIONS.remove(event.getEntity().getUUID());
    }

    /** In again, still away (it left, or the server stopped, before it was back): back where it stood, as it was. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getData(ModAttachments.TV_HOME).known()) {
            home(player, null);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        SESSIONS.clear();
    }

    // ---------------------------------------------------------------- tests

    /** For tests: that player watching {@code entity} (any), as it would a player on another channel. */
    public static void watchForTests(ServerPlayer player, Entity entity) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            session.target = null;
            session.testTarget = entity;
            session.alone = 0;
            show(player, session);
        }
    }

    /** For tests: whether it is away (its body along with someone, SPECTATOR). */
    public static boolean awayForTests(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        return session != null && session.away;
    }

    /** For tests: its channel back to its own. */
    public static void homeForTests(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            watch(player, session, null);
        }
    }

    /** For tests: as if it came in again with its place kept (left away): back there. */
    public static void loginForTests(ServerPlayer player) {
        if (player.getData(ModAttachments.TV_HOME).known()) {
            home(player, null);
        }
    }
}
