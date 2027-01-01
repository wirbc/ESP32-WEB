# Installation

## Android

Install a debug APK from `android/app/build/outputs/apk/debug/app-debug.apk` for development. The release APK built without the owner keystore is unsigned and cannot be installed as a normal production update. For production, build a semantic Git tag and configure the signing secrets described in [OTA_UPDATE.md](OTA_UPDATE.md). Android's installer performs the final install confirmation.

## ESP32

Use a classic ESP32 Dev Module with 4 MB flash. Install PlatformIO and build with `pio run -d esp32/firmware`. On initial install, upload over USB so the custom dual-OTA partition table is flashed too. Configure the ignored `esp32/firmware/secrets.h` first; the required values are in [ESP32_SETUP.md](ESP32_SETUP.md). Never reuse a device secret across boards.

## Cloudflare

The deployed Worker is `https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev`. New deployments need D1 migrations, an `AUTH_SECRET`, and Worker deployment access. Follow [CLOUDFLARE_SETUP.md](CLOUDFLARE_SETUP.md). Release metadata publication additionally needs `RELEASE_TOKEN` on the Worker and matching GitHub Actions secret/settings.

[ภาษาไทย](./INSTALLATION.th.md)
