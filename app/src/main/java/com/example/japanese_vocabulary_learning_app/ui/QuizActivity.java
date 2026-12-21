package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.QuizMeaningFormatter;
import com.example.japanese_vocabulary_learning_app.util.QuizQuestionGenerator;
import com.example.japanese_vocabulary_learning_app.util.QuizRetrySelector;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình làm bài Quiz trắc nghiệm và phản hồi đúng/sai ngay trên cùng màn hình (Frames 16–17, T18–T19).
public class QuizActivity extends AppCompatActivity {

    private static final int DEFAULT_QUESTION_COUNT = 10;
    private static final int NO_OPTION_SELECTED = -1;

    private ImageButton btnClose;
    private TextView tvCounter;
    private LinearProgressIndicator progressQuiz;
    private ScrollView scrollQuizContent;
    private TextView tvQuestionJapanese;
    private TextView tvQuestionHiragana;
    private LinearLayout layoutOptions;
    private LinearLayout layoutFeedback;
    private ImageView ivFeedbackIcon;
    private TextView tvFeedbackTitle;
    private TextView tvFeedbackCorrectAnswer;
    private TextView tvFeedbackExample;
    private TextView tvFeedbackExampleMeaning;
    private View layoutQuizEmpty;
    private TextView tvQuizEmptyMessage;
    private MaterialButton btnQuizEmptyBack;
    private MaterialButton btnNext;

    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private String selectedLevel;
    private Lesson selectedLesson;
    private int requestedQuestionCount;

    private String sessionId;
    private ArrayList<QuizQuestion> questions = new ArrayList<>();
    private ArrayList<QuizAnswerReviewItem> wrongAnswers = new ArrayList<>();
    private ArrayList<QuizQuestion> retryWrongQuestions = new ArrayList<>();
    private ArrayList<QuizAnswerReviewItem> initialRetryWrongAnswers = new ArrayList<>();
    private ArrayList<QuizQuestion> initialRetryQuestions = new ArrayList<>();
    private int currentIndex = 0;
    private int correctCount = 0;
    private int selectedOptionIndex = NO_OPTION_SELECTED;
    private boolean hasAnsweredCurrent = false;
    private boolean isFinishingQuiz = false;
    private boolean isSaveInFlight = false;
    private boolean hasOpenedResult = false;
    private boolean isRetryMode = false;
    private long finishedAt = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);
        readIntentExtras();
        restoreState(savedInstanceState);
        initViews();
        setupListeners();
        if (questions.isEmpty()) {
            loadQuestions();
        } else {
            displayCurrentQuestion();
            if (isFinishingQuiz) {
                finishQuizSession();
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(AppConstants.STATE_QUIZ_SESSION_ID, sessionId);
        outState.putSerializable(AppConstants.STATE_QUIZ_QUESTIONS, questions);
        outState.putSerializable(AppConstants.STATE_QUIZ_WRONG_ANSWERS, wrongAnswers);
        outState.putSerializable(AppConstants.STATE_QUIZ_RETRY_WRONG_QUESTIONS, retryWrongQuestions);
        outState.putInt(AppConstants.STATE_QUIZ_CURRENT_INDEX, currentIndex);
        outState.putInt(AppConstants.STATE_QUIZ_CORRECT_COUNT, correctCount);
        outState.putInt(AppConstants.STATE_QUIZ_SELECTED_OPTION, selectedOptionIndex);
        outState.putBoolean(AppConstants.STATE_QUIZ_HAS_ANSWERED, hasAnsweredCurrent);
        outState.putBoolean(AppConstants.STATE_QUIZ_IS_RETRY, isRetryMode);
        outState.putBoolean(AppConstants.STATE_QUIZ_IS_FINISHING, isFinishingQuiz);
        outState.putLong(AppConstants.STATE_QUIZ_FINISHED_AT, finishedAt);
    }

    private void readIntentExtras() {
        selectedLesson = readLessonExtra();
        selectedLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        if ((selectedLevel == null || selectedLevel.trim().isEmpty()) && selectedLesson != null) {
            selectedLevel = selectedLesson.getLevel();
        }
        if (!AppConstants.LEVEL_N4.equals(selectedLevel) && !AppConstants.LEVEL_N5.equals(selectedLevel)) {
            selectedLevel = AppConstants.LEVEL_N5;
        }
        requestedQuestionCount = getIntent().getIntExtra(AppConstants.EXTRA_QUIZ_QUESTION_COUNT, DEFAULT_QUESTION_COUNT);
        isRetryMode = getIntent().getBooleanExtra(AppConstants.EXTRA_QUIZ_IS_RETRY, false);
        initialRetryWrongAnswers = readWrongAnswerListFromIntent();
        initialRetryQuestions = readQuestionListFromIntent();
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
    private ArrayList<QuizQuestion> readQuestionListFromIntent() {
        Serializable extra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS, ArrayList.class)
                : getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS);
        return extractQuestionList(extra);
    }

    @SuppressWarnings("deprecation")
    private ArrayList<QuizAnswerReviewItem> readWrongAnswerListFromIntent() {
        Serializable extra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS, ArrayList.class)
                : getIntent().getSerializableExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS);
        return extractWrongAnswerList(extra);
    }

    private void restoreState(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            sessionId = UUID.randomUUID().toString();
            return;
        }
        String savedId = savedInstanceState.getString(AppConstants.STATE_QUIZ_SESSION_ID);
        sessionId = (savedId == null || savedId.trim().isEmpty())
                ? UUID.randomUUID().toString()
                : savedId;
        questions = readQuestionList(savedInstanceState, AppConstants.STATE_QUIZ_QUESTIONS);
        wrongAnswers = readWrongAnswerList(savedInstanceState, AppConstants.STATE_QUIZ_WRONG_ANSWERS);
        retryWrongQuestions = readQuestionList(savedInstanceState, AppConstants.STATE_QUIZ_RETRY_WRONG_QUESTIONS);
        currentIndex = Math.max(0, savedInstanceState.getInt(AppConstants.STATE_QUIZ_CURRENT_INDEX, 0));
        correctCount = Math.max(0, savedInstanceState.getInt(AppConstants.STATE_QUIZ_CORRECT_COUNT, 0));
        selectedOptionIndex = savedInstanceState.getInt(AppConstants.STATE_QUIZ_SELECTED_OPTION, NO_OPTION_SELECTED);
        hasAnsweredCurrent = savedInstanceState.getBoolean(AppConstants.STATE_QUIZ_HAS_ANSWERED, false);
        isRetryMode = savedInstanceState.getBoolean(AppConstants.STATE_QUIZ_IS_RETRY, isRetryMode);
        isFinishingQuiz = savedInstanceState.getBoolean(AppConstants.STATE_QUIZ_IS_FINISHING, false);
        finishedAt = savedInstanceState.getLong(AppConstants.STATE_QUIZ_FINISHED_AT, 0L);
    }

    @SuppressWarnings("deprecation")
    private ArrayList<QuizQuestion> readQuestionList(Bundle savedInstanceState, String key) {
        Serializable extra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? savedInstanceState.getSerializable(key, ArrayList.class)
                : savedInstanceState.getSerializable(key);
        return extractQuestionList(extra);
    }

    private ArrayList<QuizQuestion> extractQuestionList(Serializable extra) {
        ArrayList<QuizQuestion> restored = new ArrayList<>();
        if (extra instanceof ArrayList<?>) {
            for (Object item : (ArrayList<?>) extra) {
                if (item instanceof QuizQuestion) {
                    restored.add((QuizQuestion) item);
                }
            }
        }
        return restored;
    }

    @SuppressWarnings("deprecation")
    private ArrayList<QuizAnswerReviewItem> readWrongAnswerList(Bundle savedInstanceState, String key) {
        Serializable extra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? savedInstanceState.getSerializable(key, ArrayList.class)
                : savedInstanceState.getSerializable(key);
        return extractWrongAnswerList(extra);
    }

    private ArrayList<QuizAnswerReviewItem> extractWrongAnswerList(Serializable extra) {
        ArrayList<QuizAnswerReviewItem> restored = new ArrayList<>();
        if (extra instanceof ArrayList<?>) {
            for (Object item : (ArrayList<?>) extra) {
                if (item instanceof QuizAnswerReviewItem) {
                    restored.add((QuizAnswerReviewItem) item);
                }
            }
        }
        return restored;
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        btnClose = findViewById(R.id.btnClose);
        tvCounter = findViewById(R.id.tvCounter);
        progressQuiz = findViewById(R.id.progressQuiz);
        scrollQuizContent = findViewById(R.id.scrollQuizContent);
        tvQuestionJapanese = findViewById(R.id.tvQuestionJapanese);
        tvQuestionHiragana = findViewById(R.id.tvQuestionHiragana);
        layoutOptions = findViewById(R.id.layoutOptions);
        layoutFeedback = findViewById(R.id.layoutFeedback);
        ivFeedbackIcon = findViewById(R.id.ivFeedbackIcon);
        tvFeedbackTitle = findViewById(R.id.tvFeedbackTitle);
        tvFeedbackCorrectAnswer = findViewById(R.id.tvFeedbackCorrectAnswer);
        tvFeedbackExample = findViewById(R.id.tvFeedbackExample);
        tvFeedbackExampleMeaning = findViewById(R.id.tvFeedbackExampleMeaning);
        layoutQuizEmpty = findViewById(R.id.layoutQuizEmpty);
        tvQuizEmptyMessage = findViewById(R.id.tvQuizEmptyMessage);
        btnQuizEmptyBack = findViewById(R.id.btnQuizEmptyBack);
        btnNext = findViewById(R.id.btnNext);
    }

    private void setupListeners() {
        btnClose.setOnClickListener(view -> confirmExitQuiz());
        btnQuizEmptyBack.setOnClickListener(view -> finish());
        btnNext.setOnClickListener(view -> moveToNextQuestionOrFinish());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmExitQuiz();
            }
        });
    }

    private void loadQuestions() {
        executor.execute(() -> {
            try {
                ArrayList<QuizQuestion> generated;
                if (isRetryMode) {
                    List<Vocabulary> fallbackPool = selectedLesson != null
                            ? databaseHelper.getVocabularyByLesson(selectedLesson.getId())
                            : databaseHelper.getVocabularyByLevel(selectedLevel);
                    generated = QuizRetrySelector.buildRetryQuestions(
                            initialRetryQuestions,
                            initialRetryWrongAnswers,
                            fallbackPool,
                            new Random()
                    );
                } else {
                    List<Vocabulary> sourceWords = selectedLesson != null
                            ? databaseHelper.getVocabularyByLesson(selectedLesson.getId())
                            : databaseHelper.getVocabularyByLevel(selectedLevel);
                    List<Vocabulary> distractorPool = databaseHelper.getVocabularyByLevel(selectedLevel);
                    generated = QuizQuestionGenerator.generate(
                            sourceWords,
                            distractorPool,
                            requestedQuestionCount,
                            new Random()
                    );
                }
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    questions = generated;
                    currentIndex = 0;
                    correctCount = 0;
                    selectedOptionIndex = NO_OPTION_SELECTED;
                    hasAnsweredCurrent = false;
                    wrongAnswers.clear();
                    retryWrongQuestions.clear();
                    if (questions.isEmpty()) {
                        showEmptyOrErrorState(R.string.quiz_error_generate);
                    } else {
                        displayCurrentQuestion();
                    }
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> showEmptyOrErrorState(R.string.quiz_error_generate));
            }
        });
    }

    private void showEmptyOrErrorState(int messageRes) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        scrollQuizContent.setVisibility(View.GONE);
        btnNext.setVisibility(View.GONE);
        layoutQuizEmpty.setVisibility(View.VISIBLE);
        tvQuizEmptyMessage.setText(messageRes);
        tvCounter.setText("");
        progressQuiz.setMax(1);
        progressQuiz.setProgressCompat(0, false);
    }

    private void displayCurrentQuestion() {
        if (questions.isEmpty()) {
            showEmptyOrErrorState(R.string.quiz_error_generate);
            return;
        }
        if (currentIndex >= questions.size()) {
            currentIndex = questions.size() - 1;
        }

        layoutQuizEmpty.setVisibility(View.GONE);
        scrollQuizContent.setVisibility(View.VISIBLE);

        QuizQuestion question = questions.get(currentIndex);
        int total = questions.size();
        tvCounter.setText(getString(
                isRetryMode ? R.string.quiz_retry_counter_format : R.string.quiz_counter_format,
                currentIndex + 1,
                total
        ));
        progressQuiz.setMax(total);
        progressQuiz.setProgressCompat(currentIndex + 1, true);

        String japanese = question.getJapanese();
        String hiragana = question.getHiragana();
        if (japanese.isEmpty() && !hiragana.isEmpty()) {
            tvQuestionJapanese.setText(hiragana);
            tvQuestionHiragana.setVisibility(View.GONE);
        } else {
            tvQuestionJapanese.setText(japanese);
            boolean showHiragana = !hiragana.isEmpty() && !hiragana.equals(japanese);
            tvQuestionHiragana.setVisibility(showHiragana ? View.VISIBLE : View.GONE);
            tvQuestionHiragana.setText(hiragana);
        }

        renderOptionCards(question);
        renderFeedbackState(question);
    }

    private void renderOptionCards(QuizQuestion question) {
        layoutOptions.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        List<String> options = question.getOptions();

        int strokeDefaultWidth = Math.round(getResources().getDisplayMetrics().density);
        int strokeActiveWidth = strokeDefaultWidth * 2;

        for (int index = 0; index < options.size(); index++) {
            View optionView = inflater.inflate(R.layout.item_quiz_option, layoutOptions, false);
            MaterialCardView cardOption = optionView.findViewById(R.id.cardOption);
            TextView tvOptionLetter = optionView.findViewById(R.id.tvOptionLetter);
            TextView tvOptionText = optionView.findViewById(R.id.tvOptionText);
            TextView tvOptionState = optionView.findViewById(R.id.tvOptionState);
            ImageView ivOptionState = optionView.findViewById(R.id.ivOptionState);

            String optionText = QuizMeaningFormatter.formatForDisplay(options.get(index));
            tvOptionLetter.setText(String.valueOf((char) ('A' + index)));
            tvOptionText.setText(optionText);

            if (!hasAnsweredCurrent) {
                cardOption.setClickable(true);
                cardOption.setFocusable(true);
                cardOption.setStrokeWidth(strokeDefaultWidth);
                cardOption.setStrokeColor(ContextCompat.getColor(this, R.color.kotoba_border));
                cardOption.setCardBackgroundColor(ContextCompat.getColor(this, R.color.kotoba_surface));
                tvOptionState.setVisibility(View.GONE);
                ivOptionState.setVisibility(View.GONE);

                final int optionIndex = index;
                cardOption.setOnClickListener(view -> onOptionSelected(optionIndex));
            } else {
                cardOption.setClickable(false);
                boolean isCorrectOption = index == question.getCorrectOptionIndex();
                boolean isWrongSelected = index == selectedOptionIndex && !isCorrectOption;

                if (isCorrectOption) {
                    int successColor = ContextCompat.getColor(this, R.color.kotoba_success);
                    cardOption.setStrokeWidth(strokeActiveWidth);
                    cardOption.setStrokeColor(successColor);
                    cardOption.setCardBackgroundColor(
                            ContextCompat.getColor(this, R.color.kotoba_quiz_feedback_correct));
                    tvOptionState.setVisibility(View.VISIBLE);
                    tvOptionState.setText(R.string.quiz_option_state_correct);
                    tvOptionState.setTextColor(successColor);
                    ivOptionState.setVisibility(View.VISIBLE);
                    ivOptionState.setImageResource(R.drawable.ic_quiz_correct);
                    cardOption.setContentDescription(getString(R.string.quiz_option_cd_correct_format, optionText));
                } else if (isWrongSelected) {
                    int errorColor = ContextCompat.getColor(this, R.color.kotoba_error);
                    cardOption.setStrokeWidth(strokeActiveWidth);
                    cardOption.setStrokeColor(errorColor);
                    cardOption.setCardBackgroundColor(
                            ContextCompat.getColor(this, R.color.kotoba_quiz_feedback_wrong));
                    tvOptionState.setVisibility(View.VISIBLE);
                    tvOptionState.setText(R.string.quiz_option_state_wrong);
                    tvOptionState.setTextColor(errorColor);
                    ivOptionState.setVisibility(View.VISIBLE);
                    ivOptionState.setImageResource(R.drawable.ic_quiz_wrong);
                    cardOption.setContentDescription(getString(R.string.quiz_option_cd_wrong_format, optionText));
                } else {
                    cardOption.setStrokeWidth(strokeDefaultWidth);
                    cardOption.setStrokeColor(ContextCompat.getColor(this, R.color.kotoba_border));
                    cardOption.setCardBackgroundColor(ContextCompat.getColor(this, R.color.kotoba_surface));
                    tvOptionState.setVisibility(View.GONE);
                    ivOptionState.setVisibility(View.GONE);
                }
            }
            layoutOptions.addView(optionView);
        }
    }

    private void renderFeedbackState(QuizQuestion question) {
        if (!hasAnsweredCurrent) {
            layoutFeedback.setVisibility(View.GONE);
            btnNext.setVisibility(View.GONE);
            return;
        }

        boolean isCorrect = question.isCorrectOption(selectedOptionIndex);
        layoutFeedback.setVisibility(View.VISIBLE);
        layoutFeedback.setBackgroundResource(isCorrect
                ? R.drawable.bg_quiz_feedback_correct
                : R.drawable.bg_quiz_feedback_wrong);
        ivFeedbackIcon.setImageResource(isCorrect ? R.drawable.ic_quiz_correct : R.drawable.ic_quiz_wrong);
        ivFeedbackIcon.setContentDescription(getString(isCorrect
                ? R.string.quiz_cd_feedback_correct
                : R.string.quiz_cd_feedback_wrong));

        tvFeedbackTitle.setText(isCorrect
                ? R.string.quiz_feedback_correct_title
                : R.string.quiz_feedback_wrong_title);
        tvFeedbackTitle.setTextColor(ContextCompat.getColor(this,
                isCorrect ? R.color.kotoba_success : R.color.kotoba_error));

        if (isCorrect) {
            tvFeedbackCorrectAnswer.setVisibility(View.GONE);
        } else {
            tvFeedbackCorrectAnswer.setVisibility(View.VISIBLE);
            tvFeedbackCorrectAnswer.setText(getString(
                    R.string.quiz_feedback_correct_answer_format,
                    QuizMeaningFormatter.formatForDisplay(question.getCorrectMeaning())
            ));
        }

        String example = question.getExample();
        String exampleMeaning = question.getExampleMeaning();
        boolean hasExample = example != null && !example.trim().isEmpty();
        boolean hasExampleMeaning = exampleMeaning != null && !exampleMeaning.trim().isEmpty();
        tvFeedbackExample.setVisibility(hasExample ? View.VISIBLE : View.GONE);
        tvFeedbackExampleMeaning.setVisibility(hasExampleMeaning ? View.VISIBLE : View.GONE);
        if (hasExample) {
            tvFeedbackExample.setText(example);
        }
        if (hasExampleMeaning) {
            tvFeedbackExampleMeaning.setText(exampleMeaning);
        }

        btnNext.setVisibility(View.VISIBLE);
        btnNext.setEnabled(!isFinishingQuiz);
        btnNext.setText(currentIndex >= questions.size() - 1
                ? R.string.quiz_view_result
                : R.string.quiz_next_question);
    }

    private void onOptionSelected(int optionIndex) {
        if (hasAnsweredCurrent || questions.isEmpty() || isFinishingQuiz) {
            return;
        }
        QuizQuestion question = questions.get(currentIndex);
        if (optionIndex < 0 || optionIndex >= question.getOptions().size()) {
            return;
        }

        hasAnsweredCurrent = true;
        selectedOptionIndex = optionIndex;

        if (question.isCorrectOption(optionIndex)) {
            correctCount++;
        } else {
            wrongAnswers.add(new QuizAnswerReviewItem(
                    question.getVocabularyId(),
                    question.getLessonId(),
                    question.getJapanese(),
                    question.getHiragana(),
                    question.getOptions().get(optionIndex),
                    question.getCorrectMeaning(),
                    question.getExample(),
                    question.getExampleMeaning()
            ));
            retryWrongQuestions.add(question);
        }

        displayCurrentQuestion();
        scrollQuizContent.post(() -> scrollQuizContent.smoothScrollTo(0, layoutFeedback.getBottom()));
    }

    private void moveToNextQuestionOrFinish() {
        if (!hasAnsweredCurrent || questions.isEmpty() || isFinishingQuiz) {
            return;
        }
        if (currentIndex < questions.size() - 1) {
            currentIndex++;
            selectedOptionIndex = NO_OPTION_SELECTED;
            hasAnsweredCurrent = false;
            displayCurrentQuestion();
            scrollQuizContent.scrollTo(0, 0);
            return;
        }
        finishQuizSession();
    }

    private void finishQuizSession() {
        if (isSaveInFlight || hasOpenedResult || questions.isEmpty()) {
            return;
        }
        isFinishingQuiz = true;
        isSaveInFlight = true;
        btnNext.setEnabled(false);
        btnClose.setEnabled(false);
        btnClose.setAlpha(0.4f);

        if (finishedAt <= 0L) {
            finishedAt = System.currentTimeMillis();
        }
        Integer lessonId = selectedLesson == null ? null : selectedLesson.getId();
        QuizResult result = new QuizResult(
                sessionId,
                selectedLevel,
                lessonId,
                questions.size(),
                correctCount,
                finishedAt
        );

        // Ghi trên single-thread writer dùng chung để không bị hủy bởi onDestroy() khi xoay màn hình.
        DatabaseHelper.getWriteExecutor().execute(() -> {
            boolean saved;
            try {
                saved = databaseHelper.saveQuizResult(result);
            } catch (RuntimeException exception) {
                saved = false;
            }
            final boolean saveSuccess = saved;
            runOnUiThread(() -> {
                isSaveInFlight = false;
                openResultScreen(result, saveSuccess);
            });
        });
    }

    private void openResultScreen(QuizResult result, boolean saveSuccess) {
        if (hasOpenedResult || isFinishing() || isDestroyed()) {
            return;
        }
        hasOpenedResult = true;
        if (!saveSuccess) {
            Toast.makeText(this, R.string.quiz_error_save, Toast.LENGTH_SHORT).show();
        }
        Intent intent = new Intent(this, QuizResultActivity.class);
        intent.putExtra(AppConstants.EXTRA_QUIZ_RESULT, result);
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS, wrongAnswers);
        intent.putExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS, retryWrongQuestions);
        intent.putExtra(AppConstants.EXTRA_QUIZ_IS_RETRY, isRetryMode);
        intent.putExtra(AppConstants.EXTRA_QUIZ_SAVE_SUCCESS, saveSuccess);
        startActivity(intent);
        finish();
    }

    private void confirmExitQuiz() {
        if (isFinishingQuiz) {
            return;
        }
        if (questions.isEmpty()) {
            finish();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.quiz_exit_title)
                .setMessage(R.string.quiz_exit_message)
                .setPositiveButton(R.string.quiz_exit_confirm, (dialog, which) -> finish())
                .setNegativeButton(R.string.quiz_exit_cancel, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
