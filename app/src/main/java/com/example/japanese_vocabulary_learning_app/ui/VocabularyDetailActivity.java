package com.example.japanese_vocabulary_learning_app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.JapaneseTtsHelper;
import com.google.android.material.button.MaterialButton;

import java.io.Serializable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class VocabularyDetailActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private ImageButton btnFavorite;
    private ImageButton btnSpeak;
    private TextView tvLearningStatus;
    private TextView tvJapanese;
    private TextView tvHiragana;
    private TextView tvMeaning;
    private View cardExample;
    private TextView tvExample;
    private TextView tvExampleMeaning;
    private MaterialButton btnLearnFlashcard;

    private DatabaseHelper databaseHelper;
    private JapaneseTtsHelper ttsHelper;
    private Vocabulary vocabulary;
    private boolean isFavorite;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vocabulary_detail);
        vocabulary = readVocabularyExtra();
        if (vocabulary == null) {
            Toast.makeText(this, R.string.vocab_error_missing, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        initViews();
        setupListeners();
        displayData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (vocabulary != null) {
            loadFavoriteState();
        }
    }

    @SuppressWarnings("deprecation")
    private Vocabulary readVocabularyExtra() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return getIntent().getSerializableExtra(AppConstants.EXTRA_VOCABULARY, Vocabulary.class);
        }
        Serializable extra = getIntent().getSerializableExtra(AppConstants.EXTRA_VOCABULARY);
        return extra instanceof Vocabulary ? (Vocabulary) extra : null;
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        ttsHelper = new JapaneseTtsHelper(this, this::showTtsFeedback);
        btnBack = findViewById(R.id.btnBack);
        btnFavorite = findViewById(R.id.btnFavorite);
        btnSpeak = findViewById(R.id.btnSpeak);
        tvLearningStatus = findViewById(R.id.tvLearningStatus);
        tvJapanese = findViewById(R.id.tvJapanese);
        tvHiragana = findViewById(R.id.tvHiragana);
        tvMeaning = findViewById(R.id.tvMeaning);
        cardExample = findViewById(R.id.cardExample);
        tvExample = findViewById(R.id.tvExample);
        tvExampleMeaning = findViewById(R.id.tvExampleMeaning);
        btnLearnFlashcard = findViewById(R.id.btnLearnFlashcard);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(view -> finish());
        btnFavorite.setOnClickListener(view -> toggleFavorite());
        btnSpeak.setOnClickListener(view -> ttsHelper.speak(vocabulary));
        btnLearnFlashcard.setOnClickListener(view -> openFlashcardDeck());
    }

    private void displayData() {
        tvJapanese.setText(vocabulary.getJapanese());
        tvHiragana.setText(vocabulary.getHiragana());
        tvMeaning.setText(vocabulary.getMeaning());
        boolean canSpeak = !JapaneseTtsHelper.resolveSpokenText(vocabulary).isEmpty();
        btnSpeak.setVisibility(canSpeak ? View.VISIBLE : View.GONE);

        String example = vocabulary.getExample();
        String exampleMeaning = vocabulary.getExampleMeaning();
        boolean hasExampleText = example != null && !example.trim().isEmpty();
        boolean hasExampleMeaning = exampleMeaning != null && !exampleMeaning.trim().isEmpty();
        cardExample.setVisibility(hasExampleText || hasExampleMeaning ? View.VISIBLE : View.GONE);
        tvExample.setVisibility(hasExampleText ? View.VISIBLE : View.GONE);
        tvExampleMeaning.setVisibility(hasExampleMeaning ? View.VISIBLE : View.GONE);
        if (hasExampleText) {
            tvExample.setText(example);
        }
        if (hasExampleMeaning) {
            tvExampleMeaning.setText(exampleMeaning);
        }
    }

    private void loadFavoriteState() {
        executor.execute(() -> {
            try {
                boolean favorite = databaseHelper.isFavorite(vocabulary.getId());
                String learningStatus = null;
                for (LearningProgress record : databaseHelper.getLearningProgress()) {
                    if (record.getVocabularyId() == vocabulary.getId()) {
                        learningStatus = record.getStatus();
                        break;
                    }
                }
                String finalStatus = learningStatus;
                runOnUiThread(() -> {
                    updateFavoriteUi(favorite);
                    updateLearningStatusUi(finalStatus);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> Toast.makeText(this, R.string.vocab_error_load, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updateLearningStatusUi(String status) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (AppConstants.STATUS_LEARNED.equals(status)) {
            tvLearningStatus.setText(R.string.vocab_status_learned);
            tvLearningStatus.setTextColor(ContextCompat.getColor(this, R.color.kotoba_success));
        } else if (AppConstants.STATUS_REVIEW.equals(status)) {
            tvLearningStatus.setText(R.string.vocab_status_review);
            tvLearningStatus.setTextColor(ContextCompat.getColor(this, R.color.kotoba_primary_dark));
        } else {
            tvLearningStatus.setText(R.string.vocab_status_new);
            tvLearningStatus.setTextColor(ContextCompat.getColor(this, R.color.kotoba_text_secondary));
        }
    }

    private void toggleFavorite() {
        boolean targetState = !isFavorite;
        executor.execute(() -> {
            try {
                boolean updated = targetState
                        ? databaseHelper.addFavorite(vocabulary.getId())
                        : databaseHelper.removeFavorite(vocabulary.getId());
                if (!updated) {
                    runOnUiThread(() -> Toast.makeText(this, R.string.vocab_error_favorite, Toast.LENGTH_SHORT).show());
                    return;
                }
                boolean actualState = databaseHelper.isFavorite(vocabulary.getId());
                runOnUiThread(() -> updateFavoriteUi(actualState));
            } catch (RuntimeException exception) {
                runOnUiThread(() -> Toast.makeText(this, R.string.vocab_error_favorite, Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void updateFavoriteUi(boolean favorite) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        isFavorite = favorite;
        btnFavorite.setImageResource(favorite
                ? R.drawable.ic_vocab_bookmark_filled
                : R.drawable.ic_vocab_bookmark_outline);
        btnFavorite.setContentDescription(getString(favorite
                ? R.string.vocab_cd_favorite_remove
                : R.string.vocab_cd_favorite_add));
    }

    private void openFlashcardDeck() {
        Intent intent = new Intent();
        intent.setClassName(this, getPackageName() + ".ui.FlashcardDeckActivity");
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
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
        executor.shutdownNow();
    }
}
