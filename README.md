# MuslimApk Native 64-bit — v16.1.0

Premium Islamic Android app source project, based on the working v15 native project and the v16 premium UI layer.

## v16.1.0 updates
- Smooth content transitions for Home shortcuts, bottom navigation tabs, and Quran reader layer changes.
- Safe transition cancellation for rapid navigation taps.
- Stable day-based Ramadan countdown, normalized to midnight and recalculated once per local day.
- Ramadan countdown positioned near the bottom of Home.
- More prominent Gregorian and Hijri date panel near the top of Home.

## Build

The GitHub Actions workflow builds a release APK for `arm64-v8a`. It downloads the Quran data before compiling. To build locally, use Gradle 8.9 and JDK 17:

```bash
python3 scripts/fetch_quran_per_juz.py
gradle assembleRelease --no-daemon
```

Output: `app/build/outputs/apk/release/app-release.apk`.
