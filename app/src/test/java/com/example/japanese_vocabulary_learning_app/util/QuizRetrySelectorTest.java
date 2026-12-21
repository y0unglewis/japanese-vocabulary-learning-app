package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class QuizRetrySelectorTest {

    @Test
    public void returnsEmptyWhenWrongAnswersNullOrEmpty() {
        assertTrue(QuizRetrySelector.selectUniqueWrongAnswers(null).isEmpty());
        assertTrue(QuizRetrySelector.selectUniqueWrongAnswers(Collections.emptyList()).isEmpty());
        assertTrue(QuizRetrySelector.buildRetryQuestions(null, null, null, new Random(1)).isEmpty());
        assertTrue(QuizRetrySelector.buildRetryQuestions(
                Collections.singletonList(sampleQuestion(101, "Thức dậy", Arrays.asList("Thức dậy", "Ngủ"))),
                Collections.emptyList(),
                Collections.singletonList(word(102, 1, "寝る", "ねる", "Ngủ")),
                new Random(1)
        ).isEmpty());
    }

    @Test
    public void skipsNullAndBlankCorrectAnswersAndDeduplicatesByVocabularyId() {
        List<QuizAnswerReviewItem> raw = Arrays.asList(
                null,
                wrongItem(101, 1, "起きる", "おきる", "Ngủ", "Thức dậy"),
                wrongItem(101, 1, "起きる", "おきる", "Ăn", "Thức dậy"), // trùng ID
                wrongItem(102, 1, "寝る", "ねる", "Ăn", "   "), // nghĩa đúng rỗng
                wrongItem(103, 1, "食べる", "たべる", "Ngủ", "Ăn")
        );

        ArrayList<QuizAnswerReviewItem> unique = QuizRetrySelector.selectUniqueWrongAnswers(raw);
        assertEquals(2, unique.size());
        assertEquals(101, unique.get(0).getVocabularyId());
        assertEquals(103, unique.get(1).getVocabularyId());
    }

    @Test
    public void supportsSingleWrongAnswerUsingOriginalOptionsWithoutFallbackPool() {
        List<String> originalOptions = Arrays.asList("Thức dậy", "Ngủ", "Ăn", "Uống");
        QuizQuestion original = sampleQuestion(101, "Thức dậy", originalOptions);
        List<QuizAnswerReviewItem> wrong = Collections.singletonList(
                wrongItem(101, 1, "起きる", "おきる", "Ngủ", "Thức dậy")
        );

        ArrayList<QuizQuestion> retry = QuizRetrySelector.buildRetryQuestions(
                Collections.singletonList(original),
                wrong,
                Collections.emptyList(),
                new Random(7)
        );

        assertEquals(1, retry.size());
        assertValidQuestion(retry.get(0), 101, "Thức dậy", 4);
    }

    @Test
    public void supportsTwoAndThreeWrongAnswersWithFallbackPoolAndNoDuplicateOptions() {
        List<QuizAnswerReviewItem> wrong = Arrays.asList(
                wrongItem(101, 1, "起きる", "おきる", "Ngủ", "Thức dậy"),
                wrongItem(102, 1, "寝る", "ねる", "Thức dậy", "Ngủ"),
                wrongItem(103, 1, "食べる", "たべる", "Uống", "Ăn")
        );
        List<Vocabulary> fallbackPool = Arrays.asList(
                word(101, 1, "起きる", "おきる", "Thức dậy"),
                word(102, 1, "寝る", "ねる", "ngủ"), // trùng khác hoa/thường
                word(103, 1, "食べる", "たべる", "Ăn"),
                word(104, 1, "飲む", "のむ", "Uống"),
                word(105, 1, "行く", "いく", "Đi")
        );

        ArrayList<QuizQuestion> retryTwo = QuizRetrySelector.buildRetryQuestions(
                null,
                wrong.subList(0, 2),
                fallbackPool,
                new Random(11)
        );
        assertEquals(2, retryTwo.size());
        assertValidQuestion(retryTwo.get(0), 101, "Thức dậy", 4);
        assertValidQuestion(retryTwo.get(1), 102, "Ngủ", 4);

        ArrayList<QuizQuestion> retryThree = QuizRetrySelector.buildRetryQuestions(
                null,
                wrong,
                fallbackPool,
                new Random(13)
        );
        assertEquals(3, retryThree.size());
        Set<Integer> ids = new HashSet<>();
        for (QuizQuestion question : retryThree) {
            assertTrue(ids.add(question.getVocabularyId()));
            assertValidQuestion(question, question.getVocabularyId(), question.getCorrectMeaning(), 4);
        }
    }

    @Test
    public void handlesAllWrongSessionWithoutDuplicatingQuestions() {
        List<QuizAnswerReviewItem> wrong = Arrays.asList(
                wrongItem(101, 1, "起きる", "おきる", "Ngủ", "Thức dậy"),
                wrongItem(102, 1, "寝る", "ねる", "Ăn", "Ngủ"),
                wrongItem(103, 1, "食べる", "たべる", "Uống", "Ăn"),
                wrongItem(104, 1, "飲む", "のむ", "Đi", "Uống"),
                wrongItem(105, 1, "行く", "いく", "Thức dậy", "Đi")
        );
        List<QuizQuestion> originals = Arrays.asList(
                sampleQuestion(101, "Thức dậy", Arrays.asList("Thức dậy", "Ngủ", "Ăn", "Uống")),
                sampleQuestion(102, "Ngủ", Arrays.asList("Ngủ", "Ăn", "Uống", "Đi")),
                sampleQuestion(103, "Ăn", Arrays.asList("Ăn", "Uống", "Đi", "Thức dậy")),
                sampleQuestion(104, "Uống", Arrays.asList("Uống", "Đi", "Thức dậy", "Ngủ")),
                sampleQuestion(105, "Đi", Arrays.asList("Đi", "Thức dậy", "Ngủ", "Ăn"))
        );

        ArrayList<QuizQuestion> retry = QuizRetrySelector.buildRetryQuestions(
                originals,
                wrong,
                Collections.emptyList(),
                new Random(99)
        );
        assertEquals(5, retry.size());
        Set<Integer> seenIds = new HashSet<>();
        for (QuizQuestion question : retry) {
            assertTrue(seenIds.add(question.getVocabularyId()));
            assertValidQuestion(question, question.getVocabularyId(), question.getCorrectMeaning(), 4);
        }
    }

    @Test
    public void skipsQuestionWhenNoValidDistractorsExistInsteadOfCreatingFakeOptions() {
        List<QuizAnswerReviewItem> wrong = Collections.singletonList(
                wrongItem(101, 1, "起きる", "おきる", "Ngủ", "Thức dậy")
        );
        List<Vocabulary> sameMeaningPool = Collections.singletonList(
                word(102, 1, "起床", "きしょう", "thức dậy")
        );

        ArrayList<QuizQuestion> retry = QuizRetrySelector.buildRetryQuestions(
                Collections.emptyList(),
                wrong,
                sameMeaningPool,
                new Random(5)
        );
        assertTrue(retry.isEmpty());
    }

    private static void assertValidQuestion(QuizQuestion question,
                                            int expectedVocabId,
                                            String expectedCorrect,
                                            int expectedOptionCount) {
        assertEquals(expectedVocabId, question.getVocabularyId());
        assertEquals(expectedCorrect, question.getCorrectMeaning());
        List<String> options = question.getOptions();
        assertEquals(expectedOptionCount, options.size());
        assertTrue(question.isCorrectOption(question.getCorrectOptionIndex()));
        assertEquals(expectedCorrect, options.get(question.getCorrectOptionIndex()));

        Set<String> normalized = new HashSet<>();
        for (String option : options) {
            assertTrue(option != null && !option.trim().isEmpty());
            assertTrue(normalized.add(option.trim().toLowerCase(Locale.ROOT)));
        }
    }

    private static QuizQuestion sampleQuestion(int vocabId, String correct, List<String> options) {
        return new QuizQuestion(vocabId, 1, "日本語", "にほんご", correct, "例", "Ví dụ", options, 0);
    }

    private static QuizAnswerReviewItem wrongItem(int vocabId, int lessonId, String japanese,
                                                  String hiragana, String selected, String correct) {
        return new QuizAnswerReviewItem(vocabId, lessonId, japanese, hiragana, selected, correct, "例", "Ví dụ");
    }

    private static Vocabulary word(int id, int lessonId, String japanese, String hiragana, String meaning) {
        return new Vocabulary(id, lessonId, japanese, hiragana, meaning, "例", "Ví dụ");
    }
}
