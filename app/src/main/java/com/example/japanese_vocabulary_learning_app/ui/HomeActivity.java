package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.DailyGoal;
import com.example.japanese_vocabulary_learning_app.util.DailyWordSelector;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {
    private TextView learnedCount;
    private TextView reviewCount;
    private TextView vocabularyCount;
    private TextView loadError;
    private View dailyWordCard;
    private View dailyWordContent;
    private TextView dailyWordJapanese;
    private TextView dailyWordHiragana;
    private TextView dailyWordMeaning;
    private TextView dailyWordMessage;
    private TextView dailyGoalCount;
    private TextView dailyGoalStatus;
    private LinearProgressIndicator dailyGoalProgress;
    private int dailyGoalTarget;
    private String requestedGoalDate;
    private int dailyGoalRequest;
    private boolean dailyGoalLoading;
    private TextView dueReviewCount;
    private TextView dueReviewStatus;
    private MaterialButton dueReviewAction;
    private MaterialButton dueReviewBrowse;
    private MaterialButton dueReviewRetry;
    private String requestedDueDate;
    private int dueReviewRequest;
    private boolean dueReviewLoading;
    private Vocabulary dailyWord;
    private String requestedWordDate;
    private int dailyWordRequest;
    private boolean resumed;
    private final Handler dailyHandler = new Handler(Looper.getMainLooper());
    private final Runnable dailyRefresh = new Runnable() {
        @Override
        public void run() {
            if (!resumed) return;
            refreshDailyContent();
            dailyHandler.postDelayed(this, 15000L);
        }
    };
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
        resumed = true;
        requestedWordDate = null;
        requestedGoalDate = null;
        dailyGoalLoading = false;
        requestedDueDate = null;
        dueReviewLoading = false;
        dailyGoalTarget = DailyGoal.normalizeTarget(getSharedPreferences(
                AppConstants.PREF_SETTINGS, MODE_PRIVATE).getInt(
                AppConstants.KEY_DAILY_GOAL, AppConstants.DEFAULT_DAILY_GOAL));
        dailyHandler.removeCallbacks(dailyRefresh);
        dailyRefresh.run();
    }

    @Override
    protected void onPause() {
        resumed = false;
        dailyHandler.removeCallbacks(dailyRefresh);
        dailyWordRequest++;
        dailyGoalRequest++;
        dueReviewRequest++;
        super.onPause();
    }

    private void initViews() {
        learnedCount = findViewById(R.id.home_learned_count);
        reviewCount = findViewById(R.id.home_review_count);
        vocabularyCount = findViewById(R.id.home_vocabulary_count);
        loadError = findViewById(R.id.home_load_error);
        bottomNavigation = findViewById(R.id.bottomNav);
        databaseHelper = DatabaseHelper.getInstance(this);
        loadError.setOnClickListener(view -> loadStatistics());
        dailyWordCard = findViewById(R.id.home_daily_word);
        dailyWordContent = findViewById(R.id.home_daily_word_content);
        dailyWordJapanese = findViewById(R.id.home_daily_word_japanese);
        dailyWordHiragana = findViewById(R.id.home_daily_word_hiragana);
        dailyWordMeaning = findViewById(R.id.home_daily_word_meaning);
        dailyWordMessage = findViewById(R.id.home_daily_word_message);
        dailyWordCard.setOnClickListener(view -> openDailyWord());
        dailyWordCard.setClickable(false);
        dailyGoalCount = findViewById(R.id.home_daily_goal_count);
        dailyGoalStatus = findViewById(R.id.home_daily_goal_status);
        dailyGoalProgress = findViewById(R.id.home_daily_goal_progress);
        dueReviewCount = findViewById(R.id.home_due_review_count);
        dueReviewStatus = findViewById(R.id.home_due_review_status);
        dueReviewAction = findViewById(R.id.home_due_review_action);
        dueReviewBrowse = findViewById(R.id.home_due_review_browse);
        dueReviewRetry = findViewById(R.id.home_due_review_retry);
        dueReviewAction.setOnClickListener(view -> openDueReview());
        dueReviewBrowse.setOnClickListener(view -> bottomNavigation.setSelectedItemId(R.id.nav_vocabulary));
        dueReviewRetry.setOnClickListener(view -> retryDueReview());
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
        findViewById(R.id.home_game).setOnClickListener(view -> openModule("VocabShooterGameActivity"));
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

    private void refreshDailyContent() {
        String today = StudyDate.today();
        if (!today.equals(requestedWordDate)) loadDailyWord(today);
        if (!today.equals(requestedDueDate)) loadDueReview(today);
        loadDailyGoal(today);
    }

    private void retryDueReview() {
        requestedDueDate = null;
        loadDueReview(StudyDate.today());
    }

    private void loadDueReview(String date) {
        if (dueReviewLoading && date.equals(requestedDueDate)) return;
        requestedDueDate = date;
        dueReviewLoading = true;
        int request = ++dueReviewRequest;
        showDueReviewLoading();
        executor.execute(() -> {
            try {
                int dueCount = databaseHelper.getDueVocabulary(date).size();
                runOnUiThread(() -> {
                    if (!isCurrentDueRequest(date, request)) return;
                    dueReviewLoading = false;
                    displayDueReview(dueCount);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (!isCurrentDueRequest(date, request)) return;
                    dueReviewLoading = false;
                    showDueReviewError();
                });
            }
        });
    }

    private boolean isCurrentDueRequest(String date, int request) {
        return resumed && !isFinishing() && !isDestroyed()
                && dueReviewRequest == request && date.equals(StudyDate.today());
    }

    private void showDueReviewLoading() {
        dueReviewCount.setVisibility(View.GONE);
        dueReviewAction.setVisibility(View.GONE);
        dueReviewBrowse.setVisibility(View.GONE);
        dueReviewRetry.setVisibility(View.GONE);
        dueReviewStatus.setText(R.string.due_review_loading);
        dueReviewStatus.setTextColor(ContextCompat.getColor(this, R.color.kotoba_text_secondary));
    }

    private void displayDueReview(int dueCount) {
        dueReviewCount.setVisibility(View.VISIBLE);
        dueReviewRetry.setVisibility(View.GONE);
        dueReviewStatus.setTextColor(ContextCompat.getColor(this, R.color.kotoba_text_secondary));
        if (dueCount > 0) {
            dueReviewCount.setText(getString(R.string.due_review_count, dueCount));
            dueReviewStatus.setText(R.string.due_review_available_desc);
            dueReviewAction.setVisibility(View.VISIBLE);
            dueReviewBrowse.setVisibility(View.GONE);
        } else {
            dueReviewCount.setText(R.string.due_review_empty_count);
            dueReviewStatus.setText(R.string.due_review_empty_desc);
            dueReviewAction.setVisibility(View.GONE);
            dueReviewBrowse.setVisibility(View.VISIBLE);
        }
    }

    private void showDueReviewError() {
        dueReviewCount.setVisibility(View.GONE);
        dueReviewAction.setVisibility(View.GONE);
        dueReviewBrowse.setVisibility(View.GONE);
        dueReviewStatus.setText(R.string.due_review_error);
        dueReviewStatus.setTextColor(ContextCompat.getColor(this, R.color.kotoba_error));
        dueReviewRetry.setVisibility(View.VISIBLE);
    }

    private void openDueReview() {
        // Hợp đồng Issue #38: gửi chế độ due để màn Flashcard tiếp nhận và dùng chung getDueVocabulary().
        Intent intent = new Intent(this, FlashcardDeckActivity.class);
        intent.putExtra(AppConstants.EXTRA_STUDY_MODE, AppConstants.STUDY_MODE_DUE);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    private void loadDailyGoal(String date) {
        if (dailyGoalLoading && date.equals(requestedGoalDate)) return;
        if (!date.equals(requestedGoalDate)) {
            dailyGoalCount.setText(getString(R.string.daily_goal_unknown_count, dailyGoalTarget));
            dailyGoalProgress.setVisibility(View.INVISIBLE);
            dailyGoalStatus.setText(R.string.daily_goal_loading);
        }
        requestedGoalDate = date;
        dailyGoalLoading = true;
        int request = ++dailyGoalRequest;
        executor.execute(() -> {
            try {
                int count = databaseHelper.getDailyStudiedCount(date);
                runOnUiThread(() -> {
                    if (!isCurrentGoalRequest(date, request)) return;
                    dailyGoalLoading = false;
                    displayDailyGoal(count);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (!isCurrentGoalRequest(date, request)) return;
                    dailyGoalLoading = false;
                    dailyGoalCount.setText(getString(R.string.daily_goal_unknown_count, dailyGoalTarget));
                    dailyGoalProgress.setVisibility(View.INVISIBLE);
                    dailyGoalStatus.setText(R.string.daily_goal_error);
                });
            }
        });
    }

    private boolean isCurrentGoalRequest(String date, int request) {
        return resumed && !isFinishing() && !isDestroyed()
                && dailyGoalRequest == request && date.equals(StudyDate.today());
    }

    private void displayDailyGoal(int count) {
        dailyGoalCount.setText(getString(R.string.daily_goal_count, count, dailyGoalTarget));
        dailyGoalProgress.setMax(dailyGoalTarget);
        dailyGoalProgress.setProgressCompat(DailyGoal.progress(count, dailyGoalTarget), false);
        dailyGoalProgress.setVisibility(View.VISIBLE);
        int remaining = DailyGoal.remaining(count, dailyGoalTarget);
        dailyGoalStatus.setText(remaining == 0 ? getString(R.string.daily_goal_completed)
                : getString(R.string.daily_goal_remaining, remaining));
    }

    private void loadDailyWord(String date) {
        requestedWordDate = date;
        int request = ++dailyWordRequest;
        showDailyWordMessage(R.string.daily_word_loading, false);
        executor.execute(() -> {
            try {
                Vocabulary word = DailyWordSelector.select(databaseHelper.getVocabularyByLevel(null), date);
                runOnUiThread(() -> {
                    if (!isCurrentWordRequest(date, request)) return;
                    if (word == null) showDailyWordMessage(R.string.daily_word_empty, false);
                    else displayDailyWord(word);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (isCurrentWordRequest(date, request)) {
                        showDailyWordMessage(R.string.daily_word_error, true);
                    }
                });
            }
        });
    }

    private boolean isCurrentWordRequest(String date, int request) {
        return resumed && !isFinishing() && !isDestroyed()
                && dailyWordRequest == request && date.equals(StudyDate.today());
    }

    private void displayDailyWord(Vocabulary word) {
        dailyWord = word;
        dailyWordJapanese.setText(word.getJapanese());
        dailyWordHiragana.setText(word.getHiragana());
        dailyWordMeaning.setText(word.getMeaning());
        dailyWordMessage.setVisibility(View.GONE);
        dailyWordContent.setVisibility(View.VISIBLE);
        dailyWordCard.setClickable(true);
    }

    private void showDailyWordMessage(int message, boolean canRetry) {
        dailyWord = null;
        dailyWordContent.setVisibility(View.GONE);
        dailyWordMessage.setText(message);
        dailyWordMessage.setVisibility(View.VISIBLE);
        dailyWordCard.setClickable(canRetry);
    }

    private void openDailyWord() {
        String today = StudyDate.today();
        if (dailyWord == null || !today.equals(requestedWordDate)) {
            loadDailyWord(today);
            return;
        }
        Intent intent = new Intent(this, VocabularyDetailActivity.class);
        intent.putExtra(AppConstants.EXTRA_VOCABULARY, dailyWord);
        startActivity(intent);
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
