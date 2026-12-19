package com.example.japanese_vocabulary_learning_app.model;

import java.io.Serializable;

// Lưu thông tin một câu trả lời sai trong phiên Quiz hiện tại để xem lại (T21).
public class QuizAnswerReviewItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int vocabularyId;
    private final int lessonId;
    private final String japanese;
    private final String hiragana;
    private final String selectedAnswer;
    private final String correctAnswer;
    private final String example;
    private final String exampleMeaning;

    public QuizAnswerReviewItem(int vocabularyId, int lessonId, String japanese, String hiragana,
                                String selectedAnswer, String correctAnswer,
                                String example, String exampleMeaning) {
        this.vocabularyId = vocabularyId;
        this.lessonId = lessonId;
        this.japanese = japanese;
        this.hiragana = hiragana;
        this.selectedAnswer = selectedAnswer;
        this.correctAnswer = correctAnswer;
        this.example = example;
        this.exampleMeaning = exampleMeaning;
    }

    public int getVocabularyId() {
        return vocabularyId;
    }

    public int getLessonId() {
        return lessonId;
    }

    public String getJapanese() {
        return japanese;
    }

    public String getHiragana() {
        return hiragana;
    }

    public String getSelectedAnswer() {
        return selectedAnswer;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public String getExample() {
        return example;
    }

    public String getExampleMeaning() {
        return exampleMeaning;
    }
}
