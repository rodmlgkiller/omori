package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.KitePayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * KITE KID's kite, lying on the ground in PINWHEEL FOREST (map 99, before the stairs up to the long ladder), afraid of
 * something: each OMORI finds its own there (seen, pointed at and taken by each one for itself: client/KiteClient).
 * Come near it with "Mari?", she points it out ("Look, OMORI, there's something there!"). Taken, it goes in its POCKET's
 * IMPORTANT things ("Kite looks very afraid of something", "Kite was put in IMPORTANT items"; "Mari?", if she is with
 * OMORI: what it is good for). From then on, falling from high up (more than FALL blocks all the way down), OMORI holds
 * it up in its left hand: it opens with a flutter and OMORI floats down (slow falling) until it lands, when it folds it
 * away again. Not in SOMETHING IN THE DARK's fight.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Kite {

    /** PINWHEEL FOREST: down by the stairs up to the long ladder (their foot's to the north-east of it). */
    public static final int MAP = 99;
    private static final int TX = 75, TY = 14;
    /** How far down a fall goes, all of it (blocks), for it to open. */
    public static final double FALL = 10;
    /** How fast down (blocks a tick) OMORI must be going: falling, not stepping off something. */
    private static final double FALLING = 0.2;
    /** Its slow falling: this long (ticks), kept up while it is open; taken off when it is folded away. */
    private static final int SLOW = 40;
    /** How near SOMETHING IN THE DARK (wherever it is) keeps it folded: as far as its dark reaches (InTheDarkOverlay). */
    private static final double DARK_NEAR = 40;
    /** Lying flat there (as drawn: KiteClient): pointed at (and taken) by an OMORI that hasn't taken it. */
    private static final VoxelShape LYING = Block.box(0, 0, 0, 16, 2, 16);
    /** How near it OMORI comes (blocks, across) for "Mari?", with it, to point it out; how far off it goes before she would again. */
    private static final double NOTICED = 7, GONE = 14;
    /** The OMORIs holding it up now. */
    private static final Set<UUID> OUT = new HashSet<>();
    /** The OMORIs "Mari?" has pointed it out to (until they go off). */
    private static final Set<UUID> POINTED = new HashSet<>();

    private Kite() {
    }

    /** Where it lies (in the world). */
    public static BlockPos spot() {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new BlockPos(at.blockX(TX) + 1, at.y() + 1 + 2 * Headspace.map(MAP).level(TX, TY), at.blockZ(TY) + 1);
    }

    /** Its block in the map's (Headspace.ensureMap: as the map's other blocks, without its height). */
    static void place(Map<BlockPos, BlockState> blocks, HsWorld.Placement at, HsMap map) {
        blocks.put(new BlockPos(at.blockX(TX) + 1, 1 + 2 * map.level(TX, TY), at.blockZ(TY) + 1), HeadspaceBlocks.KITE.get().defaultBlockState());
    }

    /** Whether a player has it (in its IMPORTANT things). */
    public static boolean has(Player player) {
        return PocketUtil.get(player).count(PocketItem.KITE) > 0;
    }

    /** Whether it lies there for that player: an OMORI that hasn't taken it yet. */
    public static boolean there(Player player) {
        return JuiceUtil.isOmori(player) && !has(player);
    }

    /** Its block's shape for whoever asks (HsBlock): only an OMORI that hasn't taken it can point at it. */
    static VoxelShape shape(CollisionContext context) {
        return context instanceof EntityCollisionContext e && e.getEntity() instanceof Player player && there(player) ? LYING : Shapes.empty();
    }

    /** Taken: what it looks like, where it went; "Mari?"'s word if she is with OMORI (ForestStory beats "kite"). */
    static void take(ServerPlayer player) {
        if (!there(player) || ForestStory.busy(player)) {
            return;
        }
        PocketUtil.add(player, PocketItem.KITE, 1);
        ForestStory.beat(player, MariShop.with(player) != null ? "kite_mari" : "kite");
    }

    // ---------------------------------------------------------------- held up, falling

    /** Whether that OMORI is holding it up now. */
    public static boolean out(Player player) {
        return OUT.contains(player.getUUID());
    }

    // ---------------------------------------------------------------- seen

    /**
     * Come near it with "Mari?" (an OMORI that hasn't taken it): "Look, OMORI, there's something there!" (client beat
     * "kite_look", turning OMORI to it); again only once OMORI has gone off and comes back.
     */
    private static void notice(ServerPlayer player) {
        BlockPos spot = spot();
        double across = Math.hypot(player.getX() - (spot.getX() + 0.5), player.getZ() - (spot.getZ() + 0.5));
        if (player.level().dimension() != Headspace.levelOf(MAP) || across > GONE) {
            POINTED.remove(player.getUUID());
            return;
        }
        if (across < NOTICED && Math.abs(player.getY() - spot.getY()) < 4 && !player.isSpectator() && there(player)
                && !POINTED.contains(player.getUUID()) && !ForestStory.busy(player) && MariShop.with(player) != null) {
            POINTED.add(player.getUUID());
            ForestStory.beat(player, "kite_look");
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 5 == 0) {
            notice(player);
        }
        if (out(player)) {
            if (canHold(player) && !player.onGround()) {
                MobEffectInstance slow = player.getEffect(MobEffects.SLOW_FALLING);
                if (slow == null || !slow.isVisible() && slow.getDuration() < SLOW / 2) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW, 0, false, false, false));
                }
            } else {
                fold(player);
            }
        } else if (!player.onGround() && player.getDeltaMovement().y < -FALLING && canHold(player) && player.fallDistance + depth(player) > FALL) {
            open(player);
        }
    }

    /**
     * Whether it can be held up: an OMORI that has it, falling free (not flying, gliding, riding, in water, climbing),
     * where it may be; and not one being taken back to WHITE SPACE (battle/OmoriDefeat: fallen into the void, it falls
     * free into its door, which comes under it reckoning so; held up, it floated down and never got to it).
     */
    private static boolean canHold(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !com.omori.omorimod.battle.OmoriDefeat.active(player) && !com.omori.omorimod.fear.FearExit.falling(player) && !player.getAbilities().flying && !player.isFallFlying() && !player.isPassenger()
                && !player.isInWater() && !player.isInLava() && !player.onClimbable() && JuiceUtil.isOmori(player) && has(player)
                && mayHoldThere(player);
    }

    /** Not in SOMETHING IN THE DARK's fight: its arena (the fear of heights'), or near it wherever else it is. */
    public static boolean mayHoldThere(Player player) {
        return !FearArena.inHeights(player) && player.level().getEntitiesOfClass(SomethingMob.class, player.getBoundingBox().inflate(DARK_NEAR),
                mob -> mob.kind() == SomethingKind.SOMETHING_IN_THE_DARK && mob.isAlive()).isEmpty();
    }

    /** How far down the ground (or water) is under OMORI's feet (blocks; looked for FALL * 4 down). */
    static double depth(ServerPlayer player) {
        Vec3 from = player.position();
        BlockHitResult hit = player.level().clip(new ClipContext(from, from.subtract(0, FALL * 4, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player));
        return hit.getType() == HitResult.Type.MISS ? FALL * 4 : from.y - hit.getLocation().y;
    }

    /** Folded away at once, if it is out (battle/OmoriDefeat: its door has come under an OMORI falling into the void). */
    public static void foldNow(ServerPlayer player) {
        if (out(player)) {
            fold(player);
        }
    }

    private static void open(ServerPlayer player) {
        OUT.add(player.getUUID());
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW, 0, false, false, false));
        flutter(player, 1);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new KitePayload(player.getId(), true));
    }

    /** Folded away (landed, or whatever else): its slow falling with it (only its own: a potion's stays). */
    private static void fold(ServerPlayer player) {
        OUT.remove(player.getUUID());
        MobEffectInstance slow = player.getEffect(MobEffects.SLOW_FALLING);
        if (slow != null && !slow.isVisible()) {
            player.removeEffect(MobEffects.SLOW_FALLING);
        }
        flutter(player, 1.25F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new KitePayload(player.getId(), false));
    }

    private static void flutter(ServerPlayer player, float pitch) {
        player.level().playSound(null, player.getX(), player.getY() + 1.5, player.getZ(), ModSounds.KITE.get(), SoundSource.PLAYERS, 1, pitch);
    }

    /** Someone coming to see an OMORI holding it up: told so. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer holder && out(holder) && event.getEntity() instanceof ServerPlayer watcher) {
            PacketDistributor.sendToPlayer(watcher, new KitePayload(holder.getId(), true));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        OUT.remove(event.getEntity().getUUID());
        POINTED.remove(event.getEntity().getUUID());
    }
}
