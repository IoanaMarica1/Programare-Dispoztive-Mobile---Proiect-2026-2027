package com.wanderly.ui.review;

import static org.junit.Assert.assertEquals;

import com.wanderly.ui.profile.Rank;

import org.junit.Test;

public class ReviewHelpersTest {

    @Test
    public void starsOf_fillsOneStarPerRatingPoint() {
        assertEquals("★☆☆☆☆", ReviewTexts.starsOf(1));
        assertEquals("★★★★☆", ReviewTexts.starsOf(4));
        assertEquals("★★★★★", ReviewTexts.starsOf(5));
    }

    @Test
    public void rankFrom_readsTheServerNameInAnyCase() {
        assertEquals(Rank.EXPLORER, ReviewTexts.rankFrom("EXPLORER", 0));
        assertEquals(Rank.NAVIGATOR, ReviewTexts.rankFrom("navigator", 0));
    }

    @Test
    public void rankFrom_fallsBackToThePoints() {
        assertEquals(Rank.PATHFINDER, ReviewTexts.rankFrom(null, 720));
        assertEquals(Rank.EXPLORER, ReviewTexts.rankFrom("ADMIRAL", 150));
    }

    /** Place reviews are looked up by the city the server saved the visit under. */
    @Test
    public void cityOf_dropsTheCountryOnly() {
        assertEquals("Cluj-Napoca", ReviewTexts.cityOf("Cluj-Napoca, Romania"));
        assertEquals("Washington, D.C.", ReviewTexts.cityOf("Washington, D.C., United States"));
        assertEquals("Paris", ReviewTexts.cityOf(" Paris "));
        assertEquals("", ReviewTexts.cityOf(null));
    }
}
