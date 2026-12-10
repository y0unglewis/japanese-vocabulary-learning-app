package com.example.japanese_vocabulary_learning_app.ui;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import androidx.appcompat.app.AppCompatActivity;
import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
public class SplashActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openNext = this::navigate;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
    }
    @Override protected void onStart() {
        super.onStart();
        handler.postDelayed(openNext, 800);
    }
    @Override protected void onStop() {
        handler.removeCallbacks(openNext);
        super.onStop();
    }
    private void navigate() {
        if (isFinishing() || isDestroyed()) return;
        boolean completed = getSharedPreferences(AppConstants.PREF_SETTINGS, MODE_PRIVATE)
                .getBoolean(AppConstants.KEY_ONBOARDING_COMPLETE, false);
        startActivity(new Intent(this, completed ? HomeActivity.class : OnboardingActivity.class));
        finish();
    }
}
