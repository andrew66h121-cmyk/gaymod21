package com.marvelmod.companion;

public enum CompanionAction {
    TALK(1),
    FOLLOW(1),
    SIT(1),
    OUTFIT(Bond.LEVEL_OUTFIT),
    HUG(Bond.LEVEL_HUG),
    PERK(Bond.LEVEL_PERK),
    NIGHT(Bond.LEVEL_NIGHT);

    public final int level;

    CompanionAction(int level) {
        this.level = level;
    }

    public String key() {
        return "gui.anto_companions.action." + name().toLowerCase(java.util.Locale.ROOT);
    }
}
