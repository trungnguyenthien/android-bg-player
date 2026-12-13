# DrStrange Player — Screen & Technical Specification

## 1. Tổng quan kiến trúc (MVVM + Media3)

- **UI Layer (`MainActivity.kt`)**: Jetpack Compose + Material 3 (`DrStrangeColorScheme` nền tối `#0A0B0F` / `#14161F` với 3 màu nhấn: Cam đỏ `#FF4D29`, Vàng `#FFB800`, Blue `#2E86FF`).
- **ViewModel (`ui/PlayerViewModel.kt`)**: Quản lý `StateFlow<PlayerUiState>` (tab đang chọn, Grid/List, Fullscreen, danh sách Video/Folder/History, hộp thoại Rename/Delete/Resume).
- **Data / Persistence**:
  - `LibraryStore.kt`: Lưu danh sách video lẻ và thư mục (`SharedPreferences` + `DocumentsContract` / SAF).
  - `PlaybackHistoryStore.kt`: Lưu lịch sử phát (URI, tên, `positionMs`, `durationMs`, tối đa 50 mục).
- **Background Playback (`PlaybackService.kt`)**: `MediaSessionService` + `ExoPlayer` (Media3), hỗ trợ phát nền khi nhấn Home/khóa màn hình, dừng hẳn khi vuốt tắt app (`onTaskRemoved`), và nhận `ACTION_VIEW` (`video/*`) để làm trình phát mặc định.

---

## 2. Splash Screen
- **Giao diện**: Ảnh toàn màn hình (`R.drawable.splash_bg`, `ContentScale.Crop`).
- **Kỹ thuật**: Hiển thị 1.5 giây khi mở app từ Launcher; tự động bỏ qua nếu mở trực tiếp file video qua `Intent.ACTION_VIEW`.

---

## 3. Tab 1 — Player (Chế độ thường & Fullscreen)

### 3.1. Chế độ thường (`!isFullscreen`)
- **Top Bar**: Tiêu đề `"DrStrange Player"`, nút mở file nhanh (`FolderOpen`).
- **Vùng Video**: `AndroidView` bọc `PlayerView` (`useController = false`), chiếm phần không gian còn lại (`Modifier.weight(1f)`), nền đen.
- **Thanh điều khiển cố định (bo góc `topStart = 16.dp, topEnd = 16.dp`)**:
  - Tiêu đề video (`maxLines = 2`).
  - Thanh progress mỏng `2.dp` màu Cam đỏ (`#FF4D29`), núm tròn `12.dp`, hiển thị `currentPos` (trái) và `totalDurMs` (phải), hỗ trợ kéo tua.
  - Hàng nút: **Speed** (`0.5x` – `2.0x`), **Mute/Unmute**, **Loop** (`REPEAT_MODE_ONE` / `OFF`), **Play/Pause**, **Fullscreen**.
- **Empty State**: `EmptyStateView` với thông báo `"Nothing Playing"`.

### 3.2. Chế độ Fullscreen (`isFullscreen == true`)
- **Orientation & System Bars**: Tự động chọn `SCREEN_ORIENTATION_SENSOR_PORTRAIT` (video dọc) hoặc `SCREEN_ORIENTATION_SENSOR_LANDSCAPE` (video ngang); ẩn `statusBars`, giữ `navigationBars` visible.
- **Khu vực chống xung đột hệ thống**: Chừa 2 thanh trên & dưới bằng đúng chiều cao `statusBars` (tối thiểu `24.dp`), màu xám đậm `#1B1B1B`.
- **Gestures (`GestureDetector` + `setOnTouchListener`)**:
  - **Chạm 1 lần vùng 1/3 giữa**: Play / Pause (khi Pause có nút Play tròn `64.dp` ở giữa màn hình; khi Resume tự lùi lại **1s**).
  - **Chạm 1 lần 2 bên**: Ẩn/hiện thanh điều khiển (`AnimatedVisibility` fadeIn/fadeOut, tự ẩn sau 1.5s).
  - **Chạm đúp trái/phải**: Tua lùi / tới **10s** (`-10s` / `+10s`).
  - **Vuốt dọc trái/phải** (ngoài vùng 80dp trên/dưới): Tăng/giảm **Độ sáng** (trái) hoặc **Âm lượng** (phải), hiển thị icon + `%`.
  - **Vuốt ngang**: Tua nhanh (**3dp/s**), đồng bộ thanh progress và hiển thị **thumbnail xem trước** (`MediaMetadataRetriever`, `160.dp x 90.dp`) cố định ở `TopCenter`.
- **Overlay Controls**:
  - **Top Left**: Nút Minimize (`FullscreenExit`).
  - **Top Right**: Nút Speed + Mute/Unmute.
  - **Bottom Bar**: Thanh progress mỏng, thời gian trái/phải, nút **Loop** (`30.dp`) và **Play/Pause** (`32.dp`) căn giữa.

---

## 4. Tab 2 — Video
- **Top Bar**: Nút **Add Video** (`LibraryAdd`) và **Change View Type** (`GridView` / `ViewList`).
- **Danh sách**: Hỗ trợ chế độ **List** (`maxLines = 2`) và **Grid 2 cột** (thumbnail `16:9` tải bất đồng bộ).
- **Thao tác Swipe (List)**: Vuốt trái để **Rename** file vật lý (`DocumentsContract.renameDocument`), vuốt phải để **Xoá khỏi tab Video** (giữ nguyên file vật lý).
- **Empty State**: `"No Videos Yet"` + nút `"ADD VIDEO"`.

---

## 5. Tab 3 — Folder
- **Danh sách thư mục**:
  - **Top Bar**: Nút **Add Folder** (`CreateNewFolder`, `OpenDocumentTree`).
  - **Item**: Tên thư mục (`maxLines = 2`), nút xoá khỏi danh sách.
  - **Empty State**: `"No Folders Yet"` + nút `"ADD FOLDER"`.
- **Màn hình chi tiết thư mục (`selectedFolder != null`)**:
  - **Top Bar**: Nút Back (`ArrowBack`), tên thư mục, nút **Grid/List**. (Ẩn Top Bar chính).
  - **Tự động reload & Pull-to-Refresh**: Reload khi mở thư mục hoặc quay lại từ background (`ON_RESUME`), hỗ trợ kéo xuống làm mới (`PullToRefreshBox`).
  - **Thao tác Swipe (List)**: Vuốt trái để **Rename** file vật lý, vuốt phải để **Xoá vĩnh viễn file vật lý** (`DocumentsContract.deleteDocument` + hộp thoại xác nhận).
  - **Empty State**: `"Empty Folder"` + nút `"TRY AGAIN"`.

---

## 6. Tab 4 — History
- **Top Bar**: Tiêu đề `"History"` và nút `"Clear All"` (khi có dữ liệu).
- **Danh sách**: Hiển thị tên video (`maxLines = 2`) và mốc thời gian đã xem (`Resume at mm:ss / mm:ss`). Chạm vào để phát tiếp; vuốt phải để xoá khỏi lịch sử.
- **Resume Prompt**: Khi mở lại video có tiến độ > 3s từ bất kỳ tab nào, hiện hộp thoại hỏi **Resume** hoặc **Play from Start**.
- **Empty State**: `"No History Yet"`.
