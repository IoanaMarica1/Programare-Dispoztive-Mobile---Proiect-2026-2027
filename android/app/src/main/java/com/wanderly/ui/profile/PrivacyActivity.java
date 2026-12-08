package com.wanderly.ui.profile;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.wanderly.R;

/** The privacy policy (F2): what Wanderly stores, why, and how to delete it. */
public class PrivacyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy);
        findViewById(R.id.privacyBack).setOnClickListener(v -> finish());
    }
}
