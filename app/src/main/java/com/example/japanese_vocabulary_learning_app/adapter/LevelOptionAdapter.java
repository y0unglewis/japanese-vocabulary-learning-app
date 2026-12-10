package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.AppConstants;
import com.example.japanese_vocabulary_learning_app.R;

import java.util.ArrayList;
import java.util.List;

public class LevelOptionAdapter extends RecyclerView.Adapter<LevelOptionAdapter.LevelViewHolder> {

    public interface OnLevelClickListener {
        void onLevelClick(String level);
    }

    public static class LevelSummary {
        private final String level;
        private final int lessonCount;
        private final int wordCount;

        public LevelSummary(String level, int lessonCount, int wordCount) {
            this.level = level;
            this.lessonCount = lessonCount;
            this.wordCount = wordCount;
        }

        public String getLevel() {
            return level;
        }

        public int getLessonCount() {
            return lessonCount;
        }

        public int getWordCount() {
            return wordCount;
        }
    }

    private final List<LevelSummary> levelSummaries = new ArrayList<>();
    private final OnLevelClickListener listener;

    public LevelOptionAdapter(OnLevelClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<LevelSummary> items) {
        levelSummaries.clear();
        if (items != null) {
            levelSummaries.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LevelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_level_option, parent, false);
        return new LevelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LevelViewHolder holder, int position) {
        holder.bind(levelSummaries.get(position));
    }

    @Override
    public int getItemCount() {
        return levelSummaries.size();
    }

    class LevelViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvLevelBadge;
        private final TextView tvLevelTitle;
        private final TextView tvLevelDesc;
        private final TextView tvLevelMeta;

        LevelViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLevelBadge = itemView.findViewById(R.id.tvLevelBadge);
            tvLevelTitle = itemView.findViewById(R.id.tvLevelTitle);
            tvLevelDesc = itemView.findViewById(R.id.tvLevelDesc);
            tvLevelMeta = itemView.findViewById(R.id.tvLevelMeta);
        }

        void bind(LevelSummary summary) {
            Context context = itemView.getContext();
            String level = summary.getLevel();
            tvLevelBadge.setText(level);
            tvLevelTitle.setText(context.getString(R.string.vocab_level_name_format, level));
            tvLevelDesc.setText(getDescriptionRes(level));
            tvLevelMeta.setText(context.getString(
                    R.string.vocab_level_meta_format,
                    summary.getLessonCount(),
                    summary.getWordCount()
            ));
            itemView.setOnClickListener(view -> listener.onLevelClick(level));
        }

        private int getDescriptionRes(String level) {
            if (AppConstants.LEVEL_N5.equals(level)) {
                return R.string.vocab_level_desc_n5;
            }
            if (AppConstants.LEVEL_N4.equals(level)) {
                return R.string.vocab_level_desc_n4;
            }
            return R.string.vocab_level_desc_default;
        }
    }
}
