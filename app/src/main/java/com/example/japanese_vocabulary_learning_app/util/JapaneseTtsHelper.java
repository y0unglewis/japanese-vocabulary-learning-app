package com.example.japanese_vocabulary_learning_app.util;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import androidx.annotation.StringRes;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public class JapaneseTtsHelper {

    public interface OnTtsFeedbackListener {
        void onTtsFeedback(@StringRes int messageResId);
    }

    private enum State {
        INITIALIZING,
        READY,
        UNAVAILABLE
    }

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final OnTtsFeedbackListener feedbackListener;
    private final AtomicInteger utteranceCounter = new AtomicInteger(0);

    private TextToSpeech textToSpeech;
    private State state = State.INITIALIZING;
    private String pendingText;
    private boolean released;

    public JapaneseTtsHelper(Context context, OnTtsFeedbackListener feedbackListener) {
        this.feedbackListener = feedbackListener;
        try {
            textToSpeech = new TextToSpeech(context.getApplicationContext(), this::handleInit);
        } catch (RuntimeException exception) {
            state = State.UNAVAILABLE;
        }
    }

    public static String resolveSpokenText(Vocabulary vocabulary) {
        if (vocabulary == null) {
            return "";
        }
        String hiragana = vocabulary.getHiragana();
        if (hiragana != null && !hiragana.trim().isEmpty()) {
            return hiragana.trim();
        }
        String japanese = vocabulary.getJapanese();
        if (japanese != null && !japanese.trim().isEmpty()) {
            return japanese.trim();
        }
        return "";
    }

    public void speak(Vocabulary vocabulary) {
        if (released) {
            return;
        }
        String text = resolveSpokenText(vocabulary);
        if (text.isEmpty()) {
            notifyFeedback(R.string.tts_error_empty);
            return;
        }
        if (state == State.INITIALIZING) {
            pendingText = text;
            return;
        }
        if (state == State.UNAVAILABLE || textToSpeech == null) {
            notifyFeedback(R.string.tts_error_unavailable);
            return;
        }
        speakNow(text);
    }

    public void stop() {
        pendingText = null;
        if (textToSpeech == null) {
            return;
        }
        try {
            textToSpeech.stop();
        } catch (RuntimeException ignored) {
        }
    }

    public void release() {
        released = true;
        stop();
        if (textToSpeech != null) {
            try {
                textToSpeech.shutdown();
            } catch (RuntimeException ignored) {
            }
            textToSpeech = null;
        }
        state = State.UNAVAILABLE;
    }

    private void handleInit(int status) {
        if (released || textToSpeech == null) {
            release();
            return;
        }
        if (status != TextToSpeech.SUCCESS) {
            markUnavailable();
            return;
        }
        try {
            int langResult = textToSpeech.setLanguage(Locale.JAPANESE);
            if (langResult == TextToSpeech.LANG_MISSING_DATA
                    || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                markUnavailable();
                return;
            }
            if (!configureOfflineJapaneseVoice()) {
                markUnavailable();
                return;
            }
            state = State.READY;
            String queued = pendingText;
            pendingText = null;
            if (queued != null && !queued.isEmpty()) {
                speakNow(queued);
            }
        } catch (RuntimeException exception) {
            markUnavailable();
        }
    }

    private boolean configureOfflineJapaneseVoice() {
        Set<Voice> voices;
        try {
            voices = textToSpeech.getVoices();
        } catch (RuntimeException exception) {
            return true;
        }
        if (voices == null || voices.isEmpty()) {
            return true;
        }
        Voice bestOfflineVoice = null;
        for (Voice voice : voices) {
            if (voice == null || voice.getLocale() == null) {
                continue;
            }
            if (!Locale.JAPANESE.getLanguage().equals(voice.getLocale().getLanguage())) {
                continue;
            }
            if (voice.isNetworkConnectionRequired()) {
                continue;
            }
            Set<String> features = voice.getFeatures();
            if (features != null && features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) {
                continue;
            }
            if (bestOfflineVoice == null || voice.getQuality() > bestOfflineVoice.getQuality()) {
                bestOfflineVoice = voice;
            }
        }
        if (bestOfflineVoice == null) {
            return false;
        }
        return textToSpeech.setVoice(bestOfflineVoice) == TextToSpeech.SUCCESS;
    }

    private void speakNow(String text) {
        if (released || textToSpeech == null) {
            return;
        }
        try {
            textToSpeech.stop();
            String utteranceId = "kotoba_tts_" + utteranceCounter.incrementAndGet();
            int result = textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId);
            if (result != TextToSpeech.SUCCESS) {
                notifyFeedback(R.string.tts_error_speak);
            }
        } catch (RuntimeException exception) {
            notifyFeedback(R.string.tts_error_speak);
        }
    }

    private void markUnavailable() {
        state = State.UNAVAILABLE;
        boolean hadPending = pendingText != null;
        pendingText = null;
        if (hadPending) {
            notifyFeedback(R.string.tts_error_unavailable);
        }
    }

    private void notifyFeedback(@StringRes int messageResId) {
        if (released || feedbackListener == null) {
            return;
        }
        mainHandler.post(() -> {
            if (!released) {
                feedbackListener.onTtsFeedback(messageResId);
            }
        });
    }
}
