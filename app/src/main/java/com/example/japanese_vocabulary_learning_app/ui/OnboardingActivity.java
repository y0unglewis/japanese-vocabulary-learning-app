package com.example.japanese_vocabulary_learning_app.ui;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.google.android.material.button.MaterialButton;
public class OnboardingActivity extends AppCompatActivity {
    private final int[] titles = {R.string.onboarding_intro_title, R.string.onboarding_practice_title, R.string.onboarding_progress_title};
    private final int[] descriptions = {R.string.onboarding_intro_desc, R.string.onboarding_practice_desc, R.string.onboarding_progress_desc};
    private final int[] images = {R.drawable.onboarding_intro_cat, R.drawable.onboarding_practice, R.drawable.onboarding_progress};
    private int currentPage;
    private boolean replay;
    private TextView title, description, skip;
    private ImageView illustration;
    private MaterialButton next;
    private View[] dots;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        replay = getIntent().getBooleanExtra(AppConstants.EXTRA_ONBOARDING_REPLAY, false);
        if (savedInstanceState != null) currentPage = Math.max(0, Math.min(2, savedInstanceState.getInt(AppConstants.STATE_ONBOARDING_PAGE, 0)));
        initViews();
        setupListeners();
        displayPage();
    }
    private void initViews() {
        title = findViewById(R.id.onboarding_title);
        description = findViewById(R.id.onboarding_description);
        illustration = findViewById(R.id.onboarding_image);
        skip = findViewById(R.id.onboarding_skip);
        next = findViewById(R.id.onboarding_next);
        dots = new View[]{findViewById(R.id.onboarding_dot_1), findViewById(R.id.onboarding_dot_2), findViewById(R.id.onboarding_dot_3)};
    }
    private void setupListeners() {
        skip.setOnClickListener(view -> completeOnboarding());
        next.setOnClickListener(view -> {
            if (currentPage == titles.length - 1) completeOnboarding();
            else { currentPage++; displayPage(); }
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (currentPage > 0) { currentPage--; displayPage(); }
                else finish();
            }
        });
    }
    private void displayPage() {
        title.setText(titles[currentPage]);
        title.setContentDescription(getString(R.string.onboarding_step, currentPage + 1, titles.length) + ": " + title.getText());
        description.setText(descriptions[currentPage]);
        illustration.setImageResource(images[currentPage]);
        android.view.ViewGroup.LayoutParams imageParams = illustration.getLayoutParams();
        imageParams.height = Math.round((currentPage == 0 ? 246 : 233) * getResources().getDisplayMetrics().density);
        illustration.setLayoutParams(imageParams);
        android.view.ViewGroup.LayoutParams buttonParams = next.getLayoutParams();
        buttonParams.width = currentPage == 0 ? android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                : android.view.ViewGroup.LayoutParams.MATCH_PARENT;
        next.setLayoutParams(buttonParams);
        next.setText(currentPage == 0 ? R.string.onboarding_begin : currentPage == 2 ? R.string.onboarding_start : R.string.onboarding_next);
        for (int index = 0; index < dots.length; index++) {
            boolean active = index == currentPage;
            dots[index].setBackgroundResource(active ? R.drawable.onboarding_dot_active : R.drawable.onboarding_dot_inactive);
            android.view.ViewGroup.LayoutParams params = dots[index].getLayoutParams();
            params.width = Math.round((active ? 22 : 8) * getResources().getDisplayMetrics().density);
            dots[index].setLayoutParams(params);
            dots[index].setVisibility(currentPage == 0 ? View.GONE : View.VISIBLE);
        }
    }
    private void completeOnboarding() {
        if (isFinishing()) return;
        if (!replay) {
            getSharedPreferences(AppConstants.PREF_SETTINGS, MODE_PRIVATE).edit()
                    .putBoolean(AppConstants.KEY_ONBOARDING_COMPLETE, true).apply();
            startActivity(new Intent(this, HomeActivity.class));
        }
        finish();
    }
    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(AppConstants.STATE_ONBOARDING_PAGE, currentPage);
        super.onSaveInstanceState(outState);
    }
}
