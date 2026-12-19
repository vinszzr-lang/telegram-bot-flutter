# MuslimApk Native 64-bit — v16.2.0

Premium Islamic Android app source project, based on the working v15 native project and the v16 premium UI layer.

## v16.2.0 updates
- Quran font zoom updates visible ayah text without replacing the reader adapter, preserving scroll position.
- Full-width Hijri date display with day, month, and year.
- Wide Ramadan 1448 H image banner with live days, hours, and minutes countdown.
- Home next-prayer countdown with a one-minute arrival announcement.
- Prayer API refresh immediately after city selection, two minutes after each prayer time, and once at local date rollover; not on every prayer-tab visit.
- Location lookup prioritizes the regency/city administrative area, mapping subdistricts such as Udanawu to Kabupaten Blitar before querying the city-only API.

## Build

The GitHub Actions workflow builds a release APK for `arm64-v8a`. It downloads the Quran data before compiling. To build locally, use Gradle 8.9 and JDK 17:

```bash
python3 scripts/fetch_quran_per_juz.py
gradle assembleRelease --no-daemon
```

Output: `app/build/outputs/apk/release/app-release.apk`.
