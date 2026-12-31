# VinzzXiters

## Config
Edit `app/src/main/assets/config.json`:

```json
{
  "targetPackage": "com.vinzz.rorr",
  "profiles": [
    { "id": "holo", "name": "HOLO", "source": "1" },
    { "id": "flado", "name": "SET FLADO ALOK AWAK", "source": "2" },
    { "id": "naruto", "name": "SET NARUTO ALOK AWAK", "source": "3" }
  ]
}
```

`targetPackage` is the package name used both for the destination folder and OPEN TARGET APK. Each profile's `source` selects its matching folder under `app/src/main/assets/lib/`.

## Source folders
- `lib/1/` -> HOLO
- `lib/2/` -> SET FLADO ALOK AWAK
- `lib/3/` -> SET NARUTO ALOK AWAK

Put the contents of each profile in its matching folder. Subfolder structure is preserved. Files with matching relative paths are overwritten; unrelated files in the destination are left untouched.

## Behavior
Each profile has its own ON/OFF switch and backup snapshot. ON copies that profile's files directly into `/sdcard/Android/data/<targetPackage>/`. OFF restores only paths touched by that profile. Avoid enabling multiple profiles simultaneously if their files overlap, because each profile keeps its own snapshot.

Start Shizuku, grant VinzzXiters permission, then use the profile switches. Build with the included GitHub Actions workflow.


## Tujuan tempel dan backup

Semua file dari `assets/lib/1`, `assets/lib/2`, atau `assets/lib/3` ditempel langsung ke:
`/sdcard/Android/data/`

Struktur subfolder di dalam folder sumber tetap dipertahankan. `targetPackage` pada `config.json` hanya dipakai oleh tombol **OPEN TARGET APK**, bukan sebagai tujuan penyalinan.

Saat profil ON:
- File sumber yang akan menimpa file lama: file lama dicadangkan secara individual.
- File sumber yang belum ada di Android/data: langsung dibuat tanpa backup.
- File lain yang tidak disentuh tidak diubah.

Saat profil OFF:
- File lama dikembalikan dari backup.
- File baru yang dibuat oleh profil dihapus.
- Backup lokal tetap disimpan agar tidak perlu mengambil backup ulang pada pemakaian berikutnya.

Lokasi backup: penyimpanan privat aplikasi `Android/data/com.vinzzxiters/files/vinzz-backup/`.
