package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class VocabularyAdapter extends RecyclerView.Adapter<VocabularyAdapter.VocabularyViewHolder> {

    public interface OnVocabularyActionListener {
        void onVocabularyClick(Vocabulary vocabulary);
        void onFavoriteToggle(Vocabulary vocabulary, boolean currentlyFavorite);
    }

    private final List<Vocabulary> vocabularyList = new ArrayList<>();
    private final Set<Integer> favoriteIds = new HashSet<>();
    private final OnVocabularyActionListener listener;

    public VocabularyAdapter(OnVocabularyActionListener listener) {
        this.listener = listener;
    }

    public void submitData(List<Vocabulary> words, Set<Integer> favorites) {
        vocabularyList.clear();
        if (words != null) {
            vocabularyList.addAll(words);
        }
        favoriteIds.clear();
        if (favorites != null) {
            favoriteIds.addAll(favorites);
        }
        notifyDataSetChanged();
    }

    public void updateFavorites(Set<Integer> favorites) {
        favoriteIds.clear();
        if (favorites != null) {
            favoriteIds.addAll(favorites);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VocabularyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_vocabulary_word, parent, false);
        return new VocabularyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VocabularyViewHolder holder, int position) {
        holder.bind(vocabularyList.get(position));
    }

    @Override
    public int getItemCount() {
        return vocabularyList.size();
    }

    class VocabularyViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvJapanese;
        private final TextView tvHiragana;
        private final TextView tvMeaning;
        private final ImageButton btnFavorite;

        VocabularyViewHolder(@NonNull View itemView) {
            super(itemView);
            tvJapanese = itemView.findViewById(R.id.tvJapanese);
            tvHiragana = itemView.findViewById(R.id.tvHiragana);
            tvMeaning = itemView.findViewById(R.id.tvMeaning);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
        }

        void bind(Vocabulary vocabulary) {
            Context context = itemView.getContext();
            boolean isFavorite = favoriteIds.contains(vocabulary.getId());
            tvJapanese.setText(vocabulary.getJapanese());
            tvHiragana.setText(vocabulary.getHiragana());
            tvMeaning.setText(vocabulary.getMeaning());
            btnFavorite.setImageResource(isFavorite
                    ? R.drawable.ic_vocab_bookmark_filled
                    : R.drawable.ic_vocab_bookmark_outline);
            btnFavorite.setContentDescription(context.getString(isFavorite
                    ? R.string.vocab_cd_favorite_remove
                    : R.string.vocab_cd_favorite_add));
            itemView.setOnClickListener(view -> listener.onVocabularyClick(vocabulary));
            btnFavorite.setOnClickListener(view -> listener.onFavoriteToggle(vocabulary, isFavorite));
        }
    }
}
