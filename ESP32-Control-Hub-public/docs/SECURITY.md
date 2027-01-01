# Security

- Passwords use PBKDF2-HMAC-SHA256 with random per-account salts; Worker sessions are HMAC-SHA256 signed and expire after 24 hours. `AUTH_SECRET` is a Wrangler secret. There is no email verification, password recovery, MFA or immediate revocation of stateless sessions.
- Each enrolled device receives a random 256-bit secret once. D1 stores only its SHA-256 hash. Device endpoints require both device ID and token; user routes scope device IDs to the authenticated account.
- Release metadata routes require `X-Release-Token` matching the Worker `RELEASE_TOKEN` secret. Firmware and APK URLs must use GitHub Release URLs, checksums must be 64 hex SHA-256 characters and firmware size is capped to the configured OTA partition.
- The firmware updater requires HTTPS with an explicit configured CA. It checks board/version, blocks downgrade, checks image length and ESP image magic, streams SHA-256 while writing only to the inactive OTA partition, then relies on the ESP image validator before selecting it. SHA-256 is integrity checking; firmware signing/secure boot are not configured. Protect release credentials and the GitHub repository.
- ESP-IDF application rollback is requested in bootloader configuration. Actual rollback still depends on a successful dual-framework ESP-IDF build and device bootloader; check the runtime pending-verify path and test on hardware before production.
- Android app updates are limited to HTTPS GitHub Release assets and checked for SHA-256, package ID, increasing version code and matching installed signing certificate. Android's Package Installer retains user confirmation. An unsigned APK or different signing key cannot update an existing installation.
- SQL is parameterized, API bodies are size capped and GPIO/PWM/servo commands are validated in both Worker and firmware. Auth attempts are throttled to ten per email per ten minutes. Telemetry keeps at most 500 samples per device.
- CORS defaults to `null`. Firmware cloud traffic is HTTPS; direct LAN HTTP remains cleartext protected by a device token and should only be used on a trusted network. BLE does not yet have pairing/encryption.
- GPIO command deduplication is a 16-entry RAM window and is lost on reboot. No device secrets, signing keys or `.env` files are tracked; `scripts/secret_audit.py` scans tracked files and Git history.

[ภาษาไทย](./SECURITY.th.md)
