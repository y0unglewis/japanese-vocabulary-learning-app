package com.example.japanese_vocabulary_learning_app.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class QuizMeaningFormatterTest {

    @Test
    public void capitalizesVietnameseInitialLetter() {
        assertEquals("Thức dậy", QuizMeaningFormatter.formatForDisplay("thức dậy"));
        assertEquals("Ăn", QuizMeaningFormatter.formatForDisplay("ăn"));
        assertEquals("Đọc", QuizMeaningFormatter.formatForDisplay("đọc"));
        assertEquals("Nghe; hỏi", QuizMeaningFormatter.formatForDisplay("  nghe; hỏi  "));
    }

    @Test
    public void preservesAlreadyCapitalizedAndHandlesEmptyInput() {
        assertEquals("Tủ lạnh", QuizMeaningFormatter.formatForDisplay("Tủ lạnh"));
        assertEquals("Sáu cái", QuizMeaningFormatter.formatForDisplay("Sáu cái"));
        assertEquals("", QuizMeaningFormatter.formatForDisplay(null));
        assertEquals("", QuizMeaningFormatter.formatForDisplay("   "));
    }
}
