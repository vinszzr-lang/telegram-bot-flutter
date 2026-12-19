# MuslimHub — Android Native Java

Aplikasi Android native Java dengan tema emerald gelap, navigasi lima tab, pembaca Al-Qur'an, koleksi hadis, doa harian, dan jadwal salat.

## Fitur yang benar-benar terhubung
- Daftar 114 surah dari AlQuran Cloud.
- Pembaca ayat dengan teks Arab Utsmani, terjemahan Indonesia, dan transliterasi latin Indonesia.
- Tombol **Unduh seluruh 114 surah**: mengunduh teks Arab + terjemahan + transliterasi lalu menyimpan per surah ke perangkat. Setelah berhasil, seluruh surah dapat dibuka offline.
- Cache otomatis per surah ketika surah dibuka saat online.
- Koleksi hadis Bukhari, Muslim, Tirmidzi, Nasai, Abu Dawud, dan Ibnu Majah. Setiap kitab mengambil 30 hadis awal dan menyimpan hasilnya agar dapat dibaca lagi offline.
- 15 doa harian dengan teks Arab, latin, arti, dan rujukan.
- Jadwal salat melalui API Nexray, kota dapat diganti (default Blitar).
- Pencarian surah/doa, tasbih, pengaturan latin/terjemahan.

## Build APK lewat GitHub Actions
1. Upload seluruh isi folder ini ke root repository GitHub.
2. Buka **Actions** → **Build MuslimHub APK** → **Run workflow**.
3. Setelah selesai, unduh artifact `MuslimHub-debug-apk`.
4. Workflow menggunakan `android-actions/setup-android@v4`, Java 17, Gradle 8.9, SDK 35. Paket SDK `tools` yang sudah deprecated tidak diminta.

## Mode offline
- Al-Qur'an: unduh seluruh surah satu kali dari halaman Qur'an. Data disimpan per surah di SharedPreferences. Jika hanya membuka satu surah, hanya surah itu yang tersedia offline.
- Hadis: 30 hadis awal per kitab disimpan setelah pertama kali berhasil dimuat.
- Doa: 15 entri bawaan tersedia offline.
- Jadwal salat: memerlukan internet untuk sinkronisasi.

## Batasan yang perlu diketahui
Ini sudah memakai data API nyata, bukan teks ayat contoh. Namun, koleksi hadis yang ditampilkan baru 30 hadis awal dari masing-masing enam kitab; bukan keseluruhan isi kitab. Doa bawaan berjumlah 15. Audio murottal, kompas kiblat, kalender Hijriah, dan Asmaul Husna belum menjadi fitur aktif pada build ini.

Transliterasi `id-skb` dari Quran JSON dinyatakan oleh sumbernya sebagai hasil generasi mesin yang belum ditinjau pembaca ahli. Periksa `ATTRIBUTION.md` untuk sumber dan catatan lisensi. Sebelum distribusi publik, verifikasi konten dan lakukan proses tashih LPMQ yang berlaku.

## Struktur
- `app/src/main/java/com/muslimhub/app/MainActivity.java` — UI dan alur data native Java.
- `app/src/main/AndroidManifest.xml` — permission internet dan launcher.
- `.github/workflows/build-apk.yml` — CI build APK.
- `ATTRIBUTION.md` — sumber data dan catatan lisensi.
