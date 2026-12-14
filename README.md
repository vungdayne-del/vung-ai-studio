# VÙNG AI STUDIO

Ứng dụng Android sản xuất video AI cho nội dung khoa học, thiên văn, vũ trụ, công nghệ, Trái Đất và tâm lý học.
Kotlin · Jetpack Compose · MVVM · DataStore · GitHub Actions.

## Tình trạng hiện tại: phiên bản 0.2.0 (Giai đoạn 1 và 2)

**Mới ở 0.2.0:** ảnh/video bạn chọn được sao chép vào bộ nhớ riêng của app và lưu danh sách bằng Room.
Đóng hẳn app rồi mở lại, dự án hiện tại vẫn còn. Có hiển thị dung lượng đang dùng và báo lỗi khi hết bộ nhớ.
Xóa cảnh hoặc "Xóa tất cả" sẽ xóa luôn tệp đã sao chép.
Hiện app có **một dự án hiện tại**; chưa có danh sách nhiều dự án và chưa chọn được thư mục xuất (cần khi có bước xuất video).

**Đã hoạt động thật**

- Giao diện tối, thanh điều hướng 5 tab (Tạo video, Cấu hình, Lịch sử, Tín dụng AI, Tài khoản).
- Trang Tạo video: chọn nhiều ảnh / nhiều video từ điện thoại bằng bộ chọn hệ thống (không cần cấp quyền).
- Duyệt trước: xem thumbnail, đổi thứ tự cảnh, xóa cảnh, tính thời lượng dự kiến mỗi cảnh.
- Bộ công cụ: đảo thứ tự, xóa tất cả.
- Tuỳ chọn thời lượng, mẫu, kiểu giọng + tốc độ, nhạc, phông, phụ đề, hiệu ứng, chất lượng, watermark, ngôn ngữ, tỷ lệ khung hình. Tất cả được lưu bằng DataStore và còn nguyên sau khi mở lại app.
- Nút **Tạo video** kiểm tra dữ liệu đầu vào và báo rõ rằng chưa có nhà cung cấp AI. Nó không giả lập thành công.

**Chưa triển khai (nói rõ để không gây hiểu nhầm)**

| Chức năng | Giai đoạn |
|---|---|
| Nhiều dự án, đặt tên dự án, chọn thư mục xuất video | 2 (phần còn lại) / 4 |
| Cấu hình API Key, kết nối Gemini / OpenAI / ElevenLabs, giọng đọc thật, nghe thử, tìm ảnh, tạo video | 3 |
| Xuất SRT, nhạc nền, phông chữ trên video, hiệu ứng, ghép/xử lý video | 4 |
| Bộ não AI, thư viện kiến thức (RAG), phòng nghiên cứu | 5 |
| Lịch sử, thống kê chi phí API, hoàn thiện cấu hình | 6 |

Tab Cấu hình, Lịch sử, Tín dụng AI, Tài khoản hiện chỉ hiển thị trạng thái "chưa triển khai". Không có số dư hay dữ liệu giả.

## 1. Tải mã nguồn

```bash
git clone https://github.com/<tài-khoản-của-bạn>/<tên-repo>.git
```

Hoặc giải nén file ZIP, tạo repo mới trên GitHub và đẩy toàn bộ thư mục lên nhánh `main`.

## 2. Cấu hình API

Chưa cần ở bản 0.1.0. Từ Giai đoạn 3, API Key được nhập **trong ứng dụng** (tab Cấu hình) và lưu trên máy.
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

Bản 0.1.0 đã build thành công trên GitHub Actions (theo người dùng báo). Bản 0.2.0 (thêm Room + KSP) **chưa được biên dịch hay cài thử**
trong môi trường tạo mã. Nếu build lỗi, hãy gửi nhật ký lỗi để sửa.
