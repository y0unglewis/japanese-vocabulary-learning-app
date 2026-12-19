package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

// Sinh câu hỏi trắc nghiệm từ danh sách từ vựng thật (T18).
// Thuần Java để dễ viết JUnit test không cần emulator.
public final class QuizQuestionGenerator {
    public static final int DEFAULT_OPTION_COUNT = 4;

    private QuizQuestionGenerator() {
    }

    public static ArrayList<QuizQuestion> generate(List<Vocabulary> sourceWords,
                                                   List<Vocabulary> distractorPool,
                                                   int requestedCount,
                                                   Random random) {
        ArrayList<QuizQuestion> questions = new ArrayList<>();
        if (sourceWords == null || sourceWords.isEmpty()) {
            return questions;
        }
        Random generator = random == null ? new Random() : random;

        // Lọc từ hợp lệ có nghĩa khác rỗng và không trùng ID trong cùng phiên.
        List<Vocabulary> candidates = collectValidUniqueWords(sourceWords);
        if (candidates.size() < 2) {
            return questions;
        }

        List<String> distractorMeanings = collectUniqueMeanings(distractorPool, candidates);
        if (distractorMeanings.size() < 2) {
            return questions;
        }

        Collections.shuffle(candidates, generator);
        int targetCount = requestedCount <= 0
                ? candidates.size()
                : Math.min(requestedCount, candidates.size());

        for (int index = 0; index < targetCount; index++) {
            Vocabulary targetWord = candidates.get(index);
            List<String> options = buildOptions(targetWord.getMeaning(), distractorMeanings, generator);
            int correctIndex = findOptionIndex(options, targetWord.getMeaning());
            if (options.size() < 2 || correctIndex < 0) {
                continue;
            }
            questions.add(new QuizQuestion(
                    targetWord.getId(),
                    targetWord.getLessonId(),
                    safeText(targetWord.getJapanese()),
                    safeText(targetWord.getHiragana()),
                    targetWord.getMeaning().trim(),
                    safeText(targetWord.getExample()),
                    safeText(targetWord.getExampleMeaning()),
                    options,
                    correctIndex
            ));
        }
        return questions;
    }

    private static List<Vocabulary> collectValidUniqueWords(List<Vocabulary> sourceWords) {
        List<Vocabulary> uniqueWords = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();
        for (Vocabulary word : sourceWords) {
            if (word == null || word.getMeaning() == null || word.getMeaning().trim().isEmpty()) {
                continue;
            }
            if (seenIds.add(word.getId())) {
                uniqueWords.add(word);
            }
        }
        return uniqueWords;
    }

    private static List<String> collectUniqueMeanings(List<Vocabulary> distractorPool,
                                                      List<Vocabulary> fallbackWords) {
        List<String> meanings = new ArrayList<>();
        Set<String> normalizedSet = new HashSet<>();
        appendMeanings(meanings, normalizedSet, fallbackWords);
        appendMeanings(meanings, normalizedSet, distractorPool);
        return meanings;
    }

    private static void appendMeanings(List<String> meanings,
                                       Set<String> normalizedSet,
                                       List<Vocabulary> words) {
        if (words == null) {
            return;
        }
        for (Vocabulary word : words) {
            if (word == null || word.getMeaning() == null) {
                continue;
            }
            String trimmed = word.getMeaning().trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String key = trimmed.toLowerCase(Locale.ROOT);
            if (normalizedSet.add(key)) {
                meanings.add(trimmed);
            }
        }
    }

    private static List<String> buildOptions(String correctMeaning,
                                             List<String> allMeanings,
                                             Random random) {
        String trimmedCorrect = correctMeaning.trim();
        String correctKey = trimmedCorrect.toLowerCase(Locale.ROOT);
        List<String> wrongMeanings = new ArrayList<>();
        for (String meaning : allMeanings) {
            if (!meaning.toLowerCase(Locale.ROOT).equals(correctKey)) {
                wrongMeanings.add(meaning);
            }
        }
        Collections.shuffle(wrongMeanings, random);

        List<String> options = new ArrayList<>();
        options.add(trimmedCorrect);
        int wrongLimit = Math.min(DEFAULT_OPTION_COUNT - 1, wrongMeanings.size());
        for (int index = 0; index < wrongLimit; index++) {
            options.add(wrongMeanings.get(index));
        }
        Collections.shuffle(options, random);
        return options;
    }

    private static int findOptionIndex(List<String> options, String correctMeaning) {
        String target = correctMeaning.trim();
        for (int index = 0; index < options.size(); index++) {
            if (options.get(index).equals(target)) {
                return index;
            }
        }
        return -1;
    }

    private static String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
