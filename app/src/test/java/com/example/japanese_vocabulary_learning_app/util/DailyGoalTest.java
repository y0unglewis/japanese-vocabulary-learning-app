package com.example.japanese_vocabulary_learning_app.util;

import org.junit.Test;
import static org.junit.Assert.*;

public class DailyGoalTest {
    @Test public void supportsOnlyAllowedTargets() {
        assertArrayEquals(new int[]{10, 20, 30}, DailyGoal.options());
        assertEquals(10, DailyGoal.normalizeTarget(-1));
        assertEquals(10, DailyGoal.normalizeTarget(15));
        assertEquals(20, DailyGoal.normalizeTarget(20));
        assertEquals(30, DailyGoal.normalizeTarget(30));
    }

    @Test public void progressClampedButCountNotChanged() {
        assertEquals(0, DailyGoal.progress(0, 10));
        assertEquals(5, DailyGoal.progress(5, 10));
        assertEquals(10, DailyGoal.progress(14, 10));
        assertEquals(20, DailyGoal.progress(24, 20));
    }

    @Test public void remainingNeverNegative() {
        assertEquals(10, DailyGoal.remaining(0, 10));
        assertEquals(7, DailyGoal.remaining(3, 10));
        assertEquals(0, DailyGoal.remaining(12, 10));
    }
}
