package com.example.japanese_vocabulary_learning_app.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.QuizAnswerReviewItem;
import com.example.japanese_vocabulary_learning_app.util.QuizMeaningFormatter;

import java.util.ArrayList;
import java.util.List;

public class QuizAnswerReviewAdapter extends RecyclerView.Adapter<QuizAnswerReviewAdapter.ReviewViewHolder> {

    private final List<QuizAnswerReviewItem> wrongAnswers = new ArrayList<>();

    public void submitList(List<QuizAnswerReviewItem> items) {
        wrongAnswers.clear();
        if (items != null) {
            wrongAnswers.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_quiz_answer_review, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        holder.bind(wrongAnswers.get(position));
    }

    @Override
    public int getItemCount() {
        return wrongAnswers.size();
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvJapanese;
        private final TextView tvHiragana;
        private final TextView tvSelectedAnswer;
        private final TextView tvCorrectAnswer;
        private final TextView tvExample;
        private final TextView tvExampleMeaning;

        ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            tvJapanese = itemView.findViewById(R.id.tvReviewJapanese);
            tvHiragana = itemView.findViewById(R.id.tvReviewHiragana);
            tvSelectedAnswer = itemView.findViewById(R.id.tvReviewSelectedAnswer);
            tvCorrectAnswer = itemView.findViewById(R.id.tvReviewCorrectAnswer);
            tvExample = itemView.findViewById(R.id.tvReviewExample);
            tvExampleMeaning = itemView.findViewById(R.id.tvReviewExampleMeaning);
        }

        void bind(QuizAnswerReviewItem item) {
            tvJapanese.setText(item.getJapanese());
            tvHiragana.setText(item.getHiragana());
            tvSelectedAnswer.setText(QuizMeaningFormatter.formatForDisplay(item.getSelectedAnswer()));
            tvCorrectAnswer.setText(QuizMeaningFormatter.formatForDisplay(item.getCorrectAnswer()));

            String example = item.getExample();
            String exampleMeaning = item.getExampleMeaning();
            boolean hasExample = example != null && !example.trim().isEmpty();
            boolean hasExampleMeaning = exampleMeaning != null && !exampleMeaning.trim().isEmpty();
            tvExample.setVisibility(hasExample ? View.VISIBLE : View.GONE);
            tvExampleMeaning.setVisibility(hasExampleMeaning ? View.VISIBLE : View.GONE);
            if (hasExample) {
                tvExample.setText(example);
            }
            if (hasExampleMeaning) {
                tvExampleMeaning.setText(exampleMeaning);
            }
        }
    }
}
