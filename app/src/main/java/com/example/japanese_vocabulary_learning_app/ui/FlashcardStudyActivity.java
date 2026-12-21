package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.JapaneseTtsHelper;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FlashcardStudyActivity extends AppCompatActivity {
    public static final int LIMIT_ALL = 0;

    private static final String STATE_DECK_IDS = "state_deck_ids";
    private static final String STATE_CURRENT_INDEX = "state_current_index";
    private static final String STATE_IS_FLIPPED = "state_is_flipped";
    private static final String STATE_IS_COMPLETED = "state_is_completed";
    private static final String STATE_LEARNED_IDS = "state_learned_ids";
    private static final String STATE_REVIEW_IDS = "state_review_ids";
    private static final String STATE_DECK_TITLE = "state_deck_title";
    // Lưu kết quả ghi đang chạy theo token để Activity mới tạo lại nhận đúng kết quả mà không ghi trùng DB.
    private static final ConcurrentHashMap<String, Boolean> PENDING_SAVE_RESULTS = new ConcurrentHashMap<>();

    private View layoutStudy;
    private View layoutEmpty;
    private View layoutCompletion;
    private ImageButton btnClose;
    private TextView tvCounter;
    private ImageButton btnShuffle;
    private LinearProgressIndicator progressDeck;
    private MaterialCardView cardFlashcard;
    private View cardFlashcardContent;
    private View layoutFront;
    private View layoutBack;
    private TextView tvFrontTag;
    private TextView tvFrontMain;
    private ImageButton btnSpeakFront;
    private TextView tvBackTag;
    private TextView tvBackJapanese;
    private TextView tvBackHiragana;
    private ImageButton btnSpeakBack;
    private TextView tvBackMeaning;
    private View dividerExample;
    private TextView tvBackExample;
    private TextView tvBackExampleMeaning;
    private View layoutFrontActions;
    private View layoutBackActions;
    private ImageButton btnPrev;
    private MaterialButton btnFlip;
    private ImageButton btnNext;
    private MaterialButton btnMarkReview;
    private MaterialButton btnMarkLearned;
    private MaterialButton btnEmptyBack;
    private TextView tvCompleteSubtitle;
    private TextView tvLearnedCount;
    private TextView tvReviewCount;
    private MaterialButton btnRetryReview;
    private MaterialButton btnBackHome;

    private DatabaseHelper databaseHelper;
    private JapaneseTtsHelper ttsHelper;
    private boolean isDueMode;
    private boolean isSavingProgress;
    private String selectedLevel;
    private Lesson selectedLesson;
    private boolean shuffleEnabled;
    private int cardLimit;
    private boolean frontMeaning;
    private boolean reviewOnly;
    private String deckTitle;

    private final List<Vocabulary> studyCards = new ArrayList<>();
    private final Set<Integer> learnedIds = new HashSet<>();
    private final Set<Integer> reviewIds = new HashSet<>();
    private int currentIndex;
    private boolean isFlipped;
    private boolean isCompleted;
    private boolean cardsLoaded;
    private String pendingSaveId;
    private int pendingVocabularyId;
    private int pendingCardIndex;
    private String pendingStatus;
    private ArrayList<Integer> restoredDeckIds;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    static void putPendingSaveResultForTest(String token, boolean saved) {
        if (token != null) {
            PENDING_SAVE_RESULTS.put(token, saved);
        }
    }

    static void clearPendingSaveResultsForTest() {
        PENDING_SAVE_RESULTS.clear();
    }

    void setPendingSaveForTest(String saveId, int vocabularyId, int cardIndex, String status) {
        pendingSaveId = saveId;
        pendingVocabularyId = vocabularyId;
        pendingCardIndex = cardIndex;
        pendingStatus = status;
        isSavingProgress = true;
        setMarkingControlsEnabled(false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flashcard_study);
        readIntentExtras();
        restoreState(savedInstanceState);
        initViews();
        setupListeners();
        loadData();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<Integer> deckIds = new ArrayList<>();
        for (Vocabulary word : studyCards) {
            deckIds.add(word.getId());
        }
        outState.putIntegerArrayList(STATE_DECK_IDS, deckIds);
        outState.putInt(STATE_CURRENT_INDEX, currentIndex);
        outState.putBoolean(STATE_IS_FLIPPED, isFlipped);
        outState.putBoolean(STATE_IS_COMPLETED, isCompleted);
        outState.putIntegerArrayList(STATE_LEARNED_IDS, new ArrayList<>(learnedIds));
        outState.putIntegerArrayList(STATE_REVIEW_IDS, new ArrayList<>(reviewIds));
        outState.putString(STATE_DECK_TITLE, deckTitle);
        if (isSavingProgress && pendingSaveId != null) {
            outState.putString(AppConstants.STATE_FLASHCARD_PENDING_SAVE_ID, pendingSaveId);
            outState.putInt(AppConstants.STATE_FLASHCARD_PENDING_VOCAB_ID, pendingVocabularyId);
            outState.putInt(AppConstants.STATE_FLASHCARD_PENDING_CARD_INDEX, pendingCardIndex);
            outState.putString(AppConstants.STATE_FLASHCARD_PENDING_STATUS, pendingStatus);
        }
    }

    private void readIntentExtras() {
        isDueMode = AppConstants.STUDY_MODE_DUE.equals(
                getIntent().getStringExtra(AppConstants.EXTRA_STUDY_MODE)
        );
        selectedLevel = getIntent().getStringExtra(AppConstants.EXTRA_LEVEL);
        selectedLesson = readLessonExtra();
        if ((selectedLevel == null || selectedLevel.trim().isEmpty()) && selectedLesson != null) {
            selectedLevel = selectedLesson.getLevel();
        }
        shuffleEnabled = getIntent().getBooleanExtra(AppConstants.EXTRA_SHUFFLE, true);
        cardLimit = getIntent().getIntExtra(AppConstants.EXTRA_LIMIT, LIMIT_ALL);
        frontMeaning = getIntent().getBooleanExtra(AppConstants.EXTRA_FRONT_MEANING, false);
        reviewOnly = !isDueMode && getIntent().getBooleanExtra(AppConstants.EXTRA_REVIEW_ONLY, false);
        if (isDueMode) {
            deckTitle = getString(R.string.flashcard_due_title);
        } else if (selectedLesson != null) {
            deckTitle = getString(
                    R.string.flashcard_deck_lesson_title_format,
                    selectedLesson.getLevel(),
                    selectedLesson.getSortOrder()
            );
        } else if (selectedLevel != null && !selectedLevel.trim().isEmpty()) {
            deckTitle = selectedLevel;
        } else {
            deckTitle = getString(R.string.flashcard_deck_title);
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

    private void restoreState(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        restoredDeckIds = savedInstanceState.getIntegerArrayList(STATE_DECK_IDS);
        currentIndex = savedInstanceState.getInt(STATE_CURRENT_INDEX, 0);
        isFlipped = savedInstanceState.getBoolean(STATE_IS_FLIPPED, false);
        isCompleted = savedInstanceState.getBoolean(STATE_IS_COMPLETED, false);
        ArrayList<Integer> savedLearned = savedInstanceState.getIntegerArrayList(STATE_LEARNED_IDS);
        if (savedLearned != null) {
            learnedIds.addAll(savedLearned);
        }
        ArrayList<Integer> savedReview = savedInstanceState.getIntegerArrayList(STATE_REVIEW_IDS);
        if (savedReview != null) {
            reviewIds.addAll(savedReview);
        }
        String savedTitle = savedInstanceState.getString(STATE_DECK_TITLE);
        if (savedTitle != null) {
            deckTitle = savedTitle;
        }
        String savedPendingId = savedInstanceState.getString(AppConstants.STATE_FLASHCARD_PENDING_SAVE_ID);
        if (savedPendingId != null && !savedPendingId.trim().isEmpty()) {
            pendingSaveId = savedPendingId;
            pendingVocabularyId = savedInstanceState.getInt(AppConstants.STATE_FLASHCARD_PENDING_VOCAB_ID, -1);
            pendingCardIndex = savedInstanceState.getInt(AppConstants.STATE_FLASHCARD_PENDING_CARD_INDEX, currentIndex);
            pendingStatus = savedInstanceState.getString(AppConstants.STATE_FLASHCARD_PENDING_STATUS);
            isSavingProgress = true;
        }
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        ttsHelper = new JapaneseTtsHelper(this, this::showTtsFeedback);
        layoutStudy = findViewById(R.id.layoutStudy);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutCompletion = findViewById(R.id.layoutCompletion);
        btnClose = findViewById(R.id.btnClose);
        tvCounter = findViewById(R.id.tvCounter);
        btnShuffle = findViewById(R.id.btnShuffle);
        progressDeck = findViewById(R.id.progressDeck);
        cardFlashcard = findViewById(R.id.cardFlashcard);
        cardFlashcardContent = findViewById(R.id.cardFlashcardContent);
        layoutFront = findViewById(R.id.layoutFront);
        layoutBack = findViewById(R.id.layoutBack);
        tvFrontTag = findViewById(R.id.tvFrontTag);
        tvFrontMain = findViewById(R.id.tvFrontMain);
        btnSpeakFront = findViewById(R.id.btnSpeakFront);
        tvBackTag = findViewById(R.id.tvBackTag);
        tvBackJapanese = findViewById(R.id.tvBackJapanese);
        tvBackHiragana = findViewById(R.id.tvBackHiragana);
        btnSpeakBack = findViewById(R.id.btnSpeakBack);
        tvBackMeaning = findViewById(R.id.tvBackMeaning);
        dividerExample = findViewById(R.id.dividerExample);
        tvBackExample = findViewById(R.id.tvBackExample);
        tvBackExampleMeaning = findViewById(R.id.tvBackExampleMeaning);
        layoutFrontActions = findViewById(R.id.layoutFrontActions);
        layoutBackActions = findViewById(R.id.layoutBackActions);
        btnPrev = findViewById(R.id.btnPrev);
        btnFlip = findViewById(R.id.btnFlip);
        btnNext = findViewById(R.id.btnNext);
        btnMarkReview = findViewById(R.id.btnMarkReview);
        btnMarkLearned = findViewById(R.id.btnMarkLearned);
        btnEmptyBack = findViewById(R.id.btnEmptyBack);
        tvCompleteSubtitle = findViewById(R.id.tvCompleteSubtitle);
        tvLearnedCount = findViewById(R.id.tvLearnedCount);
        tvReviewCount = findViewById(R.id.tvReviewCount);
        btnRetryReview = findViewById(R.id.btnRetryReview);
        btnBackHome = findViewById(R.id.btnBackHome);
    }

    private void setupListeners() {
        btnClose.setOnClickListener(view -> {
            if (!isSavingProgress) {
                finish();
            }
        });
        btnEmptyBack.setOnClickListener(view -> finish());
        cardFlashcard.setOnClickListener(view -> toggleFlip());
        cardFlashcardContent.setOnClickListener(view -> toggleFlip());
        btnFlip.setOnClickListener(view -> toggleFlip());
        btnSpeakFront.setOnClickListener(view -> speakCurrentCard());
        btnSpeakBack.setOnClickListener(view -> speakCurrentCard());
        btnPrev.setOnClickListener(view -> moveCard(-1));
        btnNext.setOnClickListener(view -> moveCard(1));
        btnShuffle.setOnClickListener(view -> shuffleRemainingCards());
        btnMarkReview.setOnClickListener(view -> markCurrentCard(AppConstants.STATUS_REVIEW));
        btnMarkLearned.setOnClickListener(view -> markCurrentCard(AppConstants.STATUS_LEARNED));
        btnRetryReview.setOnClickListener(view -> restartReviewCards());
        btnBackHome.setOnClickListener(view -> navigateHome());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isSavingProgress) {
                    finish();
                }
            }
        });
    }

    private void loadData() {
        executor.execute(() -> {
            try {
                List<Vocabulary> loadedCards = restoredDeckIds != null
                        ? loadCardsByIds(restoredDeckIds)
                        : buildNewDeck();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    studyCards.clear();
                    studyCards.addAll(loadedCards);
                    if (currentIndex >= studyCards.size()) {
                        currentIndex = Math.max(0, studyCards.size() - 1);
                    }
                    cardsLoaded = true;
                    displayData();
                    if (isSavingProgress && pendingSaveId != null) {
                        setMarkingControlsEnabled(false);
                        String expectedSaveId = pendingSaveId;
                        // Xếp rào sau thao tác ghi trước đó trên cùng single-thread writer để không ghi trùng DB.
                        DatabaseHelper.getWriteExecutor().execute(
                                () -> runOnUiThread(() -> applyPendingSaveIfReady(expectedSaveId, true))
                        );
                    }
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (isSavingProgress) {
                        clearPendingSaveState();
                        setMarkingControlsEnabled(true);
                    }
                    studyCards.clear();
                    displayData();
                    Toast.makeText(this, R.string.flashcard_error_load, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private List<Vocabulary> loadCardsByIds(List<Integer> ids) {
        List<Vocabulary> result = new ArrayList<>();
        for (Integer id : ids) {
            Vocabulary word = databaseHelper.getVocabularyById(id);
            if (word != null) {
                result.add(word);
            }
        }
        return result;
    }

    private List<Vocabulary> buildNewDeck() {
        List<Vocabulary> filtered = new ArrayList<>();
        if (isDueMode) {
            filtered.addAll(databaseHelper.getDueVocabulary(StudyDate.today()));
        } else {
            List<Vocabulary> source = selectedLesson != null
                    ? databaseHelper.getVocabularyByLesson(selectedLesson.getId())
                    : databaseHelper.getVocabularyByLevel(selectedLevel);
            if (reviewOnly) {
                Map<Integer, String> statusMap = new HashMap<>();
                for (LearningProgress record : databaseHelper.getLearningProgress()) {
                    statusMap.put(record.getVocabularyId(), record.getStatus());
                }
                for (Vocabulary word : source) {
                    String status = statusMap.get(word.getId());
                    if (!AppConstants.STATUS_LEARNED.equals(status)) {
                        filtered.add(word);
                    }
                }
            } else {
                filtered.addAll(source);
            }
        }
        if (shuffleEnabled && filtered.size() > 1) {
            Collections.shuffle(filtered);
        }
        if (cardLimit > 0 && filtered.size() > cardLimit) {
            return new ArrayList<>(filtered.subList(0, cardLimit));
        }
        return filtered;
    }

    private void displayData() {
        if (studyCards.isEmpty()) {
            layoutStudy.setVisibility(View.GONE);
            layoutCompletion.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
            return;
        }
        if (isCompleted) {
            showCompletion();
            return;
        }
        layoutEmpty.setVisibility(View.GONE);
        layoutCompletion.setVisibility(View.GONE);
        layoutStudy.setVisibility(View.VISIBLE);

        int total = studyCards.size();
        Vocabulary current = studyCards.get(currentIndex);
        tvCounter.setText(getString(R.string.flashcard_study_counter_format, currentIndex + 1, total));
        progressDeck.setMax(total);
        progressDeck.setProgressCompat(currentIndex + 1, true);

        tvFrontTag.setText(frontMeaning
                ? R.string.flashcard_study_tag_meaning
                : R.string.flashcard_study_tag_kanji);
        tvFrontMain.setText(frontMeaning ? current.getMeaning() : current.getJapanese());

        tvBackTag.setText(frontMeaning
                ? R.string.flashcard_study_tag_japanese
                : R.string.flashcard_study_tag_meaning);
        tvBackJapanese.setText(current.getJapanese());
        tvBackHiragana.setText(current.getHiragana());
        tvBackMeaning.setText(current.getMeaning());

        String example = current.getExample();
        String exampleMeaning = current.getExampleMeaning();
        boolean hasExample = example != null && !example.trim().isEmpty();
        boolean hasExampleMeaning = exampleMeaning != null && !exampleMeaning.trim().isEmpty();
        dividerExample.setVisibility(hasExample || hasExampleMeaning ? View.VISIBLE : View.GONE);
        tvBackExample.setVisibility(hasExample ? View.VISIBLE : View.GONE);
        tvBackExampleMeaning.setVisibility(hasExampleMeaning ? View.VISIBLE : View.GONE);
        if (hasExample) {
            tvBackExample.setText(example);
        }
        if (hasExampleMeaning) {
            tvBackExampleMeaning.setText(exampleMeaning);
        }

        layoutFront.setVisibility(isFlipped ? View.GONE : View.VISIBLE);
        layoutBack.setVisibility(isFlipped ? View.VISIBLE : View.GONE);
        layoutFrontActions.setVisibility(isFlipped ? View.GONE : View.VISIBLE);
        layoutBackActions.setVisibility(isFlipped ? View.VISIBLE : View.GONE);
        boolean canSpeak = !JapaneseTtsHelper.resolveSpokenText(current).isEmpty();
        btnSpeakFront.setVisibility(!frontMeaning && canSpeak ? View.VISIBLE : View.GONE);
        btnSpeakBack.setVisibility(canSpeak ? View.VISIBLE : View.GONE);

        syncNavigationButtons(total);
    }

    private void syncNavigationButtons(int total) {
        boolean canPrev = !isSavingProgress && currentIndex > 0;
        boolean canNext = !isSavingProgress && currentIndex < total - 1;
        boolean canShuffle = !isSavingProgress && total > 1;
        btnPrev.setEnabled(canPrev);
        btnPrev.setAlpha(canPrev ? 1f : 0.35f);
        btnNext.setEnabled(canNext);
        btnNext.setAlpha(canNext ? 1f : 0.35f);
        btnShuffle.setEnabled(canShuffle);
        btnShuffle.setAlpha(canShuffle ? 1f : 0.35f);
    }

    private void showCompletion() {
        layoutEmpty.setVisibility(View.GONE);
        layoutStudy.setVisibility(View.GONE);
        layoutCompletion.setVisibility(View.VISIBLE);
        int evaluatedCount = learnedIds.size() + reviewIds.size();
        tvCompleteSubtitle.setText(getString(
                R.string.flashcard_complete_subtitle_format,
                evaluatedCount,
                deckTitle
        ));
        tvLearnedCount.setText(String.valueOf(learnedIds.size()));
        tvReviewCount.setText(String.valueOf(reviewIds.size()));
        btnRetryReview.setVisibility(reviewIds.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void toggleFlip() {
        if (studyCards.isEmpty() || isCompleted || isSavingProgress) {
            return;
        }
        ttsHelper.stop();
        isFlipped = !isFlipped;
        displayData();
    }

    private void moveCard(int delta) {
        if (isSavingProgress) {
            return;
        }
        int nextIndex = currentIndex + delta;
        if (nextIndex < 0 || nextIndex >= studyCards.size()) {
            return;
        }
        ttsHelper.stop();
        currentIndex = nextIndex;
        isFlipped = false;
        displayData();
    }

    private void shuffleRemainingCards() {
        if (studyCards.size() <= 1 || isCompleted || isSavingProgress) {
            return;
        }
        ttsHelper.stop();
        Collections.shuffle(studyCards);
        currentIndex = 0;
        isFlipped = false;
        displayData();
    }

    private void markCurrentCard(String status) {
        if (studyCards.isEmpty() || isCompleted || isSavingProgress) {
            return;
        }
        ttsHelper.stop();
        Vocabulary current = studyCards.get(currentIndex);
        int vocabularyId = current.getId();
        int cardIndex = currentIndex;
        String saveId = UUID.randomUUID().toString();
        pendingSaveId = saveId;
        pendingVocabularyId = vocabularyId;
        pendingCardIndex = cardIndex;
        pendingStatus = status;
        isSavingProgress = true;
        setMarkingControlsEnabled(false);

        DatabaseHelper.getWriteExecutor().execute(() -> {
            boolean saved = false;
            try {
                saved = databaseHelper.saveLearningProgress(vocabularyId, status);
            } catch (RuntimeException ignored) {
            }
            PENDING_SAVE_RESULTS.put(saveId, saved);
            runOnUiThread(() -> applyPendingSaveIfReady(saveId, false));
        });
    }

    private void applyPendingSaveIfReady(String saveId, boolean clearIfMissing) {
        if (isFinishing() || isDestroyed() || !cardsLoaded || saveId == null || !saveId.equals(pendingSaveId)) {
            return;
        }
        Boolean saved = PENDING_SAVE_RESULTS.remove(saveId);
        if (saved == null) {
            if (!clearIfMissing) {
                return;
            }
            // Sau khi rào ghi đã chạy xong mà vẫn mất kết quả (ví dụ tiến trình bị hủy), mở khóa lại mà không ghi trùng hay giả lập thành công.
            clearPendingSaveState();
            setMarkingControlsEnabled(true);
            displayData();
            return;
        }
        int vocabularyId = pendingVocabularyId;
        int cardIndex = pendingCardIndex;
        String status = pendingStatus;
        clearPendingSaveState();
        setMarkingControlsEnabled(true);

        if (!saved) {
            syncNavigationButtons(studyCards.size());
            Toast.makeText(this, R.string.flashcard_error_save, Toast.LENGTH_SHORT).show();
            return;
        }
        if (AppConstants.STATUS_LEARNED.equals(status)) {
            learnedIds.add(vocabularyId);
            reviewIds.remove(vocabularyId);
        } else {
            reviewIds.add(vocabularyId);
            learnedIds.remove(vocabularyId);
        }
        if (cardIndex >= studyCards.size() - 1) {
            isCompleted = true;
        } else {
            currentIndex = cardIndex + 1;
            isFlipped = false;
        }
        displayData();
    }

    private void clearPendingSaveState() {
        pendingSaveId = null;
        pendingVocabularyId = -1;
        pendingCardIndex = 0;
        pendingStatus = null;
        isSavingProgress = false;
    }

    private void setMarkingControlsEnabled(boolean enabled) {
        btnMarkLearned.setEnabled(enabled);
        btnMarkReview.setEnabled(enabled);
        cardFlashcard.setEnabled(enabled);
        cardFlashcardContent.setEnabled(enabled);
        btnClose.setEnabled(enabled);
        btnClose.setAlpha(enabled ? 1f : 0.4f);
        if (!enabled) {
            btnPrev.setEnabled(false);
            btnNext.setEnabled(false);
            btnShuffle.setEnabled(false);
        }
    }

    private void restartReviewCards() {
        ttsHelper.stop();
        List<Vocabulary> reviewCards = new ArrayList<>();
        for (Vocabulary word : studyCards) {
            if (reviewIds.contains(word.getId())) {
                reviewCards.add(word);
            }
        }
        if (reviewCards.isEmpty()) {
            return;
        }
        studyCards.clear();
        studyCards.addAll(reviewCards);
        learnedIds.clear();
        reviewIds.clear();
        currentIndex = 0;
        isFlipped = false;
        isCompleted = false;
        displayData();
    }

    private void navigateHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void speakCurrentCard() {
        if (studyCards.isEmpty() || isCompleted) {
            return;
        }
        if (!isFlipped && frontMeaning) {
            return;
        }
        ttsHelper.speak(studyCards.get(currentIndex));
    }

    private void showTtsFeedback(int messageResId) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        Toast.makeText(this, messageResId, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (ttsHelper != null) {
            ttsHelper.stop();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (ttsHelper != null) {
            ttsHelper.stop();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ttsHelper != null) {
            ttsHelper.release();
        }
        executor.shutdown();
    }
}
