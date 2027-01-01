# ESP32 Control Hub

<p align="center"><strong>Language:</strong> <strong>English</strong> · <a href="README.th.md">ภาษาไทย</a></p>

<p align="center">
  <strong>ระบบควบคุม ESP32 ผ่าน Android, BLE, LAN และ Cloudflare</strong><br />
  Native Android + ESP32 firmware + Cloudflare backend
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-ESP32-blue?style=flat-square&logo=espressif" alt="ESP32" />
  <img src="https://img.shields.io/badge/Android-Kotlin%20%7C%20Compose-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android Kotlin" />
  <img src="https://img.shields.io/badge/Cloudflare-Workers-F38020?style=flat-square&logo=cloudflare&logoColor=white" alt="Cloudflare Workers" />
  <img src="https://img.shields.io/badge/Status-Development-orange?style=flat-square" alt="Development status" />
</p>

---

## About

ESP32 Control Hub เป็นโปรเจกต์สำหรับควบคุมและจัดการอุปกรณ์ ESP32 ผ่านแอป Android และหน้าเว็บ โดยรองรับการสื่อสารผ่าน Bluetooth Low Energy (BLE), เครือข่าย LAN และ Cloudflare API พร้อมระบบ telemetry และโครงสร้างรองรับการอัปเดตเฟิร์มแวร์ (OTA)

<details>
  <summary><strong>ความสามารถและส่วนประกอบ</strong></summary>

  - **Android app** — Kotlin / Jetpack Compose, account access, BLE, LAN และ Cloud controls
  - **ESP32 firmware** — BLE GATT, token-protected LAN API, cloud gateway และ OTA
  - **Cloudflare backend** — Worker API และ D1 สำหรับบัญชี อุปกรณ์ คำสั่ง และ telemetry
  - **Documentation** — คู่มือติดตั้ง การตั้งค่า API ความปลอดภัย และการทดสอบ
</details>

## Architecture

| Component | Location | Purpose |
| --- | --- | --- |
| Android | `android/` | แอปควบคุมสำหรับ Android |
| Firmware | `esp32/firmware/` | ซอฟต์แวร์ที่ทำงานบนบอร์ด ESP32 |
| Cloud backend | `cloudflare/` | Worker API และ D1 database |
| Documentation | `docs/` | คู่มือและรายละเอียดระบบ |
| Utility scripts | `scripts/` | เครื่องมือช่วยตรวจสอบและเตรียม release |

## Documentation

| Guide | Description |
| --- | --- |
| [Installation](docs/INSTALLATION.md) | ขั้นตอนติดตั้งโปรเจกต์ |
| [Implementation status](docs/IMPLEMENTATION_STATUS.md) | สถานะและข้อจำกัดปัจจุบัน |
| [Android setup](docs/ANDROID_SETUP.md) | ตั้งค่าแอป Android |
| [ESP32 setup](docs/ESP32_SETUP.md) | ตั้งค่าบอร์ดและเฟิร์มแวร์ |
| [Cloudflare setup](docs/CLOUDFLARE_SETUP.md) | ตั้งค่า Worker และ D1 |
| [API reference](docs/API_REFERENCE.md) | รายละเอียด API |
| [Security](docs/SECURITY.md) | ข้อควรระวังด้านความปลอดภัย |
| [OTA / Update](docs/OTA_UPDATE.md) | ข้อมูลระบบอัปเดต |
| [Testing](docs/TESTING.md) | วิธีทดสอบระบบ |
| [Handoff notes](HANDOFF.md) | บันทึกเวอร์ชันและส่งต่องาน |

## Requirements

- **Board:** Classic ESP32 Dev Module with 4 MB flash
- **Android:** Android device สำหรับทดสอบแอป
- **Cloud:** Cloudflare account สำหรับ backend
- **Tools:** Android Gradle, Node.js / npm และ PlatformIO

## Build & verify

<details>
  <summary><strong>Android</strong></summary>

  Run from `android/`:

  ```bash
  # Windows
  gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint

  # Linux / macOS
  bash gradlew assembleDebug assembleRelease testDebugUnitTest lint
  ```
</details>

<details>
  <summary><strong>Cloudflare Worker</strong></summary>

  Run from `cloudflare/worker/`:

  ```bash
  npm ci
  npm audit --audit-level=moderate
  npm test
  npm run typecheck
  npm run build
  ```
</details>

<details>
  <summary><strong>ESP32 firmware & repository checks</strong></summary>

  ```bash
  pio run -d esp32/firmware
  python scripts/check_partition.py
  python scripts/secret_audit.py
  ```
</details>

## Release notes

การสร้าง release ใช้ Git tag รูปแบบ `vMAJOR.MINOR.PATCH` เพื่อเรียก workflow สำหรับจัดเตรียมไฟล์ firmware / APK และ metadata ตามการตั้งค่าของ repository

> **Hardware note:** การ build ผ่านไม่ได้ยืนยันว่าการเชื่อมต่อ BLE, LAN หรือ OTA ทำงานบนบอร์ดจริง ควรทดสอบกับบอร์ด ESP32 และอุปกรณ์ Android ก่อนใช้งานจริง

---

<p align="center">
  <sub>ESP32 Control Hub · Work by Ai</sub>
</p>
