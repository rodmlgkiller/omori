package com.omori.omorimod.deepwell;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.message.OmoriMessages;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * One of the DEEPER WELL's residents (OMORI's: the creatures who know the truth, whose names are all of nothing; ABSENT
 * and the others), standing in the DEEP WELL by one of its sites (DeepWellSites.homes), drawn as OMORI draws them
 * (client/DeeperWellResidentRenderer: their own row of OMORI's sheets, stepping where they stand). Talked to by OMORI,
 * each says what it says in OMORI (the second time, if it has a second thing to say, that); anyone else only hears it
 * mumble, as OMORI's party did.
 */
public class DeeperWellResident extends Entity {

    /**
     * Who (OmoriSource's DEEPER WELL maps 495, 210, 212 and their lines in new_npcs.yaml): its sheet (textures/blackspace/
     * characters), its character on it, its row there (0 down, 1 left, 2 right, 3 up: each row a creature of its own), its
     * frames' size, its lines, how big it stands (blocks: the drawing in its frame).
     */
    public enum Who {
        BLANK("dw_npc_19", 2, 1, 32, 96, 2, 1.6F, 2.6F),
        EMPTY("dw_npc_8", 7, 3, 32, 32, 2, 1.4F, 1.6F),
        NULL("dw_npc_19", 3, 2, 32, 96, 1, 1.6F, 3.2F),
        PARVENU("dw_npc_19", 2, 2, 32, 96, 2, 1.6F, 3.2F),
        ABSENT("dw_npc_19", 3, 1, 32, 96, 1, 1.4F, 5.6F),
        MINUS("dw_npc_8", 7, 0, 32, 32, 1, 1.6F, 1.2F),
        DECAY("dw_npc_19", 4, 0, 32, 96, 1, 1.6F, 5.2F),
        AUGHT("dw_npc_19", 3, 0, 32, 96, 1, 1.6F, 2.4F),
        CIPHER("dw_manonfire", 6, 2, 32, 64, 1, 1.6F, 3.0F),
        HOLLOW("dw_npc_19", 3, 3, 32, 96, 1, 1.6F, 5.2F),
        MUTE("dw_npc_19", 2, 3, 32, 96, 1, 1.6F, 5.2F),
        VOID("dw_npc_8", 7, 2, 32, 32, 1, 1.4F, 1.2F);

        public final String sheet;
        public final int character, row, frameW, frameH, lines;
        public final float wide, tall;

        Who(String sheet, int character, int row, int frameW, int frameH, int lines, float wide, float tall) {
            this.sheet = sheet;
            this.character = character;
            this.row = row;
            this.frameW = frameW;
            this.frameH = frameH;
            this.lines = lines;
            this.wide = wide;
            this.tall = tall;
        }

        public String key() {
            return "deepwell." + OmoriMod.MOD_ID + ".resident." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(DeeperWellResident.class, EntityDataSerializers.INT);

    public DeeperWellResident(EntityType<? extends DeeperWellResident> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(WHO, 0);
    }

    public Who who() {
        Who[] all = Who.values();
        return all[Math.floorMod(entityData.get(WHO), all.length)];
    }

    public void setWho(Who who) {
        entityData.set(WHO, who.ordinal());
        refreshDimensions();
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
        if (player instanceof ServerPlayer server) {
            talk(server);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** What it says to that player (OMORI: its line, the next one the next time; anyone else: mumbling). */
    void talk(ServerPlayer player) {
        Who who = who();
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            OmoriMessages.show(player, Component.translatable("deepwell." + OmoriMod.MOD_ID + ".resident.mumbles"));
            return;
        }
        CompoundTag heard = player.getPersistentData().getCompound(HEARD);
        int times = heard.getInt(who.name());
        heard.putInt(who.name(), times + 1);
        player.getPersistentData().put(HEARD, heard);
        OmoriMessages.show(player, Component.translatable(who.key() + ".name"),
                Component.translatable(who.key() + "." + Math.min(times, who.lines - 1)));
    }

    /** How many times each player has talked to each of them (its persistent data). */
    private static final String HEARD = OmoriMod.MOD_ID + ":deeper_well_heard";

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        Who[] all = Who.values();
        for (Who who : all) {
            if (who.name().equals(tag.getString("Who"))) {
                setWho(who);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("Who", who().name());
    }

    @Override
    public boolean isPickable() {
        return true;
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
