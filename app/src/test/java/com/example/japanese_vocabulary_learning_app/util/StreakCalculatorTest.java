package com.example.japanese_vocabulary_learning_app.util;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StreakCalculatorTest {

    private static final TimeZone TEST_ZONE = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    @Test
    public void zeroDaysReturnsEmptyStreakAndTodayIndex() {
        // 2026-03-11 là Thứ Tư (index 2 khi T2 = 0)
        StreakCalculator.DayKey today = new StreakCalculator.DayKey(2026, 3, 11);
        StreakCalculator.StreakSummary summary =
                StreakCalculator.calculateFromIsoDates(Collections.emptyList(), today, TEST_ZONE);

        assertEquals(0, summary.getCurrentStreak());
        assertEquals(0, summary.getLongestStreak());
        assertFalse(summary.hasStudyHistory());
        assertEquals(2, summary.getTodayWeekIndex());
        assertArrayEquals(new boolean[7], summary.getCurrentWeekStudied());
    }

    @Test
    public void singleDayTodayCountsOne() {
        StreakCalculator.DayKey today = new StreakCalculator.DayKey(2026, 3, 11);
        StreakCalculator.StreakSummary summary = StreakCalculator.calculateFromIsoDates(
                Collections.singletonList("2026-03-11"),
                today,
                TEST_ZONE
        );

        assertEquals(1, summary.getCurrentStreak());
        assertEquals(1, summary.getLongestStreak());
        assertTrue(summary.hasStudyHistory());
        assertArrayEquals(new boolean[]{false, false, true, false, false, false, false},
                summary.getCurrentWeekStudied());
    }

    @Test
    public void multipleSessionsSameDayCountAsOneDay() {
        long morning = epochMillis(2026, 3, 10, 8, 15);
        long afternoon = epochMillis(2026, 3, 10, 14, 30);
        long night = epochMillis(2026, 3, 10, 23, 55);
        long todayNoon = epochMillis(2026, 3, 11, 12, 0);

        List<Long> timestamps = Arrays.asList(morning, afternoon, night, todayNoon);
        StreakCalculator.StreakSummary summary =
                StreakCalculator.calculateFromTimestamps(timestamps, todayNoon, TEST_ZONE);

        assertEquals(2, summary.getCurrentStreak());
        assertEquals(2, summary.getLongestStreak());
    }

    @Test
    public void crossingMidnightPreservesYesterdayStreakAndMissingFullDayBreaksToZero() {
        // Mới sang ngày 2026-03-12, đã học 03-10 và 03-11 -> chuỗi hiện tại vẫn giữ = 2.
        StreakCalculator.StreakSummary afterMidnight = StreakCalculator.calculateFromIsoDates(
                Arrays.asList("2026-03-10", "2026-03-11"),
                new StreakCalculator.DayKey(2026, 3, 12),
                TEST_ZONE
        );
        assertEquals(2, afterMidnight.getCurrentStreak());
        assertEquals(2, afterMidnight.getLongestStreak());

        // Sang ngày 2026-03-13 mà cả ngày 12 không học -> chuỗi hiện tại ngắt về 0, dài nhất vẫn = 2.
        StreakCalculator.StreakSummary missedOneFullDay = StreakCalculator.calculateFromIsoDates(
                Arrays.asList("2026-03-10", "2026-03-11"),
                new StreakCalculator.DayKey(2026, 3, 13),
                TEST_ZONE
        );
        assertEquals(0, missedOneFullDay.getCurrentStreak());
        assertEquals(2, missedOneFullDay.getLongestStreak());
        assertTrue(missedOneFullDay.hasStudyHistory());
    }

    @Test
    public void longestStreakDoesNotDecreaseWhenCurrentStreakBreaksOrRestarts() {
        List<String> dates = Arrays.asList(
                "2026-02-01", "2026-02-02", "2026-02-03", "2026-02-04", "2026-02-05",
                "2026-03-10", "2026-03-11"
        );
        StreakCalculator.StreakSummary restarted = StreakCalculator.calculateFromIsoDates(
                dates,
                new StreakCalculator.DayKey(2026, 3, 11),
                TEST_ZONE
        );
        assertEquals(2, restarted.getCurrentStreak());
        assertEquals(5, restarted.getLongestStreak());

        StreakCalculator.StreakSummary broken = StreakCalculator.calculateFromIsoDates(
                dates,
                new StreakCalculator.DayKey(2026, 3, 13),
                TEST_ZONE
        );
        assertEquals(0, broken.getCurrentStreak());
        assertEquals(5, broken.getLongestStreak());
    }

    @Test
    public void crossesMonthLeapYearAndYearBoundariesCorrectly() {
        // Chuyển năm: 30/12/2025 -> 02/01/2026 (4 ngày liên tiếp)
        StreakCalculator.StreakSummary yearBoundary = StreakCalculator.calculateFromIsoDates(
                Arrays.asList("2025-12-30", "2025-12-31", "2026-01-01", "2026-01-02"),
                new StreakCalculator.DayKey(2026, 1, 2),
                TEST_ZONE
        );
        assertEquals(4, yearBoundary.getCurrentStreak());
        assertEquals(4, yearBoundary.getLongestStreak());

        // Năm thường (2025): 28/02 -> 01/03 là liên tiếp
        StreakCalculator.StreakSummary nonLeapMonth = StreakCalculator.calculateFromIsoDates(
                Arrays.asList("2025-02-28", "2025-03-01"),
                new StreakCalculator.DayKey(2025, 3, 1),
                TEST_ZONE
        );
        assertEquals(2, nonLeapMonth.getCurrentStreak());

        // Năm nhuận (2024): 28/02 -> 29/02 -> 01/03 là 3 ngày liên tiếp
        StreakCalculator.StreakSummary leapMonth = StreakCalculator.calculateFromIsoDates(
                Arrays.asList("2024-02-28", "2024-02-29", "2024-03-01"),
                new StreakCalculator.DayKey(2024, 3, 1),
                TEST_ZONE
        );
        assertEquals(3, leapMonth.getCurrentStreak());
    }

    @Test
    public void crossesWeekBoundaryAndMarksOnlyCurrentWeekMondayFirst() {
        // 2026-03-16 là Thứ Hai, 2026-03-17 là Thứ Ba
        // Tuần trước: 2026-03-14 (T7), 2026-03-15 (CN). Tuần này: 2026-03-16 (T2), 2026-03-17 (T3).
        StreakCalculator.StreakSummary summary = StreakCalculator.calculateFromIsoDates(
                Arrays.asList("2026-03-14", "2026-03-15", "2026-03-16", "2026-03-17", "2026-03-20"),
                new StreakCalculator.DayKey(2026, 3, 17),
                TEST_ZONE
        );
        assertEquals(4, summary.getCurrentStreak());
        assertEquals(1, summary.getTodayWeekIndex());
        // Ngày tương lai 2026-03-20 bị bỏ qua.
        assertArrayEquals(new boolean[]{true, true, false, false, false, false, false},
                summary.getCurrentWeekStudied());
    }

    @Test
    public void ignoresInvalidIsoDates() {
        assertNull(StreakCalculator.DayKey.parseIso(null));
        assertNull(StreakCalculator.DayKey.parseIso("2026-02-30"));
        assertNull(StreakCalculator.DayKey.parseIso("2025-02-29"));
        assertNull(StreakCalculator.DayKey.parseIso("bad-date"));
    }

    private static long epochMillis(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance(TEST_ZONE);
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTimeInMillis();
    }
}
