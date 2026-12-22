package com.example.japanese_vocabulary_learning_app.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Dữ liệu 1 câu hỏi trắc nghiệm gồm từ cần tìm, 4 đáp án tiếng Nhật và vị trí đáp án đúng.
public class VocabShooterRound {
    private final Vocabulary targetWord;
    private final List<Vocabulary> options;
    private final int correctIndex;

    public VocabShooterRound(Vocabulary targetWord, List<Vocabulary> options, int correctIndex) {
        this.targetWord = targetWord;
        this.options = Collections.unmodifiableList(new ArrayList<>(options));
        this.correctIndex = correctIndex;
    }

    public Vocabulary getTargetWord() {
        return targetWord;
    }

    public List<Vocabulary> getOptions() {
        return options;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public Vocabulary getOptionAt(int index) {
        if (index < 0 || index >= options.size()) {
            return null;
        }
        return options.get(index);
    }
}
