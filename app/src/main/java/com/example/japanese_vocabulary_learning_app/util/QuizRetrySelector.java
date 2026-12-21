package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// Chọn và dựng tập câu hỏi để luyện lại các câu trả lời sai trong phiên Quiz (Issue #39).
// Thuần Java để dễ viết JUnit test không cần emulator.
public final class QuizRetrySelector {
    public static final int DEFAULT_OPTION_COUNT = QuizQuestionGenerator.DEFAULT_OPTION_COUNT;
    private static final int MIN_OPTION_COUNT = 2;

    private QuizRetrySelector() {
    }

    // Lọc câu sai hợp lệ và loại trùng theo vocabularyId, giữ nguyên thứ tự xuất hiện.
    public static ArrayList<QuizAnswerReviewItem> selectUniqueWrongAnswers(
            List<QuizAnswerReviewItem> rawWrongAnswers) {
        ArrayList<QuizAnswerReviewItem> uniqueWrong = new ArrayList<>();
        if (rawWrongAnswers == null || rawWrongAnswers.isEmpty()) {
            return uniqueWrong;
        }
        Set<Integer> seenVocabularyIds = new HashSet<>();
        for (QuizAnswerReviewItem item : rawWrongAnswers) {
            if (item == null) {
                continue;
            }
            String correctAnswer = safeText(item.getCorrectAnswer());
            if (correctAnswer.isEmpty()) {
                continue;
            }
            if (seenVocabularyIds.add(item.getVocabularyId())) {
                uniqueWrong.add(item);
            }
        }
        return uniqueWrong;
    }

    // Tạo danh sách QuizQuestion chỉ từ các câu sai (hỗ trợ cả 1–3 câu).
    // Ưu tiên đáp án hợp lệ từ câu gốc, sau đó bổ sung từ fallbackPool; không tạo đáp án giả.
    public static ArrayList<QuizQuestion> buildRetryQuestions(
            List<QuizQuestion> originalQuestions,
            List<QuizAnswerReviewItem> wrongAnswers,
            List<Vocabulary> fallbackPool,
            Random random) {
        ArrayList<QuizQuestion> retryQuestions = new ArrayList<>();
        ArrayList<QuizAnswerReviewItem> uniqueWrong = selectUniqueWrongAnswers(wrongAnswers);
        if (uniqueWrong.isEmpty()) {
            return retryQuestions;
        }

        Random generator = random == null ? new Random() : random;
        Map<Integer, QuizQuestion> originalByVocabId = indexOriginalQuestions(originalQuestions);
        List<String> poolMeanings = collectUniqueMeanings(fallbackPool);

        for (QuizAnswerReviewItem wrongItem : uniqueWrong) {
            QuizQuestion original = originalByVocabId.get(wrongItem.getVocabularyId());
            String correctMeaning = safeText(wrongItem.getCorrectAnswer());
            List<String> options = buildValidOptions(correctMeaning, original, poolMeanings, generator);
            if (options.size() < MIN_OPTION_COUNT) {
                continue;
            }
            int correctIndex = findOptionIndex(options, correctMeaning);
            if (correctIndex < 0) {
                continue;
            }

            String japanese = chooseNonEmpty(wrongItem.getJapanese(),
                    original == null ? "" : original.getJapanese());
            String hiragana = chooseNonEmpty(wrongItem.getHiragana(),
                    original == null ? "" : original.getHiragana());
            String example = chooseNonEmpty(wrongItem.getExample(),
                    original == null ? "" : original.getExample());
            String exampleMeaning = chooseNonEmpty(wrongItem.getExampleMeaning(),
                    original == null ? "" : original.getExampleMeaning());

            retryQuestions.add(new QuizQuestion(
                    wrongItem.getVocabularyId(),
                    wrongItem.getLessonId(),
                    japanese,
                    hiragana,
                    correctMeaning,
                    example,
                    exampleMeaning,
                    options,
                    correctIndex
            ));
        }
        return retryQuestions;
    }

    private static Map<Integer, QuizQuestion> indexOriginalQuestions(List<QuizQuestion> originalQuestions) {
        Map<Integer, QuizQuestion> map = new HashMap<>();
        if (originalQuestions == null) {
            return map;
        }
        for (QuizQuestion question : originalQuestions) {
            if (question != null && !map.containsKey(question.getVocabularyId())) {
                map.put(question.getVocabularyId(), question);
            }
        }
        return map;
    }

    private static List<String> buildValidOptions(String correctMeaning,
                                                  QuizQuestion originalQuestion,
                                                  List<String> poolMeanings,
                                                  Random random) {
        String correctKey = normalizeKey(correctMeaning);
        List<String> options = new ArrayList<>();
        Set<String> usedKeys = new HashSet<>();
        options.add(correctMeaning);
        usedKeys.add(correctKey);

        // Ưu tiên giữ các phương án nhiễu hợp lệ từ chính câu gốc.
        if (originalQuestion != null && originalQuestion.getOptions() != null) {
            for (String candidate : originalQuestion.getOptions()) {
                if (options.size() >= DEFAULT_OPTION_COUNT) {
                    break;
                }
                addIfUnique(options, usedKeys, candidate);
            }
        }

        // Bổ sung từ bộ từ gốc của bài/cấp độ nếu câu gốc chưa đủ 4 lựa chọn.
        if (options.size() < DEFAULT_OPTION_COUNT && !poolMeanings.isEmpty()) {
            List<String> shuffledPool = new ArrayList<>(poolMeanings);
            Collections.shuffle(shuffledPool, random);
            for (String candidate : shuffledPool) {
                if (options.size() >= DEFAULT_OPTION_COUNT) {
                    break;
                }
                addIfUnique(options, usedKeys, candidate);
            }
        }

        if (options.size() >= MIN_OPTION_COUNT) {
            Collections.shuffle(options, random);
        }
        return options;
    }

    private static List<String> collectUniqueMeanings(List<Vocabulary> fallbackPool) {
        List<String> meanings = new ArrayList<>();
        if (fallbackPool == null) {
            return meanings;
        }
        Set<String> seenKeys = new HashSet<>();
        for (Vocabulary word : fallbackPool) {
            if (word == null) {
                continue;
            }
            addIfUnique(meanings, seenKeys, word.getMeaning());
        }
        return meanings;
    }

    private static void addIfUnique(List<String> target, Set<String> seenKeys, String candidate) {
        String trimmed = safeText(candidate);
        if (trimmed.isEmpty()) {
            return;
        }
        if (seenKeys.add(normalizeKey(trimmed))) {
            target.add(trimmed);
        }
    }

    private static int findOptionIndex(List<String> options, String correctMeaning) {
        String target = safeText(correctMeaning);
        for (int index = 0; index < options.size(); index++) {
            if (options.get(index).equals(target)) {
                return index;
            }
        }
        return -1;
    }

    private static String chooseNonEmpty(String primary, String fallback) {
        String first = safeText(primary);
        return first.isEmpty() ? safeText(fallback) : first;
    }

    private static String normalizeKey(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    private static String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
