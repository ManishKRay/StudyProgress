# StudyProgress

**StudyProgress** is an offline-first Android study tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **CameraX**, **ML Kit OCR**, **WorkManager**, and **Google Drive Sync**. It combines a **1–4–7 spaced-repetition engine** for exam books, a dedicated **Pomodoro Focus** timer with break novel reading, a **Novels** leisure shelf, and nested **Folder / Sub-folder** organization.

---

## Features

- **Clean, Minimizable Today Tab:** Always-visible **Today's Goal** right below the exam countdown banner, smart *What to Study Next* coach card, filterable 1–4–7 queue (`Overdue`, `Due Today`, `Upcoming`, `Leitner Boxes`), balanced **Daily Alarms** & **Weekly Grid** shortcuts, and collapsible **Target Calendar**, **Streak & Consistency**, **Schedule & Alarms**, and **Parking Lot** cards with persistent remembered states and one-tap **Minimize All / Expand All**.
- **Dedicated Focus (Pomodoro) Tab:** Animated circular countdown timer with **Focus**, **Short Break**, **Long Break**, and **Stopwatch** modes, custom duration stepper (`15m`, `25m`, `45m`, `60m`, `±5m`), **Auto-Cycle** transitions (4-session cycle to Long Break), two-step **Book → Chapter** linking with quick **Open Chapter** & **Read PDF**, and a **Break Novel Reading** card (cover, progress bar, timed break read, FolioPDF, or online link).
- **1–4–7 Spaced Repetition Engine:** Auto-schedules Day 1, Day 4, and Day 7 revisions with presets (`1–4–7`, `1–3–7–21–30`, `1–2–4`, or custom intervals), confidence grading (`Strong / Shaky / Weak`), smart catch-up, recall prompts, and holiday/skip shifting.
- **Books & Online/Offline Chapters:** Add books manually (chapters stay clean until you generate or enter them), search online to auto-fill cover, pages, table of contents & links, sort by **Recent** or **A–Z**, edit covers via the zero-permission Android Photo Picker, and read directly in **FolioPDF** (with built-in PDF viewer fallback).
- **Novels & Leisure Shelf:** Track covers, chapters with optional page ranges, animated progress bars, next-chapter hints, quotes, star ratings, **Recent / A–Z / Progress / Top Rated** sorting, offline PDF (FolioPDF) & online reading links — with zero spaced-repetition clutter.
- **Nested Folders & Sub-folders (Books & Novels):** Organize books and novels into multi-level `Folder/Sub-folder` trees with breadcrumb navigation, custom folder color tints, progress rollup bars, quick move-to-folder, and remembered folder view & last open path.
- **Stats, Exams & Focus Analytics:** Switch seamlessly between multiple exam profiles, view exam-scoped KPIs, a **7-day Focus & Pomodoro bar chart** with time-by-subject breakdown, reading/revision streaks with freeze tokens, optional 90-day activity heatmap, mock test/PYQ tracking, CSV/PDF reports, and a minimizable Recycle Bin.
- **Weekly Timetable, Alarms & Reminders:** Color-coded `Time × Monday–Sunday` planner grid synced with book subjects, real `AlarmManager` sound notifications, quiet hours, and PNG / Landscape A4 PDF export.
- **Mind Maps & Offline Camera OCR:** Interactive Bézier mind maps for books/chapters and on-device ML Kit ToC scanning (English + Devanagari/Hindi).
- **Google Drive Sync, Widget & App Lock:** AES-256-GCM cloud sync, local JSON backup/restore, home-screen widget, Quick Settings focus tile, AMOLED & warm night tint themes, and optional Biometric/PIN lock.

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
