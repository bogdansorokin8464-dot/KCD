package com.kcd.rpg;

import java.util.Locale;

/**
 * Primary character stats. They are improved by doing related activities and grant perk points on
 * a fixed interval, following Kingdom Come: Deliverance.
 *
 * <p>Charisma is not listed here: in the original game it is a derived value computed from the
 * clothes the character wears (see {@link DerivedStats#charisma}).
 */
public enum Stat {
    /** Melee damage, stamina cost of heavy weapons, carry capacity. */
    STRENGTH("strength", 2),
    /** Movement speed, archery, dodging. */
    AGILITY("agility", 4),
    /** Maximum stamina, stamina regeneration, resistance to wounds. */
    VITALITY("vitality", 3),
    /** Persuasion, haggling and dialogue checks. */
    SPEECH("speech", 4);

    public static final int COUNT = values().length;

    private final String id;
    private final int perkPointInterval;

    Stat(String id, int perkPointInterval) {
        this.id = id;
        this.perkPointInterval = perkPointInterval;
    }

    public String getSerializedName() {
        return id;
    }

    public String getTranslationKey() {
        return "kcd.stat." + id;
    }

    public String getDescriptionKey() {
        return "kcd.stat." + id + ".desc";
    }

    /**
     * @return the total number of perk points earned when the stat reaches {@code level}.
     */
    public int perkPointsAt(int level) {
        return Math.max(0, level) / perkPointInterval;
    }

    /**
     * @return the stat with the given id (case-insensitive), or {@code null} if there is none.
     */
    public static Stat byName(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        for (Stat stat : values()) {
            if (stat.id.equals(normalized)) {
                return stat;
            }
        }
        return null;
    }
}
