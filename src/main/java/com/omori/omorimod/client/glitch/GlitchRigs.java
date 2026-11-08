package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.glitch.GlitchGhostBunny;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchMob;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;

import java.util.Arrays;
import java.util.List;

/**
 * The Minecraft halves: each its mob's own model (its parts as Minecraft has them), moved as Minecraft moves it, in a
 * model's space (y down from 1.5 blocks up, as LivingEntityRenderer draws one).
 */
final class GlitchRigs {

    private GlitchRigs() {
    }

    static Rig of(GlitchKind kind, EntityRendererProvider.Context context) {
        return switch (kind) {
            case SPROUT_MOLE -> new Creeper(context.bakeLayer(ModelLayers.CREEPER));
            case FOREST_BUNNY -> new Rabbit(context.bakeLayer(ModelLayers.RABBIT));
            case DUST_BUNNY -> new Rig(context.bakeLayer(ModelLayers.SLIME), "cube", "right_eye", "left_eye", "mouth");
            case BUG_BUNNY -> new Spider(context.bakeLayer(ModelLayers.SPIDER));
            case GHOST_BUNNY -> new Vex(context.bakeLayer(ModelLayers.VEX));
            case GINGERDEAD_MAN -> new Humanoid(context.bakeLayer(ModelLayers.HUSK), Humanoid.Arms.ZOMBIE);
            case POTTED_PLANT -> new Humanoid(context.bakeLayer(ModelLayers.BOGGED), Humanoid.Arms.BOW);
            case REVERSE_MERMAID -> new Humanoid(context.bakeLayer(ModelLayers.DROWNED), Humanoid.Arms.ZOMBIE);
            case SQUIZZARD -> new Witch(context.bakeLayer(ModelLayers.WITCH));
            case WATERMELON_MIMIC -> new Shulker(context.bakeLayer(ModelLayers.SHULKER));
            case SHADY_MOLE -> new Illager(context.bakeLayer(ModelLayers.PILLAGER));
            case RABBIT -> new Humanoid(context.bakeLayer(ModelLayers.ENDERMAN), Humanoid.Arms.ENDERMAN);
            case FISH_BUNNY -> new Pufferfish(context.bakeLayer(ModelLayers.PUFFERFISH_BIG));
            case MUSSEL -> new Turtle(context.bakeLayer(ModelLayers.TURTLE));
            case SHARK_FIN -> new Dolphin(context.bakeLayer(ModelLayers.DOLPHIN));
            case SNALEY -> new Squid(context.bakeLayer(ModelLayers.GLOW_SQUID));
        };
    }

    /**
     * A humanoid's model (a husk's, a bogged's, a drowned's, an enderman's): walking as HumanoidModel walks; arms out as a
     * zombie's, a bow drawn when aggressive, or an enderman's long ones hanging.
     */
    static final class Humanoid extends Rig {
        enum Arms {ZOMBIE, BOW, ENDERMAN}

        private final Arms arms;
        private final ModelPart head, hat, body, rightArm, leftArm, rightLeg, leftLeg;

        Humanoid(ModelPart root, Arms arms) {
            super(root);
            this.arms = arms;
            head = root.getChild("head");
            hat = root.getChild("hat");
            body = root.getChild("body");
            rightArm = root.getChild("right_arm");
            leftArm = root.getChild("left_arm");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            reset();
            boolean aggressive = glitch != null && glitch.isAggressive();
            float attack = glitch != null ? glitch.getAttackAnim(partialTick) : 0;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            float swing = walk * 0.6662F;
            rightArm.xRot = Mth.cos(swing + Mth.PI) * walkSpeed;
            leftArm.xRot = Mth.cos(swing) * walkSpeed;
            rightLeg.xRot = Mth.cos(swing) * 1.4F * walkSpeed;
            leftLeg.xRot = Mth.cos(swing + Mth.PI) * 1.4F * walkSpeed;
            switch (arms) {
                case ZOMBIE -> net.minecraft.client.model.AnimationUtils.animateZombieArms(leftArm, rightArm, aggressive, attack, age);
                case BOW -> {
                    if (aggressive) {
                        rightArm.yRot = -0.1F + head.yRot;
                        leftArm.yRot = 0.1F + head.yRot + 0.4F;
                        rightArm.xRot = -Mth.HALF_PI + head.xRot;
                        leftArm.xRot = -Mth.HALF_PI + head.xRot;
                    }
                    net.minecraft.client.model.AnimationUtils.bobArms(rightArm, leftArm, age);
                }
                case ENDERMAN -> {
                    rightArm.xRot = Mth.clamp(rightArm.xRot * 0.5F, -0.4F, 0.4F);
                    leftArm.xRot = Mth.clamp(leftArm.xRot * 0.5F, -0.4F, 0.4F);
                    rightLeg.xRot = Mth.clamp(rightLeg.xRot * 0.5F, -0.4F, 0.4F);
                    leftLeg.xRot = Mth.clamp(leftLeg.xRot * 0.5F, -0.4F, 0.4F);
                    if (attack > 0) {
                        rightArm.xRot -= Mth.sin(attack * Mth.PI) * 1.4F;
                    }
                    if (aggressive) {
                        // (Its mouth open, as a creepy enderman's.)
                        head.y -= 5;
                    }
                }
            }
            hat.copyFrom(head);
        }

        /** Posed as another humanoid model (its outer layer's: the bogged's mushrooms, the drowned's seaweed). */
        @Override
        void copyPose(Rig from) {
            if (from instanceof Humanoid other) {
                head.copyFrom(other.head);
                hat.copyFrom(other.hat);
                body.copyFrom(other.body);
                rightArm.copyFrom(other.rightArm);
                leftArm.copyFrom(other.leftArm);
                rightLeg.copyFrom(other.rightLeg);
                leftLeg.copyFrom(other.leftLeg);
            }
        }
    }

    /** A witch's model (its hat, its nose): walking as a villager does, arms crossed. */
    private static final class Witch extends Rig {
        private final ModelPart head, nose, rightLeg, leftLeg;

        Witch(ModelPart root) {
            super(root);
            head = root.getChild("head");
            nose = head.getChild("nose");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            rightLeg.xRot = Mth.cos(walk * 0.6662F) * 1.4F * walkSpeed * 0.5F;
            leftLeg.xRot = Mth.cos(walk * 0.6662F + Mth.PI) * 1.4F * walkSpeed * 0.5F;
            // Casting: its nose twitches (as a witch's drinking).
            nose.xRot = glitch != null && glitch.isAggressive() ? Mth.sin(age * 0.8F) * 0.2F : 0;
        }
    }

    /** A pillager's model: arms crossed; aiming its (unseen) crossbow when aggressive. */
    private static final class Illager extends Rig {
        private final ModelPart head, arms, rightArm, leftArm, rightLeg, leftLeg;

        Illager(ModelPart root) {
            super(root);
            head = root.getChild("head");
            head.getChild("hat").visible = false;
            arms = root.getChild("arms");
            rightArm = root.getChild("right_arm");
            leftArm = root.getChild("left_arm");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            rightLeg.xRot = Mth.cos(walk * 0.6662F) * 1.4F * walkSpeed * 0.5F;
            leftLeg.xRot = Mth.cos(walk * 0.6662F + Mth.PI) * 1.4F * walkSpeed * 0.5F;
            boolean aiming = glitch != null && glitch.isAggressive();
            arms.visible = !aiming;
            rightArm.visible = leftArm.visible = aiming;
            if (aiming) {
                net.minecraft.client.model.AnimationUtils.animateCrossbowHold(rightArm, leftArm, head, true);
            }
        }
    }

    /** A shulker's model: its lid up as far as the glitch is open, its head looking out. */
    private static final class Shulker extends Rig {
        private final ModelPart lid, head;

        Shulker(ModelPart root) {
            super(root, "lid", "base", "head");
            lid = root.getChild("lid");
            head = root.getChild("head");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            float peek = glitch instanceof com.omori.omorimod.glitch.GlitchWatermelonMimic mimic ? mimic.peek(partialTick) : 0;
            // (ShulkerModel's.)
            float turn = (0.5F + peek) * Mth.PI, f2 = -1 + Mth.sin(turn), f3 = turn > Mth.PI ? Mth.sin(age * 0.1F) * 0.7F : 0;
            lid.setPos(0, 16 + Mth.sin(turn) * 8 + f3, 0);
            lid.yRot = peek > 0.3F ? f2 * f2 * f2 * f2 * Mth.PI * 0.125F : 0;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            head.yRot = headYaw * Mth.DEG_TO_RAD;
        }
    }

    /** A mob's model: its parts drawn, as they are now. */
    static class Rig {
        final ModelPart root;
        final List<ModelPart> parts;

        Rig(ModelPart root, String... parts) {
            this.root = root;
            this.parts = parts.length == 0 ? List.of(root) : Arrays.stream(parts).map(root::getChild).toList();
        }

        void reset() {
            root.getAllParts().forEach(ModelPart::resetPose);
        }

        /** Its parts posed as another model's (the same parts, in order: the creeper's charge over the creeper). */
        void copyPose(Rig from) {
            for (int i = 0; i < Math.min(parts.size(), from.parts.size()); i++) {
                parts.get(i).copyFrom(from.parts.get(i));
            }
        }

        /** Moved as Minecraft moves its mob (walk: limb swing, its speed; age in ticks; head turn in degrees). */
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
        }

        void render(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            for (ModelPart part : parts) {
                part.render(pose, out, light, overlay, colour);
            }
        }
    }

    private static final class Creeper extends Rig {
        private final ModelPart head, rightHind, leftHind, rightFront, leftFront;

        Creeper(ModelPart root) {
            super(root, "head", "body", "right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg");
            head = root.getChild("head");
            rightHind = root.getChild("right_hind_leg");
            leftHind = root.getChild("left_hind_leg");
            rightFront = root.getChild("right_front_leg");
            leftFront = root.getChild("left_front_leg");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            rightHind.xRot = Mth.cos(walk * 0.6662F) * 1.4F * walkSpeed;
            leftHind.xRot = Mth.cos(walk * 0.6662F + Mth.PI) * 1.4F * walkSpeed;
            rightFront.xRot = Mth.cos(walk * 0.6662F + Mth.PI) * 1.4F * walkSpeed;
            leftFront.xRot = Mth.cos(walk * 0.6662F) * 1.4F * walkSpeed;
        }
    }

    private static final class Rabbit extends Rig {
        private final ModelPart leftFoot, rightFoot, leftHaunch, rightHaunch, leftFront, rightFront, head, rightEar, leftEar, nose;

        Rabbit(ModelPart root) {
            super(root, "left_hind_foot", "right_hind_foot", "left_haunch", "right_haunch", "body", "left_front_leg", "right_front_leg",
                    "head", "right_ear", "left_ear", "tail", "nose");
            leftFoot = root.getChild("left_hind_foot");
            rightFoot = root.getChild("right_hind_foot");
            leftHaunch = root.getChild("left_haunch");
            rightHaunch = root.getChild("right_haunch");
            leftFront = root.getChild("left_front_leg");
            rightFront = root.getChild("right_front_leg");
            head = root.getChild("head");
            rightEar = root.getChild("right_ear");
            leftEar = root.getChild("left_ear");
            nose = root.getChild("nose");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            float pitch = headPitch * Mth.DEG_TO_RAD, yaw = headYaw * Mth.DEG_TO_RAD;
            nose.xRot = head.xRot = rightEar.xRot = leftEar.xRot = pitch;
            nose.yRot = head.yRot = yaw;
            rightEar.yRot = yaw - Mth.PI / 12;
            leftEar.yRot = yaw + Mth.PI / 12;
            // A hop: its legs out and back (as Rabbit#getJumpCompletion, from how long it has been off the ground).
            float hop = glitch != null && glitch.airTicks > 0 ? Mth.sin(Math.min((glitch.airTicks + partialTick) / 10F, 1) * Mth.PI) : 0;
            leftHaunch.xRot = rightHaunch.xRot = (hop * 50 - 21) * Mth.DEG_TO_RAD;
            leftFoot.xRot = rightFoot.xRot = hop * 50 * Mth.DEG_TO_RAD;
            leftFront.xRot = rightFront.xRot = (hop * -40 - 11) * Mth.DEG_TO_RAD;
        }

        @Override
        void render(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            // (RabbitModel's own size.)
            pose.pushPose();
            pose.scale(0.6F, 0.6F, 0.6F);
            pose.translate(0, 1, 0);
            super.render(pose, out, light, overlay, colour);
            pose.popPose();
        }
    }

    private static final class Spider extends Rig {
        private final ModelPart head, rightHind, leftHind, rightMiddleHind, leftMiddleHind, rightMiddleFront, leftMiddleFront, rightFront, leftFront;

        Spider(ModelPart root) {
            super(root, "head", "body0", "body1", "right_hind_leg", "left_hind_leg", "right_middle_hind_leg", "left_middle_hind_leg",
                    "right_middle_front_leg", "left_middle_front_leg", "right_front_leg", "left_front_leg");
            head = root.getChild("head");
            rightHind = root.getChild("right_hind_leg");
            leftHind = root.getChild("left_hind_leg");
            rightMiddleHind = root.getChild("right_middle_hind_leg");
            leftMiddleHind = root.getChild("left_middle_hind_leg");
            rightMiddleFront = root.getChild("right_middle_front_leg");
            leftMiddleFront = root.getChild("left_middle_front_leg");
            rightFront = root.getChild("right_front_leg");
            leftFront = root.getChild("left_front_leg");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            // (SpiderModel's.)
            rightHind.zRot = -Mth.PI / 4;
            leftHind.zRot = Mth.PI / 4;
            rightMiddleHind.zRot = -0.58119464F;
            leftMiddleHind.zRot = 0.58119464F;
            rightMiddleFront.zRot = -0.58119464F;
            leftMiddleFront.zRot = 0.58119464F;
            rightFront.zRot = -Mth.PI / 4;
            leftFront.zRot = Mth.PI / 4;
            rightHind.yRot = Mth.PI / 4;
            leftHind.yRot = -Mth.PI / 4;
            rightMiddleHind.yRot = Mth.PI / 8;
            leftMiddleHind.yRot = -Mth.PI / 8;
            rightMiddleFront.yRot = -Mth.PI / 8;
            leftMiddleFront.yRot = Mth.PI / 8;
            rightFront.yRot = -Mth.PI / 4;
            leftFront.yRot = Mth.PI / 4;
            float a = -(Mth.cos(walk * 0.6662F * 2) * 0.4F) * walkSpeed;
            float b = -(Mth.cos(walk * 0.6662F * 2 + Mth.PI) * 0.4F) * walkSpeed;
            float c = -(Mth.cos(walk * 0.6662F * 2 + Mth.PI / 2) * 0.4F) * walkSpeed;
            float d = -(Mth.cos(walk * 0.6662F * 2 + Mth.PI * 3 / 2) * 0.4F) * walkSpeed;
            float e = Math.abs(Mth.sin(walk * 0.6662F) * 0.4F) * walkSpeed;
            float f = Math.abs(Mth.sin(walk * 0.6662F + Mth.PI) * 0.4F) * walkSpeed;
            float g = Math.abs(Mth.sin(walk * 0.6662F + Mth.PI / 2) * 0.4F) * walkSpeed;
            float h = Math.abs(Mth.sin(walk * 0.6662F + Mth.PI * 3 / 2) * 0.4F) * walkSpeed;
            rightHind.yRot += a;
            leftHind.yRot += -a;
            rightMiddleHind.yRot += b;
            leftMiddleHind.yRot += -b;
            rightMiddleFront.yRot += c;
            leftMiddleFront.yRot += -c;
            rightFront.yRot += d;
            leftFront.yRot += -d;
            rightHind.zRot += e;
            leftHind.zRot += -e;
            rightMiddleHind.zRot += f;
            leftMiddleHind.zRot += -f;
            rightMiddleFront.zRot += g;
            leftMiddleFront.zRot += -g;
            rightFront.zRot += h;
            leftFront.zRot += -h;
        }
    }

    private static final class Vex extends Rig {
        private final ModelPart head, body, rightArm, leftArm, rightWing, leftWing;

        Vex(ModelPart root) {
            super(root);
            ModelPart inner = root.getChild("root");
            head = inner.getChild("head");
            body = inner.getChild("body");
            rightArm = body.getChild("right_arm");
            leftArm = body.getChild("left_arm");
            rightWing = body.getChild("right_wing");
            leftWing = body.getChild("left_wing");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            reset();
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            float f = Mth.cos(age * 5.5F * Mth.DEG_TO_RAD) * 0.1F;
            rightArm.zRot = Mth.PI / 5 + f;
            leftArm.zRot = -(Mth.PI / 5 + f);
            if (glitch instanceof GlitchGhostBunny ghost && ghost.charging()) {
                body.xRot = 0;
                rightArm.xRot = leftArm.xRot = -1.2217305F;
                rightArm.yRot = Mth.PI / 12;
                leftArm.yRot = -Mth.PI / 12;
                rightArm.zRot = -0.47123888F - f;
                leftArm.zRot = 0.47123888F + f;
            } else {
                body.xRot = Mth.PI / 20;
            }
            leftWing.yRot = 1.0995574F + Mth.cos(age * 45.836624F * Mth.DEG_TO_RAD) * Mth.DEG_TO_RAD * 16.2F;
            rightWing.yRot = -leftWing.yRot;
            leftWing.xRot = rightWing.xRot = 0.47123888F;
            leftWing.zRot = -0.47123888F;
            rightWing.zRot = 0.47123888F;
        }
    }

    /** A pufferfish's (puffed up): its blue fins beating (PufferfishBigModel's). */
    private static final class Pufferfish extends Rig {
        private final ModelPart rightFin, leftFin;

        Pufferfish(ModelPart root) {
            super(root);
            rightFin = root.getChild("right_blue_fin");
            leftFin = root.getChild("left_blue_fin");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            rightFin.zRot = -0.2F + 0.4F * Mth.sin(age * 0.2F);
            leftFin.zRot = 0.2F - 0.4F * Mth.sin(age * 0.2F);
        }
    }

    /**
     * A sea turtle's (no egg), stood up on its hind flippers, its shell upright as the MUSSEL's (its head up out of it as
     * the MUSSEL's arm): its flippers paddling as it walks (TurtleModel's), its head turning. (Lying flat it is too low:
     * its OMORI half, as tall as it, would be a crumb.)
     */
    private static final class Turtle extends Rig {
        @Override
        void render(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            pose.pushPose();
            pose.translate(0, 18 / 16F, 0);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
            pose.translate(0, -18 / 16F, 0);
            super.render(pose, out, light, overlay, colour);
            pose.popPose();
        }

        private final ModelPart head, rightHind, leftHind, rightFront, leftFront;

        Turtle(ModelPart root) {
            super(root, "head", "body", "right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg");
            head = root.getChild("head");
            rightHind = root.getChild("right_hind_leg");
            leftHind = root.getChild("left_hind_leg");
            rightFront = root.getChild("right_front_leg");
            leftFront = root.getChild("left_front_leg");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            float step = walk * 0.6662F * 0.6F;
            rightHind.xRot = Mth.cos(step) * 0.5F * walkSpeed;
            leftHind.xRot = Mth.cos(step + Mth.PI) * 0.5F * walkSpeed;
            rightFront.zRot = Mth.cos(step + Mth.PI) * 0.5F * walkSpeed;
            leftFront.zRot = Mth.cos(step) * 0.5F * walkSpeed;
            // Its arm (its OMORI half's) flexed when it hits: the flippers flung up.
            float attack = glitch != null ? glitch.getAttackAnim(partialTick) : 0;
            if (attack > 0) {
                rightFront.zRot -= Mth.sin(attack * Mth.PI) * 0.9F;
                leftFront.zRot += Mth.sin(attack * Mth.PI) * 0.9F;
            }
        }
    }

    /** A dolphin's: its tail beating as it swims (DolphinModel's), harder the faster. */
    private static final class Dolphin extends Rig {
        private final ModelPart body, tail, tailFin;

        Dolphin(ModelPart root) {
            super(root);
            body = root.getChild("body");
            tail = body.getChild("tail");
            tailFin = tail.getChild("tail_fin");
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            float beat = 0.4F + Math.min(1, walkSpeed * 2);
            body.xRot = (-0.05F - 0.05F * Mth.cos(age * 0.3F)) * beat;
            tail.xRot = -0.1F * Mth.cos(age * 0.3F) * beat * 1.6F;
            tailFin.xRot = -0.2F * Mth.cos(age * 0.3F) * beat * 1.6F;
        }
    }

    /** A squid's: its tentacles opening and closing as it swims (Squid's tentacle angle). */
    private static final class Squid extends Rig {
        private final ModelPart[] tentacles = new ModelPart[8];

        Squid(ModelPart root) {
            super(root);
            for (int i = 0; i < tentacles.length; i++) {
                tentacles[i] = root.getChild("tentacle" + i);
            }
        }

        @Override
        void animate(GlitchMob glitch, float walk, float walkSpeed, float age, float headYaw, float headPitch, float partialTick) {
            float angle = Mth.abs(Mth.sin(age * 0.11F)) * Mth.PI * 0.25F;
            for (ModelPart tentacle : tentacles) {
                tentacle.xRot = angle;
            }
        }
    }
}
