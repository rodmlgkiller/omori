package com.omori.omorimod.headspace;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * STRANGER in the flesh, on the RECITAL STAGE (ChurchStranger): a player of the server's own with nobody behind it (as
 * testplayer/TestPlayer), BASIL's body with the user's skin (client: textures/entity/stranger_skin.png, his face in the
 * player list too), named STRANGER. It only stands there: nothing hurts it, nothing pushes it.
 */
public final class StrangerPlayer extends TestPlayer {

    public static final String NAME = "STRANGER";
    public static final UUID ID = UUID.nameUUIDFromBytes((OmoriMod.MOD_ID + ":stranger").getBytes(StandardCharsets.UTF_8));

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
        TestPlayers.join(stranger);
        return stranger;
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
