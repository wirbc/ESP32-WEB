# ESP32 setup

Supported target: `esp32dev` / classic ESP32 Dev Module, 4 MB flash, Arduino framework as an ESP-IDF component. The checked-in partition table has two 1.75 MiB OTA app slots. `python scripts/check_partition.py` validates offsets, bounds and OTA slots.

Create the ignored `esp32/firmware/src/secrets.h`:

```cpp
#define WIFI_SSID "your-network"
#define WIFI_PASSWORD "your-password"
#define DEVICE_ID "the-id-registered-in-the-app"
#define DEVICE_TOKEN "the-one-time-device-secret"
#define SERVER_URL "https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev"
#define CLOUD_ROOT_CA "-----BEGIN CERTIFICATE-----\n...\n-----END CERTIFICATE-----\n"
```

Keep actual credentials out of Git. Build with `pio run -d esp32/firmware`; first flash the board over USB with `pio run -d esp32/firmware -t upload`, because OTA cannot replace an old partition map. Use serial monitor at 115200 baud. Firmware reports uptime, Wi-Fi RSSI, free heap, GPIO states and firmware version; it does not claim temperature/humidity unless a sensor is added.

The local HTTP interface is cleartext and should stay on a trusted LAN. Cloud requests use HTTPS and fail closed when CA configuration is absent. Check [OTA_UPDATE.md](OTA_UPDATE.md) before allowing an OTA deployment.

[ภาษาไทย](./ESP32_SETUP.th.md)
