package com.example.japanese_vocabulary_learning_app.database;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizQuestion;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.QuizQuestionGenerator;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ExpandedVocabularyTest {
    private static final String EXISTING_V2_DB = "expanded_v2_upgrade_test.db";
    private static final String EXISTING_SEEDED_V2_DB = "expanded_v2_content_sync_test.db";
    private Context context;
    private DatabaseHelper db;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(EXISTING_V2_DB);
        context.deleteDatabase(EXISTING_SEEDED_V2_DB);
        ExpandedVocabularySeeder.clearRevisionForTest(context, EXISTING_V2_DB);
        ExpandedVocabularySeeder.clearRevisionForTest(context, EXISTING_SEEDED_V2_DB);
        db = new DatabaseHelper(context, null);
    }

    @After
    public void tearDown() {
        db.close();
        context.deleteDatabase(EXISTING_V2_DB);
        context.deleteDatabase(EXISTING_SEEDED_V2_DB);
        ExpandedVocabularySeeder.clearRevisionForTest(context, EXISTING_V2_DB);
        ExpandedVocabularySeeder.clearRevisionForTest(context, EXISTING_SEEDED_V2_DB);
    }

    private long atNoon(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, 12, 0, 0);
        return calendar.getTimeInMillis();
    }

    @Test
    public void actualCountsAndLessonsByLevel() {
        List<Lesson> n5Lessons = db.getLessonsByLevel(AppConstants.LEVEL_N5);
        List<Lesson> n4Lessons = db.getLessonsByLevel(AppConstants.LEVEL_N4);

        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_N5_LESSONS, n5Lessons.size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_N4_LESSONS, n4Lessons.size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_N5_VOCABULARY,
                db.getVocabularyByLevel(AppConstants.LEVEL_N5).size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_N4_VOCABULARY,
                db.getVocabularyByLevel(AppConstants.LEVEL_N4).size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());

        for (int originalLessonId = 1; originalLessonId <= 4; originalLessonId++) {
            assertEquals(10, db.getVocabularyByLesson(originalLessonId).size());
        }
        for (Lesson lesson : db.getLessonsByLevel(null)) {
            if (lesson.getId() >= ExpandedVocabularySeeder.MIN_EXPANDED_LESSON_ID) {
                int count = db.getVocabularyByLesson(lesson.getId()).size();
                assertTrue("Lesson " + lesson.getId() + " count out of range: " + count,
                        count >= 20 && count <= 30);
            }
        }
    }

    @Test
    public void idsForeignKeysAndUniquenessValid() {
        SQLiteDatabase sqlite = db.getReadableDatabase();
        try (Cursor fkCursor = sqlite.rawQuery("PRAGMA foreign_key_check", null)) {
            assertFalse("Foreign key violation found", fkCursor.moveToFirst());
        }

        List<Vocabulary> allWords = db.getVocabularyByLevel(null);
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, allWords.size());
        Set<Integer> ids = new HashSet<>();
        Set<String> pairs = new HashSet<>();
        Set<Integer> lessonIds = new HashSet<>();
        for (Lesson lesson : db.getLessonsByLevel(null)) {
            lessonIds.add(lesson.getId());
        }
        for (Vocabulary word : allWords) {
            assertTrue("Duplicate ID: " + word.getId(), ids.add(word.getId()));
            assertTrue("Invalid lesson FK: " + word.getLessonId(), lessonIds.contains(word.getLessonId()));
            assertFalse(word.getJapanese().trim().isEmpty());
            assertFalse(word.getHiragana().trim().isEmpty());
            assertFalse(word.getMeaning().trim().isEmpty());
            assertTrue("Duplicate word: " + word.getJapanese() + "/" + word.getHiragana(),
                    pairs.add(word.getJapanese() + "\u0000" + word.getHiragana()));
        }
    }

    @Test
    public void repeatedSeedingIsIdempotent() {
        ExpandedVocabularySeeder.seedFromAsset(context, db.getWritableDatabase());
        ExpandedVocabularySeeder.seedFromAsset(context, db.getWritableDatabase());

        assertEquals(42, db.getLessonsByLevel(null).size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertEquals("起きる", db.getVocabularyById(101).getJapanese());
    }

    @Test
    public void existingV2DatabasePreservesUserDataAndReopenDoesNotDuplicate() {
        db.close();
        SQLiteDatabase oldV2 = context.openOrCreateDatabase(EXISTING_V2_DB, Context.MODE_PRIVATE, null);
        long studiedAt = atNoon(2026, 12, 21);
        try {
            oldV2.execSQL("CREATE TABLE lessons (id INTEGER PRIMARY KEY, level TEXT NOT NULL CHECK(level IN ('N5','N4')), name TEXT NOT NULL, sort_order INTEGER NOT NULL, UNIQUE(level, sort_order))");
            oldV2.execSQL("CREATE TABLE vocabulary (id INTEGER PRIMARY KEY, lesson_id INTEGER NOT NULL REFERENCES lessons(id), japanese TEXT NOT NULL, hiragana TEXT NOT NULL, meaning TEXT NOT NULL, example TEXT NOT NULL DEFAULT '', example_meaning TEXT NOT NULL DEFAULT '', UNIQUE(lesson_id, japanese, hiragana))");
            oldV2.execSQL("CREATE INDEX idx_vocabulary_lesson ON vocabulary(lesson_id)");
            oldV2.execSQL("CREATE TABLE favorites (vocabulary_id INTEGER PRIMARY KEY REFERENCES vocabulary(id), created_at INTEGER NOT NULL)");
            oldV2.execSQL("CREATE TABLE learning_progress (vocabulary_id INTEGER PRIMARY KEY REFERENCES vocabulary(id), status TEXT NOT NULL CHECK(status IN ('learned','review')), last_studied_at INTEGER NOT NULL)");
            oldV2.execSQL("CREATE TABLE quiz_history (id TEXT PRIMARY KEY NOT NULL, level TEXT NOT NULL CHECK(level IN ('N5','N4')), lesson_id INTEGER REFERENCES lessons(id), total_questions INTEGER NOT NULL CHECK(total_questions > 0), correct_count INTEGER NOT NULL CHECK(correct_count >= 0 AND correct_count <= total_questions), finished_at INTEGER NOT NULL CHECK(finished_at > 0))");
            oldV2.execSQL("CREATE INDEX idx_quiz_finished ON quiz_history(finished_at)");
            oldV2.execSQL("CREATE TABLE daily_study_log (vocabulary_id INTEGER NOT NULL REFERENCES vocabulary(id), study_date TEXT NOT NULL, studied_at INTEGER NOT NULL, PRIMARY KEY(vocabulary_id, study_date))");
            oldV2.execSQL("CREATE INDEX idx_daily_study_date ON daily_study_log(study_date)");

            SampleVocabulary.seed(oldV2);
            oldV2.execSQL("INSERT INTO favorites VALUES (101, 1000)");
            oldV2.execSQL("INSERT INTO learning_progress VALUES (101, 'learned', " + studiedAt + ")");
            oldV2.execSQL("INSERT INTO learning_progress VALUES (201, 'review', " + studiedAt + ")");
            oldV2.execSQL("INSERT INTO daily_study_log VALUES (101, '2026-12-21', " + studiedAt + ")");
            oldV2.execSQL("INSERT INTO daily_study_log VALUES (201, '2026-12-21', " + studiedAt + ")");
            oldV2.execSQL("INSERT INTO quiz_history VALUES ('v2-quiz', 'N5', 1, 10, 8, " + studiedAt + ")");
            oldV2.setVersion(2);
        } finally {
            oldV2.close();
        }

        // Lần mở thứ nhất: tự động bổ sung 960 từ và 38 bài học mới, giữ nguyên dữ liệu người dùng.
        db = new DatabaseHelper(context, EXISTING_V2_DB);
        assertEquals(2, db.getWritableDatabase().getVersion());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertEquals(42, db.getLessonsByLevel(null).size());
        assertTrue(db.isFavorite(101));
        assertEquals(1, db.getLearnedCount());
        assertEquals(1, db.getReviewCount());
        assertEquals(2, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(Collections.singletonList(201),
                Collections.singletonList(db.getDueVocabulary("2026-12-21").get(0).getId()));
        assertEquals(8, db.getQuizResultById("v2-quiz").getCorrectCount());

        // Đóng và mở lại mô phỏng khởi động lại ứng dụng: không seed trùng.
        db.close();
        db = new DatabaseHelper(context, EXISTING_V2_DB);
        assertEquals(2, db.getWritableDatabase().getVersion());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertEquals(42, db.getLessonsByLevel(null).size());
        assertTrue(db.isFavorite(101));
        assertEquals(2, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(8, db.getQuizResultById("v2-quiz").getCorrectCount());
    }

    @Test
    public void expandedDataWorksWithSearchFavoritesFlashcardDueAndQuiz() {
        Vocabulary n5Word = db.getVocabularyById(1001);
        Vocabulary n4Word = db.getVocabularyById(2001);
        assertNotNull(n5Word);
        assertNotNull(n4Word);

        assertFalse(db.searchVocabulary(n5Word.getJapanese(), AppConstants.LEVEL_N5, n5Word.getLessonId()).isEmpty());
        assertFalse(db.searchVocabulary(n4Word.getHiragana(), AppConstants.LEVEL_N4, n4Word.getLessonId()).isEmpty());

        assertTrue(db.addFavorite(n5Word.getId()));
        assertTrue(db.isFavorite(n5Word.getId()));

        long studiedAt = atNoon(2026, 12, 21);
        assertTrue(db.saveLearningProgress(n5Word.getId(), AppConstants.STATUS_REVIEW, studiedAt));
        assertTrue(db.saveLearningProgress(n4Word.getId(), AppConstants.STATUS_LEARNED, studiedAt));
        assertEquals(2, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(1, db.getDueVocabulary("2026-12-21").size());
        assertEquals(n5Word.getId(), db.getDueVocabulary("2026-12-21").get(0).getId());
        assertEquals(2, db.getDueVocabulary("2026-12-24").size());

        List<Vocabulary> n5LessonWords = db.getVocabularyByLesson(11);
        List<Vocabulary> n5Pool = db.getVocabularyByLevel(AppConstants.LEVEL_N5);
        List<QuizQuestion> questions = QuizQuestionGenerator.generate(n5LessonWords, n5Pool, 10, new Random(42));
        assertEquals(10, questions.size());

        QuizResult expandedQuiz = new QuizResult("quiz-expanded-11", AppConstants.LEVEL_N5, 11, 10, 9, studiedAt);
        assertTrue(db.saveQuizResult(expandedQuiz));
        assertNotNull(db.getQuizResultById("quiz-expanded-11"));
    }

    @Test
    public void existingSeededV2DatabaseUpdatesContentSafelyWithoutLosingUserData() {
        db.close();
        long studiedAt = atNoon(2026, 12, 21);

        // Mô phỏng DB v2 đã seed đủ 1.000 từ từ phiên bản asset cũ (chưa có revision 2).
        DatabaseHelper seedHelper = new DatabaseHelper(context, EXISTING_SEEDED_V2_DB);
        SQLiteDatabase sqlite = seedHelper.getWritableDatabase();
        sqlite.execSQL("UPDATE lessons SET name = 'Tên bài cũ' WHERE id = 12");
        sqlite.execSQL("UPDATE vocabulary SET lesson_id = 12, meaning = 'nghĩa cũ rất dài có ghi chú biên tập', "
                + "example = '', example_meaning = '' WHERE id = 1001 AND japanese = 'うち'");
        sqlite.execSQL("UPDATE vocabulary SET meaning = 'ngày kế tiếp (cách nói thường thấy trong văn viết)' "
                + "WHERE id = 2036 AND japanese = '翌日'");
        // Kiểm tra chốt an toàn định danh: không ghi đè nếu cùng ID nhưng khác từ tiếng Nhật.
        sqlite.execSQL("INSERT INTO favorites VALUES (1001, 1000)");
        sqlite.execSQL("INSERT INTO learning_progress VALUES (1001, 'review', " + studiedAt + ")");
        sqlite.execSQL("INSERT INTO learning_progress VALUES (2036, 'learned', " + studiedAt + ")");
        sqlite.execSQL("INSERT INTO daily_study_log VALUES (1001, '2026-12-21', " + studiedAt + ")");
        sqlite.execSQL("INSERT INTO daily_study_log VALUES (2036, '2026-12-21', " + studiedAt + ")");
        sqlite.execSQL("INSERT INTO quiz_history VALUES ('seeded-sync-quiz', 'N4', 32, 10, 9, " + studiedAt + ")");
        // Gỡ revision trong prefs để mô phỏng thiết bị cũ nâng cấp APK lên dataset_version = 2.
        ExpandedVocabularySeeder.clearRevisionForTest(context, EXISTING_SEEDED_V2_DB);
        seedHelper.close();

        // Mở lại app: cập nhật an toàn nội dung bài học/từ vựng trong 1 transaction mà giữ nguyên dữ liệu học.
        db = new DatabaseHelper(context, EXISTING_SEEDED_V2_DB);
        assertEquals(2, db.getWritableDatabase().getVersion());
        assertEquals(ExpandedVocabularySeeder.CURRENT_DATASET_REVISION,
                ExpandedVocabularySeeder.getAppliedRevisionForTest(context, EXISTING_SEEDED_V2_DB));
        assertEquals(42, db.getLessonsByLevel(null).size());
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertEquals("Thời gian và lịch", db.getLessonById(12).getName());

        Vocabulary updated1001 = db.getVocabularyById(1001);
        assertEquals(11, updated1001.getLessonId());
        assertEquals("Nhà mình, phía mình", updated1001.getMeaning());
        assertFalse(updated1001.getExample().isEmpty());
        assertFalse(updated1001.getExampleMeaning().isEmpty());

        Vocabulary updated2036 = db.getVocabularyById(2036);
        assertEquals("Ngày hôm sau, ngày kế tiếp", updated2036.getMeaning());

        assertTrue(db.isFavorite(1001));
        assertEquals(1, db.getReviewCount());
        assertEquals(1, db.getLearnedCount());
        assertEquals(2, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(1001, db.getDueVocabulary("2026-12-21").get(0).getId());
        assertEquals(9, db.getQuizResultById("seeded-sync-quiz").getCorrectCount());

        // Kiểm tra chốt chặn định danh (id=1001 bị thay đổi japanese khác trong DB -> seeder phải bỏ qua).
        db.getWritableDatabase().execSQL(
                "UPDATE vocabulary SET japanese = '別の語', meaning = 'Giữ nguyên' WHERE id = 1001"
        );
        ExpandedVocabularySeeder.seedFromAsset(context, db.getWritableDatabase());
        Vocabulary guarded = db.getVocabularyById(1001);
        assertEquals("別の語", guarded.getJapanese());
        assertEquals("Giữ nguyên", guarded.getMeaning());

        // Khôi phục dòng kiểm thử và đóng/mở lại: không nhân đôi dữ liệu.
        db.close();
        db = new DatabaseHelper(context, EXISTING_SEEDED_V2_DB);
        assertEquals(ExpandedVocabularySeeder.TOTAL_EXPECTED_VOCABULARY, db.getVocabularyCount());
        assertEquals(42, db.getLessonsByLevel(null).size());
    }

    @Test
    public void staleRevisionMarkerDoesNotSkipUpdatingOutdatedDatabase() {
        db.close();
        long studiedAt = atNoon(2026, 12, 21);

        // Mô phỏng lỗi marker revision đã ở bản 2 nhưng nội dung DB thực tế vẫn cũ.
        DatabaseHelper seedHelper = new DatabaseHelper(context, EXISTING_SEEDED_V2_DB);
        SQLiteDatabase sqlite = seedHelper.getWritableDatabase();
        sqlite.execSQL("UPDATE lessons SET name = 'Tên bài cũ' WHERE id = 12");
        sqlite.execSQL("UPDATE vocabulary SET lesson_id = 12, meaning = 'nghĩa cũ', example = '', example_meaning = '' "
                + "WHERE id = 1001 AND japanese = 'うち'");
        sqlite.execSQL("UPDATE vocabulary SET meaning = 'nghĩa dài cũ' WHERE id = 2036 AND japanese = '翌日'");
        sqlite.execSQL("INSERT INTO favorites VALUES (1001, 1000)");
        sqlite.execSQL("INSERT INTO learning_progress VALUES (1001, 'review', " + studiedAt + ")");
        sqlite.execSQL("INSERT INTO daily_study_log VALUES (1001, '2026-12-21', " + studiedAt + ")");
        sqlite.execSQL("INSERT INTO quiz_history VALUES ('stale-marker-quiz', 'N5', 12, 5, 4, " + studiedAt + ")");
        ExpandedVocabularySeeder.setRevisionForTest(
                context,
                EXISTING_SEEDED_V2_DB,
                ExpandedVocabularySeeder.CURRENT_DATASET_REVISION
        );
        seedHelper.close();

        db = new DatabaseHelper(context, EXISTING_SEEDED_V2_DB);
        assertEquals(2, db.getWritableDatabase().getVersion());
        assertEquals("Thời gian và lịch", db.getLessonById(12).getName());
        assertEquals(11, db.getVocabularyById(1001).getLessonId());
        assertEquals("Nhà mình, phía mình", db.getVocabularyById(1001).getMeaning());
        assertFalse(db.getVocabularyById(1001).getExample().isEmpty());
        assertEquals("Ngày hôm sau, ngày kế tiếp", db.getVocabularyById(2036).getMeaning());
        assertTrue(db.isFavorite(1001));
        assertEquals(1, db.getReviewCount());
        assertEquals(1, db.getDailyStudiedCount("2026-12-21"));
        assertEquals(4, db.getQuizResultById("stale-marker-quiz").getCorrectCount());
        assertEquals(ExpandedVocabularySeeder.CURRENT_DATASET_REVISION,
                ExpandedVocabularySeeder.getAppliedRevisionForTest(context, EXISTING_SEEDED_V2_DB));
    }
}
