# Lướt

Trình phát video cho Android, tập trung vào việc **tua**: hình đi theo ngón tay, thả tay là chạy tiếp đúng khung đang thấy.

*A Vietnamese-language Android video player built on Media3, made for people who seek a lot. [English summary](#english) below.*

![Màn hình phát](docs/man-phat.jpg)

## Tải về

Lấy tệp `Luot-<phiên bản>.apk` ở trang [Releases](../../releases/latest). Cần Android 12 trở lên, máy arm64. Giao diện chỉ có tiếng Việt.

## Có gì

**Tua**
- Kéo ngang để tua chính xác từng khung, hình đổi ngay theo tay. Quãng tua tự hợp với độ dài video và nhớ riêng cho từng video.
- Giữ để tăng tốc (mặc định ×4) có tiếng, trượt ngang để đổi tốc độ.
- Nút và chạm đôi để lùi, tới vài giây; từng khung một; quay về chỗ trước khi tua; lặp A-B; dấu trang.

**Xoay**
- Nút xoay riêng giao diện: các nút xoay theo tay cầm, hình đứng yên. Hợp với video lúc quay ngang lúc quay dọc. Vuốt nút sang trái, phải hoặc lên; giữ để tự xoay; mỗi video nhớ riêng.
- Nút xoay màn hình: chạm để đổi ngang, dọc; giữ để khoá.

**Phụ đề**
- SRT, VTT, và ASS vẽ bằng libass đúng kiểu gốc; phông thiếu thì tự tìm trên Google Fonts, hoặc nạp gói phông của bạn.
- Hai phụ đề cùng lúc, tìm phụ đề Việt và Anh trên mạng, chỉnh lệch giờ, kiểu chữ, vị trí.

**Hình và tiếng**
- Giải mã bằng chip, tự chuyển sang phần mềm khi hỏng. AC-3, E-AC-3, DTS, TrueHD dùng FFmpeg nếu máy không hỗ trợ.
- Màn hình chạy theo số khung của video khi xem yên, lên 120 Hz khi chạm.

**Khác**
- Danh sách phát tự lấy các video cùng thư mục, phát ở nền, cửa sổ nhỏ, chụp ảnh từ video.
- Mở từ ứng dụng [Jellyfin](https://jellyfin.org) như một trình phát ngoài, trả lại vị trí đang xem.
- Nút, thẻ báo, hàng nút nhanh đều sắp xếp lại được; sáu kiểu giao diện và màu chủ đạo tuỳ chọn.

| Xoay riêng giao diện | Kiểu kính lỏng | Cài đặt |
|---|---|---|
| ![](docs/xoay-giao-dien.jpg) | ![](docs/kinh-long.jpg) | ![](docs/cai-dat.jpg) |

Chưa hỗ trợ luồng HLS và DASH.

## Quyền và kết nối mạng

- **Video trên máy**: để tìm các video cùng thư mục. Quyền "mọi tệp" là tuỳ chọn, chỉ cần khi thư mục bị ẩn khỏi thư viện.
- Ứng dụng không có quảng cáo hay theo dõi. Ngoài địa chỉ video bạn mở và máy chủ Jellyfin của bạn, nó chỉ gọi Google Fonts (khi phụ đề ASS thiếu phông) và Cinemeta, OpenSubtitles qua cổng của Stremio (khi bạn bấm tìm phụ đề, có gửi tên phim).

## Tự dựng

Không dùng Gradle. Cần Windows PowerShell, JDK 17, Python 3, Android SDK với `platforms;android-36` và `build-tools;36.0.0`.

```powershell
$env:JAVA_HOME = "C:\duong\dan\jdk-17"
$env:ANDROID_HOME = "C:\duong\dan\Android\Sdk"
python tools/tai.py 1.10.2 lib   # tải thư viện, một lần
.\build.ps1                      # ra build\Luot-<phiên bản>.apk
```

Lần đầu, `build.ps1` tạo khoá ký riêng của bạn (`tua.keystore`), nên bản tự dựng không cài đè lên bản ở Releases được.

`test/` có các phép thử chạy trên máy tính cho phần tua, đồng bộ tiếng, bố cục và phụ đề.

## Giấy phép

[GPL-3.0](LICENSE), vì bản dựng gồm bộ giải mã FFmpeg của Jellyfin (GPL-3.0). Các thành phần khác và giấy phép của chúng ở [giayphep](giayphep/README.txt).

Lướt không liên quan tới YouTube, Jellyfin, Stremio hay OpenSubtitles.

## English

Lướt ("glide") is a video player for Android 12+ (arm64) built on Media3/ExoPlayer. The interface is in Vietnamese only.

- Frame-exact drag seeking with the picture following your finger; playback resumes from the frame you see.
- Hold to speed up with sound, A-B loop, bookmarks, frame stepping.
- Rotate only the controls while the picture stays still, for videos that change orientation midway; remembered per video.
- ASS subtitles through libass with automatic font lookup, dual subtitles, online subtitle search (English and Vietnamese).
- FFmpeg audio fallback for AC-3, E-AC-3, DTS and TrueHD.
- Display refresh rate follows the video while watching, 120 Hz while touching.
- Works as an external player for the Jellyfin Android app.

No ads, no tracking. No HLS/DASH support. Licensed under GPL-3.0.
