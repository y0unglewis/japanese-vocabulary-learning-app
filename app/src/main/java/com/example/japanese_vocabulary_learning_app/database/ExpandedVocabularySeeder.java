package com.example.japanese_vocabulary_learning_app.database;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

// Bộ nạp và cập nhật an toàn bộ từ vựng N5/N4 mở rộng từ assets, không ghi đè định danh cũ hay dữ liệu người dùng.
final class ExpandedVocabularySeeder {
    static final String ASSET_FILE_NAME = "vocabulary_expanded.json";
    static final int CURRENT_DATASET_REVISION = 2;
    static final int MIN_EXPANDED_LESSON_ID = 11;
    static final int MIN_EXPANDED_VOCABULARY_ID = 1001;
    static final int EXPECTED_EXPANDED_LESSON_COUNT = 38;
    static final int EXPECTED_EXPANDED_VOCABULARY_COUNT = 960;
    static final int TOTAL_EXPECTED_N5_LESSONS = 21;
    static final int TOTAL_EXPECTED_N4_LESSONS = 21;
    static final int TOTAL_EXPECTED_N5_VOCABULARY = 500;
    static final int TOTAL_EXPECTED_N4_VOCABULARY = 500;
    static final int TOTAL_EXPECTED_VOCABULARY = 1000;

    private static final String PREF_SEED_STATE = "kotoba_seed_state";
    private static final String KEY_REVISION_PREFIX = "expanded_vocab_revision_";

    private ExpandedVocabularySeeder() { }

    static void seedIfNeeded(Context context, SQLiteDatabase db) {
        seedIfNeeded(context, db, null);
    }

    static void seedIfNeeded(Context context, SQLiteDatabase db, String dbName) {
        if (db == null || db.isReadOnly() || context == null) {
            return;
        }
        long expandedLessonCount = DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM lessons WHERE id >= ?",
                new String[]{String.valueOf(MIN_EXPANDED_LESSON_ID)}
        );
        long expandedWordCount = DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM vocabulary WHERE id >= ?",
                new String[]{String.valueOf(MIN_EXPANDED_VOCABULARY_ID)}
        );
        SharedPreferences prefs = dbName == null
                ? null
                : context.getSharedPreferences(PREF_SEED_STATE, Context.MODE_PRIVATE);
        int appliedRevision = prefs == null ? 0 : prefs.getInt(KEY_REVISION_PREFIX + dbName, 0);

        if (dbName != null
                && appliedRevision >= CURRENT_DATASET_REVISION
                && expandedLessonCount >= EXPECTED_EXPANDED_LESSON_COUNT
                && expandedWordCount >= EXPECTED_EXPANDED_VOCABULARY_COUNT
                && hasCurrentDatasetContent(db)) {
            return;
        }

        int syncedRevision = seedFromAsset(context, db);
        if (prefs != null && syncedRevision > 0 && !db.inTransaction()) {
            // Dùng commit() sau khi transaction đã hoàn tất để đảm bảo marker revision chỉ lưu khi DB đã ghi bền vững.
            prefs.edit().putInt(KEY_REVISION_PREFIX + dbName, syncedRevision).commit();
        }
    }

    private static boolean hasCurrentDatasetContent(SQLiteDatabase db) {
        long sentinelLessonMatches = DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM lessons WHERE id = 12 AND name = ?",
                new String[]{"Thời gian và lịch"}
        );
        if (sentinelLessonMatches != 1L) {
            return false;
        }
        long sentinelWordMatches = DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM vocabulary WHERE "
                        + "(id = 1001 AND japanese = 'うち' AND lesson_id = 11 AND example != '') OR "
                        + "(id = 2036 AND japanese = '翌日' AND meaning = ?) OR "
                        + "(id = 2451 AND japanese = '神社' AND example != '')",
                new String[]{"Ngày hôm sau, ngày kế tiếp"}
        );
        return sentinelWordMatches == 3L;
    }

    static void setRevisionForTest(Context context, String dbName, int revision) {
        if (context == null || dbName == null) {
            return;
        }
        context.getSharedPreferences(PREF_SEED_STATE, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_REVISION_PREFIX + dbName, revision)
                .commit();
    }

    static int seedFromAsset(Context context, SQLiteDatabase db) {
        String jsonText = readAssetText(context, ASSET_FILE_NAME);
        try {
            JSONObject root = new JSONObject(jsonText);
            int datasetRevision = root.optInt("dataset_version", 1);
            JSONArray lessons = root.getJSONArray("lessons");
            JSONArray vocabulary = root.getJSONArray("vocabulary");

            db.beginTransaction();
            try {
                syncLessons(db, lessons);
                syncVocabulary(db, vocabulary);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return datasetRevision;
        } catch (JSONException exception) {
            throw new IllegalStateException("Không thể phân tích bộ từ vựng mở rộng", exception);
        }
    }

    static int getAppliedRevisionForTest(Context context, String dbName) {
        if (context == null || dbName == null) {
            return 0;
        }
        return context.getSharedPreferences(PREF_SEED_STATE, Context.MODE_PRIVATE)
                .getInt(KEY_REVISION_PREFIX + dbName, 0);
    }

    static void clearRevisionForTest(Context context, String dbName) {
        if (context == null || dbName == null) {
            return;
        }
        context.getSharedPreferences(PREF_SEED_STATE, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_REVISION_PREFIX + dbName)
                .apply();
    }

    private static void syncLessons(SQLiteDatabase db, JSONArray lessons) throws JSONException {
        for (int index = 0; index < lessons.length(); index++) {
            JSONObject lesson = lessons.getJSONObject(index);
            int id = lesson.getInt("id");
            String level = lesson.getString("level").trim();
            String name = lesson.getString("name").trim();
            int sortOrder = lesson.getInt("sort_order");
            if (id < MIN_EXPANDED_LESSON_ID || name.isEmpty() || sortOrder <= 0) {
                throw new IllegalStateException("Bài học mở rộng không hợp lệ ở vị trí " + index);
            }
            ContentValues values = new ContentValues();
            values.put("id", id);
            values.put("level", level);
            values.put("name", name);
            values.put("sort_order", sortOrder);
            // Không dùng CONFLICT_REPLACE để bảo toàn tuyệt đối khóa ngoại và bài học gốc.
            long inserted = db.insertWithOnConflict("lessons", null, values, SQLiteDatabase.CONFLICT_IGNORE);
            if (inserted == -1L) {
                ContentValues updateValues = new ContentValues();
                updateValues.put("name", name);
                db.update(
                        "lessons",
                        updateValues,
                        "id = ? AND level = ? AND sort_order = ? AND name != ?",
                        new String[]{String.valueOf(id), level, String.valueOf(sortOrder), name}
                );
            }
        }
    }

    private static void syncVocabulary(SQLiteDatabase db, JSONArray vocabulary) throws JSONException {
        Map<Integer, ExistingWord> existingById = loadExistingExpandedWords(db);
        for (int index = 0; index < vocabulary.length(); index++) {
            JSONObject word = vocabulary.getJSONObject(index);
            int id = word.getInt("id");
            int lessonId = word.getInt("lesson_id");
            String japanese = word.getString("japanese").trim();
            String hiragana = word.getString("hiragana").trim();
            String meaning = word.getString("meaning").trim();
            String example = word.optString("example", "").trim();
            String exampleMeaning = word.optString("example_meaning", "").trim();
            if (id < MIN_EXPANDED_VOCABULARY_ID || lessonId < MIN_EXPANDED_LESSON_ID
                    || japanese.isEmpty() || hiragana.isEmpty() || meaning.isEmpty()) {
                throw new IllegalStateException("Từ vựng mở rộng không hợp lệ ở vị trí " + index);
            }

            ExistingWord existing = existingById.get(id);
            if (existing == null) {
                ContentValues values = new ContentValues();
                values.put("id", id);
                values.put("lesson_id", lessonId);
                values.put("japanese", japanese);
                values.put("hiragana", hiragana);
                values.put("meaning", meaning);
                values.put("example", example);
                values.put("example_meaning", exampleMeaning);
                db.insertWithOnConflict("vocabulary", null, values, SQLiteDatabase.CONFLICT_IGNORE);
                continue;
            }

            // Chỉ cập nhật khi trùng cả ID lẫn từ tiếng Nhật để không ghi đè nhầm định danh từ cũ.
            if (!existing.japanese.equals(japanese)) {
                continue;
            }
            if (existing.matchesContent(lessonId, hiragana, meaning, example, exampleMeaning)) {
                continue;
            }
            ContentValues updateValues = new ContentValues();
            updateValues.put("lesson_id", lessonId);
            updateValues.put("hiragana", hiragana);
            updateValues.put("meaning", meaning);
            updateValues.put("example", example);
            updateValues.put("example_meaning", exampleMeaning);
            db.update(
                    "vocabulary",
                    updateValues,
                    "id = ? AND japanese = ?",
                    new String[]{String.valueOf(id), japanese}
            );
        }
    }

    private static Map<Integer, ExistingWord> loadExistingExpandedWords(SQLiteDatabase db) {
        Map<Integer, ExistingWord> existingById = new HashMap<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT id, lesson_id, japanese, hiragana, meaning, example, example_meaning "
                        + "FROM vocabulary WHERE id >= ?",
                new String[]{String.valueOf(MIN_EXPANDED_VOCABULARY_ID)}
        )) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(0);
                existingById.put(id, new ExistingWord(
                        cursor.getInt(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5),
                        cursor.getString(6)
                ));
            }
        }
        return existingById;
    }

    private static String readAssetText(Context context, String fileName) {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.getAssets().open(fileName), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line).append('\n');
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Không thể đọc file asset " + fileName, exception);
        }
        return builder.toString();
    }

    private static final class ExistingWord {
        final int lessonId;
        final String japanese;
        final String hiragana;
        final String meaning;
        final String example;
        final String exampleMeaning;

        ExistingWord(int lessonId, String japanese, String hiragana, String meaning,
                     String example, String exampleMeaning) {
            this.lessonId = lessonId;
            this.japanese = japanese == null ? "" : japanese;
            this.hiragana = hiragana == null ? "" : hiragana;
            this.meaning = meaning == null ? "" : meaning;
            this.example = example == null ? "" : example;
            this.exampleMeaning = exampleMeaning == null ? "" : exampleMeaning;
        }

        boolean matchesContent(int newLessonId, String newHiragana, String newMeaning,
                               String newExample, String newExampleMeaning) {
            return lessonId == newLessonId
                    && hiragana.equals(newHiragana)
                    && meaning.equals(newMeaning)
                    && example.equals(newExample)
                    && exampleMeaning.equals(newExampleMeaning);
        }
    }
}
