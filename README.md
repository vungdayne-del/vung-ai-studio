# VÙNG AI STUDIO

Ứng dụng Android sản xuất video AI cho nội dung khoa học, thiên văn, vũ trụ, công nghệ, Trái Đất và tâm lý học.
Kotlin · Jetpack Compose · MVVM · DataStore · GitHub Actions.

## Tình trạng hiện tại: phiên bản 0.3.0 (Giai đoạn 1, 2 và phần lớn Giai đoạn 3)

**Hoạt động thật (khi bạn cấu hình khóa API hợp lệ)**

- Giao diện tối, 5 tab; chọn ảnh/video; duyệt trước; lưu dự án bằng Room; cấu hình lưu bằng DataStore.
- **Cấu hình:** thêm / thay / xóa khóa API cho Gemini, OpenAI, ElevenLabs, Pexels (mã hóa bằng Android Keystore), kiểm tra kết nối thật, sửa tên mô hình, chọn nhà cung cấp viết kịch bản và giọng đọc.
- **Giọng đọc:** tải danh sách giọng từ API (ElevenLabs) hoặc danh sách giọng chuẩn của OpenAI (OpenAI không có API liệt kê giọng), nghe thử, chọn.
- **Tìm ảnh:** tìm trên Pexels bằng từ khóa, hoặc để AI đổi mô tả thành từ khóa; chạm để thêm ảnh vào dự án.
- **Tạo video:** kiểm tra đầu vào → hộp xác nhận chi phí → tác vụ nền (WorkManager): AI viết kịch bản (hoặc dùng lời thuyết minh bạn dán vào) → tạo giọng đọc qua API → ghép ảnh/video + giọng đọc thành MP4 ngay trên điện thoại (Media3 Transformer) theo tỷ lệ và chất lượng đã chọn.
- **Lịch sử:** danh sách các lần tạo, tiến trình, hủy, tạo lại (giữ kịch bản và giọng đọc đã có, không gọi API lại), mở video, lưu vào Thư viện, xem lời thuyết minh, xóa.

**Giới hạn đã biết ở 0.3.0 (nói thẳng)**

- Chưa chạy thử với khóa API thật và chưa thử ghép video trên thiết bị thật. Cần bạn thử và báo lỗi.
- Tác vụ chạy bằng WorkManager thông thường, chưa phải dịch vụ nền có thông báo. Video dài hoặc 2K có thể bị hệ điều hành dừng; khi đó tác vụ tự tiếp tục từ bước đã lưu (kịch bản, giọng đọc).
- Hủy giữa chừng: dừng sau khi lời gọi API đang chạy trả về. Lời gọi đã gửi vẫn có thể bị tính phí.
- Phông chữ, màu chữ, phụ đề, nhạc nền, hiệu ứng âm thanh, watermark **được lưu làm tùy chọn nhưng chưa được áp dụng lên video** (Giai đoạn 4). Chưa xuất/nhập SRT.
- Mẫu video chỉ ảnh hưởng giọng điệu kịch bản AI; chưa có mẫu riêng của người dùng.
- Mỗi lần chạy dùng danh sách cảnh hiện tại; thời lượng thật do độ dài giọng đọc quyết định, không phải con số chọn ở "Thời lượng" (số đó chỉ để AI viết kịch bản dài tương ứng).
- 2K phụ thuộc bộ mã hóa của thiết bị; có thể lỗi trên máy yếu.
- Chưa có tạo video trực tiếp bằng AI video từ xa (Veo, Runway…), chưa có tín dụng/chi phí thống kê (Giai đoạn 6).

| Chức năng chưa làm | Giai đoạn |
|---|---|
| Nhiều dự án, đặt tên, chọn thư mục xuất | 2 / 4 |
| SRT, nhạc nền, phông chữ, hiệu ứng, watermark trên video | 4 |
| Bộ não AI, thư viện kiến thức (RAG), phòng nghiên cứu | 5 |
| Thống kê chi phí API, cảnh báo chi phí chi tiết, kiểm thử | 6 |

Tab Tín dụng AI và Tài khoản hiện chỉ báo "chưa triển khai". Không có số dư giả.

## 1. Tải mã nguồn

```bash
git clone https://github.com/<tài-khoản-của-bạn>/<tên-repo>.git
```

Hoặc giải nén file ZIP, tạo repo mới trên GitHub và đẩy toàn bộ thư mục lên nhánh `main`.

## 2. Cấu hình API

API Key được nhập **trong ứng dụng** (tab Cấu hình) và lưu mã hóa trên máy.
Không đặt khóa bí mật trong mã nguồn, trong GitHub hay trong APK.

## 3. Build

**Trên GitHub (không cần máy tính cá nhân):** vào tab **Actions → Android Build → Run workflow**.
Workflow cũng tự chạy khi push, khi tạo Pull Request, và khi đẩy tag `v*`.

**Trên máy có Android Studio hoặc JDK 17 + Android SDK:**

```bash
gradle :app:assembleDebug
```

## 4. Tải APK

Mở lần chạy workflow thành công → mục **Artifacts** → tải `app-debug-apk` (giải nén ra `app-debug.apk`).
Khi đẩy tag phiên bản (ví dụ `v0.1.0`), APK được đính kèm vào trang **Releases**.

## 5. Cài đặt

1. Chép `app-debug.apk` vào điện thoại.
2. Mở file, cho phép "Cài đặt từ nguồn không rõ" nếu được hỏi.
3. Yêu cầu Android 8.0 (API 26) trở lên. Thiết kế hướng tới Android 14+.

## 6. Cập nhật phiên bản

1. Tăng `versionCode` và `versionName` trong `app/build.gradle.kts`.
2. Push lên `main`, hoặc tạo tag: `git tag v0.1.1 && git push origin v0.1.1`.
3. Tải APK mới và cài đè lên bản cũ. Dữ liệu được giữ nếu cùng chữ ký.

   Lưu ý: APK **debug** do mỗi máy build ký bằng khóa debug riêng. Nếu cài đè báo xung đột chữ ký, hãy gỡ bản cũ trước.
   Để có chữ ký ổn định, cấu hình ký bản release như bên dưới.

## Ký bản release (tùy chọn)

Tạo keystore trên máy của bạn, **không commit** lên repo. Sau đó thêm 5 Secrets trong
*Settings → Secrets and variables → Actions*:

| Secret | Nội dung |
|---|---|
| `VUNGAI_KEYSTORE_BASE64` | Keystore mã hóa base64 (`base64 -w0 release.jks`) |
| `VUNGAI_KEYSTORE_PASSWORD` | Mật khẩu keystore |
| `VUNGAI_KEY_ALIAS` | Alias của khóa |
| `VUNGAI_KEY_PASSWORD` | Mật khẩu khóa |

Khi đủ Secrets, workflow tạo thêm `app-release.apk`. Nếu thiếu, workflow chỉ tạo bản debug.

## Cấu trúc

```
app/src/main/java/com/vungai/studio/
  MainActivity.kt          Điều hướng 5 tab
  model/VideoConfig.kt     Mô hình cấu hình và tài liệu
  data/SettingsRepository  Lưu cấu hình (DataStore)
  ui/create/               Trang Tạo video + ViewModel
  ui/theme/                Giao diện tối
.github/workflows/android-build.yml
```

## Trạng thái kiểm thử

Bản 0.1.0 và 0.2.0 đã build thành công trên GitHub Actions (theo người dùng báo). Bản 0.3.0 (thêm WorkManager, Media3, mạng) **chưa được biên dịch hay chạy thử**
trong môi trường tạo mã. Nếu build lỗi hoặc tạo video lỗi, hãy gửi nhật ký lỗi hoặc thông báo trên màn hình để sửa.
