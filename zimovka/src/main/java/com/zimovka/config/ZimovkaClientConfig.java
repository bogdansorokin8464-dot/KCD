package com.zimovka.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Looks of the interface, in {@code config/zimovka-client.toml}. */
public final class ZimovkaClientConfig {
    /** The degrees the inventory shows. */
    public enum Degrees {
        CELSIUS,
        FAHRENHEIT,
        /** Whatever Cold Sweat is set to. */
        COLD_SWEAT
    }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue HOTBAR;
    public static final ForgeConfigSpec.BooleanValue VITALS;
    public static final ForgeConfigSpec.BooleanValue AFFLICTIONS;
    public static final ForgeConfigSpec.BooleanValue SCREEN_EFFECTS;
    public static final ForgeConfigSpec.BooleanValue HIDE_TEMPERATURE_HUD;
    public static final ForgeConfigSpec.BooleanValue DARK_INVENTORY;
    public static final ForgeConfigSpec.BooleanValue STATUS_PANEL;
    public static final ForgeConfigSpec.EnumValue<Degrees> DEGREES;
    public static final ForgeConfigSpec.BooleanValue DISASSEMBLY_TAB;
    public static final ForgeConfigSpec.BooleanValue THOUGHTS;
    public static final ForgeConfigSpec.IntValue THOUGHT_INTERVAL;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("hud");
        HOTBAR = builder.comment("Dark hotbar instead of the vanilla one.")
                .define("hotbar", true);
        VITALS = builder.comment("Round meters for health, food, armor and air instead of the vanilla bars.")
                .define("vitals", true);
        AFFLICTIONS = builder.comment("Marks for diseases, dangers and wetness in the bottom right corner.")
                .define("afflictions", true);
        SCREEN_EFFECTS = builder.comment("Frost, fever and sickness effects over the screen.")
                .define("screenEffects", true);
        HIDE_TEMPERATURE_HUD = builder.comment("Hide Cold Sweat's temperature gauges on the screen;",
                        "the temperature is in the inventory instead.")
                .define("hideTemperatureHud", true);
        builder.pop();
        builder.push("inventory");
        DARK_INVENTORY = builder.comment("Dark inventory and tooltips.")
                .define("dark", true);
        STATUS_PANEL = builder.comment("Panel with the temperature and ailments beside the inventory.")
                .define("statusPanel", true);
        DEGREES = builder.comment("Degrees shown in the panel.")
                .defineEnum("degrees", Degrees.CELSIUS);
        DISASSEMBLY_TAB = builder.comment("Disassembly tab above the inventory.")
                .define("disassemblyTab", true);
        builder.pop();
        builder.push("thoughts");
        THOUGHTS = builder.comment("The character remarks on how they feel.")
                .define("enabled", true);
        THOUGHT_INTERVAL = builder.comment("Roughly how many seconds pass between remarks about a lasting trouble.")
                .defineInRange("intervalSeconds", 60, 15, 600);
        builder.pop();
        SPEC = builder.build();
    }

    private ZimovkaClientConfig() {
    }
}
