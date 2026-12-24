package com.omori.omorimod.client.spider;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SpiderOnPayload;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.Input;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A small spider over OMORI's eyes (spider/SmallSpider; the user, 2026-12-24: "se subira a el y se le colocara su sprite tapando
 * una parte de su pantalla y se deslockeara el mouse del jugador"): its picture, big, over part of the screen, its legs going,
 * the mouse free; clicked, it trembles; the eighth time it falls down the screen. OMORI can walk about meanwhile. Several
 * at once, each its own part of it (the user's: "se deben poder stackear").
 */
public final class SpiderOnScreen extends Screen {

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/something/baby_spider.png");
    private static final int CELL_W = 82, CELL_H = 69, FRAMES = 3;
    /** How high it is on the screen (of its height); how long its coming, a tremble, its fall last (ms). */
    private static final float SIZE = 0.62F;
    private static final long COMES_MS = 220, SHAKES_MS = 260, FALLS_MS = 520;

    /** Where each is over the screen (of it): the first near its middle, the rest about it. */
    private static final float[][] PLACES = {{0.6F, 0.5F}, {0.27F, 0.4F}, {0.83F, 0.36F}, {0.42F, 0.72F}, {0.16F, 0.7F}, {0.86F, 0.74F}};

    /** One on OMORI: which (entity id), its place, since when; its clicks, its last; since when it falls (0: it does not). */
    private static final class One {
        final int spider, place;
        final long since = Util.getMillis();
        int clicks;
        long shaken, falls;

        One(int spider, int place) {
            this.spider = spider;
            this.place = place;
        }

        float size() {
            return place == 0 ? SIZE : SIZE * 0.8F;
        }

        float x() {
            return PLACES[place][0];
        }

        float y() {
            return PLACES[place][1];
        }
    }

    /** Those on it, and those falling still; the last over the rest. */
    private static final List<One> ONES = new ArrayList<>();

    private SpiderOnScreen() {
        super(Component.empty());
    }

    public static boolean on() {
        return many() > 0;
    }

    /** How many are on it. */
    public static int many() {
        return (int) ONES.stream().filter(o -> o.falls == 0).count();
    }

    @Nullable
    private static One last() {
        One last = null;
        for (One one : ONES) {
            last = one.falls == 0 ? one : last;
        }
        return last;
    }

    /** For tests: how often the last has been clicked; its middle on the screen (gui). */
    public static int clicks() {
        One last = last();
        return last == null ? 0 : last.clicks;
    }

    public static float[] middle() {
        var window = Minecraft.getInstance().getWindow();
        One last = last();
        return last == null ? new float[]{0, 0} : new float[]{last.x() * window.getGuiScaledWidth(), last.y() * window.getGuiScaledHeight()};
    }

    private static void told(SpiderOnPayload payload) {
        One of = ONES.stream().filter(o -> o.falls == 0 && o.spider == payload.spider()).findFirst().orElse(null);
        if (payload.clicks() == SpiderOnPayload.OFF) {
            if (of != null) {
                of.falls = Util.getMillis();
            }
            Minecraft mc = Minecraft.getInstance();
            if (!on() && mc.screen instanceof SpiderOnScreen) {
                mc.setScreen(null);
            }
            return;
        }
        if (of == null) {
            // (The first place nobody has.)
            int place = 0;
            for (int i = 0; i < PLACES.length; i++) {
                int at = i;
                if (ONES.stream().noneMatch(o -> o.falls == 0 && o.place == at)) {
                    place = i;
                    break;
                }
            }
            ONES.add(of = new One(payload.spider(), place));
        }
        of.clicks = payload.clicks();
    }

    // ---------------------------------------------------------------- the screen

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // (Drawn with the rest of the screen's things, under this: draw.)
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (int i = ONES.size() - 1; i >= 0; i--) {
            One one = ONES.get(i);
            float h = height * one.size(), w = h * CELL_W / CELL_H;
            if (one.falls == 0 && Math.abs(x - one.x() * width) < w / 2 && Math.abs(y - one.y() * height) < h / 2) {
                one.shaken = Util.getMillis();
                PacketDistributor.sendToServer(new SpiderOnPayload(one.spider, 0));
                break;
            }
        }
        return true;
    }

    /** (Escape: the game's own menu; this is back once it is closed.) */
    @Override
    public void onClose() {
        minecraft.setScreen(null);
        minecraft.pauseGame(false);
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            SpiderOnPayload.clientHandler = SpiderOnScreen::told;
        }

        @SubscribeEvent
        public static void layers(net.neoforged.neoforge.client.event.RegisterGuiLayersEvent event) {
            event.registerBelow(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CAMERA_OVERLAYS,
                    ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "spider_on"), (graphics, delta) -> draw(graphics));
        }
    }

    /** They, over the level and under the bars (HEART stays seen). */
    private static void draw(GuiGraphics graphics) {
        long now = Util.getMillis();
        ONES.removeIf(o -> o.falls > 0 && now - o.falls > FALLS_MS);
        ONES.forEach(one -> draw(graphics, one, now));
    }

    private static void draw(GuiGraphics graphics, One one, long now) {
        boolean falls = one.falls > 0;
        now += one.place * 137L;
        long since = one.since + one.place * 137L, shaken = one.shaken + one.place * 137L;
        float w = graphics.guiWidth(), h = graphics.guiHeight(), scale = h * one.size() / CELL_H;
        float in = Mth.clamp((now - since) / (float) COMES_MS, 0, 1), x = one.x() * w, y = one.y() * h, turn = 3 * Mth.sin(now / 420F) + new int[]{0, 24, -28, 160, 48, -62}[one.place];
        float shake = Mth.clamp(1 - (now - shaken) / (float) SHAKES_MS, 0, 1);
        x += Mth.sin(now / 13F) * shake * h * 0.035F;
        y += Mth.cos(now / 17F) * shake * h * 0.025F;
        turn += Mth.sin(now / 21F) * shake * 14;
        scale *= 1.5F - 0.5F * in;
        if (falls) {
            float k = (Util.getMillis() - one.falls) / (float) FALLS_MS;
            y += h * 1.3F * k * k;
            turn += 130 * k;
        }
        int frame = (int) (now / (shake > 0 ? 45 : 110) % FRAMES);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        float red = shake * 0.55F;
        graphics.setColor(1, 1 - red, 1 - red, in);
        graphics.blit(SHEET, -CELL_W / 2, -CELL_H / 2, frame * CELL_W, 0, CELL_W, CELL_H, CELL_W * FRAMES, CELL_H);
        graphics.setColor(1, 1, 1, 1);
        graphics.pose().popPose();
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            ONES.removeIf(o -> o.falls == 0 && (!mc.player.isAlive() || mc.level.getEntity(o.spider) == null && Util.getMillis() - o.since > 2000));
            if (on() && mc.screen == null) {
                mc.setScreen(new SpiderOnScreen());
            } else if (!on() && mc.screen instanceof SpiderOnScreen) {
                mc.setScreen(null);
            }
        }

        /** OMORI still walks, runs and jumps with its keys: a screen open, the game doesn't hear them. */
        @SubscribeEvent
        public static void onInput(MovementInputUpdateEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.screen instanceof SpiderOnScreen)) {
                return;
            }
            Input input = event.getInput();
            input.up = down(mc.options.keyUp);
            input.down = down(mc.options.keyDown);
            input.left = down(mc.options.keyLeft);
            input.right = down(mc.options.keyRight);
            input.forwardImpulse = input.up == input.down ? 0 : input.up ? 1 : -1;
            input.leftImpulse = input.left == input.right ? 0 : input.left ? 1 : -1;
            input.jumping = down(mc.options.keyJump);
        }

        private static boolean down(KeyMapping key) {
            InputConstants.Key bound = key.getKey();
            return bound.getType() == InputConstants.Type.KEYSYM && bound.getValue() != InputConstants.UNKNOWN.getValue()
                    && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), bound.getValue());
        }

        @SubscribeEvent
        public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
            ONES.clear();
        }
    }
}
