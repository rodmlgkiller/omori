package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.item.LostDataItem;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.network.RecycleAbsorbPayload;
import com.omori.omorimod.recycle.RecycleMachine;
import com.omori.omorimod.recycle.RecycleMachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;

/**
 * The RECYCLING MACHINE on the client (recycle/RecycleMachine): things flying into it (RecycleAbsorbPayload); each one
 * in, a pot's sound (higher and higher while they keep going in within a second of each other), a puff, and it
 * squeezes; while it recycles, no music near it (OMORI fades it out). Its renderer, and LOST DATA's glitch in the
 * inventory.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class RecycleClient {

    /** Within a second of the last one: one more in the combo. */
    private static final int COMBO_TICKS = 20;
    /** Whether a machine near is recycling now (the game time it was last seen so). */
    private static long hushedAt = -100;
    private static boolean hushed;
    /** For tests: the pitch the last thing in was heard at. */
    public static float lastPitch;
    /** For tests: how many things heard setting off into it. */
    public static int absorbSounds;

    static {
        RecycleAbsorbPayload.clientHandler = payload -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.level.getBlockEntity(payload.pos()) instanceof RecycleMachineBlockEntity machine) {
                machine.flights.add(new RecycleMachineBlockEntity.Flight(payload.item(), payload.from(), mc.level.getGameTime()));
                // Off it goes: OMORI's swish, where it was.
                Vec3 from = payload.from();
                mc.level.playLocalSound(from.x, from.y, from.z, com.omori.omorimod.sound.ModSounds.RECYCLE_ABSORB.get(), SoundSource.BLOCKS,
                        0.8F, 0.9F + mc.level.random.nextFloat() * 0.25F, false);
                absorbSounds++;
            }
        };
        RecycleMachineBlockEntity.clientTicker = RecycleClient::tick;
    }

    private RecycleClient() {
    }

    /** (Loads the class, so its handlers are set.) */
    public static void init0() {
    }

    private static void tick(Level level, RecycleMachineBlockEntity machine) {
        long now = level.getGameTime();
        for (var it = machine.flights.iterator(); it.hasNext(); ) {
            RecycleMachineBlockEntity.Flight flight = it.next();
            if (now >= flight.start() + RecycleMachine.FLIGHT_TICKS) {
                it.remove();
                swallowed(level, machine, flight, now);
            }
        }
        if (machine.appeared() >= 0 && now - machine.appeared() < RecycleMachineRenderer.APPEAR_TICKS) {
            // Glitching into being: its dust, its glitches heard.
            Vec3 middle = RecycleMachine.world(RecycleMachine.MIDDLE_PX, 24, -12);
            LostDataItem.specks(level, middle, 1.6, 3);
            if (level.random.nextInt(3) == 0) {
                level.playLocalSound(middle.x, middle.y, middle.z, com.omori.omorimod.sound.ModSounds.MARI_GLITCH.get(), SoundSource.BLOCKS,
                        1, 0.5F + level.random.nextFloat() * 1.1F, false);
            }
            if (level.random.nextInt(15) == 0) {
                level.playLocalSound(middle.x, middle.y, middle.z, com.omori.omorimod.sound.ModSounds.MARI_STATIC.get(), SoundSource.BLOCKS,
                        0.7F, 0.7F + level.random.nextFloat() * 0.6F, false);
            }
        }
        long started = machine.recycling();
        Minecraft mc = Minecraft.getInstance();
        boolean near = mc.player != null && mc.player.position().distanceTo(RecycleMachine.hole()) < 48;
        if (started >= 0 && now >= started && now < started + RecycleMachine.DONE_AT && near) {
            if (!hushed) {
                // OMORI's fades the music out: here it stops.
                mc.getMusicManager().stopPlaying();
            }
            hushed = true;
            hushedAt = now;
        }
    }

    private static void swallowed(Level level, RecycleMachineBlockEntity machine, RecycleMachineBlockEntity.Flight flight, long now) {
        machine.combo = now - machine.swallowed <= COMBO_TICKS ? machine.combo + 1 : 0;
        machine.swallowed = now;
        lastPitch = Math.min(2, 0.75F + machine.combo * 0.07F);
        Vec3 hole = RecycleMachine.hole();
        level.playLocalSound(hole.x, hole.y, hole.z, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 1, lastPitch, false);
        for (int i = 0; i < 4; i++) {
            level.addParticle(ParticleTypes.POOF, hole.x, hole.y, hole.z, (level.random.nextDouble() - 0.5) * 0.06,
                    level.random.nextDouble() * 0.05, (level.random.nextDouble() - 0.5) * 0.06);
        }
        if (flight.item().is(ModItems.LOST_DATA.get())) {
            LostDataItem.specks(level, hole, 0.3, 6);
        }
    }

    /** Whether a RECYCLING MACHINE near is recycling (HeadspaceClient: no music). */
    public static boolean silent() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        }
        hushed = hushed && mc.level.getGameTime() - hushedAt < 3;
        return hushed;
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HeadspaceBlocks.RECYCLE_MACHINE_ENTITY.get(), context -> new RecycleMachineRenderer());
    }

    @SubscribeEvent
    public static void reloads(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> RecycleMachineRenderer.forget());
        event.registerReloadListener((ResourceManagerReloadListener) resources -> TvHouseRenderer.forget());
    }

    @SubscribeEvent
    public static void decorations(RegisterItemDecorationsEvent event) {
        event.register(ModItems.LOST_DATA.get(), new LostDataGlitch());
    }
}
