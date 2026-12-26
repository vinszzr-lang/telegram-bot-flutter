# MuslimApk Native — v17.1.3

Pembaruan besar dari v16.4.4.

## v17.0.0
- Jadwal salat dihitung secara lokal dari koordinat lokasi, tanpa ketergantungan pada REST API VPS.
- Perhitungan menggunakan parameter hisab Indonesia (Subuh 20°, Isya 18°), waktu lokal perangkat, serta jadwal Subuh, Dzuhur, Ashar, Maghrib, dan Isya.
- Pengingat waktu salat dijadwalkan bergulir tiga hari ke depan menggunakan mekanisme alarm Android non-presisi; tidak meminta izin khusus Alarms & reminders.
- Izin runtime yang diminta saat aplikasi dibuka hanya notifikasi. Izin lokasi hanya diminta jika pengguna memilih fitur lokasi perangkat.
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
Aplikasi hanya meminta izin notifikasi saat pertama dibuka. Pengingat dapat dipengaruhi pembatasan baterai dan kebijakan Android/perangkat. Tidak ada permintaan izin khusus alarm presisi.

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

## Aset visual bawaan
- `app/src/main/res/drawable-nodpi/banner_ramadan.png` — artwork utama banner Ramadan Home.
- `app/src/main/res/drawable-nodpi/ramadan_banner.webp` — artwork Ramadan alternatif yang tetap disertakan.
- `app/src/main/res/mipmap-nodpi/ic_launcher.png` — ikon aplikasi.
- Ikon navigasi, kalender, tema, Qur'an, Hadis, Doa, pengaturan, dan bookmark disimpan sebagai drawable vector XML di `app/src/main/res/drawable/`.

Semua aset dari arsip v17.1.1 dipertahankan; tidak ada folder resource yang sengaja dihapus.
