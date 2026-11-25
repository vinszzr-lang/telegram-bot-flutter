# Smart X — Flutter Android

Dashboard Smart X dengan tema gelap navy dan aksen teal/cyan, kalender Masehi–Hijriah, hitung mundur Ramadan, jadwal sholat, cuaca BMKG, dan status perangkat.

## Fitur dashboard
- Jam, tanggal, dan progres hari secara real-time.
- Cuaca BMKG Desa Mangunan, Kecamatan Udanawu, Kabupaten Blitar (ADM4 `35.05.02.2006`). Ikon SVG dibaca langsung dari properti `image` pada respons BMKG.
- Ringkasan cuaca hanya menampilkan suhu dan kategori sederhana: Cerah, Berawan, Mendung, atau Hujan.
- Kalender Hijriah dengan fallback lokal saat layanan kalender tidak tersedia.
- Hitung mundur Ramadan 1448 H. Tanggal 8 Februari 2027 adalah perkiraan hisab dan dapat berubah mengikuti penetapan resmi.
- Jadwal Imsak, Subuh, Terbit, Dhuha, Dzuhur, Ashar, Maghrib, dan Isya.
- Countdown otomatis ke salat fardhu berikutnya: Subuh → Dzuhur → Ashar → Maghrib → Isya → Subuh hari berikutnya. Setelah waktu salat tercapai, target berpindah otomatis.
- Status perangkat, baterai, jaringan, salin status, dan Stay On.
- Menu Downloader dan Sticker Maker dari proyek sumber tetap disertakan.

## Build APK lokal
Memerlukan Flutter stable dan Android SDK.

```bash
flutter pub get
flutter build apk --release --split-per-abi
```

Perintah `--split-per-abi` menghasilkan APK terpisah untuk ARM 32-bit (`armeabi-v7a`), ARM 64-bit (`arm64-v8a`), dan x86_64 di `build/app/outputs/flutter-apk/`. Pilih APK yang sesuai dengan arsitektur perangkat; kebanyakan HP Android modern memakai `arm64-v8a`.

## Build APK melalui GitHub Actions
1. Buat repository GitHub dan upload seluruh isi folder `SmartX_Flutter_Project`.
2. Pastikan workflow berada di `.github/workflows/build.yml`.
3. Buka tab **Actions** lalu jalankan workflow **Build Smart X APK** (atau push ke branch `main`/`master`).
4. Unduh artifact `smart-x-release-apks` dari hasil workflow. Isinya APK terpisah per ABI (`armeabi-v7a`, `arm64-v8a`, dan `x86_64`), bukan satu APK universal.

## Sumber cuaca
BMKG Open Data: `https://api.bmkg.go.id/publik/prakiraan-cuaca?adm4=35.05.02.2006`

Aplikasi menampilkan BMKG sebagai sumber data. Prakiraan BMKG diperbarui berkala; aplikasi meminta ulang data setiap tiga jam dan saat dibuka.
