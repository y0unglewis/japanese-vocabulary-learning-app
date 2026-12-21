# SQLite — hợp đồng dữ liệu v2 (Issue #4, #25)

App offline hoàn toàn; database kotoba.db trên từng thiết bị. Chỉ một DatabaseHelper, do TV1 quản lý. Schema và API v2 mở rộng nhật ký học dùng chung cho Daily Goal và Streak; giữ nguyên API v1.

## Schema

| Bảng | Cột chính |
| --- | --- |
| lessons | id INTEGER PK, level (N5/N4), name, sort_order, UNIQUE(level, sort_order) |
| vocabulary | id INTEGER PK, lesson_id FK, japanese, hiragana, meaning, example, example_meaning; UNIQUE(lesson_id,japanese,hiragana) |
| favorites | vocabulary_id PK/FK, created_at (ms) |
| learning_progress | vocabulary_id PK/FK, status (learned/review), last_studied_at (ms) |
| quiz_history | id TEXT PK (ID phiên), level, lesson_id FK nullable, total_questions > 0, correct_count 0..total, finished_at (ms) |
| daily_study_log | vocabulary_id FK, study_date TEXT (YYYY-MM-DD địa phương), studied_at (ms), PK(vocabulary_id, study_date) |

DB_VERSION = 2; foreign keys bật trong onConfigure. Migration v1 → v2 chỉ thêm bảng daily_study_log và index theo study_date; không DROP, seed lại, hoặc suy diễn ngày học v1. Khi đổi schema TV1 phải viết migration bảo toàn dữ liệu và test nâng cấp. Không đóng singleton DatabaseHelper từ Activity; Cursor luôn đóng. SQLiteOpenHelper tạo/seed một lần; không commit .db.

## Seed mẫu & dữ liệu mở rộng

- **Bộ seed gốc (`SampleVocabulary.java`):** 40 từ tự biên soạn, 4 bài học (giữ nguyên ID và nội dung): N5 bài 1 Sinh hoạt hằng ngày (`101–110`), bài 2 Đồ vật và nơi chốn (`201–210`); N4 bài 3 Học tập và công việc (`301–310`), bài 4 Hành động và cảm xúc (`401–410`).
- **Bộ dữ liệu mở rộng (`app/src/main/assets/vocabulary_expanded.json`, `dataset_version = 2`):** 960 từ và 38 bài học mới được phân nhóm lại theo chủ đề thực chất (mỗi bài 20–30 từ), tổng hợp từ dataset local do người dùng sở hữu (`master_vocabulary.json` đối chiếu với `japanese-vocabulary-database` staging N5/N4) kết hợp chuẩn hóa nghĩa tiếng Việt ngắn gọn và bổ sung câu ví dụ tự biên soạn:
  - **N5:** 19 bài mới (`id = 11..29`, `sort_order = 3..21`, từ `id = 1001..1480`, **263/480** mục mở rộng có ví dụ Nhật–Việt) → tổng **21 bài, 500 từ** (**283/500 = 56,6%** có ví dụ).
  - **N4:** 19 bài mới (`id = 31..49`, `sort_order = 3..21`, từ `id = 2001..2480`, **302/480** mục mở rộng có ví dụ Nhật–Việt) → tổng **21 bài, 500 từ** (**322/500 = 64,4%** có ví dụ).
  - **Tổng cộng:** **42 bài học, 1.000 từ** (**605/1.000 = 60,5%** có câu ví dụ Nhật–Việt; **395/1.000 = 39,5%** để trống đồng bộ cặp `example`/`example_meaning` để UI tự ẩn thẻ ví dụ thay vì sinh ví dụ kém tự nhiên).
  - **Danh sách 38 bài học mở rộng theo chủ đề:**
    - N5 (`11..29`): Gia đình và con người (30), Thời gian và lịch (27), Ngày tháng và buổi trong ngày (29), Số đếm và đơn vị cơ bản (25), Ăn uống và thực phẩm (25), Món ăn, đồ uống và dụng cụ ăn (21), Mua sắm và trang phục (20), Nhà cửa, đồ dùng và màu sắc (28), Trường học và học tập (24), Công việc, địa điểm và giải trí (26), Giao thông, vị trí và phương hướng (30), Thiên nhiên, thời tiết và động vật (21), Cơ thể, sức khỏe và đời sống (21), Động từ sinh hoạt cơ bản (26), Động từ di chuyển và thao tác (22), Giao tiếp, học tập và tính từ cơ bản (24), Tính từ miêu tả 1 (24), Tính từ miêu tả 2 (28), Từ chỉ định, trạng từ và hội thoại (29).
    - N4 (`31..49`): Gia đình và con người (24), Thời gian và lịch trình (23), Trường học và giáo dục (30), Công việc và công sở 1 (24), Công việc và công sở 2 (20), Giao thông và chỉ đường (24), Mua sắm và dịch vụ (27), Ẩm thực và sinh hoạt (24), Nhà cửa và đời sống (24), Thiên nhiên và thời tiết (27), Sức khỏe và cơ thể (22), Sở thích, văn hóa và giải trí (30), Thông báo và thủ tục công cộng (25), Xã hội và đời sống cộng đồng (24), Động từ thường dùng 1 (24), Động từ thường dùng 2 (28), Động từ di chuyển và cảm xúc (20), Tính từ và sắc thái (30), Phó từ và cách nói hội thoại (30).
- **Cơ chế nạp & cập nhật an toàn theo revision (`ExpandedVocabularySeeder.java`):**
  - Giữ nguyên `DB_VERSION = 2` và schema hiện tại; gọi `ExpandedVocabularySeeder.seedIfNeeded(appContext, db, databaseName)` trong `DatabaseHelper.onOpen()`.
  - Lưu revision đã áp dụng trong `SharedPreferences` (`kotoba_seed_state`, khóa `expanded_vocab_revision_<dbName>`). Khi `dbName != null`, revision đã đạt `CURRENT_DATASET_REVISION = 2` và đủ số lượng (`>= 38` bài, `>= 960` từ mở rộng), `onOpen()` thoát nhanh ngay mà không đọc lại JSON hay ghi lại SQLite.
  - Khi cài mới, nâng cấp từ v1, hoặc DB v2 đã seed bản cũ (revision < 2), đồng bộ toàn bộ trong **một transaction duy nhất**:
    - Bảng `lessons`: `INSERT OR IGNORE` cho bài mới (`id >= 11`); chỉ `UPDATE name` khi cùng `(id, level, sort_order)` và tên thay đổi. Không chạm 4 bài gốc `1..4`.
    - Bảng `vocabulary`: nạp trước các dòng `id >= 1001` bằng một truy vấn; từ mới dùng `CONFLICT_IGNORE`; từ đã tồn tại chỉ `UPDATE` (`lesson_id`, `hiragana`, `meaning`, `example`, `example_meaning`) khi **trùng cả `id` lẫn `japanese`** và có nội dung thay đổi. Tuyệt đối không dùng `DROP`, `DELETE`, `clear data` hay `INSERT OR REPLACE`.
  - Bảo toàn trọn vẹn `learning_progress`, `favorites`, `daily_study_log` và `quiz_history`. DB in-memory kiểm thử (`dbName == null`) luôn chạy đồng bộ độc lập, không bị ảnh hưởng bởi `SharedPreferences`.
- Phân cấp và danh sách từ mang tính phục vụ học tập/demo đồ án; **không** phải danh sách JLPT chính thức hoặc đầy đủ tuyệt đối. Không đổi hoặc tái sử dụng ID đã cấp.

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
| getDailyStudiedCount(String studyDate) | int; số ID từ khác nhau đã học hợp lệ trong ngày |
| getStudyDates() | ArrayList<String>; ngày khác nhau theo thứ tự tăng dần |
| getStudyDatesBetween(String startDate, String endDate) | ArrayList<String>; mốc đầu/cuối đều bao gồm |
| getLearningProgress() | ArrayList<LearningProgress>; mỗi từ tối đa một dòng |
| getDueVocabulary(String studyDate) | ArrayList<Vocabulary>; danh sách từ đến hạn ôn vào ngày yyyy-MM-dd (review trước, learned đủ 3 ngày lịch sau) |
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

## Nhật ký học ngày — TV1/TV2/TV3 (#25, #29)

- Dùng `StudyDate.today()` để lấy ngày hiện tại theo múi giờ thiết bị; khóa ngày được ghi tại thời điểm lưu học, không đổi ngược theo múi giờ mới.
- `saveLearningProgress(id, status)` tiếp tục là điểm ghi duy nhất cho Flashcard. Cả learned và review hợp lệ đều tính một từ/ngày. Transaction lưu tiến độ và nhật ký cùng nhau; lỗi thì rollback. Lần học lặp cập nhật tiến độ tổng nhưng không tạo dòng nhật ký trùng.
- Không tính khi mở Home, Detail, thêm Favorites hoặc lưu Quiz. Tiến độ v1 vẫn giữ riêng, ngày trước migration không thể phục hồi nên nhật ký bắt đầu rỗng.
- TV2 cần chỉ báo thành công/đổi thẻ sau khi API trả true và không hủy lần ghi hợp lệ đang chờ khi rời Activity; phối hợp với TV1 nếu cần sửa luồng hiện tại.
- Daily Goal dùng SharedPreferences hiện có với `AppConstants.KEY_DAILY_GOAL`, mặc định 10; chỉ nhận 10/20/30. Home giữ số thực kể cả vượt mục tiêu, thanh tiến độ tối đa 100%.
- TV3 đọc `getStudyDates()` cho streak dài nhất và `getStudyDatesBetween(startDate, endDate)` cho tuần; không tự ghi bảng hoặc dùng last_studied_at để suy ra các ngày đã mất. Streak hiện tại kết thúc hôm nay hoặc hôm qua nếu hôm nay chưa học, bỏ lỡ trọn một ngày thì về 0.

## Từ cần ôn đến hạn & Hợp đồng Issue #38 (#37)

- **API dùng chung:** `public ArrayList<Vocabulary> getDueVocabulary(String studyDate)` trong `DatabaseHelper`. `studyDate` dùng định dạng `yyyy-MM-dd` (lấy ngày hiện tại qua `StudyDate.today()`). Ngày không hợp lệ (`null`, rỗng, sai định dạng, ngày không tồn tại) ném `IllegalArgumentException`; lỗi SQLite được truyền ra ngoài, không nuốt thành danh sách rỗng giả. Giữ nguyên `DB_VERSION = 2` và schema hiện có.
- **Quy tắc ôn cố định 3 ngày lịch:** tách trong helper `util.DueReviewSchedule`, tái sử dụng `StudyDate.fromTimestamp()` và `StudyDate.dayNumber()` theo ngày lịch địa phương (không tính cứng 72 giờ):
  - Từ chưa học (chưa có dòng trong `learning_progress`): không thuộc danh sách đến hạn.
  - `AppConstants.STATUS_REVIEW`: đến hạn ngay, kể cả vừa đánh dấu trong ngày.
  - `AppConstants.STATUS_LEARNED`: đến hạn khi `ngày_địa_phương(last_studied_at) + 3 <= studyDate` (ví dụ: học ngày `2026-12-21` thì chưa đến hạn `2026-12-23`, đến hạn từ `2026-12-24`; xử lý đúng qua tháng, năm nhuận và năm mới).
- **Thứ tự ưu tiên và không trùng lặp:** một truy vấn SQL `JOIN` duy nhất giữa `vocabulary` và `learning_progress` (`AS progress`), tái sử dụng `readVocabulary(cursor)`. Nhóm `STATUS_REVIEW` đứng trước `STATUS_LEARNED` đến hạn; trong mỗi nhóm sắp xếp `last_studied_at ASC`, nếu bằng nhau sắp xếp `vocabulary.id ASC`. Vì `learning_progress.vocabulary_id` là khóa chính nên không có ID trùng.
- **Hợp đồng Intent cho Issue #38:**
  - `AppConstants.EXTRA_STUDY_MODE = "extra_study_mode"`
  - `AppConstants.STUDY_MODE_DUE = "due"`
  - Khi bấm **Ôn tập hôm nay** trên Home, `HomeActivity` mở `FlashcardDeckActivity` kèm `intent.putExtra(AppConstants.EXTRA_STUDY_MODE, AppConstants.STUDY_MODE_DUE)`.
  - Không ghi đè `AppConstants.EXTRA_REVIEW_ONLY` hoặc các extra cũ.
  - Home và luồng ôn tập Issue #38 phải dùng chung `DatabaseHelper.getDueVocabulary(StudyDate.today())`, không triển khai quy tắc ôn thứ hai.
- **Phân biệt ba chỉ số:**
  - `getReviewCount()`: tổng số từ hiện có trạng thái `STATUS_REVIEW` (không gồm từ `STATUS_LEARNED` đã đến hạn).
  - `getDueVocabulary(studyDate).size()`: tổng số từ cần ôn đến hạn trong ngày `studyDate` (`STATUS_REVIEW` + `STATUS_LEARNED` đủ 3 ngày lịch).
  - `getDailyStudiedCount(studyDate)` (Daily Goal): số lượng từ khác nhau đã được người dùng chủ động lưu học hợp lệ (`learned` hoặc `review`) trong ngày `studyDate`; học lặp cùng một từ trong ngày không cộng trùng.

## TV3 — Quiz / History / Progress

Chọn bài hoặc cả level, dùng getVocabularyByLesson/getVocabularyByLevel. Tạo câu hỏi/đáp án từ các từ có thật; giới hạn số câu không vượt số từ; tránh đáp án trùng. UUID.randomUUID().toString() tạo một ID phiên khi bắt đầu, giữ trong savedInstanceState. Chốt finishedAt một lần khi hoàn thành. lessonId null = cả cấp độ. Ví dụ:

```java
QuizResult result = new QuizResult(sessionId, level, lessonId,
        totalQuestions, correctCount, finishedAt);
boolean saved = db.saveQuizResult(result);
```

Truyền QuizResult qua AppConstants.EXTRA_QUIZ_RESULT. Xem lại câu sai trong phiên Quiz do TV3 xử lý; v1 chỉ lưu tổng kết lịch sử, chưa lưu từng đáp án. Nếu muốn xem lại câu sai từ lịch sử, thống nhất schema với TV1 trước. Progress đọc các bộ đếm và history, không hardcode số liệu. Không chia cho 0.

## Kiểm thử

DatabaseHelperTest sử dụng SQLite in-memory riêng: seed, search, favorite, progress, quiz idempotency/validation. QuizResultTest kiểm tra tính phần trăm. Chạy `./gradlew :app:testDebugUnitTest`, `./gradlew :app:connectedDebugAndroidTest` trên emulator. Thêm test thực tế tắt/mở app để xác nhận lưu file. DailyStudyLogTest bổ sung kiểm thử migration v1 → v2, trùng từ/ngày, qua năm, transaction rollback và dữ liệu giữ sau mở lại. DueReviewScheduleTest (unit test) kiểm thử quy tắc 3 ngày lịch, biên tháng/năm nhuận/năm mới và ngày không hợp lệ. DueVocabularyTest (instrumented test) kiểm thử getDueVocabulary() với từ chưa học, review, learned, chuyển đổi trạng thái, thứ tự ưu tiên không trùng ID, ngày lỗi và bảo toàn Daily Goal/Favorites/Quiz. ExpandedVocabularyAssetTest (unit test) kiểm tra trực tiếp file `vocabulary_expanded.json` (`dataset_version`, số lượng, ID không xung đột, khóa ngoại, không trùng lặp, cách đọc Kana hợp lệ, nghĩa ngắn gọn không chứa ghi chú biên tập, cặp ví dụ đồng bộ và tỷ lệ phủ ví dụ). ExpandedVocabularyTest (instrumented test) kiểm tra số lượng 1.000 từ/42 bài, `PRAGMA foreign_key_check`, seed lặp idempotent, nâng cấp DB v2 có sẵn dữ liệu người dùng, cập nhật nội dung an toàn trên DB v2 đã seed đủ 1.000 từ (gồm kiểm tra chặn ghi đè khi sai định danh `japanese`), đóng/mở lại không trùng và khả năng dùng với Search/Favorites/Due/Flashcard/Quiz. Chạy trên emulator; không đánh dấu PASS nếu chưa chạy.
