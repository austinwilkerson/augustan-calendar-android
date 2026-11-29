# Validation

Observed November 29, 2026 for version 1.0.0.

- Release APK built successfully (6.8 MiB).
- Four JUnit suites: 4 passed, 0 failures, 0 skipped.
- Android lint: 0 errors, 9 warnings (dependency updates, localization/style suggestions and a receiver check; receivers are not exported).
- APK Signature Scheme v2 verification passed, RSA 3072-bit signing key.
- APK asset is byte-identical to the canonical 3,653-date JSON.
- Python source/coverage/uniqueness checks passed.
- Omarchy Node checks passed in UTC and America/Louisville.
- Android installation, emulator/physical-device widget behavior and native Quickshell checks remain unverified.

APK SHA-256: `8bb64ead1810cee09039dd1d384d3fe6d841831016f6d11835b8078f97de7455`.

Signing certificate SHA-256: `58ad54e4f2c9304e15e10633700de04c4b88c4ba6bd402fb41d16d9ccededd84`.

## Automated checks

- Python quote validation: 3,653 dates, normalized-text/ID uniqueness, source record verification, thematic vocabulary, and identical canonical/Android JSON.
- Kotlin/JUnit: every civil date 1999–2401, explicit leap/century dates, decimal-time boundaries, local DST/zone handling, theme/observance rules, navigation and quote coverage.
- Android lint and release compilation.
- Omarchy JavaScript tests in UTC and America/Louisville, including all 3,653 unique quotes and no cycling outside coverage.

## Platform checks

Widget background scheduling is deliberately inexact. No guarantee of minute-precise clock or midnight rollover is made under Android power management. Manual refresh is always available. Real-device launcher, resize, accessibility font scaling, reboot, timezone and battery-management behavior should be checked on representative phones.

Omarchy's Quickshell integration cannot be exercised without the Omarchy shell; native panel checks require that environment. The arithmetic/quote tests can run independently with Node.
