package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * VULNERABLE ({@link ModEffects#VULNERABLE}): its guard is down. The next hit that lands on whoever has it goes right in
 * the HEART (x {@link ModEffects#VULNERABLE_HIT}, a critical's sound), and it is over, heard to break; not hit meanwhile,
 * it wears off (unheard).
 * <p>
 * Whose hits: one of OMORI's enemies' on whom ABBI's TENTACLES' WEAKEN left so (abyss/AbbiTentacle, eight seconds), and an
 * OMORI's own (its knife, its skills) on whom its CRIPPLING STAB left so (followup/AngryFollowUps, a minute: the user's,
 * "ademas de aplicar el efecto vulnerable durante 60 segundos"). A hit that comes to nothing (a MISS, one blocked) does
 * not use it up: it is the hit that lands that counts, once all that stands in its way has had its say.
 * <p>
 * A skill or a follow-up of an OMORI's that lands more than one hit is one hit to it (the user's: "que el effecto
 * vulnerable no cuente los multihits de las mismas skills y followups de omori como daños diferentes que lo desactiven,
 * por ejemplo el terminate no se eliminaria el effecto vulnerable con el primer golpe si no con el ultimo ya que es 1
 * sola habilidad aunque tenga muchos golpes"): what deals them says so as it begins ({@link #oneUse}: HACK AWAY, RED
 * HANDS, FINAL STRIKE the skill and the follow-up, ATTACK AGAIN, TRICKSHOT, FRENZY, CRIPPLING STAB, TERMINATE; a
 * follow-up set off by a knife hit: that hit with it) and as its last one has landed ({@link #over}). All of them that
 * land on someone VULNERABLE meanwhile are half as much again, and it is over with the last of them, not the first.
 * (Someone else's hit on it meanwhile is as ever: that use has it.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Vulnerable {

    /** Whose uses of something that lands more than one hit are going on, and until when at the latest (the server's ticks). Server thread only. */
    private static final Map<UUID, Long> USES = new HashMap<>();
    /** Whoever VULNERABLE has been hit and has it still (that hit's use is not over): by whom. */
    private static final Map<LivingEntity, UUID> STRUCK = new HashMap<>();
    /** For tests: how many times it has been used up by a hit so far (heard to break). */
    private static int broken;

    private Vulnerable() {
    }

    /** Whether a hit of that one's uses up VULNERABLE on whom it lands. */
    public static boolean counts(Entity by, LivingEntity hurt) {
        return by != hurt && (by instanceof OmoriFoe || by instanceof Player player && JuiceUtil.isOmori(player));
    }

    /**
     * Something of {@code by}'s that lands more than one hit begins (a skill, a follow-up): from now, for {@code ticks} at
     * the most, its hits are one hit to VULNERABLE (until {@link #over} says its last one has landed, if sooner).
     */
    public static void oneUse(Entity by, int ticks) {
        MinecraftServer server = by.getServer();
        if (server != null) {
            // (A tick more: its last hit may fall on that very tick, after what is looked at as each tick ends.)
            USES.merge(by.getUUID(), server.getTickCount() + ticks + 1L, Math::max);
        }
    }

    /** That use of {@code by}'s is over (its last hit has landed, or it came to nothing): whoever VULNERABLE it hit is so no more. */
    public static void over(Entity by) {
        if (USES.remove(by.getUUID()) != null || !STRUCK.isEmpty()) {
            for (Map.Entry<LivingEntity, UUID> struck : List.copyOf(STRUCK.entrySet())) {
                if (struck.getValue().equals(by.getUUID())) {
                    breaks(struck.getKey());
                }
            }
        }
    }

    /** Whether a hit of {@code by}'s that lands on {@code hurt} is half as much again for it now: it is VULNERABLE, and it is that one's use that has it. */
    public static boolean has(LivingEntity hurt, Entity by) {
        UUID has = STRUCK.get(hurt);
        return has != null && by != null && has.equals(by.getUUID()) && hurt.hasEffect(ModEffects.VULNERABLE);
    }

    private static boolean using(Entity by) {
        MinecraftServer server = by.getServer();
        Long until = USES.get(by.getUUID());
        return server != null && until != null && server.getTickCount() <= until;
    }

    /** A hit lands on someone VULNERABLE: half as much again, if it is its to use (the first to land on it; or one more of the use that has it). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity hurt = event.getEntity();
        Entity by = event.getSource().getEntity();
        if (hurt.level().isClientSide || event.getNewDamage() <= 0 || !hurt.hasEffect(ModEffects.VULNERABLE) || !counts(by, hurt)) {
            return;
        }
        UUID has = STRUCK.get(hurt);
        if (has != null && !has.equals(by.getUUID())) {
            return;
        }
        event.setNewDamage(event.getNewDamage() * ModEffects.VULNERABLE_HIT);
        if (has == null) {
            STRUCK.put(hurt, by.getUUID());
            hurt.level().playSound(null, hurt.getX(), hurt.getY(), hurt.getZ(), ModSounds.CRITICAL_HIT.get(),
                    hurt instanceof Player ? SoundSource.HOSTILE : SoundSource.PLAYERS, 1, 1);
        }
    }

    /**
     * ...and that hit done with (whatever it set off has begun by now: a follow-up says so as its knife hit lands,
     * followup/FollowUps#onKnifeHit): no use of more hits going on for who dealt it, VULNERABLE is over at once.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamageDone(LivingDamageEvent.Post event) {
        if (STRUCK.isEmpty()) {
            return;
        }
        LivingEntity hurt = event.getEntity();
        Entity by = event.getSource().getEntity();
        UUID has = STRUCK.get(hurt);
        if (has != null && by != null && has.equals(by.getUUID()) && !using(by)) {
            breaks(hurt);
        }
    }

    /** Used up by the hit that landed on it (the last of its use): taken off it, seen (client/VulnerableMarkers) and heard to break. */
    private static void breaks(LivingEntity hurt) {
        STRUCK.remove(hurt);
        if (hurt.isRemoved() || !hurt.hasEffect(ModEffects.VULNERABLE)) {
            return;
        }
        broken++;
        VulnerableSync.struck(hurt);
        hurt.removeEffect(ModEffects.VULNERABLE);
        // (The user's: "añade un sonido de romperse cuando se gaste el effecto al recibir daño y no por que se agote por tiempo".)
        hurt.level().playSound(null, hurt.getX(), hurt.getY() + hurt.getBbHeight() * 0.8, hurt.getZ(), TheAbyss.sound("vulnerable.break"),
                hurt instanceof Player ? SoundSource.HOSTILE : SoundSource.PLAYERS, 0.8F, 1.35F + hurt.getRandom().nextFloat() * 0.15F);
    }

    /** Each tick, once all of it is done: a use whose time is up is over; whoever it hit, VULNERABLE no more. And nobody kept that is gone or no longer VULNERABLE. */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (USES.isEmpty() && STRUCK.isEmpty()) {
            return;
        }
        long now = event.getServer().getTickCount();
        USES.values().removeIf(until -> now > until);
        for (Map.Entry<LivingEntity, UUID> struck : List.copyOf(STRUCK.entrySet())) {
            if (!USES.containsKey(struck.getValue()) || struck.getKey().isRemoved() || !struck.getKey().hasEffect(ModEffects.VULNERABLE)) {
                breaks(struck.getKey());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        over(event.getEntity());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        USES.clear();
        STRUCK.clear();
    }

    /** For tests: how many times VULNERABLE has been used up by a hit so far. */
    public static int brokenForTests() {
        return broken;
    }

    /** For tests: whether a use of more than one hit is going on for that one now. */
    public static boolean usingForTests(Entity by) {
        return using(by);
    }
}
