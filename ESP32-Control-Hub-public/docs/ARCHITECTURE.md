# Architecture

```mermaid
graph TD
  A[Android app] --> B[Esp32Transport contract]
  B --> L[BLE GATT]
  B --> W[Local Wi-Fi HTTP]
  B --> C[Cloudflare user API]
  B --> M[Mock transport]
  L --> E[ESP32 firmware]
  W --> E
  E -->|HTTPS polling + per-device token| G[Cloudflare Worker gateway API]
  C --> G
  G --> D[(D1)]
```

The Worker has user signup/login, expiring HMAC bearer sessions, per-user device authorization, one-time device secret provisioning/rotation, authenticated device heartbeat, command polling/result, telemetry ingestion with a latest-500-row per-device bound, plus firmware/app metadata endpoints. The device gateway uses HTTPS polling; firmware requires a configured CA bundle before it makes cloud requests. Local Wi-Fi and BLE do not depend on the cloud service.

The current Android UI is still a prototype shell. It can BLE scan/connect/control and has mock telemetry. `Esp32Transport`, `WifiDeviceTransport`, and `CloudDeviceTransport` exist, but no login/session/device settings flow currently chooses the latter two from the UI.

[ภาษาไทย](./ARCHITECTURE.th.md)
