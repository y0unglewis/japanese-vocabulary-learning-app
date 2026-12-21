# UI Guidelines — Japanese Vocabulary Learning App

[Figma chung](https://www.figma.com/design/CRrZn0BlXLxURrJ57E6MS3/japanese-vocabulary-learning-app?node-id=3-3) là nguồn bố cục. Page Design System do TV1 điều phối. Frame 360×800 hiện có là kích thước tham chiếu, không phải kích thước Android bắt buộc. Màu gốc đã đọc từ Figma: primary #C65D7B, background #F8EDEB, surface #FFF9F9, border #E9D5D3, text #6B4F4F, muted #8A7B7B. Font theo Figma: Be Vietnam Pro cho tiếng Việt và Noto Sans JP cho Nhật; bản foundation đang dùng font hệ thống hỗ trợ Việt/Nhật, chưa nhúng font. Không copy palette GearHub. Dùng biến thể primary_dark #9D3E5D và text_secondary #735F60 cho chữ/nút tương phản tốt hơn. Xem [Foundation](FOUNDATION.md).

## Quy chuẩn

- Material 3 theme (nếu SDK/thư viện tương thích), MaterialButton, MaterialCardView, TextInputLayout/TextInputEditText, TabLayout/Chip khi hợp lý. Không thêm dependency chưa duyệt.
- Dùng colors.xml, themes/styles.xml, dimens.xml, strings.xml chung do TV1 thiết lập. Đề xuất spacing 8/16/24dp, lề 16dp, vùng chạm tối thiểu 48dp, tiêu đề 22–24sp, body 14–16sp; chỉnh theo Figma và khả năng đọc.
- Nhật ngữ: Kanji/Hiragana rõ, không cắt dấu, nghĩa Việt dễ đọc; chữ dài xuống dòng; font fallback hỗ trợ Nhật/Việt. Không hardcode màu hoặc hệ font riêng.
- Mỗi màn có CTA chính, thứ bậc nội dung, icon dễ hiểu/contentDescription, trạng thái chọn/bấm/disabled. Không dùng màu là tín hiệu duy nhất cho đúng/sai.
- Empty state cho Favorites/search/quiz history; lỗi đọc dữ liệu có hướng xử lý; kết quả học phản ánh dữ liệu thực tế.
- Flashcard front/back là trạng thái, không cần Activity riêng cho mỗi frame. Quiz feedback cũng có thể là trạng thái cùng màn; tránh Activity thừa. Back và navigation nhất quán.
- Test màn nhỏ 360dp, font scale lớn, bàn phím, scroll và trạng thái xoay màn phù hợp. Chụp screenshot cùng emulator/kích thước khi bàn giao.

## Phối hợp

TV1 thiết lập theme/resource, TV2/TV3 dùng lại. File/layout riêng đặt tên theo module. Không ghi đè component của người khác. Figma và XML cần tương ứng; nếu thay thiết kế, ghi rõ trong PR. Không tuyên bố UI hoàn chỉnh nếu chưa chạy thực tế.

## UI Polish — Ref #37

- Giữ Home hiện tại làm mẫu. Các màn cấp chính dùng `NavigationHelper.bind()` để áp dụng chiều cao tối thiểu 76dp, icon 24dp, bộ icon Home và typography/tint giống Home; không tạo menu mới hoặc đổi ID. Màn con giữ nút Back, không thêm tab tùy ý.
- Onboarding dùng cùng kích thước minh họa, indicator ba bước và nút chính full-width. Favorites và Settings dùng header, card, khoảng cách và màu Kotoba chung. Tham khảo ảnh AI trên Figma `00 - References` (board 6:5, 6:6, 6:7), không sử dụng ảnh board như UI thực tế.
