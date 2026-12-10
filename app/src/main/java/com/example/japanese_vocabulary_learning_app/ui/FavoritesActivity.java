package com.example.japanese_vocabulary_learning_app.ui;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.adapter.FavoritesAdapter;
import com.example.japanese_vocabulary_learning_app.database.DatabaseHelper;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class FavoritesActivity extends AppCompatActivity implements FavoritesAdapter.Listener {
    // Một hàng đợi cho các instance: thao tác bỏ lưu vẫn hoàn tất nếu xoay màn hình.
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();
    private DatabaseHelper databaseHelper;
    private FavoritesAdapter adapter;
    private View content, empty, status, retry;
    private TextView count, message;
    private boolean busy;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);
        initViews();
        setupListeners();
    }
    private void initViews() {
        databaseHelper = DatabaseHelper.getInstance(this);
        content = findViewById(R.id.favorites_content);
        empty = findViewById(R.id.favorites_empty);
        status = findViewById(R.id.favorites_status);
        retry = findViewById(R.id.favorites_retry);
        count = findViewById(R.id.favorites_count);
        message = findViewById(R.id.favorites_message);
        RecyclerView list = findViewById(R.id.favorites_list);
        adapter = new FavoritesAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
    }
    private void setupListeners() {
        findViewById(R.id.favorites_back).setOnClickListener(view -> finish());
        findViewById(R.id.favorites_browse).setOnClickListener(view -> {
            startActivity(new Intent(this, LevelSelectionActivity.class));
            finish();
        });
        retry.setOnClickListener(view -> loadFavorites());
    }
    @Override protected void onResume() { super.onResume(); if (!busy) loadFavorites(); }
    private boolean canDisplay() { return !isFinishing() && !isDestroyed(); }
    private void loadFavorites() {
        if (busy) return;
        setBusy(true);
        showStatus(R.string.favorites_loading, false);
        executor.execute(() -> {
            try {
                List<Vocabulary> words = databaseHelper.getFavorites();
                runOnUiThread(() -> displayFavorites(words));
            } catch (RuntimeException exception) { runOnUiThread(this::showLoadError); }
        });
    }
    private void setBusy(boolean value) { busy = value; adapter.setBusy(value); }
    private void displayFavorites(List<Vocabulary> words) {
        if (!canDisplay()) return;
        adapter.setWords(words);
        setBusy(false);
        count.setText(getString(R.string.favorites_count, words.size()));
        status.setVisibility(View.GONE);
        content.setVisibility(words.isEmpty() ? View.GONE : View.VISIBLE);
        empty.setVisibility(words.isEmpty() ? View.VISIBLE : View.GONE);
    }
    private void showStatus(int text, boolean canRetry) {
        content.setVisibility(View.GONE); empty.setVisibility(View.GONE);
        status.setVisibility(View.VISIBLE); message.setText(text);
        retry.setVisibility(canRetry ? View.VISIBLE : View.GONE);
    }
    private void showLoadError() { if (canDisplay()) { setBusy(false); showStatus(R.string.favorites_error, true); } }
    @Override public void onOpen(Vocabulary word) {
        if (busy) return;
        Intent intent = new Intent(this, VocabularyDetailActivity.class);
        intent.putExtra(AppConstants.EXTRA_VOCABULARY, word);
        startActivity(intent);
    }
    @Override public void onRemove(Vocabulary word) {
        if (busy) return;
        setBusy(true);
        executor.execute(() -> {
            boolean removed;
            try { removed = databaseHelper.removeFavorite(word.getId()); } catch (RuntimeException exception) { removed = false; }
            final boolean success = removed;
            try {
                List<Vocabulary> words = databaseHelper.getFavorites();
                runOnUiThread(() -> {
                    if (!canDisplay()) return;
                    displayFavorites(words);
                    if (!success) Toast.makeText(this, R.string.favorites_remove_error, Toast.LENGTH_SHORT).show();
                });
            } catch (RuntimeException exception) { runOnUiThread(this::showLoadError); }
        });
    }
}
