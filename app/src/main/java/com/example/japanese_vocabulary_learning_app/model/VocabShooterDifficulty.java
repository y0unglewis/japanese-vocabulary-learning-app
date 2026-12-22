package com.example.japanese_vocabulary_learning_app.model;

// Ba mức độ khó của trò chơi, khác nhau ở thời gian ban đầu cho mỗi câu hỏi.
public enum VocabShooterDifficulty {
    EASY(10),
    MEDIUM(7),
    HARD(4);

    private final int initialSeconds;

    VocabShooterDifficulty(int initialSeconds) {
        this.initialSeconds = initialSeconds;
    }

    public int getInitialSeconds() {
        return initialSeconds;
    }
}
