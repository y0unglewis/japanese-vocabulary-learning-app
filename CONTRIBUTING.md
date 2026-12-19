# Hướng dẫn Git — nhóm 19 (Windows PowerShell)

Đọc [AGENTS.md](AGENTS.md), [README.md](README.md) và Issue được giao. Nhóm trưởng cấp quyền collaborator trước khi push. Không copy dấu nhắc PS C:\\...>.

## 1. Clone và tạo nhánh

```powershell
git clone https://github.com/y0unglewis/japanese-vocabulary-learning-app.git
cd japanese-vocabulary-learning-app
git fetch origin
git switch develop
git pull --ff-only origin develop
git status
git switch -c feature/vocabulary
```

Nếu develop chưa có local: `git switch -c develop --track origin/develop`. Tên feature/vocabulary là ví dụ TV2; dùng tên trong README/Issue. Nếu nhánh đã tồn tại dùng git switch thay vì tạo lại. Chỉ tạo nhánh code sau khi foundation sẵn sàng.

## 2. Commit đúng phạm vi

Ví dụ sau khi T01 tạo cấu trúc app (đổi đường dẫn theo source thực tế):
```powershell
git status
git diff
git diff --check
git add app/src/main/res/layout/activity_vocabulary.xml
git diff --cached --name-status
git diff --cached
git commit -m "feat: implement vocabulary screen"
git push -u origin feature/vocabulary
```

Thêm từng file của mình; không git add . / -A hoặc cả src. Không stage xóa/đổi tên file ngoài Issue. Prefix feat/fix/docs/style/refactor/test/chore phù hợp nội dung.

## 3. Pull request

Base develop, compare nhánh riêng. Ghi Ref #Issue (hoặc Closes #Issue khi thực sự hoàn tất; nếu develop không phải default branch, nhóm trưởng kiểm tra và đóng Issue thủ công sau nghiệm thu). Checklist, file, ảnh Figma/emulator, thao tác test, hạn chế. Ít nhất 1 approval; TV1 điều phối merge. Không tự merge hoặc bypass.

## 4. Cập nhật từ develop

Khi working tree sạch:
```powershell
git fetch origin
git merge origin/develop
```

Nếu conflict, dừng, gửi git status và đoạn conflict cho chủ file. Không chọn Accept Yours/Theirs toàn bộ, không reset/clean/restore để mất code. Nếu local changes: commit đúng nhánh hoặc stash có tên. Nếu push bị từ chối: fetch, kiểm tra và phối hợp, không force.

Sau PR merge: switch develop, pull --ff-only; tạo nhánh mới cho task khác. Release ổn định qua PR develop → main. Ruleset hiện có yêu cầu PR/1 approval; không dùng quyền bypass để bỏ review. CI sẽ thêm sau khi có source ([CI setup](docs/CI_SETUP.md)).

## 5. Không commit

Secrets, mật khẩu, API key, local.properties, file .db, .gradle, build output, cấu hình IDE cá nhân. Không tự sửa file chung/Manifest/schema/Gradle hoặc xóa code của người khác. Build/test báo theo kết quả thực tế.
