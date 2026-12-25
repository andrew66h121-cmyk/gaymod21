package com.marvelmod.companion;

/** Relationship maths. Pure functions, no Minecraft types. */
public final class Bond {
    public static final int MAX_LEVEL = 10;

    public static final int LEVEL_OUTFIT = 2;
    public static final int LEVEL_HUG = 3;
    public static final int LEVEL_PERK = 5;
    public static final int LEVEL_NIGHT = 8;

    private Bond() {
    }

    /** Total points needed to reach a level: 0, 4, 12, 24, 40 ... 180. */
    public static int pointsFor(int level) {
        int n = Math.max(1, Math.min(MAX_LEVEL, level)) - 1;
        return 2 * n * (n + 1);
    }

    public static int levelOf(int points) {
        int level = 1;
        while (level < MAX_LEVEL && points >= pointsFor(level + 1)) {
            level++;
        }
        return level;
    }

    /** Progress from the current level to the next, 0 to 1. Full at the last level. */
    public static float progress(int points) {
        int level = levelOf(points);
        if (level == MAX_LEVEL) {
            return 1.0F;
        }
        int from = pointsFor(level);
        return (points - from) / (float) (pointsFor(level + 1) - from);
    }

    /** Dialogue group: 0 stranger, 1 friend, 2 partner. */
    public static int tier(int level) {
        return level >= LEVEL_NIGHT ? 2 : level >= LEVEL_HUG ? 1 : 0;
    }
}
