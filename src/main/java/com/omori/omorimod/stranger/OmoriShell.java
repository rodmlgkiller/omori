package com.omori.omorimod.stranger;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * OMORI out of its player, at the end of STRANGER's last stand (stranger/StrangerLastStand; the user, 2026-12-31: "omori
 * ahora con un avatar independiente de jugador pero con su skin, estando agujereado en su avatar por muchas partes y
 * dañado gravemente [...] teniendo el cuchillo que tubiera el jugado en la mano"): a player of the server's own with
 * nobody behind it (as testplayer/TestPlayer), that player's skin as its OMORI looked (their avatar), holed through and
 * through (client: AvatarSkins#holed), their knife in its hand. Nothing hurts it, nothing pushes it, it is in no list of
 * players and has no name over it; where it is and what it does is the last stand's, tick by tick.
 */
public final class OmoriShell extends TestPlayer {

    public static final String NAME = "OMORI";
    /** Any of them: the same first half (how one is told). */
    public static final UUID ID = UUID.nameUUIDFromBytes((OmoriMod.MOD_ID + ":omori_shell").getBytes(StandardCharsets.UTF_8));

    private OmoriShell(ServerPlayer of, GameProfile profile, Vec3 at, float yaw) {
        super(of.serverLevel(), profile, 0, at, yaw, TestPlayers.HP, false);
        setInvulnerable(true);
    }

    public static boolean is(UUID id) {
        return id.getMostSignificantBits() == ID.getMostSignificantBits();
    }

    /** One there, as {@code of}'s OMORI looked, that knife in its hand ({@link #knifeOf}). */
    static OmoriShell of(ServerPlayer of, ItemStack knife, Vec3 at, float yaw) {
        GameProfile profile = new GameProfile(new UUID(ID.getMostSignificantBits(), of.getRandom().nextLong()), NAME);
        // (Its skin: for one whose OMORI looks as its player's own.)
        profile.getProperties().putAll(of.getGameProfile().getProperties());
        OmoriShell shell = new OmoriShell(of, profile, at, yaw);
        // (Before it is anywhere: whoever sees it is told then, event/SyncEvents.)
        shell.setData(ModAttachments.AVATAR, of.getData(ModAttachments.AVATAR));
        shell.setItemSlot(EquipmentSlot.MAINHAND, knife.copy());
        TestPlayers.join(shell);
        return shell;
    }

    /**
     * The knife {@code of} is seen with in its hand now, as OMORI: its own (whichever of them that is, with all there is
     * on it: its name, its enchantments), whatever it has selected, be it another knife it carries (client/KnifeDisplay).
     */
    static ItemStack knifeOf(ServerPlayer of) {
        return KnifeRules.knifeOf(of).copyWithCount(1);
    }

    /** There, turned that way, at once (no step of its own on the way). */
    void put(Vec3 at, float yaw) {
        setDeltaMovement(Vec3.ZERO);
        moveTo(at.x, at.y, at.z, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    @Override
    public void tick() {
        zza = xxa = 0;
        super.tick();
    }

    /** In no list of players. */
    @Override
    public boolean allowsListing() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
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
        return false;
    }

    @Override
    public boolean canHarmPlayer(Player other) {
        return false;
    }
}
