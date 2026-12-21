package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.Serializable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FlashcardSettingsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvSummaryTitle;
    private TextView tvSummaryCount;
    private MaterialButtonToggleGroup toggleOrder;
    private MaterialButtonToggleGroup toggleLimit;
    private MaterialButtonToggleGroup toggleFront;
    private View cardReviewOnly;
    private MaterialSwitch switchReviewOnly;
    private MaterialButton btnStartStudy;

    private DatabaseHelper databaseHelper;
    private boolean isDueMode;
    private int availableCardCount;
    private String selectedLevel;
    private Lesson selectedLesson;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flashcard_settings);
        readIntentExtras();
        initViews();
        if (savedInstanceState == null) {
            android.content.SharedPreferences preferences = getSharedPreferences(AppConstants.PREF_SETTINGS, MODE_PRIVATE);
            toggleOrder.check(preferences.getBoolean(AppConstants.KEY_DEFAULT_SHUFFLE, false)
                    ? R.id.btnOrderShuffle : R.id.btnOrderNormal);
            toggleFront.check(preferences.getBoolean(AppConstants.KEY_DEFAULT_FRONT_MEANING, false)
                    ? R.id.btnFrontMeaning : R.id.btnFrontKanji);
        }
        setupListeners();
        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void readIntentExtras() {
        isDueMode = AppConstants.STUDY_MODE_DUE.equals(
                getIntent().getStringExtra(AppConstants.EXTRA_STUDY_MODE)
        );
        selectedLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        selectedLesson = readLessonExtra();
        if ((selectedLevel == null || selectedLevel.trim().isEmpty()) && selectedLesson != null) {
            selectedLevel = selectedLesson.getLevel();
        }
        if (selectedLevel == null || selectedLevel.trim().isEmpty()) {
            selectedLevel = AppConstants.LEVEL_N5;
        }
    }

    @SuppressWarnings("deprecation")
    private Lesson readLessonExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(AppConstants.EXTRA_LESSON, Lesson.class);
        }
        Serializable extra = getIntent().getSerializableExtra(AppConstants.EXTRA_LESSON);
        return extra instanceof Lesson ? (Lesson) extra : null;
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        btnBack = findViewById(R.id.btnBack);
        tvSummaryTitle = findViewById(R.id.tvSummaryTitle);
        tvSummaryCount = findViewById(R.id.tvSummaryCount);
        toggleOrder = findViewById(R.id.toggleOrder);
        toggleLimit = findViewById(R.id.toggleLimit);
        toggleFront = findViewById(R.id.toggleFront);
        cardReviewOnly = findViewById(R.id.cardReviewOnly);
        switchReviewOnly = findViewById(R.id.switchReviewOnly);
        btnStartStudy = findViewById(R.id.btnStartStudy);

        if (isDueMode) {
            tvSummaryTitle.setText(R.string.flashcard_due_title);
            cardReviewOnly.setVisibility(View.GONE);
        } else if (selectedLesson != null) {
            String lessonTitle = getString(
                    R.string.flashcard_deck_lesson_title_format,
                    selectedLesson.getLevel(),
                    selectedLesson.getSortOrder()
            );
            tvSummaryTitle.setText(getString(
                    R.string.flashcard_settings_summary_format,
                    lessonTitle,
                    selectedLesson.getName()
            ));
        } else {
            tvSummaryTitle.setText(getString(R.string.flashcard_deck_all_title_format, selectedLevel));
        }
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        btnStartStudy.setOnClickListener(view -> openStudySession());
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                int count;
                if (isDueMode) {
                    count = databaseHelper.getDueVocabulary(StudyDate.today()).size();
                } else if (selectedLesson != null) {
                    count = databaseHelper.getVocabularyByLesson(selectedLesson.getId()).size();
                } else {
                    count = databaseHelper.getVocabularyByLevel(selectedLevel).size();
                }
                runOnUiThread(() -> displayData(count));
            } catch (RuntimeException exception) {
                runOnUiThread(() -> Toast.makeText(this, R.string.flashcard_error_load, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void displayData(int cardCount) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        availableCardCount = cardCount;
        tvSummaryCount.setText(getString(R.string.flashcard_deck_count_format, cardCount));
        btnStartStudy.setEnabled(cardCount > 0);
    }

    private void openStudySession() {
        if (availableCardCount <= 0) {
            Toast.makeText(
                    this,
                    isDueMode ? R.string.flashcard_due_empty : R.string.flashcard_study_empty,
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }
        boolean shuffle = toggleOrder.getCheckedButtonId() == R.id.btnOrderShuffle;
        int limit = getSelectedLimit();
        boolean frontMeaning = toggleFront.getCheckedButtonId() == R.id.btnFrontMeaning;
        boolean reviewOnly = !isDueMode && switchReviewOnly.isChecked();

        Intent intent = new Intent(this, FlashcardStudyActivity.class);
        if (isDueMode) {
            intent.putExtra(AppConstants.EXTRA_STUDY_MODE, AppConstants.STUDY_MODE_DUE);
        } else {
            intent.putExtra(AppConstants.EXTRA_LEVEL, selectedLevel);
            if (selectedLesson != null) {
                intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
            }
        }
        intent.putExtra(AppConstants.EXTRA_SHUFFLE, shuffle);
        intent.putExtra(AppConstants.EXTRA_LIMIT, limit);
        intent.putExtra(AppConstants.EXTRA_FRONT_MEANING, frontMeaning);
        intent.putExtra(AppConstants.EXTRA_REVIEW_ONLY, reviewOnly);
        startActivity(intent);
    }

    private int getSelectedLimit() {
        int checkedId = toggleLimit.getCheckedButtonId();
        if (checkedId == R.id.btnLimit5) {
            return 5;
        }
        if (checkedId == R.id.btnLimit10) {
            return 10;
        }
        return FlashcardStudyActivity.LIMIT_ALL;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
