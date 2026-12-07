package com.example.japanese_vocabulary_learning_app.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.util.NavigationHelper;

public class HomeActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        setupNavigation();
    }

    private void setupNavigation() {
        NavigationHelper.bind(this, R.id.nav_home);
    }
}
