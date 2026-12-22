# Dr Pepper

One-off Android app for one friend: log Dr Peppers, see history and stats, import/export CSV.

No accounts, no network, no AI, no server. Everything stays on the phone.

## Screens

- **Log** — date, location (with recent picks), format (can, fountain, bottle, 12 oz, 20 oz, 2 L), variant, quantity, rating, price, size, notes.
- **History** — search and format filter, tap to edit, delete with confirmation.
- **Stats** — totals, streak, last-30-days line chart, by-format donut, by-variant / top-spots / rating bars.
- **Import** — CSV in the same format as Export. Always shows a preview first; duplicates (same date, place, format, variant, quantity, rating, price, notes) are skipped.
- **Settings** — theme and accent, JSON/CSV export, clear all data.

## CSV format

```
date,location,format,variant,sizeOz,quantity,rating,priceCents,notes
2026-12-22,Sonic,fountain,Original,16.0,1,5,0,iced
```

Formats: `can`, `fountain`, `bottle`, `bottle_12oz`, `bottle_20oz`, `bottle_2l`, `other`.
Variants: `Original`, `Diet`, `Zero Sugar`, `Creamy`, `Cherry`, `Other`.
Header is optional. Unknown formats/variants fall back to can/Original.

## Build

CI (`.github/workflows/ci.yml`) runs unit tests and an unsigned release build on every push.
Tags `v*` run `.github/workflows/release.yml`, which signs with the keystore in GitHub Secrets
(`ANDROID_KEYSTORE_FILE`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`)
and publishes a GitHub Release. The keystore is never committed.

## Send to a friend

Download the APK from the latest GitHub Release and send it. Android will ask to allow installing
from that source once. Later releases signed with the same key install over the previous one.