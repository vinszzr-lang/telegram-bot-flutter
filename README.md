# MuslimApk Native — v17

Aplikasi Android Islami berbasis Kotlin/Android Native dengan tampilan emerald yang mempertahankan desain dasar project v16.

## Fitur
- Al-Qur'an 114 surah dan 30 juz, teks Arab, latin, serta terjemahan Indonesia.
- Database Al-Qur'an dipaketkan ke dalam APK saat workflow build berjalan. Setelah APK terpasang, membaca Al-Qur'an tidak memerlukan unduhan data awal maupun koneksi internet.
- Pencarian nama surah.
- Pembaca ayat dengan opsi tampil/sembunyikan latin dan terjemahan tanpa kehilangan posisi scroll.
- Bookmark ayat tersimpan secara lokal dan dapat dibuka dari ikon bookmark di header.
- Salin teks ayat, doa, dan hadis.
- 20 doa dan 50 hadis yang tersedia di `app/src/main/assets/data.json`, dengan tampilan Arab, latin, arti, serta kategori/riwayat.
- Pencarian doa dan hadis.
- Jadwal salat berdasarkan kota melalui API Nexray; kota dapat diatur manual atau menggunakan lokasi perangkat.
- Tema terang/gelap mengikuti preferensi perangkat dan pilihan pengguna.

## Build APK melalui GitHub Actions
1. Upload seluruh isi folder project ini ke root repository GitHub.
2. Buka tab **Actions**.
3. Pilih workflow **Build MuslimApk Native (64-bit Full Offline)**.
4. Jalankan **Run workflow** atau push ke branch `main`.
5. Tunggu sampai job selesai, lalu unduh artifact `MuslimApk-Native-64bit-FullOffline`.

Workflow menjalankan `scripts/fetch_quran_per_juz.py` pada runner GitHub. Script mengambil dataset Qur'an dari API equran.id, memvalidasi 114 surah dan lebih dari 6.200 ayat, lalu menyimpan 30 file juz dan indeks surah ke `app/src/main/assets/juz/` sebelum APK dikompilasi. Ini adalah proses **build-time**, bukan unduhan ketika aplikasi dijalankan.

## Catatan
- Jadwal salat memerlukan internet untuk sinkronisasi API; kota terakhir disimpan dan respons terakhir di-cache.
- Data jadwal dari API pihak ketiga dapat berbeda dari jadwal resmi masjid/Kementerian Agama setempat.
- Teks Arab, transliterasi, terjemahan, doa, dan hadis perlu pemeriksaan/rujukan ke sumber tepercaya sebelum publikasi luas.
- APK release ditandatangani dengan debug signing untuk memudahkan pengujian. Untuk rilis Play Store, buat keystore pribadi dan konfigurasi signing release sendiri.
- Target ABI saat ini `arm64-v8a` sesuai konfigurasi project.
