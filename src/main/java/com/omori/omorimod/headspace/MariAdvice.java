package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.recycle.RecycleMachine;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * "Mari?"'s ADVICE: one, for where the story is, to put OMORI on its way: what the Vast Forest's story waits for
 * (ForestStory); once the train station is back, MARI's lemonade stand until her shop is open; then what the RECYCLING
 * MACHINE asks for (once someone has looked at its list: each thing it still wants, how many it has, how many OMORI
 * carries); then what comes after.
 */
public final class MariAdvice {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.advice.story.";

    private MariAdvice() {
    }

    /** What she says if asked for advice now (a line or a few). */
    public static List<Component> of(ServerPlayer player) {
        List<Component> lines = new ArrayList<>();
        ForestStory.Stage stage = ForestStory.stage(player.server);
        if (stage.ordinal() < ForestStory.Stage.VISITED.ordinal()) {
            // (MET: look round; WARNED: back to the playground's middle; then the machine, the mirror, the way out.)
            lines.add(line(stage.name().toLowerCase(java.util.Locale.ROOT)));
            return lines;
        }
        // The train station back: MARI's lemonade stand first (before what the machine asks for next), until her shop.
        boolean station = ForestSegments.open(player.server, 105);
        if (station && MariShop.stage(player.server) != MariShop.Stage.OPEN) {
            lines.add(line(switch (MariShop.stage(player.server)) {
                case NONE -> "lemonade";
                case STAND, TAKEN -> "lemonade_stand";
                default -> "mailbox";
            }));
            return lines;
        }
        RecycleMachine.Wanted wanted = RecycleMachine.wanted(player);
        if (wanted != null) {
            if (wanted.recycling()) {
                lines.add(line("recycling"));
            } else if (!wanted.seen()) {
                lines.add(line("new_request"));
            } else {
                lines.add(line("needs"));
                boolean ready = true;
                for (int i = 0; i < wanted.names().size(); i++) {
                    int left = wanted.needed()[i] - wanted.given()[i];
                    if (left <= 0) continue;
                    ready &= wanted.carried()[i] >= left;
                    lines.add(Component.translatable(KEY + (wanted.carried()[i] > 0 ? "need" : "need_none"), wanted.names().get(i),
                            wanted.given()[i], wanted.needed()[i], wanted.carried()[i]));
                }
                lines.add(line(ready ? "needs_ready" : "needs_find"));
            }
            return lines;
        }
        // The machine wants nothing more: what comes after (MARI's shop).
        lines.add(line(station ? "shop" : "done"));
        return lines;
    }

    private static Component line(String key) {
        return Component.translatable(KEY + key);
    }
}
