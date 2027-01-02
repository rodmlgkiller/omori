package com.omori.omorimod.kitekid;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.KiteSheets;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.KeptItems;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * KITE KID's fight, up on his island over PINWHEEL FOREST (map 100: up map 99's ladder, once the Vast Forest's fear of
 * heights is overcome), where OMORI's KITE KID stands (tile 15, 7, the island's north tip). Laid out as the fears' are
 * (fear/FearArena: he shows himself, then his bar and the fight; nobody left, he goes back as he was):
 * <ul>
 *     <li>He is there while an OMORI that hasn't beaten him is about the island (each OMORI beats him once: saved,
 *     omori_kite_kid): at the edge, his back to it, KID'S KITE out over the drop on its string.</li>
 *     <li>Come within REVEAL_RANGE, he glitches, turns round and runs at them, their eyes held on him (KiteKidEntity
 *     #reveal); KID'S KITE's string snaps and it comes too. Then his bar and the fight (OMORI's battle theme against
 *     the lesser SOMETHINGS, "Fade": client/kitekid/KiteKidClient).</li>
 *     <li>The fight is everyone OMORI on the island near him (FIGHT_RANGE); nobody there for 3 seconds (gone down,
 *     fallen off, beaten), it is over: his kites gone, he back at the edge, whole.</li>
 *     <li>Beaten: he glitches out and is gone (KiteKidEntity#tickDeath). Everyone OMORI who fought him and hadn't beaten
 *     him yet gets what OMORI's gave (1000 EXP; his CLAMS, 350 and as any foe; charms as ClamsUtil has them) and a LOST
 *     DATA, straight into its inventory (item/KeptItems), all told at once as he goes.</li>
 * </ul>
 * As the settings have him with the players who are no OMORI (omori-foes.toml), what is here of an OMORI is of them too: as
 * he comes, they are nothing to him.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class KiteKidFight {

    /** Where he stands: map 100 (PINWHEEL FOREST), tile 15, 7, as OMORI's KITE KID. */
    public static final int MAP = 100, TILE_X = 15, TILE_Y = 7;
    /** How near (blocks, across) an OMORI comes for him to turn round; how near he is there at all; the fight's reach. */
    public static final double REVEAL_RANGE = 11, SHOWN_RANGE = 60, FIGHT_RANGE = 40;
    /** How many glitched kites at once, at most. */
    public static final int MAX_GLITCHED = 4;
    /** KID'S KITE, mended: that part of its HEART back; made again: with that part of it. */
    public static final float REPAIRED = 0.25F, REMADE = 0.5F;
    /** Nobody in the fight this long (ticks): over. Nobody about this long while he waits: he goes (back when someone comes). */
    private static final int AWAY_TICKS = 60, ALONE_TICKS = 100;
    private static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);

    @Nullable
    private static UUID kid, kidsKite;
    private static final Set<UUID> glitched = new HashSet<>();
    /** Everyone who has been in this fight (what an OMORI gets when he is beaten). */
    private static final Set<UUID> fought = new HashSet<>();
    private static int away, alone;
    /** Glitched kites about to come out (KiteKidEntity's call): where the air tears, until they do. */
    private static final List<Vec3> tears = new ArrayList<>();

    /** Something to do later (once he has gone): when (game time), what. */
    private record Later(long at, Runnable action) {
    }

    private static final List<Later> later = new ArrayList<>();

    private KiteKidFight() {
    }

    // ---------------------------------------------------------------- where

    /** His spot: tile 15, 7 of map 100, standing on its floor. */
    public static Vec3 spot() {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new Vec3(at.blockX(TILE_X) + 1.0, at.y() + 1, at.blockZ(TILE_Y) + 1.0);
    }

    /** KID'S KITE on its string: out over the drop beyond him (north), well up. */
    static Vec3 kiteOut() {
        return spot().add(0.6, 6.5, -8);
    }

    @Nullable
    private static ServerLevel level(MinecraftServer server) {
        return server.getLevel(Headspace.levelOf(MAP));
    }

    // ---------------------------------------------------------------- who

    private static boolean able(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !OmoriDefeat.active(player);
    }

    /** Someone he may go after: an OMORI; anyone else, as set. */
    private static boolean hisToFight(ServerPlayer player) {
        return able(player) && (JuiceUtil.isOmori(player) || FoeRules.of(KiteKidKind.KITE_KID).others() != Others.IGNORES);
    }

    private static double across(Entity entity, Vec3 at) {
        double dx = entity.getX() - at.x, dz = entity.getZ() - at.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Everyone in his fight (the OMORIS; whoever else he goes after): on the island near his spot (FIGHT_RANGE across), up there with him. */
    public static List<ServerPlayer> fighters(ServerLevel level) {
        Vec3 spot = spot();
        KiteKidEntity him = kid(level);
        return level.players().stream().filter(p -> able(p) && (him == null ? JuiceUtil.isOmori(p) : him.after(p)) && across(p, spot) < FIGHT_RANGE
                && p.getY() > spot.y - 6 && p.getY() < spot.y + 24).toList();
    }

    /** Whether {@code player} has beaten him (he is never there for them again). */
    public static boolean beatenBy(ServerPlayer player) {
        return data(player.server).beaten.contains(player.getUUID());
    }

    /** Forgotten (he is there for them again) or marked beaten (/kitekid). */
    public static void setBeaten(ServerPlayer player, boolean beaten) {
        Data data = data(player.server);
        if (beaten ? data.beaten.add(player.getUUID()) : data.beaten.remove(player.getUUID())) {
            data.setDirty();
        }
    }

    // ---------------------------------------------------------------- them

    @Nullable
    public static KiteKidEntity kid(ServerLevel level) {
        return kid != null && level.getEntity(kid) instanceof KiteKidEntity k && !k.isRemoved() ? k : null;
    }

    @Nullable
    public static FlyingKite kidsKite(ServerLevel level) {
        return kidsKite != null && level.getEntity(kidsKite) instanceof FlyingKite k && k.isAlive() ? k : null;
    }

    public static List<FlyingKite> glitchedKites(ServerLevel level) {
        List<FlyingKite> kites = new ArrayList<>();
        for (UUID id : glitched) {
            if (level.getEntity(id) instanceof FlyingKite k && k.isAlive()) {
                kites.add(k);
            }
        }
        return kites;
    }

    // ---------------------------------------------------------------- every tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = level(event.getServer());
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        if (!later.isEmpty()) {
            List<Later> due = later.stream().filter(l -> l.at <= now).toList();
            later.removeAll(due);
            due.forEach(l -> l.action.run());
        }
        glitched.removeIf(id -> !(level.getEntity(id) instanceof FlyingKite k) || !k.isAlive());
        KiteKidEntity him = kid(level);
        Vec3 spot = spot();
        if (him == null) {
            kid = null;
            if (later.isEmpty() && level.getDifficulty() != Difficulty.PEACEFUL && level.isLoaded(BlockPos.containing(spot))
                    && ForestSegments.open(level, MAP) && someoneUnbeaten(level, spot, SHOWN_RANGE)) {
                put(level, spot);
            }
            return;
        }
        switch (him.state()) {
            case IDLE -> {
                if (!someoneUnbeaten(level, spot, SHOWN_RANGE)) {
                    // Nobody he is there for: he goes (back when someone comes).
                    if (++alone > ALONE_TICKS) {
                        clear(level);
                    }
                    return;
                }
                alone = 0;
                ServerPlayer seer = level.players().stream().filter(p -> able(p) && him.after(p) && !beatenBy(p) && across(p, him.position()) < REVEAL_RANGE
                        && Math.abs(p.getY() - him.getY()) < 4).findFirst().orElse(null);
                if (seer != null) {
                    reveal(level, him, seer);
                }
            }
            case REVEAL, FIGHT -> {
                List<ServerPlayer> fighters = fighters(level);
                fighters.forEach(p -> fought.add(p.getUUID()));
                if (fighters.isEmpty()) {
                    if (++away > AWAY_TICKS) {
                        backToTheEdge(level, him);
                    }
                } else {
                    away = 0;
                }
                tearsTick(level);
            }
            case GOING -> {
            }
        }
    }

    /** Someone he may go after that hasn't beaten him about the island. */
    private static boolean someoneUnbeaten(ServerLevel level, Vec3 spot, double range) {
        return level.players().stream().anyMatch(p -> hisToFight(p) && !beatenBy(p) && across(p, spot) < range && p.getY() > spot.y - 12);
    }

    /** Him at the edge, KID'S KITE out over the drop on its string. */
    private static void put(ServerLevel level, Vec3 spot) {
        KiteKidEntity him = KiteKidEntities.KITE_KID.get().create(level);
        if (him == null) {
            return;
        }
        him.moveTo(spot.x, spot.y, spot.z, 180, 0);
        him.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(spot)), MobSpawnType.EVENT, null);
        him.setOmoriLevel(him.rules().levels(FoePlace.KITE_ISLAND)[0]);
        him.standAt(spot);
        level.addFreshEntity(him);
        kid = him.getUUID();
        fought.clear();
        away = alone = 0;
        tieKite(level, him);
    }

    /** KID'S KITE on his string again (a new one, if it was lost). */
    private static void tieKite(ServerLevel level, KiteKidEntity him) {
        FlyingKite kite = kidsKite(level);
        if (kite == null) {
            kite = KiteKidEntities.KIDS_KITE.get().create(level);
            if (kite == null) {
                return;
            }
            Vec3 out = kiteOut();
            kite.moveTo(out.x, out.y, out.z, 180, 0);
            kite.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(out)), MobSpawnType.EVENT, null);
            level.addFreshEntity(kite);
            kidsKite = kite.getUUID();
        }
        asHeIs(him, kite);
        kite.setHealth(kite.getMaxHealth());
        kite.tie(him, kiteOut());
    }

    /** As strong as he is (where its own levels are set, the nearest of them). */
    private static void asHeIs(KiteKidEntity him, FlyingKite kite) {
        kite.setOmoriLevel(kite.rules().levelWith(FoePlace.KITE_ISLAND, him.omoriLevel()));
    }

    /** He turns round to {@code seer}: as strong as the strongest OMORI about (within his levels). */
    private static void reveal(ServerLevel level, KiteKidEntity him, ServerPlayer seer) {
        List<ServerPlayer> watching = level.players().stream().filter(p -> able(p) && him.after(p) && across(p, him.position()) < FIGHT_RANGE).toList();
        him.setOmoriLevel(him.rules().level(FoePlace.KITE_ISLAND, FoeRules.strongest(watching)));
        him.setHealth(him.getMaxHealth());
        FlyingKite kite = kidsKite(level);
        if (kite != null) {
            asHeIs(him, kite);
            kite.setHealth(kite.getMaxHealth());
        }
        fought.clear();
        watching.forEach(p -> fought.add(p.getUUID()));
        away = 0;
        him.reveal(seer, watching);
    }

    /** Nobody left in the fight: his kites gone, KID'S KITE back on its string, he back at the edge, whole. */
    private static void backToTheEdge(ServerLevel level, KiteKidEntity him) {
        for (FlyingKite kite : glitchedKites(level)) {
            kite.discard();
        }
        glitched.clear();
        tears.clear();
        him.standAt(spot());
        tieKite(level, him);
        fought.clear();
        away = 0;
    }

    /** All of them gone (nobody about he is there for). */
    private static void clear(ServerLevel level) {
        KiteKidEntity him = kid(level);
        if (him != null && him.isAlive()) {
            him.discard();
        }
        FlyingKite kite = kidsKite(level);
        if (kite != null) {
            kite.discard();
        }
        glitchedKites(level).forEach(Entity::discard);
        kid = kidsKite = null;
        glitched.clear();
        tears.clear();
        fought.clear();
        alone = away = 0;
    }

    // ---------------------------------------------------------------- his kites

    /** KID'S KITE's string snaps (he turned round): it comes after them too. */
    static void letKiteGo(KiteKidEntity him) {
        FlyingKite kite = kidsKite((ServerLevel) him.level());
        if (kite != null) {
            kite.letGo();
        }
    }

    /** How many glitched kites at once, at most, as set. */
    static int mostGlitched(KiteKidEntity him) {
        return him.rules().many(KiteSheets.KITE_KID_CALL, MAX_GLITCHED);
    }

    /** The air tearing where {@code count} glitched kites will come out, about {@code target} (KiteKidEntity's call). */
    static void openTears(KiteKidEntity him, LivingEntity target, int count) {
        tears.clear();
        ServerLevel level = (ServerLevel) him.level();
        int room = mostGlitched(him) - glitchedKites(level).size();
        for (int i = 0; i < Math.min(count, room); i++) {
            double angle = him.getRandom().nextDouble() * Mth.TWO_PI, radius = 3.5 + him.getRandom().nextDouble() * 2;
            tears.add(target.position().add(Math.cos(angle) * radius, 2.5 + him.getRandom().nextDouble() * 1.5, Math.sin(angle) * radius));
        }
    }

    /** The tears showing (they come out of them in a moment): the glitch's specks swirling there. */
    private static void tearsTick(ServerLevel level) {
        for (Vec3 at : tears) {
            level.sendParticles(new DustParticleOptions(level.getRandom().nextBoolean() ? PINK : CYAN, 1.4F), at.x, at.y, at.z, 4, 0.35, 0.35, 0.35, 0);
            level.sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 3, 0.2, 0.2, 0.2, 0.4);
        }
    }

    /** Out of the tears: glitched kites, after them with him. */
    static void callKites(KiteKidEntity him) {
        ServerLevel level = (ServerLevel) him.level();
        for (Vec3 at : tears) {
            if (glitchedKites(level).size() >= mostGlitched(him)) {
                break;
            }
            FlyingKite kite = KiteKidEntities.GLITCHED_KITE.get().create(level);
            if (kite == null) {
                continue;
            }
            kite.moveTo(at.x, at.y, at.z, him.getRandom().nextFloat() * 360, 0);
            kite.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.MOB_SUMMONED, null);
            asHeIs(him, kite);
            level.addFreshEntity(kite);
            glitched.add(kite.getUUID());
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.02);
        }
        if (!tears.isEmpty()) {
            Vec3 first = tears.get(0);
            level.playSound(null, first.x, first.y, first.z, KiteKidEntity.sound("ba_fly", false), net.minecraft.sounds.SoundSource.HOSTILE, 1.1F, 1.3F);
        }
        tears.clear();
    }

    /** His REPAIR done: KID'S KITE a quarter of its HEART back (OMORI's REPAIR); lost, made again at half, off his hands. */
    static void repairKite(KiteKidEntity him) {
        ServerLevel level = (ServerLevel) him.level();
        FlyingKite kite = kidsKite(level);
        if (kite != null) {
            kite.heal(kite.getMaxHealth() * him.rules().heals(KiteSheets.KITE_KID_REPAIR));
        } else {
            float whole = Math.min(1, REMADE * him.rules().power(KiteSheets.KITE_KID_REPAIR));
            kite = whole <= 0 ? null : KiteKidEntities.KIDS_KITE.get().create(level);
            if (kite == null) {
                return;
            }
            kite.moveTo(him.getX(), him.getY() + 1.8, him.getZ(), him.getYRot(), 0);
            kite.finalizeSpawn(level, level.getCurrentDifficultyAt(him.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            asHeIs(him, kite);
            kite.setHealth(kite.getMaxHealth() * whole);
            level.addFreshEntity(kite);
            kidsKite = kite.getUUID();
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, kite.getX(), kite.getY() + 0.4, kite.getZ(), 10, 0.6, 0.3, 0.6, 0);
        level.playSound(null, kite.getX(), kite.getY(), kite.getZ(), KiteKidEntity.sound("ba_repair", false), net.minecraft.sounds.SoundSource.HOSTILE, 1, 1.2F);
    }

    /** OMORI's animation {@code animation} on {@code on} ("something:" + its id), for whoever sees them. */
    static void showAnimation(LivingEntity caster, LivingEntity on, int animation) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(caster.getId(), on.getId(), "something:" + animation, 0));
    }

    // ---------------------------------------------------------------- beaten

    /**
     * He went down: his kites fall; to everyone OMORI that fought him and hadn't beaten him, what OMORI's KITE KID gave
     * (now: they keep it even if they go); once he has glitched out, a LOST DATA into each one's inventory, and what each
     * got told.
     */
    static void beaten(KiteKidEntity him) {
        ServerLevel level = (ServerLevel) him.level();
        FlyingKite kite = kidsKite(level);
        if (kite != null) {
            kite.kill();
        }
        glitchedKites(level).forEach(LivingEntity::kill);
        glitched.clear();
        tears.clear();
        List<ServerPlayer> rewarded = new ArrayList<>();
        int exp = him.expGiven(), clams = ClamsUtil.worth(him) + him.clamsGiven();
        List<int[]> got = new ArrayList<>();
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            if (player != null && !JuiceUtil.isOmori(player) && him.rules().others() != Others.IGNORES) {
                // (No OMORI: beaten by them too, and what he leaves of Minecraft's experience is all there is for them.)
                setBeaten(player, true);
            }
            if (player == null || !JuiceUtil.isOmori(player) || beatenBy(player)) {
                continue;
            }
            Charm charm = CharmUtil.worn(player);
            int theirExp = (int) Math.round(exp * (charm == null ? 1 : charm.expMultiplier()));
            int theirClams = clams * (charm != null && charm.has(CharmEffect.CLAMS_X2) ? 2 : 1);
            OmoriExp.addAndSync(player, theirExp);
            ClamsUtil.add(player, theirClams);
            setBeaten(player, true);
            rewarded.add(player);
            got.add(new int[]{theirClams, theirExp});
        }
        fought.clear();
        long now = level.getGameTime();
        later.add(new Later(now + KiteKidEntity.GOING_TICKS, () -> {
            // Gone: a LOST DATA straight into each one's inventory, and what each got, all at once.
            for (int i = 0; i < rewarded.size(); i++) {
                ServerPlayer player = rewarded.get(i);
                int[] g = got.get(i);
                KeptItems.giveLostData(player, 1, false);
                ModSounds.playAt(player, ModSounds.ITEM_GET);
                OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".kitekid.rewards", g[0], g[1]));
            }
            kid = null;
            kidsKite = null;
        }));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        kid = kidsKite = null;
        glitched.clear();
        fought.clear();
        tears.clear();
        later.clear();
        away = alone = 0;
    }

    // ---------------------------------------------------------------- saved: who has beaten him

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_kite_kid");
    }

    static final class Data extends SavedData {
        final Set<UUID> beaten = new HashSet<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            ListTag list = tag.getList("Beaten", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                try {
                    d.beaten.add(UUID.fromString(list.getString(i)));
                } catch (IllegalArgumentException ignored) {
                    // (Not a player's id: left out.)
                }
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            beaten.forEach(id -> list.add(StringTag.valueOf(id.toString())));
            tag.put("Beaten", list);
            return tag;
        }
    }
}
