package com.omori.omorimod.client;

import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.network.DefeatSkipPayload;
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
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * The defeated OMORI's own view of being taken back (DefeatClient): no control, the world slowly darkening, a camera
 * that leaves its head: close on it as it sinks to its knees, back to show the WHITE DOOR coming and opening and the red
 * hands reaching out, then following it as it is dragged in, all black as it goes through. Its skip button sends it
 * straight to WHITE SPACE.
 */
public class DefeatScreen extends Screen {

    private final DefeatClient.Sequence sequence;
    private final SkipButton skip = new SkipButton();
    @Nullable
    private Marker camera;
    private boolean skipped;
    /** Its time this frame (see frame). */
    private float time;

    DefeatScreen(DefeatClient.Sequence sequence) {
        super(Component.empty());
        this.sequence = sequence;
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!skipped && skip.clicked(mouseX, mouseY, width, height)) {
            skip();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** For tests too: as if its skip button were clicked. */
    public void skip() {
        skipped = true;
        PacketDistributor.sendToServer(new DefeatSkipPayload());
    }

    // ---------------------------------------------------------------- the camera

    /**
     * Each frame, before the world is drawn (DefeatClient), with that frame's partial tick: the camera where it is now
     * (placed while drawing the screen, it was a frame late and moved by whole ticks).
     */
    void frame(float partialTick) {
        time = sequence.time(partialTick);
        placeCamera(time);
    }

    /** Where its OMORI is drawn at {@code t}: a tick behind (its client moves it at the end of each tick). */
    private Vec3 drawnAt(float t) {
        return sequence.position(Math.max(0, t - 1));
    }

    private void placeCamera(float t) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (camera == null) {
            camera = new Marker(EntityType.MARKER, mc.level);
            CameraFix.cameraOn(camera);
        }
        if (sequence.fall()) {
            placeFallCamera(t);
            return;
        }
        Vec3 origin = sequence.origin(), door = sequence.door();
        Vec3 dir = door.subtract(origin).multiply(1, 0, 1);
        dir = dir.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, mc.player.getYRot()) : dir.normalize();
        Vec3 side = new Vec3(dir.z, 0, -dir.x);
        Vec3 body = drawnAt(t);
        double gap = sequence.hasDoor() ? door.distanceTo(origin) : 5;
        // Close on OMORI, from beside and a little ahead, slowly closer as it sinks.
        float close = OmoriDefeat.ease(t / 26);
        Vec3 near = origin.add(side.scale(2.6 - 0.4 * close)).add(dir.scale(1.3)).add(0, 1.25 - 0.2 * close, 0);
        Vec3 nearLook = origin.add(0, 0.65, 0);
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
            float toWide = OmoriDefeat.ease((t - 24) / 14);
            eye = near.lerp(wide, toWide);
            look = nearLook.lerp(wideLook, toWide);
            float follow = OmoriDefeat.ease((t - OmoriDefeat.GRAB) / 16);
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
     * Falling into the void: from beside it and a little above (its arms up seen), looking down past it at the door lying
     * under it, coming down after it, closer and higher over it, looking into the doorway as it goes in.
     */
    private void placeFallCamera(float t) {
        Vec3 door = sequence.door(), body = drawnAt(Math.min(t, OmoriDefeat.FALL_IN + 1));
        Vec3 dir = sequence.doorFacing();
        Vec3 side = new Vec3(dir.z, 0, -dir.x);
        float f = OmoriDefeat.ease(t / OmoriDefeat.FALL_IN);
        // (On the side away from the door's leaf, which stands up behind its doorway then.)
        // Far at first (the door far under it), closing in as it gets there.
        Vec3 eye = body.add(side.scale(-(8.0 - 5.0 * f))).add(dir.scale(-1.0)).add(0, 1.5 + 2.5 * f, 0);
        // Halfway between the top of OMORI (its hands up) and its door: both seen whole.
        Vec3 toTop = body.add(0, 2.4, 0).subtract(eye).normalize(), toDoor = door.subtract(eye).normalize();
        Vec3 look = eye.add(toTop.add(toDoor));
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
        // Darker and darker; all black as it goes through (falling, fast: just as it goes in).
        float into = sequence.fall() ? OmoriDefeat.FALL_IN - 3 : end - 18, intoTicks = sequence.fall() ? end - 3 - into : 14;
        float dark = (sequence.fall() ? 0.15F : 0.42F) * OmoriDefeat.ease(t / 30) + 0.58F * OmoriDefeat.ease((t - into) / intoTicks);
        if (dark > 0) {
            graphics.fill(0, 0, width, height, Math.round(Mth.clamp(dark, 0, 1) * 255) << 24);
        }
        if (!skipped) {
            skip.render(graphics, mouseX, mouseY, width, height);
        }
    }
}
