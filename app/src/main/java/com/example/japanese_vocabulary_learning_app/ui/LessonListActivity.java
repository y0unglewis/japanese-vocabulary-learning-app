package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.LessonOptionAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LessonListActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTitle;
    private View cardAllWords;
    private TextView tvAllWordsTitle;
    private TextView tvAllWordsMeta;
    private RecyclerView rvLessons;
    private TextView tvEmptyLessons;
    private LessonOptionAdapter adapter;
    private DatabaseHelper databaseHelper;
    private String selectedLevel;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lesson_list);
        selectedLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        if (selectedLevel == null || selectedLevel.trim().isEmpty()) {
            selectedLevel = AppConstants.LEVEL_N5;
        }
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
        tvTitle = findViewById(R.id.tvTitle);
        cardAllWords = findViewById(R.id.cardAllWords);
        tvAllWordsTitle = findViewById(R.id.tvAllWordsTitle);
        tvAllWordsMeta = findViewById(R.id.tvAllWordsMeta);
        rvLessons = findViewById(R.id.rvLessons);
        tvEmptyLessons = findViewById(R.id.tvEmptyLessons);

        tvTitle.setText(getString(R.string.vocab_lesson_title_format, selectedLevel));
        tvAllWordsTitle.setText(getString(R.string.vocab_lesson_all_title_format, selectedLevel));
        adapter = new LessonOptionAdapter(this::openVocabularyByLesson);
        rvLessons.setLayoutManager(new LinearLayoutManager(this));
        rvLessons.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        cardAllWords.setOnClickListener(view -> openAllVocabularyInLevel());
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(selectedLevel);
                Set<Integer> learnedWordIds = new HashSet<>();
                for (LearningProgress record : databaseHelper.getLearningProgress()) {
                    if (AppConstants.STATUS_LEARNED.equals(record.getStatus())) {
                        learnedWordIds.add(record.getVocabularyId());
                    }
                }
                List<LessonOptionAdapter.LessonItem> items = new ArrayList<>();
                int totalWords = 0;
                int totalLearned = 0;
                for (Lesson lesson : lessons) {
                    List<Vocabulary> words = databaseHelper.getVocabularyByLesson(lesson.getId());
                    int learnedInLesson = 0;
                    for (Vocabulary word : words) {
                        if (learnedWordIds.contains(word.getId())) {
                            learnedInLesson++;
                        }
                    }
                    totalWords += words.size();
                    totalLearned += learnedInLesson;
                    items.add(new LessonOptionAdapter.LessonItem(lesson, words.size(), learnedInLesson));
                }
                int finalTotalWords = totalWords;
                int finalTotalLearned = totalLearned;
                runOnUiThread(() -> displayData(items, finalTotalLearned, finalTotalWords));
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    displayData(new ArrayList<>(), 0, 0);
                    Toast.makeText(this, R.string.vocab_error_load, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void displayData(List<LessonOptionAdapter.LessonItem> items, int totalLearned, int totalWords) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        adapter.submitList(items);
        tvAllWordsMeta.setText(getString(
                R.string.vocab_lesson_all_progress_format,
                totalLearned,
                totalWords,
                items.size()
        ));
        boolean isEmpty = items.isEmpty();
        cardAllWords.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        rvLessons.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmptyLessons.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private void openAllVocabularyInLevel() {
        Intent intent = new Intent(this, VocabularyListActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, selectedLevel);
        startActivity(intent);
    }

    private void openVocabularyByLesson(Lesson lesson) {
        Intent intent = new Intent(this, VocabularyListActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, selectedLevel);
        intent.putExtra(AppConstants.EXTRA_LESSON, lesson);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
