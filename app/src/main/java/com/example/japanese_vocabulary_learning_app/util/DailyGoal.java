package com.example.japanese_vocabulary_learning_app.util;

import com.example.japanese_vocabulary_learning_app.AppConstants;

public final class DailyGoal {
    private DailyGoal() { }

    public static int[] options() {
        return new int[]{AppConstants.DEFAULT_DAILY_GOAL, 20, 30};
    }

    public static int normalizeTarget(int target) {
        for (int option : options()) {
            if (target == option) return target;
        }
        return AppConstants.DEFAULT_DAILY_GOAL;
    }

    public static int progress(int studiedCount, int target) {
        return Math.min(Math.max(studiedCount, 0), normalizeTarget(target));
    }

    public static int remaining(int studiedCount, int target) {
        return normalizeTarget(target) - progress(studiedCount, target);
    }
}
