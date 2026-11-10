package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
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
 * Those met down in THE ABYSS who are not foes (put where OMORI has them by AbyssSpawns), drawn by
 * client/AbyssFigureRenderer in OMORI's own pictures of them:
 * <ul>
 * <li>a skeleton chained to one of LOWER 4's walls: "It is not alive."; AUBREY?'s, a bow on its skull: looked at the first
 * time, "Sniff... Sniff... OMORI..."; then, "It is not alive."; the ones lying on its floor (drawn on the ground itself:
 * only where they are looked at): "It is not alive.";</li>
 * <li>a LITTLE ONE lying on LOWER 4's floor (OMORI's "Lil Basil"): stepped on, it squelches and whimpers, and fades a
 * little; stepped on again and again (nineteen times, as OMORI counts them down), it is gone, sorry;</li>
 * <li>ABBI'S LAIR's dark picnic by the ladder: rested at;</li>
 * <li>ABBI'S EYE, left where she was once she is gone: taken, the CHARM.</li>
 * </ul>
 * (The HITCHHIKER is not down there: a ray of light is, TheAbyss.)
 */
public class AbyssFigure extends Entity {

    public enum Who {
        HITCHHIKER(0.9F, 2.0F), AUBREY(1.6F, 3.0F), BONES(1.6F, 3.0F), LITTLE_ONE(1.3F, 0.5F), PICNIC(1.7F, 1.3F), LYING(1.8F, 0.5F), EYE(0.8F, 0.7F);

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
    /** How much of a LITTLE ONE is left to see (255 all of it .. 0 none). */
    private static final EntityDataAccessor<Integer> OPACITY = SynchedEntityData.defineId(AbyssFigure.class, EntityDataSerializers.INT);

    /** A LITTLE ONE's opacity, step after step on it (OMORI's own count: its common event "Step on Little Basil"). */
    public static final int[] STEPS = {255, 254, 253, 252, 251, 250, 225, 200, 175, 150, 125, 100, 75, 50, 25, 20, 16, 12, 9, 0};
    /** How far in front of its wall a chained skeleton's place is (blocks): its picture hangs back against the wall. */
    public static final double OFF_WALL = 0.3;

    private int steps;
    private boolean sniffs;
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
        builder.define(OPACITY, 255);
    }

    public Who who() {
        Who[] all = Who.values();
        return all[Math.floorMod(entityData.get(WHO), all.length)];
    }

    public void setWho(Who who) {
        entityData.set(WHO, who.ordinal());
        refreshDimensions();
    }

    /** Whether it sniffles the first time it is looked at (AUBREY?'s). */
    public void setSniffs(boolean sniffs) {
        this.sniffs = sniffs;
    }

    /** How much of it is left to see (a LITTLE ONE stepped on: less and less; 0 none .. 1 all). */
    public float opacity() {
        return entityData.get(OPACITY) / 255F;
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
            } else if (who == Who.EYE) {
                take(server);
            } else if (who == Who.AUBREY && sniffs && heard.add(server.getUUID())) {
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

    /** ABBI'S EYE taken (as in OMORI: a wet sound, "You got ABBI'S EYE."): the CHARM is that one's; the eye is gone. */
    private void take(ServerPlayer player) {
        level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("blackspace.se.ft_gross"), SoundSource.PLAYERS, 1, 1);
        if (Charms.get("abbis_eye") != null) {
            CharmUtil.setAndSync(player, CharmUtil.get(player).with("abbis_eye"));
            TheAbyss.got(player, Component.literal(Charms.get("abbis_eye").name()));
        }
        TheAbyss.setEyeTaken(player.server);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        Who who = who();
        if (who == Who.HITCHHIKER) {
            // (Left from before.)
            discard();
            return;
        }
        if (who == Who.EYE && tickCount % 20 == 0 && (TheAbyss.abbi(level().getServer()) != TheAbyss.Abbi.GONE || TheAbyss.eyeTaken(level().getServer()))) {
            discard();
            return;
        }
        if (who != Who.LITTLE_ONE) {
            return;
        }
        // Stepped on: whoever stands on it now that wasn't a moment ago.
        Set<UUID> now = new HashSet<>();
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.1, 0.6, 0.1))) {
            if (TheAbyss.there(player) && player.getY() >= getY() - 0.2) {
                now.add(player.getUUID());
                if (!standing.contains(player.getUUID())) {
                    step();
                    if (isRemoved()) {
                        return;
                    }
                }
            }
        }
        standing.clear();
        standing.addAll(now);
    }

    /** Stepped on once more: OMORI's sounds for it, a little less of it to see; the last time, sorry, and gone. */
    private void step() {
        int left = STEPS[Math.min(steps, STEPS.length - 1)];
        if (left > 24) {
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("abyss.se_little_basil1"), SoundSource.NEUTRAL, 0.2F, 0.6F);
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("blackspace.se.ft_gross"), SoundSource.NEUTRAL, 1, 0.5F);
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("abyss.ft_gloop"), SoundSource.NEUTRAL, 1, 0.5F);
        } else {
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("blackspace.se.ft_gross"), SoundSource.NEUTRAL, 0.5F, 0.5F);
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("abyss.ft_gloop"), SoundSource.NEUTRAL, 0.5F, 0.5F);
        }
        steps = Math.min(steps + 1, STEPS.length - 1);
        entityData.set(OPACITY, STEPS[steps]);
        if (STEPS[steps] == 0) {
            level().playSound(null, getX(), getY(), getZ(), TheAbyss.sound("abyss.se_sorry"), SoundSource.NEUTRAL, 0.9F, 0.5F);
            AbyssSpawns.gone(this);
            discard();
        }
    }

    /** For tests: how many times it has been stepped on. */
    public int stepsForTests() {
        return steps;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setWho(Who.of(tag.getString("Who")));
        sniffs = tag.getBoolean("Sniffs");
        steps = Math.max(0, Math.min(tag.getInt("Steps"), STEPS.length - 1));
        entityData.set(OPACITY, STEPS[steps]);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Who", who().name().toLowerCase(Locale.ROOT));
        tag.putBoolean("Sniffs", sniffs);
        tag.putInt("Steps", steps);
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
