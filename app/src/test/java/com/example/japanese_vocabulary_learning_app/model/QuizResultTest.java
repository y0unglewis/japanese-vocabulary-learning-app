package com.example.japanese_vocabulary_learning_app.model;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class QuizResultTest {
    @Test
    public void percentageUsesActualQuestionCount() {
        assertEquals(75, new QuizResult("one", "N5", 1, 4, 3, 1).getScorePercent());
        assertEquals(67, new QuizResult("two", "N4", null, 3, 2, 1).getScorePercent());
        assertEquals(0, new QuizResult("empty", "N5", 1, 0, 0, 1).getScorePercent());
    }
}
