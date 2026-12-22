package com.zimovka.health;

/**
 * What surrounds the player during one second of the simulation.
 *
 * @param bodyTemp    Cold Sweat body temperature without the fever of the diseases: below zero is cold
 * @param inWater     swimming or standing in water
 * @param inRain      under open sky while it rains
 * @param nearHeat    a campfire, a lit furnace, fire or lava within reach
 * @param powderSnow  the vanilla freezing of powder snow is building up
 * @param food        hunger bar, 0 to 20
 * @param coldProof   no cold can harm the player (Cold Sweat grace or ice resistance)
 * @param heatProof   no heat can harm the player (Cold Sweat grace or fire resistance)
 */
public record Environment(double bodyTemp, boolean inWater, boolean inRain, boolean nearHeat, boolean powderSnow,
                          int food, boolean coldProof, boolean heatProof) {

    public static Environment comfortable() {
        return new Environment(0, false, false, false, false, 20, false, false);
    }

    public Environment withBodyTemp(double value) {
        return new Environment(value, inWater, inRain, nearHeat, powderSnow, food, coldProof, heatProof);
    }

    public Environment withFood(int value) {
        return new Environment(bodyTemp, inWater, inRain, nearHeat, powderSnow, value, coldProof, heatProof);
    }
}
