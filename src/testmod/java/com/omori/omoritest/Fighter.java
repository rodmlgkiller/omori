package com.omori.omoritest;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.balance.Gear;
import com.omori.omorimod.balance.Loadout;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.battle.PlotArmor;
import com.omori.omorimod.classes.ClassData;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.item.KnifeData;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.stats.OmoriStatsApplier;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A player of the server's with nobody behind it that fights as it is told, on its spot (BalanceTests, EvenTests): each hit as
 * soon as its attack is whole, up to three ticks late as anyone's hands; an OMORI's skills, one every four seconds or so,
 * and its ATTACK AGAIN too; anyone else having eaten well, and as hungry as it gets by it. Never dead: whoever is brought
 * down has lost ({@link #beaten}), and is whole again.
 */
final class Fighter extends TestPlayer {

    /** As balance/Duel counts them. */
    private static final int LATE = 3, SKILL_EVERY = 72, SKILL_MORE = 16;
    private static final Skill[] SKILLS = {Skill.HACK_AWAY, Skill.EXPLOIT, Skill.STAB, Skill.TRICK};
    private static int made;

    private final Vec3 spot;
    final boolean omori;
    /** Whom it fights now, and whether it does; whether it uses its skills; whether it was brought down. */
    private Fighter on;
    boolean fights, skills = true, beaten;
    private int late, skill;
    private long nextSkill;

    private Fighter(ServerLevel level, int number, Vec3 at, float yaw, boolean omori) {
        super(level, new GameProfile(UUID.nameUUIDFromBytes(("omoritest:fighter:" + number).getBytes(StandardCharsets.UTF_8)), "Fighter" + number),
                100 + number, at, yaw, 20, false);
        this.spot = at;
        this.omori = omori;
        if (!omori) {
            foodData = fed();
        }
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
    }

    /** A player that has eaten well. (TestPlayer never lets one go hungry: this one does. An OMORI's is the mod's to keep.) */
    private static FoodData fed() {
        FoodData fed = new FoodData() {
            @Override
            public void setFoodLevel(int level) {
            }
        };
        fed.setSaturation(20);
        return fed;
    }

    /** A player with that in its hand and on it. */
    static Fighter player(ServerLevel level, Vec3 at, float yaw, Loadout gear) {
        Fighter player = new Fighter(level, ++made, at, yaw, false);
        player.wears(gear);
        TestPlayers.join(player);
        return player;
    }

    void wears(Loadout gear) {
        setItemSlot(EquipmentSlot.MAINHAND, piece(gear.weapon(), Enchantments.SHARPNESS, gear.sharpness()));
        for (int i = 0; i < Loadout.PIECES.size(); i++) {
            setItemSlot(Loadout.PIECES.get(i), piece(gear.armor().get(i), Enchantments.PROTECTION, gear.protection().get(i)));
        }
        // (What is written by hand of it: as much more or less than its things say. Of its enchantments, nothing can be.)
        Map<Gear.Stat, Holder<Attribute>> attributes = Map.of(Gear.Stat.DAMAGE, Attributes.ATTACK_DAMAGE, Gear.Stat.SWINGS, Attributes.ATTACK_SPEED, Gear.Stat.ARMOR, Attributes.ARMOR,
                Gear.Stat.TOUGHNESS, Attributes.ARMOR_TOUGHNESS, Gear.Stat.HEALTH, Attributes.MAX_HEALTH);
        gear.byHand().forEach((stat, much) -> getAttribute(attributes.get(stat)).addOrReplacePermanentModifier(new AttributeModifier(MakeBelieveGear.id("by_hand." + stat.id.toLowerCase(java.util.Locale.ROOT)),
                much - gear.says().get(stat), AttributeModifier.Operation.ADD_VALUE)));
    }

    private ItemStack piece(Item item, net.minecraft.resources.ResourceKey<Enchantment> enchantment, int level) {
        if (item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack piece = new ItemStack(item);
        piece.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        if (level > 0) {
            Holder<Enchantment> holder = registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(enchantment);
            piece.enchant(holder, level);
        }
        return piece;
    }

    /** An OMORI of that level with that knife, every skill of its known and those it fights with in its slots. */
    static Fighter omori(ServerLevel level, Vec3 at, float yaw, int omoriLevel, KnifeKind knife) {
        Fighter omori = new Fighter(level, ++made, at, yaw, true);
        ClassData data = new ClassData();
        data.setIdentifier(OmoriClassRules.OMORI);
        omori.setData(ModAttachments.PLAYER_CLASS, data);
        omori.setData(ModAttachments.FOLLOW_UPS, FollowUps.UNLOCKED);
        SkillData all = SkillData.EMPTY;
        for (Skill skill : Skill.values()) {
            all = all.grant(skill);
        }
        for (int i = 0; i < SKILLS.length; i++) {
            all = all.with(i, SKILLS[i].id());
        }
        omori.setData(ModAttachments.SKILLS, all);
        omori.is(omoriLevel, knife, Emotion.NEUTRAL);
        TestPlayers.join(omori);
        return omori;
    }

    /** It is that OMORI from now: its level, its knife, what it feels; whole. */
    void is(int omoriLevel, KnifeKind knife, Emotion feels) {
        setData(ModAttachments.OMORI_EXP, OmoriLevels.totalFor(omoriLevel));
        setData(ModAttachments.KNIFE, knife == KnifeKind.RED ? new KnifeData(KnifeKind.RUSTY, true, 0, 0) : new KnifeData(knife, false, 0, 0));
        setData(ModAttachments.EMOTION, feels);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(knife.item()));
        KnifeRules.refreshMainHandModifiers(this);
        OmoriStatsApplier.apply(this, true);
    }

    /** Its next hit is a whole one, whatever it has just taken in its hand. */
    void ready() {
        attackStrengthTicker = 1000;
    }

    /** As one that comes to a fight: unhurt, fed, all its JUICE, its PLOT ARMOR back, in no fight. */
    void whole() {
        removeAllEffects();
        clearFire();
        invulnerableTime = 0;
        if (!omori) {
            foodData = fed();
        } else {
            EmotionUtil.setAndSync(this, Emotion.NEUTRAL);
            JuiceUtil.setAndSync(this, JuiceUtil.get(this).refilled(), false);
            PlotArmor.restore(this);
            OmoriBattle.endCombatForTests(this);
        }
        setHealth(getMaxHealth());
    }

    void begins(Fighter with) {
        on = with;
        fights = true;
        beaten = false;
        late = getRandom().nextInt(LATE + 1);
        skill = getRandom().nextInt(SKILLS.length);
        nextSkill = level().getGameTime() + (long) (getCurrentItemAttackStrengthDelay() / 2) + getRandom().nextInt(SKILL_MORE);
    }

    void stops() {
        fights = false;
        on = null;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        // (On its spot, its feet on the ground, whatever hit it: no critical of Minecraft's for falling.)
        setPos(spot);
        setOnGround(true);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        if (fights) {
            fight();
        }
    }

    private void fight() {
        if (getAttackStrengthScale(0.5F) >= 1 && --late < 0) {
            attack(on);
            late = getRandom().nextInt(LATE + 1);
        }
        if (!omori || !skills || !fights) {
            return;
        }
        Skill next = SKILLS[skill];
        if (level().getGameTime() >= nextSkill && JuiceUtil.get(this).current() >= next.juiceCost() && SkillUtil.cast(this, next, List.of(on))) {
            skill = (skill + 1) % SKILLS.length;
            nextSkill = level().getGameTime() + SKILL_EVERY + getRandom().nextInt(SKILL_MORE + 1);
        }
        if (OmoriBattle.energy(this) >= FollowUp.ATTACK_AGAIN.energy(this) && FollowUps.armed(this) == null && !FollowUps.busy(this)) {
            FollowUps.choose(this, FollowUp.ATTACK_AGAIN);
        }
    }

    @Override
    public boolean canHarmPlayer(Player other) {
        return true;
    }

    /** Brought down: it has lost, and it is there still. */
    @Override
    public void die(DamageSource source) {
        beaten = true;
        fights = false;
        setHealth(getMaxHealth());
    }
}
