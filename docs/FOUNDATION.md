# Android foundation — Issue #3

- Namespace/applicationId: com.example.japanese_vocabulary_learning_app; tên hiển thị tạm Kotoba theo Figma.
- Java 17 + XML; AGP 8.7.3, Gradle 8.9, compileSdk 35, minSdk 24, targetSdk 34 (cấu hình tương thích dựa trên GearHub, dành cho đồ án sideload; không phải cấu hình phát hành Play Store).
- Material Components 1.12.0, AppCompat 1.7.0, RecyclerView 1.3.2. Không Internet permission, Firebase, tài khoản online hoặc backend.
- HomeActivity/activity_home là màn khung để kiểm tra theme, không phải Home hoàn chỉnh của Issue #6. Chưa dựng Splash/Onboarding và UI của TV2/TV3.
- Packages: model, database, adapter, ui, util (tạo khi có class thực tế). AppConstants dùng chung.
- NavigationHelper.bind(activity, R.id.nav_...) dùng với BottomNavigationView ID bottomNav + menu main_navigation. Màn đích dự kiến: HomeActivity, LevelSelectionActivity, FlashcardDeckActivity, QuizSettingsActivity, LearningProgressActivity trong ui. Khi module có Activity, báo TV1 đăng ký Manifest; không thêm Activity giả. Favorites/Settings/History mở bằng Intent từ màn phù hợp, không thêm tab. Năm tab là khung đề xuất; đối chiếu Home Figma khi hoàn thiện.
- Màu Figma: #C65D7B, #F8EDEB, #FFF9F9, #E9D5D3, #6B4F4F, #8A7B7B. Có biến thể đậm cho nút/chữ. Figma định hướng Be Vietnam Pro và Noto Sans JP; hiện dùng font hệ thống/fallback hỗ trợ Nhật, chờ nhập font có license. Icon vector nền tảng là tạm, chưa phải export bộ asset Figma.
- Gradle Wrapper 8.9 được thêm với JAR do Gradle tạo (khớp SHA blob của GearHub). Chạy Gradle Sync, assembleDebug và emulator trước khi merge; xem docs/CI_SETUP.md. Build CI không thay cho kiểm thử UI.

## Hợp đồng UI

Dùng Theme.Kotoba, Widget.Kotoba.PrimaryButton/OutlinedButton/Card, TextAppearance.Kotoba.Title/Body/Japanese, màu kotoba_* và dimens chung. Không viết theme mới cho mỗi Activity. TV2/TV3 làm đúng Issue, không sửa Manifest, model, constants, database/schema, theme hay Gradle nếu chưa duyệt.
