package com.wanderly.ui.review;

import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.wanderly.R;
import com.wanderly.analytics.Analytics;
import com.wanderly.data.remote.ApiClient;
import com.wanderly.data.remote.dto.ReviewRequest;
import com.wanderly.data.remote.dto.ReviewResponse;
import com.wanderly.data.remote.dto.ReviewResultResponse;
import com.wanderly.data.remote.dto.ReviewUpdateRequest;
import com.wanderly.ui.common.Session;
import com.wanderly.ui.profile.ImageCompressor;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * The review form (F1): new place or trip review, or editing one. Create it in the activity's onCreate (it
 * registers the photo picker, which must happen before the activity starts). After a new review it shows
 * the points earned, and the rank-up screen when the review crossed a rank.
 */
public final class ReviewFlow {

    public interface Done {
        void onDone(@NonNull ReviewResponse review);
    }

    private interface Submit {
        void send(int rating, @Nullable String text, @Nullable Uri photo, AlertDialog dialog);
    }

    private final AppCompatActivity activity;
    private final ActivityResultLauncher<PickVisualMediaRequest> picker;
    @Nullable private Uri pickedPhoto;
    @Nullable private ImageView preview;

    public ReviewFlow(AppCompatActivity activity) {
        this.activity = activity;
        // The system photo picker needs no storage permission.
        this.picker = activity.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri == null || preview == null) return;
            pickedPhoto = uri;
            preview.setImageURI(uri);
            preview.setVisibility(View.VISIBLE);
        });
    }

    /** A place the traveler checked in at; tripId may be null. */
    public void reviewPlace(String visitId, @Nullable String tripId, String placeName, @Nullable Done done) {
        show(activity.getString(R.string.review_place_title, placeName), null, 0, null, true,
                (rating, text, photo, dialog) -> create(new ReviewRequest(visitId, tripId, rating, text), photo, dialog, done));
    }

    public void reviewTrip(String tripId, String destination, @Nullable Done done) {
        show(activity.getString(R.string.review_trip_title, destination),
                activity.getString(R.string.review_trip_subtitle), 0, null, true,
                (rating, text, photo, dialog) -> create(new ReviewRequest(null, tripId, rating, text), photo, dialog, done));
    }

    public void edit(ReviewResponse review, @Nullable Done done) {
        String title = review.placeName != null ? review.placeName : review.tripDestination;
        show(activity.getString(R.string.review_edit_title, title), null, review.rating, review.text, true,
                (rating, text, photo, dialog) -> update(review, rating, text, photo, dialog, done));
    }

    private void show(String title, @Nullable String subtitle, int rating, @Nullable String text, boolean allowPhoto,
                      Submit submit) {
        View form = activity.getLayoutInflater().inflate(R.layout.dialog_review, null);
        TextView subtitleView = form.findViewById(R.id.reviewSubtitle);
        subtitleView.setText(subtitle == null ? "" : subtitle);
        subtitleView.setVisibility(subtitle == null ? View.GONE : View.VISIBLE);
        RatingBar stars = form.findViewById(R.id.reviewRating);
        stars.setRating(rating);
        TextInputEditText textInput = form.findViewById(R.id.reviewText);
        textInput.setText(text);
        TextView ratingError = form.findViewById(R.id.reviewRatingError);
        stars.setOnRatingBarChangeListener((bar, value, fromUser) -> {
            ratingError.setVisibility(View.GONE);
            bar.setContentDescription(activity.getString(R.string.review_rating_value, (int) value));
        });

        pickedPhoto = null;
        preview = form.findViewById(R.id.reviewPhotoPreview);
        form.findViewById(R.id.reviewPhotoRow).setVisibility(allowPhoto ? View.VISIBLE : View.GONE);
        form.findViewById(R.id.reviewPhotoButton).setOnClickListener(v -> picker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Wanderly_Dialog)
                .setTitle(title)
                .setView(form)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.review_submit, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int value = Math.round(stars.getRating());
            if (value < 1) {
                ratingError.setVisibility(View.VISIBLE);
                return;
            }
            String body = textInput.getText() == null ? null : textInput.getText().toString().trim();
            setBusy(dialog, true);
            submit.send(value, body == null || body.isEmpty() ? null : body, pickedPhoto, dialog);
        }));
        dialog.setOnDismissListener(d -> preview = null);
        dialog.show();
    }

    private void create(ReviewRequest request, @Nullable Uri photo, AlertDialog dialog, @Nullable Done done) {
        ApiClient.getService(activity).createReview(request).enqueue(new Callback<ReviewResultResponse>() {
            @Override
            public void onResponse(@NonNull Call<ReviewResultResponse> call, @NonNull Response<ReviewResultResponse> r) {
                if (activity.isDestroyed()) return;
                if (r.isSuccessful() && r.body() != null) {
                    ReviewResultResponse result = r.body();
                    Analytics.log(Analytics.REVIEW_WRITTEN, request.visitId == null ? "trip" : "place");
                    afterSave(result.review, photo, dialog, done, () -> celebrate(result));
                } else {
                    failed(r, dialog);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ReviewResultResponse> call, @NonNull Throwable t) {
                networkFailed(dialog);
            }
        });
    }

    private void update(ReviewResponse review, int rating, @Nullable String text, @Nullable Uri photo,
                        AlertDialog dialog, @Nullable Done done) {
        ApiClient.getService(activity).updateReview(review.id, new ReviewUpdateRequest(rating, text))
                .enqueue(new Callback<ReviewResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<ReviewResponse> call, @NonNull Response<ReviewResponse> r) {
                        if (activity.isDestroyed()) return;
                        if (r.isSuccessful() && r.body() != null) {
                            afterSave(r.body(), photo, dialog, done, () ->
                                    Toast.makeText(activity, R.string.review_updated, Toast.LENGTH_SHORT).show());
                        } else {
                            failed(r, dialog);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ReviewResponse> call, @NonNull Throwable t) {
                        networkFailed(dialog);
                    }
                });
    }

    /** The review is saved; the photo goes up separately. A failed photo keeps the review. */
    private void afterSave(ReviewResponse review, @Nullable Uri photo, AlertDialog dialog, @Nullable Done done,
                           Runnable then) {
        if (photo == null) {
            finish(review, dialog, done, then);
            return;
        }
        byte[] jpeg;
        try {
            jpeg = ImageCompressor.toJpeg(activity.getContentResolver(), photo);
        } catch (IOException | RuntimeException e) {
            Toast.makeText(activity, R.string.review_photo_failed, Toast.LENGTH_LONG).show();
            finish(review, dialog, done, then);
            return;
        }
        MultipartBody.Part part = MultipartBody.Part.createFormData("file", "review.jpg",
                RequestBody.create(jpeg, MediaType.get("image/jpeg")));
        ApiClient.getService(activity).uploadReviewPhoto(review.id, part).enqueue(new Callback<ReviewResponse>() {
            @Override
            public void onResponse(@NonNull Call<ReviewResponse> call, @NonNull Response<ReviewResponse> r) {
                if (activity.isDestroyed()) return;
                if (!r.isSuccessful() || r.body() == null) {
                    Toast.makeText(activity, ApiClient.errorMessage(r, activity.getString(R.string.review_photo_failed)),
                            Toast.LENGTH_LONG).show();
                }
                finish(r.isSuccessful() && r.body() != null ? r.body() : review, dialog, done, then);
            }

            @Override
            public void onFailure(@NonNull Call<ReviewResponse> call, @NonNull Throwable t) {
                if (activity.isDestroyed()) return;
                Toast.makeText(activity, R.string.review_photo_failed, Toast.LENGTH_LONG).show();
                finish(review, dialog, done, then);
            }
        });
    }

    private void finish(ReviewResponse review, AlertDialog dialog, @Nullable Done done, Runnable then) {
        dialog.dismiss();
        if (done != null) done.onDone(review);
        then.run();
    }

    private void celebrate(ReviewResultResponse result) {
        if (result.rankedUp) {
            RankUpActivity.start(activity, result.rank, result.totalPoints);
        } else if (result.pointsAwarded > 0) {
            Toast.makeText(activity, activity.getResources().getQuantityString(R.plurals.review_points_earned,
                    result.pointsAwarded, result.pointsAwarded, result.totalPoints), Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(activity, R.string.review_saved, Toast.LENGTH_SHORT).show();
        }
    }

    private void failed(Response<?> r, AlertDialog dialog) {
        if (r.code() == 401) {
            dialog.dismiss();
            Session.expire(activity);
            return;
        }
        setBusy(dialog, false);
        // "You already reviewed this place...", "You can review this trip once it has ended." and the like.
        Toast.makeText(activity, ApiClient.errorMessage(r, activity.getString(R.string.review_failed)),
                Toast.LENGTH_LONG).show();
    }

    private void networkFailed(AlertDialog dialog) {
        if (activity.isDestroyed()) return;
        setBusy(dialog, false);
        Toast.makeText(activity, R.string.error_network, Toast.LENGTH_LONG).show();
    }

    private static void setBusy(AlertDialog dialog, boolean busy) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!busy);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!busy);
    }
}
