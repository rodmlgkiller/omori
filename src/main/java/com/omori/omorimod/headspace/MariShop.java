package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.melon.ForestMelons;
import com.omori.omorimod.melon.WatermelonLoot;
import com.omori.omorimod.network.ShopPayload;
import com.omori.omorimod.network.WhiteSpaceActionPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * MARI's shop, as it came to be (the world's). The train station back, OMORI brings "Mari?" by the WATERMELON at its
 * lemonade stand: "OMORI, check this out!" from nowhere, OMORI looking about for her; a glitch at the stand, and there
 * she is behind its counter: her lemonade, the first one free, half price for her brother (client beats "lemonade",
 * WhiteSpaceSceneScreen). Until OMORI has had one it can't walk away ("lemonade_back"). It had one, the stand left:
 * did it like it? She'll open her own shop ("lemonade_after"); a blink of black and she is with OMORI again. Walking
 * across the playground at its MAILBOX's row with her: she stays behind, unscrews it and fits it in her picnic basket
 * ("mailbox_taken"; gone while the screen is black). From then on the MAILBOX stands in a corner of her picnics
 * (MariMailboxEntity): SNACKS and TOYS at OMORI's prices, picked anew every day for each OMORI (better and more the
 * higher its level; MariConfig), now and then a sale day.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class MariShop {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mari.shop.";

    /** How far it has come. */
    public enum Stage {
        /** Nothing yet. */
        NONE,
        /** At her lemonade stand, OMORI to have one. */
        STAND,
        /** OMORI had one; the stand still open. */
        TAKEN,
        /** Back with OMORI, the playground's MAILBOX still there. */
        BACK,
        /** The MAILBOX in her basket: her shop at her picnics. */
        OPEN
    }

    /** The lemonade stand's lemonades, the first free, the rest at half OMORI's price (150): her brother's discount. */
    public static final int LEMONADES = 5, LEMONADE_PRICE = 75;
    /** How near the WATERMELON (blocks) OMORI must come with her, how far from the stand it may go. */
    private static final double COME = 4.5, LEASH = 12;
    /** How near "Mari?" (following OMORI) must be for any of it. */
    private static final double WITH = 12;
    /** OMORI's prices (OmoriSource Items.json). */
    static final Map<PocketItem, Integer> PRICES = new EnumMap<>(PocketItem.class);

    static {
        Object[] prices = {PocketItem.TOFU, 2, PocketItem.CANDY, 10, PocketItem.SMORES, 60, PocketItem.GRANOLA_BAR, 40, PocketItem.NACHOS, 100,
                PocketItem.CHICKEN_WING, 100, PocketItem.HOT_DOG, 150, PocketItem.WAFFLE, 200, PocketItem.PANCAKE, 200, PocketItem.PIZZA_SLICE, 250,
                PocketItem.FISH_TACO, 250, PocketItem.CHEESEBURGER, 300, PocketItem.CHOCOLATE, 50, PocketItem.DONUT, 150, PocketItem.RAMEN, 300,
                PocketItem.SPAGHETTI, 500, PocketItem.POPCORN, 150, PocketItem.FRIES, 200, PocketItem.CHEESE_WHEEL, 250, PocketItem.WHOLE_CHICKEN, 500,
                PocketItem.WHOLE_PIZZA, 500, PocketItem.SNO_CONE, 5000, PocketItem.TOMATO, 250, PocketItem.COMBO_MEAL, 600, PocketItem.PLUM_JUICE, 5,
                PocketItem.APPLE_JUICE, 20, PocketItem.CHERRY_SODA, 70, PocketItem.STAR_FRUIT_SODA, 70, PocketItem.BREADFRUIT_JUICE, 100,
                PocketItem.TASTY_SODA, 150, PocketItem.LEMONADE, 150, PocketItem.PEACH_SODA, 180, PocketItem.ORANGE_JUICE, 200,
                PocketItem.PINEAPPLE_JUICE, 450, PocketItem.GRAPE_SODA, 500, PocketItem.BANANA_SMOOTHIE, 70, PocketItem.MANGO_SMOOTHIE, 200,
                PocketItem.BERRY_SMOOTHIE, 250, PocketItem.MELON_SMOOTHIE, 350, PocketItem.S_BERRY_SMOOTHIE, 500, PocketItem.WATERMELON_JUICE, 1000,
                PocketItem.JACKS, 25, PocketItem.RUBBER_BAND, 75, PocketItem.DYNAMITE, 1000, PocketItem.SPARKLER, 100, PocketItem.CONFETTI, 250,
                PocketItem.POETRY_BOOK, 100, PocketItem.RAIN_CLOUD, 250, PocketItem.PRESENT, 100, PocketItem.AIR_HORN, 250, PocketItem.DANDELION, 250,
                PocketItem.LIFE_JAM, 300, PocketItem.BIG_RUBBER_BAND, 200};
        for (int i = 0; i < prices.length; i += 2) PRICES.put((PocketItem) prices[i], (Integer) prices[i + 1]);
    }

    /** Who last had "come back" said to them (game time): not every tick. */
    private static final Map<UUID, Long> CALLED_BACK = new HashMap<>();
    /** Where each player was last looked at (z): whether it went across the playground's MAILBOX row since. */
    private static final Map<UUID, Double> LAST_Z = new HashMap<>();

    private MariShop() {
    }

    // ---------------------------------------------------------------- the world's

    public static Stage stage(MinecraftServer server) {
        return data(server).stage;
    }

    /** Whether the playground's MAILBOX is in her basket now (not laid out there; at her picnics instead). */
    public static boolean mailboxTaken(MinecraftServer server) {
        return stage(server) == Stage.OPEN;
    }

    static void set(MinecraftServer server, Stage stage) {
        Data d = data(server);
        if (d.stage == stage) return;
        d.stage = stage;
        d.setDirty();
        if (stage == Stage.OPEN || stage == Stage.NONE) {
            // (The playground with its MAILBOX, or without.)
            Headspace.relayOut();
        }
    }

    /** From the start again (tests, /mari shop): no stand, the MAILBOX at the playground, the lemonades all there. */
    public static void reset(MinecraftServer server) {
        Data d = data(server);
        d.stage = Stage.NONE;
        d.lemonades = 0;
        d.days.clear();
        d.setDirty();
        Headspace.relayOut();
        MariEntity mari = MariStory.find(server);
        if (mari != null) {
            mari.setInvisible(false);
            mari.setNoAi(false);
        }
    }

    /**
     * /mari shop: its story put back (or on) to a stage, "Mari?" brought to the player and following it (out of her
     * stand). NONE: before her stand; BACK: the stand over, the MAILBOX still at the playground; OPEN: her shop. Not the
     * stand's own stages (only by its cinematic): whether it was.
     */
    public static boolean toStage(ServerPlayer player, Stage stage) {
        if (stage == Stage.STAND || stage == Stage.TAKEN) {
            return false;
        }
        reset(player.server);
        set(player.server, stage);
        MariEntity mari = MariStory.find(player.server);
        if (mari != null && !mari.isToast()) {
            if (mari.level() == player.level()) {
                Vec3 behind = player.position().subtract(player.getLookAngle().multiply(1.5, 0, 1.5));
                Vec3 at = MariStory.safeSpot(player.serverLevel(), behind);
                mari.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
            }
            mari.setOwner(player.getUUID());
        }
        return true;
    }

    public static void setForTests(MinecraftServer server, Stage stage) {
        set(server, stage);
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "omori_mari_shop");
    }

    // ---------------------------------------------------------------- the lemonade stand (map 105)

    /** Map 105's lemonade stand (its thing: where it is drawn). */
    private static HsMap.Thing stand() {
        for (HsMap.Thing thing : Headspace.map(105).things) {
            if (thing.stand()) return thing;
        }
        throw new IllegalStateException("No lemonade stand in map 105");
    }

    /**
     * Where she serves from: just behind the stand's counter (as deep as it is drawn and solid, HsMap.STAND_DEPTH), in
     * its middle; OMORI before it reaches her. (A little within the wall of its tile beside: she takes no harm there,
     * MariEntity.)
     */
    public static Vec3 behindCounter() {
        HsWorld.Placement at = HsWorld.placement(105);
        HsMap.Thing t = stand();
        return new Vec3(at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 1, at.blockZ(0) + t.planeZ() / 16.0 - HsMap.STAND_DEPTH - 0.35);
    }

    /** The counter's front middle, at OMORI's eyes (the camera turns to it). */
    public static Vec3 counter() {
        HsWorld.Placement at = HsWorld.placement(105);
        HsMap.Thing t = stand();
        return new Vec3(at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 2.4, at.blockZ(0) + t.planeZ() / 16.0);
    }

    /** Where OMORI comes to it (by the WATERMELON set down there). */
    public static Vec3 melon() {
        return Vec3.atBottomCenterOf(ForestMelons.pos(ForestMelons.SPOTS.get(0)));
    }

    /** "Mari?" following that OMORI, near it (to be part of it). */
    @Nullable
    private static MariEntity with(ServerPlayer player) {
        MariEntity mari = MariStory.find(player.server);
        return mari != null && !mari.isToast() && player.getUUID().equals(mari.owner()) && mari.level() == player.level()
                && mari.distanceTo(player) < WITH ? mari : null;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Headspace.isIn(player.level()) || player.tickCount % 5 != 0
                || player.isSpectator() || !JuiceUtil.isOmori(player) || ForestStory.busy(player)) {
            return;
        }
        MinecraftServer server = player.server;
        Stage stage = stage(server);
        // (Not at her stand any more, OMORI not having had one: TOAST, brought back elsewhere... as if it hadn't been yet.)
        MariEntity serving = MariStory.find(server);
        if (stage == Stage.STAND && !atStand(serving)) {
            stage = Stage.NONE;
        }
        // (Where she serves from: one left elsewhere at it by an older stand, put right.)
        if ((stage == Stage.STAND || stage == Stage.TAKEN) && atStand(serving) && serving.position().distanceToSqr(behindCounter()) > 0.01) {
            Vec3 stand = behindCounter();
            serving.moveTo(stand.x, stand.y, stand.z, 0, 0);
            serving.setYHeadRot(0);
            serving.setYBodyRot(0);
        }
        switch (stage) {
            case NONE -> {
                // By the WATERMELON at the train station, with her: her stand.
                MariEntity mari = with(player);
                if (mari != null && ForestSegments.open(server, 105) && player.position().distanceTo(melon()) < COME) {
                    toStand(player, mari);
                }
            }
            case STAND -> {
                // Not away without a lemonade (while she is there to sell it): back to the stand, "come back!".
                Vec3 stand = behindCounter();
                double d = Math.hypot(player.getX() - stand.x, player.getZ() - stand.z);
                if (d > LEASH && d < LEASH * 4 && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == 105) {
                    Vec3 back = stand.add(new Vec3(player.getX() - stand.x, 0, player.getZ() - stand.z).normalize().scale(LEASH - 1.5));
                    player.teleportTo(player.serverLevel(), back.x, player.getY(), back.z, player.getYRot(), player.getXRot());
                    long now = player.level().getGameTime();
                    if (now - CALLED_BACK.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2) > 60) {
                        CALLED_BACK.put(player.getUUID(), now);
                        ForestStory.beat(player, "lemonade_back");
                    }
                }
            }
            case BACK -> {
                // Past the playground's MAILBOX with her: across its row, anywhere along it (wall to wall), walking (not
                // brought there): she takes it.
                double line = HsWorld.placement(Headspace.PLAYGROUND).blockZ(Headspace.MAILBOX_Y) + 1, z = player.getZ();
                Double was = LAST_Z.put(player.getUUID(), z);
                if (was != null && Math.abs(z - was) < 4 && (was - line) * (z - line) <= 0
                        && Headspace.mapAt(player.getX(), player.getY(), z) == Headspace.PLAYGROUND && with(player) != null) {
                    LAST_Z.remove(player.getUUID());
                    ForestStory.beat(player, "mailbox_taken");
                }
            }
            default -> {
            }
        }
    }

    /** Whether she is at her stand, on her feet. */
    static boolean atStand(@Nullable MariEntity mari) {
        return mari != null && !mari.isToast() && mari.isAlive() && mari.position().distanceTo(behindCounter()) < 2;
    }

    /** Off to her stand, unseen (invisible: not her fading, MariFade; her voice from nowhere: client beat "lemonade"). */
    private static void toStand(ServerPlayer player, MariEntity mari) {
        set(player.server, Stage.STAND);
        MariPicnic.cancel(mari);
        mari.setInvisible(true);
        mari.setOwner(null);
        mari.setWaitingFor(player.getUUID());
        mari.getNavigation().stop();
        Vec3 stand = behindCounter();
        // (Facing OMORI's side: south.)
        mari.moveTo(stand.x, stand.y, stand.z, 0, 0);
        mari.setYHeadRot(0);
        mari.setYBodyRot(0);
        mari.setNoAi(true);
        ForestStory.beat(player, "lemonade");
    }

    /** What came of the lemonade stand's beats. */
    public static void act(ServerPlayer player, WhiteSpaceActionPayload.Action action) {
        if (action == WhiteSpaceActionPayload.Action.MARI_MAILBOX_TAKE) {
            // (While OMORI sees nothing:) the playground's MAILBOX gone, in her basket.
            if (stage(player.server) == Stage.BACK) set(player.server, Stage.OPEN);
            return;
        }
        MariEntity mari = MariStory.find(player.server);
        if (mari == null) {
            return;
        }
        ServerLevel level = (ServerLevel) mari.level();
        switch (action) {
            case MARI_LEMONADE_SHOW -> {
                // There she is, behind the counter, with her glitch.
                if (stage(player.server) == Stage.STAND && mari.isInvisible()) {
                    mari.setInvisible(false);
                    MariStory.glitch(level, mari.position().add(0, 1, 0));
                }
            }
            case MARI_LEMONADE_BACK -> {
                // (In the dark a moment:) with OMORI again, behind it.
                if (stage(player.server) == Stage.TAKEN) {
                    Vec3 behind = player.position().subtract(player.getLookAngle().multiply(1.5, 0, 1.5));
                    Vec3 at = MariStory.safeSpot(player.serverLevel(), behind);
                    mari.setNoAi(false);
                    mari.setInvisible(false);
                    mari.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
                    mari.setOwner(player.getUUID());
                    set(player.server, Stage.BACK);
                }
            }
            default -> {
            }
        }
    }

    /** A beat of it over. */
    static void finished(ServerPlayer player, String beat) {
        MinecraftServer server = player.server;
        switch (beat) {
            case "lemonade" -> {
                // (Shown anyway, if the beat was cut short.)
                MariEntity mari = MariStory.find(server);
                if (mari != null) mari.setInvisible(false);
            }
            case "lemonade_after" -> {
                if (stage(server) == Stage.TAKEN) act(player, WhiteSpaceActionPayload.Action.MARI_LEMONADE_BACK);
            }
            case "mailbox_taken" -> {
                if (stage(server) == Stage.BACK) set(server, Stage.OPEN);
            }
            default -> {
            }
        }
    }

    /** Talked to: at her stand, her lemonade (instead of what she can do). Whether it was. */
    static boolean talk(ServerPlayer player, MariEntity mari) {
        Stage stage = stage(player.server);
        if ((stage == Stage.STAND || stage == Stage.TAKEN) && !mari.isToast() && mari.position().distanceTo(behindCounter()) < 3) {
            openLemonade(player, Component.translatable(KEY + "lemonade.open"));
            return true;
        }
        return false;
    }

    private static Component lemonadeTitle() {
        return Component.translatable(KEY + "lemonade.title");
    }

    static void openLemonade(ServerPlayer player, Component message) {
        Data d = data(player.server);
        int left = Math.max(0, LEMONADES - d.lemonades);
        List<ShopPayload.Entry> entries = List.of(new ShopPayload.Entry(new ItemStack(PocketItem.LEMONADE.item()),
                d.lemonades == 0 ? 0 : LEMONADE_PRICE, left));
        PacketDistributor.sendToPlayer(player, new ShopPayload(ShopPayload.LEMONADE, lemonadeTitle(), entries, message, true));
    }

    // ---------------------------------------------------------------- her MAILBOX (at her picnics)

    /** A thing in her shop today: what, its price today, how many she had. */
    public record Good(PocketItem item, int price, int stock) {
    }

    /** What OMORI's level makes of the WATERMELONS' stages (their SNACKS and TOYS). */
    static WatermelonLoot.Stage stageFor(int level) {
        return level <= 10 ? WatermelonLoot.Stage.ONE : level <= 20 ? WatermelonLoot.Stage.TWO : level <= 35 ? WatermelonLoot.Stage.THREE : WatermelonLoot.Stage.FOUR;
    }

    /** The day (Minecraft's: the Overworld's). */
    static long day(MinecraftServer server) {
        return server.overworld().getDayTime() / 24000;
    }

    /** Whether today is a sale day, and how much off (percent). */
    static int saleToday(MinecraftServer server) {
        RandomSource r = RandomSource.create(day(server) * 0x5DEECE66DL + 11);
        return r.nextDouble() < MariConfig.shopSaleChance() ? 10 + 5 * r.nextInt(5) : 0;
    }

    /**
     * Her goods today for that OMORI: from the WATERMELONS' SNACKS and TOYS of its level's stage (and some of the stage
     * before), as many different ones as MariConfig says, picked anew each day; more of each the cheaper it is and the
     * higher OMORI's level; at OMORI's prices (less on a sale day).
     */
    public static List<Good> goods(ServerPlayer player) {
        int level = OmoriExp.getLevel(player);
        WatermelonLoot.Stage stage = stageFor(level);
        RandomSource r = RandomSource.create(day(player.server) * 31 + player.getUUID().getLeastSignificantBits());
        List<WatermelonLoot.Entry<PocketItem>> pool = new ArrayList<>();
        for (var e : WatermelonLoot.items(stage)) {
            if (PRICES.containsKey(e.thing())) pool.add(new WatermelonLoot.Entry<>(e.thing(), e.weight() * 2));
        }
        if (stage.ordinal() > 0) {
            for (var e : WatermelonLoot.items(WatermelonLoot.Stage.values()[stage.ordinal() - 1])) {
                if (PRICES.containsKey(e.thing()) && pool.stream().noneMatch(p -> p.thing() == e.thing())) pool.add(e);
            }
        }
        int sale = saleToday(player.server);
        List<Good> goods = new ArrayList<>();
        int wanted = MariConfig.shopItems();
        while (goods.size() < wanted && !pool.isEmpty()) {
            PocketItem item = WatermelonLoot.roll(pool, r);
            pool.removeIf(e -> e.thing() == item);
            int price = PRICES.get(item);
            int stock = (price <= 50 ? 5 : price <= 200 ? 3 : price <= 500 ? 2 : 1) + level / 15;
            goods.add(new Good(item, Math.max(1, price * (100 - sale) / 100), stock));
        }
        return goods;
    }

    /** Used: today's goods (what is left of them for that OMORI), and what she says. */
    public static void openMailbox(ServerPlayer player) {
        int sale = saleToday(player.server);
        Component said = sale > 0 ? Component.translatable(KEY + "sale", sale)
                : Component.translatable(KEY + "greet." + player.getRandom().nextInt(GREETINGS));
        sendMailbox(player, said);
    }

    /** How many greetings she has. */
    static final int GREETINGS = 5;

    private static void sendMailbox(ServerPlayer player, Component message) {
        List<Good> goods = goods(player);
        int[] taken = taken(player);
        List<ShopPayload.Entry> entries = new ArrayList<>();
        for (int i = 0; i < goods.size(); i++) {
            Good g = goods.get(i);
            entries.add(new ShopPayload.Entry(new ItemStack(g.item().item()), g.price(), Math.max(0, g.stock() - (i < taken.length ? taken[i] : 0))));
        }
        PacketDistributor.sendToPlayer(player, new ShopPayload(ShopPayload.MARI, Component.translatable(KEY + "title"), entries, message, true));
    }

    /** What that OMORI has taken of today's goods (each). */
    private static int[] taken(ServerPlayer player) {
        Data d = data(player.server);
        long day = day(player.server);
        int[] t = d.days.get(player.getUUID());
        if (t == null || t.length == 0 || t[0] != (int) day) {
            t = new int[1 + MariConfig.shopItems()];
            t[0] = (int) day;
            d.days.put(player.getUUID(), t);
            d.setDirty();
        }
        return java.util.Arrays.copyOfRange(t, 1, t.length);
    }

    private static void take(ServerPlayer player, int index) {
        int[] t = data(player.server).days.get(player.getUUID());
        if (t != null && index + 1 < t.length) {
            t[index + 1]++;
            data(player.server).setDirty();
        }
    }

    // ---------------------------------------------------------------- buying

    /** One taken (at the price the player saw), from the stand or her MAILBOX. */
    public static void buy(ServerPlayer player, String shop, int index, int seenPrice) {
        if (ShopPayload.LEMONADE.equals(shop)) {
            Data d = data(player.server);
            if (index != 0 || !(d.stage == Stage.STAND || d.stage == Stage.TAKEN)) return;
            if (d.lemonades >= LEMONADES) {
                openLemonade(player, Component.translatable(KEY + "lemonade.none_left"));
                return;
            }
            int price = d.lemonades == 0 ? 0 : LEMONADE_PRICE;
            if (!pay(player, price, seenPrice)) {
                openLemonade(player, Component.translatable(KEY + "no_clams"));
                return;
            }
            d.lemonades++;
            d.setDirty();
            give(player, PocketItem.LEMONADE);
            set(player.server, Stage.TAKEN);
            openLemonade(player, Component.translatable(KEY + (price == 0 ? "lemonade.free" : "lemonade.bought")));
            return;
        }
        if (!ShopPayload.MARI.equals(shop) || stage(player.server) != Stage.OPEN) {
            return;
        }
        List<Good> goods = goods(player);
        int[] taken = taken(player);
        if (index < 0 || index >= goods.size()) return;
        Good g = goods.get(index);
        if (g.stock() - taken[index] <= 0) {
            sendMailbox(player, Component.translatable(KEY + "none_left"));
            return;
        }
        if (!pay(player, g.price(), seenPrice)) {
            sendMailbox(player, Component.translatable(KEY + "no_clams"));
            return;
        }
        take(player, index);
        give(player, g.item());
        sendMailbox(player, Component.translatable(KEY + "thanks." + player.getRandom().nextInt(3), g.item().displayName()));
    }

    /** Paid, if it can be (never more than it was shown at). */
    private static boolean pay(ServerPlayer player, int price, int seenPrice) {
        if (price > seenPrice || ClamsUtil.get(player) < price) {
            return false;
        }
        ClamsUtil.add(player, -price);
        return true;
    }

    private static void give(ServerPlayer player, PocketItem item) {
        ItemStack bought = new ItemStack(item.item());
        if (!player.getInventory().add(bought) || !bought.isEmpty()) {
            Vec3 look = player.getLookAngle();
            ItemEntity dropped = new ItemEntity(player.level(), player.getX() + look.x * 1.2, player.getEyeY() - 0.4, player.getZ() + look.z * 1.2, bought);
            dropped.setPickUpDelay(20);
            player.level().addFreshEntity(dropped);
        }
        ModSounds.playAt(player, ModSounds.MENU_EQUIP);
    }

    /** A shop closed: the stand, once OMORI has had a lemonade: did it like it? */
    public static void closed(ServerPlayer player, String shop) {
        if (ShopPayload.LEMONADE.equals(shop) && stage(player.server) == Stage.TAKEN) {
            ForestStory.beat(player, "lemonade_after");
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CALLED_BACK.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- kept

    static final class Data extends SavedData {
        Stage stage = Stage.NONE;
        int lemonades;
        /** Per OMORI: the day, then how many it took of each of that day's goods. */
        final Map<UUID, int[]> days = new HashMap<>();

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data d = new Data();
            try {
                d.stage = Stage.valueOf(tag.getString("Stage"));
            } catch (IllegalArgumentException e) {
                d.stage = Stage.NONE;
            }
            d.lemonades = tag.getInt("Lemonades");
            CompoundTag days = tag.getCompound("Days");
            for (String key : days.getAllKeys()) {
                try {
                    d.days.put(UUID.fromString(key), days.getIntArray(key));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putString("Stage", stage.name());
            tag.putInt("Lemonades", lemonades);
            CompoundTag days = new CompoundTag();
            this.days.forEach((id, t) -> days.putIntArray(id.toString(), t));
            tag.put("Days", days);
            return tag;
        }
    }
}
