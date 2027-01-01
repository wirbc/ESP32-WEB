# Firmware and Android OTA/update

## ESP32 firmware update

Only the PlatformIO `esp32dev` environment is currently supported. It targets classic ESP32 with 4 MB flash and the repository partition map in `esp32/firmware/partitions_ota.csv`: NVS, OTA metadata, two 1.75 MiB OTA slots and SPIFFS. First-time devices must be flashed with this partition table. Existing devices with the factory/default partition map must be USB-flashed once before OTA; an OTA image cannot safely change partition offsets.

The updater fetches a release manifest from the Worker-backed D1 catalog and downloads the GitHub Release asset over HTTPS. It checks the board, semantic version (downgrades rejected), HTTPS URL, declared size, next OTA partition capacity, ESP image magic and streaming SHA-256 before `Update.end(true)` selects the new slot. It reports start, 10% download milestones, verification, pending validation, and validation/failure history through device-authenticated Worker routes. On boot, the firmware initializes safe outputs and BLE before asking ESP-IDF to mark the image valid. Automatic rollback works only when the compiled bootloader has application rollback enabled; the build config requests `CONFIG_BOOTLOADER_APP_ROLLBACK_ENABLE` and the firmware checks the pending-verify state at runtime.

The update can be initiated in the Android Firmware screen using a direct LAN connection or a queued cloud command. The ESP32 needs Wi-Fi, `DEVICE_ID`, `DEVICE_TOKEN`, `SERVER_URL`, and a valid `CLOUD_ROOT_CA` that verifies both the Worker and GitHub Release TLS chain. Empty CA configuration disables cloud and OTA HTTPS requests. Do not use insecure TLS mode.

The SHA-256 digest detects corrupt or mismatched downloads. Release metadata is protected by a Cloudflare Worker release token and delivered over HTTPS; firmware image signing/secure boot is not configured. Protect Worker release credentials and repository release permissions. A physical ESP32 test is still required before relying on OTA rollback in deployment.

## Android APK update

The app checks `/api/app/latest`, downloads only from GitHub Releases over HTTPS, enforces a 120 MB cap, checks the metadata SHA-256, APK package ID, strictly newer version code and an installed signing certificate match. It then opens Android's system package installer. Android remains responsible for the user confirmation and package installation. If installs from this app are disabled, it opens Android's per-app “Install unknown apps” settings and explains the next step in the app.

An APK signed with a different key is rejected by the app and Android. Repository owners must configure `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` in GitHub Actions before publishing installable updates. Without those secrets, the Release workflow produces an unsigned release APK for inspection only.

## Publishing

Push a semantic version tag such as `v1.2.3`. The Release workflow compiles the ESP32 image with that version, builds Android debug/release variants, checks the firmware partition/image, generates SHA256SUMS and release metadata, then publishes the actual files to GitHub Releases. To publish Worker metadata automatically, set repository variable `CLOUDFLARE_WORKER_URL` and secret `CLOUDFLARE_RELEASE_TOKEN`; the token must match the Worker `RELEASE_TOKEN` secret. Without them, GitHub Release still works but the Worker catalog is unchanged.

## Recovery and limits

If OTA fails before selecting the new slot, the current application continues to run. If the new image crashes before marking itself valid and rollback support is active, the ESP-IDF bootloader returns to the prior slot. If rollback is not active in the actual bootloader, recovery requires USB flashing. OTA does not repair a wrong partition table, erased NVS, a bad device credential, or a missing TLS CA.

[ภาษาไทย](./OTA_UPDATE.th.md)
