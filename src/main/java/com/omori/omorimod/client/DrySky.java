package com.omori.omorimod.client;

import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Vast Forest's sky losing its colour where the trees dry up on the way to BASIL's house (the user, 2026-12-16: "cuando
 * el jugador omori entre a la zona a la que empiezan a haber arboles secos y segun la etapa de la zona y cuanto mas dentro
 * de la zona mas aumente un filto de color gris ligeramente marron al cielo"): the same sky in a slightly brown grey
 * (space_dry.png, tools/church/BasilStages.sky) over it, the more of it the further in and the later the stage
 * (BasilStage): none before that; for OMORI's eyes only.
 */
public final class DrySky {

    public static final ResourceLocation SPACE = OmoriSprites.rl("textures/neighbors/space_dry.png");
    /** How much of it at the very inside (BASIL's door), by stage. */
    private static final float[] MOST = {0, 0.5F, 1};
    /** The path's rows of tiles where its trees begin to dry and where all are (tools/church/BasilStages.DIE_FROM, DIE_TO). */
    private static final float FROM = 8, TO = 52;
    /** How much of it all has come by the path's end; the rest comes in the cave, from its way in (row) to the shoe's door. */
    private static final float PATH_END = 0.92F, CAVE_IN = 31, CAVE_DOOR = 13;
    /** How fast it goes to what it should be when that changes by itself (a second and a bit); from a jump so far (blocks), at once. */
    private static final float EASE_MS = 500, JUMP = 8;

    private static float shown;
    private static long lastMs;
    private static double lastX, lastZ;

    private DrySky() {
    }

    /** How much of the sky is grey for the player now (0 to 1), eased. Once a frame. */
    static float amount(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.level.dimension() != Headspace.LEVEL) {
            return shown = 0;
        }
        double x = Mth.lerp(partialTick, player.xo, player.getX()), z = Mth.lerp(partialTick, player.zo, player.getZ());
        float wanted = JuiceUtil.isOmori(player) ? at(BasilStage.seen(), x, player.getY(), z) : 0;
        long now = Util.getMillis();
        boolean jumped = Math.abs(x - lastX) > JUMP || Math.abs(z - lastZ) > JUMP;
        shown = jumped ? wanted : Mth.lerp(1 - (float) Math.exp(-(now - lastMs) / EASE_MS), shown, wanted);
        lastMs = now;
        lastX = x;
        lastZ = z;
        return shown;
    }

    /** How grey the sky is at a place of the world, at a stage. */
    public static float at(int stage, double x, double y, double z) {
        int id = stage > 0 ? Headspace.mapAt(x, y, z) : -1;
        if (id != BasilStage.PATH && id != BasilStage.CAVE && id != BasilStage.HOUSE) {
            return 0;
        }
        float row = (float) (z - HsWorld.placement(id).blockZ(0)) / 2, in;
        if (id == BasilStage.PATH) {
            in = PATH_END * Mth.clamp((row - FROM) / (TO - FROM), 0, 1);
        } else if (id == BasilStage.CAVE) {
            in = PATH_END + (1 - PATH_END) * Mth.clamp((CAVE_IN - row) / (CAVE_IN - CAVE_DOOR), 0, 1);
        } else {
            in = 1;
        }
        return MOST[stage] * in;
    }

    /** For tests. */
    public static float shownForTests() {
        return shown;
    }
}
