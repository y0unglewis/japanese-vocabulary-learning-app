# AGENTS.md — Quy tắc code và phối hợp nhóm 19

Áp dụng cho mọi thành viên và AI coding agent trong repository. Đồ án Android Java + XML, offline-first, JLPT N5–N4. UI/UX quan trọng; code đơn giản, phù hợp kiến thức môn học và giải thích được khi vấn đáp. Nguồn phân công chính thức: [README.md](README.md) và Issue được giao. Đọc [CONTRIBUTING.md](CONTRIBUTING.md), [UI Guidelines](docs/UI_GUIDELINES.md), [Database](docs/DATABASE.md) trước khi sửa.

## 1. Phạm vi và quyền sở hữu

- TV1 Nguyễn Thị Như Ý: T01–T08; Foundation, Splash, Onboarding, Home, Favorites, Settings, tích hợp.
- TV2 Thái Duy Cường: T09–T16; Level/Lesson/Vocabulary/Flashcard.
- TV3 Phạm Thành Long: T17–T23; Quiz/Result/Answer Review/History/Progress.
- Chỉ sửa file thuộc module/Issue của mình. Trước khi sửa: đọc file, kiểm tra branch, git status và git diff; giữ thay đổi sẵn có của người dùng.
- TV1 điều phối AppConstants, model chung, DatabaseHelper, seed, AndroidManifest, Gradle, res/values, menu/style chung, tài liệu/rules. TV2/TV3 không tự sửa các file này; nêu yêu cầu trong Issue để TV1 duyệt hoặc thực hiện.
- Không xóa, đổi tên, ghi đè code/màn hình của người khác, bài cũ hoặc dữ liệu mẫu vì thấy dư. Nếu thật sự cần, mô tả tác động và xin duyệt trước. Không refactor/format toàn project trong PR tính năng.
- Không tạo lớp/database/model/constant/resource chung thứ hai; kiểm tra tên file trước khi tạo. Layout/drawable mới phải có tên riêng theo module. Không tự ý sửa chức năng ngoài Issue.
- Không thêm Firebase, backend, login thật, cloud sync, Compose, kiến trúc phức tạp hoặc thư viện ngoài phạm vi chưa được duyệt.

## 2. Java, Activity và Intent

- onCreate() ngắn: super, setContentView rồi gọi các hàm như initViews(), setupListeners(), loadData(), displayData(). Mỗi hàm một nhiệm vụ, tên dễ hiểu; tránh hàm khổng lồ, lặp logic hoặc tách hàm vô nghĩa.
- Java/XML, Activity/Adapter, SQLiteOpenHelper, SharedPreferences và Material Components tương thích. Comment tiếng Việt khi cần giải thích lý do/logic; không comment từng dòng hiển nhiên.
- Intent truyền nguyên đối tượng nhỏ (Vocabulary, Lesson, đối tượng kết quả phù hợp) triển khai Serializable khi chuyển đối tượng; không tách riêng Kanji/Hiragana/nghĩa thành nhiều extra. Key thống nhất trong AppConstants. Không truyền toàn bộ database/danh sách lớn/bitmap; chỉ truyền đối tượng cần thiết hoặc ID/tham số nhỏ theo hợp đồng chung.
```java
Intent intent = new Intent(this, VocabularyDetailActivity.class);
intent.putExtra(AppConstants.EXTRA_VOCABULARY, vocabulary);
startActivity(intent);
```
- Màn nhận kiểm tra null/kiểu trước khi sử dụng; dùng getSerializableExtra phù hợp API Android, không hardcode key. Đọc lại trạng thái thay đổi từ SQLite khi cần, không coi object Intent là nguồn dữ liệu duy nhất.
- SharedPreferences chỉ cho settings/onboarding nhỏ, key dùng AppConstants; không tự tạo nhiều nguồn lưu cùng trạng thái. Không lưu mật khẩu plaintext.
- Không hardcode danh sách học hoặc điểm; xử lý dữ liệu rỗng, index, số câu, lỗi đọc/lưu và tránh ghi nhận kết quả hai lần. Back quay về đúng màn; giữ trạng thái học khi cần, không clear task tùy tiện.

### Quy tắc đặt tên (Naming conventions)

- Dùng tiếng Anh có nghĩa, đặt theo mục đích/nghiệp vụ; biến và phương thức dùng camelCase, class PascalCase, hằng số UPPER_SNAKE_CASE. Resource Android mới dùng lower_snake_case.
- Không đặt tên mơ hồ hoặc cho có như a, b, c, tmp, obj, data1, data2. Tên ngắn có ngữ cảnh rõ như id, db, sql, i/j trong vòng lặp đơn giản được phép; không kéo dài tên vô ích.
- Hàm boolean ưu tiên is/has/can khi phù hợp; tên hàm thể hiện hành động. Ví dụ cursor, vocabularyId, selectedLesson, savedResult, isFavorite.
- SQL JOIN dùng tên bảng đầy đủ hoặc bí danh có nghĩa (vocabulary, lesson, favorite); không dùng bí danh một ký tự như v, l, f.
- Không đổi public API, key Intent, schema SQLite hoặc ID resource đã công bố nếu chưa thống nhất với TV1 và cập nhật đồng bộ các nơi sử dụng.

## 3. SQLite

- Một DatabaseHelper kế thừa SQLiteOpenHelper, một schema/seed chung do TV1 quản lý. Module dùng API thống nhất, không tạo database riêng hoặc sửa DB_VERSION/schema khi chưa được duyệt.
- Vocabulary/Favorites/Flashcard/Quiz/Progress dùng cùng ID từ và bài. TV1–TV2 thống nhất Favorites; TV2–TV3 thống nhất tiến độ; TV3 thống nhất lưu Quiz/History.
- Selection arguments/parameterized query cho input; đóng Cursor đúng cách, truy vấn nặng ngoài UI thread, cập nhật View trên UI thread. Không xóa database người dùng để sửa lỗi, không commit file .db, không tạo số liệu tiến độ giả.

## 4. UI/UX

- Bám Figma 24 frame và Design System chung; Material 3 nếu tương thích, MaterialButton/CardView/TextInputLayout, TabLayout/Chip khi phù hợp. Không tự đổi theme/brand.
- Màu, font, typography, spacing, shape dùng resource/theme chung; không hardcode màu, không thêm dependency UI tự ý. Text người dùng qua strings.xml theo điều phối TV1.
- Màn hình có hành động chính rõ ràng, trạng thái trống/lỗi/kết quả, phản hồi đúng/sai không chỉ dựa màu, nút chạm dễ và back hợp lý. Kiểm tra tiếng Nhật/dấu Việt, màn nhỏ, font lớn và bàn phím. Không thêm nút giả/placeholder không ghi chú.

## 5. Git và agent

- Không push trực tiếp main/develop, không force push; branch riêng từ develop đã cập nhật; PR về develop, review ít nhất 1 approval, nhóm trưởng điều phối merge. develop → main qua release PR.
- Không tự merge PR hoặc bypass ruleset. Không làm cùng file/branch nếu chưa phối hợp. Không chạy git reset --hard, git clean -fd, git restore . hoặc checkout -- . để ép đồng bộ.
- Trước switch/pull/merge kiểm tra status; commit đúng nhánh hoặc stash có tên nếu cần. Khi conflict, dừng và hỏi chủ sở hữu file; không Accept Yours/Theirs hàng loạt.
- Chỉ stage file thuộc Issue, không git add . / git add -A; kiểm tra git diff --cached --name-status và diff. Không commit secrets, local.properties, database thiết bị, build output hay cấu hình máy.
- Agent phải đọc rules + Issue, nêu phạm vi, báo thay đổi chung cần duyệt; dừng khi gặp yêu cầu ngoài quyền. Không tự nhận đã chạy build/test nếu chưa chạy.

## 6. Checklist bàn giao

- [ ] Đúng Issue, nhánh, phạm vi file, không mất code khác.
- [ ] onCreate/hàm nhỏ, object Intent + AppConstants, dữ liệu SQLite chung.
- [ ] Tên biến/hàm/resource và bí danh SQL rõ nghĩa, đúng quy ước naming.
- [ ] git diff --check và staged diff sạch lỗi; không file bí mật hoặc xóa ngoài phạm vi.
- [ ] Gradle Sync/build thực tế, thử emulator/thiết bị, nút/back và trường hợp rỗng/lỗi.
- [ ] PR ghi Issue, người làm, file, screenshot, bước test, phần demo/chưa test.
- [ ] Không gọi task hoàn thành nếu còn blocker; báo rõ cho nhóm trưởng.
