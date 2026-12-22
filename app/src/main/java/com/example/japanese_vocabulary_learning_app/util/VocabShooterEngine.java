package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.model.VocabShooterDifficulty;
import com.example.japanese_vocabulary_learning_app.model.VocabShooterRound;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class VocabShooterEngine {
    public static final int MAX_LIVES = 3;
    public static final int OPTION_COUNT = 4;
    public static final int POINTS_PER_CORRECT = 10;
    public static final int QUESTIONS_PER_SPEED_UP = 10;
    public static final int MIN_QUESTION_SECONDS = 4;

    private final List<Vocabulary> wordPool;
    private final VocabShooterDifficulty difficulty;
    private final Random random;
    private final List<Vocabulary> deck = new ArrayList<>();
    private final Set<Integer> wrongPickedIndices = new HashSet<>();

    private VocabShooterRound currentRound;
    private Vocabulary nextWord;
    private int score;
    private int lives;
    private int correctCount;
    private boolean gameOver;

    public static class ShotResult {
        public final boolean ignored;
        public final boolean correct;
        public final int remainingLives;
        public final boolean gameOver;
        public final Vocabulary hitWord;
        public final Vocabulary targetWord;

        public ShotResult(boolean ignored, boolean correct, int remainingLives,
                          boolean gameOver, Vocabulary hitWord, Vocabulary targetWord) {
            this.ignored = ignored;
            this.correct = correct;
            this.remainingLives = remainingLives;
            this.gameOver = gameOver;
            this.hitWord = hitWord;
            this.targetWord = targetWord;
        }
    }

    public static class TimeoutResult {
        public final int remainingLives;
        public final boolean gameOver;
        public final Vocabulary missedWord;

        public TimeoutResult(int remainingLives, boolean gameOver, Vocabulary missedWord) {
            this.remainingLives = remainingLives;
            this.gameOver = gameOver;
            this.missedWord = missedWord;
        }
    }

    public VocabShooterEngine(List<Vocabulary> sourceWords, VocabShooterDifficulty difficulty, Random random) {
        this.wordPool = filterValidWords(sourceWords);
        this.difficulty = difficulty == null ? VocabShooterDifficulty.EASY : difficulty;
        this.random = random == null ? new Random() : random;
        reset();
    }

    public boolean isPlayable() { return wordPool.size() >= OPTION_COUNT; }
    public VocabShooterDifficulty getDifficulty() { return difficulty; }
    public VocabShooterRound getCurrentRound() { return currentRound; }
    public Vocabulary getCurrentWord() { return currentRound == null ? null : currentRound.getTargetWord(); }
    public Vocabulary getNextWord() { return nextWord; }
    public int getScore() { return score; }
    public int getLives() { return lives; }
    public int getCorrectCount() { return correctCount; }
    public boolean isGameOver() { return gameOver; }

    public void reset() {
        score = 0;
        lives = MAX_LIVES;
        correctCount = 0;
        gameOver = false;
        wrongPickedIndices.clear();
        deck.clear();

        if (!isPlayable()) {
            currentRound = null;
            nextWord = null;
            gameOver = true;
            return;
        }
        refillDeck(null);
        Vocabulary firstWord = drawNextWord(null);
        nextWord = drawNextWord(firstWord);
        currentRound = createRound(firstWord);
    }

    public static int calculateQuestionSeconds(int initialSeconds, int correctCount) {
        int seconds = Math.max(MIN_QUESTION_SECONDS, initialSeconds);
        int steps = Math.max(0, correctCount) / QUESTIONS_PER_SPEED_UP;
        for (int i = 0; i < steps; i++) {
            seconds = Math.max(MIN_QUESTION_SECONDS, (seconds * 9) / 10);
        }
        return seconds;
    }

    public int getCurrentQuestionSeconds() {
        return calculateQuestionSeconds(difficulty.getInitialSeconds(), correctCount);
    }

    public ShotResult submitAnswer(int optionIndex) {
        if (gameOver || currentRound == null
                || optionIndex < 0 || optionIndex >= currentRound.getOptions().size()
                || wrongPickedIndices.contains(optionIndex)) {
            return new ShotResult(true, false, lives, gameOver, null, getCurrentWord());
        }

        Vocabulary hitWord = currentRound.getOptionAt(optionIndex);
        Vocabulary targetWord = currentRound.getTargetWord();

        if (optionIndex == currentRound.getCorrectIndex()) {
            score += POINTS_PER_CORRECT;
            correctCount++;
            moveToNextQuestion();
            return new ShotResult(false, true, lives, false, hitWord, targetWord);
        }

        wrongPickedIndices.add(optionIndex);
        lives = Math.max(0, lives - 1);
        gameOver = lives == 0;
        return new ShotResult(false, false, lives, gameOver, hitWord, targetWord);
    }

    public TimeoutResult handleTimeOut() {
        Vocabulary missedWord = getCurrentWord();
        if (gameOver) return new TimeoutResult(lives, true, missedWord);

        lives = Math.max(0, lives - 1);
        if (lives == 0) {
            gameOver = true;
        } else {
            moveToNextQuestion();
        }
        return new TimeoutResult(lives, gameOver, missedWord);
    }

    private void moveToNextQuestion() {
        wrongPickedIndices.clear();
        Vocabulary promotedWord = nextWord != null ? nextWord : drawNextWord(null);
        nextWord = drawNextWord(promotedWord);
        currentRound = createRound(promotedWord);
    }

    private Vocabulary drawNextWord(Vocabulary avoidWord) {
        if (deck.isEmpty()) refillDeck(avoidWord);
        Vocabulary word = deck.remove(0);
        if (avoidWord != null && word.getId() == avoidWord.getId() && !deck.isEmpty()) {
            Vocabulary alternative = deck.remove(0);
            deck.add(word);
            return alternative;
        }
        return word;
    }

    private void refillDeck(Vocabulary avoidFirst) {
        deck.clear();
        deck.addAll(wordPool);
        Collections.shuffle(deck, random);
        if (avoidFirst != null && deck.size() > 1 && deck.get(0).getId() == avoidFirst.getId()) {
            Collections.swap(deck, 0, deck.size() - 1);
        }
    }

    private VocabShooterRound createRound(Vocabulary targetWord) {
        List<Vocabulary> distractors = new ArrayList<>();
        String targetMeaning = normalize(targetWord.getMeaning());
        String targetJapanese = normalize(displayJapanese(targetWord));

        for (Vocabulary word : wordPool) {
            if (word.getId() != targetWord.getId()
                    && !normalize(word.getMeaning()).equals(targetMeaning)
                    && !normalize(displayJapanese(word)).equals(targetJapanese)) {
                distractors.add(word);
            }
        }
        Collections.shuffle(distractors, random);

        List<Vocabulary> options = new ArrayList<>(OPTION_COUNT);
        options.add(targetWord);
        for (int i = 0; i < distractors.size() && options.size() < OPTION_COUNT; i++) {
            options.add(distractors.get(i));
        }
        Collections.shuffle(options, random);

        int correctIndex = 0;
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).getId() == targetWord.getId()) {
                correctIndex = i;
                break;
            }
        }
        return new VocabShooterRound(targetWord, options, correctIndex);
    }

    private static List<Vocabulary> filterValidWords(List<Vocabulary> sourceWords) {
        List<Vocabulary> result = new ArrayList<>();
        if (sourceWords == null) return result;

        Set<Integer> usedIds = new HashSet<>();
        Set<String> usedMeanings = new HashSet<>();
        for (Vocabulary word : sourceWords) {
            if (word == null) continue;
            String meaning = word.getMeaning() == null ? "" : word.getMeaning().trim();
            if (!meaning.isEmpty() && !displayJapanese(word).isEmpty()
                    && usedIds.add(word.getId()) && usedMeanings.add(normalize(meaning))) {
                result.add(word);
            }
        }
        return result;
    }

    public static String displayJapanese(Vocabulary word) {
        if (word == null) return "";
        String japanese = word.getJapanese() == null ? "" : word.getJapanese().trim();
        if (!japanese.isEmpty()) return japanese;
        return word.getHiragana() == null ? "" : word.getHiragana().trim();
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
