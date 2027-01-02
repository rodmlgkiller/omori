package com.omori.omorimod.headspace;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * STRANGER in the flesh, on the RECITAL STAGE (ChurchStranger): a player of the server's own with nobody behind it (as
 * testplayer/TestPlayer), BASIL's body with the user's skin (client: textures/entity/stranger_skin.png, his face in the
 * player list too), named STRANGER, the GARDEN SHEARS in its left hand (item/GardenShearsItem). STRESSED OUT, and nothing
 * makes it feel anything else (emotion/EmotionUtil#canFeel). It stands there, unhurt, until its fight begins
 * (stranger/StrangerFight); nothing pushes it.
 */
public final class StrangerPlayer extends TestPlayer implements FoeRules.Ruled {

    public static final String NAME = "STRANGER";
    public static final UUID ID = UUID.nameUUIDFromBytes((OmoriMod.MOD_ID + ":stranger").getBytes(StandardCharsets.UTF_8));

    /** Whether it fights now (stranger/StrangerFight). */
    private boolean fights;

    private StrangerPlayer(ServerLevel level, Vec3 at, float yaw) {
        super(level, new GameProfile(ID, NAME), 0, at, yaw, TestPlayers.HP, false);
        setInvulnerable(true);
    }

    public static boolean is(UUID id) {
        return ID.equals(id);
    }

    /** STRANGER standing there, turned that way (among the server's players: every client told). */
    static StrangerPlayer stand(ServerLevel level, Vec3 at, float yaw) {
        StrangerPlayer stranger = new StrangerPlayer(level, at, yaw);
        // (Before it is anywhere: whoever sees it is told then.)
        stranger.setData(ModAttachments.EMOTION, Emotion.STRESSED_OUT);
        stranger.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.GARDEN_SHEARS.get()));
        // (In its left hand, the user's: it is left handed.)
        stranger.setMainArm(HumanoidArm.LEFT);
        TestPlayers.join(stranger);
        return stranger;
    }

    public boolean fights() {
        return fights;
    }

    /** The settings of enemies changed: its HEART and speed as they say from now on. */
    @Override
    public void rulesChanged() {
        com.omori.omorimod.stranger.StrangerFight.rulesChanged(this);
    }

    /** Its fight on or off: on, it is hurt and attacked as a player, and hurts. */
    public void fights(boolean on) {
        fights = on;
        setInvulnerable(!on);
        if (!on) {
            zza = xxa = 0;
            setSprinting(false);
        }
    }

    @Override
    public void tick() {
        if (fights) {
            com.omori.omorimod.stranger.StrangerFight.think(this);
        }
        super.tick();
        // (Not fed up to heal by itself, as a player fed is.)
        getFoodData().setFoodLevel(17);
        getFoodData().setSaturation(0);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // (Its shears turn hits aside, and a blow of OMORI's knife as it is down starts their clash: StrangerDuel.)
        return fights && !com.omori.omorimod.stranger.StrangerFight.turnedAside(this, source) && super.hurt(source, amount);
    }

    /** Whatever a hit on it came to in the end, its first phase's never takes it under its floor (StrangerFight#floor). */
    @Override
    protected void actuallyHurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        float floor = com.omori.omorimod.stranger.StrangerFight.floor(this);
        super.actuallyHurt(source, amount);
        if (getHealth() < floor && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(floor);
        }
    }

    /** No fall hurts it (out of its egg it jumps about whatever ground there is). */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean isAttackable() {
        return fights;
    }

    @Override
    public boolean canHarmPlayer(Player other) {
        return fights;
    }
}
