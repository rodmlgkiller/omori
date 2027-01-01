package com.omori.omorimod.client;

import com.omori.omorimod.battle.OmoriDefeat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The defeated OMORI's own view of being taken back (DefeatClient): no control, the world slowly darkening, a camera
 * that leaves its head: close on it as it sinks to its knees, back to show the WHITE DOOR coming and opening and the red
 * hands reaching out, then following it as it is dragged in, all black as it goes through (falling into the void:
 * after it, from above, down to its door). No skipping it.
 */
public class DefeatScreen extends Screen {

    /** RISE: all black this long before the dark lifts. */
    private static final int RISE_BLACK = 8;
    /** For tests: no dark over it (what it does seen as it is, to its end). */
    public static boolean noDarkForTests;
    /**
     * For tests: another way of showing an OMORI taken on the ground, to be filmed beside the way it is shown (0) for
     * the user to pick from. 1: the shot of it and its door both, from not so far back (it is small in that one). 2: that,
     * and from the first moment from behind its left shoulder, past it at where its door comes (its door comes while the
     * camera is before it, looking back at it: it is not seen coming).
     */
    public static int stagingForTests;

    private final DefeatClient.Sequence sequence;
    @Nullable
    private Marker camera;
    /** Its time this frame (see frame). */
    private float time;

    DefeatScreen(DefeatClient.Sequence sequence) {
        super(Component.empty());
        this.sequence = sequence;
    }

    @Override
    protected void init() {
        CinematicScreen.hideCursor();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    /** It is over (the server says): the camera back in OMORI's eyes. */
    void end() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public void removed() {
        if (camera != null) {
            camera = null;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                CameraFix.cameraOn(mc.player);
            }
        }
    }

    // ---------------------------------------------------------------- the camera

    /**
     * Each frame, before the world is drawn (DefeatClient), with that frame's partial tick: the camera where it is now
     * (placed while drawing the screen, it was a frame late and moved by whole ticks).
     */
    void frame(float partialTick) {
        time = sequence.time(partialTick);
        placeCamera(time, partialTick);
    }

    /** Where its OMORI is drawn at {@code t}: where its yank has it at that very moment (DefeatClient draws it there). */
    private Vec3 drawnAt(float t) {
        return sequence.position(t);
    }

    private void placeCamera(float t, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (camera == null) {
            camera = new Marker(EntityType.MARKER, mc.level);
            CameraFix.cameraOn(camera);
        }
        if (sequence.fall()) {
            placeFallCamera(mc, partialTick);
            return;
        }
        if (sequence.stab() || sequence.rise()) {
            placeStabCamera(mc, t, partialTick);
            return;
        }
        Vec3 origin = sequence.origin(), door = sequence.door();
        Vec3 dir = door.subtract(origin).multiply(1, 0, 1);
        dir = dir.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, mc.player.getYRot()) : dir.normalize();
        Vec3 side = new Vec3(dir.z, 0, -dir.x);
        Vec3 body = drawnAt(t);
        double gap = sequence.hasDoor() ? door.distanceTo(origin) : 5;
        int staging = sequence.hasDoor() ? stagingForTests : 0;
        // Close on OMORI, from beside and a little ahead, slowly closer as it sinks.
        float close = OmoriDefeat.ease(t / 26);
        Vec3 near = origin.add(side.scale(2.6 - 0.4 * close)).add(dir.scale(1.3)).add(0, 1.25 - 0.2 * close, 0);
        // (Its middle, down on its knees and its hands: its knees go forward from where it stood, its hands before them.)
        Vec3 nearLook = origin.add(dir.scale(0.45 * OmoriDefeat.ease(t / 12))).add(0, 0.65, 0);
        if (staging == 2) {
            // (A trial: from behind its left shoulder, past it at where its door comes.)
            near = origin.add(side.scale(2.1 - 0.3 * close)).add(dir.scale(-2.3)).add(0, 1.55 - 0.15 * close, 0);
            nearLook = origin.add(dir.scale(1.5 + 0.8 * OmoriDefeat.ease(t / 12))).add(0, 0.8, 0);
        }
        Vec3 eye, look;
        if (!sequence.hasDoor()) {
            // No door: drawing slowly back from it as it goes dark.
            float back = OmoriDefeat.ease(t / OmoriDefeat.END_WITHOUT_DOOR);
            eye = near.add(side.scale(1.5 * back)).add(0, 0.8 * back, 0);
            look = nearLook;
        } else {
            // Back to show both, the door and OMORI, then after OMORI as it is dragged in.
            Vec3 middle = origin.add(door).scale(0.5);
            Vec3 wide = middle.add(side.scale(gap * 0.7 + 2.2)).add(dir.scale(-0.8)).add(0, 1.9, 0);
            Vec3 wideLook = middle.add(0, 1.0, 0);
            if (staging != 0) {
                // (Trials: not so far back from the two of them.)
                wide = middle.add(side.scale(gap * 0.45 + 1.6)).add(dir.scale(-0.6)).add(0, 1.6, 0);
                wideLook = middle.add(0, 0.9, 0);
            }
            float toWide = OmoriDefeat.ease((t - 24) / 14);
            eye = near.lerp(wide, toWide);
            look = nearLook.lerp(wideLook, toWide);
            float follow = OmoriDefeat.ease((t - OmoriDefeat.GRAB) / 10);
            Vec3 followEye = body.add(side.scale(3.2)).add(dir.scale(-1.6)).add(0, 1.7, 0);
            eye = eye.lerp(followEye, follow * 0.6);
            look = look.lerp(body.add(dir.scale(0.8)).add(0, 0.7, 0), follow);
        }
        // Not inside a wall: drawn in towards what it looks at.
        HitResult hit = mc.level.clip(new ClipContext(look, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, camera));
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 back = hit.getLocation().subtract(look);
            eye = look.add(back.scale(Math.max(0, (back.length() - 0.3) / Math.max(back.length(), 1e-4))));
        }
        aim(eye, look);
    }

    /**
     * Falling into the void: after it as it falls (as fast as it falls), from above and beside it (its arms up seen),
     * looking down past it at the door lying under it; held over the doorway once it is through.
     */
    private void placeFallCamera(Minecraft mc, float partialTick) {
        Vec3 door = sequence.door(), at = mc.player.getPosition(partialTick);
        Vec3 body = new Vec3(at.x, Math.max(at.y, door.y), at.z);
        Vec3 dir = sequence.doorFacing();
        Vec3 side = new Vec3(dir.z, 0, -dir.x);
        // Well above it (the door may be tens of blocks under it), on the side away from the door's leaf (it stands up
        // behind its doorway then).
        Vec3 eye = body.add(side.scale(-2.4)).add(dir.scale(-0.9)).add(0, 6.0, 0);
        // Halfway between the top of OMORI (its hands up) and its door: both seen whole, however far under it.
        Vec3 toTop = body.add(0, 2.4, 0).subtract(eye).normalize(), toDoor = door.subtract(eye).normalize();
        Vec3 look = eye.add(toTop.add(toDoor));
        aim(eye, look);
    }

    /**
     * STAB (and RISE in WHITE SPACE): in front of OMORI, a little to its right (OMORI facing us, as its own game shows
     * it; its knife in that hand), looking at its chest; nearer, low and further round to its side, looking up at it,
     * while it holds the knife to itself and drives it in (its blade seen lengthways under its fists, its edge up, going
     * into its chest); higher and looking down at it once it lies on the floor.
     */
    private void placeStabCamera(Minecraft mc, float t, float partialTick) {
        Vec3 body = mc.player.getPosition(partialTick);
        float yaw = Mth.rotLerp(partialTick, mc.player.yBodyRotO, mc.player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 facing = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), right = new Vec3(-facing.z, 0, facing.x);
        float l = DefeatClient.lying(sequence, t);
        float after = sequence.stab() ? OmoriDefeat.ease((t - (OmoriDefeat.STAB_KNEES + 8)) / 16) : 0;
        float near = sequence.stab() ? OmoriDefeat.ease((t - (OmoriDefeat.STAB_GRIP - 4)) / 10) * (1 - after) : 0;
        Vec3 eye = body.add(facing.scale(3.0 - 2.0 * near - after)).add(right.scale(0.9 + 0.35 * near + 1.1 * after))
                .add(0, 1.35 - 0.5 * near - 0.3 * after + (0.9 + 0.3 * after) * l, 0);
        Vec3 look = body.add(facing.scale(0.9 * l)).add(0, 1.0 + 0.2 * near - 0.1 * after - (0.8 - 0.1 * after) * l, 0);
        HitResult hit = mc.level.clip(new ClipContext(look, eye, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, camera));
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 back = hit.getLocation().subtract(look);
            eye = look.add(back.scale(Math.max(0, (back.length() - 0.3) / Math.max(back.length(), 1e-4))));
        }
        aim(eye, look);
    }

    private void aim(Vec3 eye, Vec3 look) {
        Vec3 to = look.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        camera.moveTo(eye.x, eye.y, eye.z, yaw, pitch);
        camera.setOldPosAndRot();
    }

    // ---------------------------------------------------------------- the dark

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float t = time;
        float end = sequence.end();
        // Darker and darker; all black as it goes through (falling, fast: just as it goes in). Taken by the red hand: the
        // last of the dark only once it is off the floor, so that its yank and its going into its door are seen (it came
        // from before its hand went out, and the whole of the yank went by all but in the dark), black a little before
        // the end.
        float into = sequence.hasDoor() ? OmoriDefeat.GRAB + 3 : end - 18, intoTicks = sequence.hasDoor() ? end - 2 - into : 14;
        // (How dark it gets before that last of it: falling, hardly: it is seen against the dark of the void as it is.)
        float first = sequence.fall() ? 0.15F : 0.42F;
        if (sequence.fall()) {
            // Falling: by when its own eyes see it go into its door (DefeatClient.fallsIn; the server's reckoning of that
            // was the clock, and it went in now in the light, now with the dark all but closed), the dark closing from a
            // little before that, black FALL_AFTER less a little after it; never later than a moment before the end.
            Minecraft mc = Minecraft.getInstance();
            float in = mc.player == null ? sequence.fallIn() : DefeatClient.fallsIn(mc.player, sequence);
            intoTicks = OmoriDefeat.FALL_AFTER;
            into = Math.min(in + OmoriDefeat.FALL_AFTER - 3, end - 1) - intoTicks;
        }
        // (All of what is left of the light, that last of it: falling it left a quarter of it, and never was black.)
        float dark = first * OmoriDefeat.ease(t / 30) + (1 - first) * OmoriDefeat.ease((t - into) / intoTicks);
        if (sequence.stab()) {
            // Dark coming over it as it lies there; black when it is taken.
            dark = 0.15F * OmoriDefeat.ease(t / 30)
                    + 0.85F * OmoriDefeat.ease((t - OmoriDefeat.STAB_DARKENS) / (OmoriDefeat.STAB_BLACK - OmoriDefeat.STAB_DARKENS));
        } else if (sequence.rise()) {
            // WHITE SPACE: black a moment, then the dark lifts.
            dark = 1 - OmoriDefeat.ease((t - RISE_BLACK) / (OmoriDefeat.RISE_LIGHT - RISE_BLACK));
        }
        if (dark > 0 && !noDarkForTests) {
            graphics.fill(0, 0, width, height, Math.round(Mth.clamp(dark, 0, 1) * 255) << 24);
        }
    }
}
