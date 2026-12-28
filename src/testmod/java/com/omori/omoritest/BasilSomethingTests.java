package com.omori.omoritest;

import com.omori.omorimod.client.something.BasilSomethingRenderer;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.something.BasilSomething;
import com.omori.omorimod.something.SomethingEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

import static com.omori.omoritest.OmoriTestMod.*;

/** BASIL's SOMETHING as a model (the user, 2026-12-28): put down, hanging there, unharmed, turning to OMORI; seen all round. */
final class BasilSomethingTests {

    private BasilSomethingTests() {
    }

    /** Where OMORI stands (the flat test spot), and where it is put, before OMORI. */
    private static final Vec3 OMORI = new Vec3(1000.5, -60, 1040.5), AT = new Vec3(1000.5, -60, 1066.5);

    @Nullable
    private static BasilSomething one(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(BasilSomething.class, new AABB(AT, AT).inflate(48)).stream().findFirst().orElse(null);
    }

    /** The camera {@code off} from where it is put, looking at {@code at} over its feet. */
    private static void view(Minecraft mc, String name, double dx, double dy, double dz, double at, double aside, int settle) {
        step(1, () -> cameraAt(AT.add(dx, dy, dz), AT.add(aside, at, 0)));
        step(settle, () -> {
            mc.gui.getChat().clearMessages(false);
            screenshot("omoritest_basil_something_" + name + ".png");
        });
    }

    static void all(Minecraft mc) {
        section("basil_something");
        commands(1, "class @s omori", "gamemode creative", "effect clear @s", "emotion @s neutral", "time set noon", "weather clear",
                "gamerule doMobSpawning false", "gamerule sendCommandFeedback false", "gamerule doDaylightCycle false",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1040.5 0 0", "kill @e[type=!player]");
        step(1, () -> mc.options.hideGui = true);
        commands(20, "summon omori:basil_something 1000.5 -60 1066.5 {Rotation:[180f,0f]}");
        serverUntil(40, "BASIL's SOMETHING put down, hanging in the air", player -> {
            BasilSomething it = one(player);
            return it != null && it.isNoGravity() && it.isAlive();
        });
        serverCheck(1, "its spawn egg is its own", player -> ModItems.BASIL_SOMETHING_EGG.get() instanceof SpawnEggItem egg
                && egg.getType(new ItemStack(egg)) == SomethingEntities.BASIL.get());
        serverCheck(1, "nothing OMORI has harms it", player -> {
            BasilSomething it = one(player);
            float before = it.getHealth();
            boolean took = it.hurt(player.damageSources().playerAttack(player), 50);
            return !took && it.getHealth() == before && it.isAlive();
        });
        until(20, "...and it is drawn", () -> BasilSomethingRenderer.drawnForTests() > 0);
        // All round it, from afar: its face, its tendrils fanning out, its branches up; then near.
        view(mc, "front", 0, 7, -34, 3.6, 0, 4);
        view(mc, "quarter", -24, 9, -24, 3.6, 0, 4);
        view(mc, "side", 34, 6, 0, 3.6, 0, 4);
        view(mc, "above", 0, 30, -8, 2, 0, 4);
        view(mc, "behind", 0, 7, 34, 3.6, 0, 4);
        view(mc, "face", -1, 3.9, -11, 3.6, -0.8, 4);
        view(mc, "face_side", -9, 4.2, -7, 3.7, -1.5, 4);
        // Its jaw and its tendrils moving: six moments, ten ticks apart.
        step(1, () -> cameraAt(AT.add(-3, 5.5, -18), AT.add(-0.5, 3.6, 0)));
        for (int n = 1; n <= 6; n++) {
            int frame = n;
            step(n == 1 ? 3 : 10, () -> screenshot("omoritest_basil_something_moves" + frame + ".png"));
        }
        serverCheck(1, "it has stayed where it was put (not fallen, not risen)", player -> one(player).position().distanceTo(AT) < 0.05);
        // Turned away from OMORI, it turns round to them (a degree and a half a tick).
        serverCheck(1, "(its back to OMORI)", player -> {
            BasilSomething it = one(player);
            it.setYRot(0);
            it.yBodyRot = 0;
            return true;
        });
        serverUntil(150, "it has turned round to OMORI", player -> {
            BasilSomething it = one(player);
            // (OMORI stands at -z of it: its face to the north, yaw 180.)
            float to = (float) Math.toDegrees(Math.atan2(-(player.getX() - it.getX()), player.getZ() - it.getZ()));
            return Math.abs(Mth.degreesDifference(it.yBodyRot, to)) < 4;
        });
        // Smaller, by its Size: half as big, beside OMORI for the measure.
        serverCheck(1, "(half as big)", player -> {
            BasilSomething it = one(player);
            it.setSize(0.5F);
            return it.getBbWidth() < BasilSomething.WIDTH * 0.51F;
        });
        view(mc, "half", -12, 4, -18, 1.8, 0, 6);
        serverCheck(1, "(as big as it was)", player -> {
            one(player).setSize(1);
            return true;
        });
        step(1, () -> cameraAt(null, null));
        step(1, () -> mc.options.hideGui = false);
        commands(1, "kill @e[type=omori:basil_something]", "gamerule sendCommandFeedback true", "gamerule doMobSpawning true",
                "gamerule doDaylightCycle true", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }
}
