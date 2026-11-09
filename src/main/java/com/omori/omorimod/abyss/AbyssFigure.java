package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.message.OmoriMessages;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Those met down in THE ABYSS who are not foes (AbyssLayout's figures, put there by AbyssSpawns), drawn by
 * client/AbyssFigureRenderer in OMORI's own pictures of them:
 * <ul>
 * <li>AUBREY?: her head with its pink bow over her bones, in a corridor of LOWER 4: looked at the first time, "Sniff...
 * Sniff... OMORI..."; then, "It is not alive.";</li>
 * <li>heads hanging on LOWER 4's walls (the friends of loops before: AUBREY's, KEL's, HERO's, BASIL's, one more; VARIANT
 * says whose): "It is not alive.";</li>
 * <li>a LITTLE ONE lying on the floor: stepped on, it moans; stepped on again and again, it fades away, saying "Help Me"
 * in its broken voice;</li>
 * <li>ABBI'S LAIR's dark picnic by the ladder: rested at.</li>
 * </ul>
 * (The HITCHHIKER is no longer down there: a ray of light is, TheAbyss. One left from before goes.)
 */
public class AbyssFigure extends Entity {

    public enum Who {
        HITCHHIKER(0.9F, 2.0F), AUBREY(0.9F, 1.9F), BONES(1.0F, 3.0F), LITTLE_ONE(0.9F, 0.5F), PICNIC(1.4F, 1.0F);

        public final float wide, tall;

        Who(float wide, float tall) {
            this.wide = wide;
            this.tall = tall;
        }

        public static Who of(String id) {
            for (Who who : values()) {
                if (who.name().equalsIgnoreCase(id)) {
                    return who;
                }
            }
            return BONES;
        }
    }

    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(AbyssFigure.class, EntityDataSerializers.INT);
    /** Whose head it is (BONES: 0 AUBREY's .. 4). */
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(AbyssFigure.class, EntityDataSerializers.INT);
    /** A LITTLE ONE fading away since (its tickCount), or -1. */
    private static final EntityDataAccessor<Integer> FADING = SynchedEntityData.defineId(AbyssFigure.class, EntityDataSerializers.INT);

    /** Stepped on this many times, a LITTLE ONE fades away; its fading this long (ticks). */
    public static final int STEPS = 5, FADE = 40;
    /** How many heads there are to hang. */
    public static final int HEADS = 5;

    private int steps;
    private final Set<UUID> standing = new HashSet<>();
    /** Those AUBREY? has sniffled to already. */
    private final Set<UUID> heard = new HashSet<>();

    public AbyssFigure(EntityType<? extends AbyssFigure> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WHO, 0);
        builder.define(VARIANT, 0);
        builder.define(FADING, -1);
    }

    public Who who() {
        Who[] all = Who.values();
        return all[Math.floorMod(entityData.get(WHO), all.length)];
    }

    public void setWho(Who who) {
        entityData.set(WHO, who.ordinal());
        refreshDimensions();
    }

    public int variant() {
        return Math.floorMod(entityData.get(VARIANT), HEADS);
    }

    public void setVariant(int variant) {
        entityData.set(VARIANT, variant);
    }

    /** One of AbyssLayout's figures' ids ("bones:2": whose head too) made into this. */
    public void setFrom(String id) {
        int colon = id.indexOf(':');
        setWho(Who.of(colon < 0 ? id : id.substring(0, colon)));
        setVariant(colon < 0 ? 0 : Integer.parseInt(id.substring(colon + 1)));
    }

    /** How far through fading away it is (0 not at all .. 1 gone). */
    public float fading(float partial) {
        int since = entityData.get(FADING);
        return since < 0 ? 0 : Math.min(1, (tickCount - since + partial) / FADE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (WHO.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        Who who = who();
        return EntityDimensions.fixed(who.wide, who.tall);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        Who who = who();
        if (who == Who.LITTLE_ONE || who == Who.HITCHHIKER) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            if (who == Who.PICNIC) {
                rest(server);
            } else if (who == Who.AUBREY && heard.add(server.getUUID())) {
                OmoriMessages.show(server, Component.translatable("abyss." + OmoriMod.MOD_ID + ".aubrey.name"),
                        Component.translatable("abyss." + OmoriMod.MOD_ID + ".aubrey.0"));
            } else {
                OmoriMessages.show(server, Component.translatable("abyss." + OmoriMod.MOD_ID + ".not_alive"));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /**
     * ABBI'S LAIR's picnic (a dark one, by the ladder): rested at, OMORI's HEART and JUICE are whole again and it comes back
     * here if it falls (as saving there does in OMORI).
     */
    private void rest(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        if (com.omori.omorimod.juice.JuiceUtil.isOmori(player)) {
            var juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            com.omori.omorimod.juice.JuiceUtil.setCurrentAndSync(player, juice.max());
        }
        player.setRespawnPosition(level().dimension(), blockPosition().east(2), 90, true, false);
        level().playSound(null, getX(), getY(), getZ(), com.omori.omorimod.sound.ModSounds.PICNIC.get(), SoundSource.PLAYERS, 1, 0.8F);
        OmoriMessages.show(player, Component.translatable("abyss." + OmoriMod.MOD_ID + ".picnic"));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        // (Left from before: the HITCHHIKER, or one known by its place the old way.)
        if (who() == Who.HITCHHIKER || getTags().stream().anyMatch(t -> t.startsWith(OmoriMod.MOD_ID + "_abyss:figure_"))) {
            discard();
            return;
        }
        if (who() != Who.LITTLE_ONE) {
            return;
        }
        int fading = entityData.get(FADING);
        if (fading >= 0) {
            if (tickCount - fading >= FADE) {
                AbyssSpawns.gone(this);
                discard();
            }
            return;
        }
        // Stepped on: whoever stands on it now that wasn't a moment ago.
        Set<UUID> now = new HashSet<>();
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.15, 0.6, 0.15))) {
            if (TheAbyss.there(player) && player.getY() >= getY() - 0.2) {
                now.add(player.getUUID());
                if (!standing.contains(player.getUUID())) {
                    step(player);
                }
            }
        }
        standing.clear();
        standing.addAll(now);
    }

    private void step(Player player) {
        steps++;
        if (steps < STEPS) {
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("blackspace.se.se_bs_weird_cat"), SoundSource.NEUTRAL, 0.9F,
                    0.55F + steps * 0.04F);
            return;
        }
        entityData.set(FADING, tickCount);
        level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("blackspace.se.se_bs_little_scream"), SoundSource.NEUTRAL, 1, 0.45F);
        if (player instanceof ServerPlayer server) {
            OmoriMessages.show(server, Component.translatable("abyss." + OmoriMod.MOD_ID + ".little_one.help"));
        }
    }

    /** For tests: how many times it has been stepped on. */
    public int stepsForTests() {
        return steps;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setWho(Who.of(tag.getString("Who")));
        setVariant(tag.getInt("Variant"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Who", who().name().toLowerCase(Locale.ROOT));
        tag.putInt("Variant", variant());
    }

    @Override
    public boolean isPickable() {
        return who() != Who.LITTLE_ONE && who() != Who.HITCHHIKER;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }
}
