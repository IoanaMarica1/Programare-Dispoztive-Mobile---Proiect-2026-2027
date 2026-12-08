package com.wanderly.ui.review;

import com.wanderly.ui.profile.Rank;

import java.util.Locale;

/** Plain helpers for the review screens, kept out of the activities so they can be unit-tested. */
public final class ReviewTexts {

    private ReviewTexts() {
    }

    public static String starsOf(int rating) {
        StringBuilder s = new StringBuilder();
        for (int i = 1; i <= 5; i++) s.append(i <= rating ? '★' : '☆');
        return s.toString();
    }

    /** The server sends the enum name ("EXPLORER"); the points decide when it is missing or unknown. */
    public static Rank rankFrom(String name, int points) {
        if (name != null) {
            try {
                return Rank.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                // Fall through to the points.
            }
        }
        return Rank.forPoints(points);
    }

    /** The city part of "Cluj-Napoca, Romania"; the server saves visits under the same city. */
    public static String cityOf(String destination) {
        if (destination == null) return "";
        int comma = destination.lastIndexOf(',');
        return (comma > 0 ? destination.substring(0, comma) : destination).trim();
    }
}
