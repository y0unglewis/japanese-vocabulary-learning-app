package com.example.japanese_vocabulary_learning_app.adapter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import java.util.ArrayList;
import java.util.List;
public class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.WordHolder> {
    public interface Listener { void onOpen(Vocabulary word); void onRemove(Vocabulary word); }
    private final List<Vocabulary> words = new ArrayList<>();
    private final Listener listener;
    private boolean busy;
    public FavoritesAdapter(Listener listener) { this.listener = listener; }
    public void setWords(List<Vocabulary> newWords) { words.clear(); words.addAll(newWords); notifyDataSetChanged(); }
    public void setBusy(boolean busy) { this.busy = busy; notifyDataSetChanged(); }
    @NonNull @Override public WordHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new WordHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_favorites_word, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull WordHolder holder, int position) {
        Vocabulary word = words.get(position);
        holder.japanese.setText(word.getJapanese());
        holder.hiragana.setText(word.getHiragana());
        holder.meaning.setText(word.getMeaning());
        holder.remove.setEnabled(!busy);
        holder.itemView.setEnabled(!busy);
        holder.itemView.setOnClickListener(view -> { if (!busy) listener.onOpen(word); });
        holder.remove.setOnClickListener(view -> { if (!busy) listener.onRemove(word); });
    }
    @Override public int getItemCount() { return words.size(); }
    static class WordHolder extends RecyclerView.ViewHolder {
        final TextView japanese, hiragana, meaning;
        final ImageButton remove;
        WordHolder(View itemView) {
            super(itemView);
            japanese = itemView.findViewById(R.id.favorites_word_japanese);
            hiragana = itemView.findViewById(R.id.favorites_word_hiragana);
            meaning = itemView.findViewById(R.id.favorites_word_meaning);
            remove = itemView.findViewById(R.id.favorites_remove);
        }
    }
}
