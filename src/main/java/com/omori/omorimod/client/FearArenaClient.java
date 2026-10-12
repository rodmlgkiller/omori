package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.sounds.Music;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The fears' arenas on the client (fear/FearArena): no sky, the dark all round deep blue as OMORI's hallucinations; each
 * arena its fear's music (OMORI's boss_fear_heights / spiders / drowning, as in the Vast Forest's fears); in the
 * fear of drowning's well, the water closing in and darker the deeper one is, nearly black at its bottom.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearArenaClient {

    private static final Music HEIGHTS = new Music(ModSounds.FEAR_HEIGHTS_MUSIC, 0, 0, true);
    private static final Music SPIDERS = new Music(ModSounds.FEAR_SPIDERS_MUSIC, 0, 0, true);
    private static final Music DROWNING = new Music(ModSounds.FEAR_DROWNING_MUSIC, 0, 0, true);
    /** The dark's deep blue (the hallucinations' night). */
    private static final Vec3 NIGHT = new Vec3(0x05 / 255.0, 0x08 / 255.0, 0x30 / 255.0);

    private FearArenaClient() {
    }

    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(FearArena.LEVEL.location(), new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE,
                false, false) {
            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
                return NIGHT;
            }

            @Override
            public boolean isFoggyAt(int x, int z) {
                return true;
            }
        });
    }

    private static boolean inArena() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && FearArena.isIn(mc.level) && mc.player != null;
    }

    @SubscribeEvent
    public static void onSelectMusic(SelectMusicEvent event) {
        if (!inArena()) {
            return;
        }
        event.setMusic(switch (FearArena.Arena.at(Minecraft.getInstance().player.getX())) {
            case HEIGHTS -> HEIGHTS;
            case SPIDERS -> SPIDERS;
            case DROWNING -> DROWNING;
        });
    }

    /** How much of the well's depth is above the camera (0 at the water's top, 1 at the bottom). */
    private static float depth(double y) {
        return Mth.clamp((float) ((141 - y) / (141 - 50)), 0, 1);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!inArena()) {
            return;
        }
        Vec3 at = event.getCamera().getPosition();
        if (event.getType() == FogType.WATER && FearArena.Arena.at(at.x) == FearArena.Arena.DROWNING) {
            // Deeper, the water closes in: 40 blocks seen at the top, 10 at the bottom.
            float far = Mth.lerp(depth(at.y), 40, 10);
            event.setNearPlaneDistance(-2);
            event.setFarPlaneDistance(far);
            event.setCanceled(true);
        } else if (event.getType() == FogType.NONE && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            // The dark all round, far off.
            event.setNearPlaneDistance(event.getFarPlaneDistance() * 0.4F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!inArena()) {
            return;
        }
        Vec3 at = event.getCamera().getPosition();
        if (event.getCamera().getFluidInCamera() == FogType.WATER && FearArena.Arena.at(at.x) == FearArena.Arena.DROWNING) {
            float d = depth(at.y), keep = 1 - d * 0.75F;
            event.setRed(0.06F * keep);
            event.setGreen(0.15F * keep);
            event.setBlue(0.55F * keep);
        } else if (event.getCamera().getFluidInCamera() == FogType.NONE) {
            event.setRed((float) NIGHT.x);
            event.setGreen((float) NIGHT.y);
            event.setBlue((float) NIGHT.z);
        }
    }
}
