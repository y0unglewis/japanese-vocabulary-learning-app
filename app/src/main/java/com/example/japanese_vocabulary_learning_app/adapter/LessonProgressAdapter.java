package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.util.ProgressStatsCalculator;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class LessonProgressAdapter extends RecyclerView.Adapter<LessonProgressAdapter.LessonProgressHolder> {

    private final List<ProgressStatsCalculator.GroupProgress> items = new ArrayList<>();

    public void submitList(List<ProgressStatsCalculator.GroupProgress> progressList) {
        items.clear();
        if (progressList != null) {
            items.addAll(progressList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LessonProgressHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lesson_progress, parent, false);
        return new LessonProgressHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LessonProgressHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class LessonProgressHolder extends RecyclerView.ViewHolder {
        private final TextView tvTitle;
        private final TextView tvPercent;
        private final TextView tvSubtitle;
        private final LinearProgressIndicator progressLesson;
        private final TextView tvRatio;
        private final TextView tvReview;

        LessonProgressHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvLessonProgressTitle);
            tvPercent = itemView.findViewById(R.id.tvLessonProgressPercent);
            tvSubtitle = itemView.findViewById(R.id.tvLessonProgressSubtitle);
            progressLesson = itemView.findViewById(R.id.progressLesson);
            tvRatio = itemView.findViewById(R.id.tvLessonProgressRatio);
            tvReview = itemView.findViewById(R.id.tvLessonProgressReview);
        }

        void bind(ProgressStatsCalculator.GroupProgress group) {
            Context context = itemView.getContext();
            int percent = group.getLearnedPercent();
            tvTitle.setText(context.getString(
                    R.string.progress_lesson_item_title_format,
                    group.getSubtitle(),
                    group.getLessonOrder()
            ));
            tvSubtitle.setText(group.getTitle());
            tvPercent.setText(context.getString(R.string.progress_percent_format, percent));
            progressLesson.setProgressCompat(percent, true);
            tvRatio.setText(context.getString(
                    R.string.progress_lesson_item_ratio_format,
                    group.getLearnedCount(),
                    group.getTotalWords()
            ));
            tvReview.setText(context.getString(
                    R.string.progress_lesson_item_review_format,
                    group.getReviewCount()
            ));
        }
    }
}
