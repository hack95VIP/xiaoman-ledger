[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md)

# Xiaoman Ledger · 小满记账

**Small steps add up — keep track of every day.**

Xiaoman Ledger is an **offline-first** bookkeeping app for Android, written in Kotlin with Jetpack Compose and styled with an iOS-inspired liquid-glass (frosted-glass) interface. Starting with v2.0.1 it is **completely free and open source** (Apache-2.0): no membership, no in-app purchases, and no feature or usage limits. Every feature is available right after installation.

## ✨ Philosophy

- **100% free**: no membership, no paid unlocks, no daily limits. Widgets, automatic bookkeeping, export, statistics and themes are all free.
- **Offline-first — your data stays yours**: all ledger data is stored only on your phone. The app itself declares no network permission, and all recognition and calculations happen on the device.
- **No ads, no tracking**: no ad SDKs, no analytics, no telemetry and no crash reporting.
- **Your data is portable**: JSON backup / restore and CSV export let you move or back up your records freely.
- **Open and transparent**: the full source code is public, so anyone can read, study, modify and build it.

## 📱 Features

### Bookkeeping
- **Income / expenses**: record amount, category, date & time and a note; edit or delete entries.
- **Category management**: built-in expense categories (dining, transport, shopping, daily goods, entertainment, housing, medical, phone, gifts, other) and income categories (salary, bonus, part-time, investments, etc.). Add your own categories and change names and icons.
- **One-tap entries**: save frequent items (e.g. "Lunch") as shortcuts and record them with a single tap.
- **Calendar ledger**: browse each day's income and expenses in a calendar.
- **Budget**: set a monthly budget; the home screen shows spent, remaining or over-budget amounts.

### Voice and screenshot entry
- **Voice entry**: long-press ＋ and speak, e.g. "lunch twenty-five" or "taxi yesterday 32.5". Local rules parse the amount, category and date. Speech-to-text is handled by the device's system speech recognition service; microphone permission is required.
- **Screenshot recognition**: pick a payment screenshot (WeChat Pay, Alipay, Meituan, Taobao, etc.). Google ML Kit recognizes the text **on-device and offline**, and the app extracts the amount, merchant and time. Anything not recognized can be filled in manually.

### Recurring expenses (automatic charges)
- Manage monthly recurring expenses such as rent, credit-card payments and phone instalments, with a monthly charge day and time.
- When "Auto" is enabled, an entry is recorded automatically on the charge day; if this month's charge day has already passed, it is recorded immediately. If the charge day is beyond the number of days in a month, it is recorded on the last day of that month.
- Automatic charges use system alarms. On Android 12 and later, the "Alarms & reminders" permission must be allowed for them to run on time.

### Statistics
- **Monthly**: expenses, income, balance, average daily spending, spending breakdown and daily trend.
- **Yearly**: total yearly spending, monthly average and monthly trend.

### Import, export and sharing
- **JSON backup / restore**: export and restore the complete ledger.
- **CSV export**: export entries for use in spreadsheet software.
- **Share poster**: generate a poster of the month's finances and save it to the gallery or share it.

### Home-screen widgets (8 in total, all free)

| Widget | Size | Description |
|---|---|---|
| Today's spending | 2×1 | Today's spending, with a ＋ in the corner for quick entry |
| Quick entry | 1×1 | Top half: add an entry; bottom half: voice entry |
| Monthly budget | 2×2 | Monthly budget usage |
| Income & expense board | 4×2 | Today / this week / this month overview |
| Category donut | 2×2 | Category share of this month's spending; switches to a wide layout when stretched |
| Calendar heatmap | 4×3 | Calendar heatmap of daily spending |
| Recurring expense reminder | 4×2 | Recurring expenses and the next charge date |
| Transparent glass card | 4×2 | Large glass-style card with add / voice / screenshot actions |

Widgets refresh automatically when data is saved, the theme or language changes, a recurring expense is due, at midnight, and so on. See [WIDGETS.md](WIDGETS.md) for implementation details.

### Appearance and personalization
- **Liquid-glass UI**: glass cards, navigation bars and sheets over a colourful fluid background, with edge refraction, highlights and chromatic dispersion. Android 13+ shows the full AGSL refraction effect, Android 12 uses a frosted blur, and older versions use a translucent background.
- **Appearance mode**: light / dark / follow system.
- **4 accent colours**: Xiaoman, Blue-Violet, Mint, Sunset.
- **Module transparency**: adjust how see-through the glass cards are.
- **Custom background image**: choose a background from the gallery and adjust background dimming and blur.
- **Font size**: standard / large.
- **Nickname and avatar**.
- **Language**: Simplified Chinese / English / follow system.

## 🔒 Permissions

The app's own `AndroidManifest.xml` declares no network permission. The permissions below are only used for local features:

| Permission | Purpose |
|---|---|
| `RECORD_AUDIO` | Voice entry (audio is passed to the system speech recognizer) |
| `POST_NOTIFICATIONS` | Notifications for automatically recorded recurring expenses |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Record recurring expenses exactly at the scheduled time |
| `RECEIVE_BOOT_COMPLETED` | Reschedule automatic entries after the phone restarts |

> **Note**: the final APK also contains the `INTERNET` and `ACCESS_NETWORK_STATE` permissions. The app does not declare them itself; they are merged in automatically from the Google ML Kit dependency used for screenshot recognition (via `com.google.android.datatransport:transport-backend-cct`). The previously released 2.0.0 / 2.0.1 APKs were the same. Screenshot recognition runs on-device and offline.

## ⬇️ Download

Signed APKs are published on [GitHub Releases](https://github.com/hack95VIP/xiaoman-ledger/releases).

- Current version: **v2.0.1** (versionCode 21), package name `com.tong.bookkeeping`.
- The APK contains only the **`arm64-v8a`** ABI, which covers most modern 64-bit Android phones.
- Requires Android 7.0 (API 24) or later.
- Each release includes a `SHA256SUMS.txt` file for verifying the download.
- Users of an earlier Xiaoman Ledger version can update in place as long as the signing key is the same; ledger data is kept.

## 🛠 Building from source

Requirements: JDK 17 and the Android SDK (compileSdk 34, build-tools 34). Gradle is provided by the bundled wrapper (8.7).

```bash
git clone https://github.com/hack95VIP/xiaoman-ledger.git
cd xiaoman-ledger

# Tell Gradle where the Android SDK is (either option)
export ANDROID_HOME=/path/to/android-sdk
# or create local.properties containing: sdk.dir=/path/to/android-sdk   (ignored by .gitignore)

./gradlew assembleDebug      # debug build: app/build/outputs/apk/debug/
./gradlew assembleRelease    # release build: unsigned unless a signing config is provided
```

Only `arm64-v8a` is packaged by default (see `abiFilters` in `app/build.gradle.kts`); change it if you need other ABIs.

### Optional: signing the release build

Signing credentials are not included in the repository. Create a `signing.properties` file in the repository root (ignored by `.gitignore`), or point the `XM_SIGNING` environment variable at a file anywhere:

```properties
storeFile=/path/to/your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Then run `./gradlew assembleRelease`. Builds signed with your own key cannot update builds signed with the official key, and vice versa.

## 🧩 Tech stack

- Language: Kotlin (JVM 17)
- UI: Jetpack Compose (Material-style components, custom Canvas glass effects)
- Minimum OS: Android 7.0 (API 24), target API 34
- Screenshot text recognition: Google ML Kit Chinese Text Recognition (on-device, offline)
- Build: Gradle 8.7 + Android Gradle Plugin, R8 code shrinking and resource shrinking

## 📦 Third-party libraries

- AndroidX / Jetpack Compose: Apache-2.0.
- **Google ML Kit Chinese Text Recognition** (`com.google.mlkit:text-recognition-chinese`): used for offline screenshot recognition. It is a **closed-source binary dependency** from Google, governed by the [ML Kit Terms of Service](https://developers.google.com/ml-kit/terms), and is not OSI-approved open-source software. If you need a fully open-source build (e.g. for F-Droid), remove this dependency and the screenshot recognition code in `MainActivity.kt`.

See [NOTICE](NOTICE) for details.

## 📄 License

Licensed under the [Apache License 2.0](LICENSE). Copyright 2026 hack95VIP.
