package com.example.japanese_vocabulary_learning_app.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DailyStudyLogTest {
    private static final String TEST_DB = "daily_goal_migration_test.db";
    private Context context;
    private DatabaseHelper db;

    @Before public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = new DatabaseHelper(context, null);
    }

    @After public void tearDown() {
        db.close();
        context.deleteDatabase(TEST_DB);
    }

    private long atNoon(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, 12, 0, 0);
        return calendar.getTimeInMillis();
    }

    @Test public void distinctWordsPerDayAndAcrossDays() {
        long first = atNoon(2026, 12, 31);
        long second = atNoon(2027, 1, 1);
        assertEquals(0, db.getDailyStudiedCount("2026-12-31"));
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED, first));
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW, first + 1000));
        assertTrue(db.saveLearningProgress(102, AppConstants.STATUS_LEARNED, first));
        assertEquals(2, db.getDailyStudiedCount("2026-12-31"));
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED, second));
        assertEquals(1, db.getDailyStudiedCount("2027-01-01"));
        assertEquals(2, db.getDailyStudiedCount("2026-12-31"));
        assertEquals(2, db.getLearnedCount());
        assertEquals(Arrays.asList("2026-12-31", "2027-01-01"), db.getStudyDates());
        assertEquals(Collections.singletonList("2027-01-01"),
                db.getStudyDatesBetween("2027-01-01", "2027-01-01"));
        assertTrue(db.getStudyDatesBetween("2027-01-02", "2027-01-08").isEmpty());
    }

    @Test public void invalidActionsAndQuizDoNotCount() {
        assertFalse(db.saveLearningProgress(-1, AppConstants.STATUS_LEARNED));
        assertFalse(db.saveLearningProgress(101, "invalid"));
        assertNotNull(db.getVocabularyById(101));
        assertTrue(db.addFavorite(101));
        assertTrue(db.saveQuizResult(new QuizResult("quiz", "N5", 1, 10, 8, 1000L)));
        assertEquals(0, db.getDailyStudiedCount(StudyDate.today()));
        assertTrue(db.getStudyDates().isEmpty());
    }

    @Test public void journalFailureRollsBackProgress() {
        SQLiteDatabase sqlite = db.getWritableDatabase();
        sqlite.execSQL("CREATE TRIGGER reject_daily_log BEFORE INSERT ON daily_study_log "
                + "BEGIN SELECT RAISE(ABORT, 'test failure'); END");
        try {
            db.saveLearningProgress(101, AppConstants.STATUS_LEARNED);
            fail("Expected SQLite failure");
        } catch (SQLiteException expected) {
            assertEquals(0, db.getLearnedCount());
            assertTrue(db.getLearningProgress().isEmpty());
            assertTrue(db.getStudyDates().isEmpty());
        }
    }

    @Test public void migrationPreservesVersionOneData() {
        db.close();
        context.deleteDatabase(TEST_DB);
        // Tạo database đúng các bảng v1, có dữ liệu cũ do người dùng học.
        SQLiteDatabase old = context.openOrCreateDatabase(TEST_DB, Context.MODE_PRIVATE, null);
        try {
            old.execSQL("CREATE TABLE lessons (id INTEGER PRIMARY KEY, level TEXT NOT NULL CHECK(level IN ('N5','N4')), name TEXT NOT NULL, sort_order INTEGER NOT NULL, UNIQUE(level, sort_order))");
            old.execSQL("CREATE TABLE vocabulary (id INTEGER PRIMARY KEY, lesson_id INTEGER NOT NULL REFERENCES lessons(id), japanese TEXT NOT NULL, hiragana TEXT NOT NULL, meaning TEXT NOT NULL, example TEXT NOT NULL DEFAULT '', example_meaning TEXT NOT NULL DEFAULT '', UNIQUE(lesson_id, japanese, hiragana))");
            old.execSQL("CREATE INDEX idx_vocabulary_lesson ON vocabulary(lesson_id)");
            old.execSQL("CREATE TABLE favorites (vocabulary_id INTEGER PRIMARY KEY REFERENCES vocabulary(id), created_at INTEGER NOT NULL)");
            old.execSQL("CREATE TABLE learning_progress (vocabulary_id INTEGER PRIMARY KEY REFERENCES vocabulary(id), status TEXT NOT NULL CHECK(status IN ('learned','review')), last_studied_at INTEGER NOT NULL)");
            old.execSQL("CREATE TABLE quiz_history (id TEXT PRIMARY KEY NOT NULL, level TEXT NOT NULL CHECK(level IN ('N5','N4')), lesson_id INTEGER REFERENCES lessons(id), total_questions INTEGER NOT NULL CHECK(total_questions > 0), correct_count INTEGER NOT NULL CHECK(correct_count >= 0 AND correct_count <= total_questions), finished_at INTEGER NOT NULL CHECK(finished_at > 0))");
            old.execSQL("CREATE INDEX idx_quiz_finished ON quiz_history(finished_at)");
            SampleVocabulary.seed(old);
            old.execSQL("INSERT INTO favorites VALUES (101, 1000)");
            old.execSQL("INSERT INTO learning_progress VALUES (101, 'learned', 1000)");
            old.execSQL("INSERT INTO quiz_history VALUES ('old-quiz', 'N5', 1, 10, 8, 1000)");
            old.setVersion(1);
        } finally {
            old.close();
        }
        db = new DatabaseHelper(context, TEST_DB);
        assertEquals(2, db.getWritableDatabase().getVersion());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertTrue(db.isFavorite(101));
        assertEquals(1, db.getLearnedCount());
        assertEquals(1000L, db.getLearningProgress().get(0).getLastStudiedAt());
        assertEquals(8, db.getQuizResultById("old-quiz").getCorrectCount());
        assertTrue(db.getStudyDates().isEmpty());
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW));
        db.close();
        db = new DatabaseHelper(context, TEST_DB);
        assertEquals(1, db.getDailyStudiedCount(StudyDate.today()));
        assertEquals(1, db.getReviewCount());
        assertTrue(db.isFavorite(101));
    }
}
