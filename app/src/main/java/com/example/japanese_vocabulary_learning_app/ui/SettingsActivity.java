package com.example.japanese_vocabulary_learning_app.ui;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
public class SettingsActivity extends AppCompatActivity {
    private SharedPreferences preferences;
    private TextView frontValue, orderValue;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        initViews();
        setupListeners();
        displaySettings();
    }
    private void initViews() {
        preferences = getSharedPreferences(AppConstants.PREF_SETTINGS, MODE_PRIVATE);
        frontValue = findViewById(R.id.settings_front_value);
        orderValue = findViewById(R.id.settings_order_value);
    }
    private void setupListeners() {
        findViewById(R.id.settings_back).setOnClickListener(view -> finish());
        findViewById(R.id.settings_front).setOnClickListener(view -> chooseDefault(
                R.string.settings_front, R.string.settings_kanji, R.string.settings_meaning, AppConstants.KEY_DEFAULT_FRONT_MEANING));
        findViewById(R.id.settings_order).setOnClickListener(view -> chooseDefault(
                R.string.settings_order, R.string.settings_normal, R.string.settings_shuffle, AppConstants.KEY_DEFAULT_SHUFFLE));
        findViewById(R.id.settings_replay).setOnClickListener(view -> replayOnboarding());
        findViewById(R.id.settings_about).setOnClickListener(view -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_about).setMessage(R.string.settings_about_body)
                .setPositiveButton(R.string.settings_close, null).show());
    }
    private void displaySettings() {
        frontValue.setText(preferences.getBoolean(AppConstants.KEY_DEFAULT_FRONT_MEANING, false) ? R.string.settings_meaning : R.string.settings_kanji);
        orderValue.setText(preferences.getBoolean(AppConstants.KEY_DEFAULT_SHUFFLE, false) ? R.string.settings_shuffle : R.string.settings_normal);
    }
    private void chooseDefault(int title, int first, int second, String key) {
        CharSequence[] choices = {getText(first), getText(second)};
        int selected = preferences.getBoolean(key, false) ? 1 : 0;
        new MaterialAlertDialogBuilder(this).setTitle(title).setSingleChoiceItems(choices, selected, (dialog, which) -> {
            preferences.edit().putBoolean(key, which == 1).apply();
            displaySettings();
            dialog.dismiss();
        }).setNegativeButton(android.R.string.cancel, null).show();
    }
    private void replayOnboarding() {
        Intent intent = new Intent(this, OnboardingActivity.class);
        intent.putExtra(AppConstants.EXTRA_ONBOARDING_REPLAY, true);
        startActivity(intent);
    }
}
