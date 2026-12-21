package com.example.japanese_vocabulary_learning_app.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.widget.Toast;

import androidx.appcompat.content.res.AppCompatResources;

import com.example.japanese_vocabulary_learning_app.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

public final class NavigationHelper {
    private NavigationHelper() { }

    public static void bind(Activity activity, int currentMenuItemId) {
        BottomNavigationView bottomNavigation = activity.findViewById(R.id.bottomNav);
        if (bottomNavigation == null) return;
        applyHomeNavigationStyle(bottomNavigation);
        bottomNavigation.setSelectedItemId(currentMenuItemId);
        bottomNavigation.setOnItemSelectedListener(menuItem -> {
            int menuItemId = menuItem.getItemId();
            if (menuItemId == currentMenuItemId) return true;
            openActivity(activity, menuItemId);
            // Giữ tab hiện tại; màn đích tự đánh dấu tab của mình.
            return false;
        });
    }

    // Đồng bộ cách hiển thị với Home, không thay đổi menu ID hoặc luồng điều hướng.
    private static void applyHomeNavigationStyle(BottomNavigationView navigation) {
        navigation.setBackgroundResource(R.drawable.bg_bottom_nav);
        navigation.setMinimumHeight(navigation.getResources().getDimensionPixelSize(R.dimen.kotoba_nav_min_height));
        navigation.setItemIconSize(navigation.getResources().getDimensionPixelSize(R.dimen.kotoba_nav_icon_size));
        navigation.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
        navigation.setItemActiveIndicatorColor(AppCompatResources.getColorStateList(navigation.getContext(), R.color.kotoba_selected));
        navigation.setItemTextAppearanceActive(R.style.TextAppearance_Kotoba_HomeNavActive);
        navigation.setItemTextAppearanceInactive(R.style.TextAppearance_Kotoba_HomeNavInactive);
        navigation.setItemTextColor(AppCompatResources.getColorStateList(navigation.getContext(), R.color.nav_item_tint));
        navigation.setItemIconTintList(null);
        navigation.getMenu().findItem(R.id.nav_home).setIcon(R.drawable.home_icon_home);
        navigation.getMenu().findItem(R.id.nav_vocabulary).setIcon(R.drawable.home_icon_book);
        navigation.getMenu().findItem(R.id.nav_flashcard).setIcon(R.drawable.home_icon_flash);
        navigation.getMenu().findItem(R.id.nav_quiz).setIcon(R.drawable.home_icon_quiz);
        navigation.getMenu().findItem(R.id.nav_progress).setIcon(R.drawable.home_icon_progress);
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
