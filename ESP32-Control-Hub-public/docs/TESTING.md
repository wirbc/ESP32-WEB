# Testing

## Local commands

- Android: `gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint` (Windows); Android dependencies can be inspected with `gradlew.bat :app:dependencies`.
- Worker: `npm ci`, `npm audit --audit-level=moderate`, `npm test`, `npm run typecheck`, `npm run build`.
- Firmware layout: `python scripts/check_partition.py`.
- Firmware compilation: `pio run -d esp32/firmware`.
- Secret/history scan: `python scripts/secret_audit.py`.

GitHub Actions runs Android debug/release build, unit tests, lint and dependency report; Worker test, typecheck, dry-run and npm audit; firmware compile and partition validation; and tracked-file/Git-history secret scanning. Firmware CI artifacts include the real `.bin`, bootloader, partition table, ELF and flash arguments with SHA256SUMS. Semantic version tags trigger GitHub Release generation.

Worker tests cover authentication, input handling, update metadata gating, protected device-update writes and additive D1 migration structure. These unit/static checks do not replace a live D1 staging test. No attached Android or ESP32 hardware is available here, so BLE, Wi-Fi, safe GPIO behavior, OTA download/rollback and Android package-installer behavior remain hardware/device tests.

[ภาษาไทย](./TESTING.th.md)
