package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.model.LearningProgress;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Tính toán thống kê tiến độ Flashcard/Quiz từ dữ liệu thật trong SQLite (T23).
// Không truy cập Android API để viết JUnit test trực tiếp.
public final class ProgressStatsCalculator {

    private ProgressStatsCalculator() {
    }

    public static class OverallStats {
        private final int totalWords;
        private final int learnedCount;
        private final int reviewCount;
        private final int unlearnedCount;
        private final int learnedPercent;

        public OverallStats(int totalWords, int learnedCount, int reviewCount) {
            this.totalWords = Math.max(0, totalWords);
            this.learnedCount = Math.max(0, learnedCount);
            this.reviewCount = Math.max(0, reviewCount);
            this.unlearnedCount = Math.max(0, this.totalWords - this.learnedCount - this.reviewCount);
            this.learnedPercent = calculatePercent(this.learnedCount, this.totalWords);
        }

        public int getTotalWords() {
            return totalWords;
        }

        public int getLearnedCount() {
            return learnedCount;
        }

        public int getReviewCount() {
            return reviewCount;
        }

        public int getUnlearnedCount() {
            return unlearnedCount;
        }

        public int getLearnedPercent() {
            return learnedPercent;
        }
    }

    public static class GroupProgress {
        private final String key;
        private final String title;
        private final String subtitle;
        private final int lessonOrder;
        private final int totalWords;
        private final int learnedCount;
        private final int reviewCount;

        public GroupProgress(String key, String title, String subtitle, int lessonOrder,
                             int totalWords, int learnedCount, int reviewCount) {
            this.key = key;
            this.title = title;
            this.subtitle = subtitle;
            this.lessonOrder = lessonOrder;
            this.totalWords = Math.max(0, totalWords);
            this.learnedCount = Math.max(0, learnedCount);
            this.reviewCount = Math.max(0, reviewCount);
        }

        public String getKey() {
            return key;
        }

        public String getTitle() {
            return title;
        }

        public String getSubtitle() {
            return subtitle;
        }

        public int getLessonOrder() {
            return lessonOrder;
        }

        public int getTotalWords() {
            return totalWords;
        }

        public int getLearnedCount() {
            return learnedCount;
        }

        public int getReviewCount() {
            return reviewCount;
        }

        public int getLearnedPercent() {
            return calculatePercent(learnedCount, totalWords);
        }
    }

    public static class QuizSummaryStats {
        private final int totalAttempts;
        private final int averagePercent;
        private final int bestPercent;
        private final int latestPercent;
        private final boolean hasLatest;
        private final int totalCorrectCount;
        private final int totalQuestionsCount;
        private final int overallAccuracyPercent;

        public QuizSummaryStats(int totalAttempts, int averagePercent, int bestPercent,
                                int latestPercent, boolean hasLatest) {
            this(totalAttempts, averagePercent, bestPercent, latestPercent, hasLatest, 0, 0);
        }

        public QuizSummaryStats(int totalAttempts, int averagePercent, int bestPercent,
                                int latestPercent, boolean hasLatest,
                                int totalCorrectCount, int totalQuestionsCount) {
            this.totalAttempts = totalAttempts;
            this.averagePercent = averagePercent;
            this.bestPercent = bestPercent;
            this.latestPercent = latestPercent;
            this.hasLatest = hasLatest;
            this.totalCorrectCount = Math.max(0, totalCorrectCount);
            this.totalQuestionsCount = Math.max(0, totalQuestionsCount);
            this.overallAccuracyPercent = calculatePercent(this.totalCorrectCount, this.totalQuestionsCount);
        }

        public int getTotalAttempts() {
            return totalAttempts;
        }

        public int getAveragePercent() {
            return averagePercent;
        }

        public int getBestPercent() {
            return bestPercent;
        }

        public int getLatestPercent() {
            return latestPercent;
        }

        public boolean hasLatest() {
            return hasLatest;
        }

        public int getTotalCorrectCount() {
            return totalCorrectCount;
        }

        public int getTotalQuestionsCount() {
            return totalQuestionsCount;
        }

        public int getOverallAccuracyPercent() {
            return overallAccuracyPercent;
        }
    }

    public static int calculatePercent(int part, int total) {
        if (total <= 0 || part <= 0) {
            return 0;
        }
        int clampedPart = Math.min(part, total);
        return (int) Math.round(clampedPart * 100.0 / total);
    }

    public static OverallStats computeOverall(int totalWords, int learnedCount, int reviewCount) {
        return new OverallStats(totalWords, learnedCount, reviewCount);
    }

    public static Map<Integer, String> mapStatusByVocabularyId(List<LearningProgress> records) {
        Map<Integer, String> statusMap = new HashMap<>();
        if (records == null) {
            return statusMap;
        }
        for (LearningProgress record : records) {
            if (record != null) {
                statusMap.put(record.getVocabularyId(), record.getStatus());
            }
        }
        return statusMap;
    }

    public static List<GroupProgress> computeByLevel(List<Lesson> lessons,
                                                     List<Vocabulary> allWords,
                                                     Map<Integer, String> statusByWordId) {
        Map<Integer, String> lessonLevelMap = new HashMap<>();
        Map<String, int[]> countsByLevel = new LinkedHashMap<>();
        if (lessons != null) {
            for (Lesson lesson : lessons) {
                if (lesson == null) continue;
                lessonLevelMap.put(lesson.getId(), lesson.getLevel());
                if (!countsByLevel.containsKey(lesson.getLevel())) {
                    countsByLevel.put(lesson.getLevel(), new int[3]);
                }
            }
        }
        if (allWords != null) {
            for (Vocabulary word : allWords) {
                if (word == null) continue;
                String level = lessonLevelMap.get(word.getLessonId());
                if (level == null) continue;
                int[] counts = countsByLevel.get(level);
                if (counts == null) {
                    counts = new int[3];
                    countsByLevel.put(level, counts);
                }
                counts[0]++;
                String status = statusByWordId == null ? null : statusByWordId.get(word.getId());
                if (AppConstants.STATUS_LEARNED.equals(status)) {
                    counts[1]++;
                } else if (AppConstants.STATUS_REVIEW.equals(status)) {
                    counts[2]++;
                }
            }
        }
        List<GroupProgress> groups = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : countsByLevel.entrySet()) {
            int[] counts = entry.getValue();
            groups.add(new GroupProgress(
                    entry.getKey(),
                    entry.getKey(),
                    "",
                    0,
                    counts[0],
                    counts[1],
                    counts[2]
            ));
        }
        return groups;
    }

    public static List<GroupProgress> computeByLesson(List<Lesson> lessons,
                                                      List<Vocabulary> allWords,
                                                      Map<Integer, String> statusByWordId) {
        Map<Integer, int[]> countsByLesson = new HashMap<>();
        if (allWords != null) {
            for (Vocabulary word : allWords) {
                if (word == null) continue;
                int[] counts = countsByLesson.get(word.getLessonId());
                if (counts == null) {
                    counts = new int[3];
                    countsByLesson.put(word.getLessonId(), counts);
                }
                counts[0]++;
                String status = statusByWordId == null ? null : statusByWordId.get(word.getId());
                if (AppConstants.STATUS_LEARNED.equals(status)) {
                    counts[1]++;
                } else if (AppConstants.STATUS_REVIEW.equals(status)) {
                    counts[2]++;
                }
            }
        }
        List<GroupProgress> groups = new ArrayList<>();
        if (lessons == null) {
            return groups;
        }
        for (Lesson lesson : lessons) {
            if (lesson == null) continue;
            int[] counts = countsByLesson.get(lesson.getId());
            int total = counts == null ? 0 : counts[0];
            int learned = counts == null ? 0 : counts[1];
            int review = counts == null ? 0 : counts[2];
            groups.add(new GroupProgress(
                    lesson.getLevel(),
                    lesson.getName(),
                    lesson.getLevel(),
                    lesson.getSortOrder(),
                    total,
                    learned,
                    review
            ));
        }
        return groups;
    }

    // Đầu vào quizHistory được giả định sắp xếp mới nhất trước (giống DatabaseHelper.getQuizHistory()).
    public static QuizSummaryStats computeQuizSummary(List<QuizResult> quizHistory) {
        if (quizHistory == null || quizHistory.isEmpty()) {
            return new QuizSummaryStats(0, 0, 0, 0, false, 0, 0);
        }
        int validAttempts = 0;
        int sumPercent = 0;
        int totalCorrectCount = 0;
        int totalQuestionsCount = 0;
        int bestPercent = 0;
        int latestPercent = 0;
        long latestFinishedAt = Long.MIN_VALUE;
        boolean hasLatest = false;

        for (QuizResult result : quizHistory) {
            if (result == null || result.getTotalQuestions() <= 0) {
                continue;
            }
            int sessionTotal = result.getTotalQuestions();
            int sessionCorrect = Math.max(0, Math.min(result.getCorrectCount(), sessionTotal));
            int percent = calculatePercent(sessionCorrect, sessionTotal);
            validAttempts++;
            sumPercent += percent;
            totalCorrectCount += sessionCorrect;
            totalQuestionsCount += sessionTotal;
            if (percent > bestPercent) {
                bestPercent = percent;
            }
            if (!hasLatest || result.getFinishedAt() > latestFinishedAt) {
                latestFinishedAt = result.getFinishedAt();
                latestPercent = percent;
                hasLatest = true;
            }
        }
        if (validAttempts == 0) {
            return new QuizSummaryStats(0, 0, 0, 0, false, 0, 0);
        }
        int averagePercent = (int) Math.round(sumPercent * 1.0 / validAttempts);
        return new QuizSummaryStats(validAttempts, averagePercent, bestPercent, latestPercent,
                hasLatest, totalCorrectCount, totalQuestionsCount);
    }
}
