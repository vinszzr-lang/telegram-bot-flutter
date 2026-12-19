# MuslimApk Native 64-bit — Premium UI Edition

Proyek ini menggunakan fondasi native Android v15 (Kotlin + XML) dan mempertahankan alur navigasi serta pembaca data yang sudah ada. Pembaruan UI menambahkan dashboard premium bernuansa emerald-gold, akses cepat, lanjut membaca, daftar ayat tersimpan, pencarian ayat, dan palet tema terang/gelap.

## Build APK

Build release melalui GitHub Actions (`Build MuslimApk Native (64-bit Full Offline)`). Workflow mengunduh dataset Al-Qur’an 114 surah ke `app/src/main/assets/juz/` sebelum menjalankan Gradle. APK release arm64-v8a tersedia sebagai artifact workflow.

Build lokal membutuhkan JDK 17, Android SDK (compileSdk 35), dan Gradle 8.9. Jalankan `gradle assembleRelease`.

## Catatan data Qur’an

Folder `assets/juz/` memang diisi saat workflow build oleh `scripts/fetch_quran_per_juz.py`; file hasil unduhan tidak disimpan di repository ZIP agar ukuran source tetap kecil. Build lokal harus menjalankan skrip tersebut lebih dulu.
