package com.omori.omorimod.followup;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.TheAbyss;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.effect.JuiceLeak;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.SadActPayload;
import com.omori.omorimod.network.SadStepPayload;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.skill.SkillEffects;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The follow-ups of an OMORI that is SAD, DEPRESSED or MISERABLE ({@link FollowUp}: DEFENSIVE RECOVERY, STABBING STANCE;
 * the user's: "las 3 skills de emocion sad depressed y miserable": its third is not said yet), the server's side: what
 * each is from the moment it is used. Who has follow-ups, their ENERGY, whether one can be used: {@link FollowUps}.
 * <ul>
 * <li>DEFENSIVE RECOVERY ({@link #begin}): for {@link #RECOVERY_TICKS} ticks its knife hits nothing, and its attack and use
 * keys are two ways of standing instead, each as long as its key is held ({@link #step}: its own client says which it
 * asks for), {@link #MODE_WINDUP} ticks to be in one, {@link #MODE_ENDLAG} to be out of it:
 * <ul>
 * <li>its attack key: its left hand on its chest, standing where it is (its own client keeps it there): every
 * {@link #HEAL_EVERY} ticks of that it gets {@link #HEAL_SHARE} of all its HEART back for {@link #HEAL_COST} of all its
 * JUICE; without JUICE enough, it can't;</li>
 * <li>its use key: its knife arm up before its neck: a blow from before it (the half of what is round it that it
 * faces; not a skill's, nor what no shield would stop) is turned aside, nothing of it taken, with sparks and metal on
 * metal if whoever struck holds a tool or a weapon; its knife answers, {@link #PARRY_CUT} ticks on: a cut of
 * {@link #PARRY_HARD} knife hits' worth on who struck (a skill's hit that never misses), which leaves it JUICE LEAK
 * (effect/JuiceLeak) for twenty seconds; and what is shot at it from there is knocked away, slowly, some way off from
 * it, nobody cut.</li>
 * </ul></li>
 * <li>STABBING STANCE ({@link #begin}): for {@link #STANCE_TICKS} ticks its knife held up to stab: its knife hits charge
 * half as fast, and land only charged all the way ({@link #STANCE_CHARGED}: the server's own count, a little under its
 * client's); each is critical, {@link #STANCE_HARD} times as hard ({@link #STANCE_DRY} on one with no JUICE left, heard),
 * puts a shield it is stopped by down for {@link #SHIELD_DOWN} ticks, and adds twenty seconds of JUICE LEAK to what
 * whom it lands on has (forty-five at most).</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SadFollowUps {

    // ---------------------------------------------------------------- DEFENSIVE RECOVERY

    /** How long it lasts (ticks: the user's ten seconds). */
    public static final int RECOVERY_TICKS = 200;
    /** Its two ways of standing: neither; its left hand on its chest; its knife arm up before its neck. */
    public static final int NO_MODE = 0, HEALS = 1, PARRIES = 2;
    /**
     * Into one of them, and out of it (ticks): a quarter of a second each at first (the user's: "habra un windup/endlag de
     * 0.25 segundos para activar/ desactivar un modo"), then half of that for going from one to the other (the user's:
     * "reduce a la mitad el windup para cambiar entre parry y recovery"): out of one and into the other is five ticks in
     * all, where it was ten (three in, two out: a tick is not halved).
     */
    public static final int MODE_WINDUP = 3, MODE_ENDLAG = 2;
    /** Its hand on its chest: HEART back this often (ticks), this much of all it can have, for this much of all its JUICE. */
    public static final int HEAL_EVERY = 20;
    public static final float HEAL_SHARE = 0.1F, HEAL_COST = 0.1F;
    /** A blow turned aside: its knife's answer this long after (ticks), this many knife hits' worth; how long that motion lasts; how near who struck has to be still (blocks). */
    public static final int PARRY_CUT = 2, PARRY_TICKS = 9;
    public static final float PARRY_HARD = 1.5F;
    private static final double PARRY_REACH = 6;
    /** What is shot at it and knocked away goes off this fast (blocks a tick: slowly), this far round from straight away from it at most (degrees), this far up. */
    private static final double DEFLECT_SLOWEST = 0.28, DEFLECT_FASTEST = 0.48, DEFLECT_ROUND = 55, DEFLECT_UP_LEAST = 8, DEFLECT_UP_MOST = 38;

    // ---------------------------------------------------------------- STABBING STANCE

    /** How long it lasts (ticks: the user's twenty seconds). */
    public static final int STANCE_TICKS = 400;
    /** Its knife hits charge this much slower (of their speed: half), and land only this much charged at the least, as the server counts it. */
    public static final double STANCE_SLOWER = 0.5;
    public static final float STANCE_CHARGED = 0.9F;
    /** How hard they land (knife hits' worth): on one with JUICE left; on one with none. */
    public static final float STANCE_HARD = 1.5F, STANCE_DRY = 2;
    /** A shield one of them is stopped by is put down for this long (ticks: three seconds; an axe's: five). */
    public static final int SHIELD_DOWN = 60;
    /** How long a stab's motion lasts (ticks). */
    public static final int STAB_TICKS = 10;
    private static final ResourceLocation STANCE_SPEED = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "followup.stabbing_stance");

    /** One of them going on: whose is the key of {@link #GOING}. */
    private static final class Going {
        final FollowUp what;
        final long began, until;
        /** DEFENSIVE RECOVERY: the way it stands (or is getting into), since when; what its keys ask for; when it is out of the one it left; whether what they ask for now was refused. */
        int mode, wants;
        long modeAt, freeAt;
        boolean refused;
        /** ...how many times it has got HEART back so far, turned a blow aside, knocked something away; when it gets HEART back next. */
        int heals, parries, deflects;
        long healNext;
        /** STABBING STANCE: whom its knife is landing on this tick, and whether that one has no JUICE left; how many of its stabs have landed. */
        @Nullable
        LivingEntity aim;
        long aimAt = -1;
        boolean aimDry;
        int stabs;

        Going(FollowUp what, long now, long until) {
            this.what = what;
            this.began = now;
            this.until = until;
        }
    }

    /** Server thread only. */
    private static final Map<UUID, Going> GOING = new HashMap<>();
    /**
     * For tests: that player's last DEFENSIVE RECOVERY: {times it got HEART back, blows turned aside, things knocked away,
     * what its last answer dealt (-1: none yet)}; its last STABBING STANCE: {stabs landed, what the last was before and
     * after its rule, 1 if on one with no JUICE, how long that one's JUICE LEAK was after it}.
     */
    private static final Map<UUID, float[]> LAST_RECOVERY = new HashMap<>(), LAST_STANCE = new HashMap<>();

    private SadFollowUps() {
    }

    // ---------------------------------------------------------------- for FollowUps

    /** Whether one of them is going on for that player (no other follow-up meanwhile). */
    static boolean going(Player player) {
        return GOING.containsKey(player.getUUID());
    }

    /** The one of them going on, to be shown under its ENERGY bar with how long it has left, or null. */
    @Nullable
    static FollowUp shown(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? null : going.what;
    }

    /** ...and how long it has left (ticks; 0: nothing to count). */
    static int shownLeft(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? 0 : (int) Math.max(1, going.until - player.server.getTickCount());
    }

    /** Whether that player's attack and use keys are its DEFENSIVE RECOVERY's now: nothing hit, used or picked by them. */
    public static boolean recovering(Player player) {
        Going going = GOING.get(player.getUUID());
        return going != null && going.what == FollowUp.DEFENSIVE_RECOVERY;
    }

    /** Whether that player's knife is held up to stab now (its STABBING STANCE). */
    public static boolean stabbing(Player player) {
        Going going = GOING.get(player.getUUID());
        return going != null && going.what == FollowUp.STABBING_STANCE;
    }

    /**
     * stats/OmoriCombat: whether the hit of that one's landing on that one right now is a stab of its STABBING STANCE:
     * always critical (the user's: "haran siempre critico").
     */
    public static boolean stabs(Entity attacker, LivingEntity target) {
        Going going = GOING.isEmpty() ? null : GOING.get(attacker.getUUID());
        return going != null && going.what == FollowUp.STABBING_STANCE && going.aim == target && going.aimAt == now(attacker);
    }

    // ---------------------------------------------------------------- bits

    private static long now(Entity entity) {
        return entity.level().getServer() == null ? -2 : entity.level().getServer().getTickCount();
    }

    private static void act(Entity who, @Nullable Entity target, int act, int ticks, int data) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(who, new SadActPayload(who.getId(), target == null ? -1 : target.getId(), act, ticks, data));
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** One of OMORI's own sounds by its name (sounds.json: "sad...."). */
    private static void sound(Entity at, String name, float volume, float pitch) {
        sound(at, TheAbyss.sound(name), volume, pitch);
    }

    private static float knifeHit(ServerPlayer caster) {
        return (float) caster.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** How much JUICE getting HEART back once takes from that one: {@link #HEAL_COST} of all it can hold, a whole point at the least. */
    public static int healCost(LivingEntity player) {
        return Math.max(1, Math.round(JuiceUtil.get(player).max() * HEAL_COST));
    }

    /**
     * Whether {@code from} is before that player: in the half of what is round it that it faces (the user's: "desde la
     * direccion hacia la que se esta cubriendo (180 grados)"; as the game has it for a shield).
     */
    public static boolean before(LivingEntity player, Vec3 from) {
        Vec3 faces = player.calculateViewVector(0, player.getYHeadRot());
        Vec3 to = new Vec3(player.getX() - from.x, 0, player.getZ() - from.z);
        return to.lengthSqr() < 1e-6 || to.normalize().dot(faces) < 0;
    }

    /** Whether that one holds a tool or a weapon: something made to strike with (metal on metal as it is turned aside). */
    public static boolean armed(LivingEntity attacker) {
        ItemStack held = attacker.getMainHandItem();
        if (held.isEmpty()) {
            return false;
        }
        Item item = held.getItem();
        if (item instanceof TieredItem || item instanceof TridentItem || item instanceof MaceItem) {
            return true;
        }
        for (ItemAttributeModifiers.Entry entry : held.getAttributeModifiers().modifiers()) {
            if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value()) {
                return true;
            }
        }
        return false;
    }

    private static void sparks(ServerLevel level, Vec3 at, int count, double fast) {
        level.sendParticles(ModParticles.SPARK.get(), at.x, at.y, at.z, count, 0.06, 0.06, 0.06, fast);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, Math.max(2, count / 4), 0.1, 0.1, 0.1, 0.3);
    }

    // ---------------------------------------------------------------- beginning and ending

    /**
     * DEFENSIVE RECOVERY or STABBING STANCE, chosen on its wheel by one that can use it now (FollowUps#choose: it has it,
     * its ENERGY bar is up with ENERGY enough): its ENERGY taken, and it begins.
     */
    static void begin(ServerPlayer player, FollowUp what) {
        long now = player.server.getTickCount();
        OmoriBattle.spendEnergy(player, what.energy(player));
        if (what == FollowUp.DEFENSIVE_RECOVERY) {
            Going going = new Going(what, now, now + RECOVERY_TICKS);
            GOING.put(player.getUUID(), going);
            LAST_RECOVERY.put(player.getUUID(), new float[]{0, 0, 0, -1});
            act(player, null, SadActPayload.RECOVERY, RECOVERY_TICKS, 0);
            sound(player, ModSounds.EMOTION_SAD.value(), 0.6F, 1.15F);
        } else {
            Going going = new Going(what, now, now + STANCE_TICKS);
            GOING.put(player.getUUID(), going);
            LAST_STANCE.put(player.getUUID(), new float[]{0, 0, 0, 0, 0});
            slower(player, true);
            act(player, null, SadActPayload.STANCE, STANCE_TICKS, 0);
            sound(player, "sad.stance", 0.8F, 1.1F);
            sound(player, ModSounds.EMOTION_SAD.value(), 0.6F, 0.9F);
        }
        FollowUps.sync(player);
    }

    /** Its knife hits charge half as fast while its knife is held up to stab (the user's: "seran el doble de lentos de lo que eran de cargar"); as ever again after. */
    private static void slower(ServerPlayer player, boolean on) {
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(STANCE_SPEED);
        if (on) {
            speed.addTransientModifier(new AttributeModifier(STANCE_SPEED, -STANCE_SLOWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Over; {@code told}: everyone told it is (its time up, or cut short: out of how it stood over a few ticks). */
    private static void end(ServerPlayer player, Going going, boolean told) {
        if (GOING.get(player.getUUID()) == going) {
            GOING.remove(player.getUUID());
        }
        if (going.what == FollowUp.STABBING_STANCE) {
            slower(player, false);
        }
        if (told) {
            act(player, null, SadActPayload.NONE, 0, 0);
        }
        if (!player.isRemoved() && player.connection != null) {
            FollowUps.sync(player);
        }
    }

    // ---------------------------------------------------------------- tick by tick

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        long now = player.server.getTickCount();
        if (now >= going.until || !player.isAlive() || player.isSpectator() || OmoriDefeat.active(player) || FollowUps.held(player)) {
            end(player, going, true);
            return;
        }
        if (going.what == FollowUp.DEFENSIVE_RECOVERY) {
            recovers(player, going, now);
        }
    }

    /** A tick of its DEFENSIVE RECOVERY: into what its keys ask for, out of what they no longer do; its hand on its chest: HEART back in its time. */
    private static void recovers(ServerPlayer player, Going going, long now) {
        if (going.mode != NO_MODE && going.wants != going.mode) {
            leave(player, going, now);
        }
        if (going.mode == NO_MODE && going.wants != NO_MODE && now >= going.freeAt && !going.refused) {
            if (going.wants == HEALS && JuiceUtil.get(player).current() < healCost(player)) {
                // (Not JUICE enough for it: it can't; said once for as long as its key is held.)
                going.refused = true;
                OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".skill.no_juice"));
                sound(player, ModSounds.MENU_BUZZER.value(), 0.7F, 1);
                return;
            }
            going.mode = going.wants;
            going.modeAt = now;
            going.healNext = now + MODE_WINDUP + HEAL_EVERY;
            act(player, null, going.mode == HEALS ? SadActPayload.HEAL : SadActPayload.PARRY, (int) (going.until - now), 0);
            if (going.mode == HEALS) {
                sound(player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6F, 0.8F);
            } else {
                sound(player, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.6F, 1.35F);
                sound(player, "sad.guard", 0.5F, 1.3F);
            }
        }
        if (going.mode == HEALS && now >= going.healNext) {
            going.healNext = now + HEAL_EVERY;
            heal(player, going, now);
        }
    }

    /** Out of the way it stood: {@link #MODE_ENDLAG} ticks before it can be in another. */
    private static void leave(ServerPlayer player, Going going, long now) {
        going.mode = NO_MODE;
        going.freeAt = now + MODE_ENDLAG;
        act(player, null, SadActPayload.IDLE, (int) (going.until - now), 0);
    }

    /** Its hand on its chest for another second: HEART back for JUICE, if it has any to get back; without JUICE enough, no longer. */
    private static void heal(ServerPlayer player, Going going, long now) {
        if (player.getHealth() >= player.getMaxHealth()) {
            return;
        }
        Juice juice = JuiceUtil.get(player);
        int cost = healCost(player);
        if (juice.current() < cost) {
            going.refused = true;
            leave(player, going, now);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".skill.no_juice"));
            sound(player, ModSounds.MENU_BUZZER.value(), 0.7F, 1);
            return;
        }
        float back = player.getMaxHealth() * HEAL_SHARE;
        JuiceUtil.setAndSync(player, juice.withCurrent(juice.current() - cost));
        player.heal(back);
        going.heals++;
        float[] last = LAST_RECOVERY.get(player.getUUID());
        if (last != null) {
            last[0] = going.heals;
        }
        act(player, null, SadActPayload.HEALED, 0, Math.round(back * 10));
        if (player.level() instanceof ServerLevel level) {
            // (Over its head: seen by all, and out of its own eyes' way.)
            level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + player.getBbHeight() + 0.45, player.getZ(), 2, 0.22, 0.08, 0.22, 0);
        }
    }

    /**
     * What its own client says its player does (network/SadStepPayload): which of its DEFENSIVE RECOVERY's two ways its
     * keys ask for now; or a stab of its STABBING STANCE at nothing (seen; its charge begun again).
     */
    public static void step(ServerPlayer player, int step, int data) {
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        if (step == SadStepPayload.MODE && going.what == FollowUp.DEFENSIVE_RECOVERY) {
            int wants = data == HEALS || data == PARRIES ? data : NO_MODE;
            if (wants != going.wants) {
                going.wants = wants;
                going.refused = false;
            }
        } else if (step == SadStepPayload.STAB && going.what == FollowUp.STABBING_STANCE) {
            if (player.getAttackStrengthScale(0.5F) >= STANCE_CHARGED) {
                player.resetAttackStrengthTicker();
                act(player, null, SadActPayload.STAB, STAB_TICKS, 0);
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.5F);
            }
        }
    }

    // ---------------------------------------------------------------- DEFENSIVE RECOVERY: a blow turned aside

    /** Whether that one's knife arm is up before its neck, all the way: what comes at it from before it is turned aside. */
    private static boolean parries(@Nullable Going going, long now) {
        return going != null && going.what == FollowUp.DEFENSIVE_RECOVERY && going.mode == PARRIES && now >= going.modeAt + MODE_WINDUP;
    }

    /** Whether that player would turn aside what comes at it now (its knife arm up before its neck, all the way). */
    public static boolean parrying(Player player) {
        return parries(GOING.get(player.getUUID()), now(player));
    }

    /**
     * A blow at one whose knife arm is up before its neck, from before it: turned aside (nothing of it taken), and its
     * knife answers. Only a blow: who strikes is who is there doing it, not something thrown or shot (those:
     * {@link #onProjectile}), not a blast, not what no shield would stop, not a skill of an OMORI's.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (GOING.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        long now = player.server.getTickCount();
        if (!parries(going, now)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == player || source.getEntity() != attacker || event.getAmount() <= 0
                || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(OmoriDamageTypes.IS_SKILL) || source.is(OmoriDamageTypes.EXACT)
                || !before(player, attacker.position())) {
            return;
        }
        event.setCanceled(true);
        parried(player, going, attacker);
    }

    /** That one's blow turned aside: seen and heard (sparks and metal on metal if it holds a tool or a weapon), and its knife's answer {@link #PARRY_CUT} ticks on. */
    private static void parried(ServerPlayer player, Going going, LivingEntity attacker) {
        com.omori.omorimod.battle.OmoriBattle.goesOn(player);
        boolean metal = armed(attacker);
        going.parries++;
        float[] last = LAST_RECOVERY.get(player.getUUID());
        if (last != null) {
            last[1] = going.parries;
        }
        act(player, attacker, SadActPayload.PARRIED, PARRY_TICKS, metal ? 1 : 0);
        Vec3 chest = player.position().add(0, player.getBbHeight() * 0.72, 0);
        Vec3 to = attacker.position().add(0, attacker.getBbHeight() * 0.6, 0).subtract(chest);
        Vec3 clash = chest.add(to.lengthSqr() < 1e-4 ? Vec3.ZERO : to.normalize().scale(Math.min(0.7, to.length() * 0.5)));
        if (metal) {
            sound(player, "sad.parry", 1, 1.15F + player.getRandom().nextFloat() * 0.2F);
            sound(player, SoundEvents.ANVIL_PLACE, 0.35F, 1.8F + player.getRandom().nextFloat() * 0.15F);
            if (player.level() instanceof ServerLevel level) {
                sparks(level, clash, 14, 0.32);
            }
        } else {
            sound(player, "sad.parry_soft", 0.9F, 1.2F + player.getRandom().nextFloat() * 0.2F);
            sound(player, SoundEvents.PLAYER_ATTACK_WEAK, 0.7F, 1.3F);
        }
        SkillEffects.later(PARRY_CUT, () -> answer(player, going, attacker));
    }

    /**
     * Its knife's answer to the blow it turned aside: a cut on who struck, {@link #PARRY_HARD} knife hits' worth (a skill's
     * hit that never misses, critical or not as any), seen in blue; landed, that one's JUICE leaks for twenty seconds.
     */
    private static void answer(ServerPlayer player, Going going, LivingEntity attacker) {
        if (!player.isAlive() || player.isRemoved() || !SkillEffects.stillThere(attacker) || attacker.level() != player.level()
                || player.distanceToSqr(attacker) > PARRY_REACH * PARRY_REACH) {
            return;
        }
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.6F);
        act(player, attacker, SadActPayload.CUT, 0, 0);
        boolean landed = attacker.hurt(OmoriDamageTypes.source(player, OmoriDamageTypes.SKILL_CERTAIN), knifeHit(player) * PARRY_HARD);
        if (!landed) {
            return;
        }
        float[] last = LAST_RECOVERY.get(player.getUUID());
        if (last != null) {
            last[3] = knifeHit(player) * PARRY_HARD;
        }
        ModSounds.playAt(attacker, ModSounds.KNIFE_HIT);
        sound(attacker, "sad.cut", 0.8F, 1.1F);
        if (SkillEffects.stillThere(attacker)) {
            JuiceLeak.give(attacker, player, JuiceLeak.TICKS);
        }
        if (attacker.level() instanceof ServerLevel level && JuiceLeak.leaks(attacker)) {
            level.sendParticles(ModParticles.JUICE.get(), attacker.getX(), attacker.getY() + attacker.getBbHeight() * 0.6, attacker.getZ(), 10,
                    attacker.getBbWidth() * 0.25, attacker.getBbHeight() * 0.12, attacker.getBbWidth() * 0.25, 0.16);
        }
    }

    /**
     * Something shot at one whose knife arm is up before its neck, from before it: knocked away (the user's: "lo parreara
     * con chispas el sonido y la animacion rapida repeliendo el proyectil empujandolo ligeramente en un angulo aleatorio
     * hacia la direccion contraria de omori, en este caso no ocurrira el corte ya que no hay nadie a quien cortar"): it
     * does not land; it goes off slowly, some way round from straight away from it and a little up.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onProjectile(ProjectileImpactEvent event) {
        if (GOING.isEmpty() || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Projectile projectile = event.getProjectile();
        Going going = GOING.get(player.getUUID());
        if (!parries(going, player.server.getTickCount()) || projectile instanceof FishingHook || projectile.getOwner() == player
                || !before(player, projectile.position())) {
            return;
        }
        event.setCanceled(true);
        projectile.deflect(KNOCKED_AWAY, player, projectile.getOwner(), true);
        going.deflects++;
        float[] last = LAST_RECOVERY.get(player.getUUID());
        if (last != null) {
            last[2] = going.deflects;
        }
        act(player, null, SadActPayload.PARRIED, PARRY_TICKS, 3);
        sound(player, "sad.parry", 1, 1.3F + player.getRandom().nextFloat() * 0.2F);
        sound(player, SoundEvents.ANVIL_PLACE, 0.3F, 1.9F + player.getRandom().nextFloat() * 0.1F);
        if (player.level() instanceof ServerLevel level) {
            sparks(level, projectile.position(), 12, 0.3);
        }
    }

    /** What is shot at it and knocked away: off from who did it, some way round to either side and a little up, slowly. */
    private static final ProjectileDeflection KNOCKED_AWAY = (projectile, by, random) -> {
        Vec3 away = by == null ? projectile.getDeltaMovement().scale(-1) : projectile.position().subtract(by.position().add(0, by.getBbHeight() * 0.6, 0));
        Vec3 flat = new Vec3(away.x, 0, away.z);
        flat = flat.lengthSqr() < 1e-4 ? (by == null ? new Vec3(0, 0, 1) : Vec3.directionFromRotation(0, by.getYRot())) : flat.normalize();
        flat = flat.yRot((float) Math.toRadians((random.nextDouble() * 2 - 1) * DEFLECT_ROUND));
        double up = Math.toRadians(DEFLECT_UP_LEAST + random.nextDouble() * (DEFLECT_UP_MOST - DEFLECT_UP_LEAST));
        double fast = DEFLECT_SLOWEST + random.nextDouble() * (DEFLECT_FASTEST - DEFLECT_SLOWEST);
        Vec3 goes = new Vec3(flat.x * Math.cos(up), Math.sin(up), flat.z * Math.cos(up)).scale(fast);
        projectile.setDeltaMovement(goes);
        float yaw = (float) Math.toDegrees(Math.atan2(goes.x, goes.z)), pitch = (float) Math.toDegrees(Math.atan2(goes.y, Math.hypot(goes.x, goes.z)));
        projectile.setYRot(yaw);
        projectile.setXRot(pitch);
        projectile.yRotO = yaw;
        projectile.xRotO = pitch;
        projectile.hasImpulse = true;
    };

    // ---------------------------------------------------------------- STABBING STANCE: its stabs

    /**
     * In its DEFENSIVE RECOVERY its knife hits nothing. In its STABBING STANCE it lands only charged all the way; then it
     * is a stab: seen, and what it deals is its rule's ({@link #onStabDamage}).
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity().level().isClientSide || GOING.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return;
        }
        if (going.what == FollowUp.DEFENSIVE_RECOVERY) {
            event.setCanceled(true);
            return;
        }
        if (player.getAttackStrengthScale(0.5F) < STANCE_CHARGED) {
            event.setCanceled(true);
            return;
        }
        going.aim = event.getTarget() instanceof LivingEntity living ? living : null;
        going.aimAt = player.server.getTickCount();
        going.aimDry = false;
        act(player, event.getTarget(), SadActPayload.STAB, STAB_TICKS, 0);
        sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.5F);
    }

    /** A stab of its STABBING STANCE on whom it is aimed at: {@link #STANCE_HARD} times as hard; {@link #STANCE_DRY} on one with no JUICE left. (Before stats/OmoriCombat's own rules, which make it critical.) */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onStabDamage(LivingIncomingDamageEvent event) {
        if (GOING.isEmpty() || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player
                || event.getSource().is(OmoriDamageTypes.IS_SKILL)) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        if (going == null || going.what != FollowUp.STABBING_STANCE || going.aim != event.getEntity() || going.aimAt != player.server.getTickCount()) {
            return;
        }
        going.aimDry = JuiceLeak.dry(event.getEntity());
        float[] last = LAST_STANCE.get(player.getUUID());
        if (last != null) {
            last[1] = event.getAmount();
            last[2] = event.getAmount() * (going.aimDry ? STANCE_DRY : STANCE_HARD);
            last[3] = going.aimDry ? 1 : 0;
        }
        event.setAmount(event.getAmount() * (going.aimDry ? STANCE_DRY : STANCE_HARD));
    }

    /** That stab landed: twenty seconds of JUICE LEAK more for whom it landed on (forty-five at most); heard, another way on one with no JUICE left. */
    @SubscribeEvent
    public static void onStabLanded(LivingDamageEvent.Post event) {
        if (GOING.isEmpty() || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getSource().getDirectEntity() != player
                || event.getSource().is(OmoriDamageTypes.IS_SKILL) || event.getNewDamage() <= 0) {
            return;
        }
        Going going = GOING.get(player.getUUID());
        LivingEntity target = event.getEntity();
        if (going == null || going.what != FollowUp.STABBING_STANCE || going.aim != target || going.aimAt != player.server.getTickCount()) {
            return;
        }
        going.stabs++;
        int leaks = SkillEffects.stillThere(target) ? JuiceLeak.add(target, player, JuiceLeak.TICKS, JuiceLeak.MOST) : 0;
        float[] last = LAST_STANCE.get(player.getUUID());
        if (last != null) {
            last[0] = going.stabs;
            last[4] = leaks;
        }
        act(player, target, SadActPayload.STABBED, 0, going.aimDry ? 1 : 0);
        sound(target, "sad.stab", 0.9F, 1.05F);
        if (going.aimDry) {
            // (On one with no JUICE left: heard to be so.)
            sound(target, "sad.stab_dry", 1, 0.8F);
            sound(target, SoundEvents.GLASS_BREAK, 0.35F, 0.6F);
        }
        if (target.level() instanceof ServerLevel level) {
            if (going.aimDry) {
                level.sendParticles(ParticleTypes.WHITE_SMOKE, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 8,
                        target.getBbWidth() * 0.2, target.getBbHeight() * 0.1, target.getBbWidth() * 0.2, 0.03);
            } else if (JuiceLeak.leaks(target)) {
                level.sendParticles(ModParticles.JUICE.get(), target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 9,
                        target.getBbWidth() * 0.25, target.getBbHeight() * 0.12, target.getBbWidth() * 0.25, 0.15);
            }
        }
    }

    /**
     * A stab of its STABBING STANCE stopped by a shield: that shield is put down, as an axe's blow puts it down, for
     * {@link #SHIELD_DOWN} ticks (the user's: "como si fueran un hacha inutilizaran el escudo solo que 3 segundos"); once
     * the game is done with that blow.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (GOING.isEmpty() || !event.getBlocked() || !(event.getEntity() instanceof Player blocker)
                || !(event.getDamageSource().getDirectEntity() instanceof ServerPlayer player) || !stabs(player, blocker)) {
            return;
        }
        ItemStack using = blocker.getUseItem();
        Item shield = using.isEmpty() ? Items.SHIELD : using.getItem();
        SkillEffects.later(1, () -> {
            if (blocker.isAlive() && !blocker.isRemoved()) {
                blocker.getCooldowns().addCooldown(shield, SHIELD_DOWN);
                blocker.stopUsingItem();
                blocker.level().broadcastEntityEvent(blocker, (byte) 30);
            }
        });
    }

    // ---------------------------------------------------------------- its hands' own meanwhile

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide && recovering(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && recovering(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && recovering(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHitBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (!event.getLevel().isClientSide && recovering(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- coming and going

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Going own = GOING.get(player.getUUID());
            if (own != null) {
                end(player, own, true);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GOING.clear();
        LAST_RECOVERY.clear();
        LAST_STANCE.clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: the one of them going on for that player, or null. */
    @Nullable
    public static FollowUp goingForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        return going == null ? null : going.what;
    }

    /** For tests: {the way that player's DEFENSIVE RECOVERY stands, 1 if it is in it all the way, how long it has been in it or getting into it (ticks)}, or null. */
    @Nullable
    public static int[] modeForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        if (going == null || going.what != FollowUp.DEFENSIVE_RECOVERY) {
            return null;
        }
        long now = player.server.getTickCount();
        return new int[]{going.mode, going.mode != NO_MODE && now >= going.modeAt + MODE_WINDUP ? 1 : 0, going.mode == NO_MODE ? 0 : (int) (now - going.modeAt)};
    }

    /** For tests: what that player's keys ask of its DEFENSIVE RECOVERY, as if its client said so. */
    public static void wantForTests(ServerPlayer player, int mode) {
        step(player, SadStepPayload.MODE, mode);
    }

    /** For tests: that player's last DEFENSIVE RECOVERY ({@link #LAST_RECOVERY}), or null. */
    @Nullable
    public static float[] lastRecoveryForTests(ServerPlayer player) {
        float[] last = LAST_RECOVERY.get(player.getUUID());
        return last == null ? null : last.clone();
    }

    /** For tests: that player's last STABBING STANCE ({@link #LAST_STANCE}), or null. */
    @Nullable
    public static float[] lastStanceForTests(ServerPlayer player) {
        float[] last = LAST_STANCE.get(player.getUUID());
        return last == null ? null : last.clone();
    }

    /** For tests: it begins now, whatever its bar says, if it has its follow-ups and nothing else is going on. */
    public static boolean beginForTests(ServerPlayer player, FollowUp what) {
        if (!FollowUps.unlocked(player) || going(player) || what != FollowUp.DEFENSIVE_RECOVERY && what != FollowUp.STABBING_STANCE) {
            return false;
        }
        begin(player, what);
        return true;
    }

    /** For tests: its time up now. */
    public static boolean expireForTests(ServerPlayer player) {
        Going going = GOING.get(player.getUUID());
        if (going == null) {
            return false;
        }
        end(player, going, true);
        return true;
    }
}
