# Validation

This document is updated with observed build and test outcomes before release.

## Automated checks

- Python quote validation: 3,653 dates, normalized-text/ID uniqueness, source record verification, thematic vocabulary, and identical canonical/Android JSON.
- Kotlin/JUnit: every civil date 1999–2401, explicit leap/century dates, decimal-time boundaries, local DST/zone handling, theme/observance rules, navigation and quote coverage.
- Android lint and release compilation.
- Omarchy JavaScript tests in UTC and America/Louisville, including all 3,653 unique quotes and no cycling outside coverage.

## Platform checks

Widget background scheduling is deliberately inexact. No guarantee of minute-precise clock or midnight rollover is made under Android power management. Manual refresh is always available. Real-device launcher, resize, accessibility font scaling, reboot, timezone and battery-management behavior should be checked on representative phones.

Omarchy's Quickshell integration cannot be exercised without the Omarchy shell; native panel checks require that environment. The arithmetic/quote tests can run independently with Node.
