package com.wanderly.data.remote.dto;

/** A new review and the points it earned. rankedUp: show the celebration screen. */
public class ReviewResultResponse {
    public ReviewResponse review;
    public int pointsAwarded;
    public int totalPoints;
    public String rank;
    public boolean rankedUp;
}
