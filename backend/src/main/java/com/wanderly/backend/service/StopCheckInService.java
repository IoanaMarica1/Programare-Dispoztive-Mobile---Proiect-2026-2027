package com.wanderly.backend.service;

import com.wanderly.backend.dto.trip.StopCheckInRequest;
import com.wanderly.backend.dto.visit.VisitResultResponse;
import com.wanderly.backend.model.Trip;
import com.wanderly.backend.model.TripStop;
import com.wanderly.backend.repository.TripRepository;
import com.wanderly.backend.service.GeocodingClient.Coordinates;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Check-in at a stop of a trip the traveler organised or is a member of. */
@Service
@RequiredArgsConstructor
public class StopCheckInService {

    private static final int MAX_NAME = 200;
    private static final int MAX_PLACE = 100;

    private final TripRepository tripRepository;
    private final VisitService visitService;

    public VisitResultResponse checkIn(String email, UUID tripId, UUID stopId, StopCheckInRequest request) {
        Trip trip = tripRepository.findByPublicIdAndUserEmail(tripId, email)
                .or(() -> tripRepository.findSavedForMember(tripId, email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trip not found."));
        TripStop stop = trip.getStops().stream()
                .filter(s -> s.getPublicId().equals(stopId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Stop not found."));

        Coordinates at = new Coordinates(stop.getLatitude(), stop.getLongitude());
        VisitService.requireNear(stop.getName(), at, request.latitude(), request.longitude());

        String[] place = cityAndCountry(trip.getDestination(), trip.getCountry());
        return visitService.recordTripStopVisit(email, cut(stop.getName(), MAX_NAME), place[0], place[1], at);
    }

    /**
     * Visits need a city and a country. Destinations picked from autocomplete look like
     * "Cluj-Napoca, Romania"; older trips may only have a city.
     */
    static String[] cityAndCountry(String destination, String country) {
        String city = destination == null ? "" : destination.trim();
        String resolvedCountry = country == null ? "" : country.trim();
        int comma = city.lastIndexOf(',');
        if (comma > 0) {
            if (resolvedCountry.isEmpty()) resolvedCountry = city.substring(comma + 1).trim();
            city = city.substring(0, comma).trim();
        }
        if (city.isEmpty()) city = "Unknown";
        if (resolvedCountry.isEmpty()) resolvedCountry = "Unknown";
        return new String[]{cut(city, MAX_PLACE), cut(resolvedCountry, MAX_PLACE)};
    }

    private static String cut(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
