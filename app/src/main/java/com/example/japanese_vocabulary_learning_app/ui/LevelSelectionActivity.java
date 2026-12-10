package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.LevelOptionAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LevelSelectionActivity extends AppCompatActivity {

    private RecyclerView rvLevels;
    private TextView tvEmptyLevels;
    private LevelOptionAdapter adapter;
    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_level_selection);
        initViews();
        setupListeners();
        loadData();
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        rvLevels = findViewById(R.id.rvLevels);
        tvEmptyLevels = findViewById(R.id.tvEmptyLevels);
        adapter = new LevelOptionAdapter(this::openLessonList);
        rvLevels.setLayoutManager(new LinearLayoutManager(this));
        rvLevels.setAdapter(adapter);
    }

    private void setupListeners() {
        NavigationHelper.bind(this, R.id.nav_vocabulary);
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(null);
                Map<String, Integer> lessonCounts = new LinkedHashMap<>();
                for (Lesson lesson : lessons) {
                    String level = lesson.getLevel();
                    Integer current = lessonCounts.get(level);
                    lessonCounts.put(level, current == null ? 1 : current + 1);
                }
                List<LevelOptionAdapter.LevelSummary> summaries = new ArrayList<>();
                for (Map.Entry<String, Integer> entry : lessonCounts.entrySet()) {
                    String level = entry.getKey();
                    int wordCount = databaseHelper.getVocabularyByLevel(level).size();
                    summaries.add(new LevelOptionAdapter.LevelSummary(level, entry.getValue(), wordCount));
                }
                runOnUiThread(() -> displayData(summaries));
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    displayData(new ArrayList<>());
                    Toast.makeText(this, R.string.vocab_error_load, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void displayData(List<LevelOptionAdapter.LevelSummary> summaries) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        adapter.submitList(summaries);
        boolean isEmpty = summaries.isEmpty();
        rvLevels.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmptyLevels.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private void openLessonList(String level) {
        Intent intent = new Intent(this, LessonListActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, level);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
