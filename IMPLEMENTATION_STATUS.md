# Implementation status

- **Version 1.1.0** (`versionCode = 2`):
  - Unified canonical naming (`Greenma`, `Pentember`, `Hexember`, `Octember`, `Noveday`, `Deceday`) and WCAG 2.1 AA surface-aware Spirit/Soul/Mind/Body color tokens across Android, Omarchy, and Web.
  - Cleaned the 3,653-day quote pipeline (eliminating OCR noise, Emerson editorial footnotes, unbalanced quote truncations, Hebrew acrostic headers, Roman numeral prefixes, and Psalm superscriptions) and slimmed runtime assets (`app/src/main/assets/quotes.json`, `shared/Quotes.js`) to `{text, author, source}`.
  - Added lifecycle-gated 864 ms boundary-aligned clock composable, off-main-thread quote loading (`Dispatchers.IO`) and widget refreshes (`goAsync()` + background executor), reactive light/dark edge-to-edge system bars, complete Material 3 color schemes, rotation/back-button state preservation, adaptive launcher icon, R8 minification & resource shrinking, and Android 12+ widget sizing metadata.
- **CI verification**: GitHub Actions runs `tools/verify_quotes.py`, `testDebugUnitTest`, `lintDebug`, `assembleDebug`, and `assembleRelease`.
- **Widget caveat**: Home-screen widgets intentionally show timestamped snapshots using inexact, non-waking `RTC` alarms; Android may delay background refreshes during sleep or battery saving. Tap Refresh for an immediate update.
