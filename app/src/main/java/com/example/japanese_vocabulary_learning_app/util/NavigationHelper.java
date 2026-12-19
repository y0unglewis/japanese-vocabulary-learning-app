package com.example.japanese_vocabulary_learning_app.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.widget.Toast;

import com.example.japanese_vocabulary_learning_app.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public final class NavigationHelper {
    private NavigationHelper() { }

    public static void bind(Activity activity, int currentMenuItemId) {
        BottomNavigationView bottomNavigation = activity.findViewById(R.id.bottomNav);
        bottomNavigation.setSelectedItemId(currentMenuItemId);
        bottomNavigation.setOnItemSelectedListener(menuItem -> {
            int menuItemId = menuItem.getItemId();
            if (menuItemId == currentMenuItemId) return true;
            openActivity(activity, menuItemId);
            // Giữ tab hiện tại; màn đích tự đánh dấu tab của mình.
            return false;
        });
    }

    private static void openActivity(Activity activity, int menuItemId) {
        String destinationActivityName = getDestinationActivityName(menuItemId);
        if (destinationActivityName == null) return;
        Intent intent = new Intent();
        intent.setClassName(activity, activity.getPackageName() + ".ui." + destinationActivityName);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(activity, R.string.feature_not_ready, Toast.LENGTH_SHORT).show();
        }
    }

    private static String getDestinationActivityName(int menuItemId) {
        if (menuItemId == R.id.nav_home) return "HomeActivity";
        if (menuItemId == R.id.nav_vocabulary) return "LevelSelectionActivity";
        if (menuItemId == R.id.nav_flashcard) return "FlashcardDeckActivity";
        if (menuItemId == R.id.nav_quiz) return "QuizSettingsActivity";
        if (menuItemId == R.id.nav_progress) return "LearningProgressActivity";
        return null;
    }
}
