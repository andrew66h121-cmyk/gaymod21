package com.cuerpos;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CuerposMod.MODID)
public final class CuerposMod {
    public static final String MODID = "cuerpos";

    public CuerposMod(IEventBus bus) {
        ModContent.register(bus);
        bus.addListener(BodyNet::register);
    }
}
