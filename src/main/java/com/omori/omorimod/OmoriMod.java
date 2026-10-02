package com.omori.omorimod;

import com.omori.omorimod.classes.ModAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(OmoriMod.MOD_ID)
public class OmoriMod {

    public static final String MOD_ID = "omori";

    public OmoriMod(IEventBus modBus) {
        ModAttachments.ATTACHMENTS.register(modBus);
    }
}
