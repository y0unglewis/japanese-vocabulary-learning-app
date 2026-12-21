package com.example.japanese_vocabulary_learning_app.model;

public class LearningProgress {
    private final int vocabularyId;
    private final String status;
    private final long lastStudiedAt;

    public LearningProgress(int vocabularyId, String status, long lastStudiedAt) {
        this.vocabularyId = vocabularyId;
        this.status = status;
        this.lastStudiedAt = lastStudiedAt;
    }

    public int getVocabularyId() { return vocabularyId; }
    public String getStatus() { return status; }
    public long getLastStudiedAt() { return lastStudiedAt; }
}
