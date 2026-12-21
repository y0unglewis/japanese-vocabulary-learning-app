package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.Lesson;

import java.util.ArrayList;
import java.util.List;

public class LessonOptionAdapter extends RecyclerView.Adapter<LessonOptionAdapter.LessonViewHolder> {

    public interface OnLessonClickListener {
        void onLessonClick(Lesson lesson);
    }

    public static class LessonItem {
        private final Lesson lesson;
        private final int wordCount;
        private final int learnedCount;

        public LessonItem(Lesson lesson, int wordCount, int learnedCount) {
            this.lesson = lesson;
            this.wordCount = wordCount;
            this.learnedCount = learnedCount;
        }

        public Lesson getLesson() {
            return lesson;
        }

        public int getWordCount() {
            return wordCount;
        }

        public int getLearnedCount() {
            return learnedCount;
        }
    }

    private final List<LessonItem> lessonItems = new ArrayList<>();
    private final OnLessonClickListener listener;

    public LessonOptionAdapter(OnLessonClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<LessonItem> items) {
        lessonItems.clear();
        if (items != null) {
            lessonItems.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LessonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lesson_option, parent, false);
        return new LessonViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LessonViewHolder holder, int position) {
        holder.bind(lessonItems.get(position));
    }

    @Override
    public int getItemCount() {
        return lessonItems.size();
    }

    class LessonViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvLessonOrder;
        private final TextView tvLessonNumber;
        private final TextView tvLessonName;
        private final TextView tvLessonWordCount;

        LessonViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLessonOrder = itemView.findViewById(R.id.tvLessonOrder);
            tvLessonNumber = itemView.findViewById(R.id.tvLessonNumber);
            tvLessonName = itemView.findViewById(R.id.tvLessonName);
            tvLessonWordCount = itemView.findViewById(R.id.tvLessonWordCount);
        }

        void bind(LessonItem item) {
            Context context = itemView.getContext();
            Lesson lesson = item.getLesson();
            tvLessonOrder.setText(String.valueOf(lesson.getSortOrder()));
            tvLessonNumber.setText(context.getString(R.string.vocab_lesson_number_format, lesson.getSortOrder()));
            tvLessonName.setText(lesson.getName());
            tvLessonWordCount.setText(context.getString(
                    R.string.vocab_lesson_progress_format,
                    item.getLearnedCount(),
                    item.getWordCount()
            ));
            itemView.setOnClickListener(view -> listener.onLessonClick(lesson));
        }
    }
}
