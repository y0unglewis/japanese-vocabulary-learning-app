package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VocabularyAdapter extends RecyclerView.Adapter<VocabularyAdapter.VocabularyViewHolder> {

    public interface OnVocabularyActionListener {
        void onVocabularyClick(Vocabulary vocabulary);
        void onFavoriteToggle(Vocabulary vocabulary, boolean currentlyFavorite);
    }

    private final List<Vocabulary> vocabularyList = new ArrayList<>();
    private final Set<Integer> favoriteIds = new HashSet<>();
    private final Map<Integer, String> progressStatuses = new HashMap<>();
    private final OnVocabularyActionListener listener;

    public VocabularyAdapter(OnVocabularyActionListener listener) {
        this.listener = listener;
    }

    public void submitData(List<Vocabulary> words, Set<Integer> favorites, Map<Integer, String> statuses) {
        vocabularyList.clear();
        if (words != null) {
            vocabularyList.addAll(words);
        }
        favoriteIds.clear();
        if (favorites != null) {
            favoriteIds.addAll(favorites);
        }
        progressStatuses.clear();
        if (statuses != null) {
            progressStatuses.putAll(statuses);
        }
        notifyDataSetChanged();
    }

    public void updateState(Set<Integer> favorites, Map<Integer, String> statuses) {
        favoriteIds.clear();
        if (favorites != null) {
            favoriteIds.addAll(favorites);
        }
        progressStatuses.clear();
        if (statuses != null) {
            progressStatuses.putAll(statuses);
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
        private final TextView tvStatusBadge;
        private final ImageButton btnFavorite;

        VocabularyViewHolder(@NonNull View itemView) {
            super(itemView);
            tvJapanese = itemView.findViewById(R.id.tvJapanese);
            tvHiragana = itemView.findViewById(R.id.tvHiragana);
            tvMeaning = itemView.findViewById(R.id.tvMeaning);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            btnFavorite = itemView.findViewById(R.id.btnFavorite);
        }

        void bind(Vocabulary vocabulary) {
            Context context = itemView.getContext();
            boolean isFavorite = favoriteIds.contains(vocabulary.getId());
            String status = progressStatuses.get(vocabulary.getId());
            tvJapanese.setText(vocabulary.getJapanese());
            tvHiragana.setText(vocabulary.getHiragana());
            tvMeaning.setText(vocabulary.getMeaning());
            bindStatusBadge(context, status);
            btnFavorite.setImageResource(isFavorite
                    ? R.drawable.ic_vocab_bookmark_filled
                    : R.drawable.ic_vocab_bookmark_outline);
            btnFavorite.setContentDescription(context.getString(isFavorite
                    ? R.string.vocab_cd_favorite_remove
                    : R.string.vocab_cd_favorite_add));
            itemView.setOnClickListener(view -> listener.onVocabularyClick(vocabulary));
            btnFavorite.setOnClickListener(view -> listener.onFavoriteToggle(vocabulary, isFavorite));
        }

        private void bindStatusBadge(Context context, String status) {
            if (AppConstants.STATUS_LEARNED.equals(status)) {
                tvStatusBadge.setText(R.string.vocab_status_learned);
                tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.kotoba_success));
            } else if (AppConstants.STATUS_REVIEW.equals(status)) {
                tvStatusBadge.setText(R.string.vocab_status_review);
                tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.kotoba_primary_dark));
            } else {
                tvStatusBadge.setText(R.string.vocab_status_new);
                tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.kotoba_text_secondary));
            }
        }
    }
}
