package com.omori.omorimod.item;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;

import javax.annotation.Nullable;

/**
 * OMORI's knives, as OMORI has them (OmoriSource's data/Weapons.json, ids 2 to 6: each one's params are its ATK, DEF,
 * SPD and LUCK; all of them HIT 100, as OMORI's own HIT here; its picture's cell of img/system/itemWeapons.png is its
 * note's IconIndex: 0, 29, 7, 33 and, the RED KNIFE's, 0 again):
 * <pre>
 *                ATK  DEF  SPD  LUCK
 * SHINY KNIFE     +5                   "A shiny new knife. You can see your reflection in the blade."
 * KNIFE           +7        +2         "A pretty sharp knife. It's been used a few times."
 * DULL KNIFE      +9        +4   +2    "Worn and harder to use. You can no longer see your reflection."
 * RUSTY KNIFE    +11   +2   +6   +4    "Turning a bit brown. It's not what it used to be..."
 * RED KNIFE      +13   +6   +6   +6    "A shiny new knife. You can see something in the blade."
 * </pre>
 * In OMORI the first four are the knife OMORI has as its days go by (given by default on each), and the RED KNIFE is
 * what one of ABBI's TENTACLES gives once she is forgiven. Here (the user's) an OMORI's knife wears as it is used: after
 * so much HEART taken off others hitting them with it ({@link #wears}), it is the next one: SHINY KNIFE, KNIFE, DULL
 * KNIFE, RUSTY KNIFE, and no further; only ABBI's gift makes it the RED KNIFE, whichever it was by then
 * (abyss/AbbiPools). Its ATK is what the knife itself hits for (a point of it a point of attack damage, as the SHINY
 * KNIFE's 5 always were: ShinyKnifeItem); its DEF, SPD and LUCK go to its OMORI's stats as a CHARM's do (OmoriStats).
 * <p>
 * How much each takes to wear: the four of them are for an OMORI's fifty levels, a quarter of them each or so. By the
 * mod's own tables (tools/KnifeWear: the EXP each level asks, the enemies of that level, their HEART and their EXP) an
 * OMORI has taken about 7 000 HEART off its enemies by level 13, 19 000 by level 25 and 27 000 by level 38 (33 000 by
 * level 50): so the SHINY KNIFE wears after 7 000, the KNIFE after 12 000 more, the DULL KNIFE after 8 000 more.
 * <p>
 * What each digs as (the user's: "esa eficiencia haz que escale tambien con el tipo de cuchillo que tenga omori en el
 * momento hasta en el caso maximo siendo este el cuchillo rojo equivalga a una herramienta de netherite con los mejores
 * encantamientos"): a pickaxe, an axe and a shovel at once, of a material and with an Efficiency that go up with it. The
 * SHINY KNIFE as it always was (iron, none); the RED KNIFE netherite with Efficiency V; the three between, a step each:
 * <pre>
 * SHINY KNIFE   iron                      6
 * KNIFE         iron, Efficiency II      11
 * DULL KNIFE    diamond, Efficiency III  18
 * RUSTY KNIFE   diamond, Efficiency IV   25
 * RED KNIFE     netherite, Efficiency V  35
 * </pre>
 * (How fast: its material's speed and what its Efficiency adds, its level squared and one, as the enchantment does. What
 * drops: what its material's pickaxe digs up, so obsidian and ancient debris from the DULL KNIFE on.) Nothing in the game
 * says so: the lines that did, on the knives and in /omoriknife info, are gone (the user's: "quita las lineas de texto de
 * los cuchillos que dicen como pican como herramientas").
 */
public enum KnifeKind {
    SHINY("shiny_knife", 5, 0, 0, 0, 7000, Tiers.IRON, 0),
    KNIFE("knife", 7, 0, 2, 0, 12000, Tiers.IRON, 2),
    DULL("dull_knife", 9, 0, 4, 2, 8000, Tiers.DIAMOND, 3),
    RUSTY("rusty_knife", 11, 2, 6, 4, 0, Tiers.DIAMOND, 4),
    RED("red_knife", 13, 6, 6, 6, 0, Tiers.NETHERITE, 5);

    /** By its id (an attachment saved by an older version, or anything unknown: the SHINY KNIFE). */
    public static final Codec<KnifeKind> CODEC = Codec.STRING.xmap(KnifeKind::byId, KnifeKind::id);

    private final String id;
    private final int attack, defense, speed, luck;
    private final float wears;
    private final Tiers tier;
    private final int efficiency;

    KnifeKind(String id, int attack, int defense, int speed, int luck, float wears, Tiers tier, int efficiency) {
        this.id = id;
        this.attack = attack;
        this.defense = defense;
        this.speed = speed;
        this.luck = luck;
        this.wears = wears;
        this.tier = tier;
        this.efficiency = efficiency;
    }

    /** Its item's id (and its texts'). */
    public String id() {
        return id;
    }

    /** OMORI's ATK of it: what a hit with it is of attack damage, the bare hand's 1 counted in. */
    public int attack() {
        return attack;
    }

    public int defense() {
        return defense;
    }

    public int speed() {
        return speed;
    }

    public int luck() {
        return luck;
    }

    /** Its name as OMORI writes it: SHINY KNIFE, KNIFE, DULL KNIFE, RUSTY KNIFE, RED KNIFE (so in every language here). */
    public String caps() {
        return id.toUpperCase(java.util.Locale.ROOT).replace('_', ' ');
    }

    /** What it gives, as OMORI's menus write it ("ATK +11, DEF +2, SPD +6, LUCK +4"); without its ATK if {@code attack} is not asked. */
    public String stats(boolean attack) {
        StringBuilder out = new StringBuilder();
        int[] values = {attack ? this.attack : 0, defense, speed, luck};
        String[] names = {"ATK", "DEF", "SPD", "LUCK"};
        for (int i = 0; i < values.length; i++) {
            if (values[i] != 0) {
                out.append(out.isEmpty() ? "" : ", ").append(names[i]).append(" +").append(values[i]);
            }
        }
        return out.toString();
    }

    /** The same, as it is for that OMORI with the tables the config has (its ATK: what the config says the knife hits for). */
    public String stats(boolean attack, @Nullable net.minecraft.world.entity.player.Player of) {
        String more = com.omori.omorimod.stats.StatWords.gives(stats(false), of);
        return attack ? "ATK +" + com.omori.omorimod.stats.StatWords.number(com.omori.omorimod.stats.OmoriStatsConfig.knife(this), false)
                + (more.isEmpty() ? "" : ", " + more) : more;
    }

    /** How much HEART taken off others with it wears it into the next one; 0: it wears no further. */
    public float wears() {
        return wears;
    }

    /** The material whose pickaxe, axe and shovel it digs as (how fast before its Efficiency, and what drops). */
    public Tiers tier() {
        return tier;
    }

    /** The level of Efficiency it digs as with (0: none). */
    public int efficiency() {
        return efficiency;
    }

    /**
     * How fast it digs what a pickaxe, an axe or a shovel digs: its material's speed, and what its Efficiency adds (its
     * level squared and one, as the enchantment does for a tool that digs what it is used on).
     */
    public float digSpeed() {
        return tier.getSpeed() + (efficiency > 0 ? efficiency * efficiency + 1 : 0);
    }

    /** What it wears into (the RUSTY KNIFE into nothing; the RED KNIFE is ABBI's gift, not worn into nor out of). */
    @Nullable
    public KnifeKind next() {
        return switch (this) {
            case SHINY -> KNIFE;
            case KNIFE -> DULL;
            case DULL -> RUSTY;
            default -> null;
        };
    }

    public ShinyKnifeItem item() {
        return switch (this) {
            case SHINY -> ModItems.SHINY_KNIFE.get();
            case KNIFE -> ModItems.KNIFE.get();
            case DULL -> ModItems.DULL_KNIFE.get();
            case RUSTY -> ModItems.RUSTY_KNIFE.get();
            case RED -> ModItems.RED_KNIFE.get();
        };
    }

    /** The knife that stack is; null: not one of OMORI's knives. */
    @Nullable
    public static KnifeKind of(ItemStack stack) {
        return stack.getItem() instanceof ShinyKnifeItem knife ? knife.kind() : null;
    }

    public static KnifeKind byId(String id) {
        for (KnifeKind kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return SHINY;
    }

    /** By its place among them (how clients are told which knife something was done with); anything else: the SHINY KNIFE. */
    public static KnifeKind byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : SHINY;
    }

    /** The red of the RED KNIFE's blade in its picture (textures/item/red_knife.png). */
    public static final int BLADE_RED = 0xFFC11414;

    /**
     * What is white in its slashes (OMORI's slash on who it hits, on the blocks it digs, its skills' cuts): red with the
     * RED KNIFE (the user's: "al hacerse con el red knife cambia las partes blancas de los efectos de slash por rojas"),
     * white with the others. A colour to multiply their pictures by: their white is this, their black stays black.
     */
    public int slashTint() {
        return this == RED ? BLADE_RED : 0xFFFFFFFF;
    }
}
