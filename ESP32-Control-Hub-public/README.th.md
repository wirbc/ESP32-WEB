# ESP32 Control Hub

<p align="center">
  <strong>ระบบควบคุม ESP32 ผ่าน Android, Bluetooth, LAN และ Cloudflare</strong><br />
  แอป Android + เฟิร์มแวร์ ESP32 + ระบบคลาวด์
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-ESP32-blue?style=flat-square&logo=espressif" alt="แพลตฟอร์ม ESP32" />
  <img src="https://img.shields.io/badge/Android-Kotlin%20%7C%20Compose-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android Kotlin" />
  <img src="https://img.shields.io/badge/Cloudflare-Workers-F38020?style=flat-square&logo=cloudflare&logoColor=white" alt="Cloudflare Workers" />
  <img src="https://img.shields.io/badge/สถานะ-กำลังพัฒนา-orange?style=flat-square" alt="สถานะกำลังพัฒนา" />
</p>

<p align="center">
  <strong>ภาษา:</strong> <a href="README.md">English</a> · <strong>ภาษาไทย</strong>
</p>

---

## เกี่ยวกับระบบ

ESP32 Control Hub เป็นโปรเจกต์สำหรับควบคุมและจัดการอุปกรณ์ ESP32 ผ่านแอป Android และหน้าเว็บ รองรับการสื่อสารผ่าน Bluetooth Low Energy (BLE), เครือข่ายภายใน (LAN) และ Cloudflare API พร้อมระบบส่งข้อมูลสถานะ (Telemetry) และโครงสร้างรองรับการอัปเดตเฟิร์มแวร์ผ่านเครือข่าย (OTA)

## ความสามารถหลัก

- **แอป Android** — พัฒนาด้วย Kotlin และ Jetpack Compose รองรับบัญชีผู้ใช้ การควบคุมผ่าน BLE, LAN และ Cloud
- **เฟิร์มแวร์ ESP32** — รองรับ BLE GATT, LAN API ที่ตรวจสอบ Token, Cloud Gateway และ OTA
- **ระบบ Cloudflare** — ใช้ Worker API และฐานข้อมูล D1 สำหรับบัญชี อุปกรณ์ คำสั่ง และข้อมูลสถานะ
- **เอกสารประกอบ** — มีคู่มือติดตั้ง การตั้งค่า API ความปลอดภัย และการทดสอบ

## โครงสร้างระบบ

| ส่วนประกอบ | ตำแหน่ง | หน้าที่ |
| --- | --- | --- |
| แอป Android | `android/` | แอปสำหรับควบคุมอุปกรณ์ |
| เฟิร์มแวร์ | `esp32/firmware/` | ซอฟต์แวร์ที่ทำงานบนบอร์ด ESP32 |
| ระบบคลาวด์ | `cloudflare/` | Worker API และฐานข้อมูล D1 |
| เอกสาร | `docs/` | คู่มือและรายละเอียดระบบ |
| สคริปต์เครื่องมือ | `scripts/` | เครื่องมือช่วยตรวจสอบและเตรียมรุ่นเผยแพร่ |

## เอกสารและคู่มือ

| คู่มือ | รายละเอียด |
| --- | --- |
| [การติดตั้ง](docs/INSTALLATION.md) | ขั้นตอนติดตั้งโปรเจกต์ |
| [สถานะการพัฒนา](docs/IMPLEMENTATION_STATUS.md) | สถานะและข้อจำกัดปัจจุบัน |
| [ตั้งค่า Android](docs/ANDROID_SETUP.md) | การตั้งค่าแอป Android |
| [ตั้งค่า ESP32](docs/ESP32_SETUP.md) | การตั้งค่าบอร์ดและเฟิร์มแวร์ |
| [ตั้งค่า Cloudflare](docs/CLOUDFLARE_SETUP.md) | การตั้งค่า Worker และ D1 |
| [เอกสาร API](docs/API_REFERENCE.md) | รายละเอียด API |
| [ความปลอดภัย](docs/SECURITY.md) | ข้อควรระวังด้านความปลอดภัย |
| [OTA / การอัปเดต](docs/OTA_UPDATE.md) | ข้อมูลระบบอัปเดต |
| [การทดสอบ](docs/TESTING.md) | วิธีทดสอบระบบ |
| [บันทึกส่งต่องาน](HANDOFF.md) | ประวัติเวอร์ชันและบันทึกการทำงาน |

## สิ่งที่ต้องเตรียม

- **บอร์ด:** ESP32 Dev Module รุ่นมาตรฐาน พร้อมแฟลช 4 MB
- **Android:** อุปกรณ์ Android สำหรับทดสอบแอป
- **Cloud:** บัญชี Cloudflare สำหรับระบบหลังบ้าน
- **เครื่องมือ:** Android Gradle, Node.js / npm และ PlatformIO

## วิธี Build และตรวจสอบระบบ

<details>
  <summary><strong>แอป Android</strong></summary>

  รันคำสั่งจากโฟลเดอร์ `android/`:

  ```bash
  # Windows
  gradlew.bat assembleDebug assembleRelease testDebugUnitTest lint

  # Linux / macOS
  bash gradlew assembleDebug assembleRelease testDebugUnitTest lint
  ```
</details>

<details>
  <summary><strong>Cloudflare Worker</strong></summary>

  รันคำสั่งจากโฟลเดอร์ `cloudflare/worker/`:

  ```bash
  npm ci
  npm audit --audit-level=moderate
  npm test
  npm run typecheck
  npm run build
  ```
</details>

<details>
  <summary><strong>เฟิร์มแวร์ ESP32 และการตรวจสอบ Repository</strong></summary>

  ```bash
  pio run -d esp32/firmware
  python scripts/check_partition.py
  python scripts/secret_audit.py
  ```
</details>

## การเผยแพร่เวอร์ชัน

การสร้างรุ่นเผยแพร่ใช้ Git tag ในรูปแบบ `vMAJOR.MINOR.PATCH` เพื่อเรียก workflow สำหรับจัดเตรียมไฟล์เฟิร์มแวร์ / APK และข้อมูลตรวจสอบไฟล์ ตามการตั้งค่าของ Repository

> **หมายเหตุเกี่ยวกับฮาร์ดแวร์:** การ Build สำเร็จไม่ได้ยืนยันว่าการเชื่อมต่อ BLE, LAN หรือ OTA จะทำงานบนบอร์ดจริง ควรทดสอบกับบอร์ด ESP32 และอุปกรณ์ Android ก่อนนำไปใช้งานจริง

---

<p align="center">
  <sub>ESP32 Control Hub · Work by Ai</sub>
</p>
