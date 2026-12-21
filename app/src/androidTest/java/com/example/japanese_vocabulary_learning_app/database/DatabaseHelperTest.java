package com.example.japanese_vocabulary_learning_app.database;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {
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

    @Test
    public void seedAndSearch() {
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_N5_LESSONS, db.getLessonsByLevel(AppConstants.LEVEL_N5).size());
        assertEquals(10, db.getVocabularyByLesson(1).size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_N4_VOCABULARY, db.getVocabularyByLevel(AppConstants.LEVEL_N4).size());
        assertEquals("起きる", db.getVocabularyById(101).getJapanese());
        assertEquals(1, db.searchVocabulary("thuc day", "N5", 1).size());
        assertTrue(db.searchVocabulary("かたづける", "N4", 4).size() == 1);
        assertTrue(db.searchVocabulary("かたつける", "N4", 4).isEmpty());
        assertTrue(db.searchVocabulary("おきる", "N4", 1).isEmpty());
        assertNull(db.getVocabularyById(-1));
    }

    @Test
    public void favoriteDoesNotDuplicate() {
        assertFalse(db.isFavorite(101));
        assertTrue(db.addFavorite(101));
        assertTrue(db.addFavorite(101));
        assertEquals(1, db.getFavorites().size());
        assertTrue(db.removeFavorite(101));
        assertTrue(db.getFavorites().isEmpty());
        assertFalse(db.addFavorite(-1));
    }

    @Test
    public void progressCountsDistinctWords() {
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED));
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_LEARNED));
        assertEquals(1, db.getLearnedCount());
        assertTrue(db.saveLearningProgress(101, AppConstants.STATUS_REVIEW));
        assertEquals(0, db.getLearnedCount());
        assertEquals(1, db.getReviewCount());
        assertFalse(db.saveLearningProgress(101, "invalid"));
        assertEquals(1, db.getLearningProgress().size());
    }

    @Test
    public void quizResultIsIdempotent() {
        QuizResult result = new QuizResult("session-one", "N5", 1, 10, 8, 1000L);
        assertTrue(db.saveQuizResult(result));
        assertTrue(db.saveQuizResult(result));
        assertEquals(1, db.getQuizHistory().size());
        assertEquals(80, db.getQuizHistory().get(0).getScorePercent());
        assertFalse(db.saveQuizResult(new QuizResult("session-one", "N5", 1, 10, 9, 1000L)));
        assertFalse(db.saveQuizResult(new QuizResult("bad", "N4", 1, 10, 8, 1000L)));
        assertFalse(db.saveQuizResult(new QuizResult("bad2", "N5", 1, 11, 8, 1000L)));
        assertFalse(db.saveQuizResult(new QuizResult("bad3", "N5", 1, 10, 11, 1000L)));
        assertTrue(db.saveQuizResult(new QuizResult("all", "N4", null, 10, 7, 2000L)));
        assertNull(db.getQuizHistory().get(0).getLessonId());
        assertEquals(2, db.getQuizHistory().size());
    }
}
