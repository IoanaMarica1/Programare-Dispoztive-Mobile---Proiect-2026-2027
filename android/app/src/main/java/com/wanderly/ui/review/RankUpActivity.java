package com.wanderly.ui.review;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.wanderly.R;
import com.wanderly.ui.profile.Rank;

/** The rank-up celebration (F1), shown when a check-in or review crosses into a new rank. */
public class RankUpActivity extends AppCompatActivity {

    private static final String EXTRA_RANK = "rank";
    private static final String EXTRA_POINTS = "points";

    public static void start(Context context, String rank, int totalPoints) {
        context.startActivity(new Intent(context, RankUpActivity.class)
                .putExtra(EXTRA_RANK, rank)
                .putExtra(EXTRA_POINTS, totalPoints));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank_up);

        int points = getIntent().getIntExtra(EXTRA_POINTS, 0);
        Rank rank = ReviewTexts.rankFrom(getIntent().getStringExtra(EXTRA_RANK), points);
        String rankName = getString(rank.label);
        ((TextView) findViewById(R.id.rankUpName)).setText(rankName);
        Rank next = rank.next();
        ((TextView) findViewById(R.id.rankUpPoints)).setText(next == null
                ? getString(R.string.rank_up_points_top, points)
                : getString(R.string.rank_up_points, points, next.minPoints - points, getString(next.label)));
        findViewById(R.id.rankUpRoot).setContentDescription(getString(R.string.rank_up_announcement, rankName));
        findViewById(R.id.rankUpContinue).setOnClickListener(v -> finish());

        if (savedInstanceState == null) animateBadge(findViewById(R.id.rankUpBadge));
    }

    /** Pops the badge in and gives it a turn. Skipped when the user switched animations off. */
    private void animateBadge(View badge) {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        badge.setScaleX(0f);
        badge.setScaleY(0f);
        badge.setRotation(-180f);
        badge.animate()
                .scaleX(1f).scaleY(1f).rotation(0f)
                .setDuration(700)
                .setInterpolator(new OvershootInterpolator(2f))
                .withEndAction(() -> badge.animate().scaleX(1.08f).scaleY(1.08f).setDuration(400)
                        .withEndAction(() -> badge.animate().scaleX(1f).scaleY(1f).setDuration(400).start())
                        .start())
                .start();
    }
}
