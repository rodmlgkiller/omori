package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * "Mari?"'s scenes (SceneScreen plays them): what she can do when talked to (HAVE A PICNIC, FOLLOW ME / WAIT HERE,
 * TALK, ADVICE: headspace/MariStory), her picnic's food, her lemonade stand (headspace/MariShop), the playground's
 * MAILBOX with her, and her being deleted past PYREFLY FOREST's web (headspace/MariPyrefly).
 */
public final class MariScenes extends SceneScreen {

    private static final String MARI = "headspace." + OmoriMod.MOD_ID + ".mari.";
    /** What she says (one of them, then what she asks). */
    private static final int MARI_LINES = 6;

    private static Component mariLine(String key) {
        return Component.translatable(MARI + key);
    }

    /** Where she is when talked to: waiting for OMORI, following it, or at her picnic. */
    private enum MariPlace { WAITING, FOLLOWING, PICNIC }

    private MariScenes(Scene scene, boolean canOpen) {
        super(scene, canOpen);
    }

    /** One of her scenes. */
    static SceneScreen forScene(Scene scene, boolean canOpen) {
        MariScenes screen = new MariScenes(scene, canOpen);
        switch (scene) {
            case MARI_TALK -> screen.mari(MariPlace.WAITING);
            case MARI_TALK_FOLLOWING -> screen.mari(MariPlace.FOLLOWING);
            case MARI_TALK_PICNIC -> screen.mari(MariPlace.PICNIC);
            case MARI_SORRY -> {
                // Come to the picnic instead of waiting: sorry, then what she can do.
                screen.then(screen.message(mariLine("sorry")));
                screen.mari(MariPlace.WAITING);
            }
            // Setting up a picnic: she looks at OMORI ("don't rush me"), then back at it.
            case MARI_BUSY -> screen.then(screen.message(mariLine("busy")), screen.send(SceneActionPayload.Action.MARI_TALK_END));
            case MARI_TOAST -> screen.then(screen.message(mariLine("toast")));
            case PICNIC -> screen.picnic();
            default -> throw new IllegalArgumentException("not one of hers: " + scene);
        }
        return screen;
    }

    /** Her beat of the story (headspace/ForestStory), or null: not one of hers. */
    @Nullable
    static SceneScreen forBeat(String beat) {
        MariScenes screen = new MariScenes(Scene.STORY, false);
        screen.beat = beat;
        switch (beat) {
            case "lemonade" -> screen.lemonade();
            case "lemonade_back" -> screen.storyLines("lemonade_back", 1);
            case "lemonade_after" -> screen.lemonadeAfter();
            case "mailbox_taken" -> screen.mailboxTaken();
            default -> {
                if (!beat.startsWith(com.omori.omorimod.headspace.MariPyrefly.BEAT)) {
                    return null;
                }
                screen.mariDeleted(Integer.parseInt(beat.substring(com.omori.omorimod.headspace.MariPyrefly.BEAT.length())));
            }
        }
        return screen;
    }

    /**
     * "What is it, OMORI?": HAVE A PICNIC (not at one), FOLLOW ME / WAIT HERE, TALK (one of her lines), ADVICE, NOTHING.
     */
    private void mari(MariPlace place) {
        List<String> options = new java.util.ArrayList<>();
        if (place != MariPlace.PICNIC) options.add("picnic");
        options.add(place == MariPlace.FOLLOWING ? "wait" : "follow_me");
        options.add("talk");
        options.add("advice");
        options.add("nothing");
        List<Component> choices = options.stream().map(o -> mariLine("option." + o)).toList();
        then(message(mariLine("ask"), choices, options.size() - 1, choice -> {
            switch (options.get(choice)) {
                case "picnic" -> now(send(SceneActionPayload.Action.MARI_PICNIC));
                case "follow_me" -> now(send(SceneActionPayload.Action.MARI_FOLLOW), message(mariLine("follows")));
                case "wait" -> now(send(SceneActionPayload.Action.MARI_STAY), message(mariLine("stays")));
                // (Over: she looks back at what she was doing.)
                case "talk" -> now(message(mariLine(shopOpen && new java.util.Random().nextBoolean() ? "shop.talk." + new java.util.Random().nextInt(3)
                                : "line." + new java.util.Random().nextInt(MARI_LINES))),
                        send(SceneActionPayload.Action.MARI_TALK_END));
                case "advice" -> {
                    // What to do next (MariAdvicePayload, sent as she was talked to): each of its lines in turn.
                    List<Step> steps = new java.util.ArrayList<>();
                    for (Component line : advice.isEmpty() ? List.of(mariLine(advice())) : advice) {
                        steps.add(message(line));
                    }
                    steps.add(send(SceneActionPayload.Action.MARI_TALK_END));
                    now(steps.toArray(Step[]::new));
                }
                default -> now(send(SceneActionPayload.Action.MARI_TALK_END));
            }
        }));
    }

    /** Her ADVICE for where the story is (MariAdvicePayload, headspace/MariAdvice), the last she was talked to. */
    private static List<Component> advice = List.of();
    /** Whether her shop is open (MariShop): she talks about it now and then. */
    private static boolean shopOpen;

    static {
        com.omori.omorimod.network.MariAdvicePayload.clientHandler = payload -> {
            advice = payload.lines();
            shopOpen = payload.shop();
        };
    }

    /** (Loads the class, so its handlers are set.) */
    public static void init0() {
    }

    /** For tests: her ADVICE as told. */
    public static List<Component> adviceForTests() {
        return advice;
    }

    /** (Before the server tells her: about OMORI being hurt if it is, else one of her tips.) */
    private static final int MARI_ADVICE = 7;

    private static String advice() {
        net.minecraft.client.player.LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getHealth() < player.getMaxHealth() / 2) {
            return "advice.hurt";
        }
        return "advice." + new java.util.Random().nextInt(MARI_ADVICE);
    }

    /**
     * A picnic (map 96's event 13, "Recover All"): "Would you like to eat some?" YES: the screen goes white over 30
     * frames, SE_MUNCH three times 20 frames apart, SE_Picnic, then the heals' sounds; everyone well again, the
     * screen back.
     */
    private void picnic() {
        List<Component> choices = List.of(Component.translatable(KEY + "yes"), Component.translatable(KEY + "no"));
        then(message(Component.translatable("headspace." + OmoriMod.MOD_ID + ".picnic"), choices, 1, choice -> {
            if (choice == 0) {
                now(tint(1, 30), sound(ModSounds.ITEM_MUNCH, 1), wait(20), sound(ModSounds.ITEM_MUNCH, 1), wait(20),
                        sound(ModSounds.ITEM_MUNCH, 1), wait(60), sound(ModSounds.PICNIC, 1), wait(100),
                        sound(ModSounds.HEAL_HEART, 1), wait(20), sound(ModSounds.HEAL_JUICE, 1),
                        send(SceneActionPayload.Action.PICNIC_EAT), tint(0, 30));
            }
        }));
    }

    /**
     * MARI's lemonade stand (headspace/MariShop): "OMORI, check this out!" from nowhere, OMORI turned away from the stand
     * (its back to it, still); her glitch at the stand (MARI_LEMONADE_SHOW), OMORI turns to it: there she is behind its
     * counter: her famous lemonade, the first one free; half price for her great brother.
     */
    private void lemonade() {
        net.minecraft.world.phys.Vec3 counter = com.omori.omorimod.headspace.MariShop.counter();
        net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
        float toward = p == null ? 0 : (float) Math.toDegrees(Math.atan2(-(counter.x - p.getX()), counter.z - p.getZ()));
        then(wait(10), call(() -> ForestStoryClient.lookAbout(toward + 180, 0)), wait(40),
                message(storyLine("lemonade.0")), wait(80),
                send(SceneActionPayload.Action.MARI_LEMONADE_SHOW),
                call(() -> {
                    ForestStoryClient.focus(counter, 35);
                    CameraShake.shake((long) (300 / speed), 60, 1.5F, true);
                }), wait(70),
                message(storyLine("lemonade.1")), message(storyLine("lemonade.2")), call(ForestStoryClient::unfocus));
    }

    /** The stand left after a lemonade: did OMORI like it? She'll open her own shop! A blink of black: she is with OMORI again. */
    private void lemonadeAfter() {
        then(wait(10), message(storyLine("lemonade_after.0")), message(storyLine("lemonade_after.1")),
                fade(1, 3), send(SceneActionPayload.Action.MARI_LEMONADE_BACK), wait(8), fade(0, 6));
    }

    /** Past the playground's MAILBOX with her: the screen black, what she does (OMORI only hears it). */
    private void mailboxTaken() {
        then(fadeOut(), send(SceneActionPayload.Action.MARI_MAILBOX_TAKE), wait(20), message(storyLine("mailbox_taken.0")), wait(10), fadeIn());
    }

    /**
     * Frames (OMORI's, 60 a second): the camera turning to her, then on her before she speaks; her line's last letter shown
     * (then cut off). Her line typed a little slower than OMORI's (each letter heard), to be read before it is cut off.
     */
    private static final int DELETED_TURN = 30, DELETED_BEFORE = 40, DELETED_CUT = 9;
    private static final float DELETED_PACE = 2;

    /**
     * Past PYREFLY FOREST's web with "Mari?" the first time (headspace/MariPyrefly): OMORI's eyes turned to her; "OMORI,
     * I don't fe-", cut off, the box gone at once; she is deleted (client/glitch/MariDeletion) while the camera stays on
     * her; then back.
     */
    private void mariDeleted(int id) {
        // (Its box down low: all of her seen over it.)
        boxLow = true;
        then(wait(5), call(() -> {
            var level = Minecraft.getInstance().level;
            var mari = level == null ? null : level.getEntity(id);
            if (mari != null) {
                ForestStoryClient.focus(mari.getEyePosition(), DELETED_TURN);
            }
        }), wait(DELETED_TURN + DELETED_BEFORE), cutOff(storyLine("mari_deleted.0"), DELETED_PACE, DELETED_CUT),
                send(SceneActionPayload.Action.MARI_DELETE),
                wait(com.omori.omorimod.headspace.MariPyrefly.EFFECT_TICKS * 3 + 45), call(ForestStoryClient::unfocus), wait(15));
    }
}
