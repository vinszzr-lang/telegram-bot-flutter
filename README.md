# MuslimApk Native — v17.0.0

Pembaruan besar dari v16.4.4.

## v17.0.0
- Jadwal salat dihitung secara lokal dari koordinat lokasi, tanpa ketergantungan pada REST API VPS.
- Perhitungan menggunakan parameter hisab Indonesia (Subuh 20°, Isya 18°), waktu lokal perangkat, serta jadwal Subuh, Dzuhur, Ashar, Maghrib, dan Isya.
- Pengingat 10 menit sebelum dan saat masuk waktu salat memakai alarm presisi Android jika izin khusus diberikan; ada fallback bila izin tidak tersedia.
- Alarm dijadwalkan bergulir tiga hari ke depan dan dipulihkan setelah perangkat menyala ulang, perubahan tanggal, zona waktu, atau pembaruan aplikasi.
- Lokasi dapat berasal dari GPS/perangkat atau pencarian wilayah kecamatan, kabupaten, dan kota melalui geocoder Android.
- Tanggal Hijriah berganti setelah Maghrib berdasarkan waktu Maghrib lokasi; angka Arab ditampilkan pada baris Hijriah.
- Riwayat Surah dan Juz disimpan, yang terbaru berada di atas, lengkap dengan jam, hari, dan tanggal. Entri kedaluwarsa otomatis setelah tujuh hari.
- Pembacaan Juz menampilkan penanda nama surah dan basmalah pada pergantian surah (kecuali At-Taubah); nomor ayat tetap ditampilkan.
- Daftar Juz menampilkan rentang nama surah tanpa angka ayat.
- Pencarian surah mengabaikan tanda hubung/spasi dan menyediakan hasil terdekat untuk ejaan yang mirip.
- Doa harian diperluas menjadi 38 entri, termasuk doa populer bulan Rajab. Keterangan menyatakan riwayat doa Rajab tersebut diperselisihkan.
- Sambutan Home dan banner Ramadan diperbarui.
- GitHub Actions memvalidasi data, membangun APK release arm64, dan mengunggah artifact.

## Pengaturan pengingat
Pada Android 12 ke atas, izinkan **Alarms & reminders / alarm presisi** ketika diminta. Izin notifikasi juga harus aktif. Mode hemat baterai atau pembatasan otomatis dari produsen perangkat masih dapat memengaruhi pengiriman notifikasi.

## Catatan akurasi jadwal salat
Perhitungan lokal ini memakai parameter hisab yang digunakan di Indonesia, tetapi bukan salinan tabel jadwal resmi Kementerian Agama per kabupaten/kecamatan. Perbedaan beberapa menit dapat terjadi karena koordinat, pembulatan, elevasi, dan parameter lokal. Cocokkan dengan jadwal resmi Kemenag/Bimas Islam setempat bila membutuhkan ketetapan otoritatif.

## Build
Workflow GitHub Actions menjalankan:
1. Python 3.11 untuk menyiapkan aset Al-Qur'an per Juz.
2. JDK 17 dan Gradle 8.9.
3. `gradle assembleRelease --no-daemon`.
4. Mengunggah `app-release.apk` sebagai artifact.

Application ID: `com.muslimapk.app`
Target ABI: `arm64-v8a`\n\nKalender Hijriah memakai kalender Islam komputasional perangkat dan pergantian hari setelah Maghrib; tanggal awal bulan tetap dapat berbeda dari keputusan rukyat resmi setempat.
