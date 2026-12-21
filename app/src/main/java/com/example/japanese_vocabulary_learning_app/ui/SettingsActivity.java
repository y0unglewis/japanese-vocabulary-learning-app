package com.example.japanese_vocabulary_learning_app.ui;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.util.DailyGoal;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
public class SettingsActivity extends AppCompatActivity {
    private SharedPreferences preferences;
    private TextView frontValue, orderValue;
    private TextView dailyGoalValue;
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
        dailyGoalValue = findViewById(R.id.settings_daily_goal_value);
    }
    private void setupListeners() {
        findViewById(R.id.settings_back).setOnClickListener(view -> finish());
        findViewById(R.id.settings_front).setOnClickListener(view -> chooseDefault(
                R.string.settings_front, R.string.settings_kanji, R.string.settings_meaning, AppConstants.KEY_DEFAULT_FRONT_MEANING));
        findViewById(R.id.settings_order).setOnClickListener(view -> chooseDefault(
                R.string.settings_order, R.string.settings_normal, R.string.settings_shuffle, AppConstants.KEY_DEFAULT_SHUFFLE));
        findViewById(R.id.settings_daily_goal).setOnClickListener(view -> chooseDailyGoal());
        findViewById(R.id.settings_replay).setOnClickListener(view -> replayOnboarding());
        findViewById(R.id.settings_about).setOnClickListener(view -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_about).setMessage(R.string.settings_about_body)
                .setPositiveButton(R.string.settings_close, null).show());
    }
    private void displaySettings() {
        frontValue.setText(preferences.getBoolean(AppConstants.KEY_DEFAULT_FRONT_MEANING, false) ? R.string.settings_meaning : R.string.settings_kanji);
        orderValue.setText(preferences.getBoolean(AppConstants.KEY_DEFAULT_SHUFFLE, false) ? R.string.settings_shuffle : R.string.settings_normal);
        dailyGoalValue.setText(getString(R.string.daily_goal_target, readDailyGoal()));
    }
    private void chooseDefault(int title, int first, int second, String key) {
        CharSequence[] choices = {getText(first), getText(second)};
        int selected = preferences.getBoolean(key, false) ? 1 : 0;
        new MaterialAlertDialogBuilder(this).setTitle(title).setSingleChoiceItems(choices, selected, (dialog, which) -> {
            preferences.edit().putBoolean(key, which == 1).apply();
            displaySettings();
            dialog.dismiss();
        }).setNegativeButton(R.string.settings_cancel, null).show();
    }
    private int readDailyGoal() {
        return DailyGoal.normalizeTarget(preferences.getInt(
                AppConstants.KEY_DAILY_GOAL, AppConstants.DEFAULT_DAILY_GOAL));
    }

    private void chooseDailyGoal() {
        int[] options = DailyGoal.options();
        CharSequence[] labels = new CharSequence[options.length];
        int currentGoal = readDailyGoal();
        int selected = 0;
        for (int index = 0; index < options.length; index++) {
            labels[index] = getString(R.string.daily_goal_target, options[index]);
            if (options[index] == currentGoal) selected = index;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.daily_goal_title)
                .setSingleChoiceItems(labels, selected, (dialog, which) -> {
                    preferences.edit().putInt(AppConstants.KEY_DAILY_GOAL, options[which]).apply();
                    displaySettings();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.settings_cancel, null)
                .show();
    }

    private void replayOnboarding() {
        Intent intent = new Intent(this, OnboardingActivity.class);
        intent.putExtra(AppConstants.EXTRA_ONBOARDING_REPLAY, true);
        startActivity(intent);
    }
}
