package com.example.japanese_vocabulary_learning_app.database;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class DueVocabularyTest {
    private DatabaseHelper db;

    @Before
    public void setUp() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = new DatabaseHelper(context, null);
    }

    @After
    public void tearDown() {
        db.close();
    }

    private long atLocalTime(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTimeInMillis();
    }

    private List<Integer> idsOf(List<Vocabulary> words) {
        List<Integer> ids = new ArrayList<>();
        for (Vocabulary word : words) {
            ids.add(word.getId());
        }
        return ids;
    }

    @Test
    public void unlearnedWordsAreNotDueAndEmptyListReturned() {
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertTrue(db.getDueVocabulary("2026-12-24").isEmpty());
    }

    @Test
    public void reviewWordAppearsImmediatelyAndLearnedDueAfterThreeDays() {
        long reviewTime = atLocalTime(2026, 12, 21, 22, 0);
        long learnedLateNight = atLocalTime(2026, 12, 21, 23, 30);
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW, reviewTime));
        assertTrue(db.saveLearningProgress(102, AppConstants.STATUS_LEARNED, learnedLateNight));

        assertEquals(Collections.singletonList(101), idsOf(db.getDueVocabulary("2026-12-21")));
        assertEquals(Collections.singletonList(101), idsOf(db.getDueVocabulary("2026-12-23")));
        assertEquals(Arrays.asList(101, 102), idsOf(db.getDueVocabulary("2026-12-24")));
    }

    @Test
    public void dueDatesAcrossMonthAndYearBoundaries() {
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED, atLocalTime(2026, 1, 29, 12, 0)));
        assertTrue(db.saveLearningProgress(102, AppConstants.STATUS_LEARNED, atLocalTime(2024, 2, 27, 12, 0)));
        assertTrue(db.saveLearningProgress(103, AppConstants.STATUS_LEARNED, atLocalTime(2026, 12, 30, 12, 0)));

        assertTrue(db.getDueVocabulary("2024-02-29").isEmpty());
        assertEquals(Collections.singletonList(102), idsOf(db.getDueVocabulary("2024-03-01")));

        assertEquals(Collections.singletonList(102), idsOf(db.getDueVocabulary("2026-01-31")));
        assertEquals(Arrays.asList(102, 101), idsOf(db.getDueVocabulary("2026-02-01")));

        assertEquals(Arrays.asList(102, 101), idsOf(db.getDueVocabulary("2027-01-01")));
        assertEquals(Arrays.asList(102, 101, 103), idsOf(db.getDueVocabulary("2027-01-02")));
    }

    @Test
    public void statusTransitionsBetweenReviewAndLearned() {
        long day21 = atLocalTime(2026, 12, 21, 9, 0);
        long day22 = atLocalTime(2026, 12, 22, 9, 0);

        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW, day21));
        assertEquals(Collections.singletonList(101), idsOf(db.getDueVocabulary("2026-12-21")));

        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED, day21 + 1000L));
        assertTrue(db.getDueVocabulary("2026-12-21").isEmpty());
        assertTrue(db.getDueVocabulary("2026-12-23").isEmpty());
        assertEquals(Collections.singletonList(101), idsOf(db.getDueVocabulary("2026-12-24")));

        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW, day22));
        assertEquals(Collections.singletonList(101), idsOf(db.getDueVocabulary("2026-12-22")));
    }

    @Test
    public void orderingPriorityAndNoDuplicates() {
        long reviewOldest = atLocalTime(2026, 12, 20, 9, 0);
        long reviewTie = atLocalTime(2026, 12, 21, 10, 0);
        long reviewNewest = atLocalTime(2026, 12, 22, 10, 0);
        long learnedOldest = atLocalTime(2026, 12, 18, 8, 0);
        long learnedTie = atLocalTime(2026, 12, 20, 12, 0);
        long learnedNotDue = atLocalTime(2026, 12, 22, 12, 0);

        assertTrue(db.saveLearningProgress(105, AppConstants.STATUS_REVIEW, reviewOldest));
        assertTrue(db.saveLearningProgress(202, AppConstants.STATUS_REVIEW, reviewTie));
        assertTrue(db.saveLearningProgress(102, AppConstants.STATUS_REVIEW, reviewTie));
        assertTrue(db.saveLearningProgress(103, AppConstants.STATUS_REVIEW, reviewNewest));
        assertTrue(db.saveLearningProgress(301, AppConstants.STATUS_LEARNED, learnedOldest));
        assertTrue(db.saveLearningProgress(204, AppConstants.STATUS_LEARNED, learnedTie));
        assertTrue(db.saveLearningProgress(104, AppConstants.STATUS_LEARNED, learnedTie));
        assertTrue(db.saveLearningProgress(106, AppConstants.STATUS_LEARNED, learnedNotDue));

        List<Integer> expectedIds = Arrays.asList(105, 102, 202, 103, 301, 104, 204);
        List<Integer> actualIds = idsOf(db.getDueVocabulary("2026-12-24"));
        assertEquals(expectedIds, actualIds);
        Set<Integer> uniqueIds = new HashSet<>(actualIds);
        assertEquals(actualIds.size(), uniqueIds.size());

        // Lưu lặp lại cùng một từ không tạo bản ghi trùng.
        assertTrue(db.saveLearningProgress(105, AppConstants.STATUS_REVIEW, reviewOldest));
        assertEquals(expectedIds, idsOf(db.getDueVocabulary("2026-12-24")));
    }

    @Test
    public void invalidStudyDateThrowsException() {
        String[] invalidDates = {null, "", "2026-02-30", "2026/12/24"};
        for (String invalidDate : invalidDates) {
            try {
                db.getDueVocabulary(invalidDate);
                fail("Expected IllegalArgumentException for date: " + invalidDate);
            } catch (IllegalArgumentException expected) {
                // Hợp lệ
            }
        }
    }

    @Test
    public void repeatedStudySameDayDoesNotDoubleCountDailyGoalAndPreservesOtherData() {
        assertEquals(2, db.getReadableDatabase().getVersion());
        assertTrue(db.addFavorite(101));
        QuizResult quiz = new QuizResult("quiz-37", AppConstants.LEVEL_N5, 1, 10, 9, 1000L);
        assertTrue(db.saveQuizResult(quiz));

        long day21 = atLocalTime(2026, 12, 21, 8, 0);
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW, day21));
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED, day21 + 1000L));
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW, day21 + 2000L));

        assertEquals(1, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(Collections.singletonList("2026-12-21"), db.getStudyDates());
        assertEquals(Collections.singletonList(101), idsOf(db.getDueVocabulary("2026-12-21")));
        assertTrue(db.isFavorite(101));
        QuizResult savedQuiz = db.getQuizResultById("quiz-37");
        assertNotNull(savedQuiz);
        assertEquals(9, savedQuiz.getCorrectCount());

        // Thao tác không phải học từ không được tự ghi nhận vào nhật ký hoặc tiến độ.
        assertTrue(db.addFavorite(102));
        assertTrue(db.saveQuizResult(new QuizResult("quiz-37-extra", AppConstants.LEVEL_N5, 1, 5, 5, 2000L)));
        assertEquals(1, db.getDueVocabulary("2026-12-21").size());
        assertEquals(1, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(1, db.getLearningProgress().size());
        assertEquals(2, db.getReadableDatabase().getVersion());
    }
}
