package com.example.japanese_vocabulary_learning_app.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Model nội bộ của module Quiz (TV3); không sửa model dùng chung của TV1.
public class QuizQuestion implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int vocabularyId;
    private final int lessonId;
    private final String japanese;
    private final String hiragana;
    private final String correctMeaning;
    private final String example;
    private final String exampleMeaning;
    private final ArrayList<String> options;
    private final int correctOptionIndex;

    public QuizQuestion(int vocabularyId, int lessonId, String japanese, String hiragana,
                        String correctMeaning, String example, String exampleMeaning,
                        List<String> options, int correctOptionIndex) {
        this.vocabularyId = vocabularyId;
        this.lessonId = lessonId;
        this.japanese = japanese;
        this.hiragana = hiragana;
        this.correctMeaning = correctMeaning;
        this.example = example;
        this.exampleMeaning = exampleMeaning;
        this.options = new ArrayList<>(options);
        this.correctOptionIndex = correctOptionIndex;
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

    public String getCorrectMeaning() {
        return correctMeaning;
    }

    public String getExample() {
        return example;
    }

    public String getExampleMeaning() {
        return exampleMeaning;
    }

    public List<String> getOptions() {
        return Collections.unmodifiableList(options);
    }

    public int getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    public boolean isCorrectOption(int selectedIndex) {
        return selectedIndex == correctOptionIndex;
    }
}
