package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.QuizAnswerReviewAdapter;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.util.QuizRetrySelector;
import com.google.android.material.button.MaterialButton;

import java.io.Serializable;
import java.util.ArrayList;

// Màn hình xem lại danh sách câu trả lời sai trong phiên Quiz vừa làm (Frame 19, T21).
public class QuizAnswerReviewActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvReviewCount;
    private RecyclerView rvWrongAnswers;
    private View layoutReviewEmpty;
    private MaterialButton btnRetryWrongFromReview;
    private MaterialButton btnBackResult;

    private QuizAnswerReviewAdapter adapter;
    private String selectedLevel;
    private Lesson selectedLesson;
    private ArrayList<QuizAnswerReviewItem> wrongAnswers = new ArrayList<>();
    private ArrayList<QuizQuestion> retryWrongQuestions = new ArrayList<>();
    private boolean isLaunchingRetry = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_answer_review);
        readIntentExtras();
        initViews();
        setupListeners();
        displayData();
    }

    private void readIntentExtras() {
        selectedLesson = readLessonExtra();
        selectedLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        if ((selectedLevel == null || selectedLevel.trim().isEmpty()) && selectedLesson != null) {
            selectedLevel = selectedLesson.getLevel();
        }
        wrongAnswers = QuizRetrySelector.selectUniqueWrongAnswers(readWrongAnswersExtra());
        retryWrongQuestions = readRetryQuestionsExtra();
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
        btnBack = findViewById(R.id.btnBack);
        tvReviewCount = findViewById(R.id.tvReviewCount);
        rvWrongAnswers = findViewById(R.id.rvWrongAnswers);
        layoutReviewEmpty = findViewById(R.id.layoutReviewEmpty);
        btnRetryWrongFromReview = findViewById(R.id.btnRetryWrongFromReview);
        btnBackResult = findViewById(R.id.btnBackResult);

        adapter = new QuizAnswerReviewAdapter();
        rvWrongAnswers.setLayoutManager(new LinearLayoutManager(this));
        rvWrongAnswers.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        btnBackResult.setOnClickListener(view -> finish());
        btnRetryWrongFromReview.setOnClickListener(view -> retryWrongQuestions());
    }

    private void displayData() {
        boolean isEmpty = wrongAnswers.isEmpty();
        tvReviewCount.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        rvWrongAnswers.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutReviewEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        btnRetryWrongFromReview.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        btnRetryWrongFromReview.setEnabled(!isEmpty);

        if (!isEmpty) {
            tvReviewCount.setText(getString(R.string.quiz_review_count_format, wrongAnswers.size()));
            btnRetryWrongFromReview.setText(getString(
                    R.string.quiz_review_retry_wrong_format,
                    wrongAnswers.size()
            ));
            adapter.submitList(wrongAnswers);
        }
    }

    private void retryWrongQuestions() {
        if (isLaunchingRetry || wrongAnswers.isEmpty()) {
            return;
        }
        isLaunchingRetry = true;
        btnRetryWrongFromReview.setEnabled(false);

        Intent intent = new Intent(this, QuizActivity.class);
        if (selectedLevel != null && !selectedLevel.trim().isEmpty()) {
            intent.putExtra(AppConstants.EXTRA_LEVEL, selectedLevel);
        }
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(AppConstants.EXTRA_QUIZ_WRONG_ANSWERS, wrongAnswers);
        intent.putExtra(AppConstants.EXTRA_QUIZ_RETRY_QUESTIONS, retryWrongQuestions);
        intent.putExtra(AppConstants.EXTRA_QUIZ_IS_RETRY, true);
        startActivity(intent);
        finish();
    }
}
