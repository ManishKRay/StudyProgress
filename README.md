# StudyProgress

**StudyProgress** is an offline-first Android study tracker and smart task planner built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **CameraX**, **ML Kit OCR**, **WorkManager**, and **Google Drive Sync**. It combines a **1–4–7 spaced-repetition engine** for exam books, a **Tasks & Grocery List** planner with WhatsApp copy/paste/share & Google Maps location alerts, a dedicated **Pomodoro Focus** timer with break novel reading, a **Novels** leisure shelf, and nested **Folder / Sub-folder** organization.

---

## Features

- **Tasks, Scheduling & Recurrence:**
  - Dedicated **Tasks** tab (toggleable in Settings under *Features of App*) with prominent **Done** / **Undo** buttons on every task card.
  - Reliable Material 3 **Date Picker** & **Time Picker** (clock dial + keyboard input toggle, quick presets, and live schedule summary) with **Overdue / Due Today** and **Upcoming** (`Tomorrow`, `This Week`, `Later`) organization.
  - Full **Recurrence Options** (`Daily`, `Weekdays`, `Weekly` with weekday chips, `Monthly`, and `Custom` every-N-days interval) that automatically roll tasks forward to their next due date when marked done.
  - **Voice Input** (`Speak`) to capture tasks, times, and saved places hands-free.
  - **Google Maps & Location Alerts** with editable alert radius (`100m–500m` presets + `-50`/`+50` steppers and custom numeric input from `25m` to `5000m`), Saved Places, Share-from-Google-Maps support, GPS distance checks, and one-tap **Test Alert** buttons.
- **Grocery Lists & WhatsApp Copy/Paste/Share:**
  - Built-in searchable **Auto-Add Grocery Catalog** covering **Pulses & Dal** (Toor, Moong, Masoor, Chana, Urad, Rajma, Kabuli/Kala Chana, Lobia, Besan, Poha, Daliya, Soya, etc.), **Grains & Essentials** (Salt, Black/Rock Salt, Sugar, Jaggery, Wheat, Atta, Basmati/Regular/Brown Rice, Bajra, Jowar, Ragi, Makka Atta, Barley, Oats, Quinoa, Sattu, Makhana, Oils, Ghee, Dairy, Tea/Coffee), **Masala & Spices** (Haldi, Lal Mirch, Dhaniya, Garam Masala, Jeera, Rai, Cloves, Cardamom, Cinnamon, Hing, Chaat/Kitchen King/Sambhar/Pav Bhaji Masala, etc.), **Vegetables** (Potato, Onion, Tomato, Ginger, Garlic, Green Chilli, Coriander, Lemon, and seasonal greens), and **Household** items.
  - **English & Hindi alias search** (`dal`, `dala`, `grain`, `anaj`, `oil`, `tel`, `ghee`, `masala`, `cheeni`, `sugar`, `namak`, `salt`, `aloo`, `pyaz`, `haldi`, etc.), 1-tap **Essentials** and **Monthly Pantry Pack** (Oils, Ghee, Masala, Pulses/Dal, Grains, Salt & Sugar with monthly quantities), inline quantity/unit editing (`pcs`, `kg`, `g`, `L`, `ml`, `pkt`, `bunch`, `dozen`, `box`), and **Auto-add All**.
  - **Auto-Schedule Next Month:** Toggle monthly auto-scheduling on any grocery list (with optional reminder time) — when marked **Done**, it rolls forward to next month and resets checkmarks while keeping your exact quantities ready to buy again.
  - **Smart Copy / Paste & WhatsApp Share:** Paste or share any list directly from **WhatsApp** (`Share → StudyProgress`) to auto-detect quantities and units (extras without quantity automatically default to `1 pcs`), and share formatted checklists back to WhatsApp or any app in one tap.
- **Home & Lock Screen Widgets:**
  - **Today Tasks** and **Timetable & Today Tasks** home-screen widgets with one-tap **Done** buttons.
  - Selectable **Home Screen Widget Style** (`Auto`, `AMOLED`, `Dark`, `Colorful`) in Settings.
  - Optional **Lock Screen Today Tasks** ongoing notification with public visibility and a quick **Done** action.
- **Clean Today Tab & Weekly Timetable:** Always-visible **Today's Goal** right below the exam countdown banner, smart *What to Study Next* coach card, filterable 1–4–7 queue (`Overdue`, `Due Today`, `Upcoming`, `Leitner Boxes`), color-coded `Time × Monday–Sunday` weekly planner grid synced with book subjects, real `AlarmManager` sound notifications, quiet hours, and PNG / Landscape A4 PDF export.
- **Dedicated Focus (Pomodoro) Tab:** Animated circular countdown timer with **Focus**, **Short Break**, **Long Break**, and **Stopwatch** modes, custom duration stepper (`15m`, `25m`, `45m`, `60m`, `±5m`), **Auto-Cycle** transitions (4-session cycle to Long Break), two-step **Book → Chapter** linking with quick **Open Chapter** & **Read PDF**, and a **Break Novel Reading** card.
- **1–4–7 Spaced Repetition Engine:** Auto-schedules Day 1, Day 4, and Day 7 revisions with presets (`1–4–7`, `1–3–7–21–30`, `1–2–4`, or custom intervals), confidence grading (`Strong / Shaky / Weak`), smart catch-up, recall prompts, and holiday/skip shifting.
- **Books, Novels & Nested Folders:** Add books manually or search online to auto-fill covers/pages/ToC, edit covers via the zero-permission Android Photo Picker, read in **FolioPDF**, organize into multi-level `Folder/Sub-folder` trees with custom color tints, and track leisure novels with zero spaced-repetition clutter.
- **Stats, Mind Maps, OCR & Backup:** Exam-scoped KPIs, **7-day Focus & Pomodoro bar chart**, reading/revision streaks with freeze tokens, optional 90-day heatmap, mock test/PYQ tracking, interactive Bézier mind maps, on-device ML Kit ToC scanning (English + Devanagari/Hindi), CSV/PDF reports, Recycle Bin, AES-256-GCM **Google Drive Sync**, and local JSON backup/restore.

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
