package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {
    private TextView learnedCount;
    private TextView reviewCount;
    private TextView vocabularyCount;
    private TextView loadError;
    private BottomNavigationView bottomNavigation;
    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        initViews();
        setupNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStatistics();
    }

    private void initViews() {
        learnedCount = findViewById(R.id.home_learned_count);
        reviewCount = findViewById(R.id.home_review_count);
        vocabularyCount = findViewById(R.id.home_vocabulary_count);
        loadError = findViewById(R.id.home_load_error);
        bottomNavigation = findViewById(R.id.bottomNav);
        databaseHelper = DatabaseHelper.getInstance(this);
        loadError.setOnClickListener(view -> loadStatistics());
    }

    private void setupNavigation() {
        // Dùng cùng menu, ID và NavigationHelper với các module khác.
        bottomNavigation.setItemIconTintList(null);
        bottomNavigation.getMenu().findItem(R.id.nav_home).setIcon(R.drawable.home_icon_home);
        bottomNavigation.getMenu().findItem(R.id.nav_vocabulary).setIcon(R.drawable.home_icon_book);
        bottomNavigation.getMenu().findItem(R.id.nav_flashcard).setIcon(R.drawable.home_icon_flash);
        bottomNavigation.getMenu().findItem(R.id.nav_quiz).setIcon(R.drawable.home_icon_quiz);
        bottomNavigation.getMenu().findItem(R.id.nav_progress).setIcon(R.drawable.home_icon_progress);
        NavigationHelper.bind(this, R.id.nav_home);
        findViewById(R.id.home_vocabulary).setOnClickListener(view -> bottomNavigation.setSelectedItemId(R.id.nav_vocabulary));
        findViewById(R.id.home_flashcard).setOnClickListener(view -> bottomNavigation.setSelectedItemId(R.id.nav_flashcard));
        findViewById(R.id.home_quiz).setOnClickListener(view -> bottomNavigation.setSelectedItemId(R.id.nav_quiz));
        findViewById(R.id.home_progress).setOnClickListener(view -> bottomNavigation.setSelectedItemId(R.id.nav_progress));
        findViewById(R.id.home_favorites).setOnClickListener(view -> openModule("FavoritesActivity"));
        findViewById(R.id.home_settings).setOnClickListener(view -> openModule("SettingsActivity"));
    }

    private void openModule(String activityName) {
        Intent intent = new Intent();
        intent.setClassName(this, getPackageName() + ".ui." + activityName);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            // Màn hình chưa được tích hợp: không crash, không tạo màn hình giả.
            Toast.makeText(this, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    private void loadStatistics() {
        loadError.setVisibility(View.GONE);
        executor.execute(() -> {
            try {
                int learned = databaseHelper.getLearnedCount();
                int review = databaseHelper.getReviewCount();
                int total = databaseHelper.getVocabularyCount();
                runOnUiThread(() -> displayStatistics(learned, review, total));
            } catch (RuntimeException exception) {
                runOnUiThread(this::displayLoadError);
            }
        });
    }

    private void displayStatistics(int learned, int review, int total) {
        if (isFinishing() || isDestroyed()) return;
        learnedCount.setText(String.valueOf(learned));
        reviewCount.setText(String.valueOf(review));
        vocabularyCount.setText(String.valueOf(total));
        loadError.setVisibility(View.GONE);
    }

    private void displayLoadError() {
        if (isFinishing() || isDestroyed()) return;
        learnedCount.setText(R.string.home_count_unavailable);
        reviewCount.setText(R.string.home_count_unavailable);
        vocabularyCount.setText(R.string.home_count_unavailable);
        loadError.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
