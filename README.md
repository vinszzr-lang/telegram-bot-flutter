# VinzzXiters Java

## Destination
Set each profile's destination in `app/src/main/assets/config.json`, for example:
`/sdcard/Android/data/com.vinzz.rorr`

Do not add a trailing slash. Source files belong in `app/src/main/assets/lib/1`, `2`, and `3`.

## Backup and restore behavior
Before a profile first applies, the app uses Shizuku to copy the entire destination package folder, including nested folders and hidden files, into the app's app-specific external files area under `vinzz-backup/<profile-id>/snapshot`.

It then applies the selected source files. The profile records which relative file paths it touched. When switched OFF, it restores only those touched paths from the snapshot. If a touched path did not exist before APPLY, that newly created file is removed. Other package files are left alone.

The snapshot is created once per profile activation cycle and deleted after successful restore. Keep enough free storage for a full copy of the target package. Do not clear app data or uninstall VinzzXiters before restoring. Use one profile at a time; do not apply multiple profiles to the same destination simultaneously, because each profile's snapshot represents the destination state at its own first APPLY.

## Shizuku
1. Start Shizuku using a supported activation method.
2. Open VinzzXiters and tap CONNECT / AUTHORIZE SHIZUKU.
3. Approve the permission request in Shizuku.
4. Confirm `TERHUBUNG • AUTHORIZED` before applying a profile.

Shizuku authorization does not guarantee access on every Android version/device. Test with a non-critical package folder first.
