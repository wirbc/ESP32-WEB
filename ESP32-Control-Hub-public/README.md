# ESP32 Control Hub

Native Android and ESP32 control project with BLE, direct LAN HTTP, Cloudflare user/device API, telemetry and OTA/update groundwork. The supported firmware release target is a classic ESP32 Dev Module with 4 MB flash. Read [implementation status](docs/IMPLEMENTATION_STATUS.md) and [installation instructions](docs/INSTALLATION.md) before using it on hardware.

## Components
- `android/`: Kotlin/Compose app with account access, BLE/LAN/cloud controls, telemetry and secure APK verification/install handoff.
- `esp32/firmware/`: Arduino as ESP-IDF component, BLE GATT, token-protected LAN API, cloud gateway, dual OTA partition map and SHA-256 checked OTA.
- `cloudflare/`: Worker + D1 migrations for account/device auth, command queue, telemetry and app/firmware release catalogs.
- `docs/`: [install](docs/INSTALLATION.md), [Android](docs/ANDROID_SETUP.md), [ESP32](docs/ESP32_SETUP.md), [Cloudflare](docs/CLOUDFLARE_SETUP.md), [API](docs/API_REFERENCE.md), [security](docs/SECURITY.md), [OTA/update](docs/OTA_UPDATE.md) and [testing](docs/TESTING.md).

## Build and verify
- Android: from `android/`, `gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint` on Windows or `bash gradlew assembleDebug assembleRelease testDebugUnitTest lint` on Linux/macOS.
- Worker: from `cloudflare/worker/`, `npm ci`, `npm audit --audit-level=moderate`, `npm test`, `npm run typecheck`, `npm run build`.
- Firmware: `pio run -d esp32/firmware`.
- Partition check: `python scripts/check_partition.py`.
- Secret scan: `python scripts/secret_audit.py`.

Tag `vMAJOR.MINOR.PATCH` to build and publish real firmware/APK files with SHA-256 metadata. Owner APK signing and Worker catalog publishing require repository secrets/settings. Hardware OTA and BLE/LAN validation require the supported board and an Android device.
