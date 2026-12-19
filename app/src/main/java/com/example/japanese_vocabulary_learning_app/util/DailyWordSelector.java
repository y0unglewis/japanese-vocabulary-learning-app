package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.List;

public final class DailyWordSelector {
    private DailyWordSelector() { }

    // DatabaseHelper trả danh sách theo thứ tự ổn định; mỗi ngày dịch một vị trí.
    public static Vocabulary select(List<Vocabulary> words, String date) {
        if (words == null || words.isEmpty()) return null;
        int index = (int) Math.floorMod(StudyDate.dayNumber(date), (long) words.size());
        return words.get(index);
    }
}
