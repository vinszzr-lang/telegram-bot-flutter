# MuslimHub

Aplikasi Android Islami native Java dengan tema emerald gelap, terinspirasi dari pola navigasi dan tata letak referensi QuranKu.

## Build APK melalui GitHub Actions
1. Buat repository GitHub baru.
2. Upload seluruh isi folder project ini ke repository.
3. Buka tab **Actions**.
4. Jalankan workflow **Build MuslimHub APK** (atau push ke `main`/`master`).
5. Setelah selesai, buka hasil workflow dan unduh artifact `MuslimHub-debug-apk`.
6. Ekstrak ZIP artifact untuk mendapatkan `app-debug.apk`.

## Build lokal
Memerlukan Android SDK, JDK 17, dan Gradle 8.9:
```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## Isi versi awal
- Navigasi lima tab: Qur'an, Salat, Hadis, Doa, Lainnya.
- Daftar 114 surah untuk navigasi awal.
- Pencarian surah dan doa.
- Halaman pembaca contoh dengan kontrol latin/terjemahan.
- Jadwal salat contoh/offline (bukan jadwal resmi lokasi).
- Daftar contoh doa dan hadis.
- Menu tasbih sederhana, Asmaul Husna, kiblat (informasi awal), kalender, bookmark, dan pengaturan tema.

## Catatan data dan akurasi
Versi ini adalah fondasi aplikasi yang dapat dibuild, bukan rilis konten agama lengkap. Dataset doa dan hadis masih berupa sampel; teks Al-Qur'an lengkap, terjemahan resmi, audio, dan koleksi hadis terverifikasi perlu dimasukkan dari sumber yang memiliki izin dan rujukan yang jelas sebelum dipublikasikan. Jadwal salat yang tampil adalah data demo dan tidak boleh dijadikan acuan ibadah.
