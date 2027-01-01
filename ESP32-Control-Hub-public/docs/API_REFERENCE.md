# API reference

Base URL: `https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev`.

## User session

- `POST /api/auth/register` and `/api/auth/login`: email/password, return short-lived bearer token.
- `GET /api/auth/me`: bearer token.
- `GET/POST /api/devices`: list/register owned devices. A new device secret is returned once.
- `GET /api/devices/{id}/status`, `/telemetry`, `/updates`: owned-device status, latest telemetry and update history.
- `POST /api/devices/{id}/command`: queue a validated GPIO/PWM/servo/LED/relay or firmware update command.
- `PATCH/DELETE /api/devices/{id}` and `POST /api/devices/{id}/token`: rename, remove or rotate device secret.
- `GET /api/app/latest`: public app version, GitHub Release URL, SHA-256 and release notes.
- `GET /api/firmware/latest?board=esp32dev`: public firmware manifest containing version, board, URL, SHA-256, byte size and notes.

## Device gateway

Gateway requests require `X-Device-ID` and `X-Device-Token`. Endpoints include `POST /api/device/heartbeat`, `GET /api/device/commands`, `POST /api/device/commands/{id}/result`, `POST /api/device/telemetry` and `POST /api/device/updates`. Update status accepts `started`, `downloading`, `downloaded`, `installed_pending_validation`, `validated`, and `failed`.

## Release administration

`POST /api/admin/firmware` and `/api/admin/app` require `X-Release-Token`, sourced only from Worker secret `RELEASE_TOKEN`. Firmware is restricted to the known `esp32dev` target and OTA slot capacity; APK metadata includes package/version-specific checks performed by Android. Error responses do not return release credentials.

[ภาษาไทย](./API_REFERENCE.th.md)
