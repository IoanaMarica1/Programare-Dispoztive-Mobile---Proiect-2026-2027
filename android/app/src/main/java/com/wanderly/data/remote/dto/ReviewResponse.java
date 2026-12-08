package com.wanderly.data.remote.dto;

/** A review. placeName is null for a trip review; tripId is null for a place reviewed outside a trip. */
public class ReviewResponse {
    public String id;
    public String authorName;
    public String authorAvatar;
    public boolean mine;
    public String placeName;
    public String city;
    public String tripId;
    public String tripDestination;
    public int rating;
    public String text;
    public String photo;
    public String createdAt;
    public String updatedAt;
}
