package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.LessonProgressAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;
import com.example.japanese_vocabulary_learning_app.util.ProgressStatsCalculator;
import com.example.japanese_vocabulary_learning_app.util.StreakCalculator;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình thống kê tiến độ Flashcard/Quiz và chuỗi ngày học Streak (Frame 20, T23 + Issue #29).
public class LearningProgressActivity extends AppCompatActivity {

    private static final int[] WEEK_DAY_LABEL_RES = {
            R.string.progress_streak_day_mon,
            R.string.progress_streak_day_tue,
            R.string.progress_streak_day_wed,
            R.string.progress_streak_day_thu,
            R.string.progress_streak_day_fri,
            R.string.progress_streak_day_sat,
            R.string.progress_streak_day_sun
    };

    private NestedScrollView scrollProgress;
    private View cardEmptyBanner;
    private MaterialButton btnEmptyStartFlashcard;
    private MaterialButton btnEmptyStartQuiz;
    private TextView tvStreakCurrent;
    private TextView tvStreakLongest;
    private LinearLayout layoutStreakWeek;
    private TextView tvStreakEmptyNote;
    private TextView tvOverallPercent;
    private TextView tvOverallRatio;
    private LinearProgressIndicator progressOverall;
    private TextView tvOverallLearned;
    private TextView tvOverallReview;
    private TextView tvOverallUnlearned;
    private TextView tvQuizAttempts;
    private TextView tvQuizAverage;
    private TextView tvQuizBest;
    private TextView tvQuizLatestNote;
    private TextView tvQuizOverallAccuracy;
    private MaterialButton btnOpenQuizHistory;
    private TextView tvLevelSectionTitle;
    private LinearLayout layoutLevelProgress;
    private TextView tvLessonSectionTitle;
    private RecyclerView rvLessonProgress;
    private View layoutProgressLoading;
    private View layoutProgressError;
    private MaterialButton btnProgressRetry;

    private DatabaseHelper databaseHelper;
    private LessonProgressAdapter lessonProgressAdapter;
    private boolean hasLoadedData = false;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_learning_progress);
        initViews();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        scrollProgress = findViewById(R.id.scrollProgress);
        cardEmptyBanner = findViewById(R.id.cardEmptyBanner);
        btnEmptyStartFlashcard = findViewById(R.id.btnEmptyStartFlashcard);
        btnEmptyStartQuiz = findViewById(R.id.btnEmptyStartQuiz);
        tvStreakCurrent = findViewById(R.id.tvStreakCurrent);
        tvStreakLongest = findViewById(R.id.tvStreakLongest);
        layoutStreakWeek = findViewById(R.id.layoutStreakWeek);
        tvStreakEmptyNote = findViewById(R.id.tvStreakEmptyNote);
        tvOverallPercent = findViewById(R.id.tvOverallPercent);
        tvOverallRatio = findViewById(R.id.tvOverallRatio);
        progressOverall = findViewById(R.id.progressOverall);
        tvOverallLearned = findViewById(R.id.tvOverallLearned);
        tvOverallReview = findViewById(R.id.tvOverallReview);
        tvOverallUnlearned = findViewById(R.id.tvOverallUnlearned);
        tvQuizAttempts = findViewById(R.id.tvQuizAttempts);
        tvQuizAverage = findViewById(R.id.tvQuizAverage);
        tvQuizBest = findViewById(R.id.tvQuizBest);
        tvQuizLatestNote = findViewById(R.id.tvQuizLatestNote);
        tvQuizOverallAccuracy = findViewById(R.id.tvQuizOverallAccuracy);
        btnOpenQuizHistory = findViewById(R.id.btnOpenQuizHistory);
        tvLevelSectionTitle = findViewById(R.id.tvLevelSectionTitle);
        layoutLevelProgress = findViewById(R.id.layoutLevelProgress);
        tvLessonSectionTitle = findViewById(R.id.tvLessonSectionTitle);
        rvLessonProgress = findViewById(R.id.rvLessonProgress);
        layoutProgressLoading = findViewById(R.id.layoutProgressLoading);
        layoutProgressError = findViewById(R.id.layoutProgressError);
        btnProgressRetry = findViewById(R.id.btnProgressRetry);

        lessonProgressAdapter = new LessonProgressAdapter();
        rvLessonProgress.setLayoutManager(new LinearLayoutManager(this));
        rvLessonProgress.setAdapter(lessonProgressAdapter);
    }

    private void setupListeners() {
        NavigationHelper.bind(this, R.id.nav_progress);
        btnEmptyStartFlashcard.setOnClickListener(view -> openTopModule("FlashcardDeckActivity"));
        btnEmptyStartQuiz.setOnClickListener(view -> openTopModule("QuizSettingsActivity"));
        btnOpenQuizHistory.setOnClickListener(view -> openModule("QuizHistoryActivity"));
        btnProgressRetry.setOnClickListener(view -> loadData());
    }

    private void loadData() {
        if (!hasLoadedData) {
            scrollProgress.setVisibility(View.GONE);
            layoutProgressError.setVisibility(View.GONE);
            layoutProgressLoading.setVisibility(View.VISIBLE);
        }
        executor.execute(() -> {
            try {
                int totalWords = databaseHelper.getVocabularyCount();
                int learnedCount = databaseHelper.getLearnedCount();
                int reviewCount = databaseHelper.getReviewCount();
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(null);
                List<Vocabulary> allWords = databaseHelper.getVocabularyByLevel(null);
                List<LearningProgress> progressRecords = databaseHelper.getLearningProgress();
                List<QuizResult> quizHistory = databaseHelper.getQuizHistory();

                ProgressStatsCalculator.OverallStats overall =
                        ProgressStatsCalculator.computeOverall(totalWords, learnedCount, reviewCount);
                Map<Integer, String> statusMap =
                        ProgressStatsCalculator.mapStatusByVocabularyId(progressRecords);
                List<ProgressStatsCalculator.GroupProgress> levelGroups =
                        ProgressStatsCalculator.computeByLevel(lessons, allWords, statusMap);
                List<ProgressStatsCalculator.GroupProgress> lessonGroups =
                        ProgressStatsCalculator.computeByLesson(lessons, allWords, statusMap);
                ProgressStatsCalculator.QuizSummaryStats quizSummary =
                        ProgressStatsCalculator.computeQuizSummary(quizHistory);

                // Kết nối nhật ký ngày học thật từ bảng daily_study_log (Daily Goal #25).
                List<String> studyDates = databaseHelper.getStudyDates();
                StreakCalculator.DayKey todayKey = StreakCalculator.DayKey.parseIso(StudyDate.today());
                if (todayKey == null) {
                    todayKey = StreakCalculator.DayKey.fromEpochMillis(
                            System.currentTimeMillis(),
                            TimeZone.getDefault()
                    );
                }
                StreakCalculator.StreakSummary streakSummary = StreakCalculator.calculateFromIsoDates(
                        studyDates,
                        todayKey,
                        TimeZone.getDefault()
                );

                runOnUiThread(() -> displayData(overall, streakSummary, levelGroups, lessonGroups, quizSummary));
            } catch (RuntimeException exception) {
                runOnUiThread(this::showErrorState);
            }
        });
    }

    private void displayData(ProgressStatsCalculator.OverallStats overall,
                             StreakCalculator.StreakSummary streakSummary,
                             List<ProgressStatsCalculator.GroupProgress> levelGroups,
                             List<ProgressStatsCalculator.GroupProgress> lessonGroups,
                             ProgressStatsCalculator.QuizSummaryStats quizSummary) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        hasLoadedData = true;
        layoutProgressLoading.setVisibility(View.GONE);
        layoutProgressError.setVisibility(View.GONE);
        scrollProgress.setVisibility(View.VISIBLE);

        boolean hasAnyLearningActivity = overall.getLearnedCount() > 0
                || overall.getReviewCount() > 0
                || quizSummary.getTotalAttempts() > 0
                || streakSummary.hasStudyHistory();
        cardEmptyBanner.setVisibility(hasAnyLearningActivity ? View.GONE : View.VISIBLE);

        displayStreakSection(streakSummary);
        displayOverallSection(overall);
        displayQuizSection(quizSummary);
        displayLevelSection(levelGroups);
        displayLessonSection(lessonGroups);
    }

    private void displayStreakSection(StreakCalculator.StreakSummary summary) {
        tvStreakCurrent.setText(getString(R.string.progress_streak_days_format, summary.getCurrentStreak()));
        tvStreakLongest.setText(getString(R.string.progress_streak_days_format, summary.getLongestStreak()));
        tvStreakEmptyNote.setVisibility(summary.hasStudyHistory() ? View.GONE : View.VISIBLE);

        layoutStreakWeek.removeAllViews();
        boolean[] studied = summary.getCurrentWeekStudied();
        int todayIndex = summary.getTodayWeekIndex();
        float density = getResources().getDisplayMetrics().density;
        int circleSizePx = Math.round(32 * density);
        int checkSizePx = Math.round(16 * density);
        int marginTopPx = Math.round(6 * density);

        for (int index = 0; index < StreakCalculator.DAYS_IN_WEEK; index++) {
            String dayLabel = getString(WEEK_DAY_LABEL_RES[index]);
            boolean isStudied = index < studied.length && studied[index];
            boolean isToday = index == todayIndex;

            LinearLayout dayColumn = new LinearLayout(this);
            dayColumn.setOrientation(LinearLayout.VERTICAL);
            dayColumn.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
            );
            dayColumn.setLayoutParams(columnParams);

            String baseDescription = getString(
                    isStudied ? R.string.progress_streak_day_cd_studied_format
                            : R.string.progress_streak_day_cd_empty_format,
                    dayLabel
            );
            dayColumn.setContentDescription(isToday
                    ? baseDescription + getString(R.string.progress_streak_day_cd_today_suffix)
                    : baseDescription);

            TextView tvDay = new TextView(this);
            tvDay.setText(dayLabel);
            tvDay.setTextSize(12f);
            tvDay.setTextColor(ContextCompat.getColor(
                    this,
                    isToday ? R.color.kotoba_primary_dark : R.color.kotoba_text_secondary
            ));
            if (isToday) {
                tvDay.setTypeface(tvDay.getTypeface(), Typeface.BOLD);
            }
            dayColumn.addView(tvDay);

            FrameLayout badge = new FrameLayout(this);
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(circleSizePx, circleSizePx);
            badgeParams.topMargin = marginTopPx;
            badge.setLayoutParams(badgeParams);
            if (isStudied) {
                badge.setBackgroundResource(R.drawable.bg_progress_day_active);
                ImageView checkIcon = new ImageView(this);
                FrameLayout.LayoutParams iconParams = new FrameLayout.LayoutParams(
                        checkSizePx,
                        checkSizePx,
                        Gravity.CENTER
                );
                checkIcon.setLayoutParams(iconParams);
                checkIcon.setImageResource(R.drawable.ic_progress_check_small);
                checkIcon.setContentDescription(null);
                badge.addView(checkIcon);
            } else if (isToday) {
                badge.setBackgroundResource(R.drawable.bg_progress_day_today);
            } else {
                badge.setBackgroundResource(R.drawable.bg_progress_day_inactive);
            }
            dayColumn.addView(badge);
            layoutStreakWeek.addView(dayColumn);
        }
    }

    private void displayOverallSection(ProgressStatsCalculator.OverallStats overall) {
        int percent = overall.getLearnedPercent();
        tvOverallPercent.setText(getString(R.string.progress_percent_format, percent));
        tvOverallRatio.setText(getString(
                R.string.progress_overall_ratio_format,
                overall.getLearnedCount(),
                overall.getTotalWords()
        ));
        progressOverall.setProgressCompat(percent, true);
        tvOverallLearned.setText(String.valueOf(overall.getLearnedCount()));
        tvOverallReview.setText(String.valueOf(overall.getReviewCount()));
        tvOverallUnlearned.setText(String.valueOf(overall.getUnlearnedCount()));
    }

    private void displayQuizSection(ProgressStatsCalculator.QuizSummaryStats summary) {
        tvQuizAttempts.setText(String.valueOf(summary.getTotalAttempts()));
        tvQuizAverage.setText(getString(R.string.progress_percent_format, summary.getAveragePercent()));
        tvQuizBest.setText(getString(R.string.progress_percent_format, summary.getBestPercent()));
        if (summary.hasLatest()) {
            tvQuizLatestNote.setText(getString(R.string.progress_quiz_latest_format, summary.getLatestPercent()));
            tvQuizOverallAccuracy.setVisibility(View.VISIBLE);
            tvQuizOverallAccuracy.setText(getString(
                    R.string.progress_quiz_overall_accuracy_format,
                    summary.getOverallAccuracyPercent(),
                    summary.getTotalCorrectCount(),
                    summary.getTotalQuestionsCount()
            ));
        } else {
            tvQuizLatestNote.setText(R.string.progress_quiz_empty);
            tvQuizOverallAccuracy.setVisibility(View.GONE);
        }
    }

    private void displayLevelSection(List<ProgressStatsCalculator.GroupProgress> levelGroups) {
        layoutLevelProgress.removeAllViews();
        boolean hasLevels = levelGroups != null && !levelGroups.isEmpty();
        tvLevelSectionTitle.setVisibility(hasLevels ? View.VISIBLE : View.GONE);
        layoutLevelProgress.setVisibility(hasLevels ? View.VISIBLE : View.GONE);
        if (!hasLevels) {
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (ProgressStatsCalculator.GroupProgress group : levelGroups) {
            View card = inflater.inflate(R.layout.item_lesson_progress, layoutLevelProgress, false);
            TextView tvTitle = card.findViewById(R.id.tvLessonProgressTitle);
            TextView tvPercent = card.findViewById(R.id.tvLessonProgressPercent);
            TextView tvSubtitle = card.findViewById(R.id.tvLessonProgressSubtitle);
            LinearProgressIndicator progress = card.findViewById(R.id.progressLesson);
            TextView tvRatio = card.findViewById(R.id.tvLessonProgressRatio);
            TextView tvReview = card.findViewById(R.id.tvLessonProgressReview);

            int percent = group.getLearnedPercent();
            tvTitle.setText(getString(R.string.progress_level_title_format, group.getTitle()));
            tvSubtitle.setText(resolveLevelDescription(group.getTitle()));
            tvPercent.setText(getString(R.string.progress_percent_format, percent));
            progress.setProgressCompat(percent, true);
            tvRatio.setText(getString(
                    R.string.progress_lesson_item_ratio_format,
                    group.getLearnedCount(),
                    group.getTotalWords()
            ));
            tvReview.setText(getString(
                    R.string.progress_lesson_item_review_format,
                    group.getReviewCount()
            ));
            layoutLevelProgress.addView(card);
        }
    }

    private int resolveLevelDescription(String level) {
        if (AppConstants.LEVEL_N5.equals(level)) {
            return R.string.vocab_level_desc_n5;
        }
        if (AppConstants.LEVEL_N4.equals(level)) {
            return R.string.vocab_level_desc_n4;
        }
        return R.string.vocab_level_desc_default;
    }

    private void displayLessonSection(List<ProgressStatsCalculator.GroupProgress> lessonGroups) {
        boolean hasLessons = lessonGroups != null && !lessonGroups.isEmpty();
        tvLessonSectionTitle.setVisibility(hasLessons ? View.VISIBLE : View.GONE);
        rvLessonProgress.setVisibility(hasLessons ? View.VISIBLE : View.GONE);
        lessonProgressAdapter.submitList(lessonGroups);
    }

    private void showErrorState() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        layoutProgressLoading.setVisibility(View.GONE);
        scrollProgress.setVisibility(View.GONE);
        layoutProgressError.setVisibility(View.VISIBLE);
    }

    private void openTopModule(String activityName) {
        Intent intent = new Intent();
        intent.setClassName(this, getPackageName() + ".ui." + activityName);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    private void openModule(String activityName) {
        Intent intent = new Intent();
        intent.setClassName(this, getPackageName() + ".ui." + activityName);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
