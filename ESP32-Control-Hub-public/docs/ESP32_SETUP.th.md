# การตั้งค่า ESP32

เป้าหมายที่รองรับ: `esp32dev` / classic ESP32 Dev Module, flash 4 MB ใช้ Arduino framework ในรูปแบบ ESP-IDF component ตาราง partition ที่มีอยู่กำหนด OTA app slot สองช่อง ขนาดช่องละ 1.75 MiB ใช้ `python scripts/check_partition.py` เพื่อตรวจสอบ offsets, ขอบเขต และ OTA slots

สร้างไฟล์ `esp32/firmware/src/secrets.h` ซึ่งถูก ignore จาก Git:

```cpp
#define WIFI_SSID "your-network"
#define WIFI_PASSWORD "your-password"
#define DEVICE_ID "the-id-registered-in-the-app"
#define DEVICE_TOKEN "the-one-time-device-secret"
#define SERVER_URL "https://YOUR-WORKER.YOUR-SUBDOMAIN.workers.dev"
#define CLOUD_ROOT_CA "-----BEGIN CERTIFICATE-----\\n...\\n-----END CERTIFICATE-----\\n"
```

เก็บ credential จริงไว้นอก Git สั่ง build ด้วย `pio run -d esp32/firmware` ในการแฟลชครั้งแรกให้เชื่อมต่อบอร์ดผ่าน USB ด้วยคำสั่ง `pio run -d esp32/firmware -t upload` เพราะ OTA ไม่สามารถแทนที่ partition map เก่าได้ ใช้ serial monitor ที่ 115200 baud

เฟิร์มแวร์รายงาน uptime, Wi-Fi RSSI, free heap, สถานะ GPIO และ firmware version โดยจะไม่รายงานอุณหภูมิ/ความชื้น เว้นแต่จะติดตั้งเซนเซอร์เพิ่มเติม

Local HTTP interface ใช้การเชื่อมต่อแบบไม่เข้ารหัส จึงควรใช้งานเฉพาะใน LAN ที่เชื่อถือได้ คำขอ Cloud ใช้ HTTPS และจะปฏิเสธการเชื่อมต่อหากไม่มีการตั้งค่า CA โปรดอ่าน [OTA_UPDATE.md](OTA_UPDATE.th.md) ก่อนอนุญาตให้ deploy OTA

[English](ESP32_SETUP.md)
