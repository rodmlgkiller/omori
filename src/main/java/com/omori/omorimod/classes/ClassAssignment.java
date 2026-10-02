package com.omori.omorimod.classes;

import com.omori.omorimod.OmoriMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Map;

/** Server-side class change pipeline (SporeAdds' ClassAssignmentUtil.applyClass, without the SporeAdds-only steps). */
public final class ClassAssignment {

    public enum Result { SUCCESS, ALREADY_HAS, INVALID_IDENTIFIER, INVALID_SUBCLASS }

    /** Scoreboard team per class. Classes not listed here (e.g. "none") are just removed from their team. */
    private static final Map<String, String> CLASS_TEAMS = Map.of(
            "omori", "omori"
    );

    private ClassAssignment() {
    }

    public static Result applyClass(ServerPlayer player, String requestedIdentifier, String subclass) {
        ClassData data = ClassUtil.get(player);
        String previousIdentifier = data.getIdentifier();

        if (requestedIdentifier.equals(previousIdentifier) && subclass.equals(data.getSubclass())) {
            return Result.ALREADY_HAS;
        }
        if (!ClassData.VALID_IDS.contains(requestedIdentifier)) {
            return Result.INVALID_IDENTIFIER;
        }
        if (!ClassData.isValidSubclass(requestedIdentifier, subclass)) {
            return Result.INVALID_SUBCLASS;
        }

        ClassUtil.setIdentifierAndSync(player, requestedIdentifier);
        ClassUtil.setSubclassAndSync(player, subclass);
        assignTeamByClass(player, requestedIdentifier);
        OmoriClassRules.onClassChanged(player, previousIdentifier, requestedIdentifier);

        player.sendSystemMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".class.updated",
                displayName(requestedIdentifier, subclass)));
        return Result.SUCCESS;
    }

    public static String displayName(String identifier, String subclass) {
        return ClassData.NONE.equals(subclass) ? identifier : identifier + " - " + subclass;
    }

    private static void assignTeamByClass(ServerPlayer player, String identifier) {
        ServerScoreboard scoreboard = player.server.getScoreboard();
        scoreboard.removePlayerFromTeam(player.getScoreboardName());

        String teamName = CLASS_TEAMS.get(identifier);
        if (teamName == null) {
            return;
        }

        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
    }
}
