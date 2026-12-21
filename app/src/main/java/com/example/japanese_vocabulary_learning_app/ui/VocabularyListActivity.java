package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.VocabularyAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class VocabularyListActivity extends AppCompatActivity {

    private static final int CHIP_ID_ALL = 0;
    private static final String STATE_SELECTED_LESSON_ID = "state_selected_lesson_id";

    private ImageButton btnBack;
    private TextView tvTitle;
    private TextInputEditText etSearch;
    private ChipGroup chipGroupLessons;
    private RecyclerView rvVocabulary;
    private TextView tvEmptyVocabulary;
    private VocabularyAdapter adapter;
    private DatabaseHelper databaseHelper;

    private String selectedLevel;
    private Integer selectedLessonId;
    private String currentQuery = "";
    private final List<Lesson> availableLessons = new ArrayList<>();
    private final Set<Integer> favoriteIds = new HashSet<>();
    private final Map<Integer, String> progressStatuses = new HashMap<>();
    private final AtomicInteger searchToken = new AtomicInteger(0);
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean hasLoadedOnce;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vocabulary_list);
        readIntentExtras();
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_SELECTED_LESSON_ID)) {
            int savedLessonId = savedInstanceState.getInt(STATE_SELECTED_LESSON_ID, CHIP_ID_ALL);
            selectedLessonId = savedLessonId == CHIP_ID_ALL ? null : savedLessonId;
        }
        initViews();
        setupListeners();
        loadInitialData();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_LESSON_ID, selectedLessonId == null ? CHIP_ID_ALL : selectedLessonId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasLoadedOnce) {
            refreshFavorites();
        }
    }

    private void readIntentExtras() {
        selectedLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        Lesson lesson = readLessonExtra();
        if (lesson != null) {
            selectedLessonId = lesson.getId();
            if (selectedLevel == null || selectedLevel.trim().isEmpty()) {
                selectedLevel = lesson.getLevel();
            }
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
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        etSearch = findViewById(R.id.etSearch);
        chipGroupLessons = findViewById(R.id.chipGroupLessons);
        rvVocabulary = findViewById(R.id.rvVocabulary);
        tvEmptyVocabulary = findViewById(R.id.tvEmptyVocabulary);

        adapter = new VocabularyAdapter(new VocabularyAdapter.OnVocabularyActionListener() {
            @Override
            public void onVocabularyClick(Vocabulary vocabulary) {
                openVocabularyDetail(vocabulary);
            }

            @Override
            public void onFavoriteToggle(Vocabulary vocabulary, boolean currentlyFavorite) {
                toggleFavorite(vocabulary, currentlyFavorite);
            }
        });
        rvVocabulary.setLayoutManager(new LinearLayoutManager(this));
        rvVocabulary.setAdapter(adapter);
        updateHeaderTitle();
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                currentQuery = editable == null ? "" : editable.toString();
                loadVocabulary();
            }
        });
    }

    private void loadInitialData() {
        executor.execute(() -> {
            try {
                List<Lesson> lessons = databaseHelper.getLessonsByLevel(selectedLevel);
                Set<Integer> favorites = fetchFavoriteIds();
                Map<Integer, String> statuses = fetchProgressStatuses();
                List<Vocabulary> words = databaseHelper.searchVocabulary(currentQuery, selectedLevel, selectedLessonId);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    hasLoadedOnce = true;
                    availableLessons.clear();
                    availableLessons.addAll(lessons);
                    favoriteIds.clear();
                    favoriteIds.addAll(favorites);
                    progressStatuses.clear();
                    progressStatuses.putAll(statuses);
                    renderLessonChips();
                    updateHeaderTitle();
                    displayVocabulary(words);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    displayVocabulary(new ArrayList<>());
                    Toast.makeText(this, R.string.vocab_error_load, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void renderLessonChips() {
        chipGroupLessons.setOnCheckedStateChangeListener(null);
        chipGroupLessons.removeAllViews();

        Chip allChip = buildFilterChip(getString(R.string.vocab_filter_all), CHIP_ID_ALL);
        chipGroupLessons.addView(allChip);

        int checkedId = allChip.getId();
        for (Lesson lesson : availableLessons) {
            String label = selectedLevel == null
                    ? getString(R.string.vocab_list_title_lesson_format, lesson.getLevel(), lesson.getSortOrder())
                    : getString(R.string.vocab_lesson_number_format, lesson.getSortOrder());
            Chip lessonChip = buildFilterChip(label, lesson.getId());
            chipGroupLessons.addView(lessonChip);
            if (selectedLessonId != null && selectedLessonId == lesson.getId()) {
                checkedId = lessonChip.getId();
            }
        }
        chipGroupLessons.check(checkedId);
        chipGroupLessons.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            View checkedView = group.findViewById(checkedIds.get(0));
            if (checkedView == null || !(checkedView.getTag() instanceof Integer)) {
                return;
            }
            int lessonIdTag = (Integer) checkedView.getTag();
            selectedLessonId = lessonIdTag == CHIP_ID_ALL ? null : lessonIdTag;
            updateHeaderTitle();
            loadVocabulary();
        });
    }

    private Chip buildFilterChip(String label, int lessonIdTag) {
        Chip chip = new Chip(this);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(lessonIdTag);
        chip.setCheckable(true);
        chip.setClickable(true);
        chip.setEnsureMinTouchTargetSize(true);
        return chip;
    }

    private void loadVocabulary() {
        int token = searchToken.incrementAndGet();
        String keyword = currentQuery;
        String level = selectedLevel;
        Integer lessonId = selectedLessonId;
        executor.execute(() -> {
            try {
                List<Vocabulary> words = databaseHelper.searchVocabulary(keyword, level, lessonId);
                runOnUiThread(() -> {
                    if (token != searchToken.get()) {
                        return;
                    }
                    displayVocabulary(words);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (token != searchToken.get()) {
                        return;
                    }
                    displayVocabulary(new ArrayList<>());
                    Toast.makeText(this, R.string.vocab_error_load, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void refreshFavorites() {
        executor.execute(() -> {
            try {
                Set<Integer> favorites = fetchFavoriteIds();
                Map<Integer, String> statuses = fetchProgressStatuses();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    favoriteIds.clear();
                    favoriteIds.addAll(favorites);
                    progressStatuses.clear();
                    progressStatuses.putAll(statuses);
                    adapter.updateState(favoriteIds, progressStatuses);
                });
            } catch (RuntimeException ignored) {
            }
        });
    }

    private void toggleFavorite(Vocabulary vocabulary, boolean currentlyFavorite) {
        executor.execute(() -> {
            try {
                boolean updated = currentlyFavorite
                        ? databaseHelper.removeFavorite(vocabulary.getId())
                        : databaseHelper.addFavorite(vocabulary.getId());
                if (!updated) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.vocab_error_favorite, Toast.LENGTH_SHORT).show());
                    return;
                }
                Set<Integer> favorites = fetchFavoriteIds();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    favoriteIds.clear();
                    favoriteIds.addAll(favorites);
                    adapter.updateState(favoriteIds, progressStatuses);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> Toast.makeText(this, R.string.vocab_error_favorite, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private Set<Integer> fetchFavoriteIds() {
        Set<Integer> ids = new HashSet<>();
        for (Vocabulary word : databaseHelper.getFavorites()) {
            ids.add(word.getId());
        }
        return ids;
    }

    private Map<Integer, String> fetchProgressStatuses() {
        Map<Integer, String> statuses = new HashMap<>();
        for (LearningProgress record : databaseHelper.getLearningProgress()) {
            statuses.put(record.getVocabularyId(), record.getStatus());
        }
        return statuses;
    }

    private void displayVocabulary(List<Vocabulary> words) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        adapter.submitData(words, favoriteIds, progressStatuses);
        boolean isEmpty = words.isEmpty();
        rvVocabulary.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmptyVocabulary.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private void updateHeaderTitle() {
        if (selectedLessonId != null) {
            for (Lesson lesson : availableLessons) {
                if (lesson.getId() == selectedLessonId) {
                    tvTitle.setText(getString(
                            R.string.vocab_list_title_lesson_format,
                            lesson.getLevel(),
                            lesson.getSortOrder()
                    ));
                    return;
                }
            }
        }
        if (selectedLevel != null && !selectedLevel.trim().isEmpty()) {
            tvTitle.setText(getString(R.string.vocab_list_title_level_format, selectedLevel));
        } else {
            tvTitle.setText(R.string.vocab_list_title_default);
        }
    }

    private void openVocabularyDetail(Vocabulary vocabulary) {
        Intent intent = new Intent(this, VocabularyDetailActivity.class);
        intent.putExtra(AppConstants.EXTRA_VOCABULARY, vocabulary);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
