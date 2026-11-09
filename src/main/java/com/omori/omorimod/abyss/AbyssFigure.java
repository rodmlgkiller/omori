package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestStory;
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
 * client/AbyssFigureRenderer:
 * <ul>
 * <li>the HITCHHIKER: talked to, he offers to take OMORI back up (its scene "abyss_hitchhiker": yes, TheAbyss.up);</li>
 * <li>AUBREY?: bones with a pink bow, lying in a corridor of LOWER 4: "Sniff... Sniff... Omori...";</li>
 * <li>bones hanging on LOWER 4's walls (the friends of loops before), saying nothing;</li>
 * <li>a LITTLE ONE lying on the floor: stepped on, it moans; stepped on again and again, it fades away, saying "Help Me"
 * in its broken voice.</li>
 * </ul>
 */
public class AbyssFigure extends Entity {

    public enum Who {
        HITCHHIKER(0.9F, 2.0F), AUBREY(1.4F, 0.6F), BONES(1.0F, 1.7F), LITTLE_ONE(0.9F, 0.35F), PICNIC(2.2F, 0.6F);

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
    /** A LITTLE ONE fading away since (its tickCount), or -1. */
    private static final EntityDataAccessor<Integer> FADING = SynchedEntityData.defineId(AbyssFigure.class, EntityDataSerializers.INT);

    /** Stepped on this many times, a LITTLE ONE fades away; its fading this long (ticks). */
    public static final int STEPS = 5, FADE = 40;
    public static final String HITCHHIKER_BEAT = "abyss_hitchhiker";

    private int steps;
    private final Set<UUID> standing = new HashSet<>();

    public AbyssFigure(EntityType<? extends AbyssFigure> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WHO, 0);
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
        if (who == Who.BONES || who == Who.LITTLE_ONE) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            if (who == Who.HITCHHIKER) {
                if (ForestStory.playing(server) == null) {
                    ForestStory.beat(server, HITCHHIKER_BEAT);
                }
            } else if (who == Who.PICNIC) {
                rest(server);
            } else {
                OmoriMessages.show(server, Component.translatable("abyss." + OmoriMod.MOD_ID + ".aubrey.name"),
                        Component.translatable("abyss." + OmoriMod.MOD_ID + ".aubrey.0"));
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
        if (level().isClientSide || who() != Who.LITTLE_ONE) {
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
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Who", who().name().toLowerCase(Locale.ROOT));
    }

    @Override
    public boolean isPickable() {
        return who() == Who.HITCHHIKER || who() == Who.AUBREY || who() == Who.PICNIC;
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
