# CI Android — chuẩn bị sau Foundation

Repo đang chỉ có tài liệu, chưa có Gradle wrapper/Android module. Không bật workflow build ngay để tránh check đỏ giả hoặc khóa PR.

T01/T02 (TV1): chốt AGP/Gradle wrapper, compileSdk/minSdk, JDK tương thích; kiểm tra build local bằng .\gradlew.bat :app:assembleDebug (Windows) hoặc ./gradlew :app:assembleDebug. Bổ sung .gitignore và đảm bảo wrapper có quyền thực thi trên Linux.

Sau khi project đã build được, thêm .github/workflows/android-build.yml theo mẫu GearHub, điều chỉnh đúng phiên bản thực tế: checkout, setup Java, Android SDK, Gradle wrapper, assembleDebug; chạy khi push feature/fix/develop và PR develop/main. Quyền Actions tối thiểu, không secrets nếu không cần. Không dùng skip để báo PASS giả. Có thể thêm unit tests khi phù hợp.

Nhóm trưởng xác nhận workflow chạy xanh trên PR thật rồi mới xem xét đặt required status check trên ruleset. Hiện main/develop có ruleset PR + 1 approval, chặn force push/xóa; vẫn có admin bypass, không sử dụng để bỏ review. CI build không thay thế test emulator và screenshot. Chưa kích hoạt CI hoặc đổi ruleset trong lần cập nhật tài liệu này.
