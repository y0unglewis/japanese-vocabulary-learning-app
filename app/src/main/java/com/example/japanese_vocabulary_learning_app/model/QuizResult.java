package com.example.japanese_vocabulary_learning_app.model;

import java.io.Serializable;

public class QuizResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String level;
    private final Integer lessonId;
    private final int totalQuestions;
    private final int correctCount;
    private final long finishedAt;

    // Tạo ID phiên đúng một lần khi bắt đầu Quiz và giữ khi xoay màn hình.
    public QuizResult(String id, String level, Integer lessonId,
                      int totalQuestions, int correctCount, long finishedAt) {
        this.id = id;
        this.level = level;
        this.lessonId = lessonId;
        this.totalQuestions = totalQuestions;
        this.correctCount = correctCount;
        this.finishedAt = finishedAt;
    }

    public String getId() { return id; }
    public String getLevel() { return level; }
    public Integer getLessonId() { return lessonId; }
    public int getTotalQuestions() { return totalQuestions; }
    public int getCorrectCount() { return correctCount; }
    public long getFinishedAt() { return finishedAt; }

    public int getScorePercent() {
        return totalQuestions <= 0 ? 0 : (int) Math.round(correctCount * 100.0 / totalQuestions);
    }
}
