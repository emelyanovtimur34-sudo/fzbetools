package com.fzbetools;

import com.fzbetools.network.PacketHandler;
import net.minecraftforge.fml.common.Mod;

@Mod(FzbeToolsMod.MOD_ID)
public class FzbeToolsMod {
    public static final String MOD_ID = "fzbetools";

    public FzbeToolsMod() {
        PacketHandler.register();
    }
}
