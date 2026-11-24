# Smart X — Flutter Android Project

This is a Flutter application project (Dart UI) with a **Java** Android host activity. It is not a Java-only Android app and does not use Kotlin for `MainActivity`.

## Identity
- App label: `Smart X`
- Android application ID / namespace: `com.smartx.vinzz`
- Flutter entry point: `lib/main.dart`
- Native Android entry point: `android/app/src/main/java/com/smartx/vinzz/MainActivity.java`

## Project structure

```text
lib/
  main.dart
  core/theme.dart
  screens/home.dart
  screens/downloader.dart
  screens/sticker.dart
  widgets/common.dart
android/app/src/main/
  java/com/smartx/vinzz/MainActivity.java
  res/...
```

## Dashboard and native integration
- Real-time clock, Indonesian Gregorian date, Hijri calendar calculation, day progress, midnight countdown, week number, and greeting.
- Prayer schedule card with Imsak, Subuh, Terbit, Dhuha, Dzuhur, Ashar, Maghrib, and Isya; attempts to refresh from the same prayer API referenced by the supplied HTML, with local fallback times if the service is unavailable.
- Android battery percentage and charging state, device model, Android version, and active network type are read through the Java `MethodChannel` bridge.
- Copy device status and Stay On control.
- Home / Tools / Credits navigation and Downloader / Sticker Maker entry points.
- TikTok downloader supports URL analysis, keyword search, video/photo results, and audio result where returned by the service.
- Instagram downloader supports media returned by the source API.
- Video results include an in-app playback preview (when the media host permits streaming).
- Video and image downloads are saved to the Smart X Gallery album; audio is saved to `Download/Smart X`.
- Downloader requests send platform-specific User-Agent and Referer headers, check HTTP status/content type, and show a more specific failure reason when the host rejects a download.
- Sticker Maker currently provides image selection and save-to-album flow; it does not yet perform automatic background removal or generate a WhatsApp sticker pack.

## Build

Requirements: Flutter SDK, Android SDK, and Android SDK Platform 36 (or adjust `compileSdk` / `targetSdk` in `android/app/build.gradle.kts` to the installed platform).

```bash
flutter pub get
flutter build apk --debug
# or
flutter build apk --release
```

APK output:
`build/app/outputs/flutter-apk/app-release.apk`

The project ZIP contains source code, Android Gradle wrapper, and resources. It is **not a precompiled APK**. The build has not been run in this environment because Flutter and Android SDK are not installed here.

## API notes
- Prayer schedule API and TikTok/Instagram downloader endpoints are third-party services and may change or become unavailable.
- YouTube was present as a menu option in the requested flow, but the supplied HTML did not contain a YouTube downloader API implementation. The app therefore does not pretend that YouTube downloads work.


### Android build compatibility fix

Android Gradle Plugin is pinned to 8.10.1, Gradle wrapper to 8.11.1, and Kotlin Gradle Plugin to 2.2.0. This provides the Kotlin `compilerOptions` API used by `image_picker_android` 0.8.13+17. The app entry point remains `MainActivity.java`; Kotlin is only a Gradle/plugin build dependency.

### Downloader update
The downloader screen now restores the source HTML video preview, lists TikTok HD/normal/watermarked variants when available, and adds request headers plus response validation to the media download path. Third-party TikTok/Instagram APIs and media hosts remain outside the app's control; a host outage, expired media URL, private post, or platform restriction can still prevent a download.


## Build APK hemat kuota (split per ABI)

Jalankan:

```bash
flutter pub get
flutter build apk --release --split-per-abi
```

APK akan dibuat terpisah di `build/app/outputs/flutter-apk/`:
- `app-armeabi-v7a-release.apk` — Android ARM 32-bit
- `app-arm64-v8a-release.apk` — Android ARM 64-bit (umumnya untuk HP Android modern)
- `app-x86_64-release.apk` — perangkat/emulator x86 64-bit

Pilih satu APK yang cocok dengan ABI perangkat agar ukuran unduhan lebih kecil. Tidak ada APK universal.

## GitHub Actions: build APK split per ABI

The repository includes `.github/workflows/build.yml`. GitHub Actions requires
this directory name to be **workflows** (plural) to discover and run workflows.
A copy is also provided at `.github/workflow/build.yml` (singular) as requested,
but GitHub will not automatically run the singular-path copy.

Run it from the repository's **Actions** tab using **Build Smart X APK (Split ABI)**,
or push to `main` / `master`. The workflow runs:

```bash
flutter pub get
flutter build apk --release --split-per-abi
```

The three APK files are uploaded as the `smart-x-release-apks` artifact:
`arm64-v8a`, `armeabi-v7a`, and `x86_64`.
