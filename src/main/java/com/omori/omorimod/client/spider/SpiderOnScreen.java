package com.omori.omorimod.client.spider;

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
 * the mouse free; clicked, it trembles; the eighth time it falls down the screen. OMORI can walk about meanwhile.
 */
public final class SpiderOnScreen extends Screen {

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/something/baby_spider.png");
    private static final int CELL_W = 82, CELL_H = 69, FRAMES = 3;
    /** How high it is on the screen (of its height); how long its coming, a tremble, its fall last (ms). */
    private static final float SIZE = 0.62F;
    private static final long COMES_MS = 220, SHAKES_MS = 260, FALLS_MS = 520;

    /** The one on OMORI now (entity id; -1: none), where over the screen (of it), since when; its last click; since when it falls. */
    private static int spider = -1, clicks;
    private static float atX, atY;
    private static long since, shaken, fallsSince;

    private SpiderOnScreen() {
        super(Component.empty());
    }

    public static boolean on() {
        return spider >= 0;
    }

    /** For tests: how often it has been clicked; its middle on the screen (gui). */
    public static int clicks() {
        return clicks;
    }

    public static float[] middle() {
        var window = Minecraft.getInstance().getWindow();
        return new float[]{atX * window.getGuiScaledWidth(), atY * window.getGuiScaledHeight()};
    }

    private static void told(SpiderOnPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.clicks() == SpiderOnPayload.OFF) {
            if (payload.spider() == spider) {
                spider = -1;
                fallsSince = Util.getMillis();
                if (mc.screen instanceof SpiderOnScreen) {
                    mc.setScreen(null);
                }
            }
            return;
        }
        if (payload.spider() != spider) {
            spider = payload.spider();
            since = Util.getMillis();
            shaken = 0;
            fallsSince = 0;
            // (Never quite in the middle: some of what there is can be seen past it.)
            atX = 0.5F + (Util.getMillis() % 2 == 0 ? 1 : -1) * (0.08F + (Util.getMillis() / 2 % 10) * 0.008F);
            atY = 0.46F + (Util.getMillis() / 20 % 10) * 0.01F;
        }
        clicks = payload.clicks();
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
        float[] at = middle();
        float h = height * SIZE, w = h * CELL_W / CELL_H;
        if (Math.abs(x - at[0]) < w / 2 && Math.abs(y - at[1]) < h / 2) {
            shaken = Util.getMillis();
            PacketDistributor.sendToServer(new SpiderOnPayload(spider, 0));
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

    /** It, over the level and under the bars (HEART stays seen). */
    private static void draw(GuiGraphics graphics) {
        long now = Util.getMillis();
        boolean falls = spider < 0;
        if (falls && (fallsSince == 0 || now - fallsSince > FALLS_MS)) {
            return;
        }
        float w = graphics.guiWidth(), h = graphics.guiHeight(), scale = h * SIZE / CELL_H;
        float in = Mth.clamp((now - since) / (float) COMES_MS, 0, 1), x = atX * w, y = atY * h, turn = 3 * Mth.sin(now / 420F);
        float shake = Mth.clamp(1 - (now - shaken) / (float) SHAKES_MS, 0, 1);
        x += Mth.sin(now / 13F) * shake * h * 0.035F;
        y += Mth.cos(now / 17F) * shake * h * 0.025F;
        turn += Mth.sin(now / 21F) * shake * 14;
        scale *= 1.5F - 0.5F * in;
        if (falls) {
            float k = (now - fallsSince) / (float) FALLS_MS;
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
            if (on() && (!mc.player.isAlive() || mc.level.getEntity(spider) == null && Util.getMillis() - since > 2000)) {
                spider = -1;
            }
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
            spider = -1;
            fallsSince = 0;
        }
    }
}
