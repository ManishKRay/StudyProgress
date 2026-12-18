# StudyProgress

**StudyProgress** is an offline-first Android exam book & **1–4–7 spaced-repetition** study tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **CameraX**, **ML Kit OCR**, **WorkManager**, and **AES-256-GCM Google Drive Sync**.

---

## Features

- **1–4–7 Spaced Repetition Engine:** Auto-schedules Day 1, Day 4, and Day 7 revisions with presets (`1–4–7`, `1–3–7–21–30`, `1–2–4`, or custom intervals), traffic-light confidence grading (`Strong / Shaky / Weak`), smart catch-up, and holiday/skip shifting.
- **Manual Book & 10-Chapter Generator:** Add books with an editable auto-generated **10-chapter list** (or any count `1–80`), **Edition**, **Volume Number**, **Total Pages**, **Per-Chapter Page Ranges** (with even auto-split), **Topics & Sub-topics**, **Book Cover Thumbnail**, **Start & Finish Dates** (auto or manual calendar picker — always editable!), **Finished Checkboxes**, and free-form notes.
- **Interactive Book Cover Thumbnails:** Tap any book cover on the shelf or detail header to pick a custom photo offline (stored privately in app storage via the zero-permission Android Photo Picker) or enjoy subject-matched hardcover designs with live completion strips.
- **Visual Progress Tracking:** Segmented color-coded progress bars per book (`Mastered`, `Revising`, `Reading`, `Left`) and per chapter, plus overall % and page counts.
- **Colorful Weekly Timetable Editor & Alarms:** Full `Time × Monday–Sunday` color-coded weekly schedule grid matching classic wall-sheet planners, with **Edit All at Once** bulk mode, independent Sunday cells, color swatches, real `AlarmManager` alerts, and printable **PNG / Landscape A4 PDF** export.
- **Mind Maps:** Auto-generate interactive Bézier mind maps for any book or chapter (pan, zoom, export PNG).
- **Offline Camera OCR (ToC Scanner):** Scan table of contents pages on-device with ML Kit (English + Devanagari/Hindi) and auto-format chapter titles.
- **Study Coach, Streaks & Analytics:** Daily goal tracker, next-chapter recommendation, Focus Timer with PiP support, dual Reading & Revision streaks with freeze tokens, 90-day activity heatmap, Cornell/Feynman/Blurting/SQ3R tools, and CSV/PDF reports.
- **Home Screen Widget, Quick Settings Tile & App Lock:** One-tap dark widget, quick focus tile, and optional Biometric/PIN lock.

---

## Automated GitHub Release APKs

Every push to `main` (or manual workflow run) triggers `.github/workflows/release.yml` to build and publish a separate versioned release APK:

- Tag format: `v1.0.<run_number>`
- Asset name: `StudyProgress-v1.0.<run_number>-<sha>.apk`
- Runs on **GitHub Actions** with Node 24 compatible actions (`actions/checkout@v6`, `actions/setup-java@v5`, `gradle/actions/setup-gradle@v6`).

### Optional Signed Release Secrets
Add these under **Repository Settings → Secrets and variables → Actions** to sign every APK with your own upload key (otherwise CI generates an ephemeral keystore automatically):
- `KEYSTORE_BASE64` — Base64-encoded `.jks` keystore (`base64 -w 0 my-upload-key.jks`)
- `STORE_PASSWORD` — Keystore password
- `KEY_PASSWORD` — Key password (alias: `upload`)

---

## Local Build & Tests

```bash
# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK (with keystore env vars)
KEYSTORE_PATH=/path/to/key.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:assembleRelease
```

---

## Developer

App built by **@ManishKRay** with ❤️

[![GitHub](https://img.shields.io/badge/GitHub-ManishKRay-181717?style=for-the-badge&logo=github)](https://github.com/ManishKRay)
[![Instagram](https://img.shields.io/badge/Instagram-imanishkray-E4405F?style=for-the-badge&logo=instagram&logoColor=white)](https://instagram.com/imanishkray)
[![Facebook](https://img.shields.io/badge/Facebook-imanishkray-1877F2?style=for-the-badge&logo=facebook&logoColor=white)](https://facebook.com/imanishkray)
