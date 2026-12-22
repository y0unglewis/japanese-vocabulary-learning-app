package com.example.japanese_vocabulary_learning_app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.japanese_vocabulary_learning_app.model.VocabShooterDifficulty;
import com.example.japanese_vocabulary_learning_app.model.VocabShooterRound;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class VocabShooterEngineTest {

    private List<Vocabulary> sampleWords(int count) {
        List<Vocabulary> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new Vocabulary(
                    100 + i,
                    1,
                    "単語" + i,
                    "たんご" + i,
                    "nghĩa " + i,
                    "",
                    ""
            ));
        }
        return list;
    }

    @Test
    public void difficultyInitialSecondsMatchRules() {
        assertEquals(10, VocabShooterDifficulty.EASY.getInitialSeconds());
        assertEquals(7, VocabShooterDifficulty.MEDIUM.getInitialSeconds());
        assertEquals(4, VocabShooterDifficulty.HARD.getInitialSeconds());
    }

    @Test
    public void easyModeReducesTenPercentEveryTenCorrectAnswersDownToFourSeconds() {
        assertEquals(10, VocabShooterEngine.calculateQuestionSeconds(10, 0));
        assertEquals(10, VocabShooterEngine.calculateQuestionSeconds(10, 9));
        assertEquals(9, VocabShooterEngine.calculateQuestionSeconds(10, 10));
        assertEquals(8, VocabShooterEngine.calculateQuestionSeconds(10, 20));
        assertEquals(7, VocabShooterEngine.calculateQuestionSeconds(10, 30));
        assertEquals(6, VocabShooterEngine.calculateQuestionSeconds(10, 40));
        assertEquals(5, VocabShooterEngine.calculateQuestionSeconds(10, 50));
        assertEquals(4, VocabShooterEngine.calculateQuestionSeconds(10, 60));
        assertEquals(4, VocabShooterEngine.calculateQuestionSeconds(10, 100));
    }

    @Test
    public void mediumAndHardModesRespectMinimumFourSeconds() {
        assertEquals(7, VocabShooterEngine.calculateQuestionSeconds(7, 0));
        assertEquals(6, VocabShooterEngine.calculateQuestionSeconds(7, 10));
        assertEquals(5, VocabShooterEngine.calculateQuestionSeconds(7, 20));
        assertEquals(4, VocabShooterEngine.calculateQuestionSeconds(7, 30));
        assertEquals(4, VocabShooterEngine.calculateQuestionSeconds(7, 50));

        assertEquals(4, VocabShooterEngine.calculateQuestionSeconds(4, 0));
        assertEquals(4, VocabShooterEngine.calculateQuestionSeconds(4, 20));
    }

    @Test
    public void queuePromotesNextWordAndReducesTimerAfterTenCorrectShots() {
        VocabShooterEngine engine = new VocabShooterEngine(
                sampleWords(12), VocabShooterDifficulty.EASY, new Random(1));
        assertTrue(engine.isPlayable());
        assertEquals(10, engine.getCurrentQuestionSeconds());
        assertNotNull(engine.getNextWord());
        assertNotEquals(engine.getCurrentWord().getId(), engine.getNextWord().getId());

        for (int i = 0; i < 10; i++) {
            Vocabulary expectedNext = engine.getNextWord();
            VocabShooterRound round = engine.getCurrentRound();
            assertEquals(4, round.getOptions().size());

            VocabShooterEngine.ShotResult result = engine.submitAnswer(round.getCorrectIndex());
            assertFalse(result.ignored);
            assertTrue(result.correct);
            assertEquals(expectedNext.getId(), engine.getCurrentWord().getId());
        }

        assertEquals(10, engine.getCorrectCount());
        assertEquals(100, engine.getScore());
        assertEquals(9, engine.getCurrentQuestionSeconds());
    }

    @Test
    public void wrongShotsAndTimeoutsLoseThreeLivesThenEndGame() {
        VocabShooterEngine engine = new VocabShooterEngine(
                sampleWords(8), VocabShooterDifficulty.MEDIUM, new Random(5));
        int wrongIndex = (engine.getCurrentRound().getCorrectIndex() + 1) % 4;

        VocabShooterEngine.ShotResult miss = engine.submitAnswer(wrongIndex);
        assertFalse(miss.correct);
        assertEquals(2, miss.remainingLives);
        assertFalse(miss.gameOver);

        // Bắn lại ô đã sai không bị trừ thêm mạng.
        VocabShooterEngine.ShotResult duplicate = engine.submitAnswer(wrongIndex);
        assertTrue(duplicate.ignored);
        assertEquals(2, engine.getLives());

        Vocabulary expectedNext = engine.getNextWord();
        VocabShooterEngine.TimeoutResult timeout1 = engine.handleTimeOut();
        assertEquals(1, timeout1.remainingLives);
        assertFalse(timeout1.gameOver);
        assertEquals(expectedNext.getId(), engine.getCurrentWord().getId());

        VocabShooterEngine.TimeoutResult timeout2 = engine.handleTimeOut();
        assertEquals(0, timeout2.remainingLives);
        assertTrue(timeout2.gameOver);
        assertTrue(engine.isGameOver());
    }
}
