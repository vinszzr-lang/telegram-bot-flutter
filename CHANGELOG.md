# Changelog

## 16.2.0
- Refined Quran font-size controls to update visible ayah text in place, preserving the reader scroll anchor and avoiding adapter replacement flicker.
- Expanded the Hijri date into a full-width, clearly labelled date line showing day, month, and Hijri year.
- Added a wide Ramadan 1448 H banner using the supplied emerald-and-gold artwork, with a live days / hours / minutes countdown.
- Added a Home next-prayer panel with a live hours / minutes / seconds countdown and a one-minute prayer-arrival message.
- Prayer schedule is fetched immediately after the user selects a city, then refreshed two minutes after each prayer-time entry and at the start of a new local day; opening the prayer tab no longer triggers a fetch.
- Location reverse-geocoding now prefers the administrative city/regency instead of the subdistrict, so Udanawu resolves to Kabupaten Blitar for the city-only API.

## 16.1.0
- Added smooth fade-and-slide transitions when switching tabs and opening/closing Quran reader layers.
- Added transition cancellation protection so rapid taps cannot allow an old animation to overwrite the latest destination.
- Stabilized Ramadan day calculation and moved the countdown to the lower Home area.
- Promoted Gregorian and Hijri dates into a dedicated calendar card.

## 16.0.0
- Premium emerald and gold Home dashboard.
- Native Quran reader, bookmarks, search, prayer schedule, doa, hadith, and theme preferences.

## 16.2.2
- Redesigned the Home dual calendar with equal Masehi/Hijriah columns, weekday, full Hijri date, and Arabic month name.
- Restyled the next-prayer countdown panel with a premium emerald treatment and a clear HH:MM:SS display.
- Added Android notification permission and scheduled reminders 10 minutes before and at each prayer time.
- Added province context to geocoded area labels (including Kabupaten Blitar · Jawa Timur).
- Added a custom emerald-and-gold launcher icon and a monochrome prayer notification icon.
