package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.tvgirl.BlockScanner;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static com.omori.omorimod.client.RemoteExecutorScreen.mono;

/**
 * BLOCK SCANNER on (tvgirl/BlockScanner): every block of its kind within BlockScanner.RANGE of OMORI, seen through
 * anything, outlined in TV GIRL's pink, a line from the crosshair to each (only OMORI sees them; the nearest
 * {@link #SHOWN} at most). Looked for again every half second, or as soon as OMORI moves to another block. Up in the
 * right corner, as a hacked client lists what it has on: BLOCK SCANNER, its block, how many there are.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class BlockScannerClient {

    private static final int SHOWN = 160;
    private static List<BlockPos> found = List.of();
    @Nullable
    private static Block of;
    @Nullable
    private static BlockPos from;

    private BlockScannerClient() {
    }

    /** What it looks for now (none: off, or not OMORI). */
    private static Optional<Block> scanning(@Nullable LocalPlayer player) {
        if (player == null || !JuiceUtil.isOmori(player)) {
            return Optional.empty();
        }
        Optional<ResourceLocation> scan = RemoteExecutor.data(player).scan();
        return scan.map(BuiltInRegistries.BLOCK::get);
    }

    /** For tests: the blocks shown now. */
    public static List<BlockPos> foundForTests() {
        return found;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Optional<Block> block = scanning(mc.player);
        if (block.isEmpty() || mc.level == null) {
            found = List.of();
            of = null;
            from = null;
            return;
        }
        if (block.get() != of || mc.player.tickCount % 10 == 0 || !mc.player.blockPosition().equals(from)) {
            of = block.get();
            from = mc.player.blockPosition();
            found = look(mc.level, mc.player, of);
        }
    }

    /** All of them within reach (from the middle of OMORI's body to theirs), the nearest first. */
    private static List<BlockPos> look(ClientLevel level, LocalPlayer player, Block block) {
        Vec3 middle = player.position().add(0, player.getBbHeight() / 2, 0);
        double reach = BlockScanner.RANGE, reach2 = reach * reach;
        int y0 = Math.max(level.getMinBuildHeight(), Mth.floor(middle.y - reach)), y1 = Math.min(level.getMaxBuildHeight() - 1, Mth.floor(middle.y + reach));
        List<BlockPos> hits = new ArrayList<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(middle.x - reach); x <= Mth.floor(middle.x + reach); x++) {
            for (int z = Mth.floor(middle.z - reach); z <= Mth.floor(middle.z + reach); z++) {
                for (int y = y0; y <= y1; y++) {
                    double dx = x + 0.5 - middle.x, dy = y + 0.5 - middle.y, dz = z + 0.5 - middle.z;
                    if (dx * dx + dy * dy + dz * dz <= reach2 && level.getBlockState(at.set(x, y, z)).is(block)) {
                        hits.add(at.immutable());
                    }
                }
            }
        }
        hits.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(middle)));
        return hits.size() > SHOWN ? List.copyOf(hits.subList(0, SHOWN)) : hits;
    }

    /** Its lines: an outline round each (its shape's), a line to each from just in front of the eyes. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (found.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        Vector3f look = event.getCamera().getLookVector();
        Vec3 start = new Vec3(look.x(), look.y(), look.z());
        float pulse = 0.8F + 0.2F * Mth.sin(Util.getMillis() / 260F);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(ScannerRenderTypes.ESP_LINES);
        for (BlockPos pos : found) {
            VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
            AABB box = (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds()).inflate(0.004)
                    .move(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            LevelRenderer.renderLineBox(pose, lines, box, 1, 0.43F, 0.78F, 0.95F * pulse);
            line(pose, lines, start, box.getCenter(), 0.55F * pulse);
        }
        buffers.endBatch(ScannerRenderTypes.ESP_LINES);
    }

    private static void line(PoseStack pose, VertexConsumer lines, Vec3 a, Vec3 b, float alpha) {
        Vector3f normal = new Vector3f((float) (b.x - a.x), (float) (b.y - a.y), (float) (b.z - a.z)).normalize();
        PoseStack.Pose last = pose.last();
        lines.addVertex(last, (float) a.x, (float) a.y, (float) a.z).setColor(1, 0.43F, 0.78F, alpha).setNormal(last, normal.x, normal.y, normal.z);
        lines.addVertex(last, (float) b.x, (float) b.y, (float) b.z).setColor(1, 0.43F, 0.78F, alpha).setNormal(last, normal.x, normal.y, normal.z);
    }

    /** Up in the right corner: BLOCK SCANNER, its block (its item), how many there are round OMORI. */
    @SubscribeEvent
    public static void onGuiRender(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Optional<Block> block = scanning(mc.player);
        if (block.isEmpty() || mc.screen != null || mc.options.hideGui) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        var font = mc.font;
        Component name = mono(Component.translatable("executor." + OmoriMod.MOD_ID + ".scanner"));
        Component what = mono(block.get().getName()).append(mono(Component.literal("  " + found.size())));
        // (Under STRUCTURE CRACKER's console while it shows.)
        int w = Math.max(font.width(name), font.width(what) + 15) + 12, x1 = g.guiWidth() - 4, x0 = x1 - w,
                y0 = StructureCrackClient.cracking() ? StructureCrackClient.consoleBottom() + 4 : 4;
        g.fill(x0, y0, x1, y0 + 25, RemoteExecutorScreen.PANEL);
        g.fill(x1 - 2, y0, x1, y0 + 25, RemoteExecutorScreen.PINK);
        g.drawString(font, name, x1 - 6 - font.width(name), y0 + 3, RemoteExecutorScreen.PINK, false);
        g.drawString(font, what, x1 - 6 - font.width(what), y0 + 14, RemoteExecutorScreen.TEXT, false);
        RemoteExecutorScreen.drawIcon(g, block.get(), x1 - 6 - font.width(what) - 14, y0 + 12);
    }
}
