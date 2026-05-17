# FitTrack (Lab 04)

Wear OS app sử dụng Health Services `ExerciseClient` để theo dõi nhịp tim, calo, khoảng cách và thời gian hoạt động trong buổi tập. Kết quả được lưu vào SQLite khi kết thúc buổi tập, và kỷ lục cá nhân được lưu bằng SharedPreferences.

## Tính năng
- Màn hình **Ready** hiển thị kỷ lục cá nhân (best distance / calories / duration)
- Theo dõi **nhịp tim** real-time với phân vùng màu theo zone (Rest / Fat Burn / Cardio / Peak)
- Theo dõi **calo, khoảng cách, thời gian, số vòng** liên tục
- Start / Pause / Resume / End workout qua `ExerciseClient`
- Lưu lịch sử buổi tập vào **SQLite**
- Lưu kỷ lục cá nhân vào **SharedPreferences**
- Foreground notification khi đang tập

## Chạy ứng dụng
1. Mở project trong Android Studio.
2. Deploy lên thiết bị Wear OS 3+ hoặc Wear OS emulator.
3. Cấp quyền khi được hỏi và nhấn **START** để bắt đầu.

## Build
```
./gradlew assembleDebug
```

## Tests
```
./gradlew test
```
