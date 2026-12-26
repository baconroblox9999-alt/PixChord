# TODO: PixChord 1.3.3-alpha (app nghe nhạc Android)

## Đã xong (✓)
- [x] Tìm repo: D:\AndroidStudioProjects\MyApplication (.git tồn tại)
- [x] Kiểm tra git status, branch rebuild/1.3.3-alpha, commit 61b9008 (HEAD)
- [x] Xem commit dc608af, fc95106, 9e0a7d4 (tất cả đều trên branch rebuild/1.3.3-alpha)
- [x] Xem diff SettingsScreen.kt (đã sửa: animation, color/icon cho các tab, about page hoàn thiện)
- [x] Build thành công (gradle assembleDebug)

## Cần làm tiếp (✗)
- [ ] Kiểm tra và sửa lỗi lyrics đồng bộ bị giật (phần 1)
- [ ] Kiểm tra và sửa lỗi màn lyrics vỡ (phần 2): bỏ hộp bìa mờ/khung đen, nền phẳng, chữ không tràn/đè
- [ ] Cài đặt tuỳ chỉnh còn thiếu (phần 3): equalizer, settings icon, chip định dạng, Google Cast, v.v.
- [ ] Thêm tuỳ chỉnh còn thiếu từ PixelPlayer, Metrolist, BitChord (phần 4): tuỳ chỉnh chưa hoạt động, tắt bật, màu sắc

## Lưu ý
- Không commit, push, build, cài lên máy nếu chưa test
- Chỉ làm 2 lỗi: (a) màn lyrics vỡ, (b) lyrics đồng bộ giật
- Dùng adb cài app, commit, push, cập nhật TODO.md
- Kiểm tra trên máy thực tế trước khi báo xong