# ESP32 Control Hub

<p align="center">
  <strong>ระบบควบคุม ESP32 ผ่าน Android, เว็บ และ Cloudflare</strong><br />
  ศูนย์กลางเชื่อมต่อและจัดการอุปกรณ์ ESP32
</p>

<p align="center">
  <a href="https://github.com/wirbc/ESP32-WEB/stargazers"><img src="https://img.shields.io/github/stars/wirbc/ESP32-WEB?style=for-the-badge&logo=github&color=181717" alt="ดาว GitHub" /></a>
  <a href="https://github.com/wirbc/ESP32-WEB/network/members"><img src="https://img.shields.io/github/forks/wirbc/ESP32-WEB?style=for-the-badge&logo=github&color=181717" alt="Forks GitHub" /></a>
  <a href="https://github.com/wirbc/ESP32-WEB/commits/main"><img src="https://img.shields.io/github/last-commit/wirbc/ESP32-WEB?style=for-the-badge&logo=github" alt="คอมมิตล่าสุด" /></a>
</p>

<p align="center">
  <strong>ภาษา:</strong> <a href="README.md">English</a> · <strong>ภาษาไทย</strong>
</p>

---

## เกี่ยวกับโปรเจกต์

**ESP32 Control Hub** เป็นโปรเจกต์สำหรับเชื่อมต่อและควบคุมบอร์ด ESP32 ผ่านแอป Android เครือข่ายภายใน และ Cloudflare โดยแบ่งระบบออกเป็นส่วนแอป เฟิร์มแวร์ และระบบคลาวด์อย่างชัดเจน

Repository นี้รวบรวมซอร์สโค้ดและเอกสารของโปรเจกต์ไว้ในที่เดียว

## โครงสร้างโปรเจกต์

| โฟลเดอร์ | รายละเอียด |
| --- | --- |
| [ESP32-Control-Hub-public/](ESP32-Control-Hub-public/) | โฟลเดอร์หลักของโปรเจกต์ |
| [android/](ESP32-Control-Hub-public/android/) | แอป Android ที่พัฒนาด้วย Kotlin และ Jetpack Compose |
| [esp32/firmware/](ESP32-Control-Hub-public/esp32/firmware/) | เฟิร์มแวร์สำหรับบอร์ด ESP32 |
| [cloudflare/](ESP32-Control-Hub-public/cloudflare/) | Cloudflare Worker และฐานข้อมูล D1 |
| [docs/](ESP32-Control-Hub-public/docs/) | คู่มือและเอกสารประกอบ |

## ลิงก์ที่สำคัญ

- [คู่มือเริ่มต้นติดตั้ง](ESP32-Control-Hub-public/docs/INSTALLATION.md)
- [สถานะการพัฒนา](ESP32-Control-Hub-public/docs/IMPLEMENTATION_STATUS.md)
- [การตั้งค่า ESP32](ESP32-Control-Hub-public/docs/ESP32_SETUP.md)
- [การตั้งค่า Android](ESP32-Control-Hub-public/docs/ANDROID_SETUP.md)
- [การตั้งค่า Cloudflare](ESP32-Control-Hub-public/docs/CLOUDFLARE_SETUP.md)
- [เอกสาร API](ESP32-Control-Hub-public/docs/API_REFERENCE.md)
- [บันทึกเวอร์ชันและส่งต่องาน](ESP32-Control-Hub-public/HANDOFF.md)
- [README ภาษาไทยของโปรเจกต์หลัก](ESP32-Control-Hub-public/README.th.md)

## สิ่งที่ต้องเตรียม

- บอร์ด ESP32 Dev Module รุ่นมาตรฐาน (แฟลช 4 MB)
- คอมพิวเตอร์ Windows, Linux หรือ macOS สำหรับพัฒนา
- อุปกรณ์ Android สำหรับทดสอบแอป
- บัญชี Cloudflare สำหรับใช้งานระบบคลาวด์

## เริ่มต้นใช้งาน

1. เข้าไปที่โฟลเดอร์ [ESP32-Control-Hub-public](ESP32-Control-Hub-public/)
2. อ่าน [คู่มือการติดตั้ง](ESP32-Control-Hub-public/docs/INSTALLATION.md)
3. ทำตามคู่มือการตั้งค่าอุปกรณ์และบริการที่ต้องการใช้งาน

ดูคำสั่ง build, test และข้อจำกัดของฮาร์ดแวร์เพิ่มเติมได้จาก [README หลักของโปรเจกต์](ESP32-Control-Hub-public/README.md) หรือ [ฉบับภาษาไทย](ESP32-Control-Hub-public/README.th.md)

---

<p align="center">
  <sub>สร้างด้วย ❤️ เพื่อผู้พัฒนา ESP32 · Work by Ai</sub>
</p>
