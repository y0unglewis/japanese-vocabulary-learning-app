package com.example.japanese_vocabulary_learning_app.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.widget.Toast;

import com.example.japanese_vocabulary_learning_app.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public final class NavigationHelper {
    private NavigationHelper() { }

    public static void bind(Activity activity, int currentItem) {
        BottomNavigationView navigation = activity.findViewById(R.id.bottomNav);
        navigation.setSelectedItemId(currentItem);
        navigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == currentItem) return true;
            open(activity, id);
            // Giữ tab hiện tại; màn đích tự đánh dấu tab của mình.
            return false;
        });
    }

    private static void open(Activity activity, int id) {
        String destination = destinationName(id);
        if (destination == null) return;
        Intent intent = new Intent();
        intent.setClassName(activity, activity.getPackageName() + ".ui." + destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    private static String destinationName(int id) {
        if (id == R.id.nav_home) return "HomeActivity";
        if (id == R.id.nav_vocabulary) return "LevelSelectionActivity";
        if (id == R.id.nav_flashcard) return "FlashcardDeckActivity";
        if (id == R.id.nav_quiz) return "QuizSettingsActivity";
        if (id == R.id.nav_progress) return "LearningProgressActivity";
        return null;
    }
}
