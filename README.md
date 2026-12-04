# Augustan Calendar for Android

An offline Android calendar created by Austin Wilkerson: ten-day weeks, nine 40-day months, a closing festival, decimal time, daily reflections and three home-screen widgets.

Native Kotlin / Jetpack Compose. Android 8.0 (API 26) or later. No accounts, advertisements, analytics, Internet permission or background service.

## Install

Download the signed APK from this repository's GitHub Releases. Open it on Android and permit installation from your chosen browser or file manager when prompted. Future release APKs must use the same signing key to update an existing installation.

On your home screen, long-press an empty area, choose **Widgets**, then find **Augustan Calendar**:

- **Date and clock:** Augustan date, year and decimal time.
- **Daily reflection:** today's date and source-attributed quote.
- **Month:** current Augustan month with today and optional day markings.

Widgets can be resized. Tap the widget to open the app; tap **Refresh** for a fresh snapshot. Widget clocks do not show live seconds. Updates use inexact, non-waking alarms while the device is awake and Android's periodic widget refresh. Android may batch or delay them, particularly during sleep, battery saving or manufacturer restrictions. The conventional timestamp explicitly identifies the clock snapshot. A delayed midnight refresh may briefly retain the previous date and quote; tap Refresh to update immediately. No exact-alarm or battery-exemption permission is requested.

## App

The app shows the live decimal clock, conventional local date/time, year progress, month navigation, selected-day reflections and observances. Each regular ten-day week is grouped into two five-column rows on a phone, keeping readable touch targets. Settings provide disciple, numerical or seasonal month names, system/light/dark appearance, Material You dynamic colors on Android 12+, independent day-marking and religious-observance toggles, and a daily-quote toggle. Widgets follow those settings and adapt to your phone's Material You wallpaper palette and light/dark theme on Android 12+.

## Rules

Nine months contain 40 days, each arranged in four ten-day weeks. Thomas has five festival days; Thomas 5 is Christmas (December 25). Thomas 6 is Leap Day when the following Gregorian year is leap, respecting century exceptions. Petras 1 falls on December 26 in an ordinary start year and December 27 in a Gregorian leap year. Festival days never shift the next regular week's start.

Themes fall on regular days 1 (Spirit), 5 (Soul), 6 (Mind) and 10 (Body), repeating each ten-day week. Thomas 1–4 carry those themes in order. Christmas and Leap Day have no weekly theme. Observances use fixed Augustan dates, including the calendar's fixed Easter/Passover observance.

Local midnight begins a civil day. Decimal time divides it into 10 hours × 100 minutes × 100 seconds; an Augustan second is 0.864 conventional seconds. Noon is 5:00:00. The display follows local civil time and daylight saving clock changes rather than elapsed time since midnight.

## Daily quotes and Omarchy

There is a distinct quote for every day in Augustan years **2026–2035**: **3,653 dates**, December 26, 2025 through December 26, 2035 inclusive. There is no modulo cycling, random reselection or repeat fallback. Dates outside this period display no assigned quote.

`shared/quotes.json` is canonical with full provenance metadata. Slim runtime bundles (`{text, author, source}`) are emitted to `app/src/main/assets/quotes.json` (also synced to the [browser calendar](https://github.com/austinwilkerson/Augustan-Calendar)) and `shared/Quotes.js` (synced to the [Omarchy plugin](https://github.com/austinwilkerson/omarchy-augustan-calendar)). Ordinary and festival days have quotes too; Spirit, Soul, Mind and Body days use matching vocabulary categories.

See [source editions and editorial limitations](shared/SOURCES.md). These are public-domain source excerpts with automated editorial screening; contextual selection can be improved through review. Existing date assignments are preserved when the collection is extended. The source text snapshots make regeneration and source verification reproducible without a network connection.

```sh
python3 tools/verify_quotes.py
python3 tools/build_quotes.py
```

To update Omarchy from a sibling checkout:

```sh
cp shared/Quotes.js ../omarchy-augustan-calendar/Quotes.js
```

The original [browser calendar](https://github.com/austinwilkerson/Augustan-Calendar) remains a companion project. Calendar naming follows the newer Omarchy implementation where the original browser's spellings differ.

## Build and verify

Install JDK 17 or later and Android SDK platform/build tools 35. Set `ANDROID_HOME`, or create an untracked `local.properties` with `sdk.dir=/path/to/android-sdk`.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions runs quote verification, unit tests, lint and the debug build. Calendar tests cover every civil day from 1999 through 2401, leap/century boundaries, theme rules, local DST transitions, decimal-clock boundaries and complete quote uniqueness.

For a signed release, set these private environment variables:

- `AUGUSTAN_KEYSTORE`: absolute keystore path.
- `AUGUSTAN_STORE_PASSWORD`: keystore password.
- `AUGUSTAN_KEY_ALIAS`: signing alias.
- `AUGUSTAN_KEY_PASSWORD`: key password.

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Keep the signing key and passwords private and backed up. They are never committed. A release without signing variables remains unsigned and cannot be installed until signed. Release checksums and a signing-certificate fingerprint accompany published APKs.

## License

Application code is MIT licensed. Quote texts and source snapshots retain their original provenance and notices. The KJV is public domain in the United States; special Crown rights apply in the United Kingdom. See [SOURCES.md](shared/SOURCES.md).
