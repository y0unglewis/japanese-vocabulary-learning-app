package com.example.japanese_vocabulary_learning_app.util;

import java.util.Locale;

// Chuẩn hóa chữ cái đầu cho nghĩa tiếng Việt khi hiển thị trong Quiz để không lộ đáp án do khác hoa/thường.
public final class QuizMeaningFormatter {
    private static final Locale VIETNAMESE_LOCALE = Locale.forLanguageTag("vi");

    private QuizMeaningFormatter() {
    }

    public static String formatForDisplay(String meaning) {
        if (meaning == null) {
            return "";
        }
        String trimmed = meaning.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        int firstCodePoint = trimmed.codePointAt(0);
        int charCount = Character.charCount(firstCodePoint);
        String first = trimmed.substring(0, charCount).toUpperCase(VIETNAMESE_LOCALE);
        return first + trimmed.substring(charCount);
    }
}
