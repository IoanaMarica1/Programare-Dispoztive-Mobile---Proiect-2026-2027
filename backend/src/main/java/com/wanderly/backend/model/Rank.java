package com.wanderly.backend.model;

/**
 * Traveler ranks from the project brief. The app has the same table (ui/profile/Rank.java):
 * keep both in step.
 */
public enum Rank {
    TOURIST(0),
    EXPLORER(100),
    NAVIGATOR(300),
    PATHFINDER(700),
    LEGEND(1500);

    public final int minPoints;

    Rank(int minPoints) {
        this.minPoints = minPoints;
    }

    public static Rank forPoints(int points) {
        Rank result = TOURIST;
        for (Rank rank : values()) {
            if (points >= rank.minPoints) result = rank;
        }
        return result;
    }
}
