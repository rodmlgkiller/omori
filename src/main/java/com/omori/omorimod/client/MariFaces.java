package com.omori.omorimod.client;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * "Mari?"'s face over what she says (OmoriMessageBox): one of MARI's faces from OMORI, glitched like her menu portrait
 * (textures/mari/faces, made by tools/MariFaces.java), picked for each of her lines: her blue HEADSPACE faces for what
 * MARI would say, the white-eyed ones of the MARI that is only remembered when she slips, faceless when she can't see
 * her friends' faces. 3 frames, flickering.
 */
public final class MariFaces {

    public static final int SIZE = 106;
    private static final Map<String, ResourceLocation> BY_LINE = new HashMap<>();
    /** Others' faces (lang key -> a 3-frame strip): HECTOR's. */
    private static final Map<String, ResourceLocation> OTHERS = new HashMap<>();

    static {
        // What she can do, talking, setting up a picnic.
        line("mari.ask", "talk");
        line("mari.busy", "content");
        line("mari.sorry", "worried");
        // Her lines (TALK): slipping more and more.
        line("mari.line.0", "hollow_laugh");
        line("mari.line.1", "real_smile");
        line("mari.line.2", "hollow");
        line("mari.line.3", "hollow_worried");
        line("mari.line.4", "hollow_flat");
        line("mari.line.5", "hollow_smile");
        // ADVICE.
        line("mari.advice.hurt", "worried");
        line("mari.advice.0", "gentle");
        line("mari.advice.1", "stern");
        line("mari.advice.2", "worried");
        line("mari.advice.3", "talk");
        line("mari.advice.4", "smug");
        line("mari.advice.5", "content");
        line("mari.advice.6", "laugh");
        // Her ADVICE for where the story is (headspace/MariAdvice).
        String[][] story = {{"start", "laugh"}, {"met", "laugh"}, {"warned", "worried"}, {"machine", "surprised"}, {"hinted", "talk"},
                {"given", "laugh"}, {"recycled", "surprised"}, {"portal", "gentle"}, {"recycling", "content"}, {"new_request", "talk"},
                {"needs", "talk"}, {"need", "content"}, {"need_none", "talk"}, {"needs_ready", "laugh"}, {"needs_find", "gentle"}, {"done", "real_smile"}};
        for (String[] s : story) line("mari.advice.story." + s[0], s[1]);
        line("mari.advice.story.lemonade", "laugh");
        line("mari.advice.story.lemonade_stand", "smug");
        line("mari.advice.story.mailbox", "smug");
        line("mari.advice.story.shop", "content");
        String[][] guide = {{"follow_me", "gentle"}, {"go_back", "worried"}, {"go_back_stump", "gentle"}, {"needs_find_here", "content"},
                {"lost_data", "worried"}, {"lemonade_taken", "content"}, {"ladder", "gentle"}, {"ladder_climb", "laugh"}, {"tv", "surprised"},
                {"tv_cord", "talk"}, {"tv_monitors", "laugh"}, {"executor_take", "surprised"}, {"executor_tv", "talk"}, {"executor_use", "laugh"},
                {"executor_brag", "smug"}, {"spiders", "gentle"}, {"pyrefly", "worried"}, {"drowning", "gentle"}, {"dive", "talk"},
                {"deep_well", "content"}};
        for (String[] g : guide) line("mari.advice.story." + g[0], g[1]);
        // The way up to OTHERWORLD (headspace/LadderStory): at the fear, from below the ladder, at the picnic after; PYREFLY
        // FOREST's fear; NORTH COAST's pier's.
        line("story.spiders.0", "gentle");
        line("story.drowning.0", "gentle");
        String[][] ladder = {{"story.heights.0", "gentle"}, {"story.sky.watch_out", "surprised"}, {"story.sky.wake.0", "worried"},
                {"story.sky.wake.1", "worried"}, {"story.sky.wake.2", "gentle"}, {"story.sky.wake.3", "talk"}, {"story.rush.0", "worried"}};
        for (String[] l : ladder) line(l[0], l[1]);
        // In the white after the RED HANDS' staircase (headspace/ByYourSide): the user's directions: worried; happy; happier still.
        String[] bySide = {"surprised", "gentle", "gentle", "talk", "worried", "talk", "content", "laugh", "gentle", "talk"};
        for (int i = 0; i < bySide.length; i++) line("story.by_your_side." + i, bySide[i]);
        // Talking to TV GIRL on her house's screen with OMORI.
        line("story.tv_girl.with_mari.0", "surprised");
        line("story.tv_girl.with_mari.2", "talk");
        line("story.tv_girl.with_mari.5", "laugh");
        // After STRANGER, TV GIRL's word on the vulnerability: glad, then cross with her.
        line("story.tv_girl.vulnerability.5", "laugh");
        line("story.tv_girl.vulnerability.7", "stern");
        // Her lemonade stand and her shop (headspace/MariShop).
        String[][] shop = {{"story.lemonade.0", "laugh"}, {"story.lemonade.1", "content"}, {"story.lemonade.2", "laugh"}, {"story.lemonade_back.0", "smug"},
                {"story.lemonade_after.0", "gentle"}, {"story.lemonade_after.1", "laugh"}, {"mari.shop.lemonade.open", "content"},
                {"mari.shop.lemonade.free", "laugh"}, {"mari.shop.lemonade.bought", "content"}, {"mari.shop.lemonade.none_left", "worried"},
                {"mari.shop.no_clams", "worried"}, {"mari.shop.greet.0", "laugh"}, {"mari.shop.greet.1", "content"}, {"mari.shop.greet.2", "talk"},
                {"mari.shop.greet.3", "smug"}, {"mari.shop.greet.4", "smug"}, {"mari.shop.sale", "laugh"}, {"mari.shop.none_left", "worried"},
                {"mari.shop.thanks.0", "laugh"}, {"mari.shop.thanks.1", "content"}, {"mari.shop.thanks.2", "real_smile"},
                {"mari.shop.talk.0", "smug"}, {"mari.shop.talk.1", "content"}, {"mari.shop.talk.2", "laugh"}};
        for (String[] s : shop) line(s[0], s[1]);
        // Her picnic.
        // KITE KID's kite taken with her there (headspace/Kite).
        line("story.kite.mari", "gentle");
        line("story.kite_look.0", "surprised");
        line("mari.picnic.ok", "laugh");
        line("mari.picnic.danger", "stern");
        line("mari.picnic.no_room", "worried");
        // OMORI hits her.
        line("mari.angry.0", "stern");
        line("mari.angry.1", "stern");
        line("mari.angry.2", "worried");
        line("mari.angry.3", "hollow");
        // Comings and goings.
        line("mari.waits", "hollow_content");
        line("mari.welcome.0", "laugh");
        line("mari.welcome.1", "surprised");
        line("mari.welcome.2", "content");
        line("mari.blurry", "hollow_worried");
        // PYREFLY FOREST deletes her (headspace/MariPyrefly): her last words, cut off; back, the first time.
        line("story.mari_deleted.0", "hollow_worried");
        line("mari.what_happened", "surprised");
        // The MAILBOX taken from for nothing.
        line("mailbox.scold.0", "stern");
        line("mailbox.scold.1", "worried");
        line("mailbox.scold.2", "stern");
        // The Vast Forest's story (headspace/ForestStory): met; the glitches; the RECYCLING MACHINE; the mirror; the
        // BREAD; the way out; the Overworld.
        String[] meet = {"laugh", "worried", "worried", "laugh", "gentle", "content", "hollow_smile"};
        for (int i = 0; i < meet.length; i++) line("story.meet." + i, meet[i]);
        line("story.warn.0", "worried");
        line("story.warn.1", "surprised");
        line("story.warn.2", "stern");
        line("story.machine.0", "hollow_flat");
        line("story.machine.1", "surprised");
        line("story.machine_hint", "talk");
        line("story.mirror.0", "worried");
        line("story.underwhelming.0", "stern");
        line("story.portal.0", "faceless");
        String[] overworld = {"surprised", "worried", "gentle", "laugh"};
        for (int i = 0; i < overworld.length; i++) line("story.overworld." + i, overworld[i]);
        // Lost on the FOGGY BRIDGE's pier with OMORI (headspace/FoggyPier); "happy" is MARI's smile with her eyes closed.
        String[][] pier = {{"0", "worried"}, {"1", "gentle"}, {"2", "worried"}, {"3.0", "worried"}, {"3.1", "gentle"}, {"4.0", "laugh"},
                {"4.1", "content"}, {"5", "surprised"}};
        for (String[] s : pier) line("story.pier." + s[0], s[1]);
        // HECTOR, KEL's pet rock (OMORI's face of him: the little rock on black, tools/Hector.java); his whispers to OMORI
        // (hector/Hector).
        for (String key : new String[]{"story.pier.4.hector", "hector.near", "hector.watching"}) {
            OTHERS.put("headspace.omori." + key, OmoriSprites.rl("textures/headspace/hector_face.png"));
        }
    }

    private MariFaces() {
    }

    private static void line(String key, String face) {
        BY_LINE.put("headspace.omori." + key, OmoriSprites.rl("textures/mari/faces/" + face + ".png"));
    }

    /** STRANGER's face (OMORI's MainCharacter_Basil, face 8, as every line of his in bs_basils_shadow.yaml has). */
    private static final ResourceLocation STRANGER_FACE = OmoriSprites.rl("textures/blackspace/faces/maincharacter_basil_8.png");
    /** His lines in BASIL's house (headspace/Stranger): headspace.omori.story.stranger.N. */
    private static final String STRANGER_LINES = "headspace." + com.omori.omorimod.OmoriMod.MOD_ID + ".story.stranger.";

    /**
     * ...and after OMORI's STAB in its fight broke its right eye's side open (the user, 2026-12-28: "no solo en sprite si
     * no que tambien en el modelo"): its face so (tools/stranger/BrokenArt), for all it says from then on: as its second
     * phase begins, in its last stand and in what follows it (client/LastStandClient), and hung in the church.
     */
    private static final ResourceLocation STRANGER_BROKEN_FACE = OmoriSprites.rl("textures/blackspace/faces/stranger_broken.png");
    private static final java.util.List<String> STRANGER_BROKEN_LINES = java.util.List.of(STRANGER_LINES + "duel.broken.",
            STRANGER_LINES + "duel.have_you", STRANGER_LINES + "last.", STRANGER_LINES + "hung.");

    /** The face someone else (not "Mari?") says this line with, or null. */
    @Nullable
    public static ResourceLocation other(Component text) {
        if (text.getContents() instanceof TranslatableContents t && t.getKey().startsWith(STRANGER_LINES)) {
            return STRANGER_BROKEN_LINES.stream().anyMatch(t.getKey()::startsWith) ? STRANGER_BROKEN_FACE : STRANGER_FACE;
        }
        return text.getContents() instanceof TranslatableContents t ? OTHERS.get(t.getKey()) : null;
    }

    /** Whether STRANGER says this line (his face: in BASIL's house, or BLACK SPACE's): written in his font (OmoriFont.STRANGER_ID). */
    public static boolean stranger(Component text) {
        ResourceLocation face = other(text);
        return STRANGER_FACE.equals(face) || STRANGER_BROKEN_FACE.equals(face) || STRANGER_FACE.equals(blackSpace(text));
    }

    /** Her face for this line of hers (a 3-frame strip), or null when it isn't one. */
    @Nullable
    public static ResourceLocation of(Component text) {
        return text.getContents() instanceof TranslatableContents t ? BY_LINE.get(t.getKey()) : null;
    }

    /**
     * BLACK SPACE's lines' faces, as OMORI shows them (assets/omori/blackspace/faces.json, made by tools/headspace/Bs.java:
     * lang key -> textures/blackspace/faces/&lt;name&gt;.png, a 3-frame strip too): BASIL's, the friends' blank ones.
     */
    private static final Map<String, ResourceLocation> BLACK_SPACE = blackSpaceFaces();

    /** The face this BLACK SPACE line is said with, or null. */
    @Nullable
    public static ResourceLocation blackSpace(Component text) {
        return text.getContents() instanceof TranslatableContents t ? BLACK_SPACE.get(t.getKey()) : null;
    }

    /** Whether this line is said with a face (hers, one of BLACK SPACE's, someone else's). */
    public static boolean any(Component text) {
        return of(text) != null || blackSpace(text) != null || other(text) != null;
    }

    private static Map<String, ResourceLocation> blackSpaceFaces() {
        Map<String, ResourceLocation> out = new HashMap<>();
        try (java.io.InputStream in = MariFaces.class.getResourceAsStream("/assets/omori/blackspace/faces.json")) {
            if (in != null) {
                com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject().entrySet().forEach(e -> out.put(e.getKey(),
                                OmoriSprites.rl("textures/blackspace/faces/" + e.getValue().getAsString() + ".png")));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read BLACK SPACE's faces", e);
        }
        return out;
    }

    /** The frame shown now (it flickers like her menu portrait). */
    public static int frame() {
        return (int) (Util.getMillis() / 120 % 3);
    }
}
