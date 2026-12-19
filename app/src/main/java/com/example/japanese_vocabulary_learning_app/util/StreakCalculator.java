package com.example.japanese_vocabulary_learning_app.util;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

// Tính chuỗi ngày học liên tiếp (Streak - Issue #29).
// Dùng Calendar thay vì java.time.LocalDate để tương thích minSdk 24 khi chưa bật desugaring.
// Lưu ý: chỉ nhận danh sách ngày học thật từ nhật ký chung của #25 (Daily Goal).
public final class StreakCalculator {
    public static final int DAYS_IN_WEEK = 7;

    private StreakCalculator() {
    }

    public static class DayKey implements Comparable<DayKey> {
        private final int year;
        private final int month; // 1..12
        private final int dayOfMonth; // 1..31

        public DayKey(int year, int month, int dayOfMonth) {
            this.year = year;
            this.month = month;
            this.dayOfMonth = dayOfMonth;
        }

        public int getYear() {
            return year;
        }

        public int getMonth() {
            return month;
        }

        public int getDayOfMonth() {
            return dayOfMonth;
        }

        public String toIsoString() {
            return String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, dayOfMonth);
        }

        public DayKey addDays(int deltaDays) {
            Calendar calendar = toCalendar(TimeZone.getDefault());
            calendar.add(Calendar.DAY_OF_MONTH, deltaDays);
            return fromCalendar(calendar);
        }

        private Calendar toCalendar(TimeZone timeZone) {
            Calendar calendar = Calendar.getInstance(timeZone);
            calendar.clear();
            calendar.set(year, month - 1, dayOfMonth, 12, 0, 0);
            return calendar;
        }

        public static DayKey fromCalendar(Calendar calendar) {
            return new DayKey(
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH) + 1,
                    calendar.get(Calendar.DAY_OF_MONTH)
            );
        }

        public static DayKey fromEpochMillis(long epochMillis, TimeZone timeZone) {
            Calendar calendar = Calendar.getInstance(timeZone == null ? TimeZone.getDefault() : timeZone);
            calendar.setTimeInMillis(epochMillis);
            return fromCalendar(calendar);
        }

        public static DayKey parseIso(String isoDate) {
            if (isoDate == null) {
                return null;
            }
            String trimmed = isoDate.trim();
            if (!trimmed.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return null;
            }
            int year = Integer.parseInt(trimmed.substring(0, 4));
            int month = Integer.parseInt(trimmed.substring(5, 7));
            int day = Integer.parseInt(trimmed.substring(8, 10));
            if (month < 1 || month > 12 || day < 1 || day > 31) {
                return null;
            }
            Calendar validator = Calendar.getInstance();
            validator.setLenient(false);
            validator.clear();
            validator.set(year, month - 1, day, 12, 0, 0);
            try {
                validator.getTime();
            } catch (IllegalArgumentException exception) {
                return null;
            }
            return new DayKey(year, month, day);
        }

        @Override
        public int compareTo(DayKey other) {
            if (this.year != other.year) {
                return Integer.compare(this.year, other.year);
            }
            if (this.month != other.month) {
                return Integer.compare(this.month, other.month);
            }
            return Integer.compare(this.dayOfMonth, other.dayOfMonth);
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof DayKey)) return false;
            DayKey key = (DayKey) other;
            return year == key.year && month == key.month && dayOfMonth == key.dayOfMonth;
        }

        @Override
        public int hashCode() {
            int result = year;
            result = 31 * result + month;
            result = 31 * result + dayOfMonth;
            return result;
        }
    }

    public static class StreakSummary {
        private final int currentStreak;
        private final int longestStreak;
        private final boolean[] currentWeekStudied; // index 0 = Thứ 2 .. 6 = Chủ nhật
        private final int todayWeekIndex; // index 0 = Thứ 2 .. 6 = Chủ nhật
        private final boolean hasStudyHistory;

        public StreakSummary(int currentStreak, int longestStreak,
                             boolean[] currentWeekStudied, int todayWeekIndex,
                             boolean hasStudyHistory) {
            this.currentStreak = Math.max(0, currentStreak);
            this.longestStreak = Math.max(0, longestStreak);
            this.currentWeekStudied = currentWeekStudied;
            this.todayWeekIndex = todayWeekIndex;
            this.hasStudyHistory = hasStudyHistory;
        }

        public int getCurrentStreak() {
            return currentStreak;
        }

        public int getLongestStreak() {
            return longestStreak;
        }

        public boolean[] getCurrentWeekStudied() {
            return currentWeekStudied.clone();
        }

        public int getTodayWeekIndex() {
            return todayWeekIndex;
        }

        public boolean hasStudyHistory() {
            return hasStudyHistory;
        }
    }

    public static StreakSummary calculateFromTimestamps(Collection<Long> timestampsMillis,
                                                        long todayMillis,
                                                        TimeZone timeZone) {
        TimeZone zone = timeZone == null ? TimeZone.getDefault() : timeZone;
        Set<DayKey> uniqueDays = new HashSet<>();
        if (timestampsMillis != null) {
            for (Long timestamp : timestampsMillis) {
                if (timestamp != null && timestamp > 0) {
                    uniqueDays.add(DayKey.fromEpochMillis(timestamp, zone));
                }
            }
        }
        DayKey today = DayKey.fromEpochMillis(todayMillis, zone);
        return calculateFromDayKeys(uniqueDays, today, zone);
    }

    public static StreakSummary calculateFromIsoDates(Collection<String> isoDates,
                                                      DayKey today,
                                                      TimeZone timeZone) {
        Set<DayKey> uniqueDays = new HashSet<>();
        if (isoDates != null) {
            for (String isoDate : isoDates) {
                DayKey key = DayKey.parseIso(isoDate);
                if (key != null) {
                    uniqueDays.add(key);
                }
            }
        }
        return calculateFromDayKeys(uniqueDays, today, timeZone == null ? TimeZone.getDefault() : timeZone);
    }

    public static StreakSummary calculateFromDayKeys(Collection<DayKey> studyDays,
                                                     DayKey today,
                                                     TimeZone timeZone) {
        TimeZone zone = timeZone == null ? TimeZone.getDefault() : timeZone;
        Calendar todayCalendar = today.toCalendar(zone);
        int todayWeekIndex = toMondayFirstIndex(todayCalendar.get(Calendar.DAY_OF_WEEK));

        // Chỉ giữ các ngày hợp lệ <= hôm nay và loại trùng nhiều lượt học trong cùng 1 ngày.
        Set<DayKey> validDays = new HashSet<>();
        if (studyDays != null) {
            for (DayKey day : studyDays) {
                if (day != null && day.compareTo(today) <= 0) {
                    validDays.add(day);
                }
            }
        }

        boolean[] weekStudied = buildCurrentWeekFlags(validDays, today, todayWeekIndex);
        if (validDays.isEmpty()) {
            return new StreakSummary(0, 0, weekStudied, todayWeekIndex, false);
        }

        int currentStreak = calculateCurrentStreak(validDays, today);
        int longestStreak = calculateLongestStreak(validDays);
        return new StreakSummary(currentStreak, longestStreak, weekStudied, todayWeekIndex, true);
    }

    private static int calculateCurrentStreak(Set<DayKey> validDays, DayKey today) {
        DayKey anchor;
        if (validDays.contains(today)) {
            anchor = today;
        } else {
            DayKey yesterday = today.addDays(-1);
            if (validDays.contains(yesterday)) {
                anchor = yesterday;
            } else {
                return 0;
            }
        }
        int streak = 0;
        DayKey cursor = anchor;
        while (validDays.contains(cursor)) {
            streak++;
            cursor = cursor.addDays(-1);
        }
        return streak;
    }

    private static int calculateLongestStreak(Set<DayKey> validDays) {
        List<DayKey> sortedDays = new ArrayList<>(validDays);
        Collections.sort(sortedDays);
        int longest = 0;
        int runLength = 0;
        DayKey previousDay = null;
        for (DayKey currentDay : sortedDays) {
            if (previousDay != null && previousDay.addDays(1).equals(currentDay)) {
                runLength++;
            } else {
                runLength = 1;
            }
            if (runLength > longest) {
                longest = runLength;
            }
            previousDay = currentDay;
        }
        return longest;
    }

    private static boolean[] buildCurrentWeekFlags(Set<DayKey> validDays, DayKey today, int todayWeekIndex) {
        boolean[] flags = new boolean[DAYS_IN_WEEK];
        DayKey monday = today.addDays(-todayWeekIndex);
        for (int offset = 0; offset < DAYS_IN_WEEK; offset++) {
            flags[offset] = validDays.contains(monday.addDays(offset));
        }
        return flags;
    }

    // Calendar.MONDAY = 2 .. SATURDAY = 7, SUNDAY = 1 -> 0..6 (Thứ 2 .. Chủ nhật).
    private static int toMondayFirstIndex(int calendarDayOfWeek) {
        return (calendarDayOfWeek + 5) % 7;
    }
}
