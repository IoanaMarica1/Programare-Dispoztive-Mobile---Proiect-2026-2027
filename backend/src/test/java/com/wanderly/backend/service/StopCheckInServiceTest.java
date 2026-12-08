package com.wanderly.backend.service;

import com.wanderly.backend.dto.trip.StopCheckInRequest;
import com.wanderly.backend.dto.visit.VisitResultResponse;
import com.wanderly.backend.model.Trip;
import com.wanderly.backend.model.TripStop;
import com.wanderly.backend.repository.TripRepository;
import com.wanderly.backend.service.GeocodingClient.Coordinates;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StopCheckInServiceTest {

    @Mock
    private TripRepository tripRepository;

    @Mock
    private VisitService visitService;

    private StopCheckInService service;
    private Trip trip;
    private TripStop stop;

    @BeforeEach
    void setUp() {
        service = new StopCheckInService(tripRepository, visitService);
        trip = Trip.builder().destination("Cluj-Napoca, Romania").latitude(46.77).longitude(23.59)
                .startDate(LocalDate.of(2026, 12, 1)).endDate(LocalDate.of(2026, 12, 2))
                .dayStart(LocalTime.of(9, 0)).dayEnd(LocalTime.of(18, 0)).build();
        stop = TripStop.builder().dayNumber(1).position(1).name("Bánffy Palace").category("Museum")
                .latitude(46.7706).longitude(23.5906).startTime(LocalTime.of(10, 0)).durationMinutes(60).build();
        trip.addStop(stop);
    }

    @Test
    @DisplayName("Check-in la o oprire, la ~10 m → vizită cu orașul și țara din destinație")
    void checkIn_nearby_recordsVisit() {
        when(tripRepository.findByPublicIdAndUserEmail(trip.getPublicId(), "ana@test.com")).thenReturn(Optional.of(trip));
        VisitResultResponse expected = mock(VisitResultResponse.class);
        when(visitService.recordTripStopVisit("ana@test.com", "Bánffy Palace", "Cluj-Napoca", "Romania",
                new Coordinates(46.7706, 23.5906))).thenReturn(expected);

        VisitResultResponse result = service.checkIn("ana@test.com", trip.getPublicId(), stop.getPublicId(),
                new StopCheckInRequest(46.77065, 23.59065));

        assertThat(result).isSameAs(expected);
    }

    @Test
    @DisplayName("Check-in de la ~1 km → 422 fără vizită; oprire necunoscută → 404")
    void checkIn_tooFarOrUnknownStop_isRejected() {
        when(tripRepository.findByPublicIdAndUserEmail(trip.getPublicId(), "ana@test.com")).thenReturn(Optional.of(trip));

        assertThatThrownBy(() -> service.checkIn("ana@test.com", trip.getPublicId(), stop.getPublicId(),
                new StopCheckInRequest(46.7796, 23.5906)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(422));
        assertThatThrownBy(() -> service.checkIn("ana@test.com", trip.getPublicId(), UUID.randomUUID(),
                new StopCheckInRequest(46.7706, 23.5906)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode().value()).isEqualTo(404));
        verify(visitService, never()).recordTripStopVisit(anyString(), anyString(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("Orașul și țara: din \"Oraș, Țară\", din câmpul country, sau Unknown")
    void cityAndCountry_variants() {
        assertThat(StopCheckInService.cityAndCountry("Cluj-Napoca, Romania", null)).containsExactly("Cluj-Napoca", "Romania");
        assertThat(StopCheckInService.cityAndCountry("Paris", "France")).containsExactly("Paris", "France");
        assertThat(StopCheckInService.cityAndCountry("Paris", null)).containsExactly("Paris", "Unknown");
    }
}
