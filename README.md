# ESP32 Control Hub

<p align="center"><strong>Language:</strong> <strong>English</strong> · <a href="README.th.md">ภาษาไทย</a></p>

<p align="center">
  <strong>ควบคุม ESP32 ผ่าน Android, Web และ Cloudflare</strong><br />
  A connected control hub for ESP32 devices.
</p>

<p align="center">
  <a href="https://github.com/wirbc/ESP32-WEB/stargazers"><img src="https://img.shields.io/github/stars/wirbc/ESP32-WEB?style=for-the-badge&logo=github&color=181717" alt="GitHub stars" /></a>
  <a href="https://github.com/wirbc/ESP32-WEB/network/members"><img src="https://img.shields.io/github/forks/wirbc/ESP32-WEB?style=for-the-badge&logo=github&color=181717" alt="GitHub forks" /></a>
  <a href="https://github.com/wirbc/ESP32-WEB/commits/main"><img src="https://img.shields.io/github/last-commit/wirbc/ESP32-WEB?style=for-the-badge&logo=github" alt="Last commit" /></a>
</p>

---

## Overview

**ESP32 Control Hub** เป็นโปรเจกต์สำหรับเชื่อมต่อและควบคุมบอร์ด ESP32 ผ่านระบบ Android, เครือข่ายภายใน และ Cloudflare โดยแยกส่วนแอป เฟิร์มแวร์ และระบบ Cloud ออกจากกันอย่างชัดเจน

> Repository นี้เก็บซอร์สโค้ดและเอกสารของโปรเจกต์ ESP32 Control Hub

## Project structure

| Directory | Description |
| --- | --- |
| [ESP32-Control-Hub-public/](ESP32-Control-Hub-public/) | โฟลเดอร์หลักของโปรเจกต์ |
| [android/](ESP32-Control-Hub-public/android/) | แอป Android ที่พัฒนาด้วย Kotlin และ Jetpack Compose |
| [esp32/firmware/](ESP32-Control-Hub-public/esp32/firmware/) | เฟิร์มแวร์สำหรับบอร์ด ESP32 |
| [cloudflare/](ESP32-Control-Hub-public/cloudflare/) | Cloudflare Worker และ D1 database |
| [docs/](ESP32-Control-Hub-public/docs/) | คู่มือและเอกสารประกอบ |

## Quick links

- [เริ่มต้นติดตั้ง](ESP32-Control-Hub-public/docs/INSTALLATION.md)
- [สถานะการพัฒนา](ESP32-Control-Hub-public/docs/IMPLEMENTATION_STATUS.md)
- [ตั้งค่า ESP32](ESP32-Control-Hub-public/docs/ESP32_SETUP.md)
- [ตั้งค่า Android](ESP32-Control-Hub-public/docs/ANDROID_SETUP.md)
- [ตั้งค่า Cloudflare](ESP32-Control-Hub-public/docs/CLOUDFLARE_SETUP.md)
- [เอกสาร API](ESP32-Control-Hub-public/docs/API_REFERENCE.md)
- [บันทึกเวอร์ชันและส่งต่องาน](ESP32-Control-Hub-public/HANDOFF.md)

## Requirements

- ESP32 Dev Module (classic ESP32, 4 MB flash)
- Windows / Linux / macOS สำหรับพัฒนา
- Android device สำหรับทดสอบแอป
- Cloudflare account สำหรับใช้งานระบบ Cloud

## Getting started

1. เปิดโฟลเดอร์ [ESP32-Control-Hub-public](ESP32-Control-Hub-public/)
2. อ่าน [Installation Guide](ESP32-Control-Hub-public/docs/INSTALLATION.md)
3. ทำตามคู่มือการตั้งค่าของอุปกรณ์และบริการที่ต้องการใช้งาน

ดูรายละเอียดการ build, test และข้อจำกัดของฮาร์ดแวร์ได้ใน [README หลักของโปรเจกต์](ESP32-Control-Hub-public/README.md)

---

<p align="center">
  <sub>Built with ❤️ for ESP32 makers · Work by Ai</sub>
</p>
