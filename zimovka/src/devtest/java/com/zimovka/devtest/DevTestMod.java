package com.zimovka.devtest;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Development helper, never shipped: with -Dzimovka.screenshots=true the client takes screenshots and quits. */
@Mod(DevTestMod.ID)
public class DevTestMod {
    public static final String ID = "zimovka_devtest";

    public DevTestMod() {
        if (FMLEnvironment.dist == Dist.CLIENT && Boolean.getBoolean("zimovka.screenshots")) {
            MinecraftForge.EVENT_BUS.register(new ScreenshotTour());
        }
    }
}
