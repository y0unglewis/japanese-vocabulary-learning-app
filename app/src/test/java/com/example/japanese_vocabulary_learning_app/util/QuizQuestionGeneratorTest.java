package com.example.japanese_vocabulary_learning_app.util;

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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class QuizQuestionGeneratorTest {

    @Test
    public void returnsEmptyWhenSourceIsNullOrTooSmall() {
        assertTrue(QuizQuestionGenerator.generate(null, null, 5, new Random(1)).isEmpty());
        assertTrue(QuizQuestionGenerator.generate(Collections.emptyList(), null, 5, new Random(1)).isEmpty());

        List<Vocabulary> singleWord = Collections.singletonList(word(1, 1, "起きる", "おきる", "Thức dậy"));
        assertTrue(QuizQuestionGenerator.generate(singleWord, singleWord, 5, new Random(1)).isEmpty());
    }

    @Test
    public void skipsBlankMeaningsAndDuplicateVocabularyIds() {
        List<Vocabulary> source = Arrays.asList(
                word(1, 1, "起きる", "おきる", "Thức dậy"),
                word(1, 1, "起きる", "おきる", "Thức dậy"),
                word(2, 1, "寝る", "ねる", "   "),
                word(3, 1, "食べる", "たべる", null),
                word(4, 1, "飲む", "のみ", "Uống")
        );

        ArrayList<QuizQuestion> questions = QuizQuestionGenerator.generate(source, null, 10, new Random(42));
        assertEquals(2, questions.size());
        for (QuizQuestion question : questions) {
            assertEquals(2, question.getOptions().size());
            assertTrue(question.isCorrectOption(question.getCorrectOptionIndex()));
        }
    }

    @Test
    public void generatesUniqueOptionsUpToFourAndCapsAtSourceSize() {
        List<Vocabulary> lessonWords = Arrays.asList(
                word(101, 1, "起きる", "おきる", "Thức dậy"),
                word(102, 1, "寝る", "ねる", "Ngủ"),
                word(103, 1, "食べる", "たべる", "Ăn")
        );
        List<Vocabulary> levelPool = Arrays.asList(
                word(101, 1, "起きる", "おきる", "Thức dậy"),
                word(102, 1, "寝る", "ねる", "ngủ"), // trùng nghĩa khác hoa/thường
                word(104, 2, "本", "ほん", "Sách"),
                word(105, 2, "水", "みず", "Nước")
        );

        ArrayList<QuizQuestion> maxQuestions = QuizQuestionGenerator.generate(lessonWords, levelPool, 0, new Random(7));
        assertEquals(3, maxQuestions.size());

        ArrayList<QuizQuestion> cappedQuestions = QuizQuestionGenerator.generate(lessonWords, levelPool, 10, new Random(7));
        assertEquals(3, cappedQuestions.size());

        for (QuizQuestion question : cappedQuestions) {
            List<String> options = question.getOptions();
            assertEquals(4, options.size());
            assertEquals(question.getCorrectMeaning(), options.get(question.getCorrectOptionIndex()));
            assertTrue(question.isCorrectOption(question.getCorrectOptionIndex()));
            assertFalse(question.isCorrectOption((question.getCorrectOptionIndex() + 1) % options.size()));

            Set<String> uniqueLowerOptions = new HashSet<>();
            for (String option : options) {
                assertTrue(uniqueLowerOptions.add(option.toLowerCase(Locale.ROOT)));
            }
        }
    }

    @Test
    public void returnsEmptyWhenAllWordsShareSameMeaningAndNoOtherDistractors() {
        List<Vocabulary> sameMeaning = Arrays.asList(
                word(1, 1, "A", "あ", "Nghĩa giống nhau"),
                word(2, 1, "B", "い", "nghĩa giống nhau")
        );
        assertTrue(QuizQuestionGenerator.generate(sameMeaning, null, 5, new Random(1)).isEmpty());
    }

    private static Vocabulary word(int id, int lessonId, String japanese, String hiragana, String meaning) {
        return new Vocabulary(id, lessonId, japanese, hiragana, meaning, "例", "Ví dụ");
    }
}
