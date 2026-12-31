package com.example.gravitypower;

import net.fabricmc.api.ModInitializer;

public class GravityPowerMod implements ModInitializer {
    public static final String MOD_ID = "gravitypower";

    @Override
    public void onInitialize() {
        ModItems.init();
        ModEvents.init();
    }
}
