package com.omori.omorimod.battle;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.friends.KelBall;
import com.omori.omorimod.network.SyncBattlePayload;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriStatsApplier;
import com.omori.omorimod.stranger.StrangerCactus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * OMORI's battles, Minecraft style: an omori player is "in combat" from the moment it hurts or is hurt by another
 * living entity, until {@link #COMBAT_TIMEOUT_TICKS} pass without that happening, nor its attacking or parrying
 * ({@link #goesOn}). Meanwhile:
 * <ul>
 *     <li>ENERGY (0-10, like OMORI's party ENERGY) goes up by 1 when the player is hurt, like in OMORI (not when it
 *     hurts), at most once every {@link #ENERGY_COOLDOWN_TICKS}; it empties when the combat ends. The ENERGY charms
 *     (5-LEAF CLOVER, FOX TAIL...) grow with it.</li>
 *     <li>Entering combat while NEUTRAL, the "starts HAPPY / SAD / ANGRY in battle" charms set that emotion.</li>
 *     <li>SALES TAG halves the JUICE of the first skill used in each combat (or before it, to start one).</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriBattle {

    /**
     * 20 seconds without hitting or being hit, attacking or parrying ends the combat (10 more than before, the user,
     * 2026-12-27: "que tengan que pasar 10 segundos mas antes de que desaparezca").
     */
    public static final int COMBAT_TIMEOUT_TICKS = 400;
    /** ENERGY goes up at most once every 5 seconds (the user's choice). */
    public static final int ENERGY_COOLDOWN_TICKS = 100;

    /** Server tick of each player's last combat hit. Server thread only. */
    private static final Map<UUID, Long> LAST_HIT = new HashMap<>();
    /** Server tick of each player's last hit dealt to or taken from another player. Server thread only. */
    private static final Map<UUID, Long> LAST_PLAYER_HIT = new HashMap<>();
    /** Server tick of each player's last ENERGY gain. Server thread only. */
    private static final Map<UUID, Long> LAST_ENERGY = new HashMap<>();
    /** Those whose combat now has been with anyone "Mari?" doesn't stay by (OmoriFoe.mariStays). Server thread only. */
    private static final java.util.Set<UUID> NOT_MINOR = new java.util.HashSet<>();

    private OmoriBattle() {
    }

    public static BattleState get(Player player) {
        return player.getData(ModAttachments.BATTLE);
    }

    /** How long {@code player} has been out of combat (never in one since the server started: forever). */
    public static long ticksOutOfCombat(ServerPlayer player) {
        if (get(player).inCombat()) {
            return 0;
        }
        Long last = LAST_HIT.get(player.getUUID());
        return last == null ? Long.MAX_VALUE : player.server.getTickCount() - last;
    }

    /** The player's battle ENERGY (0 out of combat). Both sides (the client gets its own via SyncBattlePayload). */
    public static int energy(Player player) {
        return get(player).energy();
    }

    /** ENERGY spent (OMORI's follow-ups: followup/FollowUps), as much of it as there is. */
    public static void spendEnergy(ServerPlayer player, int amount) {
        BattleState state = get(player);
        set(player, state.withEnergy(state.energy() - amount));
    }

    /** Its ENERGY set (tests, commands): in a fight from now, as if just hit. */
    public static void setEnergyForTests(ServerPlayer player, int energy) {
        LAST_HIT.put(player.getUUID(), (long) player.server.getTickCount());
        set(player, new BattleState(true, Math.clamp(energy, 0, BattleState.MAX_ENERGY), get(player).discountReady(), get(player).own()));
    }

    /**
     * Whether the player's combat now has any of the mod's own in it (stats/AsItComes: OMORI's enemies, STRANGER, OMORI?),
     * or it is one itself. Both sides.
     */
    public static boolean own(Player player) {
        return get(player).own() || AsItComes.own(player);
    }

    /** The JUICE {@code skill} costs this player now: half (rounded down, as in OMORI) if SALES TAG's discount is there. */
    public static int skillCost(Player player, Skill skill) {
        return skillCost(player, skill, own(player));
    }

    /**
     * ...in a fight with one of the mod's own, if {@code own}: the same share of the JUICE it can hold as with the tables as
     * they come (stats/AsItComes), so that it has as many skills for it whatever its JUICE.
     */
    public static int skillCost(Player player, Skill skill, boolean own) {
        int cost = hasDiscount(player) ? skill.juiceCost() / 2 : skill.juiceCost();
        float times = own ? AsItComes.juiceTimes(player) : 1;
        return times == 1 || cost <= 0 ? cost : Math.max(1, Math.round(cost * times));
    }

    private static boolean hasDiscount(Player player) {
        Charm charm = CharmUtil.worn(player);
        return charm != null && charm.has(CharmEffect.SKILL_DISCOUNT) && get(player).discountReady();
    }

    /** A skill was cast: SALES TAG's discount (if it was used) is gone until the next combat. */
    public static void skillCast(ServerPlayer player) {
        if (hasDiscount(player)) {
            set(player, get(player).withDiscountReady(false));
        }
    }

    private static boolean isOmori(Entity entity) {
        return entity instanceof ServerPlayer player && ClassUtil.hasClass(player, OmoriClassRules.OMORI);
    }

    /**
     * An attack of an omori player's that may do no harm (missed, parried, into the hurt cooldown, at one it can't hurt, at
     * a cactus of STRANGER's), or a parry of its own: the fight it is in goes on from now, none begun by it (the user,
     * 2026-12-27: "que parrear y atacar reinicien la duracion de la energia de la energy bar").
     */
    public static void goesOn(ServerPlayer player) {
        if (get(player).inCombat()) {
            LAST_HIT.put(player.getUUID(), (long) player.server.getTickCount());
        }
    }

    /**
     * Its attack at something that fights (not an armor stand, a picture, a boat). Held back ones too: a follow-up that
     * takes the click for a blow of its own.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onAttack(AttackEntityEvent event) {
        Entity target = event.getTarget();
        if (event.getEntity() instanceof ServerPlayer player && isOmori(player)
                && (target instanceof LivingEntity && !(target instanceof ArmorStand)
                || target instanceof StrangerCactus || target instanceof KelBall)) {
            goesOn(player);
        }
    }

    /** Its last blow that long ago (tests). */
    public static void agoForTests(ServerPlayer player, int ticks) {
        LAST_HIT.put(player.getUUID(), (long) player.server.getTickCount() - ticks);
    }

    /** Every hit between an omori player and another living entity counts, both ways. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == target) {
            return;
        }
        boolean betweenPlayers = target instanceof Player && attacker instanceof Player;
        if (isOmori(target)) {
            combatHit((ServerPlayer) target, true, AsItComes.own(attacker));
            noteFoe((ServerPlayer) target, attacker);
            if (betweenPlayers) LAST_PLAYER_HIT.put(target.getUUID(), (long) ((ServerPlayer) target).server.getTickCount());
        }
        if (isOmori(attacker)) {
            combatHit((ServerPlayer) attacker, false, AsItComes.own(target));
            noteFoe((ServerPlayer) attacker, target);
            if (betweenPlayers) LAST_PLAYER_HIT.put(attacker.getUUID(), (long) ((ServerPlayer) attacker).server.getTickCount());
        }
    }

    private static void noteFoe(ServerPlayer omori, LivingEntity foe) {
        if (!(foe instanceof com.omori.omorimod.foe.OmoriFoe minor && minor.mariStays())) {
            NOT_MINOR.add(omori.getUUID());
        }
    }

    /**
     * Whether the player's combat now has only been with the least of OMORI's enemies (OmoriFoe.mariStays): LOST SPROUT MOLES
     * and the common SOMETHINGS.
     */
    public static boolean onlyMinorFoes(ServerPlayer player) {
        return get(player).inCombat() && !NOT_MINOR.contains(player.getUUID());
    }

    /**
     * Whether the player is in a combat another player started or keeps going: in combat, and hit by or hitting another
     * player less than {@link #COMBAT_TIMEOUT_TICKS} ago.
     */
    public static boolean inPlayerCombat(ServerPlayer player) {
        Long last = LAST_PLAYER_HIT.get(player.getUUID());
        return get(player).inCombat() && last != null && player.server.getTickCount() - last <= COMBAT_TIMEOUT_TICKS;
    }

    /** A hit in combat; {@code hurt}: the player was the one hit, which may give ENERGY; {@code own}: with one of the mod's own. */
    private static void combatHit(ServerPlayer player, boolean hurt, boolean own) {
        long now = player.server.getTickCount();
        LAST_HIT.put(player.getUUID(), now);
        BattleState state = get(player);
        if (!state.inCombat()) {
            state = new BattleState(true, 0, state.discountReady(), false);
            startingEmotion(player);
        }
        state = own ? state.withOwn(true) : state;
        Long lastEnergy = LAST_ENERGY.get(player.getUUID());
        if (hurt && (lastEnergy == null || now - lastEnergy >= ENERGY_COOLDOWN_TICKS)) {
            LAST_ENERGY.put(player.getUUID(), now);
            state = state.withEnergy(state.energy() + 1);
        }
        set(player, state);
    }

    /** The worn charm's "Wearer starts HAPPY / SAD / ANGRY (or a random EMOTION) in battle", if still NEUTRAL. */
    private static void startingEmotion(ServerPlayer player) {
        Charm charm = CharmUtil.worn(player);
        if (charm == null || EmotionUtil.get(player) != Emotion.NEUTRAL) {
            return;
        }
        for (CharmEffect effect : charm.effects()) {
            Emotion emotion = effect == CharmEffect.START_RANDOM
                    ? new Emotion[]{Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY}[player.getRandom().nextInt(3)]
                    : effect.startEmotion();
            if (emotion != null) {
                EmotionUtil.setAndSync(player, emotion);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && get(player).inCombat()) {
            Long last = LAST_HIT.get(player.getUUID());
            if (last == null || player.server.getTickCount() - last > COMBAT_TIMEOUT_TICKS) {
                endCombat(player);
            }
        }
    }

    /** The combat over now (tests). */
    public static void endCombatForTests(ServerPlayer player) {
        endCombat(player);
    }

    private static void endCombat(ServerPlayer player) {
        LAST_HIT.remove(player.getUUID());
        LAST_ENERGY.remove(player.getUUID());
        LAST_PLAYER_HIT.remove(player.getUUID());
        NOT_MINOR.remove(player.getUUID());
        set(player, BattleState.NONE);
    }

    /** Dying ends the combat (the new player starts out of it). */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endCombat(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_HIT.clear();
        LAST_ENERGY.clear();
        LAST_PLAYER_HIT.clear();
        NOT_MINOR.clear();
    }

    /** Sets and syncs the state; a new ENERGY re-applies the stats if the worn charm grows with it. */
    private static void set(ServerPlayer player, BattleState state) {
        BattleState before = get(player);
        if (before.equals(state)) {
            return;
        }
        player.setData(ModAttachments.BATTLE, state);
        Charm charm = CharmUtil.worn(player);
        if (before.energy() != state.energy() && charm != null && charm.energyStats() != null) {
            OmoriStatsApplier.apply(player, false);
        }
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncBattlePayload(get(player)));
    }
}
