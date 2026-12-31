package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.client.StrangerDuelClient;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import static com.omori.omorimod.client.stranger.LastStandDraw.ease;

/**
 * As STRANGER falls at its last stand, its SOMETHING hauls it to the middle of the stage (the user, 2026-12-31: "que
 * something arrastre a stranger siempre a la misma posicion cuando este caiga al suelo"): three of its tendrils out of
 * its back, thrown over to there in an arch and into the boards past that place, one straight on and one to each side;
 * drawn tight, and STRANGER pulled along them, each shorter and shorter; drawn back in as it pushes itself up there and
 * its shelter's own come out over it (LashRenderer). All by the clock the server gives (stranger/StrangerLastStand#hauled).
 */
final class LastStandHaul {

    /**
     * Ticks from its fall: the first is out; each next this much later; how long one takes to get to the boards; how
     * long they take to be drawn tight once in them; and, there, to be drawn back in.
     */
    private static final float OUT = 1.5F, EACH = 0.8F, REACHES = 5.5F, TIGHT = 3, IN = 9;
    /** How thick one is at its root (blocks), and how far under the boards its end is. */
    private static final float THICK = 0.3F;
    private static final double UNDER = 0.3;

    private LastStandHaul() {
    }

    /** Those tendrils; how many. */
    static int draw(ClientLevel level, MultiBufferSource buffers, PoseStack pose, Vec3 camera, float partial) {
        int haul = LastStandClient.haul();
        float h = LastStandClient.haulAge(partial);
        if (haul <= 0 || h < 0) {
            return 0;
        }
        float there = h - StrangerLastStand.HAUL_FALLS - haul;
        Entity stranger = level.getEntity(LastStandClient.stranger());
        if (there >= IN || stranger == null) {
            return 0;
        }
        Vec3 from = LastStandClient.hauledFrom(), to = LastStandClient.center();
        // (Out of its SOMETHING's back, as it is drawn; over its hips, if that has not been.)
        Vec3 hips = stranger.getPosition(partial).add(0, LastStandWhips.HIPS, 0), seen = StrangerDuelClient.backSeen();
        Vec3 root = seen != null && seen.distanceToSqr(hips) < 2.25 ? seen : hips;
        Vec3 min = LastStandClient.min(), max = LastStandClient.max();
        float tight = ease((h - StrangerLastStand.HAUL_STRIKES) / TIGHT), in = there <= 0 ? 0 : ease(there / IN);
        int drawn = 0;
        for (int i = 0; i < StrangerLastStand.HAUL_TENDRILS; i++) {
            float reach = ease((h - OUT - i * EACH) / REACHES) * (1 - in);
            if (reach <= 0.01F) {
                continue;
            }
            Vec3 into = StrangerLastStand.anchor(from, to, i);
            Vec3 tip = new Vec3(into.x, to.y - UNDER, into.z).subtract(root);
            double far = Math.hypot(tip.x, tip.z);
            Vec3 out = far < 1e-3 ? new Vec3(1, 0, 0) : new Vec3(tip.x / far, 0, tip.z / far), across = new Vec3(-out.z, 0, out.x);
            // Thrown out in an arch, each a little to its own side; tight, all but straight from its back to the boards,
            // and shaking with its weight.
            double side = i == 0 ? 0.15 : i == 1 ? 1 : -1;
            double high = Mth.lerp(tight, Math.min(2.4, 0.7 + far * 0.2), 0.16 + Math.min(0.2, far * 0.02));
            double bow = Mth.lerp(tight, Math.min(1.1, 0.3 + far * 0.08), 0.05) * side;
            double shake = tight * (1 - in) * 0.045 * Math.sin(h * 2.7 + i * 2.1);
            Vec3 first = out.scale(far * 0.3).add(across.scale(bow + shake)).add(0, tip.y * 0.3 + high, 0);
            Vec3 second = out.scale(far * 0.72).add(across.scale(bow * 0.7 - shake)).add(0, tip.y * 0.72 + high * 0.75, 0);
            int parts = Mth.clamp((int) (10 + far), 12, 26);
            LastStandDraw.tendril(buffers, pose, camera, root, h * 0.5F + i * 5, new Vec3[]{Vec3.ZERO, first, second, tip}, THICK, reach,
                    min.y - 3, max.y + 3, parts, 31 + i * 7);
            drawn++;
        }
        return drawn;
    }
}
