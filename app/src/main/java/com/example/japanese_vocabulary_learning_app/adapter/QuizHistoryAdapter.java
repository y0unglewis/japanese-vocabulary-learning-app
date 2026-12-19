package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.example.japanese_vocabulary_learning_app.model.QuizResult;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuizHistoryAdapter extends RecyclerView.Adapter<QuizHistoryAdapter.HistoryViewHolder> {

    private final List<QuizResult> historyItems = new ArrayList<>();
    private final Map<Integer, Lesson> lessonMap = new HashMap<>();
    private final SimpleDateFormat dateFormatter = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public void submitData(List<QuizResult> results, Map<Integer, Lesson> lessonsById) {
        historyItems.clear();
        if (results != null) {
            historyItems.addAll(results);
        }
        lessonMap.clear();
        if (lessonsById != null) {
            lessonMap.putAll(lessonsById);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_quiz_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        holder.bind(historyItems.get(position));
    }

    @Override
    public int getItemCount() {
        return historyItems.size();
    }

    class HistoryViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvPercent;
        private final TextView tvScope;
        private final TextView tvDate;
        private final TextView tvScore;

        HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPercent = itemView.findViewById(R.id.tvHistoryPercent);
            tvScope = itemView.findViewById(R.id.tvHistoryScope);
            tvDate = itemView.findViewById(R.id.tvHistoryDate);
            tvScore = itemView.findViewById(R.id.tvHistoryScore);
        }

        void bind(QuizResult result) {
            Context context = itemView.getContext();
            int percent = result.getScorePercent();
            tvPercent.setText(context.getString(R.string.quiz_history_item_percent_format, percent));
            int percentColorRes = percent >= 70 ? R.color.kotoba_success
                    : percent >= 50 ? R.color.kotoba_primary_dark : R.color.kotoba_error;
            tvPercent.setTextColor(ContextCompat.getColor(context, percentColorRes));

            tvScope.setText(formatScopeLabel(context, result));
            tvDate.setText(dateFormatter.format(new Date(result.getFinishedAt())));
            tvScore.setText(context.getString(
                    R.string.quiz_history_item_score_format,
                    result.getCorrectCount(),
                    result.getTotalQuestions()
            ));
        }

        private String formatScopeLabel(Context context, QuizResult result) {
            Integer lessonId = result.getLessonId();
            if (lessonId == null) {
                return context.getString(R.string.quiz_history_item_all_level_format, result.getLevel());
            }
            Lesson lesson = lessonMap.get(lessonId);
            if (lesson != null) {
                return context.getString(
                        R.string.quiz_history_item_lesson_format,
                        lesson.getLevel(),
                        lesson.getSortOrder(),
                        lesson.getName()
                );
            }
            return context.getString(
                    R.string.quiz_history_item_lesson_fallback_format,
                    result.getLevel(),
                    lessonId
            );
        }
    }
}
