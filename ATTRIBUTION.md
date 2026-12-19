# Data attribution and licensing notes

This application retrieves and stores selected content locally. Upstream content terms remain applicable.

## Qur'an Arabic text and Indonesian translation
- Runtime source: AlQuran Cloud API (`https://api.alquran.cloud/`), editions `quran-uthmani` and `id.indonesian`.
- The application does not alter the received Arabic verse text or translation.
- Confirm the current upstream edition terms before public/commercial redistribution. Do not assume the API's availability alone grants redistribution rights.

## Indonesian transliteration
- Runtime source: Quran JSON (`https://quran-json.risanb.com/`), `id-skb` transliteration.
- The dataset project is CC BY-SA 4.0 and identifies transliteration as machine-generated and not yet reviewed by a qualified reader. Treat it as a reading aid, not as a substitute for learning recitation from a qualified teacher.

## Hadith
- Runtime source: `https://api.hadith.gading.dev/` (gadingnst/hadith-api, MIT software license; underlying hadith source material is attributed by that project to tafsirq.com).
- The app displays the Indonesian translation and Arabic returned by the API. Verify the exact edition, numbering, grading, and attribution before publication.

## Prayer times
- Runtime source: `https://api.nexray.eu.cc/information/jadwalsholat`.
- Verify calculation method and local mosque schedule; API results may differ from official local timetables.

## Important
A Quran application distributed in Indonesia should undergo the applicable LPMQ review/tashih process before public release. This project is a developer build, not a certification of the accuracy or legal status of all upstream content.
