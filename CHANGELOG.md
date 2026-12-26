## v16.4.0
- Memperbaiki pemuatan ayat surah dengan cache lokal dan fallback API jika aset juz belum tersedia.
- Animasi tab mengikuti arah navigasi.
- Countdown sholat tampil sebagai HH:MM:SS di sisi kanan.
- Tab Lainnya menggantikan Kitab dan hanya menampilkan Coming Soon.
- Ukuran teks Latin/terjemahan mengikuti skala Qur’an; ukuran Hadis dan Doa disimpan terpisah.

# Changelog

## 16.3.0
- Jadwal sholat dipindahkan menjadi bagian dari Home; kartu hanya menampilkan nama sholat berikutnya dan waktu, tanpa hitung mundur jam/menit/detik.
- Tab Sholat dialihkan menjadi Kitab dengan halaman Coming Soon untuk koleksi seperti Maulid Simtudduror dan Barzanji.
- Pengaturan kota/kabupaten dan lokasi perangkat dipindahkan ke halaman Pengaturan.
- Tombol pengaturan di header kini membuka/menutup halaman Pengaturan secara langsung.
- Memperbaiki tampilan pembaca surah agar dashboard Home tidak ikut tampil.
- Bookmark ayat dan hasil pencarian ayat membuka surah serta menggulir ke ayat yang dipilih setelah daftar selesai ditata.
- Swipe dan tap tab memakai satu animasi transisi agar tidak saling bertabrakan.
- Label kota/kabupaten dilengkapi provinsi jika berhasil diperoleh dari Geocoder.

## 16.2.2
- Redesigned the Home dual calendar with equal Masehi/Hijriah columns, weekday, full Hijri date, and Arabic month name.
- Restyled the next-prayer countdown panel with a premium emerald treatment and a clear HH:MM:SS display.
- Added Android notification permission and scheduled reminders 10 minutes before and at each prayer time.
- Added province context to geocoded area labels (including Kabupaten Blitar · Jawa Timur).
- Added a custom emerald-and-gold launcher icon and a monochrome prayer notification icon.
v16.4.3: bundled surah index, reading position, calendar icons and Ramadan/Quran banner order. Verse text still requires internet on first load.
\n\n## v17.0.0\n- Major offline prayer schedule, alarm reliability, Hijri, Quran history/Juz reading, search, and daily dua improvements.\n

## v17.1.0 — Ramadan Home Refresh
- Home greeting now changes by local time (morning, afternoon, evening, night) with emoji and Arabic salam.
- Ramadan banner is placed above the unchanged Qur’an feature card and includes a live countdown and “Lihat Persiapan” shortcut.
- “Lihat Persiapan” opens the renamed “Doa & Niat” tab; Ramadan-specific niat and duas are listed first.
- Prayer reminders use a normal, silent notification channel (no notification sound or vibration). Android still uses an internal time scheduler to deliver reminders in the background; this is not an audible alarm.
\n## v17.1.2\n- Beranda disusun ulang mengikuti referensi MuslimApk: salam, kalender Masehi/Hijriah dan jam, jadwal sholat terdekat, banner Ramadan, ruang ibadah harian, dan fitur.\n- Menghapus permintaan izin khusus alarm presisi; izin notifikasi tetap diminta.\n
## v17.1.3
- Mempertahankan seluruh resource visual dari arsip v17.1.1, termasuk artwork Ramadan PNG/WebP, ikon launcher, dan drawable vector.
- Menyesuaikan banner Ramadan dengan tiga chip hitung mundur Hari/Jam/Menit seperti referensi.
- Tidak menambahkan izin exact alarm; pengingat memakai alarm non-presisi dan izin notifikasi Android.
