package com.omori.omorimod.headspace;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ForestSegmentsPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * The Vast Forest a piece at a time: at first only the stump and the playground in front of it (and NEIGHBOR'S ROOM's
 * way out) are there; each other part (its maps) comes when its segment is unlocked, the world's. Until then it isn't
 * there at all (Headspace: not laid out, walled where it would be walked into, its ways shut; anyone in it back at the
 * stump), and where it would begin, glitches show (client/ForestGlitchTraces). Each time one comes anew, what in it is
 * there once only comes back with it (beaten, smashed: anew). /vastforest unlock|lock (segment|all), /vastforest segments.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ForestSegments {

    /** A segment: its maps (OmoriSource's). */
    public enum Segment {
        /** Left of the stump: PYREFLY FOREST (and the LOST FOREST past it). */
        PYREFLY(IntStream.concat(IntStream.rangeClosed(152, 163), IntStream.rangeClosed(349, 354)).toArray()),
        /** Up from the stump: NORTH COAST, the beach. */
        BEACH(90),
        /** Right of the stump: the way up the ladder to OTHERWORLD. */
        LADDER(117),
        /** Past the playground: the crossroads (the signpost) and BASIL's crops. */
        CROPS(95),
        /** The rest of the way to BASIL's house, and his house. */
        BASIL(96, 97, 98),
        /** The pinwheels (east of the crossroads; KITE KID's island over them). */
        WINDMILLS(99, 100),
        /** The train station's (west of the crossroads). */
        TRAIN(103, 105),
        /**
         * The bridges between the pinwheels and the train station's (and the pier past the east one, in the fog). No
         * request of their own: they come with the first of the two they join ({@link #joined}; the user's, 2026-12-12:
         * "la zona de los bridges se debe desbloquear junto la zona que esta conectada a esta").
         */
        BRIDGES(101, 102, 104, 326);

        final int[] maps;

        Segment(int... maps) {
            this.maps = maps;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        public static Segment byId(String id) {
            for (Segment s : values()) {
                if (s.id().equals(id)) return s;
            }
            return null;
        }
    }

    /** The client's (ForestSegmentsPayload): the segments unlocked in the world it is in. */
    private static volatile Set<Segment> clientOpen = EnumSet.noneOf(Segment.class);

    private ForestSegments() {
    }

    /** The segment a map belongs to; null if it is always there (the stump, the playground, BLACK SPACE's). */
    @Nullable
    public static Segment of(int map) {
        for (Segment s : Segment.values()) {
            if (Arrays.stream(s.maps).anyMatch(m -> m == map)) return s;
        }
        return null;
    }

    /** Whether the map is there (its segment unlocked, or none). */
    public static boolean open(MinecraftServer server, int map) {
        Segment s = of(map);
        return s == null || data(server).open.contains(s);
    }

    /** The same, as the client knows it. */
    public static boolean clientOpen(int map) {
        Segment s = of(map);
        return s == null || clientOpen.contains(s);
    }

    public static boolean open(Level level, int map) {
        return level.isClientSide() ? clientOpen(map) : open(level.getServer(), map);
    }

    /** The segments unlocked (the server's). */
    public static Set<Segment> unlocked(MinecraftServer server) {
        return EnumSet.copyOf(data(server).open);
    }

    /** Unlocked (or locked): the forest laid out again as it is now, everyone told. */
    public static void set(MinecraftServer server, Segment segment, boolean open) {
        Data d = data(server);
        if (open ? d.open.add(segment) : d.open.remove(segment)) {
            if (open) {
                anew(server, segment);
                if (joined(segment) && d.open.add(Segment.BRIDGES)) {
                    anew(server, Segment.BRIDGES);
                }
            }
            d.setDirty();
            changed(server);
        }
    }

    /** Whether the bridges join that segment (the pinwheels at their east end, the train station's at their west). */
    static boolean joined(Segment segment) {
        return segment == Segment.TRAIN || segment == Segment.WINDMILLS;
    }

    public static void setAll(MinecraftServer server, boolean open) {
        Data d = data(server);
        Set<Segment> was = EnumSet.noneOf(Segment.class);
        was.addAll(d.open);
        d.open.clear();
        if (open) d.open.addAll(Arrays.asList(Segment.values()));
        if (!was.equals(d.open)) {
            for (Segment s : d.open) {
                if (!was.contains(s)) anew(server, s);
            }
            d.setDirty();
            changed(server);
        }
    }

    /**
     * A segment there anew (unlocked: for the first time, or again after it was locked): what in it is there only until
     * it is had back with it, as it was (the crops' LOST SPROUT MOLES, beaten; its WATERMELONS, smashed). Before it is
     * laid out.
     */
    private static void anew(MinecraftServer server, Segment segment) {
        com.omori.omorimod.glitch.TutorialMoles.back(server, segment.maps);
        com.omori.omorimod.something.ForestSomethings.back(server, segment.maps);
        com.omori.omorimod.melon.ForestMelons.back(server, segment.maps);
    }

    private static void changed(MinecraftServer server) {
        Headspace.relayOut();
        PacketDistributor.sendToAllPlayers(payload(server));
    }

    private static ForestSegmentsPayload payload(MinecraftServer server) {
        List<String> ids = new ArrayList<>();
        for (Segment s : data(server).open) ids.add(s.id());
        return new ForestSegmentsPayload(ids);
    }

    /** Told by the server (ForestSegmentsPayload). */
    public static void receive(List<String> ids) {
        Set<Segment> open = EnumSet.noneOf(Segment.class);
        for (String id : ids) {
            Segment s = Segment.byId(id);
            if (s != null) open.add(s);
        }
        clientOpen = open;
    }

    /** Which segments the client knows unlocked, changed as often as they change (ForestGlitchTraces' cache). */
    public static Set<Segment> clientUnlocked() {
        return clientOpen;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, payload(player.server));
        }
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_forest_segments");
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        var segment = Commands.argument("segment", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                java.util.stream.Stream.concat(Arrays.stream(Segment.values()).map(Segment::id), java.util.stream.Stream.of("all")), b));
        event.getDispatcher().register(Commands.literal("vastforest").requires(source -> source.hasPermission(2))
                .then(Commands.literal("unlock").then(segment.executes(c -> run(c.getSource(), StringArgumentType.getString(c, "segment"), true))))
                .then(Commands.literal("lock").then(Commands.argument("segment", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                                java.util.stream.Stream.concat(Arrays.stream(Segment.values()).map(Segment::id), java.util.stream.Stream.of("all")), b))
                        .executes(c -> run(c.getSource(), StringArgumentType.getString(c, "segment"), false))))
                .then(Commands.literal("segments").executes(c -> {
                    Set<Segment> open = data(c.getSource().getServer()).open;
                    StringBuilder sb = new StringBuilder();
                    for (Segment s : Segment.values()) sb.append(sb.isEmpty() ? "" : ", ").append(s.id()).append(open.contains(s) ? " ✔" : " ✖");
                    c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                    return open.size();
                }))
                // STRANGER in BASIL's house (Stranger): to be met again, the next time in.
                .then(Commands.literal("stranger").then(Commands.literal("reset").executes(c -> {
                    var player = c.getSource().getPlayerOrException();
                    Stranger.reset(player);
                    c.getSource().sendSuccess(() -> Component.translatable("command.omori.vastforest.stranger_reset"), true);
                    return 1;
                })))
                // STRANGER's scene in the CHURCH OF SOMETHING (ChurchStranger): to happen again.
                .then(Commands.literal("church").then(Commands.literal("reset").executes(c -> {
                    ChurchStranger.reset(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.translatable("command.omori.vastforest.church_reset"), true);
                    return 1;
                })))
                // The story so far (ForestStory): set back to a stage, or shown.
                .then(Commands.literal("story").executes(c -> {
                    ForestStory.Stage now = ForestStory.stage(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.translatable("command.omori.vastforest.story", now.name().toLowerCase(Locale.ROOT)), false);
                    return now.ordinal();
                }).then(Commands.argument("stage", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(ForestStory.Stage.values()).map(s -> s.name().toLowerCase(Locale.ROOT)), b)).executes(c -> {
                    String id = StringArgumentType.getString(c, "stage");
                    for (ForestStory.Stage s : ForestStory.Stage.values()) {
                        if (s.name().equalsIgnoreCase(id)) {
                            ForestStory.reset(c.getSource().getServer(), s);
                            c.getSource().sendSuccess(() -> Component.translatable("command.omori.vastforest.story", id), true);
                            return 1;
                        }
                    }
                    c.getSource().sendFailure(Component.translatable("command.omori.vastforest.unknown_stage", id));
                    return 0;
                }))));
    }

    private static int run(CommandSourceStack source, String id, boolean open) {
        String key = "command." + OmoriMod.MOD_ID + ".vastforest." + (open ? "unlock" : "lock");
        if (id.equals("all")) {
            setAll(source.getServer(), open);
            source.sendSuccess(() -> Component.translatable(key, id), true);
            return 1;
        }
        Segment s = Segment.byId(id);
        if (s == null) {
            source.sendFailure(Component.translatable("command." + OmoriMod.MOD_ID + ".vastforest.unknown", id));
            return 0;
        }
        set(source.getServer(), s, open);
        source.sendSuccess(() -> Component.translatable(key, id), true);
        return 1;
    }

    /** The world's: the segments unlocked. */
    static final class Data extends SavedData {
        final Set<Segment> open = EnumSet.noneOf(Segment.class);

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            ListTag list = tag.getList("Open", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                Segment s = Segment.byId(list.getString(i));
                if (s != null) d.open.add(s);
            }
            // (A world whose train station's or pinwheels came back before the bridges came with them: there now.)
            if (d.open.stream().anyMatch(ForestSegments::joined)) {
                d.open.add(Segment.BRIDGES);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            for (Segment s : open) list.add(StringTag.valueOf(s.id()));
            tag.put("Open", list);
            return tag;
        }
    }
}
