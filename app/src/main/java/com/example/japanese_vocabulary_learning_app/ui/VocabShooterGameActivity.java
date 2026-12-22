package com.example.japanese_vocabulary_learning_app.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.VocabShooterDifficulty;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.ui.view.VocabShooterCanvasView;
import com.example.japanese_vocabulary_learning_app.util.QuizMeaningFormatter;
import com.example.japanese_vocabulary_learning_app.util.VocabShooterEngine;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn hình trò chơi bắn từ tiếng Nhật: 4 đáp án, hàng đợi 2 từ tiếng Việt, 3 mạng,
// và đồng hồ đếm ngược cho từng câu theo mức Dễ (10s) / Trung bình (7s) / Khó (4s).
public class VocabShooterGameActivity extends AppCompatActivity {
    private static final long NEXT_ROUND_DELAY_MS = 350L;

    private TextView tvTimer;
    private TextView tvScore;
    private TextView tvFeedback;
    private View layoutHearts;
    private ImageView[] heartViews;

    private VocabShooterCanvasView gameCanvas;
    private View overlayStart;
    private View overlayGameOver;
    private View overlayStatus;
    private View progressLoading;
    private TextView tvStatusMessage;
    private MaterialButton btnRetryLoad;

    private MaterialButton btnDiffEasy;
    private MaterialButton btnDiffMedium;
    private MaterialButton btnDiffHard;
    private MaterialButton btnStartGame;

    private TextView tvFinalScore;
    private TextView tvFinalCorrect;
    private TextView tvFinalDetail;
    private MaterialButton btnPlayAgain;
    private MaterialButton btnBackHome;

    private View btnMoveLeft;
    private View btnMoveRight;
    private MaterialButton btnFire;
    private TextView tvQueueCurrent;
    private TextView tvQueueNext;

    private DatabaseHelper databaseHelper;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<Vocabulary> allVocabulary = new ArrayList<>();

    private VocabShooterDifficulty selectedDifficulty = VocabShooterDifficulty.EASY;
    private VocabShooterEngine gameEngine;
    private CountDownTimer questionTimer;
    private long remainingMillis;
    private boolean isPlaying;
    private boolean isPausedDuringPlay;

    private final Runnable loadNextRoundRunnable = () -> {
        if (!isPlaying || gameEngine == null || gameEngine.isGameOver()) {
            return;
        }
        gameCanvas.setRound(gameEngine.getCurrentRound());
        updateQueue();
        startQuestionTimer(gameEngine.getCurrentQuestionSeconds() * 1000L);
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vocab_shooter_game);
        initViews();
        setupListeners();
        selectDifficulty(VocabShooterDifficulty.EASY);
        loadVocabulary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isPlaying && isPausedDuringPlay) {
            isPausedDuringPlay = false;
            gameCanvas.setGameplayActive(true);
            startQuestionTimer(remainingMillis);
        }
    }

    @Override
    protected void onPause() {
        if (isPlaying) {
            isPausedDuringPlay = true;
            cancelQuestionTimer();
            gameCanvas.setGameplayActive(false);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        cancelQuestionTimer();
        mainHandler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
        super.onDestroy();
    }

    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);

        tvTimer = findViewById(R.id.tvTimer);
        tvScore = findViewById(R.id.tvScore);
        tvFeedback = findViewById(R.id.tvFeedback);
        layoutHearts = findViewById(R.id.layoutHearts);
        heartViews = new ImageView[]{
                findViewById(R.id.ivHeart1),
                findViewById(R.id.ivHeart2),
                findViewById(R.id.ivHeart3)
        };

        gameCanvas = findViewById(R.id.gameCanvas);
        overlayStart = findViewById(R.id.overlayStart);
        overlayGameOver = findViewById(R.id.overlayGameOver);
        overlayStatus = findViewById(R.id.overlayStatus);
        progressLoading = findViewById(R.id.progressLoading);
        tvStatusMessage = findViewById(R.id.tvStatusMessage);
        btnRetryLoad = findViewById(R.id.btnRetryLoad);

        btnDiffEasy = findViewById(R.id.btnDiffEasy);
        btnDiffMedium = findViewById(R.id.btnDiffMedium);
        btnDiffHard = findViewById(R.id.btnDiffHard);
        btnStartGame = findViewById(R.id.btnStartGame);

        tvFinalScore = findViewById(R.id.tvFinalScore);
        tvFinalCorrect = findViewById(R.id.tvFinalCorrect);
        tvFinalDetail = findViewById(R.id.tvFinalDetail);
        btnPlayAgain = findViewById(R.id.btnPlayAgain);
        btnBackHome = findViewById(R.id.btnBackHome);

        btnMoveLeft = findViewById(R.id.btnMoveLeft);
        btnMoveRight = findViewById(R.id.btnMoveRight);
        btnFire = findViewById(R.id.btnFire);
        tvQueueCurrent = findViewById(R.id.tvQueueCurrent);
        tvQueueNext = findViewById(R.id.tvQueueNext);

        setControlsEnabled(false);
    }

    private void setupListeners() {
        findViewById(R.id.btnBack).setOnClickListener(view -> confirmExitIfPlaying());
        btnBackHome.setOnClickListener(view -> finish());
        btnRetryLoad.setOnClickListener(view -> loadVocabulary());

        btnDiffEasy.setOnClickListener(view -> selectDifficulty(VocabShooterDifficulty.EASY));
        btnDiffMedium.setOnClickListener(view -> selectDifficulty(VocabShooterDifficulty.MEDIUM));
        btnDiffHard.setOnClickListener(view -> selectDifficulty(VocabShooterDifficulty.HARD));

        btnStartGame.setOnClickListener(view -> startGame());
        btnPlayAgain.setOnClickListener(view -> showStartOverlay());

        btnMoveLeft.setOnClickListener(view -> gameCanvas.moveLeft());
        btnMoveRight.setOnClickListener(view -> gameCanvas.moveRight());
        btnFire.setOnClickListener(view -> gameCanvas.fireBeam());
        gameCanvas.setOnTargetHitListener(this::onTargetHit);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                confirmExitIfPlaying();
            }
        });
    }

    private void loadVocabulary() {
        showStatus(true, getString(R.string.game_loading), false);
        executor.execute(() -> {
            try {
                List<Vocabulary> loaded = databaseHelper.getVocabularyByLevel(null);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    allVocabulary.clear();
                    allVocabulary.addAll(loaded);

                    VocabShooterEngine testEngine = new VocabShooterEngine(
                            allVocabulary, selectedDifficulty, new Random());
                    if (!testEngine.isPlayable()) {
                        showStatus(false, getString(R.string.game_error_not_enough_words), false);
                        return;
                    }
                    showStartOverlay();
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        showStatus(false, getString(R.string.game_error_load), true);
                    }
                });
            }
        });
    }

    private void selectDifficulty(VocabShooterDifficulty difficulty) {
        selectedDifficulty = difficulty;
        styleDifficultyButton(btnDiffEasy, difficulty == VocabShooterDifficulty.EASY);
        styleDifficultyButton(btnDiffMedium, difficulty == VocabShooterDifficulty.MEDIUM);
        styleDifficultyButton(btnDiffHard, difficulty == VocabShooterDifficulty.HARD);
        if (!isPlaying) {
            updateTimerDisplay(difficulty.getInitialSeconds());
        }
    }

    private void styleDifficultyButton(MaterialButton button, boolean selected) {
        int bgColor = ContextCompat.getColor(this,
                selected ? R.color.kotoba_primary_dark : R.color.kotoba_surface);
        int textColor = ContextCompat.getColor(this,
                selected ? R.color.kotoba_on_primary : R.color.kotoba_primary_dark);
        button.setBackgroundTintList(ColorStateList.valueOf(bgColor));
        button.setTextColor(textColor);
    }

    private void showStartOverlay() {
        isPlaying = false;
        cancelQuestionTimer();
        mainHandler.removeCallbacks(loadNextRoundRunnable);
        gameCanvas.setGameplayActive(false);
        setControlsEnabled(false);

        overlayStatus.setVisibility(View.GONE);
        overlayGameOver.setVisibility(View.GONE);
        overlayStart.setVisibility(View.VISIBLE);
        tvFeedback.setVisibility(View.INVISIBLE);

        updateTimerDisplay(selectedDifficulty.getInitialSeconds());
        tvScore.setText(getString(R.string.game_score_format, 0));
        updateHearts(VocabShooterEngine.MAX_LIVES);
        tvQueueCurrent.setText(R.string.game_queue_placeholder);
        tvQueueNext.setText(R.string.game_queue_placeholder);
    }

    private void startGame() {
        gameEngine = new VocabShooterEngine(allVocabulary, selectedDifficulty, new Random());
        if (!gameEngine.isPlayable()) {
            showStatus(false, getString(R.string.game_error_not_enough_words), false);
            return;
        }

        isPlaying = true;
        isPausedDuringPlay = false;
        overlayStart.setVisibility(View.GONE);
        overlayGameOver.setVisibility(View.GONE);
        overlayStatus.setVisibility(View.GONE);
        tvFeedback.setVisibility(View.INVISIBLE);

        gameCanvas.setRound(gameEngine.getCurrentRound());
        gameCanvas.setGameplayActive(true);
        setControlsEnabled(true);

        tvScore.setText(getString(R.string.game_score_format, 0));
        updateHearts(gameEngine.getLives());
        updateQueue();
        startQuestionTimer(gameEngine.getCurrentQuestionSeconds() * 1000L);
    }

    private void onTargetHit(int optionIndex) {
        if (!isPlaying || gameEngine == null || gameEngine.isGameOver()) {
            return;
        }
        int previousSeconds = gameEngine.getCurrentQuestionSeconds();
        VocabShooterEngine.ShotResult result = gameEngine.submitAnswer(optionIndex);
        if (result.ignored) {
            return;
        }

        tvScore.setText(getString(R.string.game_score_format, gameEngine.getScore()));
        updateHearts(result.remainingLives);

        if (result.correct) {
            cancelQuestionTimer();
            gameCanvas.markCorrect(optionIndex);

            int newSeconds = gameEngine.getCurrentQuestionSeconds();
            if (newSeconds < previousSeconds) {
                showFeedback(getString(R.string.game_feedback_speed_up,
                        gameEngine.getCorrectCount(), newSeconds), true);
            } else {
                String jp = VocabShooterEngine.displayJapanese(result.targetWord);
                String meaning = QuizMeaningFormatter.formatForDisplay(result.targetWord.getMeaning());
                showFeedback(getString(R.string.game_feedback_correct,
                        jp, meaning, VocabShooterEngine.POINTS_PER_CORRECT), true);
            }

            mainHandler.removeCallbacks(loadNextRoundRunnable);
            mainHandler.postDelayed(loadNextRoundRunnable, NEXT_ROUND_DELAY_MS);
        } else {
            gameCanvas.markWrong(optionIndex);
            String jp = VocabShooterEngine.displayJapanese(result.hitWord);
            String meaning = QuizMeaningFormatter.formatForDisplay(result.hitWord.getMeaning());
            showFeedback(getString(R.string.game_feedback_wrong, jp, meaning), false);

            if (result.gameOver) {
                showGameOver();
            }
        }
    }

    private void onQuestionTimeOut() {
        if (!isPlaying || gameEngine == null || gameEngine.isGameOver()) {
            return;
        }
        VocabShooterEngine.TimeoutResult result = gameEngine.handleTimeOut();
        updateHearts(result.remainingLives);

        String missedJp = VocabShooterEngine.displayJapanese(result.missedWord);
        showFeedback(getString(R.string.game_feedback_timeout, missedJp), false);

        if (result.gameOver) {
            showGameOver();
        } else {
            gameCanvas.setRound(gameEngine.getCurrentRound());
            updateQueue();
            startQuestionTimer(gameEngine.getCurrentQuestionSeconds() * 1000L);
        }
    }

    private void startQuestionTimer(long durationMillis) {
        cancelQuestionTimer();
        remainingMillis = durationMillis;
        updateTimerDisplay((int) Math.ceil(durationMillis / 1000.0));

        questionTimer = new CountDownTimer(durationMillis, 200L) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                updateTimerDisplay((int) Math.ceil(millisUntilFinished / 1000.0));
            }

            @Override
            public void onFinish() {
                remainingMillis = 0L;
                updateTimerDisplay(0);
                onQuestionTimeOut();
            }
        };
        questionTimer.start();
    }

    private void cancelQuestionTimer() {
        if (questionTimer != null) {
            questionTimer.cancel();
            questionTimer = null;
        }
    }

    private void showGameOver() {
        isPlaying = false;
        isPausedDuringPlay = false;
        cancelQuestionTimer();
        mainHandler.removeCallbacks(loadNextRoundRunnable);
        gameCanvas.setGameplayActive(false);
        setControlsEnabled(false);

        int score = gameEngine == null ? 0 : gameEngine.getScore();
        int correct = gameEngine == null ? 0 : gameEngine.getCorrectCount();
        int finalSeconds = gameEngine == null
                ? selectedDifficulty.getInitialSeconds()
                : gameEngine.getCurrentQuestionSeconds();

        tvFinalScore.setText(String.valueOf(score));
        tvFinalCorrect.setText(String.valueOf(correct));
        tvFinalDetail.setText(getString(
                R.string.game_summary_detail,
                getDifficultyShortLabel(selectedDifficulty),
                finalSeconds));
        overlayGameOver.setVisibility(View.VISIBLE);
    }

    private void showStatus(boolean loading, String message, boolean showRetry) {
        overlayStart.setVisibility(View.GONE);
        overlayGameOver.setVisibility(View.GONE);
        overlayStatus.setVisibility(View.VISIBLE);
        progressLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        tvStatusMessage.setText(message);
        btnRetryLoad.setVisibility(showRetry ? View.VISIBLE : View.GONE);
    }

    private void showFeedback(String message, boolean positive) {
        tvFeedback.setText(message);
        tvFeedback.setTextColor(ContextCompat.getColor(
                this, positive ? R.color.kotoba_success : R.color.kotoba_error));
        tvFeedback.setVisibility(View.VISIBLE);
    }

    private void updateTimerDisplay(int seconds) {
        tvTimer.setText(getString(R.string.game_timer_seconds, Math.max(0, seconds)));
        int color = ContextCompat.getColor(
                this, isPlaying && seconds <= 2 ? R.color.kotoba_error : R.color.kotoba_text);
        tvTimer.setTextColor(color);
    }

    private void updateHearts(int lives) {
        for (int i = 0; i < heartViews.length; i++) {
            heartViews[i].setImageResource(i < lives
                    ? R.drawable.ic_game_heart_filled
                    : R.drawable.ic_game_heart_empty);
        }
        layoutHearts.setContentDescription(getString(R.string.game_cd_hearts, lives));
    }

    private void updateQueue() {
        if (gameEngine == null) {
            return;
        }
        Vocabulary current = gameEngine.getCurrentWord();
        Vocabulary next = gameEngine.getNextWord();
        tvQueueCurrent.setText(current == null
                ? getString(R.string.game_queue_placeholder)
                : QuizMeaningFormatter.formatForDisplay(current.getMeaning()));
        tvQueueNext.setText(next == null
                ? getString(R.string.game_queue_placeholder)
                : QuizMeaningFormatter.formatForDisplay(next.getMeaning()));
    }

    private void setControlsEnabled(boolean enabled) {
        btnMoveLeft.setEnabled(enabled);
        btnMoveRight.setEnabled(enabled);
        btnFire.setEnabled(enabled);
        float alpha = enabled ? 1f : 0.45f;
        btnMoveLeft.setAlpha(alpha);
        btnMoveRight.setAlpha(alpha);
    }

    private void confirmExitIfPlaying() {
        if (!isPlaying) {
            finish();
            return;
        }
        cancelQuestionTimer();
        gameCanvas.setGameplayActive(false);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.game_exit_dialog_title)
                .setMessage(R.string.game_exit_dialog_message)
                .setNegativeButton(R.string.game_exit_cancel, (dialog, which) -> {
                    if (isPlaying) {
                        gameCanvas.setGameplayActive(true);
                        startQuestionTimer(remainingMillis);
                    }
                })
                .setPositiveButton(R.string.game_exit_confirm, (dialog, which) -> {
                    isPlaying = false;
                    finish();
                })
                .setOnCancelListener(dialog -> {
                    if (isPlaying) {
                        gameCanvas.setGameplayActive(true);
                        startQuestionTimer(remainingMillis);
                    }
                })
                .show();
    }

    private String getDifficultyShortLabel(VocabShooterDifficulty difficulty) {
        if (difficulty == VocabShooterDifficulty.MEDIUM) {
            return getString(R.string.game_difficulty_medium_short);
        }
        if (difficulty == VocabShooterDifficulty.HARD) {
            return getString(R.string.game_difficulty_hard_short);
        }
        return getString(R.string.game_difficulty_easy_short);
    }
}
