package com.omori.omorimod.twoside;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassData;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.item.KnifeData;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketData;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.stats.OmoriStatsApplier;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * OMORI?: what TWOSIDE's last mirror leaves behind it (the user, 2026-12-24: "una copia exacta de un jugador omori con su skin
 * de omori y avatar de jugador con un shiny knife, pero un 20% mas gris y con grietas"). A player of the server's own with
 * nobody behind it (as testplayer/TestPlayer), so that all an OMORI can do is done by the very same rules: its stats, its
 * knife hits, its skills for JUICE, its follow-ups for ENERGY, its POCKET, its PLOT ARMOR. What moves it is MirrorBrain.
 * Two of it (the user, later that day): {@link Version#PERFECT} and {@link Version#IMPERFECT}; TWOSIDE's is the second. Out of an
 * egg (MirrorEggItem) either may be anywhere: LooseMirrors.
 */
public final class MirrorOmori extends TestPlayer {

    public static final String NAME = "OMORI?";
    /** TWOSIDE's; any other's: the same first half (how one is told). */
    public static final UUID ID = UUID.nameUUIDFromBytes((OmoriMod.MOD_ID + ":mirror_omori").getBytes(StandardCharsets.UTF_8));

    /** How well it does what a player's hands do (MirrorBrain): never wrong, or as anyone does. */
    public enum Version {
        PERFECT, IMPERFECT
    }

    /** What one out of an egg is, if whoever used it is no OMORI. */
    private static final int LEVEL = 30;
    /** Its POCKET: so many things (the user's: "tendra 7 items adecuados para su nivel"). */
    public static final int ITEMS = 7;

    final MirrorBrain brain = new MirrorBrain(this);
    private final Version version;
    private final boolean loose;
    private boolean fights, broken;

    private MirrorOmori(ServerLevel level, GameProfile profile, Vec3 at, float yaw, Version version, boolean loose) {
        super(level, profile, 0, at, yaw, TestPlayers.HP, false);
        this.version = version;
        this.loose = loose;
    }

    public static boolean is(UUID id) {
        return id.getMostSignificantBits() == ID.getMostSignificantBits();
    }

    public static boolean is(Player player) {
        return is(player.getUUID());
    }

    /** One there, as {@code of} is now; {@code loose}: not TWOSIDE's. */
    static MirrorOmori of(ServerPlayer of, Vec3 at, float yaw, Version version, boolean loose) {
        GameProfile profile = new GameProfile(loose ? new UUID(ID.getMostSignificantBits(), of.getRandom().nextLong()) : ID, NAME);
        // (Its skin: for one whose OMORI looks as its player's own.)
        profile.getProperties().putAll(of.getGameProfile().getProperties());
        MirrorOmori mirror = new MirrorOmori(of.serverLevel(), profile, at, yaw, version, loose);
        // What it is, all of it before it is anywhere: whoever sees it is told then (event/SyncEvents).
        mirror.setData(ModAttachments.PLAYER_CLASS, of.getData(ModAttachments.PLAYER_CLASS));
        mirror.setData(ModAttachments.OMORI_EXP, of.getData(ModAttachments.OMORI_EXP));
        mirror.setData(ModAttachments.AVATAR, of.getData(ModAttachments.AVATAR));
        mirror.setData(ModAttachments.CHARMS, of.getData(ModAttachments.CHARMS));
        mirror.setData(ModAttachments.SKILLS, of.getData(ModAttachments.SKILLS));
        mirror.setData(ModAttachments.EMOTION, of.getData(ModAttachments.EMOTION));
        if (!JuiceUtil.isOmori(of)) {
            ClassData omori = new ClassData();
            omori.setIdentifier(OmoriClassRules.OMORI);
            mirror.setData(ModAttachments.PLAYER_CLASS, omori);
            mirror.setData(ModAttachments.OMORI_EXP, OmoriLevels.totalFor(LEVEL));
            mirror.setData(ModAttachments.SKILLS, SkillData.EMPTY.with(0, Skill.STAB.id()).with(1, Skill.HACK_AWAY.id()).with(2, Skill.TRICK.id())
                    .with(3, Skill.EXPLOIT.id()));
        }
        mirror.setData(ModAttachments.FOLLOW_UPS, FollowUps.UNLOCKED);
        mirror.setData(ModAttachments.KNIFE, KnifeData.NEW);
        mirror.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SHINY_KNIFE.get()));
        OmoriStatsApplier.apply(mirror, true);
        mirror.setData(ModAttachments.POCKET, pocket(mirror));
        TestPlayers.join(mirror);
        return mirror;
    }

    /** What one of its HEART and JUICE takes with it: three to eat, two to drink, a toy that hurts, one that makes it feel. */
    private static PocketData pocket(MirrorOmori of) {
        PocketItem eats = PocketItem.CHICKEN_WING, drinks = PocketItem.PLUM_JUICE;
        for (PocketItem item : new PocketItem[]{PocketItem.HOT_DOG, PocketItem.PANCAKE, PocketItem.PIZZA_SLICE, PocketItem.FISH_TACO, PocketItem.CHEESEBURGER}) {
            eats = PocketUtil.heart(of, item) <= of.getMaxHealth() * 0.6F ? item : eats;
        }
        for (PocketItem item : new PocketItem[]{PocketItem.APPLE_JUICE, PocketItem.BREADFRUIT_JUICE, PocketItem.LEMONADE, PocketItem.ORANGE_JUICE, PocketItem.PINEAPPLE_JUICE}) {
            drinks = PocketUtil.juice(of, item) <= JuiceUtil.get(of).max() * 0.6F ? item : drinks;
        }
        RandomSource random = of.getRandom();
        PocketItem feels = new PocketItem[]{PocketItem.SPARKLER, PocketItem.PRESENT, PocketItem.POETRY_BOOK}[random.nextInt(3)];
        return PocketData.EMPTY.plus(eats, 3).plus(drinks, 2).plus(PocketItem.BIG_RUBBER_BAND, 1).plus(feels, 1);
    }

    public Version version() {
        return version;
    }

    boolean loose() {
        return loose;
    }

    /** Whom it may fight now. */
    List<ServerPlayer> foes() {
        return loose ? LooseMirrors.foes(this) : MirrorFight.fighters(serverLevel());
    }

    void fights(boolean on) {
        fights = on;
    }

    public boolean fights() {
        return fights && !broken;
    }

    public MirrorBrain brain() {
        return brain;
    }

    @Override
    public void tick() {
        if (!broken) {
            brain.tick();
        }
        super.tick();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return fights() && super.hurt(source, amount);
    }

    /** (It is there to be fought, whatever the server says of players.) */
    @Override
    public boolean canHarmPlayer(Player other) {
        return true;
    }

    /** Its last HEART gone (battle/OmoriDefeat: no red hand comes for it): it goes to pieces. */
    public void shatters() {
        if (!broken) {
            broken = true;
            if (loose) {
                LooseMirrors.shattered(this);
            } else {
                MirrorFight.shattered(this);
            }
        }
    }
}
