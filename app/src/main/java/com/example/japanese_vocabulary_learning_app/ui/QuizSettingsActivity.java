package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Filter;
import android.widget.ImageButton;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình chọn cấp độ, bài học và số câu hỏi cho phiên Quiz (Frame 15, T17).
public class QuizSettingsActivity extends AppCompatActivity {

    private static final int MIN_WORDS_FOR_QUIZ = 2;
    private static final int COUNT_FIVE = 5;
    private static final int COUNT_TEN = 10;
    private static final int COUNT_MAX = 0;
    private static final int NO_LESSON_ID = -1;

    private static final String STATE_SELECTED_LEVEL = "state_quiz_selected_level";
    private static final String STATE_SELECTED_LESSON_ID = "state_quiz_selected_lesson_id";
    private static final String STATE_SELECTED_COUNT = "state_quiz_selected_count";

    private ImageButton btnQuizHistoryIcon;
    private ScrollView scrollQuizSettings;
    private View layoutSettingsLoading;
    private MaterialButtonToggleGroup toggleLevel;
    private MaterialButton btnLevelN5;
    private MaterialButton btnLevelN4;
    private AutoCompleteTextView dropdownLessonScope;
    private MaterialButtonToggleGroup toggleQuestionCount;
    private TextView tvSummaryScope;
    private TextView tvSummaryCount;
    private TextView tvWarning;
    private MaterialButton btnStartQuiz;
    private MaterialButton btnViewHistory;
    private View layoutSettingsStatus;
    private TextView tvSettingsStatus;
    private MaterialButton btnSettingsRetry;

    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final Map<String, List<Lesson>> lessonsByLevel = new LinkedHashMap<>();
    private final Map<Integer, Integer> wordCountByLesson = new HashMap<>();
    private final Map<String, Integer> wordCountByLevel = new HashMap<>();
    private final List<LessonScopeOption> currentScopeOptions = new ArrayList<>();

    private String selectedLevel = AppConstants.LEVEL_N5;
    private Integer selectedLessonId = null;
    private int selectedQuestionCount = COUNT_FIVE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz_settings);
        readInitialSelection(savedInstanceState);
        initViews();
        setupListeners();
        loadData();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_LEVEL, selectedLevel);
        outState.putInt(STATE_SELECTED_LESSON_ID, selectedLessonId == null ? NO_LESSON_ID : selectedLessonId);
        outState.putInt(STATE_SELECTED_COUNT, selectedQuestionCount);
    }

    private void readInitialSelection(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            String savedLevel = savedInstanceState.getString(STATE_SELECTED_LEVEL);
            if (AppConstants.LEVEL_N4.equals(savedLevel) || AppConstants.LEVEL_N5.equals(savedLevel)) {
                selectedLevel = savedLevel;
            }
            int savedLessonId = savedInstanceState.getInt(STATE_SELECTED_LESSON_ID, NO_LESSON_ID);
            selectedLessonId = savedLessonId == NO_LESSON_ID ? null : savedLessonId;
            selectedQuestionCount = savedInstanceState.getInt(STATE_SELECTED_COUNT, COUNT_FIVE);
            return;
        }

        String extraLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        Lesson extraLesson = readLessonExtra();
        if (extraLesson != null) {
            selectedLevel = extraLesson.getLevel();
            selectedLessonId = extraLesson.getId();
        } else if (AppConstants.LEVEL_N4.equals(extraLevel) || AppConstants.LEVEL_N5.equals(extraLevel)) {
            selectedLevel = extraLevel;
        }
    }

    @SuppressWarnings("deprecation")
    private Lesson readLessonExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(AppConstants.EXTRA_LESSON, Lesson.class);
        }
        Serializable extra = getIntent().getSerializableExtra(AppConstants.EXTRA_LESSON);
        return extra instanceof Lesson ? (Lesson) extra : null;
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        btnQuizHistoryIcon = findViewById(R.id.btnQuizHistoryIcon);
        scrollQuizSettings = findViewById(R.id.scrollQuizSettings);
        layoutSettingsLoading = findViewById(R.id.layoutSettingsLoading);
        toggleLevel = findViewById(R.id.toggleLevel);
        btnLevelN5 = findViewById(R.id.btnLevelN5);
        btnLevelN4 = findViewById(R.id.btnLevelN4);
        dropdownLessonScope = findViewById(R.id.dropdownLessonScope);
        toggleQuestionCount = findViewById(R.id.toggleQuestionCount);
        tvSummaryScope = findViewById(R.id.tvSummaryScope);
        tvSummaryCount = findViewById(R.id.tvSummaryCount);
        tvWarning = findViewById(R.id.tvWarning);
        btnStartQuiz = findViewById(R.id.btnStartQuiz);
        btnViewHistory = findViewById(R.id.btnViewHistory);
        layoutSettingsStatus = findViewById(R.id.layoutSettingsStatus);
        tvSettingsStatus = findViewById(R.id.tvSettingsStatus);
        btnSettingsRetry = findViewById(R.id.btnSettingsRetry);

        btnLevelN5.setText(getString(R.string.vocab_level_name_format, AppConstants.LEVEL_N5));
        btnLevelN4.setText(getString(R.string.vocab_level_name_format, AppConstants.LEVEL_N4));

        toggleLevel.check(AppConstants.LEVEL_N4.equals(selectedLevel) ? R.id.btnLevelN4 : R.id.btnLevelN5);
        toggleQuestionCount.check(resolveCountButtonId(selectedQuestionCount));
    }

    private int resolveCountButtonId(int count) {
        if (count == COUNT_TEN) {
            return R.id.btnCount10;
        }
        if (count == COUNT_MAX) {
            return R.id.btnCountMax;
        }
        return R.id.btnCount5;
    }

    private void setupListeners() {
        NavigationHelper.bind(this, R.id.nav_quiz);
        btnQuizHistoryIcon.setOnClickListener(view -> openQuizHistory());
        btnViewHistory.setOnClickListener(view -> openQuizHistory());
        btnSettingsRetry.setOnClickListener(view -> loadData());
        btnStartQuiz.setOnClickListener(view -> startQuizSession());

        toggleLevel.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            String nextLevel = checkedId == R.id.btnLevelN4 ? AppConstants.LEVEL_N4 : AppConstants.LEVEL_N5;
            if (!nextLevel.equals(selectedLevel)) {
                selectedLevel = nextLevel;
                selectedLessonId = null;
                rebuildLessonDropdown();
                updateSummary();
            }
        });

        toggleQuestionCount.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            if (checkedId == R.id.btnCount10) {
                selectedQuestionCount = COUNT_TEN;
            } else if (checkedId == R.id.btnCountMax) {
                selectedQuestionCount = COUNT_MAX;
            } else {
                selectedQuestionCount = COUNT_FIVE;
            }
            updateSummary();
        });

        dropdownLessonScope.setOnClickListener(view -> dropdownLessonScope.showDropDown());
        dropdownLessonScope.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= currentScopeOptions.size()) {
                return;
            }
            LessonScopeOption option = currentScopeOptions.get(position);
            selectedLessonId = option.lesson == null ? null : option.lesson.getId();
            dropdownLessonScope.setText(option.label, false);
            updateSummary();
        });
    }

    private void loadData() {
        if (lessonsByLevel.isEmpty()) {
            showLoadingState();
        }
        executor.execute(() -> {
            try {
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(null);
                List<Vocabulary> allWords = databaseHelper.getVocabularyByLevel(null);
                Map<String, List<Lesson>> groupedLessons = new LinkedHashMap<>();
                groupedLessons.put(AppConstants.LEVEL_N5, new ArrayList<>());
                groupedLessons.put(AppConstants.LEVEL_N4, new ArrayList<>());

                Map<Integer, Integer> lessonCounts = new HashMap<>();
                for (Vocabulary word : allWords) {
                    int lessonId = word.getLessonId();
                    Integer current = lessonCounts.get(lessonId);
                    lessonCounts.put(lessonId, current == null ? 1 : current + 1);
                }

                Map<String, Integer> levelCounts = new HashMap<>();
                levelCounts.put(AppConstants.LEVEL_N5, 0);
                levelCounts.put(AppConstants.LEVEL_N4, 0);

                for (Lesson lesson : lessons) {
                    int count = lessonCounts.containsKey(lesson.getId()) ? lessonCounts.get(lesson.getId()) : 0;
                    lessonCounts.put(lesson.getId(), count);

                    List<Lesson> levelList = groupedLessons.get(lesson.getLevel());
                    if (levelList == null) {
                        levelList = new ArrayList<>();
                        groupedLessons.put(lesson.getLevel(), levelList);
                    }
                    levelList.add(lesson);

                    Integer currentLevelCount = levelCounts.get(lesson.getLevel());
                    levelCounts.put(lesson.getLevel(), (currentLevelCount == null ? 0 : currentLevelCount) + count);
                }

                runOnUiThread(() -> displayLoadedData(groupedLessons, lessonCounts, levelCounts));
            } catch (RuntimeException exception) {
                runOnUiThread(this::showLoadError);
            }
        });
    }

    private void showLoadingState() {
        scrollQuizSettings.setVisibility(View.GONE);
        layoutSettingsStatus.setVisibility(View.GONE);
        layoutSettingsLoading.setVisibility(View.VISIBLE);
    }

    private void displayLoadedData(Map<String, List<Lesson>> groupedLessons,
                                   Map<Integer, Integer> lessonCounts,
                                   Map<String, Integer> levelCounts) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        layoutSettingsLoading.setVisibility(View.GONE);
        lessonsByLevel.clear();
        lessonsByLevel.putAll(groupedLessons);
        wordCountByLesson.clear();
        wordCountByLesson.putAll(lessonCounts);
        wordCountByLevel.clear();
        wordCountByLevel.putAll(levelCounts);

        int totalWords = 0;
        for (Integer count : levelCounts.values()) {
            totalWords += count == null ? 0 : count;
        }
        if (totalWords == 0) {
            showEmptyState();
            return;
        }

        layoutSettingsStatus.setVisibility(View.GONE);
        scrollQuizSettings.setVisibility(View.VISIBLE);
        rebuildLessonDropdown();
        updateSummary();
    }

    private void showEmptyState() {
        layoutSettingsLoading.setVisibility(View.GONE);
        scrollQuizSettings.setVisibility(View.GONE);
        layoutSettingsStatus.setVisibility(View.VISIBLE);
        tvSettingsStatus.setText(R.string.quiz_settings_empty);
        btnSettingsRetry.setVisibility(View.GONE);
        btnStartQuiz.setEnabled(false);
    }

    private void showLoadError() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        layoutSettingsLoading.setVisibility(View.GONE);
        scrollQuizSettings.setVisibility(View.GONE);
        layoutSettingsStatus.setVisibility(View.VISIBLE);
        tvSettingsStatus.setText(R.string.quiz_settings_error_load);
        btnSettingsRetry.setVisibility(View.VISIBLE);
        btnStartQuiz.setEnabled(false);
    }

    private void rebuildLessonDropdown() {
        currentScopeOptions.clear();
        List<String> labels = new ArrayList<>();

        int levelWordCount = getLevelWordCount(selectedLevel);
        String allLabel = getString(R.string.quiz_settings_all_lessons_format, selectedLevel, levelWordCount);
        currentScopeOptions.add(new LessonScopeOption(allLabel, null));
        labels.add(allLabel);

        String selectedLabel = allLabel;
        boolean matchedSavedLesson = false;
        List<Lesson> levelLessons = lessonsByLevel.get(selectedLevel);
        if (levelLessons != null) {
            for (Lesson lesson : levelLessons) {
                int count = getLessonWordCount(lesson.getId());
                String label = getString(
                        R.string.quiz_settings_lesson_chip_format,
                        lesson.getSortOrder(),
                        lesson.getName(),
                        count
                );
                currentScopeOptions.add(new LessonScopeOption(label, lesson));
                labels.add(label);
                if (selectedLessonId != null && selectedLessonId == lesson.getId()) {
                    selectedLabel = label;
                    matchedSavedLesson = true;
                }
            }
        }

        if (!matchedSavedLesson) {
            selectedLessonId = null;
        }

        ArrayAdapter<String> adapter = new NonFilteringArrayAdapter(this, labels);
        dropdownLessonScope.setAdapter(adapter);
        dropdownLessonScope.setText(selectedLabel, false);
    }

    private void updateSummary() {
        Lesson selectedLesson = findSelectedLesson();
        int availableCount;
        if (selectedLesson != null) {
            availableCount = getLessonWordCount(selectedLesson.getId());
            tvSummaryScope.setText(getString(
                    R.string.quiz_settings_summary_lesson_format,
                    selectedLesson.getLevel(),
                    selectedLesson.getSortOrder(),
                    selectedLesson.getName()
            ));
        } else {
            availableCount = getLevelWordCount(selectedLevel);
            tvSummaryScope.setText(getString(R.string.quiz_settings_summary_all_format, selectedLevel));
        }

        int actualCount = selectedQuestionCount <= 0
                ? availableCount
                : Math.min(selectedQuestionCount, availableCount);
        tvSummaryCount.setText(getString(
                R.string.quiz_settings_summary_count_format,
                actualCount,
                availableCount
        ));

        boolean enoughWords = availableCount >= MIN_WORDS_FOR_QUIZ;
        tvWarning.setVisibility(enoughWords ? View.GONE : View.VISIBLE);
        btnStartQuiz.setEnabled(enoughWords);
    }

    private Lesson findSelectedLesson() {
        if (selectedLessonId == null) {
            return null;
        }
        List<Lesson> lessons = lessonsByLevel.get(selectedLevel);
        if (lessons == null) {
            return null;
        }
        for (Lesson lesson : lessons) {
            if (lesson.getId() == selectedLessonId) {
                return lesson;
            }
        }
        return null;
    }

    private int getLevelWordCount(String level) {
        Integer count = wordCountByLevel.get(level);
        return count == null ? 0 : count;
    }

    private int getLessonWordCount(int lessonId) {
        Integer count = wordCountByLesson.get(lessonId);
        return count == null ? 0 : count;
    }

    private void startQuizSession() {
        Lesson selectedLesson = findSelectedLesson();
        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, selectedLevel);
        if (selectedLesson != null) {
            intent.putExtra(AppConstants.EXTRA_LESSON, selectedLesson);
        }
        intent.putExtra(AppConstants.EXTRA_QUIZ_QUESTION_COUNT, selectedQuestionCount);
        startActivity(intent);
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

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private static final class LessonScopeOption {
        final String label;
        final Lesson lesson;

        LessonScopeOption(String label, Lesson lesson) {
            this.label = label;
            this.lesson = lesson;
        }
    }

    // Luôn hiển thị đầy đủ danh sách lựa chọn khi mở dropdown, không lọc theo chuỗi đang chọn.
    private static final class NonFilteringArrayAdapter extends ArrayAdapter<String> {
        private final List<String> allItems;
        private final Filter noOpFilter = new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = allItems;
                results.count = allItems.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }
        };

        NonFilteringArrayAdapter(QuizSettingsActivity context, List<String> items) {
            super(context, android.R.layout.simple_list_item_1, items);
            this.allItems = new ArrayList<>(items);
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return noOpFilter;
        }
    }
}
