package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.QuizHistoryAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.google.android.material.button.MaterialButton;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình lịch sử làm bài Quiz đọc từ SQLite (Frame 21, T22).
public class QuizHistoryActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvHistorySummary;
    private RecyclerView rvQuizHistory;
    private View layoutHistoryEmpty;
    private MaterialButton btnHistoryStartQuiz;
    private View layoutHistoryError;
    private MaterialButton btnHistoryRetry;

    private DatabaseHelper databaseHelper;
    private QuizHistoryAdapter adapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_history);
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
        btnBack = findViewById(R.id.btnBack);
        tvHistorySummary = findViewById(R.id.tvHistorySummary);
        rvQuizHistory = findViewById(R.id.rvQuizHistory);
        layoutHistoryEmpty = findViewById(R.id.layoutHistoryEmpty);
        btnHistoryStartQuiz = findViewById(R.id.btnHistoryStartQuiz);
        layoutHistoryError = findViewById(R.id.layoutHistoryError);
        btnHistoryRetry = findViewById(R.id.btnHistoryRetry);

        adapter = new QuizHistoryAdapter();
        rvQuizHistory.setLayoutManager(new LinearLayoutManager(this));
        rvQuizHistory.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        btnHistoryRetry.setOnClickListener(view -> loadData());
        btnHistoryStartQuiz.setOnClickListener(view -> openQuizSettings());
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                List<QuizResult> history = databaseHelper.getQuizHistory();
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(null);
                Map<Integer, Lesson> lessonsById = new HashMap<>();
                for (Lesson lesson : lessons) {
                    lessonsById.put(lesson.getId(), lesson);
                }
                int averagePercent = computeAveragePercent(history);
                runOnUiThread(() -> displayData(history, lessonsById, averagePercent));
            } catch (RuntimeException exception) {
                runOnUiThread(this::showErrorState);
            }
        });
    }

    private int computeAveragePercent(List<QuizResult> history) {
        if (history == null || history.isEmpty()) {
            return 0;
        }
        int sumPercent = 0;
        for (QuizResult result : history) {
            sumPercent += result.getScorePercent();
        }
        return (int) Math.round(sumPercent * 1.0 / history.size());
    }

    private void displayData(List<QuizResult> history,
                             Map<Integer, Lesson> lessonsById,
                             int averagePercent) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        layoutHistoryError.setVisibility(View.GONE);
        if (history.isEmpty()) {
            tvHistorySummary.setVisibility(View.GONE);
            rvQuizHistory.setVisibility(View.GONE);
            layoutHistoryEmpty.setVisibility(View.VISIBLE);
            return;
        }

        layoutHistoryEmpty.setVisibility(View.GONE);
        rvQuizHistory.setVisibility(View.VISIBLE);
        tvHistorySummary.setVisibility(View.VISIBLE);
        tvHistorySummary.setText(getString(
                R.string.quiz_history_summary_format,
                history.size(),
                averagePercent
        ));
        adapter.submitData(history, lessonsById);
    }

    private void showErrorState() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        tvHistorySummary.setVisibility(View.GONE);
        rvQuizHistory.setVisibility(View.GONE);
        layoutHistoryEmpty.setVisibility(View.GONE);
        layoutHistoryError.setVisibility(View.VISIBLE);
    }

    private void openQuizSettings() {
        Intent intent = new Intent();
        intent.setClassName(this, getPackageName() + ".ui.QuizSettingsActivity");
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(intent);
            finish();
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
