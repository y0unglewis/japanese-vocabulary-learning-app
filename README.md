# Japanese Vocabulary Learning App

**Nhóm:** 19  
**Môn học:** Lập trình di động — đồ án cuối kỳ  
**Đề tài:** Ứng dụng hỗ trợ học và ôn tập từ vựng tiếng Nhật (JLPT N5–N4).

> Trạng thái: Planning / UI-UX Design. Phân công 3 thành viên được chốt ngày 03/12/2026. Foundation đang được triển khai ở Issue #3; SQLite ở Issue #4. Các module học tập chưa được xác nhận hoàn thành.

## Phạm vi và công nghệ

Ứng dụng offline-first: Vocabulary (danh sách, chi tiết, tìm kiếm/lọc), Flashcard (học và đánh dấu cần ôn), Quiz (trắc nghiệm và kết quả), Favorites, Learning Progress/Quiz History, Settings và Onboarding.

- Android Studio, Java + XML, Material Design (ưu tiên Material 3 tương thích), Git/GitHub, Figma.
- SQLite qua SQLiteOpenHelper/SQLiteDatabase; SharedPreferences cho thiết lập nhỏ và trạng thái onboarding.
- N5–N4 là phạm vi dự kiến; số lượng từ, nguồn dữ liệu, cấu trúc bài học sẽ chốt trước khi seed. Không yêu cầu login thật, Firebase, backend, đồng bộ đám mây hoặc tính năng ngoài phạm vi nếu chưa được duyệt.

## Figma — phân công 3 thành viên

[Figma chung](https://www.figma.com/design/CRrZn0BlXLxURrJ57E6MS3/japanese-vocabulary-learning-app?node-id=3-3) · Page 02 - App Screens. Giữ nguyên số frame; trạng thái thực hiện do từng người cập nhật. Design System do TV1 điều phối.

| Thành viên | Frame | Nội dung | Số màn |
| --- | --- | --- | ---: |
| TV1 — Nguyễn Thị Như Ý (nhóm trưởng) | 01–05, 22–24 | Splash, Onboarding Introduction/Practice/Progress, Home, Favorites List, Empty Favorites, Settings | 8 |
| TV2 — Thái Duy Cường | 06–14 | Level Selection, Lesson List, Vocabulary List/Details, Flashcard Deck Selection/Settings/Front/Back/Completion | 9 |
| TV3 — Phạm Thành Long | 15–21 | Quiz Settings/Question/Incorrect Answer Feedback/Results/Answer Review, Learning Progress, Quiz History | 7 |
| Tổng | 01–24 | 24 frame (bao gồm các trạng thái của cùng một màn hình) | 24 |

### Phân công code (nguồn chính thức)

Mỗi người thiết kế Figma và triển khai Java/XML, dữ liệu và kiểm thử cho module mình. Mã T01–T23 là mã nhiệm vụ, không phải số GitHub Issue. Từng Issue nhóm theo module/nhánh.

| ID | Người | Nhiệm vụ | Nhánh |
| --- | --- | --- | --- |
| T01 | TV1 | Khởi tạo project Android Java/XML | `feature/project-foundation` |
| T02 | TV1 | Design System, Material, navigation chung | `feature/project-foundation` |
| T03 | TV1 | SQLite, schema, model, dữ liệu mẫu | `feature/database` |
| T04 | TV1 | Splash/Onboarding (01–04) | `feature/onboarding` |
| T05 | TV1 | Home Dashboard (05) | `feature/home` |
| T06 | TV1 | Favorites và trạng thái trống (22–23) | `feature/favorites` |
| T07 | TV1 | Settings (24) | `feature/settings` |
| T08 | TV1 | Tích hợp PR, review, test toàn app | `fix/integration` |
| T09 | TV2 | Chọn JLPT N5/N4 (06) | `feature/vocabulary` |
| T10 | TV2 | Danh sách bài (07) | `feature/vocabulary` |
| T11 | TV2 | Danh sách từ, tìm kiếm/lọc (08) | `feature/vocabulary` |
| T12 | TV2 | Chi tiết Kanji, Hiragana, nghĩa, ví dụ (09) | `feature/vocabulary` |
| T13 | TV2 | Đánh dấu yêu thích, đồng bộ với TV1 | `feature/vocabulary` |
| T14 | TV2 | Chọn deck/thiết lập Flashcard (10–11) | `feature/flashcard` |
| T15 | TV2 | Lật thẻ, trước/sau (12–13) | `feature/flashcard` |
| T16 | TV2 | Đã học/cần ôn, kết thúc và lưu tiến độ (14) | `feature/flashcard` |
| T17 | TV3 | Chọn cấp độ/bài học Quiz (15) | `feature/quiz` |
| T18 | TV3 | Tạo câu hỏi từ vocabulary chung | `feature/quiz` |
| T19 | TV3 | Chọn đáp án, phản hồi đúng/sai, chuyển câu (16–17) | `feature/quiz` |
| T20 | TV3 | Tính điểm/kết quả (18) | `feature/quiz` |
| T21 | TV3 | Xem lại đáp án sai (19) | `feature/quiz` |
| T22 | TV3 | Lưu và xem lịch sử Quiz (21) | `feature/quiz-history` |
| T23 | TV3 | Thống kê Flashcard/Quiz, tiến độ (20) | `feature/learning-progress` |

### GitHub Issues

[Danh sách Issues](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues) — 12 Issues theo module, bao phủ T01–T23. Thành viên đọc Issue trước khi tạo nhánh.

| Issue | Nhiệm vụ | Người | Module |
| --- | --- | --- | --- |
| [#3](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/3) | T01–T02 | TV1 | Foundation |
| [#4](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/4) | T03 | TV1 | Database |
| [#5](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/5) | T04 | TV1 | Onboarding |
| [#6](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/6) | T05 | TV1 | Home |
| [#7](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/7) | T06 | TV1 | Favorites |
| [#8](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/8) | T07 | TV1 | Settings |
| [#9](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/9) | T08 | TV1 | Integration |
| [#10](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/10) | T09–T13 | TV2 | Vocabulary |
| [#11](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/11) | T14–T16 | TV2 | Flashcard |
| [#12](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/12) | T17–T21 | TV3 | Quiz |
| [#13](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/13) | T22 | TV3 | Quiz History |
| [#14](https://github.com/y0unglewis/japanese-vocabulary-learning-app/issues/14) | T23 | TV3 | Learning Progress |

### Quyền sửa file

Tên file dưới đây là dự kiến, chốt khi TV1 khởi tạo project.

| Người | Phạm vi chủ động sửa |
| --- | --- |
| TV1 | Foundation, Splash/Onboarding, Home, Favorites, Settings; AppConstants, database, model dùng chung, Manifest, Gradle, res/values, menu chung và tài liệu chung. |
| TV2 | Level/Lesson/Vocabulary/Flashcard Activity, Adapter, layout/drawable riêng của module. |
| TV3 | Quiz/Result/Answer Review/Quiz History/Progress Activity, Adapter, layout/drawable riêng của module. |

Các file chung do TV1 duyệt. TV2/TV3 đề xuất API/schema/Intent key trong Issue trước khi sửa. Xem [AGENTS.md](AGENTS.md), [UI Guidelines](docs/UI_GUIDELINES.md), [Database](docs/DATABASE.md).

## Thứ tự triển khai

1. Cập nhật rules và phân công; mỗi người hoàn thiện Figma phần mình theo Design System.
2. TV1 khởi tạo project, chốt SDK/JDK/Gradle, theme/navigation, model, constants, schema và API dùng chung; bật CI build phù hợp.
3. Các module code song song từ develop đã có foundation; dữ liệu mẫu chỉ dùng tạm trong UI riêng nếu ghi rõ và thay bằng SQLite trước khi nghiệm thu.
4. TV1 điều phối tích hợp Favorites ↔ Vocabulary, Flashcard ↔ Progress, Quiz ↔ History/Progress; kiểm thử toàn luồng và UI.
5. Review, build, demo, hoàn thiện báo cáo; PR develop → main.

## Git workflow

Đọc [CONTRIBUTING.md](CONTRIBUTING.md) trước khi code. Mỗi module có nhánh riêng từ develop, PR về develop, ít nhất 1 approval và kiểm thử. Không push trực tiếp main/develop, force push, tự merge PR, sửa file ngoài phạm vi hay stage toàn bộ project.

```powershell
git clone https://github.com/y0unglewis/japanese-vocabulary-learning-app.git
cd japanese-vocabulary-learning-app
git fetch origin
git switch develop
git pull --ff-only origin develop
git switch -c feature/vocabulary
```

Tên nhánh ví dụ cho TV2; dùng tên trong bảng phân công. Chỉ stage từng file thuộc Issue. PR cần screenshot, bước test, ghi rõ phần chưa kiểm thử.

## Getting started

Cần Android Studio, Android SDK, Git và emulator/thiết bị thật. Sau khi T01 hoàn tất, mở project bằng Android Studio, Gradle Sync, chạy `./gradlew :app:assembleDebug` (Windows: `.\gradlew.bat :app:assembleDebug`). Source nền tảng ở nhánh feature/project-foundation; sau khi PR được duyệt và merge, pull develop để dùng chung. Xem [Foundation](docs/FOUNDATION.md).

## Tài liệu

- [AGENTS.md](AGENTS.md): quy tắc bắt buộc cho người và AI agents.
- [CONTRIBUTING.md](CONTRIBUTING.md): Git/PR.
- [UI Guidelines](docs/UI_GUIDELINES.md): chuẩn UI/UX.
- [Database](docs/DATABASE.md): hợp đồng dữ liệu dự kiến.
- [CI setup](docs/CI_SETUP.md): chuẩn bị CI sau foundation.
