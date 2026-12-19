package com.example.japanese_vocabulary_learning_app.util;

import static org.junit.Assert.assertEquals;

import com.example.japanese_vocabulary_learning_app.model.Vocabulary;

import org.junit.Test;

public class JapaneseTtsHelperTest {

    @Test
    public void resolveSpokenText_prefersHiraganaOverKanji() {
        Vocabulary word = new Vocabulary(101, 1, "起きる", "おきる", "thức dậy", "", "");
        assertEquals("おきる", JapaneseTtsHelper.resolveSpokenText(word));
    }

    @Test
    public void resolveSpokenText_fallsBackToJapaneseWhenHiraganaBlank() {
        Vocabulary word = new Vocabulary(102, 1, "パン", "   ", "bánh mì", "", "");
        assertEquals("パン", JapaneseTtsHelper.resolveSpokenText(word));
    }

    @Test
    public void resolveSpokenText_returnsEmptyForNullOrEmptyFields() {
        assertEquals("", JapaneseTtsHelper.resolveSpokenText(null));
        Vocabulary blankWord = new Vocabulary(103, 1, " ", "", "rỗng", "", "");
        assertEquals("", JapaneseTtsHelper.resolveSpokenText(blankWord));
    }
}
