# Repository instructions

Đọc [AGENTS.md](../AGENTS.md), [README.md](../README.md) và Issue được giao trước khi chỉnh sửa. AGENTS.md là nguồn quy tắc chính.

- Java + XML, Material Design, SQLite offline-first; code đơn giản và giải thích được. Không Compose, backend hoặc dependency mới nếu chưa được duyệt.
- Chỉ sửa module được giao; không xóa/ghi đè code người khác hoặc tự sửa model, database, AppConstants, Manifest, Gradle, res/values, menu chung. Đề xuất thay đổi chung cho TV1.
- onCreate() ngắn, gọi hàm con; mỗi hàm một nhiệm vụ. Intent truyền object Serializable nhỏ, dùng AppConstants; kiểm tra kiểu/null.
- Đặt tên biến/hàm/resource có nghĩa theo AGENTS.md; không dùng a/b/c, tmp, obj hoặc bí danh SQL một ký tự (v/l/f). Giữ public API và resource ID đã công bố nếu chưa được TV1 duyệt.
- Dùng SQLite chung, không tạo nguồn dữ liệu trùng; UI bám Figma và docs/UI_GUIDELINES.md.
- Không force push, push main/develop, tự merge/bypass, git add . hoặc lệnh hủy thay đổi. Kiểm tra diff và báo kết quả build/test thật. Nếu chưa chạy, ghi chưa chạy.
