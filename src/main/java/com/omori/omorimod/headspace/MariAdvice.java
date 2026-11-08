package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.recycle.RecycleMachine;
import com.omori.omorimod.tvgirl.ExecutorData;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * "Mari?"'s ADVICE: always the next thing to do in the story, and where. What the Vast Forest's story waits for
 * (ForestStory); what the RECYCLING MACHINE is working on; once the train station is back, MARI's lemonade stand until her
 * shop is open; once the long ladder is back and the machine waits for TV GIRL, the way up it, her house, its cord and her
 * monitors (LadderStory); what the machine asks for (once someone has looked at its list: each thing it still wants, how
 * many it has, how many OMORI carries, and where its LOST DATA is); her REMOTE EXECUTOR, taken, shown to her, used, told
 * about; PYREFLY FOREST's way in; then her shop. If it takes "Mari?" along, and she isn't following, she says so; out of the
 * forest, if it is there, how to go back.
 */
public final class MariAdvice {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.advice.story.";
    /** Steps that can be taken from anywhere: nothing about going back to the forest. */
    private static final Set<String> ANYWHERE = Set.of("recycling", "executor_use", "shop", "done");
    /** Steps that don't happen without her following OMORI, near it. */
    private static final Set<String> TOGETHER = Set.of("start", "met", "portal", "lemonade", "mailbox", "ladder", "tv", "spiders", "drowning");

    private MariAdvice() {
    }

    /** What she says if asked for advice now (a line or a few). */
    public static List<Component> of(ServerPlayer player) {
        List<Component> lines = new ArrayList<>();
        boolean away = !Headspace.isIn(player.level());
        String step = step(player);
        boolean back;
        if (step == null) {
            back = needs(player, away, lines);
        } else {
            lines.add(line(step));
            if (step.equals("pyrefly") && MariShop.stage(player.server) == MariShop.Stage.OPEN) {
                lines.add(line("shop"));
            }
            if (TOGETHER.contains(step) && !following(player)) {
                lines.add(line("follow_me"));
            }
            back = !ANYWHERE.contains(step);
        }
        if (away && back) {
            lines.add(line("go_back"));
            lines.add(line("go_back_stump"));
        }
        return lines;
    }

    /** What comes next, as one line of hers; null: what the machine still wants, its list seen. */
    @Nullable
    private static String step(ServerPlayer player) {
        MinecraftServer server = player.server;
        ForestStory.Stage stage = ForestStory.stage(server);
        if (stage.ordinal() < ForestStory.Stage.VISITED.ordinal()) {
            // (MET: look round; WARNED: back to the playground's middle; then the machine, the mirror, the way out.)
            return stage.name().toLowerCase(Locale.ROOT);
        }
        RecycleMachine.Wanted wanted = RecycleMachine.wanted(player);
        if (wanted != null && wanted.recycling()) {
            return "recycling";
        }
        // The train station back: MARI's lemonade stand first (before what the machine asks for next), until her shop.
        boolean station = ForestSegments.open(server, 105);
        if (station) {
            switch (MariShop.stage(server)) {
                case NONE -> {
                    return "lemonade";
                }
                case STAND -> {
                    return "lemonade_stand";
                }
                case TAKEN -> {
                    return "lemonade_taken";
                }
                case BACK -> {
                    return "mailbox";
                }
                default -> {
                }
            }
        }
        int request = RecycleMachine.request(server);
        // The long ladder back, the machine waiting for what TV GIRL is to type into it.
        if (request == RecycleMachine.TV_GIRLS_REQUEST && !RecycleMachine.typedIn(server)) {
            switch (LadderStory.tvStep(player)) {
                case LADDER -> {
                    return Headspace.overcome(player, HsFear.Kind.HEIGHTS) ? "ladder_climb" : "ladder";
                }
                case TALK -> {
                    return "tv";
                }
                case CORD -> {
                    return "tv_cord";
                }
                case MONITORS -> {
                    return "tv_monitors";
                }
                default -> {
                }
            }
        }
        // Her REMOTE EXECUTOR out of the machine (whoever has it: to her with it, tried out, told about).
        if (request > RecycleMachine.TV_GIRLS_REQUEST) {
            if (!RemoteExecutor.has(player)) {
                if (request == RecycleMachine.TV_GIRLS_REQUEST + 1) {
                    return "executor_take";
                }
            } else {
                ExecutorData executor = RemoteExecutor.data(player);
                if (!executor.talked()) {
                    return "executor_tv";
                }
                if (!executor.used()) {
                    return "executor_use";
                }
                if (!executor.bragged()) {
                    return "executor_brag";
                }
            }
        }
        // PYREFLY FOREST back: its web first, with her (before what the machine asks for next).
        if (ForestSegments.open(server, Headspace.WEB_MAP) && !Headspace.overcome(player, HsFear.Kind.SPIDERS)) {
            return "spiders";
        }
        if (wanted != null) {
            return wanted.seen() ? null : "new_request";
        }
        // The machine wants nothing more: what it brought back last (the beach: its pier, with her; the sea under it), then
        // PYREFLY FOREST, then her shop.
        if (ForestSegments.open(server, com.omori.omorimod.deepwell.DeepWell.BEACH_MAP)) {
            if (!Headspace.overcome(player, HsFear.Kind.DROWNING)) {
                return "drowning";
            }
            return com.omori.omorimod.deepwell.DeepWell.visited(player) ? "deep_well" : "dive";
        }
        if (ForestSegments.open(server, Headspace.WEB_MAP)) {
            return "pyrefly";
        }
        return station ? "shop" : "done";
    }

    /** What the machine still wants, and where to get it. Whether anything of that is to be done in the forest. */
    private static boolean needs(ServerPlayer player, boolean away, List<Component> lines) {
        RecycleMachine.Wanted wanted = RecycleMachine.wanted(player);
        boolean tvGirls = RecycleMachine.request(player.server) == RecycleMachine.TV_GIRLS_REQUEST;
        lines.add(line("needs"));
        boolean ready = true, others = false, lostData = false;
        for (int i = 0; i < wanted.names().size(); i++) {
            int left = wanted.needed()[i] - wanted.given()[i];
            if (left <= 0) {
                continue;
            }
            boolean short_ = wanted.carried()[i] < left;
            ready &= !short_;
            // (Hers asks first for the LOST DATA only KITE KID has now.)
            boolean kiteKids = tvGirls && i == 0 && !com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player);
            lostData |= short_ && kiteKids;
            others |= short_ && !kiteKids;
            lines.add(Component.translatable(KEY + (wanted.carried()[i] > 0 ? "need" : "need_none"), wanted.names().get(i),
                    wanted.given()[i], wanted.needed()[i], wanted.carried()[i]));
        }
        if (ready) {
            lines.add(line("needs_ready"));
        }
        if (lostData) {
            lines.add(line("lost_data"));
        }
        if (others) {
            lines.add(line(away ? "needs_find_here" : "needs_find"));
        }
        return ready || lostData;
    }

    /** Whether "Mari?" is following that player. */
    private static boolean following(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        return mari != null && player.getUUID().equals(mari.owner());
    }

    private static Component line(String key) {
        return Component.translatable(KEY + key);
    }
}
