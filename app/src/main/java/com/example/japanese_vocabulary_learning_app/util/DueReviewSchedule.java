package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.AppConstants;

public final class DueReviewSchedule {
    public static final int LEARNED_REVIEW_INTERVAL_DAYS = 3;

    private DueReviewSchedule() { }

    // Kiểm tra studyDate định dạng yyyy-MM-dd hợp lệ và trả về số ngày lịch liên tục.
    public static long validateStudyDate(String studyDate) {
        if (studyDate == null) {
            throw new IllegalArgumentException("Invalid study date: null");
        }
        return StudyDate.dayNumber(studyDate);
    }

    // Xác định một từ có đến hạn ôn vào ngày studyDate theo ngày lịch địa phương hay không.
    public static boolean isDue(String status, long lastStudiedAt, String studyDate) {
        long targetDayNumber = validateStudyDate(studyDate);
        return isDueForDay(status, lastStudiedAt, targetDayNumber);
    }

    public static boolean isDueForDay(String status, long lastStudiedAt, long targetDayNumber) {
        if (AppConstants.STATUS_REVIEW.equals(status)) {
            return true;
        }
        if (!AppConstants.STATUS_LEARNED.equals(status)) {
            return false;
        }
        long studiedDayNumber = StudyDate.dayNumber(StudyDate.fromTimestamp(lastStudiedAt));
        return studiedDayNumber + LEARNED_REVIEW_INTERVAL_DAYS <= targetDayNumber;
    }
}
