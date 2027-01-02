package com.omori.omoritest;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassData;
import com.omori.omorimod.client.kitekid.FlyingKiteRenderer;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.glitch.GlitchDustBunny;
import com.omori.omorimod.glitch.GlitchMob;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.kitekid.FlyingKite;
import com.omori.omorimod.melon.boss.MelonMimic;
import com.omori.omorimod.twoside.MirrorOmori;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.omori.omoritest.OmoriTestMod.LOGGER;

/**
 * Each of OMORI's enemies drawn by itself on nothing, as its own renderer draws it in the world, a little aslant: what the
 * pictures of the screen of their settings (textures/gui/foes) are made of (tools/FoePortrait). Written into portraits/ of the game's folder.
 */
final class FoePortraits {

    private static final int SIZE = 512;
    /** The look of each glitch's picture, of those drawn to choose from. */
    private static final Map<String, Integer> SEEDS = Map.ofEntries(Map.entry("sprout_mole", 8), Map.entry("forest_bunny", 7), Map.entry("dust_bunny", 8), Map.entry("gingerdead_man", 12),
            Map.entry("fish_bunny", 8), Map.entry("reverse_mermaid", 5), Map.entry("mussel", 12), Map.entry("shark_fin", 12), Map.entry("snaley", 8), Map.entry("bug_bunny", 5),
            Map.entry("potted_plant", 8), Map.entry("ghost_bunny", 7), Map.entry("squizzard", 12), Map.entry("watermelon_mimic", 9), Map.entry("shady_mole", 8), Map.entry("rabbit", 5));

    private FoePortraits() {
    }

    /** A player's body made for the client alone, all its skin to be seen: the client draws each with its own, by whose it is. */
    private static final class Body extends RemotePlayer {
        Body(Minecraft mc, UUID id, String name, ItemStack holds) {
            super(mc.level, new GameProfile(id, name));
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F);
            setItemInHand(InteractionHand.MAIN_HAND, holds);
        }
    }

    /** The entity that one is, made for the client alone, or null: it is none. */
    static Entity entity(Minecraft mc, FoeSheet sheet) {
        // (The two that have a player's body.)
        if (sheet == StrangerSheets.STRANGER) {
            return new Body(mc, StrangerPlayer.ID, StrangerPlayer.NAME, new ItemStack(ModItems.GARDEN_SHEARS.get()));
        }
        if (sheet == StrangerSheets.MIRROR) {
            Body body = new Body(mc, MirrorOmori.ID, MirrorOmori.NAME, new ItemStack(KnifeKind.SHINY.item()));
            ClassData omori = new ClassData();
            omori.setIdentifier("omori");
            body.setData(ModAttachments.PLAYER_CLASS, omori);
            return body;
        }
        String name = sheet.title().getContents() instanceof TranslatableContents text ? text.getKey() : "", of = "entity." + OmoriMod.MOD_ID + ".";
        return !name.startsWith(of) ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, name.substring(of.length())))
                .map(type -> type.create(mc.level)).orElse(null);
    }

    /** All of them; those of which nothing came. */
    static List<String> all(Minecraft mc) {
        File folder = new File(mc.gameDirectory, "portraits");
        folder.mkdirs();
        List<String> none = new ArrayList<>();
        for (FoeSheet sheet : FoeBook.all()) {
            Entity entity = entity(mc, sheet);
            if (entity == null) {
                none.add(sheet.id + " (no entity)");
                continue;
            }
            // (Taken for gone: nothing over its head, no bar.)
            entity.setRemoved(Entity.RemovalReason.DISCARDED);
            if (entity instanceof GlitchMob glitch) {
                // (Each glitch is drawn its own way, from its seed: the one chosen; or some of them, to choose from.)
                Integer chosen = SEEDS.get(sheet.id);
                if (glitch instanceof GlitchDustBunny dust) dust.setSize(2, true);
                for (int seed = 1; seed <= (chosen == null ? 12 : 1); seed++) {
                    glitch.setSeed(chosen == null ? seed * 7919 : chosen * 7919);
                    write(mc, folder, entity, sheet.id + (chosen == null ? "_" + seed : ""), none);
                }
            } else if (entity instanceof FlyingKite) {
                // (Torn by the game's time and by which it is: some of them, to choose from.)
                for (int id = 1; id <= 12; id++) {
                    entity.setId(-id * 31);
                    write(mc, folder, entity, sheet.id + "_" + id, none);
                }
            } else {
                if (entity instanceof MelonMimic mimic) together(mimic);
                write(mc, folder, entity, sheet.id, none);
            }
        }
        mc.getMainRenderTarget().bindWrite(true);
        return none;
    }

    /** It as it is once it has come together, both its arms out (its own ARM's picture is cut of this one: alone it is not drawn). */
    private static void together(MelonMimic mimic) {
        try {
            for (Map.Entry<String, Integer> of : Map.of("ACT", MelonMimic.Act.WAIT.ordinal(), "LEFT_GROWS", 1000, "RIGHT_GROWS", 1000).entrySet()) {
                Field field = MelonMimic.class.getDeclaredField(of.getKey());
                field.setAccessible(true);
                @SuppressWarnings("unchecked")
                EntityDataAccessor<Integer> key = (EntityDataAccessor<Integer>) field.get(null);
                mimic.getEntityData().set(key, of.getValue());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void write(Minecraft mc, File folder, Entity entity, String name, List<String> none) {
        try (NativeImage image = draw(mc, entity, 24)) {
            int drawn = 0;
            for (int x = 0; x < SIZE; x += 4) {
                for (int y = 0; y < SIZE; y += 4) {
                    if ((image.getPixelRGBA(x, y) >>> 24) > 20) drawn++;
                }
            }
            LOGGER.info("[OMORITEST] PORTRAIT;{};{} wide, {} high;{} drawn", name, entity.getBbWidth(), entity.getBbHeight(), drawn);
            if (drawn < 40) none.add(name);
            image.writeToFile(new File(folder, name + ".png"));
        } catch (IOException | RuntimeException failed) {
            LOGGER.error("[OMORITEST] the portrait of {}", name, failed);
            none.add(name + ": " + failed);
        }
    }

    /** Before the camera as it is now, turned so far aside; whatever its size, all of it. */
    static NativeImage draw(Minecraft mc, Entity entity, float aside) {
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 look = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), from = camera.getPosition();
        float high = entity.getBbHeight(), wide = entity.getBbWidth(), half = Math.max(high, wide) * 0.95F;
        Vec3 at = from.add(look.scale(20)).subtract(up.scale(high / 2));
        float facing = camera.getYRot() + 180 + aside;
        entity.moveTo(at.x, at.y, at.z, facing, 0);
        entity.setOldPosAndRot();
        entity.tickCount = 40;
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = living.yBodyRotO = living.yHeadRot = living.yHeadRotO = facing;
        }
        RenderTarget target = new TextureTarget(SIZE, SIZE, true, Minecraft.ON_OSX);
        target.setClearColor(0, 0, 0, 0);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-half, half, -half, half, 0.05F, 200), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.getModelViewStack().pushMatrix();
        RenderSystem.getModelViewStack().identity().rotate(camera.rotation().conjugate(new Quaternionf()));
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.platform.Lighting.setupLevel();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        dispatcher.prepare(mc.level, camera, mc.player);
        dispatcher.setRenderShadow(false);
        // (Nobody's name over it.)
        boolean hides = mc.options.hideGui;
        mc.options.hideGui = true;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        try {
            dispatcher.render(entity, at.x - from.x, at.y - from.y, at.z - from.z, facing, 1, new PoseStack(), buffers, LightTexture.FULL_BRIGHT);
            if (entity instanceof FlyingKite) {
                // (A kite is drawn once the ground is.)
                Method later = FlyingKiteRenderer.class.getDeclaredMethod("drawLater", PoseStack.class, MultiBufferSource.class, Vec3.class, float.class);
                later.setAccessible(true);
                later.invoke(null, new PoseStack(), buffers, from, 1F);
            }
            buffers.endBatch();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        } finally {
            mc.options.hideGui = hides;
            dispatcher.setRenderShadow(true);
            RenderSystem.getModelViewStack().popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
        }
        NativeImage image = new NativeImage(SIZE, SIZE, false);
        RenderSystem.bindTexture(target.getColorTextureId());
        image.downloadTexture(0, false);
        image.flipY();
        target.destroyBuffers();
        mc.getMainRenderTarget().bindWrite(true);
        return image;
    }
}
