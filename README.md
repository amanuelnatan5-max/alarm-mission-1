# Mission Alarm (Native Android)

Mission Alarm is a strict, native Android (Kotlin + Jetpack Compose) morning alarm application designed for Samsung Galaxy M53 5G and Android 8.0+ (API 26+) devices. When the alarm fires, it remains active until all five morning missions are completed in order:

1. **Mission 01 — Push-ups (10 reps)**: Verified on-device using CameraX + MediaPipe Pose Landmarker.
2. **Mission 02 — Wash Face**: Manual completion confirmation.
3. **Mission 03 — Bodyweight Squats (20 reps)**: Verified on-device using CameraX + MediaPipe Pose Landmarker.
4. **Mission 04 — Push-ups Set 2 (10 reps)**: Second set verified via camera pose detection.
5. **Mission 05 — Drink Water**: Manual completion confirmation, immediately silencing the alarm.

## How to Build the APK with GitHub Actions (No Coding Required)

1. Push or upload this entire project to your GitHub repository (make sure the `.github/workflows/build-android.yml` file is included at the top level of the repository).
2. Open your repository on **github.com** and click the **Actions** tab at the top.
3. Click **Build Android Debug APK** on the left, and wait for the green checkmark (or click **Run workflow** to trigger it manually).
4. Open the completed workflow run, scroll down to **Artifacts**, and click **MissionAlarm-debug-apk** to download the `.zip` file.
5. Extract the `.zip` to get `app-debug.apk`.

## Installing on Your Samsung Galaxy M53 5G

1. Transfer `app-debug.apk` to your Samsung Galaxy M53 5G (via USB cable, Google Drive, or Quick Share).
2. Tap `app-debug.apk` in the Samsung **My Files** app.
3. If prompted, tap **Settings** and enable **Allow from this source**, then tap **Install**.
4. Open **Mission Alarm**, tap the **Shield/Permissions** icon at the top right, and grant:
   - Camera Access
   - Alarm Notifications
   - Exact Alarms
   - Full-Screen Alarm Display
   - Battery Optimization Exemption (**Unrestricted**)
5. On Samsung One UI, also open **Phone Settings → Battery → Background usage limits → Never auto sleeping apps** and add **Mission Alarm**.

## Important Android Limitations

- No standard Android app can ring if the phone is powered off, if you **Force Stop** the app in system settings, if required permissions are revoked, or if the app is uninstalled.
- All camera pose detection runs 100% locally on your phone using MediaPipe; no video or photos are stored or uploaded.
