package com.wanderly.analytics;

import android.util.Log;

/**
 * The main funnel events (F2): sign-up, wizard completed, itinerary generated, guide used. Logged under the
 * "WanderlyFunnel" tag for now (Logcat filter: tag:WanderlyFunnel); swap the body for Firebase Analytics
 * when the project gets one.
 */
public final class Analytics {

    public static final String SIGN_UP = "sign_up";
    public static final String WIZARD_COMPLETED = "wizard_completed";
    public static final String ITINERARY_GENERATED = "itinerary_generated";
    public static final String GUIDE_USED = "guide_used";
    public static final String CHECK_IN = "check_in";
    public static final String REVIEW_WRITTEN = "review_written";

    private static final String TAG = "WanderlyFunnel";

    private Analytics() {
    }

    public static void log(String event) {
        log(event, null);
    }

    public static void log(String event, String detail) {
        Log.i(TAG, detail == null ? event : event + " " + detail);
    }
}
