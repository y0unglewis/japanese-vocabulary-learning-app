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
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.google.android.material.button.MaterialButton;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình kết quả sau khi hoàn thành Quiz (Frame 18, T20).
public class QuizResultActivity extends AppCompatActivity {

    public static final String EXTRA_WRONG_ANSWERS = "extra_quiz_wrong_answers";
    public static final String EXTRA_SAVE_SUCCESS = "extra_quiz_save_success";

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
    private MaterialButton btnRetryQuiz;
    private MaterialButton btnOpenHistory;
    private MaterialButton btnBackHome;

    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private QuizResult quizResult;
    private Lesson selectedLesson;
    private ArrayList<QuizAnswerReviewItem> wrongAnswers = new ArrayList<>();
    private boolean saveSuccess = true;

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
        wrongAnswers = readWrongAnswersExtra();
        saveSuccess = getIntent().getBooleanExtra(EXTRA_SAVE_SUCCESS, true);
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
                ? getIntent().getSerializableExtra(EXTRA_WRONG_ANSWERS, ArrayList.class)
                : getIntent().getSerializableExtra(EXTRA_WRONG_ANSWERS);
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
        btnRetryQuiz = findViewById(R.id.btnRetryQuiz);
        btnOpenHistory = findViewById(R.id.btnOpenHistory);
        btnBackHome = findViewById(R.id.btnBackHome);
    }

    private void setupListeners() {
        btnReviewWrong.setOnClickListener(view -> openAnswerReview());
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

        if (!wrongAnswers.isEmpty()) {
            tvNoWrongBanner.setVisibility(View.GONE);
            btnReviewWrong.setVisibility(View.VISIBLE);
            btnReviewWrong.setText(getString(R.string.quiz_result_review_wrong_format, wrongAnswers.size()));
        } else {
            btnReviewWrong.setVisibility(View.GONE);
            tvNoWrongBanner.setVisibility(wrong == 0 ? View.VISIBLE : View.GONE);
        }
    }

    private void displayScopeText() {
        if (selectedLesson != null) {
            tvResultScope.setText(getString(
                    R.string.quiz_history_item_lesson_format,
                    selectedLesson.getLevel(),
                    selectedLesson.getSortOrder(),
                    selectedLesson.getName()
            ));
            return;
        }
        Integer lessonId = quizResult.getLessonId();
        if (lessonId != null) {
            tvResultScope.setText(getString(
                    R.string.quiz_history_item_lesson_fallback_format,
                    quizResult.getLevel(),
                    lessonId
            ));
        } else {
            tvResultScope.setText(getString(R.string.quiz_history_item_all_level_format, quizResult.getLevel()));
        }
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
        intent.putExtra(QuizAnswerReviewActivity.EXTRA_WRONG_ANSWERS, wrongAnswers);
        startActivity(intent);
    }

    private void retrySameQuiz() {
        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, quizResult.getLevel());
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(QuizActivity.EXTRA_QUESTION_COUNT, quizResult.getTotalQuestions());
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
