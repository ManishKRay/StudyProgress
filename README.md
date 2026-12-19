# StudyProgress

**StudyProgress** is an offline-first Android study tracker and smart task planner built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **CameraX**, **ML Kit OCR**, **WorkManager**, and **Google Drive Sync**. It combines a **1–4–7 spaced-repetition engine** for exam books, a **Tasks & Grocery List** planner with WhatsApp copy/paste/share & Google Maps location alerts, a dedicated **Pomodoro Focus** timer with break novel reading, a **Novels** leisure shelf, and nested **Folder / Sub-folder** organization.

---

## Features

- **Offline Voice Assistant (Mira) — 100% Free Forever, Zero Internet Needed** *(tap the sparkle icon in the top bar on any screen; toggle on/off in **Settings → Features of App**)*:
  - Runs completely **on-device** inside StudyProgress (no cloud AI, no API key, no billing, no internet, and no quota limits), paired with a calm **female voice reply** via Android TextToSpeech (prefers Indian English / US / UK female voices when installed on your phone).
  - **Auto-fixes text & speech according to the active page:**
    - **Today:** read overdue/due/task summary aloud (`"read my study summary for today"`) or jump to any tab.
    - **Books & Chapters:** add or clean chapter names & page ranges from messy dictation or manual typing (`"add chapter 3 fundamental rights page 45 to 68"`, `"fix text: ch 4 drctve prnciples p 69-82"`), and run fuzzy search.
    - **Focus (Pomodoro):** start/switch timer duration or mode (`"start 45 minute focus"`, `"switch to short break"`, `"pause timer"`).
    - **Novels:** log current page progress (`"log page 120 in atomic habits"`).
    - **Tasks & Grocery:** create tasks or parse noisy Indian grocery speech/text with quantities, units, and cheap markets (`"just 3 kilog chana dal at sarai station"` → `Chana Dal · 3 kg · Sarai Station`).
  - **Copyable Auto-Fix Preview:** Paste messy manual notes or WhatsApp text to get cleaned, properly formatted output with a one-tap **Copy** button.
  - **Train Custom Words:** Say `"when I say sarai mean Sarai Station"` or expand **Train custom words** inside the assistant sheet to save personal corrections. Mira applies them automatically on every command.
- **Tasks, Scheduling & Recurrence** *(why it's here: everyday things-to-do and errands come up while studying, so you can jot them down fast without losing focus)*:
  - Dedicated **Tasks** tab with a **Show/Hide toggle** in **Settings → Features of App → Tasks & Grocery Tab (Show/Hide)** (and hidden automatically in **Minimal** mode) so you can disable it anytime for a pure study-only layout.
  - Prominent **Done** / **Undo** buttons on every task card, reliable Material 3 **Date Picker** & **Time Picker** (clock dial + keyboard toggle, live schedule summary), **Overdue / Due Today** and **Upcoming** (`Tomorrow`, `This Week`, `Later`) organization.
  - Full **Recurrence Options** (`Daily`, `Weekdays`, `Weekly` with weekday chips, `Monthly`, and `Custom` every-N-days interval) that automatically roll tasks forward when marked done.
  - **Voice Input** built right inside both the **Task Editor** and **Grocery List** dialogs (auto-fixes spoken typos like `"just 3 kilog chana dal at sarai station"` → `Chana Dal · 3 kg · Sarai Station`) — keeping the top Tasks screen clean without a redundant Speak button.
  - **Google Maps & Location Alerts** with editable alert radius (`100m–500m` presets + `-50`/`+50` steppers and custom numeric input from `25m` to `5000m`), Saved Places, Share-from-Google-Maps support, GPS distance checks, and one-tap **Test Alert** buttons.
- **Grocery Lists, Cheap Markets & WhatsApp Auto-Fix:**
  - Built-in searchable **160+ Indian Grocery Catalog** covering **Pulses & Dal** (Moong whole, Moong Dal yellow/chilka, Toor, Masoor whole/split, Chana, Urad whole/white/chilka, Mix Dal, Rajma, Kabuli/Kala Chana, Lobia, Kulthi, Moth, Soya, Besan, Poha, Daliya, Sabudana, Papad, Badi), **Masala & Spices** (whole *khade masale*, ground spices, and blended masalas plus sauces/pastes), **Grains & Essentials** (Salt/Black/Rock Salt, Sugar/Jaggery/Honey, Wheat, Atta, Rice, Bajra, Jowar, Ragi, Barley, Oats, Quinoa, Sattu, Oils & Ghee, Dry Fruits, Dairy, Tea/Coffee, Snacks), **Vegetables & Fruits**, and **Household & Puja**.
  - **No forced defaults — remembers last quantity & cheapest market:** Every item has smart **`−` / `+`** quantity buttons, unit cycling (`g`, `kg`, `ml`, `L`, `pcs`, `pkt`, `bunch`, `dozen`, `box`, `bottle`), and a **Where?** market picker. Once saved, both your last chosen quantity and cheapest market are remembered automatically.
  - **Location-Based Grocery Shopping (e.g., Sarai for Masala):** Tag each item by where it's cheapest (`Sarai`, `Mandi`, `Wholesale`, `DMart`, `Kirana`, or any custom shop/GPS place). Includes a 1-tap **Masala → Sarai** button, market filter chips, a **Grocery by Cheap Market** card on the **Places** tab, per-market WhatsApp sharing, and GPS arrival alerts that list matching items to buy nearby.
  - **Auto-Schedule Next Month (Saturday / Sunday only):** Toggle monthly auto-scheduling for any grocery list with **Sat** or **Sun** weekend targeting and optional reminder time — when marked **Done**, it rolls forward to next month's Saturday/Sunday and resets checkmarks while keeping your exact remembered quantities and markets.
  - **WhatsApp Auto-Fix Copy / Paste & Share:** Paste or share messy messages directly from **WhatsApp** (`Share → StudyProgress`) to automatically strip sender/timestamps and formatting, convert fractions/Hinglish quantity words (`½`, `half kg`, `dedh kg`, `dhai kg`, `pao`), fix common spelling/unit typos (`alooo`, `piyaz`, `toordal`, `grms`, `kilo`, `darjan`), detect `@ Sarai` or section headers (`Sarai:`, `Mandi:`), merge duplicate items, and preview fixes before importing. Share lists grouped by market or filtered to a single market back to WhatsApp in one tap.
- **Price Tracker, Smart Shopping Assistant & Savings Database** *(**Tasks → Prices** tab)*:
  - **Offline Price Database & Multi-Brand History:** Track prices for every item across **multiple brands** (e.g., *Surf Excel / Ariel / Tide / Rin / Ghadi / Wheel*, *Vim / Pril / Exo*, *Harpic / Lizol / Colin / Domex*, *Dove / Lux / Dettol / Colgate / Clinic Plus*, *Tata Tea Gold / Tata Tea Premium / Red Label / Taj Mahal*, *Amul / Mother Dairy*, *India Gate / Daawat / Fortune / Rajdhani / Tata Sampann* for basmati rice, besan, sattu, dals & oils) and compare **offline stores** (`Reliance Smart`, `Vishal Mega Mart`, `DMart`, `Sarai`, `Mandi`, `Wholesale`, `Kirana`) vs **online & quick-commerce** (`Amazon Fresh`, `Flipkart Minutes`, `Zepto`, `Blinkit`, `Swiggy Instamart`, `BigBasket`, `JioMart`).
  - **Bill Scanner (English + हिंदी):** Zero-permission Photo Picker & camera scan powered by on-device **ML Kit Latin + Devanagari OCR** to extract items, pack sizes, stores, and ₹ prices from printed or handwritten English/Hindi bills (paneer, eggs, tea, detergent, dishwash, staples) with editable preview before saving — plus 1-tap **Also add to Grocery List**.
  - **Smart Shopping Assistant Plan:** Automatically recommends where to buy each item based on your cheapest recorded price (e.g., *Tata Tea Gold ₹699 @ Amazon Fresh vs ₹870 @ Reliance Smart → Save ₹171*), grouped by store/app with a 1-tap **Share** button.
  - **CSV Export & Import:** Back up or share your entire price database & history as CSV (`Export CSV`) and re-import CSV files anytime (`Import CSV`).
  - **Auto-Track Every Website Watchlist:** Add any item once (plus optional brand, pack size, target price alert `≤ ₹`, and any custom product URLs) to track it across **Amazon Fresh**, **Amazon**, **Flipkart Minutes**, **Flipkart**, **Zepto**, **Blinkit**, **Swiggy Instamart**, **BigBasket**, and **JioMart** automatically every **6h / 12h / 24h** via on-device background WorkManager checks. Real HTML/JSON-LD/OpenGraph prices save directly to your price history and trigger drop alerts; JS/bot-protected apps honestly show a 1-tap **Open** + **Log ₹** shortcut.
  - **Grocery Integration & Live Online Price Check:** Every Grocery List row shows its remembered cheapest price & store (`Best ₹699 @ Amazon Fresh`). One-tap links open live search results in **Amazon Fresh**, **Zepto**, **Blinkit**, **Swiggy Instamart**, **Flipkart Minutes**, and **BigBasket** so you always verify real current online prices (no fake/estimated online numbers).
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
