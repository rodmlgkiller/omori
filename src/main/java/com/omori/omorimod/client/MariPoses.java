package com.omori.omorimod.client;

import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.headspace.MariPicnic;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

/**
 * "Mari?" in her picnic's fight (headspace/MariPicnic): down on one knee by her basket, leaning over it, her right arm
 * reaching into it, rummaging, out again with a thing in her hand, up again (MariEntity#gatherAt); each throw overarm,
 * her arm back first, then over (MariEntity#throwAt). Her knees and elbows bending as BentLimbs draws them (her
 * renderer's layer, MariRenderer), all of her lower as she kneels.
 */
public final class MariPoses {

    private MariPoses() {
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** At her basket: ticks since she knelt there (with the partial tick), or -1. */
    private static float gathering(MariEntity mari, float partialTick) {
        long at = mari.gatherAt();
        return at < 0 ? -1 : (mari.level().getGameTime() - at) + partialTick;
    }

    /** How far down on her knee she is at {@code t} ticks from kneeling: down, then up again at the end. */
    private static float kneel(float t) {
        return ease(t / MariPicnic.KNELT) * (1 - ease((t - (MariPicnic.GATHER_TICKS - 8)) / 8F));
    }

    /** Her legs on one knee, {@code k} of the way down (as DefeatClient's on one knee: her right on the ground). */
    private static float[] legs(float k) {
        return new float[]{k * DefeatClient.KNEEL_BACK_THIGH, k * DefeatClient.KNEEL_BACK_KNEE, k * DefeatClient.KNEEL_FRONT_THIGH,
                k * DefeatClient.KNEEL_FRONT_KNEE};
    }

    /** How far down she is drawn (blocks): on one knee by her basket. */
    public static float drop(MariEntity mari, float partialTick) {
        float t = gathering(mari, partialTick);
        return t < 0 ? 0 : DefeatClient.drop(legs(kneel(t)));
    }

    /** DefeatClient.pose: her pose now (what bends: BentLimbs), or null. */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        if (!(entity instanceof MariEntity mari)) {
            return null;
        }
        // (Her model is hers alone: what a pose of hers hid, shown again.)
        model.rightLeg.visible = model.leftLeg.visible = model.rightArm.visible = model.leftArm.visible = true;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = player.rightSleeve.visible = player.leftSleeve.visible = true;
        }
        float partial = ageInTicks - entity.tickCount;
        float t = gathering(mari, partial);
        if (t < 0) {
            throwPose(model, mari, partial);
            return null;
        }
        float k = kneel(t);
        // Her right arm into the basket, rummaging there; out with a thing, held before her, as she gets up.
        float in = ease((t - 2) / 6F) * (1 - ease((t - MariPicnic.TAKE_OUT) / 5F));
        float held = ease((t - MariPicnic.TAKE_OUT) / 5F) * (1 - ease((t - (MariPicnic.GATHER_TICKS - 6)) / 6F));
        float rummage = Mth.sin((t - 8) * 1.1F) * in, turn = Mth.sin((t - 8) * 0.7F) * in;
        float[] legs = legs(k);
        model.rightLeg.xRot = legs[0];
        model.leftLeg.xRot = legs[2];
        model.rightLeg.yRot = model.leftLeg.yRot = 0;
        model.rightLeg.zRot = 0.04F * k;
        model.leftLeg.zRot = -0.04F * k;
        // Leaning over the basket, a little more as she reaches into it.
        DefeatClient.bend(model, k * (0.45F + 0.1F * in + 0.03F * rummage));
        float rx = Mth.lerp(in, model.rightArm.xRot, -1.2F + 0.12F * rummage);
        float ry = Mth.lerp(in, model.rightArm.yRot, -0.1F + 0.12F * turn);
        float rz = Mth.lerp(in, model.rightArm.zRot, 0.05F);
        model.rightArm.xRot = Mth.lerp(held, rx, -0.55F);
        model.rightArm.yRot = Mth.lerp(held, ry, -0.3F);
        model.rightArm.zRot = Mth.lerp(held, rz, 0);
        // Her left hand on her left knee.
        model.leftArm.xRot = Mth.lerp(k, model.leftArm.xRot, -0.45F);
        model.leftArm.yRot = Mth.lerp(k, model.leftArm.yRot, 0.15F);
        model.leftArm.zRot = Mth.lerp(k, model.leftArm.zRot, -0.05F);
        model.hat.copyFrom(model.head);
        float rightElbow = Mth.lerp(held, (-0.25F + 0.15F * Mth.sin((t - 8) * 0.9F + 1)) * in, -1.0F), leftElbow = -0.2F * k;
        model.rightLeg.visible = model.leftLeg.visible = model.rightArm.visible = model.leftArm.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = player.rightSleeve.visible = player.leftSleeve.visible = false;
        }
        return new float[]{legs[1], legs[3], rightElbow, leftElbow, 1};
    }

    /** A throw: her right arm back over her shoulder, then over and down at whoever it goes to, then back. */
    private static void throwPose(HumanoidModel<?> model, MariEntity mari, float partialTick) {
        long at = mari.throwAt();
        if (at < 0) {
            return;
        }
        float u = (mari.level().getGameTime() - at) + partialTick;
        if (u < -MariPicnic.WIND_UP || u > 9) {
            return;
        }
        float x, w;
        if (u < 0) {
            // Back.
            w = ease((u + MariPicnic.WIND_UP) / MariPicnic.WIND_UP);
            x = -2.7F;
        } else if (u < 3) {
            // Over.
            w = 1;
            x = Mth.lerp(ease(u / 3), -2.7F, -0.35F);
        } else {
            // And down again.
            w = 1 - ease((u - 3) / 6);
            x = -0.35F;
        }
        float over = u < 0 ? 0 : u < 3 ? ease(u / 3) : 1 - ease((u - 3) / 6);
        // (Leaning into it as it goes.)
        DefeatClient.bend(model, 0.15F * over);
        model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, x);
        model.rightArm.yRot = Mth.lerp(w, model.rightArm.yRot, 0);
        model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, u < 0 ? 0.12F : 0);
        // Her left out before her, for balance.
        model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, -0.6F);
        model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, -0.1F);
        model.hat.copyFrom(model.head);
    }
}
