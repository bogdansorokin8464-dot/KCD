package com.zimovka.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Looks of the HUD, in {@code config/zimovka-client.toml}. */
public final class ZimovkaClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue HOTBAR;
    public static final ForgeConfigSpec.BooleanValue STATUS_BARS;
    public static final ForgeConfigSpec.BooleanValue CONDITION_PANEL;
    public static final ForgeConfigSpec.BooleanValue PANEL_ON_RIGHT;
    public static final ForgeConfigSpec.BooleanValue SCREEN_EFFECTS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("hud");
        HOTBAR = builder.comment("Survivalist hotbar instead of the vanilla one.")
                .define("hotbar", true);
        STATUS_BARS = builder.comment("Stitched bars for health, food, armor, air and experience.")
                .define("statusBars", true);
        CONDITION_PANEL = builder.comment("Panel with body temperature, immunity and diseases.")
                .define("conditionPanel", true);
        PANEL_ON_RIGHT = builder.comment("Put the panel in the top right corner instead of the top left.")
                .define("panelOnRight", false);
        SCREEN_EFFECTS = builder.comment("Frost, fever and sickness effects over the screen.")
                .define("screenEffects", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ZimovkaClientConfig() {
    }
}
