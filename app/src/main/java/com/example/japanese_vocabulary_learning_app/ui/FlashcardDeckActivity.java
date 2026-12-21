package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.FlashcardDeckAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FlashcardDeckActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_POSITION = "state_selected_position";
    private static final String STATE_DUE_HANDLED = "state_due_handled";

    private RecyclerView rvDecks;
    private TextView tvEmptyDecks;
    private MaterialButton btnContinue;
    private FlashcardDeckAdapter adapter;
    private DatabaseHelper databaseHelper;
    private int savedSelection = 0;
    private boolean launchDueRequested;
    private boolean dueModeHandled;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flashcard_deck);
        launchDueRequested = AppConstants.STUDY_MODE_DUE.equals(
                getIntent().getStringExtra(AppConstants.EXTRA_STUDY_MODE)
        );
        if (savedInstanceState != null) {
            savedSelection = savedInstanceState.getInt(STATE_SELECTED_POSITION, 0);
            dueModeHandled = savedInstanceState.getBoolean(STATE_DUE_HANDLED, false);
        }
        initViews();
        setupListeners();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        launchDueRequested = AppConstants.STUDY_MODE_DUE.equals(
                intent.getStringExtra(AppConstants.EXTRA_STUDY_MODE)
        );
        if (launchDueRequested) {
            dueModeHandled = false;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_POSITION, adapter.getSelectedPosition());
        outState.putBoolean(STATE_DUE_HANDLED, dueModeHandled);
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        rvDecks = findViewById(R.id.rvDecks);
        tvEmptyDecks = findViewById(R.id.tvEmptyDecks);
        btnContinue = findViewById(R.id.btnContinue);
        adapter = new FlashcardDeckAdapter((option, position) -> btnContinue.setEnabled(true));
        rvDecks.setLayoutManager(new LinearLayoutManager(this));
        rvDecks.setAdapter(adapter);
    }

    private void setupListeners() {
        NavigationHelper.bind(this, R.id.nav_flashcard);
        btnContinue.setOnClickListener(view -> openSettings());
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                int dueCount = databaseHelper.getDueVocabulary(StudyDate.today()).size();
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(null);
                List<FlashcardDeckAdapter.DeckOption> options = new ArrayList<>();
                if (dueCount > 0) {
                    options.add(new FlashcardDeckAdapter.DeckOption(
                            null,
                            null,
                            getString(R.string.flashcard_due_title),
                            getString(R.string.flashcard_due_subtitle),
                            dueCount,
                            true
                    ));
                }
                Map<String, Integer> lessonCountsByLevel = new LinkedHashMap<>();
                Map<String, Integer> wordCountsByLevel = new LinkedHashMap<>();

                for (Lesson lesson : lessons) {
                    int count = databaseHelper.getVocabularyByLesson(lesson.getId()).size();
                    String title = getString(R.string.flashcard_deck_lesson_title_format, lesson.getLevel(), lesson.getSortOrder());
                    options.add(new FlashcardDeckAdapter.DeckOption(
                            lesson.getLevel(),
                            lesson,
                            title,
                            lesson.getName(),
                            count
                    ));
                    String level = lesson.getLevel();
                    Integer currentLessons = lessonCountsByLevel.get(level);
                    lessonCountsByLevel.put(level, currentLessons == null ? 1 : currentLessons + 1);
                    Integer currentWords = wordCountsByLevel.get(level);
                    wordCountsByLevel.put(level, currentWords == null ? count : currentWords + count);
                }

                for (Map.Entry<String, Integer> entry : lessonCountsByLevel.entrySet()) {
                    String level = entry.getKey();
                    Integer totalWords = wordCountsByLevel.get(level);
                    int wordCount = totalWords == null ? 0 : totalWords;
                    options.add(new FlashcardDeckAdapter.DeckOption(
                            level,
                            null,
                            getString(R.string.flashcard_deck_all_title_format, level),
                            getString(R.string.flashcard_deck_all_subtitle_format, entry.getValue()),
                            wordCount
                    ));
                }

                runOnUiThread(() -> displayData(options, dueCount));
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    displayData(new ArrayList<>(), 0);
                    Toast.makeText(this, R.string.flashcard_error_load, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void displayData(List<FlashcardDeckAdapter.DeckOption> options, int dueCount) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        int currentPosition = adapter.getSelectedPosition();
        int initialSelection = currentPosition != RecyclerView.NO_POSITION ? currentPosition : savedSelection;
        if (launchDueRequested && !dueModeHandled && dueCount > 0) {
            initialSelection = 0;
        }
        adapter.submitList(options, initialSelection);
        boolean isEmpty = options.isEmpty();
        rvDecks.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmptyDecks.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        btnContinue.setEnabled(!isEmpty && adapter.getSelectedDeck() != null);

        if (launchDueRequested && !dueModeHandled) {
            dueModeHandled = true;
            if (dueCount > 0) {
                openDueSettings();
            } else {
                Toast.makeText(this, R.string.flashcard_due_empty, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void openDueSettings() {
        Intent intent = new Intent(this, FlashcardSettingsActivity.class);
        intent.putExtra(AppConstants.EXTRA_STUDY_MODE, AppConstants.STUDY_MODE_DUE);
        startActivity(intent);
    }

    private void openSettings() {
        FlashcardDeckAdapter.DeckOption selected = adapter.getSelectedDeck();
        if (selected == null) {
            return;
        }
        if (selected.isDueMode()) {
            openDueSettings();
            return;
        }
        Intent intent = new Intent(this, FlashcardSettingsActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, selected.getLevel());
        if (selected.getLesson() != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selected.getLesson());
        }
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
