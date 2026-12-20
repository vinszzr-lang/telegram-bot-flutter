## v16.4.0
- Memperbaiki pemuatan ayat surah dengan cache lokal dan fallback API jika aset juz belum tersedia.
- Animasi tab mengikuti arah navigasi.
- Countdown sholat tampil sebagai HH:MM:SS di sisi kanan.
- Tab Lainnya menggantikan Kitab dan hanya menampilkan Coming Soon.
- Ukuran teks Latin/terjemahan mengikuti skala Qur’an; ukuran Hadis dan Doa disimpan terpisah.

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

## v16.2.2 UI & prayer reminders
- Home calendar now presents weekday + full Gregorian date and full Hijri date with the Arabic month name in balanced columns.
- The next-prayer countdown uses an emerald/gold panel with a large HH:MM:SS display.
- Android 13+ notification permission is requested; prayer reminders are scheduled for 10 minutes before and at each prayer time using the fetched city schedule.
- Location-derived region labels include the province when provided by Android Geocoder (e.g. Kabupaten Blitar · Jawa Timur).
- Added a custom emerald-and-gold launcher icon and a dedicated monochrome notification glyph.


### Pembaruan 16.3.0
Jadwal sholat kini tampil di Home, tab terakhir menjadi halaman Kitab Coming Soon, dan pengaturan lokasi dipusatkan di Pengaturan. Perbaikan navigasi Qur'an mencakup pemisahan dashboard dari halaman baca serta pemulihan posisi ayat bookmark.
