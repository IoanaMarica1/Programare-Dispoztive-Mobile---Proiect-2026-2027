package com.wanderly.data.remote.dto;

/** visitId alone: a place; visitId + tripId: that place within the trip; tripId alone: the whole trip. */
public class ReviewRequest {
    public String visitId;
    public String tripId;
    public int rating;
    public String text;

    public ReviewRequest(String visitId, String tripId, int rating, String text) {
        this.visitId = visitId;
        this.tripId = tripId;
        this.rating = rating;
        this.text = text;
    }
}
