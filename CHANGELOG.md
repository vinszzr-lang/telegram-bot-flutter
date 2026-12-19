# Changelog — Premium UI Edition (v16.0.0)

- Menggunakan source native v15 sebagai fondasi: MainActivity, struktur navigasi, reader, layout item, serta alur jadwal sholat tetap dipertahankan.
- Mendesain ulang dashboard Home dengan tema emerald-gold, greeting, tanggal Masehi/Hijriah, jam, countdown Ramadan, hero Qur'an, shortcut fitur, lanjut membaca, bookmark, dan ringkasan lokasi sholat.
- Menambahkan dialog daftar ayat tersimpan yang dapat membuka kembali surah dan ayat terkait.
- Menambahkan pencarian ayat lintas juz ketika kata kunci tidak cocok dengan nama/arti surah.
- Menambahkan filter teks di dalam daftar ayat surah yang sedang dibuka.
- Menyegarkan palet warna light/dark menjadi emerald dan gold.
- Memperbarui versionCode menjadi 10 dan versionName menjadi 16.0.0.
- Mempertahankan workflow GitHub Actions yang mengunduh dataset Al-Qur'an sebelum build release arm64-v8a.

## Verifikasi

XML, JSON, dan sintaks skrip Python diperiksa. Build APK penuh dan uji runtime Android belum dijalankan karena Android SDK tidak tersedia pada lingkungan penyusunan ZIP ini.
