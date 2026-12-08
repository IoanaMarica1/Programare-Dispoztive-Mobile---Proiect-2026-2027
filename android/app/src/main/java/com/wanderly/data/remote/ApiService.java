package com.wanderly.data.remote;

import com.wanderly.data.remote.dto.AuthResponse;
import com.wanderly.data.remote.dto.CountryHistoryResponse;
import com.wanderly.data.remote.dto.LoginRequest;
import com.wanderly.data.remote.dto.PageResponse;
import com.wanderly.data.remote.dto.PreferencesRequest;
import com.wanderly.data.remote.dto.PreferencesResponse;
import com.wanderly.data.remote.dto.RegisterRequest;
import com.wanderly.data.remote.dto.UserResponse;
import com.wanderly.data.remote.dto.UserUpdateRequest;
import com.wanderly.data.remote.dto.VisitResponse;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import com.wanderly.data.remote.dto.GenerateTripRequest;
import com.wanderly.data.remote.dto.TripResponse;
import com.wanderly.data.remote.dto.TripSummaryResponse;
import com.wanderly.data.remote.dto.CandidateResponse;
import com.wanderly.data.remote.dto.StopRequest;
import com.wanderly.data.remote.dto.CheckInRequest;
import com.wanderly.data.remote.dto.SurprisePlaceResponse;
import com.wanderly.data.remote.dto.SurpriseRequest;
import com.wanderly.data.remote.dto.VisitResultResponse;
import com.wanderly.data.remote.dto.GenerateGroupTripRequest;
import com.wanderly.data.remote.dto.RegenerateTripRequest;
import com.wanderly.data.remote.dto.TravellerLookupResponse;
import com.wanderly.data.remote.dto.PendingReviewResponse;
import com.wanderly.data.remote.dto.ReportRequest;
import com.wanderly.data.remote.dto.ReviewRequest;
import com.wanderly.data.remote.dto.ReviewResponse;
import com.wanderly.data.remote.dto.ReviewResultResponse;
import com.wanderly.data.remote.dto.ReviewUpdateRequest;
import com.wanderly.data.remote.dto.StopCheckInRequest;
import java.util.List;

public interface ApiService {

    @POST("api/auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    @GET("api/users/profile")
    Call<UserResponse> getProfile();

    @PUT("api/users/profile")
    Call<UserResponse> updateProfile(@Body UserUpdateRequest request);

    @Multipart
    @POST("api/users/profile/avatar")
    Call<UserResponse> uploadAvatar(@Part MultipartBody.Part file);

    /** 204 No Content (null body) means the wizard was never completed. */
    @GET("api/users/preferences")
    Call<PreferencesResponse> getPreferences();

    @PUT("api/users/preferences")
    Call<PreferencesResponse> savePreferences(@Body PreferencesRequest request);

    @GET("api/users/history/countries")
    Call<PageResponse<CountryHistoryResponse>> getVisitedCountries(@Query("page") int page,
                                                                   @Query("size") int size);

    @GET("api/users/history/countries/{country}")
    Call<PageResponse<VisitResponse>> getVisitsInCountry(@Path("country") String country,
                                                         @Query("page") int page,
                                                         @Query("size") int size);

    @POST("api/trips/generate")
    Call<TripResponse> generateTrip(@Body GenerateTripRequest request);

    /** Saved plans only, newest first. */
    @GET("api/trips")
    Call<PageResponse<TripSummaryResponse>> getSavedTrips(@Query("page") int page, @Query("size") int size);

    @POST("api/trips/{tripId}/save")
    Call<TripResponse> saveTrip(@Path("tripId") String tripId);

    /** Discards a draft; a saved plan answers 409. */
    @DELETE("api/trips/{tripId}")
    Call<Void> deleteDraft(@Path("tripId") String tripId);

    @GET("api/trips/{tripId}")
    Call<TripResponse> getTrip(@Path("tripId") String tripId);

    /** Places near the trip (nearest to that day's stops first) to add or swap in. */
    @GET("api/trips/{tripId}/candidates")
    Call<List<CandidateResponse>> getCandidates(@Path("tripId") String tripId, @Query("day") int day);

    // Each edit re-plans the day on the server and returns the whole trip.
    @POST("api/trips/{tripId}/stops")
    Call<TripResponse> addStop(@Path("tripId") String tripId, @Body StopRequest request);

    @PUT("api/trips/{tripId}/stops/{stopId}")
    Call<TripResponse> replaceStop(@Path("tripId") String tripId, @Path("stopId") String stopId,
                                   @Body StopRequest request);

    @DELETE("api/trips/{tripId}/stops/{stopId}")
    Call<TripResponse> removeStop(@Path("tripId") String tripId, @Path("stopId") String stopId);

    /** A few places within 2 km for a mood, open now, best first. 404: nothing fits; 503: the map is busy. */
    @POST("api/surprise")
    Call<List<SurprisePlaceResponse>> surprise(@Body SurpriseRequest request);

    /** 201 on a first visit (points awarded), 200 when the place was visited before. 422: too far away. */
    @POST("api/surprise/check-in")
    Call<VisitResultResponse> checkIn(@Body CheckInRequest request);

    // ---- group trips (D1)

    /** 404: nobody on Wanderly uses that email; 400: it is the signed-in user's own email. */
    @GET("api/trips/group/lookup")
    Call<TravellerLookupResponse> lookupTraveller(@Query("email") String email);

    @POST("api/trips/generate-group")
    Call<TripResponse> generateGroupTrip(@Body GenerateGroupTripRequest request);

    /** A new plan for the same trip and people; a draft is replaced, a saved plan is kept. */
    @POST("api/trips/{tripId}/regenerate")
    Call<TripResponse> regenerateTrip(@Path("tripId") String tripId, @Body RegenerateTripRequest request);

    /** A member hides someone else's group trip from their own list. */
    @DELETE("api/trips/{tripId}/membership")
    Call<Void> leaveTrip(@Path("tripId") String tripId);

    // ---- check-in at a trip stop, reviews and ranking (F1)

    /** 201 on a first visit (points awarded), 200 when visited before. 422: more than 150 m away. */
    @POST("api/trips/{tripId}/stops/{stopId}/check-in")
    Call<VisitResultResponse> checkInStop(@Path("tripId") String tripId, @Path("stopId") String stopId,
                                          @Body StopCheckInRequest request);

    /** 409: already reviewed (edit instead); 422: the trip hasn't ended; 429: too many in a minute. */
    @POST("api/reviews")
    Call<ReviewResultResponse> createReview(@Body ReviewRequest request);

    @PUT("api/reviews/{reviewId}")
    Call<ReviewResponse> updateReview(@Path("reviewId") String reviewId, @Body ReviewUpdateRequest request);

    @DELETE("api/reviews/{reviewId}")
    Call<Void> deleteReview(@Path("reviewId") String reviewId);

    @Multipart
    @POST("api/reviews/{reviewId}/photo")
    Call<ReviewResponse> uploadReviewPhoto(@Path("reviewId") String reviewId, @Part MultipartBody.Part file);

    @POST("api/reviews/{reviewId}/reports")
    Call<Void> reportReview(@Path("reviewId") String reviewId, @Body ReportRequest request);

    @GET("api/reviews/mine")
    Call<PageResponse<ReviewResponse>> myReviews(@Query("page") int page, @Query("size") int size);

    @GET("api/reviews/place")
    Call<PageResponse<ReviewResponse>> placeReviews(@Query("name") String name, @Query("city") String city,
                                                    @Query("page") int page, @Query("size") int size);

    /** Trips that ended and are not reviewed yet, newest first. */
    @GET("api/reviews/pending")
    Call<List<PendingReviewResponse>> pendingReviews();

    // ---- privacy (F2)

    /** Deletes the account and everything in it. */
    @DELETE("api/users/me")
    Call<Void> deleteAccount();
}
