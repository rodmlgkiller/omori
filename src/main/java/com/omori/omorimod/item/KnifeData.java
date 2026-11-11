package com.omori.omorimod.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * An OMORI's knife (ModAttachments.KNIFE; KnifeRules): the one it has worn its knife into so far ({@code kind}: SHINY
 * KNIFE to RUSTY KNIFE), whether ABBI's RED KNIFE has taken its place, how much HEART it has taken off others hitting
 * them with the knife it has now ({@code dealt}), and with all its knives ever ({@code total}).
 */
public record KnifeData(KnifeKind kind, boolean red, float dealt, double total) {

    public static final KnifeData NEW = new KnifeData(KnifeKind.SHINY, false, 0, 0);

    public static final Codec<KnifeData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            KnifeKind.CODEC.fieldOf("kind").forGetter(KnifeData::kind),
            Codec.BOOL.optionalFieldOf("red", false).forGetter(KnifeData::red),
            Codec.FLOAT.optionalFieldOf("dealt", 0F).forGetter(KnifeData::dealt),
            Codec.DOUBLE.optionalFieldOf("total", 0D).forGetter(KnifeData::total)).apply(instance, KnifeData::new));

    public KnifeData {
        // (The RED KNIFE is never what a knife wears into: it is ABBI's, over whichever it was.)
        if (kind == KnifeKind.RED) {
            kind = KnifeKind.RUSTY;
            red = true;
        }
    }

    /** The knife it has now. */
    public KnifeKind worn() {
        return red ? KnifeKind.RED : kind;
    }

    /** What the knife it has now wears into (none: the RUSTY KNIFE, ABBI's RED KNIFE). */
    public KnifeKind next() {
        return red ? null : kind.next();
    }

    /** How much HEART with the knife it has now wears it into the next; 0: it wears no further. */
    public float needs() {
        return next() == null ? 0 : kind.wears();
    }
}
