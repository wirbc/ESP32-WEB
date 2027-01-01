# Implementation status

Status is updated from the current source and verification results. `Implemented` means code exists; it does not imply that unconnected hardware has been validated.

## Implemented

- Android app has login/register, encrypted session storage, BLE discovery/connect, direct LAN and cloud transports, control/monitor/settings, firmware update and app update screens.
- Android APK updater downloads HTTPS GitHub release assets into app-private cache; checks size, SHA-256, package ID, newer version code and signing certificate; then hands installation to Android's package installer. Android unknown-source settings are opened when required.
- Firmware source includes BLE GATT, token-protected LAN HTTP, Wi-Fi reconnect, cloud heartbeat, command queue/ack, telemetry and GPIO/PWM/servo validation.
- ESP32 OTA uses the inactive app slot, board and downgrade checks, size/image checks, streaming SHA-256, update history and ESP-IDF boot validation/rollback hooks.
- PlatformIO defines a 4 MB dual-OTA partition layout for the `esp32dev` classic ESP32 target. `scripts/check_partition.py` validates bounds, overlap and slot size.
- Release version is aligned at `1.0.0` across the firmware source, Android default, Worker fallback and semantic release metadata. Release tags set the built binary and APK version from the tag.
- Worker includes user and device auth, user-scoped device CRUD/control, telemetry, command queue, per-device update history and protected release metadata routes for app and firmware. D1 migrations `0003_releases_ota.sql` and `0004_release_status.sql` were applied remotely without deleting existing data.
- GitHub CI now builds Android debug/release, runs unit tests/lint/dependency report, tests/typechecks/builds/audits Worker, compiles firmware, validates the partition layout, scans tracked/history secrets and uploads real build artifacts. Semantic version tags invoke the Release workflow, checksum metadata and release assets.
- Release metadata automation is configured: Cloudflare `RELEASE_TOKEN` and GitHub `CLOUDFLARE_RELEASE_TOKEN` are synchronized, and repository variable `CLOUDFLARE_WORKER_URL` points at the deployed Worker.
- Release `v1.0.0` exists and its release workflow builds PlatformIO firmware, writes checksums/metadata, attaches real build outputs and publishes the firmware catalog entry.

## Verified in this workspace

- Android `assembleDebug assembleRelease testDebugUnitTest lint`: passed after the current app update and firmware screen changes.
- Worker: `npm audit --audit-level=moderate` found zero vulnerabilities; 9 unit/static tests, TypeScript check and Wrangler dry-run passed.
- ESP32 partition checker and tracked/history secret scan passed.
- GitHub Actions CI run `52425543608` for commit `d03d71f808376fbce8a0acf6321405b9d6486352` passed Android build/unit tests/lint/dependency report, PlatformIO build/artifact collection, Worker audit/tests/typecheck/build and security scan. Release workflow dispatch `52425557454` also passed all steps, including metadata publication.
- GitHub Release `v1.0.0` contains firmware built from the release workflow's PlatformIO output, bootloader, partition table, `boot_app0.bin`, flash arguments, ELF, `SHA256SUMS.txt` and release metadata. Firmware image is 1,035,040 bytes; its SHA-256 is `59146f31f2ba76281b5faed73b297ca57600436dd354f2c55539b00c3257e0f6`, matching both the release checksum file and Worker catalog.
- Live Worker health returns version `1.0.0`; the firmware catalog reports version `1.0.0`, board `esp32dev`, download URL, checksum, file size and `published` status. The app endpoint returns `releaseStatus: no_release` and no download URL because no owner-signed APK was provided. D1 remote migration list has no pending migrations.
- Firmware OTA uses the published manifest, checks board/version/size/image header and streamed SHA-256 before writing the inactive slot, then reboots and reports boot validation. This is build/API verification only; it has not been exercised on an ESP32.

## Needs owner configuration or release event

- Android release signing requires owner-provided keystore secrets. Without them, CI's release APK is unsigned and cannot update an installed app.
- Android release signing still needs the owner's keystore. No unsigned APK is attached to the production release or published in the Worker app catalog. Android update is ready for an owner-signed APK.

## Hardware validation required

- Physical Wi-Fi association was reported by the owner, but no ESP32 or Android device session was available to verify it. BLE scan, Wi-Fi cloud commands, LAN commands, live GPIO/PWM/servo, telemetry, Android installer/update, OTA installation, boot confirmation and rollback still require hardware validation.
- First-time boards must be USB flashed with `partitions_ota.csv`; an existing/default partition map cannot be changed by OTA.
- Firmware OTA and cloud polling require `WIFI_SSID`, `WIFI_PASSWORD`, `DEVICE_ID`, one-time `DEVICE_TOKEN`, `SERVER_URL` and a valid `CLOUD_ROOT_CA` in ignored `secrets.h`. There is no sensor hardware in this repository; temperature/humidity are not reported as real readings.
- Rollback depends on the bootloader actually built with `CONFIG_BOOTLOADER_APP_ROLLBACK_ENABLE`; the source requests this and only marks an image valid after startup self-check, but the toolchain/hardware build must confirm it.
- Firmware signing/secure boot, BLE pairing encryption, device-provisioning automation, full account recovery, robust persistent command replay defence, and full UI automation tests are still absent.

[ภาษาไทย](./IMPLEMENTATION_STATUS.th.md)
