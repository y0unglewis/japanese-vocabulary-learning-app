package com.example.japanese_vocabulary_learning_app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.Lesson;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class FlashcardDeckAdapter extends RecyclerView.Adapter<FlashcardDeckAdapter.DeckViewHolder> {

    public interface OnDeckSelectListener {
        void onDeckSelected(DeckOption option, int position);
    }

    public static class DeckOption {
        private final String level;
        private final Lesson lesson;
        private final String title;
        private final String subtitle;
        private final int cardCount;
        private final boolean dueMode;

        public DeckOption(String level, Lesson lesson, String title, String subtitle, int cardCount) {
            this(level, lesson, title, subtitle, cardCount, false);
        }

        public DeckOption(String level, Lesson lesson, String title, String subtitle, int cardCount, boolean dueMode) {
            this.level = level;
            this.lesson = lesson;
            this.title = title;
            this.subtitle = subtitle;
            this.cardCount = cardCount;
            this.dueMode = dueMode;
        }

        public String getLevel() {
            return level;
        }

        public Lesson getLesson() {
            return lesson;
        }

        public String getTitle() {
            return title;
        }

        public String getSubtitle() {
            return subtitle;
        }

        public int getCardCount() {
            return cardCount;
        }

        public boolean isDueMode() {
            return dueMode;
        }
    }

    private final List<DeckOption> decks = new ArrayList<>();
    private final OnDeckSelectListener listener;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public FlashcardDeckAdapter(OnDeckSelectListener listener) {
        this.listener = listener;
    }

    public void submitList(List<DeckOption> items, int initialSelection) {
        decks.clear();
        if (items != null) {
            decks.addAll(items);
        }
        if (decks.isEmpty()) {
            selectedPosition = RecyclerView.NO_POSITION;
        } else if (initialSelection >= 0 && initialSelection < decks.size()) {
            selectedPosition = initialSelection;
        } else {
            selectedPosition = 0;
        }
        notifyDataSetChanged();
    }

    public DeckOption getSelectedDeck() {
        if (selectedPosition < 0 || selectedPosition >= decks.size()) {
            return null;
        }
        return decks.get(selectedPosition);
    }

    public int getSelectedPosition() {
        return selectedPosition;
    }

    @NonNull
    @Override
    public DeckViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_flashcard_deck, parent, false);
        return new DeckViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DeckViewHolder holder, int position) {
        holder.bind(decks.get(position), position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return decks.size();
    }

    class DeckViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView cardDeck;
        private final TextView tvDeckTitle;
        private final TextView tvDeckSubtitle;
        private final TextView tvDeckCount;
        private final RadioButton rbDeckSelected;

        DeckViewHolder(@NonNull View itemView) {
            super(itemView);
            cardDeck = itemView.findViewById(R.id.cardDeck);
            tvDeckTitle = itemView.findViewById(R.id.tvDeckTitle);
            tvDeckSubtitle = itemView.findViewById(R.id.tvDeckSubtitle);
            tvDeckCount = itemView.findViewById(R.id.tvDeckCount);
            rbDeckSelected = itemView.findViewById(R.id.rbDeckSelected);
        }

        void bind(DeckOption option, boolean isSelected) {
            Context context = itemView.getContext();
            tvDeckTitle.setText(option.getTitle());
            tvDeckSubtitle.setText(option.getSubtitle());
            tvDeckCount.setText(context.getString(R.string.flashcard_deck_count_format, option.getCardCount()));
            rbDeckSelected.setChecked(isSelected);
            cardDeck.setCardBackgroundColor(ContextCompat.getColor(
                    context,
                    isSelected ? R.color.kotoba_selected : R.color.kotoba_surface
            ));
            cardDeck.setStrokeColor(ContextCompat.getColor(
                    context,
                    isSelected ? R.color.kotoba_primary_dark : R.color.kotoba_border
            ));
            cardDeck.setStrokeWidth(isSelected ? 3 : 1);
            itemView.setOnClickListener(view -> {
                int adapterPosition = getBindingAdapterPosition();
                if (adapterPosition == RecyclerView.NO_POSITION) {
                    return;
                }
                int previous = selectedPosition;
                selectedPosition = adapterPosition;
                if (previous != RecyclerView.NO_POSITION) {
                    notifyItemChanged(previous);
                }
                notifyItemChanged(selectedPosition);
                listener.onDeckSelected(option, adapterPosition);
            });
        }
    }
}
