package com.example.japanese_vocabulary_learning_app.ui;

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
import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.google.android.material.button.MaterialButton;

import java.io.Serializable;
import java.util.ArrayList;

// Màn hình xem lại danh sách câu trả lời sai trong phiên Quiz vừa làm (Frame 19, T21).
public class QuizAnswerReviewActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvReviewCount;
    private RecyclerView rvWrongAnswers;
    private View layoutReviewEmpty;
    private MaterialButton btnBackResult;

    private QuizAnswerReviewAdapter adapter;
    private ArrayList<QuizAnswerReviewItem> wrongAnswers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_answer_review);
        wrongAnswers = readWrongAnswersExtra();
        initViews();
        setupListeners();
        displayData();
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

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        tvReviewCount = findViewById(R.id.tvReviewCount);
        rvWrongAnswers = findViewById(R.id.rvWrongAnswers);
        layoutReviewEmpty = findViewById(R.id.layoutReviewEmpty);
        btnBackResult = findViewById(R.id.btnBackResult);

        adapter = new QuizAnswerReviewAdapter();
        rvWrongAnswers.setLayoutManager(new LinearLayoutManager(this));
        rvWrongAnswers.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        btnBackResult.setOnClickListener(view -> finish());
    }

    private void displayData() {
        boolean isEmpty = wrongAnswers.isEmpty();
        tvReviewCount.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        rvWrongAnswers.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutReviewEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);

        if (!isEmpty) {
            tvReviewCount.setText(getString(R.string.quiz_review_count_format, wrongAnswers.size()));
            adapter.submitList(wrongAnswers);
        }
    }
}
