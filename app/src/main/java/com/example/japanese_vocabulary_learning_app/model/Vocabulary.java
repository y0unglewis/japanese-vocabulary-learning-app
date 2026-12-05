package com.example.japanese_vocabulary_learning_app.model;

import java.io.Serializable;

public class Vocabulary implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final int lessonId;
    private final String japanese;
    private final String hiragana;
    private final String meaning;
    private final String example;
    private final String exampleMeaning;

    public Vocabulary(int id, int lessonId, String japanese, String hiragana,
                      String meaning, String example, String exampleMeaning) {
        this.id = id;
        this.lessonId = lessonId;
        this.japanese = japanese;
        this.hiragana = hiragana;
        this.meaning = meaning;
        this.example = example;
        this.exampleMeaning = exampleMeaning;
    }

    public int getId() { return id; }
    public int getLessonId() { return lessonId; }
    public String getJapanese() { return japanese; }
    public String getHiragana() { return hiragana; }
    public String getMeaning() { return meaning; }
    public String getExample() { return example; }
    public String getExampleMeaning() { return exampleMeaning; }
}
