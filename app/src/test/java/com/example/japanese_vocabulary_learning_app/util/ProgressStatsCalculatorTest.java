package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProgressStatsCalculatorTest {

    @Test
    public void calculatePercentHandlesBoundariesAndRounding() {
        assertEquals(0, ProgressStatsCalculator.calculatePercent(0, 0));
        assertEquals(0, ProgressStatsCalculator.calculatePercent(-2, 10));
        assertEquals(67, ProgressStatsCalculator.calculatePercent(2, 3));
        assertEquals(100, ProgressStatsCalculator.calculatePercent(15, 10));
    }

    @Test
    public void computeOverallCountsUnlearnedAndClampsAtZero() {
        ProgressStatsCalculator.OverallStats stats = ProgressStatsCalculator.computeOverall(40, 12, 8);
        assertEquals(40, stats.getTotalWords());
        assertEquals(12, stats.getLearnedCount());
        assertEquals(8, stats.getReviewCount());
        assertEquals(20, stats.getUnlearnedCount());
        assertEquals(30, stats.getLearnedPercent());

        ProgressStatsCalculator.OverallStats empty = ProgressStatsCalculator.computeOverall(0, 0, 0);
        assertEquals(0, empty.getUnlearnedCount());
        assertEquals(0, empty.getLearnedPercent());
    }

    @Test
    public void computeByLevelAndLessonAggregatesRealStatuses() {
        List<Lesson> lessons = Arrays.asList(
                new Lesson(1, AppConstants.LEVEL_N5, "Sinh hoạt", 1),
                new Lesson(2, AppConstants.LEVEL_N5, "Đồ vật", 2),
                new Lesson(3, AppConstants.LEVEL_N4, "Công việc", 1)
        );
        List<Vocabulary> words = Arrays.asList(
                new Vocabulary(101, 1, "起きる", "おきる", "Thức dậy", "", ""),
                new Vocabulary(102, 1, "寝る", "ねる", "Ngủ", "", ""),
                new Vocabulary(201, 2, "本", "ほん", "Sách", "", ""),
                new Vocabulary(301, 3, "仕事", "しごと", "Công việc", "", "")
        );
        List<LearningProgress> progress = Arrays.asList(
                new LearningProgress(101, AppConstants.STATUS_LEARNED, 1000L),
                new LearningProgress(102, AppConstants.STATUS_REVIEW, 2000L),
                new LearningProgress(301, AppConstants.STATUS_LEARNED, 3000L)
        );

        Map<Integer, String> statusMap = ProgressStatsCalculator.mapStatusByVocabularyId(progress);
        List<ProgressStatsCalculator.GroupProgress> byLevel =
                ProgressStatsCalculator.computeByLevel(lessons, words, statusMap);
        assertEquals(2, byLevel.size());

        ProgressStatsCalculator.GroupProgress n5 = byLevel.get(0);
        assertEquals("N5", n5.getTitle());
        assertEquals(3, n5.getTotalWords());
        assertEquals(1, n5.getLearnedCount());
        assertEquals(1, n5.getReviewCount());
        assertEquals(33, n5.getLearnedPercent());

        ProgressStatsCalculator.GroupProgress n4 = byLevel.get(1);
        assertEquals("N4", n4.getTitle());
        assertEquals(1, n4.getTotalWords());
        assertEquals(1, n4.getLearnedCount());
        assertEquals(0, n4.getReviewCount());
        assertEquals(100, n4.getLearnedPercent());

        List<ProgressStatsCalculator.GroupProgress> byLesson =
                ProgressStatsCalculator.computeByLesson(lessons, words, statusMap);
        assertEquals(3, byLesson.size());
        assertEquals(2, byLesson.get(0).getTotalWords());
        assertEquals(1, byLesson.get(0).getLearnedCount());
        assertEquals(1, byLesson.get(0).getReviewCount());
        assertEquals(0, byLesson.get(1).getLearnedCount());
        assertEquals(1, byLesson.get(2).getLearnedCount());
    }

    @Test
    public void computeQuizSummaryHandlesEmptyAndMultipleAttempts() {
        ProgressStatsCalculator.QuizSummaryStats empty =
                ProgressStatsCalculator.computeQuizSummary(Collections.emptyList());
        assertEquals(0, empty.getTotalAttempts());
        assertEquals(0, empty.getAveragePercent());
        assertEquals(0, empty.getBestPercent());
        assertEquals(0, empty.getTotalCorrectCount());
        assertEquals(0, empty.getTotalQuestionsCount());
        assertEquals(0, empty.getOverallAccuracyPercent());
        assertFalse(empty.hasLatest());

        List<QuizResult> results = Arrays.asList(
                new QuizResult("q1", AppConstants.LEVEL_N5, 1, 10, 6, 1000L), // 60%
                new QuizResult("q2", AppConstants.LEVEL_N5, null, 10, 9, 3000L), // 90%, latest
                new QuizResult("q3", AppConstants.LEVEL_N4, 3, 4, 3, 2000L), // 75%
                new QuizResult("invalid", AppConstants.LEVEL_N5, 1, 0, 0, 4000L) // bỏ qua
        );
        ProgressStatsCalculator.QuizSummaryStats summary = ProgressStatsCalculator.computeQuizSummary(results);
        assertEquals(3, summary.getTotalAttempts());
        assertEquals(75, summary.getAveragePercent()); // (60 + 90 + 75) / 3 = 75
        assertEquals(90, summary.getBestPercent());
        assertEquals(90, summary.getLatestPercent());
        assertEquals(18, summary.getTotalCorrectCount());
        assertEquals(24, summary.getTotalQuestionsCount());
        assertEquals(75, summary.getOverallAccuracyPercent()); // 18 / 24 = 75%
        assertTrue(summary.hasLatest());
    }

    @Test
    public void computeQuizOverallAccuracyCoversAllCorrectPartialWrongAndAllWrong() {
        ProgressStatsCalculator.QuizSummaryStats nullStats = ProgressStatsCalculator.computeQuizSummary(null);
        assertEquals(0, nullStats.getOverallAccuracyPercent());
        assertEquals(0, nullStats.getTotalQuestionsCount());

        // Toàn đúng: 10/10 + 3/3 = 13/13 -> 100%
        List<QuizResult> allCorrect = Arrays.asList(
                new QuizResult("ok1", AppConstants.LEVEL_N5, 1, 10, 10, 1000L),
                new QuizResult("ok2", AppConstants.LEVEL_N5, 1, 3, 3, 2000L)
        );
        ProgressStatsCalculator.QuizSummaryStats allCorrectStats = ProgressStatsCalculator.computeQuizSummary(allCorrect);
        assertEquals(13, allCorrectStats.getTotalCorrectCount());
        assertEquals(13, allCorrectStats.getTotalQuestionsCount());
        assertEquals(100, allCorrectStats.getOverallAccuracyPercent());

        // Sai một phần khác cỡ phiên (7/10 và 3/3): TB phiên = 85%, tổng hợp = 10/13 = 77%
        List<QuizResult> retryScenario = Arrays.asList(
                new QuizResult("initial", AppConstants.LEVEL_N5, 1, 10, 7, 1000L),
                new QuizResult("retry", AppConstants.LEVEL_N5, 1, 3, 3, 2000L)
        );
        ProgressStatsCalculator.QuizSummaryStats retryStats = ProgressStatsCalculator.computeQuizSummary(retryScenario);
        assertEquals(85, retryStats.getAveragePercent());
        assertEquals(10, retryStats.getTotalCorrectCount());
        assertEquals(13, retryStats.getTotalQuestionsCount());
        assertEquals(77, retryStats.getOverallAccuracyPercent());

        // Toàn sai: 0/10 + 0/3 = 0/13 -> 0%
        List<QuizResult> allWrong = Arrays.asList(
                new QuizResult("w1", AppConstants.LEVEL_N5, 1, 10, 0, 1000L),
                new QuizResult("w2", AppConstants.LEVEL_N5, 1, 3, 0, 2000L)
        );
        ProgressStatsCalculator.QuizSummaryStats allWrongStats = ProgressStatsCalculator.computeQuizSummary(allWrong);
        assertEquals(0, allWrongStats.getTotalCorrectCount());
        assertEquals(13, allWrongStats.getTotalQuestionsCount());
        assertEquals(0, allWrongStats.getOverallAccuracyPercent());
    }
}
