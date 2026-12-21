package com.example.japanese_vocabulary_learning_app.ui;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.util.StudyDate;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

// Kiểm thử hồi quy lifecycle thực tế khi Activity được tạo lại đúng lúc đang lưu DB (không thêm độ trễ giả vào production).
@RunWith(AndroidJUnit4.class)
public class SaveLifecycleRegressionTest {
    private Context context;
    private DatabaseHelper databaseHelper;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        databaseHelper = DatabaseHelper.getInstance(context);
        FlashcardStudyActivity.clearPendingSaveResultsForTest();
    }

    @After
    public void tearDown() {
        FlashcardStudyActivity.clearPendingSaveResultsForTest();
    }

    @Test
    public void quizActivityCompletesSaveAndOpensResultOnceWhenRecreatedMidSave() throws Exception {
        Set<String> existingQuizIds = loadQuizIds();
        Lesson lesson = databaseHelper.getLessonById(1);
        Intent intent = new Intent(context, QuizActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, AppConstants.LEVEL_N5);
        intent.putExtra(AppConstants.EXTRA_LESSON, lesson);
        intent.putExtra(AppConstants.EXTRA_QUIZ_QUESTION_COUNT, 2);

        CountDownLatch gateEntered = new CountDownLatch(1);
        CountDownLatch releaseGate = new CountDownLatch(1);

        try (ActivityScenario<QuizActivity> scenario = ActivityScenario.launch(intent)) {
            waitForQuizReady(scenario);

            // Trả lời câu 1 và chuyển sang câu 2.
            scenario.onActivity(activity -> {
                LinearLayout options = activity.findViewById(R.id.layoutOptions);
                options.getChildAt(0).findViewById(R.id.cardOption).performClick();
                activity.findViewById(R.id.btnNext).performClick();
            });
            waitForQuestionCounter(scenario, "2 / 2");

            // Chặn tạm shared write executor CHỈ TRONG TEST để mô phỏng chính xác khoảnh khắc xoay màn hình lúc đang lưu.
            DatabaseHelper.getWriteExecutor().execute(() -> {
                gateEntered.countDown();
                try {
                    releaseGate.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
            assertTrue(gateEntered.await(5, TimeUnit.SECONDS));

            // Trả lời câu cuối và bấm "Xem kết quả" khi write executor đang bận.
            scenario.onActivity(activity -> {
                LinearLayout options = activity.findViewById(R.id.layoutOptions);
                options.getChildAt(0).findViewById(R.id.cardOption).performClick();
                activity.findViewById(R.id.btnNext).performClick();
            });

            // Tái tạo Activity ngay lúc isFinishingQuiz = true, sau đó thả latch cho writer chạy tiếp.
            scenario.recreate();
            releaseGate.countDown();
            drainWriteExecutor();

            long deadline = System.currentTimeMillis() + 5000L;
            while (System.currentTimeMillis() < deadline && scenario.getState() != Lifecycle.State.DESTROYED) {
                Thread.sleep(100);
            }
            assertEquals("QuizActivity must finish after resumed save instead of staying stuck",
                    Lifecycle.State.DESTROYED, scenario.getState());
        } finally {
            releaseGate.countDown();
            drainWriteExecutor();
        }

        Set<String> newQuizIds = loadQuizIds();
        newQuizIds.removeAll(existingQuizIds);
        try {
            assertEquals("Recreated Quiz save must insert exactly one quiz_history row", 1, newQuizIds.size());
        } finally {
            for (String quizId : newQuizIds) {
                databaseHelper.getWritableDatabase().delete("quiz_history", "id = ?", new String[]{quizId});
            }
        }
    }

    @Test
    public void flashcardStudyActivityResumesPendingSaveAfterRecreationWithoutDuplicateDailyGoal() throws Exception {
        Lesson lesson = databaseHelper.getLessonById(2);
        int targetWordId = databaseHelper.getVocabularyByLesson(lesson.getId()).get(0).getId();
        String today = StudyDate.today();
        ProgressSnapshot priorProgress = snapshotProgress(targetWordId);
        Long priorDailyStudiedAt = snapshotDailyLog(targetWordId, today);
        int dailyGoalBefore = databaseHelper.getDailyStudiedCount(today);
        int expectedDailyAfter = priorDailyStudiedAt == null ? dailyGoalBefore + 1 : dailyGoalBefore;

        Intent intent = new Intent(context, FlashcardStudyActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, AppConstants.LEVEL_N5);
        intent.putExtra(AppConstants.EXTRA_LESSON, lesson);
        intent.putExtra(AppConstants.EXTRA_SHUFFLE, false);
        intent.putExtra(AppConstants.EXTRA_LIMIT, 2);
        intent.putExtra(AppConstants.EXTRA_FRONT_MEANING, false);
        intent.putExtra(AppConstants.EXTRA_REVIEW_ONLY, false);

        CountDownLatch gateEntered = new CountDownLatch(1);
        CountDownLatch releaseGate = new CountDownLatch(1);
        try (ActivityScenario<FlashcardStudyActivity> scenario = ActivityScenario.launch(intent)) {
            waitForFlashcardReady(scenario);

            // Chặn tạm write executor để xoay màn hình đúng lúc thao tác lưu đang chờ.
            DatabaseHelper.getWriteExecutor().execute(() -> {
                gateEntered.countDown();
                try {
                    releaseGate.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            });
            assertTrue(gateEntered.await(5, TimeUnit.SECONDS));

            scenario.onActivity(activity -> {
                activity.findViewById(R.id.cardFlashcardContent).performClick();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.layoutBack).getVisibility());
                activity.findViewById(R.id.btnMarkLearned).performClick();
                assertFalse("btnClose must stay disabled while saving",
                        activity.findViewById(R.id.btnClose).isEnabled());
            });

            // Tái tạo Activity khi thao tác lưu đang chờ, sau đó thả latch.
            scenario.recreate();
            releaseGate.countDown();
            drainWriteExecutor();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            String[] counterAfter = new String[1];
            boolean[] closeEnabledAfter = new boolean[1];
            scenario.onActivity(activity -> {
                TextView tvCounter = activity.findViewById(R.id.tvCounter);
                counterAfter[0] = tvCounter.getText().toString();
                closeEnabledAfter[0] = activity.findViewById(R.id.btnClose).isEnabled();
            });
            assertEquals("Card must advance to 2 / 2 after pending save commits", "2 / 2", counterAfter[0]);
            assertTrue("btnClose must re-enable after save completes", closeEnabledAfter[0]);
            assertEquals("Daily Goal must not double-count on recreate",
                    expectedDailyAfter, databaseHelper.getDailyStudiedCount(today));
        } finally {
            releaseGate.countDown();
            drainWriteExecutor();
            restoreProgress(targetWordId, priorProgress);
            restoreDailyLog(targetWordId, today, priorDailyStudiedAt);
        }
    }

    @Test
    public void flashcardStudyActivityRecoversWhenPendingSaveResultIsLostOnRestore() throws Exception {
        Lesson lesson = databaseHelper.getLessonById(2);
        int targetWordId = databaseHelper.getVocabularyByLesson(lesson.getId()).get(0).getId();
        String today = StudyDate.today();
        ProgressSnapshot priorProgress = snapshotProgress(targetWordId);
        Long priorDailyStudiedAt = snapshotDailyLog(targetWordId, today);
        int dailyCountBefore = databaseHelper.getDailyStudiedCount(today);

        Intent intent = new Intent(context, FlashcardStudyActivity.class);
        intent.putExtra(AppConstants.EXTRA_LEVEL, AppConstants.LEVEL_N5);
        intent.putExtra(AppConstants.EXTRA_LESSON, lesson);
        intent.putExtra(AppConstants.EXTRA_SHUFFLE, false);
        intent.putExtra(AppConstants.EXTRA_LIMIT, 2);
        intent.putExtra(AppConstants.EXTRA_FRONT_MEANING, false);
        intent.putExtra(AppConstants.EXTRA_REVIEW_ONLY, false);

        try (ActivityScenario<FlashcardStudyActivity> scenario = ActivityScenario.launch(intent)) {
            waitForFlashcardReady(scenario);

            scenario.onActivity(activity -> {
                activity.findViewById(R.id.cardFlashcardContent).performClick();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.layoutBack).getVisibility());

                // Giả lập tiến trình bị hủy làm mất PENDING_SAVE_RESULTS nhưng savedInstanceState vẫn giữ token đang lưu.
                activity.setPendingSaveForTest("lost-pending-save-token", targetWordId, 0, AppConstants.STATUS_LEARNED);
                assertFalse("btnClose must be disabled while pending save is active",
                        activity.findViewById(R.id.btnClose).isEnabled());
                assertFalse("btnMarkLearned must be disabled while pending save is active",
                        activity.findViewById(R.id.btnMarkLearned).isEnabled());
                assertFalse("btnMarkReview must be disabled while pending save is active",
                        activity.findViewById(R.id.btnMarkReview).isEnabled());
                assertFalse("cardFlashcard must be disabled while pending save is active",
                        activity.findViewById(R.id.cardFlashcard).isEnabled());
                assertFalse("cardFlashcardContent must be disabled while pending save is active",
                        activity.findViewById(R.id.cardFlashcardContent).isEnabled());
            });

            scenario.recreate();
            waitForFlashcardReady(scenario);
            drainWriteExecutor();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            scenario.onActivity(activity -> {
                assertTrue("btnClose must re-enable when pending save result is lost",
                        activity.findViewById(R.id.btnClose).isEnabled());
                assertTrue("btnMarkLearned must re-enable when pending save result is lost",
                        activity.findViewById(R.id.btnMarkLearned).isEnabled());
                assertTrue("btnMarkReview must re-enable when pending save result is lost",
                        activity.findViewById(R.id.btnMarkReview).isEnabled());
                assertTrue("cardFlashcard must re-enable when pending save result is lost",
                        activity.findViewById(R.id.cardFlashcard).isEnabled());
                assertTrue("cardFlashcardContent must re-enable when pending save result is lost",
                        activity.findViewById(R.id.cardFlashcardContent).isEnabled());
                assertTrue("btnNext must re-enable when pending save result is lost",
                        activity.findViewById(R.id.btnNext).isEnabled());
                assertTrue("btnShuffle must re-enable when pending save result is lost",
                        activity.findViewById(R.id.btnShuffle).isEnabled());

                TextView tvCounter = activity.findViewById(R.id.tvCounter);
                assertEquals("Must stay on card 1 / 2 without fabricating success",
                        "1 / 2", tvCounter.getText().toString());
                assertEquals("Card must remain on back side before user acts again",
                        View.VISIBLE, activity.findViewById(R.id.layoutBack).getVisibility());

                activity.findViewById(R.id.cardFlashcardContent).performClick();
                assertEquals("Card tap must work again after recovery",
                        View.VISIBLE, activity.findViewById(R.id.layoutFront).getVisibility());
            });

            assertEquals("Daily Goal must not change when pending save result is lost",
                    dailyCountBefore, databaseHelper.getDailyStudiedCount(today));
            ProgressSnapshot progressAfter = snapshotProgress(targetWordId);
            if (priorProgress == null) {
                assertEquals("learning_progress must remain absent", null, progressAfter);
            } else {
                assertEquals("learning_progress status must remain unchanged",
                        priorProgress.status, progressAfter.status);
                assertEquals("learning_progress timestamp must remain unchanged",
                        priorProgress.lastStudiedAt, progressAfter.lastStudiedAt);
            }
            assertEquals("daily_study_log must remain unchanged",
                    priorDailyStudiedAt, snapshotDailyLog(targetWordId, today));
        } finally {
            restoreProgress(targetWordId, priorProgress);
            restoreDailyLog(targetWordId, today, priorDailyStudiedAt);
        }
    }

    private void waitForQuizReady(ActivityScenario<QuizActivity> scenario) throws InterruptedException {
        waitForQuestionCounter(scenario, "1 / 2");
    }

    private void waitForQuestionCounter(ActivityScenario<QuizActivity> scenario, String expectedSuffix)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000L;
        boolean[] ready = {false};
        while (System.currentTimeMillis() < deadline) {
            scenario.onActivity(activity -> {
                TextView tvCounter = activity.findViewById(R.id.tvCounter);
                ready[0] = tvCounter != null && tvCounter.getText().toString().contains(expectedSuffix);
            });
            if (ready[0]) return;
            Thread.sleep(50);
        }
        assertTrue("Timed out waiting for Quiz counter: " + expectedSuffix, ready[0]);
    }

    private void waitForFlashcardReady(ActivityScenario<FlashcardStudyActivity> scenario) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000L;
        boolean[] ready = {false};
        while (System.currentTimeMillis() < deadline) {
            scenario.onActivity(activity -> {
                TextView tvCounter = activity.findViewById(R.id.tvCounter);
                ready[0] = tvCounter != null && "1 / 2".equals(tvCounter.getText().toString());
            });
            if (ready[0]) return;
            Thread.sleep(50);
        }
        assertTrue("Timed out waiting for Flashcard 1 / 2", ready[0]);
    }

    private void drainWriteExecutor() throws InterruptedException {
        CountDownLatch drained = new CountDownLatch(1);
        DatabaseHelper.getWriteExecutor().execute(drained::countDown);
        assertTrue("Write executor did not drain", drained.await(5, TimeUnit.SECONDS));
    }

    private Set<String> loadQuizIds() {
        Set<String> ids = new HashSet<>();
        List<QuizResult> history = databaseHelper.getQuizHistory();
        for (QuizResult result : history) {
            ids.add(result.getId());
        }
        return ids;
    }

    private ProgressSnapshot snapshotProgress(int wordId) {
        try (Cursor c = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT status, last_studied_at FROM learning_progress WHERE vocabulary_id = ?",
                new String[]{String.valueOf(wordId)})) {
            if (c.moveToFirst()) {
                return new ProgressSnapshot(c.getString(0), c.getLong(1));
            }
            return null;
        }
    }

    private void restoreProgress(int wordId, ProgressSnapshot snapshot) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        if (snapshot == null) {
            db.delete("learning_progress", "vocabulary_id = ?", new String[]{String.valueOf(wordId)});
        } else {
            db.execSQL("UPDATE learning_progress SET status = ?, last_studied_at = ? WHERE vocabulary_id = ?",
                    new Object[]{snapshot.status, snapshot.lastStudiedAt, wordId});
        }
    }

    private Long snapshotDailyLog(int wordId, String studyDate) {
        try (Cursor c = databaseHelper.getReadableDatabase().rawQuery(
                "SELECT studied_at FROM daily_study_log WHERE vocabulary_id = ? AND study_date = ?",
                new String[]{String.valueOf(wordId), studyDate})) {
            return c.moveToFirst() ? c.getLong(0) : null;
        }
    }

    private void restoreDailyLog(int wordId, String studyDate, Long studiedAt) {
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        if (studiedAt == null) {
            db.delete("daily_study_log", "vocabulary_id = ? AND study_date = ?",
                    new String[]{String.valueOf(wordId), studyDate});
        } else {
            db.execSQL("UPDATE daily_study_log SET studied_at = ? WHERE vocabulary_id = ? AND study_date = ?",
                    new Object[]{studiedAt, wordId, studyDate});
        }
    }

    private static final class ProgressSnapshot {
        final String status;
        final long lastStudiedAt;

        ProgressSnapshot(String status, long lastStudiedAt) {
            this.status = status;
            this.lastStudiedAt = lastStudiedAt;
        }
    }
}
