#!/usr/bin/env python3
"""
Mengambil Al-Qur'an lengkap 114 surah (Juz 1-30) beserta teks Arab, Latin,
dan terjemahan Bahasa Indonesia dari API equran.id v2, lalu:
1. Memisahkannya menjadi 1 file JSON per juz (juz_1.json s/d juz_30.json)
2. Membuat surah_index.json berisi daftar 114 surah (Al-Fatihah s/d An-Nas)
   beserta mapping file juz mana saja yang berisi surah tersebut.
"""
import json
import os
import sys
import time
import urllib.request

OUT_DIR = "app/src/main/assets/juz"
os.makedirs(OUT_DIR, exist_ok=True)

JUZ_STARTS = [
    (1, 1), (2, 142), (2, 253), (3, 93), (4, 24),
    (4, 148), (5, 82), (6, 111), (7, 88), (8, 41),
    (9, 93), (11, 6), (12, 53), (15, 1), (17, 1),
    (18, 75), (21, 1), (23, 1), (25, 21), (27, 56),
    (29, 46), (33, 31), (36, 28), (39, 32), (41, 47),
    (46, 1), (51, 31), (58, 1), (67, 1), (78, 1)
]

def get_juz(surah_no, ayah_no):
    juz = 1
    for idx, (s, a) in enumerate(JUZ_STARTS, start=1):
        if (surah_no, ayah_no) >= (s, a):
            juz = idx
        else:
            break
    return juz

def fetch_json(url, retries=4):
    last_err = None
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "MuslimApk-Builder/3.0"})
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except Exception as e:
            last_err = e
            print(f"  Retry {attempt + 1}/{retries} untuk {url}: {e}")
            time.sleep(2 * (attempt + 1))
    raise RuntimeError(f"Gagal mengunduh {url}: {last_err}")

def main():
    juz_buckets = {i: [] for i in range(1, 31)}
    surah_index = []
    total_ayat = 0

    print("Mulai mengunduh 114 surah dari equran.id/api/v2 ...")
    for surah_no in range(1, 115):
        payload = fetch_json(f"https://equran.id/api/v2/surat/{surah_no}")
        data = payload["data"]
        nama_surah = data["namaLatin"]
        nama_arab = data.get("nama", "")
        arti_surah = data["arti"]
        turun = data["tempatTurun"]
        jumlah_ayat = data["jumlahAyat"]
        juz_set = set()

        for ay in data["ayat"]:
            no_ayat = ay["nomorAyat"]
            juz_no = get_juz(surah_no, no_ayat)
            juz_set.add(juz_no)
            juz_buckets[juz_no].append({
                "surah": surah_no,
                "nama": nama_surah,
                "arti_surah": arti_surah,
                "turun": turun,
                "no": no_ayat,
                "arab": ay["teksArab"],
                "latin": ay["teksLatin"],
                "arti": ay["teksIndonesia"]
            })
            total_ayat += 1

        surah_index.append({
            "no": surah_no,
            "nama": nama_surah,
            "arab": nama_arab,
            "arti": arti_surah,
            "turun": turun,
            "ayat": jumlah_ayat,
            "juz": sorted(juz_set)
        })

        if surah_no % 15 == 0 or surah_no == 114:
            print(f"  Progress: {surah_no}/114 surah selesai ({total_ayat} ayat)")

    for j in range(1, 31):
        out_path = os.path.join(OUT_DIR, f"juz_{j}.json")
        with open(out_path, "w", encoding="utf-8") as f:
            json.dump(juz_buckets[j], f, ensure_ascii=False, separators=(",", ":"))
        print(f"Saved {out_path} ({len(juz_buckets[j])} ayat)")

    index_path = os.path.join(OUT_DIR, "surah_index.json")
    with open(index_path, "w", encoding="utf-8") as f:
        json.dump(surah_index, f, ensure_ascii=False, separators=(",", ":"))
    print(f"Saved {index_path} ({len(surah_index)} surah)")

    if len(surah_index) != 114 or total_ayat < 6200:
        print(f"ERROR: Validasi gagal! surah={len(surah_index)}, total_ayat={total_ayat}", file=sys.stderr)
        sys.exit(1)

    print(f"Selesai! {len(surah_index)} surah & {total_ayat} ayat tersimpan di {OUT_DIR}/.")

if __name__ == "__main__":
    main()
