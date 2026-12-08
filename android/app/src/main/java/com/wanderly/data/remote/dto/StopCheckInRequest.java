package com.wanderly.data.remote.dto;

/** Where the traveler is now, when checking in at a stop of their trip. */
public class StopCheckInRequest {
    public double latitude;
    public double longitude;

    public StopCheckInRequest(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
