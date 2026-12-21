[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md)

# Xiaoman Hours · 小满记工

**Every hour counts.**

Xiaoman Hours is an **offline-first** work-hours tracker for Android: record hours with one tap, calculate overtime and estimate your pay. It is written in Kotlin with Jetpack Compose and styled with a liquid-glass (frosted-glass) interface. Starting with v2.0.1 it is **completely free and open source** (Apache-2.0): no membership, no in-app purchases and no quantity limits. Every feature is available right after installation.

## ✨ Philosophy

- **100% free**: no membership, no paid unlocks, and no limits on the number of shifts or features. Widgets, automatic recording, the salary calculator, export and themes are all free.
- **Offline-first — your data stays yours**: all work-hour records are stored only on your phone. The app **does not request the `INTERNET` permission** and has no network capability at all.
- **No ads, no tracking**: no ad SDKs, no analytics, no telemetry and no crash reporting.
- **Your data is portable**: JSON backup / restore and CSV export are supported.
- **Open and transparent**: the full source code is public, so anyone can read, study, modify and build it.

## 📱 Features

### Recording hours
- **One-tap recording**: define your own shifts (e.g. day, early, night, half-day) with start/end times, meal deduction and hour adjustments, then tap ✓ to record today with that shift. A day that is already recorded is not recorded twice.
- **Shift management**: save up to 12 shifts, and add, edit or delete them at any time (at least one is kept).
- **Manual entry**: choose start and end times manually, or adjust meal deduction and hour adjustments.
- **Meal deduction setting**: set the default meal time deducted for new shifts and manual entries.
- **Daily notes**: add a note to any day, e.g. "Swapped shifts with the team lead today".
- **Calendar**: a monthly calendar showing each day's hours, with a "back to today" button.

### Automatic recording
- Mark one shift as "Auto", and at 23:59:59 every day today's hours are recorded automatically using that shift. A day already recorded manually is not overwritten.
- Automatic recording uses system alarms. On Android 12 and later, the "Alarms & reminders" permission must be allowed for it to run on time; the app provides shortcuts to check the alarm permission and battery optimization.

### Statistics and overtime
- **Weekly / monthly statistics**: total hours, days worked, average daily hours and a 7-day bar chart.
- **Overtime**: overtime hours are calculated from the "normal hours per day" in the pay settings.

### Salary calculator
- In "Me → Pay settings", enter your hourly rate, normal hours per day and monthly payday (1st–28th).
- Set separate overtime multipliers for weekdays, weekends and public holidays; Chinese public holidays for 2026 and 2027 are built in.
- The first hours of each day are paid at the hourly rate and the extra hours at the applicable multiplier, giving an automatic estimate of this month's pay. **This is only an estimate**; actual pay may differ.

### Import, export and sharing
- **JSON backup / restore**: export and restore all records.
- **CSV export**: export work-hour records (date, weekday, meal deduction, adjustments, hours, etc.) for use in spreadsheet software.
- **Monthly share poster**: generate a "monthly hours report" poster with total hours, estimated pay, days worked, the longest day and a "worker index", and save it to the gallery or share it.

### Home-screen widgets (9 in total, all free)

| Widget | Description |
|---|---|
| Today's hours | Today's hours, shift and monthly total |
| One-tap clock-in | Tap ✓ to record today with the default shift; not recorded twice |
| Monthly hours | Monthly progress ring; a monthly hour goal can be set |
| One-tap shift list | List of all shifts; tap a name to record today, − / + to adjust |
| Hours board | Today / this week / this month + overtime, 7-day bar chart |
| Pay estimate | Estimated monthly pay, overtime breakdown and payday progress |
| Attendance calendar | Monthly heatmap; shading shows hours, dots show notes |
| Shift shortcuts | Record up to 4 shifts with one tap and show auto-mode status |
| Glass card | Follows the accent colour and background: today's hours, notes, shortcuts |

### Appearance and personalization
- **Liquid-glass UI**: glass cards, navigation bars and sheets over a colourful fluid background, with edge refraction, highlights and chromatic dispersion. Android 13+ shows the full AGSL liquid-glass refraction, Android 12 uses a blurred glass effect, and older versions use a translucent background.
- **Appearance mode**: light / dark / follow system.
- **4 accent colours**: Xiaoman, Blue-Violet, Mint, Sunset.
- **Module transparency**: adjust how see-through the glass cards are.
- **Custom background image**: choose a background from the gallery and adjust background dimming and blur.
- **Font size**: standard / large.
- **Nickname and avatar**: set a nickname; the avatar can be cropped and zoomed.
- **Language**: Simplified Chinese / English / follow system.

## 🔒 Permissions

The app **does not request network access**. The declared permissions are only used for local features:

| Permission | Purpose |
|---|---|
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Record hours automatically at exactly 23:59:59 every day |
| `RECEIVE_BOOT_COMPLETED` | Reschedule automatic recording after the phone restarts |

## ⬇️ Download

Signed APKs are published on [GitHub Releases](https://github.com/hack95VIP/xiaoman-hours/releases).

- Current version: **v2.0.1** (versionCode 24), package name `com.tong.workhours`.
- Requires Android 7.0 (API 24) or later.
- Each release includes a `SHA256SUMS.txt` file for verifying the download.
- Users of an earlier Xiaoman Hours version can update in place as long as the signing key is the same; records are kept.

## 🛠 Building from source

Requirements: JDK 17 and the Android SDK (compileSdk 36, build-tools 36). Gradle is provided by the bundled wrapper (8.14.3).

```bash
git clone https://github.com/hack95VIP/xiaoman-hours.git
cd xiaoman-hours

# Tell Gradle where the Android SDK is (either option)
export ANDROID_HOME=/path/to/android-sdk
# or create local.properties containing: sdk.dir=/path/to/android-sdk   (ignored by .gitignore)

./gradlew assembleDebug      # debug build: app/build/outputs/apk/debug/
./gradlew assembleRelease    # release build: unsigned unless a signing config is provided
```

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
- UI: Jetpack Compose + Kyant0/AndroidLiquidGlass (AGSL liquid-glass effects)
- Minimum OS: Android 7.0 (API 24), target API 35
- Build: Gradle 8.14.3 + Android Gradle Plugin, R8 code shrinking and resource shrinking

## 📦 Third-party libraries

- [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) (`io.github.kyant0:backdrop:1.0.6`, `io.github.kyant0:shapes:1.2.0`): AGSL liquid-glass effects, Apache-2.0.
- AndroidX / Jetpack Compose: Apache-2.0.

See [NOTICE](NOTICE) for details.

## 📄 License

Licensed under the [Apache License 2.0](LICENSE). Copyright 2026 hack95VIP.
