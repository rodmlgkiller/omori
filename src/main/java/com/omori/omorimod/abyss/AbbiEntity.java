package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.headspace.ForestStory;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.skill.SkillEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * ABBI (OMORI's), the wisest of the three great creatures, down at the bottom of THE ABYSS, in OMORI's own picture of
 * her fought (client/AbbiRenderer), her tentacles rising in front of her. Asleep, unseen in the dark of her lair, until
 * someone comes near; then the dark goes, she wakes (se_evil9, her roar) without a word, and fights (her bar over the screen as the fears', a hard fight for one OMORI of level 35: AbyssFoeKind),
 * with four TENTACLES of hers (AbbiTentacle), on her own turns as OMORI's AI picks:
 * <ul>
 * <li>REVIVE TENTACLES ("focuses her HEART"): one beaten rises again (fewer than four up: seven times in ten);</li>
 * <li>ATTACK ORDER ("stretches her tentacles", not alone: a third of the time; animation 188 over each): she and they
 * ANGRY, hitting harder;</li>
 * <li>ATTACK: OMORI's animation 144 over someone, striking on its eleventh frame (got far enough away by then:
 * missed).</li>
 * </ul>
 * Half beaten: "Ngh...". Someone beaten by her: "Goodbye...". Her HEART gone she doesn't die (her tentacles do): she begs
 * whoever beat her for forgiveness (its scene: "abbi_beaten:<her id>", WhiteSpaceSceneScreen), and those who fought her
 * get what she gave in OMORI. Forgiven (TheAbyss.Abbi.SPARED): she stays, thankful, her tentacles across HEADSPACE to
 * give OMORI and its friends her offerings (not yet: the tentacles are to come); talked to, she has forgotten the truth.
 * Not forgiven: she fades away, ABBI'S EYE is left (the CHARM), her lair goes silent, and THE ABYSS is closed (TheAbyss.Abbi
 * .GONE); whoever was there finds itself back at its ENTRANCE, its KEYS gone.
 */
public class AbbiEntity extends OmoriFoe {

    public enum State {
        ASLEEP, WAKING, FIGHT, BEATEN, SPARED, DYING
    }

    public enum Act {
        NONE, ATTACK, REVIVE, ORDER
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_AT = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT_AT = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> ANGRY = SynchedEntityData.defineId(AbbiEntity.class, EntityDataSerializers.BOOLEAN);

    /** Waking (ticks: the dark in her lair going meanwhile); her turns (each so long, give or take); her ATTACK ORDER's while. */
    public static final int WAKE = 60, TURN = 80, TURN_SPREAD = 20, ORDER = 20 * 15, DIE = 70, REVIVE_AT = 20;
    /**
     * Her ATTACK: she shudders a moment (TELL, ticks), then OMORI's animation 144 over whoever she picked, striking on its
     * eleventh frame (ticks from its start); gone this far from where it was (blocks) by either, it missed. Its share of a level 35 OMORI's HEART (OMORI's would be a third: fairer
     * here, where she never waits her turn), ANGRY more.
     */
    public static final int TELL = 16, ATTACK_STRIKE = Math.round(11 * 4 / 3F), ATTACK_LASTS = 26;
    public static final double DODGE = 2.5;
    static final float ATTACK_SHARE = 0.15F, ANGRY_HIT = 1.2F;
    /** How high her eye is over her feet (on her picture: client/AbbiRenderer). */
    public static final double EYE = 4.5;
    /** Where her TENTACLES rise (x, z), in front of her. */
    public static final double[][] SLOTS = {{124.5, 97.5}, {124.5, 105.5}, {130.5, 96.5}, {130.5, 106.5}};
    /** Nobody fighting her this long (ticks): she settles again, whole. */
    private static final int RESET_AFTER = 20 * 10;
    private static final String SPEAKER = "abyss." + OmoriMod.MOD_ID + ".abbi.name";

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable(SPEAKER), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_12);
    /** Those fighting her now; those who hit her or hers (to be given what she gives); those she has said goodbye to. */
    private final Set<UUID> fighters = new HashSet<>(), fought = new HashSet<>(), goodbye = new HashSet<>();
    @Nullable
    private UUID lastHit, decider, attacked;
    private int nobodySince = -1, nextTurn;
    private boolean halfSaid, rewarded;

    public AbbiEntity(EntityType<? extends AbbiEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        bar.setVisible(false);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 400).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0);
        builder.define(STATE_AT, 0);
        builder.define(ACT, 0);
        builder.define(ACT_AT, 0);
        builder.define(AIM, new Vector3f());
        builder.define(ANGRY, false);
    }

    @Override
    public FoeKind foeKind() {
        return AbyssFoeKind.ABBI;
    }

    @Override
    protected void registerGoals() {
        // (She lies where she is; her turns are her own: tick.)
    }

    @Override
    protected void addAttackGoals() {
    }

    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    public boolean givesNothing() {
        // (What she gives, she gives beaten, not dying: beaten().)
        return true;
    }

    // ---------------------------------------------------------------- what she is, for her renderer and her TENTACLES

    /** The world's time (as an int: its differences stay right), what her timings are counted by. */
    private int now() {
        return (int) level().getGameTime();
    }

    public State state() {
        State[] all = State.values();
        return all[Math.floorMod(entityData.get(STATE), all.length)];
    }

    /** Ticks since her state began (the world's time: the same on the server and every client). */
    public int stateTicks() {
        return now() - entityData.get(STATE_AT);
    }

    private void setState(State state) {
        entityData.set(STATE, state.ordinal());
        entityData.set(STATE_AT, now());
    }

    public Act act() {
        Act[] all = Act.values();
        return all[Math.floorMod(entityData.get(ACT), all.length)];
    }

    public int actTicks() {
        return now() - entityData.get(ACT_AT);
    }

    public Vec3 aim() {
        Vector3f v = entityData.get(AIM);
        return new Vec3(v.x(), v.y(), v.z());
    }

    public boolean angry() {
        return entityData.get(ANGRY);
    }

    private void act(Act act, Vec3 aim) {
        entityData.set(ACT, act.ordinal());
        entityData.set(ACT_AT, now());
        entityData.set(AIM, new Vector3f((float) aim.x, (float) aim.y, (float) aim.z));
    }

    /** Whether she is fighting (waking or awake). */
    public boolean fighting() {
        State s = state();
        return s == State.WAKING || s == State.FIGHT;
    }

    // ---------------------------------------------------------------- her lair

    /** Whether (that point) is in her lair. */
    public static boolean inLair(Vec3 p) {
        int fy = AbyssLayout.Floor.FINAL.y;
        return p.x >= AbyssLayout.LAIR_X0 && p.x <= AbyssLayout.LAIR_X1 + 1 && p.z >= AbyssLayout.LAIR_Z0 && p.z <= AbyssLayout.LAIR_Z1 + 1
                && p.y >= fy && p.y <= fy + AbyssLayout.LAIR_TALL;
    }

    /** Whether that one could fight her (in her lair near enough, alive, playing). */
    private static boolean canFight(Player player) {
        return TheAbyss.there(player) && !player.isCreative() && inLair(player.position()) && player.getX() >= AbyssLayout.ABBI_WAKES_AT - 24;
    }

    /** One of OMORI's animations (client/SkillAnimations' "something:" ones) played over {@code on}, for whoever sees it. */
    static void animate(Entity from, Entity on, int animation) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(from.getId(), on.getId(), "something:" + animation, 0));
    }

    /** A hit's shake of the screen (OMORI's "doShake"), for whoever was hit. */
    static void shake(Entity hit) {
        if (hit instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
        }
    }

    private List<ServerPlayer> near() {
        List<ServerPlayer> out = new ArrayList<>();
        for (Player p : level().getEntitiesOfClass(Player.class, new AABB(AbyssLayout.LAIR_X0, AbyssLayout.Floor.FINAL.y, AbyssLayout.LAIR_Z0,
                AbyssLayout.LAIR_X1 + 1, AbyssLayout.Floor.FINAL.y + AbyssLayout.LAIR_TALL, AbyssLayout.LAIR_Z1 + 1))) {
            if (p instanceof ServerPlayer sp && canFight(sp)) {
                out.add(sp);
            }
        }
        return out;
    }

    /** Whom one of hers goes for (the nearest of those fighting her to {@code from}), or null. */
    @Nullable
    ServerPlayer targetFor(Vec3 from) {
        ServerPlayer best = null;
        double far = Double.MAX_VALUE;
        for (ServerPlayer p : near()) {
            if (OmoriDefeat.active(p)) {
                continue;
            }
            double d = p.position().distanceToSqr(from);
            if (d < far) {
                far = d;
                best = p;
            }
        }
        return best;
    }

    /** Someone hit her or hers, or was hit by them: in the fight. */
    void hit(ServerPlayer player) {
        fighters.add(player.getUUID());
        fought.add(player.getUUID());
    }

    List<AbbiTentacle> tentacles() {
        return level().getEntitiesOfClass(AbbiTentacle.class, getBoundingBox().inflate(30, 8, 30),
                t -> t.isAlive() && getUUID().equals(t.owner()));
    }

    // ---------------------------------------------------------------- her turns

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide) {
            return;
        }
        ServerLevel level = (ServerLevel) level();
        TheAbyss.Abbi fate = TheAbyss.abbi(level.getServer());
        if (fate == TheAbyss.Abbi.GONE && state() != State.DYING) {
            discard();
            return;
        }
        if (fate == TheAbyss.Abbi.SPARED && state() != State.SPARED) {
            setState(State.SPARED);
        }
        switch (state()) {
            case ASLEEP -> {
                if (tickCount % 10 == 0 && near().stream().anyMatch(p -> p.getX() >= AbyssLayout.ABBI_WAKES_AT)) {
                    wake();
                }
            }
            case WAKING -> {
                if (stateTicks() >= WAKE / 2 && tentacles().size() < SLOTS.length) {
                    // Her roar (OMORI's BA_roar, low), her TENTACLES up. (Each slot once: raise skips one already up.)
                    if (tentacles().isEmpty()) {
                        level.playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("abyss.ba_roar"), SoundSource.HOSTILE, 1.6F, 0.5F);
                    }
                    for (int i = 0; i < SLOTS.length; i++) {
                        raise(i);
                    }
                }
                if (stateTicks() >= WAKE) {
                    setState(State.FIGHT);
                    nextTurn = tickCount + 30;
                }
            }
            case FIGHT -> fight(level);
            case BEATEN -> {
                ServerPlayer who = decider == null ? null : level.getServer().getPlayerList().getPlayer(decider);
                if (who == null || who.level() != level || ForestStory.playing(who) == null && stateTicks() > 40) {
                    // (Whoever was to say left, or closed it without a word: whoever comes near says.)
                    decider = null;
                    for (ServerPlayer p : near()) {
                        if (p.distanceToSqr(this) < 20 * 20 && ForestStory.playing(p) == null) {
                            ask(p);
                            break;
                        }
                    }
                }
            }
            case DYING -> {
                if (stateTicks() % 4 == 0) {
                    level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2.5, getZ(), 18, 3, 2, 3, 0.02);
                }
                if (stateTicks() >= DIE) {
                    gone(level);
                }
            }
            default -> {
            }
        }
        boolean shown = fighting();
        bar.setVisible(shown);
        if (shown) {
            bar.setProgress(Math.max(0, Math.min(1, (getHealth() - 1) / Math.max(1, getMaxHealth() - 1))));
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                boolean close = p.level() == level && p.distanceToSqr(this) < 48 * 48;
                if (close && !bar.getPlayers().contains(p)) {
                    bar.addPlayer(p);
                } else if (!close && bar.getPlayers().contains(p)) {
                    bar.removePlayer(p);
                }
            }
        } else if (!bar.getPlayers().isEmpty()) {
            bar.removeAllPlayers();
        }
    }

    private void wake() {
        setState(State.WAKING);
        fighters.clear();
        goodbye.clear();
        halfSaid = false;
        for (ServerPlayer p : near()) {
            fighters.add(p.getUUID());
        }
        // (OMORI's: se_evil9, low, as the dark goes.)
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("abyss.se_evil9"), SoundSource.HOSTILE, 1.6F, 0.5F);
    }

    /** One of her TENTACLES up out of the ground at that slot (one already there: not again). */
    private void raise(int slot) {
        for (AbbiTentacle t : tentacles()) {
            if (t.slot() == slot) {
                return;
            }
        }
        AbbiTentacle t = AbyssEntities.TENTACLE.get().create(level());
        if (t == null) {
            return;
        }
        t.moveTo(SLOTS[slot][0], AbyssLayout.Floor.FINAL.y + 1, SLOTS[slot][1], 90, 0);
        t.setOmoriLevel(omoriLevel());
        t.setSlot(slot, getUUID());
        if (angry()) {
            t.setAngry(true);
        }
        level().addFreshEntity(t);
        ((ServerLevel) level()).sendParticles(ParticleTypes.SQUID_INK, t.getX(), t.getY() + 0.2, t.getZ(), 30, 0.6, 0.1, 0.6, 0.05);
        level().playSound(null, t.getX(), t.getY(), t.getZ(), TheAbyss.sound("something.se.ba_something_engulf"), SoundSource.HOSTILE, 0.8F, 0.7F);
    }

    private void fight(ServerLevel level) {
        List<ServerPlayer> there = near();
        for (ServerPlayer p : there) {
            fighters.add(p.getUUID());
        }
        // Nobody left to fight (gone, beaten): after a while she settles, whole again.
        if (there.isEmpty() || there.stream().allMatch(OmoriDefeat::active)) {
            if (nobodySince < 0) {
                nobodySince = tickCount;
            } else if (tickCount - nobodySince > RESET_AFTER) {
                settle();
                return;
            }
        } else {
            nobodySince = -1;
        }
        // Whoever she beat: "Goodbye..."
        for (UUID id : fighters) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && OmoriDefeat.active(p) && goodbye.add(id)) {
                say(p, "goodbye");
            }
        }
        if (!halfSaid && getHealth() <= getMaxHealth() / 2) {
            halfSaid = true;
            for (ServerPlayer p : there) {
                say(p, "ngh");
            }
        }
        if (angry() && tickCount - lastOrder > ORDER) {
            calm();
        }
        // What she does, as she does it.
        int t = actTicks();
        switch (act()) {
            case ATTACK -> {
                if (t == TELL) {
                    showAttack(level);
                } else if (t == TELL + ATTACK_STRIKE) {
                    strike(level);
                }
                if (t > TELL + ATTACK_LASTS) {
                    act(Act.NONE, aim());
                }
            }
            case REVIVE -> {
                if (t == REVIVE_AT) {
                    for (int i = 0; i < SLOTS.length; i++) {
                        int slot = i;
                        if (tentacles().stream().noneMatch(x -> x.slot() == slot)) {
                            raise(slot);
                            break;
                        }
                    }
                }
                if (t > REVIVE_AT + 10) {
                    act(Act.NONE, aim());
                }
            }
            case ORDER -> {
                if (t > 30) {
                    act(Act.NONE, aim());
                }
            }
            default -> {
            }
        }
        if (tickCount >= nextTurn && act() == Act.NONE) {
            nextTurn = tickCount + TURN + random.nextInt(TURN_SPREAD);
            turn(there);
        }
    }

    private int lastOrder = -100000;

    /** Her turn, as OMORI's AI tries them: REVIVE TENTACLES (not all up), ATTACK ORDER (not alone), ATTACK. */
    private void turn(List<ServerPlayer> there) {
        List<AbbiTentacle> mine = tentacles();
        if (mine.size() < SLOTS.length && random.nextFloat() < 0.7F) {
            act(Act.REVIVE, position());
            level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.ba_repair"), SoundSource.HOSTILE, 1, 0.6F);
            return;
        }
        if (!mine.isEmpty() && !angry() && random.nextFloat() < 0.35F) {
            order(mine);
            return;
        }
        List<ServerPlayer> up = there.stream().filter(p -> !OmoriDefeat.active(p)).toList();
        if (up.isEmpty()) {
            return;
        }
        ServerPlayer target = up.get(random.nextInt(up.size()));
        act(Act.ATTACK, target.position());
        attacked = target.getUUID();
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    /** Whom her ATTACK is on, if still where it was (else it missed), or null. */
    @Nullable
    private ServerPlayer attackedStill(ServerLevel level) {
        ServerPlayer target = attacked == null ? null : level.getServer().getPlayerList().getPlayer(attacked);
        if (target == null || target.level() != level || !TheAbyss.there(target) || target.isCreative()) {
            return null;
        }
        Vec3 at = aim();
        double dx = target.getX() - at.x, dz = target.getZ() - at.z;
        return dx * dx + dz * dz <= DODGE * DODGE ? target : null;
    }

    /** Her ATTACK after her shudder: OMORI's animation 144 over whoever she picked (got away already: a swish, missed). */
    private void showAttack(ServerLevel level) {
        ServerPlayer target = attackedStill(level);
        if (target == null) {
            level.playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("blackspace.se.gen_swish"), SoundSource.HOSTILE, 1, 0.7F);
            return;
        }
        animate(this, target, 144);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 1);
    }

    /** Her ATTACK ORDER (OMORI's animation 188 over each of her TENTACLES): she and they ANGRY a while, hitting harder. */
    private void order(List<AbbiTentacle> mine) {
        act(Act.ORDER, position());
        entityData.set(ANGRY, true);
        lastOrder = tickCount;
        EmotionUtil.setAndSync(this, Emotion.ANGRY);
        for (AbbiTentacle t : mine) {
            t.setAngry(true);
            animate(this, t, 188);
        }
        level().playSound(null, getX(), getY() + 3, getZ(), com.omori.omorimod.sound.ModSounds.EMOTION_ANGRY_2.get(), SoundSource.HOSTILE, 1.2F, 1);
        level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_scare6"), SoundSource.HOSTILE, 1.0F, 1);
    }

    /** Her ATTACK lands (its eleventh frame): on whoever she picked, unless it got away from where it was. */
    private void strike(ServerLevel level) {
        ServerPlayer target = attackedStill(level);
        if (target == null) {
            return;
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), TheAbyss.sound("something.se.se_bs_airbeam"), SoundSource.HOSTILE, 1.2F, 1);
        if (target.hurt(damageSources().mobAttack(this), damageTo(target, ATTACK_SHARE * (angry() ? ANGRY_HIT : 1)))) {
            hit(target);
            shake(target);
        }
    }

    private void calm() {
        entityData.set(ANGRY, false);
        EmotionUtil.setAndSync(this, Emotion.NEUTRAL);
        for (AbbiTentacle t : tentacles()) {
            t.setAngry(false);
        }
    }

    /** Nobody to fight: whole again, asleep, her TENTACLES gone back down. */
    private void settle() {
        for (AbbiTentacle t : tentacles()) {
            t.discard();
        }
        calm();
        setHealth(getMaxHealth());
        setState(State.ASLEEP);
        act(Act.NONE, position());
        fighters.clear();
        nobodySince = -1;
    }

    // ---------------------------------------------------------------- beaten

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (state() != State.FIGHT || source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            lastHit = player.getUUID();
            hit(player);
        }
        if (getHealth() <= 1 && state() == State.FIGHT) {
            beaten();
        }
        return hurt;
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(state() == State.DYING ? health : Math.max(1, health));
    }

    /** Her HEART gone: her tentacles sink, she begs; those who fought her get what she gave. */
    private void beaten() {
        ServerLevel level = (ServerLevel) level();
        setState(State.BEATEN);
        act(Act.NONE, position());
        calm();
        for (AbbiTentacle t : tentacles()) {
            t.kill();
        }
        level.playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("something.se.se_bs_creature"), SoundSource.HOSTILE, 1.2F, 0.8F);
        if (!rewarded) {
            rewarded = true;
            for (UUID id : fought.isEmpty() ? fighters : fought) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null) {
                    continue;
                }
                if (JuiceUtil.isOmori(p)) {
                    int[] gives = foeKind().gives(EmotionUtil.get(this), omoriLevel());
                    OmoriExp.addAndSync(p, gives[0]);
                    ClamsUtil.add(p, gives[1]);
                } else {
                    p.giveExperiencePoints(1395);
                }
            }
        }
        ServerPlayer who = lastHit == null ? null : level.getServer().getPlayerList().getPlayer(lastHit);
        if (who == null || !inLair(who.position())) {
            List<ServerPlayer> there = near();
            who = there.isEmpty() ? null : there.get(0);
        }
        if (who != null) {
            ask(who);
        }
    }

    /** That one is to say: her scene (she begs; forgive her or not). */
    private void ask(ServerPlayer player) {
        decider = player.getUUID();
        entityData.set(STATE_AT, now());
        ForestStory.beat(player, BEAT + getId());
    }

    public static final String BEAT = "abbi_beaten:";

    /** What that one said, in her scene: forgiven, or not. */
    public void decide(ServerPlayer player, boolean forgive) {
        if (state() != State.BEATEN || decider != null && !decider.equals(player.getUUID())) {
            return;
        }
        if (forgive) {
            TheAbyss.setAbbi(player.server, TheAbyss.Abbi.SPARED);
            setState(State.SPARED);
            setHealth(getMaxHealth());
        } else {
            decider = player.getUUID();
            setState(State.DYING);
            level().playSound(null, getX(), getY() + 3, getZ(), TheAbyss.sound("blackspace.se.se_bs_glitchyoop"), SoundSource.HOSTILE, 1.2F, 0.6F);
        }
    }

    /** Faded away: gone for good, ABBI'S EYE left to whoever did not forgive her; everyone in her lair back at the ENTRANCE. */
    private void gone(ServerLevel level) {
        TheAbyss.setAbbi(level.getServer(), TheAbyss.Abbi.GONE);
        ServerPlayer who = decider == null ? null : level.getServer().getPlayerList().getPlayer(decider);
        List<ServerPlayer> back = new ArrayList<>(level.getEntitiesOfClass(ServerPlayer.class, new AABB(AbyssLayout.LAIR_X0 - 2, AbyssLayout.Floor.FINAL.y - 4,
                AbyssLayout.LAIR_Z0 - 2, AbyssLayout.LAIR_X1 + 2, AbyssLayout.Floor.LOWER_4.y, AbyssLayout.LAIR_Z1 + 2)));
        if (who != null && Charms.get("abbis_eye") != null) {
            CharmUtil.setAndSync(who, CharmUtil.get(who).with("abbis_eye"));
        }
        for (ServerPlayer p : back) {
            TheAbyss.blackout(p, TheAbyss.BLACK_IN, TheAbyss.BLACK_HOLD, TheAbyss.BLACK_OUT);
            SkillEffects.later(TheAbyss.BLACK_IN, () -> {
                if (!p.isRemoved() && TheAbyss.isIn(p.level())) {
                    p.teleportTo(level, AbyssLayout.ARRIVE_X, AbyssLayout.Floor.ENTRANCE.y + 1, AbyssLayout.ARRIVE_Z, AbyssLayout.ARRIVE_YAW, 0);
                    if (p == who) {
                        TheAbyss.got(p, Component.literal(Charms.get("abbis_eye").name()));
                    }
                }
            });
        }
        discard();
    }

    /** Forgiven: what she says, talked to. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && state() == State.SPARED && player instanceof ServerPlayer sp) {
            say(sp, "truth");
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    private static void say(ServerPlayer player, String line) {
        OmoriMessages.show(player, Component.translatable(SPEAKER), Component.translatable("abyss." + OmoriMod.MOD_ID + ".abbi." + line));
    }

    // ---------------------------------------------------------------- the rest

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("State", state() == State.BEATEN ? "BEATEN" : state() == State.SPARED ? "SPARED" : "ASLEEP");
        tag.putBoolean("Rewarded", rewarded);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        State s = switch (tag.getString("State")) {
            case "BEATEN" -> State.BEATEN;
            case "SPARED" -> State.SPARED;
            default -> State.ASLEEP;
        };
        entityData.set(STATE, s.ordinal());
        rewarded = tag.getBoolean("Rewarded");
    }

    /** For tests: her HEART down to that share at once (as if hit), and her turns sooner. */
    public void hurtForTests(float leftShare) {
        setHealth(Math.max(1, getMaxHealth() * leftShare));
        if (getHealth() <= 1 && state() == State.FIGHT) {
            beaten();
        }
    }

    public void turnNowForTests() {
        nextTurn = tickCount;
    }

    /** For tests: that act of hers now, at that (her ATTACK: where the ground goes dark); her turns held off meanwhile. */
    public void actForTests(Act act, Vec3 at) {
        nextTurn = tickCount + 20 * 60;
        if (act == Act.ORDER) {
            order(tentacles());
            return;
        }
        if (act == Act.ATTACK) {
            ServerPlayer target = targetFor(at);
            if (target != null) {
                attacked = target.getUUID();
            }
        }
        act(act, at);
    }

    /** For tests: her turns held off (or let go again). */
    public void holdTurnsForTests(boolean hold) {
        nextTurn = hold ? tickCount + 20 * 60 * 10 : tickCount + 20;
    }

    /** For tests: whether her bar is over that one's screen. */
    public boolean barShownForTests(ServerPlayer player) {
        return bar.isVisible() && bar.getPlayers().contains(player);
    }
}
