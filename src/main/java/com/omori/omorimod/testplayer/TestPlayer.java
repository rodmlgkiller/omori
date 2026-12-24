package com.omori.omorimod.testplayer;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.mixin.ServerPlayerAccessor;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stat;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A test player (/testplayer, {@link TestPlayers}; the user's: "un comando que ponga un jugador falso donde estés", "me
 * servira para probar habilidades como trip"): a player like any other to the game and to the mod, with nobody behind it.
 * <p>
 * It is a real player of the server's (one of its level's players and of its player list: seen by every client, with its
 * name over its head and in the list of players; found by its name by any command, counted wherever players are), which
 * NeoForge's own fake players are not: those can't be hurt, don't live from tick to tick, and no client is told of them.
 * This one:
 * <ul>
 * <li>lives each tick as a player does ({@link #tick}: a real one is ticked by what its client sends; this one by its
 * level, with the rest of what is there), so it falls, is pushed, burns, heals, and whatever the mod does to players each
 * tick is done to it;</li>
 * <li>is hurt as a player is, from the moment it is there (not three seconds after, as one that has just joined), by other
 * players too;</li>
 * <li>is moved by the server itself: thrown, knocked back, pushed (a real player's own client moves it: what would be
 * sent there is where its motion would be lost, see {@link #markHurt});</li>
 * <li>is sent nothing (its connection leads nowhere: whatever is sent to it is dropped), opens nothing, keeps no
 * statistics nor advancements, picks nothing up ({@link TestPlayers}), and nothing of it is written to the world's
 * folder (mixin/PlayerListMixin).</li>
 * </ul>
 * It does nothing of its own: it stands where it was put, in survival, never hungry; with a player's 20 of health or as
 * much as it was asked for (/testplayer hp 100), in nothing or in unbreakable netherite armor with Protection IV
 * (/testplayer armored). Killed, nothing of it falls. (twoside/MirrorOmori is one that does do things of its own.)
 */
public class TestPlayer extends ServerPlayer {

    /**
     * Which of them it is (its name: "Test" and this), where it was put (it comes back there if it is killed), turned which
     * way; how much health it has (its most, and all of it at first: /testplayer hp), and whether it wears armor
     * (/testplayer armored). Killed, it comes back the same.
     */
    private final int number;
    private final ResourceKey<Level> homeLevel;
    private final Vec3 home;
    private final float homeYaw;
    private final int hp;
    private final boolean armored;

    protected TestPlayer(ServerLevel level, GameProfile profile, int number, Vec3 home, float yaw, int hp, boolean armored) {
        super(level.getServer(), level, profile, ClientInformation.createDefault());
        this.number = number;
        this.homeLevel = level.dimension();
        this.home = home;
        this.homeYaw = yaw;
        this.hp = hp;
        this.armored = armored;
        new Nowhere(level.getServer(), this);
        // (Hurt from its first moment; every part of its skin shown, as a client's player has them by default.)
        ((ServerPlayerAccessor) (Object) this).omori$setSpawnInvulnerableTime(0);
        getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F);
        // Its health: the most it has made that (its base: what the mod adds to an OMORI's is no business of a test
        // player's), and all of it.
        AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(hp);
        }
        setHealth(hp);
        if (armored) {
            wearArmor(level);
        }
        moveTo(home.x, home.y, home.z, yaw, 0);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setOldPosAndRot();
    }

    /**
     * A whole set of netherite armor, unbreakable, each piece with Protection IV (the user's: "un set full netherite
     * irrompible con prote 4"). Put on before it is anywhere (no sound of putting it on); seen by every client as any
     * player's armor is.
     */
    private void wearArmor(ServerLevel level) {
        Holder<Enchantment> protection = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION);
        Item[] pieces = {Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < pieces.length; i++) {
            ItemStack piece = new ItemStack(pieces[i]);
            piece.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
            piece.enchant(protection, 4);
            setItemSlot(slots[i], piece);
        }
    }

    public int number() {
        return number;
    }

    public int hp() {
        return hp;
    }

    public boolean armored() {
        return armored;
    }

    /** Killed: nothing of it falls (its armor least of all: it is nobody's to pick up). */
    @Override
    protected void dropEquipment() {
    }

    public ResourceKey<Level> homeLevel() {
        return homeLevel;
    }

    public Vec3 home() {
        return home;
    }

    public float homeYaw() {
        return homeYaw;
    }

    /**
     * A tick of its life: what its level does for any player, and then what a real player's connection does as it hears
     * from its client (its own tick: its body, its effects, whatever is done to players each tick). Never hungry; its
     * level told where it has got to now and then, as a real player's moves tell it.
     */
    @Override
    public void tick() {
        super.tick();
        doTick();
        // (How far it has fallen, and what that does to it as it comes down: a real player's is worked out from what its
        // client says of its moves, not from the server's own.)
        if (!isRemoved()) {
            doCheckFallDamage(getX() - xo, getY() - yo, getZ() - zo, onGround());
        }
        if (getFoodData().getFoodLevel() < 20) {
            getFoodData().setFoodLevel(20);
        }
        if (tickCount % 10 == 0 && !isRemoved()) {
            serverLevel().getChunkSource().move(this);
        }
    }

    /** (NeoForge: no advancements kept for it, nothing of it said in the chat for them.) */
    @Override
    public boolean isFakePlayer() {
        return true;
    }

    /**
     * Hurt: not marked for its motion to be sent to its client. A player hit by another player is knocked back by its own
     * client (Player#attack sends it its motion and takes it back from it here); there is no client here: its motion stays
     * its own, and the server moves it.
     */
    @Override
    protected void markHurt() {
    }

    @Override
    public void awardStat(Stat<?> stat, int amount) {
    }

    @Override
    public OptionalInt openMenu(@Nullable MenuProvider menu, @Nullable Consumer<RegistryFriendlyByteBuf> extraData) {
        return OptionalInt.empty();
    }

    /** Its connection: to nowhere. Whatever is sent is dropped; nothing ever comes; told to go somewhere, it is there at once. */
    private static final class Nowhere extends ServerGamePacketListenerImpl {

        Nowhere(MinecraftServer server, ServerPlayer player) {
            super(server, new NoConnection(), player, CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        @Override
        public void tick() {
        }

        @Override
        public void send(Packet<?> packet) {
        }

        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener listener) {
        }

        @Override
        public void disconnect(Component reason) {
        }

        @Override
        public void disconnect(DisconnectionDetails details) {
        }

        @Override
        public void onDisconnect(DisconnectionDetails details) {
        }

        /** (No client to say it has arrived: it has, and in another dimension too.) */
        @Override
        public void teleport(double x, double y, double z, float yaw, float pitch, Set<RelativeMovement> relative) {
            super.teleport(x, y, z, yaw, pitch, relative);
            this.player.hasChangedDimension();
        }
    }

    /**
     * A connection with a channel of its own that leads nowhere (as the game's own mock player's: GameTestHelper): whatever
     * asks something of a player's connection (NeoForge, of every one of the server's players: what can be sent to it)
     * gets an answer, "nothing"; whatever is sent through it is dropped.
     */
    private static final class NoConnection extends Connection {

        private final EmbeddedChannel nowhere;

        NoConnection() {
            super(PacketFlow.SERVERBOUND);
            this.nowhere = new EmbeddedChannel(this);
        }

        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener listener, boolean flush) {
        }

        @Override
        public void setListenerForServerboundHandshake(PacketListener listener) {
        }
    }

    /** Taken away for good: its channel closed. */
    void closed() {
        if (this.connection.getConnection() instanceof NoConnection none) {
            none.nowhere.finishAndReleaseAll();
        }
    }
}
