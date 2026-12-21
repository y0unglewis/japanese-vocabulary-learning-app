package com.example.japanese_vocabulary_learning_app.database;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

// Kiểm tra trực tiếp file asset JSON trên JVM (không phụ thuộc Android framework org.json stub).
public class ExpandedVocabularyAssetTest {
    private static final Set<Integer> ORIGINAL_WORD_IDS = new HashSet<>(Arrays.asList(
            101, 102, 103, 104, 105, 106, 107, 108, 109, 110,
            201, 202, 203, 204, 205, 206, 207, 208, 209, 210,
            301, 302, 303, 304, 305, 306, 307, 308, 309, 310,
            401, 402, 403, 404, 405, 406, 407, 408, 409, 410
    ));
    private static final Pattern KANA_PATTERN = Pattern.compile("^[\\u3041-\\u3096ー]+$");
    private static final Pattern EDITORIAL_META_PATTERN = Pattern.compile(
            "(cách nói|thường thấy|cũng đọc|tự động từ|tha động từ|dùng với|trong văn|"
                    + "văn viết|văn nói|khiêm nhường|nghĩa bóng|nghĩa đen|"
                    + "dạng thân mật|phổ biến ở nhật|đi với|nghĩa là|ngoại động từ|nội động từ)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private File locateAssetFile() {
        File direct = new File("src/main/assets/vocabulary_expanded.json");
        if (direct.exists()) return direct;
        return new File("app/src/main/assets/vocabulary_expanded.json");
    }

    @Test
    public void expandedAssetMeetsCountIdQualityAndFieldContracts() throws Exception {
        File assetFile = locateAssetFile();
        assertTrue("Asset file missing: " + assetFile.getPath(), assetFile.exists());
        String content = new String(Files.readAllBytes(assetFile.toPath()), StandardCharsets.UTF_8);
        assertFalse("Replacement character found in asset", content.contains("\uFFFD"));

        Matcher versionMatcher = Pattern.compile("\"dataset_version\"\\s*:\\s*(\\d+)").matcher(content);
        assertTrue("dataset_version missing", versionMatcher.find());
        assertTrue("dataset_version must be >= 2",
                Integer.parseInt(versionMatcher.group(1)) >= ExpandedVocabularySeeder.CURRENT_DATASET_REVISION);

        Pattern lessonPattern = Pattern.compile(
                "\\{\\s*\"id\":\\s*(\\d+),\\s*\"level\":\\s*\"(N[45])\",\\s*\"name\":\\s*\"([^\"]+)\",\\s*\"sort_order\":\\s*(\\d+)\\s*\\}"
        );
        Set<Integer> lessonIds = new HashSet<>();
        Set<String> levelSortKeys = new HashSet<>();
        int n5Lessons = 0;
        int n4Lessons = 0;
        Matcher lessonMatcher = lessonPattern.matcher(content);
        while (lessonMatcher.find()) {
            int id = Integer.parseInt(lessonMatcher.group(1));
            String level = lessonMatcher.group(2);
            String name = lessonMatcher.group(3).trim();
            int sortOrder = Integer.parseInt(lessonMatcher.group(4));
            assertTrue("Expanded lesson ID must be >= 11: " + id, id >= 11);
            assertFalse("Lesson name must not be empty", name.isEmpty());
            assertTrue("Expanded sort_order must be >= 3: " + sortOrder, sortOrder >= 3);
            assertTrue("Duplicate lesson ID: " + id, lessonIds.add(id));
            assertTrue("Duplicate (level, sort_order): " + level + "#" + sortOrder,
                    levelSortKeys.add(level + "#" + sortOrder));
            if ("N5".equals(level)) n5Lessons++;
            else n4Lessons++;
        }
        assertEquals(38, lessonIds.size());
        assertEquals(19, n5Lessons);
        assertEquals(19, n4Lessons);

        Pattern wordPattern = Pattern.compile(
                "\\{\\s*\"id\":\\s*(\\d+),\\s*\"lesson_id\":\\s*(\\d+),\\s*\"japanese\":\\s*\"((?:\\\\.|[^\"])*)\","
                        + "\\s*\"hiragana\":\\s*\"((?:\\\\.|[^\"])*)\",\\s*\"meaning\":\\s*\"((?:\\\\.|[^\"])*)\","
                        + "\\s*\"example\":\\s*\"((?:\\\\.|[^\"])*)\",\\s*\"example_meaning\":\\s*\"((?:\\\\.|[^\"])*)\"\\s*\\}"
        );
        Set<Integer> wordIds = new HashSet<>();
        Set<String> wordKeys = new HashSet<>();
        Map<Integer, Integer> wordsPerLesson = new HashMap<>();
        int n5Words = 0;
        int n4Words = 0;
        int n5Examples = 0;
        int n4Examples = 0;
        Matcher wordMatcher = wordPattern.matcher(content);
        while (wordMatcher.find()) {
            int id = Integer.parseInt(wordMatcher.group(1));
            int lessonId = Integer.parseInt(wordMatcher.group(2));
            String japanese = wordMatcher.group(3).trim();
            String hiragana = wordMatcher.group(4).trim();
            String meaning = wordMatcher.group(5).trim();
            String example = wordMatcher.group(6).trim();
            String exampleMeaning = wordMatcher.group(7).trim();

            assertTrue("Expanded word ID must be >= 1001: " + id, id >= 1001);
            assertFalse("Must not conflict with original word ID: " + id, ORIGINAL_WORD_IDS.contains(id));
            assertTrue("Duplicate word ID: " + id, wordIds.add(id));
            assertTrue("Invalid lesson_id FK: " + lessonId, lessonIds.contains(lessonId));
            assertFalse("Empty japanese for ID " + id, japanese.isEmpty());
            assertFalse("Empty hiragana for ID " + id, hiragana.isEmpty());
            assertTrue("Hiragana must be kana-only for ID " + id + ": " + hiragana,
                    KANA_PATTERN.matcher(hiragana).matches());
            assertFalse("Empty meaning for ID " + id, meaning.isEmpty());
            assertTrue("Meaning too verbose for ID " + id + " (" + meaning.length() + "): " + meaning,
                    meaning.length() <= 55);
            assertFalse("Editorial meta-note found in meaning for ID " + id + ": " + meaning,
                    EDITORIAL_META_PATTERN.matcher(meaning).find());
            assertEquals("Example and example_meaning must both be filled or both empty for ID " + id,
                    !example.isEmpty(), !exampleMeaning.isEmpty());
            assertTrue("Duplicate (japanese, hiragana): " + japanese + "/" + hiragana,
                    wordKeys.add(japanese + "\u0000" + hiragana));

            Integer currentCount = wordsPerLesson.get(lessonId);
            wordsPerLesson.put(lessonId, currentCount == null ? 1 : currentCount + 1);
            if (lessonId < 30) {
                n5Words++;
                if (!example.isEmpty()) n5Examples++;
            } else {
                n4Words++;
                if (!example.isEmpty()) n4Examples++;
            }
        }

        assertEquals(960, wordIds.size());
        assertEquals(480, n5Words);
        assertEquals(480, n4Words);
        assertTrue("Expected at least 260 expanded N5 examples, got " + n5Examples, n5Examples >= 260);
        assertTrue("Expected at least 300 expanded N4 examples, got " + n4Examples, n4Examples >= 300);
        for (int lessonId : lessonIds) {
            int count = wordsPerLesson.getOrDefault(lessonId, 0);
            assertTrue("Lesson " + lessonId + " must have 20..30 words, got " + count,
                    count >= 20 && count <= 30);
        }
    }
}
