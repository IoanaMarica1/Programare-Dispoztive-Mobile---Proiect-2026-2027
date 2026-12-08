package com.wanderly.data.remote.dto;

public class ReviewUpdateRequest {
    public int rating;
    public String text;

    public ReviewUpdateRequest(int rating, String text) {
        this.rating = rating;
        this.text = text;
    }
}
