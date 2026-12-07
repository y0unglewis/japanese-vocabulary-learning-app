# SQLite — hợp đồng dữ liệu v1 (Issue #4)

App offline hoàn toàn; database kotoba.db trên từng thiết bị. Chỉ một DatabaseHelper, do TV1 quản lý. Schema và API dưới đây đã được đưa vào source nhánh feature/database; cần review với TV2/TV3 và nghiệm thu runtime trước khi tích hợp.

## Schema

| Bảng | Cột chính |
| --- | --- |
| lessons | id INTEGER PK, level (N5/N4), name, sort_order, UNIQUE(level, sort_order) |
| vocabulary | id INTEGER PK, lesson_id FK, japanese, hiragana, meaning, example, example_meaning; UNIQUE(lesson_id,japanese,hiragana) |
| favorites | vocabulary_id PK/FK, created_at (ms) |
| learning_progress | vocabulary_id PK/FK, status (learned/review), last_studied_at (ms) |
| quiz_history | id TEXT PK (ID phiên), level, lesson_id FK nullable, total_questions > 0, correct_count 0..total, finished_at (ms) |

DB_VERSION = 1; foreign keys bật trong onConfigure; không có DROP/migration giả. Khi đổi schema TV1 phải viết migration bảo toàn dữ liệu và test nâng cấp. Không đóng singleton DatabaseHelper từ Activity; Cursor luôn đóng. SQLiteOpenHelper tạo/seed một lần; không commit .db.

## Seed mẫu

40 từ tự biên soạn, mỗi bài 10 từ. N5: bài 1 Sinh hoạt hằng ngày (101–110), bài 2 Đồ vật và nơi chốn (201–210); N4: bài 3 Học tập và công việc (301–310), bài 4 Hành động và cảm xúc (401–410). Phân cấp mang tính minh họa, không phải danh sách JLPT chính thức; ví dụ và bản dịch tự viết. Chưa phải bộ dữ liệu đầy đủ. Chưa xác nhận nguồn dữ liệu hoàn chỉnh; không sao chép tài liệu có bản quyền hoặc đổi ID đã dùng khi mở rộng.

## API dùng chung

Import database.DatabaseHelper, model.* và AppConstants từ package com.example.japanese_vocabulary_learning_app. Lấy instance: DatabaseHelper.getInstance(context). Truy vấn nặng/seed lần đầu chạy background; cập nhật View trên main thread. API đồng bộ để dễ học; caller chịu trách nhiệm xử lý lỗi SQLite và empty state.

| API | Trả về / quy ước |
| --- | --- |
| getLessonsByLevel(String level) | ArrayList<Lesson>; null = tất cả |
| getLessonById(int id) | Lesson hoặc null |
| getVocabularyByLesson(int id) | ArrayList<Vocabulary> |
| getVocabularyByLevel(String level) | ArrayList<Vocabulary>; null = tất cả |
| getVocabularyById(int id) | Vocabulary hoặc null |
| searchVocabulary(String keyword, String level, Integer lessonId) | ArrayList<Vocabulary>; null filter = tất cả; tìm chữ Nhật, Hiragana, nghĩa Việt không phân biệt dấu Latin |
| getFavorites() | ArrayList<Vocabulary>, mới nhất trước |
| isFavorite(int id), addFavorite(int id), removeFavorite(int id) | boolean, add/remove idempotent |
| saveLearningProgress(int id, String status) | boolean; AppConstants.STATUS_LEARNED / STATUS_REVIEW |
| getLearningProgress() | ArrayList<LearningProgress>; mỗi từ tối đa một dòng |
| getVocabularyCount(), getLearnedCount(), getReviewCount() | int; đếm từ khác nhau, chưa học = tổng - learned - review |
| saveQuizResult(QuizResult result) | boolean; lưu cùng ID+nội dung trả true và không thêm dòng; cùng ID nội dung khác trả false |
| getQuizResultById(String id) | QuizResult hoặc null |
| getQuizHistory() | ArrayList<QuizResult>, mới nhất trước |

Vocabulary/Lesson/QuizResult implements Serializable. Getter của Vocabulary: getId, getLessonId, getJapanese, getHiragana, getMeaning, getExample, getExampleMeaning. Lesson: getId/getLevel/getName/getSortOrder. QuizResult: getId/getLevel/getLessonId/getTotalQuestions/getCorrectCount/getFinishedAt/getScorePercent. LearningProgress: getVocabularyId/getStatus/getLastStudiedAt.

## TV2 — Vocabulary / Flashcard

Dùng cùng vocabulary ID với Favorites. Khi mở Detail truyền nguyên object:

```java
Intent intent = new Intent(this, VocabularyDetailActivity.class);
intent.putExtra(AppConstants.EXTRA_VOCABULARY, vocabulary);
startActivity(intent);
```

Màn nhận kiểm tra kiểu/null; trạng thái favorite luôn đọc lại từ SQLite. Khi học thẻ, chỉ gọi saveLearningProgress khi người dùng chọn trạng thái, không gọi chỉ vì mở màn hình. learned và review loại trừ nhau; quiz không tự ghi đè trạng thái từ. Chưa có SRS; không tự tạo database thứ hai.

## TV3 — Quiz / History / Progress

Chọn bài hoặc cả level, dùng getVocabularyByLesson/getVocabularyByLevel. Tạo câu hỏi/đáp án từ các từ có thật; giới hạn số câu không vượt số từ; tránh đáp án trùng. UUID.randomUUID().toString() tạo một ID phiên khi bắt đầu, giữ trong savedInstanceState. Chốt finishedAt một lần khi hoàn thành. lessonId null = cả cấp độ. Ví dụ:

```java
QuizResult result = new QuizResult(sessionId, level, lessonId,
        totalQuestions, correctCount, finishedAt);
boolean saved = db.saveQuizResult(result);
```

Truyền QuizResult qua AppConstants.EXTRA_QUIZ_RESULT. Xem lại câu sai trong phiên Quiz do TV3 xử lý; v1 chỉ lưu tổng kết lịch sử, chưa lưu từng đáp án. Nếu muốn xem lại câu sai từ lịch sử, thống nhất schema với TV1 trước. Progress đọc các bộ đếm và history, không hardcode số liệu. Không chia cho 0.

## Kiểm thử

DatabaseHelperTest sử dụng SQLite in-memory riêng: seed, search, favorite, progress, quiz idempotency/validation. QuizResultTest kiểm tra tính phần trăm. Chạy `./gradlew :app:testDebugUnitTest`, `./gradlew :app:connectedDebugAndroidTest` trên emulator. Thêm test thực tế tắt/mở app để xác nhận lưu file. Migration chưa có phiên bản thứ hai nên chưa nghiệm thu nâng cấp. Không đánh dấu PASS nếu chưa chạy.
