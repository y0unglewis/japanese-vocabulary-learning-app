# CI Android — Foundation

Foundation dùng AGP 8.7.3, Gradle Wrapper 8.9, JDK 17, compileSdk 35, minSdk 24, targetSdk 34. CI đã được cấu hình trên feature/project-foundation sau khi có source; không thay ruleset hoặc đặt required check trong lần này.

## Local
Windows: .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
Linux/macOS: ./gradlew :app:assembleDebug :app:testDebugUnitTest

Gradle Sync và cài Android SDK 35/build-tools 35.0.0 nếu thiếu. Test SQLite trên emulator: .\gradlew.bat :app:connectedDebugAndroidTest.

## GitHub Actions
.github/workflows/android-build.yml chạy khi push develop/feature/fix và PR develop/main hoặc nhánh foundation (stacked PR). Setup JDK/SDK, dùng wrapper, build APK và unit tests. Nếu có Android instrumented tests, chạy trên emulator API 30 x86_64; upload APK khi job thành công. Chỉ quyền contents: read; không dùng secrets, không có server backend.

Không đánh dấu PASS nếu chưa có kết quả của đúng commit. Sau khi workflow chạy xanh trên PR thật, TV1 cân nhắc required check. UI vẫn cần mở trên emulator/thiết bị để review. Không bypass PR approval.
