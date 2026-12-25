package com.omori.omorimod.headspace;

import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmData;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * CHARMS hidden where OMORI has them, in the parts of the forest that are here: a faint sparkle where each is
 * (client/HiddenCharmsClient), each player's to find (walked up to: straight to its CHARMS). The 4-LEAF CLOVER at the train
 * station's waiting area (OMORI's map 105, event 28: someone there gives it to HERO, by tile 5, 37); the others OMORI hides
 * are in parts not here yet (the JUNKYARD, OTHERWORLD, the LAST RESORT, the UNDERWATER HIGHWAY, SWEETHEART's castle).
 */
public final class HiddenCharms {

    /** One: its CHARM, its map, where (tiles, its middle). */
    public record Spot(String charm, int map, float tx, float ty) {
    }

    public static final List<Spot> SPOTS = List.of(new Spot("four_leaf_clover", 105, 6.0F, 37.5F));
    /** How near its middle (tiles) one walks for it to be found. */
    private static final float NEAR = 0.7F;

    /**
     * The BOOK (the user's, 2026-12-25): on the bookshelf of BASIL's house (map 98), a sparkle before it; the shelves used
     * (right-clicked), taken. The whole of WELCOME TO BLACK SPACE found, the house is eaten and its bookshelf gone
     * (BasilStage 2): DADDY LONGLEGS has it then.
     */
    public static final String BOOK = "book";
    /** The bookshelf in the house: its blocks from the map's own corner (tools/church/BasilHouse: px 226..254, a block deep). */
    private static final int SHELF_X0 = 14, SHELF_X1 = 15, SHELF_Z = 12, SHELF_TALL = 3;

    private HiddenCharms() {
    }

    /** Whether the house still has its bookshelf at that stage. */
    public static boolean shelfAt(int stage) {
        return stage < 2;
    }

    /** Whether that block is one of the bookshelf's (in HEADSPACE). */
    public static boolean bookshelf(BlockGetter level, BlockPos pos) {
        if (!(level instanceof Level l) || l.dimension() != Headspace.LEVEL || !shelfAt(BasilStage.of(level))) {
            return false;
        }
        HsWorld.Placement at = HsWorld.placement(BasilStage.HOUSE);
        int x = pos.getX() - at.blockX(0), y = pos.getY() - at.y() - 1, z = pos.getZ() - at.blockZ(0);
        return x >= SHELF_X0 && x <= SHELF_X1 && z == SHELF_Z && y >= 0 && y < SHELF_TALL;
    }

    /** Where the BOOK's sparkle is: before the bookshelf, on the floor. */
    public static Vec3 bookAt() {
        HsWorld.Placement at = HsWorld.placement(BasilStage.HOUSE);
        return new Vec3(at.blockX(0) + (SHELF_X0 + SHELF_X1 + 1) / 2.0, at.y() + 1, at.blockZ(0) + SHELF_Z + 1.3);
    }

    /** The bookshelf used: the BOOK taken, by an OMORI that hasn't got it. */
    static void useBookshelf(ServerPlayer player) {
        if (player.isSpectator() || !JuiceUtil.isOmori(player) || !shelfAt(BasilStage.kept())) {
            return;
        }
        find(player, BOOK);
    }

    private static void find(ServerPlayer player, String id) {
        CharmData data = CharmUtil.get(player);
        Charm charm = Charms.get(id);
        if (charm == null || data.has(charm.id())) {
            return;
        }
        CharmUtil.setAndSync(player, data.with(charm.id()));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.ITEM_GET.get(), SoundSource.PLAYERS, 1, 1);
        OmoriMessages.show(player, Component.translatable("block.omori.watermelon.got", Component.literal(charm.name())));
    }

    /** Where it is (on the ground). */
    public static Vec3 at(Spot spot) {
        HsWorld.Placement at = HsWorld.placement(spot.map());
        return new Vec3(at.blockX(0) + 2 * spot.tx(), at.y() + 1 + 2 * Headspace.map(spot.map()).level((int) spot.tx(), (int) spot.ty()),
                at.blockZ(0) + 2 * spot.ty());
    }

    /** Each tick of a player in the Vast Forest: one walked up to, found (if it hasn't got it). */
    static void tick(ServerPlayer player, int id, float x, float y) {
        if (player.isSpectator() || !JuiceUtil.isOmori(player)) {
            return;
        }
        for (Spot spot : SPOTS) {
            if (spot.map() == id && Math.hypot(x - spot.tx(), y - spot.ty()) <= NEAR) {
                find(player, spot.charm());
            }
        }
    }
}
