package com.example.japanese_vocabulary_learning_app.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.DueReviewSchedule;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "kotoba.db";
    private static final int DB_VERSION = 2;
    private static final ExecutorService WRITE_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "kotoba-db-writer");
        thread.setDaemon(true);
        return thread;
    });
    private static DatabaseHelper instance;
    private final Context appContext;
    private final String databaseName;

    public static ExecutorService getWriteExecutor() {
        return WRITE_EXECUTOR;
    }

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext(), DB_NAME);
        }
        return instance;
    }

    // Tên null dành cho database in-memory trong kiểm thử.
    DatabaseHelper(Context context, String name) {
        super(context, name, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
        this.databaseName = name;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            // Đồng bộ bộ từ vựng mở rộng idempotent và an toàn cho cả cài đặt mới lẫn DB v2 đã seed.
            ExpandedVocabularySeeder.seedIfNeeded(appContext, db, databaseName);
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createLearningTables(db);
        createProgressTables(db);
        createDailyStudyTable(db);
        SampleVocabulary.seed(db);
    }

    private void createLearningTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE lessons (" +
                "id INTEGER PRIMARY KEY, level TEXT NOT NULL CHECK(level IN ('N5','N4')), " +
                "name TEXT NOT NULL, sort_order INTEGER NOT NULL, UNIQUE(level, sort_order))");
        db.execSQL("CREATE TABLE vocabulary (" +
                "id INTEGER PRIMARY KEY, lesson_id INTEGER NOT NULL REFERENCES lessons(id), " +
                "japanese TEXT NOT NULL, hiragana TEXT NOT NULL, meaning TEXT NOT NULL, " +
                "example TEXT NOT NULL DEFAULT '', example_meaning TEXT NOT NULL DEFAULT '', " +
                "UNIQUE(lesson_id, japanese, hiragana))");
        db.execSQL("CREATE INDEX idx_vocabulary_lesson ON vocabulary(lesson_id)");
    }

    private void createProgressTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE favorites (" +
                "vocabulary_id INTEGER PRIMARY KEY REFERENCES vocabulary(id), " +
                "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE learning_progress (" +
                "vocabulary_id INTEGER PRIMARY KEY REFERENCES vocabulary(id), " +
                "status TEXT NOT NULL CHECK(status IN ('learned','review')), " +
                "last_studied_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE quiz_history (" +
                "id TEXT PRIMARY KEY NOT NULL, level TEXT NOT NULL CHECK(level IN ('N5','N4')), " +
                "lesson_id INTEGER REFERENCES lessons(id), " +
                "total_questions INTEGER NOT NULL CHECK(total_questions > 0), " +
                "correct_count INTEGER NOT NULL CHECK(correct_count >= 0 AND correct_count <= total_questions), " +
                "finished_at INTEGER NOT NULL CHECK(finished_at > 0))");
        db.execSQL("CREATE INDEX idx_quiz_finished ON quiz_history(finished_at)");
    }

    private void createDailyStudyTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE daily_study_log (" +
                "vocabulary_id INTEGER NOT NULL REFERENCES vocabulary(id), " +
                "study_date TEXT NOT NULL, studied_at INTEGER NOT NULL, " +
                "PRIMARY KEY(vocabulary_id, study_date))");
        db.execSQL("CREATE INDEX idx_daily_study_date ON daily_study_log(study_date)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion == 1 && newVersion == 2) {
            // Chỉ thêm nhật ký mới. Không suy diễn dữ liệu ngày học cũ.
            createDailyStudyTable(db);
            return;
        }
        throw new IllegalStateException("Chưa có migration " + oldVersion + " -> " + newVersion);
    }

    public ArrayList<Lesson> getLessonsByLevel(String level) {
        ArrayList<Lesson> lessons = new ArrayList<>();
        String selection = level == null ? null : "level = ?";
        String[] selectionArgs = level == null ? null : new String[]{level};
        try (Cursor cursor = getReadableDatabase().query("lessons", null, selection, selectionArgs,
                null, null, "level DESC, sort_order ASC")) {
            while (cursor.moveToNext()) {
                lessons.add(readLesson(cursor));
            }
        }
        return lessons;
    }

    public Lesson getLessonById(int lessonId) {
        try (Cursor cursor = getReadableDatabase().query("lessons", null, "id = ?",
                new String[]{String.valueOf(lessonId)}, null, null, null)) {
            return cursor.moveToFirst() ? readLesson(cursor) : null;
        }
    }

    public ArrayList<Vocabulary> getVocabularyByLesson(int lessonId) {
        return queryVocabulary("WHERE vocabulary.lesson_id = ?", new String[]{String.valueOf(lessonId)});
    }

    public ArrayList<Vocabulary> getVocabularyByLevel(String level) {
        if (level == null) return queryVocabulary("", null);
        return queryVocabulary("WHERE lesson.level = ?", new String[]{level});
    }

    public Vocabulary getVocabularyById(int vocabularyId) {
        ArrayList<Vocabulary> words = queryVocabulary("WHERE vocabulary.id = ?", new String[]{String.valueOf(vocabularyId)});
        return words.isEmpty() ? null : words.get(0);
    }

    private ArrayList<Vocabulary> queryVocabulary(String whereClause, String[] selectionArgs) {
        ArrayList<Vocabulary> words = new ArrayList<>();
        String sql = "SELECT vocabulary.* FROM vocabulary JOIN lessons AS lesson ON lesson.id = vocabulary.lesson_id "
                + whereClause + " ORDER BY lesson.level DESC, lesson.sort_order, vocabulary.id";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, selectionArgs)) {
            while (cursor.moveToNext()) words.add(readVocabulary(cursor));
        }
        return words;
    }

    // Lọc theo cấp độ/bài, sau đó tìm trong danh sách đã chọn.
    // Chỉ bỏ dấu Latin để không làm mất dấu dakuten trong tiếng Nhật.
    public ArrayList<Vocabulary> searchVocabulary(String keyword, String level, Integer lessonId) {
        ArrayList<Vocabulary> sourceVocabulary;
        if (lessonId != null) {
            Lesson lesson = getLessonById(lessonId);
            if (lesson == null || (level != null && !level.equals(lesson.getLevel()))) {
                return new ArrayList<>();
            }
            sourceVocabulary = getVocabularyByLesson(lessonId);
        } else {
            sourceVocabulary = getVocabularyByLevel(level);
        }
        String normalizedKeyword = normalizeSearchText(keyword);
        if (normalizedKeyword.isEmpty()) return sourceVocabulary;
        ArrayList<Vocabulary> matchingVocabulary = new ArrayList<>();
        for (Vocabulary word : sourceVocabulary) {
            if (normalizeSearchText(word.getJapanese()).contains(normalizedKeyword)
                    || normalizeSearchText(word.getHiragana()).contains(normalizedKeyword)
                    || normalizeSearchText(word.getMeaning()).contains(normalizedKeyword)) {
                matchingVocabulary.add(word);
            }
        }
        return matchingVocabulary;
    }

    private String normalizeSearchText(String value) {
        if (value == null) return "";
        String lowercaseText = value.trim().toLowerCase(Locale.ROOT).replace('đ', 'd');
        String decomposed = Normalizer.normalize(lowercaseText, Normalizer.Form.NFD);
        return Normalizer.normalize(decomposed.replaceAll("(?<=[a-z])\\p{M}+", ""),
                Normalizer.Form.NFC);
    }

    public ArrayList<Vocabulary> getFavorites() {
        ArrayList<Vocabulary> words = new ArrayList<>();
        String sql = "SELECT vocabulary.* FROM vocabulary JOIN favorites AS favorite ON vocabulary.id = favorite.vocabulary_id "
                + "ORDER BY favorite.created_at DESC, vocabulary.id";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, null)) {
            while (cursor.moveToNext()) words.add(readVocabulary(cursor));
        }
        return words;
    }

    public boolean isFavorite(int vocabularyId) {
        return DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM favorites WHERE vocabulary_id = ?",
                new String[]{String.valueOf(vocabularyId)}) > 0;
    }

    public boolean addFavorite(int vocabularyId) {
        if (getVocabularyById(vocabularyId) == null) return false;
        ContentValues values = new ContentValues();
        values.put("vocabulary_id", vocabularyId);
        values.put("created_at", System.currentTimeMillis());
        long insertedRowId = getWritableDatabase().insertWithOnConflict("favorites", null, values,
                SQLiteDatabase.CONFLICT_IGNORE);
        return insertedRowId != -1 || isFavorite(vocabularyId);
    }

    public boolean removeFavorite(int vocabularyId) {
        getWritableDatabase().delete("favorites", "vocabulary_id = ?",
                new String[]{String.valueOf(vocabularyId)});
        return !isFavorite(vocabularyId);
    }

    public boolean saveLearningProgress(int vocabularyId, String status) {
        return saveLearningProgress(vocabularyId, status, System.currentTimeMillis());
    }

    // Timestamp có thể truyền trong kiểm thử database cùng package.
    boolean saveLearningProgress(int vocabularyId, String status, long studiedAt) {
        if (!AppConstants.STATUS_LEARNED.equals(status) && !AppConstants.STATUS_REVIEW.equals(status)) {
            return false;
        }
        if (getVocabularyById(vocabularyId) == null) return false;
        String studyDate = StudyDate.fromTimestamp(studiedAt);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("vocabulary_id", vocabularyId);
            values.put("status", status);
            values.put("last_studied_at", studiedAt);
            if (db.insertWithOnConflict("learning_progress", null, values,
                    SQLiteDatabase.CONFLICT_REPLACE) == -1) return false;

            recordDailyStudy(db, vocabularyId, studyDate, studiedAt);
            // Tiến độ và nhật ký phải được lưu cùng nhau, hoặc rollback cả hai.
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    private void recordDailyStudy(SQLiteDatabase db, int vocabularyId, String studyDate, long studiedAt) {
        String[] selectionArgs = {String.valueOf(vocabularyId), studyDate};
        long existing = DatabaseUtils.longForQuery(db,
                "SELECT COUNT(*) FROM daily_study_log WHERE vocabulary_id = ? AND study_date = ?",
                selectionArgs);
        if (existing > 0) return;

        ContentValues values = new ContentValues();
        values.put("vocabulary_id", vocabularyId);
        values.put("study_date", studyDate);
        values.put("studied_at", studiedAt);
        db.insertOrThrow("daily_study_log", null, values);
    }

    public int getDailyStudiedCount(String studyDate) {
        StudyDate.dayNumber(studyDate);
        return (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM daily_study_log WHERE study_date = ?",
                new String[]{studyDate});
    }

    // API chung cho Streak: mỗi ngày chỉ xuất hiện một lần, tăng dần.
    public ArrayList<String> getStudyDates() {
        return queryStudyDates(null, null);
    }

    public ArrayList<String> getStudyDatesBetween(String startDate, String endDate) {
        if (StudyDate.dayNumber(startDate) > StudyDate.dayNumber(endDate)) {
            throw new IllegalArgumentException("Invalid study date range");
        }
        return queryStudyDates("study_date BETWEEN ? AND ?", new String[]{startDate, endDate});
    }

    private ArrayList<String> queryStudyDates(String selection, String[] selectionArgs) {
        ArrayList<String> dates = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(true, "daily_study_log",
                new String[]{"study_date"}, selection, selectionArgs,
                null, null, "study_date ASC", null)) {
            while (cursor.moveToNext()) dates.add(cursor.getString(0));
        }
        return dates;
    }

    public ArrayList<LearningProgress> getLearningProgress() {
        ArrayList<LearningProgress> progressRecords = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("learning_progress", null,
                null, null, null, null, "last_studied_at DESC")) {
            while (cursor.moveToNext()) {
                progressRecords.add(new LearningProgress(getIntFromCursor(cursor, "vocabulary_id"),
                        getStringFromCursor(cursor, "status"), getLongFromCursor(cursor, "last_studied_at")));
            }
        }
        return progressRecords;
    }

    // Danh sách từ đến hạn ôn vào studyDate: review trước, sau đó learned đủ 3 ngày lịch.
    public ArrayList<Vocabulary> getDueVocabulary(String studyDate) {
        long targetDayNumber = DueReviewSchedule.validateStudyDate(studyDate);
        ArrayList<Vocabulary> dueVocabulary = new ArrayList<>();
        String sql = "SELECT vocabulary.*, progress.status AS progress_status, "
                + "progress.last_studied_at AS progress_last_studied_at "
                + "FROM vocabulary "
                + "JOIN learning_progress AS progress ON vocabulary.id = progress.vocabulary_id "
                + "ORDER BY CASE WHEN progress.status = ? THEN 0 ELSE 1 END ASC, "
                + "progress.last_studied_at ASC, vocabulary.id ASC";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql,
                new String[]{AppConstants.STATUS_REVIEW})) {
            while (cursor.moveToNext()) {
                String status = getStringFromCursor(cursor, "progress_status");
                long lastStudiedAt = getLongFromCursor(cursor, "progress_last_studied_at");
                if (DueReviewSchedule.isDueForDay(status, lastStudiedAt, targetDayNumber)) {
                    dueVocabulary.add(readVocabulary(cursor));
                }
            }
        }
        return dueVocabulary;
    }

    public int getVocabularyCount() {
        return (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM vocabulary", null);
    }

    public int getLearnedCount() {
        return countProgress(AppConstants.STATUS_LEARNED);
    }

    public int getReviewCount() {
        return countProgress(AppConstants.STATUS_REVIEW);
    }

    private int countProgress(String status) {
        return (int) DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM learning_progress WHERE status = ?", new String[]{status});
    }

    public boolean saveQuizResult(QuizResult result) {
        if (!isValidQuizResult(result)) return false;
        ContentValues values = new ContentValues();
        values.put("id", result.getId());
        values.put("level", result.getLevel());
        if (result.getLessonId() == null) values.putNull("lesson_id");
        else values.put("lesson_id", result.getLessonId());
        values.put("total_questions", result.getTotalQuestions());
        values.put("correct_count", result.getCorrectCount());
        values.put("finished_at", result.getFinishedAt());

        long insertedRowId = getWritableDatabase().insertWithOnConflict("quiz_history", null, values,
                SQLiteDatabase.CONFLICT_IGNORE);
        if (insertedRowId != -1) return true;
        // Cùng ID và nội dung là lần lưu lại, không tạo thêm lịch sử.
        QuizResult savedResult = getQuizResultById(result.getId());
        return savedResult != null && isSameQuizResult(savedResult, result);
    }

    private boolean isValidQuizResult(QuizResult result) {
        if (result == null || result.getId() == null || result.getId().trim().isEmpty()
                || result.getFinishedAt() <= 0 || result.getTotalQuestions() <= 0
                || result.getCorrectCount() < 0
                || result.getCorrectCount() > result.getTotalQuestions()) return false;
        String level = result.getLevel();
        if (!AppConstants.LEVEL_N5.equals(level) && !AppConstants.LEVEL_N4.equals(level)) {
            return false;
        }
        Integer lessonId = result.getLessonId();
        if (lessonId != null) {
            Lesson lesson = getLessonById(lessonId);
            if (lesson == null || !level.equals(lesson.getLevel())) return false;
            return result.getTotalQuestions() <= getVocabularyByLesson(lessonId).size();
        }
        return result.getTotalQuestions() <= getVocabularyByLevel(level).size();
    }

    private boolean isSameQuizResult(QuizResult savedResult, QuizResult newResult) {
        return savedResult.getLevel().equals(newResult.getLevel())
                && Objects.equals(savedResult.getLessonId(), newResult.getLessonId())
                && savedResult.getTotalQuestions() == newResult.getTotalQuestions()
                && savedResult.getCorrectCount() == newResult.getCorrectCount()
                && savedResult.getFinishedAt() == newResult.getFinishedAt();
    }

    public QuizResult getQuizResultById(String sessionId) {
        try (Cursor cursor = getReadableDatabase().query("quiz_history", null, "id = ?",
                new String[]{sessionId}, null, null, null)) {
            return cursor.moveToFirst() ? readQuiz(cursor) : null;
        }
    }

    public ArrayList<QuizResult> getQuizHistory() {
        ArrayList<QuizResult> quizResults = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("quiz_history", null,
                null, null, null, null, "finished_at DESC, id")) {
            while (cursor.moveToNext()) quizResults.add(readQuiz(cursor));
        }
        return quizResults;
    }

    private Lesson readLesson(Cursor cursor) {
        return new Lesson(getIntFromCursor(cursor, "id"), getStringFromCursor(cursor, "level"), getStringFromCursor(cursor, "name"),
                getIntFromCursor(cursor, "sort_order"));
    }

    private Vocabulary readVocabulary(Cursor cursor) {
        return new Vocabulary(getIntFromCursor(cursor, "id"), getIntFromCursor(cursor, "lesson_id"),
                getStringFromCursor(cursor, "japanese"), getStringFromCursor(cursor, "hiragana"), getStringFromCursor(cursor, "meaning"),
                getStringFromCursor(cursor, "example"), getStringFromCursor(cursor, "example_meaning"));
    }

    private QuizResult readQuiz(Cursor cursor) {
        int lessonIdColumnIndex = cursor.getColumnIndexOrThrow("lesson_id");
        Integer lessonId = cursor.isNull(lessonIdColumnIndex) ? null : cursor.getInt(lessonIdColumnIndex);
        return new QuizResult(getStringFromCursor(cursor, "id"), getStringFromCursor(cursor, "level"), lessonId,
                getIntFromCursor(cursor, "total_questions"), getIntFromCursor(cursor, "correct_count"),
                getLongFromCursor(cursor, "finished_at"));
    }

    private int getIntFromCursor(Cursor cursor, String column) {
        return cursor.getInt(cursor.getColumnIndexOrThrow(column));
    }

    private long getLongFromCursor(Cursor cursor, String column) {
        return cursor.getLong(cursor.getColumnIndexOrThrow(column));
    }

    private String getStringFromCursor(Cursor cursor, String column) {
        return cursor.getString(cursor.getColumnIndexOrThrow(column));
    }
}
