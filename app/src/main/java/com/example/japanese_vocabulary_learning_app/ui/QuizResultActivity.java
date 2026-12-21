package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.util.QuizRetrySelector;
import com.google.android.material.button.MaterialButton;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình kết quả sau khi hoàn thành Quiz (Frame 18, T20).
public class QuizResultActivity extends AppCompatActivity {

    private TextView tvScorePercent;
    private TextView tvResultScope;
    private TextView tvScoreRatio;
    private TextView tvFeedbackMessage;
    private TextView tvSaveStatus;
    private TextView tvCorrectCount;
    private TextView tvWrongCount;
    private TextView tvAccuracyValue;
    private TextView tvNoWrongBanner;
    private MaterialButton btnReviewWrong;
    private MaterialButton btnRetryWrong;
    private MaterialButton btnRetryQuiz;
    private MaterialButton btnOpenHistory;
    private MaterialButton btnBackHome;

    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private QuizResult quizResult;
    private Lesson selectedLesson;
    private ArrayList<QuizAnswerReviewItem> wrongAnswers = new ArrayList<>();
    private ArrayList<QuizQuestion> retryWrongQuestions = new ArrayList<>();
    private boolean isRetrySession = false;
    private boolean saveSuccess = true;
    private boolean isLaunchingRetry = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_result);
        readIntentExtras();
        if (quizResult == null) {
            Toast.makeText(this, R.string.quiz_result_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        initViews();
        setupListeners();
        displayData();
        resolveMissingLessonIfNeeded();
    }

    private void readIntentExtras() {
        quizResult = readQuizResultExtra();
        selectedLesson = readLessonExtra();
        wrongAnswers = QuizRetrySelector.selectUniqueWrongAnswers(readWrongAnswersExtra());
        retryWrongQuestions = readRetryQuestionsExtra();
        isRetrySession = getIntent().getBooleanExtra(AppConstants.EXTRA_QUIZ_IS_RETRY, false);
        saveSuccess = getIntent().getBooleanExtra(AppConstants.EXTRA_QUIZ_SAVE_SUCCESS, true);
    }

    @SuppressWarnings("deprecation")
    private QuizResult readQuizResultExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_RESULT, QuizResult.class);
        }
        Serializable extra = getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_RESULT);
        return extra instanceof QuizResult ? (QuizResult) extra : null;
    }

    @SuppressWarnings("deprecation")
    private Lesson readLessonExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(AppConstants.EXTRA_LESSON, Lesson.class);
        }
        Serializable extra = getIntent().getSerializableExtra(AppConstants.EXTRA_LESSON);
        return extra instanceof Lesson ? (Lesson) extra : null;
    }

    @SuppressWarnings("deprecation")
    private ArrayList<QuizAnswerReviewItem> readWrongAnswersExtra() {
        Serializable extra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS, ArrayList.class)
                : getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS);
        ArrayList<QuizAnswerReviewItem> list = new ArrayList<>();
        if (extra instanceof ArrayList<?>) {
            for (Object item : (ArrayList<?>) extra) {
                if (item instanceof QuizAnswerReviewItem) {
                    list.add((QuizAnswerReviewItem) item);
                }
            }
        }
        return list;
    }

    @SuppressWarnings("deprecation")
    private ArrayList<QuizQuestion> readRetryQuestionsExtra() {
        Serializable extra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS, ArrayList.class)
                : getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS);
        ArrayList<QuizQuestion> list = new ArrayList<>();
        if (extra instanceof ArrayList<?>) {
            for (Object item : (ArrayList<?>) extra) {
                if (item instanceof QuizQuestion) {
                    list.add((QuizQuestion) item);
                }
            }
        }
        return list;
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        tvScorePercent = findViewById(R.id.tvScorePercent);
        tvResultScope = findViewById(R.id.tvResultScope);
        tvScoreRatio = findViewById(R.id.tvScoreRatio);
        tvFeedbackMessage = findViewById(R.id.tvFeedbackMessage);
        tvSaveStatus = findViewById(R.id.tvSaveStatus);
        tvCorrectCount = findViewById(R.id.tvCorrectCount);
        tvWrongCount = findViewById(R.id.tvWrongCount);
        tvAccuracyValue = findViewById(R.id.tvAccuracyValue);
        tvNoWrongBanner = findViewById(R.id.tvNoWrongBanner);
        btnReviewWrong = findViewById(R.id.btnReviewWrong);
        btnRetryWrong = findViewById(R.id.btnRetryWrong);
        btnRetryQuiz = findViewById(R.id.btnRetryQuiz);
        btnOpenHistory = findViewById(R.id.btnOpenHistory);
        btnBackHome = findViewById(R.id.btnBackHome);
    }

    private void setupListeners() {
        btnReviewWrong.setOnClickListener(view -> openAnswerReview());
        btnRetryWrong.setOnClickListener(view -> retryWrongOnly());
        btnRetryQuiz.setOnClickListener(view -> retrySameQuiz());
        btnOpenHistory.setOnClickListener(view -> openQuizHistory());
        btnBackHome.setOnClickListener(view -> navigateHome());
    }

    private void openQuizHistory() {
        Intent intent = new Intent();
        intent.setClassName(this, getPackageName() + ".ui.QuizHistoryActivity");
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    private void displayData() {
        int percent = quizResult.getScorePercent();
        int totalQuestions = quizResult.getTotalQuestions();
        int correct = quizResult.getCorrectCount();
        int wrong = Math.max(0, totalQuestions - correct);

        tvScorePercent.setText(getString(R.string.quiz_result_percent_format, percent));
        tvScoreRatio.setText(getString(R.string.quiz_result_score_ratio_format, correct, totalQuestions));
        tvFeedbackMessage.setText(resolveFeedbackMessage(percent));

        tvSaveStatus.setText(saveSuccess ? R.string.quiz_result_saved_ok : R.string.quiz_result_saved_failed);
        tvSaveStatus.setTextColor(ContextCompat.getColor(
                this,
                saveSuccess ? R.color.kotoba_text_secondary : R.color.kotoba_error
        ));

        tvCorrectCount.setText(String.valueOf(correct));
        tvWrongCount.setText(String.valueOf(wrong));
        tvAccuracyValue.setText(getString(R.string.quiz_result_percent_format, percent));

        displayScopeText();

        if (!wrongAnswers.isEmpty() && wrong > 0) {
            tvNoWrongBanner.setVisibility(View.GONE);
            btnReviewWrong.setVisibility(View.VISIBLE);
            btnReviewWrong.setEnabled(true);
            btnReviewWrong.setText(getString(R.string.quiz_result_review_wrong_format, wrongAnswers.size()));
            btnRetryWrong.setVisibility(View.VISIBLE);
            btnRetryWrong.setEnabled(true);
            btnRetryWrong.setText(getString(R.string.quiz_result_retry_wrong_format, wrongAnswers.size()));
        } else {
            btnReviewWrong.setVisibility(View.GONE);
            btnReviewWrong.setEnabled(false);
            btnRetryWrong.setVisibility(View.GONE);
            btnRetryWrong.setEnabled(false);
            tvNoWrongBanner.setVisibility(wrong == 0 ? View.VISIBLE : View.GONE);
        }
    }

    private void displayScopeText() {
        String baseScope;
        if (selectedLesson != null) {
            baseScope = getString(
                    R.string.quiz_history_item_lesson_format,
                    selectedLesson.getLevel(),
                    selectedLesson.getSortOrder(),
                    selectedLesson.getName()
            );
        } else {
            Integer lessonId = quizResult.getLessonId();
            if (lessonId != null) {
                baseScope = getString(
                        R.string.quiz_history_item_lesson_fallback_format,
                        quizResult.getLevel(),
                        lessonId
                );
            } else {
                baseScope = getString(R.string.quiz_history_item_all_level_format, quizResult.getLevel());
            }
        }
        tvResultScope.setText(isRetrySession
                ? baseScope + getString(R.string.quiz_result_retry_scope_suffix)
                : baseScope);
    }

    private void resolveMissingLessonIfNeeded() {
        Integer lessonId = quizResult.getLessonId();
        if (selectedLesson != null || lessonId == null) {
            return;
        }
        executor.execute(() -> {
            try {
                Lesson lesson = databaseHelper.getLessonById(lessonId);
                if (lesson != null) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        selectedLesson = lesson;
                        displayScopeText();
                    });
                }
            } catch (RuntimeException ignored) {
                // Giữ nhãn fallback khi không đọc được tên bài học.
            }
        });
    }

    private int resolveFeedbackMessage(int percent) {
        if (percent >= 90) {
            return R.string.quiz_result_tier_excellent;
        }
        if (percent >= 70) {
            return R.string.quiz_result_tier_good;
        }
        if (percent >= 50) {
            return R.string.quiz_result_tier_fair;
        }
        return R.string.quiz_result_tier_keep_going;
    }

    private void openAnswerReview() {
        Intent intent = new Intent(this, QuizAnswerReviewActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, quizResult.getLevel());
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS, wrongAnswers);
        intent.putExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS, retryWrongQuestions);
        startActivity(intent);
    }

    private void retryWrongOnly() {
        if (isLaunchingRetry || wrongAnswers.isEmpty()) {
            return;
        }
        isLaunchingRetry = true;
        btnRetryWrong.setEnabled(false);

        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, quizResult.getLevel());
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS, wrongAnswers);
        intent.putExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS, retryWrongQuestions);
        intent.putExtra(AppConstants.EXTRA_QUIZ_IS_RETRY, true);
        startActivity(intent);
        finish();
    }

    private void retrySameQuiz() {
        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, quizResult.getLevel());
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(AppConstants.EXTRA_QUIZ_QUESTION_COUNT, quizResult.getTotalQuestions());
        startActivity(intent);
        finish();
    }

    private void navigateHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
