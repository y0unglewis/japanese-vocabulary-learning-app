package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import static org.junit.Assert.*;

public class DailyWordSelectorTest {
    private final Vocabulary first = new Vocabulary(1, 1, "本", "ほん", "sách", "", "");
    private final Vocabulary second = new Vocabulary(2, 1, "水", "みず", "nước", "", "");
    private final Vocabulary third = new Vocabulary(3, 1, "花", "はな", "hoa", "", "");
    private final List<Vocabulary> words = Arrays.asList(first, second, third);

    @Test public void sameDateSelectsSameWord() {
        assertSame(DailyWordSelector.select(words, "2026-12-19"),
                DailyWordSelector.select(words, "2026-12-19"));
    }

    @Test public void nextDayAndYearBoundaryAdvance() {
        assertNotSame(DailyWordSelector.select(words, "2026-12-31"),
                DailyWordSelector.select(words, "2027-01-01"));
        assertEquals(1L, StudyDate.dayNumber("2024-03-01") - StudyDate.dayNumber("2024-02-29"));
    }

    @Test public void emptyAndSingleton() {
        assertNull(DailyWordSelector.select(Collections.emptyList(), "2026-12-19"));
        assertSame(first, DailyWordSelector.select(Collections.singletonList(first), "2026-12-19"));
    }

    @Test public void localDayUsesDeviceTimezone() {
        TimeZone previous = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("GMT+07:00"));
            assertEquals("1970-01-02", StudyDate.fromTimestamp(17 * 60 * 60 * 1000L));
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
            assertEquals("1970-01-01", StudyDate.fromTimestamp(17 * 60 * 60 * 1000L));
        } finally {
            TimeZone.setDefault(previous);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidDateRejected() {
        StudyDate.dayNumber("2026-02-30");
    }
}
