package com.omori.omorimod.sound;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.toy.Toy;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * OMORI's own sound effects (assets/omori/sounds, see sounds.json), converted to mono so Minecraft plays them
 * from where they happen, fading with distance.
 */
public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, OmoriMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> KNIFE_HIT = register("battle.knife_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRITICAL_HIT = register("battle.critical_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> MISS = register("battle.miss");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = register("battle.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAL_HEART = register("battle.heal_heart");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEAL_JUICE = register("battle.heal_juice");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEVEL_UP = register("battle.level_up");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_HAPPY = register("emotion.happy");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_HAPPY_2 = register("emotion.happy_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_SAD = register("emotion.sad");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_SAD_2 = register("emotion.sad_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_ANGRY = register("emotion.angry");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_ANGRY_2 = register("emotion.angry_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_AFRAID = register("emotion.afraid");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_NEUTRAL = register("emotion.neutral");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_SAD_POEM = register("skill.sad_poem");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_STAB = register("skill.stab");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_MOCK = register("skill.mock");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_HACK_AWAY = register("skill.hack_away");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_OBSERVE = register("skill.observe");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_TRICK = register("skill.trick");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_PAINFUL_TRUTH = register("skill.painful_truth");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_SHUN = register("skill.shun");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_STARE = register("skill.stare");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_EXPLOIT = register("skill.exploit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_LUCKY_SLICE = register("skill.lucky_slice");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_RED_HANDS = register("skill.red_hands");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_VERTIGO = register("skill.vertigo");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_CRIPPLE = register("skill.cripple");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_SUFFOCATE = register("skill.suffocate");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAT_DOWN = register("battle.stat_down");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAT_UP = register("battle.stat_up");
    // TOYS (POETRY BOOK sounds like SAD POEM).
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_JACKS = register("toy.jacks");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_RUBBER_BAND = register("toy.rubber_band");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_BIG_RUBBER_BAND = register("toy.big_rubber_band");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_DYNAMITE = register("toy.dynamite");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_SPARKLER = register("toy.sparkler");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_CONFETTI = register("toy.confetti");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_RAIN_CLOUD = register("toy.rain_cloud");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_PRESENT = register("toy.present");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_AIR_HORN = register("toy.air_horn");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOY_DANDELION = register("toy.dandelion");
    // HANGMAN (OmoriSource: KEY pickup, the menu's chalk, its crash).
    public static final DeferredHolder<SoundEvent, SoundEvent> HANGMAN_KEY_1 = register("hangman.blackletter1");
    public static final DeferredHolder<SoundEvent, SoundEvent> HANGMAN_KEY_2 = register("hangman.blackletter2");
    public static final DeferredHolder<SoundEvent, SoundEvent> HANGMAN_CHALK = register("hangman.chalk");
    public static final DeferredHolder<SoundEvent, SoundEvent> HANGMAN_GLITCH = register("hangman.glitch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HANGMAN_HEARTBEAT = register("hangman.heartbeat");
    // WHITE SPACE (OmoriSource maps 999 and 87).
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_SLIDE = register("whitespace.slide_change");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_SLIDE_AMBIENCE = register("whitespace.slide_ambience");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_MEOW = register("whitespace.meow");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_ECHO = register("whitespace.abstract_echo");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_RUMBLE = register("whitespace.rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_KNIFE_DROP = register("whitespace.knife_drop");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_LAPTOP = register("whitespace.laptop");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_MESS_PAPER = register("whitespace.mess_paper");
    /** WHITE SPACE's chase cut in (as BASIL's photo falling cuts OMORI to WHITE SPACE: SE_horror, mini_sme_move, pitch 150). */
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_CHASE_CUT = register("whitespace.chase_cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_CHASE_GLITCH = register("whitespace.chase_glitch");
    /** OMORI's letter sound (YEP_X_ExtMesPack1: SYS_text). */
    public static final DeferredHolder<SoundEvent, SoundEvent> MESSAGE_TEXT = register("message.text");
    /** "white_space" at OMORI's 60% volume and pitch (in sounds.json). */
    public static final DeferredHolder<SoundEvent, SoundEvent> WHITE_SPACE_MUSIC = register("music.white_space");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEIGHBORS_ROOM_MUSIC = register("music.neighbors_room");
    /** RED SPACE (OmoriSource bs_listening, map 465's). */
    public static final DeferredHolder<SoundEvent, SoundEvent> RED_SPACE_MUSIC = register("music.red_space");
    /** The DEEP WELL (OmoriSource dw_depths, DEEPER WELL's: "Sinking", the soundtrack's 111; only it: the sadder of its two). */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEEP_WELL_MUSIC = register("music.deep_well");
    /** THE ABYSS (OmoriSource dw_abyss, "Undertow", the soundtrack's 121): one for each way its maps play it (HUB 20, LOWER 1 30,
     * LOWER 2 70, LOWER 3 and 4 90: louder the deeper; sounds.json's volumes). */
    public static final java.util.List<DeferredHolder<SoundEvent, SoundEvent>> ABYSS_MUSIC = java.util.List.of(register("music.abyss_1"),
            register("music.abyss_2"), register("music.abyss_3"), register("music.abyss_4"));
    /** ABBI fought (troop 430's bs_loop9, at 60% pitch: sounds.json). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ABBI_MUSIC = register("music.abbi");
    /** BLACK SPACE (OmoriSource bs_entrance, map 264's) and its doors (SE_locked_door, SE_Door_Unlock), its coming (sys_blackletter2). */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SPACE_MUSIC = register("music.black_space");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SPACE_LOCKED = register("blackspace.locked_door");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SPACE_UNLOCK = register("blackspace.door_unlock");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SPACE_LETTER = register("blackspace.blackletter");
    /** A BLACK KEY picked up (SE_key_drop). */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLACK_SPACE_KEY = register("blackspace.key");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEIGHBORS_TOASTER = register("neighbors.toaster");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEIGHBORS_KEYHOLE = register("neighbors.keyhole");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEIGHBORS_SOMETHING_DISAPPEARS = register("neighbors.something_disappears");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEIGHBORS_DOOR_UNLOCK = register("neighbors.door_unlock");
    public static final DeferredHolder<SoundEvent, SoundEvent> NEIGHBORS_LOCKED_DOOR = register("neighbors.locked_door");
    /** The Vast Forest's maps' music (HsMap.bgm), by name. */
    public static final java.util.Map<String, DeferredHolder<SoundEvent, SoundEvent>> HEADSPACE_MUSIC = new java.util.HashMap<>();

    static {
        for (String name : new String[]{"vf_stump", "vf_playground", "pyrefly_forest", "vf_overworld", "room_peaceful", "vf_pinwheel",
                "vf_bridge", "vf_train_station", "oo_overworld", "dinos_dig", "dinos_adventure", "event_puddles", "goofy",
                // BLACK SPACE's sequences.
                "bs_fleur", "bs_distance", "bs_drone", "bs_calm", "bs_glade", "bs_56_12_2", "bs_bloom", "bs_august_water", "bs_5ths",
                "bs_waiting_for", "bs_nawa", "bs_white_pillars", "bs_jungle_cruise", "bs_friend1", "bs_friend2", "bs_numbered", "bs_orchard",
                // (The CHURCH OF SOMETHING, inside SNOWY HILL's church.)
                "bs_temple",
                // (The tree house, inside the ELEVATOR: OMORI plays it at 70 %, so in sounds.json.)
                "bs_loop4",
                // (The way to BASIL's house, its cave and the house, late in the story: headspace/BasilStage.)
                "fat_cemetary", "theme_basil", "theme_basil_slow",
                // (The RECITAL STAGE: OMORI's map 381 plays this drone, its amb_white_noise under it: RECITAL_NOISE.)
                "xx_ambient_loop",
                // (The RED HANDS' staircase's last two layers, client/stairs/StairLayer: OMORI's NEIGHBORS PATH, map 496.)
                "bs_aquifer", "playing_forever"}) {
            HEADSPACE_MUSIC.put(name, register("music." + name));
        }
    }
    public static final DeferredHolder<SoundEvent, SoundEvent> FEAR_DROWNING_MUSIC = register("music.boss_fear_drowning");
    public static final DeferredHolder<SoundEvent, SoundEvent> FEAR_HEIGHTS_MUSIC = register("music.boss_fear_heights");
    public static final DeferredHolder<SoundEvent, SoundEvent> FEAR_SPIDERS_MUSIC = register("music.boss_fear_spiders");
    /** SOMETHING's chase (stalker/SomethingChase): Acrophobia, four times as fast as HEIGHTS hears it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SOMETHING_CHASE_MUSIC = register("music.something_chase");
    /** KITE KID fought, corrupted (kitekid/KiteKidFight): OMORI's battle theme against the lesser SOMETHINGS (bs_fade, "Fade"). */
    public static final DeferredHolder<SoundEvent, SoundEvent> FADE_MUSIC = register("music.bs_fade");
    /** OMORI chased into WHITE SPACE, fighting (WhiteSpaceChase): its boss theme (OmoriSource boss_omori, "OMORI") and, in its
     * first phase, the white noise under it (amb_white_noise), as troop 891 has them. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_OMORI_MUSIC = register("music.boss_omori");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_OMORI_NOISE = register("music.boss_omori_noise");
    /** KING CRAWLER fought (client/crawler/CrawlerMusic): "Stasis", a remix of "Sweet Paralysis" (Pedro Silva), looping. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STASIS_MUSIC = register("music.boss_king_crawler");
    /** STRANGER fought (client/stranger/StrangerMusicClient): its first phase, "Duelo", and its second, "Dominium", the user's own songs, looping. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DUELO_MUSIC = register("music.boss_stranger_1");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOMINIUM_MUSIC = register("music.boss_stranger_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> MIRROR_GHOST = register("headspace.ghost_moving");
    /** A picnic eaten (OMORI's SE_Picnic). */
    public static final DeferredHolder<SoundEvent, SoundEvent> PICNIC = register("headspace.picnic");
    /** A fear bursting away, overcome (OMORI's BA_calmdown: its Ladder Scene). */
    public static final DeferredHolder<SoundEvent, SoundEvent> HEADSPACE_CALM_DOWN = register("headspace.calm_down");
    /** TV GIRL's house: its picture changing (OMORI's SE_tv_blip); TV GIRL on its screen (AMB_tvgirl, over and over). */
    public static final DeferredHolder<SoundEvent, SoundEvent> HEADSPACE_TV_BLIP = register("headspace.tv_blip");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEADSPACE_TV_GIRL = register("headspace.tv_girl");
    /** Going down the playground's slide (OMORI's GEN_slide_whistle_down, played at 130%: its slide auto event). */
    public static final DeferredHolder<SoundEvent, SoundEvent> SLIDE_WHISTLE = register("headspace.slide_whistle");
    /** The RECYCLING MACHINE recycling (OMORI's ★ RECYCLE: SE_can, GEN_beep, SE_recyling, se_elevator_ding, BA_rumble_2). */
    public static final DeferredHolder<SoundEvent, SoundEvent> RECYCLE_CAN = register("recycle.can");
    public static final DeferredHolder<SoundEvent, SoundEvent> RECYCLE_BEEP = register("recycle.beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> RECYCLE_TUNE = register("recycle.tune");
    public static final DeferredHolder<SoundEvent, SoundEvent> RECYCLE_DING = register("recycle.ding");
    public static final DeferredHolder<SoundEvent, SoundEvent> RECYCLE_RUMBLE = register("recycle.rumble");
    /** Something starting to fly into the RECYCLING MACHINE's chute (OMORI's GEN_Swish). */
    public static final DeferredHolder<SoundEvent, SoundEvent> RECYCLE_ABSORB = register("recycle.absorb");
    public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_MUNCH = register("item.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_GET = register("item.get");
    /** A WATERMELON smashed (OMORI's SE_Watermelon). */
    public static final DeferredHolder<SoundEvent, SoundEvent> WATERMELON_SMASH = register("watermelon.smash");
    /** KITE KID's kite opened, or folded away (OMORI's GEN_clothy). */
    public static final DeferredHolder<SoundEvent, SoundEvent> KITE = register("item.kite");
    /** The EMOTION CHART got (OMORI's SYS_NewSkill), and looked at (its SE_turn_page). */
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_CHART_GOT = register("emotion_chart.got");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMOTION_CHART_PAGE = register("emotion_chart.page");
    // OMORI menu (played only for the player using it).
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_OPEN = register("menu.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_CURSOR = register("menu.cursor");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_SELECT = register("menu.select");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_CANCEL = register("menu.cancel");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_BUZZER = register("menu.buzzer");
    /** MARI's cinematic: OMORI's se_glitches1..3 (one at random), SE_static, SSFX_Distort, SE_tv_off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_GLITCH = register("mari.glitch");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_STATIC = register("mari.static");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_DISTORT = register("mari.distort");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_TV_OFF = register("mari.tv_off");
    /** SOMETHING (SE_something_ALT); HERO's COOK: BA_cook_1, GEN_munch, BA_Heart_Heal. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_SOMETHING = register("mari.something");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_COOK = register("mari.cook");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_MUNCH = register("mari.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_HEART_HEAL = register("mari.heart_heal");
    /** Something out of "Mari?"'s pocket (HECTOR, on the FOGGY BRIDGE's pier): OMORI's GEN_clothy, as the KITE's. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MARI_POCKET = register("mari.pocket");
    public static final DeferredHolder<SoundEvent, SoundEvent> MENU_EQUIP = register("menu.equip");
    /** PLOT ARMOR and defeat (OmoriSource: SE_HEARTBEAT, boss_something_heartbeat (the low HEART overlay), [sfx]battle_ekg_beep,
     * SE_red_hands, se_door_default, SE_Door_Exit, SE_Door_Enter). */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_HEARTBEAT = register("defeat.heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOW_HEALTH_HEARTBEAT = register("defeat.heartbeat_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOW_HEALTH_BEEP = register("defeat.ekg_beep");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_RED_HANDS = register("defeat.red_hands");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_DOOR_OPEN = register("defeat.door_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_DOOR_CLOSE = register("defeat.door_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_DOOR_ENTER = register("defeat.door_enter");
    /** OMORI stabbing itself (OmoriSource GEN_stab). */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_SELF_STAB = register("defeat.self_stab");
    /** Its STAB animation's own sounds round the stab (OmoriSource animation 9: BA_stab, ft_gross). */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_STAB_SLASH = register("defeat.stab_slash");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_STAB_GROSS = register("defeat.stab_gross");
    /** SOMETHING in WHITE SPACE's way back, for the OMORI it was not made for (OmoriSource SE_something_ALT). */
    public static final DeferredHolder<SoundEvent, SoundEvent> DEFEAT_SOMETHING = register("defeat.something");

    /** The fall into the hole in BASIL's house, as OMORI's map 148 plays its falls: a hum dying away, the fall's tune, the splash. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_FALL_HUM = register("blackspace.se.xx_ambient_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_FALL_TUNE = register("blackspace.se.perfect_descent");
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_FALL_SPLASH = register("blackspace.se.basil_splash");
    /** BASIL coming back up out of his SOMETHING on the church's wall: OMORI's sounds of him going under (map 456). */
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_REVERB = register("blackspace.se.ft_big_reverb");
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_SAND = register("blackspace.se.ft_sand");
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_GLOOP = register("abyss.ft_gloop");
    public static final DeferredHolder<SoundEvent, SoundEvent> BASIL_THUD = register("blackspace.se.se_impact2");
    public static final DeferredHolder<SoundEvent, SoundEvent> THROUGH_YOU = register("blackspace.se.se_bs_glitchyoop");
    /** The RECITAL STAGE's noise (OMORI's amb_white_noise). */
    public static final DeferredHolder<SoundEvent, SoundEvent> RECITAL_NOISE = register("recital.noise");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, name)));
    }

    /** The sound OMORI plays when someone starts feeling {@code emotion} (tiers 2 and 3 share the stronger one). */
    public static Holder<SoundEvent> forEmotion(Emotion emotion) {
        return switch (emotion) {
            case NEUTRAL -> EMOTION_NEUTRAL;
            case HAPPY -> EMOTION_HAPPY;
            case ECSTATIC, MANIC -> EMOTION_HAPPY_2;
            case SAD -> EMOTION_SAD;
            case DEPRESSED, MISERABLE -> EMOTION_SAD_2;
            case ANGRY -> EMOTION_ANGRY;
            case ENRAGED, FURIOUS -> EMOTION_ANGRY_2;
            case AFRAID, STRESSED_OUT -> EMOTION_AFRAID;
        };
    }

    /** The sound OMORI plays when the skill is used (around the caster, or the target: see Skill#playsOnTarget). */
    public static Holder<SoundEvent> forSkill(Skill skill) {
        return switch (skill) {
            case SAD_POEM -> SKILL_SAD_POEM;
            case STAB -> SKILL_STAB;
            case BREAD_SLICE -> KNIFE_HIT;
            case MOCK -> SKILL_MOCK;
            case HACK_AWAY -> SKILL_HACK_AWAY;
            case OBSERVE -> SKILL_OBSERVE;
            case LUCKY_SLICE -> SKILL_LUCKY_SLICE;
            case TRICK -> SKILL_TRICK;
            case PAINFUL_TRUTH -> SKILL_PAINFUL_TRUTH;
            case SHUN -> SKILL_SHUN;
            case STARE -> SKILL_STARE;
            case EXPLOIT -> SKILL_EXPLOIT;
            // Not played on cast: each of its hits plays the knife hit (see SkillEffects#finalStrike).
            case FINAL_STRIKE -> KNIFE_HIT;
            case RED_HANDS -> SKILL_RED_HANDS;
            case VERTIGO -> SKILL_VERTIGO;
            case CRIPPLE -> SKILL_CRIPPLE;
            case SUFFOCATE -> SKILL_SUFFOCATE;
        };
    }

    /** The sound of a TOY being used (OmoriSource: its animation's sounds). */
    public static Holder<SoundEvent> forToy(Toy toy) {
        return switch (toy) {
            case JACKS -> TOY_JACKS;
            case RUBBER_BAND -> TOY_RUBBER_BAND;
            case BIG_RUBBER_BAND -> TOY_BIG_RUBBER_BAND;
            case DYNAMITE -> TOY_DYNAMITE;
            case SPARKLER -> TOY_SPARKLER;
            case POETRY_BOOK -> SKILL_SAD_POEM;
            case PRESENT -> TOY_PRESENT;
            case CONFETTI -> TOY_CONFETTI;
            case RAIN_CLOUD -> TOY_RAIN_CLOUD;
            case AIR_HORN -> TOY_AIR_HORN;
            case DANDELION -> TOY_DANDELION;
            case LIFE_JAM, DINO_JAM, JAM_PACKETS -> ITEM_MUNCH;
        };
    }

    /** Server side: everyone near {@code entity} hears it. */
    public static void playAt(Entity entity, Holder<SoundEvent> sound) {
        playAt(entity, sound, 1);
    }

    public static void playAt(Entity entity, Holder<SoundEvent> sound, float pitch) {
        entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.PLAYERS, 1, pitch);
    }
}
