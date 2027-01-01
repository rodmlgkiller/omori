package com.omori.omorimod;

import com.mojang.serialization.Codec;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.battle.BattleState;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.hector.HectorSettings;
import com.omori.omorimod.classes.ClassData;
import com.omori.omorimod.classes.OmoriAvatar;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.pocket.PocketData;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import com.omori.omorimod.whitespace.ReturnPoint;
import com.omori.omorimod.whitespace.WhiteSpaceProgress;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, OmoriMod.MOD_ID);

    /** omori:player_class. copyOnDeath so the class survives death (it is always copied when returning from the End). */
    public static final Supplier<AttachmentType<ClassData>> PLAYER_CLASS = ATTACHMENTS.register("player_class",
            () -> AttachmentType.builder(holder -> new ClassData())
                    .serialize(new IAttachmentSerializer<CompoundTag, ClassData>() {
                        @Override
                        public ClassData read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            ClassData data = new ClassData();
                            data.loadNBTData(tag);
                            return data;
                        }

                        @Override
                        public CompoundTag write(ClassData data, HolderLookup.Provider provider) {
                            CompoundTag tag = new CompoundTag();
                            data.saveNBTData(tag);
                            return tag;
                        }
                    })
                    .copyOnDeath()
                    .build());

    /** omori:emotion, on any entity. NEUTRAL is not written to disk, so mobs never asked about it carry no extra NBT. */
    public static final Supplier<AttachmentType<Emotion>> EMOTION = ATTACHMENTS.register("emotion",
            () -> AttachmentType.builder(() -> Emotion.NEUTRAL)
                    .serialize(Emotion.CODEC, emotion -> emotion != Emotion.NEUTRAL)
                    .copyOnDeath()
                    .build());

    /**
     * omori:juice, any living entity (see JuiceUtil): starts full, as much as max health. Only created when first
     * used. Copied on death to keep the maximum; it is refilled on respawn (see SyncEvents).
     */
    public static final Supplier<AttachmentType<Juice>> JUICE = ATTACHMENTS.register("juice",
            () -> AttachmentType.builder(holder -> holder instanceof LivingEntity entity ? JuiceUtil.initial(entity) : Juice.DEFAULT)
                    .serialize(Juice.CODEC)
                    .copyOnDeath()
                    .build());

    /** omori:omori_exp, players only: OMORI EXP total (see OmoriLevels). Kept on death, unlike vanilla experience. */
    public static final Supplier<AttachmentType<Integer>> OMORI_EXP = ATTACHMENTS.register("omori_exp",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .copyOnDeath()
                    .build());

    /** omori:charms, players only: owned CHARMS and the worn one. Kept on death, like all OMORI equipment. */
    public static final Supplier<AttachmentType<CharmData>> CHARMS = ATTACHMENTS.register("charms",
            () -> AttachmentType.builder(() -> CharmData.EMPTY)
                    .serialize(CharmData.CODEC, data -> !data.equals(CharmData.EMPTY))
                    .copyOnDeath()
                    .build());

    /** omori:skills, players only: the 4 skill slots. Kept on death. */
    public static final Supplier<AttachmentType<SkillData>> SKILLS = ATTACHMENTS.register("skills",
            () -> AttachmentType.builder(() -> SkillData.EMPTY)
                    .serialize(SkillData.CODEC, data -> !data.equals(SkillData.EMPTY))
                    .copyOnDeath()
                    .build());

    /** omori:pocket, players only: OMORI's POCKET (snacks and other items put away for good). Kept on death. */
    public static final Supplier<AttachmentType<PocketData>> POCKET = ATTACHMENTS.register("pocket",
            () -> AttachmentType.builder(() -> PocketData.EMPTY)
                    .serialize(PocketData.CODEC, data -> !data.equals(PocketData.EMPTY))
                    .copyOnDeath()
                    .build());

    /**
     * omori:one_shot_guard, players only: when an ulti was last kept from killing them, or a totem saved them (the world's game
     * time; -1: never; see followup/OneShotGuard). Kept on death.
     */
    public static final Supplier<AttachmentType<Long>> ONE_SHOT_GUARD = ATTACHMENTS.register("one_shot_guard",
            () -> AttachmentType.builder(() -> -1L)
                    .serialize(Codec.LONG, used -> used >= 0)
                    .copyOnDeath()
                    .build());

    /** omori:clams, players only: OMORI's money (see ClamsUtil). Kept on death. */
    public static final Supplier<AttachmentType<Integer>> CLAMS = ATTACHMENTS.register("clams",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT, clams -> clams != 0)
                    .copyOnDeath()
                    .build());

    /** omori:keys, players only: the HANGMAN KEYS found (see Hangman). Kept on death. */
    public static final Supplier<AttachmentType<KeyData>> KEYS = ATTACHMENTS.register("keys",
            () -> AttachmentType.builder(() -> KeyData.EMPTY)
                    .serialize(KeyData.CODEC, data -> !data.equals(KeyData.EMPTY))
                    .copyOnDeath()
                    .build());

    /** omori:white_space_return, players only: where to go back to from WHITE SPACE (see WhiteSpace). Kept on death. */
    public static final Supplier<AttachmentType<ReturnPoint>> WHITE_SPACE_RETURN = ATTACHMENTS.register("white_space_return",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /** omori:something_return, players only: where SOMETHING took them from (see stalker/SomethingChase). */
    public static final Supplier<AttachmentType<ReturnPoint>> SOMETHING_RETURN = ATTACHMENTS.register("something_return",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /** omori:fear_arena_return, players only: where to go back to from a fear's arena (see fear/FearArena). */
    public static final Supplier<AttachmentType<ReturnPoint>> FEAR_ARENA_RETURN = ATTACHMENTS.register("fear_arena_return",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /** omori:red_space_return, players only: where to go back to from RED SPACE (see redspace/RedSpace). Kept on death. */
    public static final Supplier<AttachmentType<ReturnPoint>> RED_SPACE_RETURN = ATTACHMENTS.register("red_space_return",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /** omori:black_space_return, players only: where to go back to from BLACK SPACE (see blackspace/BlackSpace). Kept on death. */
    public static final Supplier<AttachmentType<ReturnPoint>> BLACK_SPACE_RETURN = ATTACHMENTS.register("black_space_return",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /** omori:black_space_progress, players only: their way through BLACK SPACE (see BlackSpaceProgress). Kept on death. */
    public static final Supplier<AttachmentType<BlackSpaceProgress>> BLACK_SPACE_PROGRESS = ATTACHMENTS.register("black_space_progress",
            () -> AttachmentType.builder(() -> BlackSpaceProgress.NEW)
                    .serialize(BlackSpaceProgress.CODEC, progress -> !progress.equals(BlackSpaceProgress.NEW))
                    .copyOnDeath()
                    .build());

    /** omori:white_space_progress, players only: their story in WHITE SPACE (see WhiteSpaceProgress). Kept on death. */
    public static final Supplier<AttachmentType<WhiteSpaceProgress>> WHITE_SPACE_PROGRESS = ATTACHMENTS.register("white_space_progress",
            () -> AttachmentType.builder(() -> WhiteSpaceProgress.NEW)
                    .serialize(WhiteSpaceProgress.CODEC, progress -> !progress.equals(WhiteSpaceProgress.NEW))
                    .copyOnDeath()
                    .build());

    /**
     * omori:avatar, players only: how an omori player looks, chosen by the player (OMORI menu, OPTIONS, see
     * OmoriAvatar; OMORI's skin unless chosen otherwise). Everyone sees the same (AvatarPayload).
     */
    public static final Supplier<AttachmentType<OmoriAvatar>> AVATAR = ATTACHMENTS.register("avatar",
            () -> AttachmentType.builder(() -> OmoriAvatar.OMORI)
                    .serialize(OmoriAvatar.CODEC, avatar -> avatar != OmoriAvatar.OMORI)
                    .copyOnDeath()
                    .build());

    /** TV GIRL's talk about the vulnerability, after STRANGER (headspace/Stranger): whether that player has heard it. */
    public static final Supplier<AttachmentType<Boolean>> VULNERABILITY_HEARD = ATTACHMENTS.register("vulnerability_heard",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, heard -> heard)
                    .copyOnDeath()
                    .build());

    /** Whether WHITE SPACE's LAPTOP has shown that player the way into BLACK SPACE, all of it, once (blackspace/BlackSpace): it can be skipped. */
    public static final Supplier<AttachmentType<Boolean>> LAPTOP_WAY_SEEN = ATTACHMENTS.register("laptop_way_seen",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, seen -> seen)
                    .copyOnDeath()
                    .build());

    /** STRANGER's scene in the CHURCH OF SOMETHING (headspace/ChurchStranger): whether that player has been through it. */
    public static final Supplier<AttachmentType<Boolean>> CHURCH_STRANGER = ATTACHMENTS.register("church_stranger",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, done -> done)
                    .copyOnDeath()
                    .build());

    /** STRANGER beaten on the RECITAL STAGE (stranger/StrangerFight). */
    public static final Supplier<AttachmentType<Boolean>> STRANGER_BEATEN = ATTACHMENTS.register("stranger_beaten",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, done -> done)
                    .copyOnDeath()
                    .build());

    /** STRANGER hung in the church (headspace/StrangerHung): whether it has said all it had to say to that player, and let its KEY fall. */
    public static final Supplier<AttachmentType<Boolean>> STRANGER_TOLD = ATTACHMENTS.register("stranger_told",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, done -> done)
                    .copyOnDeath()
                    .build());

    /** The KEY at the far end of the RECITAL STAGE's hall, after STRANGER (stairs/HandStairs): whether that player has it. */
    public static final Supplier<AttachmentType<Boolean>> HALL_KEY = ATTACHMENTS.register("hall_key",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, has -> has)
                    .copyOnDeath()
                    .build());

    /** The RED HANDS' staircase (stairs/HandStairs): whether that player has been up it. */
    public static final Supplier<AttachmentType<Boolean>> STAIRS_CLIMBED = ATTACHMENTS.register("stairs_climbed",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, done -> done)
                    .copyOnDeath()
                    .build());

    /** The black STRANGER left on the floor as it was taken, for that player alone and for good (stranger/StrangerStain). */
    public static final Supplier<AttachmentType<com.omori.omorimod.stranger.StrangerStain>> STRANGER_STAIN = ATTACHMENTS.register("stranger_stain",
            () -> AttachmentType.builder(() -> com.omori.omorimod.stranger.StrangerStain.NONE)
                    .serialize(com.omori.omorimod.stranger.StrangerStain.CODEC, com.omori.omorimod.stranger.StrangerStain::there)
                    .copyOnDeath()
                    .build());

    /** omori:fears_overcome, players only: the Vast Forest's fears
 the player is no longer afraid of (bits of HsFear.Kind). */
    /** STRANGER in BASIL's house (headspace/Stranger): 0 not met yet, 1 met and still in the house that first time, 2 after. */
    public static final Supplier<AttachmentType<Integer>> STRANGER = ATTACHMENTS.register("stranger",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT, state -> state != 0)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Integer>> FEARS_OVERCOME = ATTACHMENTS.register("fears_overcome",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT, mask -> mask != 0)
                    .copyOnDeath()
                    .build());

    /**
     * omori:world_fears_overcome, players only: the same fears everywhere else (the overworld; their arenas, where SUNNY
     * faces them: fear/FearArena), overcome there or not whatever the Vast Forest's are (bits of HsFear.Kind).
     */
    public static final Supplier<AttachmentType<Integer>> WORLD_FEARS_OVERCOME = ATTACHMENTS.register("world_fears_overcome",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT, mask -> mask != 0)
                    .copyOnDeath()
                    .build());

    /** omori:keyhole_seen, players only: SOMETHING was seen through the keyhole of NEIGHBOR'S ROOM's door (once). */
    public static final Supplier<AttachmentType<Boolean>> KEYHOLE_SEEN = ATTACHMENTS.register("keyhole_seen",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL, seen -> seen)
                    .copyOnDeath()
                    .build());

    /** omori:keyhole_time, players only: when (the world's time) it last looked through that keyhole (NeighborsStory): locked for a while. */
    public static final Supplier<AttachmentType<Long>> KEYHOLE_TIME = ATTACHMENTS.register("keyhole_time",
            () -> AttachmentType.builder(() -> -1L)
                    .serialize(Codec.LONG, time -> time >= 0)
                    .copyOnDeath()
                    .build());

    /** omori:allowance_day, players only: the (overworld) day SNAKE last gave the player its allowance (NeighborsStory). */
    public static final Supplier<AttachmentType<Long>> ALLOWANCE_DAY = ATTACHMENTS.register("allowance_day",
            () -> AttachmentType.builder(() -> -1L)
                    .serialize(Codec.LONG, day -> day >= 0)
                    .copyOnDeath()
                    .build());

    /**
     * omori:knife, players only: an OMORI's knife (item/KnifeData; KnifeRules): which one it has worn it into, whether
     * ABBI's RED KNIFE has taken its place, and how much HEART it has taken off others with it. Kept on death.
     */
    public static final Supplier<AttachmentType<com.omori.omorimod.item.KnifeData>> KNIFE = ATTACHMENTS.register("knife",
            () -> AttachmentType.builder(() -> com.omori.omorimod.item.KnifeData.NEW)
                    .serialize(com.omori.omorimod.item.KnifeData.CODEC, data -> !data.equals(com.omori.omorimod.item.KnifeData.NEW))
                    .copyOnDeath()
                    .build());

    /**
     * omori:abbi_pools, players only: which of ABBI's pools across HEADSPACE have given that player their offering (a bit
     * each, abyss/AbbiPools: empty puddles for it since). Kept on death.
     */
    public static final Supplier<AttachmentType<Integer>> ABBI_POOLS = ATTACHMENTS.register("abbi_pools",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT, mask -> mask != 0)
                    .copyOnDeath()
                    .build());

    /** omori:battle, players only, not saved: the combat the player is in and its ENERGY (see OmoriBattle). */
    public static final Supplier<AttachmentType<BattleState>> BATTLE = ATTACHMENTS.register("battle",
            () -> AttachmentType.builder(() -> BattleState.NONE).build());

    /** omori:hector, players only: what HECTOR tells the player's OMORI (see hector/Hector), its own choice. Kept on death. */
    public static final Supplier<AttachmentType<HectorSettings>> HECTOR = ATTACHMENTS.register("hector",
            () -> AttachmentType.builder(() -> HectorSettings.DEFAULT)
                    .serialize(HectorSettings.CODEC, settings -> !settings.equals(HectorSettings.DEFAULT))
                    .copyOnDeath()
                    .build());

    /**
     * omori:tv_girl_executor, players only: their TV GIRL'S REMOTE EXECUTOR (tvgirl/RemoteExecutor: equipped, talked
     * through by TV GIRL, the world entrances set down with it). Kept on death.
     */
    public static final Supplier<AttachmentType<com.omori.omorimod.tvgirl.ExecutorData>> TV_GIRL = ATTACHMENTS.register("tv_girl_executor",
            () -> AttachmentType.builder(() -> com.omori.omorimod.tvgirl.ExecutorData.EMPTY)
                    .serialize(com.omori.omorimod.tvgirl.ExecutorData.CODEC, data -> !data.equals(com.omori.omorimod.tvgirl.ExecutorData.EMPTY))
                    .copyOnDeath()
                    .build());

    /**
     * omori:bed_spawn, players only: the bed they slept in before becoming OMORI (their spawn point then: the bed's block,
     * the angle; OMORI has none in beds), given back when they stop being OMORI (classes/OmoriBeds). Kept on death.
     */
    public static final Supplier<AttachmentType<ReturnPoint>> BED_SPAWN = ATTACHMENTS.register("bed_spawn",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /**
     * omori:tv_home, players only: where a player watching someone else on TV GIRL's TV stood, the way it looked, its game
     * mode (tvgirl/TvStream: its body along with whoever it watches meanwhile, unseen), to come back to; kept until it is
     * back (left meanwhile, or the server stopped: back as it comes in again).
     */
    public static final Supplier<AttachmentType<com.omori.omorimod.tvgirl.TvHome>> TV_HOME = ATTACHMENTS.register("tv_home",
            () -> AttachmentType.builder(() -> com.omori.omorimod.tvgirl.TvHome.NONE)
                    .serialize(com.omori.omorimod.tvgirl.TvHome.CODEC, com.omori.omorimod.tvgirl.TvHome::known)
                    .build());

    /**
     * omori:deep_well_furnished, the DEEP WELL's chunks only: how far it has been furnished (its paintings' walls, its
     * WATERMELONS, its residents: deepwell/DeepWellFurnish), so a chunk made before any of it was there gets it too.
     */
    public static final Supplier<AttachmentType<Integer>> DEEP_WELL_FURNISHED = ATTACHMENTS.register("deep_well_furnished",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT)
                    .build());

    /** omori:abyss_return, players only: where in the DEEP WELL to come back up to from THE ABYSS (abyss/TheAbyss). Kept on death. */
    public static final Supplier<AttachmentType<ReturnPoint>> ABYSS_RETURN = ATTACHMENTS.register("abyss_return",
            () -> AttachmentType.builder(() -> ReturnPoint.NONE)
                    .serialize(ReturnPoint.CODEC, ReturnPoint::known)
                    .copyOnDeath()
                    .build());

    /**
     * omori:follow_ups, players only: how far that player has come with THE ABYSS's red sphere (followup/FollowUps: 0 not
     * found yet; 1 absorbed, TV GIRL waiting for it at her TV; 2 she has remade OMORI's follow-ups: it has them). Kept on
     * death.
     */
    public static final Supplier<AttachmentType<Integer>> FOLLOW_UPS = ATTACHMENTS.register("follow_ups",
            () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT, stage -> stage != 0)
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
    }
}
