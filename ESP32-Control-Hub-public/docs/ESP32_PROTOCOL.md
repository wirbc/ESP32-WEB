# ESP32 Protocol v1

UTF-8 JSON, one object per BLE characteristic write/notification or HTTP body. GATT service UUID `7b4e0001-9c1a-4e83-a801-312a1770aa01`, RX write `...0002...`, TX read/notify `...0003...`. Firmware requires an `X-Device-Token` header for local status/telemetry/command requests.

## Commands
- LED/relay: `{"commandId":"uuid","command":"led|relay","value":true}`
- GPIO: `{"commandId":"uuid","command":"gpio","pin":13,"mode":"output","value":1}`. Allowed pins are 2,4,13,14,16,17,18,19,21,22,23,25,26,27,32,33; 2 is LED and 4 relay.
- PWM: `{"commandId":"uuid","command":"pwm","pin":13,"frequency":1000,"duty":127}`. Duty is 0–255; output pin is from the same whitelist, excluding reserved LED/relay pins.
- Servo: `{"commandId":"uuid","command":"servo","pin":13,"angle":90}`.

A response contains `success`, command ID and output values or an error. Worker validates command shapes too. Firmware caches the last 16 successful IDs in RAM for replay idempotence; reboot clears this cache. Use set commands, not toggle, across the cloud retry boundary.

## HTTP
Local endpoints: `GET /health` (public minimal status), `GET /status`, `GET /telemetry`, `POST /command`. Status/telemetry/command require the local device token. Older `/api/device/status` and `/api/device/command` aliases remain.

Cloud gateway: `POST /api/device/heartbeat`, `GET /api/device/commands`, `POST /api/device/commands/:id/result`, `POST /api/device/telemetry`. All require both `X-Device-ID` and that device's `X-Device-Token`. Firmware polls with bounded backoff; Cloudflare leases delivered commands for one minute before retry.

Telemetry currently sends device ID, firmware version, uptime seconds, Wi-Fi RSSI, free heap and LED/relay state. Temperature/humidity require external sensors and are not fabricated by firmware.

[ภาษาไทย](./ESP32_PROTOCOL.th.md)
