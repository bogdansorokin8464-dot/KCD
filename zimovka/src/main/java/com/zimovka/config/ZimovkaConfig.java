package com.zimovka.config;

import com.zimovka.health.HealthLogic;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/** Rules of the game, in {@code config/zimovka-common.toml}. */
public final class ZimovkaConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue DISEASES;
    public static final ForgeConfigSpec.DoubleValue PROGRESSION_SPEED;
    public static final ForgeConfigSpec.BooleanValue CONTAGION;
    public static final ForgeConfigSpec.BooleanValue DISEASES_CAN_KILL;
    public static final ForgeConfigSpec.DoubleValue INFECTION_CHANCE;
    public static final ForgeConfigSpec.DoubleValue RAW_FOOD_CHANCE;
    public static final ForgeConfigSpec.DoubleValue SPOILED_FOOD_CHANCE;
    public static final ForgeConfigSpec.BooleanValue DISASSEMBLY;
    public static final ForgeConfigSpec.IntValue DISASSEMBLY_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DISASSEMBLY_RECIPE_TYPES;
    public static final ForgeConfigSpec.BooleanValue WINTER;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("diseases");
        DISEASES = builder.comment("Players can fall ill at all.")
                .define("enabled", true);
        PROGRESSION_SPEED = builder.comment("How fast exposure builds up and diseases get worse.")
                .defineInRange("progressionSpeed", 1.0, 0.1, 10.0);
        CONTAGION = builder.comment("A coughing player can pass a cold or the flu to players nearby.")
                .define("contagion", true);
        DISEASES_CAN_KILL = builder.comment("The last stage of pneumonia, frostbite and infection can kill.",
                        "When off, their damage stops at one heart.")
                .define("canKill", true);
        INFECTION_CHANCE = builder.comment("Chance that a wound from a zombie gets infected.")
                .defineInRange("infectionChance", 0.08, 0.0, 1.0);
        RAW_FOOD_CHANCE = builder.comment("Chance of food poisoning from raw meat and fish (item tag zimovka:raw_food).")
                .defineInRange("rawFoodChance", 0.2, 0.0, 1.0);
        SPOILED_FOOD_CHANCE = builder.comment("Chance of food poisoning from spoiled food (item tag zimovka:spoiled_food).")
                .defineInRange("spoiledFoodChance", 0.5, 0.0, 1.0);
        builder.pop();
        builder.push("disassembly");
        DISASSEMBLY = builder.comment("Items can be taken apart in the disassembly tab of the inventory.")
                .define("enabled", true);
        DISASSEMBLY_SECONDS = builder.comment("The longest one disassembly can take, in seconds.")
                .defineInRange("maxSeconds", 30, 2, 30);
        DISASSEMBLY_RECIPE_TYPES = builder.comment(
                        "Recipe types, besides crafting, smithing and stonecutting, whose results can be taken apart.",
                        "Machines that crush or grind make poor disassembly, so add only ones that assemble.")
                .defineListAllowEmpty(List.of("recipeTypes"), () -> List.of("create:mechanical_crafting"),
                        value -> value instanceof String);
        builder.pop();
        builder.push("seasons");
        WINTER = builder.comment("The year turns: winter comes in on the third day and deepens with every day after.",
                        "When off, the weather stays as the biomes made it.")
                .define("winter", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ZimovkaConfig() {
    }

    public static HealthLogic.Rules rules() {
        return new HealthLogic.Rules(PROGRESSION_SPEED.get().floatValue());
    }
}
