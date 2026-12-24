package com.zimovka.character;

import java.util.*;

/** Traits are deliberately data-driven in one place: positive traits cost one point, drawbacks refund one. */
public enum CharacterPerk {
    QUICK_LEARNER(true,"Quick learner", "Gain experience 15% faster."),
    STRONG(true,"Strong", "Deal 15% more melee damage."),
    RUNNER(true,"Runner", "Move 12% faster."),
    TOUGH(true,"Tough", "Gain two extra hearts."),
    COLD_HARDY(true,"Cold hardy", "Improved resistance to cold."),
    HEAT_HARDY(true,"Heat hardy", "Improved resistance to heat."),
    LIGHTFOOT(true,"Lightfoot", "Move quietly; 10% faster crouching."),
    HARDY(true,"Hardy", "Recover from illness faster."),
    IRON_STOMACH(true,"Iron stomach", "Food restores 15% more hunger."),
    SCAVENGER(true,"Scavenger", "Find more useful salvage when dismantling."),
    HANDY(true,"Handy", "Mine blocks 15% faster."),
    MARKSMAN(true,"Marksman", "Deal 10% more projectile damage."),
    SWIFT_HANDS(true,"Swift hands", "Attack 10% faster."),
    STURDY(true,"Sturdy", "Take 10% less damage."),
    NIGHT_EYES(true,"Night eyes", "Longer night vision after drinking a potion."),
    LUCKY(true,"Lucky", "Small bonus to fishing and loot luck."),
    PACK_MULE(true,"Pack mule", "Carry weight penalty reduced; +1 armor."),
    FIREKEEPER(true,"Fire keeper", "Better warmth while near a heat source."),
    MEDIC(true,"Medic", "Medicine is 20% more effective."),
    CRAFTSMAN(true,"Craftsman", "Can craft basic recipes without a table."),
    FRAIL(false,"Frail", "Maximum health reduced by two hearts."),
    WEAK(false,"Weak", "Deal 15% less melee damage."),
    SLOW(false,"Slow", "Move 12% slower."),
    FRAGILE(false,"Fragile", "Take 15% more damage."),
    COLD_SENSITIVE(false,"Cold sensitive", "Cold affects you more strongly."),
    HEAT_SENSITIVE(false,"Heat sensitive", "Heat affects you more strongly."),
    SICKLY(false,"Sickly", "Illness recovery takes longer."),
    HUNGRY(false,"Always hungry", "Hunger drains 20% faster."),
    CLUMSY(false,"Clumsy", "Mine blocks 15% slower."),
    HEAVY_FOOTED(false,"Heavy footed", "Move 10% slower while crouching."),
    POOR_AIM(false,"Poor aim", "Deal 15% less projectile damage."),
    SLOW_HANDS(false,"Slow hands", "Attack 10% slower."),
    LIGHTWEIGHT(false,"Lightweight", "Knockback received increased."),
    UNLUCKY(false,"Unlucky", "Small penalty to fishing and loot luck."),
    INSOMNIAC(false,"Insomniac", "Sleep is less effective."),
    WEAK_STOMACH(false,"Weak stomach", "Food restores 15% less hunger."),
    BAD_BACK(false,"Bad back", "Maximum health reduced by one heart."),
    POOR_CIRCULATION(false,"Poor circulation", "Cold resistance reduced."),
    HOT_BLOODED(false,"Hot blooded", "Heat resistance reduced."),
    SHAKY(false,"Shaky", "Reduced attack speed and mining speed.");

    private final boolean positive;
    private final String title, description;
    CharacterPerk(boolean positive, String title, String description) {
        this.positive=positive; this.title=title; this.description=description;
    }
    public boolean positive(){return positive;}
    public int points(){return positive ? -1 : 1;}
    public String title(){return title;}
    public String description(){return description;}
    public String titleKey(){return "perk.zimovka."+name().toLowerCase(java.util.Locale.ROOT)+".title";}
    public String descriptionKey(){return "perk.zimovka."+name().toLowerCase(java.util.Locale.ROOT)+".description";}
    public static Optional<CharacterPerk> byName(String name){try{return Optional.of(valueOf(name));}catch(Exception ignored){return Optional.empty();}}
    public static List<CharacterPerk> positives(){return Arrays.stream(values()).filter(CharacterPerk::positive).toList();}
    public static List<CharacterPerk> drawbacks(){return Arrays.stream(values()).filter(p->!p.positive).toList();}
}
