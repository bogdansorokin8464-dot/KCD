package com.kcd.rpg;

import java.util.Locale;

/**
 * Character skills. The list mirrors the skills of the first Kingdom Come: Deliverance.
 *
 * <p>Each skill grants perk points at the levels listed by its {@link PerkPattern}. The patterns
 * were taken from the wiki for the skills that are documented there; the remaining skills use the
 * closest matching pattern and should be re-checked when the perks themselves are implemented.
 */
public enum Skill {
    WARFARE("warfare", Category.COMBAT, PerkPattern.MARTIAL),
    DEFENCE("defence", Category.COMBAT, PerkPattern.MARTIAL),
    SWORD("sword", Category.COMBAT, PerkPattern.FINESSE),
    AXE("axe", Category.COMBAT, PerkPattern.HEAVY),
    MACE("mace", Category.COMBAT, PerkPattern.HEAVY),
    UNARMED("unarmed", Category.COMBAT, PerkPattern.HEAVY),
    BOW("bow", Category.COMBAT, PerkPattern.NONE),

    ALCHEMY("alchemy", Category.GENERAL, PerkPattern.FINESSE),
    DRINKING("drinking", Category.GENERAL, PerkPattern.UTILITY),
    HERBALISM("herbalism", Category.GENERAL, PerkPattern.UTILITY),
    HORSEMANSHIP("horsemanship", Category.GENERAL, PerkPattern.UTILITY),
    HOUNDMASTER("houndmaster", Category.GENERAL, PerkPattern.UTILITY),
    HUNTING("hunting", Category.GENERAL, PerkPattern.UTILITY),
    LOCKPICKING("lockpicking", Category.GENERAL, PerkPattern.UTILITY),
    MAINTENANCE("maintenance", Category.GENERAL, PerkPattern.UTILITY),
    PICKPOCKETING("pickpocketing", Category.GENERAL, PerkPattern.UTILITY),
    READING("reading", Category.GENERAL, PerkPattern.UTILITY),
    STEALTH("stealth", Category.GENERAL, PerkPattern.FINESSE);

    public static final int COUNT = values().length;

    public enum Category {
        COMBAT,
        GENERAL
    }

    /** Levels at which a skill grants a perk point. */
    private enum PerkPattern {
        FINESSE(3, 5, 8, 10, 13, 15, 18, 20),
        UTILITY(3, 6, 9, 12, 15, 18, 20),
        MARTIAL(4, 8, 12, 16, 20),
        HEAVY(7, 14, 20),
        NONE();

        private final int[] levels;

        PerkPattern(int... levels) {
            this.levels = levels;
        }

        int pointsAt(int level) {
            int points = 0;
            for (int threshold : levels) {
                if (level >= threshold) {
                    points++;
                }
            }
            return points;
        }
    }

    private final String id;
    private final Category category;
    private final PerkPattern perkPattern;

    Skill(String id, Category category, PerkPattern perkPattern) {
        this.id = id;
        this.category = category;
        this.perkPattern = perkPattern;
    }

    public String getSerializedName() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public String getTranslationKey() {
        return "kcd.skill." + id;
    }

    public String getDescriptionKey() {
        return "kcd.skill." + id + ".desc";
    }

    /**
     * @return the total number of perk points earned when the skill reaches {@code level}.
     */
    public int perkPointsAt(int level) {
        return perkPattern.pointsAt(level);
    }

    /**
     * @return the skill with the given id (case-insensitive), or {@code null} if there is none.
     */
    public static Skill byName(String name) {
        String normalized = name.toLowerCase(Locale.ROOT);
        for (Skill skill : values()) {
            if (skill.id.equals(normalized)) {
                return skill;
            }
        }
        return null;
    }
}
