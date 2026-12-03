package com.kcd.rpg;

/**
 * Level bounds and the experience curve shared by all stats and skills.
 *
 * <p>Kingdom Come: Deliverance caps every stat and skill at level 20. The exact experience table of
 * the original game is not published, so a simple linear curve is used here; change
 * {@link #xpToNext(int)} to tune progression.
 */
public final class RpgLevel {
    public static final int MIN = 1;
    public static final int MAX = 20;

    private RpgLevel() {}

    /**
     * @return the experience needed to advance from {@code level} to the next one, or {@code 0} at
     *         the level cap.
     */
    public static int xpToNext(int level) {
        return level >= MAX ? 0 : 100 * level;
    }
}
