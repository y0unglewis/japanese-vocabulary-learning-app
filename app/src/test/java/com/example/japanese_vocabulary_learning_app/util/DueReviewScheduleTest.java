package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.AppConstants;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DueReviewScheduleTest {
    private long atLocalTime(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTimeInMillis();
    }

    @Test
    public void unlearnedOrUnknownStatusIsNotDue() {
        long studiedAt = atLocalTime(2026, 12, 1, 9, 0);
        assertFalse(DueReviewSchedule.isDue(null, studiedAt, "2026-12-24"));
        assertFalse(DueReviewSchedule.isDue("", studiedAt, "2026-12-24"));
        assertFalse(DueReviewSchedule.isDue("unknown", studiedAt, "2026-12-24"));
    }

    @Test
    public void reviewStatusIsDueImmediately() {
        long studiedAt = atLocalTime(2026, 12, 21, 22, 30);
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_REVIEW, studiedAt, "2026-12-21"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_REVIEW, studiedAt, "2026-12-24"));
    }

    @Test
    public void learnedStatusUsesCalendarDayRuleOfThreeDays() {
        long studiedLateNight = atLocalTime(2026, 12, 21, 23, 55);
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, studiedLateNight, "2026-12-21"));
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, studiedLateNight, "2026-12-22"));
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, studiedLateNight, "2026-12-23"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, studiedLateNight, "2026-12-24"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, studiedLateNight, "2026-12-25"));
    }

    @Test
    public void learnedDueDatesAcrossMonthAndLeapYearBoundaries() {
        long jan29 = atLocalTime(2026, 1, 29, 12, 0);
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, jan29, "2026-01-31"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, jan29, "2026-02-01"));

        long leapFeb27 = atLocalTime(2024, 2, 27, 12, 0);
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, leapFeb27, "2024-02-29"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, leapFeb27, "2024-03-01"));

        long nonLeapFeb27 = atLocalTime(2026, 2, 27, 12, 0);
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, nonLeapFeb27, "2026-03-01"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, nonLeapFeb27, "2026-03-02"));
    }

    @Test
    public void learnedDueDatesAcrossYearBoundary() {
        long dec29 = atLocalTime(2026, 12, 29, 12, 0);
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, dec29, "2026-12-31"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, dec29, "2027-01-01"));

        long dec30 = atLocalTime(2026, 12, 30, 12, 0);
        assertFalse(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, dec30, "2027-01-01"));
        assertTrue(DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, dec30, "2027-01-02"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nullStudyDateThrowsException() {
        DueReviewSchedule.validateStudyDate(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void emptyStudyDateThrowsException() {
        DueReviewSchedule.validateStudyDate("");
    }

    @Test(expected = IllegalArgumentException.class)
    public void impossibleCalendarDateThrowsException() {
        DueReviewSchedule.isDue(AppConstants.STATUS_REVIEW, 0L, "2026-02-30");
    }

    @Test(expected = IllegalArgumentException.class)
    public void wrongFormatDateThrowsException() {
        DueReviewSchedule.isDue(AppConstants.STATUS_LEARNED, 0L, "21-12-2026");
    }
}
