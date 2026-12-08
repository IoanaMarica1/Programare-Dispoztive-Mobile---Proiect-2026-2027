package com.wanderly.ui.review;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.wanderly.R;
import com.wanderly.data.remote.ApiClient;
import com.wanderly.data.remote.dto.PageResponse;
import com.wanderly.data.remote.dto.ReportRequest;
import com.wanderly.data.remote.dto.ReviewResponse;
import com.wanderly.ui.common.Formats;
import com.wanderly.ui.common.Session;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Reviews (F1): the traveler's own, with edit and delete, or everyone's for one place, where others'
 * reviews can be reported as inappropriate.
 */
public class ReviewsActivity extends AppCompatActivity {

    private static final String EXTRA_PLACE = "place";
    private static final String EXTRA_CITY = "city";
    private static final int PAGE_SIZE = 20;

    private LinearLayout list;
    private TextView empty;
    private View progress;
    private View more;
    private ReviewFlow reviewFlow;
    private String place;
    private String city;
    private int nextPage;
    private boolean loading;

    public static void openMine(Context context) {
        context.startActivity(new Intent(context, ReviewsActivity.class));
    }

    public static void openPlace(Context context, String place, String city) {
        context.startActivity(new Intent(context, ReviewsActivity.class)
                .putExtra(EXTRA_PLACE, place)
                .putExtra(EXTRA_CITY, city));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reviews);
        reviewFlow = new ReviewFlow(this);
        place = getIntent().getStringExtra(EXTRA_PLACE);
        city = getIntent().getStringExtra(EXTRA_CITY);

        list = findViewById(R.id.reviewsList);
        empty = findViewById(R.id.reviewsEmpty);
        progress = findViewById(R.id.reviewsProgress);
        more = findViewById(R.id.reviewsMore);
        ((TextView) findViewById(R.id.reviewsTitle)).setText(place == null
                ? getString(R.string.reviews_mine_title) : getString(R.string.reviews_place_title, place));
        empty.setText(place == null ? R.string.reviews_mine_empty : R.string.reviews_place_empty);
        findViewById(R.id.reviewsBack).setOnClickListener(v -> finish());
        more.setOnClickListener(v -> load(false));
        load(true);
    }

    private boolean showingMine() {
        return place == null;
    }

    private void load(boolean reset) {
        if (loading) return;
        loading = true;
        if (reset) nextPage = 0;
        progress.setVisibility(View.VISIBLE);
        more.setVisibility(View.GONE);
        Call<PageResponse<ReviewResponse>> call = showingMine()
                ? ApiClient.getService(this).myReviews(nextPage, PAGE_SIZE)
                : ApiClient.getService(this).placeReviews(place, city, nextPage, PAGE_SIZE);
        call.enqueue(new Callback<PageResponse<ReviewResponse>>() {
            @Override
            public void onResponse(@NonNull Call<PageResponse<ReviewResponse>> c,
                                   @NonNull Response<PageResponse<ReviewResponse>> r) {
                if (isDestroyed()) return;
                loading = false;
                progress.setVisibility(View.GONE);
                if (r.isSuccessful() && r.body() != null) {
                    if (reset) list.removeAllViews();
                    for (ReviewResponse review : r.body().content) list.addView(row(review));
                    nextPage = r.body().page + 1;
                    empty.setVisibility(r.body().totalElements == 0 ? View.VISIBLE : View.GONE);
                    more.setVisibility(r.body().hasNext() ? View.VISIBLE : View.GONE);
                } else if (r.code() == 401) {
                    Session.expire(ReviewsActivity.this);
                } else {
                    Toast.makeText(ReviewsActivity.this,
                            ApiClient.errorMessage(r, getString(R.string.reviews_load_failed)), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<PageResponse<ReviewResponse>> c, @NonNull Throwable t) {
                if (isDestroyed()) return;
                loading = false;
                progress.setVisibility(View.GONE);
                Toast.makeText(ReviewsActivity.this, R.string.error_network, Toast.LENGTH_LONG).show();
            }
        });
    }

    private View row(ReviewResponse review) {
        View row = getLayoutInflater().inflate(R.layout.item_review, list, false);
        String title = review.placeName != null ? review.placeName
                : getString(R.string.review_trip_label, review.tripDestination);
        ((TextView) row.findViewById(R.id.reviewTitle)).setText(title);
        String date = Formats.date(review.createdAt);
        ((TextView) row.findViewById(R.id.reviewMeta)).setText(showingMine()
                ? (review.tripDestination != null && review.placeName != null
                ? getString(R.string.review_meta_trip, date, review.tripDestination) : date)
                : getString(R.string.review_meta_author, review.authorName, date));
        TextView stars = row.findViewById(R.id.reviewStars);
        stars.setText(ReviewTexts.starsOf(review.rating));
        stars.setContentDescription(getString(R.string.review_rating_value, review.rating));
        TextView body = row.findViewById(R.id.reviewBody);
        body.setText(review.text);
        body.setVisibility(review.text == null || review.text.isEmpty() ? View.GONE : View.VISIBLE);
        ImageView photo = row.findViewById(R.id.reviewPhoto);
        String url = ApiClient.absoluteUrl(review.photo);
        if (url != null) {
            photo.setVisibility(View.VISIBLE);
            Glide.with(photo).load(url).centerCrop().into(photo);
        }

        View edit = row.findViewById(R.id.reviewEdit);
        View delete = row.findViewById(R.id.reviewDelete);
        View report = row.findViewById(R.id.reviewReport);
        edit.setVisibility(review.mine ? View.VISIBLE : View.GONE);
        delete.setVisibility(review.mine ? View.VISIBLE : View.GONE);
        report.setVisibility(review.mine ? View.GONE : View.VISIBLE);
        edit.setOnClickListener(v -> reviewFlow.edit(review, updated -> load(true)));
        delete.setOnClickListener(v -> confirmDelete(review));
        report.setOnClickListener(v -> report(review));
        return row;
    }

    private void confirmDelete(ReviewResponse review) {
        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Wanderly_Dialog)
                .setTitle(R.string.review_delete_title)
                .setMessage(R.string.review_delete_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> delete(review))
                .show();
    }

    private void delete(ReviewResponse review) {
        ApiClient.getService(this).deleteReview(review.id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> r) {
                if (isDestroyed()) return;
                if (r.isSuccessful()) {
                    Toast.makeText(ReviewsActivity.this, R.string.review_deleted, Toast.LENGTH_SHORT).show();
                    load(true);
                } else if (r.code() == 401) {
                    Session.expire(ReviewsActivity.this);
                } else {
                    Toast.makeText(ReviewsActivity.this,
                            ApiClient.errorMessage(r, getString(R.string.review_failed)), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (!isDestroyed()) Toast.makeText(ReviewsActivity.this, R.string.error_network, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void report(ReviewResponse review) {
        EditText reason = new EditText(this);
        reason.setHint(R.string.review_report_hint);
        reason.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(pad, 0, pad, 0);
        box.addView(reason, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Wanderly_Dialog)
                .setTitle(R.string.review_report_title)
                .setView(box)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.review_report, (d, w) -> {
                    String text = reason.getText().toString().trim();
                    sendReport(review, text.isEmpty() ? getString(R.string.review_report_default) : text);
                })
                .show();
    }

    private void sendReport(ReviewResponse review, String reason) {
        ApiClient.getService(this).reportReview(review.id, new ReportRequest(reason)).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> r) {
                if (isDestroyed()) return;
                if (r.code() == 401) {
                    Session.expire(ReviewsActivity.this);
                    return;
                }
                Toast.makeText(ReviewsActivity.this, r.isSuccessful() ? getString(R.string.review_reported)
                        : ApiClient.errorMessage(r, getString(R.string.review_failed)), Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (!isDestroyed()) Toast.makeText(ReviewsActivity.this, R.string.error_network, Toast.LENGTH_LONG).show();
            }
        });
    }
}
