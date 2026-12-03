# SQLite — hợp đồng dữ liệu dự kiến

Offline-first: database nằm trên từng thiết bị, không tự đồng bộ giữa các máy. Cả nhóm dùng cùng source và seed. TV1 chịu trách nhiệm schema, model, seed, API, migration; TV2/TV3 thống nhất nhu cầu trước khi code. Chưa có schema triển khai, tên bảng/cột dưới đây là đề xuất để chốt ở T03.

## Bảng dự kiến

| Bảng | Dữ liệu tối thiểu |
| --- | --- |
| lessons | ID ổn định, level N5/N4, tên, thứ tự |
| vocabulary | ID ổn định, lesson_id, chữ Nhật/Kanji, cách đọc Hiragana, nghĩa Việt, ví dụ (nếu có) |
| favorites | vocabulary_id duy nhất, thời điểm đánh dấu nếu cần |
| learning_progress | vocabulary_id, trạng thái đã học/cần ôn, thời điểm học, số lần ôn nếu cần |
| quiz_history | ID phiên, lesson/level, tổng câu, số đúng, thời điểm; chi tiết đáp án nếu cần xem lại lịch sử |

Bảng chi tiết câu trả lời chỉ thêm nếu đã thống nhất nhu cầu và schema. Số lượng từ và nguồn dữ liệu chưa chốt; không dùng dữ liệu không rõ quyền sử dụng. Không hardcode catalog thứ hai.

## Hợp đồng chức năng (tên API dự kiến, chưa triển khai)

- TV1–TV2: truy vấn lessons/vocabulary theo cấp độ/bài; search/lọc; getVocabularyById; đọc/đặt trạng thái favorite theo ID.
- TV2–TV3: ghi trạng thái từng từ sau Flashcard; thống kê distinct từ đã học/cần ôn, không tăng đếm chỉ vì mở màn hình.
- TV3–TV1: lưu một kết quả Quiz khi hoàn thành, đọc history/thống kê; thống nhất cách lưu chi tiết nếu cần xem lại.
- TV1–cả nhóm: model Vocabulary/Lesson Serializable nhỏ, ID thống nhất; AppConstants chứa Intent/Preference key. Không truyền danh sách lớn qua Intent.

## An toàn và tính nhất quán

Một DatabaseHelper extends SQLiteOpenHelper. Selection arguments, đóng Cursor, truy vấn nặng ở background thread và cập nhật View ở main thread. Ràng buộc ID duy nhất/foreign key phù hợp; ghi nhiều bảng liên quan trong transaction khi cần. Không tạo database riêng, tự đổi DB_VERSION hoặc xóa dữ liệu. Migration phải bảo toàn dữ liệu; không seed trùng. Không commit file .db. SharedPreferences chỉ cho onboarding/settings nhỏ.

Progress phải tính từ dữ liệu thật, không chia cho 0, quiz không vượt số từ/câu hợp lệ; chống lưu kết quả trùng khi mở lại/xoay màn. Favorites, Quiz và Flashcard lấy chung vocabulary ID. Schema, cột, API, nguồn seed và quy ước thống kê phải chốt trước khi module bắt đầu code.
